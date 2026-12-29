---
name: build-release-securite
description: "Release : modèles réflexifs couverts par -keep .** dans proguard, validation sur assembleRelease, aucun secret serveur dans l'APK, allowBackup=false, FileProvider restreint, règles RTDB par nœud, state et PKCE OAuth."
paths:
  - "app/build.gradle.kts"
  - "app/proguard-rules.pro"
  - "database.rules.json"
  - "firebase.json"
  - "app/src/main/AndroidManifest.xml"
  - "app/src/main/res/xml/provider_paths.xml"
  - "app/src/main/res/xml/data_extraction_rules.xml"
  - "app/src/main/res/xml/remote_config_defaults.xml"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/model/network/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/model/firebase/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/model/local/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/database/converters/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/serializers/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/datasource/network/DiscordDataSource.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/repository/DataStoreRepository.kt"
---

# Build release : R8 et données sensibles

## R8 et modèles désérialisés par réflexion

Le release minifie (`isMinifyEnabled = true`), pas le debug : un modèle mal protégé marche en
debug et crashe en release (`JsonDataException`, NPE, adapter introuvable).

- Périmètre : tout modèle (dé)sérialisé par réflexion. Ça couvre `model.network` (Moshi/Retrofit),
  `model.firebase` (`getValue` RTDB), `model.local` (modèles convertis par Moshi,
  ex. `RosterInfo`) et les messages Protobuf.
- Dans `proguard-rules.pro` :
  - utiliser `.**`, jamais `.*` (`model.network.*` ne couvre pas `model.network.mkcentral`) ;
  - `-keep class <package>.** { *; }` (classe + membres), pas seulement `-keepclassmembers` ;
  - garder les adapters Moshi générés : `-keep class **JsonAdapter { <init>(...); <fields>; }` ;
  - garder constructeurs et champs des `@JsonClass` ;
  - un DTO sans `@JsonClass(generateAdapter = true)` passe par réflexion et doit être couvert par
    un `-keep` de package.
- Nouveau package de modèles → ajouter son `-keep … .**`.
- Rester ciblé : ne jamais désactiver la minification.
- Commentaires de `proguard-rules.pro`, `build.gradle.kts` et des XML : code actuel, pas d'historique.
- Valider toute modif R8 ou DTO sur un vrai `./gradlew assembleRelease` + vérification du flux sur
  appareil (`compileDebugKotlin` ne lance pas R8).

## Version

- Montée de `targetSdk` : relire d'abord les changements de comportement de la plateforme.
- `versionCode` / `versionName` (`app/build.gradle.kts`) se bumpent à la main à la release ; un
  `minimumVersion` Remote Config supérieur au `versionCode` bloque l'app (écran « mise à jour
  requise ») : garder les deux cohérents.
- Le défaut local de `minimumVersion` (`remote_config_defaults.xml`) reste ≤ `versionCode`.

## Secrets et sauvegarde

- Aucun secret serveur dans l'APK : un `buildConfigField` ou une ressource se lit par
  décompilation. Seuls des identifiants publics (client id) sont embarqués ; un client secret relève
  d'un backend. Cf. audit A4.
- `allowBackup="false"` **et** `dataExtractionRules` excluant tout en `device-transfer` : le premier
  ne couvre pas le transfert d'appareil à appareil depuis Android 12.
- OAuth : `state` émis et vérifié au retour, `code_challenge` (PKCE) à l'autorisation et à
  l'échange.
- Ajout ou montée d'un SDK : relire les permissions du manifeste release fusionné ; retirer par
  `tools:node="remove"` celles qui ne servent pas.
- FileProvider (`provider_paths.xml`) : exposer uniquement les sous-répertoires partagés, jamais
  `path="."`, `"/"` ni `filesDir`.
- Ne jamais lire ni afficher `local.properties`, `google-services.json` ni un keystore.

## Règles RTDB (`database.rules.json`)

- Tout nouveau nœud RTDB a sa règle ; aucun accès accordé à la racine (il annule les règles des
  nœuds), seule exception `.read` racine tant que `minimumVersion` admet 4.1.x (écouteur racine), à
  retirer ensuite ; un droit affiché dans l'app est aussi
  appliqué par les règles, dette en cours : audit A2, #267 (auth anonyme sans lien d'équipe).
- `.write` posé au niveau le plus fin que l'app écrit.
- Tout nœud écrit porte un `.validate` de sa forme minimale, confronté aux builds encore admis ; nœud liste :
  `.validate` sur le conteneur (`newData.hasChildren()`) en plus de `$index`.
- Toute modification est confrontée à l'app, aux versions encore admises par `minimumVersion`, à
  WarOverlay et à LariisBot, et rejoue les corps REST du pôle 23 du cahier.
- `firebase deploy` toujours avec `--project <id>` ; `.firebaserc` jamais suivi.
