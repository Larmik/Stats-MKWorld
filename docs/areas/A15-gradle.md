# A15 — gradle/ (catalogue de versions + wrapper)

Synthèse descriptive issue de la revue initiale (2026-12) ; constats dans `docs/review-initiale.md`.

## Rôle

Source unique (en principe) des versions de dépendances et plugins du build, via le catalogue
Gradle `libs`, et épinglage de la distribution Gradle utilisée par `./gradlew`.
Aucun code applicatif : zone de configuration de build consommée par `build.gradle.kts`, `app/build.gradle.kts`.

## Fonctionnalités

Pas de fonctionnalité utilisateur directe ; elle fixe la pile technique qui les porte :
- UI : Compose (BOM 2026.06.00, Material3 1.4.0, Material2 `compose.material` pour `MKBottomSheet`), Navigation Compose, Coil 3, Lottie, splashscreen.
- Données : Room 2.8.4, DataStore (+ Protobuf lite 4.35.1), WorkManager 2.11.2.
- Réseau : Retrofit 3.0.0, OkHttp 5.4.0 (+ logging-interceptor), Moshi 1.15.2 (+ codegen KSP).
- Firebase (BOM 34.15.0) : RTDB, Auth, Remote Config, Crashlytics, Analytics.
- ML Kit Translate 17.0.3 (traduction embarquée).
- DI : Hilt 2.60 + androidx.hilt 1.3.0 (navigation-compose, work).

## Éléments clés

- `[versions]` (l.1-40) : 37 alias de version (AGP, Kotlin, KSP : valeurs dans TECHNICAL.md § 1).
- `[libraries]` (l.43-114) : ~65 coordonnées, dont `gradle`, `kotlin-gradle-plugin`, `hilt-android-gradle-plugin`, `protobuf-gradle-plugin` utilisées en `buildscript.classpath`.
- `[plugins]` (l.116-122) : android-application, kotlin-android, compose-compiler, parcelize, ksp, google-services.
- `gradle-wrapper.properties` : distribution Gradle 9.4.1-bin.

## Dépendances et flux

- Consommé par `build.gradle.kts` (racine : `plugins { alias(...) apply false }` + `buildscript { classpath(libs.…) }`) et `app/build.gradle.kts` (`alias(libs.plugins.…)`, `implementation(libs.…)`, `ksp(libs.…)`, `libs.google.protobuf.protoc.get()` pour l'artefact protoc par OS).
- Toutes les entrées `[libraries]` et `[plugins]` sont référencées (vérifié par grep des accesseurs `libs.*`) ; pas d'entrée morte.
- Plusieurs plugins échappent au catalogue : `com.google.protobuf` 0.10.0 et `com.google.firebase.crashlytics` 3.0.7 en dur dans les scripts, `dagger.hilt.android.plugin` et `com.google.gms.google-services` appliqués par `id(...)` via le classpath.

## Données et intégrations

- Dépôts résolus (dans `settings.gradle.kts`, hors zone) ; distribution téléchargée depuis `services.gradle.org`.
- Aucun secret dans la zone. Les secrets du build (`local.properties`, keystore) sont lus par `app/build.gradle.kts`, hors zone.
- SDK tiers déclarés : Firebase (Google), ML Kit, Coil, Lottie (Airbnb), Square (Retrofit/OkHttp/Moshi).
