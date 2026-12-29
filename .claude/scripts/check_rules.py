#!/usr/bin/env python3
"""Contrôle mécanique d'une partie de .claude/rules/. Bibliothèque standard seule.

  check_rules.py                    échoue sur tout écart absent de la référence
  check_rules.py --update-baseline  enregistre les écarts actuels comme tolérés
  check_rules.py --sites            liste les endroits à juger à la main (n'échoue jamais)
  check_rules.py --self-test
"""
import json
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
BASELINE = Path(__file__).with_name("check_rules.baseline.json")
PKG = "fr.harmoniamk.statsmkworld"
RES = "app/src/main/res/"

# raccourci : le code d'un gabarit "${…}" est masqué avec sa chaîne ; vrai analyseur si ça manque.
TOKEN = re.compile(r'(?P<comment>//[^\n]*|/\*.*?\*/)|"""(?:.*?)"""|"(?:\\.|[^"\\\n])*"|\'(?:\\.|[^\'\\\n])+\'', re.S)

FORBIDDEN = {
    "locale-default": r"Locale\.getDefault\(\)",
    "collect-as-state": r"\bcollectAsState\(",
    "icons-default": r"\bIcons\.Default\b",
    "log": r"\bLog\.[vdiwe]\(|\bprintln\(",
    "double-bang": r"!!(?!=)",
    "value-of": r"(?<!BigDecimal\.)\bvalueOf\(",
    "bottom-bar-inset": r"\bbottom\s*=\s*90\.dp\b",
}
SITES = {
    "événement perdable (MutableSharedFlow)": r"\bMutableSharedFlow\b",
    "écrasement RTDB (setValue)": r"\.setValue\(",
    "flux filtré sans fin (filter + firstOrNull)": r"\bfilter\b.*\.firstOrNull\(\)",
    "single / first sur une donnée": r"\.(single|first)\(\)",
    "index de palette lu comme couleur": r"\bColor\([^)]*[cC]olor",
    "runCatching (CancellationException)": r"\brunCatching\b",
    "action de ViewModel (double appui)": r"viewModelScope\.launch",
}


def split_code(text):
    """(code sans chaînes ni commentaires, commentaires seuls), numéros de ligne conservés."""
    comments = [" "] * len(text)
    for index, char in enumerate(text):
        if char == "\n":
            comments[index] = "\n"

    def blank(match):
        found = match.group(0)
        if match.group("comment"):
            comments[match.start():match.end()] = found
        return "\n" * found.count("\n") if match.group("comment") else '""' + "\n" * found.count("\n")

    code = TOKEN.sub(blank, text)
    return code, "".join(comments)


def unpositional(value):
    return bool(re.search(r"%(?!\d+\$)\.?\d*[sdf]", value.replace("%%", "")))


def glob_regex(glob):
    pattern = re.escape(glob).replace(r"\*\*/", "(?:.*/)?").replace(r"\*\*", ".*").replace(r"\*", "[^/]*")
    return re.compile(pattern + "$")


def read(path):
    return (ROOT / path).read_text(encoding="utf-8", errors="replace")


def tracked():
    out = subprocess.run(["git", "-C", str(ROOT), "ls-files", "-co", "--exclude-standard"],
                         capture_output=True, text=True, check=True).stdout
    return [path for path in out.splitlines() if (ROOT / path).is_file()]


def resources(path):
    """{(type, clé): élément} d'un fichier strings.xml."""
    return {(node.tag, node.get("name")): node for node in ET.parse(ROOT / path).getroot()
            if node.tag in ("string", "plurals", "string-array")}


