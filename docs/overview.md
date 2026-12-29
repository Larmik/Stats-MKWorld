# Stats MKWorld — vue d'ensemble

Porte d'entrée de la doc : ce qu'est l'app, comment le code est découpé, où chercher la suite.

| Document | Contenu |
|---|---|
| [FUNCTIONAL.md](FUNCTIONAL.md) | Guide utilisateur : écrans, parcours, rôles, lecture des stats |
| [TECHNICAL.md](TECHNICAL.md) | Architecture, modèles, scoring, stats, persistance, RTDB, APIs, build |
| [AUDIT.md](AUDIT.md) | Problèmes ouverts suivis, avec leur issue |
| [areas/](areas/) | Une fiche par zone de code |
| [review-initiale.md](review-initiale.md) | Constats ouverts de la revue complète |
| [recette/CAHIER_TESTS.md](recette/CAHIER_TESTS.md) | Cahier de tests manuels |

En cas d'écart entre ces documents et le code, le code fait foi.

## Qu'est-ce que c'est

App Android (Kotlin, Compose) de suivi des *wars*, les matchs d'équipe de Mario Kart World.
Version 4.1.1 (code 27), identifiant `fr.harmoniamk.statsmkworld`, Android 9 minimum, interface en
français et en anglais. Conçue pour le portrait ; Android 16 et plus ignore ce verrou sur grand écran (≥ 600 dp) : tablettes et pliables ouverts pivotent, sans mise en page dédiée.

## À quoi ça sert

- Saisir une war course par course et la partager en direct avec l'équipe.
- Garder l'historique et en tirer des statistiques par joueur, équipe, circuit et adversaire.
- Produire le Tab, l'image de résultat à partager.

L'app ne suit ni le classement solo ni les parties classées. Le format 12 joueurs (6v6) est le mode
principal ; le 24 joueurs est codé en partie, mais sa création est masquée et les stats l'excluent.

## Utilisateurs

Prérequis : un compte MKCentral relié à Discord. Aucun mot de passe propre à l'app.

| Rôle (valeur RTDB) | Origine | Droits |
|---|---|---|
| Leader (2) | Leader ou manager MKCentral | Droits Admin, bascule Admin / Membre, nouvelle saison |
| Admin (1) | Attribué dans l'app | Créer une war, ajouter un allié |
| Membre (0) | Roster MKCentral | Consulter, suivre |
| Allié (`newAllies`, `rosterId = "-1"`) | Ajouté dans l'app | Joueur extérieur alignable, aucun droit de gestion |

Une war en cours n'est modifiable que par son créateur (`playerHostId`). Ces droits ne sont contrôlés
que dans l'app : les règles RTDB ne demandent qu'une authentification.

## Fonctionnalités

- **Inscription** : présentation, ouverture des liens, notifications, Discord, récupération du profil, bienvenue.
- **Accueil** : vues Moi / Équipe, bannière « En direct », Momentum, chiffres clés, série, derniers résultats.
- **Wars** : historique par mois, filtres V/N/D, vue par période, détail de war et de course, fiche tournoi traduite sur l'appareil.
- **War en cours** : création en trois étapes, saisie des courses, éclairs, pénalités, remplacement,
  annulation, correction d'une course, validation à 12 courses, possible hors ligne. Une pénalité saisie par erreur se retire.
  La war du créateur est alignée entre ses appareils ; une saisie non accusée par la RTDB est gardée.
- **Tab** : image HLorenzi en trois styles (Dark, Light, Atlas League), rendu local en alternative et en repli, partage.
- **Stats** : individuelles ou équipe, sur la saison ou les 5 / 10 dernières wars.
- **Classements** : joueurs, adversaires, circuits, et leurs fiches détaillées.
- **Annuaire** (titré « Registre » dans l'app) : joueurs MKCentral en ligne, équipes en cache.
- **Profil** : identité, synchro, notifications, multi-roster, équipe, alliés, saisons.
- **Debug** (joueur `debug_player_id` ou mode matrice) : diagnostics, transferts, migration des wars officielles,
  tags, war de test, matrice ; session sans OAuth et outils de recette en build debug.

Référentiels figés dans l'app : 48 circuits (`Maps`, ordinal persisté), 4 tournois officiels (Atlas League, Low-Div Cup,
MKCentral Frontier, EuroLeague).

Filtres : la saison est globale à l'app ; Amicaux / Officiels est commun aux pôles et transmis aux écrans
enfants par la route. Ni l'un ni l'autre n'est persisté. Les fiches circuit et adversaire gardent la saison d'ouverture.

## Architecture

MVVM en couches, câblé par Hilt : Screen ↔ ViewModel → UseCase / Repository → data source.

