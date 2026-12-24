---
name: recette
description: 'Déroule automatiquement le cahier de tests (docs/recette/CAHIER_TESTS.md) sur un appareil adb via l''agent recette-runner. /recette [pôle N | CT-x.y | auto | auto-script | semi | tout]'
---

# Recette automatisée

## Entrées

Argument : `tout` (défaut) | `pôle <N>` (ou numéro seul) | `CT-x.y` | classe `auto` / `auto-script` / `semi`. Option : `project_id=<id>` (base de test attendue, transmis à l'agent si le dépôt ne la documente pas), `--resume` (défaut, reprend et complète le fichier `*-agent.json` le plus récent), `--fresh`.

## Étapes

1. `python3 <dir>/.claude/scripts/recette_adb.py devices` : aucun appareil `device` → stop, le dire. Plusieurs → demander lequel est principal (émulateur ou physique) et si un 2ᵉ est fourni (cas `A2`, sinon bloqués). Un seul → le prendre.
2. Lancer l'agent **`recette-runner`** avec `<dir>` (racine du projet), `<serial>`, `<serial2>` éventuel, le `project_id` attendu si fourni et le périmètre. `--fresh` : le dire à l'agent (créer un nouveau fichier au lieu de reprendre l'existant).
3. Vérifier que l'agent a régénéré l'Annexe A (`recette_annexe.py`). Restituer son rapport : passés / échoués / bloqués / non exécutés, chemin du `docs/recette/resultats/*-agent.json` (fichier unique, repris et complété d'un run à l'autre).

## Session Discord

`pm clear` détruit la session. Une fois connecté (OAuth humaine), `python3 <dir>/.claude/scripts/recette_session.py save <nom>` ; après tout `clear` et pour les prérequis `C-*` : `restore <nom>` (arrête l'app, non relancée ; archive hors dépôt, contient un token : ne jamais l'afficher ni la logger). Archive absente → demander à l'utilisateur de se connecter puis `save`.

## Garde-fous

RTDB : `.claude/scripts/rtdb.py` (compte de service, `RTDB_SA_JSON` + `RTDB_URL`) pour lire, écrire, exporter, réimporter ; écriture hors équipe 3240 refusée sans `--allow-team` (sauf `currentWars/<rosterId>` d'un roster de test, toujours autorisé).

Build debug de `master` uniquement (worktree `tmp/recette-master`), aucune modif de code, aucun commit / push / PR. Import des résultats : `python3 docs/recette/build_cahier.py` puis bouton *Importer* du HTML (les résultats ne sont versionnés que sur demande de l'utilisateur).
