---
name: ui-strings
description: Chaînes : toute chaîne affichée via R.string, clé ajoutée dans values/ (anglais) et values-fr/ (français), aucun libellé en dur hors écran debug.
paths:
  - "app/src/main/res/values/strings.xml"
  - "app/src/main/res/values-fr/strings.xml"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/ui/**"
  - "app/src/main/res/layout/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/worker/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/extension/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/repository/**"
---

# Chaînes utilisateur : ressources bilingues, pas de libellé en dur

- Toute chaîne affichée passe par une ressource `R.string` (`stringResource` dans un composable,
  id + arguments exposés par le VM, cf. `viewmodel.md`).
- Ajouter chaque nouvelle string dans les deux fichiers, avec la même clé :
  `res/values/strings.xml` en **anglais** (défaut) et `res/values-fr/strings.xml` en **français**.
- Un texte formaté (pourcentage, nombre) arrive déjà formaté en argument `%1$s`.
- Pas de libellé utilisateur en dur dans un composable, un VM, une extension, un repository ou un
  worker (notifications comprises).
- Gabarit XML (`res/layout/`) : libellés via `@string/`, valeurs d'exemple en `tools:text`.
- Une clé devenue inutilisée est retirée des deux fichiers.
- Un modèle expose un id ou un enum, jamais un libellé affiché (ni comparé).
- Jargon conservé en anglais dans `values-fr/` : War, Shocks, Winrate, Roster, Momentum, Top / Flop,
  Intermission. « Allié » se traduit.
- **Exception** : l'écran debug (`screen/debug/DebugScreen.kt`, `DebugViewModel.kt`) et
  `DiagnosticRepository` (consommateur unique : Debug) peuvent garder leurs libellés et toasts en
  dur ; l'exemption ne vaut que pour les libellés, pas pour les autres rules.
