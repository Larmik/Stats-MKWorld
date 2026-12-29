# A10 — Ressources, manifeste et build du module `app`

Dossiers : `app/src/main/res/`, `app/src/main/(fichiers directs)`, `app/(fichiers directs)`.
`res/` = `app/src/main/res/` ; code Kotlin relatif à `app/src/main/java/fr/harmoniamk/statsmkworld/`.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Porte tout ce que l'app embarque hors code Kotlin : textes FR / EN, images de circuits et de tournois, icônes, polices, animations, gabarit du tab classique.
Déclare l'app au système (manifeste, liens, partage de fichiers, exclusion de sauvegarde) et ses défauts Remote Config.
Définit le build du module : variantes debug / release, signature, R8, dépendances, génération Protobuf.

## Fonctionnalités

- **Bilingue** : anglais par défaut, français dans `values-fr/` ; 540 clés communes (plus `app_name`, non traduisible), mêmes arguments des deux côtés.
- **Pluriels** : `<plurals>` pour les libellés comptés, écran Debug compris ; ordinal du tab par motif ICU (`pdf_rank`, `pdf_rank_locale`).
- **Aide des indicateurs** : textes `info_*`, avec variantes joueur / équipe pour la régularité et l'amplitude.
- **Circuits** : 48 noms et 48 vignettes ; un fond de tab par circuit, celui d'origine servant aux variantes « 2 ».
- **Tab classique** : gabarit de 9 lignes par équipe, pénalités, médailles, rangs.
- **Inscription** : 6 animations Lottie. **Splash** : fond violet et icône de l'app, y compris sur Android 9 à 11.
- **Lien de retour Discord** `https://statsmkworld.com` ouvert par l'app ; partage d'image par FileProvider sur Android 9.
- **Debug installable à côté de la release** (suffixe `.debug`, libellé « Stats MKWorld (Dev) »).

## Éléments clés

- `res/values/strings.xml`, `res/values-fr/strings.xml` — tous les textes.
- `res/values/themes.xml` — `SplashScreen` (thème de l'application), puis `AppTheme` (AppCompat DayNight, `forceDark` coupé) ; `colors.xml` — 6 couleurs, dont 3 du tab.
- `res/layout/tab_pdf.xml` et `tab_player_row.xml` (ligne joueur incluse) — seuls gabarits XML, lus par `repository/render/TabRenderer`.
- `res/drawable/` — 16 icônes vectorielles et l'encart de l'icône adaptative ; `res/drawable-nodpi/` — 91 WebP (circuits, fonds, médailles, tournois).
- `res/font/` — Bungee, Nunito (4 graisses), Urbanist, MKWorld ; `res/raw/` — animations Lottie ; `res/mipmap-*` — icône adaptative, sans calque monochrome.
- `res/xml/remote_config_defaults.xml` — `minimumVersion` = 16, `debug_player_id` vide.
- `res/xml/provider_paths.xml` — `cacheDir/tabs/` seul ; `res/xml/data_extraction_rules.xml` — transfert d'appareil exclu en entier.
- `AndroidManifest.xml` — `MainActivity` (`singleTask`, App Link vérifié), FileProvider, initialiseur WorkManager retiré.
- `app/build.gradle.kts` — SDK 28 / 37 / 37, version 4.1.1 (27), signature lue dans `local.properties`, `protoc` selon l'OS.
- `app/proguard-rules.pro` — `-dontoptimize`, conservation des modèles `network` / `firebase` / `local`, Moshi, Protobuf, Retrofit.

## Dépendances et flux

- **Utilisé par** : tous les écrans et `ui/` (`R.string`, `R.drawable`), `ui/Resources.kt` (polices), `model/local/Maps` et `Tournament` (noms et images), `TutorialItem` (Lottie), `TabRenderer`, `PDFRepository` (FileProvider), `RemoteConfigRepository` (défauts), `extension/ContextExtension` (notification).
- **Utilise** : `gradle/libs.versions.toml` (versions), `local.properties` (identifiant Discord, signature), `google-services.json` par variante.
- **Langue** : ressource choisie par le système ; dates et nombres formatés avec `Locale.getDefault()`, donc dans la langue du téléphone même si les textes retombent en anglais.
- **Tab** : `WarDetails` → `TabRenderer` gonfle `tab_pdf` (`fontScale` = 1) → PDF → JPEG → MediaStore ou `cacheDir/tabs/`.
- **Build** : KSP (Hilt, Room, Moshi), `protoc` (Java lite), Crashlytics ; schémas Room exportés dans `app/schemas/`.

## Données et intégrations

- **Emplacements de secrets** (jamais les valeurs) : `local.properties` (`DISCORD_API_CLIENT`, `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_PASSWORD`, `KEY_ALIAS`), `app/google-services.json` et `app/src/debug/google-services.json`, tous ignorés par git. Seul l'identifiant public Discord entre dans l'APK par `buildConfigField`.
- **SDK** : Firebase (Database, Auth, Remote Config, Crashlytics, Analytics, Functions), ML Kit Translate, Retrofit / OkHttp / Moshi, Room, DataStore, WorkManager, Coil, Lottie.
- **Permissions** : `POST_NOTIFICATIONS` déclarée ; les SDK en ajoutent à la fusion (`INTERNET`, `RECEIVE_BOOT_COMPLETED`, `FOREGROUND_SERVICE`…) ; les permissions publicitaires (`AD_ID`, `ACCESS_ADSERVICES_AD_ID`, `ACCESS_ADSERVICES_ATTRIBUTION`) sont retirées.
- **Sauvegarde** : `allowBackup="false"` et transfert d'appareil exclu.