| Zone | Rôle |
|---|---|
| [A01 Socle](areas/A01-socle.md) | Activité, démarrage, Retrofit, Room, data sources, extensions de calcul |
| [A02 Modèles](areas/A02-modeles.md) | Modèles RTDB, DTO réseau, scores, agrégats de stats, circuits, tournois, rôles |
| [A03 Repositories et saisie](areas/A03-repositories-saisie-course.md) | Accès aux données, saisons, alliés, diagnostics, tab, saisie d'une course |
| [A04 War, Tab, Debug](areas/A04-war-tab-debug.md) | Création, war en cours, édition, Tab, outils Debug, conteneur des cinq pôles |
| [A05 Profil, Annuaire, inscription](areas/A05-profil-annuaire-inscription.md) | Inscription, connexion Discord, fiche joueur, réglages, recherche MKCentral |
| [A06 Stats, Classements, Équipe, Tournoi](areas/A06-stats-classements-equipe.md) | Pôles Stats et Classements, fiches circuit et adversaire, fiche équipe, fiche tournoi |
| [A07 Navigation, Accueil, Wars](areas/A07-navigation-accueil-wars.md) | Graphe racine, Accueil, historique, période, détails de war et de course, serializers |
| [A08 Cellules et cartes](areas/A08-cellules-cartes-stats.md) | Composants métier partagés entre écrans |
| [A09 UI, use cases, workers](areas/A09-ui-usecases-workers.md) | Design-system, synchro, session, tâches de fond, schémas proto |
| [A10 Ressources et module app](areas/A10-ressources-module-app.md) | Textes, images, manifeste, build du module, R8 |
| [A11 Cloud Functions](areas/A11-cloud-functions.md) | Échange et révocation du token Discord, avec le client secret |
| [A12 Catalogue Gradle](areas/A12-catalogue-gradle.md) | Versions des dépendances et des plugins, wrapper |
| [A13 Racine](areas/A13-racine.md) | Build commun, règles RTDB, config Firebase, consignes Claude |

### Flux principaux

- **Démarrage** : `MainActivity` → `MainViewModel` (version minimale, code OAuth, session
  locale ; auth anonyme lancée à part) → Accueil, inscription ou « mise à jour nécessaire ». Les workers sont enfilés au passage.
- **Connexion** : Discord OAuth2 → App Link `statsmkworld.com` → id Discord → joueur MKCentral →
  `LoginUseCase` → synchro.
- **Synchro** (`FetchUseCase`, une à la fois, 25 s au plus) : joueur → équipe → `users/` → avatars →
  `newAllies/` → équipes → `wars/` → `seasons/` → `currentWars/`. Une table Room n'est purgée
  qu'une fois sa liste lue ; un échec partiel garde l'ancien contenu. Manuelle, à la connexion, ou par `UpdateDataWorker` vers 4 h.
  Elle écrit aussi en RTDB : le rôle de chaque membre y est aligné sur MKCentral (leader ou manager = Leader, Leader déchu = Membre).
- **War en cours** : créateur → `currentWars/{rosterId}` (RTDB) → écoute temps réel des autres
  appareils. À la validation : marque d'envoi, Room, joueurs libérés, DataStore vidé, puis RTDB
  (libérations, suppression de `currentWars/`, `wars/`). Saisie, édition et pénalités partent de la copie DataStore du créateur.
- **Stats** : `WarEntity` (Room) → filtres → `War` → `WarDetails` → `Stats` / `MapStats`, calculés à
  la demande dans les ViewModels, sans cache.
- **Navigation** : `NavHost` racine dans `RootScreen`, second `NavHost` à cinq pôles dans `HomeScreen` ;
  les objets passent par `savedStateHandle`, les filtres par segments de route.

## Intégrations

| Service | Usage |
|---|---|
| Firebase RTDB | Wars, membres, alliés, saisons, tags ; source de vérité partagée |
| Firebase Auth anonyme | Accès à la RTDB |
| Cloud Functions (`europe-west1`) | Échange et révocation du token Discord, avec le client secret ; quota de 10 appels par compte et par fonction sur 10 min |
| Remote Config, Crashlytics, Analytics | Version minimale et id Debug, erreurs, usage |
| MKCentral `mkcentral.com/api/` | Joueurs, équipes, tournois ; sans authentification |
| Discord `discord.com` | OAuth2 avec `state` et PKCE, scope `identify`, retour par App Link `statsmkworld.com` ; échange et révocation faits par les Cloud Functions |
| HLorenzi `gb2.hlorenzi.com` | Image du Tab ; reçoit pseudos, tags, scores et date |
| ML Kit Translate | Traduction des fiches tournoi sur l'appareil |
| WarOverlay (OBS), LariisBot (Discord) | Consommateurs externes de la RTDB : son format est un contrat |

## Données et stockage

- **RTDB** : `wars`, `currentWars` (par roster) ; `users`, `newAllies`, `seasons` (par équipe) ; `tags`. Écritures
  hors ligne mises en file en mémoire seulement ; une war validée non confirmée est marquée en préférences
  (`pendingWars`) et renvoyée à la synchro. L'app n'écrit pas dans l'ancien nœud `debug`, absent des règles.
