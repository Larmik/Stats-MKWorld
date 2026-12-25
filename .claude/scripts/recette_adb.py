#!/usr/bin/env python3
"""Pilotage adb pour l'agent recette-runner (debug uniquement, aucun code de test dans l'app).

Usage : recette_adb.py [-s SERIAL] <cmd> [args]   (SERIAL par défaut : $ANDROID_SERIAL ou l'unique appareil)
  devices                      liste des appareils
  prepare [--dir D]            master à jour (worktree tmp/recette-master) + assembleDebug + install -r + lancement
  launch | stop | clear        lancer / arrêter / vider les données de l'app debug
  dump [--grep TXT]            dump UI (texte + content-desc + bounds), filtré par TXT si donné
  scroll-dump [--max N]        défile jusqu'en bas (arrêt dès qu'un écran n'apporte rien, N écrans max, défaut 40) : textes dédupliqués
  count REGEX                  nombre de textes de toute la liste (défilée) qui contiennent REGEX
  sorted REGEX                 code 0 si le 1er groupe numérique de REGEX décroît le long de la liste, 1 sinon
  wait TXT [--timeout S]       attend (dump en boucle) que TXT soit affiché, code 1 au bout de S s (défaut 10)
  run "tap A; tap B; has C"    séquence en un seul appel, stop au premier échec (has = assertion)
  has TXT                      code 0 si TXT est affiché (texte ou content-desc), 1 sinon
  tap TXT | tap X Y            tape l'élément (texte ou content-desc exact, sinon contient) ou des coordonnées
  text TXT                     saisit du texte dans le champ focalisé
  key NOM                      KEYCODE (BACK, HOME, ENTER...)
  swipe X1 Y1 X2 Y2 [MS]       geste
  shot FICHIER                 capture PNG
  airplane on|off              mode avion
  locale CODE                  langue de l'app (fr, en)
  night [yes|no|auto]          thème sombre (sans argument : affiche le mode courant)
  logcat [N]                   N dernières lignes (défaut 200) filtrées sur l'app

Chaque appel adb est journalisé (sous-commande + ms + $RECETTE_CASE) dans tmp/recette-timing.jsonl :
préfixer par `RECETTE_CASE=CT-x.y` ; bilan par cas : recette_timing.py.
"""
import json, os, re, shlex, subprocess, sys, time
import xml.etree.ElementTree as ET

PKG = "fr.harmoniamk.statsmkworld.debug"
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
serial = os.environ.get("ANDROID_SERIAL", "")
sub = ""  # sous-commande courante : seul son nom est journalisé (jamais les arguments : texte saisi, etc.)
cache = None  # dump UI en cache, invalidé dès qu'un autre appel adb a lieu
LOG = os.path.join(ROOT, "tmp", "recette-timing.jsonl")


def journal(ms):
    os.makedirs(os.path.dirname(LOG), exist_ok=True)
    with open(LOG, "a") as f:
        f.write(json.dumps({"cmd": sub, "ms": ms, "case": os.environ.get("RECETTE_CASE", "")}) + "\n")


def adb(*a, check=True, raw=False):
    global cache
    cache = None
    cmd = ["adb"] + (["-s", serial] if serial else []) + list(a)
    t0 = time.monotonic()
    r = subprocess.run(cmd, capture_output=True, text=not raw)
    journal(round((time.monotonic() - t0) * 1000))
    if check and r.returncode:
        sys.exit(f"adb {' '.join(a)} : {r.stderr.strip() if not raw else r.stderr}")
    return r.stdout


def dump_xml():
    global cache
    if cache is not None:
        return cache
    for _ in range(2):
        xml = adb("exec-out", "uiautomator", "dump", "/dev/tty", check=False)
        if "<hierarchy" in xml and "</hierarchy>" in xml:
            root = ET.fromstring(xml[xml.index("<hierarchy"):xml.rindex("</hierarchy>") + 12])
            cache = root
            return root
    sys.exit("dump UI indisponible")