def check_strings(files, add):
    paths = {lang: f"{RES}{lang}/strings.xml" for lang in ("values", "values-fr")}
    tables = {lang: resources(path) for lang, path in paths.items()}
    for lang, other in (("values", "values-fr"), ("values-fr", "values")):
        for key, node in tables[lang].items():
            name = key[1]
            if node.get("translatable") != "false" and key not in tables[other]:
                add("string-parity", paths[lang], name)
            value = "".join(node.itertext())
            if node.get("formatted") != "false" and unpositional(value):
                add("string-positional", paths[lang], name)
            if "..." in value:
                add("string-ellipsis", paths[lang], name)
            if lang == "values" and re.search(r"\b(maps?|lightning)\b", value, re.I):
                add("string-wording", paths[lang], name)

    sources = "\n".join(read(f) for f in files if f.startswith("app/src/") and f.endswith((".kt", ".xml")))
    used = set(re.findall(r"(?:R\.|@)(string|plurals|array|drawable)[./](\w+)", sources))
    for tag, name in tables["values"]:
        kind = "array" if tag == "string-array" else tag
        if (kind, name.replace(".", "_")) not in used and (kind, name) not in used:
            add("unused-string", paths["values"], name)
    for path in files:
        if path.startswith(RES + "drawable") and ("drawable", Path(path).name.split(".")[0]) not in used:
            add("unused-drawable", path, Path(path).name)


def check_kotlin(files, add):
    rule_names = "|".join(re.escape(Path(f).name) for f in files if f.startswith(".claude/rules/"))
    reference = re.compile(rf"(?<!&)#\d{{2,}}\b|\.claude/rules|\b(?:{rule_names})\b")
    for path in files:
        if not (path.startswith("app/src/") and path.endswith(".kt")):
            continue
        text = read(path)
        lines = text.split("\n")
        code, comments = split_code(text)
        for number, line in enumerate(code.split("\n")):
            source = lines[number].strip()
            for check, pattern in FORBIDDEN.items():
                if check == "bottom-bar-inset" and path.endswith("ui/Resources.kt"):
                    continue
                if re.search(pattern, line):
                    add(check, path, source)
            if "createRetrofit(" in line and "/datasource/network/" not in path and "fun " not in line:
                add("layer", path, source)
        for number, line in enumerate(comments.split("\n")):
            if reference.search(line):
                add("comment-reference", path, lines[number].strip())

        forbidden = []
        name = Path(path).name
        if name.endswith("ViewModel.kt"):
            forbidden = [rf"{PKG}\.datasource\.", r"android\.app\.Activity\b"]
        elif "/ui/" in path or name.endswith("Screen.kt"):
            forbidden = [rf"{PKG}\.(repository|datasource)\."]
        elif "/repository/" in path or "/usecase/" in path:
            forbidden = [rf"{PKG}\.(screen|ui)\.", r"android\.app\.Activity\b"]
        for line in lines:
            if any(re.match(rf"import {pattern}", line) for pattern in forbidden):
                add("layer", path, line.strip())


def check_build(files, add):
    for path in files:
        if path.endswith(".gradle.kts"):
            for line in read(path).split("\n"):
                if re.search(r'"[\w.\-]+:[\w.\-]+:\d[\w.\-]*"|\bversion\s+"\d', line):
                    add("gradle-inline-version", path, line.strip())
    catalog = "gradle/libs.versions.toml"
    section = ""
    for line in read(catalog).split("\n"):
        line = line.strip()
        if line.startswith("["):
            section = line
        elif section in ("[libraries]", "[plugins]") and "=" in line and not line.startswith("#"):
            alias = line.split("=")[0].strip()
            if not re.fullmatch(r"[a-z0-9]+(-[a-z0-9]+)*", alias):
                add("gradle-alias", catalog, alias)
            if re.search(r'\bversion\s*=\s*"', line):
                add("gradle-inline-version", catalog, alias)

    deny = json.loads(read(".claude/settings.json"))["permissions"]["deny"]
    secret = re.compile(r"local\.properties|google-?services|\.(jks|keystore|p12|p8|pem|key)$|^\.env|secret|service-account", re.I)
    for pattern in (line.strip() for line in read(".gitignore").split("\n")):
        if not pattern.startswith("#") and secret.search(pattern) and f"Read(**/{pattern})" not in deny:
            add("secret-deny", ".gitignore", pattern)


