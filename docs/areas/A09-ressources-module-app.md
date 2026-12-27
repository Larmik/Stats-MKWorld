# A09 — Ressources, manifeste et module app

Dossiers : `app/src/main/res/`, `app/src/main/AndroidManifest.xml`, fichiers de `app/`.
Préfixe `res/` = `app/src/main/res/`.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Configuration du module Android (identité, variantes, signature, R8, dépendances), manifeste et ressources embarquées.
Porte tous les textes FR / EN, les images de circuits, les polices, les animations d'onboarding et le gabarit du Tab classique.
Fournit aussi les valeurs Remote Config par défaut et les chemins du FileProvider.

## Fonctionnalités

- **Bilingue** : anglais par défaut, français ; 555 clés, dont 554 traduites (`app_name` non traduisible). Clés et arguments de format alignés, aucune clé inutilisée.
- **Circuits** : vignettes et fonds de Tab (`*_tab_bg`, `rsl` en repli) ; noms officiels dans les deux langues.
- **Tournois** : 4 logos en `res/drawable-nodpi/`.
- **Tab classique** : gabarit 9 joueurs + pénalité par équipe (`res/layout/tab_pdf.xml`).
- **Aides ⓘ** : textes `info_*` expliquant les indicateurs de stats.
- **Onboarding** : 6 animations Lottie (`res/raw/`).
- **Retour Discord** : App Link `https://statsmkworld.com` vers `MainActivity`.
- **Deux variantes installables côte à côte** : release et `.debug`, « Stats MKWorld (Dev) ».

## Éléments clés

- `app/build.gradle.kts` : SDK 28 / 37 / 37, version 4.1.1 (27), signature, `BuildConfig`, dépendances, `protoc` selon l'OS.
- `app/proguard-rules.pro` : conserve `model.firebase`, `model.local`, `model.network` en `.**`, adapters Moshi, Protobuf, DataStore, Retrofit ; `-dontoptimize`.
- `AndroidManifest.xml` : 1 permission, 1 activité exportée, FileProvider, initialiseur WorkManager retiré (Hilt s'en charge).
- `res/values/strings.xml`, `res/values-fr/strings.xml` : textes. `res/values/themes.xml` : splash et thème AppCompat ; le design-system réel est dans `ui/Resources.kt`.
- `res/font/` : Bungee, Nunito (4), Urbanist, mkworld (positions).
- `res/xml/remote_config_defaults.xml` : `minimumVersion` = 16, `debug_player_id` vide.
- `res/xml/provider_paths.xml` : cache `tabs/` uniquement.

## Dépendances et flux

- `Maps` et `Tournament` (A02) référencent libellés et images ; les écrans et cellules les affichent par `painterResource`.
- `EditTabViewModel` → `PDFRepository` → `TabRenderer` → `tab_pdf.xml` → JPEG (Pictures dès Android 10, cache avant) → partage. `LorenziRepository` lit les mêmes fonds sans mise à l'échelle.
- `local.properties` → Gradle → `BuildConfig.DISCORD_API_*` → `DiscordApi`, `DiscordDataSource`.
- `RemoteConfigRepository` charge les défauts XML ; `MainViewModel` compare `minimumVersion` au `versionCode`.
- Catalogue de versions et `gradle.properties` : zone A10.

## Données et intégrations

- Services branchés par le module : Firebase (RTDB, Auth, Remote Config, Crashlytics, Analytics), ML Kit Translate, Room (schémas exportés dans `app/schemas/`), WorkManager.
- Secrets et config (emplacements seuls) : `local.properties` (Discord, keystore), `app/google-services.json`, `app/src/debug/google-services.json` ; tous ignorés par Git.
- `allowBackup="false"` : aucune sauvegarde Android des données.
- Poids : environ 19 Mo de PNG, les images de circuits étant dans `res/drawable-nodpi/`.
