# A10 — Racine du dépôt : build Gradle, règles RTDB, CLAUDE.md

Dossiers : fichiers de la racine.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Point d'entrée du build Gradle : un seul module (`:app`), plugins, dépôts de dépendances, options AGP.
Porte les règles de sécurité versionnées de la Firebase Realtime Database.
Fixe aussi ce qui n'est jamais versionné (`.gitignore`) et les consignes chargées par Claude Code (`CLAUDE.md`).

## Fonctionnalités

- Aucune fonction visible à l'écran.
- Contrôle d'accès à la base : toute lecture ou écriture exige une authentification, anonyme comprise ; aucune distinction d'équipe ni de rôle (`database.rules.json:3-32`).
- Build : `./gradlew`, JVM à 2 Go, comportements AGP 8 conservés sous AGP 9 (`gradle.properties:9,24-37`).

## Éléments clés

- `settings.gradle.kts` : projet « Stats MKWorld », module `:app`, dépôts `google()` et `mavenCentral()` ; aucun dépôt tiers.
- `build.gradle.kts` : 9 plugins déclarés par alias du catalogue, `apply false`.
- `gradle.properties` : AndroidX, `nonTransitiveRClass`, opt-out AGP 9 commentés (R8 tolérant, `builtInKotlin=false`, `newDsl=false`).
- `database.rules.json` : `auth != null` à la racine et sur 7 nœuds (`currentWars`, `wars`, `users`, `newAllies`, `seasons`, `tags`, `debug`).
- `firebase.json` : déclare ce fichier de règles, rien d'autre.
- `gradlew`, `gradlew.bat` : lancement du wrapper (Gradle 9.4.1, somme SHA-256 vérifiée, `gradle/wrapper/gradle-wrapper.properties`).
- `.gitignore` : secrets, keystores, APK / AAB, caches, `tmp/`, `graphify-out/`, fichiers de recette générés.
- `CLAUDE.md` : 40 lignes, au plafond de `_rule-authoring.md`.

## Dépendances et flux

- `settings.gradle.kts` → `build.gradle.kts` → `app/build.gradle.kts` (A09), versions dans `gradle/libs.versions.toml`.
- `FirebaseRepository` lit et écrit `users`, `newAllies`, `wars`, `seasons`, `currentWars`, `tags` ; aucun appel à `debug`. L'auth anonyme vient de `MainViewModel.kt:44` et `LoginUseCase.kt:42`.
- Les droits Leader / Admin / Membre ne sont appliqués que dans l'app : les règles ne les connaissent pas.
- WarOverlay et LariisBot utilisent la même base (selon `docs/TECHNICAL.md`) : à prendre en compte avant tout durcissement.
- Déploiement des règles : manuel, par la CLI Firebase ; aucune CI.

## Données et intégrations

- Service : Firebase Realtime Database (règles seulement).
- Emplacements de config et secrets, non ouverts et ignorés par git : `local.properties`, `app/google-services.json`, `app/src/debug/google-services.json`, keystore désigné par `KEYSTORE_PATH`. Aucun de ces fichiers n'est suivi.
- Aucun secret dans les fichiers de la zone.
