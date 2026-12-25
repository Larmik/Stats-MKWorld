#!/usr/bin/env python3
"""Régénère l'Annexe A du cahier depuis un JSON de résultats, puis le HTML.

Usage : recette_annexe.py [<resultats.json>]   (défaut : *-agent.json le plus récent)
        recette_annexe.py --retire "<cas — intitulé>" "<sort>" "<motif>"   (ajoute une ligne à l'Annexe B)
Annexe C : synchronisée sur `x` (bloqués) ; un cas passé en `r` en sort. `x[id].debloquer` = colonne « Pour le débloquer ».
Durée = `d` (ms), format mm:ss.SSS. Seule la partie « Résultats du dernier import » est réécrite ; « Anomalies ouvertes » est conservée.
"""
import json, pathlib, re, subprocess, sys

R = pathlib.Path(__file__).resolve().parents[2] / "docs/recette"
CAHIER = R / "CAHIER_TESTS.md"
def section(md, head, nxt):
    return re.search(rf"(?<={head}\n).*?(?={nxt})", md, re.S)

if sys.argv[1:2] == ["--retire"]:
    md = CAHIER.read_text()
    a = sys.argv[2:5]
    assert len(a) == 3, "3 arguments : cas, sort, motif"
    row = "| " + " | ".join(x.replace("|", "\\|") for x in a) + " |\n"
    new = re.sub(r"(\n\n\*\*Chantiers d'outillage)", lambda m: "\n" + row.rstrip("\n") + m.group(1), md, count=1)
    assert new != md, "Annexe B introuvable"
    CAHIER.write_text(new)
    subprocess.run([sys.executable, str(R / "build_cahier.py")], check=True)
    sys.exit()

src = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else max((R / "resultats").glob("*-agent.json"))
j = json.loads(src.read_text())
md = CAHIER.read_text()
titres = dict(re.findall(r"^### (CT-[\d.]+) — (.+?)\s+(?:📱|🖥|🔧|`#)", md, re.M))
key = lambda c: [int(p) for p in c[3:].split(".")]
hhmm = lambda ms: f"{ms // 60000:02d}:{ms // 1000 % 60:02d}.{ms % 1000:03d}" if ms is not None else "—"
cel = lambda s: str(s or "").replace("|", "\\|").replace("\n", " ")

rows, total = [], 0
for c, e in j["r"].items():
    total += e.get("d") or 0
    rows.append((c, {"ok": "✅ OK", "ko": "❌ KO", "na": "➖ N/A"}.get(e.get("v"), "—"), e.get("d"), e.get("n")))
for c, e in j.get("x", {}).items():
    total += e.get("d") or 0
    rows.append((c, {"bloque": "⛔ Bloqué", "na": "➖ N/A"}.get(e["etat"], "⏭ Non exécuté"), e.get("d"), e.get("raison")))
rows.sort(key=lambda r: key(r[0]))

m = j.get("m", {})
n = lambda v: sum(1 for r in rows if r[1] == v)
out = [
    f"Recette du {m.get('date', '?')}.", "",
    f"> Import de `{src.name}` · version : {m.get('version', '?')} · testeur : {m.get('tester', '?')} · "
    f"✅ {n('✅ OK')} · ❌ {n('❌ KO')} · ⛔ {n('⛔ Bloqué')} · ⏭ {n('⏭ Non exécuté')} · ➖ {n('➖ N/A')} (hors totaux) · durée totale **{hhmm(total)}** (mm:ss.SSS). "
    "Annexe régénérée à chaque import (`.claude/scripts/recette_annexe.py`).", "",
    "| Cas | Intitulé | Verdict | Durée (mm:ss.SSS) | Constat / raison |", "|---|---|---|---|---|",
] + [f"| {c} | {cel(titres.get(c))} | {v} | {hhmm(d)} | {cel(t)} |" for c, v, d, t in rows]

new = re.sub(r"(?<=### Résultats du dernier import\n\n).*?(?=\n### Anomalies ouvertes)", lambda _: "\n".join(out) + "\n", md, flags=re.S)
assert "### Résultats du dernier import" in md, "Annexe A introuvable"

# Annexe C : retire les cas désormais joués, ajoute les bloqués
mc = re.search(r"(## 30\. Annexe C.*?\| Cas \| Blocage \| Pour le débloquer \|\n\|---\|---\|---\|\n)(.*?)(?=\n\n|\Z)", new, re.S)
assert mc, "Annexe C introuvable"
joues = set(j["r"]) | {c for c, e in j.get("x", {}).items() if e["etat"] == "na"}  # N/A : sort de l'Annexe C
lignes, connus = [], set()
for l in mc.group(2).splitlines():
    c, b, d = [x.strip() for x in re.split(r"(?<!\\)\|", l.strip("|"))][:3]
    ids = [i for i in re.findall(r"CT-[\d.]+", c) if i not in joues]
    connus |= set(ids)
    if ids:
        lignes.append(f"| {', '.join(ids)} | {b} | {d} |")
nouv = {}
for c, e in j.get("x", {}).items():
    if e["etat"] == "bloque" and c not in connus and c not in joues:
        nouv.setdefault((e.get("raison", ""), e.get("debloquer", "À préciser")), []).append(c)
for (b, d), ids in nouv.items():
    lignes.append(f"| {', '.join(sorted(ids, key=key))} | {cel(b)} | {cel(d)} |")
new = new[:mc.start(2)] + "\n".join(lignes) + new[mc.end(2):]
CAHIER.write_text(new)
subprocess.run([sys.executable, str(R / "build_cahier.py")], check=True)
