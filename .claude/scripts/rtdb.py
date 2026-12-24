#!/usr/bin/env python3
"""Accès REST à la RTDB de test via compte de service (contourne les règles).

  rtdb.py get|delete <chemin>            rtdb.py put|patch <chemin> <json|@fichier>
  rtdb.py export [--team T] [--out F]    rtdb.py import [--team T] [--allow-team ID|all]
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
# host de la base de test : https uniquement, host exact (le jeton ne part jamais chez un tiers)
HOST_TEST = re.compile(r'stats-mkworld-debug(-default-rtdb)?\.([a-z0-9-]+\.firebasedatabase\.app|firebaseio\.com)')
# Doit rester aligné sur docs/recette/test-data/gen_rtdb.py (rosters par équipe)
ROSTERS = {'874': ['3931'], '2601': ['4642', '4217', '3963'], '3240': ['4031'], '3266': ['4076']}
SCOPES = 'https://www.googleapis.com/auth/firebase.database https://www.googleapis.com/auth/userinfo.email'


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


class Rtdb:
    def __init__(self):
        self.url = cfg('RTDB_URL').rstrip('/')
        if not url_ok(self.url):
            sys.exit(f'Refus : {self.url} n\'est pas la base de test (https://stats-mkworld-debug…).')
        self.tok = token(json.load(open(cfg('RTDB_SA_JSON'))))

    def call(self, method, path, data=None):
        req = urllib.request.Request(f'{self.url}/{path.strip("/")}.json', method=method,
                                     data=None if data is None else json.dumps(data).encode(),
                                     headers={'Authorization': f'Bearer {self.tok}'})
        try:
            return json.load(urllib.request.urlopen(req))
        except urllib.error.HTTPError as e:
            sys.exit(f'HTTP {e.code} {method} /{path.strip("/")} : {e.read().decode()[:200]}')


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
    assert allowed('seasons/3240/x', {'3240'}) and not allowed('seasons/3240/../874', {'3240'})
    for bad in ('seasons//3240', 'seasons/3240/../874', 'seasons/3240?x=1', 'seasons/3240#a', 'seasons/./3240'):
        assert not allowed(bad, {'3240'}) and not allowed(bad, {'all'}), bad
    assert allowed('currentWars/4642', {'3240'}) and allowed('currentWars/3931', set())
    assert not allowed('currentWars/9999', {'3240'}) and not allowed('currentWars/4642/x', {'3240'}) and not allowed('tags/4642', {'3240'})
    print('selftest OK')


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('cmd', choices=['get', 'put', 'patch', 'delete', 'export', 'import', 'selftest'])
    ap.add_argument('path', nargs='?')
    ap.add_argument('json', nargs='?')
    ap.add_argument('--team')
    ap.add_argument('--out', default=str(DATA / 'snapshot.json'))
    ap.add_argument('--allow-team', action='append', default=[])
    a = ap.parse_args()
    if a.cmd == 'selftest':
        return selftest()
    teams = {DEDIEE, *a.allow_team}
    if a.cmd in ('get', 'put', 'patch', 'delete') and not a.path:
        ap.error('chemin requis')
    db = Rtdb()
    if a.cmd == 'get':
        print(json.dumps(db.call('GET', a.path), ensure_ascii=False, indent=1, sort_keys=True))
    elif a.cmd == 'delete':
        guarded(db, 'DELETE', a.path, teams)
    elif a.cmd in ('put', 'patch'):
        raw = a.json or sys.stdin.read()
        guarded(db, a.cmd.upper(), a.path, teams, json.loads(Path(raw[1:]).read_text() if raw.startswith('@') else raw))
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
