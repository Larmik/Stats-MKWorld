#!/usr/bin/env python3
"""Accès REST à la RTDB de test via compte de service (contourne les règles).

  rtdb.py get|delete <chemin>            rtdb.py put|patch <chemin> <json|@fichier>
  rtdb.py export [--team T] [--out F]    rtdb.py import [--team T] [--allow-team ID|all]
  rtdb.py rc get | rc set minimumVersion <n> | rc restore     (Remote Config, ETag)
  rtdb.py rules get | rules backup | rules put <@fichier> | rules restore
  rtdb.py auth <méthode> <json|@fichier>   (Auth REST, clé lue dans google-services.json)
  rtdb.py auth ct23-1 | ct23-2           (CT-23.1/23.2 complets, jetons jamais affichés)
  rtdb.py fixtures --allow-team 874      (ajoute les 5 wars de fixtures à /wars/3931)
  rtdb.py selftest                       (vérifie les gardes, sans réseau)

Config (env, sinon clés de local.properties) : RTDB_SA_JSON = chemin du JSON du compte
de service (hors dépôt), RTDB_URL = URL de la base de test. Aucun secret n'est affiché.
Écritures/suppressions limitées à l'équipe dédiée 3240 sauf --allow-team <id> (ou all) ;
exception : currentWars/<rosterId> (roster d'une équipe de test) est toujours autorisé.
"""
import argparse, base64, json, os, re, subprocess, sys, tempfile, time, urllib.parse, urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DATA = ROOT / 'docs/recette/test-data'
DEDIEE = '3240'
TMP = ROOT / 'tmp'  # ignoré par git : sauvegardes rc / règles
GSERVICES = ROOT / 'app/src/debug/google-services.json'
# host de la base de test : https uniquement, host exact (le jeton ne part jamais chez un tiers)
HOST_TEST = re.compile(r'stats-mkworld-debug(-default-rtdb)?\.([a-z0-9-]+\.firebasedatabase\.app|firebaseio\.com)')
# Doit rester aligné sur docs/recette/test-data/gen_rtdb.py (rosters par équipe)
ROSTERS = {'874': ['3931'], '2601': ['4642', '4217', '3963'], '3240': ['4031'], '3266': ['4076']}
SCOPES = 'https://www.googleapis.com/auth/firebase.database https://www.googleapis.com/auth/userinfo.email https://www.googleapis.com/auth/firebase.remoteconfig'


def cfg(key):
    if os.environ.get(key):
        return os.environ[key]
    lp = ROOT / 'local.properties'
    if lp.exists():
        for l in lp.read_text().splitlines():
            if l.startswith(key + '='):
                return l.split('=', 1)[1].strip()
    sys.exit(f'{key} manquant (variable d\'environnement ou local.properties)')


def b64(b):
    return base64.urlsafe_b64encode(b).rstrip(b'=').decode()


def token(sa):
    now = int(time.time())
    head = b64(json.dumps({'alg': 'RS256', 'typ': 'JWT'}).encode())
    claim = b64(json.dumps({'iss': sa['client_email'], 'scope': SCOPES, 'aud': sa['token_uri'],
                            'iat': now, 'exp': now + 3600}).encode())
    msg = f'{head}.{claim}'.encode()
    with tempfile.NamedTemporaryFile('w') as k:  # 0600 par défaut, supprimé à la fermeture
        k.write(sa['private_key']); k.flush()
        sig = subprocess.run(['openssl', 'dgst', '-sha256', '-sign', k.name], input=msg,
                             capture_output=True, check=True).stdout
    body = urllib.parse.urlencode({'grant_type': 'urn:ietf:params:oauth:grant-type:jwt-bearer',
                                   'assertion': f'{msg.decode()}.{b64(sig)}'}).encode()
    return json.load(urllib.request.urlopen(sa['token_uri'], body))['access_token']


def url_ok(url):
    u = urllib.parse.urlparse(url)
    return u.scheme == 'https' and not u.username and u.port is None and bool(HOST_TEST.fullmatch(u.hostname or ''))


def project_ok(pid):
    return isinstance(pid, str) and re.fullmatch(r'stats-mkworld-debug[a-z0-9-]*', pid) is not None


