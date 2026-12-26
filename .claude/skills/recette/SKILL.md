---
name: recette
description: 'Déroule automatiquement le cahier de tests (docs/recette/CAHIER_TESTS.md) sur un appareil adb via l''agent recette-runner. /recette [pôle N | CT-x.y | auto | auto-script | semi | rapide | ciblé | tout]'
---

# Recette automatisée

## Entrées

Argument : `tout` (défaut) | `pôle <N>` (ou numéro seul) | `CT-x.y` | classe `auto` / `auto-script` / `semi` | `rapide` | `ciblé`. Option : `project_id=<id>` (base de test attendue, transmis à l'agent si le dépôt ne la documente pas), `--resume` (défaut, reprend et complète le fichier `*-agent.json` le plus récent), `--fresh`.

## Étapes

1. `python3 <dir>/.claude/scripts/recette_adb.py devices` : aucun appareil `device` → stop, le dire. Plusieurs → demander lequel est principal (émulateur ou physique) et si un 2ᵉ est fourni (cas `A2`, sinon bloqués). Un seul → le prendre.
2. Lancer l'agent **`recette-runner`** avec `<dir>` (racine du projet), `<serial>`, `<serial2>` éventuel, le `project_id` attendu si fourni et le périmètre (`ciblé` : la liste de cas résolue, saisie ou déduite du diff). `--fresh` : le dire à l'agent (créer un nouveau fichier au lieu de reprendre l'existant).
3. Vérifier que l'agent a régénéré l'Annexe A (`recette_annexe.py`). Restituer son rapport : passés / échoués / bloqués / non exécutés, chemin du `docs/recette/resultats/*-agent.json` (fichier unique, repris et complété d'un run à l'autre).

## Ordre et modes

L'agent exécute par grappe (§ 0.3 du cahier : `G-LECTURE` → `G-WAR` → … → `G-FIXTURES`), par matrice joueur, sans réinitialisation entre cas de même état ; captures réservées aux `ko` et `semi`.

- `rapide` : exclut les cas `semi` et ceux de plus de 5 min (durée `d` du dernier `*-agent.json`) ; cas sans `d` connue : n'exclure que `semi` ; cas `manuel` toujours non exécutés.
- `ciblé` : `ciblé CT-x.y,…` / `ciblé #n,…` (saisie explicite) ou, sans argument, cas déduits du diff. Le skill lit `git diff --name-only origin/master...HEAD` et les n° de ticket (branche `<n>_*`, commits `#<n>`) ; les titres du cahier (`### CT-x.y — … \`#n\``) portent les tickets d'origine, donc `#<n>` ne matche que les tickets de fonctionnalité : sinon rattacher les fichiers du diff au pôle / à la section du cahier (écran, repository, worker…). Limite : un ticket outillage / recette ne matche rien. Aucun cas trouvé → le dire, ne rien lancer (suggérer une saisie explicite).

## Session Discord

`pm clear` détruit la session. Une fois connecté (OAuth humaine), `python3 <dir>/.claude/scripts/recette_session.py save <nom>` ; après tout `clear` et pour les prérequis `C-*` : `restore <nom>` (arrête l'app, non relancée ; archive hors dépôt, contient un token : ne jamais l'afficher ni la logger). Archive absente → demander à l'utilisateur de se connecter puis `save`.

## Garde-fous

RTDB : `.claude/scripts/rtdb.py` (compte de service, `RTDB_SA_JSON` + `RTDB_URL`) pour lire, écrire, exporter, réimporter ; écriture hors équipe 3240 refusée sans `--allow-team` (sauf `currentWars/<rosterId>` d'un roster de test, toujours autorisé).

Build debug de `master` uniquement (worktree `tmp/recette-master`), aucune modif de code, aucun commit / push / PR. Import des résultats : `python3 docs/recette/build_cahier.py` puis bouton *Importer* du HTML (les résultats ne sont versionnés que sur demande de l'utilisateur).
