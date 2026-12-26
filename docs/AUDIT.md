# Audit technique — Stats MKWorld

> Revue du projet : sécurité, bugs/correctness, performance, duplication, best practices, tests/outillage, dette technique.
> Analyse statique de `app/src/main/java/fr/harmoniamk/statsmkworld/` et de la config du module ; décrit le code courant (version : [TECHNICAL.md § 1](TECHNICAL.md#1-vue-densemble)).
> Revue complète zone par zone (🔴/🟠/🔵, constats non repris ici) : [review-initiale.md](review-initiale.md). Ses constats R (🔴/🟠) et O y restent jusqu'à leur passage en issue.

**Légende de sévérité** : 🔴 Bloquant/critique · 🟠 Important · 🟡 Moyen · 🟢 Cosmétique/confort.
**Statut** : `[ ]` ouvert · `[~]` partiellement traité (le reste est décrit).

Conventions de maintenance (`.claude/conventions/documentation.md`) :

- les numéros de ligne sont indicatifs (état au moment de l'audit) — à reconfirmer avant correction ;
- une entrée **traitée est supprimée** (pas de liste ✅ : l'historique vit dans git et les PR) ;
- une entrée porte son **ticket de suivi** GitHub (`Suivi : #N`) dès qu'il existe ; B11 et C1 n'en auront pas (limite assumée / comportement accepté) ;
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

- [~] 🟠 **A2 — Règles de sécurité Firebase RTDB.** Volet applicatif fait (Firebase Anonymous Auth : `FirebaseRepository.signInAnonymously()`, re-tentée par `MainViewModel`) et règles `auth != null` versionnées ([database.rules.json](../database.rules.json), [firebase.json](../firebase.json)). **Reste hors-repo (console Firebase)** : activer *Anonymous*, publier les règles, relever `minimumVersion` (Remote Config) pour couper les anciennes versions sans auth, puis scoper les règles par équipe, ce qui impose de retirer l'accès accordé à la racine. Sur la base de test, règles et auth anonyme sont constatées OK ; l'état de la base de production reste à vérifier en console. *Prévention : —.* **Suivi : #129.**
- [ ] 🟠 **A4 — Secret OAuth Discord embarqué dans l'APK.** `BuildConfig.DISCORD_API_SECRET` sert au `Credentials.basic(...)` de l'échange de code et de la révocation ([DiscordDataSource.kt:36,52](../app/src/main/java/fr/harmoniamk/statsmkworld/datasource/network/DiscordDataSource.kt)). Sorti du dépôt (`local.properties`), mais un `BuildConfig` se lit par décompilation : le secret est extractable de tout APK publié. → Déplacer l'échange `code → token` côté serveur (Cloud Function), puis faire tourner le secret. *Prévention : `build-release-securite.md`.* **Suivi : #126.**

---

## 2. Bugs & correctness

- [ ] 🟡 **B35 — Stats circuits 24p : moyennes non corrigées par #102.** Dans `trackStatsOf` ([ListExtension.kt:182-206](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/ListExtension.kt)), (a) le `teamScore` d'une course avec intermission (2 index, 24p) est une **somme** et non une moyenne par manche (onglet Circuits des Classements en 24p, tri par score faussé) ; (b) en vue joueur 24p, toutes les manches des wars du joueur sont agrégées, y compris celles qu'il n'a pas courues (`totalPlayed`, winrate, `playerScore` dilués). Le 12p est corrigé (#102) ; le 24p est volontairement laissé en l'état (« 12p first, 24p deferred »). → Appliquer le filtre `hasPlayer` et la moyenne au 24p. *Prévention : `stats-calculs.md` § classements et positions moyennes.* **Suivi : #31.**
- [~] 🟢 **B11 — Adversaires multi-rosters historiques restés en `teamId`.** Création de war en `rosterId`, affichage/classements par roster et faits. **Limite assumée** : les wars historiques contre une équipe multi-rosters restent en `teamId` (roster joué inconnu) ; ces wars n'entrent dans aucun item du classement des adversaires, qui ne liste que des rosters. Pas d'action prévue sans source de vérité. *Prévention : `ui-roster-player.md`.*

---

## 3. Performance

- [ ] 🟡 **P7 — Coût du calcul de stats et de la recomposition au changement de saison : reste à mesurer sur device (#90).** **Reste, manette en main** : (1) mesures avant/après (Perfetto/CPU profiler : durée de `computeState`/`computeRankings`, jank au changement de saison) à consigner ici ; (2) calcul paresseux « fenêtre/vue visible » de `StatsFullViewModel` (non fait : il supprimerait le switch instantané all-time/5/10 et Individuelles/Équipe, à n'engager que si la mesure montre que le pré-calcul reste dominant) ; (3) recomposition counts (Layout Inspector) sur `StatsFullScreen`/`StatsRankingScreen`/`WelcomeScreen` — à la lecture, aucun calcul en composition ni clé de liste fautive, mais `SectionSelectors` (lambdas recréées) et les `Stats` (`List` non stables) invalident toutes les cartes à chaque recomposition, à confirmer avant d'ajouter `remember`/`@Immutable`. *Prévention : `viewmodel.md`.* **Suivi : #146.**

---

## 4. Duplication & refactoring

### 4.1 Couche données

Aucune entrée ouverte.


### 4.2 Moteur de statistiques (`extension/` + `model/local/`)

- [ ] 🟢 **D37 — `List<WarDetails>.shockShare` orphelin.** [ListExtension.kt:116](../app/src/main/java/fr/harmoniamk/statsmkworld/extension/ListExtension.kt) n'a aucun appelant : `StatsFullViewModel.computeContributors` ([StatsFullViewModel.kt:362](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/full/StatsFullViewModel.kt)), `OpponentDetailViewModel.computeBaggers` ([OpponentDetailViewModel.kt:318](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/opponent/OpponentDetailViewModel.kt)) et `MapDetailViewModel.computeBaggers` ([MapDetailViewModel.kt:244](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/map/MapDetailViewModel.kt)) calculent leurs parts en une passe via `percentShares` (somme exacte, #99), ce que l'extension (`percentOf` par joueur) ne garantit pas. → Supprimer l'extension. *Prévention : `scope.md` (pas de code mort), `code-style.md`.*

### 4.3 Couche UI (`ui/`, `ui/cells/`, `ui/stats/`)

- [~] 🟠 **D34 — Code mort UI conservé.** `ui/WarScoreView.kt` (366 lignes, 0 appelant) volontairement gardé pour le rendu 24p (« 12p first, 24p deferred ») → à trancher au ticket de réactivation 24p. *Prévention : `scope.md` (pas de code mort).*
- [ ] 🟡 **D38 — `BalanceCard` en double.** Une version privée dans [StatsFullScreen.kt:709](../app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/full/StatsFullScreen.kt) (winrate vert fixe + lien « Résultats ») fait doublon avec la version publique de [MKStatCard.kt:166](../app/src/main/java/fr/harmoniamk/statsmkworld/ui/stats/MKStatCard.kt) (titre, `winrateColor`, sous-titre). → Généraliser la version partagée par paramètres optionnels (lien, couleur) et supprimer la copie privée. *Prévention : `ui-components.md`.*

### 4.4 Écrans & ViewModels (`screen/`)

Aucune entrée ouverte.

---

## 5. Best practices Android/Kotlin

- [ ] 🟡 **C1 — `fallbackToDestructiveMigration()`** : perte des données locales à chaque montée de schéma (acceptée car re-synchronisables, cf. [TECHNICAL.md § 10](TECHNICAL.md#10-persistance)). *Prévention : `data-room.md`.*
- [~] 🟡 **C2 — Désérialisation Firebase : écart résiduel** ([FirebaseRepository.kt](../app/src/main/java/fr/harmoniamk/statsmkworld/repository/FirebaseRepository.kt) `toWar`). La lecture est typée (`getValue(Class)`) ; reste qu'un champ numérique absent vaut 0 au lieu de rejeter l'élément (`WarPosition.position`, `WarScore.score`, `WarPenalty.amount`, `Shock.count`), et qu'un type incompatible rejette tout le nœud (tolérance réduite). *Prévention : —.* **Suivi : #125.**
- [ ] 🟢 **C5 — ProGuard `-dontoptimize`** ([proguard-rules.pro:9](../app/proguard-rules.pro)) désactive l'optimisation R8, conservé faute de test du build release sur appareil. → À réévaluer avec un build release testé. *Prévention : `build-release-securite.md`.* **Suivi : #127.**

---

## 6. Tests & outillage

- [ ] 🟠 **T1 — Couverture de tests.** Seuls les squelettes `ExampleUnitTest` / `ExampleInstrumentedTest` existent, aucun test E2E. **Reste** : tests unitaires du moteur (`withFullStats`, `withTrackStats`, `WarStats`, scoring 12p/24p), selon les modalités que l'utilisateur fixera (`CLAUDE.md` : pas de tests). *Prévention : hors config (décision utilisateur).* **Suivi : #110.**
- [ ] 🟡 **T2 — Pas de CI.** → Pipeline build + `lint` (+ tests JVM quand ils existeront). *Prévention : —.* **Suivi : #110.**
- [ ] 🟡 **T3 — `versionCode` manuel** ([build.gradle.kts:28](../app/build.gradle.kts)), risque d'incohérence avec `minimumVersion` Remote Config. → Bump automatisé. *Prévention : `build-release-securite.md` (version).* **Suivi : #110.**

---

## 7. Dette technique & constantes magiques

Aucune entrée ouverte.

---

## 8. Feuille de route priorisée

### Lot 1 — Correctness & sécurité (≈ 1-2 j)
1. **A4** (#126 — backend d'échange OAuth + rotation du secret), **A2** (#129 — règles RTDB, console).

### Lot 2 — Fluidité (≈ 1 j)
2. **P7** (#90, mesures device).

### Lot 3 — Hygiène à faible coût (≈ 1 j)
3. **D34** (volet `WarScoreView`, 24p).

### Lot 4 — Refactoring structurel (itératif)
4. Reste : **C2** (#125), **C5** (#127), **D37**.

### Lot 5 — Filet de sécurité (selon décision utilisateur)
5. **T1** (#110 — tests JVM du moteur), **T2** (#110 — CI), **T3** (#110 — bump automatisé).

---

## 9. Matrice audit ↔ prévention

Chaque catégorie d'entrée est rattachée à la cause qui la produit et à ce qui l'empêche de revenir (rules : noms de fichiers de `.claude/rules/`). La review du pipeline (`reviewer`) charge les rules touchées par le diff (`pipeline.py rules`) : ce sont elles qui empêchent la réapparition.

| Catégorie (entrées) | Cause générative | Prévention |
|---|---|---|
| Règles d'accès RTDB non scopées (A2) | Droits accordés à la racine à tout compte authentifié | — |
| Secrets / données sensibles côté client (A4) | Secret placé dans `BuildConfig`, sauvegarde par défaut | `build-release-securite.md` § secrets ; `settings.json` (deny lecture des secrets) |
| Écriture destructive mal placée | `clear*()` dans une méthode appelée par élément | `data-repositories.md` § écriture destructive ; `data-room.md` |
| Dépendance UI dans la couche données | Repository qui manipule une `Activity` | `architecture.md` § couche données sans UI |
| Branches d'état incomplètes | Seule la branche nominale traitée | `kotlin-style.md` § `when` et états |
| Requêtes concurrentes à la saisie  | `launch` par frappe sans annulation | `viewmodel.md` § recherche à la saisie |
| État mutable partagé, saisie, nullables | `var` capturée, `toInt()`/`toLong()`, `?.toString()`, garde `if (… == null) return` | `kotlin-style.md` |
| Rôle membre écrasé | Écriture `users` par `setValue` complet (`User(player)`) sur un membre existant | `data-firebase-users.md` |
| Droits et nettoyage non appliqués | Garde de rôle absente, état local oublié à la déconnexion | `data-firebase-users.md` § rôles ; `data-proto-datastore.md` § déconnexion |
| Overlay OBS cassé en silence | Format RTDB lu par WarOverlay modifié côté app sans le signaler | `data-war-overlay.md` |
| Adversaire effacé (B11) | `mapNotNull` sur une résolution | `ui-roster-player.md` (`TeamEntity.unknown`) |
| Filtre d'écran non hérité par les enfants | Segment de route ajouté à une partie seulement des écrans enfants | `viewmodel-filtres.md` |
| Saisie de course faussée | Compteur sans plancher, line-up reconstruite hors des positions de la course | `stats-calculs.md` ; `stats-shocks-bagging.md` |
| Moyennes et classements faussés (B35) | Moyenne de points reconvertie en position, manches non courues comptées ou courues exclues, tri sans seuil | `stats-calculs.md` § classements et positions moyennes |
| Calcul sur le thread UI / calcul redondant (P7) | Construction `WarDetails` / agrégats hors `withContext`, reconstruction par élément | `viewmodel.md` § agrégation de wars |
| Écoute Firebase trop large | Écouteur ou lecture posé sur la racine ou un id vide | `data-repositories.md` § `suspend` / `Flow` |
| Rafales réseau | Parallélisme non borné vers MKCentral | `data-network.md` |
| I/O au démarrage | Appel réseau bloquant le routage | `kotlin-android.md` § threading |
| Composants UI dupliqués (D38) | Composable privé recréé sans chercher l'existant | `ui-components.md` § chercher l'existant |
| Marge bottombar absente / superflue | Écran de pôle ajouté sans `BottomBarInset` | `ui-bottom-nav.md` § marge basse |
| Collecte d'état Compose | `collectAsState()` hors cycle de vie | `ui-compose.md` § collecte |
| Logique dupliquée (D37) | Copier-coller d'une branche ou d'un VM voisin | `code-style.md` (principe ≥ 2 sites) ; `ui-components.md` ; `architecture.md` |
| Extensions mal placées | Extension posée dans le fichier qui l'utilise | `code-style.md` § fichiers d'extensions |
| One-shots en `Flow`, paramètres morts | Signature calquée sur un ancien patron | `data-repositories.md` § `suspend` / `Flow` |
| Fonctions locales | Helper déclaré dans la fonction appelante | `kotlin-style.md` § pas de fonction locale |
| Code mort / commenté (D34) | Remplacement sans suppression de l'ancien | `code-style.md` § pas de code mort ; `scope.md` |
| Constantes magiques | Littéral métier recopié à chaque site | `constantes-metier.md` |
| Documentation obsolète | Rule ou comportement modifié sans grep des références ; doc ou commentaire décrivant du code supprimé | `.claude/conventions/documentation.md` § références croisées ; `code-style.md` |
| Tests / CI / version (T1-T3) | Décision utilisateur en attente | hors config — `CLAUDE.md` (pas de tests spontanés) |
| Sans prévention dédiée (C2, C5) | Dette historique, pas reproduite par le flux actuel | `scope.md` (problèmes préexistants hors périmètre) |

*Audit statique : le volet runtime (profiling, ANR, fuites) reste à compléter avec Android Studio Profiler + LeakCanary, et l'inspection « Unused declaration » de Studio pour un balayage définitif du code mort. Voir aussi [TECHNICAL.md](TECHNICAL.md) et [FUNCTIONAL.md](FUNCTIONAL.md).*