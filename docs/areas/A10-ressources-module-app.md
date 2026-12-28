# A10 — Ressources, manifeste et build du module

Dossiers : `app/src/main/res/`, `app/src/main/`, `app/`.
Chemins depuis la racine du dépôt ; `res/` = `app/src/main/res/` ; fichiers Kotlin relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/`.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Tout ce que l'app embarque hors Kotlin : textes FR / EN, images des circuits, icônes, polices, animations, gabarit du tab classique, thème de démarrage.
Le manifeste déclare l'activité unique, le retour OAuth, le partage de fichiers et la permission de notification.
`app/build.gradle.kts` et `app/proguard-rules.pro` fixent versions, variantes, signature, dépendances et règles R8.

## Fonctionnalités

- App bilingue : anglais par défaut, français ; 602 lignes par fichier, mêmes clés (seul écart : `app_name`, `translatable="false"`), mêmes arguments de format.
- Libellés accordés par `<plurals>` (wars, courses, séries, rangs) ; rang ordinal du tab par motif ICU (`pdf_rank`, `pdf_rank_locale`).
- 16 explications d'indicateurs (`info_*`) derrière les boutons ⓘ.
- Visuels des circuits (vignette et fond de tab), logos des 4 tournois, médailles, icônes vectorielles.
- Tab classique : gabarit `res/layout/tab_pdf.xml`, 9 lignes par équipe et une ligne de pénalité.
- Splash, icône adaptative, app debug installable à côté de la release (`.debug`, « Stats MKWorld (Dev) »).
- Retour OAuth par App Link `https://statsmkworld.com` ; partage du tab par `FileProvider`.

## Éléments clés

- `app/build.gradle.kts` — compile / target 37, min 28, `versionCode` 27, `versionName` 4.1.1, variantes, signature, dépendances, `protoc` selon l'OS.
- `app/proguard-rules.pro` — keep des modèles `firebase` / `local` / `network` (`.**`), adapters Moshi, Protobuf, Retrofit ; `-dontoptimize`.
- `app/src/main/AndroidManifest.xml` — `MainActivity`, App Link vérifié, `FileProvider`, retrait de `WorkManagerInitializer`.
- `res/values/strings.xml`, `res/values-fr/strings.xml` — tous les textes, outils Debug compris.
- `res/values/themes.xml`, `res/values/colors.xml` — `SplashScreen` puis `AppTheme` (AppCompat DayNight), couleurs du tab.
- `res/layout/tab_pdf.xml` — seule vue XML, 1 275 lignes.
- `res/xml/remote_config_defaults.xml` — `minimumVersion` 16, `debug_player_id` vide.
- `res/xml/provider_paths.xml` — `cache/tabs/` seulement.
- `res/drawable-nodpi/` (WebP), `res/drawable/` (vecteurs), `res/raw/` (6 Lottie), `res/font/` (7 polices, 713 Ko), `res/mipmap-*`.

## Dépendances et flux

- Utilisé par : tous les écrans (`R.string`, `R.drawable`), `Maps` et `Tournament` (visuels), `TabRenderer` (`tab_pdf`, `pdf_rank`), `RemoteConfigRepository` (défauts), `MainActivity` (splash, retour OAuth).
- Versions des bibliothèques : `gradle/libs.versions.toml`, Compose et Firebase par BOM.
- `local.properties` → `BuildConfig` (Discord) et signature ; `applicationId` → autorité du `FileProvider`.
- Remote Config `minimumVersion` comparé à `BuildConfig.VERSION_CODE` : le défaut embarqué (16) ne bloque pas la version 27.

## Données et intégrations

- Emplacements de configuration et de secrets (jamais les valeurs) : `local.properties` (`DISCORD_API_CLIENT`, `DISCORD_API_SECRET`, `KEYSTORE_*`, `KEY_*`), `app/google-services.json` et `app/src/debug/google-services.json`, keystore au chemin configuré.
- SDK : Firebase (RTDB, Auth, Remote Config, Crashlytics, Analytics), ML Kit Translate, Retrofit / OkHttp / Moshi, Room, DataStore, Protobuf Lite, WorkManager, Lottie, Coil.
- `allowBackup="false"` ; `res/xml/data_extraction_rules.xml` exclut tout du transfert d'appareil à appareil.
- Permission déclarée : `POST_NOTIFICATIONS` ; l'accès réseau vient des manifestes des bibliothèques.