def nodes():
    out = []
    for n in dump_xml().iter("node"):
        t, d = n.get("text", ""), n.get("content-desc", "")
        m = re.findall(r"\d+", n.get("bounds", ""))
        if (t or d) and len(m) == 4:
            x1, y1, x2, y2 = map(int, m)
            out.append((t, d, (x1 + x2) // 2, (y1 + y2) // 2, n.get("clickable") == "true"))
    return out


def find(txt):
    ns = nodes()
    for pred in (lambda t, d: txt in (t, d), lambda t, d: txt in t or txt in d):
        hit = [n for n in ns if pred(n[0], n[1])]
        if hit:
            return hit[0]


def screen_texts():
    return [t for n in nodes() for t in dict.fromkeys(n[:2]) if t]


def scroll_texts(mx=40):
    """Textes dans l'ordre, du haut de la liste, en défilant jusqu'à ce qu'un écran n'apporte rien de nouveau."""
    prev = None
    for _ in range(mx):  # remontée en haut : swipe inverse jusqu'à écran stable
        cur = screen_texts()
        if cur == prev:
            break
        prev = cur
        adb("shell", "input", "swipe", "540", "600", "540", "1700", "300")
        time.sleep(0.4)
    screens, prev = [], None
    for _ in range(mx):
        cur = [(t, n[3]) for n in nodes() for t in dict.fromkeys(n[:2]) if t]
        if cur == prev:  # fin de liste
            break
        screens.append(cur)
        prev = cur
        adb("shell", "input", "swipe", "540", "1700", "540", "600", "300")
        time.sleep(0.4)  # fin d'inertie avant le dump
    # éléments fixes (top bar, bottom nav) : même texte au même y sur tous les écrans
    # shortcut: un seul écran => top bar / bottom nav non filtrées, à améliorer si une liste courte gêne la recette
    fixed = set.intersection(*map(set, screens)) if len(screens) > 1 else set()
    out, prev = [], []
    for sc in screens:
        cur = [t for t, y in sc if (t, y) not in fixed]
        # recouvrement : plus long suffixe de l'écran précédent = préfixe de l'écran courant
        k = next((k for k in range(min(len(prev), len(cur)), 0, -1) if prev[-k:] == cur[:k]), 0)
        out += cur[k:]
        prev = cur
    return out


def prepare(d):
    wt = os.path.join(d, "tmp", "recette-master")
    run = lambda *a: subprocess.run(a, check=True)
    run("git", "-C", d, "fetch", "origin", "master")
    if os.path.isdir(wt):
        run("git", "-C", wt, "checkout", "--detach", "origin/master")
    else:
        run("git", "-C", d, "worktree", "add", "--detach", wt, "origin/master")
    lp = os.path.join(d, "local.properties")
    if os.path.exists(lp):
        run("cp", lp, wt)
    # Le client .debug vit dans app/src/debug (non versionné) : à copier aussi dans le worktree.
    for rel in ("app/src/debug", "app"):
        gs = os.path.join(d, rel, "google-services.json")
        if os.path.exists(gs):
            os.makedirs(os.path.join(wt, rel), exist_ok=True)
            run("cp", gs, os.path.join(wt, rel))
    gs = os.path.join(d, "app", "src", "debug", "google-services.json")
    if not os.path.exists(gs):
        gs = os.path.join(d, "app", "google-services.json")
    if os.path.exists(gs):
        pid = re.search(r'"project_id"\s*:\s*"([^"]+)"', open(gs).read())
        print("project_id", pid.group(1) if pid else "introuvable")
    m = adb("shell", "cmd", "uimode", "night").strip().split()[-1:]
    print("night", m[0] if m and m[0] in ("yes", "no", "auto") else "auto")
    try:
        run(os.path.join(wt, "gradlew"), "-q", "-p", wt, "assembleDebug")
    except subprocess.CalledProcessError:
        sys.exit("build debug en échec (voir la sortie gradle ci-dessus)")
    apk = os.path.join(wt, "app/build/outputs/apk/debug/app-debug.apk")
    adb("install", "-r", apk)
    adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
    print("OK", PKG, "master", subprocess.run(["git", "-C", wt, "rev-parse", "--short", "HEAD"], capture_output=True, text=True).stdout.strip())


def do(c, r):
    global sub
    sub = c
    if c == "run":
        if not r:
            sys.exit("usage : run \"cmd arg; cmd arg\"")
        lex = shlex.shlex(r[0], posix=True, punctuation_chars=";")  # ';' entre guillemets préservé
        lex.whitespace_split = True
        step = []
        for tok in list(lex) + [";"]:
            if tok != ";":
                step.append(tok)
            elif step:
                do(step[0], step[1:])
                step = []
    elif c == "wait":
        t = float(r[r.index("--timeout") + 1]) if "--timeout" in r else 10
        end = time.monotonic() + t
        while True:
            try:
                if find(r[0]):
                    break
            except SystemExit:  # dump raté : on retente jusqu'au timeout
                pass
            if time.monotonic() > end:
                sys.exit(f"timeout : {r[0]}")
            adb("shell", "true")  # invalide le cache : nouveau dump au tour suivant
    elif c == "devices":
        print(adb("devices", "-l"))
    elif c == "prepare":
        prepare(r[r.index("--dir") + 1] if "--dir" in r else ROOT)
    elif c == "launch":
        adb("shell", "monkey", "-p", PKG, "-c", "android.intent.category.LAUNCHER", "1")
    elif c == "stop":
        adb("shell", "am", "force-stop", PKG)
    elif c == "clear":
        adb("shell", "pm", "clear", PKG)
    elif c == "dump":
        g = r[r.index("--grep") + 1] if "--grep" in r else ""
        for t, d, x, y, k in nodes():
            if g in t or g in d:
                print(f"{'*' if k else ' '} ({x},{y}) text={t!r} desc={d!r}")
    elif c == "scroll-dump":
        print("\n".join(scroll_texts(int(r[r.index("--max") + 1]) if "--max" in r else 40)))
    elif c == "count":
        print(sum(bool(re.search(r[0], t)) for t in scroll_texts()))
    elif c == "sorted":
        if re.compile(r[0]).groups < 1:
            sys.exit("sorted : le motif doit avoir un groupe de capture 1")
        v = [float(m.group(1).replace(",", ".")) for t in scroll_texts() if (m := re.search(r[0], t))]
        print(len(v), "valeurs")
        if not v or any(a < b for a, b in zip(v, v[1:])):
            sys.exit(1)
    elif c == "has":
        if not find(r[0]):
            sys.exit(1)
    elif c == "tap":
        if len(r) == 2 and all(s.lstrip("-").isdigit() for s in r):
            x, y = r
        else:
            n = find(r[0])
            if not n:
                sys.exit(f"introuvable : {r[0]}")
            x, y = n[2], n[3]
        adb("shell", "input", "tap", str(x), str(y))
    elif c == "text":
        adb("shell", "input", "text", re.sub(r"([^A-Za-z0-9 ])", r"\\\1", r[0]).replace(" ", "%s"))
    elif c == "key":
        adb("shell", "input", "keyevent", "KEYCODE_" + r[0].upper())
    elif c == "swipe":
        adb("shell", "input", "swipe", *r[:4], *(r[4:5] or ["300"]))
    elif c == "shot":
        os.makedirs(os.path.dirname(os.path.abspath(r[0])), exist_ok=True)
        open(r[0], "wb").write(adb("exec-out", "screencap", "-p", raw=True))
    elif c == "airplane":
        adb("shell", "cmd", "connectivity", "airplane-mode", "enable" if r[0] == "on" else "disable")
        want = "1" if r[0] == "on" else "0"
        for _ in range(20):  # attente active de l'état, au lieu d'un sleep fixe
            if adb("shell", "settings", "get", "global", "airplane_mode_on").strip() == want:
                break
            time.sleep(0.25)
        else:
            sys.exit("airplane : état non atteint")
    elif c == "locale":
        adb("shell", "cmd", "locale", "set-app-locales", PKG, "--locales", r[0])
    elif c == "night":
        o = adb("shell", "cmd", "uimode", "night", *r[:1])
        if not r:
            print(o.strip())
    elif c == "logcat":
        n = r[0] if r else "200"
        out = adb("logcat", "-d", "-t", n)
        print("\n".join(l for l in out.splitlines() if "statsmkworld" in l or "AndroidRuntime" in l))
    else:
        sys.exit(__doc__)


def main():
    global serial
    a = sys.argv[1:]
    if a[:1] == ["-s"]:
        serial, a = a[1], a[2:]
    if not a:
        sys.exit(__doc__)
    do(a[0], a[1:])


main()