SECRET = re.compile(r'(?i)((?:id|refresh|access)?_?token|key|password\w*|secret|\w*hash|salt)(["\']?\s*[:=]\s*["\']?)[^"\'&\s,}]+')


def scrub(text):
    """Masque clés/jetons (JSON, ?key=…, JWT) dans un texte destiné à la sortie."""
    return re.sub(r'eyJ[\w-]+\.[\w-]+\.[\w-]+', '<masqué>', SECRET.sub(r'\1\2<masqué>', text))


class Rtdb:
    def __init__(self):
        self.url = cfg('RTDB_URL').rstrip('/')
        if not url_ok(self.url):
            sys.exit(f'Refus : {self.url} n\'est pas la base de test (https://stats-mkworld-debug…).')
        sa = json.load(open(cfg('RTDB_SA_JSON')))
        self.project = sa['project_id']
        if not project_ok(self.project):
            sys.exit('Refus : le compte de service n\'est pas celui du projet de test (stats-mkworld-debug…).')
        self.tok = token(sa)

    def call(self, method, path, data=None):
        req = urllib.request.Request(f'{self.url}/{path.strip("/")}.json', method=method,
                                     data=None if data is None else json.dumps(data).encode(),
                                     headers={'Authorization': f'Bearer {self.tok}'})
        try:
            return json.load(urllib.request.urlopen(req))
        except urllib.error.HTTPError as e:
            sys.exit(f'HTTP {e.code} {method} /{path.strip("/")} : {scrub(e.read().decode())[:200]}')


def raw(db, method, url, data=None, headers=None):
    """Appel brut (corps non JSON, en-têtes de réponse) ; l'URL n'est jamais affichée (clé possible)."""
    req = urllib.request.Request(url, method=method, data=data,
                                 headers={'Authorization': f'Bearer {db.tok}', **(headers or {})})
    try:
        with urllib.request.urlopen(req) as r:
            return r.read().decode(), r.headers
    except urllib.error.HTTPError as e:
        sys.exit(f'HTTP {e.code} {method} : {scrub(e.read().decode())[:200]}')


def rc_url(db):
    return f'https://firebaseremoteconfig.googleapis.com/v1/projects/{db.project}/remoteConfig'


def save_once(name, content):
    """Sauvegarde la valeur initiale ; ne l'écrase jamais (un 2e set garde l'original)."""
    f = TMP / name
    if f.exists():
        print(f'Attention : {f.name} existe déjà (restore oublié ?), conservé tel quel.', file=sys.stderr)
        return
    TMP.mkdir(exist_ok=True)
    f.write_text(content)


def etag(h):
    """ETag insensible à la casse ; absent : échec (pas de repli If-Match: *, qui écraserait sans contrôle)."""
    v = next((v for k, v in h.items() if k.lower() == 'etag'), None)
    return v or sys.exit('Refus : pas d\'ETag dans la réponse Remote Config, écriture annulée.')


def rc_put(db, body, h):
    raw(db, 'PUT', rc_url(db), body.encode(), {'Content-Type': 'application/json; UTF8', 'If-Match': etag(h)})


def rc(db, args):
    body, h = raw(db, 'GET', rc_url(db))
    conf = json.loads(body)
    if args[0] == 'get':
        print(json.dumps(conf.get('parameters', {}).get('minimumVersion'), ensure_ascii=False))
    elif args[0] == 'set' and (len(args) != 3 or args[1] != 'minimumVersion' or not args[2].isdigit()):
        sys.exit('usage : rc set minimumVersion <n> (n entier non vide)')
    elif args[0] == 'set':
        save_once('rc_backup.json', body)
        conf.setdefault('parameters', {}).setdefault('minimumVersion', {})['defaultValue'] = {'value': args[2]}
        rc_put(db, json.dumps(conf), h)
    elif args[0] == 'restore' and (TMP / 'rc_backup.json').exists():
        rc_put(db, (TMP / 'rc_backup.json').read_text(), h)
        (TMP / 'rc_backup.json').unlink()
    else:
        sys.exit('usage : rc get | rc set minimumVersion <n> | rc restore (après un set)')


