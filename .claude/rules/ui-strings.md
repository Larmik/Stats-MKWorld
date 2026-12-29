---
name: ui-strings
description: "Chaînes : toute chaîne affichée via R.string, clé ajoutée dans values/ (anglais) et values-fr/ (français), aucun libellé en dur, plurals, tutoiement."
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
  Intermission, Bot, Tops / Bottoms, Tab, line-up, baggeur. « Allié » se traduit.
- Libellé compté : `<plurals>`, écran Debug compris, avec le nombre réellement affiché (pas la taille
  de la fenêtre). L'app tutoie.
- Un mois ou un jour en toutes lettres suit la langue des textes (`app_language`), pas
  `Locale.getDefault()`.
- Arguments toujours positionnels (`%1$s`, `%2$d`) ; apostrophe `\'` dans les deux fichiers.
- En anglais : *race* pour une course, *track* pour un circuit, *shocks* pour les éclairs ; ni
  *map* ni *lightning*.
- Date affichée : `dd/MM/yyyy` ; mois en lettres admis pour un en-tête de groupe ou la date longue d'une fiche.
- L'explication `info_*` décrit la période et la vue affichées ; la relire quand le calcul change.
- Attente et champ de recherche : « … », pas « ... ».
