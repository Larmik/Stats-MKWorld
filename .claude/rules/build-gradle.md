---
name: build-gradle
description: Gradle — versions dans [versions] du catalogue, plugins par alias, Compose via BOM, dépôt tiers filtré, opt-out AGP commenté, artefacts d'outils ignorés, pas d'Icons.Default sans material-icons.
paths:
  - "gradle/libs.versions.toml"
  - "build.gradle.kts"
  - "app/build.gradle.kts"
  - "settings.gradle.kts"
  - "gradle.properties"
  - "gradle/wrapper/gradle-wrapper.properties"
  - ".gitignore"
  - ".claude/settings.json"
  - "app/src/**/*.kt"
---

# Build Gradle et dépendances

- Toute version de dépendance / plugin dans `[versions]` de `gradle/libs.versions.toml`,
  référencée par `version.ref` ; plugins par `alias(libs.plugins.…)`.
- Artefacts Compose et Firebase sans version : leur BOM la fixe.
- Un alias par famille de versions (pas de doublon type `agp` / `gradle`, `kotlin` /
  `kotlinGradlePlugin`).
- Dépôt tiers (JitPack…) filtré par `content {}` sur les groupes qu'il sert.
- Flag d'opt-out AGP (`gradle.properties`) commenté avec sa raison.
- Artefacts d'outils ignorés par `.gitignore` (`.kotlin/`, logs, caches IDE), jamais suivis.
- Tout motif de secret figure à la fois dans `.gitignore` et dans le deny de `.claude/settings.json`.
- Une dépendance sans usage (ni import, ni effet à l'exécution ou à la génération) est retirée du
  module et du catalogue.
- Un artefact importé directement est déclaré au catalogue : ne pas compter sur la transitivité.
- Icônes Compose via `painterResource(id = R.drawable.…)` ; jamais `Icons.Default.*` tant que
  l'artefact material-icons n'est pas une dépendance déclarée (compile, mais crashe à l'exécution
  quand il n'est visible que transitivement).
- Wrapper : `distributionSha256Sum` mis à jour avec `distributionUrl` ; montée par
  `./gradlew wrapper`.
- Clé de `[versions]` = nom de la famille, pas d'un de ses artefacts ; alias en kebab-case.
- Générateur, plugin et runtime d'une même famille partagent la même clé de version.
- `localeFilters` limité aux langues de `res/` (`en`, `fr`).
