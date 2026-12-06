# A16 — Fichiers racine (`./`)

Synthèse descriptive issue de la revue initiale (2026-12) ; constats dans `docs/review-initiale.md`.

## Rôle

Configuration racine du build Gradle multi-module (un seul module `:app`), propriétés JVM/AGP,
exclusions git, et instructions projet chargées à chaque tour par Claude Code (`CLAUDE.md`).
Aucun code applicatif.

## Fonctionnalités

- Aucune fonctionnalité utilisateur ; conditionne la compilation de l'app (plugins, dépôts, flags AGP).
- `CLAUDE.md` : contrat de travail de l'agent (langue, layout, build, workflow tickets/git).
- `.gitignore` : protection des secrets (local.properties, google-services.json, keystores) et des
  artefacts (APK/AAB, `tmp/`, mémoire Claude locale).

## Éléments clés

- `settings.gradle.kts` : `pluginManagement` (google filtré par groupes, mavenCentral, plugin portal), `rootProject.name = "Stats MKWorld"`, `include(":app")`.
- `build.gradle.kts` : plugins déclarés `apply false` (AGP, Kotlin, google-services, KSP, protobuf, Crashlytics, parcelize, compose compiler) + `buildscript` classpath (AGP, Kotlin, Hilt, protobuf) + `allprojects.repositories` (google, mavenCentral, jitpack).
- `gradle.properties` : `-Xmx2048m`, AndroidX, R non transitif, et une série de flags de compatibilité AGP 9 (opt-out des nouveaux comportements).
- `.gitignore` : modèle Android Studio + secrets + builds release + `.claude/settings.local.json`, `.claude/memory/`, `tmp/`.
- `CLAUDE.md` : 40 lignes (budget max de `_rule-authoring.md` atteint pile).

## Dépendances et flux

- Utilise : catalogue `gradle/libs.versions.toml` (A15) pour la plupart des plugins/classpath ;
  `jitpack.io` pour une seule dépendance (`MPAndroidChart`, `app/build.gradle.kts:167`).
- Utilisé par : `app/build.gradle.kts` (A13), qui réapplique les plugins (dont `com.google.protobuf`
  avec version en dur, `app/build.gradle.kts:10`, et Hilt via l'id `dagger.hilt.android.plugin`
  résolu par le classpath `buildscript`).
- `CLAUDE.md` renvoie à `.claude/rules/`, `.claude/conventions/`, `.claude/project.json`, `docs/*.md`,
  et au script `.claude/scripts/pipeline.py build`.

## Données et intégrations

- Dépôts réseau de build : Google Maven, Maven Central, Gradle Plugin Portal, JitPack (non filtré).
- Secrets (emplacements) : `local.properties` (racine, ignoré), `google-services.json` (ignoré
  partout), `*.jks` / `*.keystore` (ignorés) ; doublés par des `deny` Read dans `.claude/settings.json`.
- Aucun secret présent dans les fichiers de la zone ; aucun fichier secret suivi par git (vérifié).