def rules(db, args):
    url, bak = f'{db.url}/.settings/rules.json', TMP / 'rules_backup.json'
    if args[0] == 'get':
        print(raw(db, 'GET', url)[0])
    elif args[0] == 'backup':
        save_once('rules_backup.json', raw(db, 'GET', url)[0])
    elif args[0] == 'put' and len(args) == 2 and args[1].startswith('@'):
        if not bak.exists():
            sys.exit('Refus : pas de sauvegarde préalable (rules backup).')
        raw(db, 'PUT', url, Path(args[1][1:]).read_bytes())
    elif args[0] == 'restore' and bak.exists():
        raw(db, 'PUT', url, bak.read_bytes())
        bak.unlink()
    else:
        sys.exit('usage : rules get | backup | put @fichier | restore (après un backup)')


def auth_call(method, payload):
    """Appel Identity Toolkit ; retourne le JSON brut (jetons inclus, à ne jamais afficher)."""
    key = json.loads(GSERVICES.read_text())['client'][0]['api_key'][0]['current_key']
    if not re.fullmatch(r'[A-Za-z]+(:[A-Za-z]+)?', method):
        sys.exit('méthode Auth invalide (ex. signUp, accounts:lookup)')
    path = method if ':' in method else f'accounts:{method}'
    req = urllib.request.Request(f'https://identitytoolkit.googleapis.com/v1/{path}?key={key}', method='POST',
                                 data=payload.encode(), headers={'Content-Type': 'application/json'})
    try:
        return json.load(urllib.request.urlopen(req))
    except urllib.error.HTTPError as e:
        sys.exit(f'HTTP {e.code} auth {path} : {scrub(e.read().decode())[:300]}')  # sans l'URL ni la clé


def auth(method, payload):
    if method in ('ct23-1', 'ct23-2'):
        return ct23(method)
    print(scrub(json.dumps(auth_call(method, payload))))  # jetons masqués


def rest(method, url, tok=None, data=None):
    """Appel REST RTDB (anonyme ou avec idToken) : retourne (code HTTP, corps JSON) ; l'URL n'est jamais affichée."""
    req = urllib.request.Request(url + (f'{"&" if "?" in url else "?"}auth={tok}' if tok else ''), method=method,
                                 data=None if data is None else json.dumps(data).encode())
    try:
        with urllib.request.urlopen(req) as r:
            return r.status, json.load(r)
    except urllib.error.HTTPError as e:
        return e.code, None


def loads_lenient(text):
    """json.loads tolérant aux virgules finales (règles RTDB), sans toucher au contenu des chaînes."""
    out, in_str, esc = [], False, False
    for i, ch in enumerate(text):
        if in_str:
            in_str = not (ch == '"' and not esc)
            esc = ch == '\\' and not esc
        elif ch == '"':
            in_str = True
        elif ch == ',' and text[i + 1:].lstrip()[:1] in ('}', ']'):
            continue
        out.append(ch)
    return json.loads(''.join(out))


