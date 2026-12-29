# A12 — Catalogue de versions et wrapper Gradle

Dossiers : `gradle/`.
Chemins depuis la racine du dépôt ; code Kotlin relatif à `app/src/main/java/fr/harmoniamk/statsmkworld/`, ressources à `app/src/main/`.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Source unique des versions de bibliothèques et de plugins du projet (`libs.versions.toml`).
Fixe la version de Gradle et l'empreinte de sa distribution (wrapper).
Aucun code applicatif ; tout le module `:app` en dépend à la compilation.

## Fonctionnalités

Aucune visible par l'utilisateur. Capacités de build :
- versions centralisées, accès typé `libs.…` et `libs.plugins.…` ;
- versions Compose et Firebase fixées par leur BOM ;
- build reproductible du point de vue de Gradle : distribution contrôlée par SHA-256.

## Éléments clés

- `[versions]` : 30 clés, toutes référencées au moins une fois.
- `[libraries]` : tous les alias sont utilisés dans `app/build.gradle.kts`.
- `[plugins]` : 9 plugins, déclarés `apply false` à la racine puis appliqués par alias dans `:app`.
- Outillage : Gradle 9.4.1, AGP 9.2.1, Kotlin 2.3.21, KSP 2.3.9, plugin Protobuf 0.10.0.
- BOM : Compose 2026.06.00, Firebase 34.15.0.
- `google-protobuf-protoc` : compilateur `protoc`, sur la même version que le runtime (`protobufKotlinLite`).
- `gradle-wrapper.properties` : distribution `bin`, `distributionSha256Sum`, `validateDistributionUrl=true`.

## Dépendances et flux

- Utilise : Google Maven, Maven Central, Gradle Plugin Portal (dépôts dans `settings.gradle.kts`), `services.gradle.org`.
- Utilisé par : `build.gradle.kts` (plugins), `app/build.gradle.kts` (plugins, dépendances, artefact `protoc`).
- Flux : `gradlew` → wrapper → distribution Gradle vérifiée → catalogue → plugins et dépendances de `:app`.
- Familles tirées : AndroidX (Activity, Lifecycle, Navigation, Room, DataStore, WorkManager, Splashscreen, AppCompat), Compose Material 2 et 3, Hilt, Retrofit / OkHttp / Moshi, Coil 3, Lottie, Protobuf Lite, Firebase, ML Kit Translate.

## Données et intégrations

- Stockage : aucun ; Room, DataStore et Protobuf sont seulement versionnés ici.
- SDK externes : Firebase (Database, Auth, Remote Config, Crashlytics, Analytics, Functions), ML Kit Translate.
- Firebase Analytics n'est appelé nulle part dans le code Kotlin : collecte automatique du SDK.
- Secrets : aucun dans la zone. Ils viennent de `local.properties`, lu par `app/build.gradle.kts:15-18`.
