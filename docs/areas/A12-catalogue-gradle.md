# A12 — Catalogue de versions et wrapper Gradle (`gradle/`)

Dossiers : `gradle/`.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Source unique des versions de dépendances et de plugins, consommée par `build.gradle.kts` et `app/build.gradle.kts`.
Fixe aussi la version de Gradle utilisée par `gradlew`.
Aucun code applicatif.

## Fonctionnalités

- Aucune visible par l'utilisateur.
- Build reproductible : versions fixes (ni plage ni `+`), Gradle 9.4.1 avec somme de contrôle.

## Éléments clés

- `[versions]` — 30 entrées, toutes référencées. Repères : AGP 9.2.1, Kotlin 2.3.21, KSP 2.3.9, BOM Compose 2026.06.00, BOM Firebase 34.15.0, Hilt 2.60, Room 2.8.4, Retrofit 3.0.0, OkHttp 5.4.0.
- `[libraries]` — tous les alias sont utilisés par `app/build.gradle.kts`. Artefacts Compose UI / Material et Firebase sans version : la BOM la fixe.
- `[plugins]` — 9 plugins, déclarés `apply false` à la racine et appliqués dans `app/`, tous par `alias(…)`.
- `protobufKotlinLite` — sert à la fois au runtime `protobuf-kotlin-lite` et au compilateur `protoc`, qui restent donc alignés.
- `gradle-wrapper.properties` — distribution `bin`, `distributionSha256Sum`, `validateDistributionUrl=true`.
- `gradle-wrapper.jar` — SHA-256 identique à celle publiée par Gradle pour 9.4.1 ; celle de la distribution aussi.

## Dépendances et flux

- `gradlew` → `gradle-wrapper.properties` → téléchargement et contrôle de Gradle → `settings.gradle.kts` (dépôts) → catalogue `libs` → `build.gradle.kts` puis `app/build.gradle.kts`.
- Utilisé par : la racine (A13) et `app/` (A10). `functions/` (A11) a son propre `package.json`, hors catalogue.
- Contrainte : `android.builtInKotlin=false` et `android.newDsl=false` (`gradle.properties:25-26`) tant que `kotlin-android` est appliqué (AUDIT D1).

## Données et intégrations

- SDK tiers versionnés ici : Firebase (Database, Auth, Remote Config, Crashlytics, Analytics, Functions), ML Kit Translate, Retrofit / OkHttp / Moshi, Coil, Lottie.
- Dépôts : Google et Maven Central, plus le portail de plugins Gradle (`settings.gradle.kts:1-20`) ; distribution : `services.gradle.org`.
- Aucun secret ni configuration d'environnement dans la zone.
