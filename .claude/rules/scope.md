---
name: scope
description: Périmètre d'un ticket — changement minimal, pas de refactor opportuniste, problème préexistant documenté dans docs/AUDIT.md au lieu d'être corrigé, code devenu inutile supprimé, « déplacer » = déplacer tel quel, nouvelle stat en 12p.
paths:
  - "app/src/**"
  - "app/build.gradle.kts"
  - "app/proguard-rules.pro"
---

# Périmètre

- **Changement minimal et ciblé.** Suivre le style voisin ; aucun refactor que le ticket n'a pas
  demandé.
- **Les problèmes préexistants restent dehors.** Un problème découvert hors périmètre (déjà présent
  sur la base : `git show origin/<base>:<fichier>`) est noté dans la pré-review et proposé en
  issue `Suggestion` créée par la review (puis ajoutée à `docs/AUDIT.md`) ; jamais
  corrigé en passant ni contourné pour cocher une case.
- **Pas de code mort.** Le code rendu inutile par le ticket est supprimé dans le ticket, composant
  remplacé compris (hors code 24p différé). Si une contrainte semble imposer de le garder, demander.
- **Déplacer = déplacer.** « Déplacer X dans Y » garde la logique, les noms et les dépendances tels
  quels ; importer l'existant plutôt qu'inventer un nouveau contrat.
- **« Comme sur <autre écran> »** ne justifie jamais de copier un design sans vérifier qu'il colle
  aux concepts de ce code.
- **Stats : 12p d'abord.** Nouvelle stat = **12p uniquement** (`teamOpponent.size == 1`) ; le
  support 24p existant reste intact, toute extension 24p relève d'un ticket dédié.
