#!/usr/bin/env python3
"""Bilan du journal tmp/recette-timing.jsonl (écrit par recette_adb.py).

  recette_timing.py top [N]     N cas (défaut 20) par temps adb cumulé : cas, appels, ms
  recette_timing.py case ID     appels et ms adb cumulés d'un cas, au format JSON {"n":..,"ms":..}
  recette_timing.py reset       vide le journal (début d'un run)
"""
import json, os, sys
from collections import defaultdict

LOG = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "tmp", "recette-timing.jsonl")


def totals():
    t = defaultdict(lambda: [0, 0])
    if os.path.exists(LOG):
        with open(LOG) as f:
            for l in f:
                try:
                    e = json.loads(l)
                    c, ms = e["case"] or "-", e["ms"]
                except (ValueError, KeyError, TypeError):
                    continue  # ligne tronquée ou invalide ignorée
                t[c][0] += 1
                t[c][1] += ms
    return t


a = sys.argv[1:]
if a[:1] == ["top"]:
    for c, (n, ms) in sorted(totals().items(), key=lambda i: -i[1][1])[: int(a[1]) if a[1:] else 20]:
        print(f"{c}\t{n}\t{ms}")
elif a[:1] == ["case"] and len(a) == 2:
    n, ms = totals().get(a[1], [0, 0])
    print(json.dumps({"n": n, "ms": ms}))
elif a[:1] == ["reset"]:
    open(LOG, "w").close() if os.path.exists(LOG) else None
else:
    sys.exit(__doc__)