def ct23(which):
    """CT-23.1 / CT-23.2 : jetons gardés en mémoire, seuls codes HTTP et verdicts sont imprimés."""
    ok = True

    def check(label, cond, detail=''):
        nonlocal ok
        ok &= bool(cond)
        print(f'{"OK" if cond else "KO"} {label} {detail}'.rstrip())

    r = auth_call('signUp', '{"returnSecureToken":true}')
    tok = r.get('idToken')
    check('signUp : idToken et localId non vides', tok and r.get('localId'))
    if not tok:
        sys.exit(1)
    base = None
    try:
        if which == 'ct23-1':
            u = auth_call('lookup', json.dumps({'idToken': tok}))['users'][0]
            check('lookup : compte anonyme (providerUserInfo vide)', not u.get('providerUserInfo'))
        else:
            url = cfg('RTDB_URL').rstrip('/')
            if not url_ok(url):
                sys.exit(f'Refus : {url} n\'est pas la base de test.')
            base = url  # affecté après la garde : le finally ne touche pas une base refusée
            wars, probe = f'{base}/wars/3931.json?shallow=true', f'{base}/currentWars/ct232.json'  # seule écriture : currentWars/ct232
            check('anonyme GET = 401', rest('GET', wars)[0] == 401)
            check('anonyme PUT = 401', rest('PUT', probe, data=1)[0] == 401)
            c, d = rest('GET', wars, tok)
            check('authentifié GET shallow = 200 avec clés', c == 200 and d, f'(HTTP {c})')
            check('authentifié PUT = 200', rest('PUT', probe, tok, 1)[0] == 200)
            check('authentifié GET currentWars/ct232 = 1', rest('GET', probe, tok)[1] == 1)
            rules = loads_lenient(raw(Rtdb(), 'GET', f'{base}/.settings/rules.json')[0])['rules']
            check('règles racine : .read = auth != null, sans .write',
                  rules.get('.read') == 'auth != null' and '.write' not in rules)
            local = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'database.rules.json')
            with open(local, encoding='utf-8') as f:
                check('règles déployées = database.rules.json', rules == loads_lenient(f.read())['rules'])
    finally:  # nettoyage même en échec, chaque étape isolée des autres
        if base:
            try:
                rest('DELETE', f'{base}/currentWars/ct232.json', tok)
            except Exception as e:
                check('suppression currentWars/ct232', False, type(e).__name__)
            try:
                check('currentWars/ct232 absent', rest('GET', f'{base}/currentWars/ct232.json', tok)[1] is None)
            except Exception as e:
                check('currentWars/ct232 absent', False, type(e).__name__)
        try:
            auth_call('delete', json.dumps({'idToken': tok}))
            print('OK compte supprimé')
        except Exception as e:
            check('compte supprimé', False, type(e).__name__)
    print('VERDICT', 'OK' if ok else 'KO')
    sys.exit(0 if ok else 1)


def allowed(path, teams):
    """Chemin d'écriture autorisé : nœud d'une équipe autorisée (ou ses rosters pour /wars)."""
    p = path.strip('/').split('/')
    if '' in p or '..' in p or '.' in p or '?' in path or '#' in path:
        return False
    if 'all' in teams:
        return True
    if p[0] == 'currentWars' and len(p) == 2 and p[1] in {r for rs in ROSTERS.values() for r in rs}:
        return True
    for t in teams:
        if len(p) >= 2 and ((p[0] in ('seasons', 'users', 'newAllies') and p[1] == t)
                            or (p[0] == 'wars' and p[1] in ROSTERS.get(t, []))):
            return True
    return False


def guarded(db, method, path, teams, data=None):
    if not allowed(path, teams):
        sys.exit(f'Refus : écriture hors équipe autorisée ({", ".join(sorted(teams))}) sur /{path.strip("/")}. Ajouter --allow-team <id>.')
    return db.call(method, path, data)


def team_paths(team):
    if team not in ROSTERS:
        sys.exit(f'équipe inconnue : {team}')
    return [f'{n}/{team}' for n in ('seasons', 'users', 'newAllies')] + [f'wars/{r}' for r in ROSTERS[team]]