- **Room** `mk_db` v11 : joueurs, équipes, wars, saisons, tournois. Cache reconstruit par la synchro ;
  AutoMigration 10→11 ; sans migration déclarée, migration destructive assumée.
- **Proto DataStore** : `mkc_player.pb`, `mkc_team.pb`, `war.pb`.
- **Preferences DataStore** : 13 clés, dont token Discord, `state` et vérificateur OAuth, dernière synchro, matrice, notifications, multi-roster, marques des wars à envoyer.
- **Fichiers** : Tab enregistré dans Pictures (Android 10+) ; sur Android 9, écrit en cache et partagé par FileProvider. Sauvegarde Android désactivée (`allowBackup="false"`) et transfert d'appareil à appareil exclu (`data_extraction_rules.xml`).

## Environnements et build

- Un seul module `:app`, Gradle 9.4.1, AGP 9, Java 17, SDK 28 / 37 / 37.
- **Debug** : suffixe `.debug`, « Stats MKWorld (Dev) », non minifié. **Release** : signée, R8 avec `-dontoptimize`.
- Base de test et base de production distinctes ; règles RTDB et Cloud Functions déployées à la main, sans CI.
- Build : `python3 .claude/scripts/pipeline.py build --dir <dir>` (`./gradlew -q assembleDebug`).
- `versionCode` incrémenté à la main à la release, cohérent avec `minimumVersion`.

## Emplacements de config et de secrets

Emplacements seulement, rien de tout cela n'est suivi par git :

- `local.properties` : identifiant client Discord, keystore, SDK.
- `functions/.env.<projet>` : identifiant client Discord des Cloud Functions.
- Secret Manager du projet Firebase : client secret Discord (`DISCORD_API_SECRET`).
- `app/google-services.json` et `app/src/debug/google-services.json` : projets Firebase.
- Keystore, au chemin configuré dans `local.properties`.
- Compte de service de la base de test, désigné par `RTDB_SA_JSON` (outil `.claude/scripts/rtdb.py`).

Suivis : `database.rules.json` et `firebase.json` (règles RTDB, source des fonctions), `functions/`, `app/src/main/res/xml/remote_config_defaults.xml`
(valeurs par défaut), `BuildConfig.DISCORD_API_CLIENT` (champ alimenté par `local.properties`).

## Glossaire

- **War** : match d'équipe, 12 courses en général. **Course** : une manche sur un circuit.
- **Équipe / roster** : entité MKCentral (`teamId`) / composition inscrite (`rosterId`), à laquelle les wars sont rattachées.
- **Tag** : sigle d'équipe. **Tag de circuit** : diminutif, nom dans l'enum `Maps`.
- **Éclair (shock)** : objet obtenu, hors score ; mesure le **bagging** (rester derrière pour les objets).
- **Écart** : score − score adverse. En 12 joueurs : 82 points par course, équilibre à 41 ; 984 par war, équilibre à 492.
- **Winrate** : part de wars gagnées, nuls au dénominateur.
- **Top 6 / Bot 6** : les six joueurs de l'équipe aux places 1-6 / 7-12.
- **Intermission** : second circuit enchaîné, en 24 joueurs.
- **Créateur** : joueur qui a lancé la war dans l'app (`playerHostId`), distinct de l'hébergeur de la partie.
- **6v6 Squad** : équipe synthétique (`123456789`), pour une war amicale sans adversaire MKCentral.
- **Matrice** : mode Debug qui synchronise l'app sous l'identité d'un autre joueur.

## Points d'attention

Issus d'une lecture statique, non reproduits sur appareil ; détail et références dans
[review-initiale.md](review-initiale.md).

- **Contrat externe** : `currentWars/`, `tags/` et le barème 12p sont lus par WarOverlay, après authentification
  anonyme (exigée par les règles RTDB du dépôt) ; un changement de format ou d'accès le casse sans erreur dans l'app.
- **Sécurité** : les règles RTDB n'appliquent ni rôle ni équipe, tout compte anonyme peut lire et écrire (audit A2, #267) ;
  secret Discord des APK publiés à faire tourner, App Check non imposé (audit A4, #126).
- **War en cours sur deux appareils** : confirmer une course peut réécrire une war déjà terminée ailleurs (O4), ou garder un
  joueur remplacé entre-temps (O5).
- **War en cours hors ligne** : après fermeture de l'app, elle ne s'affiche pas alors qu'elle est sur le téléphone (O7) ;
  la déconnexion n'avertit pas d'une saisie non reçue (O12).
- **Transferts** : une synchro passée avant l'action Debug empêche de convertir en allié un membre parti (O23).
- **Barre de navigation à 3 boutons** : aucun écran ne réserve son inset, le bas du contenu hors pôles peut être masqué (O24).
- **Jeu de test** : la synchro réécrit les rôles importés dans `users/` ; les profils Admin et Leader du cahier sont à revoir.
- **24 joueurs** : création masquée, code partiel, stats en 12p seulement (#31, #37).
- **Pas de tests automatisés ni de CI** (#110) ; recette manuelle par le cahier de tests.
