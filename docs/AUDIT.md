# Audit technique — Stats MKWorld

> Revue du projet : sécurité, bugs/correctness, performance, duplication, best practices, tests/outillage, dette technique.
> Analyse statique de `app/src/main/java/fr/harmoniamk/statsmkworld/` et de la config du module ; décrit le code courant (version : [TECHNICAL.md § 1](TECHNICAL.md#1-vue-densemble)).
> Revue complète zone par zone (🔴/🟠/🔵, constats non repris ici) : [review-initiale.md](review-initiale.md). Ses constats R (🔴/🟠) et O y restent jusqu'à leur passage en issue.

**Légende de sévérité** : 🔴 Bloquant/critique · 🟠 Important · 🟡 Moyen · 🟢 Cosmétique/confort.
**Statut** : `[ ]` ouvert · `[~]` partiellement traité (le reste est décrit).

Conventions de maintenance (`.claude/conventions/documentation.md`) :

- les numéros de ligne sont indicatifs (état au moment de l'audit) — à reconfirmer avant correction ;
- une entrée **traitée est supprimée** (pas de liste ✅ : l'historique vit dans git et les PR) ;
- une entrée porte son **ticket de suivi** GitHub (`Suivi : #N`) dès qu'il existe ;
- chaque entrée porte une ligne **Prévention** : la rule / l'étape de process qui empêche sa réapparition (matrice complète au § 9).

## Sommaire
1. [Bloquant & sécurité](#1-bloquant--sécurité)
2. [Bugs & correctness](#2-bugs--correctness)
3. [Performance](#3-performance)
4. [Duplication & refactoring](#4-duplication--refactoring)
5. [Best practices Android/Kotlin](#5-best-practices-androidkotlin)
6. [Tests & outillage](#6-tests--outillage)
7. [Dette technique & constantes magiques](#7-dette-technique--constantes-magiques)
8. [Feuille de route priorisée](#8-feuille-de-route-priorisée)
9. [Matrice audit ↔ prévention](#9-matrice-audit--prévention)

---

## 1. Bloquant & sécurité

- [~] 🔴 **A2 — Règles de sécurité Firebase RTDB.** Volet applicatif fait (Firebase Anonymous Auth : `FirebaseRepository.signInAnonymously()`, relancée au démarrage par `MainViewModel` et attendue avant les lectures et l'écouteur de war) et règles `auth != null` versionnées, `.read` à la racine et `.write` par nœud ([database.rules.json](../database.rules.json), [firebase.json](../firebase.json)). **Reste hors-repo (console Firebase)** : activer *Anonymous*, publier les règles, relever `minimumVersion` (Remote Config) pour couper les anciennes versions sans auth, puis scoper les règles par équipe : impossible tant que l'auth anonyme n'est liée à aucune équipe (seule l'écriture de `tags` est réservée aux UID de `tagWriters/`, et des `.validate` contrôlent la forme des nœuds), et la lecture à la racine reste nécessaire aux builds 4.1.0 / 4.1.1. Le mail Firebase « règles non sécurisées » est donc susceptible de continuer. Sur la base de test, règles et auth anonyme sont constatées OK ; l'état de la base de production reste à vérifier en console ; les UID autorisés à écrire `tags` sont à créer sous `tagWriters/` dans chaque base, les règles par nœud et leurs `.validate` restent à comparer à celles de la console, à déployer puis à tester (simulateur, build courant et 4.1.1). WarOverlay (`stats-mkworld-overlay.web.app`) lit `currentWars` et `tags` après authentification anonyme : avant publication, *Anonymous* doit être actif en production. L'ancien site `stats-mk-overlay.web.app`, encore en ligne, lit la production sans authentification et est refusé par ces règles : les sources OBS doivent passer à la nouvelle adresse avant la publication ([database.rules.json:3](../database.rules.json), `data-war-overlay.md`). *Prévention : —.* **Suivi : #129, #267.**
- [~] 🟠 **A4 — Secret OAuth Discord publié dans les APK.** L'échange de code et la révocation passent par les Cloud Functions ([functions/index.js](../functions/index.js), [DiscordDataSource.kt](../app/src/main/java/fr/harmoniamk/statsmkworld/datasource/network/DiscordDataSource.kt)) : le code ne met plus le secret dans l'APK. Les fonctions ont un quota de 10 appels par `uid` sur 10 minutes, en mémoire, par fonction et par instance ; `enforceAppCheck` n'est pas activé, et un compte anonyme se recrée hors de l'app avec la clé Web publique ([functions/index.js:16](../functions/index.js)). **Reste, dans le dépôt puis en console** : App Check (équiper l'app, configurer la console, puis l'imposer ; l'imposer tant que des versions publiées ne l'envoient pas les casserait). **Reste, hors dépôt** : le secret présent dans les APK publiés est extractable par décompilation et reste compromis jusqu'à sa rotation. Déployer les fonctions sur les projets Firebase de test et de production, vérifier un parcours de connexion et de déconnexion réel, publier la version, puis régénérer le secret chez Discord et mettre à jour Secret Manager (redéploiement des fonctions). La rotation coupe la connexion Discord des versions antérieures : relever `minimumVersion` (Remote Config). *Prévention : `build-release-securite.md`.* **Suivi : #126.**

---

## 2. Bugs & correctness

- [ ] 🟡 **B35 — Stats circuits 24p : moyennes non corrigées par #102.** Dans `trackStatsOf` ([ListExtension.kt:153-174](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/ListExtension.kt)), (a) le `teamScore` d'une course avec intermission (2 index, 24p) est une **somme** et non une moyenne par manche (onglet Circuits des Classements en 24p, tri par score faussé) ; (b) en vue joueur 24p, toutes les manches des wars du joueur sont agrégées, y compris celles qu'il n'a pas courues (`totalPlayed`, winrate, `playerScore` dilués). Le 12p est corrigé (#102) ; le 24p est volontairement laissé en l'état (« 12p first, 24p deferred »). → Appliquer le filtre `hasPlayer` et la moyenne au 24p. *Prévention : `stats-calculs.md` § classements et positions moyennes.* **Suivi : #31.**

---

## 3. Performance

- [ ] 🟡 **P10 — `MKText` recomposé à chaque frame au passage à « 10 dernières » (Accueil).** `onTextLayout` ([MKText.kt:37](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/MKText.kt)) réduit la police de 10 % tant que le texte est tronqué : environ 33 frames, 365 compositions au total pour l'action, sans jank médian. La boucle existait déjà dans `24e3ada`, mais n'y a été vue qu'au premier passage (380 compositions, puis 113) : la taille réduite restait mémorisée. La clé `resolvedText` du `remember` la remet à zéro à chaque changement de libellé, d'où la répétition (lien déduit du code) ; rendu à l'écran du libellé non vérifié. Conditions de mesure : [TECHNICAL.md § 3](TECHNICAL.md#coût-du-changement-de-saison-mesures-sur-device). *Prévention : —.* **Suivi : #541.**

---

## 4. Duplication & refactoring

### 4.1 Couche données

Aucune entrée ouverte.


### 4.2 Moteur de statistiques (`extension/` + `model/local/`)

Aucune entrée ouverte.

### 4.3 Couche UI (`ui/`, `ui/cells/`, `ui/stats/`)

Aucune entrée ouverte.

### 4.4 Écrans & ViewModels (`screen/`)

Aucune entrée ouverte.

---

## 5. Best practices Android/Kotlin

- [~] 🟡 **C2 — Désérialisation Firebase : écart résiduel** ([DataSnapshotExtension.kt:18](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/DataSnapshotExtension.kt) `toWar`). La lecture est typée (`getValue(Class)`) ; reste qu'un champ numérique absent vaut 0 au lieu de rejeter l'élément (`WarPosition.position`, `WarScore.score`, `WarPenalty.amount`, `Shock.count`), et qu'un type incompatible rejette tout le nœud (tolérance réduite). *Prévention : —.* **Suivi : #125.**
- [ ] 🟢 **C5 — ProGuard `-dontoptimize`** ([proguard-rules.pro:4](../app/proguard-rules.pro)) désactive l'optimisation R8, conservé faute de test du build release sur appareil. → À réévaluer avec un build release testé. *Prévention : `build-release-securite.md`.* **Suivi : #127.**

---

## 6. Tests & outillage

- [ ] 🟠 **T1 — Couverture de tests.** Seuls les squelettes `ExampleUnitTest` / `ExampleInstrumentedTest` existent, aucun test E2E. **Reste** : tests unitaires du moteur (`withFullStats`, `withTrackStats`, `WarStats`, scoring 12p/24p), selon les modalités que l'utilisateur fixera (`CLAUDE.md` : pas de tests). *Prévention : hors config (décision utilisateur).* **Suivi : #110.**
- [ ] 🟡 **T2 — Pas de CI.** → Pipeline build + `lint` (+ tests JVM quand ils existeront). *Prévention : —.* **Suivi : #110.**
- [ ] 🟡 **T3 — `versionCode` manuel** ([build.gradle.kts:33](../app/build.gradle.kts)), risque d'incohérence avec `minimumVersion` Remote Config. → Bump automatisé. *Prévention : `build-release-securite.md` (version).* **Suivi : #110.**

---

## 7. Dette technique & constantes magiques

- [ ] 🟡 **D1 — Opt-out AGP 9.** `gradle.properties:17-18` ([gradle.properties](../gradle.properties)) désactive `builtInKotlin` et `newDsl` : le projet applique encore le plugin `kotlin.android` et le bloc `kotlin {}` d'AGP 8, le build échoue sans ces drapeaux. Les dépréciations Gradle/AGP signalées au build (plugin `kotlin.android`, bloc `android {}`) en relèvent. *Prévention : `build-gradle.md`.* **Suivi : #213.**
- [~] 🔵 **D2 — Balayage du code inutilisé** (`app/src/main`). **Reste** : rejouer l'inspection complète d'Android Studio sur le code actuel, exécuter l'application et produire un APK release pour vérifier le balayage, et traiter les signalements Kotlin conservés (hors orthographe), justifiés ci-dessous. *Prévention : `code-style.md` § pas de code mort.* **Suivi : #94.**
  - Nommage et lisibilité, hors du balayage : `EnumEntryName` ×30 (codes de circuits `rDH`, `rSGB`…), `NestedLambdaShadowedImplicitParameter` ×9.
  - Changement de comportement possible : `AddExplicitTargetToParameterAnnotation` ×7 (cible figée par `-Xannotation-default-target=first-only`), `UsingMaterialAndMaterial3Libraries` ×6 (`MKBottomSheet` repose sur la feuille Material 2), `ConfigurationScreenWidthHeight` ×1 (`LocalWindowInfo` peut changer la mesure du texte), `AppBundleLocaleChanges` ×1 (demande une configuration du bundle ou Play Core).
  - Style ou micro-optimisation : `ConvertLongToDuration` ×8 (la surcharge `Long` n'est pas signalée comme dépréciée), `UseKtx` ×3, `BooleanLiteralArgument` ×2, `ReplaceJavaStaticMethodWithKotlinAnalog` ×2, `IntroduceWhenSubject` ×1, `ConvertCallChainIntoSequence` ×1.
  - Voulus : `SameParameterValue` ×1 (`scale(1630)`, `TabRenderer`), `SameReturnValue` ×1 (`stepCircuit = 0`, symétrique des autres index), `SetTextI18n` ×1 (texte purement numérique), `UnusedSymbol` ×1 (`bindRepository`).
  - Les signalements de déclaration inutilisée sur les interfaces `@Module` et leurs fonctions `@Binds` sont à conserver : le code généré par Hilt les utilise.
  - Compilateur : aucun warning sur les sources de `app/src/main` ; 5 en code généré par KSP (`WarDao_Impl` ×3, `LorenziTableStyleJsonAdapter` ×2) ; la dépréciation du plugin `kotlin.android` relève de D1.
  - Hors du balayage : orthographe et grammaire, markdown, Gradle et versions (D1), ressources et manifeste.

---

## 8. Feuille de route priorisée

### Lot 1 — Correctness & sécurité (≈ 1-2 j)
1. **A4** (#126 — déploiement des Cloud Functions, puis rotation du secret), **A2** (#129 — règles RTDB, console).

### Lot 2 — Fluidité (≈ 1 j)
2. **P10** (#541 : recomposition en boucle de `MKText`).

### Lot 3 — Refactoring structurel (itératif)
3. Reste : **C2** (#125), **C5** (#127).

### Lot 4 — Filet de sécurité (selon décision utilisateur)
4. **T1** (#110 — tests JVM du moteur), **T2** (#110 — CI), **T3** (#110 — bump automatisé).

---

## 9. Matrice audit ↔ prévention

Chaque catégorie d'entrée est rattachée à la cause qui la produit et à ce qui l'empêche de revenir (rules : noms de fichiers de `.claude/rules/`). La review du pipeline (`reviewer`) charge les rules touchées par le diff (`pipeline.py rules`) : ce sont elles qui empêchent la réapparition.

| Catégorie (entrées) | Cause générative | Prévention |
|---|---|---|
| Règles d'accès RTDB non scopées (A2) | Lecture à la racine et écriture par nœud ouvertes à tout compte authentifié | — |
| Secrets / données sensibles côté client (A4) | Secret placé dans un APK publié, sauvegarde par défaut | `build-release-securite.md` § secrets ; `settings.json` (deny lecture des secrets) |
| Écriture destructive mal placée | `clear*()` dans une méthode appelée par élément | `data-repositories.md` § écriture destructive ; `data-room.md` |
| Dépendance UI dans la couche données | Repository qui manipule une `Activity` | `architecture.md` § couche données sans UI |
| Branches d'état incomplètes | Seule la branche nominale traitée | `kotlin-style.md` § `when` et états |
| Requêtes concurrentes à la saisie  | `launch` par frappe sans annulation | `viewmodel.md` § recherche à la saisie |
| État mutable partagé, saisie, nullables | `var` capturée, `toInt()`/`toLong()`, `?.toString()`, garde `if (… == null) return` | `kotlin-style.md` |
| Rôle membre écrasé | Écriture `users` par `setValue` complet (`User(player)`) sur un membre existant | `data-firebase-users.md` |
| Droits et nettoyage non appliqués | Garde de rôle absente, état local oublié à la déconnexion | `data-firebase-users.md` § rôles ; `data-proto-datastore.md` § déconnexion |
| Overlay OBS cassé en silence | Format RTDB lu par WarOverlay modifié côté app sans le signaler | `data-war-overlay.md` |
| Adversaire effacé | `mapNotNull` sur une résolution | `ui-roster-player.md` (`TeamEntity.unknown`) |
| Filtre d'écran non hérité par les enfants | Segment de route ajouté à une partie seulement des écrans enfants | `viewmodel-filtres.md` |
| Saisie de course faussée | Compteur sans plancher, line-up reconstruite hors des positions de la course | `stats-calculs.md` ; `stats-shocks-bagging.md` |
| Moyennes et classements faussés (B35) | Moyenne de points reconvertie en position, manches non courues comptées ou courues exclues, tri sans seuil | `stats-calculs.md` § classements et positions moyennes |
| Calcul sur le thread UI / calcul redondant | Construction `WarDetails` / agrégats hors `withContext`, reconstruction par élément | `viewmodel.md` § agrégation de wars |
| Recomposition en boucle (P10) | Taille de police ajustée à chaque `onTextLayout`, remise à zéro à chaque changement de libellé | — |
| Écoute Firebase trop large | Écouteur ou lecture posé sur la racine ou un id vide | `data-repositories.md` § `suspend` / `Flow` |
| Rafales réseau | Parallélisme non borné vers MKCentral | `data-network.md` |
| I/O au démarrage | Appel réseau bloquant le routage | `kotlin-android.md` § threading |
| Composants UI dupliqués | Composable privé recréé sans chercher l'existant | `ui-components.md` § chercher l'existant |
| Marge bottombar absente / superflue | Écran de pôle ajouté sans `BottomBarInset` | `ui-bottom-nav.md` § marge basse |
| Collecte d'état Compose | `collectAsState()` hors cycle de vie | `ui-compose.md` § collecte |
| Logique dupliquée | Copier-coller d'une branche ou d'un VM voisin | `code-style.md` (principe ≥ 2 sites) ; `ui-components.md` ; `architecture.md` |
| Extensions mal placées | Extension posée dans le fichier qui l'utilise | `code-style.md` § fichiers d'extensions |
| One-shots en `Flow`, paramètres morts | Signature calquée sur un ancien patron | `data-repositories.md` § `suspend` / `Flow` |
| Fonctions locales | Helper déclaré dans la fonction appelante | `kotlin-style.md` § pas de fonction locale |
| Code mort / commenté (D2) | Remplacement sans suppression de l'ancien | `code-style.md` § pas de code mort ; `scope.md` |
| Constantes magiques | Littéral métier recopié à chaque site | `constantes-metier.md` |
| Documentation obsolète | Rule ou comportement modifié sans grep des références ; doc ou commentaire décrivant du code supprimé | `.claude/conventions/documentation.md` § références croisées ; `code-style.md` |
| Tests / CI / version (T1-T3) | Décision utilisateur en attente | hors config — `CLAUDE.md` (pas de tests spontanés) |
| Migration d'outillage différée (D1) | Comportement AGP 8 conservé par drapeaux d'opt-out | `build-gradle.md` |
| Sans prévention dédiée (C2, C5) | Dette historique, pas reproduite par le flux actuel | `scope.md` (problèmes préexistants hors périmètre) |

*Audit statique : le volet runtime (profiling, ANR, fuites) reste à compléter avec Android Studio Profiler + LeakCanary. Voir aussi [TECHNICAL.md](TECHNICAL.md) et [FUNCTIONAL.md](FUNCTIONAL.md).*