def selftest():
    assert url_ok('https://stats-mkworld-debug-default-rtdb.europe-west1.firebasedatabase.app')
    assert url_ok('https://stats-mkworld-debug.firebaseio.com')
    for bad in ('https://stats-mkworld-debug.evil.com', 'http://stats-mkworld-debug.firebaseio.com',
                'https://stats-mkworld-debug.firebaseio.com.evil.com', 'https://x@stats-mkworld-debug.firebaseio.com',
                'https://evil.com/stats-mkworld-debug.firebaseio.com', 'https://stats-mkworld.firebaseio.com'):
        assert not url_ok(bad), bad
    assert project_ok('stats-mkworld-debug') and project_ok('stats-mkworld-debug-2')
    for bad in ('stats-mkworld', 'evil-stats-mkworld-debug', 'stats-mkworld-debug.evil', '', None):
        assert not project_ok(bad), bad
    assert allowed('seasons/3240/x', {'3240'}) and not allowed('seasons/3240/../874', {'3240'})
    for bad in ('seasons//3240', 'seasons/3240/../874', 'seasons/3240?x=1', 'seasons/3240#a', 'seasons/./3240'):
        assert not allowed(bad, {'3240'}) and not allowed(bad, {'all'}), bad
    assert allowed('currentWars/4642', {'3240'}) and allowed('currentWars/3931', set())
    assert not allowed('currentWars/9999', {'3240'}) and not allowed('currentWars/4642/x', {'3240'}) and not allowed('tags/4642', {'3240'})
    assert etag({'etag': 'x'}) == 'x' and etag({'ETag': 'y'}) == 'y'
    try:
        etag({'Content-Type': 'a'})
        assert False
    except SystemExit:
        pass
    out = scrub('{"idToken": "eyJa.b.c", "refreshToken":"AMf-9z", "localId":"u1"} https://h/v1?key=AIzaSy123&x=1 access_token=ya29.zz')
    assert all(x not in out for x in ('eyJ', 'AMf', 'AIza', 'ya29')) and 'u1' in out, out
    out = scrub('{"passwordHash":"QQQ1", "salt":"RRR2", "localId":"u1"}')
    assert all(x not in out for x in ('QQQ1', 'RRR2')) and 'u1' in out, out
    assert re.fullmatch(r'[A-Za-z]+(:[A-Za-z]+)?', 'ct23-1') is None and 'ct23' in auth.__code__.co_names  # ct23-* routé avant la validation
    assert loads_lenient('{"a": [1, 2,], "s": "x,} \\" ,]", "b": {"c": 1,\n},}') == {'a': [1, 2], 's': 'x,} " ,]', 'b': {'c': 1}}
    print('selftest OK')


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('cmd', choices=['get', 'put', 'patch', 'delete', 'export', 'import', 'selftest', 'fixtures', 'rc', 'rules', 'auth'])
    ap.add_argument('path', nargs='?')
    ap.add_argument('json', nargs='?')
    ap.add_argument('more', nargs='*')
    ap.add_argument('--team')
    ap.add_argument('--out', default=str(DATA / 'snapshot.json'))
    ap.add_argument('--allow-team', action='append', default=[])
    a = ap.parse_args()
    if a.cmd == 'selftest':
        return selftest()
    teams = {DEDIEE, *a.allow_team}
    if a.cmd == 'auth':
        return auth(a.path or ap.error('méthode requise'), (lambda r: Path(r[1:]).read_text() if r.startswith('@') else r)(a.json or '{}'))
    if a.cmd in ('get', 'put', 'patch', 'delete') and not a.path:
        ap.error('chemin requis')
    db = Rtdb()
    if a.cmd in ('rc', 'rules'):
        return (rc if a.cmd == 'rc' else rules)(db, [x for x in (a.path, a.json, *a.more) if x] or ap.error('sous-commande requise'))
    if a.cmd == 'get':
        print(json.dumps(db.call('GET', a.path), ensure_ascii=False, indent=1, sort_keys=True))
    elif a.cmd == 'delete':
        guarded(db, 'DELETE', a.path, teams)
    elif a.cmd in ('put', 'patch'):
        raw = a.json or sys.stdin.read()
        guarded(db, a.cmd.upper(), a.path, teams, json.loads(Path(raw[1:]).read_text() if raw.startswith('@') else raw))
    elif a.cmd == 'fixtures':  # ajoute les wars de fixtures (sans toucher au reste du nœud)
        fx = DATA / 'fixtures.json'
        if not fx.exists():
            sys.exit('fixtures.json absent : lancer gen_rtdb.py d\'abord')
        for p, d in json.loads(fx.read_text()).items():
            guarded(db, 'PATCH', p, teams, d)
    elif a.cmd == 'export':
        paths = team_paths(a.team) if a.team else ['wars', 'seasons', 'users', 'newAllies']
        Path(a.out).write_text(json.dumps({p: db.call('GET', p) for p in paths}, ensure_ascii=False, indent=1, sort_keys=True))
    else:
        files = {n: json.loads((DATA / f'{n}.json').read_text()) for n in ('wars', 'seasons', 'users', 'newAllies')}
        if a.team or 'all' not in teams:  # défaut : équipe dédiée, PUT par nœud
            for p in team_paths(a.team or DEDIEE):
                node, key = p.split('/')
                if key in files[node]:
                    guarded(db, 'PUT', p, teams, files[node][key])
        else:  # global (--allow-team all) : remplace les 4 nœuds en entier
            for node, d in files.items():
                guarded(db, 'PUT', node, teams, d)


if __name__ == '__main__':
    main()
