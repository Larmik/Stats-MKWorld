# A13 — Configuration du module app (Gradle, manifeste, R8, ressources XML, traductions FR)

Synthèse descriptive issue de la revue initiale (2026-12) ; constats dans `docs/review-initiale.md`.

## Rôle

Décrit comment le module `app` est construit, signé, minifié et déclaré au système Android.
Porte les points d'entrée système (activité, App Links, FileProvider, init WorkManager), la politique de sauvegarde,
les valeurs par défaut Remote Config et la traduction française de toutes les chaînes.

## Fonctionnalités

- Lancement de l'app (`MainActivity`, thème `SplashScreen`) et ouverture des liens `http(s)://statsmkworld.com` (App Links auto-vérifiés) — retour OAuth Discord / liens partagés (`AndroidManifest.xml:22-40`).
- Notifications (permission `POST_NOTIFICATIONS`) ; écriture d'images/PDF de tab en stockage public sur API ≤ 28/32 (`AndroidManifest.xml:5-9`).
- Partage de fichiers (tab PDF/JPEG/PNG) via `FileProvider` `${applicationId}.provider` (`AndroidManifest.xml:42-50`, `provider_paths.xml`), utilisé par `PDFRepository.kt:115`.
- Initialisation WorkManager à la demande (initializer par défaut retiré → `Configuration.Provider` Hilt côté `MainApplication`) (`AndroidManifest.xml:52-62`).
- Blocage « mise à jour requise » : défaut Remote Config `minimumVersion = 16` (`remote_config_defaults.xml:3-6`), chargé par `RemoteConfigRepository.kt:33`.
- Deux variantes : release (« Stats MKWorld », R8, signée) et debug (`.debug`, « Stats MKWorld (Dev) », `IS_DEBUG = true`) (`build.gradle.kts:50-71`).
- Interface bilingue : 515 lignes de chaînes FR, clés identiques à `values/strings.xml` (parité vérifiée, formats `%n$` cohérents) ; noms FR officiels des circuits.

## Éléments clés

- `app/build.gradle.kts` — plugins (AGP, Kotlin, KSP, Hilt, Compose, google-services, protobuf 0.10.0, Crashlytics, parcelize), SDK, version, `BuildConfig`, signature, dépendances, génération protobuf lite.
- `app/proguard-rules.pro` — keeps R8 : modèles `model.firebase/local/network.**`, adapters Moshi, protobuf, DataStore, Retrofit ; beaucoup de règles héritées de templates.
- `AndroidManifest.xml` — permissions, application `.application.MainApplication`, activité unique, 2 providers.
- `res/xml/provider_paths.xml` — racines exposables par le FileProvider (`external-path .`, `files-path /`).
- `res/xml/backup_rules.xml`, `data_extraction_rules.xml` — gabarits Android Studio vides (aucune inclusion/exclusion).
- `res/xml/remote_config_defaults.xml` — défaut unique `minimumVersion`.
- `res/values-fr/strings.xml` — traduction FR de toutes les chaînes.
- `res/values-night/themes.xml` — fichier vide (aucun thème nuit défini).
- `app/.gitignore` — ignore `/build`.

## Dépendances et flux

- Utilise : catalogue `gradle/libs.versions.toml` (`libs.*`), dépôt JitPack (`build.gradle.kts` racine:18) pour MPAndroidChart, `local.properties` à la racine (lu à la configuration, `build.gradle.kts:15-18`), `app/google-services.json` (plugin google-services).
- Produit : `BuildConfig.{DISCORD_API_SECRET, DISCORD_API_CLIENT, IS_DEBUG}` consommés par la couche réseau Discord et l'écran debug ; classes protobuf lite depuis `app/src/main/proto/` ; schémas Room exportés dans `app/schemas/` (`ksp room.schemaLocation`).
- Utilisé par : toute l'app (manifeste), `PDFRepository` (FileProvider, stockage externe), `RemoteConfigRepository` (défauts), `MainApplication` (WorkManager), toutes les UI (`R.string` FR).
- Bibliothèques déclarées : Compose BOM + Material3 (+ Material/Material2), Navigation, Hilt (+ work, navigation-compose), Firebase BOM (database, auth, config, crashlytics, analytics), ML Kit Translate, Retrofit/OkHttp/Moshi (codegen KSP), Room, WorkManager, DataStore (preferences + proto), protobuf-kotlin-lite, kotlinx-serialization, Lottie, Coil, splashscreen, MPAndroidChart 3.1.0, Jsoup 1.21.2.

## Données et intégrations

- Secrets (emplacements) : `local.properties` racine → `DISCORD_API_SECRET`, `DISCORD_API_CLIENT` (injectés dans `BuildConfig`), `KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_PASSWORD`, `KEY_ALIAS` (`build.gradle.kts:33-34, 43-46`) ; `app/google-services.json`.
- Sauvegarde Android : `allowBackup="true"`, règles vides → tout le stockage (Room `mk_db`, DataStore dont `access_token`, `.pb`) part en sauvegarde cloud / transfert.
- FileProvider : racine du stockage externe et racine de `filesDir` exposables par URI accordée.
- Remote Config : clé `minimumVersion`.
- Domaine App Links : `statsmkworld.com` (redirect OAuth Discord).
- SDK, Java et version de l'app : TECHNICAL.md § 1.
