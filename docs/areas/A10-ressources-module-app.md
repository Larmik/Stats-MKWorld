# A10 — Ressources, manifeste et build de l'app

Dossiers : `app/src/main/res/`, fichiers directs de `app/src/main/` et de `app/`.
Chemins depuis la racine du dépôt ; code Kotlin relatif à `app/src/main/java/fr/harmoniamk/statsmkworld/`, ressources à `app/src/main/`.
Constats de la zone : [review-initiale.md](../review-initiale.md).

## Rôle

Porte tout ce qui n'est pas du Kotlin dans l'APK : chaînes bilingues, images des circuits, icônes, polices, animations, gabarit du tab classique, thème et splash.
Déclare l'identité de l'app (id, version, variantes, signature), ses composants système (activité, App Links, FileProvider, WorkManager) et ses permissions.
Fixe les règles R8 qui protègent les modèles lus par réflexion en release.

## Fonctionnalités

- Interface en anglais (défaut) et en français : 554 entrées en anglais, 553 en français (seule `app_name`, non traduisible, manque côté français). `localeFilters` = `en`, `fr`.
- 48 circuits illustrés : nom, vignette et fond de tab (`model/local/Maps.kt:9-56`) ; les variantes « 2 » reprennent le fond du circuit d'origine, les circuits rétro numérotés réutilisent leur vignette comme fond.
- Tab classique en image : gabarit à deux équipes, 9 lignes joueur par équipe, ligne de pénalité, couronne et médailles.
- Inscription illustrée par 6 animations Lottie ; splash à l'icône de l'app ; icône adaptative (sans calque monochrome).
- Rang des joueurs du tab en ordinal de la langue (motif ICU `pdf_rank`, langue `pdf_rank_locale`).
- Ouverture de `https://statsmkworld.com` par l'app (retour Discord), partage du tab par FileProvider avant Android 10.
- Explications des indicateurs de stats (`info_*`), affichées par les boutons ⓘ.

## Éléments clés

- `res/values/strings.xml`, `res/values-fr/strings.xml` : toutes les chaînes, pluriels compris.
- `res/drawable-nodpi/` : 91 WebP (vignettes d'environ 420 px, fonds de tab de 525 à 700 px, logos de tournois, médailles, repli de logo).
- `res/drawable/` : 16 icônes vectorielles 24 dp et l'inset du calque d'avant-plan de l'icône.
- `res/layout/tab_pdf.xml`, `tab_player_row.xml` : gabarit du tab, peuplé par `repository/render/TabRenderer.kt`.
- `res/font/` : Bungee, Nunito (4 graisses), Urbanist, mkworld ; exposées par `ui/Resources.kt:49-82`.
- `res/raw/` : 6 animations, utilisées par `screen/signup/TutorialItem.kt`.
- `res/values/themes.xml` : `SplashScreen` puis `AppTheme` (AppCompat DayNight sans barre).
- `res/xml/` : `remote_config_defaults.xml`, `provider_paths.xml`, `data_extraction_rules.xml`.
- `AndroidManifest.xml` : `MainActivity` (`singleTask`, exportée), FileProvider, retrait de l'initialiseur WorkManager et des 3 permissions publicitaires.
- `app/build.gradle.kts` : variantes `release` (R8, réduction des ressources, signature) et `debug` (suffixe `.debug`), KSP, protobuf lite.
- `app/proguard-rules.pro` : `-dontoptimize`, conservation de `model.{firebase,local,network}.**`, adaptateurs Moshi, protobuf, Parcelable, Retrofit.

## Dépendances et flux

- Ressources → `ui/`, `screen/`, `worker/`, `repository/` et `model/local/` par `R.*` ; aucune ressource inutilisée (chaînes, drawables, polices, animations, layouts vérifiés par script).
- `WarDetails.tabBackground` choisit le fond (repli `rsl`), `TabRenderer` gonfle `tab_pdf`, `PDFRepository` écrit l'image, le FileProvider la partage.
- `RemoteConfigRepository` pose `remote_config_defaults.xml` comme valeurs par défaut.
- Bibliothèques : versions dans `gradle/libs.versions.toml`, toutes appelées par alias ; aucun alias de bibliothèque inutilisé (vérifié par script).
- `libs.material` n'apporte que l'attribut `colorSecondary` du thème et, par transitivité, `ConstraintLayout` (`app/build.gradle.kts:92`).

## Données et intégrations

- Remote Config par défaut : `minimumVersion` = 16 (inférieur au `versionCode` 27), `debug_player_id` vide.
- FileProvider : `cache-path` `tabs/` uniquement, autorité `${applicationId}.provider`.
- Sauvegarde : `allowBackup="false"` et exclusion totale du transfert d'appareil à appareil.
- Permission déclarée : `POST_NOTIFICATIONS` ; les autres viennent des bibliothèques.
- Emplacements de configuration (sans valeur) : `local.properties` pour `DISCORD_API_CLIENT`, `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_PASSWORD`, `KEY_ALIAS` (`app/build.gradle.kts:15-18, 37, 44-50`) ; `app/google-services.json` et variante debug, non versionnés.
- SDK déclarés : Firebase (RTDB, Auth, Remote Config, Crashlytics, Analytics, Functions), ML Kit Translate, Coil, Lottie, Retrofit / OkHttp / Moshi, Room, DataStore, WorkManager, Hilt.
