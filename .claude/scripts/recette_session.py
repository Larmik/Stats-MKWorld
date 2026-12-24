#!/usr/bin/env python3
"""Sauvegarde / restauration de la session de l'app debug (adb run-as, build debug uniquement).

  recette_session.py [-s SERIAL] save <nom>      force-stop puis archive files/datastore + databases/
  recette_session.py [-s SERIAL] restore <nom>   force-stop puis remplace ces dossiers (l'app n'est pas relancée)
  recette_session.py list                        noms d'archives disponibles

Une OAuth Discord humaine unique est nécessaire avant `save`. Les archives (docs/recette/sessions/,
gitignoré, deny de settings.json) contiennent un token : jamais affichées, loggées ni committées.
"""
import os, re, shlex, subprocess, sys, tarfile
from pathlib import Path

PKG = "fr.harmoniamk.statsmkworld.debug"
DIRS = ["files/datastore", "databases"]
OUT = Path(__file__).resolve().parents[2] / "docs/recette/sessions"


def adb(*a, stdin=None):
    cmd = ["adb"] + (["-s", os.environ["ANDROID_SERIAL"]] if os.environ.get("ANDROID_SERIAL") else []) + list(a)
    r = subprocess.run(cmd, input=stdin, capture_output=True)
    if r.returncode:  # stderr seul : jamais le contenu de l'archive
        sys.exit(f"adb {a[0]} en échec : {r.stderr.decode(errors='replace').strip()}")
    return r.stdout


def runas_sh(script):
    # adb joint les arguments et le shell de l'appareil les re-parse : le script doit rester un seul argument quoté
    # `shell` (et non exec-out) pour propager le code de sortie ; stdin non-tty : pas de pty, flux binaire intact
    return ["shell", "run-as", PKG, "sh", "-c", shlex.quote(script)]


def path(name):
    if not re.fullmatch(r"[A-Za-z0-9_-]+", name):
        sys.exit("nom invalide (lettres, chiffres, _ et - uniquement)")
    return OUT / f"{name}.tar"


def main():
    a = sys.argv[1:]
    if a[:1] == ["-s"] and len(a) >= 2:
        os.environ["ANDROID_SERIAL"] = a[1]; a = a[2:]
    if a[:1] == ["list"]:
        print("\n".join(sorted(p.stem for p in OUT.glob("*.tar"))))
    elif len(a) == 2 and a[0] == "save":
        adb("shell", "am", "force-stop", PKG)  # évite une écriture WAL / DataStore pendant le tar
        data = adb("exec-out", "run-as", PKG, "tar", "-cf", "-", *DIRS)
        if not data:
            sys.exit("archive vide : app non installée en debug ?")
        OUT.mkdir(parents=True, exist_ok=True)
        p = path(a[1])
        fd = os.open(p, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, 0o600)
        with os.fdopen(fd, "wb") as f:
            f.write(data)
        print(f"session sauvegardée : {p.name} ({len(data)} octets)")
    elif len(a) == 2 and a[0] == "restore":
        p = path(a[1])
        if not p.exists() or not p.stat().st_size or not tarfile.is_tarfile(p):
            sys.exit(f"archive absente ou invalide : {p.name}")
        adb("shell", "am", "force-stop", PKG)
        # extraction dans .rs d'abord : l'ancienne session n'est supprimée qu'après succès
        adb(*runas_sh("rm -rf .rs && mkdir .rs && tar -xf - -C .rs || { rm -rf .rs; exit 1; }"), stdin=p.read_bytes())
        # .rs conservé et code non nul si une étape échoue
        adb(*runas_sh("mkdir -p " + " ".join(os.path.dirname(d) or "." for d in DIRS) + " && rm -rf " + " ".join(DIRS) + " && " + " && ".join(f"mv .rs/{d} {d}" for d in DIRS) + " && rm -rf .rs"))
        print(f"session restaurée : {p.name}")
    else:
        sys.exit(__doc__)


if __name__ == "__main__":
    main()
