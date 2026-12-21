---
name: ticket-workflow
description: "Traiter tout ticket via le skill `ticket` (branche dédiée, dev → review → boucle → doc → PR ready). Ordre strict des agents, boucle de correction max 2 itérations, reprise sur branche existante."
paths: []
---

# Ticket workflow (rule globale)

## Obligation de passer par le skill `ticket`

- Tout ticket (numéro, issue collée, « fais le ticket #42 ») **doit** être traité via le skill `ticket`.
- Traitement direct **interdit** sauf demande explicite de l'utilisateur (« fais-le directement »).

## Ordre strict des agents (orchestré par `ticket-runner`)

1. **dev** — implémentation (mode implementation) ou correction (mode fix). Ne commite pas, ne pousse pas.
2. **reviewer** — exécute le skill `review` (diff trois-points vs base, rules avec `paths:`). Retourne findings + `Docs due:`.
3. **Boucle de correction** — si 🔴 ou 🟠 **dans le scope du ticket** :
   - dev (fix mode, tous les findings in-scope) → reviewer (re-review : itération + fichiers touchés).
   - Max 2 itérations (`review.maxFixIterations`).
   - RAS → **converged**.
   - 🔵 only → **converged** ; un passage dev sur les 🔵 sans re-review (`fixInScopeImprovements: true`).
   - 🔴/🟠 restants après 2 itérations → **capped**.
4. **doc-updater** — **obligatoire si `docs.enabled`**. Met à jour TECHNICAL.md, FUNCTIONAL.md, AUDIT.md et le cahier de tests (`docs/recette/`, html regénéré) selon `Docs due:`. Si docs dues et rien mis à jour → **bloque la livraison**.
5. **Finalize** — un commit, push, PR **ready** (pas `--draft`). Corps PR assemblé par le runner (Description, Review, Documentation, Tickets proposés). Le fichier `commit_<n>.md` est supprimé dès le commit fait (`pipeline.py finalize`) : jamais laissé dans l'arbre.

## Prérequis

- Avant tout ticket, vérifier que les prérequis cités dans l'issue sont résolus (fermés / PR fusionnée) ; sinon stop et prévenir.

## Reprise (ticket déjà traité)

- Branche `<n>_*` existante → mode reprise.
- Correction sur la branche existante, re-review du **seul delta**, doc seulement si un document dû est touché.
- **Amend** du commit unique, `git push --force-with-lease`, maj corps PR existant (`gh pr edit --body`).
- Jamais de rejeu complet, jamais de second commit, jamais de seconde PR.

## Garde-fous

- Branche d'intégration (`master`) protégée : hook `PreToolUse` bloque `Edit|Write|MultiEdit` sur le code source.
- Actions irréversibles/sortantes (`gh pr merge`, création issues hors `Suggestion`) en `permissions.ask` ou refusées.
- `gh pr create`, `gh pr edit`, `git push` branche ticket autorisés.