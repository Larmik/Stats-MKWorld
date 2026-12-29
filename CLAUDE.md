# CLAUDE.md
Chargé à chaque tour : court. Détails : `.claude/rules/` (par chemin), `.claude/conventions/`
(à la demande), valeurs du projet : `.claude/project.json`.

## Projet

**Stats MKWorld** — app Android de suivi des *wars* (matchs d'équipe) de Mario Kart World :
saisie course par course, synchro Firebase temps réel, stats joueurs / équipes / circuits /
adversaires ; identité MKCentral, connexion Discord OAuth2. Kotlin, Compose (Material3),
MVVM + Hilt, Room, Retrofit, Firebase RTDB. `versionCode` bumpé à la main à la release.
Doc de référence, lue à la demande : `docs/TECHNICAL.md`, `docs/FUNCTIONAL.md`, `docs/AUDIT.md`.
## Layout

`app/src/main/java/fr/harmoniamk/statsmkworld/` : `screen/<feature>/` (Screen + ViewModel),
`ui/` (composants `MK*`), `repository/`, `datasource/`, `usecase/`, `database/` (Room),
`model/{firebase,local,network}`, `extension/` (`WarExtension.kt` = cœur des stats), `worker/` ;
hors package : `app/src/main/proto/`, `app/schemas/`, `functions/`, `database.rules.json`.

## Build

`python3 .claude/scripts/pipeline.py build --dir <dir>` (`./gradlew -q assembleDebug` et `check_rules.py`, log
dans `<dir>/tmp/build.log`). Sans `local.properties` le build passe (secrets vides) ; seul
l'emplacement du SDK bloque s'il n'est pas dans `ANDROID_HOME`.

## Toujours

- Répondre en **français**, concis : ni préambule ni récapitulatif de remplissage.
- Code, commentaires, doc en français ; commentaires courts, sans n° de ticket. Pas de tests.
- Jamais de secret en dur ni affiché ; nouveau secret → `.gitignore` + deny de `settings.json`.
- Shell : chemins absolus ou `git -C <dir>`, jamais `cd <dir> && …` ; Grep avant Read, par plage.
- **Pas de mémoire locale** : tout ce qui doit être retenu va dans la config versionnée
  (`conventions/knowledge.md`), jamais dans l'auto memory ni `CLAUDE.local.md`.

## Tickets & git

- Tout ticket (« fais le ticket #42 », issue collée) → skill **`ticket`** ; traitement direct
  seulement sur demande explicite, en le disant (`conventions/ticket-workflow.md`).
- Hors `/ticket` : aucun commit / push / PR sans demande explicite. Base `master` (ignorer `main`).
- Branche `<n>_<slug>`, un commit `#<n> <nom>`, PR « ready » (sans `--draft`), jamais de merge
  (`conventions/git.md`) ; périmètre des PR décidé par l'utilisateur. Issues : skill `issue`.