def check_database(node, trail, add):
    """Tout `.write` a un `.validate` dessous ; tout nœud liste (`$index`) en a un sur son conteneur."""
    def validated(tree):
        return ".validate" in tree or any(isinstance(v, dict) and validated(v) for v in tree.values())

    if ".write" in node and not validated(node):
        add("rtdb-validate", "database.rules.json", trail)
    if "$index" in node and ".validate" not in node:
        add("rtdb-list-container", "database.rules.json", trail)
    for key, child in node.items():
        if isinstance(child, dict):
            check_database(child, f"{trail}/{key}", add)


def check_config(files, add):
    for path in files:
        if path.startswith(".claude/rules/") or path == "CLAUDE.md":
            text = read(path)
            if len(text.splitlines()) > (40 if path == "CLAUDE.md" else 80):
                add("line-budget", path, "budget dépassé")
            front = re.match(r"---\n(.*?)\n---", text, re.S)
            for glob in re.findall(r'^\s*-\s*"(.+)"', front.group(1), re.M) if front else []:
                if not any(glob_regex(glob).match(f) for f in files):
                    add("rule-path", path, glob)


def findings():
    found = Counter()

    def add(check, path, detail):
        found[f"{check} | {path} | {detail}"] += 1

    files = tracked()
    check_strings(files, add)
    check_kotlin(files, add)
    check_build(files, add)
    check_database(json.loads(read("database.rules.json"))["rules"], "", add)
    check_config(files, add)
    return found


def list_sites():
    hits = {label: [] for label in SITES}
    for path in tracked():
        if path.startswith("app/src/") and path.endswith(".kt"):
            code, _ = split_code(read(path))
            for number, line in enumerate(code.split("\n"), 1):
                for label, pattern in SITES.items():
                    if re.search(pattern, line):
                        hits[label].append(f"{path}:{number}")
    for label, places in hits.items():
        print(f"\n## {label} ({len(places)})", *places, sep="\n")


def self_test():
    code, comments = split_code('val a = "x!!" // voir #12\n/* b\n!! */ c!!')
    assert code.count("!!") == 1 and code.count("\n") == 2
    assert "#12" in comments and comments.count("\n") == 2
    assert unpositional("%d wars") and not unpositional("%1$d wars, 50 %%, 50 % de")
    assert glob_regex("app/**/*ViewModel.kt").match("app/AViewModel.kt")
    assert glob_regex("app/res/drawable*/**").match("app/res/drawable-nodpi/a.webp")
    seen = []
    check_database({"a": {".write": "x"}, "b": {".write": "x", "$index": {".validate": "y"}}},
                   "", lambda check, _, trail: seen.append((check, trail)))
    assert seen == [("rtdb-validate", "/a"), ("rtdb-list-container", "/b")]
    print("OK")


def main():
    if "--self-test" in sys.argv:
        return self_test()
    if "--sites" in sys.argv:
        return list_sites()
    found = findings()
    if "--update-baseline" in sys.argv:
        BASELINE.write_text(json.dumps(dict(sorted(found.items())), ensure_ascii=False, indent=1) + "\n",
                            encoding="utf-8")
        print(f"{sum(found.values())} écart(s) enregistré(s)")
        return None
    known = Counter(json.loads(BASELINE.read_text(encoding="utf-8")) if BASELINE.exists() else {})
    new = found - known
    if new:
        print("Écarts nouveaux aux rules :", *sorted(new.elements()), sep="\n")
        sys.exit(1)
    fixed = sum((known - found).values())
    print(f"OK ({sum(found.values())} écart(s) toléré(s)"
          + (f", {fixed} corrigé(s) : relancer avec --update-baseline" if fixed else "") + ")")


if __name__ == "__main__":
    main()
