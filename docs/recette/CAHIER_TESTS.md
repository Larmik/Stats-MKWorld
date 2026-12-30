# Cahier de tests fonctionnels

Cahier de recette, à dérouler **application en main** par un humain **ou sur émulateur par un agent** (voir « Exécution par un agent » ci-dessous), organisé par **pôle fonctionnel**. Il couvre les tickets correctifs
de la colonne **Terminé** du board « Stats MKWorld » **et** la recette exhaustive de l'application, avec ses cas limites.

> **Version interactive** : `python3 docs/recette/build_cahier.py` génère `docs/recette/CAHIER_TESTS.html` (cases, notes,
> filtres, progression, export / import des résultats), à ouvrir dans un navigateur. Le `.md` reste la source.

- **Exécution par un agent** : chaque cas est classé `auto` / `auto-script` / `semi` / `manuel` (étiquette `Exécution`, avec `Raison` si manuel) et référence ses prérequis du catalogue § 0.1 ; les grappes d'ordre et d'isolation sont en § 0.3, le format des résultats en § 0.5, les outils à créer en § 0.6. Dans la version HTML, les filtres « Exécution » isolent chaque classe.
- **Organisation** : un pôle = un domaine de l'app (Accueil, Wars, Création, Saisie, Stats, Profil…), **pas** un ticket. Les tickets restent visibles en étiquettes `#NNN` sur chaque cas et dans l'index de l'annexe D.
- **Démarrage rapide** : le [test de fumée](#1-test-de-fumée) (16 cas, ~15 min) valide l'essentiel avant une recette complète.
- **Comment cocher** : dans le `.md`, remplacer `[ ]` par `[x]` (OK) ou `[!]` (KO) et noter l'écart ; dans la version HTML, cliquer sur OK / KO / Bloqué / Non exécuté et saisir la note (enregistrée dans le navigateur ; exporter le JSON pour la conserver).
- **Légende des types** : 📱 test sur l'appareil · 🔥 nécessite la console Firebase · 🧰 vérification technique (code / logs, pas d'UI) · 🎯 cas limite ou délicat, à ne pas bâcler · 🔧 nécessite un outil Debug à créer (§ 0.6).
- **Hors périmètre v1** : le **24p** et l'**accessibilité** ont chacun un pôle dédié, à ne pas dérouler tant que ces fonctionnalités ne sont pas livrées ; l'**exactitude des statistiques** (pôle 25) s'appuie sur le jeu de données étoffé (#279) : attendus recalés dans `test-data/ATTENDUS.md`.
- **Périmètre actuel** : 705 cas, 150 tickets (#104 à #231, #209, #253 à #260, #268, #270, #275, #277, #279, #294, #296 à #317, #337, #338, #341, #342, #343, #344, #345, #346, #347, #348, #350, #361, #363, #374, #375, #376, #409, #431, #433, #434, #435, #436, #437, #438, #439, #440, #441, #442, #443, #444, #445, #446, #447, #448, #449, #450, #452, #453, #460, #467, #468, #469, #472, #488, #489, #490, #491, #492, #493, #502, #503, #515, #520, #521, #525, #534, #535, #541) plus les lots #248 et #249.
- **Version 1** : issue de la première recette du 20/12/2026 (434 cas initiaux → regroupés par pôle, cas impossibles retirés, comportements cibles précisés ; cf. annexes A à C).

---

## 0. Préparation

> **Cahier exécutable** : chaque cas porte un bloc de métadonnées (`Exécution`, `Prérequis réf.`, `Grappe`, `Raison` si manuel). Un agent de recette (adb + `uiautomator dump` + captures sur émulateur, aucun code de test dans l'app) lit ce bloc ; un humain l'ignore ou s'en sert comme filtre dans le HTML.

> **Lancement** : skill `/recette` (`tout`, `pôle <N>`, `CT-x.y` ou classe), qui déroule l'agent `recette-runner` sur émulateur. Base de test Firebase : `project_id` **`stats-mkworld-debug`** (celui du build debug). L'agent s'arrête avant le premier cas WAR / DESTRUCTIF si le `project_id` affiché par `prepare` en diffère (jamais d'écriture en production).

### 0.1 Catalogue des prérequis

Tableau unique des identifiants cités dans `Prérequis réf.`. « Réalisation » = ce que fait l'agent ; 🔧 = outil à créer (§ 0.6).

| Réf. | Élément | Réalisation par l'agent | Outil manquant |
|---|---|---|---|
| **A1** | Émulateur principal, build debug à jour | `adb install -r` de l'APK debug, `adb -s emulator-5554` | — |
| **A2** | Second appareil, **même équipe** (temps réel, synchro) | 2ᵉ émulateur `emulator-5556`, même APK, session Debug d'un autre joueur de l'équipe ; actions croisées par `adb -s` | 🔧 T-2EMU (script de lancement des 2 AVD) |
| **D-Import** | Jeu de test importé dans la RTDB de test | `gen_rtdb.py` puis import REST des nœuds `/wars`, `/seasons`, `/users`, `/newAllies` (cf. `test-data/IMPORT.md`) ; valeurs de référence : `ATTENDUS.md` | ✅ T-IMPORT (`rtdb.py import`, § 0.6) |
| **D-Fixtures** | 5 wars pré-injectées dans `/wars/3931` (saison 4, 18/12/2026) en plus de `D-Import` ; **injectées en dernier** (grappe `G-FIXTURES`, § 0.3), `/wars/3931` réimporté ensuite | `rtdb.py fixtures --allow-team 874` (cf. `test-data/IMPORT.md`) ; détail en fin de `ATTENDUS.md` : saison 4 = 110 wars, 58-1-51, score moyen 503 ; historique = 445 wars | ✅ T-IMPORT |
| **F-Discord** | Cloud Functions `exchangeDiscordCode` / `revokeDiscordToken` déployées sur le projet Firebase de la variante testée | déploiement manuel (`TECHNICAL.md` § 12), vérifié par `firebase functions:list --project <id>` | — |
| **C-Membre** | Session joueur Membre (rôle 0) | écran de connexion › bouton « Debug » (build debug) › id joueur MKCentral › « Se connecter » (ex. 54894 mattias08, équipe 3240 ; ou 71991 AFtt11, équipe 874 : rôle Membre) | ✅ T-SESSION (session Debug par joueur et rôle, #337) |
| **C-Admin** | Session Admin (rôle 1) | idem, sur un Admin RTDB **ni leader ni manager** MKCentral (la synchro passe les autres Leader) : 20230 Fraude (équipe 2601, si non manager : à vérifier), sinon un membre passé à 1 avant la session (équipe 874 : `rtdb.py put users/874/6108/role 1 --allow-team 874`, 6108 Arthug, statut manager à vérifier). Ni 5052 Guyal ni 26648 Nosta (leaders MKCentral) | ✅ T-SESSION |
| **C-Leader** | Session Leader MKCentral (rôle 2) | idem (13963 Marss, équipe 874 ; 28695 Sheidow, 8787 Kuru, équipe 2601). 18595 Larii (874), 16304 Hope (3240) et 62790 iKamZ (3266) ne restent Leader après synchro que s'ils sont managers MKCentral : à vérifier avant de les utiliser pour une action réservée au Leader | ✅ T-SESSION |
| **E-Multi** | Équipe avec ≥ 2 rosters mkworld, roster du compte non dernier | équipe 2601 du jeu de test (rosters 3963 sans war, 4217 et 4642), session sur 28695 Sheidow (roster 4642) ou 20230 Fraude (roster 4217, Admin s'il n'est pas manager) | ✅ T-SESSION |
| **E-Mono** | Équipe mono-roster | équipe 874 (roster 3931, ex. 18595 Larii) ou 3240 (roster 4031, ex. 16304 Hope) | ✅ T-SESSION |
| **C-SansRoster** | Joueur MKCentral sans roster mkworld | ids vérifiés sur MKCentral sans roster mkworld : 17360, 22094, 13110, 4511, 58431 (équipe 874, roster mk8dx seulement ; liste complète : `test-data/JOUEURS_MATRICE.md`) ; matrice : toast « Pas de roster mkworld » ; cas `manuel`/`semi` (le login OAuth reste non simulable) | ✅ T-SESSION + 🔧 D-SansRoster (§ 0.6) |
| **C-DiscordNonLié** | Compte Discord non lié à MKCentral | session Debug avec la case « Discord non lié » cochée (`discordId` vide) | ✅ T-SESSION |
| **T-RevokeDiscord** | Outil Debug « Révoquer le token Discord » | menu Debug / Matrice › « Invalider le token Discord » | — |
| **C-SansAvatar** | Joueurs sans avatar : Hope (16304), mattias08 (54894) | sessions Debug sur 16304 / 54894 (équipe 3240, roster 4031) | ✅ T-SESSION |
| **S-Matrice** | Mode matrice (compte multi-équipes) | bascule de session Debug entre joueurs du jeu de test (ex. 28695 Sheidow, 20230 Fraude, 18595 Larii) ; profils disponibles : `test-data/JOUEURS_MATRICE.md` | ✅ T-SESSION |
| **T-Dédiée** | Équipe dédiée aux cas destructifs (saisons, purge, rôles) | équipe 3240 (6 joueurs : 20624, 16304, 54894, 19923, 16291, 4955 ; 4 saisons) ; remise à zéro = réimport de ses nœuds (`/wars/4031`, `/seasons/3240`, `/users/3240`, `/newAllies/3240`) | ✅ T-IMPORT (`rtdb.py import --team 3240`) |
| **I-Neuf** | Installation neuve / données effacées | `adb uninstall` puis `install`, ou `pm clear` | — |
| **I-Ancienne** | Mise à jour par-dessus une ancienne version | `adb install -r` de deux APK successifs | APK ancien à fournir |
| **N-Avion** | Réseau coupé / rétabli, réseau instable | `adb shell cmd connectivity airplane-mode enable|disable` (ou `svc wifi/data`) | — |
| **P-Proxy** | Proxy HTTP(S) sur l'hôte (mitmproxy) pour compter ou bloquer les requêtes vers `mkcentral.com` | `mitmdump --listen-port 8080` sur l'hôte ; émulateur : `adb shell settings put global http_proxy 10.0.2.2:8080` (appareil physique : IP de l'hôte) ; retrait : `adb shell settings put global http_proxy :0`. **Comptage** : lignes `mkcentral.com` de la sortie de `mitmdump` (sans CA système, l'app refuse le TLS : on ne compte que les connexions `CONNECT`, une par requête sans keep-alive ; verdict confirmé par un humain). **Blocage** : addon `mitmdump -s` qui coupe (hook `http_connect`, kill du `CONNECT`) les seuls flux `mkcentral.com`, la RTDB Firebase continuant de répondre | outil hôte, hors scripts du dépôt |
| **RC-MinVer** | Remote Config `minimumVersion` > ou ≤ `versionCode` | publication via l'API REST Remote Config | ✅ T-RC (`rtdb.py rc`, § 0.6) |
| **W-EnCours** | War en cours (état de reprise) | créée par l'agent en UI, ou `currentWars` posé via REST | — |
| **X-Locale** | Langue du téléphone | `adb shell cmd locale set-app-locales fr.harmoniamk.statsmkworld --locales en` ; thème : `adb shell cmd uimode night yes|no` | — |
| **X-Horloge** | Heure / fuseau du téléphone | `adb shell settings put global auto_time 0` puis `date` ; `adb shell service call alarm 3 s16 <TZ>` | — |
| **D-Volumineux** | Équipe de 200+ wars | équipes 874, 2601 et 3240 du jeu de test (400 à 500 wars chacune, #279) | — |
| **B-Release** | Build release signé | fourni par l'humain | hors agent |
| **Console** | Console Firebase (Auth, règles, RTDB) | lecture REST / `firebase` CLI quand c'est possible, sinon `semi` | 🔧 T-CONSOLE (accès service account) |

### 0.2 Données de départ

- Base de test : jeu de `test-data/` importé (équipes 874, 2601, 3240, 3266 ; 12p uniquement). Il contient : saisons closes + en cours, 400 à 500 wars 12p par équipe (≈ 100 à 125 par saison ; amicales / officielles, V/N/D, 2 nuls par équipe, pénalités, joueurs remplacés, circuits inégaux), alliés, plus l'équipe 3266 (3 membres : saison vide, saison à 1 war). Chaque situation de données dont dépend un cas est portée par une war « scénario » tracée dans `ATTENDUS.md`.
- **État initial** : l'agent capture (dump UI + capture) l'Accueil et les Classements avant chaque grappe sensible, pour comparaison.

#### Joueurs du jeu de test

Source : `test-data/users.json` (nœud `/users`, rôle) ; roster d'après `test-data/gen_rtdb.py` (`P3931`, `P4642`, `P4217`, `P3963`, `P4031`, `P4076`). Les prérequis `C-*`, `E-*`, `S-Matrice`, `T-Dédiée` citent ces **id**. `discordId` est vide partout (renseigné par l'app à la connexion).

La colonne « Rôle » vaut **avant toute synchro** : la synchro (dont toute ouverture de session) écrit Leader pour un leader ou manager MKCentral, repasse Membre un Leader sans ce statut et conserve sinon le rôle (statuts : `test-data/JOUEURS_MATRICE.md`). L'effet dure jusqu'au réimport de `/users`.

| id | Pseudo | Équipe | Roster mkworld | Rôle |
|---|---|---|---|---|
| 71991 | AFtt11 | 874 | 3931 | Membre |
| 23402 | Aiko | 874 | 3931 | Membre |
| 6108 | Arthug | 874 | 3931 | Membre |
| 53558 | Avend | 874 | 3931 | Membre |
| 23217 | Chris / Xooo | 874 | 3931 | Membre |
| 5052 | Guyal | 874 | 3931 | Admin |
| 18595 | Larii | 874 | 3931 | Leader |
| 6101 | Leviossah | 874 | 3931 | Membre |
| 54540 | Louloutre | 874 | 3931 | Membre |
| 13963 | Marss | 874 | 3931 | Leader |
| 26648 | Nosta | 874 | 3931 | Admin |
| 5540 | nsdive | 874 | 3931 | Membre |
| 7617 | Royal45 | 874 | 3931 | Membre |
| 14533 | Spara | 874 | 3931 | Membre |
| 61506 | Symen | 874 | 3931 | Membre |
| 17470 | Vava / Ahri / Spirit | 874 | 3931 | Membre |
| 55508 | Zρh | 874 | 3931 | Membre |
| 28695 | Sheidow / Useless | 2601 | 4642 | Leader |
| 36237 | Aqua / Hiroto Kiyama | 2601 | 4642 | Membre |
| 28234 | Daisam/Pawmot | 2601 | 4642 | Membre |
| 22520 | anto | 2601 | 4642 | Membre |
| 83102 | dipshaaLex | 2601 | 4642 | Membre |
| 17774 | Fireball | 2601 | 4642 | Membre |
| 68381 | georgio / gio | 2601 | 4642 | Membre |
| 45 | Joubak | 2601 | 4642 | Membre |
| 27712 | Maze/SadHam/Zagreus | 2601 | 4642 | Membre |
| 56124 | MeøwZz/Zenøn/Beerus | 2601 | 4642 | Membre |
| 68897 | Nvga | 2601 | 4642 | Membre |
| 4429 | Rune/ovant | 2601 | 4642 | Membre |
| 20230 | Fraude | 2601 | 4217 | Admin |
| 67946 | Aruo / Limule Tempest | 2601 | 4217 | Membre |
| 23081 | Azrok | 2601 | 4217 | Membre |
| 8787 | Kuru / Yuta Okkotsu | 2601 | 4217 | Leader |
| 71 | Luis/Origin | 2601 | 4217 | Membre |
| 42592 | Nissou | 2601 | 4217 | Membre |
| 35438 | norsk | 2601 | 4217 | Membre |
| 9708 | Piero | 2601 | 4217 | Membre |
| 9944 | RhayKou | 2601 | 4217 | Membre |
| 9643 | wox | 2601 | 4217 | Membre |
| 42065 | Yotano / Grotono | 2601 | 4217 | Membre |
| 12374 | Gohna | 2601 | 3963 (Leaf Blade, sans war) | Membre |
| 43429 | key | 2601 | 3963 (Leaf Blade, sans war) | Membre |
| 251 | Phenix | 2601 | 3963 (Leaf Blade, sans war) | Membre |
| 374 | Tøopa | 2601 | 3963 (Leaf Blade, sans war) | Membre |
| 62790 | iKamZ | 3266 | 4076 | Leader |
| 76090 | Kira | 3266 | 4076 | Membre |
| 9478 | Razmo | 3266 | 4076 | Membre |
| 20624 | citystar | 3240 | 4031 | Membre |
| 16304 | Hope | 3240 | 4031 | Leader |
| 54894 | mattias08 | 3240 | 4031 | Membre |
| 19923 | Miku/Kirara/Jacopo | 3240 | 4031 | Membre |
| 16291 | Syan | 3240 | 4031 | Membre |
| 4955 | Xiconnu/Orochi | 3240 | 4031 | Membre |

**Joueur sans roster mkworld (`C-SansRoster`)** : des joueurs MKCentral sans roster mkworld sont identifiés et vérifiés (17360 LRDB, 22094 Daraen, 13110 KirxshA, 4511 MXL, 58431 Shogui : roster mk8dx de l'équipe 874 uniquement ; cf. `test-data/JOUEURS_MATRICE.md`), mais ils n'ont pas de données RTDB et le login OAuth reste non simulable : CT-3.12 reste `manuel` et CT-3.13 `semi` (Accueil atteint sans roster, aucune écriture RTDB). Les 4 joueurs de l'équipe 2601 listés au roster 3963 (12374 Gohna, 43429 key, 251 Phenix, 374 Tøopa) **ont** un roster mkworld (Leaf Blade, sans aucune war : cas « dernier roster sans war »).

### 0.3 Grappes, ordre et isolation

L'agent regroupe les cas par **grappe** (champ `Grappe`) et lance les grappes dans l'ordre ci-dessous. Dans une grappe, l'ordre des cas est libre sauf mention `Prérequis : CT-x.y`.

| Grappe | Contenu | Remise à zéro entre cas |
|---|---|---|
| `G-LECTURE` | Consultation seule du jeu importé (stats, listes, navigation) | aucune ; relancer l'app suffit |
| `G-WAR` | Création / saisie / édition / validation / annulation de wars | annuler toute war en cours ; à la fin de la grappe, réimporter `/wars/<roster>` de l'équipe utilisée |
| `G-RESEAU` | Coupures réseau, mode avion, portail captif | **rétablir le réseau** (`airplane-mode disable`) avant le cas suivant, quel que soit le résultat |
| `G-SYSTEME` | Langue, thème, heure, fuseau | restaurer langue, thème, `auto_time` / fuseau après chaque cas |
| `G-DESTRUCTIF` | Saisons, purge, rôles, déconnexion, suppression | **uniquement sur `T-Dédiée`** ; réimport complet de l'équipe dédiée + `pm clear` après chaque cas |
| `G-FIXTURES` | Cas de lecture sur les wars pré-injectées (`D-Fixtures`) : CT-12.4, CT-22.3, CT-24.3, 24.5, 24.7, 24.9, 24.13, 24.14 | **injecter** les fixtures au début de la grappe (`rtdb.py fixtures --allow-team 874`) ; **à la fin**, réimporter `/wars/3931` (elles décalent la saison 4 : 105 → 110 wars) |

Règles complémentaires :

1. Ordre des grappes : `G-LECTURE` → `G-WAR` → `G-RESEAU` → `G-SYSTEME` → `G-DESTRUCTIF` → `G-FIXTURES` ; les parcours du pôle 24 en dernier (ils réimportent tout au départ). `G-FIXTURES` passe après tous les cas qui citent les volumes du jeu de base (S4 = 105 wars, 55-0-50) : jamais de fixtures injectées avant.
2. Un cas `Prérequis : CT-x.y` n'est lancé que si `CT-x.y` est OK ; sinon il est `bloqué` (non joué).
3. Une anomalie = n° du cas, appareil, version (`Profil › Joueur`), étapes, capture + extrait du dump UI.
4. Aucun cas destructif sur une équipe de production.
5. **Lots à état partagé** (regroupement en lots, pas une fusion de fiches : une fiche et un verdict par cas) : des cas qui lisent le même état se jouent d'une traite, sans `clear`, import ni changement de matrice entre eux, chacun gardant son verdict : CT-7.5 / 7.7 / 7.9, CT-15.4 / 15.5, CT-17.12 / 17.13, CT-25.39 / 40 / 41. Dans une grappe, regrouper aussi par matrice joueur (une incarnation par joueur) et par prérequis commun.
6. **Captures** : réservées aux `ko` et aux `semi` ; un `ok` `auto` / `auto-script` n'en produit pas.
7. **Bloqués d'avance** : un prérequis déjà constaté irréalisable (outil 🔧 manquant, 2ᵉ appareil absent…) marque d'emblée tous les cas qui en dépendent `bloque`, sans le retenter.

### 0.4 Classes d'exécution

Étiquette `Exécution` portée par chaque cas :

| Classe | Sens | Qui tranche |
|---|---|---|
| `auto` | Étapes et attendus **entièrement** pilotables par adb + dump UI | l'agent, seul |
| `auto-script` | Comme `auto`, mais exige une préparation scriptée (import, Remote Config, mode avion, 2ᵉ émulateur, session Debug, horloge…) | l'agent, via les prérequis du § 0.1 |
| `semi` | L'agent exécute et collecte (dump, capture) mais une partie du verdict est **visuelle** ou dépend d'un accès humain (OAuth Discord, console) | l'agent propose, un humain confirme |
| `manuel` | Non automatisable ; **`Raison` obligatoire** | un humain |

Contrat d'un cas `auto` / `auto-script` : `Prérequis réf.` = identifiants du § 0.1 ; **Étapes** = actions atomiques numérotées (un geste ou une commande adb chacune) ; **Attendu** = assertions observables dans le dump UI (texte, présence, état d'un élément) ou une commande de lecture (`adb logcat`, REST) — jamais un jugement subjectif.

### 0.5 Format des résultats

Le HTML exporte un JSON `{ "r": { "CT-x.y": {…} }, "m": {…} }` (identique à `resultats/*.json`). L'agent produit **le même format**, avec des clés facultatives en plus, importables telles quelles (bouton *Importer*) :

| Clé de `r["CT-x.y"]` | Type | Sens |
|---|---|---|
| `v` | `ok` \| `ko` \| `na` \| `` | verdict ; `na` = **N/A v1** (hors périmètre, exclu des totaux) |
| `n` | texte | note : écart observé |
| `d` | entier | durée du cas en ms (affichée en mm:ss.SSS dans l'Annexe A) |
| `adb` | `{ "n", "ms" }` | appels `recette_adb.py` du cas et temps adb cumulé en ms (`recette_timing.py case <id>`) ; facultatif, agent seulement |
| `by` | `auto` \| `semi` \| `manuel` | **qui a rendu le verdict** (un cas `auto` confirmé par un humain : `semi`) |
| `cap` | chemin / URL | capture d'écran du moment de l'assertion |
| `dump` | texte | extrait du `uiautomator dump` ayant servi à l'assertion |

`m` : `date`, `version`, `tester` (= `agent <modèle>` pour l'agent), `decision`. Clé top-level `x` (facultative) : `{ "CT-x.y": { "etat": "bloque" | "non-execute" | "na", "raison": "…" } }` pour les cas que l'agent n'a pas joués (`bloque` : prérequis irréalisable, outil 🔧 manquant ; `non-execute` : cas `manuel` ; `na` : hors périmètre v1 ou non atteignable, exclu des totaux) ; ils restent absents de `r`. Un cas non joué sans entrée `x` (grappe sautée, prérequis KO) est simplement absent. Les clés inconnues sont conservées à l'export.

Le HTML filtre par classe (`auto` / `auto-script` / `semi` / `manuel`) et affiche `by`, `cap` et `dump` quand ils sont présents.

### 0.6 Outils et scripts manquants (à ticketer)

Hors périmètre de ce cahier ; chacun débloque des cas `auto-script` / `auto`.

| Outil | Rôle | Cas concernés |
|---|---|---|
| ✅ **T-SESSION** — session Debug par joueur et rôle (#337) | Écran de connexion › « Debug » › id joueur › « Se connecter » (option « Discord non lié ») ; même `LoginUseCase` que le login réel, build debug seulement | prérequis `C-*`, `E-*`, `S-Matrice` (≈ 150 cas) |
| ✅ **T-IMPORT** — `.claude/scripts/rtdb.py` (compte de service : `get`/`put`/`patch`/`delete`, `export`, `import` global ou `--team`) ; config `RTDB_SA_JSON` + `RTDB_URL` (env ou `local.properties`) ; écriture limitée à l'équipe 3240 sauf `--allow-team` (exception : `currentWars/<rosterId>` d'un roster de test, toujours autorisé) ; clé à générer par l'utilisateur | Préparer et remettre à zéro la base de test, lire/écrire la RTDB (cas 🔥) | `D-Import`, `T-Dédiée`, grappes `G-WAR` / `G-DESTRUCTIF` |
| ✅ **T-RC** — `rtdb.py rc get` / `set minimumVersion <n>` / `restore` | Lire, poser puis restaurer `minimumVersion` | CT-2.1 à CT-2.3 |
| 🔧 **T-2EMU** — lancement de 2 émulateurs | Cas multi-appareils | `A2`, CT-24.2, CT-24.11 |
| 🔧 **T-CONSOLE** — lecture Auth / règles via service account | Pôle 23 et cas 🔥 | CT-23.1, CT-23.2 |
| ✅ **Vider l'équipe (DataStore)** (menu Debug, #338) | Efface le seul proto équipe MKCentral (`mkc_team.pb`) ; joueur, token, préférences et war en cours conservés (pas de déconnexion) ; toast « Équipe vidée » | CT-15.17 |
| ✅ **Vider l'équipe au prochain démarrage de war** (menu Debug, #361) | Arme un drapeau (toast « Équipe vidée au prochain démarrage de war ») ; le proto équipe est vidé au clic sur « Démarrer la war » (puis drapeau désarmé), l'assistant restant utilisable | CT-8.3 |
| ✅ **T-RevokeDiscord** — « Invalider le token Discord » (menu Debug, #338) | Remplace le token par `invalid_token` : force le chemin « token expiré » | CT-3.17 |
| ✅ **Supprimer un joueur de Room** (menu Debug, #338) | Supprime le joueur dont l'id est saisi dans le champ de la ligne (Room seule, pas la RTDB) | CT-11.20 |
| 🔧 **D-SansRoster** — joueur de test sans roster mkworld | Ids identifiés dans MKCentral (cf. `JOUEURS_MATRICE.md`) ; reste à simuler une connexion OAuth pour l'un d'eux | `C-SansRoster`, CT-3.12, CT-3.13 |
| ✅ **Créer une war de test** (menu Debug, #281) — en cours ou terminée non validée, résultat, éclairs, pénalité, remplacement | Prépare une war en cours sans saisie manuelle. Passe par l'UI du menu Debug (bottomsheet « Créer une war de test » : terminée ou non, victoire / défaite, éclairs, pénalité, remplacement) ; la création est refusée tant qu'une war est en cours | cas de war en cours, de validation et de stats |
| 🔧 Réinitialiser l'état d'un joueur (rôle, `currentWar`) | confort, reprise | cas de droits et de reprise |

### 0.7 Limites de l'environnement de test

- **Portrait** sur téléphone (sous 600 dp de large, ou jusqu'à Android 15) ; tablettes et pliables ouverts sous Android 16+ pivotent (accepté, sans mise en page dédiée) : rotation et paysage testés sur ces seuls appareils (CT-8.32, CT-20.4, CT-20.13).
- **Pas de roster MKWorld** : l'inscription aboutit (Accueil atteint) sans écriture sous `users/` ; le bouton de création de war reste masqué (CT-3.13).
- **Actions réservées à l'admin MKCentral** (renommage de joueur, tag d'équipe, départ de roster, transferts) : le site MKCentral tourne en production, ces cas ne peuvent pas être testés (`manuel`).
- **OAuth Discord réel** : non automatisable ; les cas d'identité passent par la session Debug (`T-SESSION`) ou restent `semi`.
- **24p** et **accessibilité** non gérés : cas regroupés dans deux pôles à part, **N/A v1** (hors périmètre, exclus des totaux).
- **Rédaction des cas** : tous les pôles sont au format exécutable (actions atomiques, assertions observables) ; les pôles 26 et 27 restent N/A v1.
- **Une seule personne édite une war** (son créateur) : pas de cas de saisie concurrente.

---

## 1. Test de fumée

> Les 16 cas à dérouler **en premier** : si l'un échoue, inutile de poursuivre la recette complète. Un build « candidat release » doit passer ce parcours.

| Cas | Intitulé |
|---|---|
| CT-2.3 | Démarrage nominal inchangé |
| CT-3.9 | Reconnexion d'un Admin : rôle conservé |
| CT-4.13 | Mode matrice nominal |
| CT-6.8 | Bascule Moi / Équipe |
| CT-7.10 | Détail de war : carte de score |
| CT-8.5 | Parcours nominal |
| CT-9.2 | Apparition et mise à jour en direct |
| CT-11.2 | Choix du circuit : affichage |
| CT-11.5 | Résumé : score de la course |
| CT-10.5 | Pénalités : montants et cibles |
| CT-12.2 | Victoire 12p |
| CT-14.7 | Bilan : winrate et V/N/D |
| CT-15.2 | Joueurs : Membres et Alliés |
| CT-4.15 | Rafraîchir les données : nominal |
| CT-13.6 | Génération HLorenzi : nominal et aperçu |
| CT-3.22 | Déconnexion : confirmation |

---

## 2. Démarrage, mise à jour et compatibilité

> **Périmètre** : Lancement de l'app, écran « mise à jour requise », démarrage hors-ligne, versions d'Android et mises à jour avec données existantes.

### CT-2.1 — Mise à jour requise : splash relâché  📱🔥 `#116` `#296`
- **Étapes** : 1. Publier `minimumVersion` = `versionCode` installé + 1 (REST Remote Config, `RC-MinVer`). 2. `adb shell am force-stop fr.harmoniamk.statsmkworld`. 3. `adb shell monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1`. 4. Attendre 10 s ; dump UI ; capture.
- **Attendu** : après 4 : le dump contient « Mise à jour nécessaire » et « L'application a besoin d'une mise à jour pour continuer à fonctionner correctement. » ; il contient les boutons « Mettre à jour » et « Fermer » ; l'écran n'est pas resté figé sur le splash (le dump n'est pas vide de texte). Restaurer ensuite `minimumVersion` ≤ `versionCode`.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `RC-MinVer`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : la publication de `minimumVersion` (`rtdb.py rc`) modifie une configuration distante partagée, laissée à l'humain
- [ ] OK [ ] KO

### CT-2.2 — Mise à jour requise : boutons  📱 `#116` `#296`
- **Prérequis** : CT-2.1 (dialogue affiché).
- **Étapes** : 1. Appuyer sur « Mettre à jour » ; dump et capture. 2. Revenir à l'app (`adb shell input keyevent KEYCODE_BACK`), la rouvrir si besoin. 3. Appuyer sur « Fermer » ; `adb shell pidof fr.harmoniamk.statsmkworld`.
- **Attendu** : après 1 : le Play Store s'ouvre sur la fiche de l'app (verdict visuel) ; après 3 : l'app n'est plus au premier plan (dump hors de l'app, ou `pidof` vide).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `RC-MinVer`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : dépend de CT-2.1 (`minimumVersion` publié par l'humain) ; l'ouverture du Play Store se juge à la capture
- [ ] OK [ ] KO

### CT-2.3 — Démarrage nominal inchangé  📱 `#116` `#294` `#296` `#452`
- **Prérequis** : `minimumVersion` ≤ `versionCode`.
- **Étapes** : 1. `adb shell am force-stop fr.harmoniamk.statsmkworld`. 2. `adb shell monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1`. 3. Attendre l'écran Accueil (dump : texte « Momentum »). 4. Dump UI complet. 5. Profil › « Se déconnecter » › (dialogue) « Déconnexion ». 6. Répéter 1 et 2. 7. Attendre l'écran de connexion (dump).
- **Attendu** : après 3 : le dump contient « Momentum » ; après 4 : il ne contient ni « Mise à jour nécessaire » ni « L'application a besoin d'une mise à jour » ; après 7 : l'écran de connexion est affiché (aucun « Momentum »).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `RC-MinVer`, `C-Leader` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-2.4 — Lancement hors-ligne  📱🎯 `#115` `#270` `#296`
- **Étapes** : 1. Session `C-Leader`, Accueil affiché (dump contenant « Momentum »). 2. `adb shell cmd connectivity airplane-mode enable`. 3. `adb shell am force-stop fr.harmoniamk.statsmkworld`. 4. `adb shell monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1`. 5. Attendre 15 s ; dump UI ; capture. 6. `adb shell cmd connectivity airplane-mode disable`.
- **Attendu** : après 5 : le dump contient « Momentum » (Accueil sorti du loader, données Room) et au moins un pseudo de joueur du jeu de test ; il ne contient pas « Mise à jour nécessaire » ; `adb shell pidof fr.harmoniamk.statsmkworld` renvoie un pid (aucun crash).
- **Note #270** : le listener de war en cours est amorcé à vide ; hors ligne, l'Accueil sort du loader avec les données Room. Le constat KO du 20/12 (loader sans fin) est corrigé par #270.
- **Note #115** : le gating de version active les valeurs Remote Config déjà fetchées puis borne le fetch à 3 s ; hors ligne, le routage n'attend donc pas plus de ~3 s et la dernière valeur `minimumVersion` connue (ou le défaut) s'applique.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-2.5 — Premier lancement hors-ligne  📱🎯 `#296`
- **Étapes** : 1. `adb uninstall fr.harmoniamk.statsmkworld` puis `adb install` de l'APK debug (`I-Neuf`). 2. `adb shell cmd connectivity airplane-mode enable`. 3. `adb shell monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1`. 4. Attendre 10 s ; dump UI ; capture. 5. `adb shell pidof fr.harmoniamk.statsmkworld`. 6. `adb shell cmd connectivity airplane-mode disable`.
- **Attendu** : après 4 : le dump affiche l'onboarding (« Bienvenue ! », bouton « Suivant ») ; il ne contient pas « Momentum » ; après 5 : un pid est renvoyé (aucun crash, aucun dialogue « … has stopped »). Écart accepté (recette 20/12) : hors ligne, la page OAuth Discord ne s'affiche pas et l'écran reste sur l'onboarding ; aucun message d'erreur n'est exigé.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `I-Neuf`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-2.6 — Mise à jour de l'app avec données existantes  📱🎯 `#296` `#450`
- **Étapes** : 1. Installer l'ancienne version, utiliser, puis installer la nouvelle par-dessus (sans désinstaller). 2. Lancer l'app.
- **Attendu** : pas de crash au 1ᵉʳ lancement ; depuis une version en base Room 10, la base locale est conservée (migration vers 11 : données lisibles avant toute synchro) ; depuis une version antérieure à 10, elle est vidée (migration destructive) puis entièrement resynchronisée ; après synchro, Accueil et statistiques identiques à avant la mise à jour ; réglages et session (DataStore) conservés.
- **Exécution** : `manuel` · **Prérequis réf.** : `I-Ancienne`, `B-Release` · **Grappe** : `G-LECTURE` · **Raison** : l'ancien APK et le build release signé sont fournis par l'humain (aucun APK ancien disponible pour l'agent, § 0.1)
- [ ] OK [ ] KO

### CT-2.7 — Plusieurs versions d'Android  📱 `#296`
- **Étapes** : 1. Créer 4 AVD (`avdmanager`) : Android 9 (minSdk 28), 12, 14 et la dernière ; installer l'APK sur chacun (`adb -s <avd> install -r`). 2. Sur chaque AVD, dérouler le test de fumée (§ 1).
- **Attendu** : sur chaque AVD, tous les cas du test de fumée sont OK, comme sur l'émulateur principal ; aucun crash (`adb -s <avd> logcat -d -s AndroidRuntime` vide) ; la demande de permission de notification n'apparaît que sur Android 13+ (cf. CT-5.3, CT-5.5).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1` (APK installé sur chaque AVD, § 0.1), `C-Leader`, `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : création et pilotage de 4 AVD par l'humain (l'agent ne dispose que de l'appareil fourni)
- [ ] OK [ ] KO

### CT-2.8 — Mise à jour requise : lien de retour OAuth  📱🎯  `#439`
- **Étapes** : 1. Publier `minimumVersion` = `versionCode` + 1. 2. `am force-stop`. 3. Ouvrir le lien `https://statsmkworld.com/?code=test` (`am start -a android.intent.action.VIEW -d …`). 4. Attendre 10 s ; dump. 5. Restaurer `minimumVersion`.
- **Attendu** : le dialogue « Mise à jour nécessaire » reste affiché et bloque l'app ; l'écran d'inscription n'apparaît pas.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `RC-MinVer` · **Grappe** : `G-LECTURE` · **Raison** : publication Remote Config par l'humain
- [ ] OK [ ] KO

### CT-2.9 — Splash sur un réseau connecté mais muet  📱🎯 `#437`
- **Étapes** : 1. Réinstaller l'app (`I-Neuf`). 2. Proxy retenant toutes les requêtes sans répondre (appareil toujours « connecté »). 3. Lancer l'app ; attendre 20 s ; dump. 4. Retirer le proxy.
- **Attendu** : le splash est quitté : l'onboarding (« Bienvenue ! ») s'affiche.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : réseau muet simulé par proxy
- [ ] OK [ ] KO

### CT-2.10 — Splash sans utilisateur Firebase sur réseau muet  📱🎯  `#520`
- **Étapes** : 1. Session ouverte sans utilisateur Firebase ; réseau connecté mais muet. 2. Lancer l'app ; chronométrer le splash.
- **Attendu** : le splash se ferme après 3 s au plus de Remote Config : l'auth anonyme n'est pas attendue.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-RESEAU` · **Raison** : réseau muet à provoquer
- [ ] OK [ ] KO

### CT-2.11 — Icône du splash sur Android 9 à 11  📱🎯  `#520`
- **Étapes** : 1. Émulateur Android 9, 10 ou 11 : lancer l'app à froid ; capture du splash.
- **Attendu** : le logo de l'app est affiché, pas l'icône Android générique.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-2.12 — War en cours affichée après une authentification lente  📱🎯 `#520`
- **Étapes** : 1. Session ouverte sans utilisateur Firebase, war en cours dans l'équipe ; réseau lent (auth anonyme sous 10 s). 2. Lancer l'app ; observer l'Accueil.
- **Attendu** : l'Accueil s'affiche sans attendre l'auth ; la bannière « En direct » apparaît ensuite, sans relancer l'app.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-RESEAU` · **Raison** : réseau lent à provoquer
- [ ] OK [ ] KO

### CT-2.13 — Fichiers `war.pb` ou `mkc_*.pb` corrompus  📱🎯
- **Étapes** : 1. Session ouverte ; `force-stop`. 2. Via `run-as`, écraser `files/datastore/war.pb` par des octets quelconques ; relancer deux fois. 3. Idem pour `mkc_player.pb` puis `mkc_team.pb`.
- **Attendu** : l'app démarre sans planter, sur la valeur par défaut du fichier corrompu.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : manipulation du stockage
- [ ] OK [ ] KO

### CT-2.14 — Transfert d'appareil à appareil (Android 12+)  📱
- **Étapes** : 1. Session ouverte sur un téléphone Android 12+. 2. Transférer les données vers un second téléphone (assistant de configuration). 3. Ouvrir l'app sur le second.
- **Attendu** : l'app est déconnectée, sans jeton ni base locale.
- **Exécution** : `manuel` · **Prérequis réf.** : `B-Release` · **Grappe** : `G-LECTURE` · **Raison** : deux téléphones physiques et transfert système
- [ ] OK [ ] KO

### CT-2.15 — « Mettre à jour » sans Play Store ni navigateur  📱🎯

- **Étapes** : 1. Publier un `minimumVersion` supérieur au `versionCode` (`rtdb.py rc set minimumVersion <n>`). 2. Désactiver le Play Store et les navigateurs de l'émulateur (`pm disable-user`). 3. Lancer l'app ; « Mettre à jour » ; capture ; `pidof`. 4. Réactiver ; `rtdb.py rc restore`.
- **Attendu** : après 3 : le message « Aucune application ne permet d'ouvrir cette page. » ; le dialogue reste affiché ; `pidof` non vide.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `RC-MinVer` · **Grappe** : `G-SYSTEME` · **Raison** : le toast se juge à la capture
- [ ] OK [ ] KO

---

## 3. Connexion Discord et inscription

> **Périmètre** : Parcours OAuth, échange de token, inscription MKCentral, rôles à la connexion, déconnexion et appareils partagés.
> **Prérequis commun** : tout cas avec une connexion Discord réelle ou une révocation exige les Cloud Functions déployées (`F-Discord`, § 0.1) ; sans elles, la connexion finit sur « Oups ! ».

### CT-3.1 — Un seul échange de token par code  📱🧰 `#189` `#297` `#439` `#126`
- **Prérequis** : compte Discord lié à un joueur MKCentral, non connecté (`adb shell pm clear fr.harmoniamk.statsmkworld`).
- **Étapes** : 1. `adb logcat -c`. 2. Lancer l'app (`monkey`), parcourir l'onboarding jusqu'à « Connexion via Discord », appuyer sur « Connexion ». 3. **Humain** : autoriser l'app sur Discord. 4. Dès le retour dans l'app (dump contenant « Recherche du profil »), `adb shell input keyevent KEYCODE_BACK`. 5. Rouvrir l'app (`monkey`) ; attendre 15 s ; dump ; capture. 6. Répéter 3 à 5 en remplaçant l'appui sur retour par `adb shell input keyevent KEYCODE_HOME`.
- **Attendu** : après 5 et 6 : le dump contient soit « Tout est prêt ! » puis « Momentum » (inscription reprise sur « Recherche du profil »), soit l'onboarding (session non ouverte) ; il ne contient **pas** « Momentum » avec des listes vides (verdict sur la capture : Accueil sans war ni joueur = KO) ; aucun « Oups ! » dû à un code déjà consommé (un second échange du même code échouerait et afficherait « Oups ! »).
- **Constat recette 20/12** : KO. Après un retour pendant la recherche du joueur, l'app revient connectée mais la base locale est vide. La rotation de l'écran n'est plus testée (app verrouillée en portrait).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `F-Discord`, `I-Neuf`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : OAuth Discord interactif (identifiants réels) ; l'agent exécute 1 à 2 et 4 à 6, l'humain fait 3 et tranche sur la capture
- [ ] OK [ ] KO

### CT-3.2 — Compte Discord non lié à MKCentral  📱 `#189` `#297`
- **Prérequis** : compte Discord **non** lié à un profil MKCentral.
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld`. 2. Lancer l'app (`monkey`), parcourir l'onboarding, appuyer sur « Connexion ». 3. **Humain** : autoriser l'app avec le compte non lié. 4. Attendre 15 s ; dump ; capture. 5. Appuyer sur « Recommencer » ; dump.
- **Attendu** : après 4 : le dump contient « Oups ! », le texte « Une erreur est survenue durant la recherche de ton profil MKCentral » et le bouton « Recommencer » ; il ne contient plus « Recherche du profil » (pas de blocage) ; après 5 : le dump contient « Connexion via Discord » et le bouton « Connexion » (flux relancé proprement).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf`, `C-DiscordNonLié`, `F-Discord`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : OAuth Discord interactif (identifiants réels) ; l'humain fait 3, l'agent assert 4 et 5
- [ ] OK [ ] KO

### CT-3.3 — Échec réseau à l'échange du token  📱 `#189` `#297` `#126`
- **Prérequis** : compte Discord lié à MKCentral.
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld`. 2. Lancer l'app (`monkey`), parcourir l'onboarding, appuyer sur « Connexion ». 3. **Humain** : valider l'autorisation Discord ; **dès** le retour de la page Discord, l'humain annonce « go ». 4. Sur « go » : `adb shell cmd connectivity airplane-mode enable`. 5. Attendre 120 s au plus ; dump ; capture. 6. `adb shell cmd connectivity airplane-mode disable` ; attendre 5 s. 7. Appuyer sur « Recommencer » ; dump.
- **Attendu** : après 5 : le dump contient « Oups ! » et « Recommencer » (aucun écran figé sur « Recherche du profil », `adb shell pidof fr.harmoniamk.statsmkworld` renvoie un pid) ; après 7 : le dump contient « Connexion via Discord » ; une nouvelle connexion aboutit ensuite (« Tout est prêt ! »).
- **Note** : la coupure porte sur l'appel à la Cloud Function `exchangeDiscordCode` ; l'échec peut prendre jusqu'à 60 s (délai de l'appel), auxquelles s'ajoute l'attente de l'authentification anonyme si elle manque encore.
- **Constat recette 20/12** : KO, relevé avant le passage par la Cloud Function ; à rejouer.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `F-Discord`, `I-Neuf`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : OAuth Discord interactif (identifiants réels) et coupure au bon moment, synchronisée avec l'humain ; verdict confirmé sur la capture
- [ ] OK [ ] KO

### CT-3.4 — Configuration et scopes OAuth  🧰 `#189` `#297` `#439` `#126` `#534`
- **Étapes** : 1. `grep -rn "client_id\|redirect_uri" app/src/main/java`. 2. `grep -n "scope\|state" app/src/main/java/fr/harmoniamk/statsmkworld/api/DiscordApi.kt` ; `grep -n "REDIRECT_URIS" functions/index.js`. 3. Onboarding, appuyer sur « Connexion » ; capture de l'écran d'autorisation Discord (**humain** : lire les permissions affichées).
- **Attendu** : après 1 : seules des occurrences de paramètres (`appendQueryParameter`) alimentées par une constante, `BuildConfig` ou le paramètre `state`, aucune valeur littérale de `client_id` ; après 2 : le seul scope est `identify` et l'URL d'autorisation porte un `state`, un `code_challenge` et `code_challenge_method=S256` (générés à chaque demande) ; après 3 : l'écran Discord ne liste que l'accès à l'identité (ni `guilds`, ni `email`). La liste blanche `REDIRECT_URIS` de `functions/index.js` contient `DiscordApi.REDIRECT_URI`.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf` · **Grappe** : `G-LECTURE` · **Raison** : l'écran d'autorisation Discord (3) se lit à la capture ; 1 et 2 sont automatisables
- [ ] OK [ ] KO

### CT-3.5 — Inscription sans avatar Discord  📱 `#180` `#297` `#433`
- **Prérequis** : **l'humain** utilise un vrai compte Discord **sans avatar** (avec `global_name`), lié à un joueur MKCentral (ex. 16304 Hope, 54894 mattias08) ; `C-SansAvatar` ne couvre que les données du jeu RTDB, pas le compte Discord de l'OAuth. Sans `global_name` : CT-3.24 ; sans compte réel : CT-3.25.
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld`. 2. Lancer l'app (`monkey`), parcourir l'onboarding, appuyer sur « Connexion ». 3. **Humain** : autoriser l'app sur Discord. 4. Attendre 30 s ; dump ; capture. 5. `adb shell pidof fr.harmoniamk.statsmkworld`. 6. REST : `GET users/3240/<id>.json`.
- **Attendu** : après 4 : le dump contient « Tout est prêt ! » puis « Momentum » (Accueil) ; après 5 : un pid ; `adb logcat -d -s AndroidRuntime` vide ; après 6 : le nœud existe avec `name` renseigné.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf`, `D-Import`, `C-SansAvatar` · **Grappe** : `G-LECTURE` · **Raison** : OAuth Discord interactif (identifiants réels) ; capture de l'Accueil à juger
- [ ] OK [ ] KO

### CT-3.6 — Joueur sans avatar : aucune image cassée  📱 `#180` `#297`
- **Prérequis** : session `C-SansAvatar` (16304 Hope, équipe 3240).
- **Étapes** : 1. Ouvrir Profil › Joueur ; dump ; capture. 2. Profil › Équipe › Membres ; dump ; capture de la ligne de Hope. 3. `adb shell am force-stop fr.harmoniamk.statsmkworld`, puis `monkey` ; attendre « Momentum » ; répéter 1. 4. `adb logcat -d -s AndroidRuntime`.
- **Attendu** : après 1 et 2 : le dump contient les initiales du joueur (repli de `PlayerMedallion` : pastille colorée avec initiales, la photo ne se dessine que si Coil a chargé une image) ; la capture montre la pastille colorée, ni image cassée ni zone vide (verdict visuel) ; après 3 : même dump qu'avant le redémarrage ; après 4 : aucune ligne `FATAL EXCEPTION`.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-SansAvatar` · **Grappe** : `G-LECTURE` · **Raison** : l'absence d'image cassée se juge à la capture
- [ ] OK [ ] KO

### CT-3.7 — Joueur avec tous les champs : valeurs inchangées  📱 `#180` `#297`
- **Prérequis** : session `C-Leader` (18595 Larii, équipe 874) avec avatar.
- **Étapes** : 1. Profil › Joueur ; dump → `avant.xml` ; capture. 2. `adb shell am force-stop fr.harmoniamk.statsmkworld`. 3. `adb shell monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1`. 4. Attendre « Momentum ». 5. Profil › Joueur ; dump → `apres.xml` ; capture.
- **Attendu** : après 5 : pseudo, pays et code ami lus dans le dump identiques à `avant.xml` ; avatar identique sur les deux captures (verdict visuel).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : l'avatar se compare à la capture
- [ ] OK [ ] KO

### CT-3.8 — Première connexion d'un Membre : rôle  📱🔥 `#177` `#297` `#337`
- **Prérequis** : joueur du jeu de test absent de `users/{teamId}`.
- **Étapes** : 1. REST : `DELETE users/3240/<id>.json` puis `GET users/3240/<id>.json` (renvoie `null`). 2. `adb shell pm clear fr.harmoniamk.statsmkworld`. 3. Lancer l'app ; sur l'écran de connexion, « Debug » ; saisir l'id du joueur ; « Se connecter ». 4. Attendre « Momentum ». 5. REST : `GET users/3240/<id>/role.json`.
- **Attendu** : après 5 : la réponse vaut `0` pour un Membre (`2` si le joueur est leader ou manager MKCentral, ex. 16304 Hope) ; le nœud existe.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `Console` · **Grappe** : `G-DESTRUCTIF`
- **Note #337** : la session Debug passe par `LoginUseCase`, comme le login réel (création du nœud `users/` et rôle)
- [ ] OK [ ] KO

### CT-3.9 — Reconnexion d'un Admin : rôle conservé  📱🔥 `#177` `#294` `#297` `#452`
- **Prérequis** : C-Admin (`role = 1` en RTDB).
- **Étapes** : 1. Session `C-Admin` Arthug (6108, § 0.1) : capture Profil (pastille de rôle). 2. Profil › « Se déconnecter » › (dialogue) « Déconnexion ». 3. Attendre l'écran de connexion. 4. Se reconnecter avec le même compte Discord (**action humaine**, OAuth). 5. Attendre l'Accueil. 6. Profil : dump + capture. 7. REST : `GET users/874/6108/role.json`.
- **Attendu** : après 7 : la réponse REST vaut `1` ; après 6 : le dump contient « Admin » dans la pastille de rôle (couleur bleue : jugée sur la capture) ; les actions réservées Admin sont encore présentes dans le dump.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : session Admin (§ 0.1 `C-Admin`) : le compte Discord de l'appareil n'est pas Admin, reconnexion à faire à la main
- [ ] OK [ ] KO

### CT-3.10 — Reconnexion en pleine war : `currentWar` conservé  📱🔥 `#177` `#256` `#297` `#438`
- **Prérequis** : session `C-Leader` (18595 Larii, équipe 874, roster 3931) engagé dans une war en cours (`W-EnCours`).
- **Étapes** : 1. Créer une war par l'assistant avec Larii dans la composition. 2. REST : `GET users/874/18595/currentWar.json` ; noter la valeur. 3. `adb shell pm clear fr.harmoniamk.statsmkworld`. 4. Rouvrir la session Debug sur 18595 ; attendre « Momentum ». 5. Appuyer sur la carte « War en cours » ; dump ; capture. 6. REST : `GET users/874/18595/currentWar.json`. Dès l'étape 5 et sans rafraîchir : « Course suivante », choisir un circuit, sélectionner une position pour **Larii** (joueur reconnecté) et terminer la course.
- **Attendu** : après 2 : valeur non vide ; après 5 : le dump contient « War en cours » et le pseudo « Larii » dans la war, avec les champs de saisie de position actifs (éléments cliquables) ; après 6 : la valeur est identique à celle de 2 (non effacée) ; la position de Larii est sélectionnable et enregistrée.
- **Constat recette 20/12** : KO. Le joueur n'est plus dans la war en cours : son score reste affiché correctement mais on ne peut plus lui sélectionner de position.
- **Note #256** : à la synchro puis à l'ouverture de la war en cours, l'engagement `currentWar` des joueurs de la war est rétabli en Room d'après RTDB ; un joueur absent de Room est ajouté (repli MKCentral).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-3.11 — Login avec lecture `users/` en échec  📱🔥 `#177` `#297` `#520`
- **Prérequis** : règle RTDB de la base de test refusant temporairement la lecture de `users/` (modifiée par l'humain dans la console).
- **Étapes** : 1. REST : `GET users/3240.json`, noter l'état. 2. **Humain** : poser la règle refusant la lecture de `users/`. 3. `adb shell pm clear fr.harmoniamk.statsmkworld`. 4. Onboarding, « Connexion » ; **humain** : autoriser l'app. 5. Attendre 30 s ; dump ; capture. 6. **Humain** : restaurer la règle. 7. REST : `GET users/3240.json`. 8. `am force-stop`, relancer ; dump.
- **Attendu** : après 5 : le dump contient « Oups ! » ou un message d'erreur, et `adb shell pidof fr.harmoniamk.statsmkworld` renvoie un pid (aucun crash) ; après 7 : le contenu de `users/3240` est identique à celui de 1 (aucun nœud écrit ni écrasé) ; après 8 : l'app repasse par l'inscription, jamais par l'Accueil.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `Console` · **Grappe** : `G-RESEAU` · **Raison** : OAuth Discord interactif et modification des règles RTDB (console, hors agent)
- [ ] OK [ ] KO

### CT-3.12 — Login sans roster mkworld  📱🔥 `#178` `#297` `#439` `#491`
- **Prérequis** : compte Discord lié à un joueur MKCentral sans roster mkworld (ids : `test-data/JOUEURS_MATRICE.md`).
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld`. 2. Onboarding, « Connexion » ; **humain** : autoriser l'app. 3. Attendre 30 s ; dump ; capture. 4. REST : `GET users.json?shallow=true`. 5. `am force-stop`, relancer ; dump.
- **Attendu** : après 3 : le dump contient « Tout est prêt ! » puis l'Accueil avec la salutation et le message sans roster (« Tu ne fais encore partie d'aucun roster Mario Kart World… ») (la connexion n'est pas refusée) et `adb shell pidof fr.harmoniamk.statsmkworld` renvoie un pid (pas de crash) ; après 4 : `users.json?shallow=true` n'a aucune clé nouvelle (aucun nœud créé) ; après 5 : l'Accueil, sans repasser par l'inscription.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `I-Neuf`, `D-Import`, `C-SansRoster`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : le login OAuth d'un joueur sans roster mkworld n'est pas simulable (`D-SansRoster` à ticketer) ; repasser en `auto-script` une fois un outil de session fourni
- [ ] OK [ ] KO

### CT-3.13 — Joueur sans roster MKWorld : aucune écriture RTDB parasite  📱🔥 `#166` `#178` `#186` `#297` `#439` `#491`
- **Prérequis** : **C-SansRoster**.
- **Étapes** : 1. REST : `GET users.json?shallow=true` et `GET newAllies.json?shallow=true` ; noter les clés. 2. `adb shell pm clear fr.harmoniamk.statsmkworld`. 3. Onboarding, « Connexion » ; **humain** : autoriser l'app avec le compte sans roster. 4. Attendre 30 s ; dump ; capture. 5. REST : `GET users.json?shallow=true` et `GET newAllies.json?shallow=true`. 6. Onglet « Wars » ; dump. 7. Profil : noter la date de dernière synchronisation en bas ; « Rafraîchir les données » ; captures à 1 s, 2 s, 4 s, 8 s ; dump.
- **Attendu** : après 4 : le dump contient « Tout est prêt ! » puis l'Accueil avec la salutation et le message sans roster (« Tu ne fais encore partie d'aucun roster Mario Kart World… ») (sans étape de synchro) ; après 5 : mêmes clés qu'en 1 (aucune écriture RTDB parasite) ; après 6 : les saisons sont affichées, sans bouton « + » (pas de création de war) ; après 7 : aucune capture ne montre de toast d'échec, le dump ne contient aucun libellé « Récupération… » et la date de dernière synchronisation est inchangée.
- **Remarque** : L'app se lance sans roster mais rien n'est écrit sous `users/` ; le bouton de création de war reste masqué.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf`, `D-Import`, `C-SansRoster` · **Grappe** : `G-LECTURE` · **Raison** : OAuth Discord interactif (identifiants réels) ; absence du « + » assertée par l'agent ; capture de l'Accueil à juger
- [ ] OK [ ] KO

### CT-3.14 — Équipe non récupérée à l'inscription  📱🔥 `#124` `#297`
- **Prérequis** : compte Discord lié à un joueur MKCentral sans équipe (ou récupération d'équipe en échec).
- **Étapes** : 1. REST : `GET newAllies.json?shallow=true` ; noter les clés. 2. `adb shell pm clear fr.harmoniamk.statsmkworld`. 3. Onboarding, « Connexion » ; **humain** : autoriser l'app. 4. Attendre 30 s ; dump. 5. REST : `GET newAllies.json?shallow=true`.
- **Attendu** : après 5 : mêmes clés qu'en 1 (aucune écriture) ; après 4 : `adb shell pidof fr.harmoniamk.statsmkworld` renvoie un pid ; la lecture REST de 5 prouve l'absence d'écriture.
- **Constat recette 20/12** : Non exécutable tant que CT-3.3 est KO : on reste bloqué sur la recherche du profil, aucune écriture n'a lieu.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `I-Neuf`, `D-Import`, `Console` · **Grappe** : `G-RESEAU` · **Raison** : l'échec de récupération de l'équipe survient pendant l'inscription OAuth ; l'état s'obtient avec un compte sans équipe ou une coupure réseau à l'instant précis, non pilotable par l'agent
- [ ] OK [ ] KO

### CT-3.15 — Tutoriel d'inscription inchangé  📱 `#204` `#297`
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld`. 2. Lancer l'app (`monkey`) ; attendre « Bienvenue sur Stats MKWorld ! » ; capture. 3. Appuyer sur « Suivant » ; dump ; capture à t0 et à t0 + 3 s. 4. Avancer page par page (« Réglage des liens » puis retour, « Activer » puis choix de la permission) jusqu'à « Connexion via Discord » ; dump + 2 captures espacées de 3 s à chaque page.
- **Attendu** : après 2 : le dump contient « Bienvenue sur Stats MKWorld ! » et « Suivant » ; après 3 et 4 : les titres « Autoriser l'ouverture des liens », « Autoriser les notifications » puis « Connexion via Discord » s'affichent dans l'ordre, quelle que soit la version d'Android ; sur chaque page animée, les deux captures espacées montrent l'animation à des étapes différentes (animations toujours en boucle : verdict visuel).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : les animations en boucle se jugent à la comparaison des captures ; les titres de pages sont assertés par l'agent
- [ ] OK [ ] KO

### CT-3.16 — Utilisateur multi-profils / appareil partagé  📱 `#297` `#452`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874) ; Accueil : dump → `avant.xml`. 2. Profil › « Se déconnecter » › (dialogue) « Déconnexion ». 3. Attendre l'écran de connexion. 4. Ouvrir la session Debug de mattias08 (54894, équipe 3240, `C-Membre`) ; attendre « Momentum ». 5. Accueil, Profil, liste des wars : dump à chaque écran.
- **Attendu** : après 5 : aucun dump ne contient « Larii » ni un adversaire ou allié propre à l'équipe 874 repéré dans `avant.xml` ; le dump du Profil contient « mattias08 ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `C-Membre`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.17 — Déconnexion avec un token Discord invalide  📱🎯 `#297` `#126`
- **Prérequis** : Debug / Matrice › « Invalider le token Discord » (`T-RevokeDiscord`, § 0.6).
- **Étapes** : 1. Session `C-Leader`. 2. Debug › « Invalider le token Discord ». 3. Couper le réseau (`airplane-mode enable`) pour forcer l'échec de la révocation (un token inconnu peut être accepté par Discord) ; Profil › « Se déconnecter » › « Déconnexion » ; attendre 15 s ; dump ; capture. 4. `adb shell pidof fr.harmoniamk.statsmkworld` ; rétablir le réseau.
- **Attendu** : après 3 : l'écran de connexion (une révocation en échec, via `revokeDiscordToken`, ne bloque pas la déconnexion) ; après 4 : un pid (aucun crash).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `F-Discord`, `D-Import`, `C-Leader`, `T-RevokeDiscord`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.18 — Lien de retour Discord non attendu, ouvert deux fois  📱🎯 `#297` `#439`
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld` ; lancer l'app (`monkey`) ; attendre « Suivant ». 2. `adb shell am start -a android.intent.action.VIEW -d "https://statsmkworld.com/?code=CODE_TEST_1" fr.harmoniamk.statsmkworld`. 3. Attendre 15 s ; dump → `un.xml`. 4. `adb shell am force-stop fr.harmoniamk.statsmkworld`. 5. Rejouer la commande de 2 en ajoutant `\&state=faux` au lien. 6. Attendre 15 s ; dump → `deux.xml`.
- **Attendu** : après 3 et 6 : le dump affiche l'onboarding (« Suivant ») ; il ne contient ni « Oups ! », ni « Recherche du profil », ni « Momentum » (lien sans `state` attendu ignoré, aucun échange de code).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `I-Neuf`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-3.19 — Déconnexion : données vidées  📱🧰 `#191` `#297` `#452`
- **Prérequis** : session `C-Leader` (18595 Larii) avec une war en cours.
- **Étapes** : 1. Créer la war de test en cours (Debug / Matrice › « Créer une war de test »). 2. Profil : activer « Multi-roster » et « Notifications » (dump après chaque bascule). 3. `adb shell run-as fr.harmoniamk.statsmkworld ls databases files files/datastore` → `avant.txt`. 4. Profil › « Se déconnecter » › (dialogue) « Déconnexion ». 5. Attendre l'écran de connexion. 6. Même commande qu'en 3 → `apres.txt`. 7. Se reconnecter en session `C-Leader` ; Profil : dump.
- **Attendu** : après 3 : `avant.txt` liste la base Room et les fichiers DataStore/protos ; après 6 : plus de base Room ni de fichier de préférence ou de proto joueur / équipe / war en cours (liste vide ou fichiers vierges) ; après 7 : les interrupteurs « Multi-roster » et « Notifications » sont revenus à leur valeur par défaut (dump), aucune war en cours sur l'Accueil.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.20 — Reconnexion avec un autre compte  📱 `#191` `#297`
- **Prérequis** : CT-3.19 (déconnexion faite, écran de connexion affiché) ; second joueur du jeu de test en session Debug.
- **Étapes** : 1. Après CT-3.19, ouvrir la session Debug de Hope (16304, équipe 3240, `C-Membre`). 2. Attendre « Momentum » ; dump ; capture. 3. Profil : dump (état des interrupteurs).
- **Attendu** : après 2 : le dump ne contient pas « War en cours » (aucune war héritée de Larii) ; après 3 : « Multi-roster » et « Notifications » à leur valeur par défaut, comme après une installation neuve ; le dump ne contient pas « Larii ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.21 — Retour depuis Signup : quitte l'app  📱 `#191` `#297` `#452`
- **Étapes** : 1. Session `C-Leader`. 2. Profil › « Se déconnecter » (seul point de déconnexion : `onDisconnect` n'est câblé que sur Profil) › (dialogue) « Déconnexion ». 3. Attendre l'écran de connexion ; dump. 4. `adb shell input keyevent KEYCODE_BACK`. 5. Attendre 3 s ; `adb shell pidof fr.harmoniamk.statsmkworld` ; `adb shell dumpsys activity activities | grep -c "mResumedActivity.*statsmkworld"`.
- **Attendu** : après 3 : le dump contient « Bienvenue sur Stats MKWorld ! » ou « Connexion via Discord » (aucun « Momentum ») ; après 5 : `pidof` vide ou l'app n'est plus l'activité au premier plan (compte = 0) ; aucun écran authentifié vide n'est apparu (dump à 4 + 1 s sans « Momentum »).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.22 — Déconnexion : confirmation  📱🎯 `#268` `#294` `#297` `#452` `#489` `#521`
- **Étapes** : 1. Session `C-Leader`, Profil ; dump. 2. Appuyer sur « Se déconnecter » ; dump UI. 3. Appuyer sur « Retour » ; dump. 4. Appuyer de nouveau sur « Se déconnecter », puis sur « Déconnexion » (bouton du dialogue). Avant ce dernier appui : ouvrir le dialogue, faire un retour système ; dump ; le rouvrir, appuyer à l'extérieur ; dump. 5. Attendre l'écran de connexion ; dump. 6. `adb shell run-as fr.harmoniamk.statsmkworld ls databases files` (build debug). 7. Variante « war à envoyer » : reconnecté, war terminée ouverte, activer le mode avion, « Valider la war » ; Profil › « Se déconnecter » ; dump. 8. « Retour » ; dump ; « Se déconnecter » à nouveau, puis « Déconnexion » ; dump.
- **Attendu** : après 2 : le dump contient « Es-tu sûr(e) de vouloir te déconnecter ? » ; après 3 : le dialogue est fermé, Profil toujours affiché (de même après le retour système et l'appui à l'extérieur) ; après 5 : l'écran de connexion est affiché (aucun « Momentum ») ; après 6 : plus de base locale ni de fichier de session (cf. CT-3.19). Se reconnecter ensuite par OAuth Discord relève de l'humain ; après 7 : le dialogue affiche « Il reste une war à envoyer. Si tu te déconnectes maintenant, elle risque d'être perdue. Te déconnecter quand même ? » au lieu du message de l'étape 2 ; après 8 : « Retour » ferme le dialogue (Profil conservé), « Déconnexion » mène à l'écran de connexion.
- **Note #268** : le code OAuth consommé est abandonné à la déconnexion (`RootScreen`) ; plus de retour sur la page d'erreur d'inscription.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `X-Locale` (langue app = fr, `--locales fr`), `C-Leader`, `W-EnCours` et `N-Avion` (variante) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.23 — Déconnexion pendant une war en cours  📱🔥🎯 `#297` `#452`
- **Prérequis** : session `C-Leader` (18595 Larii, équipe 874, roster 3931).
- **Étapes** : 1. Créer la war de test en cours (Debug / Matrice › « Créer une war de test », non terminée). 2. REST : `GET currentWars/3931.json` → `avant.json`. 3. Profil › « Se déconnecter » › (dialogue) « Déconnexion ». 4. Attendre l'écran de connexion. 5. REST : `GET currentWars/3931.json` → `apres.json`. 6. Rouvrir la session Debug sur 18595 ; attendre « Momentum ». 7. Dump de l'Accueil ; capture.
- **Attendu** : après 5 : `apres.json` est identique à `avant.json` (war non détruite côté Firebase) ; après 7 : le dump contient « War en cours » (war de nouveau suivie, cf. CT-3.10).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.24 — Inscription sans `global_name` Discord  📱
- **Étapes** : 1. **Humain** : utiliser un compte Discord sans `global_name`, lié à un joueur MKCentral. 2. `pm clear` ; se connecter. 3. Attendre 30 s ; dump.
- **Attendu** : l'inscription aboutit à l'Accueil, sans crash.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf` · **Grappe** : `G-LECTURE` · **Raison** : OAuth Discord interactif
- [ ] OK [ ] KO

### CT-3.25 — Profil Discord sans photo ni `global_name` (sans compte réel)  🧰🎯 `#433`
- **Étapes** : 1. Lire `model/network/discord/DiscordUser.kt`. 2. Vérifier les champs déclarés par `DiscordUser`.
- **Attendu** : seul `id` est déclaré ; `avatar` et `global_name`, que l'API Discord peut renvoyer à `null`, sont ignorés : la désérialisation d'un profil sans photo ni `global_name` ne lève pas d'exception.
- **Exécution** : `manuel` · **Prérequis réf.** : — · **Grappe** : `G-LECTURE` · **Raison** : vérification sur le code
- [ ] OK [ ] KO

### CT-3.26 — Lien OAuth ouvert en étant connecté  📱🎯  `#439` `#520`
- **Étapes** : 1. Session ouverte, Accueil. 2. Ouvrir `https://statsmkworld.com/?code=test` (`am start`). 3. Attendre 10 s ; dump. 4. Recommencer avec `?code=test\&state=faux`. 5. `adb shell input keyevent KEYCODE_BACK` ; dump.
- **Attendu** : l'app reste sur l'Accueil, sans repasser par l'inscription, dans les deux cas ; après 5 : l'app se ferme, sans second Accueil.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-3.27 — Recréation de l'activité après un retour OAuth  📱🎯
- **Étapes** : 1. **Humain** : se connecter via Discord jusqu'à l'Accueil. 2. Changer le thème (`cmd uimode night yes`) puis la langue. 3. Dump après chaque changement.
- **Attendu** : l'app reste connectée ; aucun retour à l'inscription ni nouvel échange de code.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `X-Locale` · **Grappe** : `G-SYSTEME` · **Raison** : OAuth Discord interactif
- [ ] OK [ ] KO

### CT-3.28 — Déconnexion ou matrice juste après des wars affichées  📱🎯
- **Étapes** : 1. Wars (liste affichée). 2. En moins de 5 s : Profil › « Se déconnecter », confirmer. 3. `pidof` ; logcat. 4. Rejouer en entrant en mode matrice au lieu de se déconnecter.
- **Attendu** : aucun crash (`AndroidRuntime` vide) dans les deux cas.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.29 — Inscription avec synchro en échec  📱🎯  `#439` `#472` `#520`
- **Étapes** : 1. **Humain** : lancer une connexion Discord ; couper la RTDB ou MKCentral après l'identification du joueur, avant la lecture de l'équipe ou de `users/` (ou prolonger la coupure au-delà de 25 s). 2. Attendre la fin ; dump. 3. `am force-stop`, relancer ; dump.
- **Attendu** : un message d'échec est affiché (pas « Tout est prêt ! » suivi d'un Accueil vide) et la relance repasse par l'inscription (avec le token enregistré, reprise sur « Recherche du profil »), jamais par l'Accueil. Une coupure limitée aux alliés, équipes, wars ou saisons, rétablie avant l'écriture du membre, ouvre l'Accueil : cas non concluant.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `I-Neuf`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : OAuth interactif et coupure chronométrée
- [ ] OK [ ] KO

### CT-3.30 — Après connexion : avatar et rôle du joueur courant  📱🎯 `#438`
- **Étapes** : 1. Session d'un Admin avec avatar (session Debug). 2. Sans rafraîchir : Classements › Joueurs, puis Stats › « Équipe » ; dump + capture.
- **Attendu** : l'avatar et le rôle Admin du joueur courant sont corrects dans les listes issues de Room.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin` · **Grappe** : `G-LECTURE` · **Raison** : verdict en partie visuel ou dépendant d'une manipulation humaine
- [ ] OK [ ] KO

### CT-3.32 — Aucune application pour ouvrir l'autorisation Discord  📱🎯 `#439`
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld`. 2. Désactiver les navigateurs de l'émulateur (`adb shell pm disable-user --user 0 com.android.chrome`). 3. Lancer l'app, parcourir l'onboarding jusqu'à « Connexion via Discord », appuyer sur « Connexion » ; capture. 4. `adb shell pidof fr.harmoniamk.statsmkworld`. 5. Réactiver (`adb shell pm enable com.android.chrome`).
- **Attendu** : après 3 : le message « Aucune application ne permet d'ouvrir cette page. » s'affiche et l'onboarding reste en place ; après 4 : un pid (aucun crash).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-SYSTEME` · **Raison** : le toast se juge à la capture
- [ ] OK [ ] KO

### CT-3.33 — App tuée pendant l'autorisation Discord  📱🎯 `#439`
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld`. 2. Lancer l'app, appuyer sur « Connexion » (page Discord ouverte). 3. `adb shell am kill fr.harmoniamk.statsmkworld`. 4. **Humain** : autoriser l'app sur Discord. 5. Attendre 30 s ; dump.
- **Attendu** : après 5 : « Recherche du profil » puis « Tout est prêt ! » et « Momentum » (le `state` persisté est reconnu après redémarrage du process).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf` · **Grappe** : `G-SYSTEME` · **Raison** : OAuth Discord interactif
- [ ] OK [ ] KO

### CT-3.34 — Retour après une connexion Discord réelle  📱🎯  `#520`
- **Étapes** : 1. Connexion Discord complète jusqu'à l'Accueil. 2. Retour système.
- **Attendu** : l'app se ferme, sans réafficher l'écran de connexion.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `I-Neuf` · **Grappe** : `G-LECTURE` · **Raison** : OAuth Discord interactif
- [ ] OK [ ] KO

### CT-3.35 — Double appui sur « Suivant » dans le tutoriel  📱🎯  `#520`
- **Étapes** : 1. Onboarding : double appui rapide sur « Suivant » avant la page « Autoriser l'ouverture des liens ».
- **Attendu** : la page des liens est affichée, pas sautée.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `I-Neuf` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-3.36 — Première connexion : une seule synchro  🧰📱  `#520`
- **Étapes** : 1. `logcat -c`. 2. Connexion Discord complète. 3. Relever les synchros et les recherches MKCentral.
- **Attendu** : une seule synchro et une seule recherche MKCentral.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `I-Neuf` · **Grappe** : `G-LECTURE` · **Raison** : OAuth Discord interactif
- [ ] OK [ ] KO

### CT-3.37 — Changement de compte : la saison repart sur celle en cours  📱🎯  `#520`
- **Étapes** : 1. Choisir une saison passée. 2. Se déconnecter. 3. Se connecter avec un autre compte sans tuer l'app ; ouvrir le menu de saison.
- **Attendu** : la saison sélectionnée est la saison en cours.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : second compte requis
- [ ] OK [ ] KO

### CT-3.38 — App tuée pendant la déconnexion  📱🎯 `#520`
- **Étapes** : 1. Session ouverte ; réseau connecté mais muet. 2. Profil › « Se déconnecter », confirmer ; pendant le loader, `am force-stop`. 3. Relancer l'app.
- **Attendu** : l'écran d'inscription s'affiche, jamais un Accueil vide.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : coupure chronométrée
- [ ] OK [ ] KO

### CT-3.39 — Fichier de préférences corrompu  📱🎯 `#520`
- **Étapes** : 1. Session ouverte ; `force-stop`. 2. Via `run-as`, écraser le fichier `files/datastore/datastore.preferences_pb` par des octets quelconques. 3. Relancer l'app deux fois.
- **Attendu** : l'app démarre sans planter, préférences remises à zéro.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : manipulation du stockage
- [ ] OK [ ] KO

### CT-3.40 — Écriture du membre refusée à la connexion  📱🔥🎯 `#520`
- **Étapes** : 1. Règle refusant l'écriture de `users/`. 2. Connexion.
- **Attendu** : écran d'erreur, aucun Accueil ; la règle restaurée, « Recommencer » aboutit.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : règle RTDB à modifier
- [ ] OK [ ] KO

### CT-3.41 — Déconnexion : token Discord révoqué côté serveur  📱🔥 `#126`
- **Prérequis** : connexion Discord réelle (pas de session Debug, qui n'a pas de token).
- **Étapes** : 1. Profil › « Se déconnecter » › « Déconnexion ». 2. Attendre 60 s au plus ; dump. 3. `firebase functions:log --only revokeDiscordToken --project <id>`.
- **Attendu** : après 2 : l'écran de connexion ; après 3 : un appel à l'heure de la déconnexion, sans « Discord a répondu » ni « Discord injoignable », et aucun token dans les journaux.
- **Note** : les fonctions n'écrivent aucun journal en cas de succès : un appel réussi (ou son absence) ne se prouve que par les journaux d'exécution de la plateforme (à confirmer sur un projet déployé).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `F-Discord`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : connexion OAuth réelle et journaux du projet Firebase
- [ ] OK [ ] KO

### CT-3.42 — Client secret absent de l'app, fonctions fermées aux appels sans session Firebase  🧰🎯 `#126`
- **Étapes** : 1. `grep -rn "DISCORD_API_SECRET" app/src app/build.gradle.kts`. 2. `curl -s -X POST https://europe-west1-<id>.cloudfunctions.net/exchangeDiscordCode -H "Content-Type: application/json" -d '{"data":{"code":"x","redirectUri":"https://statsmkworld.com"}}'`. 3. Chercher `DISCORD_API_SECRET` (et, par son détenteur, la valeur du secret) dans l'APK release décompressé.
- **Attendu** : après 1 : aucune occurrence ; après 2 : erreur `UNAUTHENTICATED`, aucun token ; après 3 : aucune occurrence.
- **Exécution** : `semi` · **Prérequis réf.** : `F-Discord`, `B-Release` · **Grappe** : `G-LECTURE` · **Raison** : identifiant du projet Firebase à fournir
- [ ] OK [ ] KO

### CT-3.43 — Connexion d'un joueur dont le nœud `users/` vaut `{currentWar:""}`  📱🔥🎯  `#534`
- **Étapes** : 1. REST : `PUT <RTDB_URL>/users/3240/54894.json` avec `{"currentWar":""}`. 2. `pm clear` ; écran de connexion › « Debug » › `54894` › « Se connecter ». 3. `GET <RTDB_URL>/users/3240/54894.json`. 4. Réimporter `/users/3240`.
- **Attendu** : après 3 : le nœud porte `id`, `name` et `role` (membre lisible par l'app).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.44 — Déconnexion pendant une synchro puis relance  📱🎯  `#534`
- **Étapes** : 1. Session `C-Leader` ; Profil › « Debug / Matrice » › « Lancer la synchro (worker) » (build debug ; « Rafraîchir les données » bloque l'écran par un dialogue non refermable) et, pendant la synchro (réseau lent), Profil › « Se déconnecter » › « Déconnexion ». 2. Attendre 60 s ; `force-stop` ; relancer ; dump.
- **Attendu** : la déconnexion attend la fin de la synchro puis aboutit ; après 2 : l'app s'ouvre sur l'écran de connexion et la base locale reste vide.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : déconnexion à placer pendant la synchro
- [ ] OK [ ] KO

### CT-3.45 — Page des liens avant Android 12  📱
- **Étapes** : 1. Émulateur Android 9 à 11, `pm clear` ; avancer jusqu'à la page des liens. 2. Appuyer sur « Réglage des liens » ; dump.
- **Attendu** : aucun réglage système n'est ouvert ; la page des notifications s'affiche.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `I-Neuf` · **Grappe** : `G-LECTURE` · **Raison** : AVD Android 9 à 11 requis
- [ ] OK [ ] KO

### CT-3.46 — Connexion Discord avec PKCE  📱 `#534`
- **Étapes** : 1. `pm clear` ; « Connexion » ; relever l'URL ouverte dans le navigateur. 2. **Humain** : autoriser. 3. Vérifier l'arrivée sur l'Accueil.
- **Attendu** : l'URL porte `code_challenge` et `code_challenge_method=S256` ; la connexion aboutit (fonctions du dépôt déployées).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `F-Discord`, `I-Neuf` · **Grappe** : `G-RESEAU` · **Raison** : OAuth Discord interactif
- [ ] OK [ ] KO

### CT-3.47 — Deep link malformé  📱🎯 `#534`
- **Étapes** : 1. `adb shell am start -a android.intent.action.VIEW -d "mailto:x" -n fr.harmoniamk.statsmkworld/.activity.MainActivity`, app fermée puis ouverte. 2. `pidof` ; dump.
- **Attendu** : aucun crash ; l'app démarre ou reste sur son écran normal.
- **Exécution** : `auto` · **Prérequis réf.** : `A1` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-3.48 — Inscription et déconnexion avec recréation de l'activité  📱🎯 `#534`
- **Étapes** : 1. `pm clear` ; se connecter ; pendant la synchro, `adb shell settings put system font_scale 1.15` (recrée l'activité). 2. Profil › « Se déconnecter » › « Déconnexion » ; pendant le loader, `font_scale 1.0`.
- **Attendu** : après 1 : arrivée sur l'Accueil ; après 2 : retour à l'écran de connexion. Aucun écran bloqué.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `F-Discord`, `I-Neuf` · **Grappe** : `G-DESTRUCTIF` · **Raison** : OAuth Discord et recréation à placer pendant l'attente
- [ ] OK [ ] KO

### CT-3.49 — Déconnexion sans token Discord : aucune révocation  📱🔥🎯 `#535`
- **Étapes** : 1. Session Debug (`C-Leader`, sans OAuth). 2. Profil › « Se déconnecter » › « Déconnexion » ; dump. 3. `firebase functions:log --only revokeDiscordToken --project <id>`.
- **Attendu** : après 2 : l'écran de connexion, sans délai ; après 3 : aucun appel à l'heure de la déconnexion.
- **Note** : les fonctions n'écrivent aucun journal en cas de succès : un appel réussi (ou son absence) ne se prouve que par les journaux d'exécution de la plateforme (à confirmer sur un projet déployé).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : journaux du projet Firebase
- [ ] OK [ ] KO

### CT-3.50 — « Recommencer » après une connexion en échec : token révoqué  📱🔥🎯 `#535`
- **Étapes** : 1. Compte Discord non lié à MKCentral : connexion jusqu'à la page « Oups ! ». 2. « Recommencer » ; dump. 3. `firebase functions:log --only revokeDiscordToken --project <id>`.
- **Attendu** : après 2 : « Connexion via Discord » ; après 3 : un appel à l'heure de l'appui, sans « Discord a répondu » ni « Discord injoignable ». La prise en compte des codes d'erreur suppose les fonctions déployées.
- **Note** : les fonctions n'écrivent aucun journal en cas de succès : un appel réussi (ou son absence) ne se prouve que par les journaux d'exécution de la plateforme (à confirmer sur un projet déployé).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf`, `C-DiscordNonLié`, `F-Discord`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : OAuth Discord interactif et journaux Firebase
- [ ] OK [ ] KO

### CT-3.51 — Recréation de l'activité pendant la permission de notification  📱🎯

- **Étapes** : 1. `pm clear` ; onboarding jusqu'à « Autoriser les notifications » ; « Activer ». 2. Dialogue système ouvert, `adb shell settings put system font_scale 1.15` ; répondre au dialogue. 3. Dump. 4. Restaurer `font_scale 1.0`.
- **Attendu** : après 3 : l'inscription passe à la page de connexion sans nouvel appui (KO attendu tant que le résultat de la permission est perdu à la recréation).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf` · **Grappe** : `G-SYSTEME` · **Raison** : recréation à placer pendant le dialogue système
- [ ] OK [ ] KO

### CT-3.52 — Déconnexion avec une course non envoyée  📱🎯

- **Étapes** : 1. War en cours ; mode avion ; saisir une course. 2. Profil › « Se déconnecter » ; dump du dialogue ; « Annuler ». 3. Rétablir le réseau.
- **Attendu** : après 2 : le dialogue avertit que la saisie de la war en cours n'est pas envoyée (KO attendu : l'avertissement ne couvre que les wars validées à envoyer) ; après 3 : la course est envoyée.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

---

## 4. Synchronisation et cohérence des données

> **Périmètre** : Chaîne de synchro (multi-roster, matrice, rafraîchissement manuel), purges, lecture tolérante, transferts MKCentral et worker journalier. Les cas de données corrompues sont en annexe (candidats à l'automatisation).

### CT-4.1 — Multi-roster : toutes les wars présentes  📱 `#104` `#144` `#298`
- **Prérequis** : option **Multi-roster désactivée** (Profil, interrupteur « Multi-roster » éteint).
- **Étapes** : 1. Session `E-Multi` : joueur 28695 Sheidow (équipe 2601, roster 4642, non dernier de la liste). 2. Profil › « Rafraîchir les données ». 3. Attendre la fin de la synchro (dump : plus de « Récupération… »). 4. Onglet Accueil : dump. 5. Onglet Wars : dump. 6. Onglet Stats, vue Équipe, « Tout l'historique » : dump. 7. Onglet Classements : dump.
- **Attendu** : après 3 : aucune « Récupération… » ; après 4 : le dump contient « Momentum » ; après 5 et 6 : le nombre de wars est **224** (roster 4642, `ATTENDUS.md` § Roster 4642), ni liste vide ni tronquée ; après 7 : le dump contient le pseudo « Sheidow » ou « Useless » et au moins un autre joueur du roster 4642.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-4.2 — Multi-roster : option « Multi-roster » activée  📱 `#104` `#298`
- **Prérequis** : CT-4.1.
- **Étapes** : 1. Session `E-Multi` (28695 Sheidow), Profil. 2. Appuyer sur la ligne « Multi-roster » ; dump. 3. Appuyer sur « OK » dans le dialogue. 4. `adb shell am force-stop fr.harmoniamk.statsmkworld` puis `monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1`. 5. Attendre l'Accueil (dump : « Momentum »). 6. Onglet Wars : dump. 7. Onglet Stats, vue Équipe, « Tout l'historique » : dump. 8. Remettre l'option à l'état initial : Profil › « Multi-roster », « OK », relancer l'app (étape 4).
- **Attendu** : après 2 : le dump contient le titre « Multi-roster » et « Un redémarrage de l'application est nécessaire » ; après 6 et 7 : le nombre de wars est **440** (224 du roster 4642 + 216 du roster 4217, `ATTENDUS.md` § Équipe 2601 multi-roster), et non plus 224 ; après 8 : retour à **224**.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-4.3 — Dernier roster sans war  📱 `#104` `#298`
- **Prérequis** : `E-Multi` : le roster 3963 (Leaf Blade, équipe 2601, 4 membres, aucune war) est le dernier de la liste ; option Multi-roster désactivée.
- **Étapes** : 1. Session `E-Multi` (28695 Sheidow). 2. Onglet Wars : dump (noter le nombre de wars). 3. Profil › « Rafraîchir les données ». 4. Attendre la fin de la synchro (dump : plus de « Récupération… »). 5. Onglet Wars : dump. 6. Onglet Stats, vue Équipe, « Tout l'historique » : dump.
- **Attendu** : après 2 : **224** wars ; après 5 et 6 : toujours **224** wars (la table n'est pas vidée ; les wars du roster 4642 restent) ; le dump de 5 n'est pas l'état « aucune war ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-4.4 — Purge unique : war supprimée côté Firebase  📱🔥 `#104` `#144` `#298` `#489`
- **Étapes** : 1. Session `T-Dédiée` / `C-Leader` : 16304 Hope (équipe 3240, roster 4031). 2. Stats équipe, « Tout l'historique » : dump (nombre de wars). 3. REST : `GET <RTDB_URL>/wars/4031.json?shallow=true` ; retenir une clé `<warId>`. 4. REST : `DELETE <RTDB_URL>/wars/4031/<warId>.json` (`Console`). 5. Profil › « Rafraîchir les données ». 6. Attendre la fin de la synchro (dump : plus de « Récupération… »). 7. Stats équipe, « Tout l'historique » : dump. 8. REST : `GET <RTDB_URL>/wars/4031.json?shallow=true`. 9. Remise à zéro : réimporter `/wars/4031` (`T-Dédiée`). 10. Variante « war reçue, fin non confirmée, puis supprimée » : war en cours terminée, `GET <RTDB_URL>/currentWars/4031.json` (garder le JSON et son `id`) ; mode avion ; « Valider la war » ; tuer l'app ; REST : `PUT <RTDB_URL>/wars/4031/<id>.json` avec ce JSON ; rétablir le réseau ; « Rafraîchir les données » ; `DELETE <RTDB_URL>/wars/4031/<id>.json` ; « Rafraîchir les données » ; Wars ; `GET <RTDB_URL>/wars/4031.json?shallow=true`.
- **Attendu** : après 2 : **430** wars ; après 7 : **429** wars (la war supprimée a disparu, les 429 autres sont conservées) ; après 8 : la clé `<warId>` est absente et le nœud compte 429 clés ; après 10 : la war validée puis supprimée n'est ni dans Wars ni sur RTDB (pas recréée), `currentWars/4031` = `null` et ses joueurs ont `currentWar` vide.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console`, `W-EnCours` et `N-Avion` (variante), `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-4.5 — Mono-roster : non-régression  📱 `#104` `#298`
- **Prérequis** : `E-Mono`.
- **Étapes** : 1. Session `E-Mono` : 18595 Larii (équipe 874, roster 3931). 2. Dumps de référence : Accueil, onglet Wars, Stats équipe « Tout l'historique ». 3. Profil › « Rafraîchir les données ». 4. Attendre la fin de la synchro (dump : plus de « Récupération… »). 5. Mêmes trois dumps qu'en 2.
- **Attendu** : le nombre de wars est **440** avant et après ; Stats équipe : winrate **49,32 %**, score moyen **504** (`ATTENDUS.md` § Roster 3931) avant et après ; les trois dumps d'après sont identiques à ceux d'avant (mêmes textes et valeurs ; seule l'heure de « Dernière mise à jour » peut varier).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `E-Mono` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-4.6 — Même résultat depuis les 4 points d'entrée  📱 `#144` `#298`
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld` ; session 18595 Larii (`S-Matrice`). 2. **(a) Profil** : « Rafraîchir les données », attendre la fin ; relever (dumps) : nombre de wars (Stats équipe, « Tout l'historique »), entrées du menu de saison de l'Accueil, nombre d'alliés (Profil › Équipe › « Alliés »), ligne « Dernière mise à jour ». 3. **(b) Inscription d'un nouveau compte** : `pm clear`, **humain** : connexion Discord complète (onboarding jusqu'à « Tout est prêt ! ») ; mêmes relevés qu'en 2 ; capture de l'Accueil, **humain** : verdict visuel (données de l'équipe affichées, aucune zone vide ni message d'erreur). 4. **(c) Mode matrice** : Profil › « Debug / Matrice », taper « 18595 », « Entrer dans la matrice », attendre la fin de la synchro ; mêmes relevés. 5. **(d) Tâche de fond** : `adb shell dumpsys jobscheduler`, repérer le job de `UpdateDataWorker` (`<jobId>`), `adb shell cmd jobscheduler run -f fr.harmoniamk.statsmkworld <jobId>`, attendre 30 s ; mêmes relevés.
- **Attendu** : pour (a), (b), (c) et (d), relevés **identiques** : **440** wars, **4** saisons (« Saison 1 » à « Saison 4 »), **10** alliés (`IMPORT.md`), et « Dernière mise à jour : » **postérieure** à celle de la passe précédente ; les saisons sont bien présentes après (a) (synchronisées depuis le Profil).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : (b) exige l'OAuth Discord interactif (identifiants réels) : l'humain fait 3 et juge la capture de l'Accueil après (b), l'agent exécute et compare le reste
- [ ] OK [ ] KO

### CT-4.7 — Progression affichée au rafraîchissement  📱 `#144` `#298`
- **Étapes** : 1. Session `C-Leader`, Profil. 2. `adb shell screenrecord --time-limit 40 /sdcard/sync.mp4 &`. 3. Appuyer sur « Rafraîchir les données ». 4. Boucle : `uiautomator dump` toutes les 1 s pendant 30 s, en notant chaque libellé de dialogue vu. 5. `adb pull /sdcard/sync.mp4` ; capture du Profil final.
- **Attendu** : le dialogue affiche, dans cet ordre, parmi « Récupération du joueur… », « Récupération de l'équipe… », « Récupération des alliés… », « Récupération des adversaires… », « Récupération des wars… », « Récupération des saisons… », puis « Synchronisation terminée » ; le dernier dump ne contient aucun de ces libellés (dialogue fermé).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : certaines étapes durent moins d'une seconde et échappent à un dump (≈ 1 s par dump) : l'ordre des étapes se juge sur la vidéo
- [ ] OK [ ] KO

### CT-4.8 — Synchro coupée : wars, saisons, alliés conservés  📱 `#229` `#190` `#298`
- **Étapes** : 1. Session `T-Dédiée` / `C-Leader` : 16304 Hope (équipe 3240). 2. Relever (dumps) : nombre de wars (Stats équipe, « Tout l'historique »), entrées du menu de saison de l'Accueil, nombre d'alliés (Profil › Équipe › « Alliés »). 3. `adb shell cmd connectivity airplane-mode enable`. 4. Profil › « Rafraîchir les données ». 5. Attendre 20 s (lecture RTDB bornée à 10 s) ; dump. 6. `adb shell cmd connectivity airplane-mode disable`. 7. Mêmes relevés qu'en 2.
- **Attendu** : après 5 : le dump ne contient plus aucun libellé « Récupération… » (dialogue **fermé**) ; après 7 : **430** wars, **4** saisons, **6** alliés, identiques à 2 (rien de vidé). Message d'échec : voir CT-4.14.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `N-Avion` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-4.9 — Allié devenu membre : plus de doublon  📱🔥 `#229` `#226` `#298` `#438` `#534`
- **Étapes** : 1. Session `T-Dédiée` / `C-Leader` : 16304 Hope (équipe 3240). 2. REST : `PUT <RTDB_URL>/newAllies/3240/4955.json` avec `{"id":"4955","role":0,"discordId":"","name":"Xiconnu/Orochi"}` (4955 est déjà membre du roster 4031). 3. Profil › « Rafraîchir les données » ; attendre la fin (dump : plus de « Récupération… »). 4. Profil › Équipe › « Alliés » : dump. 5. REST : `GET <RTDB_URL>/newAllies/3240/4955.json`. 6. Faire échouer la seule lecture RTDB des alliés (base de test : refuser la lecture de `newAllies` dans les règles, MKCentral restant joignable) ; Profil › « Rafraîchir les données » ; attendre 30 s ; rétablir les règles. 7. Profil › Équipe › « Alliés » : dump. 8. Remise à zéro : réimporter `/newAllies/3240` (`T-Dédiée`). 9. Variante : allié engagé dans une war en cours qui devient membre sur MKCentral (nœud `newAllies` avec `currentWar`) ; « Rafraîchir les données » ; saisir une course.
- **Attendu** : après 4 : « Xiconnu/Orochi » n'apparaît **pas** dans « Alliés » (il est Membre : présent dans la liste des membres du Profil › Équipe, une seule fois) ; après 5 : la réponse est `null` (nœud doublon nettoyé) ; après 7 : la liste des alliés est identique à celle de 4 (échec de lecture : listes **intactes**) ; après 9 : le membre reste engagé et la saisie reste possible (le `currentWar` du nœud allié est reporté sur `users/` avant sa suppression).
- **Constat recette 20/12** : L'ancienne version (suppression d'un allié dans `newAllies`) n'avait pas de sens : un allié ne disparaît jamais, il devient Membre en rejoignant le roster.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console`, `P-Proxy` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-4.10 — Alliés sans `currentWar` bien récupérés  📱🔥 `#226` `#298`
- **Prérequis** : les nœuds `newAllies/874` et `users/874` du jeu importé n'ont **aucun** champ `currentWar` (vérifié par `GET <RTDB_URL>/newAllies/874.json`, cas normal : champ omis).
- **Étapes** : 1. Session `C-Leader` : 18595 Larii (équipe 874). 2. Profil › « Rafraîchir les données » ; attendre la fin (dump : plus de « Récupération… »). 3. Profil › Équipe › « Alliés » : dump.
- **Attendu** : après 3 : les **10** alliés de `newAllies/874` sont listés (citystar, Hope, mattias08, Miku/Kirara/Jacopo, Syan, Xiconnu/Orochi, iKamZ, Kira, Razmo, Matsiouzy / SW4G), pas une liste quasi vide. La sélection des joueurs à la création de war est couverte par CT-8.11.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-4.11 — Nœud user sans `id`  🔥 `#226` `#179` `#298`
- **Étapes** : 1. Session `T-Dédiée` / `C-Leader` : 16304 Hope (équipe 3240). 2. `adb logcat -c`. 3. REST : `PUT <RTDB_URL>/users/3240/sans-id.json` avec `{"name":"SansId","role":0,"discordId":""}`. 4. Profil › « Rafraîchir les données » ; attendre la fin (dump : plus de « Récupération… »). 5. `adb shell pidof fr.harmoniamk.statsmkworld` ; `adb logcat -d -s AndroidRuntime`. 6. Stats équipe, « Tout l'historique » : dump. 7. Remise à zéro : `DELETE <RTDB_URL>/users/3240/sans-id.json`.
- **Attendu** : après 5 : un pid est renvoyé et le logcat `AndroidRuntime` est vide (aucun crash) ; après 6 : **430** wars et le dump contient les pseudos des autres users (Hope, mattias08, citystar…) ; le dump ne contient pas « SansId » (nœud **ignoré**).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-4.12 — Échec de synchro en mode matrice  📱 `#230` `#298` `#343` `#440` `#472`
- **Prérequis** : accès Debug (Profil › « Debug / Matrice »).
- **Étapes** : 1. Session `S-Matrice` (18595 Larii), Profil › « Debug / Matrice ». 2. Taper « 99999999 » (id MKCentral inexistant) dans le champ d'id joueur. 3. Appuyer sur « Entrer dans la matrice » ; captures à 0,5 s, 1 s, 2 s (toast éphémère). 4. Attendre 15 s ; dump. 5. Variante réseau : `adb shell cmd connectivity airplane-mode enable` ; taper « 28695 » ; « Entrer dans la matrice » ; captures à 0,5 s, 1 s, 2 s ; attendre 20 s ; dump ; `airplane-mode disable`. 6. Profil › « Joueur ». 7. Retour à Debug / Matrice : taper « 28695 », « Entrer dans la matrice », puis couper le réseau dès que « … de l'équipe… » s'affiche ; attendre 30 s ; `airplane-mode disable` ; Profil › « Joueur ».
- **Attendu** : après 3 et 5 : une capture montre un toast « Échec de la synchro (étape … » (« … (récupération du joueur) » quand le joueur est introuvable ou le réseau coupé ; jamais « Joueur introuvable ») et aucune ne montre « Matrice activée » ; après 4 et 5 : le dump contient le bouton « Entrer dans la matrice » et le champ d'id (mode matrice **non** activé), pas « Sortir de la matrice » ; après 6 et 7 : le joueur affiché est celui d'origine (18595 Larii), identité rétablie. Si « Matrice activée » apparaît (avant la coupure, ou coupure prenant effet après la lecture de l'équipe : échec partiel toléré), l'étape 7 est non concluante.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `N-Avion` · **Grappe** : `G-RESEAU` · **Raison** : toast éphémère absent du dump UI : à juger sur capture
- [ ] OK [ ] KO

### CT-4.13 — Mode matrice nominal  📱 `#230` `#144` `#294` `#440`
- **Étapes** : 1. Session `S-Matrice` quelconque, Profil › « Debug / Matrice ». 2. Taper « 28695 » dans le champ d'id joueur. 3. Appuyer sur « Entrer dans la matrice » ; capture immédiate (toast éphémère). 4. Attendre la fin de la synchro (dump : plus de texte « Récupération… »). 5. Dump UI de la page Debug. 6. Appuyer sur « Sortir de la matrice ». 7. Attendre la fin de la synchro, dump UI.
- **Attendu** : après 3 : la capture montre le toast « Matrice activée » ; après 5 : le bouton affiche « Sortir de la matrice » et le champ d'id a disparu ; pendant 3-4 la séquence « Récupération du joueur… » → « … des wars… » → « Terminé » n'apparaît qu'**une fois** ; après 7 : le bouton affiche « Entrer dans la matrice » et le champ d'id est revenu.
- **Prérequis** : `debug_player_id` (Remote Config) doit être renseigné, sans quoi « Sortir de la matrice » affiche un toast d'impossibilité et le mode matrice reste actif.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-RESEAU` · **Raison** : toast éphémère absent du dump UI : à juger sur capture
- [ ] OK [ ] KO

### CT-4.14 — Échec de rafraîchissement du Profil : message  📱 `#230` `#190` `#298`
- **Étapes** : 1. Session `C-Leader` : 18595 Larii ; Stats équipe, « Tout l'historique » : dump (nombre de wars). 2. `adb shell cmd connectivity airplane-mode enable`. 3. Profil › « Rafraîchir les données » ; captures à 1 s, 2 s, 4 s, 8 s (toast éphémère). 4. Attendre 20 s ; dump. 5. `adb shell cmd connectivity airplane-mode disable`. 6. Stats équipe, « Tout l'historique » : dump.
- **Attendu** : après 3 : une capture montre le toast « Échec de la synchronisation, réessaie plus tard » ; après 4 : le dump ne contient aucun libellé « Récupération… » (dialogue **fermé**) ; après 6 : **440** wars, comme en 1 (wars locales toujours là).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : le message est un toast éphémère absent du dump UI : à juger sur capture ; le reste est assertable
- [ ] OK [ ] KO

### CT-4.15 — Rafraîchir les données : nominal  📱 `#294` `#535`
- **Étapes** : 1. Session `C-Leader`, Stats équipe : noter le nombre de wars (dump). 2. Profil › « Rafraîchir les données » ; dump immédiat. 3. Attendre la fin (dump : plus de « Récupération… »). 4. Stats équipe : dump. 5. Alliés : dump de la liste.
- **Attendu** : après 2 : un indicateur de progression (« Récupération… ») est présent ; après 4 : nombre de wars identique à l'étape 1 (**440** sur tout l'historique) ; après 5 : aucun pseudo d'allié en double. La ligne « Rafraîchir les données » a pour sous-titre « Joueur · équipe · alliés · adversaires · wars · saisons ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-4.16 — Rafraîchir : double appui  📱🎯 `#298`
- **Étapes** : 1. Session `C-Leader` : 18595 Larii ; Profil ; `adb logcat -c`. 2. Relever dans le dump les bornes de « Rafraîchir les données ». 3. Enchaîner 4 appuis sur ce centre en une seule commande : `adb shell "input tap <x> <y>; input tap <x> <y>; input tap <x> <y>; input tap <x> <y>"`, avec captures à 0,5 s, 1 s, 2 s, 4 s. 4. Attendre la fin (dump : plus de « Récupération… »), puis 10 s de plus. 5. `adb shell pidof fr.harmoniamk.statsmkworld` ; `adb logcat -d -s AndroidRuntime`. 6. Stats équipe, « Tout l'historique » : dump.
- **Attendu** : après 4 : le dialogue est fermé (aucun libellé « Récupération… ») ; après 5 : un pid est renvoyé, logcat `AndroidRuntime` vide ; après 6 : **440** wars ; les captures de 3 ne montrent **aucun** toast « Échec de la synchronisation » et un seul dialogue de synchro.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : l'absence de toast d'erreur parasite (éphémère, hors dump) se juge sur les captures ; crash, dialogue et valeurs sont assertés par l'agent
- [ ] OK [ ] KO

### CT-4.17 — Rafraîchir : coupure réseau en cours  📱🎯 `#259` `#298` `#343`
- **Étapes** : 1. Session `C-Leader` : 18595 Larii ; Profil ; relever les bornes de « Rafraîchir les données ». 2. En une seule commande : `adb shell "input tap <x> <y>; cmd connectivity airplane-mode enable"`. 3. Captures à 1 s, 2 s, 4 s, 8 s ; puis, toutes les 2 s pendant 30 s, un dump (réseau **toujours coupé**). 4. `adb shell cmd connectivity airplane-mode disable`. 5. Stats équipe, « Tout l'historique » : dump.
- **Attendu** : au plus **25 s** après 2, et réseau toujours coupé, le dump ne contient plus aucun libellé « Récupération… » (pas de blocage jusqu'au retour du réseau) ; une capture montre le toast « Échec de la synchronisation, réessaie plus tard » ; après 5 : **440** wars (données locales conservées, cf. CT-4.8). Si « Synchronisation terminée » est apparu avant la coupure, le cas est non concluant : le rejouer.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : toast éphémère absent du dump UI : à juger sur capture ; la fermeture du dialogue est assertée par l'agent
- [ ] OK [ ] KO

### CT-4.18 — Transferts : rôles des membres conservés  📱🔥 `#163` `#298` `#440` `#452`
- **Prérequis** : build debug ; `debug_player_id` (Remote Config) renseigné.
- **Étapes** : 1. Session `S-Matrice` / `T-Dédiée`, Profil › « Debug / Matrice » : entrer dans la matrice avec « 16304 » (Hope, équipe 3240, roster 4031). 2. REST : `GET <RTDB_URL>/users/3240/16304/role.json` → `r`. 3. REST : `PUT <RTDB_URL>/users/3240/54894/role.json` avec `1` (mattias08 passé Admin ; membre du roster mkworld). 4. Debug : « Supprimer un joueur de Room » › « 54894 » ; « Diagnostiquer les joueurs manquants » ; « Ajouter en allié » sur 54894 (allié promu déjà présent dans `users/`). 5. « Mettre à jour les transferts » ; capture immédiate après la fin (toast). 6. REST : `GET` des rôles `users/3240/16304/role.json` et `users/3240/54894/role.json`, puis `newAllies/3240/54894.json`. 7. Remise à zéro : réimporter `/users/3240` (`T-Dédiée`).
- **Attendu** : après 2 : `r` = `2` si Hope est manager MKCentral (à vérifier), sinon `0` ; après 5 : toast « Transferts effectués » ; après 6 : `r` pour 16304 et `1` pour 54894 (rôles **inchangés**, aucune remise à `0`), `newAllies/3240/54894` vaut `null`.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-4.19 — Synchro journalière (worker) : délai et exécution  🧰 `#203` `#298` `#445`
- **Étapes** : 1. `adb shell settings put global auto_time 0` ; régler l'heure de l'émulateur à **02:30** (`X-Horloge`). 2. `adb shell pm clear fr.harmoniamk.statsmkworld` ; session `C-Leader`, notifications activées (Profil). 3. `adb shell dumpsys jobscheduler | grep -B2 -A12 UpdateDataWorker` : relever `<jobId>` et « Minimum latency ». Puis `am force-stop`, rouvrir l'app et relever de nouveau la latence. 4. Refaire 1 à 3 avec l'heure à **10:00**. 5. `adb shell cmd jobscheduler run -f fr.harmoniamk.statsmkworld <jobId>` ; attendre 30 s. 6. `adb shell dumpsys notification --noredact | grep "Données mises à jour"`. 7. Restaurer l'heure (`auto_time 1`).
- **Attendu** : après 3 : latence initiale ≈ **1 h 30** (prochain passage posé à 4 h 00) ; après réouverture de l'app, la latence vise toujours la même heure (elle n'est pas repoussée) ; après 4 : ≈ **18 h** ; après 5 : le job passe à l'état en cours puis terminé (`dumpsys jobscheduler`, sans erreur) et le suivant vise de nouveau 4 h ; après 6 : la notification « Données mises à jour » est présente (notifications actives) ; le job est contraint au réseau connecté.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Horloge` · **Grappe** : `G-SYSTEME` · **Raison** : l'exécution quotidienne réelle est remplacée par un lancement forcé du job (`cmd jobscheduler run -f`)
- [ ] OK [ ] KO

### CT-4.20 — Profil conservé après un rafraîchissement en échec  📱🎯 `#441`
- **Étapes** : 1. Profil › « Joueur ». 2. Mode avion ; « Rafraîchir les données » ; attendre 30 s. 3. Dump ; `airplane-mode disable`.
- **Attendu** : le dialogue se ferme, un message d'échec apparaît et le profil du joueur reste affiché (pas de loader).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-4.21 — Matrice avec un joueur sans roster mkworld  📱🎯
- **Étapes** : 1. Debug / Matrice › id `17360` › « Entrer dans la matrice ». 2. Attendre ; dump ; Profil › « Joueur ».
- **Attendu** : toast « Pas de roster mkworld » ; l'identité d'origine est conservée, mode matrice non activé.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `C-SansRoster`, `S-Matrice` · **Grappe** : `G-LECTURE` · **Raison** : toast éphémère
- [ ] OK [ ] KO

### CT-4.22 — Sortie de matrice sans `debug_player_id`  📱🔥🎯 `#440`
- **Étapes** : 1. Entrer en mode matrice. 2. Vider la clé Remote Config `debug_player_id` ; relancer. 3. « Sortir de la matrice » ; attendre ; Profil.
- **Attendu** : toast « Sortie de matrice impossible : aucun ID de joueur debug (vérifier la connexion puis réessayer) » ; le mode matrice reste actif.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `Console` · **Grappe** : `G-RESEAU` · **Raison** : clé Remote Config modifiée par l'humain
- [ ] OK [ ] KO

### CT-4.23 — Synchro avec RTDB refusée et MKCentral joignable  📱🔥🎯 `#438` `#445`
- **Étapes** : 1. Relever alliés, rôle Admin et `currentWar` d'un engagé. 2. Refuser ou bloquer la lecture RTDB (MKCentral répondant). 3. « Rafraîchir les données » ; attendre 30 s. 4. Relire les mêmes données ; rétablir.
- **Attendu** : le message d'échec de synchronisation s'affiche ; alliés, rôle Admin, engagements et id Discord des membres sont conservés.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : règles RTDB à modifier sur la base de test
- [ ] OK [ ] KO

### CT-4.24 — Allié dont la fiche MKCentral échoue  📱🎯 `#438`
- **Étapes** : 1. Profil › Équipe › « Alliés » : relever la liste. 2. Faire échouer la requête MKCentral d'un allié (`P-Proxy`). 3. « Rafraîchir les données » ; relire la liste.
- **Attendu** : l'allié reste dans la liste.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : blocage d'une requête précise
- [ ] OK [ ] KO

### CT-4.25 — Deux synchros simultanées  📱🔥🎯 `#438`
- **Étapes** : 1. `GET newAllies/3240.json` → `avant`. 2. Debug › « Lancer la synchro (worker) » puis, sans attendre, Profil › « Rafraîchir les données ». 3. Attendre la fin ; `GET` → `apres`.
- **Attendu** : `apres` = `avant` : aucun allié supprimé ni dupliqué.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `T-Dédiée`, `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-4.26 — Worker en échec ou sans session : pas de notification, reprise  📱🎯 `#445`
- **Étapes** : 1. Notifications activées ; mode avion ; Debug › « Lancer la synchro (worker) » ; attendre 10 s ; lire `dumpsys notification`. 2. Rétablir le réseau ; attendre 3 min sans rien relancer ; relire. 3. Effacer la notification ; se déconnecter ; forcer le job `UpdateDataWorker` ; relire.
- **Attendu** : après 1 : aucune notification « Données mises à jour » ; après 2 : la nouvelle tentative réussit et la notification apparaît ; après 3 : aucune notification.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `N-Avion` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-4.27 — Réouvertures avant la première synchro automatique  🧰🎯 `#445`
- **Étapes** : 1. Heure 02:30 ; `pm clear` ; session. 2. Rouvrir l'app plusieurs fois à des heures différentes. 3. Relever la latence du job `UpdateDataWorker`.
- **Attendu** : la première exécution reste prévue vers 4 h.
- **Note** : sur une installation déjà planifiée à une autre heure (mise à jour de l'app), le prochain passage garde cette heure ; le suivant revient à 4 h.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `X-Horloge` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-4.28 — Deux rosters avec chacun une war en cours  📱🔥🎯 `#445`
- **Étapes** : 1. Équipe 2601 : créer une war en cours sur chacun de deux rosters, avec un allié engagé dans chacune. 2. « Rafraîchir les données ». 3. Ouvrir chaque war et AddWar.
- **Attendu** : les alliés engagés sont rétablis dans les deux rosters.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi` · **Grappe** : `G-WAR` · **Raison** : deux sessions et préparation RTDB
- [ ] OK [ ] KO

### CT-4.29 — Échec de sortie de matrice  📱🎯 `#440`
- **Prérequis** : accès Debug ; `debug_player_id` (Remote Config) renseigné.
- **Étapes** : 1. Session `S-Matrice`, Profil › « Debug / Matrice » : entrer dans la matrice avec « 28695 ». 2. `adb shell cmd connectivity airplane-mode enable`. 3. « Sortir de la matrice » ; captures à 1 s, 2 s, 4 s (toast éphémère) ; attendre 30 s ; dump. 4. `airplane-mode disable` ; Profil › « Joueur ».
- **Attendu** : après 3 : toast « Échec de la synchro (étape … », dialogue fermé, bouton « Sortir de la matrice » toujours présent ; après 4 : le joueur affiché reste celui de la matrice (28695).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `N-Avion` · **Grappe** : `G-RESEAU` · **Raison** : toast éphémère
- [ ] OK [ ] KO

### CT-4.30 — Avatars MKCentral lents : synchro réussie  📱🎯 `#445`
- **Étapes** : 1. Synchro normale ; Profil › Équipe : noter les avatars. 2. Retarder de 4 s les réponses `registry/players/{id}` des autres membres (`P-Proxy`). 3. « Rafraîchir les données » ; attendre 30 s.
- **Attendu** : aucun message d'échec ; wars et saisons à jour ; les avatars déjà connus restent affichés.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : retard de requêtes précises
- [ ] OK [ ] KO

### CT-4.31 — Page d'équipes en échec : annuaire conservé  📱🎯 `#445` `#472`
- **Étapes** : 1. Synchro normale ; relever dans l'annuaire une équipe absente de la première page MKCentral. 2. Bloquer la page 2 de la liste des équipes (`P-Proxy`). 3. « Rafraîchir les données » ; ouvrir l'annuaire et une war contre cette équipe.
- **Attendu** : après 3 : le message « Échec de la synchronisation, réessaie plus tard » s'affiche ; l'équipe reste dans l'annuaire et son nom s'affiche sur la war (pas « Équipe inconnue »).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : blocage d'une page précise
- [ ] OK [ ] KO

### CT-4.32 — Saisons conservées après une synchro au délai dépassé  📱🎯 `#445`
- **Étapes** : 1. Équipe avec au moins deux saisons ; vérifier le sélecteur de saison. 2. Brider fortement le réseau ; « Rafraîchir les données » jusqu'au message d'échec. 3. Passer en mode avion ; relancer l'app ; rouvrir le sélecteur.
- **Attendu** : toutes les saisons sont encore proposées.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : débit bridé ; l'instant exact du délai n'est pas maîtrisable
- [ ] OK [ ] KO

### CT-4.33 — Démarrage hors ligne : saisons rattrapées au retour du réseau  📱🔥🎯 `#445`
- **Étapes** : 1. Ajouter une saison à l'équipe par REST. 2. Mode avion ; fermer puis relancer l'app. 3. Rétablir le réseau sans relancer l'app ; attendre 30 s ; ouvrir le sélecteur de saison.
- **Attendu** : la nouvelle saison est proposée.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `N-Avion`, `Console` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-4.34 — Lecture partielle en échec : message et reprise  📱🔥🎯 `#472`
- **Étapes** : 1. Synchro normale ; noter la date de dernière synchronisation (bas du Profil) et le sélecteur de saison. 2. Refuser la seule lecture RTDB `seasons/{teamId}`. 3. « Rafraîchir les données » ; attendre 30 s. 4. Notifications activées : Debug › « Lancer la synchro (worker) » ; lire `dumpsys notification`. 5. Se déconnecter puis se reconnecter ; bas du Profil. 6. Rétablir les règles ; « Rafraîchir les données » ; bas du Profil.
- **Attendu** : après 3 : message « Échec de la synchronisation, réessaie plus tard », saisons conservées, date inchangée ; après 4 : aucune notification « Données mises à jour » ; après 5 : la connexion réussit, sans date de dernière synchronisation ; après 6 : la date apparaît.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : règles RTDB à modifier sur la base de test
- [ ] OK [ ] KO

### CT-4.35 — Fiches des alliés lentes : délai borné  📱🔥🎯 `#472`
- **Étapes** : 1. Synchro normale avec au moins deux alliés. 2. Retarder de 10 s les réponses `registry/players/{id}` des alliés (`P-Proxy`). 3. « Rafraîchir les données » ; attendre 30 s ; relire la liste des alliés. 4. Ajouter par REST un allié absent de l'appareil, réponse retardée aussi ; rafraîchir. 5. Retard maintenu : se déconnecter puis se reconnecter.
- **Attendu** : après 3 : aucun message d'échec, alliés conservés ; après 4 : message « Échec de la synchronisation, réessaie plus tard », wars et saisons à jour ; après 5 : la connexion réussit, sans message d'erreur.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `P-Proxy`, `Console` · **Grappe** : `G-RESEAU` · **Raison** : retard de requêtes précises
- [ ] OK [ ] KO

### CT-4.36 — Sortie de matrice avec lecture partielle en échec  📱🔥🎯 `#472`
- **Prérequis** : accès Debug ; `debug_player_id` (Remote Config) renseigné.
- **Étapes** : 1. Session `S-Matrice`, Profil › « Debug / Matrice » : entrer dans la matrice avec « 28695 ». 2. Refuser la seule lecture RTDB `seasons/{teamId}` de l'équipe du joueur `debug_player_id`. 3. « Sortir de la matrice » ; captures à 1 s, 2 s, 4 s ; attendre 30 s ; dump. 4. Rétablir les règles.
- **Attendu** : après 3 : aucun toast d'échec, le bouton affiche « Entrer dans la matrice » (mode matrice quitté).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : règles RTDB à modifier sur la base de test
- [ ] OK [ ] KO

### CT-4.37 — Liste d'équipes MKCentral vide  📱🎯 `#489`
- **Étapes** : 1. Synchro avec une réponse valide mais vide à la liste des équipes. 2. Ouvrir l'Annuaire.
- **Attendu** : après 1 : message « Échec de la synchronisation, réessaie plus tard » ; après 2 : l'annuaire précédent est conservé.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : réponse API à simuler
- [ ] OK [ ] KO

### CT-4.38 — Membre parti de l'équipe MKCentral  📱
- **Étapes** : 1. Avec un membre ayant quitté l'équipe sur MKCentral, « Rafraîchir les données ». 2. Profil › « Équipe » › Membres.
- **Attendu** : le membre parti n'est plus listé ; dans les wars passées qu'il a jouées, sa ligne affiche son nom ou « Joueur inconnu » (jamais de ligne vide ni d'id brut).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : action côté MKCentral
- [ ] OK [ ] KO

### CT-4.39 — Synchro en tâche de fond sans roster mkworld  🧰📱
- **Étapes** : 1. Session d'un joueur sans roster mkworld. 2. Lancer la synchro (worker). 3. Observer notification et WorkManager.
- **Attendu** : ni notification ni nouvelle tentative.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-SansRoster` · **Grappe** : `G-LECTURE` · **Raison** : session sans roster requise
- [ ] OK [ ] KO

### CT-4.40 — Cellule de war pendant une synchro des équipes  📱🎯  `#520`
- **Étapes** : 1. Pendant « Rafraîchir les données », afficher une cellule de war ; rester sur l'écran.
- **Attendu** : le nom de l'adversaire apparaît sans quitter l'écran.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-4.41 — Changement d'équipe en cours de war  📱🔥🎯 `#520`
- **Étapes** : 1. War en cours. 2. Le créateur change d'équipe ou de roster sur MKCentral. 3. « Rafraîchir les données », valider la war.
- **Attendu** : la war reste sous le roster hôte d'origine et les joueurs de l'ancienne équipe sont libérés, sans nœud créé dans la nouvelle.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `Console`, `W-EnCours` · **Grappe** : `G-DESTRUCTIF` · **Raison** : action MKCentral hors environnement de test
- [ ] OK [ ] KO

### CT-4.42 — MKCentral en erreur HTTP ou au contenu illisible  📱🎯
- **Étapes** : 1. Session `C-Leader`, synchro faite ; dump de Profil › « Équipe ». 2. Proxy répondant aux requêtes `mkcentral.com` par une erreur HTTP 500 ; Profil › « Rafraîchir les données » ; attendre la fin ; dump ; `pidof`. 3. Recommencer avec une réponse 200 contenant une page HTML. 4. Retirer le proxy.
- **Attendu** : après 2 et 3 : message « Échec de la synchronisation, réessaie plus tard » ; équipe et joueurs identiques à 1 (cache conservé) ; `pidof` non vide (aucun crash).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `P-Proxy`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : réécriture des réponses HTTPS (certificat du proxy à faire accepter)
- [ ] OK [ ] KO

### CT-4.43 — Équipe MKCentral renvoyée sans joueur ou sans roster mkworld  📱🎯  `#534`
- **Étapes** : 1. Session synchronisée ; relever les membres. 2. Proxy renvoyant `registry/teams/<id>` sans joueur (puis sans roster mkworld) ; « Rafraîchir les données » ; dump. 3. Retirer le proxy.
- **Attendu** : membres conservés et message d'échec.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : réécriture des réponses HTTPS
- [ ] OK [ ] KO

### CT-4.44 — Premier démarrage : MKCentral injoignable, RTDB joignable  📱🎯  `#534`
- **Étapes** : 1. Cache des tournois vide, MKCentral bloqué par proxy, Firebase accessible ; lancer l'app. 2. Rétablir MKCentral ; attendre 10 min sans relancer. 3. Ouvrir une war officielle puis sa fiche tournoi.
- **Attendu** : les tournois sont récupérés sans relancer l'app.
- **Note** : Le worker retente au plus 3 fois après un échec.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : blocage sélectif par proxy
- [ ] OK [ ] KO

### CT-4.45 — Synchro : rôles recalculés depuis MKCentral  📱🔥🎯

- **Étapes** : 1. `rtdb.py put users/874/18595/role 2` et `users/874/13963/role 0`, `users/874/5052/role 1` (`--allow-team 874`). 2. Session `C-Leader` Marss (13963) ; attendre la fin de la synchro. 3. `rtdb.py get users/874`. 4. Réimporter `/users/874`.
- **Attendu** : après 3 : 13963 et 5052 valent `2` (leaders MKCentral, partis de 0 et 1) ; 18595 vaut `0` s'il n'est pas manager MKCentral (à vérifier ; `2` s'il l'est).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-4.46 — Transferts : membre parti puis synchro  📱🔥🎯

- **Étapes** : 1. Avec un membre ayant quitté l'équipe sur MKCentral : « Rafraîchir les données ». 2. Profil › « Debug / Matrice » › « Mettre à jour les transferts ». 3. Lire `newAllies/<teamId>` et `users/<teamId>` ; ouvrir une war passée qu'il a jouée.
- **Attendu** : le membre parti est dans `newAllies/`, n'est plus dans `users/` et son nom s'affiche dans la war passée (KO attendu : la synchro le retire de Room avant que les transferts ne le voient).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : action côté MKCentral
- [ ] OK [ ] KO

### CT-4.47 — Synchro avec war en cours et fiches de joueurs lentes  📱🎯

- **Étapes** : 1. War en cours avec au moins 5 joueurs absents de Room (alliés supprimés par Debug › « Supprimer un joueur de Room »). 2. Retarder de 10 s les réponses `registry/players/{id}` (`P-Proxy`). 3. « Rafraîchir les données » ; attendre 60 s ; dump.
- **Attendu** : la synchro aboutit sans message d'échec (KO attendu : les lectures en séquence peuvent dépasser le délai global de 25 s).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : retard de requêtes précises
- [ ] OK [ ] KO

---

## 5. Notifications

> **Périmètre** : Permission, interrupteur, notification de synchro et ouverture depuis la notification. Les cas de permission (5.1 à 5.4) exigent un émulateur **Android 13+** (`adb shell getprop ro.build.version.sdk` ≥ 33) ; en dessous, ils sont `non-execute` (§ 0.5). Boutons du dialogue système : « Autoriser » / « Ne pas autoriser » (`com.android.permissioncontroller:id/permission_allow_button` / `permission_deny_button`). Interrupteur du Profil : ligne « Notifications » (sous-titre « Alertes push »), lu par l'attribut `checked` du nœud `Switch` du dump.

### CT-5.1 — Permission de notification : accepter  📱 `#189` `#299`
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld` (révoque aussi la permission) ; `adb shell getprop ro.build.version.sdk` (≥ 33). 2. `adb shell monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1` ; attendre « Bienvenue sur Stats MKWorld ! ». 3. Appuyer sur « Suivant » ; attendre « Autoriser l'ouverture des liens ». 4. Appuyer sur « Réglage des liens », puis `adb shell input keyevent KEYCODE_BACK` jusqu'au retour dans l'app ; attendre « Autoriser les notifications ». 5. Appuyer sur « Activer » ; dump. 6. Appuyer sur « Autoriser » ; attendre 3 s ; dump. 7. `adb shell dumpsys package fr.harmoniamk.statsmkworld | grep "POST_NOTIFICATIONS: granted"`.
- **Attendu** : après 5 : le dump contient le bouton « Autoriser » du dialogue système ; après 6 : le dump contient « Connexion via Discord » et le bouton « Connexion », et **ne contient pas** « Recherche du profil » ni « Tout est prêt ! » ; après 7 : `granted=true`.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `I-Neuf`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-5.2 — Permission de notification : refuser  📱 `#189` `#299`
- **Prérequis** : CT-5.1 (même parcours).
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld` ; `adb shell monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1`. 2. Mêmes étapes 2 à 5 que CT-5.1, jusqu'au dialogue système. 3. Appuyer sur « Ne pas autoriser » ; attendre 3 s ; dump. 4. `adb shell dumpsys package fr.harmoniamk.statsmkworld | grep "POST_NOTIFICATIONS: granted"`.
- **Attendu** : après 3 : le dump contient « Connexion via Discord » et « Connexion », pas « Recherche du profil » (parcours possible sans notifications) ; après 4 : `granted=false`.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `I-Neuf`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-5.3 — Notifications : première demande (Android 13+)  📱 `#114` `#299`
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld` ; lancer l'app (`monkey`) ; avancer comme en CT-5.1 (étapes 2 à 4) jusqu'à « Autoriser les notifications ». 2. `adb shell run-as fr.harmoniamk.statsmkworld sh -c 'cat files/datastore/datastore.preferences_pb 2>/dev/null | grep -a -c firstTimeAskingNotifications'` → `avant`. 3. Appuyer sur « Activer » ; dump. 4. Appuyer sur « Autoriser » ; attendre « Connexion via Discord ». 5. Même commande qu'en 2 → `apres`.
- **Attendu** : après 3 : le dump contient le dialogue système (bouton « Autoriser ») ; `avant` = **0** (ou fichier absent) et `apres` = **1** (clé `firstTimeAskingNotifications` posée).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `I-Neuf`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-5.4 — Notifications : refus définitif → popup réglages  📱 `#114` `#299` `#337`
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld` ; session `C-Membre` (54894 mattias08, écran de connexion › « Debug ») ; Profil. 2. Appuyer sur la ligne « Notifications » ; appuyer sur « Ne pas autoriser ». 3. Appuyer de nouveau sur « Notifications » ; appuyer sur « Ne pas autoriser » (2ᵉ refus : définitif). 4. Appuyer une 3ᵉ fois sur « Notifications » ; dump. 5. Appuyer sur « Ouvrir les paramètres » ; dump ; `adb shell input keyevent KEYCODE_BACK`. 6. Signup : `adb shell pm clear fr.harmoniamk.statsmkworld` ; `adb shell pm set-permission-flags fr.harmoniamk.statsmkworld android.permission.POST_NOTIFICATIONS user-set user-fixed` ; lancer l'app (`monkey`) et avancer comme en CT-5.1 (étapes 2 à 4) ; appuyer sur « Activer » ; attendre 3 s ; dump.
- **Attendu** : après 4 : aucun dialogue système ; le dump contient « Activer les notifications », « Tu dois activer les notifications dans les paramètres » et « Ouvrir les paramètres » ; après 5 : le dump est celui des réglages de l'app (paquet `com.android.settings`) ; après 6 : aucun popup, le dump contient « Connexion via Discord » (passage à l'étape suivante **sans popup** : comportement confirmé par `SignupScreen`, qui enchaîne vers l'authentification).
- **Limite** : la branche « réglages » de Signup avec le drapeau « déjà demandée » posé n'est pas atteignable seule (le DataStore est vidé à la déconnexion et `pm clear` vide aussi le drapeau) ; l'étape 6 couvre le refus définitif système (drapeau `user-fixed`), qui passe par le même retour vers l'authentification.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre`, `I-Neuf`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-5.5 — Notifications : Android ≤ 12 inchangé  📱 `#114` `#299`
- **Étapes** : 1. Appareil Android ≤ 12 (API ≤ 32) : installer l'APK debug, `pm clear`. 2. Onboarding : à « Autoriser les notifications », appuyer sur « Activer » ; vérifier qu'aucun dialogue système n'apparaît et que « Connexion via Discord » s'affiche. 3. Session connectée, Profil : appuyer sur « Notifications » (désactiver), puis de nouveau (activer) ; dump après chaque appui.
- **Attendu** : après 2 : pas de dialogue de permission, passage direct à l'authentification ; après 3 : l'interrupteur bascule `checked=false` puis `checked=true`, sans dialogue ni popup.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `I-Neuf` · **Grappe** : `G-LECTURE` · **Raison** : exige un AVD Android ≤ 12 absent du catalogue § 0.1 (l'émulateur de recette est en API 33+) ; à jouer sur un appareil ou un AVD ancien
- [ ] OK [ ] KO

### CT-5.6 — Interrupteur Notifications  📱 `#299` `#337`
- **Prérequis** : Android 13+, permission accordée.
- **Étapes** : 1. `adb shell pm grant fr.harmoniamk.statsmkworld android.permission.POST_NOTIFICATIONS` ; session `C-Membre` (54894 mattias08) ; Profil › ligne « Notifications » ; dump. 2. Appuyer sur la ligne « Notifications » ; dump. 3. Appuyer de nouveau ; dump. 4. Appuyer une 3ᵉ fois ; dump. 5. `adb shell run-as fr.harmoniamk.statsmkworld sh -c 'cat files/datastore/datastore.preferences_pb | grep -a -A1 notificationsEnabled'`.
- **Attendu** : le `Switch` de la ligne « Notifications » vaut `checked=true` après 1 (défaut), `false` après 2, `true` après 3, `false` après 4 ; aucun dialogue ni popup ; après 5 : la clé `notificationsEnabled` est présente. Cas de permission : CT-5.3 et CT-5.4.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-5.7 — Notifications coupées depuis les réglages Android  📱🎯 `#299` `#337`
- **Prérequis** : CT-5.6 (permission accordée, interrupteur actif).
- **Étapes** : 1. `adb shell pm grant fr.harmoniamk.statsmkworld android.permission.POST_NOTIFICATIONS` ; session `C-Membre` ; Profil ; dump (interrupteur « Notifications » actif). 2. `adb shell am start -a android.settings.APP_NOTIFICATION_SETTINGS --es android.provider.extra.APP_PACKAGE fr.harmoniamk.statsmkworld` ; dump. 3. Appuyer sur le premier interrupteur (`android:id/switch_widget`, notifications de l'app) pour le passer à `checked=false` ; dump. 4. `adb shell input keyevent KEYCODE_BACK` jusqu'au retour dans l'app (ou `monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1`) ; attendre « Réglages » ; dump. 5. Remise à zéro : refaire 2 et 3 pour réactiver, ou `pm grant`.
- **Attendu** : après 1 : `checked=true` sur la ligne « Notifications » ; après 3 : interrupteur des réglages système `checked=false` ; après 4 : le `Switch` de la ligne « Notifications » vaut `checked=false` (état réel relu au retour au premier plan).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-5.8 — Ouverture depuis une notification  📱 `#270` `#299` `#337` `#363`
- **Prérequis** : notifications activées (CT-5.6) ; synchro déclenchée à la main via Debug › « Lancer la synchro (worker) » (build debug).
- **Étapes** : 1. `adb shell pm grant fr.harmoniamk.statsmkworld android.permission.POST_NOTIFICATIONS` ; session `C-Leader` (18595 Larii) ; Profil : vérifier « Notifications » actif. 2. `adb shell am force-stop fr.harmoniamk.statsmkworld`, relancer l'app, session `C-Leader` ; Profil › Debug › « Lancer la synchro (worker) » (toast « Synchro (worker) demandée ») ; attendre 30 s. 3. (Étape réservée, numérotation conservée.) 4. `adb shell cmd statusbar expand-notifications` ; dump. 5. Appuyer sur la notification « Données mises à jour » (titre « Stats MKWorld ») ; attendre 5 s ; dump ; `adb shell dumpsys notification --noredact | grep "Données mises à jour"`. 6. Variante en arrière-plan : lancer l'app (Profil), `adb shell input keyevent KEYCODE_HOME`, relancer l'action Debug de 2 (sans `force-stop`) puis 4, appuyer sur la notification ; dump.
- **Attendu** : après 4 : le dump contient « Stats MKWorld » et « Données mises à jour » ; après 5 : l'app est au premier plan (paquet `fr.harmoniamk.statsmkworld`), le dump contient « Momentum » (Accueil), et la notification a disparu (`grep` vide : fermée au clic) ; après 6 : l'app revient au premier plan sur l'écran quitté (Profil), pas sur l'Accueil.
- **Note #270** : la notification porte un `PendingIntent` (immuable) vers `MainActivity` et se ferme au clic.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-5.9 — Notifications coupées dans le système (Android 12 ou moins)  📱🎯  `#520`
- **Étapes** : 1. Android ≤ 12 : couper les notifications de l'app dans les réglages système. 2. Profil : appuyer sur l'interrupteur « Notifications ».
- **Attendu** : l'appui ouvre la popup « Ouvrir les paramètres » ; après réactivation dans les réglages et retour, l'interrupteur est allumé sans second appui.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-Leader` · **Grappe** : `G-SYSTEME` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-5.10 — Retour des réglages Android : popup fermée  📱🎯  `#520`
- **Étapes** : 1. Popup de permission › « Ouvrir les paramètres ». 2. Revenir dans l'app.
- **Attendu** : la popup n'est plus affichée.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-Leader` · **Grappe** : `G-SYSTEME` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-5.11 — Permission accordée depuis l'interrupteur éteint  📱🎯 `#520`
- **Étapes** : 1. Android 13+ : interrupteur « Notifications » éteint et permission non accordée (refusée une fois au plus). 2. Appuyer sur l'interrupteur ; autoriser.
- **Attendu** : l'interrupteur est allumé, sans second appui.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `C-Leader` · **Grappe** : `G-SYSTEME` · **Raison** : état de la permission à préparer
- [ ] OK [ ] KO

### CT-5.12 — Debug « Test notif » avec les notifications désactivées  📱🎯 `#535`
- **Étapes** : 1. Profil : interrupteur « Notifications » éteint. 2. Debug › « Test notif » ; capture.
- **Attendu** : un toast « Les notifications sont désactivées dans l'application. » ; aucune notification.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-SYSTEME` · **Raison** : toast jugé sur capture
- [ ] OK [ ] KO

### CT-5.13 — Tournoi illisible pendant la synchro périodique  📱🎯

- **Étapes** : 1. Faire échouer la seule lecture des tournois (`P-Proxy`) sur un appareil dont le cache des tournois est incomplet. 2. Debug › « Lancer la synchro (worker) » ; attendre ; relever les notifications et les journaux WorkManager.
- **Attendu** : la synchro des données réussit, aucune notification n'est émise pour ce passage et une nouvelle tentative est planifiée.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : coupure d'une requête précise
- [ ] OK [ ] KO

---

## 6. Accueil

> **Périmètre** : Carte de salutation, momentum, chiffres clés, bandeau de série, dernières wars, bannière « En direct » et réactivité. Sauf mention, session `C-Leader` Larii (18595, équipe 874, roster 3931), Accueil, saison 4 (en cours), valeurs de `ATTENDUS.md` § Roster 3931. Bascule « Moi » / « Équipe » : boutons « Moi » et « Équipe » ; fenêtre : « 5 dernières » / « 10 dernières » ; chaque lecture = un `uiautomator dump`.

### CT-6.1 — Joueur avec roster : war live affichée  📱 `#166` `#165` `#300` `#350` `#535`
- **Prérequis** : war en cours pour l'équipe (`W-EnCours`).
- **Étapes** : 1. Session `C-Leader` Larii ; Profil › Debug › « Créer une war de test » (non terminée, 4 courses) ; revenir à l'onglet Accueil. 2. Attendre « Momentum » ; dump.
- **Attendu** : le dump contient « En direct · 12 joueurs » (6 par équipe ; bannière de war en cours), « vs » suivi du nom de l'adversaire, un score, un écart signé (`+n` / `-n`) et « 8 courses restantes ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-6.2 — Accueil réactif aux wars synchronisées  📱 `#200` `#300`
- **Prérequis** : A1 sur l'Accueil ; A2 (même équipe 874) pour valider une war.
- **Étapes** : 1. A1 : session `C-Leader` Larii, Accueil, « Équipe », « Tout l'historique » ; dump → `avant` (relever le winrate et l'adversaire de la 1ʳᵉ des « 3 dernières wars »). 2. A2 : session `C-Admin` Guyal (5052) ; Debug › « Créer une war de test » (terminée, victoire, adversaire différent de `avant`) ; Accueil ; « Valider la war ». 3. A1 : Profil › « Rafraîchir les données » ; attendre la fin ; revenir à l'Accueil ; dump → `apres`.
- **Attendu** : `apres` contient le nouvel adversaire en tête des dernières wars ; le winrate reflète la victoire ajoutée (l'Accueil n'affiche aucun nombre de wars ; le bilan se lit dans Stats) ; A1 est restée sur l'Accueil, en vue « Équipe » et « Tout l'historique » (vue et filtres conservés).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader`, `C-Admin`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-6.3 — Filtres de l'Accueil inchangés  📱 `#200` `#300`
- **Étapes** : 1. Accueil, saison 4 ; dump → `d1`. 2. Ouvrir le menu de saison, choisir « Saison 3 » ; attendre la fin du chargement ; deux dumps à 2 s d'intervalle → `d2a`, `d2b`. 3. Appuyer sur « Officiels » (filtre amicaux / officiels) ; après la fin du chargement, deux dumps → `d3a`, `d3b`. 4. Rebasculer sur « Saison 4 » et sur le filtre initial ; dump → `d4`.
- **Attendu** : `d2a` = `d2b` et `d3a` = `d3b` (aucun second rafraîchissement : les valeurs ne bougent plus après la 1ʳᵉ mise à jour) ; `d2a` ≠ `d1` (valeurs de la saison 3) ; `d4` = `d1`.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.4 — Position moyenne : jamais « 0 »  📱 `#160` `#300` `#347` `#492` `#520`
- **Étapes** : 1. Accueil, « Moi », « Tout l'historique » ; dump. 2. Ouvrir le menu de saison, choisir « Saison 1 » ; dump. 3. Choisir « Saison 4 » ; dump.
- **Attendu** : la tuile de position moyenne vaut **6,2** après 1 et 2, **6,1** après 3 (une décimale sur l'Accueil ; valeurs 6,20, 6,16 et 6,15, sur toutes les courses courues, wars partielles comprises) ; elle n'est jamais « 0 » ni une plage (`4 - 5`). Le cas « positions 1 puis 2 → 1,5 » est couvert par CT-25.3.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.5 — Forme récente : moyenne décimale  📱 `#183` `#300`
- **Étapes** : 1. Accueil, « Moi », « Tout l'historique », « 10 dernières » ; dump. 2. « 5 dernières » ; dump.
- **Attendu** : le dump contient la légende « forme 10 wars vs moyenne globale » (puis « forme 5 wars… ») ; la valeur de position de la tuile a une **virgule et une partie décimale** (motif `\d,\d`), jamais un entier seul ; la position moyenne « Tout l'historique » vaut 6,2 (6,20 sans zéro final). La forme récente n'affiche que l'écart de winrate, pas de position.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.6 — Cellule de war à jour (liste Accueil)  📱 `#201` `#300`
- **Prérequis** : A1 sur l'Accueil ; accès REST à la base de test. Une war validée n'a pas d'édition dans l'app.
- **Étapes** : 1. A1 : session `C-Leader` Larii, Accueil, « Équipe » ; dump → `avant` (score et écart de la 1ʳᵉ des « 3 dernières wars »). 2. Depuis l'hôte, ajouter par REST une pénalité de 10 pts à l'adversaire dans le nœud de la war n° 440 (`PATCH wars/3931/<id>.json` avec `penalties`). 3. A1 : Profil › « Rafraîchir les données » ; attendre la fin ; revenir à l'écran de départ ; dump → `apres`.
- **Attendu** : la cellule de la war du 17/12/2026 sur A1 passe de l'écart **+180** à **+190** (pénalité adverse) ; `apres` ≠ `avant` sur cette seule cellule ; la vue « Équipe » est conservée.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `Console`, `D-Import`, `C-Leader` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-6.7 — Carte de salutation  📱 `#300` `#376`
- **Étapes** : 1. Accueil ; dump. 2. Appuyer sur la carte de salutation ; attendre 2 s ; dump.
- **Attendu** : après 1 : le dump contient « Salut, Larii » (ou le prénom de profil) et, en sous-titre, le seul nom de l'équipe (sans « voir mon profil ») ; après 2 : la carte n'est pas cliquable, le dump est identique à celui de 1 (toujours l'Accueil).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.8 — Bascule Moi / Équipe  📱 `#294` `#300`
- **Étapes** : 1. Session `C-Leader` Larii (18595), attendre l'Accueil. 2. Appuyer sur « Équipe » ; dump UI. 3. Appuyer sur « Moi » ; dump UI. 4. Répéter 2 et 3 deux fois. 5. Comparer les dumps entre eux.
- **Attendu** : dump « Équipe » : saison 4 à 105 wars, winrate 52,38 % (bilan 55-0-50 à lire dans Stats › Équipe) (ATTENDUS.md, équipe 874) ; dump « Moi » : valeurs de Larii (section « joueur de référence Larii » d'ATTENDUS.md) ; Momentum, chiffres clés, série et 3 dernières wars **différents** entre les deux dumps ; chaque dump « Équipe » (resp. « Moi ») est identique au précédent de même scope ; 3ᵉ chiffre clé : % de courses gagnées en « Équipe », position moyenne en « Moi ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.9 — Momentum : fenêtre 5 / 10  📱 `#300` `#541`
- **Étapes** : 1. Écran de 360 dp de large. Accueil, « Équipe » ; appuyer sur « 5 dernières » ; dump + capture → `c5`. 2. Appuyer sur « 10 dernières » ; dump + capture → `c10`.
- **Attendu** : `c5` contient 5 pastilles de résultat, `c10` en contient 10 (comptées dans le dump) ; 10 dernières : 7-0-3 (`ATTENDUS.md` § Forme récente) ; le libellé « 5 dernières » / « 10 dernières » de la carte Momentum est sur sa propre ligne, sous les pastilles. **Verdict humain sur capture** : courbe de la bonne longueur, pastilles vertes (victoire) / blanches (nul) / rouges (défaite) conformes aux wars 431 à 440 ; libellé lisible ; les 10 pastilles sont entières (carrées, aucune coupée).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : couleurs, forme de la courbe, libellé et pastilles jugés sur capture ; nombre de pastilles assertable
- [ ] OK [ ] KO

### CT-6.10 — Momentum : moins de wars que la fenêtre  📱🎯 `#300` `#443`
- **Prérequis** : équipe 3266, saison 3 (3 défaites).
- **Étapes** : 1. Session `S-Matrice` : 62790 iKamZ (équipe 3266) ; Accueil, « Équipe », saison 3. 2. Appuyer sur « 10 dernières » ; dump + capture.
- **Attendu** : le dump contient **3** pastilles (toutes défaites), aucun crash, l'app reste au premier plan ; l'évolution affiche « → 0 % » en blanc (écart nul), jamais « ↗ +0 % » en vert. **Verdict humain sur capture** : courbe à 3 points lisible et blanche.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE` · **Raison** : lisibilité de la courbe dégénérée jugée sur capture ; nombre de pastilles assertable
- [ ] OK [ ] KO

### CT-6.11 — Momentum : une seule war  📱🎯 `#300`
- **Étapes** : 1. Session `S-Matrice` 62790 iKamZ (équipe 3266) ; Accueil, « Équipe » ; menu de saison › « Saison 2 » (1 war). 2. Dump ; `adb shell pidof fr.harmoniamk.statsmkworld`.
- **Attendu** : le dump contient **1** pastille de victoire et un winrate de 100 % (bilan 1-0-0 à lire dans Stats) ; aucune flèche d'évolution (indicateur masqué ou neutre) ; `pidof` renvoie un pid (pas de crash).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.12 — Indicateur d'évolution : libellé de référence  📱 `#300`
- **Étapes** : 1. Accueil, « Équipe », « 10 dernières », saison 4 ; dump. 2. Menu de saison › « Tout l'historique » ; dump.
- **Attendu** : après 1 : le dump contient « forme 10 wars vs moyenne de la saison » ; après 2 : « forme 10 wars vs moyenne globale ». Le sens de la flèche (↗ vert à la hausse, ↘ rouge à la baisse) se juge en CT-6.9.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.13 — Chiffres clés  📱 `#300` `#376`
- **Étapes** : 1. Accueil, « Équipe », saison 4 ; dump → `home`. 2. Onglet Stats, vue « Équipe », saison 4 ; dump → `stats`. 3. Répéter 1 et 2 en « Tout l'historique ».
- **Attendu** : saison 4 : winrate **52,38 %** et tuile « Écart moyen » (écart de points, ex. « +24 », libellé « Score moyen » absent en vue Équipe) de même valeur dans `home` et dans `stats` ; tout l'historique : **49,32 %** et « Écart moyen » identique dans les deux écrans.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.14 — Bandeau de série : victoires et défaites  📱 `#300`
- **Étapes** : 1. Accueil, « Équipe », saison 4 ; dump. 2. Menu de saison › « Saison 2 » ; dump. 3. Session `S-Matrice` 62790 iKamZ, « Équipe », saison 3 ; dump. 4. Dans la saison 4 de 874, créer une war de test terminée en **défaite** et la valider (cf. CT-12.1) ; revenir à l'Accueil ; dump.
- **Attendu** : après 1 : « Série de 3 victoires » et « En cours — record : 5 » ; après 2 : « Série de 2 défaites » (série en cours -2, `ATTENDUS.md`) ; après 3 : « Série de 3 défaites » ; après 4 : « Série de 1 défaite ». Un nul en tête de série est ignoré : le bandeau de la série précédente reste affiché. Couleur de flamme : CT-6.9.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `S-Matrice`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-6.15 — Trois dernières wars : Moi vs Équipe  📱 `#300`
- **Étapes** : 1. Accueil, « Équipe », saison 4 ; dump (noter les 3 adversaires). 2. « Moi » ; dump. 3. Pour chaque vue, appuyer sur « Voir tout » ; dump ; retour. 4. Session `S-Matrice` 4955 Xiconnu (équipe 3240), sans war sur la période choisie : « Moi », période sans participation ; dump.
- **Attendu** : après 1 : adversaires Talentless, Butiteam, Brigade Fantôme (wars 440, 439, 438) ; après 2 : uniquement des wars que Larii a jouées en entier (le dump ne contient pas une war dont il est absent) ; après 3 : liste « Moi » filtrée sur « Wars de Larii », liste « Équipe » complète ; après 4 : « Tu n'as participé à aucune war sur cette période. ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `S-Matrice`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.16 — Bannière « En direct » : reprise  📱 `#300`
- **Étapes** : 1. Session `C-Leader` Larii ; Debug › « Créer une war de test » (non terminée, 4 courses, 1 pénalité) ; Accueil. 2. Appuyer sur la bannière « En direct » ; dump → `suivi1` (score, courses, pénalités). 3. `adb shell input keyevent KEYCODE_BACK` ; attendre l'Accueil. 4. Appuyer sur la bannière ; dump → `suivi2`.
- **Attendu** : `suivi2` = `suivi1` (même score, même nombre de courses « Courses jouées · 4 », même pénalité) ; l'écran est « WAR EN COURS ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-6.17 — Accueil sans aucune war  📱🎯 `#300`
- **Étapes** : 1. Session `S-Matrice` 62790 iKamZ (équipe 3266) ; Accueil ; menu de saison › « Saison 1 » (aucune war). 2. Dump + capture en « Équipe » ; appuyer sur « Moi » ; dump + capture.
- **Attendu** : les deux dumps ne contiennent ni « NaN », ni « Infinity », ni « Série de » ; « Aucune war sur cette saison » est affiché (le message de bienvenue est réservé à une équipe sans aucune war) ; ni la carte Momentum ni les chiffres clés ne sont affichés. **Verdict humain sur capture** : états vides lisibles.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE` · **Raison** : lisibilité de l'état vide jugée sur capture ; absence de NaN assertable
- [ ] OK [ ] KO

### CT-6.18 — Menu de saison de l'Accueil  📱 `#300`
- **Étapes** : 1. Accueil, « Équipe » ; dump (saison 4). 2. Menu de saison › « Saison 1 » ; dump. 3. Menu de saison › « Tout l'historique » ; dump.
- **Attendu** : le winrate change à chaque étape : S4 **52,38 %** ; S1 **46 %** ; tout l'historique **49,32 %** (bilans 55-0-50, 46-1-53 et 217-2-221 à lire dans Stats) ; Momentum, série et 3 dernières wars sont mis à jour dans le même dump (3 dernières wars de S1 ≠ celles de S4).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.19 — Accueil : nul comme résultat  📱🎯 `#300`
- **Prérequis** : war nulle n° 55 (03/08/2025, Brigade Fantôme, 492 – 492, `NUL-A`) ; saison 1 de l'équipe 874.
- **Étapes** : 1. Session `C-Leader` Larii ; Accueil, « Équipe », menu de saison › « Saison 1 » ; dump + capture. 2. Wars › filtre « Nuls » : dump (vérifier la war n° 55).
- **Attendu** : l'Accueil affiche un winrate de 46 % ; le bilan S1 lu dans Stats contient 1 nul (**46-1-53**) ; la war n° 55 apparaît avec le score 492 – 492 et un écart 0 ; la série en cours de S1 est +1 (la dernière war de S1 est une victoire). **Verdict humain sur capture** : pastille du nul blanche dans Momentum.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : couleur blanche de la pastille jugée sur capture ; bilan et score assertables
- [ ] OK [ ] KO

### CT-6.20 — Accueil réactif à la fin d'une war locale  📱 `#300`
- **Étapes** : 1. Session `C-Leader` Larii ; Accueil, « Équipe », saison 4 ; dump → `avant`. 2. Debug › « Créer une war de test » (terminée, victoire, adversaire « Hades ») ; Accueil ; appuyer sur la bannière ; appuyer sur « Valider la war ». 3. Revenir à l'Accueil (barre de navigation) sans relancer l'app ; attendre 5 s ; dump → `apres`.
- **Attendu** : `apres` ne contient plus « En direct » ; la 1ʳᵉ des 3 dernières wars est « Hades » ; le winrate passe de 52,38 % à **52,83 %** (bilan 56-0-50 dans Stats) ; `apres` ≠ `avant`.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-6.21 — Série quand la dernière war est un nul  📱🎯
- **Étapes** : 1. Choisir une saison terminée par un nul après une série (S3 de l'équipe 874) ; Accueil « Équipe » ; dump.
- **Attendu** : le bandeau affiche la série précédant le nul.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.22 — Accueil le jour d'une nouvelle saison  📱🎯 `#443`
- **Étapes** : 1. Démarrer une nouvelle saison (équipe dédiée). 2. Accueil ; dump.
- **Attendu** : pas de message de bienvenue (l'équipe a un historique) : « Aucune war sur cette saison » à la place des derniers résultats.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `T-Dédiée`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : verdict en partie visuel ou dépendant d'une manipulation humaine
- [ ] OK [ ] KO

### CT-6.23 — « Voir tout » en vue Équipe avec « Officiels » seul  📱 `#447`
- **Étapes** : 1. Accueil « Équipe » ; décocher « Amicaux ». 2. « Voir tout » ; dump.
- **Attendu** : l'historique ouvert ne liste que les wars officielles, filtre conservé.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.24 — Chargement visible au changement de saison de l'Accueil  📱🎯 `#441`
- **Étapes** : 1. Accueil, « Équipe » ; démarrer un enregistrement d'écran. 2. Menu de saison › « Tout l'historique » ; arrêter l'enregistrement. 3. Menu de saison › « Tout l'historique » de nouveau ; attendre 5 s ; dump.
- **Attendu** : au 2, un chargement s'affiche sous l'en-tête puis les données de tout l'historique ; au 3, les données restent affichées, sans chargement qui persiste.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : chargement transitoire jugé sur l'enregistrement
- [ ] OK [ ] KO

### CT-6.25 — Score moyen sans war entière  📱🎯 `#443` `#492`
- **Prérequis** : joueur sans aucune war jouée en entier sur la saison choisie.
- **Étapes** : 1. Accueil, « Moi », saison choisie ; dump.
- **Attendu** : « Score moyen » affiche « - », jamais « 0 » ; la position moyenne reste renseignée si le joueur a couru au moins une course.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.26 — Dernier résultat juste après la validation d'une war  📱🎯  `#520`
- **Étapes** : 1. Valider une war. 2. Observer aussitôt la cellule du dernier résultat à l'Accueil.
- **Attendu** : elle porte le nom et le logo adverses.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-6.27 — Vue Moi : war jouée en partie  📱🎯
- **Étapes** : 1. Session d'un joueur dont une des dernières wars est partielle (remplacement) ; Accueil « Équipe » ; noter les 3 dernières. 2. « Moi » ; dump.
- **Attendu** : la war partielle n'est pas dans les 3 dernières de « Moi », alors que ses courses comptent dans la position moyenne.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE` · **Raison** : war partielle à repérer dans le jeu de données
- [ ] OK [ ] KO

### CT-6.28 — Médaillon de salutation sans photo  📱🎯

- **Étapes** : 1. Session `C-SansAvatar` Hope (16304) ; Accueil ; capture.
- **Attendu** : le fond du médaillon est à la couleur de l'équipe, initiales lisibles (KO attendu : fond transparent, la couleur MKCentral est un index de palette).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-SansAvatar` · **Grappe** : `G-LECTURE` · **Raison** : couleur jugée sur capture
- [ ] OK [ ] KO

### CT-6.29 — Momentum avec 2 à 4 wars  📱🎯

- **Étapes** : 1. Équipe 3266, session d'un de ses membres ; Accueil ; choisir « Saison 3 » (3 wars) ; dump.
- **Attendu** : sous la courbe, « évolution du score sur 3 wars » (KO attendu : la légende annonce 5 ou 10 wars).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

---

## 7. Wars : historique, détails, tournoi et période

> **Périmètre** : Liste des wars terminées, détails de war et de course, fiche tournoi, « Voir par période ». Sauf mention, session `C-Leader` Larii (18595, équipe 874, roster 3931), onglet Wars ; numéros de war (`n°`), dates et scores : `ATTENDUS.md` § Roster 3931. Filtres : « Tous » / « Victoires » / « Nuls » / « Défaites » ; « Amicaux » / « Officiels » ; période : bouton « Voir par période » (champs « Du » / « Au », bouton « Appliquer », onglets « Wars » / « Joueurs »). Chaque lecture = un `uiautomator dump`.

### CT-7.1 — Cellule de war à jour (liste Wars)  📱 `#201` `#301`
- **Prérequis** : A1 sur **Wars** ; accès REST à la base de test. Une war validée n'a pas d'édition dans l'app.
- **Étapes** : 1. A1 : session `C-Leader` Larii ; onglet Wars, saison 4 ; dump → `avant` (cellule de la war du 17/12/2026, Talentless, n° 440). 2. Depuis l'hôte, ajouter par REST une pénalité de 10 pts à l'adversaire dans le nœud de la war n° 440 (`PATCH wars/3931/<id>.json` avec `penalties`). 3. A1 : Profil › « Rafraîchir les données » ; attendre la fin ; revenir à l'écran de départ ; dump → `apres`.
- **Attendu** : la cellule n° 440 passe de l'écart **+180** à **+190** et le score net de l'adversaire de 402 à **392** ; les autres cellules sont identiques entre `avant` et `apres` ; la saison choisie est conservée.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `Console`, `D-Import`, `C-Leader` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-7.2 — Rendu inchangé des cellules  📱 `#201` `#301`
- **Étapes** : 1. Onglet Wars, « Tous », « Tout l'historique » ; dump + capture. 2. Faire défiler jusqu'aux wars n° 433 (officielle ATLAS_LEAGUE), 435 (amicale) et 431 (3 remplacements) ; pour chacune : dump + capture.
- **Attendu** : dans les dumps, chaque cellule contient la date, le nom de l'adversaire et le score (n° 433 : Dash Team, 538 – 446 ; n° 435 : Hades, 551 – 433 ; n° 431 : Les Singes en Balade, 549 – 435), ainsi que la pastille V/N/D, l'écart signé et « Courses gagnées : n/12 ». **Verdict humain sur capture** : badge tournoi seulement sur la war officielle, mise en page identique à la version précédente (pas de texte tronqué ni de chevauchement). Les wars 24p sont hors périmètre v1.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : mise en page et badge jugés sur capture ; textes assertables
- [ ] OK [ ] KO

### CT-7.3 — Pôle Wars : dernière war visible  📱 `#161` `#301`
- **Étapes** : 1. Onglet Wars, « Tous », « Tout l'historique ». 2. `adb shell input swipe 540 1800 540 300 100` répété jusqu'à ce que deux dumps successifs soient identiques (fin de liste) ; dump + capture.
- **Attendu** : le dump final contient la war la plus ancienne (n° 1, 1ʳᵉ war de la saison 1) et les `bounds` de sa cellule ont un bord bas **au-dessus** du bord haut de la barre de navigation (nœud « Accueil »/« Wars »…). **Verdict humain sur capture** : cellule entièrement visible, même rendu que dans les autres pôles.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : « même rendu » jugé sur capture ; position (`bounds`) assertable
- [ ] OK [ ] KO

### CT-7.4 — Titre et compteur  📱 `#301` `#347`
- **Étapes** : 1. Wars, saison 4 ; dump. 2. Menu de saison › « Tout l'historique » ; dump. 3. Appuyer sur « Victoires » ; dump. 4. Appuyer sur « Défaites » ; dump.
- **Attendu** : le compteur vaut **105** (après 1), **440** (après 2), **217** (après 3), **221** (après 4) (`ATTENDUS.md` § Équipe par saison) : le compteur suit le filtre de résultat (« Victoires », « Défaites ») ; avec « Nuls », il vaut **2** en « Tout l'historique ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.5 — Filtres de résultat  📱 `#301`
- **Étapes** : 1. Wars, saison 4 ; appuyer sur « Victoires » ; dump. 2. « Nuls » ; dump. 3. « Défaites » ; dump. 4. « Tous » ; dump. 5. Menu de saison › « Tout l'historique » ; « Nuls » ; dump.
- **Attendu** : saison 4 : 55 victoires, **aucun** nul (état vide « Aucun résultat », sans crash), 50 défaites, 105 au total ; tout l'historique, « Nuls » : **2** wars (n° 55 contre Brigade Fantôme, n° 335 contre Dry Shell).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.6 — Regroupement par mois et tri  📱🎯 `#301`
- **Étapes** : 1. Wars, saison 2, « Tous » ; dump. 2. Faire défiler (`input swipe`) jusqu'à la war n° 167 (04/01/2026, altomare) ; dump. 3. Poursuivre jusqu'à la war n° 158 (22/12/2025, Butiteam) ; dump.
- **Attendu** : les en-têtes de mois se succèdent du plus récent au plus ancien ; l'en-tête « janvier 2026 » (contenant la n° 167) précède « décembre 2025 » (contenant la n° 158) dans l'ordre du dump ; dans un mois, les dates sont décroissantes ; chaque war n'apparaît que sous un seul en-tête.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.7 — Bouton « + » masqué en cours de war  📱 `#301`
- **Étapes** : 1. Session `C-Leader` Larii, sans war en cours ; onglet Wars ; dump → `sans`. 2. Debug › « Créer une war de test » (non terminée) ; onglet Wars ; dump → `avec`. 3. Accueil › bannière « En direct » › actions › annuler la war (cf. CT-9.x), ou valider ; onglet Wars ; dump → `apres`.
- **Attendu** : `sans` contient le bouton « + » ; `avec` ne le contient pas **et** ne contient pas l'adversaire de la war de test dans l'historique ; `apres` contient de nouveau « + ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-7.8 — Logo de tournoi dans la liste  📱 `#301`
- **Étapes** : 1. Wars, saison 4, « Tous » ; dump + capture. 2. Repérer la war n° 433 (officielle ATLAS_LEAGUE) et la n° 434 (amicale).
- **Attendu** : dump : les deux cellules sont présentes ; la cellule n° 433 contient un nœud d'image de plus que la n° 434. **Verdict humain sur capture** : logo du tournoi à côté de la date pour la n° 433 seulement.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : présence d'un logo jugée sur capture
- [ ] OK [ ] KO

### CT-7.9 — Filtre Officiels / Amicaux  📱 `#301`
- **Étapes** : 1. Wars, « Tout l'historique » ; appuyer sur « Amicaux » ; dump. 2. Appuyer sur « Officiels » ; dump. 3. Réactiver les deux ; dump.
- **Attendu** : après 1 : **360** wars ; après 2 : **80** wars ; après 3 : **440** wars (`ATTENDUS.md` § Amicales / officielles) ; la liste « Officiels » ne contient pas la war n° 434 (amicale) mais contient la n° 433.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.10 — Détail de war : carte de score  📱 `#294` `#301`
- **Étapes** : 1. Session `C-Leader` Larii. 2. Wars › war du 14/11/2025 contre Hades (S2, n° 129 d'ATTENDUS.md) ; dump + capture. 3. Retour ; ouvrir la war du 26/10/2025 contre Black Soldiers (S2, n° 121) ; dump + capture.
- **Attendu** : war 14/11/2025 : brut 560 – 424, pénalités 10 (nous) / 15 (eux), scores nets **550 – 409**, écart **+141** affiché en vert (capture), 3 éclairs ; war 26/10/2025 : brut 500 – 484, pénalités 30 / 0, nets **470 – 484**, écart **-14** en rouge (capture), 0 éclair.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : couleur de l'écart (vert / rouge) jugée sur capture ; textes et valeurs assertés dans le dump
- [ ] OK [ ] KO

### CT-7.11 — Détail de war : classement des joueurs  📱 `#301`
- **Étapes** : 1. Wars › war n° 129 (14/11/2025, Hades) ; dump. 2. Faire défiler jusqu'à « Classement joueurs » ; dump. 3. Relever les 6 points individuels.
- **Attendu** : 6 lignes de joueurs, points **décroissants** de haut en bas (égalités acceptées sans ordre imposé) ; la somme des 6 valeurs « pts » = **560** (score brut de la carte de score, `ATTENDUS.md`) ; la valeur d'éclairs d'un joueur n'est affichée que si > 0 (icône seule à 1 éclair, « ×n » à partir de 2).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.12 — Détail de war : joueur remplacé  📱🎯 `#268` `#301`
- **Prérequis** : jeu importé conforme à `test-data/ATTENDUS.md` (réimport `IMPORT.md` si besoin) ; contrôler d'abord que la war n° 89 est celle du 04/09/2025 contre Butiteam, 551 – 433 (si elle est contre Hades, 541 – 443, sans « (n) » : jeu divergent, réimporter).
- **Étapes** : 1. Wars › war n° 89 (04/09/2025, Butiteam, `REMPL-LARII-SORT`) ; dump. 2. Faire défiler jusqu'à « Classement joueurs » ; dump.
- **Attendu** : le dump contient « LARII (4) » et « SYMEN (8) » (noms en majuscules) (nombre de courses entre parenthèses), les autres joueurs sans parenthèses ; la somme des points des lignes = **551** (brut équipe).
- **Note #268** : « (n) » affiché pour tout joueur ayant couru moins de courses que la war (`WarPlayerRankingCard`).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.13 — Détail de war 12p : boutons  📱 `#301`
- **Étapes** : 1. Wars › war n° 129 ; dump. 2. Défiler jusqu'en bas ; dump.
- **Attendu** : le dump contient « Générer le Tab (PDF) » et « Voir l'adversaire » (les deux boutons).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.14 — Détail de war : liste des courses  📱 `#301`
- **Étapes** : 1. Wars › war n° 129 ; défiler jusqu'à « Courses jouées · 12 » ; dump. 2. Compter les tuiles. 3. Appuyer sur la 1ʳᵉ tuile ; dump ; retour. 4. Appuyer sur la 12ᵉ tuile ; dump ; retour.
- **Attendu** : **12** tuiles dans l'ordre des courses, chacune avec circuit, tag, score et écart (pas de libellé « Course n ») ; chaque appui ouvre l'écran « COURSE » avec le bon numéro (« Course 1 », « Course 12 »).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.15 — Détail de course : contenu  📱 `#301` `#521`
- **Étapes** : 1. Wars › war n° 129 › « Course 1 » ; dump. 2. Avec la taille de police système au maximum, rouvrir une course d'une war en cours (bouton « Éditer » présent) ; faire défiler jusqu'en bas ; dump.
- **Attendu** : le dump contient « COURSE », « Course 1 », un nom de circuit non vide, le libellé « Positions & shocks », **6** lignes de joueurs avec une position (1 à 12) chacune, et un score de course avec écart signé ; la somme des éclairs des 6 lignes est ≤ 1 par course (règle : un éclair maximum par course, `ATTENDUS.md`) ; après 2 : le contenu défile et « Éditer » reste atteignable.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-7.16 — Détail de course : « Éditer » selon l'état  📱🎯 `#301`
- **Étapes** : 1. Session `C-Leader` Larii ; Debug › « Créer une war de test » (non terminée, 2 courses) ; Accueil › bannière › « Course 1 » ; dump → `encours`. 2. Retour ; annuler la war de test (« Annuler la war » › « Supprimer la war »). 3. Wars › war n° 129 › « Course 1 » ; dump → `validee`.
- **Attendu** : `encours` contient « Éditer la course » ; `validee` ne le contient pas.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-7.17 — Fiche tournoi : contenu  📱 `#301`
- **Étapes** : 1. Wars › war n° 433 (13/12/2026, Dash Team, ATLAS_LEAGUE) ; appuyer sur le logo du tournoi dans la carte de score ; attendre 3 s ; dump + capture. 2. Faire défiler ; dump. 3. Appuyer sur « Voir sur MKCentral » ; attendre 3 s ; dump ; `adb shell input keyevent KEYCODE_BACK`.
- **Attendu** : après 1 : le dump contient « Atlas League » (nom de saison), une plage « Du … au … », « Voir sur MKCentral », « Description » ; après 2 : « Règlement » (si distinct de la description, cf. CT-7.19) ; après 3 : le premier plan est un navigateur (`mCurrentFocus` ≠ `fr.harmoniamk.statsmkworld`) ; retour dans l'app. **Verdict humain sur capture** : logo, titres, listes et liens (cliquables, mis en forme) lisibles.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : mise en forme du texte riche (titres, listes, liens) jugée sur capture ; présence des blocs assertable
- [ ] OK [ ] KO

### CT-7.18 — Fiche tournoi : traduction automatique  📱🎯 `#301`
- **Prérequis** : téléphone en FR, Wi-Fi ; module de langue ML Kit non téléchargé (`pm clear` préalable).
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld` ; session `C-Leader` Larii ; Wars › war n° 433 › logo du tournoi ; dump → `d1` (immédiat). 2. Attendre 15 s ; dump → `d2`. 3. Appuyer sur « Voir l'original » ; dump → `d3`. 4. Appuyer sur « Voir la traduction » ; dump → `d4`. 5. Quitter l'app (`force-stop`), mode avion on, relancer, rouvrir la fiche ; dump → `d5` ; mode avion off.
- **Attendu** : `d1` : texte anglais, sans « Traduit automatiquement » ; `d2` : « Traduit automatiquement » et la description en français ; `d3` : « Voir la traduction » (bouton) et texte anglais ; `d4` : « Voir l'original » et texte français ; `d5` : fiche affichée (texte anglais conservé), aucun crash (`pidof` non vide) ni message d'erreur.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-7.19 — Fiche tournoi : règlement identique à la description  📱🎯 `#301`
- **Étapes** : 1. Wars › « Officiels » › ouvrir la fiche des 4 tournois, une par une (wars n° 433 Atlas League ; une war EuroLeague, une Low-Div Cup, une MKCentral Frontier) ; pour chacune : dump complet (avec défilement). 2. Comparer le texte du bloc « Description » à celui du bloc « Règlement ».
- **Attendu** : sur chaque fiche, **soit** « Règlement » est absent, **soit** son texte diffère de la description ; aucune fiche ne contient deux blocs au texte identique. Si aucun des 4 tournois n'a règlement = description, le cas est `na` (la source MKCentral décide).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.20 — Fiche tournoi : infos jamais récupérées  📱🎯 `#301`
- **Prérequis** : installation neuve ; aucune fiche tournoi encore synchronisée ; MKCentral injoignable (ou réseau coupé après l'import des wars).
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld` ; session `C-Leader` Larii. 2. Bloquer seulement `mkcentral.com` avant la 1ʳᵉ synchro des tournois (proxy hôte `P-Proxy`, la RTDB répond toujours). 3. Wars › war n° 433 › logo du tournoi ; dump + capture.
- **Attendu** : le dump contient « Informations officielles indisponibles pour l'instant » ; l'app reste au premier plan (`pidof` non vide).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `I-Neuf`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : P-Proxy (proxy hôte, hors scripts du dépôt) bloquant seulement `mkcentral.com`
- [ ] OK [ ] KO

### CT-7.21 — Voir par période : onglets Wars et Joueurs  📱 `#301`
- **Étapes** : 1. Wars › « Voir par période » ; dump (saison en cours par défaut). 2. Appuyer sur « Joueurs » ; dump. 3. Appuyer sur « Wars » ; dump.
- **Attendu** : après 1 : onglet « Wars » actif, « 105 wars sur la période » (saison 4) ; après 2 : une tuile par joueur ayant au moins une war jouée en entier, 3 par ligne, avec « Wars », « Score moyen », « Shocks » et un taux de participation ; la tuile « Larii » est présente ; après 3 : retour à la liste des 105 wars.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.22 — Période : plage d'un seul jour et minuit  📱🎯 `#301`
- **Étapes** : 1. `adb root` ; `adb shell settings put global auto_time 0` ; `adb shell settings put global auto_time_zone 0` ; fuseau Europe/Paris ; régler l'heure à J 23:50 (`adb shell date <MMDDhhmmYYYY.ss>`). 2. Session `C-Leader` Larii ; Debug › « Créer une war de test » (non terminée). 3. Régler l'heure à J+1 00:10 ; relancer l'app. 4. Valider la war de test. 5. Wars › « Voir par période » › « Du » = J, « Au » = J › « Appliquer » ; dump → `j`. 6. « Du » = J+1, « Au » = J+1 ; dump → `j1`. 7. Remettre `auto_time` / `auto_time_zone` à 1.
- **Attendu** : `j` contient la war de test **une seule fois** (date de création J, 23:50) ; `j1` ne la contient pas ; aucun décalage d'un jour lié au fuseau (cf. CT-7.25, CT-7.26).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Horloge` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-7.23 — Période sans war  📱🎯 `#301`
- **Étapes** : 1. Wars › « Voir par période » › « Du » = 01/01/2020, « Au » = 07/01/2020 › « Appliquer » ; dump (onglet « Wars »). 2. Appuyer sur « Joueurs » ; dump.
- **Attendu** : après 1 : le dump contient « Aucune war sur cette période » ; après 2 : « Aucune war sur cette période », **aucun** « NaN », « Infinity » ni taux de participation affiché pour un joueur ; `pidof` non vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.24 — Période : taux de participation  📱 `#301` `#350` `#443` `#453`
- **Étapes** : 1. Wars › « Voir par période » ; « Du » = 11/05/2026, « Au » = 18/10/2026 (saison 3 entière, bornes de `seasons.json` : 11/05 → 18/10/2026) › « Appliquer » ; dump onglet « Wars » → `N`. 2. Onglet « Joueurs » ; dump. 3. Pour 3 joueurs (Larii, Avend, Symen), relever k (colonne « Wars ») et le taux.
- **Attendu** : `N` = **115** (saison 3, `ATTENDUS.md`) ; pour chaque joueur, taux = j / 115 arrondi, où j (wars avec au moins une course courue) est un entier tel que k ≤ j ≤ 115 ; la liste est triée par wars jouées en entier décroissantes (pas de choix de colonne). k ne compte que les wars jouées en entier, le taux compte aussi les wars jouées en partie ; l'exactitude fine est vérifiée au pôle 25.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.25 — Période : même jour « Du » = « Au »  📱 `#199` `#301`
- **Prérequis** : fuseau Europe/Paris ; wars du 10/05/2026 (n° 220, 23:58) et du 11/05/2026 (n° 221, 00:03) du jeu de test.
- **Étapes** : 1. `X-Locale` : fuseau Europe/Paris (`adb shell service call alarm 3 s16 Europe/Paris`). 2. Wars › « Voir par période » › « Du » = 11/05/2026, « Au » = 11/05/2026 › « Appliquer » ; dump → `d11`. 3. « Du » = 10/05/2026, « Au » = 10/05/2026 › « Appliquer » ; dump → `d10`.
- **Attendu** : `d11` contient la war n° 221 (Hades, 444 – 540, 00:03) ; `d10` contient la war n° 220 (Les Singes en Balade, 497 – 487, 23:58) et **ne contient pas** la n° 221 ; les deux journées incluent bien les heures extrêmes (0 h–2 h et 22 h–minuit).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale`, `X-Horloge` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-7.26 — Période : war du lendemain exclue  📱 `#199` `#301`
- **Étapes** : 1. Wars › « Voir par période » › « Du » = 05/05/2026, « Au » = 10/05/2026 › « Appliquer » ; dump.
- **Attendu** : la war n° 221 (11/05/2026 00:03, Hades) **n'apparaît pas** ; la n° 220 (10/05/2026 23:58) apparaît.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.27 — Période : dates affichées cohérentes (avec et sans saison)  📱 `#199` `#270` `#301`
- **Étapes** : 1. Session `C-Leader` Larii ; Wars › « Voir par période » ; dump → `d1` (champs « Du » / « Au »). 2. Appuyer sur « Du » ; dump (date présélectionnée) ; fermer. 3. Choisir 15/03 de l'année en cours dans « Du » ; dump ; rouvrir « Du » ; dump. 4. Équipe sans saison (`T-Dédiée` 3240 : supprimer `/seasons/3240` par REST) : session `C-Leader` Hope (16304) ; Wars › « Voir par période » ; dump → `d4`. 5. Réimporter `/seasons/3240`.
- **Attendu** : `d1` : « Du » = début de la saison 4 (19/10/2026) ; la date présélectionnée du picker (2) = celle du champ ; après 3 : champ = 15/03 et picker rouvert présélectionne 15/03 (jamais de décalage d'un jour) ; `d4` : « Du » = date de la 1ʳᵉ war de l'équipe, « Au » = jour courant, donc **différents** (pas « aujourd'hui → aujourd'hui »).
- **Note #270** : sans saison, début = jour de la 1ʳᵉ war, fin = aujourd'hui.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-7.28 — Période : bornes inversées  📱 `#199` `#301`
- **Étapes** : 1. Wars › « Voir par période » › « Du » = 10/05/2026, « Au » = 05/05/2026 › « Appliquer » ; dump. 2. Inverser : « Du » = 05/05/2026, « Au » = 10/05/2026 › « Appliquer » ; dump.
- **Attendu** : les deux dumps contiennent la **même** liste de wars (bornes permutées) ; aucun crash (`pidof` non vide), aucun message d'erreur.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.29 — Liste des wars après changement d'équipe et synchro interrompue  📱🎯 `#434`
- **Étapes** : 1. Changer de session vers une autre équipe en coupant le réseau avant la lecture des wars. 2. Ouvrir « Wars » ; `pidof` ; logcat.
- **Attendu** : aucun crash ; les wars restées en local dont le roster hôte n'est pas de la nouvelle équipe affichent l'hôte en « Équipe inconnue » (tag « ??? », sans logo), leur détail s'ouvre.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `S-Matrice`, `N-Avion` · **Grappe** : `G-RESEAU` · **Raison** : coupure à chronométrer
- [ ] OK [ ] KO

### CT-7.30 — Pôle Wars après un démarrage à froid hors ligne  📱🎯 `#437`
- **Étapes** : 1. Mode avion ; `am force-stop` ; relancer. 2. Onglet « Wars » ; attendre 15 s ; dump.
- **Attendu** : l'historique s'affiche depuis les données locales, sans bouton « + ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-7.31 — « Voir par période » le jour d'une nouvelle saison  📱🎯 `#443`
- **Étapes** : 1. Démarrer une nouvelle saison. 2. Wars › « Voir par période » ; dump.
- **Attendu** : « Du » = début de la saison précédente (celle qui vient d'être close), « Au » = jour courant ; les wars de cette période sont listées.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `T-Dédiée`, `C-Leader` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-7.32 — Période : joueur remplacé  📱🎯 `#443`
- **Étapes** : 1. « Voir par période » sur le seul jour de la war n° 89 ; onglet « Joueurs ». 2. Sur une saison entière, relever le score moyen de Larii et le comparer à ses « Points / war » dans Stats (même saison).
- **Attendu** : 1 : Larii (sortant, 4 courses) et Symen (entrant, 8 courses) ne sont pas listés s'ils n'ont pas d'autre war entière ce jour-là ; les autres joueurs ont leurs seules wars entières comptées. 2 : les deux valeurs sont identiques, à une décimale au plus.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.33 — Écusson de la carte de score sans logo ou hors ligne  📱🎯 `#449`
- **Étapes** : 1. Ouvrir le détail d'une war contre une équipe sans logo ; capture. 2. Mode avion ; `pm` cache image vidé ; rouvrir ; capture.
- **Attendu** : l'écusson a un fond coloré portant le tag (jamais transparent).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `N-Avion` · **Grappe** : `G-RESEAU` · **Raison** : couleur jugée sur capture
- [ ] OK [ ] KO

### CT-7.34 — Bouton « + » au retour du réseau  📱🎯 `#437`
- **Étapes** : 1. Mode avion ; `am force-stop` ; relancer ; onglet « Wars » ; dump. 2. Désactiver le mode avion, sans quitter l'écran ; attendre 30 s ; dump.
- **Attendu** : après 1 : historique affiché, pas de « + » ; après 2 : le « + » apparaît (Leader, aucune war en cours).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-7.35 — Détail de course : joueur absent de la base locale  📱🔥🎯 `#448`
- **Étapes** : 1. Sur la base de test, dans une war validée, remplacer le `playerId` d'une position de la course 1 par `999999999` ; « Rafraîchir les données ». 2. Ouvrir le détail de la war, puis la course 1 ; dump. 3. Restaurer la valeur.
- **Attendu** : 6 tuiles ; la position modifiée est affichée sous « Joueur inconnu » avec ses éclairs éventuels ; score de la course inchangé.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.36 — Fiche tournoi : « Voir sur MKCentral » sans navigateur  📱🎯  `#520`
- **Étapes** : 1. Désactiver tout navigateur. 2. Fiche tournoi › « Voir sur MKCentral ».
- **Attendu** : aucun crash.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-SYSTEME` · **Raison** : navigateur à désactiver
- [ ] OK [ ] KO

### CT-7.37 — Sous-titre « Wars de … » avec un pseudo concaténé  📱🎯  `#520`
- **Étapes** : 1. Ouvrir les résultats d'un joueur au pseudo « A / B ».
- **Attendu** : le sous-titre n'affiche que le premier pseudo.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : joueur au pseudo concaténé requis
- [ ] OK [ ] KO

### CT-7.38 — Wars et Période : pas d'état vide pendant le chargement  📱🎯  `#520`
- **Étapes** : 1. Ouvrir Wars puis « Voir par période » en filmant l'écran.
- **Attendu** : aucun message d'état vide avant l'affichage des wars.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-7.39 — Fiche tournoi depuis la war en cours  📱
- **Étapes** : 1. War en cours officielle : appuyer sur le badge du tournoi.
- **Attendu** : la fiche tournoi s'ouvre ; retour vers la war en cours.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-7.40 — Période : filtre Officiels hérité du pôle Wars  📱
- **Étapes** : 1. Wars : filtre « Officiels » seul. 2. « Voir par période ».
- **Attendu** : la Période s'ouvre avec le filtre Officiels.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-7.41 — Période › Joueurs : joueur absent de la base locale  📱🎯  `#520`
- **Étapes** : 1. Supprimer de Room un joueur ayant couru. 2. « Voir par période » › « Joueurs ».
- **Attendu** : le joueur est listé en « Joueur inconnu ».
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-7.42 — Fiche tournoi : mise en forme du texte  📱  `#520`
- **Étapes** : 1. Ouvrir une fiche tournoi avec gras, italique, listes et liens ; capture.
- **Attendu** : gras, italique, listes et liens sont visibles.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-7.43 — Fiche tournoi sans date de fin  📱🎯 `#520`
- **Étapes** : 1. Ouvrir la fiche d'un tournoi dont la date de fin est absente.
- **Attendu** : la période s'affiche « À partir du <date de début> ».
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : aucun jeu de données ne garantit un tournoi sans date de fin
- [ ] OK [ ] KO

### CT-7.44 — Bouton « + » au retour sur Wars  📱 `#520`
- **Étapes** : 1. Wars (Leader, aucune war en cours). 2. Changer de pôle plus de 5 s, revenir.
- **Attendu** : le « + » est affiché d'emblée, sans disparaître.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : observation à juger par un humain
- [ ] OK [ ] KO

### CT-7.45 — Détail et période sans joueurs en base, hors ligne  📱🎯 `#520`
- **Étapes** : 1. Base locale sans les joueurs des wars (synchro interrompue). 2. Mode avion. 3. Ouvrir un détail de war, puis « Voir par période ».
- **Attendu** : affichage sans attente de plusieurs secondes, lignes des joueurs tirées des positions.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-RESEAU` · **Raison** : état partiel à provoquer
- [ ] OK [ ] KO

### CT-7.46 — Historique filtré sur un joueur ouvert par « Résultats → »  📱
- **Étapes** : 1. Session `C-Leader` (ou `C-Admin`), aucune war en cours ; Stats › « Résultats → » ; dump.
- **Attendu** : le bouton « + » (Créer une war) est affiché ; « Voir par période » est absent.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.47 — « Tout l'historique » et « Officiels » seul sans war officielle  📱🎯  `#534`
- **Étapes** : 1. Session d'une équipe sans war officielle (à vérifier dans le jeu, sinon `non-execute`) ; « Tout l'historique » ; décocher « Amicaux ». 2. Dump de Wars puis de l'Accueil.
- **Attendu** : Wars et Accueil affichent « Aucune war sur cette période », sans parler de saison.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : équipe à repérer dans le jeu de données
- [ ] OK [ ] KO

### CT-7.48 — Période : filtre modifié dans l'écran, filtre du pôle inchangé  📱
- **Étapes** : 1. Wars, les deux cases cochées › « Voir par période ». 2. Décocher « Amicaux » ; retour ; dump.
- **Attendu** : sur Wars, les deux cases sont toujours cochées.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.49 — Période : « Annuler » dans le sélecteur de date  📱
- **Étapes** : 1. Wars › « Voir par période » ; relever la plage. 2. Appuyer sur « Du », choisir un autre jour puis « Annuler » ; dump.
- **Attendu** : plage et nombre de wars inchangés.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.50 — Cellule de war mise à jour quand la table des équipes change  📱🎯
- **Étapes** : 1. Wars ouvert, une war contre un adversaire affiché « Équipe inconnue » ou à renommer. 2. Faire changer la table des équipes (synchro apportant le nom ou le logo) ; revenir sur la liste.
- **Attendu** : la cellule affiche le nouveau nom ou logo sans redémarrage.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `P-Proxy` · **Grappe** : `G-LECTURE` · **Raison** : changement d'équipe à fabriquer
- [ ] OK [ ] KO

### CT-7.51 — Détail de war : pseudo long avec éclairs  📱🎯

- **Étapes** : 1. War contenant un joueur au pseudo d'au moins 25 caractères avec au moins 2 éclairs ; écran de 360 dp ; ouvrir le détail ; capture.
- **Attendu** : le pseudo est tronqué, l'icône d'éclair et le compteur restent visibles.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : pseudo long à fabriquer
- [ ] OK [ ] KO

### CT-7.52 — Détail de course : un éclair puis plusieurs  📱🎯

- **Étapes** : 1. Ouvrir une course où un joueur a 1 éclair ; capture. 2. Ouvrir (ou éditer) une course où un joueur en a 2 ou 3 ; capture.
- **Attendu** : après 1 : icône seule (KO attendu : « ×1 » affiché) ; après 2 : icône et « ×2 » ou « ×3 ».
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-WAR` · **Raison** : icône jugée sur capture
- [ ] OK [ ] KO

### CT-7.53 — Période : plage conservée au retour  📱

- **Étapes** : 1. Wars › « Voir par période » ; choisir « Du » et « Au » ; dump. 2. Ouvrir une war de la liste ; retour ; dump.
- **Attendu** : « Du » et « Au » sont identiques avant et après.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

---

## 8. Création d'une war

> **Périmètre** : Assistant en trois étapes (adversaire, joueurs, récapitulatif), droits, tournoi et garde-fous. Sauf mention, session `C-Leader` Larii (18595, équipe 874, roster 3931) ; accès : onglet Wars › « + » ; étapes « 1 · Adversaire », « 2 · Joueurs », « 3 · Récap » ; boutons « Précédent » et « Démarrer la war » ; recherche : champ « Rechercher une équipe / un tag ». Lecture RTDB par REST : `GET <URL RTDB du projet stats-mkworld-debug>/currentWars/3931.json`. Chaque lecture = un `uiautomator dump`.

### CT-8.1 — Rosters résolus sans réseau  📱 `#186` `#302`
- **Prérequis** : annuaire des équipes déjà synchronisé.
- **Étapes** : 1. Session `C-Leader` Larii ; attendre « Momentum » (synchro faite). 2. `adb shell cmd connectivity airplane-mode enable` ; attendre 3 s. 3. Wars › « + » ; taper « Dash » ; appuyer sur « Dash Team » ; dump. 4. `adb shell cmd connectivity airplane-mode disable`.
- **Attendu** : après 3 : le dump contient le nom « Dash Team » et soit l'étape « 2 · Joueurs » (équipe mono-roster), soit le titre « Choisir le roster » avec au moins un roster ; aucun message d'erreur (« Erreur réseau, réessaie » absent).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-8.2 — Démarrer une war hors-ligne  📱🔥 `#186` `#253` `#259` `#302` `#436`
- **Étapes** : 1. Session `C-Leader` Larii ; Wars › « + » ; choisir « Dash Team » puis 6 joueurs jusqu'au récap (« 3 · Récap »). 2. Mode avion on. 3. Appuyer sur « Démarrer la war » ; attendre 12 s ; dump + capture → `off`. 4. `GET currentWars/3931.json`. 5. Mode avion off ; attendre 5 s. 6. Appuyer **deux fois** sur « Démarrer la war » à moins de 200 ms (`adb shell "input tap X Y & input tap X Y"`) ; attendre « WAR EN COURS » ; `GET currentWars/3931.json`.
- **Attendu** : après 3 : le dump est toujours le récap (« Démarrer la war » présent), pas « WAR EN COURS » ; après 4 : la réponse est `null` (aucune war partielle) ; **verdict humain sur la capture** : toast « Impossible de démarrer la war : vérifie ta connexion et réessaie » vu dans les ~12 s ; après 6 : une seule war dans `currentWars/3931` et un seul écran « WAR EN COURS ».
- **Constat recette 20/12** : KO. Hors-ligne, il ne se passe rien. Avec réseau, des clics successifs sur Démarrer provoquent des comportements étranges. Suggestion : bloquer le bouton le temps de la requête.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : toast éphémère absent du dump UI : à juger sur capture ; absence de war et unicité assertables
- [ ] OK [ ] KO

### CT-8.3 — Démarrer sans équipe en base  📱🔧 `#186` `#302` `#338` `#361` `#436`
- **Prérequis** : équipe absente du DataStore (état après échec de synchro / données vidées en Debug).
- **Étapes** : 1. Session `C-Leader` Larii ; Profil › Debug › « Vider l'équipe au prochain démarrage de war » (§ 0.6). 2. Wars › « + » ; choisir « Dash Team » puis 6 joueurs jusqu'au récap. 3. Appuyer sur « Démarrer la war » ; dump + capture ; `GET currentWars/3931.json`.
- **Attendu** : le dump reste au récap ou revient à l'Accueil sans « WAR EN COURS » ; `GET` renvoie `null` ; `pidof` non vide (pas de crash). **Verdict humain sur capture** : toast « Impossible de démarrer la war : équipe introuvable ».
- **Outil requis** : Debug › **Vider l'équipe au prochain démarrage de war** (cf. § 0.6).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-WAR` · **Raison** : toast éphémère absent du dump ; l'outil Debug « Vider l'équipe au prochain démarrage de war » est disponible (#361)
- [ ] OK [ ] KO

### CT-8.4 — Étape Joueurs rafraîchie  📱 `#186` `#302` `#436`
- **Prérequis** : `currentWars/4217.json` = `null` ; Aqua (36237, équipe 2601, roster 4642) avec `currentWar` vide.
- **Étapes** : 1. Session `E-Multi` 28695 Sheidow (roster 4642) ; Wars › « + » › « Dash Team » ; rester à l'étape « 2 · Joueurs » ; dump → `avant` (état de la ligne « Aqua »). 2. Par REST : `PUT <RTDB>/currentWars/4217.json` avec `{"id":436804,"teamHost":"4217","teamOpponent":["3931"]}`, puis `PATCH <RTDB>/users/2601/36237.json` avec `{"currentWar":"436804"}` (Aqua engagé dans une war en cours d'un autre roster). 3. Provoquer une synchro (l'app n'écoute pas `users/` : un `PATCH` seul ne change rien), par le worker de synchro, sans quitter l'assistant ; attendre 15 s ; dump → `apres`. 4. Quitter l'assistant et le rouvrir (sans synchro) jusqu'à « 2 · Joueurs » ; dump + capture → `rouvert`. 5. Sans quitter l'assistant : `DELETE <RTDB>/currentWars/4217.json` (le `currentWar` d'Aqua reste rempli) ; attendre 5 s ; dump → `libere`. 6. Remettre : `PATCH <RTDB>/users/2601/36237.json` avec `{"currentWar":""}`.
- **Attendu** : `avant` : Aqua sélectionnable ; `apres` et `rouvert` : Aqua **visible, grisé et non cliquable**, et le dump `apres` contient toujours « 2 · Joueurs » (l'étape précédente n'a pas été rouverte) ; `libere` : Aqua de nouveau sélectionnable.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `E-Multi`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-8.5 — Parcours nominal  📱 `#186` `#270` `#294` `#302`
- **Étapes** : 1. A1 et A2 (même équipe 874) sur l'Accueil, sans war. 2. Sur A1 (Larii 18595) : Wars › « + ». 3. Taper « Dash » dans la recherche d'adversaire, choisir « Dash Team ». 4. Choisir 6 joueurs (passage automatique entre les étapes, pas de bouton « Suivant »). 5. Récapitulatif : dump ; appuyer sur « Démarrer ». 6. Capture à ~200 ms intervalles pendant la transition (loader). 7. Attendre l'écran « War en cours » sur A1. 8. Dump UI de A2 (≤ 10 s).
- **Attendu** : après 5 : le récapitulatif liste « Dash Team » et les 6 joueurs ; pendant 6 : un loader remplace le contenu de l'assistant et **aucune capture ne montre l'étape 1** (jugé sur captures) ; après 7 : l'écran « War en cours » est affiché ; après 8 : la bannière « En direct » de la war est présente sur A2 ; RTDB `currentWars` contient la war.
- **Constat recette 20/12** : OK mais léger glitch à la transition vers la war en cours : l'écran précédent revient à l'étape 1 avant de disparaître.
- **Note #270** : pendant la création, le contenu de l'assistant est remplacé par un loader (plus de retour visuel à l'étape 1).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : 2ᵉ appareil requis (`A2`) : non automatisé
- [ ] OK [ ] KO

### CT-8.6 — Barre d'étapes  📱 `#302`
- **Étapes** : 1. Wars › « + » ; dump. 2. Choisir « Dash Team » (puis un roster si demandé) ; dump. 3. Choisir 6 joueurs ; dump.
- **Attendu** : les trois dumps contiennent « 1 · Adversaire », « 2 · Joueurs » et « 3 · Récap » ; l'étape courante est celle dont le nœud porte `selected=true` (ou le style actif) : 1 après le dump 1, 2 après le dump 2, 3 après le dump 3.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.7 — Recherche d'adversaire : nom, tag, roster  📱 `#302` `#344` `#346` `#448`
- **Étapes** : 1. Wars › « + » ; taper « dash » dans le champ de recherche ; dump → `d1`. 2. Effacer ; taper « DASH TEAM » ; dump → `d2`. 3. Effacer ; taper le tag de l'équipe (visible dans la ligne « Dash Team » du dump `d1`) ; dump → `d3`. 4. Effacer ; taper « Fantôme » puis « fantome » ; dumps → `d4a`, `d4b`. 5. Effacer ; taper « zzzzqx » ; dump → `d5`.
- **Attendu** : `d1`, `d2`, `d3` contiennent « Dash Team » ; `d4a` et `d4b` contiennent « Brigade Fantôme » (insensible à la casse et aux accents) ; `d5` contient « Aucun résultat » (message d'état vide) et aucune ligne d'équipe ; la liste initiale (champ vide) n'affiche pas ce message.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.8 — Adversaire multi-roster : sélecteur  📱 `#270` `#302` `#344` `#436`
- **Étapes** : 1. Session `C-Leader` Larii (équipe 874) ; Wars › « + » ; taper le nom d'une équipe à plusieurs rosters mkworld (ligne portant « 2 rosters mkworld » dans le dump) ; appuyer dessus ; dump → `d1`. 2. Appuyer sur le 2ᵉ roster ; dump → `d2`. 3. Appuyer sur « Précédent » ; dump → `d3`. 4. Rouvrir l'équipe, choisir l'autre roster ; dump → `d4`.
- **Attendu** : `d1` : titre « Choisir le roster » et les rosters sous le nom de l'équipe ; `d2` : « 2 · Joueurs » ; `d3` : la barre de recherche et la liste sont cohérentes (champ rempli et liste filtrée par ce texte, ou champ vide et liste entière) ; `d4` : le roster retenu est le 2ᵉ choisi.
- **Constat recette 20/12** : KO. Au retour, la barre de recherche est remplie mais la liste n'est pas filtrée (liste entière).
- **Note #270** : le terme de recherche est conservé par le VM et réappliqué à la liste. **#344** : la recherche d'équipes ignore casse et accents.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `E-Multi`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.9 — Adversaire mono-roster : passage automatique  📱 `#302`
- **Étapes** : 1. Session `C-Leader` Larii ; Wars › « + » ; taper « Dash » ; appuyer sur « Dash Team » (ligne portant « roster · TAG ») ; attendre 2 s ; dump.
- **Attendu** : le dump contient « 2 · Joueurs » et « Ton roster », **sans** le titre « Choisir le roster » (passage direct).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `E-Mono`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.10 — Sélection de joueurs : exactement 6  📱🎯 `#302`
- **Étapes** : 1. À l'étape « 2 · Joueurs », appuyer sur 1 joueur ; dump. 2. Ajouter jusqu'à 5 joueurs ; dump. 3. Appuyer sur un 6ᵉ ; dump. 4. « Précédent » ; dump.
- **Attendu** : compteur « 1 / 6 » après 1, « 5 / 6 » après 2 ; après 3 : passage automatique à « 3 · Récap » avec les 6 joueurs (la liste n'est plus affichée, aucun 7ᵉ possible) ; après 4 : étape « 2 · Joueurs », compteur « 0 / 6 ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.11 — Sélection : alliés disponibles  📱 `#302`
- **Étapes** : 1. Session `C-Leader` Larii ; Wars › « + » › « Dash Team » ; étape « 2 · Joueurs » ; dump (haut de liste). 2. Défiler jusqu'à la section « Alliés » ; dump. 3. Sélectionner 5 membres et 1 allié ; dump.
- **Attendu** : le dump 1 contient les membres du roster (ex. « Larii », « Guyal ») ; le dump 2 contient la section « Alliés » (10 alliés de l'équipe 874, `newAllies/874`) ; après 3 : compteur « 6 / 6 » (l'allié compte comme un joueur normal) et passage au récap contenant l'allié choisi.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.12 — Sélection : multi-roster activé  📱🎯 `#302` `#345`
- **Prérequis** : **E-Multi** (équipe 2601, rosters 4642 et 4217), option Multi-roster désactivée puis activée.
- **Étapes** : 1. Session `E-Multi` 28695 Sheidow ; Profil : « Multi-roster » éteint ; Wars › « + » › adversaire « Dash Team » ; étape « 2 · Joueurs » ; dump → `off` ; quitter l'assistant. 2. Profil › « Multi-roster » › « OK » ; relancer l'app (`force-stop` + `monkey`) ; Wars › « + » › « Dash Team » ; dump → `on`. 3. Remettre l'option initiale (CT-4.2, étape 8).
- **Attendu** : `off` : uniquement des joueurs du roster 4642 (12 membres dont Sheidow, **pas** Fraude ni Kuru), plus les alliés ; l'option est relue à chaque ouverture de l'assistant ; `on` : joueurs des rosters 4642 **et** 4217 (Fraude, Kuru présents) ; dans `on`, aucun joueur n'apparaît deux fois.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.13 — Retour arrière : remise à zéro  📱🎯 `#302`
- **Étapes** : 1. Session `C-Leader` Larii ; Wars › « + » › « Dash Team » › 6 joueurs › récap ; choisir « Atlas League » ; dump → `recap`. 2. « Précédent » ; dump → `joueurs` (étape 2). 3. « Précédent » ; dump → `adv`. 4. Rouvrir l'assistant en avançant à nouveau jusqu'au récap ; dump → `recap2`.
- **Attendu** : `recap` : « Dash Team », 6 joueurs, tournoi « Atlas League » ; `joueurs` : compteur « 0 / 6 » (sélection vidée) ; `adv` : aucun adversaire retenu (pas de « Dash Team » sélectionné ; champ de recherche et liste cohérents) ; `recap2` : tournoi « Aucun (amical) » (tournoi effacé).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.14 — Récap : tournoi par défaut et choix  📱 `#302`
- **Étapes** : 1. Wars › « + » › « Dash Team » › 6 joueurs ; au récap : dump + capture → `r0`. 2. Appuyer sur « Atlas League » ; dump + capture. 3. Répéter pour « Low-Div Cup », « MKCentral Frontier », « EuroLeague ». 4. Appuyer sur « Aucun (amical) » ; dump + capture.
- **Attendu** : `r0` : « Aucun (amical) » est l'option sélectionnée (`selected=true`) ; après chaque appui, seule l'option touchée est sélectionnée dans le dump ; le récap affiche toujours « Dash Team » et les 6 mêmes joueurs. **Verdict humain sur capture** : option retenue mise en évidence, logo du tournoi affiché.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : mise en évidence et logo jugés sur capture ; état sélectionné assertable
- [ ] OK [ ] KO

### CT-8.15 — Tournoi : choix conservé à la validation  📱🎯 `#302`
- **Étapes** : 1. Session `C-Leader` Larii ; créer par l'assistant une war contre « Dash Team » avec le tournoi « Atlas League » ; la jouer (saisie de 12 courses) et la valider. 2. Wars, « Tout l'historique » : dump + capture de la 1ʳᵉ cellule. 3. Appuyer sur « Officiels » ; dump. 4. Appuyer sur « Amicaux » ; dump. 5. Ouvrir la war ; dump ; chercher un moyen de changer le tournoi (menu, éditer).
- **Attendu** : après 2 : la cellule contient « Dash Team » et un badge tournoi ; après 3 : la war est présente ; après 4 : elle est absente ; après 5 : la fiche ouvre « Atlas League » et aucun contrôle ne permet de changer le tournoi. **Verdict humain sur capture** : bon logo.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR` · **Raison** : logo jugé sur capture ; présence dans les filtres assertable
- [ ] OK [ ] KO

### CT-8.16 — Double appui sur « Démarrer la war »  📱🎯 `#253` `#302`
- **Étapes** : 1. Session `C-Leader` Larii ; assistant jusqu'au récap. 2. Appuyer deux fois sur « Démarrer la war » à moins de 100 ms (`adb shell "input tap X Y & input tap X Y"`) ; dump à 0,3 s. 3. Attendre « WAR EN COURS » ; `GET currentWars/3931.json` ; compter les wars. 4. Onglet Wars ; dump.
- **Attendu** : après 2 : le bouton « Démarrer la war » est `enabled=false` ou absent (loader) ; après 3 : **une seule** war dans `currentWars/3931` ; après 4 : pas de « + » ni de doublon d'adversaire en cours.
- **Constat recette 20/12** : Cf. CT-8.2 : des clics successifs provoquent des comportements étranges.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-8.17 — Création : droits selon le rôle  📱🎯 `#302` `#207` `#436`
- **Étapes** : 1. Session `C-Membre` AFtt11 (71991, équipe 874) ; onglet Wars ; dump → `membre`. 2. Session `C-Admin` Arthug (6108, § 0.1) ; onglet Wars ; dump → `admin`. 3. Session `C-Leader` Marss ; onglet Wars ; dump → `leader`.
- **Attendu** : `membre` ne contient **pas** le bouton « + » ; `admin` et `leader` le contiennent.
- **Note** : création aussi refusée côté ViewModel (aucune écriture) pour un rôle < Admin ; le rôle est relu via `CurrentRoleUseCase` (Membre si le nœud est absent). Rôle illisible (lecture RTDB en échec) : aucune écriture et toast « Impossible de démarrer la war : vérifie ta connexion et réessaie ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre`, `C-Admin`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.18 — Une war déjà en cours : création impossible  📱🎯 `#253` `#302` `#437`
- **Étapes** : 1. A1 : session `C-Leader` Larii, synchronisé, aucune war en cours ; Wars › « + » › choisir un adversaire › 6 joueurs ; rester au récap. 2. A1 : mode avion on. 3. A2 : session `C-Leader` Marss (13963) ; créer une war contre « Dash Team ». 4. A1 : « Démarrer la war » ; mode avion off ; `GET currentWars/3931.json` → `rtdb`. 5. A1 : revenir à l'onglet Wars ; dump → `sync`.
- **Attendu** : `sync` : pas de bouton « + » ; `rtdb` : la war créée en 3 est **intacte** (même adversaire « Dash Team », mêmes courses) et aucune seconde war n'existe ; **verdict humain sur capture** : un toast signale que la war n'a pas démarré (hors ligne ou war déjà en cours).
- **Constat recette 20/12** : KO. Créée hors synchro avec une war en cours, la nouvelle war écrase l'existante : vérifier l'absence de war en cours avant toute création.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader`, `W-EnCours`, `N-Avion` · **Grappe** : `G-WAR` · **Raison** : 2ᵉ appareil (`A2`) et reproduction de l'état « non synchronisé » (cache local sans la war) à l'étape 3 : non automatisés ; toast éphémère à juger sur capture
- [ ] OK [ ] KO

### CT-8.19 — Interruption pendant la création  📱🎯 `#302`
- **Étapes** : 1. Session `C-Leader` Larii ; Wars › « + » › « Dash Team » ; rester à l'étape « 2 · Joueurs ». 2. `adb shell am force-stop fr.harmoniamk.statsmkworld`. 3. `adb shell monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1` ; attendre « Momentum » ; `GET currentWars/3931.json`. 4. Wars › « + » ; dump.
- **Attendu** : après 3 : `null` et pas de bannière « En direct » ; après 4 : l'assistant repart à « 1 · Adversaire », sans « Dash Team » présélectionné.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-8.20 — Même adversaire plusieurs fois le même jour  📱🎯 `#302`
- **Étapes** : 1. Session `C-Leader` Larii ; Wars, saison 4 ; dump (adversaire « Dash Team »). 2. Repérer les wars n° 432 et 433 contre « Dash Team » le 13/12/2026 (19:45 et 22:15) ; dump de la zone. 3. Classements › Adversaires › « Dash Team » ; dump.
- **Attendu** : les deux wars n° 432 (427 – 557, défaite) et n° 433 (538 – 446, victoire) sont **distinctes** et dans l'ordre antéchronologique (433 avant 432) ; la fiche adversaire affiche un nombre de confrontations ≥ 2 incluant ces deux wars.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.21 — Adversaire = notre propre équipe ou un de nos rosters  📱🎯 `#270` `#302` `#345`
- **Étapes** : 1. Mono-roster : session `C-Leader` Larii (équipe 874, roster unique) ; Wars › « + » ; taper le nom de l'équipe 874 ; dump → `mono`. 2. Multi-roster : session `E-Multi` 28695 Sheidow (équipe 2601, rosters 4642 / 4217) ; Wars › « + » ; taper le nom de l'équipe 2601 ; appuyer dessus ; dump → `multi`.
- **Attendu** : `mono` : l'équipe 874 n'apparaît pas dans la liste (« Aucun résultat » ou autres équipes seules) ; `multi` : l'équipe 2601 apparaît mais le sélecteur ne propose **pas** le roster 4642 (le nôtre), seulement 4217 (et 3963) ; aucun des rosters mkworld du compte n'est proposé.
- **Constat recette 20/12** : KO. La création d'une war contre soi-même se passe normalement.
- **Note #270** : mono-roster : équipe filtrée de la liste ; multi-roster : notre roster retiré du sélecteur.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `E-Mono`, `E-Multi`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.22 — Nombre de joueurs insuffisant pour démarrer  📱🎯 `#270` `#302` `#436`
- **Étapes** : 1. Équipe 3266 : 3 membres + 4 alliés = 7 joueurs disponibles ; `currentWars/4076.json` = `null`. Par REST, engager 2 d'entre eux : `PATCH <RTDB>/users/3266/76090.json` et `…/9478.json` avec `{"currentWar":"436822"}`. 2. Session `S-Matrice` 62790 iKamZ (roster 4076) ; Wars › « + » (assistant ouvert **avant** l'étape 3 : la war est sur le roster du compte). 3. `PUT <RTDB>/currentWars/4076.json` avec `{"id":436822,"teamHost":"4076","teamOpponent":["3931"]}` (5 disponibles). 4. Choisir « Butiteam » ; dump + capture immédiate. 5. `DELETE <RTDB>/currentWars/4076.json` et réimporter `/users/3266`.
- **Attendu** : le dump après 4 ne permet pas de valider l'étape « 2 · Joueurs » (pas de passage à « 3 · Récap ») et « Précédent » reste actif (app non bloquée), `pidof` non vide. **Verdict humain sur capture** : toast « Pas assez de joueurs disponibles pour lancer une war (6 requis) » dès le choix de l'adversaire.
- **Note #270** : toast « Pas assez de joueurs disponibles pour lancer une war (6 requis) » après le choix de l'adversaire (5 s au plus) ; les joueurs engagés dans une war en cours ne sont pas comptés comme disponibles.
- **Constat recette 20/12** : KO. On ne peut pas créer la war et l'app n'est pas bloquée, mais aucun message n'avertit l'utilisateur.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR` · **Raison** : toast éphémère absent du dump : à juger sur capture ; blocage de l'étape assertable
- [ ] OK [ ] KO

### CT-8.23 — AddWar : arrière-plan aux étapes Joueurs et Récap  📱🎯 `#436`
- **Étapes** : 1. AddWar jusqu'à « 2 · Joueurs » (3 joueurs). 2. Accueil du système, attendre 10 s, revenir. 3. Idem au « 3 · Récap » avec un tournoi choisi.
- **Attendu** : étape, adversaire, joueurs et tournoi sont conservés.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-8.24 — AddWar : synchro automatique pendant l'assistant  📱🎯 `#436`
- **Étapes** : 1. AddWar jusqu'au Récap. 2. Forcer le job `UpdateDataWorker`. 3. Attendre 30 s ; dump.
- **Attendu** : l'assistant reste au Récap avec la même sélection.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-8.25 — Recherche d'adversaire conservée au retour  📱 `#436`
- **Étapes** : 1. Session `C-Leader` Larii ; Wars › « + » ; taper « Dash » ; dump → `avant`. 2. Appuyer sur « Dash Team » ; attendre « 2 · Joueurs ». 3. « Précédent » ; dump → `apres`.
- **Attendu** : `apres` : étape « 1 · Adversaire », le champ contient « Dash » et la liste est la même que dans `avant`.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `E-Mono`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.26 — Étape Joueurs : roster inconnu ou homonyme  📱🔥🎯 `#436`
- **Prérequis** : **E-Multi** (équipe 2601), option Multi-roster activée ; un joueur dont le `rosterId` en base n'est pas un roster de l'équipe en cache ; si possible, deux rosters de même nom.
- **Étapes** : 1. Wars › « + » › adversaire « Dash Team » ; étape « 2 · Joueurs » ; dump avec défilement.
- **Attendu** : le joueur au roster inconnu est dans une section « Roster », jamais sous « Alliés » ; « Alliés » ne contient que les alliés ; deux rosters de même nom forment deux sections ; aucun crash.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `E-Multi`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : état de données à fabriquer
- [ ] OK [ ] KO

### CT-8.27 — Annulation hors ligne puis nouvelle war  📱🔥🎯 `#436`
- **Étapes** : 1. Session `C-Leader` Larii ; créer une war (CT-8.5). 2. Mode avion on ; « Plus d'actions » › « Annuler la war » › confirmer ; relever le délai. 3. Mode avion off ; attendre 10 s ; `GET users/874.json` et `newAllies/874.json`. 4. Wars › « + » › « Dash Team » ; dump.
- **Attendu** : après 2 : retour à l'Accueil sans attente ; après 3 : les 6 joueurs ont `currentWar` vide ; après 4 : ils sont tous sélectionnables (aucun grisé).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `Console` · **Grappe** : `G-RESEAU` · **Raison** : délai et état RTDB à juger
- [ ] OK [ ] KO

### CT-8.28 — AddWar : joueur marqué engagé sans war en cours  📱🔥🎯 `#436`
- **Prérequis** : équipe 3266 (3 membres + 4 alliés) ; `currentWars/4076.json` = `null`.
- **Étapes** : 1. Par REST : `PATCH <RTDB>/users/3266/76090.json` et `…/9478.json` avec `{"currentWar":"436828"}` (aucune war de cet id). 2. Session `S-Matrice` 62790 iKamZ ; Wars › « + » › « Butiteam » ; dump + capture immédiate → `orphelin`. 3. Choisir Kira (76090). 4. Forcer le job `UpdateDataWorker` ; attendre 30 s ; dump → `apres`. 5. Réimporter `/users/3266`.
- **Attendu** : `orphelin` : Kira et Razmo sélectionnables (non grisés), 7 joueurs disponibles ; **verdict humain sur capture** : aucun toast « Pas assez de joueurs disponibles » ; `apres` : Kira est toujours dans la line-up.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR` · **Raison** : toast éphémère absent du dump : à juger sur capture
- [ ] OK [ ] KO

### CT-8.29 — Création : réseau coupé pendant l'envoi des joueurs  📱🔥🎯 `#444`
- **Étapes** : 1. Session `C-Leader` Larii ; Wars › « + » › « Dash Team » › 6 joueurs, jusqu'au récap. 2. Appuyer sur « Démarrer la war » et couper le réseau aussitôt (mode avion). 3. Attendre le retour du bouton ; capture. 4. Rétablir ; attendre 10 s ; `GET currentWars/3931.json` et `users/874.json`.
- **Attendu** : toast « Impossible de démarrer la war : vérifie ta connexion et réessaie », l'écran reste sur le récap ; `currentWars/3931` = `null` ; les 6 joueurs ont `currentWar` vide et restent sélectionnables. Si la coupure arrive après les écritures, la war est créée : recommencer.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `Console` · **Grappe** : `G-RESEAU` · **Raison** : coupure à synchroniser avec l'appui
- [ ] OK [ ] KO

### CT-8.30 — Création : joueur au nœud sans `id`  📱🔥🎯 `#444`
- **Prérequis** : équipe 3266 ; `currentWars/4076.json` = `null`.
- **Étapes** : 1. Session `S-Matrice` 62790 iKamZ, synchro faite. 2. Par REST : `PUT <RTDB>/users/3266/76090.json` avec `{"currentWar":""}`. 3. Wars › « + » › « Butiteam » › 6 joueurs dont Kira (76090) › « Démarrer la war ». 4. `GET users/3266/76090.json`. 5. Annuler la war ; réimporter `/users/3266`.
- **Attendu** : la war est créée ; le nœud contient `id`, `name`, `role` et `currentWar` (id de la war), sans `discordId` (vide dans le jeu de test).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-8.31 — Retour répété pendant la création d'une war  📱🎯  `#520`
- **Étapes** : 1. « Démarrer la war » ; pendant le loader, appuyer plusieurs fois sur retour. 2. Vérifier Accueil, RTDB et joueurs.
- **Attendu** : le retour est sans effet pendant le loader ; la war est créée et la war en cours s'affiche (ou, sur échec, rien n'est créé) ; aucun joueur ne reste engagé sans war.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-WAR` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-8.32 — Rotation pendant la création d'une war  📱🎯 `#520`
- **Étapes** : 1. Appareil ≥ 600 dp, Android 16+ : « Démarrer la war » ; pivoter pendant le loader.
- **Attendu** : la war est créée une seule fois et l'écran de war en cours s'affiche.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-WAR` · **Raison** : appareil grand écran et rotation chronométrée
- [ ] OK [ ] KO

### CT-8.33 — Nouvelle war après annulation ou validation sur un autre appareil  📱🎯
- **Étapes** : 1. Même créateur sur A1 et A2 : créer une war sur A1, l'ouvrir sur A2. 2. L'annuler (puis, second passage, la valider) sur A2. 3. Sur A1 : Wars › « + » et démarrer une nouvelle war.
- **Attendu** : la nouvelle war est créée, sans « war déjà en cours ».
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader` · **Grappe** : `G-WAR` · **Raison** : 2ᵉ appareil requis
- [ ] OK [ ] KO

### CT-8.34 — Récap ouvert, un joueur sélectionné devient engagé  📱🎯  `#534`
- **Étapes** : 1. Assistant de war jusqu'au Récap (6 joueurs). 2. Sans quitter l'écran, engager un des 6 joueurs dans une autre war et faire arriver l'information en Room (synchro). 3. Dump.
- **Attendu** : un toast « Un joueur sélectionné est désormais engagé dans une autre war » s'affiche ; l'assistant revient à l'étape Joueurs, les 5 autres joueurs restant cochés ; le joueur engagé est grisé.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-WAR` · **Raison** : synchro à déclencher pendant que l'assistant reste ouvert
- [ ] OK [ ] KO

### CT-8.35 — Étape Adversaire avec un cache d'équipes vide  📱🎯  `#534`
- **Étapes** : 1. Première connexion avec la liste des équipes MKCentral bloquée (proxy) : la session s'ouvre en échec partiel. 2. Wars › « + » ; dump. 3. Saisir un terme dans la recherche ; dump ; `pidof`.
- **Attendu** : aucun crash ; pendant la première lecture un indicateur de chargement, puis « Aucune équipe disponible, rafraîchis tes données depuis ton profil » ; « Aucun résultat » après 3.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf`, `D-Import`, `P-Proxy`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : blocage sélectif par proxy
- [ ] OK [ ] KO

### CT-8.36 — Création de la première war avec une saison illisible  📱🔥🎯 `#534`
- **Étapes** : 1. REST : conserver `seasons/3240`, y rendre une saison illisible (`number` = `"x"`). 2. Session `C-Leader` sans saison en base locale (lecture de `seasons` bloquée à la synchro, puis rétablie) ; créer une war. 3. `GET seasons/3240` ; réimporter.
- **Attendu** : message d'erreur de saison, war non créée ; `seasons/3240` inchangé.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : base locale sans saison à préparer
- [ ] OK [ ] KO

### CT-8.37 — Création refusée : rôle abaissé assistant ouvert  📱🔥🎯 `#534`
- **Étapes** : 1. Session `C-Admin` sur l'équipe dédiée ; Wars › « + » › adversaire › 6 joueurs, rester au récap. 2. REST : passer le `role` de ce joueur à 0. 3. « Démarrer la war » ; `GET currentWars`. 4. Réimporter l'équipe.
- **Attendu** : toast « Ton rôle ne permet pas cette action » ; l'écran reste sur le récap ; aucune war créée, aucun joueur engagé.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : rôle à préparer en base
- [ ] OK [ ] KO

---

## 9. War en cours : suivi, annulation et reprise

> **Périmètre** : Synchro temps réel, carte de score, grille des courses, annulation, reprise après réinstallation et droits du créateur. Une seule personne (le créateur) édite une war. Sauf mention, session `C-Leader` Larii (18595, équipe 874, roster 3931) ; war de test par Profil › Debug › « Créer une war de test » (cf. § 0.6, `W-EnCours`) ; écran « WAR EN COURS » (bannière « En direct » de l'Accueil) ; menu « Plus d'actions » (« Pénalités », « Remplacement », « Annuler la war »). Lecture RTDB : `GET <URL RTDB stats-mkworld-debug>/currentWars/3931.json`. Chaque lecture = un `uiautomator dump`.

### CT-9.1 — Fin de war propagée  📱 `#227` `#165` `#303`
- **Prérequis** : A1 et A2 affichent la war en cours (Accueil + War en cours).
- **Étapes** : 1. A2 : session `C-Leader` Marss (13963) ; Debug › « Créer une war de test » (N courses). 2. A1 : session `C-Leader` Larii ; attendre « En direct » sur l'Accueil ; ouvrir la bannière ; dump → `avant`. 3. A2 : « Plus d'actions » › « Annuler la war » › « Supprimer la war ». 4. A1 : attendre 15 s sans toucher ; dump → `apres`. 5. Rejouer 1 à 4 avec une war de test **terminée** en **validant** la war (« Valider la war ») au lieu de l'annuler ; dump → `apres2`.
- **Attendu** : `avant` : « WAR EN COURS » ; `apres` : A1 n'affiche plus « WAR EN COURS » ni « En direct » (retour Accueil ou écran sans war) ; `apres2` : idem ; `GET currentWars/3931.json` = `null` ; aucun relancement de l'app entre 2 et 4.
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-9.2 — Apparition et mise à jour en direct  📱 `#165` `#294` `#303` `#534`
- **Étapes** : 1. A1 sur l'Accueil (pas de war) ; dump. 2. Sur A2 : créer une war contre « Dash Team » (6 joueurs dont un allié). 3. Attendre ≤ 10 s ; dump A1 ; ouvrir la bannière, dump des joueurs, revenir à l'Accueil. 4. Sur A2 : saisir une course (circuit au choix, positions 1, 3, 5, 8, 10, 12). 5. Attendre ≤ 10 s ; dump A1 (Accueil). 6. Sur A2 : Plus d'actions › Pénalités › −10 sur nous › Valider. 7. Attendre ≤ 10 s ; dump A1. 8. Sur A1 : appuyer sur la bannière ; dump. 9. Sur A1 : Wars ; dump.
- **Attendu** : après 1 : pas de bannière « En direct » ; après 3 : bannière « En direct » présente et 6 joueurs affichés, allié compris ; après 5 : score affiché à 1 course = 42 – 40 ; après 7 : pénalité de 10 visible ; après 8 : l'écran « War en cours » reflète 1 course et la pénalité ; après 9 : la liste ne contient **pas** la war en cours (aucune « Dash Team » à la date du jour).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : 2ᵉ appareil requis (`A2`) : non automatisé
- [ ] OK [ ] KO

### CT-9.3 — Écoute limitée à la war de l'équipe  📱🔥🧰 `#165` `#303`
- **Prérequis** : accès REST à la RTDB de test (`Console`) ; relevé d'octets de l'app par `dumpsys netstats`.
- **Étapes** : 1. Session `C-Leader` Larii ; Accueil ; `adb shell pidof fr.harmoniamk.statsmkworld` ; relever l'uid (`adb shell dumpsys package fr.harmoniamk.statsmkworld | grep userId`). 2. `adb shell dumpsys netstats --uid <uid>` → `rx0` (octets reçus). 3. Écrire 20 fois en 1 min : `PUT <RTDB>/currentWars/4642.json` avec un corps d'environ 2 Ko (roster 4642, équipe 2601 : autre équipe que Larii). 4. Attendre 60 s ; relever `rx1`. 5. Supprimer `currentWars/4642`.
- **Attendu** : `rx1 − rx0` < 10 Ko (≪ 40 Ko d'écritures) et l'Accueil est identique avant et après (dump) ; aucun recalcul visible. **Verdict humain** si le delta est ambigu (trafic de fond).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : le trafic réseau de l'UID est un indicateur indirect (trafic de fond, `netstats` à granularité grossière) : l'agent relève, un humain tranche
- [ ] OK [ ] KO

### CT-9.4 — War live malformée  🔥 `#227` `#303`
- **Étapes** : 1. Session `C-Leader` Larii ; Accueil. 2. `PUT <RTDB>/currentWars/3931.json` avec un corps sans champ clé (ex. `{"foo":1}`) ; attendre 10 s ; dump ; `adb shell pidof fr.harmoniamk.statsmkworld`. 3. `DELETE <RTDB>/currentWars/3931.json` ; attendre 10 s ; dump ; `pidof`.
- **Attendu** : après 2 et 3 : l'app est toujours au premier plan (`pidof` non vide), le dump est l'Accueil sans « En direct ».
- **Note** : l'erreur « War malformée ignorée » est écrite dans le journal Crashlytics, pas dans `logcat`.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-9.5 — Carte de score en cours  📱 `#303`
- **Étapes** : 1. Wars › « + » › « Dash Team » › 6 joueurs › « Démarrer la war » ; attendre « WAR EN COURS » ; dump → `c0`. 2. Annuler la war (« Plus d'actions » › « Annuler la war » › « Supprimer la war »). 3. Debug › « Créer une war de test » (non terminée, N courses, 1 pénalité de 10 sur nous, 2 éclairs) ; ouvrir la bannière ; dump → `c4`.
- **Attendu** : `c0` : « 12 courses restantes », écart `0`, aucun « NaN » ; `c4` : « 12 − N courses restantes », pénalités visibles, « 2 shocks », score net = brut − 10, écart = score nous − score eux (cohérent avec les scores affichés).
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-9.6 — Grille des courses jouées  📱 `#303`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, N courses) ; ouvrir la bannière ; défiler jusqu'à « Courses jouées · N » ; dump. 2. Appuyer sur la 3ᵉ tuile ; dump ; retour.
- **Attendu** : N tuiles, chacune avec nom de circuit, score et éclairs (si > 0) ; les `bounds` de hauteur sont **identiques** pour les N tuiles ; l'appui sur la 3ᵉ ouvre l'écran « COURSE » intitulé « Course 3 ».
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-9.7 — Annuler la war : confirmation et refus  📱 `#303` `#452`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, N courses) ; ouvrir la bannière. 2. « Plus d'actions » › « Annuler la war » ; dump → `dlg`. 3. Appuyer sur « Annuler » (retour à la war) ; dump ; `GET currentWars/3931.json` → `r1`. 4. Rouvrir « Annuler la war » ; appuyer sur « Supprimer la war » ; attendre 5 s ; dump ; `GET currentWars/3931.json` → `r2`.
- **Attendu** : `dlg` : « Cette action supprime définitivement la war en cours et toutes ses courses. Es-tu sûr(e) ? » ; après 3 : toujours « WAR EN COURS », `r1` non nul avec N courses ; après 4 : l'Accueil sans « En direct », `r2` = `null`.
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-9.8 — Reprise après réinstallation (créateur)  📱🔥 `#303`
- **Étapes** : 1. Session `C-Leader` Larii ; Debug › « Créer une war de test » (non terminée, N courses) ; `GET currentWars/3931.json` → `avant`. 2. `adb uninstall fr.harmoniamk.statsmkworld` puis `adb install` de l'APK debug ; relancer ; session `C-Leader` Larii (mêmes identifiants). 3. Attendre « Momentum » ; dump ; ouvrir la bannière ; dump.
- **Attendu** : après 3 : bannière « En direct » puis « WAR EN COURS » avec N courses et les boutons d'écriture (« Course suivante », « Plus d'actions ») présents ; `GET currentWars/3931.json` = `avant` (rien perdu) ; cf. CT-3.10.
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Prérequis** : le créateur (Larii) doit figurer dans la composition ; sinon recréer la war de test.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `I-Neuf`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-9.9 — Non-créateur : consultation seule  📱🎯 `#254` `#303`
- **Étapes** : 1. Session `C-Leader` Marss (13963) ; Debug › « Créer une war de test » (non terminée, N courses) ; ouvrir la bannière ; dump → `createur`. 2. Changer de session : `C-Leader` Nosta (26648) ; Accueil ; ouvrir la bannière ; dump → `autre`. 3. Session `C-Admin` Arthug (6108, § 0.1) ; idem ; dump → `admin`.
- **Attendu** : `createur` : contient « Course suivante », « Plus d'actions » ; `autre` et `admin` : contiennent « WAR EN COURS », le score et les courses, mais **aucun** de ces 2 boutons.
- **Constat recette 20/12** : KO. N'importe qui a accès aux actions d'écriture.
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `C-Admin`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-9.10 — Fin de war reçue sur un écran enfant  📱🎯 `#444`
- **Étapes** : 1. A1 : war en cours, ouvrir une course (puis Actions, puis la saisie). 2. A2 : annuler la war. 3. A1 : attendre 15 s, revenir en arrière.
- **Attendu** : A1 ne montre plus une war terminée : retour à l'Accueil.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `A2`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : 2ᵉ appareil requis
- [ ] OK [ ] KO

### CT-9.11 — War en cours sans équipe en base : remplacement, annulation, validation  📱🔧🎯 `#436`
- **Prérequis** : war de test en cours ; Profil › Debug › « Vider l'équipe (DataStore) » (§ 0.6).
- **Étapes** : 1. Ouvrir la war en cours ; dump. 2. « Plus d'actions » › « Remplacement » : choisir un sortant et un entrant, « Remplacer » ; dump ; `GET users/874.json`. 3. « Annuler la war » ; `GET currentWars/3931.json` et `users/874.json`. 4. Resynchroniser, créer une war de test terminée non validée, vider de nouveau l'équipe, la valider ; mêmes lectures.
- **Attendu** : après 1 : la war s'affiche, aucun crash ; après 2 : le remplacement est appliqué ; dans RTDB (`users/874.json`), le sortant a `currentWar` vide et l'entrant porte l'id de la war ; après 3 et 4 : war retirée de `currentWars`, joueurs libérés (`currentWar` vide).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-WAR` · **Raison** : outil Debug et état RTDB à juger
- [ ] OK [ ] KO

### CT-9.12 — Double appui sur l'annulation  📱🔥🎯 `#444`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée) ; ouvrir la bannière. 2. « Plus d'actions » › « Annuler la war » ; `adb shell "input tap X Y & input tap X Y & input tap X Y"` sur « Supprimer la war ». 3. Attendre 5 s ; dump ; `GET currentWars/3931.json` et `users/874.json`.
- **Attendu** : un seul retour à l'Accueil (pas d'écran vide ni de retour en trop) ; war supprimée, joueurs libérés (`currentWar` vide) ; `pidof` non vide.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-9.13 — Lecture de la war en cours refusée par les règles  📱🔥🎯 `#448`
- **Étapes** : 1. Session `C-Leader` Larii, aucune war en cours ; Wars › « + » ; aller jusqu'au récap. 2. Console (base de test uniquement) : règles RTDB refusant la lecture de `currentWars`. 3. Appuyer sur « Démarrer la war » ; capture + dump. 4. Restaurer les règles.
- **Attendu** : toast « Impossible de lire la war en cours » (et non le message hors ligne) ; aucune war créée (`currentWars/3931` absent) ; `pidof` non vide.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-RESEAU` · **Raison** : modifier les règles RTDB demande la console Firebase (humain)
- [ ] OK [ ] KO

### CT-9.14 — Lecture refusée pendant une war affichée  📱🔥🎯 `#521` `#534`
- **Étapes** : 1. Session `C-Leader` Larii, war en cours affichée (écran « WAR EN COURS »). 2. Console (base de test uniquement) : règles RTDB refusant la lecture de `currentWars` ; attendre 10 s ; capture + dump. 3. Restaurer les règles ; appuyer sur « Recommencer » ; dump.
- **Attendu** : après 2 : la war reste affichée, avec « Impossible de lire la war en cours » et « Recommencer » au-dessus de la carte score ; après 3 : le message disparaît et la war se met de nouveau à jour ; `pidof` non vide.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console` · **Grappe** : `G-RESEAU` · **Raison** : modifier les règles RTDB demande la console Firebase (humain)
- [ ] OK [ ] KO

### CT-9.15 — Créateur sur deux appareils : courses de l'autre appareil conservées  📱🔥🎯
- **Étapes** : 1. Même créateur sur A1 et A2, war en cours ouverte sur les deux. 2. Saisir une course sur A2. 3. Sur A1, « Course suivante » et saisir une course. 4. `GET currentWars/3931.json`.
- **Attendu** : les deux courses sont présentes.
- **Note** : limite connue : si A1 a saisi hors ligne puis a été fermée avant l'envoi, il garde sa copie jusqu'à sa prochaine écriture (ne pas couper le réseau dans ce cas).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-WAR` · **Raison** : 2ᵉ appareil requis
- [ ] OK [ ] KO

### CT-9.16 — Line-up vue par un coéquipier après un remplacement  📱🔥🎯 `#534`
- **Étapes** : 1. A1 (créateur) et A2 (même équipe), war en cours. 2. A1 : remplacer un joueur avant la course suivante. 3. A2 : revenir à l'Accueil, rouvrir la war en cours ; dump. 4. Variante : engager un allié à la création et ouvrir la war sur A2.
- **Attendu** : A2 liste le remplaçant (et l'allié engagé), même sans course courue ; le sortant sans course n'est plus listé. 5. Sur A2, après cet affichage, mode avion puis rouvrir : le sortant n'est pas réapparu (libéré aussi en base locale). Sans relecture en ligne préalable, il reste affiché hors ligne (limite connue).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : second appareil requis
- [ ] OK [ ] KO

### CT-9.17 — War en cours ouverte hors ligne et course saisie hors ligne  📱🎯 `#534`
- **Étapes** : 1. War en cours connue de l'appareil ; mode avion. 2. Rouvrir la war en cours ; dump immédiat. 3. Saisir une course ; dump au retour. 4. Rétablir le réseau.
- **Attendu** : après 2 et 3 : score, joueurs et courses s'affichent sans attendre le réseau ; après 4 : la course est envoyée.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `N-Avion` · **Grappe** : `G-RESEAU` · **Raison** : délai d'affichage à juger
- [ ] OK [ ] KO

### CT-9.18 — Allié engagé ajouté après la réponse du réseau  📱🔥🎯 `#534`
- **Étapes** : 1. War en cours ; REST : ajouter sous `newAllies/<teamId>` un joueur absent de l'appareil, `currentWar` = id de la war (retirer celui d'un des 6). 2. Ouvrir la war en cours ; dumps immédiat puis après 10 s. 3. « Course suivante ».
- **Attendu** : la war s'affiche d'abord avec les joueurs connus, puis l'allié apparaît ; il est proposé à la saisie.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `W-EnCours`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : données à préparer en base
- [ ] OK [ ] KO

### CT-9.19 — Retour après écriture malgré une rotation  📱🎯 `#534`
- **Étapes** : 1. Appareil ≥ 600 dp (Android 16+), war en cours, réseau bridé. 2. Valider une pénalité puis pivoter aussitôt. 3. Recommencer avec un remplacement, une annulation et une édition de course.
- **Attendu** : l'écran se ferme comme sans rotation ; il ne reste pas ouvert avec des boutons inertes.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : rotation à placer pendant l'écriture
- [ ] OK [ ] KO

### CT-9.20 — Validation d'une course avec recréation de l'activité  📱🎯 `#534`
- **Étapes** : 1. War en cours ; saisir une course jusqu'au résumé ; réseau bridé. 2. Valider puis aussitôt `adb shell settings put system font_scale 1.15`. 3. Remettre `1.0`.
- **Attendu** : retour à la war en cours, course enregistrée une seule fois ; l'écran de saisie ne reste pas ouvert.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : recréation à placer pendant l'écriture
- [ ] OK [ ] KO

### CT-9.21 — War en cours sans roster mkworld : retour à l'accueil  📱🔥🎯 `#535`
- **Étapes** : 1. Écran « WAR EN COURS » ouvert. 2. Faire retirer le joueur de tout roster mkworld (réponse MKCentral modifiée par `P-Proxy`) et lancer la synchro (worker) ; attendre.
- **Attendu** : l'app revient à l'Accueil, sans chargement sans fin.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `W-EnCours`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : changement de roster à simuler
- [ ] OK [ ] KO

### CT-9.22 — War RTDB avec une liste à trou  🔥🎯

- **Étapes** : 1. Écrire par REST, dans `currentWars/4031` puis dans une war de `wars/4031`, un `tracks` dont l'index 0 manque. 2. Session Hope (16304, équipe 3240) ; Accueil, « Rafraîchir les données » ; `pidof`. 3. Supprimer `currentWars/4031` et réimporter `/wars/4031`.
- **Attendu** : aucun plantage ; la war trouée est ignorée et les autres wars restent lues (KO attendu : la lecture échoue en entier).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-9.23 — War en cours rouverte hors ligne après arrêt de l'app  📱🎯

- **Étapes** : 1. War en cours connue de l'appareil ; mode avion ; `am force-stop` ; relancer. 2. Ouvrir la war en cours ; attendre 30 s ; dump. 3. Rétablir le réseau.
- **Attendu** : score, joueurs et courses s'affichent (KO attendu : loader sans message, la war n'est lue que depuis RTDB).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

---

## 10. Pénalités et remplacements

> **Périmètre** : Saisie, annulation, retrait et cumul des pénalités ; remplacement de joueurs en cours de war. Sauf mention, session `C-Leader` Larii (18595, équipe 874, roster 3931), war de test (Profil › Debug › « Créer une war de test », cf. § 0.6) ou war créée par l'assistant (CT-8.5). Menu « Plus d'actions » › « Pénalités » (une colonne par équipe : appuyer sur le montant −10 / −15 / −20 sous le nom de l'équipe visée, bouton « Valider » ou « Annuler ») ; « Remplacement » (« Joueur sortant », « Joueur entrant », bouton « Remplacer »). **Saisie type `SC(p1,…,p6)`** (réutilisée au pôle 11) : appuyer sur « Course suivante » ; appuyer sur le circuit « Circuit Mario 1 » ; appuyer sur « Suivant · Positions » (intermission « Aucune ») ; pour chacun des 6 joueurs (« Joueur n / 6 »), appuyer sur la place `pn` ; au résumé, appuyer sur « Confirmer ». Barème : 15, 12, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1 ; `SC(1,3,5,8,10,12)` = 42 pts pour nous, 40 pour l'adversaire (82 − 42). Lecture RTDB : `GET <URL RTDB stats-mkworld-debug>/currentWars/3931.json`. Chaque lecture = un `uiautomator dump`.

### CT-10.1 — Pénalité validée toujours écrite  📱🔥 `#185` `#304`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, N courses, aucune pénalité) ; ouvrir la bannière. 2. « Plus d'actions » › « Pénalités » › colonne titrée du nom de notre équipe › −15 › « Valider ». 3. Dump → `p1`. 4. Répéter 2 neuf fois de suite **sans attendre** (alterner −10 / −15 / −20 et les deux colonnes, noter chaque couple). 5. Dump → `p10` ; `GET currentWars/3931.json`.
- **Attendu** : après chaque « Valider », l'écran d'actions est fermé (le dump ne contient plus « Appliquer une pénalité de points à une équipe. ») ; `p1` : pénalités nous **15** ; `p10` et RTDB : **10** pénalités au total, aucune perdue ni dupliquée ; sommes par cible égales à celles notées.
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.2 — Annuler une pénalité  📱 `#185` `#304`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, N courses) ; ouvrir la bannière ; dump → `avant`. 2. « Plus d'actions » › « Pénalités » › colonne titrée du nom de notre équipe › −20. 3. Appuyer sur « Annuler » ; dump immédiat → `apres` ; `GET currentWars/3931.json`.
- **Attendu** : `apres` = écran « WAR EN COURS » (écran d'actions fermé en moins de 1 s) ; le score et les pénalités sont ceux de `avant` ; RTDB sans nouvelle pénalité.
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.3 — Pénalité puis course : une seule déduction  📱 `#182` `#304`
- **Étapes** : 1. Wars › « + » › « Dash Team » › 6 joueurs › « Démarrer la war ». 2. « Plus d'actions » › « Pénalités » › colonne de notre équipe › −15 › « Valider ». 3. `SC(1,3,5,8,10,12)`. 4. Dump ; `GET currentWars/3931.json`.
- **Attendu** : dump : score nous **27** (42 − 15), adversaire **40**, pénalités nous 15 (jamais −30) ; RTDB : le score hôte vaut **42** (somme brute des positions) et la pénalité 15.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.4 — Pénalité adversaire  📱 `#182` `#304`
- **Étapes** : 1. War créée par l'assistant (« Dash Team », 6 joueurs). 2. « Plus d'actions » › « Pénalités » › colonne « Dash Team » › −10 › « Valider ». 3. `SC(1,3,5,8,10,12)`. 4. Dump.
- **Attendu** : score nous **42**, adversaire net **30** (40 − 10), écart **+12** ; pénalités adverses 10, nous 0.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.5 — Pénalités : montants et cibles  📱 `#294` `#304`
- **Étapes** : 1. Session `C-Leader`, war en cours avec 1 course saisie (positions 1, 3, 5, 8, 10, 12 : 42 – 40). 2. Plus d'actions › Pénalités › −10 dans notre colonne › Valider. 3. Plus d'actions › Pénalités › −15 dans la colonne adverse › Valider. 4. Plus d'actions › Pénalités › −20 dans notre colonne › Valider. 5. Dump UI de la war en cours. 6. REST : `GET currentWars/<roster>.json`.
- **Attendu** : dump : pénalités nous **30**, adversaire **15** ; score net nous 42 − 30 = **12**, adversaire 40 − 15 = **25** ; REST : 3 pénalités (10 et 20 côté hôte, 15 côté adversaire), aucune dupliquée.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.6 — Pénalité avant la première course  📱🎯 `#304`
- **Étapes** : 1. War créée par l'assistant (« Dash Team »), 0 course. 2. « Plus d'actions » › « Pénalités » › colonne de notre équipe › −10 › « Valider » ; dump → `p0`. 3. `SC(1,3,5,8,10,12)` ; dump → `p1`.
- **Attendu** : `p0` : score nous **-10**, écart **-10**, aucun crash (`pidof` non vide) ; `p1` : score nous **32** (42 − 10), adversaire 40, écart **-8**.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.7 — Pénalités cumulées jusqu'à un score négatif  📱🎯 `#304`
- **Étapes** : 1. War créée par l'assistant, 0 course. 2. Trois fois : « Plus d'actions » › « Pénalités » › colonne de notre équipe › −20 › « Valider ». 3. Dump.
- **Attendu** : pénalités nous **60**, score nous **-60**, écart **-60** (aucun plancher à 0) ; `pidof` non vide. La stat « points perdus en pénalités » est vérifiée aux pôles 14 et 25.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.8 — Pénalité qui fait basculer le résultat  📱🎯 `#304`
- **Étapes** : 1. Debug › « Créer une war de test » (terminée, **victoire**, sans pénalité) ; ouvrir la bannière ; dump → `e0` (relever l'écart net `E` > 0). 2. Appliquer des pénalités dans la colonne de notre équipe de −20 jusqu'à dépasser `E` (⌈(E + 1) / 20⌉ fois). 3. Dump → `e1`. 4. « Valider la war ». 5. Wars ; dump de la 1ʳᵉ cellule.
- **Attendu** : `e0` : écart `+E` ; `e1` : écart **strictement négatif** égal à `E − total des pénalités` ; la cellule de la war validée affiche ce même écart négatif et le filtre « Défaites » la contient (résultat calculé pénalités comprises). Cas voisin du nul : écart exactement 0 → filtre « Nuls ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.9 — Remplacement toujours fonctionnel  📱 `#185` `#304`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, N courses) ; ouvrir la bannière. 2. « Plus d'actions » › « Remplacement » ; choisir un « Joueur sortant » de la line-up et un « Joueur entrant » hors line-up ; appuyer sur « Remplacer ». 3. Dump ; `GET currentWars/3931.json`.
- **Attendu** : le dialogue est fermé **après** l'écriture (dump : « WAR EN COURS ») ; le joueur entrant figure dans la war (RTDB et liste de l'écran) ; le sortant n'est plus parmi les joueurs courants.
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.10 — Remplacement : choix des joueurs  📱 `#304`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, N courses). 2. Remplacer Larii par Louloutre (« Joueur sortant » = Larii, « Joueur entrant » = Louloutre) › « Remplacer ». 3. `SC(1,3,5,8,10,12)` (course N+1) ; ouvrir la tuile « Course N+1 », puis « Course 1 » ; dump chacune.
- **Attendu** : « Course N+1 » contient « Louloutre » et pas « Larii » ; « Course 1 » contient « Larii » et pas « Louloutre ».
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.11 — Remplacement : sans banc  📱🎯 `#304` `#534`
- **Prérequis** : équipe de **6 joueurs actifs** exactement : équipe 3240 (roster 4031, 6 membres) dont les 6 alliés `newAllies/3240` sont retirés le temps du cas.
- **Étapes** : 1. `T-Dédiée` : `DELETE <RTDB>/newAllies/3240.json` ; session `C-Leader` Hope (16304) ; synchro (Profil › « Rafraîchir les données »). 2. Debug › « Créer une war de test » (non terminée, N courses) ; bannière. 3. « Plus d'actions » › « Remplacement » ; dump + capture. 4. Réimporter `/newAllies/3240`.
- **Attendu** : le dump affiche « Aucun remplaçant disponible », ne propose aucun joueur entrant et le bouton « Remplacer » est `enabled=false` ; `pidof` non vide.
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-10.12 — Remplacement : double remplacement du même poste  📱🎯 `#304`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, N courses). 2. Remplacer Larii (A) par Louloutre (B). 3. `SC(1,3,5,8,10,12)` (course N+1). 4. Remplacer Louloutre (B) par Zρh (C). 5. `SC(1,3,5,8,10,12)` (course N+2). 6. Dump de l'écran ; ouvrir « Course 1 », « Course N+1 », « Course N+2 ».
- **Attendu** : « Course 1 » contient Larii ; « Course N+1 » contient Louloutre ; « Course N+2 » contient Zρh ; aucun des trois n'apparaît dans une course qui ne le concerne pas. L'exactitude des stats par joueur (A et B exclus des stats « war entière ») se vérifie après validation au pôle 25 (CT-25.28).
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.13 — Remplacement après la dernière course : bloqué  📱🎯 `#268` `#304` `#452`
- **Étapes** : 1. Debug › « Créer une war de test » (terminée, 12 courses, non validée) ; ouvrir la bannière. 2. « Plus d'actions » › « Remplacement » ; sélectionner un sortant et un entrant ; dump.
- **Attendu** : le bouton « Remplacer » est `enabled=false` (ou l'entrée « Remplacement » est absente du menu) ; `GET currentWars/3931.json` ne contient aucun remplacement ; l'écran affiche « 0 course restante ».
- **Note #268** : bouton de validation du remplacement désactivé quand la war compte 12 courses (`ScoringConstants.TRACKS_PER_WAR`), garde aussi dans `onSub`.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.14 — Double appui sur Valider (pénalité)  📱🎯 `#255` `#304`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, N courses, sans pénalité) ; bannière. 2. « Plus d'actions » › « Pénalités » › colonne de notre équipe › −15. 3. `adb shell "input tap X Y & input tap X Y & input tap X Y"` sur « Valider » (X Y = centre du bouton, lu dans le dump). 4. Dump ; `GET currentWars/3931.json`. 5. Valider la war (si elle est complète), puis Wars › cette war › « Générer le Tab (PDF) » ; lire la ligne pénalités.
- **Attendu** : pénalités nous **15** (jamais 30 ni 45) dans l'écran, **une seule** entrée dans RTDB, et 15 sur le tab.
- **Note #255** : verrou anti double appui ; cause du ×3 non démontrée (hypothèse : double validation) ; **à confirmer sur appareil**.
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.15 — Annulation puis remplacement hors ligne  📱🔥🎯 `#436` `#444` `#534`
- **Note** : les libérations de joueurs (annulation) partent en file sans lecture ; le remplacement exige la lecture puis l'écriture du joueur entrant. Si le réseau tombe entre les deux, l'engagement non confirmé de l'entrant est suivi d'une libération mise en file.
- **Étapes** : 1. War en cours ; mode avion. 2. « Remplacement » ; relever le délai de retour et l'écran. 3. « Annuler la war » ; idem. 4. Rétablir ; comparer Room (écran) et RTDB. 5. Variante : nouvelle war, « Remplacer » et couper le réseau aussitôt ; rétablir sans fermer l'app ; `GET users`.
- **Attendu** : après 2 : loader « Remplacement en cours… » puis, en ~10 s au plus, toast « Échec du remplacement, vérifie ta connexion » ; l'écran reste sur les actions, Room (composition affichée) est inchangé. Après 3 : la war est annulée sans attente. Après 4 : Room et RTDB sont cohérents. Après 5 : si l'échec a été annoncé, l'entrant a un `currentWar` vide et le sortant reste engagé.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `W-EnCours`, `N-Avion`, `Console` · **Grappe** : `G-RESEAU` · **Raison** : délais et cohérence à juger
- [ ] OK [ ] KO

### CT-10.16 — Remplacement : entrants selon Multi-roster  📱 `#444`
- **Prérequis** : **E-Multi** (équipe 2601, rosters 4642 et 4217) ; war en cours du roster 4642.
- **Étapes** : 1. Session `E-Multi` 28695 Sheidow, « Multi-roster » éteint ; créer une war (« Dash Team », 6 joueurs). 2. « Plus d'actions » › « Remplacement » ; dump des « Joueur entrant » → `off`. 3. Profil › « Multi-roster » › « OK » ; relancer l'app ; rouvrir « Remplacement » ; dump → `on`. 4. Annuler la war ; remettre l'option initiale.
- **Attendu** : `off` : uniquement des joueurs du roster 4642 et des alliés (**pas** Fraude ni Kuru) ; `on` : les joueurs du roster 4217 sont aussi proposés (Fraude, Kuru). Dans les deux cas, aucun joueur déjà dans la war ; aucun entrant grisé (pas d'autre war en cours).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.17 — Remplacement : entrant engagé dans une autre war  📱🔥🎯 `#444`
- **Prérequis** : **E-Multi** (équipe 2601, rosters 4642 et 4217) ; `currentWars/4642` et `currentWars/4217` = `null`.
- **Étapes** : 1. Session `E-Multi` 20230 Fraude : créer une war (roster 4217) ; relever son id `W`. 2. `adb shell pm clear fr.harmoniamk.statsmkworld` ; session 28695 Sheidow : créer une war (roster 4642) sans Joubak (45). 3. `PATCH <RTDB>/users/2601/45.json` avec `{"currentWar":"W"}`. 4. « Plus d'actions » › « Remplacement » ; dump + capture → `engage` ; appuyer sur Joubak. 5. `DELETE <RTDB>/currentWars/4217.json` sans quitter l'écran ; dump → `libre`. 6. Annuler la war ; réimporter `/users/2601`.
- **Attendu** : `engage` : Joubak est listé, grisé et `enabled=false` / non cliquable (aucune coche après l'appui) ; « Remplacer » ne le prend pas. `libre` : Joubak est sélectionnable.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.18 — Pénalité sur notre équipe absente de la base locale  📱🎯 `#488`
- **Étapes** : 1. War en cours, équipe absente du cache. 2. « Plus d'actions » › « Pénalités ». 3. Colonne « Équipe inconnue » › −10 › « Valider » ; rouvrir « Pénalités ».
- **Attendu** : la colonne de notre équipe reste proposée, titrée « Équipe inconnue » ; la pénalité est déduite de notre score et listée sous « Pénalités saisies » au nom « Équipe inconnue ».
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : cache d'équipe à vider
- [ ] OK [ ] KO

### CT-10.19 — Retrait d'une pénalité par le créateur  📱🔥 `#488`
- **Étapes** : 1. War créée par l'assistant (« Dash Team »), `SC(1,3,5,8,10,12)`. 2. « Plus d'actions » › « Pénalités » › −15 dans notre colonne › « Valider » ; idem −10 dans la colonne « Dash Team ». 3. Rouvrir « Pénalités » ; dump → `avant`. 4. « Retirer » sur la ligne « -15 » ; dump → `apres` ; `GET currentWars/3931.json`. 5. Retour à la war en cours ; dump.
- **Attendu** : `avant` : « Pénalités saisies » avec deux lignes (écusson, équipe, -15 / -10) ; `apres` : écran Actions toujours ouvert, sans confirmation, seule la ligne -10 reste ; RTDB : une seule pénalité (10) ; war en cours : score nous **42**, adversaire **30**, écart **+12**.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.20 — Pénalités identiques retirées une à une  📱🔥🎯 `#488`
- **Étapes** : 1. War créée par l'assistant, 0 course. 2. Deux fois : « Pénalités » › −10 dans notre colonne › « Valider ». 3. Rouvrir « Pénalités » ; « Retirer » sur la première ligne ; dump ; `GET currentWars/3931.json`. 4. « Retirer » sur la ligne restante ; dump ; `GET`.
- **Attendu** : après 3 : une ligne « -10 » reste, une pénalité en RTDB, score nous **-10** ; après 4 : la section « Pénalités saisies » disparaît, aucune pénalité en RTDB, score nous **0**.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.21 — Pas de retrait pour un non-créateur  📱🎯 `#488`
- **Étapes** : 1. War en cours avec une pénalité, créée par un autre membre du roster. 2. Ouvrir la bannière ; dump.
- **Attendu** : la pénalité est déduite du score ; ni « Plus d'actions » ni « Retirer » ne sont proposés.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : deux comptes du même roster
- [ ] OK [ ] KO

### CT-10.22 — Remplacement pendant la restauration de la composition  📱🔥🎯 `#534`
- **Étapes** : 1. War en cours ; réseau lent. 2. Ouvrir la war en cours puis, sans attendre la fin du chargement, « Plus d'actions » › « Remplacement » › valider. 3. Attendre 30 s ; revenir à la war en cours ; dump ; `GET users`. 4. Mode avion ; rouvrir la war en cours ; dump.
- **Attendu** : la composition affichée et `users/` portent l'entrant ; le sortant n'est pas réengagé, y compris hors ligne.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console`, `N-Avion` · **Grappe** : `G-WAR` · **Raison** : action à placer pendant la lecture réseau
- [ ] OK [ ] KO

---

## 11. Saisie et édition d'une course

> **Périmètre** : Choix du circuit, positions, éclairs (max 3 par circuit), résumé, confirmation, édition après coup et navigation de retour. Sauf mention, session `C-Leader` Larii (18595, équipe 874, roster 3931), war créée par l'assistant (CT-8.5) ou war de test (Profil › Debug › « Créer une war de test »), écran « WAR EN COURS » ; saisie `SC(p1,…,p6)` : cf. en-tête du pôle 10 (résumé : éclairs par joueur « − » / « + », affichés « ×n » ; « Confirmer » ; l'éclair est nommé « shock » dans l'app) ; édition : tuile « Course n » › « Éditer la course ». Lecture RTDB : `GET <URL RTDB stats-mkworld-debug>/currentWars/3931.json`. Chaque lecture = un `uiautomator dump`.

### CT-11.1 — Choix du circuit : recherche  📱 `#270` `#305` `#521`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, N courses) ; bannière ; « Course suivante » ; dump → `tout`. 2. Taper « choco » dans « Rechercher un circuit… » ; dump → `a`. 3. Effacer ; taper « rDKP » ; dump → `b`. 4. Effacer ; taper « zzzzqx » ; dump → `c`. 5. Effacer ; dump → `d`.
- **Attendu** : `a` contient « Île Choco 1 » et « Île Choco 2 » et aucun circuit sans « choco » ; `b` contient au moins une cellule dont le tag est « rDKP » (filtrage par tag) ; `c` contient « Aucun résultat » (message sous le champ) et aucune cellule de circuit ; `d` = `tout` (liste complète : **48** circuits en additionnant les dumps défilés).
- **Constat recette 20/12** : KO. Aucun message lorsque la recherche ne donne rien.
- **Note #270** : message « Aucun résultat » sous le champ quand la liste est vide.
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.2 — Choix du circuit : affichage  📱 `#294` `#305`
- **Étapes** : 1. Session `C-Leader`, créer une war (adversaire « Dash Team », 6 joueurs). 2. Appuyer sur « Course suivante » ; attendre l'écran de choix du circuit. 3. Dump UI. 4. Faire défiler la grille jusqu'en bas, un dump par écran. 5. Capture à chaque écran.
- **Attendu** : 48 circuits au total sur l'ensemble des dumps ; chaque cellule contient un nom et un tag (texte distinct) ; en capture : image présente et tag en italique sous le nom, aucune image cassée ou vide (verdict visuel).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : images et italique non visibles dans le dump : jugés sur captures ; comptage des circuits et textes assertés dans le dump
- [ ] OK [ ] KO

### CT-11.3 — Positions : verrouillage des places prises  📱 `#305`
- **Étapes** : 1. War créée par l'assistant ; « Course suivante » › « Circuit Mario 1 » ; dump → `j1` (« Joueur 1 / 6 »). 2. Appuyer sur la place 1 ; dump → `j2` (« Joueur 2 / 6 »). 3. Appuyer sur la place 5 ; dump → `j3`.
- **Attendu** : `j1` : les 12 places 1 à 12 sont cliquables (`enabled=true`) ; `j2` : la place **1** est absente du dump, 2 à 12 cliquables ; `j3` : places **1 et 5** absentes du dump, les 10 autres disponibles.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.4 — Positions : retour = annulation de la dernière  📱🎯 `#305`
- **Étapes** : 1. War créée par l'assistant ; « Course suivante » › « Circuit Mario 1 » ; attribuer les places 1, 2, 3 aux 3 premiers joueurs ; dump → `p3` (« Joueur 4 / 6 »). 2. `KEYCODE_BACK` ; dump → `b1`. 3. Appuyer sur ← de l'en-tête ; dump → `b2`. 4. `KEYCODE_BACK` ; dump → `b3`. 5. `KEYCODE_BACK` ; dump → `b4`.
- **Attendu** : `b1` : « Joueur 3 / 6 », place 3 de nouveau disponible, places 1 et 2 verrouillées ; `b2` : « Joueur 2 / 6 », place 2 libérée ; `b3` : « Joueur 1 / 6 », place 1 libérée ; `b4` : l'étape « Circuit » (grille des circuits) ; la war reste « WAR EN COURS » avec 0 course ajoutée.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.5 — Résumé : score de la course  📱 `#294` `#305` `#535`
- **Étapes** : 1. Session `C-Leader`, war en cours (6 joueurs). 2. Course suivante › choisir un circuit. 3. Attribuer les positions 1, 2, 3, 4, 5, 6 aux 6 joueurs de l'équipe. 4. Atteindre l'écran Résumé de la course ; dump UI.
- **Attendu** : le dump contient le score **61** pour nous, **21** pour l'adversaire (82 − 61) et l'écart **+40** (61 − 21) ; après validation, la cellule de la course porte « 61-21 » et un écart de la même teinte verte que le résumé.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.6 — Résumé : éclairs + / −  📱🎯 `#175` `#305` `#341` `#449`
- **Étapes** : 1. War créée par l'assistant ; `SC` jusqu'au résumé avec positions (1,3,5,8,10,12) ; appuyer 3 fois sur « + » du 1ᵉʳ joueur ; dump → `plus`. 2. Appuyer 3 fois sur « − » ; dump → `zero`. 3. Appuyer une 4ᵉ fois sur « − » ; dump → `plancher`. 4. Appuyer 2 fois sur « + » ; « Confirmer » ; `GET currentWars/3931.json`.
- **Attendu** : `plus` : « ×3 » pour ce joueur et son « + » désactivé (`enabled=false`) ; `zero` et `plancher` : « ×0 » pour ce joueur et son « − » désactivé ; `plancher` = `zero` (jamais négatif) ; RTDB : la course enregistrée porte **2** éclairs pour ce joueur (valeur de la dernière étape, écrite à la confirmation).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.7 — Confirmation : double appui  📱🎯 `#305` `#435` `#452`
- **Étapes** : 1. War créée par l'assistant (« 12 courses restantes ») ; `SC` jusqu'au résumé (1,3,5,8,10,12). 2. `adb shell "input tap X Y & input tap X Y"` sur « Confirmer » (X Y lus dans le dump) ; attendre 5 s ; dump ; `GET currentWars/3931.json`.
- **Attendu** : le dump contient « 11 courses restantes » et « Courses jouées · 1 » ; RTDB : **une seule** course.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.8 — Nombre de courses restantes  📱 `#305` `#452`
- **Étapes** : 1. War créée par l'assistant. 2. Saisir 12 fois `SC(1,3,5,8,10,12)` ; après chaque « Confirmer », dump de la carte de score.
- **Attendu** : le compteur affiche « 11 courses restantes », « 10 courses restantes », … « 1 course restante », puis « 0 course restante » (12 → 11 → … → 0) ; tant que n < 12 le dump contient « Course suivante » ; à 0, il contient « Valider la war » et **ne contient plus** « Course suivante ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.9 — Même circuit deux fois (repick)  📱🎯 `#305`
- **Étapes** : 1. War créée par l'assistant. 2. `SC(1,3,5,8,10,12)` sur « Circuit Mario 1 » ; dump. 3. `SC(1,3,5,8,10,12)` de nouveau sur « Circuit Mario 1 » (même circuit) ; dump → `repick`.
- **Attendu** : la 2ᵉ course est acceptée (aucun blocage ni message) ; `repick` contient « Courses jouées · 2 » avec « Circuit Mario 1 » dans les deux tuiles. Selon les règles de la communauté, un **repick** est sanctionné de **20 points** de pénalité pour l'équipe qui a voté le circuit : la pénalité se saisit manuellement (CT-10.5) ; le comptage de deux occurrences dans les stats : CT-25.34.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.10 — 13ᵉ course impossible  📱🎯 `#305` `#452`
- **Étapes** : 1. Debug › « Créer une war de test » (terminée, 12 courses, non validée) ; bannière ; dump.
- **Attendu** : le dump contient « 0 course restante » et « Valider la war » ; il **ne contient pas** « Course suivante » (aucune 13ᵉ course saisissable).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.11 — Process tué pendant la saisie  📱🎯 `#305`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, N courses) ; `GET currentWars/3931.json` → `avant`. 2. « Course suivante » › « Circuit Mario 1 » ; attribuer 3 places. 3. `adb shell am force-stop fr.harmoniamk.statsmkworld`. 4. `monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1` ; attendre « Momentum » ; appuyer sur la bannière « En direct » ; dump ; `GET currentWars/3931.json`.
- **Attendu** : le dump contient « WAR EN COURS » et « Courses jouées · N » ; RTDB : les **N** courses confirmées sont identiques à `avant` ; la course commencée n'existe pas (ni en RTDB ni à l'écran) ; la war n'est pas corrompue.
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.12 — Saisie hors-ligne  📱🎯 `#305`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, N courses) ; bannière. 2. Mode avion on ; attendre 3 s. 3. `SC(1,3,5,8,10,12)` ; dump → `off` ; `GET currentWars/3931.json` → `r0`. 4. Mode avion off ; attendre 30 s ; `GET currentWars/3931.json` → `r1`.
- **Attendu** : `off` contient « Courses jouées · N+1 » (visible localement) ; `r0` : N courses (pas encore envoyée) ; `r1` : **N+1** courses, numérotées 1 à N+1, la dernière une seule fois (sans doublon) ; la vérification sur A2 est facultative.
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `N-Avion`, `X-Locale`, `Console` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-11.14 — Éclairs ramenés à 0 : aucun `Shock` écrit  📱🔥 `#175` `#305`
- **Étapes** : 1. War créée par l'assistant ; `SC` jusqu'au résumé (1,3,5,8,10,12). 2. Pour le 1ᵉʳ joueur : « + » puis « − » (compteur à 0). 3. « Confirmer ». 4. `GET currentWars/3931.json` ; examiner la course 1.
- **Attendu** : la course 1 ne contient **aucun** `Shock` pour ce joueur ; le champ `shocks` est **absent** de la course (aucun compteur > 0).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.15 — Stats d'éclairs identiques AddTrack / EditTrack  📱 `#175` `#305`
- **Étapes** : 1. War créée par l'assistant. 2. Course A : `SC` jusqu'au résumé ; joueur 1 « + » « + » « − », joueur 2 « + » ; « Confirmer ». 3. Course B : `SC` jusqu'au résumé **sans** éclair ; « Confirmer » ; ouvrir « Course 2 » › « Éditer la course » › joueur 1 « + », joueur 2 « + » ; confirmer. 4. Dump de « Course 1 » et de « Course 2 » ; dump de la carte de score.
- **Attendu** : « Course 1 » et « Course 2 » contiennent chacune « ×1 » pour deux joueurs (mêmes éclairs) ; la carte de score affiche « 4 shocks » ; les stats d'éclairs de la war (détail de war après validation) sont identiques pour A et B.
- **Note** : « ×1 » est le comportement actuel du détail de course ; la règle d'affichage attend l'icône seule pour un éclair (attendu à adapter avec la correction).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.16 — Éditer une course : circuit, position, éclairs  📱 `#305` `#452`
- **Étapes** : 1. War créée par l'assistant ; `SC(1,3,5,8,10,12)` sur « Circuit Mario 1 » ; dump → `avant` (score 42 – 40). 2. Ouvrir la 1ʳᵉ tuile › « Éditer la course ». 3. Changer le circuit pour « Île Choco 1 ». 4. Positions : donner au 6ᵉ joueur la place 2 (au lieu de 12) ; ajouter 1 shock au 1ᵉʳ joueur. 5. « Confirmer » ; dump → `apres` ; ouvrir la 1ʳᵉ tuile.
- **Attendu** : `apres` : circuit « Île Choco 1 » ; score de la course **53 – 29** (42 − 1 + 12 ; 82 − 53), écart **+24** ; carte de score de la war identique (53 – 29) ; « 1 shock » ; les places des 6 joueurs sont deux à deux distinctes.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.17 — Éditer : places en double impossibles  📱🎯 `#305`
- **Étapes** : 1. War avec une course `SC(1,3,5,8,10,12)` ; « Course 1 » › « Éditer la course ». 2. Avec « − », amener le 2ᵉ joueur à la place 1 (déjà prise par le 1ᵉʳ) ; dump → `essai`. 3. Rétablir des places distinctes et différentes de l'origine ; « Confirmer » ; ouvrir « Course 1 » ; dump → `final`.
- **Attendu** : `essai` : le doublon est permis à l'écran et « Confirmer » est `enabled=false` ; `final` : 6 places **toutes distinctes**.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.18 — Édition après remplacement : joueur sorti conservé  📱 `#176` `#305`
- **Étapes** : 1. War créée par l'assistant ; `SC(1,3,5,8,10,12)` deux fois. 2. « Plus d'actions » › « Remplacement » : « Joueur sortant » = Larii, « Joueur entrant » = Louloutre › « Remplacer ». 3. « Course 1 » › « Éditer la course » ; dump → `ouv`. 4. Relever l'état du bouton « Confirmer » sans rien modifier ; `GET currentWars/3931.json`.
- **Attendu** : `ouv` : Larii (sorti) figure avec sa position, Louloutre **absent** ; après 4 : « Confirmer » est grisé (`enabled=false`) ; la course 1 contient **6 positions**, score hôte inchangé (42), RTDB complète.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.19 — Édition course postérieure au remplacement  📱 `#176` `#305`
- **Étapes** : 1. Suite de CT-11.18 : `SC(1,3,5,8,10,12)` (course 3, avec Louloutre) ; « Course 3 » › « Éditer la course » ; dump.
- **Attendu** : le dump contient « Louloutre » (remplaçant) et **pas** « Larii » (sorti).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.20 — Joueur sorti absent de Room : éditable  📱 `#231` `#256` `#305`
- **Prérequis** : joueur sorti **absent de Room** (titulaire sorti supprimé de Room via Debug).
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, remplacement : un titulaire sort) ; supprimer ce joueur de Room (outil Debug « Supprimer un joueur de Room ») ; relancer l'app. 2. Bannière › « Course 1 » › « Éditer la course » ; dump + capture. 3. Appuyer sur « + » de position et « + » d'éclair du joueur sorti ; dump.
- **Attendu** : les boutons **réagissent** (la position / « ×1 » change dans le dump) ; la ligne du joueur sorti affiche un **nom** non vide (nom de repli lisible si besoin) ; sa position est conservée ; tous les joueurs passés et présents de la war sont présents dans Room (restaurés à l'ouverture de la war, #256). **Verdict humain sur capture** : nom lisible, pas de ligne vide.
- **Constat recette 20/12** : KO. Le score du joueur sorti reste affiché dans la war en cours mais pas son nom ; il n'apparaît plus dans l'édition des positions/éclairs des circuits joués. Retour à la normale après un refresh manuel.
- **Note #256** : l'ouverture de la war en cours restaure en Room les joueurs référencés par ses courses (sans refresh manuel).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR` · **Raison** : le nom de repli est jugé sur capture
- [ ] OK [ ] KO

### CT-11.21 — Validation d'une course 12p sans perte  📱 `#231` `#176` `#305`
- **Étapes** : 1. War créée par l'assistant ; `SC(1,3,5,8,10,12)` ; « Course 1 » › « Éditer la course » ; dump ; retour sans modifier. 2. `GET currentWars/3931.json` ; dump de « Course 1 ».
- **Attendu** : sans modification, « Confirmer » est grisé ; la course 1 contient toujours les **6** positions 1, 3, 5, 8, 10, 12 (aucune perdue) ; score 42 – 40 inchangé.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.22 — Score hôte recalculé  📱 `#182` `#305`
- **Étapes** : 1. War créée par l'assistant ; pénalité −15 sur nous (pôle 10) ; `SC(1,3,5,8,10,12)` ; dump → `avant` (score nous 27). 2. « Course 1 » › « Éditer la course » › donner au 6ᵉ joueur la place 2 ; « Confirmer » ; dump → `apres` ; `GET currentWars/3931.json`.
- **Attendu** : `apres` : score nous **38** (53 − 15, la pénalité déduite **une seule** fois) ; RTDB : le score hôte vaut **53** (brut) et la pénalité 15.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.23 — EditTrack : recherche de circuit sans résultat  📱 `#187` `#305` `#535`
- **Étapes** : 1. War avec 1 course ; « Course 1 » › « Éditer la course » ; onglet « Circuit » (affiché d'emblée) ; taper « zzzzqx » dans la recherche ; dump → `fr`. 2. `--locales en` ; même parcours ; dump → `en` ; `--locales fr`.
- **Attendu** : `fr` : champ de recherche visible, message « Aucun résultat », aucun `ProgressBar` ; `en` : « No results found », champ visible, aucun `ProgressBar`.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.24 — EditTrack : champ et grille synchronisés  📱 `#187` `#305`
- **Étapes** : 1. Dans l'onglet « Circuit » de l'édition, taper « zzzzqx » ; dump. 2. Effacer le champ ; dump → `efface`. 3. Taper « choco » ; dump → `choco`. 4. Appuyer sur « Île Choco 1 » ; dump ; quitter l'édition puis la rouvrir ; dump → `rouvert`.
- **Attendu** : `efface` : les circuits réapparaissent (grille complète, 48 circuits) ; `choco` : « Île Choco 1 » et « Île Choco 2 » ; après sélection : le circuit de la course est « Île Choco 1 » ; `rouvert` : **champ vide** et grille **complète**.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.25 — Cellules de course : shocks  📱 `#197` `#305`
- **Étapes** : 1. War créée par l'assistant ; saisir 3 courses `SC(1,3,5,8,10,12)` avec respectivement 1, 2 puis 3 éclairs (« + ») au 1ᵉʳ joueur. 2. Dump + capture de la grille « Courses jouées · 3 ».
- **Attendu** : le dump ne contient **aucun** « ×n » dans les 3 premières tuiles (la limite de 3 est par joueur ; au-delà de 3 sur une course, la tuile affiche « ×n ») ; la carte de score affiche « 6 shocks ». 3. Saisir une 4ᵉ course avec 2 éclairs à deux joueurs (4 au total) ; dump : la tuile affiche une icône et « ×4 ». **Verdict humain sur capture** : 1, 2 puis 3 icônes d'éclair par tuile, sans rognage.
- **Remarque** : Le cas « 6+ éclairs » a été retiré : impossible en jeu.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR` · **Raison** : nombre d'icônes jugé sur capture ; absence de compteur et total assertés
- [ ] OK [ ] KO

### CT-11.26 — Cellules de course : hauteur constante  📱 `#197` `#305`
- **Étapes** : 1. Wars › war n° 129 ; défiler jusqu'à « Courses jouées » ; dump → `a`. 2. Wars › war n° 151 (09/12/2025, 6 éclairs) ; même défilement ; dump → `b`. 3. War en cours de test avec courses variées ; dump → `c`.
- **Attendu** : dans `a`, `b` et `c`, toutes les tuiles de course (`MKTrackCell`) ont la **même hauteur** (`bounds`), avec ou sans éclair, noms de circuits courts ou longs.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.27 — Navigation : retour à l'Accueil depuis Actions  📱 `#198` `#305`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée) ; bannière › « Plus d'actions » › « Annuler la war » › « Supprimer la war » ; dump → `accueil`. 2. `KEYCODE_BACK` ; attendre 2 s ; `dumpsys window | grep mCurrentFocus`.
- **Attendu** : `accueil` contient « Momentum » (Accueil) ; après 2 : le focus n'est plus `fr.harmoniamk.statsmkworld` (un seul `Home` dans la pile : ← ne rouvre ni Actions ni la war en cours).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.28 — Navigation : validation d'une course modifiée  📱 `#198` `#305`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, N courses) ; bannière › « Course 2 » › « Éditer la course » › changer une position › « Confirmer » ; dump → `retour`. 2. `KEYCODE_BACK` ; dump → `b1`.
- **Attendu** : `retour` : « WAR EN COURS » (instance existante de la war) ; `b1` : l'Accueil (« Momentum »), **ni** l'écran d'édition **ni** « COURSE ».
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.29 — Navigation : modifications enchaînées  📱 `#198` `#305`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée, N courses) ; bannière. 2. Pour les courses 1, 2, 3 : « Course n » › « Éditer la course » › changer une position › « Confirmer ». 3. `KEYCODE_BACK` ; dump → `b1`. 4. `KEYCODE_BACK` ; `dumpsys window | grep mCurrentFocus`.
- **Attendu** : `b1` : l'Accueil directement (un seul retour suffit, la pile n'a pas grossi) ; après 4 : l'app est quittée.
- **War de test** : le nombre de courses d'une war de test non terminée est tiré au hasard (3 à 9) et ne se choisit pas : relever N après création.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.30 — Saisie : arrière-plan après 3 positions  📱🎯 `#435`
- **Étapes** : 1. « Course suivante », circuit, 3 positions. 2. Arrière-plan 10 s, retour. 3. Terminer la saisie ; au Résumé, ajouter un éclair ; arrière-plan 10 s, retour ; « Confirmer ».
- **Attendu** : la saisie reprend au 4ᵉ joueur et la course enregistrée porte 6 joueurs distincts ; l'étape Résumé et les éclairs sont conservés après le second retour.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.31 — Saisie : double appui sur une place  📱🎯 `#435`
- **Étapes** : 1. À l'étape Positions, double appui rapide sur une place. 2. Recommencer sur la dernière place.
- **Attendu** : une place par joueur, aucun doublon ni joueur sauté.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.32 — Recherche de circuit sans accent  📱 `#448`
- **Étapes** : 1. « Course suivante » ; taper « ile choco ».
- **Attendu** : « Île Choco 1 » et « Île Choco 2 » sont listés.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.33 — Édition et pénalité conservées en arrière-plan  📱🎯 `#441`
- **Étapes** : 1. Éditer une course, changer une position ; arrière-plan 10 s ; retour. 2. Sélectionner une pénalité sans valider ; même séquence.
- **Attendu** : la modification et la sélection sont conservées.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.35 — Édition d'une course : joueur absent de la base locale  📱🔥🎯 `#448`
- **Étapes** : 1. Sur la base de test, dans la war en cours (au moins une course validée), remplacer le `playerId` d'une position de la course 1 par `999999999` ; « Rafraîchir les données ». 2. Tuile « Course 1 » › « Éditer la course », onglet des positions ; dump. 3. Restaurer la valeur.
- **Attendu** : la ligne de la position modifiée est nommée « Joueur inconnu », sans l'id brut.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `W-EnCours`, `Console` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.36 — « Précédent » à l'étape Positions  📱
- **Étapes** : 1. Saisir 3 positions. 2. « Précédent » (puis, sur une nouvelle saisie, clic sur le stepper).
- **Attendu** : retour à l'étape Circuit et toute la saisie des positions est effacée.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-11.37 — Retour du Résumé vers les Positions  📱🎯
- **Étapes** : 1. Au Résumé, ajouter un éclair. 2. Revenir aux Positions.
- **Attendu** : éclairs et score sont remis à zéro.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-11.38 — Joueur à plusieurs pseudos à l'étape Positions  📱🎯  `#520`
- **Étapes** : 1. Saisie avec un joueur « A / B » dans la line-up.
- **Attendu** : seul le premier pseudo est affiché.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : joueur au pseudo concaténé requis
- [ ] OK [ ] KO

### CT-11.39 — Moins de 6 joueurs engagés en base locale  📱🎯  `#520`
- **Étapes** : 1. War en cours avec 5 joueurs engagés en Room. 2. Saisir une course.
- **Attendu** : l'étape Positions affiche « Line-up incomplète : 6 joueurs requis. Actualise tes données depuis ton profil. » ; aucune course ne peut être enregistrée.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : état de base à préparer
- [ ] OK [ ] KO

### CT-11.40 — Recherche après mort du process  📱🎯  `#520`
- **Étapes** : 1. Saisir une recherche (saisie de course, édition, création de war). 2. `am kill` en arrière-plan, rouvrir depuis les récents.
- **Attendu** : champ et liste sont cohérents (liste filtrée par le champ affiché).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-11.41 — Double appui sur « Confirmer » en édition  📱🎯  `#520`
- **Étapes** : 1. Éditer une course. 2. Double appui rapide sur « Confirmer ». 3. Lire la course.
- **Attendu** : la course garde ses 6 positions et ses éclairs.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console` · **Grappe** : `G-WAR` · **Raison** : fenêtre très courte
- [ ] OK [ ] KO

### CT-11.42 — « Course suivante » avant la fin de la restauration des joueurs  📱🎯
- **Étapes** : 1. War en cours ; `pm clear`, réseau lent ; reconnecter la session du créateur. 2. Dès l'affichage de la war, « Course suivante » ; choisir un circuit ; attendre 30 s sans quitter l'écran.
- **Attendu** : la line-up se complète seule : 6 joueurs, sans message « Line-up incomplète » persistant.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-RESEAU` · **Raison** : fenêtre de restauration à provoquer
- [ ] OK [ ] KO

### CT-11.43 — Édition : circuit choisi avant l'affichage des positions  📱🎯  `#534`
- **Étapes** : 1. War en cours avec une course ; ouvrir la course › « Éditer la course » et appuyer aussitôt sur un circuit. 2. Dump.
- **Attendu** : l'appui précédant l'affichage des positions est ignoré ; les positions de la course s'affichent, puis un nouvel appui change le circuit sans les perdre.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : appui à placer avant le chargement
- [ ] OK [ ] KO

### CT-11.44 — Line-up complétée pendant que la saisie est ouverte  📱🔥🎯 `#534`
- **Étapes** : 1. War en cours avec 5 joueurs engagés en base locale ; « Course suivante », choisir un circuit (« Line-up incomplète »). 2. Sans quitter l'écran, faire arriver le 6e en Room (synchro). 3. Dump ; saisir les 6 positions.
- **Attendu** : le 6e joueur apparaît sans rouvrir l'écran ; chaque joueur se voit demander sa position une seule fois.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console` · **Grappe** : `G-WAR` · **Raison** : synchro à déclencher écran ouvert
- [ ] OK [ ] KO

### CT-11.45 — Édition : course disparue à la confirmation  📱🔥🎯 `#534`
- **Étapes** : 1. Ouvrir « Éditer la course ». 2. Sans quitter l'écran d'édition, annuler la war sur un second appareil du créateur ; attendre 10 s. 3. « Confirmer ».
- **Attendu** : toast « Cette course n'existe plus » ; aucune écriture.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : second appareil requis
- [ ] OK [ ] KO

### CT-11.46 — Saisie : war terminée sur un second appareil avant « Confirmer »  📱🔥🎯

- **Étapes** : 1. « Course suivante » ; saisir jusqu'au résumé. 2. Sur un second appareil du créateur, annuler la war (puis, second passage, la valider) ; attendre 10 s. 3. « Confirmer » ; `GET currentWars/<roster>`.
- **Attendu** : aucune écriture : la war ne réapparaît pas dans `currentWars/` (KO attendu : elle est réécrite depuis l'écran de saisie).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader`, `W-EnCours`, `Console` · **Grappe** : `G-WAR` · **Raison** : second appareil requis
- [ ] OK [ ] KO

### CT-11.47 — Saisie : joueur remplacé après sa position  📱🔥🎯

- **Étapes** : 1. « Course suivante » ; choisir un circuit ; saisir la position du joueur 1. 2. Sur un second appareil du créateur, remplacer ce joueur ; attendre 10 s. 3. Terminer la saisie ; « Confirmer » ; `GET currentWars/<roster>`.
- **Attendu** : la course ne contient que les positions des 6 joueurs en ligne, pas celle du sorti (KO attendu : sa position est conservée).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader`, `W-EnCours`, `Console` · **Grappe** : `G-WAR` · **Raison** : second appareil requis
- [ ] OK [ ] KO

---

## 12. Validation d'une war et scores (12p)

> **Périmètre** : Résultat victoire / défaite / nul, scores nets, validation, date de la war et libération de l'état. Le 24p est traité à part. Sauf mention, session `C-Leader` Larii (18595, équipe 874, roster 3931), onglet Accueil › bannière « En direct » › « WAR EN COURS » ; war de test par Profil › Debug › « Créer une war de test » ; saisie `SC(p1,…,p6)` : cf. en-tête du pôle 10 ; bouton « Valider la war » (visible après la 12ᵉ course ; l'appui valide directement). Nombre de wars de l'équipe 874 : `GET <URL RTDB stats-mkworld-debug>/wars/3931.json?shallow=true` (440 au départ). Chaque lecture = un `uiautomator dump`.

### CT-12.1 — War 12p : validation  📱 `#182` `#306`
- **Étapes** : 1. Debug › « Créer une war de test » (terminée, victoire, 1 pénalité de 10 sur nous) ; ouvrir la bannière ; dump → `avant` (relever le score net nous `Sn`, adverse `Sa`, pénalité 10). 2. Appuyer sur « Valider la war » ; l'app revient à l'Accueil ; ouvrir la war depuis Wars ; dump → `apres`. 3. Wars ; dump de la 1ʳᵉ cellule.
- **Attendu** : `apres` : score nous = `Sn` (brut − 10, **une seule** déduction), adversaire `Sa`, pénalité nous 10 ; résultat « Victoire » si `Sn − Sa > 0` ; la cellule de la liste affiche les mêmes scores et le même écart.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-12.2 — Victoire 12p  📱 `#294` `#306`
- **Étapes** : 1. Session `C-Leader`, créer une war (« Dash Team », 6 joueurs). 2. Saisir 12 courses, les 6 joueurs de l'équipe aux positions 1, 3, 5, 8, 10, 12 (42 points par course, brut 504). 3. Appuyer sur « Valider la war » ; l'app revient à l'Accueil ; ouvrir la war depuis Wars. 4. Dump UI.
- **Attendu** : le bouton « Valider la war » est présent après la course 12 ; le dump du détail contient **504 – 480**, écart **+24** (= 2 × 504 − 984) et le résultat « Victoire » ; l'Accueil (dump) affiche la même Victoire.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-12.3 — Défaite 12p  📱 `#306`
- **Étapes** : 1. Wars › « + » › « Dash Team » › 6 joueurs › « Démarrer la war ». 2. Saisir 12 fois `SC(2,4,6,7,9,11)` (40 pts par course, brut 480). 3. « Valider la war » ; ouvrir la war depuis Wars (la validation ramène à l'Accueil) ; dump du détail → `d`. 4. Wars › « Défaites » ; dump + capture.
- **Attendu** : `d` : **480 – 504**, écart **-24** (2 × 480 − 984), résultat « Défaite » ; la war est dans la liste « Défaites » et absente de « Victoires ». **Verdict humain sur capture** : écart affiché en rouge.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR` · **Raison** : couleur de l'écart jugée sur capture ; scores et résultat assertables
- [ ] OK [ ] KO

### CT-12.4 — Nul exact 12p  📱🎯 `#306`
- **Étapes** : 1. Sans saisie (`D-Fixtures`) : la war du 18/12/2026 11:00 contre Butiteam (6×`SC(1,3,5,8,10,12)` + 6×`SC(2,4,6,7,9,11)`) est déjà importée. 2. Wars › tuile de cette war : dump du détail → `d`. 3. Wars › « Nuls » ; dump. 4. Accueil, « Équipe », saison 4 ; dump + capture.
- **Attendu** : `d` : **492 – 492**, écart **0**, résultat « Nul » ; la war est dans « Nuls » ; le bilan de la saison 4 est **58-1-51** (110 wars avec les 5 fixtures ; le nul est compté dans le total, pas dans les victoires) ; winrate = 58 / 110. **Verdict humain sur capture** : pastille blanche dans Momentum.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `D-Fixtures`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-FIXTURES` · **Raison** : couleur de la pastille jugée sur capture ; scores, bilan et filtre assertables
- [ ] OK [ ] KO

### CT-12.5 — Validation hors-ligne  📱🎯 `#260` `#306`
- **Étapes** : 1. Debug › « Créer une war de test » (terminée) ; ouvrir la bannière. 2. `GET …/wars/3931.json?shallow=true` → `n0` (440 clés). 3. Mode avion on ; attendre 3 s. 4. « Valider la war » ; attendre 5 s ; dump → `off`. 5. Wars ; dump. 6. `GET …/wars/3931.json?shallow=true` (depuis l'hôte) → `n1`. 7. Mode avion off ; attendre 30 s ; `GET …/wars/3931.json?shallow=true` → `n2`.
- **Attendu** : `off` : l'app est revenue à l'Accueil (pas de « WAR EN COURS » ni « En direct ») ; après 5 : la war est dans l'historique ; `n1` = `n0` (rien envoyé hors-ligne) ; `n2` = `n0` + 1 (envoyée **une seule fois** au retour du réseau).
- **Constat recette 20/12** : KO. Au clic hors-ligne il ne se passe rien ; au retour du réseau la validation s'effectue sans prévenir. Comportement cible : valider en local, rediriger vers l'Accueil, synchroniser plus tard.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-12.6 — Validation : double appui  📱🎯 `#306`
- **Étapes** : 1. Debug › « Créer une war de test » (terminée) ; ouvrir la bannière ; `GET …/wars/3931.json?shallow=true` → `n0`. 2. `adb shell "input tap X Y & input tap X Y"` sur « Valider la war » (X Y lus dans le dump). 3. Attendre 10 s ; `GET …/wars/3931.json?shallow=true` → `n1` ; Wars ; dump.
- **Attendu** : `n1` = `n0` + 1 ; la liste contient **une seule** cellule pour l'adversaire de la war de test à la date du jour.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-12.7 — Après validation : état libéré  📱 `#306`
- **Étapes** : 1. Debug › « Créer une war de test » (terminée) ; « Valider la war ». 2. Accueil ; dump. 3. Wars ; dump. 4. Ouvrir la war validée › « Course 1 » ; dump.
- **Attendu** : après 2 : ni « En direct » ni « WAR EN COURS » ; après 3 : le bouton « + » est présent (rôle Leader) ; après 4 : le dump ne contient **pas** « Éditer la course ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-12.8 — Validation impossible avant 12 courses  📱🎯 `#306` `#452`
- **Étapes** : 1. Wars › « + » › « Dash Team » › 6 joueurs › « Démarrer la war » ; dump → `c0`. 2. `SC(1,3,5,8,10,12)` ; répéter jusqu'à 8 courses ; dump → `c8`. 3. Jusqu'à 11 courses ; dump → `c11`. 4. 12ᵉ course ; dump → `c12`.
- **Attendu** : `c0`, `c8`, `c11` ne contiennent **pas** « Valider la war » (ils contiennent « Course suivante » ; « 12 courses restantes », « 4 courses restantes », « 1 course restante ») ; `c12` contient « Valider la war » et plus « Course suivante ». Aucune war de 0 course ne peut être validée : `Valider la war` n'apparaît jamais dans `c0`.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-12.9 — Date de la war : date de création  📱🎯 `#306`
- **Étapes** : 1. `adb root` ; désactiver l'heure auto (`settings put global auto_time 0`) ; fuseau Europe/Paris ; heure = J 23:50. 2. Debug › « Créer une war de test » (terminée). 3. Heure = J+1 00:10 ; relancer l'app. 4. « Valider la war ». 5. Wars ; ouvrir la war ; dump (date) → `d`. 6. Wars › « Voir par période » › « Du » = J, « Au » = J › « Appliquer » ; dump. 7. Restaurer l'heure automatique.
- **Attendu** : `d` : date = **J** (jamais J+1) dans la liste (cellule), le détail et la période ; la période « J → J » contient la war. La date du tab (image) se juge en CT-13.10.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Horloge`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-12.10 — Validation : joueurs libérés dans la RTDB  📱🔥🎯 `#444`
- **Étapes** : 1. Debug › « Créer une war de test » (terminée) ; ouvrir la bannière ; `GET users/874.json` : les 6 joueurs portent l'id de la war. 2. « Valider la war » ; attendre 10 s. 3. `GET users/874.json` et `currentWars/3931.json`.
- **Attendu** : après 3 : `currentWar` vide pour les 6 joueurs ; `currentWars/3931` = `null`.
- **Note** : à confirmer sur appareil (la libération précède le retour à l'Accueil).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-12.11 — War validée hors ligne puis app tuée  📱🎯 `#489`
- **Étapes** : 1. Mode avion ; valider une war. 2. Tuer l'app. 3. Rétablir le réseau ; « Rafraîchir les données ».
- **Attendu** : la war reste dans l'historique et arrive sur RTDB en un seul exemplaire ; aucune war en cours ne réapparaît (`currentWars` vide) et les 6 joueurs ont `currentWar` vide.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `N-Avion`, `Console` · **Grappe** : `G-RESEAU` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-12.12 — War validée pendant une synchro  📱🔥🎯 `#489`
- **Étapes** : 1. War terminée ouverte ; lancer une synchro en tâche de fond (Debug › « Lancer la synchro (worker) »). 2. Pendant la synchro, « Valider la war ». 3. Attendre la fin de la synchro ; Wars ; `GET …/wars/3931.json?shallow=true`.
- **Attendu** : la war reste dans l'historique et est présente une seule fois sur RTDB.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console` · **Grappe** : `G-WAR` · **Raison** : validation à synchroniser avec une synchro en cours
- [ ] OK [ ] KO

---

## 13. Tab (PDF)

> **Périmètre** : Saisie, style, génération HLorenzi, repli classique et partage. Accès : Wars › une war 12p › « Générer le Tab (PDF) » ; formulaire de 6 à 9 lignes adverses (champ nom + champ score par ligne, boutons d'ajout / retrait de ligne), « Style du tab » (« Dark », « Light », « Atlas League »), boutons « Générer le tab (classique) » et « Générer le tab (HLorenzi) », « Aperçu du tab », « Partager le tab ». Sauf mention, session `C-Leader` Larii (18595), war n° 129 (14/11/2025 contre Hades, brut 560 – 424, pénalités 10 / 15). Saisie de texte : `adb shell input text` (ASCII seul : espaces = `%s`). Le tab est une **image** : son contenu n'est pas lisible dans le dump, d'où les verdicts sur capture. Chaque lecture = un `uiautomator dump`.

### CT-13.1 — Valeurs par défaut  📱 `#307`
- **Étapes** : 1. Wars › war n° 129 ; appuyer sur « Générer le Tab (PDF) » ; dump.
- **Attendu** : **6** lignes adverses (12 champs de saisie `EditText` : 6 noms + 6 scores), vides ; le style « Dark » est sélectionné (`selected=true`). Le formulaire n'affiche ni équipe ni scores nets.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.2 — Lignes adverses : bornes 6 à 9  📱🎯 `#307`
- **Étapes** : 1. Ouvrir le formulaire (CT-13.1) ; saisir « Adv1 » / 100 sur la ligne 1. 2. Appuyer 4 fois sur l'ajout de ligne ; dump → `a`. 3. Appuyer une fois de plus ; dump → `b`. 4. Appuyer 4 fois sur le retrait de ligne ; dump → `c`. 5. Une fois de plus ; dump → `d`.
- **Attendu** : `a` : **9** lignes (18 `EditText`) ; `b` = `a` (butée à 9) ; `c` : **6** lignes (12 `EditText`) et la ligne 1 contient toujours « Adv1 » et « 100 » ; `d` = `c` (butée à 6). Comportement du retrait d'une ligne remplie : noter la ligne supprimée (la dernière).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.3 — Styles Dark / Light / Atlas League  📱 `#307`
- **Étapes** : 1. Ouvrir le formulaire ; saisir 6 lignes (« Adv1 » 100, « Adv2 » 90, « Adv3 » 85, « Adv4 » 80, « Adv5 » 39, « Adv6 » 30). 2. Pour chaque style (« Dark », « Light », « Atlas League ») : l'appuyer, appuyer sur « Générer le tab (HLorenzi) », attendre « Aperçu du tab » ; dump + capture ; retour au formulaire.
- **Attendu** : dumps : « Aperçu du tab » présent pour les trois, aucun « Générateur HLorenzi injoignable ». **Verdict humain sur capture** : Dark et Light avec le circuit en fond, Atlas League sans image ; texte lisible (Dark blanc, Light noir/blanc auto, voile si circuit trop clair ou sombre).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : rendu de l'image jugé sur capture ; génération assertable
- [ ] OK [ ] KO

### CT-13.4 — Caractères spéciaux dans les noms adverses  📱🎯 `#307`
- **Étapes** : 1. Ouvrir le formulaire ; saisir (clavier humain ou ADBKeyBoard : `input text` ne gère pas l'Unicode) : « Éléphant », « 🍄 Toad », « D'Artagnan », un nom de 30+ caractères, « %s%sNom » (espaces en début/fin) avec chacun un score ; compléter à 6 lignes. 2. « Générer le tab (classique) » ; capture. 3. « Générer le tab (HLorenzi) » ; attendre « Aperçu du tab » ; capture.
- **Attendu** : aucun crash (`pidof` non vide) ni message d'erreur ; **verdict humain sur capture** : noms lisibles, pas de troncature illisible, espaces superflus ignorés, mise en page conservée.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-WAR` · **Raison** : saisie Unicode non assurée par `input text` et rendu jugé sur capture ; absence de crash assertable
- [ ] OK [ ] KO

### CT-13.5 — Scores adverses incohérents  📱🎯 `#307` `#341` `#444`
- **Étapes** : 1. Formulaire de la war n° 129 (adversaire attendu 424) ; saisir 6 lignes dont les scores totalisent 430 (100, 90, 85, 80, 45, 30) ; appuyer sur « Générer le tab (classique) » ; dump → `trop`. 2. Corriger pour 420 (100, 90, 85, 80, 35, 30) ; générer ; dump → `manque`. 3. Dans un champ score, saisir « abc » puis « -5 » ; dump → `invalide`.
- **Attendu** : `trop` contient « Les scores des joueurs sont incorrects (6 points en trop) » ; `manque` contient « (4 points manquants) » ; dans les deux cas, pas de partage ni d'aperçu ; `invalide` : le champ score ne contient que des chiffres (lettres et « - » refusés) ; `pidof` non vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.6 — Génération HLorenzi : nominal et aperçu  📱 `#294` `#307` `#521`
- **Étapes** : 1. Session `C-Leader`. 2. Wars › war du 14/11/2025 contre Hades (n° 129). 3. Appuyer sur « Générer le Tab (PDF) ». 4. Saisir 6 lignes adverses : « Adv1 » 100, « Adv2 » 90, « Adv3 » 85, « Adv4 » 80, « Adv5 » 39, « Adv6 » 30 (total 424). 5. Appuyer sur « Générer le tab (HLorenzi) ». 6. Attendre « Aperçu du tab » ; dump + capture. 7. Modifier un score adverse ; dump → `modif`. 8. Remettre le score, régénérer, puis appuyer sur « + ligne » ; dump → `ligne`.
- **Attendu** : le dump contient « Aperçu du tab » et **pas** « Générateur HLorenzi injoignable » ni « Les scores des joueurs sont incorrects » ; la capture montre : tags/noms de rosters, joueurs et scores, pénalités 10 / 15, écart +141, classement individuel, circuit au meilleur score en fond (verdict visuel) ; `modif` et `ligne` ne contiennent plus « Aperçu du tab » ni « Partager le tab ».
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-WAR` · **Raison** : contenu de l'aperçu = image générée, absent du dump : jugé sur capture ; accès au service HLorenzi requis
- [ ] OK [ ] KO

### CT-13.7 — HLorenzi injoignable → repli classique  📱🎯 `#307`
- **Étapes** : 1. Formulaire de la war n° 129 ; saisir les 6 lignes du CT-13.6. 2. Mode avion on ; attendre 3 s. 3. « Générer le tab (HLorenzi) » ; attendre 15 s ; dump + capture. 4. Mode avion off.
- **Attendu** : le dump ne contient pas « Aperçu du tab » mais un écran de partage (`com.android.intentresolver` ou « Partager ») : le tab classique a été généré ; `pidof` non vide. **Verdict humain sur capture** : message « Générateur HLorenzi injoignable : tab classique généré à la place » (toast éphémère) et tab classique correct.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : message éphémère absent du dump : à juger sur capture ; repli (partage ouvert) assertable
- [ ] OK [ ] KO

### CT-13.8 — Partager le tab  📱 `#307`
- **Étapes** : 1. Formulaire de la war n° 129, 6 lignes du CT-13.6 ; « Générer le tab (HLorenzi) » ; attendre « Aperçu du tab ». 2. `adb shell content query --uri content://media/external/images/media --projection _display_name:date_added --sort "date_added DESC" 2>/dev/null | head -1` → `m0`. 3. Appuyer sur « Partager le tab » ; dump → `s` ; `adb shell input keyevent KEYCODE_BACK`. 4. Même commande qu'en 2 → `m1`.
- **Attendu** : `s` contient la feuille de partage système (`com.android.intentresolver` ou « Partager ») ; `m1` ≠ `m0` (une nouvelle image enregistrée) ; `pidof` non vide.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.9 — Tab classique : contenu  📱 `#307` `#535`
- **Étapes** : 1. Mode avion on. 2. Formulaire de la war n° 129 ; saisir les 6 lignes du CT-13.6. 3. « Générer le tab (classique) » ; attendre la feuille de partage ; dump + capture ; `KEYCODE_BACK`. 4. Mode avion off.
- **Attendu** : le dump contient la feuille de partage (menu direct, sans écran intermédiaire) ; `pidof` non vide. **Verdict humain sur capture** (visualiser l'image partagée) : logos, tags, scores **550 – 409** pénalités comprises, meilleurs joueurs avec médailles ; toutes les lignes joueur ont la même mise en forme (alignement, fond, espacement), sans ligne vide.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : contenu de l'image jugé sur capture ; fonctionnement hors-ligne assertable
- [ ] OK [ ] KO

### CT-13.10 — Tab : war avec joueur remplacé et pénalités  📱🎯 `#307`
- **Prérequis** : jeu importé conforme à `test-data/ATTENDUS.md` (réimport `IMPORT.md` si besoin) ; la war n° 89 doit exister (04/09/2025, Butiteam, 551 – 433).
- **Étapes** : 1. Wars › war n° 89 (04/09/2025, Butiteam, remplacements Larii (4) / Symen (8)) ; dump du classement joueurs → `d89`. 2. « Générer le Tab (PDF) » ; saisir 6 lignes (total 433) ; « Générer le tab (HLorenzi) » ; capture. 3. Répéter pour la war n° 129 (pénalités 10 / 15) ; capture.
- **Attendu** : `d89` contient « Larii (4) » et « Symen (8) ». **Verdict humain sur capture** : le tab n° 89 affiche « Larii (4) » et « Symen (8) » ; le tab n° 129 affiche les scores nets **550 – 409** et les pénalités ; cohérent avec le détail. Date de la war : date de création (cf. CT-12.9).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : contenu de l'image jugé sur capture ; classement du détail assertable
- [ ] OK [ ] KO

### CT-13.11 — Saisie conservée à la mise en arrière-plan  📱 `#188` `#307`
- **Étapes** : 1. Formulaire de la war n° 129 ; saisir 6 lignes (« Adv1 » 100, « Adv2 » 90, « Adv3 » 85, « Adv4 » 80, « Adv5 » 39, « Adv6 » 30) ; dump → `avant`. 2. `adb shell input keyevent KEYCODE_HOME` ; `adb shell am start -a android.settings.SETTINGS` ; attendre 3 s. 3. `adb shell monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1` ; attendre 3 s ; dump → `apres`.
- **Attendu** : `apres` contient les 6 noms et 6 scores de `avant` (« Adv1 » … « Adv6 », 100 … 30), même écran de formulaire. L'app est verrouillée en portrait : pas de test de rotation.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.12 — Saisie conservée après mort du process  📱 `#188` `#307`
- **Prérequis** : process tué en arrière-plan (`am kill`) ; ou option développeur « Ne pas conserver les activités ».
- **Étapes** : 1. Formulaire de la war n° 129 ; saisir les 6 lignes du CT-13.11. 2. `adb shell input keyevent KEYCODE_HOME` ; `adb shell am kill fr.harmoniamk.statsmkworld` ; `adb shell pidof fr.harmoniamk.statsmkworld` (vide). 3. `adb shell input keyevent KEYCODE_APP_SWITCH` ; appuyer sur la carte de l'app ; attendre 3 s ; dump.
- **Attendu** : le dump contient le formulaire du Tab avec les 6 noms et 6 scores saisis.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.13 — Ligne sans nom entre deux lignes complètes  📱 `#188` `#307`
- **Étapes** : 1. Formulaire de la war n° 129 ; ligne 1 : « Adv1 » 100 ; ligne 2 : nom vide, score 90 ; ligne 3 : « Adv3 » 85 ; lignes 4 à 6 : « Adv4 » 80, « Adv5 » 39, « Adv6 » 30. 2. Appuyer sur « Générer le tab (HLorenzi) » ; dump. 3. Idem avec « Générer le tab (classique) » ; dump.
- **Attendu** : les deux dumps contiennent « Une ligne a un nom sans score, ou un score sans nom » ; ni « Aperçu du tab » ni feuille de partage ; la ligne 3 contient toujours « Adv3 » et « 85 » (aucun décalage).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.14 — Nom seul sans score  📱 `#188` `#307`
- **Étapes** : 1. Formulaire de la war n° 129 ; 5 lignes complètes et la ligne 6 : « Adv6 » sans score. 2. « Générer le tab (classique) » ; dump.
- **Attendu** : le dump contient « Une ligne a un nom sans score, ou un score sans nom » ; pas d'aperçu ni de partage.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.15 — Lignes entièrement vides ignorées  📱 `#188` `#307`
- **Étapes** : 1. Formulaire de la war n° 129, 9 lignes ; remplir les lignes 1, 3, 5, 7, 9 (5 lignes : « A1 » 100, « A3 » 90, « A5 » 100, « A7 » 80, « A9 » 54 = 424) ; laisser vides les lignes 2, 4, 6, 8. 2. « Générer le tab (HLorenzi) » ; attendre ; dump + capture.
- **Attendu** : le dump ne contient aucun message d'erreur et contient « Aperçu du tab ». **Verdict humain sur capture** : 5 adversaires, bien appariés nom ↔ score, sans ligne vide.
- **Remarque** : Un tab à 6 contre 5 n'était jamais arrivé : fonctionne, à conserver.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : appariement jugé sur l'image ; absence d'erreur assertable
- [ ] OK [ ] KO

### CT-13.16 — Tab classique et HLorenzi identiques  📱 `#188` `#307`
- **Étapes** : 1. Formulaire de la war n° 129 ; saisir les 6 lignes du CT-13.6. 2. « Générer le tab (classique) » ; capture de l'image partagée ; retour. 3. « Générer le tab (HLorenzi) » ; capture de l'aperçu.
- **Attendu** : aucune erreur dans les dumps. **Verdict humain sur captures** : mêmes paires nom ↔ score (« Adv1 » 100 … « Adv6 » 30) dans les deux tabs.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : contenu des deux images jugé sur capture
- [ ] OK [ ] KO

### CT-13.17 — Tab classique : adversaire connu  📱 `#122` `#307`
- **Étapes** : 1. War n° 129 (adversaire « Hades », équipe connue) : tab classique (6 lignes du CT-13.6) ; capture. 2. Tab HLorenzi ; capture.
- **Attendu** : **verdict humain sur captures** : en-tête identique dans les deux (nom / tag du roster « Hades »).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : en-tête dans une image : jugé sur capture
- [ ] OK [ ] KO

### CT-13.18 — Tab : rang des joueurs à égalité de score  📱🎯 `#409` `#446`
- **Prérequis** : jeu importé conforme à `test-data/ATTENDUS.md` ; la war n° 129 doit exister.
- **Étapes** : 1. Wars › war n° 129 ; « Générer le Tab (PDF) ». 2. Saisir 6 lignes adverses dont **deux joueurs au même score**, supérieur à celui des suivants (ex. 90, 90, 80, 70, 60, 43) ; « Générer le tab (classique) » ; capture.
- **Attendu** : **verdict humain sur capture** : les deux joueurs à score égal portent le **même rang** (badge identique) et le joueur suivant le rang **suivant l'écart** (ex. 1, 2, 2, 4), jamais deux rangs différents pour un même score.
- **Note** : rang au-delà des médailles en ordinal de la langue (« 4e » en français, « 4th » en anglais).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : badges de rang dans une image : jugés sur capture
- [ ] OK [ ] KO

### CT-13.19 — Tab classique sur Android 9  📱🎯 `#446`
- **Note** : avant Android 10, l'image est écrite dans le cache de l'app et partagée par FileProvider : elle n'apparaît pas en galerie.
- **Étapes** : 1. Sur un appareil Android 9 : générer le tab classique d'une war. 2. Partager vers une autre application.
- **Attendu** : la feuille de partage s'ouvre, l'application cible reçoit l'image, sans demande de permission ni crash.
- **Exécution** : `manuel` · **Prérequis réf.** : appareil Android 9 · **Grappe** : `G-LECTURE` · **Raison** : appareil dédié
- [ ] OK [ ] KO

### CT-13.20 — Tab classique : ordinal du rang  📱🎯 `#446`
- **Étapes** : 1. En français puis en anglais, générer le tab classique avec 4 joueurs ex æquo dans une même équipe ; capture.
- **Attendu** : rangs identiques pour un même score ; à partir de la 4ᵉ ligne, ordinal dans la langue de l'app (« 1er / 2e / 4e » en français, « 1st / 2nd / 3rd / 4th » en anglais).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `X-Locale` · **Grappe** : `G-SYSTEME` · **Raison** : rangs dans une image
- [ ] OK [ ] KO

### CT-13.21 — Tab classique d'une war à égalité  📱🎯 `#446`
- **Étapes** : 1. Générer le tab classique d'une war nulle (n° 55) ; capture.
- **Attendu** : ni couronne ni médaille d'argent en tête des deux équipes ; les médailles par joueur restent affichées.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : image à juger
- [ ] OK [ ] KO

### CT-13.22 — Tab classique avec grande police système  📱🎯 `#446`
- **Étapes** : 1. `settings put system font_scale 1.3`. 2. Générer le tab classique ; capture. 3. Restaurer.
- **Attendu** : la mise en page du tab est identique, rien n'est rogné.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import` · **Grappe** : `G-SYSTEME` · **Raison** : image à juger
- [ ] OK [ ] KO

### CT-13.23 — Joueurs non reconnus  📱🔥🎯 `#443`
- **Prérequis** : war de l'équipe dédiée dont deux joueurs hôtes portent des identifiants inconnus de l'app (modification par REST).
- **Étapes** : 1. Ouvrir le détail de la war ; dump. 2. « Générer le Tab (PDF) » › « Générer le tab (classique) » ; capture.
- **Attendu** : deux lignes « Joueur inconnu » distinctes, chacune avec ses points, ses courses et ses éclairs ; aucune ligne sans nom.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : tab jugé sur image
- [ ] OK [ ] KO

### CT-13.24 — Tab : fond d'un circuit variante « 2 »  📱🎯  `#520`
- **Étapes** : 1. War dont le meilleur circuit est Stade Wario 2 ; générer le tab classique.
- **Attendu** : le fond est celui de Stade Wario.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-13.25 — Double appui sur « Générer le tab (classique) »  📱🎯  `#520`
- **Étapes** : 1. Double appui rapide sur « Générer le tab (classique) ».
- **Attendu** : un seul partage s'ouvre.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-13.26 — Tab : score adverse trop grand  📱🎯 `#535`
- **Étapes** : 1. Formulaire du tab : saisir les 6 lignes, dont un score « 99999999999 ». 2. « Générer le tab (classique) », puis « (HLorenzi) » ; capture.
- **Attendu** : message « Un score est trop grand. » dans les deux cas ; aucun tab généré.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : toast jugé sur capture
- [ ] OK [ ] KO

### CT-13.27 — Double appui sur « Partager le tab »  📱🎯

- **Étapes** : 1. Générer le tab HLorenzi ; double appui rapide sur « Partager le tab ».
- **Attendu** : un seul partage s'ouvre et une seule image est ajoutée à la galerie (KO attendu : deux).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : double appui et galerie à observer
- [ ] OK [ ] KO

### CT-13.28 — Modification pendant « Génération… »  📱🎯

- **Étapes** : 1. Formulaire Tab complet ; « Générer le tab (HLorenzi) ». 2. Avant l'aperçu, changer de style (puis, seconds passages, un champ, puis « + ligne ») ; dump.
- **Attendu** : la génération est annulée, aucun aperçu n'apparaît ensuite et le bouton de génération est de nouveau actif.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : fenêtre de génération à saisir
- [ ] OK [ ] KO

### CT-13.29 — Recréation de l'activité pendant la génération du tab  📱🎯

- **Étapes** : 1. Formulaire Tab complet ; « Générer le tab (classique) » et, pendant la génération ou l'écriture, `adb shell settings put system font_scale 1.15`. 2. Attendre 30 s. 3. Restaurer `font_scale 1.0`.
- **Attendu** : le partage s'ouvre une fois (KO attendu : il peut être perdu sans message) ; aucun plantage.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-SYSTEME` · **Raison** : recréation à placer pendant la génération
- [ ] OK [ ] KO

---

## 14. Stats (Mes stats / Équipe)

> **Périmètre** : Bilan, indicateurs, flèches d'évolution, séries, Top/Bot 6, contributions, histogramme, podiums et saison transmise. Sauf mention, session `C-Leader` Larii (18595, équipe 874, roster 3931), onglet Stats ; sélecteur « Individuelles » / « Équipe » ; onglets de période « Saison » (ou « Historique » en « Tout l'historique »), « 5 dern. », « 10 dern. » ; menu de saison (« Saison 1 » à « Saison 4 », « Tout l'historique »). Valeurs : `ATTENDUS.md` § Roster 3931 (équipe par saison ; joueur de référence Larii). Chaque lecture = un `uiautomator dump`.

### CT-14.1 — Saison transmise : Classements → fiche joueur  📱 `#193` `#308` `#520`
- **Étapes** : 1. Onglet Classements › « Joueurs » ; menu de saison › « Saison 3 » ; appuyer sur la ligne « Larii » ; dump → `s3`. 2. Retour ; menu de saison › « Tout l'historique » ; rouvrir « Larii » ; dump → `all`.
- **Attendu** : `s3` : la fiche est sur « Saison 3 » avec winrate **42,42 %** et position moyenne **6,4** ; `all` : « Tout l'historique », winrate **47,84 %**, position **6,2** (6,20 sans zéro final ; `ATTENDUS.md` § Larii par saison).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.2 — Saison transmise : Mes stats → enfants  📱 `#193` `#308`
- **Étapes** : 1. Stats › « Individuelles » ; menu de saison › « Saison 3 ». 2. Appuyer sur « Résultats → » ; dump → `r`. 3. Retour ; ouvrir le classement complet « Circuits » ; dump → `c`. 4. Retour ; ouvrir le classement complet « Adversaires » ; dump → `a`.
- **Attendu** : `r` : « Wars de Larii · 99 » ; `c` et `a` : pas de sélecteur de saison ; les valeurs de `a` portent sur la saison 3 (≠ celles de « Tout l'historique »).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.3 — Indépendance enfant / parent  📱 `#193` `#258` `#308`
- **Étapes** : 1. Stats, saison 4 ; appuyer sur « Résultats → » ; dump. 2. Dans l'enfant : menu de saison › « Saison 1 » ; dump. 3. Retour (`KEYCODE_BACK`) ; dump → `parent`. 4. Accueil ; dump ; Wars ; dump.
- **Attendu** : le changement est **global** : `parent` indique « Saison 1 » ; l'Accueil (dump) et Wars (compteur **100**) sont aussi sur la saison 1.
- **Constat recette 20/12** : KO, relevé avant la saison globale ; à rejouer.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.4 — Deux ouvertures successives  📱 `#193` `#308` `#492` `#520`
- **Étapes** : 1. Classements › « Joueurs », saison 3 ; ouvrir « Larii » ; dump → `s3` ; retour. 2. Menu de saison › « Saison 1 » ; rouvrir « Larii » ; dump → `s1`.
- **Attendu** : `s3` : winrate **42,42 %** ; `s1` : winrate **44,57 %**, position **6,2** (pas de valeur résiduelle de la saison 3).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.5 — Sélecteurs Individuelles / Équipe  📱 `#308` `#350`
- **Étapes** : 1. Stats › « Individuelles » ; dump → `i`. 2. « Équipe » ; dump → `e`.
- **Attendu** : `i` contient les sections « INDICATEURS », « FORME & SÉRIES » et « RECORDS & SÉRIES » et la tuile de contribution (« % des shocks de l'équipe »), et **pas** « Contributeurs » ni « Meilleurs baggeurs » ; `e` contient « Contributeurs » et « Meilleurs baggeurs », et **pas** la tuile de contribution ni l'histogramme des positions ; aucune section d'en-tête sans contenu.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.6 — Période : Saison / 5 dern. / 10 dern.  📱 `#308`
- **Étapes** : 1. Stats › « Équipe » ; menu de saison › « Tout l'historique » ; dump → `h`. 2. Appuyer sur « 5 dern. » ; dump → `h5`. 3. « 10 dern. » ; dump → `h10`. 4. Menu de saison › « Saison 4 » ; dump → `s`. 5. « 5 dern. » ; dump → `s5`.
- **Attendu** : le 1ᵉʳ onglet s'appelle « Historique » dans `h` et « Saison » dans `s` ; `h5` et `s5` : **3-0-2**, 60 % ; `h10` : **7-0-3**, 70 % (`ATTENDUS.md` § Forme récente, les 10 dernières wars sont de la saison 4).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.7 — Bilan : winrate et V/N/D  📱 `#294` `#308`
- **Étapes** : 1. Session `C-Leader`, Stats › équipe. 2. Filtrer sur la saison 4 ; dump UI. 3. Filtrer sur « Tout l'historique » ; dump UI. 4. Wars : compter les wars de l'historique filtré (une par dump défilé), dans chaque filtre.
- **Attendu** : saison 4 : 105 wars, **55-0-50**, winrate **52,38 %** ; tout l'historique : 440 wars, **217-2-221**, **49,32 %** (ATTENDUS.md, équipe 874) ; V + N + D = wars jouées dans les deux filtres ; nombre de wars comptées en 4 = bilan ; winrate = V / total (un nul n'est pas une victoire : 217/440 et non 219/440) ; proportions de la barre V/N/D cohérentes (capture).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.8 — Tuiles d'indicateurs et bouton ⓘ  📱 `#308` `#492`
- **Étapes** : 1. Stats › « Individuelles », saison 4 ; dump. 2. Pour chaque bouton ⓘ du dump (nœuds dont le `content-desc` est le libellé de l'indicateur), l'appuyer ; dump + capture ; fermer. 3. Répéter en « Équipe ». 4. Répéter avec la langue en (`cmd locale set-app-locales … --locales en`) pour deux ⓘ.
- **Attendu** : chaque appui ouvre une explication d'une phrase présente dans le dump (ex. « Points bruts que tu marques en moyenne par war… » pour Points / war) et se ferme (le dump suivant ne la contient plus) ; aucun libellé vide ; chaque explication correspond à la période et à la vue affichées. **Verdict humain sur capture** : aucun texte tronqué, FR et EN.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE` · **Raison** : troncature du texte jugée sur capture ; présence et fermeture assertables
- [ ] OK [ ] KO

### CT-14.9 — Flèches d'évolution : couleurs  📱🎯 `#308`
- **Étapes** : 1. Stats › « Individuelles », saison 4, période « 5 dern. » (aucune flèche en période « Saison ») ; capture + dump. 2. Repérer winrate, score, % de courses gagnées, position moyenne, éclairs. 3. Passer à « 10 dern. » puis « Saison 3 » pour faire varier le sens ; capture + dump.
- **Attendu** : dump : les tuiles winrate, score, % de courses gagnées et position moyenne portent un indicateur ↗ ou ↘ ; la tuile des éclairs n'en porte **pas**. **Verdict humain sur capture** : hausse = vert pour winrate, score, % ; **couleur inversée** pour la position moyenne (baisse = vert).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : couleurs jugées sur capture ; présence des flèches assertable
- [ ] OK [ ] KO

### CT-14.10 — Position moyenne : décimale  📱 `#308` `#347` `#492` `#520`
- **Étapes** : 1. Stats › « Individuelles », « Tout l'historique » ; dump. 2. Menu de saison › « Saison 1 » ; dump. 3. « Saison 4 » ; dump.
- **Attendu** : position moyenne **6,2**, **6,2**, **6,1** (toutes les courses courues, wars partielles comprises ; une décimale au plus, virgule, zéros finaux retirés : 6,20 s'affiche 6,2), jamais « 0 » ni un entier tronqué (cf. CT-6.4 ; cas positions 1 et 2 → 1,5 : CT-25.3).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.11 — Régularité, amplitude, marges  📱 `#308` `#409`
- **Étapes** : 1. Stats › « Équipe », « Tout l'historique » ; défiler jusqu'aux indicateurs ; dump. 2. « Saison 4 » ; dump.
- **Attendu** : « Tout l'historique » : régularité **± 51**, min – max **365 – 639** (affichés en écart), marge de victoire **+114**, marge de défaite **-64** (marges arrondies à l'entier), score moyen 504 (365 ≤ 504 ≤ 639) ; « Saison 4 » : **± 53**, **391 – 599** (idem), **+112**, **-74**.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.12 — Marge de victoire sans aucune victoire  📱🎯 `#308`
- **Étapes** : 1. Session `S-Matrice` 62790 iKamZ (équipe 3266) ; Stats › « Équipe » ; menu de saison › « Saison 3 » (3 défaites) ; dump.
- **Attendu** : bilan **0-0-3** ; marge de victoire absente (« - ») ; le dump ne contient ni « NaN » ni « Infinity » ; `pidof` non vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.13 — Séries : ordre réel des wars  📱🎯 `#308` `#350`
- **Étapes** : 1. Stats › « Équipe » ; menu de saison › « Saison 4 » ; dump → `s4`.
- **Attendu** : `s4` : record de victoires 5, record de défaites 5 (`ATTENDUS.md` § Équipe, roster 3931, saison 4) et la série en cours de l'équipe. Le calcul exact des séries est vérifié en CT-25.13.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.14 — Séries : deux wars le même jour  📱🎯 `#308`
- **Étapes** : 1. Wars, saison 2 ; défiler jusqu'au 04/01/2026 ; dump. 2. Repérer les wars n° 167 (altomare, 22:30, victoire) et n° 168 (Bone Dry Dudes, 23:30, défaite).
- **Attendu** : la n° 168 (23:30) est affichée **avant** la n° 167 (22:30) dans l'ordre du dump (ordre précis des heures) ; leurs résultats sont V (n° 167) puis D (n° 168), d'où une série cohérente avec l'ordre réel (la valeur exacte est vérifiée en CT-25.13).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.15 — Top 6 / Bot 6 : cas exacts  📱🎯 `#308`
- **Étapes** : 1. Stats › « Équipe », saison 4 ; dump → `s4`. 2. « Tout l'historique » ; dump → `all`.
- **Attendu** : `s4` : Top 6 **7**, Bot 6 **2** ; `all` : Top 6 **34**, Bot 6 **12** (`ATTENDUS.md` § Manches Top 6 / Bot 6). Les cas exacts (1-6, 7-12, 1-5 + 12) sont couverts par CT-25.14.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.16 — Contribution (Individuelles)  📱 `#308` `#348` `#492`
- **Étapes** : 1. Stats › « Individuelles », « Saison 4 » ; dump. 2. « Tout l'historique » ; dump. 3. Session `C-Membre` AFtt11 (71991, aucune war) ; Stats › « Individuelles » ; dump.
- **Attendu** : saison 4 : « 17,22 % des points de l'équipe » et « 20,61 % des shocks de l'équipe » ; tout l'historique : **17,14 %** (33845 / 197492 points) et **21,39 %** (185 / 865 shocks) ; points sur les wars entières de Larii, éclairs sur toutes les wars où il a couru ; AFtt11 : état vide, ni « NaN » ni « Infinity », `pidof` non vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `C-Membre`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.17 — Contributeurs et baggeurs (Équipe)  📱 `#308` `#348` `#492`
- **Étapes** : 1. Stats › « Équipe », « Tout l'historique » ; défiler jusqu'à « Contributeurs » ; dump. 2. Défiler jusqu'à « Meilleurs baggeurs » ; dump.
- **Attendu** : dans chaque classement, les parts (« x % des points », « x % des shocks ») sont **décroissantes** de haut en bas ; ni les parts de points ni les parts de shocks ne somment à 100 % (dénominateur des points : les wars entières du joueur ; des éclairs : les wars où il a couru au moins une course) ; parts d'éclairs : « Symen » **12,12 %** (24 / 198), « Nosta » **27,70 %** (123 / 444), « Arthug » **21,69 %** (41 / 189), « Larii » **21,39 %** ; « Symen » (joueur remplaçant, war n° 89) est présent avec une part > 0.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.18 — Histogramme des positions (vue Individuelles)  📱 `#308` `#350` `#492`
- **Étapes** : 1. Stats › « Individuelles », « Tout l'historique » ; défiler jusqu'à « Distribution des positions » ; dump. 2. « Équipe » ; dump.
- **Attendu** : 1 : **12** barres (positions 1 à 12) dont la somme des valeurs = **4761** (toutes les courses courues, wars partielles comprises ; `ATTENDUS.md` § Joueur de référence Larii, par saison, colonne « Courses jouées ») ; 2 : le dump ne contient pas l'histogramme (pas d'histogramme en Équipe, comportement attendu).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.19 — Podiums : tri par fréquence  📱 `#308`
- **Étapes** : 1. Stats › « Équipe », « Tout l'historique » ; podium Circuits ; tri « Occurrences » ; dump. 2. Podium Adversaires ; tri « Occurrences » ; dump.
- **Attendu** : 1 : libellés « Plus joués » et « Moins joués », 1ᵉʳ de « Plus joués » = « Île Choco 1 » (382 fois) ; 2 : libellés « Plus affrontés » et « Moins affrontés », 1ᵉʳ de « Plus affrontés » = « Butiteam » (106 wars).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.20 — Podiums : seuil de 3 occurrences  📱🎯 `#308`
- **Étapes** : 1. Stats › « Équipe », « Tout l'historique » ; podium Circuits ; tri « Winrate » ; dump. 2. Tri « Score » ; dump. 3. Session `S-Matrice` 62790 iKamZ (équipe 3266), « Saison 3 » (3 wars) ; podium Circuits tri « Winrate » ; dump.
- **Attendu** : 1 et 2 : aucune cellule n'affiche « Joué » suivi de 1 ou 2 (seuls les circuits joués ≥ 3 fois sont classés) ; 3 : le dump contient « Pas assez de données sur cette période pour un classement complet. ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `S-Matrice`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.21 — Podiums : tri « Position » en vue joueur  📱 `#308`
- **Étapes** : 1. Stats › « Individuelles », « Tout l'historique » ; podium Circuits ; dump → `ind`. 2. « Équipe » ; dump → `eq`.
- **Attendu** : `ind` contient le tri « Position » et **pas** « Score » ; `eq` contient « Score ». En « Position », le « Top 3 » est trié par position moyenne **croissante** (la plus basse = meilleure).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.22 — Lien « Résultats → »  📱 `#308`
- **Étapes** : 1. Stats › « Individuelles », « Saison 3 », filtre « Officiels » ; appuyer sur « Résultats → » ; dump. 2. Retour ; « Équipe » ; dump.
- **Attendu** : 1 : titre « Wars de Larii · n » avec n = nombre de wars officielles de Larii de la saison 3 ; le filtre « Officiels » et « Saison 3 » sont conservés ; 2 : pas de lien « Résultats → » en Équipe.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.23 — Pourcentages : format unique  📱🎯 `#308`
- **Étapes** : 1. Pour chaque écran Stats (Individuelles et Équipe, saison 4 et « Tout l'historique »), dump complet (avec défilement).
- **Attendu** : toutes les valeurs terminées par « % » respectent le motif `^\d+(,\d{1,2})? %$` (au plus 2 décimales, virgule, aucun zéro final : « 50 % », « 33,5 % », « 33,33 % ») ; même format que dans l'Accueil.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.24 — Stats avec une seule war  📱🎯 `#308` `#350`
- **Étapes** : 1. Session `S-Matrice` 62790 iKamZ (équipe 3266) ; Stats › « Équipe » ; menu de saison › « Saison 2 » (1 war) ; appuyer sur « 5 dern. » ; dump.
- **Attendu** : bilan **1-0-0** ; régularité « - » ; les tuiles Score min / max sont présentes et valent toutes deux l'écart de la war ; aucun « NaN » ; `pidof` non vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.25 — Stats sans war  📱🎯 `#308` `#346` `#492`
- **Étapes** : 1. Session `S-Matrice` 62790 iKamZ ; Stats › « Équipe » ; menu de saison › « Saison 1 » (aucune war) ; dump + capture. 2. « Individuelles » ; dump + capture.
- **Attendu** : dumps sans « NaN », « Infinity » ni winrate « 0 % » présenté comme résultat ; message « Aucune war sur cette saison » à la place des cartes (Équipe comme Individuelles) ; `pidof` non vide. Le message suppose, en « Individuelles », aucune war entière **et** aucune course courue (cf. CT-14.32), et dépend de la sélection entière (saison, filtre) : une période vide d'une saison non vide ne l'affiche pas. **Verdict humain sur capture** : écran lisible, aucune section cassée.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE` · **Raison** : lisibilité de l'état vide jugée sur capture ; absence de NaN assertable
- [ ] OK [ ] KO

### CT-14.26 — Changement de réglages très rapide  📱🎯 `#308`
- **Étapes** : 1. Stats ; régler lentement « Équipe », « Saison 3 », « 10 dern. », « Officiels » ; dump → `ref`. 2. Revenir à « Individuelles », « Saison 4 », « Saison », « Amicaux ». 3. Enchaîner en moins de 3 s (`input tap` successifs sans attente) : « Équipe », « Saison 3 », « 10 dern. », « Officiels » ; attendre 3 s ; dump → `rapide`.
- **Attendu** : `rapide` = `ref` (même réglage final, mêmes valeurs) ; deux dumps pris à 1 s d'intervalle après stabilisation sont identiques (pas de clignotement durable).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.27 — Flèche de winrate et delta de position  📱🎯 `#347`
- **Étapes** : 1. Stats › « Individuelles », « Saison 4 », « 10 dern. » ; dump + capture. 2. « 5 dern. » ; dump. 3. « Saison » ; dump. 4. Menu de saison › « Tout l'historique », onglet « Historique » ; dump. 5. Répéter 1 en « Équipe ».
- **Attendu** : en « 10 dern. » et « 5 dern. », le winrate du bilan est suivi d'un écart en % avec ↗ (vert) ou ↘ (rouge), absent si l'écart est nul ; **aucune** flèche près du winrate en « Saison » ni « Historique ». Le delta de la tuile de position moyenne a **une décimale** (ex. « +0,3 ») et n'apparaît pas s'il s'arrondit à 0,0. **Verdict humain sur capture** : couleurs et alignement.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : couleurs jugées sur capture ; présence des flèches assertable
- [ ] OK [ ] KO

### CT-14.28 — Score moyen proche de l'équilibre  📱🎯 `#443`
- **Étapes** : 1. Choisir une sélection dont le score moyen par manche est entre 41 et 42 ; Stats › Équipe ; comparer l'écart par manche et l'écart moyen par war.
- **Attendu** : les écarts par manche et par war sont affichés à une décimale au plus, sans troncature : l'écart par manche n'est pas « 0 » quand la moyenne diffère de 41.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : sélection à repérer
- [ ] OK [ ] KO

### CT-14.29 — Re-sélection de la saison déjà choisie  📱🎯 `#441`
- **Étapes** : 1. Stats : menu de saison › la saison déjà choisie ; attendre 5 s ; dump. 2. Même chose dans Classements.
- **Attendu** : le chargement se termine et les données sont affichées.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.30 — Delta des écarts en vue Équipe  📱🎯 `#468`
- **Étapes** : 1. Stats › « Équipe », « Saison 4 », « Saison » ; dump → valeurs de « Écart moyen » et « Score moy./course ». 2. « 10 dern. » ; dump. 3. « 5 dern. » ; dump.
- **Attendu** : sur « 10 dern. » et « 5 dern. », le delta de chacune des deux tuiles est égal à la valeur affichée de la fenêtre moins la valeur affichée en « Saison » (ex. « +34 » contre « +20 » : ↗ 14), à une décimale au plus, et non la moitié (points bruts) ; delta absent si les deux valeurs sont identiques, et sur « Saison ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.31 — Joueur absent d'une partie des dernières wars  📱🎯 `#492`
- **Étapes** : 1. Stats › « Individuelles », « 5 dern. » puis « 10 dern. », avec un joueur absent d'une partie des dernières wars d'équipe.
- **Attendu** : bilan, indicateurs, records, delta, podiums d'adversaires, contribution et participation partent de la 5ᵉ / 10ᵉ dernière war jouée en entier par le joueur ; s'il en a joué moins, ils portent sur toute la période filtrée. Position moyenne, répartition des positions, courses gagnées et Top 6 / Bot 6 comptent toutes les courses courues depuis cette war, wars partielles comprises. Les éclairs (éclairs / war et part de la contribution) comptent aussi ceux des wars partielles de la fenêtre ; Larii : **0,4** et **16,67 %** en « 5 dern. », **0,4** et **18,18 %** en « 10 dern. ». La vue « Équipe » garde les 5 / 10 dernières wars de l'équipe.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-14.32 — Joueur n'ayant que des wars partielles  📱🎯 `#492`
- **Prérequis** : joueur ayant couru au moins une course mais aucune war entière sur la saison choisie (aucun dans le jeu importé : valider une war de test avec remplacement, sinon `non-execute`).
- **Étapes** : 1. Stats › « Individuelles », saison choisie ; dump. 2. Accueil, « Moi » ; dump. 3. Stats › « Équipe », même saison ; dump de « Contributeurs » et « Meilleurs baggeurs ».
- **Attendu** : 1 : pas de message « Aucune war sur cette saison » ; la carte Bilan affiche « - » ; position moyenne, répartition des positions, courses gagnées et Top 6 / Bot 6 portent sur ses courses courues ; éclairs / war est renseigné ; « Contribution » se limite à la ligne des éclairs (absente à 0 éclair). 2 : position moyenne renseignée, « Score moyen » à « - ». 3 : le joueur figure dans « Meilleurs baggeurs » avec un winrate « - » et est absent de « Contributeurs ».
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée` · **Grappe** : `G-LECTURE` · **Raison** : situation de données à créer
- [ ] OK [ ] KO

### CT-14.33 — Pseudo concaténé dans l'en-tête Stats et la fiche joueur  📱🎯  `#534`
- **Étapes** : 1. Session `C-Leader` ; Stats › « Individuelles » d'un joueur au pseudo « A / B » (ex. 23217 Chris / Xooo) ; dump. 2. Classements › « Joueurs » › ce joueur ; dump.
- **Attendu** : l'en-tête et le sous-titre n'affichent que le premier pseudo.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.34 — Dialogues ⓘ : texte joueur ou équipe  📱
- **Étapes** : 1. Stats › « Individuelles » ; ouvrir les ⓘ de la régularité et de l'amplitude (min, max) ; dumps. 2. Idem en « Équipe ».
- **Attendu** : textes du point de vue du joueur en « Individuelles », de l'équipe en « Équipe ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.35 — Nom du roster en en-tête  📱🎯 `#534`
- **Étapes** : 1. Session `E-Multi`, Multi-roster désactivé : Accueil puis Stats › « Équipe » ; dumps. 2. Activer Multi-roster, redémarrer ; mêmes dumps.
- **Attendu** : 1 : nom du roster du joueur ; 2 : nom de l'équipe (plusieurs rosters).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.36 — Shocks / war à valeur entière  📱🎯 `#535`
- **Étapes** : 1. Stats (puis fiche adversaire) sur une saison ou une période où la moyenne de shocks / war est entière (war de test Debug avec éclairs au besoin) ; dump.
- **Attendu** : la valeur s'écrit « 1 » (et non « 1,0 ») ; une moyenne non entière garde une décimale.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.37 — Explications : wars jouées en entier  📱 `#535`
- **Étapes** : 1. Stats › « Individuelles » ; ouvrir le ⓘ des points par war, de la régularité, de l'amplitude et des deux séries ; dumps.
- **Attendu** : chaque explication précise que seules les wars jouées en entier comptent.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.38 — « Forme & séries » sans war entière  📱🎯

- **Étapes** : 1. Joueur n'ayant aucune war entière sur la saison (cf. CT-14.32) ; Stats › « Individuelles » ; capture de « Forme & séries ».
- **Attendu** : aucun séparateur orphelin : pas de « · record 0 » (KO attendu).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée` · **Grappe** : `G-LECTURE` · **Raison** : situation de données à créer
- [ ] OK [ ] KO

---

## 15. Classements et fiches détaillées

> **Périmètre** : Onglets Joueurs / Adversaires / Circuits, recherche, tris, curseur, fiches et podiums. Sauf mention, session `C-Leader` Larii (18595, équipe 874, roster 3931), onglet Classements, « Tout l'historique » ; onglets « Joueurs », « Adversaires », « Circuits » ; tris « Winrate », « Score moy. », « Occurrences » / « Fréquence » ; recherche « Rechercher un joueur » / « Rechercher une équipe » / « Rechercher un circuit » ; curseur « Minimum : n » ; sections « Membres » / « Alliés ». Valeurs : `ATTENDUS.md` § Roster 3931 (adversaires, circuits, joueurs). Chaque lecture = un `uiautomator dump` (défiler pour lire toute la liste).

### CT-15.1 — Les trois onglets  📱 `#309`
- **Étapes** : 1. Classements › « Joueurs » ; dump. 2. « Adversaires » ; dump. 3. « Circuits » ; dump.
- **Attendu** : 1 : chaque ligne contient le nombre de wars (libellé « Joué » + valeur), un winrate (« x % »), un score moyen et un taux de participation ; 2 : chaque ligne contient « Joué » + nombre de confrontations et un winrate (ex. « Butiteam » : 106, 51,89 %) ; 3 : chaque ligne contient « Joué » + nombre et un winrate / score (ex. « Île Choco 1 » : 382).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.2 — Joueurs : Membres et Alliés  📱 `#294` `#309`
- **Étapes** : 1. Session `C-Leader` Larii. 2. Classements (ou Joueurs) › onglet « Joueurs » ; dump UI. 3. Faire défiler jusqu'en bas, un dump par écran. 4. Rechercher les sections « Membres » et « Alliés » dans les dumps.
- **Attendu** : les sections « Membres » et « Alliés » existent, distinctes ; les joueurs de l'équipe 874 listés en Membres (ex. « Larii », « Guyal », « Nosta ») ; aucun pseudo présent à la fois dans Membres et dans Alliés (un allié devenu membre n'apparaît qu'une fois, CT-15.16).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.3 — Recherche par nom  📱🎯 `#309` `#521`
- **Étapes** : 1. Classements › « Joueurs » ; taper « l » dans « Rechercher un joueur… » ; dump → `a`. 2. Effacer ; taper « L » ; dump → `b`. 3. Effacer ; taper « lari » ; dump → `c`. 4. Taper « Larii%s » (espace final) ; dump → `d`. 5. Taper « Chris / X » ; dump → `e`. 6. Effacer ; dump → `f`. 7. Onglet « Adversaires » : taper « butit » ; dump → `g`.
- **Attendu** : `a` = `b` (insensible à la casse) ; `c` et `d` contiennent « Larii » (espace final toléré) ; `e` contient « Chris » (la recherche porte sur le nom complet, la cellule n'affiche que le premier pseudo, cf. CT-14.33) ; `f` = liste complète (même contenu que sans recherche) ; `g` contient « Butiteam ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.4 — Tris (3 choix par onglet)  📱 `#309`
- **Étapes** : 1. Pour chaque onglet (« Joueurs », « Adversaires », « Circuits »), appliquer chacun des 3 tris proposés ; dump (avec défilement) après chaque tri.
- **Attendu** : pour chaque dump, la colonne triée est **décroissante** de haut en bas (valeurs lues dans le dump) ; en cas d'égalité, l'ordre est identique entre deux dumps successifs du même tri (stabilité) ; Adversaires/Occurrences : « Butiteam » (106), « Dash Team » (65), « Hades » (45) en tête.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.5 — Curseur « Minimum : N »  📱🎯 `#309`
- **Étapes** : 1. Classements › « Adversaires » ; dump → `m0`. 2. Faire glisser le curseur (`adb shell input swipe`) jusqu'à la butée droite ; dump → `max`. 3. Le ramener à 1 (minimum) ; dump → `m0b`.
- **Attendu** : `max` : « Minimum : n » avec n maximal, seules les entrées ≥ n restent (« Butiteam » au moins) et l'on ne voit **aucune** entrée sous le seuil ; le curseur seul ne peut pas vider la liste ; `m0b` = `m0`.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.6 — Recherche + tri + curseur combinés  📱 `#309`
- **Étapes** : 1. Classements › « Adversaires » ; taper « e » ; tri « Winrate » ; curseur « Minimum : 30 » ; dump → `combo`. 2. Effacer la recherche ; dump → `sansrech`. 3. Remettre le curseur à 1 ; dump → `sanscurseur`.
- **Attendu** : `combo` : uniquement des équipes dont le nom contient « e », ≥ 30 confrontations, triées par winrate décroissant ; `sansrech` : mêmes seuil et tri, sans filtre de nom ; `sanscurseur` : même tri, plus d'entrées sous 30.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.7 — Adversaires : équipe multi-roster et wars historiques  📱🎯 `#309` `#348` `#442`
- **Étapes** : 1. Session `C-Leader` Larii ; Classements › « Adversaires » ; taper « Hades » ; dump. 2. Ouvrir la fiche « Hades » ; dump. 3. Même vérification pour une équipe à plusieurs rosters (ex. équipe 2601 vue depuis l'équipe 874, si elle est adversaire) ; dump.
- **Attendu** : « Hades » : **deux lignes distinctes**, comme le fournit le jeu de données (`ATTENDUS.md`) : Hades roster 3929 (45 wars) et Hades id d'équipe historique 3176 (1 war, war n° 84 du 31/08/2025), non fusionnées (la fusion se fait par `rosterId`) ; une équipe multi-roster apparaît avec **un item par roster** affronté, plus une ligne au nom de l'équipe seulement si des wars portent son id d'équipe (cas de 3176).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `E-Multi`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.8 — Fiche adversaire : contenu  📱 `#309` `#467`
- **Étapes** : 1. Classements › « Adversaires » › « Dash Team » ; dump ; défiler ; dump (jusqu'au bas).
- **Attendu** : le dump contient « 65 confrontations · dernier : 15/12/2026 » (la dernière war contre Dash Team : n° 436, 15/12/2026), « Bilan face à eux » (**35-0-30**), le winrate **53,85 %** (au-dessus de 50 %), « 5 dernières face à eux », « Séries & scores » (« Série en cours », « Record série de victoires », « Record série de défaites », « Différence moy. »), « Circuits contre eux » et « Historique des wars ». En vue « Équipe » (par défaut), « Différence moy. » vaut **+28,6** (signe et une décimale, non tronquée à « +28 »). Couleurs rouge/vert du winrate et de l'écart : cf. CT-15.10 (capture).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.9 — Fiche adversaire : sélecteur Joueur / Équipe  📱 `#309`
- **Étapes** : 1. Fiche « Dash Team » ; appuyer sur « Équipe » ; dump → `eq`. 2. Appuyer sur « Joueur » ; dump → `jo`.
- **Attendu** : `eq` contient « Pilotes contre eux » et « Baggeurs contre eux » ; `jo` ne contient ni l'un ni l'autre et affiche le libellé « Position » (position moyenne du joueur) ; les valeurs de bilan changent entre les deux vues (équipe : 35-0-30 ; joueur : bilan de Larii).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.10 — Fiche adversaire : un seul affrontement  📱🎯 `#309` `#442` `#467` `#452`
- **Étapes** : 1. Classements › « Adversaires » ; taper « 6v6 » ; ouvrir « 6v6 Squad » (war n° 77, 543 – 441, 25/08/2025) ; dump + capture. 2. Appuyer sur « Équipe » puis « Joueur » ; dump + capture. Choisir le tri « Winrate » des circuits ; dump. 3. Ouvrir la fiche « Dash Team » (65 confrontations) ; capture.
- **Attendu** : le dump contient « 1 confrontation », bilan **1-0-0**, winrate 100 %, au tri Winrate (ou Score), le message « Pas assez de données sur cette période pour un classement complet. » pour les podiums de circuits (aucun seuil au tri Occurrences, affiché par défaut) ; `pidof` non vide. **Verdict humain sur captures** : winrate en vert (100 %) pour « 6v6 Squad », rouge pour un adversaire < 50 % (ex. « Hades », 33,33 %), pas de couleur incohérente ; « Différence moy. » en vert sur la fiche « Dash Team » (+28,6).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : couleurs jugées sur capture ; contenu et absence de crash assertables
- [ ] OK [ ] KO

### CT-15.11 — Fiche adversaire : « Équipe inconnue »  📱🎯 `#309` `#452`
- **Étapes** : 1. Wars › « Saison 1 » ; ouvrir la war n° 54 (03/08/2025, « Équipe inconnue », 445 – 539) ; dump. 2. Appuyer sur « Voir l'adversaire » ; dump.
- **Attendu** : 1 : le dump contient « Équipe inconnue » et les scores **445 – 539** ; 2 : la fiche s'ouvre sans crash (`pidof` non vide), contient « Équipe inconnue » et « 1 confrontation » ; les scores des wars restent intacts.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.12 — Fiche circuit : contenu  📱 `#309`
- **Étapes** : 1. Classements › « Circuits » › « Île Choco 1 » ; dump ; défiler ; dump. 2. Appuyer sur « Équipe » (si bascule) ; dump.
- **Attendu** : le dump contient « Joué 382 fois » (`ATTENDUS.md`), un winrate, un score moyen, une position moyenne, un nombre d'éclairs (82 pour l'équipe) et la répartition des positions ; en vue « Équipe » : « Pilotes », « Baggeurs » et les adversaires rencontrés.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.13 — Fiche joueur (stats)  📱 `#309` `#535`
- **Étapes** : 1. Classements › « Joueurs » › « Larii » ; dump → `fiche`. 2. Stats › « Individuelles », « Tout l'historique » ; dump → `stats`. 3. Dans la fiche : « Résultats → » ; dump.
- **Attendu** : `fiche` et `stats` donnent les mêmes valeurs : winrate **47,84 %**, position **6,2**, points / war **86**, éclairs / war 0,5 (points et éclairs à une décimale) ; « Résultats → » ouvre « Wars de Larii · 393 » ; l'en-tête de la fiche porte le médaillon du joueur (photo, ou initiales sans photo).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.14 — Fiche d'un allié ou d'un ancien membre  📱🎯 `#309`
- **Étapes** : 1. Classements › « Joueurs » ; section « Alliés » ; ouvrir « Hope » ; dump + capture. 2. Retour ; ouvrir « mattias08 » ; dump + capture. 3. Ouvrir un joueur présent dans d'anciennes wars et hors du roster (ex. « Matsiouzy / SW4G » dans l'équipe 3266, session `S-Matrice` 62790) ; dump + capture.
- **Attendu** : aucun dump ne contient le texte « null » ; chaque fiche contient le pseudo, un bilan et ne plante pas (`pidof` non vide). **Verdict humain sur captures** : avatar de repli (initiales) propre pour Hope et mattias08 (sans avatar MKCentral), aucune image cassée.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `S-Matrice`, `C-SansAvatar` · **Grappe** : `G-LECTURE` · **Raison** : avatar jugé sur capture ; absence de « null » assertable
- [ ] OK [ ] KO

### CT-15.15 — Podiums de joueurs : jamais Top = Flop  📱 `#309`
- **Étapes** : 1. Fiche « Île Choco 1 », vue « Équipe » : relever les joueurs du « Top 3 » et du « Flop 3 » de « Pilotes » et de « Baggeurs » (dump + défilement). 2. Idem sur la fiche « Dash Team ». 3. Session `S-Matrice` 62790 (équipe 3266, 3 membres) : idem sur une fiche circuit.
- **Attendu** : dans chaque podium, aucun joueur n'apparaît à la fois dans « Top 3 » et « Flop 3 ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `S-Matrice`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.16 — Alliés / membres : définition unique  📱 `#196` `#309`
- **Prérequis** : un membre avec `rosterId` non résolu (ex. valeur `"null"`, compte multi-roster à l'inscription) ; un allié.
- **Étapes** : 1. Classements : sections **Membres** et **Alliés** ; dump. 2. Stats › « Équipe » › contributeurs ; dump. 3. Fiches Circuit / Adversaire ; dump (Pilotes / Baggeurs).
- **Attendu** : le membre à `rosterId` non résolu reste **Membre** partout (et contributeur) ; l'allié (ex. « Hope » pour l'équipe 874) est dans **Alliés**, exclu des Pilotes / Baggeurs.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre` · **Grappe** : `G-LECTURE` · **Raison** : le `rosterId` « null » est un état Room issu de l'inscription d'un compte multi-roster, absent des nœuds RTDB importés et non simulable par session Debug ; l'exclusion des alliés des Pilotes / Baggeurs est vérifiée à part par CT-15.2 et CT-15.15
- [ ] OK [ ] KO

### CT-15.17 — Équipe absente du DataStore : pas de bascule  📱🔧 `#196` `#309` `#338`
- **Prérequis** : `mkcTeam` absent (après échec de synchro initiale).
- **Étapes** : 1. Session `C-Leader` Larii ; Profil › Debug › « Vider l'équipe (DataStore) » (§ 0.6). 2. Relancer l'app sans resynchroniser (mode avion on avant le relancement) ; Classements › « Joueurs » ; dump. 3. Mode avion off.
- **Attendu** : le dump contient une section « Membres » non vide (les joueurs de l'équipe 874 ne sont pas tous classés en « Alliés ») ; contributeurs non vides (Stats › « Équipe » › « Contributeurs »).
- **Outil requis** : Debug › **Vider l'équipe (DataStore)** (cf. § 0.6).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-15.18 — Aucune valeur `"null"` affichée  📱 `#178` `#309`
- **Étapes** : 1. Session `C-Leader` Larii ; pour chaque écran (Accueil, Wars, Stats « Individuelles » et « Équipe », Classements « Joueurs » / « Adversaires » / « Circuits », Profil, Équipe, Annuaire › « Joueurs » et « Équipes », fiche d'un joueur sans Discord), dump complet avec défilement. 2. Debug › « Créer une war de test » ; ouvrir la bannière ; dump. 3. Rechercher « null » dans tous les dumps (`grep -c 'text="null"'` et `'text=".*null.*"'`).
- **Attendu** : aucun nœud dont le texte est « null » ou contient « null » (hors noms propres) ; les champs sans valeur (`discordId` vide, joueur sans `currentWar`) sont vides ou masqués.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-15.19 — Podiums : 3 joueurs classés ou moins  📱 `#194` `#309`
- **Étapes** : 1. Session `S-Matrice` 62790 iKamZ (équipe 3266 : 3 membres, 4 alliés) ; Stats › « Équipe », « Tout l'historique » ; défiler jusqu'à « Contributeurs » ; dump → `c`. 2. Défiler jusqu'à « Meilleurs baggeurs » ; dump → `b`. 3. Classements › « Circuits » › un circuit joué ; « Équipe » ; dump (Pilotes, Baggeurs).
- **Attendu** : dans `c`, `b` et la fiche circuit, seuls « iKamZ », « Kira », « Razmo » (3 membres) sont classés ; `c` et `b` sont de simples listes (sans bloc Top) ; sur la fiche circuit, bloc **Top** seul, **aucune** ligne « Flop 3 » ; les alliés n'y figurent pas.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.20 — Podiums de la fiche circuit : 4 ou 5 pilotes  📱 `#194` `#309`
- **Étapes** : 1. Session `C-Leader` ; Classements › « Circuits » ; choisir une saison et un circuit où **4** membres ont au moins 3 manches ; « Équipe » ; dump (Pilotes) → `p4`. 2. Idem avec **5** membres → `p5`. (Saisons et circuits à repérer dans le jeu de données ; sinon `non-execute`.)
- **Attendu** : `p4` : « Top 3 » (3 joueurs) + « Flop 3 » d'**1** joueur absent du Top ; `p5` : « Flop 3 » de **2** joueurs absents du Top ; le pire est en premier de la liste Flop.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : choix du circuit à repérer dans le jeu de données
- [ ] OK [ ] KO

### CT-15.21 — Podiums : 6 joueurs et plus, toutes fiches  📱 `#194` `#309` `#350`
- **Étapes** : 1. Session `C-Leader` Larii (17 membres) ; Stats › « Équipe » › « Contributeurs » et « Meilleurs baggeurs » (classements de tous les membres, 1 à 17, pas de Top 3 / Flop 3) ; dump. 2. Classements › « Circuits » › « Île Choco 1 » › « Équipe » › Pilotes et Baggeurs ; dump. 3. Classements › « Adversaires » › « Dash Team » › « Équipe » › Pilotes et Baggeurs ; dump.
- **Attendu** : après 1 : les deux listes classent les 17 membres ; après 2 et 3, dans chacun des 4 podiums (Pilotes et Baggeurs des fiches Circuit et Adversaire), « Top 3 » et « Flop 3 » comptent 3 joueurs chacun, sans aucun joueur commun.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.22 — Classements : changements de saison rapides  📱 `#195` `#309`
- **Étapes** : 1. Classements › « Joueurs » ; régler lentement « Saison 3 » ; dump → `ref` (relever winrate de Larii : 42,42 %). 2. Remettre « Saison 4 ». 3. Enchaîner en moins de 2 s : « Saison 1 », « Saison 2 », « Saison 3 » ; attendre 3 s ; dump → `rapide`. 4. Appliquer un tri, taper une recherche ; dump. 5. Parcourir « Adversaires » et « Circuits » ; dump chacun.
- **Attendu** : `rapide` = `ref` ; après 4 et 5, le menu de saison indique « Saison 3 » sur les **trois** onglets et aucune ligne ne porte des valeurs d'une autre saison (Larii : winrate 42,42 % sur « Joueurs »).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.23 — Classements : non-régression  📱 `#195` `#309`
- **Étapes** : 1. Classements › « Joueurs » ; ouvrir le menu de saison ; dump → `menu`. 2. Choisir « Saison 2 » ; monter le curseur à « Minimum : 5 » ; dump → `s2`. 3. Remettre le curseur à 1 ; dump.
- **Attendu** : `menu` liste « Saison 1 » à « Saison 4 » et « Tout l'historique » (menu rempli) ; `s2` : seules les entrées ≥ 5 restent ; retour à 1 = toutes les entrées de la saison 2.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.24 — Classements entiers Circuits / Adversaires : seuil de 3 occurrences  📱🎯 `#409`
- **Étapes** : 1. Stats › « Individuelles », « Tout l'historique » ; podium Circuits › « Classement entier → » ; tri « Winrate » ; dump → `w`. 2. Tri « Score » ; dump → `s`. 3. Tri « Occurrences » ; dump → `o`. 4. Retour ; même séquence sur le podium Adversaires › « Classement entier → ». 5. Session `S-Matrice` 62790 iKamZ, « Saison 3 » (3 wars) ; Circuits › « Classement entier → » tri « Winrate » ; dump.
- **Attendu** : `w` et `s` : aucune cellule « Joué » suivi de 1 ou 2 (seuls les éléments joués ≥ 3 fois sont classés) ; `o` : tous les éléments joués au moins une fois sont listés, y compris ceux joués 1 fois. Idem pour les adversaires. Étape 5 : le dump contient le message d'absence de données, sans liste vide ni plantage ; les retours ne ramènent pas à un écran vide (le classement entier réutilise les données de la fiche).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `S-Matrice`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.25 — Fiche Adversaire « Joueur » : classement entier  📱🎯 `#442`
- **Étapes** : 1. Classements › Adversaires › fiche ; « Joueur », tri « Winrate » ; « Classement entier » ; dump.
- **Attendu** : le classement porte sur le joueur et le tri choisi.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.26 — Classement entier des circuits contre un adversaire : seuil  📱🎯 `#442`
- **Étapes** : 1. Fiche adversaire › circuits › classement entier ; tri « Winrate » puis « Position » ; dump.
- **Attendu** : aucun circuit couru moins de 3 fois.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.27 — Curseur après changement de saison puis de tri  📱🎯 `#441`
- **Étapes** : 1. Classements ; curseur à 5 ; changer de saison ; changer de tri ; dump.
- **Attendu** : le curseur reste à 1 et la liste correspond.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.28 — Multi-roster désactivé : fiche = classement  📱🎯 `#442`
- **Étapes** : 1. Équipe 2601, multi-roster désactivé. 2. Relever les totaux d'un adversaire et d'un circuit dans Classements. 3. Ouvrir les fiches.
- **Attendu** : totaux identiques.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.29 — Fiche adversaire « Joueur » avec war partielle  📱🎯 `#442` `#492`
- **Étapes** : 1. Fiche Butiteam en « Joueur » (Larii, remplacé sur la war n° 89) ; relever éclairs / war.
- **Attendu** : le ratio divise tous les éclairs de Larii contre eux par toutes les wars où il a couru, partielles comprises : **44 / 95** = 0,46, affiché **0,5**.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : valeur attendue à calculer
- [ ] OK [ ] KO

### CT-15.30 — Recherche de circuit sans accent dans les Classements  📱 `#448`
- **Étapes** : 1. Classements › Circuits ; taper « ile ».
- **Attendu** : « Île Choco 1 » est listé.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.31 — Cartes Top / Bot équipe et adversaire  📱
- **Étapes** : 1. Fiche circuit en « Équipe » ; relever les cartes « Top / Bot équipe » et « adversaire ». 2. Passer en « Joueur ».
- **Attendu** : pas de ligne Top 6 / Bot 6, lignes à 0 masquées ; cartes absentes en vue Joueur ; en vue Équipe, chaque carte disparaît aussi si toutes ses lignes valent 0.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.32 — Fiche circuit : joueur n'ayant jamais couru le circuit  📱🎯 `#442`
- **Étapes** : 1. Classements › « Circuits » ; ouvrir un circuit joué par l'équipe mais jamais couru par le joueur courant (à repérer dans le jeu de données ; sinon `non-execute`) ; dump en « Équipe » puis en « Joueur ».
- **Attendu** : la tuile « Position moy. » affiche « - » dans les deux vues, pas la position de l'équipe ; en vue Joueur, l'en-tête indique « joué 0 fois » et le bilan « - ».
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : circuit à repérer dans le jeu de données
- [ ] OK [ ] KO

### CT-15.33 — Fiche adversaire « Joueur » sans war entière  📱🎯 `#469` `#492`
- **Prérequis** : adversaire contre lequel le joueur courant n'a aucune war jouée en entier (à repérer dans le jeu de données ; sinon `non-execute`).
- **Étapes** : 1. Ouvrir la fiche de cet adversaire en « Joueur » ; dump des cartes « Bilan face à eux » et « Séries & scores ».
- **Attendu** : score moyen et winrate (en blanc) affichent « - », jamais « 0 » ni « 0 % » ; éclairs / war est renseigné si le joueur a couru au moins une course contre eux, « - » sinon.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : adversaire à repérer dans le jeu de données
- [ ] OK [ ] KO

### CT-15.34 — Fiche circuit : classement complet des pilotes  📱 `#431`
- **Étapes** : 1. Classements (« Tout l'historique », « Amicaux » et « Officiels » cochés) › « Circuits » › « Île Choco 1 » ; « Équipe » ; dump de l'en-tête. 2. Carte « Pilotes sur ce circuit » › « Classement entier → » ; dump avec défilement → `t`. 3. Retour ; remonter en haut ; dump → `r`. 4. Retour aux Classements ; menu de saison « Saison 3 » ; décocher « Officiels » ; rouvrir « Île Choco 1 » ; dump avec défilement (en-tête, podium de « Pilotes sur ce circuit ») → `p`. 5. « Classement entier → » ; dump avec défilement → `f`. 6. Retour ; remonter en haut ; dump → `r2`.
- **Attendu** : `t` : titre « Pilotes sur ce circuit » ; chaque cellule porte « Joué » (manches sur le circuit, ≥ 3), « Winrate » et « Position moy. », positions croissantes ; « Larii » : Joué **350**, position **6,6** (`ATTENDUS.md`, 6,58) ; ni « Hope » (allié) ni « AFtt11 », « Louloutre », « Zρh » (sans war). `f` porte sur « Saison 3 » + « Amicaux » : ses 3 premières cellules = « Top 3 » de `p`, ses 3 dernières en ordre inverse = « Flop 3 » de `p`, aucune cellule n'a un « Joué » supérieur au « joué N fois » de l'en-tête de `p` ; le « Joué » de « Larii » est inférieur à 350. `r` et `r2` : retour sur la fiche (« Équipe », même en-tête qu'avant « Classement entier »), pas sur les Classements ni sur un écran vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.35 — Fiche circuit : classement complet des baggeurs  📱 `#431`
- **Étapes** : 1. Classements (« Tout l'historique », « Amicaux » et « Officiels » cochés) › « Circuits » › « Île Choco 1 » ; « Équipe » ; dump de l'en-tête. 2. Carte « Baggeurs sur ce circuit » › « Classement entier → » ; dump avec défilement → `t`. 3. Retour ; remonter en haut ; dump → `r`. 4. Retour aux Classements ; menu de saison « Saison 3 » ; décocher « Officiels » ; rouvrir « Île Choco 1 » ; dump avec défilement (en-tête, podium de « Baggeurs sur ce circuit ») → `p`. 5. « Classement entier → » ; dump avec défilement → `f`. 6. Retour ; remonter en haut ; dump → `r2`.
- **Attendu** : `t` : titre « Baggeurs sur ce circuit » ; chaque cellule porte « Joué », « Shocks » (≥ 1) et « Part », parts décroissantes ; somme des « Shocks » ≤ **82** (éclairs de l'équipe sur ce circuit, `ATTENDUS.md`), somme des « Part » ≤ 100 % ; « Hope » absent. `f` porte sur « Saison 3 » + « Amicaux » : ses 3 premières cellules = « Top 3 » de `p`, ses 3 dernières en ordre inverse = « Flop 3 » de `p`, aucune cellule n'a un « Joué » supérieur au « joué N fois » de l'en-tête de `p` ; somme des « Shocks » ≤ valeur « Shocks obtenus » de la fiche `p`. `r` et `r2` : retour sur la fiche (« Équipe », même en-tête qu'avant « Classement entier »), pas sur les Classements ni sur un écran vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.36 — Fiche circuit : classement complet des adversaires  📱 `#431`
- **Étapes** : 1. Classements (« Tout l'historique », « Amicaux » et « Officiels » cochés) › « Circuits » › « Île Choco 1 » ; « Équipe » ; dump de l'en-tête. 2. Carte « Adversaires sur ce circuit » › « Classement entier → » ; dump avec défilement → `t`. 3. Retour ; remonter en haut ; dump → `r`. 4. Retour aux Classements ; menu de saison « Saison 3 » ; décocher « Officiels » ; rouvrir « Île Choco 1 » ; dump avec défilement (en-tête, podium de « Adversaires sur ce circuit ») → `p`. 5. « Classement entier → » ; dump avec défilement → `f`. 6. Retour ; remonter en haut ; dump → `r2`.
- **Attendu** : `t` : titre « Adversaires sur ce circuit » ; chaque cellule porte un nom d'équipe, « Joué » (manches sur le circuit, ≥ 3), « Winrate » et « Score moyen » (écart signé), écarts décroissants. `f` porte sur « Saison 3 » + « Amicaux » : ses 3 premières cellules = « Top 3 » de `p`, ses 3 dernières en ordre inverse = « Flop 3 » de `p`, aucune cellule n'a un « Joué » supérieur au « joué N fois » de l'en-tête de `p` ; `f` diffère de `t` (« Joué » plus petits). `r` et `r2` : retour sur la fiche (« Équipe », même en-tête qu'avant « Classement entier »), pas sur les Classements ni sur un écran vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.37 — Fiche adversaire : liste complète des circuits et ses trois tris  📱🎯 `#431`
- **Étapes** : 1. Classements (« Tout l'historique », « Amicaux » et « Officiels » cochés) › « Adversaires » › « Butiteam » ; « Équipe ». 2. Carte « Circuits contre eux » › « Classement entier → » ; dump avec défilement → `o`. 3. Tri « Winrate » ; dump → `w`. 4. Tri « Score moy. » ; dump → `s`. 5. Retour ; dump → `r`. 6. « Joueur » ; « Classement entier → » ; tri « Position » ; dump → `pos`. 7. Retour deux fois jusqu'aux Classements ; menu de saison « Saison 3 » ; décocher « Officiels » ; rouvrir « Butiteam » ; « Équipe » ; tri « Occurrences » ; dump avec défilement (en-tête, podium) → `p`. 8. « Classement entier → » ; dump avec défilement → `f`. 9. Retour ; remonter en haut ; dump → `r2`.
- **Attendu** : titre « Circuits contre eux » ; chaque cellule porte « Joué », « Winrate » et « Score moyen » (« Position moy. » dans `pos`). `o` : « Joué » décroissants. `w` : winrates décroissants, aucun « Joué » < 3. `s` : écarts décroissants, aucun « Joué » < 3. `pos` : positions **croissantes**, aucun « Joué » < 3. `r` : fiche « Équipe », sélecteur de la carte resté sur « Score moy. » (tri partagé avec la liste). `f` : « Saison 3 » + « Amicaux » ; ses 3 premières cellules = « Plus joués » de `p`, aucun « Joué » supérieur au nombre de confrontations de l'en-tête de `p` (inférieur à **106**, total de `ATTENDUS.md`), « Joué » plus petits que dans `o`. `r2` : retour sur la fiche, même en-tête que `p`.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.38 — Fiche adversaire : classement complet des pilotes  📱 `#431` `#492`
- **Étapes** : 1. Classements (« Tout l'historique », « Amicaux » et « Officiels » cochés) › « Adversaires » › « Butiteam » ; « Équipe » ; dump de l'en-tête. 2. Carte « Pilotes contre eux » › « Classement entier → » ; dump avec défilement → `t`. 3. Retour ; remonter en haut ; dump → `r`. 4. Retour aux Classements ; menu de saison « Saison 3 » ; décocher « Officiels » ; rouvrir « Butiteam » ; dump avec défilement (en-tête, podium de « Pilotes contre eux ») → `p`. 5. « Classement entier → » ; dump avec défilement → `f`. 6. Retour ; remonter en haut ; dump → `r2`.
- **Attendu** : `t` : titre « Pilotes contre eux » ; chaque cellule porte « Joué » (wars contre eux avec au moins une course courue, ≤ **106**, `ATTENDUS.md`), « Winrate » et « Position moy. », positions croissantes ; « Larii » : Joué **95**, position **6,1** (6,083, toutes courses, recalculée sur `test-data/wars.json`) ; ni « Hope » (allié) ni « AFtt11 », « Louloutre », « Zρh » (sans war). `f` porte sur « Saison 3 » + « Amicaux » : ses 3 premières cellules = « Top 3 » de `p`, ses 3 dernières en ordre inverse = « Flop 3 » de `p`, aucune cellule n'a un « Joué » supérieur au nombre de confrontations de l'en-tête de `p` ; le « Joué » de « Larii » est inférieur à celui de `t`. `r` et `r2` : retour sur la fiche (« Équipe », même en-tête qu'avant « Classement entier »), pas sur les Classements ni sur un écran vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.39 — Fiche adversaire : classement complet des baggeurs  📱 `#431` `#492`
- **Étapes** : 1. Classements (« Tout l'historique », « Amicaux » et « Officiels » cochés) › « Adversaires » › « Butiteam » ; « Équipe » ; dump de l'en-tête. 2. Carte « Baggeurs contre eux » › « Classement entier → » ; dump avec défilement → `t`. 3. Retour ; remonter en haut ; dump → `r`. 4. Retour aux Classements ; menu de saison « Saison 3 » ; décocher « Officiels » ; rouvrir « Butiteam » ; dump avec défilement (en-tête, podium de « Baggeurs contre eux ») → `p`. 5. « Classement entier → » ; dump avec défilement → `f`. 6. Retour ; remonter en haut ; dump → `r2`.
- **Attendu** : `t` : titre « Baggeurs contre eux » ; chaque cellule porte « Joué » (wars contre eux avec au moins une course courue), « Shocks » (≥ 1, toutes courses, wars partielles comprises) et « Part » (rapportée à tous les éclairs de l'équipe contre eux), parts décroissantes ; « Larii » : Joué **95**, Shocks **44**, Part **16,79 %** (44 / 262) ; « Nosta » : **47** / **42** / **16,03 %** ; « Guyal » : **66** / **27** / **10,31 %** (parts à 0,01 près ; recalculé sur `test-data/wars.json`) ; somme des « Shocks » ≤ valeur « Shocks obtenus » de la fiche, somme des « Part » ≤ 100 % ; « Hope » absent. `f` porte sur « Saison 3 » + « Amicaux » : ses 3 premières cellules = « Top 3 » de `p`, ses 3 dernières en ordre inverse = « Flop 3 » de `p`, aucune cellule n'a un « Joué » supérieur au nombre de confrontations de l'en-tête de `p` ; somme des « Shocks » ≤ « Shocks obtenus » de la fiche `p` ; dans `f`, « Larii » : Joué **19**, Shocks **11**, Part **21,15 %** (11 / 52). `r` et `r2` : retour sur la fiche (« Équipe », même en-tête qu'avant « Classement entier »), pas sur les Classements ni sur un écran vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.40 — « Classement entier » depuis Stats › Équipe : circuits et adversaires  📱🎯 `#431` `#452`
- **Étapes** : 1. Stats › « Équipe », « Tout l'historique », « Amicaux » et « Officiels » cochés ; carte « Meilleurs / pires circuits » › « Classement entier → » ; dump avec défilement → `co`. 2. Tri « Winrate » ; remonter en haut ; dump → `cw`. 3. Tri « Score » ; dump → `cs`. 4. Retour ; dump. 5. Carte « Meilleurs / pires adversaires » › « Classement entier → » ; dump → `ao`. 6. Tri « Winrate » ; dump → `aw`. 7. Tri « Score » ; dump → `as`. 8. Retour ; menu de saison « Saison 3 » ; décocher « Officiels » ; dump avec défilement des podiums circuits et adversaires (tri « Occurrences ») → `p`. 9. « Classement entier → » des circuits ; dump ; retour. 10. « Classement entier → » des adversaires ; dump ; retour.
- **Attendu** (`ATTENDUS.md` § Roster 3931) : `co` : « Île Choco 1 » en tête (Joué **382**, winrate 51,05 %), puis Joué **348** et **343**. `cw` : « Trophéopolis » (71,43 %), « Cité Fleur-de-Sel 2 » (70 %), « Stade Wario » (65,62 %) en tête ; aucun « Joué » < 3. `cs` : écarts signés décroissants, aucun « Joué » < 3. `ao` : « Butiteam » (106, 51,89 %), « Dash Team » (65, 53,85 %), « Hades » (45, 33,33 %) en tête. `aw` : « Arcanum Spearhead » (100 %) en tête, aucun « Joué » < 3. `as` : écarts signés décroissants, aucun « Joué » < 3. Étapes 9 et 10 : les 3 premières cellules de chaque liste = « Plus joués » / « Plus affrontés » de `p`, « Joué » plus petits que dans `co` / `ao`. Chaque retour ramène sur Stats › « Équipe » (« Saison 3 » et « Amicaux » conservés après 9 et 10).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.41 — Position moyenne identique entre podium et classement entier  📱  `#520`
- **Étapes** : 1. Relever la position moyenne d'un circuit dans le podium Stats. 2. Ouvrir le classement entier.
- **Attendu** : les deux valeurs sont identiques.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-15.42 — Tri et période transmis au classement entier  📱 `#492`
- **Étapes** : 1. Stats : choisir un tri et une période. 2. « Classement entier → ».
- **Attendu** : le classement entier reprend le tri et la période choisis.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-15.43 — Fiche circuit en mode Joueur  📱
- **Étapes** : 1. Fiche circuit ; basculer en vue Joueur ; comparer avec la vue Équipe.
- **Attendu** : éclairs et bilan sont ceux du joueur ; score et position d'équipe sont inchangés.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-15.44 — Classements › Joueurs : homonymes membre et allié  📱🎯  `#520`
- **Étapes** : 1. Un membre et un allié de même nom affiché, chacun en tête de sa section. 2. Classements › « Joueurs ».
- **Attendu** : aucun crash.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : homonymie à préparer
- [ ] OK [ ] KO

### CT-15.45 — Classements triés par winrate ou score sans aucune entrée à 3 occurrences  📱🎯  `#534`
- **Étapes** : 1. Session `S-Matrice` 62790 iKamZ (équipe 3266) ; Classements ; « Saison 2 » (ou « Saison 3 »). 2. Sur chaque onglet, trier par winrate puis par score ; dumps.
- **Attendu** : chaque onglet concerné affiche « Pas encore assez de données pour ce classement ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.46 — Changement d'onglet dans Classements : réglages remis à zéro  📱
- **Étapes** : 1. Classements › « Joueurs » ; saisir une recherche, trier par winrate, monter le curseur « Minimum ». 2. Passer sur « Circuits » ; dump.
- **Attendu** : recherche vide, tri par nombre, « Minimum : 1 ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.47 — Course à égalité 41 – 41  📱🎯

- **Étapes** : 1. War contenant une course à 41 – 41 (à créer). 2. Ouvrir la fiche de ce circuit ; dump. 3. Lire « Courses gagnées » avant et après l'ajout de la war.
- **Attendu** : la course compte comme « nulle » dans le bilan de la fiche circuit et n'est pas comptée dans « Courses gagnées ».
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée` · **Grappe** : `G-LECTURE` · **Raison** : situation de données à créer
- [ ] OK [ ] KO

### CT-15.48 — Classements › Joueurs : joueur aux seules wars partielles  📱🎯

- **Étapes** : 1. Joueur n'ayant que des wars partielles, avec au moins un éclair (cf. CT-14.32). 2. Classements › « Joueurs » ; dump. 3. Stats › « Équipe » › « Meilleurs baggeurs » ; dump.
- **Attendu** : il est absent du classement des joueurs et présent dans « Meilleurs baggeurs ».
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée` · **Grappe** : `G-LECTURE` · **Raison** : situation de données à créer
- [ ] OK [ ] KO

### CT-15.49 — Classements : curseur à 2 et entrées sous le seuil  📱🎯

- **Étapes** : 1. Sélection où toutes les entrées ont moins de 3 occurrences (ex. équipe 3266, « Saison 2 ») ; tri « Winrate » ; curseur « Minimum : 2 » ; dump.
- **Attendu** : un message d'état vide est affiché : « Aucun résultat » (même quand c'est le seuil de 3 qui vide la liste).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

---

## 16. Annuaire

> **Périmètre** : Recherche de joueurs et d'équipes MKCentral, profils. Sauf mention, session `C-Leader` Larii (18595, équipe 874) ; accès : icône loupe de la barre d'en-tête (« Rechercher ») › écran « Registre » ; onglets « Joueurs » / « Équipes ». La recherche de joueurs interroge MKCentral en lecture seule (production) ; la recherche d'équipes porte sur les équipes synchronisées localement. Chaque lecture = un `uiautomator dump`.

### CT-16.1 — Onglets Joueurs / Équipes  📱 `#310` `#452`
- **Étapes** : 1. Appuyer sur la loupe ; dump → `j`. 2. Taper « lar » dans le champ de l'onglet « Joueurs ». 3. Appuyer sur « Équipes » ; dump → `e`. 4. Taper « Dash » dans le champ ; dump. 5. Revenir sur « Joueurs » ; dump → `j2`.
- **Attendu** : `j` et `e` contiennent les deux onglets « Joueurs » et « Équipes » (celui de l'écran actif sélectionné) ; `e` contient un champ de recherche **vide** (indépendant de celui des joueurs) ; `j2` contient toujours « lar » dans son champ.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.2 — Recherche de joueurs : seuil et résultats  📱 `#310`
- **Étapes** : 1. Registre › « Joueurs » ; taper « la » ; attendre 3 s ; dump → `d2`. 2. Taper « r » (soit « lar ») ; attendre 10 s ; dump → `d3`. 3. Faire défiler jusqu'en bas deux fois (les 2 pages sont déjà chargées) (`input swipe`), dump à chaque fois → `p1`, `p2`.
- **Attendu** : `d2` : aucune ligne de résultat ; `d3` : au moins un résultat (ex. « Larii ») ; `p1` / `p2` : les lignes des 2 pages, arrivées ensemble, défilent et **aucun pseudo/id n'apparaît deux fois** sur l'ensemble des dumps.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.3 — Recherche de joueurs : aucun résultat  📱🎯 `#270` `#310` `#448`
- **Étapes** : 1. Registre › « Joueurs » ; taper « zzzqxwv » ; dump à 0,5 s → `t0`. 2. Dump à 15 s → `t1`.
- **Attendu** : `t0` contient un indicateur de chargement (nœud `ProgressBar`) ; `t1` ne contient plus de `ProgressBar` et contient « Aucun résultat » ; ni écran vide, ni spinner infini.
- **Constat recette 20/12** : KO. L'écran reste vide : ni spinner ni message.
- **Note #270** : loader puis « Aucun résultat » (`SearchStatus`). La recherche est plafonnée à 2 pages de résultats.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.4 — Recherche de joueurs : hors-ligne  📱🎯 `#270` `#310`
- **Étapes** : 1. Registre › « Joueurs » ; mode avion on ; attendre 3 s. 2. Taper « lar » ; dump à 0,5 s → `t0` ; dump à 15 s → `t1`. 3. Mode avion off ; attendre 5 s ; effacer puis retaper « lar » ; attendre 10 s ; dump → `t2`.
- **Attendu** : `t0` : `ProgressBar` présent ; `t1` : « Erreur réseau, réessaie » et plus de `ProgressBar` ; `pidof` non vide ; `t2` : au moins un résultat (reprise normale).
- **Constat recette 20/12** : KO. Aucun loader ni message d'erreur : rien n'informe l'utilisateur.
- **Note #270** : loader puis « Erreur réseau, réessaie » si la 1ʳᵉ page échoue.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-16.5 — Profil d'un joueur hors équipe  📱 `#310` `#452`
- **Étapes** : 1. Session `C-Admin` Guyal (5052) ; Registre › « Joueurs » ; taper « Gohna » ; appuyer sur le résultat (12374, équipe 2601) ; dump → `fiche`. 2. Appuyer sur « Ajouter en tant qu'allié » ; attendre 3 s ; dump. 3. Profil › « Équipe » › « Alliés » ; dump → `allies`. 4. Retirer l'allié ajouté (`DELETE <RTDB>/newAllies/874/12374.json`). 5. Session `C-Membre` AFtt11 (71991) (la connexion resynchronise) ; ouvrir la même fiche ; dump → `membre`.
- **Attendu** : `fiche` : pseudo « Gohna », pays, équipe (2601) ; « Ajouter en tant qu'allié » présent ; après 2 : le dump contient « Ce joueur est un allié de l'équipe » (bouton absent) ; `allies` : « Gohna » listé ; `membre` : **pas** de bouton « Ajouter en tant qu'allié ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `C-Membre`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.6 — Profil d'un joueur : champs MKCentral manquants  📱🎯 `#310`
- **Étapes** : 1. Registre › « Joueurs » ; chercher et ouvrir un joueur sans avatar (ex. « mattias08 », 54894, ou « Hope », 16304) ; dump + capture. 2. Ouvrir un joueur sans pays ni équipe MKCentral (repéré dans les résultats du registre) ; dump + capture.
- **Attendu** : aucun dump ne contient « null » ; `pidof` non vide ; les champs sans valeur ne sont pas affichés (pas de libellé orphelin). **Verdict humain sur captures** : initiales à la place de l'avatar, pas de zone vide ni cassée (cf. CT-3.6).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `C-SansAvatar` · **Grappe** : `G-LECTURE` · **Raison** : zones vides et avatar de repli jugés sur capture ; absence de « null » assertable
- [ ] OK [ ] KO

### CT-16.7 — Recherche d'équipes : nom, tag, locale  📱 `#310` `#452` `#521`
- **Étapes** : 1. Registre › « Équipes » ; taper « dash » ; dump → `a`. 2. Effacer ; taper « DASH » ; dump → `b`. 3. Effacer ; taper le tag de « Dash Team » (visible dans `a`) en minuscules puis majuscules ; dumps → `c`, `d`. 4. Mode avion on ; effacer ; taper « butiteam » ; dump → `e`. 5. Mode avion off. 6. Taper le nom puis le tag d'un roster d'une équipe multi-roster, distincts de ceux de l'équipe ; dumps → `f`, `g`.
- **Attendu** : `a` = `b` et contiennent « Dash Team » ; `c` = `d` contiennent « Dash Team » ; `e` contient « Butiteam » **sans réseau** (équipes synchronisées localement) ; seules des équipes de 6 joueurs ou plus sont proposées (aucune équipe de moins de 6 joueurs dans les résultats) ; `f` et `g` contiennent l'équipe qui porte ce roster.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-16.8 — Profil d'équipe (Annuaire)  📱 `#310` `#344` `#452`
- **Étapes** : 1. Registre › « Équipes » ; taper « dash » ; appuyer sur « Dash Team » ; dump + capture → `eq`. 2. Appuyer sur un joueur de la fiche ; dump → `jo`. 3. `adb shell input keyevent KEYCODE_BACK` ; dump → `retour1`. 4. `KEYCODE_BACK` ; dump → `retour2`. 5. `KEYCODE_BACK` ; dump → `retour3`.
- **Attendu** : `eq` : titre « Profil équipe », nom, rosters et joueurs ; `jo` : le pseudo choisi ; `retour1` = `eq` ; `retour2` = liste « Équipes » filtrée **et** champ de recherche contenant « dash » (requête conservée, pas le placeholder) ; `retour3` : sortie du Registre. **Verdict humain sur capture** : fiche équipe lisible (logo, rosters).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : logo et mise en page jugés sur capture ; navigation de retour assertable
- [ ] OK [ ] KO

### CT-16.9 — Recherche de joueurs : dernier terme gagnant  📱 `#118` `#192` `#310` `#452`
- **Étapes** : 1. Registre › « Joueurs » ; taper « mar » puis, sans attendre (< 300 ms), « io » (soit « mario »). 2. Attendre 15 s ; dump → `a`. 3. Profil › « Équipe » › « Alliés » › « Ajouter un allié » ; répéter 1 et 2 dans le champ de recherche du bottomsheet ; dump → `b`.
- **Attendu** : `a` et `b` : le champ contient « mario » et **toutes** les lignes de résultat contiennent « mario » (insensible à la casse) ; aucune ligne propre à « mar » seul (ex. « Marss », « Mark ») n'est présente.
- **Constat recette 20/12** : OK mais la recherche dans le registre joueurs est **extrêmement lente** : optimiser (cf. CT-16.13).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.10 — Recherche : debounce et seuil de 3 caractères  📱🧰 `#118` `#310`
- **Étapes** : 1. `adb logcat -c` ; Registre › « Joueurs » ; taper « m », « ma » (1 s entre chaque) ; `adb logcat -d | grep -c -i "mkcentral"` → `n1`. 2. Taper en continu « rio » (150 ms entre chaque caractère) puis s'arrêter ; attendre 10 s ; `adb logcat -d | grep -c -i "mkcentral"` → `n2`. 3. Taper un 4ᵉ caractère puis un 5ᵉ en moins de 300 ms ; attendre 10 s ; compteur → `n3`.
- **Attendu** : `n1` = 0 (aucune requête sous 3 caractères) ; `n2 − n1` = **1 ou 2 requêtes** (une par page) pour la recherche stabilisée, pas une par caractère ; `n3 − n2` = 1 ou 2 (la précédente est annulée à l'arrivée du nouveau terme).
- **Constat recette 20/12** : Debounce difficile à observer car la recherche est très lente.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : le build debug ne garantit pas de journal HTTP : si `logcat` est muet, un proxy sur l'hôte (`P-Proxy`, mitmproxy, § 0.1) est nécessaire et le comptage est confirmé par un humain
- [ ] OK [ ] KO

### CT-16.11 — Fiche équipe : alliés déjà présents exclus  📱 `#118` `#192` `#310` `#345` `#452`
- **Étapes** : 1. Session `C-Admin` Guyal ; Profil › « Équipe » › « Alliés » ; dump → `liste` (ex. « Hope », « mattias08 »). 2. Appuyer sur « Ajouter un allié » ; taper « Hope » ; attendre 10 s ; dump (page 1) ; défiler ; dump (page 2). 3. Idem avec « mattias » .
- **Attendu** : « Hope » (16304) et « mattias08 » (54894), déjà alliés de l'équipe 874, n'apparaissent sur **aucune** page de résultats, première page comprise (exclusion par id, jamais par nom) ; d'autres joueurs au pseudo voisin, eux, apparaissent.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.12 — Annuaire : la recherche joueurs ne vide pas Équipes  📱 `#192` `#310` `#452`
- **Étapes** : 1. Registre › « Joueurs » ; taper « lar » ; attendre 10 s. 2. Appuyer sur « Équipes » ; dump.
- **Attendu** : la liste « Équipes » contient les équipes synchronisées (« Dash Team », « Butiteam », « Hades »…), champ de recherche vide ; elle n'est ni vide ni filtrée par « lar ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.13 — Recherche de joueurs : temps de réponse  📱🎯 `#118` `#310` `#452`
- **Étapes** : 1. Registre › « Joueurs » ; noter l'heure `t0` (`adb shell date +%s`) ; taper « mar ». 2. Relever le dump toutes les secondes jusqu'à l'apparition d'une ligne de résultat → `t1` (heure) ; vérifier la présence d'un `ProgressBar` entre-temps. 3. Répéter dans l'ajout d'allié (Profil › « Équipe » › « Alliés » › « Ajouter un allié »).
- **Attendu** : `t1 − t0` ≤ **10 s** ; un `ProgressBar` visible pendant l'attente ; l'app répond aux frappes (aucun dump manqué ni ANR). Un dépassement est un KO (performance à optimiser).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.14 — Annuaire : glissement entre onglets et retour  📱 `#441` `#447`
- **Étapes** : 1. Annuaire ; glisser d'un onglet à l'autre. 2. Ouvrir un profil joueur, attendre 10 s, revenir.
- **Attendu** : l'onglet sélectionné suit le contenu ; recherche et résultats conservés.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.15 — Sa propre fiche ouverte depuis l'Annuaire  📱
- **Étapes** : 1. Session `C-Leader` Larii ; loupe › « Joueurs » ; chercher « Larii » ; ouvrir la fiche ; dump.
- **Attendu** : ni réglages, ni « Ajouter en tant qu'allié », ni bouton de changement de rôle.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

---

## 17. Profil, équipe, rôles et droits

> **Périmètre** : Onglets Joueur et Équipe, alliés, rôles, matrice des droits, multi-roster. Sauf mention, session `C-Leader` Larii (18595, équipe 874, roster 3931), onglet Profil ; sous-onglets « Joueur » / « Équipe » ; dans « Équipe » : « Membres » / « Alliés » ; lignes de réglages « Rafraîchir les données », « Notifications », « Multi-roster », « Démarrer une nouvelle saison » ; bouton « Ajouter un allié » (onglet Équipe, Alliés) ; bouton « Ajouter en tant qu'allié » et « Basculer en tant que membre » / « Basculer en tant qu'admin » (fiche d'un joueur). Rôles du jeu de test : `users.json` (Larii et Marss Leader, Guyal et Nosta Admin, les autres Membres). Lecture RTDB : `GET <URL RTDB stats-mkworld-debug>/users/874.json`. Chaque lecture = un `uiautomator dump`.

### CT-17.1 — Onglet Joueur : carte et informations  📱 `#311`
- **Étapes** : 1. Profil › « Joueur » ; dump + capture.
- **Attendu** : le dump contient le pseudo « Larii », « Profil MKCentral », puis les libellés « Équipe », « Membre depuis », « Code ami », « Discord », « Inscription » et « Rôle » avec la valeur « Leader » ; le nom de l'équipe 874 et son tag. **Verdict humain sur capture** : photo ou initiales, pays, pastille de rôle et bio lisibles.
- **Note** : les libellés d'informations et le badge MKCentral sont en majuscules dans le dump (« MEMBRE DEPUIS », « PROFIL MKCENTRAL ») : comparer sans tenir compte de la casse.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : photo, pastille et bio jugées sur capture ; libellés et valeurs assertables
- [ ] OK [ ] KO

### CT-17.2 — Champs absents  📱🎯 `#311`
- **Prérequis** : **C-SansAvatar**, joueur sans bio, sans pays, sans code ami.
- **Étapes** : 1. Session `C-SansAvatar` mattias08 (54894) ; Profil › « Joueur » ; dump + capture. 2. Session Hope (16304) ; idem.
- **Attendu** : aucun dump ne contient « null » ; les libellés dont la valeur est absente sont masqués ou affichent un tiret ; `pidof` non vide. **Verdict humain sur captures** : initiales à la place de la photo, pas de zone cassée (cf. CT-3.5, CT-2.8).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-SansAvatar` · **Grappe** : `G-LECTURE` · **Raison** : zones vides jugées sur capture ; absence de « null » assertable
- [ ] OK [ ] KO

### CT-17.3 — Version et dernière synchronisation  📱 `#311`
- **Étapes** : 1. `adb shell dumpsys package fr.harmoniamk.statsmkworld | grep versionName` → `vn`. 2. Profil ; défiler jusqu'au pied de page ; dump → `d1` (ligne « Dernière mise à jour : … »). 3. Attendre 70 s ; appuyer sur « Rafraîchir les données » ; attendre la fin (plus de « Récupération… ») ; dump → `d2`.
- **Attendu** : `d1` contient `vn` (version installée) ; `d2` contient `vn` et une date/heure « Dernière mise à jour » **postérieure** à celle de `d1`.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.4 — Onglet Équipe : carte et informations  📱 `#311`
- **Étapes** : 1. Profil › « Équipe » ; dump + capture ; relever les compteurs « Membres » et « Alliés ». 2. Sous-onglet « Membres » : compter les joueurs (dumps avec défilement). 3. Sous-onglet « Alliés » : compter.
- **Attendu** : le dump contient « Équipe MKCentral », le nom, le tag, « Créée le » ; compteur « Membres » = **17**, « Alliés » = **10** (`users.json` / `newAllies.json`) = nombres de lignes des listes. **Verdict humain sur capture** : logo (ou tag) et bio.
- **Note** : les libellés d'informations et le badge MKCentral sont en majuscules dans le dump (« MEMBRE DEPUIS », « PROFIL MKCENTRAL ») : comparer sans tenir compte de la casse.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : logo jugé sur capture ; compteurs et listes assertables
- [ ] OK [ ] KO

### CT-17.5 — Membres : groupés par roster, rôles réels  📱 `#311`
- **Prérequis** : **E-Multi**.
- **Étapes** : 1. Session `E-Multi` 28695 Sheidow (Leader, équipe 2601) ; Profil › « Équipe » › « Membres » ; dump + capture (avec défilement). 2. Appuyer sur « Fraude » ; dump ; retour.
- **Attendu** : les membres sont regroupés par roster (4642 : 12 joueurs dont « Sheidow », 4217 : 11 dont « Fraude » et « Kuru », 3963 : 4) ; « Sheidow », « Aqua », « Daisam », « Kuru », « Aruo » et « Yotano » : rôle « Leader » (leaders MKCentral), « Fraude » : « Admin » (« Leader » s'il est manager : à vérifier), les autres « Membre » (un manager serait « Leader ») ; l'appui sur un membre ouvre sa fiche. **Verdict humain sur capture** : pastilles Leader (or), Admin (bleu), Membre (blanc).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : couleurs des pastilles jugées sur capture ; regroupement et libellés de rôle assertables
- [ ] OK [ ] KO

### CT-17.6 — Alliés : liste vide  📱🎯 `#311` `#452` `#521`
- **Prérequis** : équipe sans allié.
- **Étapes** : 1. `T-Dédiée` : `DELETE <RTDB>/newAllies/3240.json` ; session `C-Leader` Hope (16304) ; synchro (« Rafraîchir les données »). 2. Profil › « Équipe » › « Alliés » ; dump + capture → `leader`. 3. Session `C-Membre` mattias08 (54894) ; même écran ; dump → `membre`. 4. Réimporter `/newAllies/3240`.
- **Attendu** : `leader` : « Aucun allié pour le moment », aucune ligne d'allié, bouton « Ajouter un allié » présent ; `membre` : même état vide, bouton **absent**. **Verdict humain sur capture** : état vide lisible.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `C-Membre`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF` · **Raison** : lisibilité de l'état vide jugée sur capture ; liste et bouton assertables
- [ ] OK [ ] KO

### CT-17.7 — Ajouter un allié : nominal et échec  📱 `#270` `#311` `#448` `#452` `#520`
- **Étapes** : 1. Profil › « Équipe » › « Alliés » › « Ajouter un allié » ; taper « Gohna » ; attendre 10 s ; appuyer sur le résultat « Gohna » ; dump → `ok`. 2. Rouvrir « Ajouter un allié » ; dump → `reouvert`. 3. Mode avion on ; taper « Phenix » (résultat déjà chargé : rechercher d'abord en ligne puis couper) ; appuyer sur « Phenix » ; dump + capture → `echec` ; mode avion off. 4. Supprimer l'allié ajouté (`DELETE <RTDB>/newAllies/874/12374.json`).
- **Attendu** : `ok` : « Gohna » est dans la liste « Alliés » ; `reouvert` : champ de recherche **vide** et aucun résultat (l'allié tout juste ajouté n'est plus proposé) ; `echec` : le bottomsheet est fermé, « Phenix » **absent** des alliés ; **verdict humain sur capture** : toast « Échec de l'ajout de l'allié ».
- **Constat recette 20/12** : KO. En cas d'échec il ne se passe rien. De plus la recherche et le contenu du bottomsheet ne sont pas réinitialisés (l'allié ajouté reste présent dans la recherche).
- **Note #270** : échec → toast + fermeture du bottomsheet ; champ et résultats vidés à chaque ouverture, depuis le Profil.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : toast d'échec éphémère absent du dump : à juger sur capture ; reste assertable
- [ ] OK [ ] KO

### CT-17.8 — Ajouter un allié déjà membre ou déjà allié  📱🎯 `#311` `#345` `#452`
- **Étapes** : 1. Profil › « Équipe » › « Alliés » › « Ajouter un allié » ; taper « Hope » (déjà allié) ; dump → `a`. 2. Taper « Guyal » (déjà membre) ; dump → `b`. 3. Registre › « Joueurs » › « Hope » ; ouvrir la fiche ; dump → `fa`. 4. Registre › « Joueurs » › « Guyal » ; dump → `fb`.
- **Attendu** : `a` et `b` : aucune ligne « Hope » / « Guyal » dans les résultats, membres comme alliés exclus par id (cf. CT-16.11) ; `fa` : « Ce joueur est un allié de l'équipe » et **pas** de bouton « Ajouter en tant qu'allié » ; `fb` : pas de bouton « Ajouter en tant qu'allié ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.9 — Ajout d'allié : pas de réécriture parasite  📱🔥 `#190` `#311` `#452`
- **Étapes** : 1. Profil › « Équipe » › « Alliés » › « Ajouter un allié » › « Gohna » ; dump → `a1` (l'écran Équipe reste ouvert). 2. `curl -sD - <RTDB>/newAllies/874/12374.json -H 'X-Firebase-ETag: true'` → `etag1`. 3. « Rafraîchir les données » ; attendre la fin ; dump → `a2` ; `curl` identique → `etag2`. 4. Console Firebase › Usage : volume d'écritures (si disponible). 5. `DELETE …/12374.json`. 6. Répéter 1 à 3 depuis une fiche joueur du Registre (« Gohna » › « Ajouter en tant qu'allié »).
- **Attendu** : `a1` et `a2` : la liste « Alliés » contient « Gohna » **une seule fois** et l'écran Équipe n'est **pas** refermé automatiquement ; `etag1` = `etag2` et le nœud reste identique (pas de doublon de clé) ; écritures supplémentaires à confirmer par un humain dans la console (une réécriture identique est invisible en REST).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : une réécriture à valeur identique ne change ni le nœud ni l'ETag : l'absence d'écriture se confirme dans l'onglet Usage de la console (accès humain)
- [ ] OK [ ] KO

### CT-17.10 — Ajouts successifs  📱 `#190` `#311` `#452`
- **Étapes** : 1. Profil › « Équipe » › « Alliés » (10 alliés) ; ajouter successivement « Gohna », « key » et « Phenix » (« Ajouter un allié », recherche, résultat). 2. Dump → `apres`. 3. « Rafraîchir les données » ; dump → `refresh`. 4. `GET <RTDB>/newAllies/874.json?shallow=true`. 5. Supprimer les 3 nœuds (`DELETE …/12374`, `…/43429`, `…/251`).
- **Attendu** : `apres` et `refresh` : **13** alliés, chacun une seule fois ; REST : 13 clés (10 + 3), aucune dupliquée.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.11 — Ajout d'allié : deux points d'entrée, même comportement  📱🧰 `#190` `#311` `#452` `#520`
- **Étapes** : 1. Point (a) : Registre › « Joueurs » › « Gohna » › « Ajouter en tant qu'allié » ; dump ; `GET newAllies/874/12374.json` ; `DELETE`. 2. Point (b) : Profil › « Équipe » › « Alliés » › « Ajouter un allié » › « Gohna » ; dump ; `GET` ; `DELETE`. 3. Répéter (a) puis (b) avec mode avion on ; capture à chaque échec.
- **Attendu** : (a) et (b) donnent le même résultat en ligne (« Gohna » en allié, nœud créé avec `role` 0) ; hors-ligne : rien d'ajouté (nœud absent). **Verdict humain sur captures** : toast « Échec de l'ajout de l'allié » dans les deux cas.
- **Remarque** : L'outil Debug ne permet plus d'ajouter un allié (point d'entrée retiré).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : toast d'échec éphémère absent du dump : à juger sur capture ; création / absence du nœud assertables
- [ ] OK [ ] KO

### CT-17.12 — Changer le rôle : droits  📱🎯 `#311` `#374`
- **Étapes** : 1. Session `C-Leader` Marss ; Profil › « Équipe » › « Membres » ; ouvrir « Aiko » (Membre) ; dump → `l_membre`. 2. Ouvrir « Arthug » (Admin posé par `rtdb.py`, § 0.1) ; dump → `l_admin`. Ouvrir « Guyal » (leader/manager MKCentral) ; dump → `l_guyal`. 3. Ouvrir « Nosta » (Leader) ; dump → `l_leader`. 4. Session `C-Admin` Arthug (6108, § 0.1) ; ouvrir « Aiko », « Nosta », « Marss » ; dumps → `a_*`. 5. Session `C-Membre` AFtt11 ; ouvrir « Aiko » ; dump → `m`.
- **Attendu** : `l_membre` contient « Basculer en tant qu'admin » ; `l_admin` contient « Basculer en tant que membre » ; `l_leader` et `l_guyal` n'en contiennent **aucun** (leader/manager MKCentral = Leader, rôle 2 répercuté en RTDB) ; tous les dumps `a_*` et `m` ne contiennent ni « Basculer en tant qu'admin » ni « Basculer en tant que membre ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre`, `C-Admin`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.13 — Matrice des droits par rôle  📱🎯 `#311` `#207` `#452`
- **Étapes** : 1. Pour chaque session (`C-Membre` AFtt11, `C-Admin` Arthug, `C-Leader` Marss) : (a) onglet Wars ; dump ; (b) Profil › « Équipe » › « Alliés » ; dump ; (c) fiche du Registre (« Gohna ») ; dump ; (d) fiche d'un Membre (« Aiko ») ; dump ; (e) Profil › « Équipe » ; dump (ligne « Démarrer une nouvelle saison »). 2. Remplir la matrice des présences.
- **Attendu** : Membre : « + » (Wars), « Ajouter un allié », « Ajouter en tant qu'allié », « Basculer… » et « Démarrer une nouvelle saison » **tous absents** ; Admin : « + », « Ajouter un allié » et « Ajouter en tant qu'allié » **présents**, « Basculer… » et « Démarrer une nouvelle saison » absents ; Leader : **tout présent**.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre`, `C-Admin`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.14 — Manager MKCentral = Leader  📱🔥🎯 `#311` `#374`
- **Prérequis** : compte manager (non leader) d'une équipe MKCentral.
- **Étapes** : 1. Se connecter (OAuth Discord) avec le compte manager ; attendre « Momentum ». 2. Profil › « Joueur » ; dump + capture. 3. Profil › « Équipe » › « Membres » ; dump ; ouvrir sa propre fiche ; dump.
- **Attendu** : la pastille de rôle du profil « Joueur » et la ligne du manager dans « Membres » valent « Manager » (et « Leader » pour un leader MKCentral ; role = 2 en RTDB dans les deux cas, y compris pour un Admin RTDB devenu manager) ; le dump « Équipe » contient « Démarrer une nouvelle saison » (droits Leader, nouvelle saison comprise).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : exige un compte manager MKCentral réel non leader et l'OAuth Discord, non simulables (§ 0.7) ; les droits d'un Leader sont couverts par CT-17.13
- [ ] OK [ ] KO

### CT-17.15 — Bascule de rôle : avatar conservé  📱 `#190` `#107` `#311`
- **Prérequis** : C-Admin / C-Leader ; joueur cible **avec photo**.
- **Étapes** : 1. `T-Dédiée` : session `C-Leader` Hope (16304, équipe 3240) ; Profil › « Équipe » › « Membres » › « citystar » (20624, avec photo) ; capture + dump → `avant`. 2. Appuyer sur « Basculer en tant qu'admin » ; attendre 3 s ; capture + dump → `apres` ; `GET <RTDB>/users/3240/20624.json`. 3. Appuyer sur « Basculer en tant que membre » ; dump ; `GET`. 4. Réimporter `/users/3240`.
- **Attendu** : `avant` : rôle « Membre » ; `apres` : rôle « Admin » et le nœud `role` = **1** ; après 3 : « Membre » et `role` = **0**. **Verdict humain sur captures** : la photo reste affichée avant et après, la pastille de rôle change de couleur et de libellé.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF` · **Raison** : photo et couleur jugées sur capture ; rôle écrit assertable
- [ ] OK [ ] KO

### CT-17.16 — Libellés et couleurs des rôles  📱 `#107` `#311`
- **Étapes** : 1. Passer Arthug Admin (§ 0.1 `C-Admin`) ; session `C-Leader` Marss ; Profil › « Équipe » › « Membres » ; capture + dump de « Marss » (Leader), « Arthug » (Admin), « Aiko » (Membre). 2. « Alliés » ; capture + dump d'un allié (« Hope »).
- **Attendu** : dumps : « LEADER », « ADMIN », « MEMBRE » (membres) et « ALLIÉ » (allié), en majuscules dans la pastille, affichés pour les bons joueurs. **Verdict humain sur captures** : Leader **or**, Admin **bleu**, Membre et Allié **blanc**.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : couleurs des pastilles jugées sur capture ; libellés assertables
- [ ] OK [ ] KO

### CT-17.17 — Valeurs persistées inchangées  🔥🧰 `#107` `#311` `#452`
- **Étapes** : 1. Juste après l'import de `/users/874` et **avant toute session** (sinon Guyal vaut 2), `GET <RTDB>/users/874.json` → `u` (rôles de Aiko, Guyal, Larii). 2. Session `C-Leader` Marss ; ajouter l'allié « Gohna » (Profil › « Équipe » › « Alliés » › « Ajouter un allié ») ; `GET <RTDB>/newAllies/874/12374.json` → `al` ; `DELETE`. 3. `GET <RTDB>/wars/3931.json` filtré sur l'équipe « 6v6 Squad » (war n° 77, id adversaire `123456789`).
- **Attendu** : `u` : Aiko `role` **0**, Guyal **1**, Larii **2** ; `al` : `role` = **0** (et, si le champ est écrit, `rosterId` = `"-1"`) ; la war n° 77 garde l'adversaire `123456789` (« 6v6 Squad ») inchangé.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.18 — Absence de littéraux en code  🧰 `#107` `#178` `#311` `#342`
- **Étapes** : 1. `grep -rn '"123456789"\|"-1"' app/src/main/java` (hors définition unique). 2. `grep -rn "?.id.toString()\|?.teamID.toString()\|?.rosterID.toString()" app/src/main/java | grep -v RootScreen.kt`.
- **Attendu** : aucune occurrence hors de la définition unique ; aucun site utilisé comme clé Firebase/identifiant ni dans une comparaison d'identifiants (les clés Compose de `RootScreen.kt` sont exclues).
- **Exécution** : `auto-script` · **Prérequis réf.** : aucun (lecture du code source, aucun appareil) · **Grappe** : `G-LECTURE` · **Raison** : vérification code/logs : grep + logcat
- [ ] OK [ ] KO

### CT-17.19 — Multi-roster : prise en compte au redémarrage  📱 `#311`
- **Étapes** : 1. Session `E-Multi` 28695 Sheidow ; Profil : « Multi-roster » éteint ; Wars ; dump → `off` (compteur de wars). 2. Profil › « Multi-roster » › « OK » ; `force-stop` + `monkey` ; attendre « Momentum ». 3. Wars ; dump → `on`. 4. `force-stop` + `monkey` de nouveau ; Profil ; dump → `persist`. 5. Remettre l'option initiale (étape 2).
- **Attendu** : `off` : **224** wars ; `on` : **440** wars (224 + 216) ; `persist` : l'interrupteur « Multi-roster » est toujours `checked=true` (réglage persistant).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.20 — Multi-roster : popup à l'activation et à la désactivation  📱 `#206` `#311`
- **Étapes** : 1. Profil, « Multi-roster » éteint ; appuyer sur la ligne ; dump → `act`. 2. Appuyer sur « OK ». 3. Appuyer de nouveau sur la ligne ; dump → `desact`. 4. « OK » ; remettre l'état initial.
- **Attendu** : `act` et `desact` contiennent chacun le titre « Multi-roster » et le message « Un redémarrage de l'application est nécessaire pour prendre en compte ce paramètre. » ; l'interrupteur vaut `checked=true` après 2 puis `false` après 4.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.21 — Multi-roster : ligne et interrupteur  📱 `#206` `#311` `#534`
- **Étapes** : 1. Appuyer sur la ligne « Multi-roster » (hors interrupteur) ; dump ; « OK ». 2. Appuyer sur l'interrupteur ; dump ; « OK ». 3. Compter les popups affichées ; remettre l'état initial.
- **Attendu** : chaque appui affiche **une seule** popup ; l'état de l'interrupteur bascule de la même façon dans les deux cas ; le dump montre une seule commande (la ligne, cochable) portant le libellé et l'état.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.22 — Multi-roster : fermeture et traductions  📱 `#206` `#311`
- **Étapes** : 1. Ouvrir la popup ; appuyer sur « OK » ; dump → `a`. 2. Rouvrir ; appuyer à l'extérieur (`input tap 20 200`) ; dump → `b`. 3. Quitter l'onglet Profil puis y revenir ; dump → `c`. 4. `adb shell cmd locale set-app-locales fr.harmoniamk.statsmkworld --locales en` ; Profil › « Multi-roster » ; dump → `d` ; remettre `--locales fr`.
- **Attendu** : `a`, `b`, `c` : aucune popup (fermée, ne réapparaît pas) ; `d` : titre « Multi-roster » et « The app must be restarted for this setting to take effect. » (EN).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `E-Multi`, `X-Locale` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-17.23 — Entrée « Debug / Matrice » : conditions d'activation  📱🔥🎯 `#108` `#441`
- **Prérequis** : clé Remote Config `debug_player_id` du projet `stats-mkworld-debug` (console Firebase) ; id du joueur Larii : 18595.
- **Étapes** : 1. Clé = `18595`, session `C-Leader` Larii ; relancer l'app (fetch borné à 3 s) ; Profil › « Joueur » ; dump → `a`. 2. Même clé, session `C-Admin` Guyal ; Profil › « Joueur » ; dump → `b`. 3. Clé vide (ou supprimée), session Larii ; `pm clear` puis session Debug Larii ; Profil › « Joueur » ; dump → `c`. 4. Clé = `18595`, session Larii, mode avion avant le premier lancement après `pm clear` ; Profil › « Joueur » ; dump → `d` ; remettre le réseau. Après chaque affichage, mettre l'app en arrière-plan 10 s, revenir et refaire le dump. 5. Clé vide, entrer en mode matrice sur un autre joueur (Debug / Matrice › id « 28695 » › « Entrer dans la matrice », à partir d'une session où l'entrée est visible) ; Profil › « Joueur » ; dump → `e`.
- **Attendu** : `a` contient « Debug / Matrice » ; `b`, `c` et `d` n'en contiennent **pas** (mode désactivé tant que la clé distante n'est pas récupérée, vide, ou différente du joueur connecté). les dumps pris après retour d'arrière-plan sont identiques (pas d'entrée apparue à tort) ; `e` en contient **toujours** : en mode matrice l'entrée reste accessible quel que soit l'id du joueur courant.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `C-Admin`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : modifier la clé Remote Config demande la console Firebase (humain)
- [ ] OK [ ] KO

### CT-17.24 — Profil Joueur sans compte Discord relu du cache  📱🎯 `#448`
- **Étapes** : 1. Profil d'un joueur sans compte Discord ; `am force-stop` ; relancer ; Profil › « Joueur ».
- **Attendu** : aucune ligne Discord vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.25 — Outils Debug en cas d'échec de lecture ou de war en cours  📱🔥🎯 `#440` `#490`
- **Étapes** : 1. Lancer les transferts avec la lecture RTDB en échec. 2. Migrer les wars officielles quand un roster est illisible ; lancer les diagnostics des adversaires et des joueurs manquants avec un roster illisible. 3. Créer une war de test alors qu'une war est en cours.
- **Attendu** : 1 : toast « Échec : une lecture ou une écriture n'a pas abouti », aucun rôle remis à 0 ; 2 : le roster illisible est ignoré et ses wars restent affichées (cache non purgé), et les diagnostics signalent l'échec au lieu d'annoncer « 0 » (toast d'échec) ; 3 : toast « Création impossible (war en cours ou illisible, moins de 6 joueurs disponibles, aucun adversaire, score inatteignable ou écriture d'un joueur échouée) », war en cours intacte.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `T-Dédiée`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : échecs RTDB à provoquer
- [ ] OK [ ] KO

### CT-17.26 — Fiche d'un autre joueur hors ligne  📱🎯 `#437`
- **Étapes** : 1. Mode avion. 2. Profil › Équipe › ouvrir un membre ; attendre 15 s ; dump. 3. Désactiver le mode avion ; « Recommencer » ; dump.
- **Attendu** : après 2 : message d'erreur et bouton « Recommencer », pas de loader sans fin ; après 3 : la fiche s'affiche.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-17.27 — Bascule de rôle hors ligne  📱🔥🎯 `#444`
- **Étapes** : 1. Fiche d'un membre ; mode avion ; « Basculer en tant qu'admin » / « Basculer en tant que membre ». 2. Rétablir ; comparer l'écran et `users/`.
- **Attendu** : l'échec est signalé et le rôle affiché ne change pas.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `T-Dédiée`, `Console`, `N-Avion` · **Grappe** : `G-DESTRUCTIF` · **Raison** : cohérence à juger
- [ ] OK [ ] KO

### CT-17.28 — Onglet Équipe hors ligne et fiche publique sans MKCentral  📱🎯 `#437`
- **Étapes** : 1. Mode avion ; Profil › « Équipe ». 2. Rétablir, bloquer MKCentral ; ouvrir la fiche d'une autre équipe. 3. Débloquer MKCentral ; « Recommencer ».
- **Attendu** : l'onglet Équipe affiche les données locales ; la fiche publique affiche un message et « Recommencer », sans loader sans fin ; après 3 : la fiche s'affiche.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `N-Avion`, `P-Proxy` · **Grappe** : `G-RESEAU` · **Raison** : blocage MKCentral par proxy
- [ ] OK [ ] KO

### CT-17.29 — Onglet Équipe sans équipe en base  📱🔧🎯 `#436`
- **Prérequis** : Profil › Debug › « Vider l'équipe (DataStore) » (§ 0.6).
- **Étapes** : 1. Profil › « Équipe » ; attendre 3 s ; dump.
- **Attendu** : le dump contient « Équipe introuvable », sans loader permanent ; aucun crash.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-17.30 — Bascule de rôle d'un membre sans nœud `users/`  📱🔥🎯 `#444`
- **Étapes** : 1. Session `C-Leader` Hope (16304), synchro faite ; `DELETE users/3240/54894.json`. 2. Profil › « Équipe » › mattias08 ; « Basculer en tant qu'admin » ; `GET users/3240/54894.json`. 3. Réimporter `/users/3240`.
- **Attendu** : le nœud est recréé avec `id`, `name` et `role` (Admin, 1), sans `discordId` (vide dans le jeu de test, donc non écrit) ; le rôle affiché change.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-17.31 — Recherche d'allié : chargement, aucun résultat, échec  📱🎯 `#448` `#452`
- **Étapes** : 1. Profil › « Équipe » › « Alliés » › « Ajouter un allié » ; taper « zzzqxwv » ; dump à 0,5 s → `t0`, à 15 s → `t1`. 2. Mode avion on ; taper « Gohna » ; dump → `e` ; mode avion off. 3. Fermer, rouvrir ; dump → `r`. 4. Accueil › loupe : ouvrir la fiche de sa propre équipe ; dump : aucun bouton d'ajout d'allié.
- **Attendu** : `t0` contient un nœud `ProgressBar` ; `t1` contient « Aucun résultat » sans `ProgressBar` ; `e` contient le message d'erreur de recherche, pas « Aucun résultat » ; `r` : champ vide, ni résultat ni message.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-17.32 — Fiche joueur hors ligne : rôle en cache  📱🎯 `#453` `#460`
- **Étapes** : 1. Console : noter `users/<teamId>/<id>/role` du compte `C-Membre`, le passer à `1` (Admin). 2. Session `C-Membre` ; Profil › « Joueur » › « Rafraîchir les données » ; dump → `en-ligne`. 3. Mode avion on ; `am force-stop` puis relancer ; Profil › « Joueur » ; attendre 30 s (le rôle suit la fiche, jusqu'à 20 s) ; dump → `hors-ligne`. 4. Mode avion off ; restaurer le rôle noté.
- **Attendu** : `en-ligne` et `hors-ligne` affichent la pastille « Admin » (jamais « Membre » hors ligne).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre`, `Console`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-17.33 — Fiche joueur affichée avant le rôle  📱🎯 `#460`
- **Étapes** : 1. Session `C-Membre`, synchro faite. 2. Mode avion on ; `am force-stop` puis relancer ; Profil › « Joueur » ; dump dans les 5 s → `t0`. 3. Attendre 30 s ; dump → `t1`. 4. Mode avion off.
- **Attendu** : `t0` contient déjà le pseudo, « Équipe » et « Rafraîchir les données » (pas d'écran de chargement), même si la pastille de rôle manque encore ; `t1` contient la pastille de rôle et la ligne « Rôle ».
- **Note** : les libellés d'informations et le badge MKCentral sont en majuscules dans le dump (« MEMBRE DEPUIS », « PROFIL MKCENTRAL ») : comparer sans tenir compte de la casse.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-17.34 — Rôle basculé pendant une relecture lente  📱🔥🎯 `#460`
- **Étapes** : 1. Session `C-Leader` Hope (16304), synchro faite ; Profil › « Équipe » › un membre ; attendre le bouton de bascule de rôle. 2. Brider le réseau sans le couper ; mettre l'app en arrière-plan 10 s, revenir (le rôle est relu) et toucher aussitôt le bouton. 3. Rétablir le réseau ; attendre 30 s ; comparer l'écran et `users/`. 4. Rebasculer le rôle.
- **Attendu** : après la bascule, la pastille de rôle et le libellé du bouton correspondent au rôle écrit dans `users/` et ne reviennent pas à l'ancien à la fin de la relecture.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console`, `N-Avion` · **Grappe** : `G-DESTRUCTIF` · **Raison** : débit bridé ; la bascule doit tomber pendant la relecture, instant non maîtrisable
- [ ] OK [ ] KO

### CT-17.35 — Rôle hors 0 / 1 / 2 en RTDB  📱🔥🎯
- **Étapes** : 1. Écrire `role` = 9 sur un membre ; synchroniser ; ouvrir sa fiche.
- **Attendu** : le rôle affiché est « Membre ».
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-17.36 — Rôle changé en RTDB puis rafraîchissement sur place  📱🔥🎯  `#520`
- **Étapes** : 1. Changer son rôle en RTDB. 2. « Rafraîchir les données » sans quitter l'écran.
- **Attendu** : la pastille de rôle change.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-17.37 — Bascule de rôle d'un membre absent de la base locale  📱🔥🎯  `#520`
- **Étapes** : 1. Membre arrivé dans l'équipe depuis la dernière synchro. 2. Basculer son rôle.
- **Attendu** : le rôle change ou un échec est signalé.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : action côté MKCentral
- [ ] OK [ ] KO

### CT-17.38 — Onglet Équipe à jour après une action  📱🎯  `#520`
- **Étapes** : 1. Depuis une fiche joueur, basculer un rôle ou ajouter un allié. 2. Revenir à l'onglet Équipe en moins de 5 s ; puis « Rafraîchir les données ».
- **Attendu** : membres, rôles et alliés sont à jour.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-17.39 — Debug : diagnostic des adversaires, réattribution et suppression  📱🔥🎯 `#490`
- **Étapes** : 1. Debug › diagnostic des adversaires. 2. Réattribuer une war avec pénalité adverse. 3. Supprimer une war.
- **Attendu** : la pénalité reste déduite après réattribution ; la war supprimée disparaît de RTDB.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-17.40 — Debug : joueurs manquants et ajout en allié  📱🔥
- **Étapes** : 1. Debug › diagnostic des joueurs manquants. 2. Ajouter un joueur en allié.
- **Attendu** : le joueur est créé dans les alliés et sort du diagnostic au lancement suivant.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-17.41 — Debug : « Mettre à jour les tags »  📱🔥  `#534`
- **Étapes** : 1. UID absent de `tagWriters/` : Debug › « Mettre à jour les tags » ; lire le toast et `tags`. 2. Console : `tagWriters/<uid du toast> = true` ; relancer ; lire `tags`. 3. Mode avion ; relancer ; attendre 15 s. 4. Rétablir le réseau ; recommencer avec un cache d'équipes vide.
- **Attendu** : 1 : toast « Tags non écrits. UID à autoriser sous tagWriters/ : … », `tags` inchangé ; 2 : toast de succès, une entrée par roster ; 3 et 4 : toast « Tags non écrits », aucune écriture depuis un cache vide.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-17.42 — Fiche d'un joueur sans roster mkworld de l'équipe : pas de pastille de rôle  📱🎯 `#491`
- **Prérequis** : **C-Leader** de l'équipe 874 ; joueur 58431 (Shogui, roster mk8dx de l'équipe 874 seulement), non allié.
- **Étapes** : 1. Accueil › loupe : ouvrir la fiche de « Shogui ». 2. Attendre 30 s (le rôle suit la fiche) ; dump ; capture.
- **Attendu** : après 2 : la fiche n'a ni pastille de rôle, ni bouton de bascule de rôle ; le bouton d'ajout en allié est présent.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.43 — Debug : réparation des wars réattribuées (ids orphelins)  📱🔥🎯 `#515` `#525`
- **Prérequis** : sous le roster hôte, une war 12p dont les pénalités et scores adverses portent un `teamId` absent de `teamOpponent`, et une war 24p avec deux `teamId` de ce type.
- **Étapes** : 1. Debug › « Réparer les wars réattribuées ». 2. Lire les deux wars en RTDB, puis ouvrir la war 12p dans l'app. 3. Relancer la réparation.
- **Attendu** : 1 : toast « 1 war réparée, 1 à vérifier », la war 24p listée « à vérifier, non modifiée » ; 2 : la war 12p porte l'id de l'adversaire, pénalité et score lui sont rattachés, la war 24p est inchangée ; 3 : « 0 war réparée, 1 à vérifier ».
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-17.44 — Diagnostics Debug sans équipe en cache  📱🎯  `#534`
- **Étapes** : 1. Session Debug avec accès au menu Debug ; Profil › Debug › « Vider l'équipe (DataStore) ». 2. Lancer « Diagnostiquer les adversaires inconnus », « Diagnostiquer les joueurs manquants » puis l'aperçu de « Migrer les wars officielles » ; dump après chacun.
- **Attendu** : chaque outil signale un échec, pas un résultat « 0 ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-17.45 — War de test : 3 éclairs au plus par joueur et par course  📱🔥🎯  `#534`
- **Étapes** : 1. Debug › « Créer une war de test » avec le nombre d'éclairs le plus élevé proposé. 2. `GET currentWars/<rosterId>.json`. 3. Annuler la war ; répéter plusieurs fois.
- **Attendu** : dans chaque course, aucun `count` de `shocks` ne dépasse 3.
- **Note** : Répartition aléatoire : répéter la création.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-17.46 — Debug : « Mettre à jour les données LariisBot »  📱🔥
- **Étapes** : 1. Session `T-Dédiée` avec accès Debug ; relever `users/3240` ; modifier le `name` d'un membre Admin. 2. Debug › « Mettre à jour les données LariisBot » ; attendre le toast ; `GET users/3240`. 3. Mode avion ; relancer l'action ; dump. 4. Rétablir le réseau ; réimporter `/users/3240`.
- **Attendu** : après 2 : toast de succès, `name` et `discordId` réalignés sur MKCentral, `role` de chaque membre inchangé ; après 3 : toast « Échec : une lecture ou une écriture n'a pas abouti ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `Console`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-17.47 — Debug : migration des wars officielles, cas nominal  📱🔥
- **Étapes** : 1. Retirer le `tournamentId` de wars datées d'un jour du calendrier officiel, après 19h30 (équipe dédiée). 2. Debug › « Migrer les wars officielles » (aperçu). 3. Décocher une war ; confirmer. 4. `GET wars/4031`. 5. Réimporter `/wars/4031`.
- **Attendu** : après 2 : les wars retirées sont listées avec leur tournoi ; après 4 : les wars cochées ont leur `tournamentId`, la war décochée non, aucun autre champ modifié.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : wars à préparer sur les dates du calendrier
- [ ] OK [ ] KO

### CT-17.48 — Second appui sur « Basculer… » avant la fin du premier  📱🔥🎯  `#534`
- **Étapes** : 1. Session `C-Leader` Hope (16304) ; fiche d'un membre ; brider le réseau. 2. Appuyer deux fois sur « Basculer en tant qu'admin ». 3. Rétablir ; attendre 30 s ; comparer l'écran et `users/`.
- **Attendu** : « Changement de rôle… » s'affiche pendant l'envoi ; une seule bascule : pastille, libellé du bouton et `users/` concordent sur le nouveau rôle.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : débit bridé
- [ ] OK [ ] KO

### CT-17.49 — Recherche d'allié après mort du process  📱🎯  `#534`
- **Étapes** : 1. Profil › « Équipe » › « Ajouter un allié » ; saisir 3 caractères et attendre les résultats. 2. `KEYCODE_HOME` ; `adb shell am kill fr.harmoniamk.statsmkworld` ; revenir par les applications récentes ; dump.
- **Attendu** : le champ restauré relance la recherche : les résultats du terme affiché reviennent.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-SYSTEME` · **Raison** : restauration à confirmer sur capture
- [ ] OK [ ] KO

### CT-17.50 — Rôle abaissé alors que le bouton est encore affiché  📱🔥🎯  `#534`
- **Étapes** : 1. Session `C-Admin` sur l'équipe dédiée, Profil › « Équipe » (bouton « Ajouter un allié » affiché). 2. REST : passer le `role` de ce joueur à 0. 3. Tenter d'ajouter un allié ; `GET newAllies`. 4. Même scénario avec un Leader non MKCentral et « Démarrer une nouvelle saison » ; `GET seasons/3240`. 5. Avec `C-Admin` : ouvrir le profil d'un joueur hors équipe (bouton « Ajouter en tant qu'allié » affiché), passer le `role` à 0, appuyer. 6. Réimporter l'équipe.
- **Attendu** : toast « Ton rôle ne permet pas cette action » dans les trois cas ; aucune écriture dans `newAllies` ni `seasons` ; aucun crash.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : rôles à préparer en base
- [ ] OK [ ] KO

### CT-17.51 — Pseudo long dans Profil › Équipe  📱🎯  `#534`
- **Étapes** : 1. Disposer d'un membre au pseudo d'au moins 25 caractères, avec une pastille de rôle. 2. Profil › « Équipe » sur un écran de 360 dp ; capture.
- **Attendu** : la pastille de rôle reste entière et lisible.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : pseudo long à fabriquer
- [ ] OK [ ] KO

### CT-17.52 — Rôle mis à jour par une synchro, fiche ouverte  📱🔥🎯 `#534`
- **Étapes** : 1. Profil › « Joueur » affiché. 2. REST : changer le `role` du joueur dans `users/`. 3. Debug › « Lancer la synchro (worker) » ou « Rafraîchir les données » ; dump sans quitter la fiche.
- **Attendu** : la pastille de rôle suit la nouvelle valeur sans rouvrir l'écran.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : rôle à préparer en base
- [ ] OK [ ] KO

### CT-17.53 — Debug : réattribution, réparation et migration n'effacent rien  📱🔥🎯 `#534`
- **Étapes** : 1. Équipe dédiée : préparer une war à réattribuer (puis à réparer, puis à migrer) contenant aussi un élément illisible (course sans `id`, pénalité sans `teamId`) ; relever le nœud. 2. Lancer l'outil. 3. `GET` du nœud ; comparer ; réimporter.
- **Attendu** : seuls les identifiants d'équipe remplacés (ou `tournamentId`) changent ; les éléments illisibles et les autres champs sont intacts.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : wars à préparer en base
- [ ] OK [ ] KO

### CT-17.54 — Debug : aperçu des wars officielles annulé  📱🔥

- **Étapes** : 1. Préparer une war à migrer (cf. CT-17.47). 2. Debug › « Migrer les wars officielles » ; « Annuler » ; dump ; `GET wars/4031`. 3. Réimporter `/wars/4031`.
- **Attendu** : l'aperçu disparaît ; aucune war n'est modifiée.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : wars à préparer sur les dates du calendrier
- [ ] OK [ ] KO

### CT-17.55 — Bascule de rôle avec un rôle propre abaissé  📱🔥🎯

- **Étapes** : 1. Session `C-Leader` ; fiche d'un membre (bouton « Basculer en tant qu'admin » affiché). 2. `rtdb.py` : passer son propre `role` à 0. 3. Appuyer sur le bouton. 4. Réimporter `/users`.
- **Attendu** : toast « Ton rôle ne permet pas cette action », aucune écriture (KO attendu : le loader disparaît sans message).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : rôle à modifier pendant que la fiche est ouverte
- [ ] OK [ ] KO

### CT-17.56 — Ajout en allié d'un joueur déjà allié et engagé  📱🔥🎯

- **Étapes** : 1. Session `C-Leader` sur l'équipe dédiée ; fiche d'un joueur hors équipe (bouton « Ajouter en tant qu'allié »). 2. REST : créer `newAllies/3240/<id>` avec un `currentWar`. 3. Appuyer sur le bouton ; `GET newAllies/3240/<id>`. 4. Réimporter.
- **Attendu** : le `currentWar` est conservé (KO attendu : le nœud est réécrit en entier).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : nœud à créer pendant que la fiche est ouverte
- [ ] OK [ ] KO

### CT-17.57 — Double appui sur « Ajouter en tant qu'allié » hors ligne  📱🎯

- **Étapes** : 1. Fiche d'un joueur hors équipe ; mode avion ; double appui sur « Ajouter en tant qu'allié » ; dumps à 2 s et 25 s. 2. Rétablir le réseau.
- **Attendu** : un retour visible dès le premier appui et un seul message d'échec (KO attendu : rien pendant l'attente, chaque appui relance l'action).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion` · **Grappe** : `G-RESEAU` · **Raison** : toasts jugés sur capture
- [ ] OK [ ] KO

### CT-17.58 — Profil : nom d'équipe long dans la carte Informations  📱🎯

- **Étapes** : 1. Joueur d'une équipe au nom long ; écran de 360 dp ; Profil › « Joueur » ; capture.
- **Attendu** : le tag de l'équipe reste entier et lisible (KO attendu : il peut disparaître).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : nom d'équipe long à trouver
- [ ] OK [ ] KO

### CT-17.59 — Profil Joueur avec Remote Config lent : pas de loader infini  📱🎯

- **Étapes** : 1. Session `C-Membre`, synchro faite ; `am force-stop`. 2. Émulateur : `adb emu network delay gprs` et `adb emu network speed gsm`. 3. Relancer ; Profil › « Joueur » ; attendre 30 s ; dump. 4. `adb emu network delay none` et `adb emu network speed full`.
- **Attendu** : la fiche (pseudo, « Équipe », « Rafraîchir les données ») reste affichée, sans retour à l'écran de chargement.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre` · **Grappe** : `G-RESEAU` · **Raison** : la lenteur de Remote Config n'est pas pilotable avec certitude
- [ ] OK [ ] KO

---

## 18. Saisons

> **Périmètre** : Création de saison (rôles, hors-ligne, règles Firebase), saison 1 automatique, rattachement des wars. Les cas qui modifient les saisons s'exécutent sur l'équipe dédiée `T-Dédiée` (3240, roster 4031, 4 saisons, Leader Hope 16304) avec réimport de `/seasons/3240` en fin de cas. Accès : Profil › « Équipe » › « Démarrer une nouvelle saison » (Leader seulement) › dialogue « Nouvelle saison » (« Démarrer la saison » / « Retour »). Lecture RTDB : `GET <URL RTDB stats-mkworld-debug>/seasons/3240.json`. Chaque lecture = un `uiautomator dump`.

### CT-18.1 — Saisons : hors-ligne, rien n'est écrasé  📱🔥 `#174` `#228` `#312`
- **Étapes** : 1. Session `C-Leader` Hope (16304) ; `GET seasons/3240.json` → `avant` ; menu de saison ; dump → `m1`. 2. Mode avion on ; attendre 3 s. 3. Profil › « Rafraîchir les données » ; attendre 15 s ; dump. 4. Mode avion off ; attendre 5 s ; `GET seasons/3240.json` → `apres` ; menu de saison ; dump → `m2`.
- **Attendu** : `apres` = `avant` (octet pour octet) ; `m2` = `m1` (« Saison 1 » à « Saison 4 » et « Tout l'historique »).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `N-Avion`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.2 — Équipe sans nœud `seasons/`  📱🔥 `#174` `#270` `#312`
- **Prérequis** : équipe de test dont `seasons/{teamId}` n'existe pas.
- **Étapes** : 1. `DELETE <RTDB>/seasons/3240.json` ; session `C-Leader` Hope (16304) ; ouvrir le menu de saison ; dump → `m1` (cache local avant synchro). 2. Profil › « Rafraîchir les données » ; attendre la fin ; `GET seasons/3240.json` → `rtdb` ; menu de saison ; dump → `m2`. 3. Réimporter `/seasons/3240`.
- **Attendu** : `rtdb` = `null` (**aucune écriture**, pas de seed S1–S3) ; `m2` contient **uniquement** « Tout l'historique » (ni « Saison 1 » ni aucune « Saison n ») : cache local des saisons vidé.
- **Constat recette 20/12** : KO. Aucune écriture en base, mais les saisons restent présentes en local (cache non vidé).
- **Note #270** : `fetchSeasons` vide le cache Room des saisons quand le nœud est absent (lecture en échec : rien ne change).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.3 — Plus d'outil « seed saisons »  📱🧰 `#174` `#312`
- **Étapes** : 1. Session `C-Leader` Larii ; Profil › « Debug / Matrice » ; dump (avec défilement). 2. `grep -rn "seedInitialSeasons" app/src`.
- **Attendu** : le dump ne contient aucune entrée contenant « seed » (insensible à la casse) ; `grep` ne renvoie **aucune** ligne.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-18.4 — Nouvelle saison : bouton selon le rôle  📱 `#312`
- **Étapes** : 1. Session `C-Membre` AFtt11 (71991, équipe 874) ; Profil › « Équipe » ; dump (avec défilement). 2. Session `C-Admin` Arthug (6108, § 0.1) ; idem. 3. Session `C-Leader` Marss ; idem.
- **Attendu** : le dump contient « Démarrer une nouvelle saison » **uniquement** pour Marss (Leader).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre`, `C-Admin`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-18.5 — Nouvelle saison : confirmation et annulation  📱🔥🎯 `#312`
- **Étapes** : 1. Session `C-Leader` Hope ; `GET seasons/3240.json` → `avant` ; Profil › « Équipe » › « Démarrer une nouvelle saison » ; dump → `dlg`. 2. Appuyer sur « Retour » ; attendre 3 s ; `GET seasons/3240.json` → `r1`. 3. Rouvrir ; appuyer sur « Démarrer la saison » ; attendre 10 s ; `GET seasons/3240.json` → `r2` ; menu de saison ; dump. 4. Réimporter `/seasons/3240`.
- **Attendu** : `dlg` : titre « Nouvelle saison » et « Cette action est importante et irréversible : la saison en cours sera définitivement verrouillée. » ; `r1` = `avant` ; `r2` : **5** saisons ; la saison 4 a une date de fin = **fin du jour courant** ; la saison 5 débute le **lendemain 00:01** ; le menu contient « Saison 5 ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.6 — Nouvelle saison sur équipe avec saisons  📱🔥 `#174` `#228` `#258` `#312`
- **Prérequis** : C-Leader.
- **Étapes** : 1. Session `C-Leader` Hope ; Profil › « Équipe » › « Démarrer une nouvelle saison » › « Démarrer la saison » ; attendre 10 s. 2. `GET seasons/3240.json` ; menu de saison ; dump. 3. Appuyer sur **Accueil** (barre du bas) **une seule fois** ; dump. 4. `adb shell input keyevent KEYCODE_BACK` **une seule fois** ; `adb shell dumpsys window | grep mCurrentFocus`. 5. Relancer l'app ; Stats ; puis Profil › « Équipe » › nouvelle saison (sur la saison suivante : réimporter `/seasons/3240` avant) ; refaire 3 et 4.
- **Attendu** : après 2 : 5 saisons, saison 4 close à la fin du jour, saison 5 ouverte le lendemain ; historique des wars intact ; menu = RTDB ; après 3 : le dump contient « Momentum » (Accueil) ; après 4 : l'app est quittée (`mCurrentFocus` = launcher) ; après 5 (Stats ouvert avant) : même résultat et les écrans affichent la nouvelle saison.
- **Constat recette 20/12** : KO. L'Accueil bugue après la création de saison : la barre du bas ne permet plus d'y accéder, il faut plusieurs retours système.
- **Note #258(a)** : retour à l'Accueil par `popBackStack` (état sauvegardé) ; cause non démontrée, **à confirmer sur appareil**. Un seul appui sur Accueil suffit, puis **un seul** retour système quitte l'app, y compris avec le pôle Stats ouvert avant. Après création, les écrans repartent sur la nouvelle saison (saison globale).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.7 — Nouvelle saison sur équipe sans saison  📱🔥 `#174` `#228` `#257` `#312`
- **Prérequis** : `seasons/{teamId}` absent.
- **Étapes** : 1. `DELETE <RTDB>/seasons/3240.json` ; session `C-Leader` Hope ; Profil › « Rafraîchir les données ». 2. « Démarrer une nouvelle saison » › « Démarrer la saison » ; attendre 10 s. 3. `GET seasons/3240.json` ; menu de saison ; dump. 4. Réimporter `/seasons/3240`.
- **Attendu** : le nœud contient **une** saison, n° **1**, dont le début = **minuit du jour du clic** ; le menu contient « Saison 1 » ; les wars du jour y sont comptées.
- **Constat recette 20/12** : OK, mais les wars créées avant la saison deviennent orphelines : voir « Première war : la saison 1 démarre automatiquement ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.8 — Première war : la saison 1 démarre automatiquement  📱🎯 `#257` `#312`
- **Prérequis** : équipe **sans aucune saison** ni war : équipe 3266 (roster 4076) après `DELETE <RTDB>/seasons/3266.json` et `DELETE <RTDB>/wars/4076.json`.
- **Étapes** : 1. Session `S-Matrice` 62790 iKamZ (Leader, équipe 3266) ; synchro ; menu de saison ; dump → `m0`. 2. Wars › « + » › un adversaire › 6 joueurs (membres + alliés) › « Démarrer la war » ; `GET seasons/3266.json` → `s1`. 3. Debug › « Créer une war de test » est inutile : jouer 12 courses `SC(1,3,5,8,10,12)` (cf. pôle 10) ; « Valider la war ». 4. Wars ; menu de saison ; dump → `m1`. 5. Réimporter `/seasons/3266` et `/wars/4076`.
- **Attendu** : `m0` : « Tout l'historique » seul ; `s1` : **une** saison n° 1 créée **à la création de la war**, début = date de la war ; `m1` : contient « Saison 1 » et la war validée est listée sous « Saison 1 » (compteur 1) : **aucune war orpheline** ; un échec de lecture/écriture des saisons produirait le toast « Impossible de démarrer la war : lecture ou écriture des saisons en échec » et aucune war.
- **Constat recette 20/12** : Cf. CT-18.7 : les wars créées avant la première saison sont aujourd'hui orphelines.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.9 — Nouvelle saison indisponible pendant une war en cours  📱🔥🎯 `#257` `#312` `#520`
- **Étapes** : 1. Session `C-Leader` Hope ; Debug › « Créer une war de test » (non terminée). 2. Profil › « Équipe » ; dump → `bouton`. 3. Appuyer sur « Démarrer une nouvelle saison » › « Démarrer la saison » ; capture immédiate ; `GET seasons/3240.json` → `r1`. 4. Annuler la war de test ; mode avion on ; refaire 3 (la lecture de la war en cours échoue) ; capture ; mode avion off.
- **Attendu** : `bouton` contient « Démarrer une nouvelle saison » (visible au Leader) ; après 3 et 4 : `GET seasons/3240.json` inchangé (4 saisons), rien d'écrit ; **verdict humain sur captures** : toast « Impossible de démarrer une nouvelle saison pendant une war » à l'étape 3 ; à l'étape 4, rien n'est écrit et un toast d'échec s'affiche (« Impossible de démarrer une nouvelle saison : lecture ou écriture des saisons en échec » si le rôle est illisible).
- **Note** : à l'étape 4, si le rôle est lu mais la war illisible, le toast est « Impossible de démarrer une nouvelle saison pendant une war ».
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `W-EnCours`, `N-Avion`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF` · **Raison** : toasts éphémères absents du dump : à juger sur capture ; absence d'écriture assertable
- [ ] OK [ ] KO

### CT-18.10 — War validée le jour de création de saison  📱🎯 `#312`
- **Étapes** : 1. Session `C-Leader` Hope ; démarrer une nouvelle saison (CT-18.5, saison 4 close à la fin du jour, saison 5 dès demain). 2. **Le même jour**, Debug › « Créer une war de test » (terminée) ; « Valider la war ». 3. Wars ; menu de saison › « Saison 4 » ; dump → `s4` ; « Saison 5 » ; dump → `s5`. 4. Réimporter `/seasons/3240` et `/wars/4031`.
- **Attendu** : `s4` contient la war validée (compteur **103**, 102 + 1 ; ATTENDUS roster 4031 : saison 4 = 102 wars) ; `s5` : **0** war ; la war n'est présente dans **qu'une seule** saison. (Une war créée **avant** la saison ne peut pas rester en cours : la création de saison est refusée pendant une war, CT-18.9.)
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.11 — Nouvelle saison hors-ligne  📱🔥 `#174` `#184` `#259` `#312` `#520`
- **Étapes** : 1. Session `C-Leader` Hope ; `GET seasons/3240.json` → `avant`. 2. Mode avion on ; attendre 3 s. 3. Profil › « Équipe » › « Démarrer une nouvelle saison » › « Démarrer la saison » ; capture à 2 s ; attendre 12 s ; dump → `off`. 4. Mode avion off ; « Rafraîchir les données » ; attendre la fin ; `GET seasons/3240.json` → `apres` ; menu de saison ; dump.
- **Attendu** : `off` : le dialogue « Nouvelle saison » est **fermé** et l'écran Équipe est affiché ; `apres` = `avant` (4 saisons, saison 4 sans fin) ; le menu ne contient pas « Saison 5 » (Room inchangé). **Verdict humain sur capture** : toast d'échec (rôle illisible ou war en cours non lue, au bout de quelques dizaines de secondes au plus).
- **Constat recette 20/12** : KO. Le bouton Démarrer ne fait rien : il vaut mieux fermer la popup et afficher un toast d'erreur.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `N-Avion`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF` · **Raison** : toast d'échec éphémère absent du dump : à juger sur capture ; fermeture du dialogue et absence d'écriture assertables
- [ ] OK [ ] KO

### CT-18.12 — Lecture `seasons/` en échec ≠ écrasement  🔥 `#228` `#312`
- **Prérequis** : provoquer l'échec de lecture (règle temporairement refusant la lecture, ou réseau coupé juste avant la lecture).
- **Étapes** : 1. Console Firebase › Règles : refuser la lecture de `seasons/3240` (`".read": false`) ; publier. 2. Session `C-Leader` Hope ; `GET seasons/3240.json` par l'admin SDK (→ `avant`). 3. Profil › « Équipe » › « Démarrer une nouvelle saison » › « Démarrer la saison » ; capture. 4. Restaurer les règles ; `GET seasons/3240.json` (→ `apres`) ; Room : menu de saison.
- **Attendu** : `apres` = `avant` : **rien écrit** (pas de « saison n° 1 » écrasant l'historique) ; menu inchangé ; toast d'erreur visible sur la capture.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : exige de modifier les règles RTDB de la base de test (console Firebase, accès humain) : hors du catalogue `Console` en lecture seule (§ 0.1)
- [ ] OK [ ] KO

### CT-18.13 — Écriture refusée par les règles  🔥 `#184` `#312`
- **Étapes** : 1. Console Firebase › Règles : refuser l'écriture de `seasons/3240` (`".write": false`) ; publier. 2. Session `C-Leader` Hope ; Profil › « Équipe » › « Démarrer une nouvelle saison » › « Démarrer la saison » ; capture ; menu de saison ; dump. 3. Restaurer les règles ; `GET seasons/3240.json`.
- **Attendu** : toast d'erreur sur la capture ; le menu ne contient pas « Saison 5 » (Room intact) ; `GET` : 4 saisons inchangées ; aucun écart entre l'app et la RTDB.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : exige de modifier les règles RTDB de la base de test (console Firebase, accès humain) : hors du catalogue `Console` en lecture seule (§ 0.1)
- [ ] OK [ ] KO

### CT-18.14 — Parcours nominal inchangé  📱 `#184` `#312`
- **Étapes** : 1. Session `C-Leader` Hope, réseau OK ; démarrer une nouvelle saison (CT-18.5) ; dump du menu de saison. 2. Ajouter l'allié « Gohna » (CT-17.7). 3. Debug › « Créer une war de test » (terminée) ; « Valider la war » ; Wars ; dump. 4. `GET <RTDB>/seasons/3240.json`, `…/newAllies/3240.json`, `…/wars/4031.json?shallow=true` ; comparer aux listes de l'app. 5. Réimporter `/seasons/3240`, `/newAllies/3240`, `/wars/4031`.
- **Attendu** : le menu contient « Saison 5 » ; « Gohna » figure en allié ; la war de test figure dans la liste Wars ; le nombre de saisons, d'alliés (7) et de wars (431) de l'app est égal à celui de la RTDB.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `W-EnCours`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.15 — War créée entre 23:59 et 00:01 au changement de saison  📱🎯 `#443`
- **Étapes** : 1. Démarrer une nouvelle saison. 2. Heure à 23:59:30 ; créer et valider une war. 3. Filtrer par saison.
- **Attendu** : la war est rattachée à la saison close (23:59) ; aucune war n'est hors saison.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `T-Dédiée`, `X-Horloge` · **Grappe** : `G-DESTRUCTIF` · **Raison** : horloge et war à préparer
- [ ] OK [ ] KO

### CT-18.16 — Deux « Démarrer la saison » le même jour  📱🔥🎯 `#443`
- **Étapes** : 1. Démarrer une saison. 2. Recommencer le même jour. 3. `GET seasons/3240.json`.
- **Attendu** : le second est refusé avec « Une nouvelle saison est déjà lancée : elle commence demain » ; aucune saison dont la fin précède le début.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.17 — Nouvelle saison avec un élément de saison illisible  📱🔥🎯  `#534`
- **Étapes** : 1. REST : `GET <RTDB_URL>/seasons/3240.json` (conserver) ; rendre illisible une saison close (ex. `number` = `"x"`). 2. Session `C-Leader` Hope (16304), aucune war en cours ; Profil › « Équipe » › « Démarrer une nouvelle saison » ; confirmer. 3. `GET seasons/3240.json`. 4. Réimporter `/seasons/3240`.
- **Attendu** : l'action est refusée avec un message d'échec ; `seasons/3240` est identique à l'état de 1 (saison illisible comprise).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.18 — Première war après changement d'équipe, saisons illisibles  📱🔥🎯

- **Étapes** : 1. Passer par la matrice d'une équipe avec saisons à une équipe sans saison, en faisant échouer la lecture de `seasons/` (règles ou proxy). 2. Créer la première war. 3. `GET seasons/<teamId>`.
- **Attendu** : la saison 1 de la nouvelle équipe est créée, ou la war est refusée (KO attendu : les saisons en cache de l'ancienne équipe suffisent, aucune saison 1).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : échec de lecture ciblé
- [ ] OK [ ] KO

---

## 19. Navigation, filtres et état

> **Périmètre** : Barre du bas, retours, mémoire de position, filtres Amicaux / Officiels, saison propagée, double lancement. Sauf mention, session `C-Leader` Larii (18595, équipe 874). La barre du bas expose cinq nœuds identifiés par leur `content-desc` : « Accueil », « Wars », « Statistiques », « Classements », « Profil » ; le pôle actif porte `selected=true`. Filtres : cases « Amicaux » / « Officiels ». Retour système : `adb shell input keyevent KEYCODE_BACK` ; premier plan : `adb shell dumpsys window | grep mCurrentFocus`. Chaque lecture = un `uiautomator dump`.

### CT-19.1 — Barre du bas : les cinq pôles  📱 `#313`
- **Étapes** : 1. Appuyer successivement sur « Accueil », « Wars », « Statistiques », « Classements », « Profil » ; dump après chaque appui.
- **Attendu** : après chaque appui, le nœud touché porte `selected=true` et les quatre autres `selected=false` ; le dump contient un contenu propre au pôle (« Momentum » ; titre Wars / compteur « n wars » ; « Individuelles » ; « Joueurs » ; « Rafraîchir les données ») et n'est jamais vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.2 — Mémoire de position de défilement par pôle  📱 `#313`
- **Étapes** : 1. Wars ; faire défiler la liste ; dump → `avant`. 2. Appuyer sur « Statistiques » (barre du bas) ; dump. 3. Appuyer sur « Wars » ; dump → `apres`.
- **Attendu** : `apres` = `avant` (mêmes cellules visibles) : la position de défilement du pôle Wars est conservée.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.3 — Bouton retour depuis un pôle ≠ Accueil  📱 `#313`
- **Étapes** : 1. Appuyer sur « Statistiques » ; dump. 2. `KEYCODE_BACK` ; dump → `b1`. 3. `KEYCODE_BACK` ; attendre 2 s ; `dumpsys window | grep mCurrentFocus` → `b2`.
- **Attendu** : `b1` contient « Momentum » avec « Accueil » `selected=true` ; `b2` : le focus n'est plus `fr.harmoniamk.statsmkworld` (app fermée, retour au launcher).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.4 — Flèche ← des écrans de détail  📱 `#313`
- **Étapes** : 1. Pour chacun des 6 écrans (détail de war n° 129 ; détail de course ; fiche circuit « Île Choco 1 » ; fiche adversaire « Dash Team » ; fiche joueur « Larii » ; fiche tournoi de la war n° 433) : noter le dump de l'écran **précédent** (`prec`), ouvrir l'écran, appuyer sur la flèche ← (nœud `content-desc` « Retour » / « Back ») ; dump → `r1`. 2. Rouvrir l'écran ; `KEYCODE_BACK` ; dump → `r2`.
- **Attendu** : pour chacun des 6 écrans : `r1` = `prec` et `r2` = `prec` (les deux gestes ramènent exactement à l'écran précédent).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.5 — Retour prédictif (Android 14+)  📱🎯 `#313`
- **Prérequis** : AVD API 34+ avec navigation par gestes (`adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural`).
- **Étapes** : 1. Wars › war n° 129 ; dump → `detail`. 2. Amorcer puis annuler le geste : `adb shell input motionevent DOWN 2 1200` ; `MOVE 350 1200` ; attendre 1 s ; `MOVE 2 1200` ; `UP 2 1200` ; dump → `annule`. 3. Terminer le geste : `DOWN 2 1200` ; `MOVE 350 1200` ; `MOVE 700 1200` ; `UP 700 1200` ; dump → `termine`.
- **Attendu** : `annule` = `detail` (même écran, même contenu, pas d'état perdu) ; `termine` = liste Wars (écran précédent, compteur de wars inchangé).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-19.6 — Loupe Annuaire : Accueil et Classements uniquement  📱 `#313`
- **Étapes** : 1. Pour chacun des 5 pôles : appuyer sur son nœud de la barre du bas ; dump → recherche du nœud « Rechercher » (loupe). 2. Sur « Accueil », appuyer sur la loupe ; dump ; `KEYCODE_BACK` ; dump. 3. Idem sur « Classements ».
- **Attendu** : la loupe est présente sur « Accueil » et « Classements » et **absente** de « Wars », « Statistiques » et « Profil » ; son appui ouvre l'écran « Registre » ; le retour ramène au pôle d'origine (même dump qu'avant l'ouverture).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.7 — Mise en arrière-plan prolongée  📱🎯 `#313`
- **Étapes** : 1. Wars › war n° 129 ; dump → `avant`. 2. `KEYCODE_HOME` ; `adb shell am start -a android.settings.SETTINGS` ; attendre 600 s (`sleep 600`). 3. `monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1` ; attendre 3 s ; dump → `apres`. 4. Variante process tué : ouvrir de nouveau le détail ; `KEYCODE_HOME` ; `adb shell am kill fr.harmoniamk.statsmkworld` ; relancer par `monkey` ; attendre 10 s ; dump → `tue` ; `adb logcat -d | grep -c "FATAL EXCEPTION"`.
- **Attendu** : `apres` = `avant` (ou l'Accueil si le process a été tué par le système) ; `tue` contient « Momentum » (Accueil) sans écran de splash persistant ; `FATAL EXCEPTION` : 0.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.8 — Filtre de saison propagé aux écrans enfants  📱 `#313`
- **Étapes** : 1. Classements › « Joueurs » ; menu de saison › « Saison 2 ». 2. Ouvrir « Larii » ; dump → `j`. 3. Retour ; « Adversaires » › « Dash Team » ; dump → `a`. 4. Retour ; « Circuits » › « Île Choco 1 » ; dump → `c`. 5. Stats › « Résultats → » (« Voir tout ») ; dump → `r`. 6. Wars › « Voir par période » ; dump → `p`.
- **Attendu** : `j`, `a`, `c`, `r` indiquent « Saison 2 » (Larii : winrate **52,48 %**) ; `p` : bornes de la **saison en cours** (saison 4), pas de la saison 2.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.9 — Filtre Amicaux / Officiels : dernière case verrouillée  📱🎯 `#270` `#313`
- **Étapes** : 1. Pour chacun des 5 écrans (Accueil, Wars, Statistiques, Classements, « Voir par période ») : dump → `init` (les deux cases `checked=true`) ; décocher « Amicaux » ; dump → `un` ; tenter de décocher « Officiels » ; dump → `deux`.
- **Attendu** : pour chaque écran, `un` : « Amicaux » `checked=false`, « Officiels » `checked=true` ; `deux` = `un` (la dernière case reste cochée) ; `deux` n'est **pas** un écran vide (contenu des wars officielles présent, pas de loader bloqué).
- **Constat recette 20/12** : KO. Fonctionne sur Wars ; sur Accueil, Stats et Classements, tenter de décocher les deux vide l'écran (la case reste cochée).
- **Note #270** : `MKWarKindFilterRow` ne propage pas un changement sans effet (dernière case) ; plus de loader bloqué.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.10 — Filtre Amicaux / Officiels : commun aux pôles et hérité  📱 `#313` `#375` `#453`
- **Étapes** : 1. Classements › « Joueurs » ; décocher « Officiels » ; dump. 2. Ouvrir « Larii » ; dump → `fiche` (winrate de Larii sur les amicales seules). 3. Retour ; dump → `retour`. 4. Appuyer sur « Wars » ; dump → `wars`. 5. Appuyer sur « Stats » ; dump → `stats` ; puis « Accueil » ; dump → `accueil`. 6. Cocher « Officiels » sur l'Accueil ; revenir sur « Classements » ; dump → `recoche`. 7. Décocher « Officiels » ; `am force-stop` puis relancer ; Classements ; dump → `relance`.
- **Attendu** : `fiche` : filtre « Officiels » décoché hérité (case `checked=false`) et valeurs recalculées sur les amicales seules (différentes de 47,84 %) ; `retour`, `wars`, `stats`, `accueil` : « Officiels » toujours `checked=false` ; `recoche` : les deux cases `checked=true` ; `relance` : les deux cases `checked=true` (filtre non enregistré).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.11 — Tout décoché / tout filtré  📱🎯 `#313` `#346`
- **Étapes** : 1. Session `S-Matrice` 62790 iKamZ (équipe 3266) ; menu de saison › « Saison 1 » (vide) ; décocher « Amicaux » (Officiels seul). 2. Pour chaque pôle (Accueil, Wars, Statistiques, Classements) ; dump. 3. Classements › « Joueurs » : curseur « Minimum » au maximum ; dump. `pidof` après chaque pôle.
- **Attendu** : chaque dump contient un message d'état vide (Wars, Statistiques, Classements : « Aucune war sur cette saison » ; « Aucun résultat » si une recherche ou le curseur « Minimum » filtre la liste ; Accueil : « Aucune war sur cette saison », l'équipe ayant des wars) et au moins un nœud de texte (jamais d'écran blanc) ; `pidof` non vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.12 — Double lancement et reprise rapide  📱🎯 `#313`
- **Étapes** : 1. Debug › « Créer une war de test » (non terminée). 2. Répéter 10 fois : `monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1` ; attendre 2 s ; `KEYCODE_HOME`. 3. Au 11ᵉ lancement, attendre 10 s ; dump ; `adb logcat -d | grep -c "FATAL EXCEPTION"` ; `adb shell pidof fr.harmoniamk.statsmkworld | wc -w`.
- **Attendu** : le dump contient « Momentum » et la bannière « En direct » (splash relâché) ; `FATAL EXCEPTION` : 0 ; un seul process (`wc -w` = 1) ; pas de seconde synchro simultanée (un seul « Récupération… » apparu dans une séquence de dumps pris à 1 s).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-19.13 — Accueil et fiche équipe rouverts après 5 s  📱🎯 `#441`
- **Étapes** : 1. Faire défiler l'Accueil ; aller sur un autre pôle 10 s ; revenir. 2. Même séquence sur la fiche équipe.
- **Attendu** : contenu et défilement conservés, sans spinner plein écran.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.14 — Retour à l'Accueil depuis la war en cours  📱 `#447`
- **Étapes** : 1. Accueil « Équipe », saison 3, « Officiels » seul. 2. Ouvrir la bannière ; revenir.
- **Attendu** : vue, filtres et position de défilement conservés.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-19.15 — Double appui sur la flèche de retour  📱🎯 `#447`
- **Étapes** : 1. Ouvrir une fiche ; double appui rapide sur ← ; dump.
- **Attendu** : un seul écran dépilé ou retour à l'écran racine, jamais d'écran vide.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.16 — War d'un tournoi inconnu de la version installée  📱🔥🎯
- **Étapes** : 1. War portant un `tournamentId` inconnu. 2. Filtre « Officiels » ; ouvrir la war.
- **Attendu** : elle est comptée « Officiel », sans badge ni crash.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-19.17 — Saison choisie absente de l'équipe consultée  📱🎯
- **Étapes** : 1. Choisir une saison. 2. Passer par la matrice vers une équipe qui en a moins.
- **Attendu** : tout l'historique est affiché.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-19.18 — « Voir tout » de l'Accueil après défilement du pôle Wars  📱🎯  `#520`
- **Étapes** : 1. Wars : filtrer et défiler. 2. Accueil, « Équipe » › « Voir tout ».
- **Attendu** : le pôle Wars reprend son état ; il n'est pas empilé deux fois.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-19.19 — Double appui : un seul écran empilé  📱🎯  `#520`
- **Étapes** : 1. Double appui rapide sur une cellule de war, une course, puis « Voir par période ».
- **Attendu** : un seul écran est empilé : un seul retour suffit.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

---

## 20. Affichage : langues, thèmes et écrans

> **Périmètre** : Langues, thème sombre/clair, petits écrans, plein écran, images, animations. Sauf mention, session `C-Leader` Larii (18595). Langue : `adb shell cmd locale set-app-locales fr.harmoniamk.statsmkworld --locales fr|en|de` ; thème : `adb shell cmd uimode night yes|no`. Écrans de référence : Accueil, Wars, détail d'une war (n° 129), Statistiques (Individuelles et Équipe), Classements (3 onglets), Registre, Profil (Joueur, Équipe), assistant de création de war. Chaque lecture = un `uiautomator dump`.

### CT-20.1 — Langue FR / EN  📱 `#209` `#314` `#452`
- **Étapes** : 1. Générer la liste des libellés FR à surveiller : valeurs de `values-fr/strings.xml` différentes de `values/strings.xml` (hors `translatable="false"`), sans les valeurs trop courtes (`win_short`, `tie_short`, `loss_short`, `app_language`, `pdf_rank_locale`) qui donnent de faux positifs. 2. `--locales en` ; parcourir les écrans de référence ; dump de chacun. 3. Rechercher dans les dumps chaque libellé FR de la liste et les motifs `???` / `R.string` ; en FR, rechercher les libellés anglais et « ally ». 4. Accueil, « Équipe » : relever le libellé de série (« 3-win streak ») ; « 1 défaite » équivalent. 5. `--locales fr` ; relire l'Accueil.
  En EN, relever aussi : content-desc de la barre du bas ; formulaire Tab (PDF) (« Opponent n », « Score », « − row » / « + row ») ; cartes de stats (bilan « W · T · L » ; « Tops » / « Bottoms » et « Top 3 » sont identiques dans les deux langues et ne prouvent pas la traduction) ; ligne « Penalty » du tab ; en FR, « Alliés » / « Allié ».
- **Attendu** : aucun dump EN ne contient un libellé FR de la liste ni `???` ; barre du bas en « Home », « Wars », « Statistics », « Rankings », « Profile » ; bilan « W · T · L » en EN et « V · N · D » en FR ; le pluriel est correct (« 3-win streak », « 1-loss streak ») ; après 5, l'Accueil est de nouveau en FR (« Momentum », « Série de 3 victoires »).
- **Constat recette 20/12** : KO (« tout n'est pas traduit ») ; les deux fichiers de chaînes ont les mêmes clés, à rejouer.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-20.2 — Autre langue système (ex. DE/ES)  📱 `#314`
- **Étapes** : 1. `--locales de` ; relancer l'app (`force-stop`, `monkey`). 2. Parcourir Accueil, Wars, Statistiques, Classements, Profil (dont « Équipe » : date de création) ; dump de chacun. 3. `--locales es` ; Accueil ; dump. 4. Restaurer `--locales fr`.
- **Attendu** : les écrans s'affichent dans la langue par défaut de l'app (libellés EN : « Rankings », « Profile »…) ; aucun nœud de texte ne ressemble à une clé brute (`^[a-z_]+\d*$` : ex. `home_momentum`) ; les mois de l'onglet Wars et la date de création de l'équipe sont eux aussi en anglais (KO attendu tant que ces dates suivent la langue du téléphone) ; `pidof` non vide.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-20.3 — Mode sombre / clair  📱 `#314`
- **Étapes** : 1. `adb shell cmd uimode night no` ; pour chaque écran de référence : capture + dump. 2. `adb shell cmd uimode night yes` ; même parcours. 3. Restaurer `night no`.
- **Attendu** : les dumps sont identiques en contenu entre les deux thèmes (mêmes textes, aucun écran vide) ; `pidof` non vide. **Verdict humain sur captures** : contrastes lisibles, aucun texte noir sur fond noir, logos et icônes visibles dans les deux thèmes.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-SYSTEME` · **Raison** : contrastes et visibilité jugés sur capture ; contenu assertable
- [ ] OK [ ] KO

### CT-20.4 — Petits écrans et tablettes  📱🎯 `#314` `#520`
- **Étapes** : 1. Petit téléphone : `adb shell wm size 720x1280` ; `adb shell wm density 280` ; parcourir les écrans de référence ; dump + capture de chacun. 2. Grand écran : `adb shell wm size 1600x2560` ; `adb shell wm density 320` ; même parcours. 3. Sur ce profil (800 dp de large), Android 16+ : passer en paysage, même parcours. 4. `adb shell wm size reset` ; `adb shell wm density reset`.
- **Attendu** : dans chaque dump, les `bounds` de tous les nœuds cliquables sont **inclus** dans l'écran et **au-dessus** de la barre du bas (bord bas du nœud ≤ bord haut de la barre) ; aucun bouton principal (« Démarrer la war », « Confirmer », « Valider la war ») hors écran. Au paysage, l'app pivote (accepté, sans mise en page dédiée). **Verdict humain sur captures** : grilles lisibles, aucun texte tronqué.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-SYSTEME` · **Raison** : lisibilité des grilles jugée sur capture ; inclusion des `bounds` assertable. Un pliable réel n'est pas émulé
- [ ] OK [ ] KO

### CT-20.5 — Zones tactiles  📱 `#314` `#449` `#502`
- **Étapes** : 1. `adb shell wm density` → `d`. 2. Debug › « Créer une war de test » ; « Course suivante » › circuit › positions › résumé ; dump (boutons « − » / « + » d'éclairs). 3. Stats : dump (boutons ⓘ). 4. Accueil, Wars, Classements : dump (cases « Amicaux » / « Officiels », boutons d'appbar, puces, puces d'en-tête, badge de tournoi, « Classement entier → ») ; assistant de war : dump (stepper). 5. Pour chaque nœud `clickable=true` relevé, calculer largeur et hauteur en dp (`px × 160 / d`).
- **Attendu** : largeur ≥ **48 dp** et hauteur ≥ **48 dp** pour chaque bouton « − », « + », ⓘ, case à cocher, bouton d'appbar, puce, étape du stepper, badge de tournoi et lien « Voir tout » / « Classement entier → », « Résultats → » ; tout nœud inférieur est listé comme écart.
- **Note** : mesurer en priorité le badge de tournoi d'une war 12p (48 dp demandés dans une rangée de 42 dp).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-20.6 — Mode plein écran / encoche / barre de gestes  📱 `#314`
- **Étapes** : 1. `adb shell cmd overlay enable com.android.internal.display.cutout.emulation.tall` ; `adb shell cmd overlay enable com.android.internal.systemui.navbar.gestural`. 2. Pour chaque écran de référence, puis pour le récap de création de war, le résumé de course et la dernière ligne de l'Annuaire : dump + capture ; recommencer avec la navigation à 3 boutons (`cmd overlay enable com.android.internal.systemui.navbar.threebutton`). 3. Restaurer (`cmd overlay disable …`).
- **Attendu** : dans chaque dump, le bord haut de tout nœud de texte est **sous** la hauteur de la barre d'état / encoche (`adb shell dumpsys window | grep -i "statusBars"`), et le bord bas du dernier nœud cliquable est **au-dessus** de la barre de navigation (gestes ou 3 boutons ; KO attendu en 3 boutons hors pôles tant que l'inset bas n'est pas géré). **Verdict humain sur captures** : contenu non masqué (edge-to-edge).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-SYSTEME` · **Raison** : l'overlay d'encoche émulée ne remplace pas un appareil réel : rendu jugé sur capture ; positions assertables
- [ ] OK [ ] KO

### CT-20.7 — Images : logos d'équipes et avatars  📱🎯 `#314`
- **Étapes** : 1. Mode avion on ; `pm clear` ; session `C-Leader` Hope (16304, sans avatar) ; parcourir Accueil, Classements › « Joueurs » et « Adversaires », Profil › « Équipe » › « Membres » ; capture + dump de chacun. 2. Mode avion off ; attendre 15 s ; recapturer.
- **Attendu** : aucun dump ne contient « null » ; chaque ligne de joueur contient son pseudo (initiales à la place de l'avatar) ; `pidof` non vide. **Verdict humain sur captures** : aucune image cassée ni clignotement permanent ; logos de repli propres ; images réelles au retour du réseau.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-SansAvatar`, `N-Avion`, `I-Neuf` · **Grappe** : `G-RESEAU` · **Raison** : rendu des images et du repli jugé sur capture ; absence de « null » et de crash assertable
- [ ] OK [ ] KO

### CT-20.9 — `MKText` : taille retrouvée  📱 `#204` `#314`
- **Étapes** : 1. Accueil, « Équipe », « Saison 4 » ; dump → `h0` (hauteur `bounds` du nœud du 1ᵉʳ chiffre clé, ex. winrate « 52,38 % »). 2. Menu de saison › « Saison 1 » ; dump. 3. « Tout l'historique » ; dump. 4. « Saison 4 » ; dump → `h4`. 5. Wars : faire défiler vite (`input swipe` répétés) puis revenir en haut ; dump d'une cellule → `c1`, et de la même cellule au 1ᵉʳ affichage → `c0`.
- **Attendu** : la hauteur du nœud « 52,38 % » dans `h4` = celle de `h0` (la taille repart du `fontSize` nominal après des valeurs plus longues) ; `c1` = `c0` (cellule réutilisée au défilement : mêmes dimensions de texte).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-20.10 — Icônes de l'application et de notification  📱 `#446`
- **Note** : l'application n'a pas de calque monochrome (l'icône reste en couleur quand les icônes à thème sont activées) ; la notification utilise une cloche.
- **Étapes** : 1. Lanceur : icône, puis icônes à thème (Android 13+). 2. Émettre la notification de test ; capture de la barre d'état.
- **Attendu** : icône lisible dans les trois cas (pas de carré ni de disque uni) ; cloche dans la barre d'état.
- **Exécution** : `semi` · **Prérequis réf.** : `A1` · **Grappe** : `G-LECTURE` · **Raison** : rendu visuel
- [ ] OK [ ] KO

### CT-20.11 — Singulier des libellés comptés  📱🎯 `#535`
- **Étapes** : 1. Réunir 1 war, 1 course restante et une série de 1 ; dumps en FR et EN.
- **Attendu** : accord au singulier partout (« 1 war », « 1 course restante » sur la carte de score, série de 1 ; la bannière affiche « 1 course restante »).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `X-Locale` · **Grappe** : `G-SYSTEME` · **Raison** : états à préparer
- [ ] OK [ ] KO

### CT-20.13 — Grand écran en paysage (Android 16+)  📱🎯  `#520`
- **Étapes** : 1. Appareil ≥ 600 dp (tablette, pliable ouvert), Android 16+ : passer en paysage ; parcourir les écrans de référence.
- **Attendu** : l'app pivote (comportement accepté, sans mise en page dédiée) ; les écrans restent utilisables, aucun bouton principal inatteignable.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-SYSTEME` · **Raison** : appareil grand écran ; la demande de portrait y est sans effet
- [ ] OK [ ] KO

### CT-20.14 — Langue autre que français ou anglais : « Voir par période »  📱🎯  `#534`
- **Étapes** : 1. `--locales de` ; Wars › « Voir par période » ; dump. 2. Ouvrir le calendrier « Du » ; capture.
- **Attendu** : libellés de l'app et calendrier (mois, jours) en anglais, aucun `???`.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-SYSTEME` · **Raison** : calendrier jugé sur capture
- [ ] OK [ ] KO

### CT-20.15 — Dialogue long en très grande police  📱🎯 `#534`
- **Étapes** : 1. Police et affichage au maximum. 2. Stats › ⓘ « éclairs par war » ; faire défiler le dialogue ; capture. 3. Restaurer.
- **Attendu** : le texte défile et le bouton « Fermer » reste atteignable.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-SYSTEME` · **Raison** : jugement visuel
- [ ] OK [ ] KO

### CT-20.16 — Aucune permission publicitaire  🧰 `#534`
- **Étapes** : 1. `adb shell dumpsys package fr.harmoniamk.statsmkworld` (ou manifeste release fusionné) ; chercher `AD_ID` et `ADSERVICES`.
- **Attendu** : aucune occurrence.
- **Exécution** : `auto` · **Prérequis réf.** : `A1` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-20.17 — Langue système écrite de droite à gauche  📱🎯

- **Étapes** : 1. `--locales ar` ; relancer ; Accueil et un écran avec flèche de retour ; captures. 2. Restaurer `--locales fr`.
- **Attendu** : textes en anglais et mise en page de gauche à droite (KO attendu : le système inverse la mise en page).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-SYSTEME` · **Raison** : sens de mise en page jugé sur capture
- [ ] OK [ ] KO

---

## 21. Robustesse : réseau, interruptions et système

> **Périmètre** : Réseau instable, portail captif, stockage plein, heure erronée, fuseaux, gros historique. Sauf mention, session `C-Leader` Larii (18595, équipe 874, roster 3931) ; war de test : Profil › Debug › « Créer une war de test » ; saisie `SC(p1,…,p6)` : cf. en-tête du pôle 10 ; réseau : `adb shell cmd connectivity airplane-mode enable|disable` ; les manipulations système (heure, fuseau, `iptables`, remplissage) demandent un AVD rootable (`adb root`) et se **restaurent** en fin de cas. Lecture RTDB : `GET <URL RTDB stats-mkworld-debug>/currentWars/3931.json`. Chaque lecture = un `uiautomator dump`.

### CT-21.1 — Réseau instable (coupe / reprend)  📱🎯 `#315`
- **Étapes** : 1. Wars › « + » › « Dash Team » › 6 joueurs › « Démarrer la war » ; attendre « WAR EN COURS ». 2. Lancer en arrière-plan sur l'hôte : `for i in 1 2 3 4 5 6; do adb shell cmd connectivity airplane-mode enable; sleep 5; adb shell cmd connectivity airplane-mode disable; sleep 5; done`. 3. Pendant la boucle, saisir 3 courses `SC(1,3,5,8,10,12)`. 4. Après la fin de la boucle, attendre 30 s ; dump → `apres` ; `GET currentWars/3931.json`.
- **Attendu** : `apres` contient « Courses jouées · 3 » et « 9 courses restantes » ; `GET` : **3** courses, numérotées 1 à 3, aucune dupliquée ; score nous = 3 × 42 = **126**, adversaire **120** ; `pidof` non vide.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-21.2 — Wi-Fi sans accès Internet (portail captif)  📱🎯 `#315`
- **Étapes** : 1. `adb root` ; bloquer le trafic de l'app, réseau « connecté » : `adb shell iptables -I OUTPUT 1 -m owner --uid-owner <uid> -j REJECT` (uid : `dumpsys package fr.harmoniamk.statsmkworld | grep userId`). 2. Profil › « Rafraîchir les données » ; attendre 20 s ; dump + capture → `a`. 3. Registre › « Joueurs » ; taper « lar » ; attendre 15 s ; dump → `b`. 4. Wars › « + » › « Dash Team » › 6 joueurs › « Démarrer la war » ; attendre 15 s ; dump + capture → `c`. 5. `adb shell iptables -D OUTPUT -m owner --uid-owner <uid> -j REJECT`.
- **Attendu** : `a` : plus de « Récupération… » au bout de 20 s (pas de chargement infini) ; `b` : « Erreur réseau, réessaie » et plus de `ProgressBar` ; `c` : l'écran reste au récap (pas de « WAR EN COURS »), `GET currentWars/3931.json` = `null` ; `pidof` non vide. **Verdict humain sur captures** : toasts « Échec de la synchronisation, réessaie plus tard » (a) et « Impossible de démarrer la war : vérifie ta connexion et réessaie » (c).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : toasts éphémères absents du dump : à juger sur capture ; blocage du réseau (`iptables`, AVD rootable) remplaçant un vrai portail captif ; absence de chargement infini assertable
- [ ] OK [ ] KO

### CT-21.3 — Espace de stockage presque plein  📱🎯 `#315`
- **Étapes** : 1. Accueil, « Équipe », « Saison 4 » ; dump → `avant`. 2. `adb root` ; remplir : `adb shell "dd if=/dev/zero of=/data/local/tmp/fill bs=1M"` jusqu'à `df /data` ≤ 20 Mo disponibles. 3. Profil › « Rafraîchir les données » ; attendre 30 s ; dump. 4. Wars › war n° 129 › « Générer le Tab (PDF) » › 6 lignes (CT-13.6) › « Générer le tab (classique) » ; attendre 10 s ; dump. 5. `adb shell rm /data/local/tmp/fill` ; `force-stop` ; `monkey` ; Accueil, « Équipe », « Saison 4 » ; dump → `apres`.
- **Attendu** : aucun crash pendant 3 et 4 (`pidof` non vide, `FATAL EXCEPTION` : 0) ; `apres` = `avant` (base locale intacte : bilan 55-0-50, 52,38 %) ; si le message « Impossible d'enregistrer l'image » apparaît à l'étape 4, le noter.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-21.4 — Heure du téléphone erronée  📱🎯 `#315`
- **Étapes** : 1. `adb root` ; `adb shell settings put global auto_time 0` ; avancer l'horloge de 5 jours : `adb shell date $(date -v+5d +%m%d%H%M%Y.%S)` (macOS ; Linux : `date -d '+5 days' +%m%d%H%M%Y.%S`). 2. Relancer l'app ; Debug › « Créer une war de test » (terminée) ; « Valider la war ». 3. Wars, saison en cours ; dump → `futur`. 4. Wars › « Voir par période » › « Du » = « Au » = date du jour réel ; dump → `p`. 5. Remettre l'heure réelle (`auto_time 1`) ; relancer ; Wars ; dump → `saison` ; choisir « Tout l'historique » ; dump → `retour`. 6. Réimporter `/wars/3931`.
- **Attendu** : `futur` : la war de test est en **tête** de liste (tri par date, elle porte la date du futur), la liste reste ordonnée (dates décroissantes), `pidof` non vide ; `p` : la war du futur n'y figure pas ; `saison` : la war du futur est absente (la saison en cours s'arrête à « maintenant ») ; `retour` : elle est listée en tête, aucune war supprimée ni dupliquée.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Horloge`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-21.5 — Changement de fuseau / heure d'été  📱🎯 `#315`
- **Étapes** : 1. `adb shell service call alarm 3 s16 Europe/Paris` ; Wars › « Voir par période » › « Du » = « Au » = 10/05/2026 › « Appliquer » ; dump → `paris10` ; idem 11/05/2026 → `paris11`. 2. `adb shell service call alarm 3 s16 Australia/Sydney` ; relancer l'app ; Wars, « Saison 2/3 » : dump des wars n° 220 (Paris 10/05/2026 23:58) et n° 221 (Paris 11/05/2026 00:03) → `syd` ; période 10/05 → 10/05 → `syd10` ; 11/05 → 11/05 → `syd11`. 3. Restaurer `Europe/Paris`.
- **Attendu** : `paris10` contient la war n° 220 seulement, `paris11` la n° 221 ; sous Sydney (UTC+10, soit 07:58 et 08:03 le 11/05) : la date affichée dans `syd` pour **chaque** war est la même que celle du filtre qui la retient : n° 220 et n° 221 apparaissent toutes deux dans `syd11` et aucune dans `syd10` ; aucune war n'est affichée à une date mais retenue par une autre (cohérence affichage ↔ période), regroupement par mois cohérent.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Horloge`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-21.6 — Gros historique  📱🎯 `#315`
- **Prérequis** : équipe avec 200+ wars : équipe 874 (440 wars), 2601 ou 3240 du jeu de test.
- **Étapes** : 1. `adb shell dumpsys gfxinfo fr.harmoniamk.statsmkworld reset`. 2. Wars, « Tout l'historique » : faire défiler du haut au bas en 5 swipes rapides ; `dumpsys gfxinfo fr.harmoniamk.statsmkworld` → `jank_wars`. 3. Statistiques et Classements : ouvrir chacun, changer 3 fois de saison ; `gfxinfo` → `jank_autres`. 4. `adb shell dumpsys meminfo fr.harmoniamk.statsmkworld | grep "TOTAL PSS"` avant / après ; `adb logcat -d | grep -c "ANR in"`.
- **Attendu** : `ANR in` : 0 ; aucun écran figé : chaque dump suivant un changement de saison est obtenu en moins de 2 s ; relevés `Janky frames` et `TOTAL PSS` consignés (la mémoire ne croît pas à chaque cycle). **Verdict humain** sur le pourcentage de frames lentes et la fluidité ressentie.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `D-Volumineux`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : le seuil de fluidité acceptable est un jugement ; l'agent relève les mesures (`gfxinfo`, `meminfo`, ANR), un humain tranche
- [ ] OK [ ] KO

### CT-21.7 — Avatars et logos hors-ligne : placeholders  📱🎯 `#275` `#315`
- **Prérequis** : app installée, images MKCentral jamais chargées (données effacées ou cache vidé), puis mode avion.
- **Étapes** : 1. Session `C-Leader` Larii ; attendre « Momentum ». 2. Vider le cache d'images : `adb shell run-as fr.harmoniamk.statsmkworld sh -c 'rm -rf cache/*'` ; `force-stop`. 3. Mode avion on ; relancer l'app ; attendre « Momentum ». 4. Parcourir Accueil, Wars, la war en cours (Debug › « Créer une war de test »), Statistiques, Classements, Profil ; dump + capture de chacun. 5. Mode avion off ; attendre 15 s ; recapturer Accueil et Profil.
- **Attendu** : aucun dump ne contient « null » ; chaque ligne de joueur contient son pseudo ; `pidof` non vide. **Verdict humain sur captures** : aucune zone vide ni image cassée : avatar joueur → initiales sur pastille colorée ; logo d'équipe → tag (2 lettres) sur la couleur de l'équipe ; chemin absent → `default_logo` ; au retour du réseau, les vraies images remplacent les placeholders.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `I-Neuf`, `W-EnCours` · **Grappe** : `G-RESEAU` · **Raison** : rendu des placeholders jugé sur capture ; absence de « null » et de crash assertable
- [ ] OK [ ] KO

### CT-21.8 — Transfert vers un nouveau téléphone  📱🎯  `#520`
- **Étapes** : 1. Transférer l'appareil (câble ou Wi-Fi) vers un autre téléphone ; ouvrir l'app.
- **Attendu** : la session Discord n'est pas reprise.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1` · **Grappe** : `G-LECTURE` · **Raison** : deux appareils physiques
- [ ] OK [ ] KO

---

## 22. Cas limites transverses

> **Périmètre** : Pseudos exotiques, doublons de pseudo, scores aux bornes.

### CT-22.1 — Joueur au pseudo exotique  📱🎯 `#316`
- **Étapes** : 1. Session `T-Dédiée` / `C-Leader` : 16304 Hope (équipe 3240). 2. Choisir sur MKCentral des joueurs **réels** au pseudo exotique (emoji, caractères asiatiques, accents, pseudo long) ; les ajouter par REST sous `newAllies/3240/<id réel>`. 3. Profil › « Rafraîchir les données » ; attendre la fin. 4. Profil › Équipe › « Alliés » : dump → `liste` + capture. 5. `adb shell pidof fr.harmoniamk.statsmkworld`. 6. Remise à zéro : réimporter `/newAllies/3240` (`T-Dédiée`).
- **Attendu** : après 4 : `liste` contient les pseudos MKCentral des joueurs ajoutés (au moins le début du plus long) et les alliés d'origine ; après 5 : un pid est renvoyé (pas de crash). **Verdict humain sur capture** : emoji, caractères asiatiques et accents rendus (pas de carré), pseudo long tronqué proprement, aucune rupture de mise en page.
- **Limite** : la synchro écarte les ids fictifs et lit le nom sur MKCentral, pas dans la RTDB : seuls des ids réels sont utilisables. Sans joueur réel adapté, noter le cas `non-execute`.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF` · **Raison** : rendu des emoji / caractères asiatiques et de la mise en page jugé sur capture ; présence des pseudos et absence de crash assertables
- [ ] OK [ ] KO

### CT-22.2 — Deux joueurs de même pseudo  📱🎯 `#316`
- **Étapes** : 1. Session `T-Dédiée` / `C-Leader` : 16304 Hope (équipe 3240). 2. Ajouter par REST sous `newAllies/3240/<id réel>` un joueur MKCentral **réel** homonyme d'un membre du roster 4031. 3. Profil › « Rafraîchir les données » ; attendre la fin. 4. Profil › Équipe : dump → `membres` ; « Alliés » : dump → `allies`. 5. Stats équipe, « Tout l'historique », onglet Joueurs : dump → `stats`. 6. Remise à zéro : réimporter `/newAllies/3240` (`T-Dédiée`).
- **Attendu** : après 4 : `membres` et `allies` contiennent chacun exactement 1 ligne au nom commun (listes distinctes) ; après 5 : une seule ligne de ce nom (stats du membre, non fusionnées avec l'allié sans war).
- **Limite** : voir CT-22.1 (ids réels uniquement) ; sans homonyme réel, noter le cas `non-execute`.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-22.3 — Score exactement aux bornes  📱🎯 `#316`
- **Étapes** : 1. Session `C-Leader` Larii (équipe 874, roster 3931), `D-Fixtures` : deux wars sont déjà importées, sans saisie (18/12/2026 13:00 contre Dry Shell : 12 × `SC(1,2,3,4,5,6)`, 61 pts par course, brut 732 ; 14:00 contre Brigade Fantôme : 12 × `SC(7,8,9,10,11,12)`, 21 pts par course, brut 252). 2. Wars › tuile de la war de 13:00 : dump du détail → `max`. 3. Wars › tuile de la war de 14:00 : dump du détail → `min`.
- **Attendu** : `max` : **732 – 252**, écart **+480** (2 × 732 − 984), résultat « Victoire » ; `min` : **252 – 732**, écart **-480**, résultat « Défaite » ; la saisie réelle d'une war complète reste couverte par CT-24.1 et CT-24.8 ; aucun score supérieur à 732 ni inférieur à 252 dans les dumps ; pas de texte tronqué sur les scores (« 732 », « 252 » lisibles en entier dans le dump).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `D-Fixtures`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-FIXTURES`
- [ ] OK [ ] KO

### CT-22.4 — Initiales d'un pseudo à emoji  📱🎯 `#449`
- **Étapes** : 1. Afficher un joueur réel dont un mot du pseudo commence par un emoji ; capture du médaillon.
- **Attendu** : initiales lisibles (pas de demi-caractère).
- **Exécution** : `semi` · **Prérequis réf.** : `A1` · **Grappe** : `G-LECTURE` · **Raison** : rendu visuel
- [ ] OK [ ] KO

### CT-22.5 — Course à l'index de circuit inconnu  📱🎯
- **Étapes** : 1. War portant une course à l'index de circuit inconnu ; ouvrir son détail et générer le tab.
- **Attendu** : libellé « - », fond de tab de repli, aucun crash.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : manipulation ou observation à juger par un humain
- [ ] OK [ ] KO

### CT-22.6 — Pseudo commençant par « / »  📱🎯  `#534`
- **Étapes** : 1. Disposer d'un joueur dont le nom MKCentral commence par « / » (réponse réécrite par proxy), puis synchroniser. 2. Ouvrir les listes qui l'affichent (Profil › « Équipe », Classements › « Joueurs ») ; dumps.
- **Attendu** : le nom affiché est le premier segment non vide du pseudo.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `P-Proxy` · **Grappe** : `G-LECTURE` · **Raison** : nom à fabriquer : MKCentral est en production
- [ ] OK [ ] KO

---

## 23. Sécurité Firebase (console)

> **Périmètre** : Auth anonyme, règles RTDB, parcours release.

### CT-23.1 — Auth anonyme activée  🔥 `#129` `#317`
- **Étapes** : 1. REST : `POST https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=<API_KEY>` avec `{"returnSecureToken":true}` (clé Web du projet de test, lue dans `google-services.json`, jamais écrite dans le cahier) ; retenir `idToken` → `<idToken>`. 2. REST : `POST https://identitytoolkit.googleapis.com/v1/accounts:lookup?key=<API_KEY>` avec `{"idToken":"<idToken>"}`. 3. Nettoyage : `POST https://identitytoolkit.googleapis.com/v1/accounts:delete?key=<API_KEY>` avec `{"idToken":"<idToken>"}`.
- **Attendu** : après 1 : HTTP 200, réponse avec `idToken` et `localId` non vides (pas d'erreur `OPERATION_NOT_ALLOWED` ni `ADMIN_ONLY_OPERATION`) ; après 2 : `users[0].providerUserInfo` est vide (compte anonyme, aucun fournisseur) ; après 3 : HTTP 200.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `Console` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-23.2 — Règles RTDB `auth != null`  🔥 `#129` `#317` `#453` `#493` `#534`
- **Étapes** : 1. REST : `POST https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=<API_KEY>` avec `{"returnSecureToken":true}` ; retenir `idToken` → `<idToken>`. 2. REST non authentifié : `GET <RTDB_URL>/wars/3931.json?shallow=true` ; `PUT <RTDB_URL>/currentWars/ct232.json` avec `{"id":1,"teamHost":"ct232","teamOpponent":["y"]}`. 3. REST authentifié : `GET <RTDB_URL>/wars/3931.json?shallow=true&auth=<idToken>` ; `PUT <RTDB_URL>/currentWars/ct232.json?auth=<idToken>` avec `{"id":1,"teamHost":"ct232","teamOpponent":["y"]}` ; `GET <RTDB_URL>/currentWars/ct232.json?auth=<idToken>`. 4. Règles déployées : `GET <RTDB_URL>/.settings/rules.json` avec l'en-tête `Authorization: Bearer <access_token service account>`. 5. Nettoyage : `DELETE <RTDB_URL>/currentWars/ct232.json?auth=<idToken>` ; supprimer le compte anonyme : `POST https://identitytoolkit.googleapis.com/v1/accounts:delete?key=<API_KEY>` avec `{"idToken":"<idToken>"}`.
- **Attendu** : après 2 : les deux requêtes renvoient HTTP **401** (`Permission denied`) et `currentWars/ct232` reste absent ; après 3 : le `GET` renvoie HTTP **200** avec des clés de wars, le `PUT` HTTP **200**, le dernier `GET` renvoie ce même objet ; après 4 : la racine ne contient que `".read": "auth != null"` (aucun `.write` à la racine), les `.write` sont portés par les nœuds (`auth != null`, `tags` exigeant en plus `tagWriters/<uid>` ; aucun `true`), et le document déployé est identique à `database.rules.json` en entier. **KO attendu** sur ce dernier point tant que les règles du dépôt ne sont pas déployées.
- **Constat recette 20/12** : OK mais Firebase envoie toujours le mail « règles non sécurisées » : trouver comment le faire cesser (durcissement par équipe) ; hors assertion de ce cas.
- **Note** : `ct232` n'est le roster d'aucune équipe : ni l'app ni l'overlay ne lisent ce nœud.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `Console` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-23.3 — Parcours complet sur build release  📱 `#129` `#317`
- **Étapes** : 1. Installer le build release signé (`adb install -r <release.apk>`), relever `adb logcat -c`. 2. Sur A1, se connecter avec le compte Discord de test (onboarding jusqu'à « Tout est prêt ! ») ; dump. 3. Sur A2, se connecter avec un compte de la même équipe. 4. A1 : Wars › « + » › adversaire › 6 joueurs › « Démarrer la war ». 5. A2 : dump de l'Accueil, appuyer sur la bannière, dump. 6. A1 : Wars, saison par saison ; Profil › « Équipe » › « Alliés » ; dumps. 7. A1 : Registre, rechercher un joueur ; ouvrir une war officielle puis sa fiche tournoi ; générer un tab HLorenzi ; dumps. 8. A1, avec le compte désigné par `debug_player_id` : Profil › « Debug / Matrice » ; dump. 9. `adb logcat -d | grep -iE "permission denied|DatabaseError"`.
- **Attendu** : après 2 : l'Accueil est affiché ; après 5 : A2 montre la bannière « En direct » puis l'écran « War en cours » avec le même adversaire ; après 6 et 7 : wars, saisons, alliés, résultat de recherche, fiche tournoi et aperçu du tab non vides ; après 8 : l'écran Debug s'affiche ; après 9 : sortie vide.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import`, `F-Discord`, `B-Release`, `A2`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : nécessite un build release signé (clé de signature) fourni par l'humain, une connexion Discord OAuth2 interactive et un second appareil
- [ ] OK [ ] KO

### CT-23.4 — Compte anonyme sans équipe : accès aux données d'une autre équipe  🔥🎯
- **Étapes** : 1. REST : `POST https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=<API_KEY>` avec `{"returnSecureToken":true}` ; retenir `idToken` → `<idToken>` (compte sans équipe). 2. REST authentifié (`?auth=<idToken>`) : `GET <RTDB_URL>/wars/4031.json?shallow=true`, `GET <RTDB_URL>/users/3240/54894/role.json`, `GET <RTDB_URL>/seasons/3240.json` ; conserver les réponses. 3. REST authentifié : `PUT <RTDB_URL>/wars/4031/ct234.json` avec `{"id":"ct234","teamHost":"4031","teamOpponent":["y"]}` ; `PUT <RTDB_URL>/users/3240/54894/role.json` avec `1` ; `PUT <RTDB_URL>/seasons/3240.json` avec la valeur lue en 2. 4. Nettoyage : `rtdb.py delete wars/4031/ct234`, réimporter la base 3240 (`rtdb.py import --team 3240`) ; supprimer le compte : `POST https://identitytoolkit.googleapis.com/v1/accounts:delete?key=<API_KEY>` avec `{"idToken":"<idToken>"}`.
- **Attendu** : après 2 et 3 : HTTP **401** sur chaque requête (attendu après durcissement ; avec les règles du dépôt actuelles : **200**, donc KO).
- **Note** : KO attendu : règles non scopées par équipe (AUDIT A2). La lecture reste autorisée tant que le `.read` racine est conservé pour les builds 4.1.x, même après un durcissement des écritures.
- **Exécution** : `auto-script` · **Prérequis réf.** : `Console`, `D-Import`, `T-Dédiée` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-23.5 — Écriture authentifiée sur un nœud inconnu  🔥🎯
- **Étapes** : 1. REST : `POST https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=<API_KEY>` avec `{"returnSecureToken":true}` ; retenir `idToken` → `<idToken>`. 2. REST authentifié : `PUT <RTDB_URL>/inconnu/x.json?auth=<idToken>` avec `1` ; même requête sur l'ancien nœud `debug/x`. 3. REST compte de service : `rtdb.py get inconnu/x`. 4. Nettoyage : supprimer le compte : `POST https://identitytoolkit.googleapis.com/v1/accounts:delete?key=<API_KEY>` avec `{"idToken":"<idToken>"}`.
- **Attendu** : après 2 : HTTP **401** (`Permission denied`) sur les deux ; après 3 : `null`.
- **Note** : les règles du dépôt n'ont aucun `.write` à la racine : un nœud inconnu est refusé dès qu'elles sont déployées (AUDIT A2).
- **Exécution** : `auto-script` · **Prérequis réf.** : `Console` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-23.6 — Écriture d'un nœud entier refusée  🔥🎯
- **Étapes** : 1. REST : `POST https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=<API_KEY>` avec `{"returnSecureToken":true}` ; retenir `idToken` → `<idToken>`. 2. REST authentifié : `PUT` avec `{}` puis `DELETE` sur `<RTDB_URL>/users/3240.json`. 3. Idem sur `<RTDB_URL>/wars/4031.json`. 4. Idem sur `<RTDB_URL>/newAllies/3240.json`. 5. REST compte de service : `rtdb.py get users/3240`, `wars/4031`, `newAllies/3240`. 6. Nettoyage : supprimer le compte : `POST https://identitytoolkit.googleapis.com/v1/accounts:delete?key=<API_KEY>` avec `{"idToken":"<idToken>"}` ; en cas d'écriture acceptée, `rtdb.py import --team 3240`.
- **Attendu** : après 2, 3 et 4 : HTTP **401** sur les six requêtes ; après 5 : les trois nœuds sont identiques au jeu importé.
- **Exécution** : `auto-script` · **Prérequis réf.** : `Console`, `D-Import`, `T-Dédiée` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-23.7 — Overlay OBS avec les règles déployées  🔥📱 `#493`
- **Étapes** : 1. Déployer `database.rules.json` sur la base de test. 2. Créer une war en cours (Debug › « Créer une war de test »). 3. Ouvrir dans OBS une copie locale de WarOverlay pointée sur la base de test, pour le roster de la war (lecture de `currentWars/<rosterId>` et `tags`). 4. Relever ce qu'affiche l'overlay.
- **Attendu** : après 4 : l'overlay affiche l'adversaire et le score de la war en cours.
- **Note** : le site publié (`stats-mkworld-overlay.web.app`) vise la production en dur, il ne permet pas de dérouler ce cas. L'overlay s'authentifie en anonyme : activer *Anonymous* sur le projet de test.
- **Exécution** : `manuel` · **Prérequis réf.** : `Console`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : copie locale de WarOverlay reconfigurée et OBS requis
- [ ] OK [ ] KO

### CT-23.8 — Version publiée 4.1.1 avec les règles par nœud  📱🔥
- **Étapes** : 1. Déployer `database.rules.json` sur la base de test. 2. Installer l'APK publié 4.1.1 et se connecter. 3. A1 : démarrer une war ; A2 (même équipe) : ouvrir la war en cours. 4. A1 : saisir une course ; dump A2. 5. A1 : saisir jusqu'à 12 courses, « Valider la war » ; ouvrir Wars ; dump. 6. `adb logcat -d | grep -i "permission denied"`.
- **Attendu** : après 4 : A2 affiche la course et le même score ; après 5 : la war est listée dans Wars et absente de `currentWars` ; après 6 : sortie vide.
- **Exécution** : `manuel` · **Prérequis réf.** : `Console`, `A2`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : build publié 4.1.1 et second appareil requis
- [ ] OK [ ] KO

### CT-23.9 — Cloud Functions : appels authentifiés mais invalides  🔥🎯
- **Étapes** : 1. REST : `POST https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=<API_KEY>` avec `{"returnSecureToken":true}` ; retenir `idToken` → `<idToken>`. 2. `POST https://europe-west1-<id>.cloudfunctions.net/exchangeDiscordCode` avec l'en-tête `Authorization: Bearer <idToken>` et, tour à tour : `redirectUri` hors liste ; `code` absent ; `code` de plus de 512 caractères ; faux `code` avec le bon `redirectUri`. 3. Nettoyage : supprimer le compte : `POST https://identitytoolkit.googleapis.com/v1/accounts:delete?key=<API_KEY>` avec `{"idToken":"<idToken>"}`.
- **Attendu** : `INVALID_ARGUMENT` pour les trois premiers, `FAILED_PRECONDITION` pour le faux code, sans corps de réponse Discord.
- **Exécution** : `semi` · **Prérequis réf.** : `F-Discord` · **Grappe** : `G-LECTURE` · **Raison** : identifiant du projet Firebase à fournir
- [ ] OK [ ] KO

### CT-23.10 — Révocation sans session Firebase  🔥🎯
- **Étapes** : 1. `curl -s -X POST https://europe-west1-<id>.cloudfunctions.net/revokeDiscordToken -H "Content-Type: application/json" -d '{"data":{"token":"x"}}'`.
- **Attendu** : erreur `UNAUTHENTICATED`.
- **Exécution** : `semi` · **Prérequis réf.** : `F-Discord` · **Grappe** : `G-LECTURE` · **Raison** : identifiant du projet Firebase à fournir
- [ ] OK [ ] KO

### CT-23.11 — Rotation du client secret Discord  📱🔥
- **Étapes** : 1. Faire tourner le secret sur Discord, le reposer dans Secret Manager et redéployer les fonctions ; relever `minimumVersion`. 2. Se connecter avec la version courante. 3. Lancer une version antérieure.
- **Attendu** : la version courante se connecte ; la version antérieure est bloquée par « Mise à jour nécessaire ».
- **Exécution** : `manuel` · **Prérequis réf.** : `F-Discord`, `RC-MinVer`, `B-Release` · **Grappe** : `G-LECTURE` · **Raison** : opération de production réservée au mainteneur
- [ ] OK [ ] KO

### CT-23.12 — Écriture authentifiée acceptée sur chaque chemin prévu  🔥  `#534`
- **Étapes** : 1. REST : `POST https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=<API_KEY>` avec `{"returnSecureToken":true}` ; retenir `idToken` → `<idToken>` et `localId` → `<uid>` ; compte de service : `tagWriters/<uid> = true`. 2. REST authentifié, `PUT` puis `DELETE` : `users/ct239/x` et `newAllies/ct239/x` (`{"id":"x"}`), `wars/ct239/x` (`{"id":1,"teamHost":"ct239","teamOpponent":["y"]}`), `seasons/ct239` (`[{"number":1,"start":1}]`) et `tags` (lire puis reposer la valeur). 3. Nettoyage : retirer `tagWriters/<uid>` et supprimer le compte : `POST https://identitytoolkit.googleapis.com/v1/accounts:delete?key=<API_KEY>` avec `{"idToken":"<idToken>"}`.
- **Attendu** : HTTP **200** sur chaque requête.
- **Exécution** : `auto-script` · **Prérequis réf.** : `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-23.13 — Écriture de `seasons/{teamId}` et de `tags` en entier par un compte sans équipe  🔥🎯  `#534`
- **Étapes** : 1. REST : `POST https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=<API_KEY>` avec `{"returnSecureToken":true}` ; retenir `idToken` → `<idToken>`. 2. Conserver `seasons/3240` et `tags`, puis `PUT` avec `{}` et `DELETE` sur chacun. 3. Restaurer les deux nœuds. Nettoyage : supprimer le compte : `POST https://identitytoolkit.googleapis.com/v1/accounts:delete?key=<API_KEY>` avec `{"idToken":"<idToken>"}`.
- **Attendu** : HTTP **401** sur les requêtes visant `tags` ; HTTP **401** attendu aussi sur `seasons/3240`.
- **Note** : **KO attendu** sur `seasons/3240` : les règles du dépôt acceptent son remplacement et sa suppression (AUDIT A2).
- **Exécution** : `auto-script` · **Prérequis réf.** : `Console`, `D-Import`, `T-Dédiée` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-23.14 — Valeur mal formée sur un nœud autorisé  🔥🎯  `#534`
- **Étapes** : 1. REST : `POST https://identitytoolkit.googleapis.com/v1/accounts:signUp?key=<API_KEY>` avec `{"returnSecureToken":true}` ; retenir `idToken` → `<idToken>`. 2. `PUT users/ct239/x.json?auth=<idToken>` avec `{"name":"x"}` (sans `id`). 3. `DELETE users/ct239/x`. Nettoyage : supprimer le compte : `POST https://identitytoolkit.googleapis.com/v1/accounts:delete?key=<API_KEY>` avec `{"idToken":"<idToken>"}`.
- **Attendu** : HTTP **401** (valeur refusée).
- **Exécution** : `auto-script` · **Prérequis réf.** : `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-23.15 — Cloud Functions : quota par uid et `code_verifier` facultatif  🔥🎯 `#534`
- **Étapes** : 1. Fonctions déployées sur le projet de test ; compte anonyme → `<idToken>`. 2. 11 appels à `exchangeDiscordCode` avec un faux `code` (sans `codeVerifier`, puis avec) en moins de 10 minutes. 3. Supprimer le compte.
- **Attendu** : les 10 premiers : `FAILED_PRECONDITION` (avec ou sans `codeVerifier`) ; le 11e : `RESOURCE_EXHAUSTED` s'il atteint la même instance (quota en mémoire, propre à chaque fonction et à chaque instance : des appels à `revokeDiscordToken` ne s'ajoutent pas à ceux-ci).
- **Exécution** : `semi` · **Prérequis réf.** : `F-Discord` · **Grappe** : `G-LECTURE` · **Raison** : identifiant du projet Firebase à fournir
- [ ] OK [ ] KO

### CT-23.16 — Révocation authentifiée avec un token invalide  🔥🎯

- **Étapes** : 1. Compte anonyme → `<idToken>`. 2. Appeler `revokeDiscordToken` sans `token`, avec `""`, puis avec 513 caractères. 3. Supprimer le compte.
- **Attendu** : chaque appel renvoie `INVALID_ARGUMENT`.
- **Exécution** : `semi` · **Prérequis réf.** : `F-Discord` · **Grappe** : `G-LECTURE` · **Raison** : identifiant du projet Firebase à fournir
- [ ] OK [ ] KO

### CT-23.17 — Échange avec un `codeVerifier` invalide  🔥🎯

- **Étapes** : 1. Compte anonyme → `<idToken>`. 2. Appeler `exchangeDiscordCode` avec `code` et `redirectUri` valides et `codeVerifier` vide, numérique, puis de 513 caractères. 3. Supprimer le compte.
- **Attendu** : chaque appel renvoie `INVALID_ARGUMENT`.
- **Exécution** : `semi` · **Prérequis réf.** : `F-Discord` · **Grappe** : `G-LECTURE` · **Raison** : identifiant du projet Firebase à fournir
- [ ] OK [ ] KO

### CT-23.18 — Secret serveur Discord erroné  📱🔥🎯

- **Étapes** : 1. Sur le projet de test, poser un `DISCORD_API_SECRET` faux et redéployer. 2. Connexion Discord depuis l'app. 3. Restaurer le secret et redéployer.
- **Attendu** : la fonction renvoie `INTERNAL` et l'app affiche « Oups ! ».
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `F-Discord`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : secret à modifier sur le projet de test
- [ ] OK [ ] KO

### CT-23.19 — Valeur mal formée sur les autres nœuds  🔥🎯

- **Étapes** : 1. Compte anonyme → `<idToken>` (inscrit sous `tagWriters/` pour `tags`). 2. `PUT` d'un objet `{"name":"x"}` sur `newAllies/ct239/x`, `wars/ct239/x`, `currentWars/ct239`, `seasons/ct239/0` et `tags/0`. 3. Nettoyer et supprimer le compte.
- **Attendu** : HTTP **401** sur chaque requête ; aucune écriture.
- **Exécution** : `auto-script` · **Prérequis réf.** : `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-23.20 — Écriture de `currentWar` seul acceptée  🔥

- **Étapes** : 1. Compte anonyme → `<idToken>`. 2. `PUT users/ct239/x` et `newAllies/ct239/x` avec `{"currentWar":""}`. 3. Supprimer les deux nœuds et le compte.
- **Attendu** : HTTP **200** sur les deux requêtes (chemin de libération des joueurs d'une war).
- **Exécution** : `auto-script` · **Prérequis réf.** : `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-23.21 — Valeur simple sur `seasons/{teamId}`  🔥🎯

- **Étapes** : 1. Compte anonyme → `<idToken>`. 2. `PUT seasons/ct239` avec `1`. 3. Supprimer le nœud et le compte.
- **Attendu** : HTTP **401** (KO attendu : la valeur simple est acceptée, seuls les enfants sont validés).
- **Exécution** : `auto-script` · **Prérequis réf.** : `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-23.22 — Journal d'un refus Discord : code d'erreur OAuth seul  🔥🧰🎯

- **Étapes** : 1. Fonctions déployées sur le projet de test ; compte anonyme → `<idToken>`. 2. Appeler `exchangeDiscordCode` avec un faux `code` et un `redirectUri` valide. 3. Lire les journaux de la fonction. 4. Supprimer le compte.
- **Attendu** : la ligne « Discord a répondu 400 (…) : invalid_grant » ; ni `code`, ni token, ni corps de réponse dans les journaux.
- **Exécution** : `semi` · **Prérequis réf.** : `F-Discord`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : journaux à lire dans le projet Firebase
- [ ] OK [ ] KO

---

## 24. Parcours de bout en bout

> **Périmètre** : Scénarios complets à dérouler après les pôles : à faire en dernier.
>
> **Wars pré-injectées (`D-Fixtures`)** : CT-24.3, CT-24.5, CT-24.7, CT-24.9, CT-24.13 et CT-24.14 (avec CT-12.4 et CT-22.3) partent de wars déjà importées : aucune saisie course par course (grappe `G-FIXTURES`). CT-24.6 et CT-24.10 passent par Debug › « Créer une war de test » (terminée), sans saisie mais hors fixtures.
> **Cas de saisie réelle conservés (références)** : CT-24.1 (12 courses, 1er lancement), CT-24.8 (saisie, kill, reprise) ; CT-24.2, CT-24.11 et CT-24.12 saisissent en direct pour la synchro ; CT-24.4 saisit 2 courses pour l'annulation.

### CT-24.1 — Premier lancement → première war validée  📱🎯
- **Étapes** : 1. `adb uninstall fr.harmoniamk.statsmkworld` puis `adb install <apk debug>`, lancer l'app ; dump. 2. Dérouler l'onboarding avec « Suivant » jusqu'à « Connexion via Discord » et se connecter (compte Admin) ; attendre « Tout est prêt ! » puis l'Accueil. 3. Wars › « + » ; choisir « Dash Team », 6 joueurs ; « Démarrer la war ». 4. Saisir 12 courses (« Course suivante » : circuit, 6 positions, « Valider »). 5. Relever le score final ; « Valider la war ». 6. Dumps de l'Accueil, de Wars, de Stats › « Équipe » et de Classements › « Adversaires » › « Dash Team ». 7. `adb logcat -d -s AndroidRuntime`.
- **Attendu** : après 1 : « Bienvenue sur Stats MKWorld ! » ; après 5 : la war quitte l'écran « War en cours » ; après 6 : la war est en tête de Wars et des « Derniers résultats » avec le score relevé en 5, Stats › « Équipe » (saison en cours) compte une war de plus que le jeu importé et la fiche « Dash Team » une confrontation de plus ; après 7 : aucune exception.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `C-Admin`, `I-Neuf`, `X-Locale` · **Grappe** : `G-RESEAU` · **Raison** : connexion Discord OAuth2 interactive (parcours de premier lancement)
- [ ] OK [ ] KO

### CT-24.2 — Même war vue sur deux appareils en direct  📱🎯
- **Étapes** : 1. A1 (Larii) et A2 (Guyal, 5052) sur l'Accueil, sans war en cours. 2. A1 : Wars › « + » › « Dash Team » › 6 joueurs › « Démarrer la war ». 3. A2 : attendre ≤ 10 s ; dump de l'Accueil. 4. A1 : saisir 3 courses, en relevant le score après chacune. 5. A2 : ouvrir la bannière ; après chaque course de A1, dump sans toucher. 6. A1 : saisir les courses 4 à 12 puis « Valider la war ». 7. A2 : attendre 15 s ; dump ; Profil › « Rafraîchir les données » ; Wars ; dump.
- **Attendu** : après 3 : bannière « En direct » sur A2 ; après 5 : score et nombre de courses de A2 = ceux de A1 (≤ 10 s) ; après 7 : plus de bannière et la war est dans Wars sur A2 avec le même score.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader`, `C-Admin`, `X-Locale` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-24.3 — War 12 courses avec pénalité, remplacement et éclairs  📱🎯 `#255`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Injecter les fixtures (`rtdb.py fixtures --allow-team 874`) puis Profil › « Rafraîchir les données ». 3. Wars › « Saison 4 » ; ouvrir la war du 18/12/2026 contre Hades ; dump (défiler jusqu'au « Classement joueurs »). 4. « Générer le Tab (PDF) » puis « Générer le tab (classique) » ; capture.
- **Attendu** : après 3 : score net **489 - 465**, écart **+24** (brut 504 - 480, pénalité 15 à chaque camp, déduite une seule fois) ; lignes « VAVA / AHRI / SPIRIT (4) » et « CHRIS / XOOO (8) » ; 4 éclairs ; somme des points des joueurs = 504 ; après 4 : le tab affiche les mêmes scores et pénalités 15 / 15.
- **Constat recette 20/12** : KO. Les pénalités sont déduites plusieurs fois sur le tab, pour chaque équipe (−45 au lieu de −15). Le reste est correct.
- **Note #255** : cause non reproduite en code (somme unique `WarDetails.penaltyOf`, une seule déduction) ; **à confirmer sur appareil**.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `D-Fixtures`, `C-Leader`, `X-Locale` · **Grappe** : `G-FIXTURES`
- [ ] OK [ ] KO

### CT-24.4 — Annulation d'une war en cours  📱
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874) ; dumps de l'Accueil (« Équipe »), de Wars et de Stats › « Équipe » → `avant`. 2. Wars › « + » › « Dash Team » › 6 joueurs › « Démarrer la war ». 3. Saisir 2 courses. 4. « Plus d'actions » › « Annuler la war » › « Supprimer la war ». 5. Dumps de l'Accueil, de Wars et de Stats › « Équipe » → `apres` ; `rtdb.py get currentWars/3931`. 6. Wars › « + » › « Dash Team » › 6 joueurs › « Démarrer la war » ; dump ; puis annuler cette war.
- **Attendu** : après 5 : `apres` = `avant`, pas de bannière « En direct », bouton « + » présent, `currentWars/3931` = `null` ; après 6 : 0 course jouée et score vierge.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-24.5 — Déconnexion puis reconnexion complète  📱
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Injecter les fixtures (`rtdb.py fixtures --allow-team 874`) puis Profil › « Rafraîchir les données ». 3. Dumps de l'Accueil et de Wars (« Saison 4 », titre et 5 wars du 18/12/2026) → `avant`. 4. Profil › « Se déconnecter » › « Déconnexion ». 5. Écran de connexion › « Debug » › id `18595` › « Se connecter » ; attendre l'Accueil. 6. Dumps de l'Accueil et de Wars (« Saison 4 ») → `apres`. 7. Stats › « Équipe », « Saison 4 » ; dump.
- **Attendu** : `apres` = `avant` : **110 wars**, et les 5 wars du 18/12/2026 aux mêmes scores ; après 7 : bilan **58-1-51**.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `D-Fixtures`, `C-Leader`, `X-Locale` · **Grappe** : `G-FIXTURES`
- [ ] OK [ ] KO

### CT-24.6 — Fin de saison : nouvelle saison puis consultation  📱🔥🎯
- **Étapes** : 1. Session `C-Leader` Hope (16304, équipe 3240), sans war en cours. 2. Profil › « Équipe » › « Démarrer une nouvelle saison » › « Démarrer la saison ». 3. Ouvrir le menu de saison dans Accueil, Wars, Stats et Classements ; dumps. 4. Stats › « Équipe » ; dump. 5. Profil › « Debug / Matrice » › « Créer une war de test », « Terminée non validée » › « Générer » ; Accueil › bannière › « Valider la war ». 6. Wars : dump, puis menu de saison › « Saison 4 » ; dump.
- **Attendu** : après 3 : « Saison 5 » au menu et sélectionnée par défaut ; après 4 : « Aucune war sur cette saison » ; après 6 : la « Saison 5 » reste vide et la war créée est listée en « Saison 4 » (la nouvelle saison prend effet le lendemain à 00:01).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `W-EnCours`, `X-Locale` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-24.7 — War 12 joueurs complète vs ATTENDUS.md  📱🎯 `#277`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874), sans war en cours. 2. Accueil, « Équipe », « Saison 4 » ; dump. 3. Injecter les fixtures (`rtdb.py fixtures --allow-team 874`) puis Profil › « Rafraîchir les données ». 4. Wars › ouvrir la war du 18/12/2026 contre Dash Team ; dump. 5. Stats › « Équipe », « Saison 4 » ; dump ; Wars › « Saison 4 » ; dump.
- **Attendu** : après 4 : score **504 - 480**, écart **+24**, aucune pénalité, 12 courses de 42 points ; après 5 : **110 wars**, bilan **58-1-51**, écart moyen entre **+22** et +24 (score moyen 503 en partie entière, `ATTENDUS.md` ; écart = 2 × (moyenne − 492)), contre 105 wars et 55-0-50 avant les fixtures.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `D-Fixtures`, `C-Leader`, `X-Locale` · **Grappe** : `G-FIXTURES`
- [ ] OK [ ] KO

### CT-24.8 — Reprise d'une war après kill de l'app  📱🎯 `#277`
- **Étapes** : 1. Session `C-Admin` Guyal (5052, équipe 874), sans war en cours. 2. Wars › « + » › « Dash Team » › 6 joueurs › « Démarrer la war ». 3. Saisir 4 courses ; dump → `avant`. 4. `adb shell am force-stop fr.harmoniamk.statsmkworld`. 5. `adb shell monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1` ; dump de l'Accueil. 6. Appuyer sur la bannière ; dump. 7. Saisir la course 5 ; dump. 8. Saisir les courses 6 à 12, « Valider la war » ; Wars ; dump.
- **Attendu** : après 5 : bannière « En direct » au score de `avant` ; après 6 : 4 courses, identiques à `avant` ; après 7 : 5 courses, aucune en double ; après 8 : la war est dans Wars et son détail compte 12 courses.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `W-EnCours`, `X-Locale` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-24.9 — Édition d'une course validée  📱🎯 `#277` `#350`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Injecter les fixtures (`rtdb.py fixtures --allow-team 874`) puis Profil › « Rafraîchir les données ». 3. Stats › « Individuelles », « Saison 4 » : relever la position moyenne. 4. Wars › war du 18/12/2026 contre Dash Team ; dump. 5. Appuyer sur la course 3 ; dump. 6. Retour deux fois ; Stats › « Individuelles », « Saison 4 » ; dump.
- **Attendu** : après 5 : l'écran « COURSE » affiche « Course 3 » et les 6 positions, sans bouton « Éditer la course » ; après 6 : position moyenne identique à 3 et score de la war toujours 504 - 480.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `D-Fixtures`, `C-Leader`, `X-Locale` · **Grappe** : `G-FIXTURES`
- [ ] OK [ ] KO

### CT-24.10 — Clôture de saison puis cohérence des stats  📱🎯 `#277` `#350` `#452`
- **Étapes** : 1. Session `C-Leader` Hope (16304, équipe 3240), sans war en cours. 2. Stats › « Équipe » : menu de saison, « Saison 4 » puis « Tout l'historique » ; dumps. 3. Profil › « Équipe » › « Démarrer une nouvelle saison » › « Démarrer la saison ». 4. Ouvrir le menu de saison ; dump. 5. Stats › « Équipe » : « Saison 5 » puis « Tout l'historique » ; dumps. 6. Profil › « Debug / Matrice » › « Créer une war de test », « Terminée non validée » › « Générer » ; Accueil › bannière › « Valider la war ». 7. Stats › « Équipe » : « Saison 4 », « Saison 5 », « Tout l'historique » ; dumps. 8. `rtdb.py get seasons/3240`.
- **Attendu** : après 2 : 102 wars en saison 4, 430 au total ; après 4 : 5 saisons, la 5ᵉ sélectionnée ; après 5 : « Aucune war sur cette saison » puis 430 ; après 7 : saison 4 = **103**, saison 5 = 0, historique = **431** ; après 8 : la saison 4 a un `end` (jour du clic, 23:59) et la saison 5 un `start` au lendemain 00:01.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `W-EnCours`, `X-Locale` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-24.11 — Synchro multi-appareils : saisie croisée  📱🎯 `#277`
- **Étapes** : 1. A1 (`C-Admin` Guyal) et A2 (Larii) sur l'Accueil, équipe 874, sans war. 2. A1 : Wars › « + » › « Dash Team » › 6 joueurs › « Démarrer la war ». 3. A2 : attendre ≤ 10 s ; dump de l'Accueil. 4. A1 : saisir 3 courses. 5. A2 : dump de l'Accueil puis de l'écran de la war (bannière), après chaque course. 6. A1 : saisir les courses 4 à 12, « Valider la war » ; relever le score. 7. A2 : revenir à l'Accueil ; dump ; Profil › « Rafraîchir les données » ; Wars ; dump.
- **Attendu** : après 3 : bannière « En direct » sur A2 ; après 5 : score de A2 = score de A1 après chaque course (≤ 10 s) ; après 7 : bannière absente, war dans Wars sur A2 au score relevé en 6.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Admin`, `C-Leader`, `X-Locale` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-24.12 — Hors-ligne puis retour réseau : saisie conservée et synchronisée  📱🎯 `#277`
- **Étapes** : 1. Session `C-Admin` Guyal ; Wars › « + » › « Dash Team » › 6 joueurs › « Démarrer la war » (réseau actif). 2. `adb shell cmd connectivity airplane-mode enable`. 3. Saisir 3 courses. 4. Dump de l'écran « War en cours » → `local`. 5. `adb shell cmd connectivity airplane-mode disable` ; attendre 15 s. 6. `rtdb.py get currentWars/3931`. 7. Annuler la war (« Plus d'actions » › « Annuler la war » › « Supprimer la war »).
- **Attendu** : après 4 : 3 courses visibles, aucun dialogue bloquant ; après 6 : `tracks` contient exactement 3 courses d'ids distincts, dont la somme des points est le score de `local`.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `N-Avion`, `Console`, `W-EnCours`, `X-Locale` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-24.13 — Bilan et filtres après les fixtures (nul compris)  📱🎯
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Injecter les fixtures (`rtdb.py fixtures --allow-team 874`) puis Profil › « Rafraîchir les données ». 3. Wars › « Saison 4 » ; dump du titre. 4. Appuyer sur « Victoires », « Nuls », « Défaites » ; dump du titre à chaque fois. 5. Stats › « Équipe », « Saison 4 » ; dump du bilan. 6. Menu de saison › « Tout l'historique » ; dump du bilan ; Wars › « Tous » ; dump du titre.
- **Attendu** : après 3 : **110** wars ; après 4 : **58**, **1** (492 - 492 du 18/12) et **51** ; après 5 : **58-1-51**, winrate **52,73 %** ; après 6 : **445** wars, **220-3-222** (totaux de la fin d'`ATTENDUS.md`).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `D-Fixtures`, `C-Leader`, `X-Locale` · **Grappe** : `G-FIXTURES`
- [ ] OK [ ] KO

### CT-24.14 — Extrêmes et séries après les fixtures  📱🎯
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Injecter les fixtures (`rtdb.py fixtures --allow-team 874`) puis Profil › « Rafraîchir les données ». 3. Stats › « Équipe », « Saison 4 » ; défiler jusqu'à « Records & séries » ; dump. 4. Accueil, « Équipe », « Saison 4 » ; dump.
- **Attendu** : après 3 : « Score min » **-480** et « Score max » **+480** (écarts des wars à 252 et 732 points), « Record de victoires » 5, « Record de défaites » 5 ; après 4 : bandeau « Série de 1 défaite », plus de « Série de 3 victoires ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `D-Fixtures`, `C-Leader`, `X-Locale` · **Grappe** : `G-FIXTURES`
- [ ] OK [ ] KO

---

## 25. Exactitude des statistiques (jeu de données) — itération suivante

> **Périmètre** : jeu de données étoffé (#279 : 400 à 500 wars 12p par équipe, wars scénario tracées) ; valeurs recalées sur `test-data/ATTENDUS.md` (régénéré par `gen_rtdb.py`). Les cas « position moyenne / moyenne décimale / joueur remplacé » (anciennement § 12) y sont rattachés ; ils nécessitent un jeu de données adapté. Attendus détaillés : `docs/recette/test-data/ATTENDUS.md`. Les moyennes de points y sont données en partie entière : l'app les affiche à une décimale au plus, et calcule l'écart (2 × (moyenne − milieu)) sur la moyenne non tronquée.

### CT-25.1 — Joueur remplacé : stats war vs circuit  📱 `#181` `#492`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Stats › « Individuelles », « Saison 1 » ; dump du bilan. 3. « Résultats → » ; chercher la war du 04/09/2025 19:45 ; dump. 4. Classements › « Circuits » › « Île Choco 1 », « Joueur » ; dump.
- **Attendu** : après 2 : bilan **41-1-50** sur **92 wars** ; après 3 : la war du 04/09/2025 19:45 (Larii remplacé après 4 courses) est absente de la liste ; après 4 : « Joué 350 fois » : ses courses, wars partielles comprises, comptent dans les circuits et leurs éclairs dans « Shocks obtenus ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.2 — Aucune course non courue comptée  📱 `#181`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Classements › « Circuits » › « Île Choco 1 », « Équipe » ; dump. 3. Appuyer sur « Joueur » ; dump.
- **Attendu** : après 2 : « Joué 382 fois » ; après 3 : « Joué 350 fois » (seules les courses courues par Larii).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.3 — Position moyenne fiche Circuit (joueur)  📱 `#160`
- **Étapes** : 1. `rtdb.py get wars/3931` ; choisir une war où Larii (18595) a couru les 12 courses ; sauvegarder son nœud. 2. Dans ses courses 1 et 2, mettre `index` à `["22"]` (Dry Bones Burnout, jamais joué) et donner à Larii la position 1 puis 2 (en échangeant avec le joueur qui l'occupe) ; `rtdb.py patch wars/3931/<id> <json> --allow-team 874`. 3. Session `C-Leader` Larii (18595, équipe 874) ; Profil › « Rafraîchir les données ». 4. Classements › « Circuits », « Tout l'historique » › « Dry Bones Burnout », « Joueur » ; dump. 5. Remise à zéro : `rtdb.py import --team 874 --allow-team 874`.
- **Attendu** : après 4 : « joué 2 fois » et « Position moy. » **1,5** (ni « 0 » ni « 1 »).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-25.4 — Joueur remplacé : moyenne sur manches courues  📱 `#160`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. `rtdb.py get wars/3931` ; calculer la moyenne des positions de Larii sur toutes les courses `index` = rCI1 qu'il a courues, et leur nombre. 3. Classements › « Circuits » › « Île Choco 1 », « Joueur » ; dump.
- **Attendu** : après 3 : « Joué 350 fois » et « Position moy. » égale à la moyenne de 2 (**6,6**), les courses non courues (wars où il est remplacé) n'entrant pas dans le calcul.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.5 — Fiche Circuit vue équipe : position décimale  📱 `#183`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Classements › « Circuits » › « Île Choco 1 », « Équipe » ; dump.
- **Attendu** : « Position moy. » (celle de Larii, affichée dans les deux modes) vaut **6,6**, non arrondie à l'entier.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.6 — Pilotes (Circuit et Adversaire) : tri sur position  📱 `#183` `#431`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Classements › « Circuits » › « Île Choco 1 », « Équipe » › carte « Pilotes sur ce circuit » › « Classement entier → » ; dumps en défilant. 3. Retour ; Classements › « Adversaires » › « Butiteam », « Équipe » › « Pilotes contre eux » › « Classement entier → » ; dumps en défilant.
- **Attendu** : après 2 et 3 : la liste complète affiche des positions à une décimale au plus, en ordre **croissant** de la valeur affichée.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.7 — Jeu importé : volumes et saisons  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Wars › menu de saison : relever les entrées et celle sélectionnée. 3. menu de saison › « Saison 1 », « Saison 2 », « Saison 3 », « Saison 4 » puis « Tout l'historique » ; dump du titre à chaque fois. 4. `rtdb.py get seasons/874`.
- **Attendu** : après 2 : « Tout l'historique » + 4 saisons, **Saison 4** sélectionnée ; après 3 : S1 100, S2 120, S3 115, S4 105, historique 440 wars ; après 4 : débuts en juin 2025, septembre 2025, mai 2026 et le 19/10/2026, seule la saison 4 sans `end`.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.8 — Bilan d'équipe par saison (Stats › Équipe)  📱 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Stats › « Équipe », fenêtre « Saison », « Amicaux » et « Officiels » cochés. 3. menu de saison › « Saison 1 », « Saison 2 », « Saison 3 », « Saison 4 » puis « Tout l'historique » ; dump à chaque fois.
- **Attendu** : V-N-D (winrate) : S1 46-1-53 (46 %) ; S2 67-0-53 (55,83 %) ; S3 49-1-65 (42,61 %) ; S4 55-0-50 (52,38 %) ; historique 217-2-221 (49,32 %).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.9 — Score, amplitude, régularité et marges d'équipe  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Stats › « Équipe », « Saison 4 » ; dumps en défilant. 3. menu de saison › « Tout l'historique » ; dumps en défilant.
- **Attendu** : S4 : « Écart moyen » +24, « Score min » **-202**, « Score max » **+214**, « Régularité » ± 53, marges +112 et -74. Historique : +24, **-254** / **+294**, ± 51, marges +114 et -64 (min / max en écart, bruts de 391-599 et 365-639 ; marges nettes).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.10 — Bilan de Larii (Stats › Individuelles) : wars jouées en entier seulement  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Stats › « Individuelles ». 3. menu de saison › « Saison 1 », « Saison 2 », « Saison 3 », « Saison 4 » puis « Tout l'historique » ; dump à chaque fois.
- **Attendu** : wars jouées et bilan : S1 92, 41-1-50 (44,57 %) ; S2 101, 53-0-48 (52,48 %) ; S3 99, 42-1-56 (42,42 %) ; S4 101, 52-0-49 (51,49 %) ; historique **393**, 188-2-203 (47,84 %) (440 wars d'équipe, 401 avec au moins une course de Larii).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.11 — Larii : position moyenne, points par war, éclairs par war  📱 `#279` `#492` `#520`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Stats › « Individuelles », « Saison 4 » ; dump de « Indicateurs » et « Records & séries ». 3. menu de saison › « Tout l'historique » ; mêmes dumps.
- **Attendu** : S4 : « Position moy. » 6,1, « Points / war » 86, « Shocks/war » 0,5. Historique : 6,2, 86, 0,5, « Régularité » ± 17, « Score min » 42, « Score max » 132.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.12 — Contribution de Larii  📱🎯 `#279` `#348` `#492`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Stats › « Individuelles », « Tout l'historique » ; défiler jusqu'à « Contribution » ; dump.
- **Attendu** : part des points de l'équipe **17,14 %** (33845 / 197492, wars entières) et des shocks **21,39 %** (185 / 865, toutes les wars où il a couru), à ± 0,1 point.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.13 — Séries (équipe)  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Stats › « Équipe » : pour S1 à S4 puis « Tout l'historique », dumps de « Forme & séries équipe » et « Records & séries ». 3. Accueil, « Équipe », « Saison 4 » ; dump et capture.
- **Attendu** : série en cours / record V / record D : S1 +1 / 5 / 8 ; S2 -2 / 6 / 5 ; S3 +1 / 4 / 6 (le nul final du 16/10/2026 est ignoré) ; S4 +3 / 5 / 5 ; historique +3 / 6 / 8. Après 3 : « Série de 3 victoires » (flamme verte sur la capture).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE` · **Raison** : couleur de la flamme à juger sur capture
- [ ] OK [ ] KO

### CT-25.14 — Top 6 / Bot 6 (manches parfaites / ratées)  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Stats › « Équipe », « Tout l'historique » ; « Records & séries » ; dump. 3. menu de saison › « Saison 1 », « Saison 2 », « Saison 3 », « Saison 4 » puis « Tout l'historique » ; dump à chaque fois. 4. Passer en « Individuelles » ; dans « Distribution des positions » (absente en « Équipe »), dump du pied Top 6 / Bot 6.
- **Attendu** : « Nombre de Top6 » / « Nombre de Bot6 » : historique 34 / 12 ; S1 7 / 2, S2 12 / 5, S3 8 / 3, S4 7 / 2. Le pied de distribution compte des **positions** (1-6 / 7-12), et ses deux parts somment à 100 %.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.15 — Courses gagnées et score moyen par manche (équipe)  📱 `#279` `#443` `#521`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Stats › « Équipe », « Saison 2 » ; dump. 3. menu de saison › « Tout l'historique » ; dump.
- **Attendu** : « Courses gagnées » : S2 55,9 %, historique 52,67 % ; « Score moy./course » en écart signé, à une décimale au plus (entre +2 et +4 dans l'historique).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.16 — Pénalités : points perdus et affichage  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Stats › « Équipe » : « Points perdus en pénalités » pour chaque saison puis « Tout l'historique » ; dumps. 3. Wars, « Saison 2 » : ouvrir les wars du 26/10/2025 22:30, 14/11/2025 23:15 et 10/05/2026 23:58 ; dump de chacune.
- **Attendu** : après 2 : S1 -60, S2 -60, S3 -30, S4 -80, historique -230 ; après 3 : écart net = brut diminué des pénalités une seule fois par camp (26/10 : nous 20 + 10 ; 14/11 : nous 10, eux 15 ; 10/05 : nous 20) ; chacune contient un circuit rejoué.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.17 — War gagnée en brut mais perdue après pénalité  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Wars, « Tout l'historique » : ouvrir la war du 10/05/2026 23:58 ; dump et capture. 3. Idem pour la war du 02/12/2026 22:45. 4. Wars › « Défaites » : chercher ces deux wars.
- **Attendu** : après 2 : net **477 - 487**, écart **-10** (brut 497 - 487, pénalité nous 20) ; après 3 : écart **-14** (brut 495 - 489, pénalité nous 20) ; rouge sur les captures ; après 4 : les deux wars sont listées.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE` · **Raison** : couleur de défaite à juger sur capture
- [ ] OK [ ] KO

### CT-25.18 — Matchs nuls, dont un après pénalité  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Wars, « Tout l'historique » › « Nuls » ; dump et capture. 3. Ouvrir chacune ; dump.
- **Attendu** : 2 wars : 03/08/2025 23:30 (492 - 492, sans pénalité) et 16/10/2026 22:15 (brut 497 - 487, pénalité 10 pour nous) ; écart « 0 » ; pastille blanche sur la capture ; aucune des deux sous « Victoires ».
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE` · **Raison** : couleur de la pastille à juger sur capture
- [ ] OK [ ] KO

### CT-25.19 — Forme récente : 5 et 10 dernières wars (équipe)  📱🎯 `#279` `#521`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Stats › « Équipe », « Tout l'historique », fenêtre « 5 dern. » ; dumps et capture. 3. Fenêtre « 10 dern. » ; dumps et capture.
- **Attendu** : 5 dern. : 3-0-2, winrate 60 % (+10,68 %), écart moyen entre +54 et +56 (score 519 en partie entière), courses gagnées 61,67 %, shocks/war 2,4. 10 dern. : 7-0-3, 70 % (+20,68 %), entre +58 et +60 (521), 66,67 %, 2,2. Aucune évolution sous « Shocks/war » ; sens des flèches à juger sur capture.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE` · **Raison** : sens et couleur des flèches à juger sur capture
- [ ] OK [ ] KO

### CT-25.20 — Classement des adversaires  📱🎯 `#279` `#348` `#442`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Classements › « Adversaires », « Tout l'historique », tri « Occurrences » ; dumps en défilant jusqu'en bas. 3. Curseur « Minimum : 3 » ; dumps. 4. Curseur « Minimum : 6 » ; dumps.
- **Attendu** : après 2 : 40 adversaires ; en tête Butiteam 106 (51,89 %), Dash Team 65 (53,85 %), Hades 45 (33,33 %), Dry Shell 33 (51,52 %), Brigade Fantôme 26 (53,85 %), Les Singes en Balade 20 (60 %), Talentless 17 (52,94 %). Après 3 : 22 adversaires ; après 4 : 16. Les noms des ids 3221 et 3723 viennent du cache MKCentral de l'appareil ; l'id 99999 s'affiche comme équipe inconnue.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.21 — Adversaires atypiques  📱🎯 `#279` `#442`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Classements › « Adversaires », « Tout l'historique » ; chercher les trois adversaires atypiques. 3. Wars : ouvrir les wars du 31/08/2025 23:00, 03/08/2025 19:30 et 25/08/2025 21:30 ; dumps.
- **Attendu** : id `3176` affiché « Hades », distinct du roster Hades `3929` ; id `99999` affiché comme équipe inconnue, scores présents ; id `123456789` affiché « 6v6 Squad » ; aucun crash à l'ouverture.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.22 — Classement des circuits et seuil des podiums  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Classements › « Circuits », « Tout l'historique », tri « Fréquence » ; dumps en défilant. 3. Stats › « Équipe », « Tout l'historique » › carte « Meilleurs / pires circuits » : appliquer chacun de ses tris ; dumps.
- **Attendu** : après 2 : en tête Île Choco 1 (rCI1) ×382, rWSh ×348, rGV3 ×343 ; rGV2 ×1, rMC3 ×1, rGV1 ×2 présents ; DBB et rMC2 absents ; après 3 : les circuits à moins de 3 manches n'apparaissent pas dans les tris winrate et score, et aucun circuit n'est à la fois en Top 3 et en Flop 3.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.23 — Fiche circuit rCI1 (vue équipe)  📱 `#279` `#443` `#521`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Classements › « Circuits » › « Île Choco 1 », « Équipe » ; dumps en défilant.
- **Attendu** : « Joué 382 fois » ; winrate de manche 51,05 % ; « Score équipe » entre « 0 » et « +2 », à une décimale au plus ; « Shocks obtenus » 82.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.24 — Fiche circuit rCI1 en vue joueur (Larii)  📱🎯 `#279` `#520`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Classements › « Circuits » › « Île Choco 1 », « Équipe » ; dump. 3. « Joueur » ; dump.
- **Attendu** : après 2 : « Joué 382 fois » ; après 3 : « Joué 350 fois », « Position moy. » 6,6.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.25 — Classement des joueurs, membres et alliés  📱🎯 `#279` `#453`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Classements › « Joueurs », « Tout l'historique », section « Membres » ; dumps en défilant. 3. Section « Alliés » ; dumps. 4. Tri « Participation » ; dumps.
- **Attendu** : wars jouées en entier (avec au moins une course) : Larii 393 (401), Guyal 258 (267), Aiko 238 (245), Vava / Ahri / Spirit 228 (235), Marss 220 (231), Nosta 209 (214), Spara 184 (186), Symen 84 (86) ; Avend 1 ; AFtt11, Louloutre et Zρh absents ; 10 alliés ; après 4 : Larii 91,14 %, Guyal 60,68 %, Symen 19,55 %.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.26 — Larii remplacé en cours de war  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Wars : ouvrir la war du 04/09/2025 19:45 ; dump du « Classement joueurs ». 3. « Générer le Tab (PDF) » › « Générer le tab (classique) » ; capture. 4. Stats › « Individuelles », « Saison 1 » › « Résultats → » ; dumps.
- **Attendu** : après 2 : « LARII (4) » et « SYMEN (8) » ; après 3 : « Larii (4) » sur le tab ; après 4 : la war est absente de la liste (ses 4 courses restent comptées dans les circuits, CT-25.24).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE` · **Raison** : tab image à juger sur capture
- [ ] OK [ ] KO

### CT-25.27 — Larii entrant en cours de war  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Wars : ouvrir la war du 22/12/2025 21:30 ; dump du « Classement joueurs ». 3. Stats › « Individuelles », « Saison 2 » › « Résultats → » ; dumps.
- **Attendu** : après 2 : « LARII (7) » (les 7 dernières courses) ; après 3 : la war est absente de la liste.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.28 — Double remplacement dans une même war  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Wars : ouvrir la war du 05/12/2026 21:30 ; dump. 3. Ouvrir la war du 12/12/2026 20:15 ; dump.
- **Attendu** : après 2 : Marss (7), Miku/Kirara/Jacopo (3), Aiko (2), somme des points = **578** ; après 3 : Vava / Ahri / Spirit (4), Leviossah (7), Arthug (1), somme = **549**.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.29 — Bornes de saison à la minute près  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Wars, « Saison 2 » : dump du titre et des wars de mai 2026. 3. « Saison 3 » : dump du titre et des wars de mai 2026. 4. « Saison 4 » : défiler jusqu'à la première war.
- **Attendu** : S2 : 120 wars, la dernière est celle du 10/05/2026 23:58 (défaite) ; S3 : 115 wars, la première est celle du 11/05/2026 00:03 (défaite) ; aucune des deux dans les deux saisons ; S4 commence par la war du 19/10/2026 20:30.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.30 — Deux wars le même jour (Voir par période)  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Wars › « Voir par période » ; « Du » 04/01/2026, « Au » 04/01/2026 ; « Appliquer ». 3. Onglet « Wars » ; dump. 4. Onglet « Joueurs » ; dump.
- **Attendu** : après 3 : 2 wars (22:30 et 23:30) ; après 4 : Guyal, Leviossah, Spara et Larii 1/2 ; Vava / Ahri / Spirit, citystar, Aiko et Nosta 2/2.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.31 — Période à cheval sur deux saisons  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Wars › « Voir par période » ; « Du » 10/05/2026, « Au » 11/05/2026 ; « Appliquer » ; dump.
- **Attendu** : exactement 2 wars (23:58 et 00:03), sans doublon, bilan **0-0-2**.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.32 — Filtres Amicaux / Officiels  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Wars, « Tout l'historique » : laisser seul « Amicaux » coché ; dump du titre. 3. Laisser seul « Officiels » ; dump du titre. 4. Stats › « Équipe », « Tout l'historique » : « Amicaux » seul, « Officiels » seul, les deux ; dumps du bilan. 5. Wars, « Saison 1 », « Officiels » seul ; dump. 6. `rtdb.py get wars/3931` ; compter les wars par tournoi.
- **Attendu** : après 2 : 360 wars ; après 3 : 80 ; après 4 : 171-2-187, 46-0-34, puis 217-2-221 ; après 5 : aucune war ; après 6 : ATLAS_LEAGUE 42, EUROLEAGUE 15, LOW_DIV_CUP 13, MKC_FRONTIER 10 (l'app ne filtre pas par tournoi).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.33 — Wars à 6 ou 7 éclairs, un maximum par course  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Wars : ouvrir la war du 09/12/2025 19:30 ; dumps et capture. 3. Idem 04/07/2026 22:45. 4. Idem 25/11/2026 22:45.
- **Attendu** : « Classement joueurs » : compteurs d'éclairs totalisant 6, 7 et 6 ; sur la capture, les tuiles de courses portent au plus une icône d'éclair sans « ×N ».
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` · **Grappe** : `G-LECTURE` · **Raison** : icônes d'éclair à juger sur capture
- [ ] OK [ ] KO

### CT-25.34 — Circuit répété dans une war  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Wars : ouvrir la war du 02/12/2026 22:45 ; dumps des courses. 3. Classements › « Circuits » › « rGV3 » (Vallée Fantôme 3), « Équipe » ; dump « joué N fois ». 4. `rtdb.py get wars/3931` ; compter les courses d'`index` rGV3.
- **Attendu** : après 2 : rGV3 apparaît sur deux tuiles ; N de 3 = compte de 4 = 343 (les deux manches sont comptées).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.35 — Équipe 2601 : un roster ou les deux (mode matrice + Multi-roster)  📱🎯 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Profil › « Debug / Matrice » : saisir `28695`, « Entrer dans la matrice » ; attendre la fin de la synchro. 3. Stats › « Équipe » : « Saison 1 » à « Saison 4 » puis « Tout l'historique » ; Wars : titre ; dumps. 4. Profil › « Debug / Matrice » : sortir de la matrice puis saisir `20230`, « Entrer dans la matrice » ; attendre la fin de la synchro. 5. Stats › « Équipe » : « Saison 1 » à « Saison 4 » puis « Tout l'historique » ; Wars : titre ; dumps. 6. Profil › « Multi-roster » (activer, « OK ») ; `adb shell am force-stop fr.harmoniamk.statsmkworld` ; relancer. 7. Stats › « Équipe » : « Saison 1 » à « Saison 4 » puis « Tout l'historique » ; Wars : titre ; dumps. 8. Profil › « Debug / Matrice » › « Sortir de la matrice » ; désactiver « Multi-roster » ; relancer ; dump des stats d'équipe.
- **Attendu** : après 3 (roster 4642) : 224 wars, 113-1-110 (50,45 %), score moyen 500 (écart entre +16 et +18), S1 52, S2 62, S3 58, S4 52 ; après 5 (roster 4217) : 216 wars, 104-1-111 (48,15 %), 498 (entre +12 et +14), S1 50, S2 58, S3 57, S4 51 ; après 7 : 440 wars, 217-2-221 (49,32 %), 499 (entre +14 et +16), somme sans doublon ; après 8 : stats de l'équipe 874 retrouvées.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `S-Matrice`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.36 — Joueur matrice 28695 (Sheidow / Useless) : stats individuelles  📱 `#279` `#492` `#520`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Profil › « Debug / Matrice » : saisir `28695`, « Entrer dans la matrice » ; attendre la fin de la synchro. 3. Stats › « Individuelles », « Tout l'historique » ; dumps de « Bilan », « Indicateurs ». 4. Profil › « Debug / Matrice » › « Sortir de la matrice ».
- **Attendu** : après 3 : 213 wars entières, 109-1-103 (51,17 %), position moyenne 5,8, points/war 91, shocks/war 0,4.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `S-Matrice`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.37 — Joueur matrice 20230 (Fraude) : stats individuelles  📱 `#279` `#492` `#520`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Profil › « Debug / Matrice » : saisir `20230`, « Entrer dans la matrice » ; attendre la fin de la synchro. 3. Stats › « Individuelles », « Tout l'historique » ; dumps de « Bilan », « Indicateurs ». 4. Profil › « Debug / Matrice » › « Sortir de la matrice ».
- **Attendu** : après 3 : 197 wars entières, 93-1-103 (47,21 %), position moyenne 6,1, points/war 87, shocks/war 0,6.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `S-Matrice`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.38 — Matrice 16304 (Hope) : joueur sans avatar, roster 4031  📱🎯 `#279` `#520`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Profil › « Debug / Matrice » : saisir `16304`, « Entrer dans la matrice » ; attendre la fin de la synchro. 3. Accueil ; capture. 4. Profil (« Joueur ») ; capture. 5. Profil › « Équipe » › « Membres » puis « Alliés » ; dumps et capture. 6. Classements › « Joueurs » ; capture. 7. Wars : ouvrir une war ; capture. 8. Stats › « Individuelles », « Tout l'historique » ; dumps. 9. `adb shell pidof fr.harmoniamk.statsmkworld`. 10. Profil › « Debug / Matrice » › « Sortir de la matrice ».
- **Attendu** : sur les captures : initiales à la place de la photo de Hope, aucune image cassée ; après 5 : 6 membres et 6 alliés ; rôle « Leader » sur le profil ; après 8 : 406 wars entières, 203-2-201 (50 %), position moyenne 6, points/war 88, shocks/war 0,5 ; après 9 : pid non vide.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `C-SansAvatar`, `S-Matrice`, `X-Locale` · **Grappe** : `G-LECTURE` · **Raison** : initiales et images à juger sur capture
- [ ] OK [ ] KO

### CT-25.39 — Matrice 54894 (mattias08) : joueur sans avatar, roster 4031  📱🎯 `#279` `#492` `#520`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Profil › « Debug / Matrice » : saisir `54894`, « Entrer dans la matrice » ; attendre la fin de la synchro. 3. Accueil ; capture. 4. Profil (« Joueur ») ; capture. 5. Profil › « Équipe » › « Membres » puis « Alliés » ; dumps et capture. 6. Classements › « Joueurs » ; capture. 7. Wars : ouvrir une war ; capture. 8. Stats › « Individuelles », « Tout l'historique » ; dumps. 9. `adb shell pidof fr.harmoniamk.statsmkworld`. 10. Profil › « Debug / Matrice » › « Sortir de la matrice ».
- **Attendu** : sur les captures : initiales à la place de la photo de mattias08, aucune image cassée ; après 5 : 6 membres et 6 alliés ; rôle « Membre » sur le profil ; après 8 : 348 wars entières, 178-2-168 (51,15 %), position moyenne 7,1, points/war 74, shocks/war 0,5 ; après 9 : pid non vide.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `C-SansAvatar`, `S-Matrice`, `X-Locale` · **Grappe** : `G-LECTURE` · **Raison** : initiales et images à juger sur capture
- [ ] OK [ ] KO

### CT-25.40 — Équipe 3240 (roster 4031) : volumes et bilan  📱 `#279`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. Profil › « Debug / Matrice » : saisir `16304`, « Entrer dans la matrice » ; attendre la fin de la synchro. 3. Wars : titre pour chaque saison puis « Tout l'historique » ; dumps. 4. Stats › « Équipe » : bilan de chaque saison puis de « Tout l'historique » ; dumps des indicateurs. 5. Profil › « Debug / Matrice » › « Sortir de la matrice ».
- **Attendu** : après 3 : S1 98, S2 118, S3 112, S4 102, total 430 ; après 4 : S1 42-1-55, S2 60-0-58, S3 64-0-48, S4 49-1-52, historique 215-2-213 (50 %), écart moyen entre +4 et +6 (score 494 en partie entière), shocks/war 2,4, Top6 10, Bot6 11, points perdus -130.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `S-Matrice`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.41 — Rôles importés et droits (matrice sur d'autres membres)  📱🎯
- **Étapes** : 1. `rtdb.py put users/874/6108/role 1 --allow-team 874`. 2. Session `C-Leader` Marss (13963, équipe 874), puis `rtdb.py get users/874` ; Profil › « Équipe » › « Membres » ; dumps en défilant. 3. Profil › « Debug / Matrice » : saisir `6108`, « Entrer dans la matrice » ; attendre la fin de la synchro (Arthug). 4. Wars ; Profil › « Équipe » (« Alliés », puis fiche d'un membre) ; dumps. 5. Profil › « Debug / Matrice » › « Sortir de la matrice » ; Profil › « Debug / Matrice » : saisir `7617`, « Entrer dans la matrice » ; attendre la fin de la synchro (Royal45). 6. Mêmes dumps que 4. 7. Profil › « Debug / Matrice » › « Sortir de la matrice ».
- **Attendu** : après 2 : Marss, Guyal, Nosta et Vava (leaders MKCentral) Leader (`role` 2), Arthug Admin (1), les autres Membre (0), Larii compris (un manager MKCentral serait Leader : statuts à vérifier) ; après 4 (Admin) : « + » et « Ajouter un allié » présents, « Basculer en tant qu'admin » et « Démarrer une nouvelle saison » absents ; après 6 (Membre) : aucun des quatre (cf. CT-17.13).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `S-Matrice`, `Console`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.42 — Cohérences croisées sur tout le jeu  📱🎯🧰
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874). 2. `rtdb.py get wars/3931` ; choisir 5 wars de la saison 4. 3. Wars : ouvrir chacune ; dumps (scores, écart, « Classement joueurs », positions des courses). 4. Accueil, « Équipe », « Saison 4 » : dump du winrate et de l'écart moyen. 5. Stats › « Équipe », « Saison 4 » : dump du bilan et de l'écart moyen.
- **Attendu** : pour chaque war : brut hôte + brut adverse = **984** ; somme des points des joueurs = brut hôte ; écart affiché = 2 × brut − 984 − pénalités nous + pénalités eux ; positions 1 à 12 sans doublon dans chaque course ; V + N + D = nombre de wars ; winrate et écart moyen identiques après 4 et 5.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `Console`, `X-Locale` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

---

## 26. Mode 24 joueurs (24p) — hors périmètre v1

> **Périmètre** : **Le 24p n'est pas géré pour l'instant.** Ce pôle regroupe tous les cas 24p, à dérouler quand la fonctionnalité sera livrée.

### CT-26.1 — Validation d'une course 24p sans perte  📱 `#231` `#176`
- **Étapes** : 1. Poser par REST une war 24p en cours dans `currentWars/<rosterId>`, joueurs engagés (la création 24p n'est pas proposée dans l'app). 2. Ouvrir la war › « Course suivante » ; choisir circuit et 6 positions entre 1 et 24 ; « Confirmer ». 3. `rtdb.py get currentWars/<rosterId>`.
- **Attendu** : après 3 : la course contient les 6 positions saisies, à l'identique.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-Admin`, `Console`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.2 — Saisie 24p : scores adverses conservés  📱 `#182`
- **Étapes** : 1. Poser par REST une war 24p en cours dans `currentWars/<rosterId>`, joueurs engagés (la création 24p n'est pas proposée dans l'app), avec 12 courses. 2. Saisir un score dans chaque champ de « Scores des équipes adverses » ; dump. 3. Ouvrir une course › « Éditer la course », modifier une position, valider. 4. Revenir à la war ; dump.
- **Attendu** : après 4 : les champs adverses contiennent les valeurs saisies en 2.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-Admin`, `Console`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.3 — Validation 24p : scores bruts stockés, nets affichés  📱🔥 `#182`
- **Étapes** : 1. Poser par REST une war 24p en cours dans `currentWars/<rosterId>`, joueurs engagés (la création 24p n'est pas proposée dans l'app), 12 courses et une pénalité. 2. Saisir des scores adverses cohérents ; « Saisir & valider ». 3. `rtdb.py get wars/<rosterId>/<id>`. 4. Wars : dump de la cellule puis du détail.
- **Attendu** : après 3 : `scores` contient les valeurs brutes ; après 4 : cellule et détail affichent les scores diminués de la pénalité, dans le même ordre.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-Admin`, `Console`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.4 — Écart et score adverse 24p  📱 `#182`
- **Étapes** : 1. Poser par REST une war 24p (plusieurs ids dans `teamOpponent`) dans `wars/<rosterId>` (la création 24p n'est pas proposée dans l'app) puis « Rafraîchir les données ». 2. Wars : ouvrir la war ; dump.
- **Attendu** : écart = score net hôte − meilleur score net adverse ; il ne vaut « 0 » que si ces deux scores sont égaux.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.5 — Victoire = top 2 net en 24p  📱 `#182`
- **Étapes** : 1. Poser par REST une war 24p (plusieurs ids dans `teamOpponent`) dans `wars/<rosterId>` (la création 24p n'est pas proposée dans l'app) puis « Rafraîchir les données » (plusieurs wars, aux classements différents). 2. Wars › « Victoires » : compter les wars 24p. 3. Stats › « Équipe » : bilan, « 5 dern. », « Records & séries » ; dumps.
- **Attendu** : le nombre de victoires 24p (hôte dans le top 2 net) est le même dans la liste, le bilan, la forme et les séries (voir CT-26.14 : les wars 24p peuvent être exclues du bilan). Les marges de victoire et de défaite suivent l'écart au meilleur adverse, pas le top 2.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.6 — Identifiant d'équipe hôte du score  📱🔥 `#178` `#182`
- **Étapes** : 1. Poser par REST une war 24p en cours dans `currentWars/<rosterId>`, joueurs engagés (la création 24p n'est pas proposée dans l'app), 12 courses. 2. Saisir les scores adverses ; « Saisir & valider ». 3. `rtdb.py get wars/<rosterId>/<id>/scores`.
- **Attendu** : l'entrée de l'hôte a `teamId` = `teamHost` de la war (rosterId), jamais `"null"`.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-Admin`, `Console`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.8 — Stats circuits : non-régression mono-mode  📱 `#120`
- **Étapes** : 1. Classements › « Circuits », « Tout l'historique » ; dumps → `avant`. 2. Ouvrir 3 fiches circuit ; dumps. 3. Poser par REST une war 24p (plusieurs ids dans `teamOpponent`) dans `wars/<rosterId>` (la création 24p n'est pas proposée dans l'app) puis « Rafraîchir les données » sur d'autres circuits. 4. Refaire 1 et 2 → `apres`.
- **Attendu** : `apres` = `avant` pour les circuits sans course 24p.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.9 — Détail de war 24p : boutons  📱
- **Étapes** : 1. Poser par REST une war 24p (plusieurs ids dans `teamOpponent`) dans `wars/<rosterId>` (la création 24p n'est pas proposée dans l'app) puis « Rafraîchir les données ». 2. Wars : ouvrir la war ; dump.
- **Attendu** : le dump contient « Voir l'adversaire » et ne contient pas « Générer le Tab (PDF) ».
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.10 — Course avec intermission (24p)  📱🎯
- **Étapes** : 1. Poser par REST une war 24p (plusieurs ids dans `teamOpponent`) dans `wars/<rosterId>` (la création 24p n'est pas proposée dans l'app) puis « Rafraîchir les données » avec une course à intermission (`index` à deux circuits). 2. Ouvrir la war puis cette course ; dump.
- **Attendu** : l'en-tête de la course affiche le seul circuit d'arrivée, sans tag d'intermission.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.11 — 24p : carte de saisie des scores adverses  📱
- **Étapes** : 1. Poser par REST une war 24p en cours dans `currentWars/<rosterId>`, joueurs engagés (la création 24p n'est pas proposée dans l'app), 12 courses. 2. Ouvrir la war en cours ; dump.
- **Attendu** : le dump contient « Scores des équipes adverses », un champ par adversaire et « Saisir & valider », sans « Valider la war ».
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-Admin`, `Console`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.12 — 24p : cohérence des scores  📱🎯 `#503`
- **Étapes** : 1. Poser par REST une war 24p en cours dans `currentWars/<rosterId>`, joueurs engagés (la création 24p n'est pas proposée dans l'app), 12 courses. 2. Saisir des scores dont le total avec l'hôte diffère de 1728 ; « Saisir & valider » ; capture. 3. Corriger pour atteindre 1728 ; « Saisir & valider » ; `rtdb.py get wars/<rosterId>`. 4. Rejouer 1 et 2 avec `--locales en`.
- **Attendu** : après 2 : toast « Scores incorrects : N points manquants » (ou « en trop »), war toujours en cours ; après 3 : war enregistrée ; après 4 : le toast est en anglais (« Incorrect scores: N points missing » ou « too many ») ; pour un écart de 1, « point » est au singulier dans les deux langues.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-Admin`, `Console`, `W-EnCours`, `X-Locale` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.13 — 24p : égalité à la 2ᵉ place  📱🎯 `#443`
- **Étapes** : 1. Poser par REST une war 24p (plusieurs ids dans `teamOpponent`) dans `wars/<rosterId>` (la création 24p n'est pas proposée dans l'app) puis « Rafraîchir les données » : une war à égalité à la 2ᵉ place, une finie 2ᵉ sans égalité, une sans `scores`. 2. Wars › « Victoires » puis « Défaites » ; dumps et capture.
- **Attendu** : égalité à la 2ᵉ place : sous « Défaites », bordure rouge ; 2ᵉ sans égalité : sous « Victoires », bordure verte ; sans score : bordure neutre.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.14 — Wars 24p exclues des stats de war  📱🎯
- **Étapes** : 1. Stats › « Équipe », « Tout l'historique » : relever les wars jouées. 2. Poser par REST une war 24p (plusieurs ids dans `teamOpponent`) dans `wars/<rosterId>` (la création 24p n'est pas proposée dans l'app) puis « Rafraîchir les données ». 3. Relire Stats › « Équipe ».
- **Attendu** : le nombre de wars et le bilan sont inchangés après l'ajout de la war 24p.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.15 — 24p : saisie d'une intermission  📱
- **Étapes** : 1. Poser par REST une war 24p en cours dans `currentWars/<rosterId>`, joueurs engagés (la création 24p n'est pas proposée dans l'app). 2. Ouvrir la war › « Course suivante » ; choisir le circuit, puis l'intermission, puis les 6 positions, « Confirmer ». 3. `rtdb.py get currentWars/<rosterId>`.
- **Attendu** : la course ajoutée a deux valeurs dans `index` : intermission puis circuit.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-Leader`, `Console`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.16 — 24p : score adverse tapé pendant une mise à jour de la war  📱🎯 `#503`
- **Étapes** : 1. Poser par REST une war 24p en cours dans `currentWars/<rosterId>`, joueurs engagés (la création 24p n'est pas proposée dans l'app), 12 courses. 2. Ouvrir la war en cours ; taper un score adverse et, pendant la frappe, ajouter par REST une pénalité à la war. 3. Dump.
- **Attendu** : après 3 : la pénalité est prise en compte et les champs adverses contiennent tout ce qui a été tapé.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-Admin`, `Console`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.17 — 24p : intermission après édition du circuit  📱🔥 `#503`
- **Étapes** : 1. Poser par REST une war 24p en cours dans `currentWars/<rosterId>`, joueurs engagés (la création 24p n'est pas proposée dans l'app), avec une course à intermission (`index` à deux circuits). 2. Ouvrir la course › « Éditer la course » ; choisir un autre circuit que l'intermission dessert ; « Confirmer » ; `rtdb.py get currentWars/<rosterId>`. 3. Recommencer avec un circuit qu'elle ne dessert pas.
- **Attendu** : après 2 : `index` contient la même intermission puis le nouveau circuit ; après 3 : `index` ne contient que le nouveau circuit.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-Admin`, `Console`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.18 — 24p : hôte 2ᵉ sans égalité, issue et écart de signes opposés  📱🎯
- **Étapes** : 1. Poser par REST une war 24p terminée où l'hôte est 2ᵉ, sans égalité ; « Rafraîchir les données ». 2. Wars ; dump + capture de la cellule.
- **Attendu** : issue « Victoire » et bordure verte, avec un écart **négatif** (hôte − meilleur score adverse).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.19 — 24p : « Précédent » depuis Positions  📱
- **Étapes** : 1. War 24p en cours ; « Course suivante » ; circuit, intermission, puis quelques positions. 2. « Précédent ».
- **Attendu** : retour à l'étape Intermission : circuit conservé ; intermission, positions et éclairs effacés.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-Leader`, `Console`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.20 — 24p : score adverse laissé vide  📱🎯 `#534`
- **Étapes** : 1. War 24p en cours, 12 courses (cf. CT-26.11). 2. Laisser un score adverse vide, le total des autres tombant juste ; « Saisir & valider ».
- **Attendu** : toast « 1 score adverse n'est pas saisi », war non enregistrée.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `C-Admin`, `Console`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.21 — Bannière « En direct » d'une war 24p  📱

- **Étapes** : 1. Poser par REST une war 24p en cours ; Accueil ; Wars ; capture.
- **Attendu** : bannière « En direct · 24 joueurs » et cellule en cours au rendu 24p.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p non livré)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-26.22 — War 24p avec un score orphelin dans la liste  📱🎯

- **Étapes** : 1. Poser par REST une war 24p dont un `teamId` de `scores` ne correspond à aucune équipe ; Wars ; capture.
- **Attendu** : l'équipe orpheline s'affiche « Équipe inconnue » (KO attendu : l'hôte est affiché deux fois).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p non livré)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

---

## 27. Accessibilité — hors périmètre v1

> **Périmètre** : **L'accessibilité n'est pas gérée pour le moment.** Cas conservés pour plus tard.

### CT-27.1 — Police au maximum  📱🎯
- **Étapes** : 1. `adb shell settings put system font_scale 2.0` et taille d'affichage maximale (`adb shell wm density` agrandie). 2. Parcourir Accueil, Stats, « Course suivante » (saisie complète) et le Tab ; capture de chaque écran. 3. Restaurer (`font_scale 1.0`, `wm density reset`).
- **Attendu** : sur chaque capture, les libellés des boutons d'action sont entiers et chaque bouton est atteignable par défilement ; CT-27.3 respecté.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-27.2 — TalkBack  📱🎯 `#535`
- **Étapes** : 1. Activer TalkBack. 2. Parcourir par balayage les boutons de l'Accueil, les tuiles de positions de la saisie les boutons − / + et les éclairs de la saisie, le menu de saison et les interrupteurs du Profil. 3. Noter l'annonce et l'ordre de chaque élément. 4. Désactiver TalkBack.
- **Attendu** : chaque élément interactif est annoncé avec un libellé non vide (icônes comprises) et son état pour les interrupteurs ; chaque bouton − / + est nommé avec le joueur et sa cible (position ou shock), les éclairs d'une course sont annoncés, la saison choisie est annoncée sélectionnée et « ▾ » n'est pas lu ; le focus suit l'ordre visuel.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

### CT-27.3 — Tuiles fiche joueur : libellés lisibles  📱 `#197`
- **Étapes** : 1. Ouvrir la fiche d'un joueur ; capture. 2. `adb shell settings put system font_scale 2.0` ; rouvrir la fiche ; capture. 3. Restaurer `font_scale 1.0`.
- **Attendu** : aux deux échelles, chaque libellé tient sur 2 lignes entières et les tuiles d'une même grille ont la même hauteur.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- **N/A** : hors périmètre v1 (24p / accessibilité, non livrés) : exclu des totaux.
- [ ] OK [ ] KO

---

## 28. Annexe A — Résultats de la recette

### Résultats du dernier import

Recette du 2026-12-25.

> Import de `2026-12-22-agent.json` · version : debug branche 345_registre_multiroster_ally_filtres 2853c77 (PR #367 ; CT-8.12, CT-8.21, CT-16.11, CT-17.8) · testeur : agent claude-sonnet-5-5 · ✅ 277 · ❌ 37 · ⛔ 66 · ⏭ 10 · ➖ 18 (hors totaux) · durée totale **743:41.064** (mm:ss.SSS). Annexe régénérée à chaque import (`.claude/scripts/recette_annexe.py`).

| Cas | Intitulé | Verdict | Durée (mm:ss.SSS) | Constat / raison |
|---|---|---|---|---|
| CT-2.1 | Mise à jour requise : splash relâché | ✅ OK | 01:40.000 | minimumVersion=28 (versionCode 27) publié via rtdb.py rc ; dialogue « Mise à jour nécessaire » + texte + boutons « Mettre à jour » / « Fermer » affichés (1re tentative sans dialogue : propagation RC, OK au relancement) ; minimumVersion restauré à 1 |
| CT-2.2 | Mise à jour requise : boutons | ✅ OK | 00:21.464 | « Mettre à jour » ouvre le Play Store (fiche « Élément introuvable » : id debug, normal) ; « Fermer » : app hors premier plan (launcher). À confirmer par un humain (verdict visuel Play Store). |
| CT-2.3 | Démarrage nominal inchangé | ✅ OK | 00:00.000 | Accueil avec Momentum, aucun écran « mise à jour » ; déconnexion puis relance : écran Bienvenue/connexion sans Momentum ; reconnexion OAuth Discord (page Autoriser, compte déjà connecté larmik_, aucun identifiant saisi) : session Larii / Harmonia / Leader restaurée. |
| CT-2.4 | Lancement hors-ligne | ✅ OK | 00:25.514 | Accueil hors ligne : MOMENTUM, 'Salut, Larii', Harmonia affichés ; pas de 'Mise à jour nécessaire' ; pid présent (9094). Note : dump en casse MAJUSCULE 'MOMENTUM'. |
| CT-2.5 | Premier lancement hors-ligne | ✅ OK | 00:45.000 | Onboarding « Bienvenue ! » hors ligne, pas de crash : comportement attendu (cahier aligné, validé par l'utilisateur). |
| CT-2.6 | Mise à jour de l'app avec données existantes | ⏭ Non exécuté | — | l'ancien APK et le build release signé sont fournis par l'humain (aucun APK ancien disponible pour l'agent, § 0.1) |
| CT-2.7 | Plusieurs versions d'Android | ⏭ Non exécuté | — | cas manuel (décision utilisateur) : Création de 4 AVD (Android 9/12/14/dernière) non réalisée : un seul appareil physique fourni, pas d'AVD disponibles |
| CT-3.1 | Un seul échange de token par code | ❌ KO | 05:30.000 | Parcours OAuth réel (Larii/larmik_, Autoriser) : connexion faite une fois. BACK pendant « Recherche du profil » renvoie sur l'onglet Chrome (statsmkworld.com/?code=…) et ferme l'activité ; relance de l'app : connectée (Salut, Larii, Harmonia) mais base locale vide (Wars = 0 wars, Accueil « Ton équipe n'a pas encore enregistré de résultats ») ; 105 wars seulement après Profil › Rafraîchir les données. Constat 20/12 reproduit. Nombre d'échanges de token non vérifiable (aucun log HTTP dans Logcat). Variante « quitter l'app » non rejouée (session déjà dans cet état). |
| CT-3.2 | Compte Discord non lié à MKCentral | ⛔ Bloqué | — | Aucun compte Discord non lié à MKCentral disponible (C-DiscordNonLié) ; un code factice produit la même page d'erreur mais ne prouve pas le cas. |
| CT-3.3 | Échec réseau à l'échange du token | ✅ OK | 00:51.326 | Mode avion + lien de retour avec code factice (simule l'échec réseau à l'échange du token) : page « Oups ! » + « Recommencer » affichée en < 4 s et stable après 14 s (pas de blocage sur « recherche du profil »). Réseau rétabli : Recommencer renvoie à « Connexion via Discord ». Le constat KO du 20/12 n'est plus reproduit. Réserve : retour Discord réel non rejoué (code factice) ; à confirmer par un humain. |
| CT-3.4 | Configuration et scopes OAuth  🧰 | ✅ OK | 01:00.000 | grep client_id\|redirect_uri : seulement les NOMS de paramètres dans DiscordApi.kt ; client_id = BuildConfig.DISCORD_API_CLIENT (externalisé). Réserve : redirect_uri = const REDIRECT_URI="https://statsmkworld.com" littérale (URL publique, pas un secret). Scope dans le code : « identify » seul. Écran d'autorisation Discord (ouvert depuis l'app debug, NON validé) : permission affichée « Accéder à ton nom d'utilisateur, ton avatar et ta bannière » (= identify) ; l'autre ligne « Faire fermenter du kombucha local » est grisée/refusée (fantaisie du portail), pas de guilds/email. À confirmer par un humain. |
| CT-3.5 | Inscription sans `global_name` ni avatar | ⛔ Bloqué | — | Compte Discord sans global_name/avatar absent + OAuth interactif ; la matrice (CT-3.6) ne passe pas par l'inscription. |
| CT-3.6 | Joueur sans avatar : aucune image cassée | ✅ OK | 02:30.000 | Matrice 16304 Hope (Leader, Silent Whisper 3240) : initiale « H » dans un cercle vert (pas d'image cassée), idem dans Équipe › Membres (H Hope, M mattias08) ; relecture après force-stop/relance : sans crash (0 FATAL). Mineur : champ DISCORD affiche « @ » seul (discordId vide) - hors critère. À confirmer par un humain (jugement visuel). |
| CT-3.7 | Joueur avec tous les champs : valeurs inchangées | ✅ OK | 00:17.871 | Profil Larii (FR, @larmik_, code ami 7643-8170-4622, rôle Leader) identique avant/après force-stop+relance. Avatar : initiale « L » avant et après (aucune photo observable) - à confirmer par un humain. |
| CT-3.8 | Première connexion d'un Membre : rôle | ✅ OK | 00:25.880 | users/3240/54894 supprimé (GET = null), pm clear, session Debug sur 54894 : « Momentum » affiché, puis GET users/3240/54894/role = 0 et le nœud existe (discordId, id, name, role). Rôle Membre conforme. |
| CT-3.9 | Reconnexion d'un Admin : rôle conservé | ⏭ Non exécuté | — | manuel : session Admin Guyal (5052) et reconnexion OAuth réelle non simulables (la matrice change le joueur vu par l'app, pas le compte Discord ; lecture REST users/874/5052/role refusée) |
| CT-3.10 | Reconnexion en pleine war : `currentWar` conservé | ✅ OK | 04:13.890 | Rejoué avec vraie reconnexion OAuth : matrice 16304 (Hope, 3240) → war en cours « vs Clarity » 408-330 visible ; Se déconnecter puis reconnexion Discord réelle (Larii) puis matrice 16304 : war toujours en cours, « Course suivante » › circuit › Positions : sélection de position acceptée (Joueur 1/6 Hope → 2/6). Course non validée (abandon). Limite : la reconnexion réelle concerne Larii (874), pas un joueur de la war (3240) : currentWar des joueurs 3240 non touché. |
| CT-3.11 | Login avec lecture `users/` en échec | ⛔ Bloqué | — | Exige un login (OAuth, reconnexion OAuth Discord = clic « Autoriser » sur le compte réel de l'utilisateur (Chrome connecté en larmik_), non effectué par l'agent) avec lecture users/ en échec : modification des règles RTDB (Console) ou coupure réseau synchronisée avec l'écriture, non pilotable ; mode avion seul fait échouer l'échange du token (cf. CT-3.3), pas la lecture users/. |
| CT-3.12 | Login sans roster mkworld | ⏭ Non exécuté | — | manuel : login OAuth d'un joueur sans roster mkworld non simulable (cf. JOUEURS_MATRICE.md, D-SansRoster à ticketer) ; la matrice répond « Pas de roster mkworld » sans passer par le login |
| CT-3.13 | Joueur sans roster MKWorld : aucune écriture RTDB parasite | ⛔ Bloqué | — | C-SansRoster : OAuth Discord interactif avec un compte dont le joueur MKCentral n'a pas de roster mkworld, indisponible. |
| CT-3.14 | Équipe non récupérée à l'inscription | ⛔ Bloqué | — | Exige un token Discord valide (OAuth humain) pour atteindre la récupération d'équipe MKCentral, puis un échec réseau ciblé + surveillance de newAllies/null (Console / lecture RTDB refusée). Remarque : le cahier ne décrit pas de cause précise d'échec (« mode avion au bon moment ou compte sans équipe »), prérequis flou ; le constat 20/12 dépendait de CT-3.3, désormais OK, donc cas de nouveau jouable avec un humain. |
| CT-3.15 | Tutoriel d'inscription inchangé | ✅ OK | 00:12.000 | Tutoriel : page 1 puis « Autoriser l'ouverture des liens » avec animation de téléphone en cours de tracé (boucle) ; à confirmer par un humain (animation en boucle jugée sur capture seule). |
| CT-3.16 | Utilisateur multi-profils / appareil partagé | ⛔ Bloqué | — | Second compte Discord indisponible (§ 0.1). |
| CT-3.17 | Token Discord expiré | ✅ OK | 01:37.465 | Invalider le token Discord : token remplacé par « invalid_token » (présent dans datastore.preferences_pb). Profil › Rafraîchir les données : aucun message d'erreur ni reconnexion proposée (le rafraîchissement n'utilise pas le token Discord ; « Dernière mise à jour » passe à 17:19), pid présent (pas de crash), Accueil identique à avant.xml (Salut, Larii, Harmonia). Attendu « message d'erreur ou proposition de reconnexion » non observé : à confirmer par un humain. |
| CT-3.18 | Appui sur le lien de retour Discord deux fois | ✅ OK | 00:27.245 | Appareil déconnecté (écran Signup), lien https://statsmkworld.com/?code=FAKEUSEDCODE123 rejoué 2 fois (adb am start, package .debug) : page « Oups ! » + bouton « Recommencer » (libellé actuel de « Réessayer ») à chaque fois, pas de crash (0 FATAL), pas de session créée ; Recommencer ramène à « Connexion via Discord ». Réserve : code factice (jamais accepté par Discord), le 2e appel exerce le garde-fou consumedCodes. À confirmer par un humain. |
| CT-3.19 | Déconnexion : données vidées | ❌ KO | 01:07.171 | Prérequis : matrice 16304 active + war en cours (test) créée via Debug. Après Profil › Se déconnecter › confirmer (run-as .debug, DB tirée via cat + sqlite local) : datastore.preferences_pb, mkc_player.pb, mkc_team.pb, war.pb = 0 octet (token Discord/matrix/prefs/protos vidés) ; Room WarEntity/PlayerEntity/TeamEntity/SeasonEntity = 0 ligne. Observation : TournamentEntity conserve 4 lignes (cache public MKCentral, non lié à l'utilisateur ; non vidé à la déconnexion) - écart mineur vs l'attendu (probablement voulu) à trancher par l'humain : « tables Room toutes vides ». Écran de connexion affiché. Verdict proposé ko strict, à confirmer. |
| CT-3.20 | Reconnexion avec un autre compte | ⛔ Bloqué | — | Second compte Discord / C-DiscordNonLié indisponible ; dépend de CT-3.19 (fait) mais la reconnexion avec un autre compte exige un OAuth humain. |
| CT-3.21 | Retour depuis Signup : quitte l'app | ✅ OK | 00:02.557 | Sur l'écran de connexion (Bienvenue), Retour ferme l'app (launcher au premier plan). Vérifié depuis l'état déconnecté laissé par la déconnexion Profil (CT-3.22) ; le second point de déconnexion n'a pas été rejoué. |
| CT-3.22 | Déconnexion : confirmation | ✅ OK | 00:00.000 | Dialogue « Es-tu sûr(e) de vouloir te déconnecter ? » ; Retour ferme le dialogue (Profil conservé) ; écran de connexion après déconnexion ; files/ vide, mk_db recréée mais tables WarEntity/PlayerEntity/TeamEntity/SeasonEntity vides (TournamentEntity : 4 lignes de référence). Session restaurée ensuite. |
| CT-3.23 | Déconnexion pendant une war en cours | ✅ OK | 04:13.890 | War 4031 (vs Clarity) en cours avant déconnexion (408-330, 3 courses restantes) ; après Se déconnecter + reconnexion OAuth Larii + matrice 16304 : même war, même score, de nouveau suivie (Accueil + écran de war). Non détruite côté app ; vérification RTDB directe impossible (pas de REST authentifié). |
| CT-4.1 | Multi-roster : toutes les wars présentes | ✅ OK | 03:10.000 | Multi-roster initialement ACTIF (état résiduel), désactivé + redémarrage ; refresh ; Momentum présent ; 224 wars (Wars + Stats équipe), classement avec Sheidow, Daisam, Aqua… (avant désactivation : 440). |
| CT-4.2 | Multi-roster : option « Multi-roster » activée | ✅ OK | 03:20.000 | Dialogue Multi-roster avec « Un redémarrage de l'application est nécessaire » ; après redémarrage : 440 wars (Wars + Stats équipe) ; retour à 224 après remise à l'état initial. Observation : sélection « Tout l'historique » dans Stats laissée en spinner infini quand la saison vient d'un autre onglet. |
| CT-4.3 | Dernier roster sans war | ✅ OK | 00:51.375 | 224 wars avant et après refresh (Wars et Stats équipe), liste non vidée. |
| CT-4.4 | Purge unique : war supprimée côté Firebase | ⛔ Bloqué | — | Écriture/lecture REST RTDB (Console) indisponible : lecture refusée (Permission denied), aucun outil d'écriture ni de réimport (§0.6) |
| CT-4.5 | Mono-roster : non-régression | ✅ OK | 05:00.000 | 440 wars, 49,32 %, +24 (=504), 217V-2N-221D identiques avant/après refresh. Observation : au 1er refresh, onglet Stats (Tout l'historique) resté en spinner >60 s jusqu'au relancement de l'app (non reproduit au 2e refresh). |
| CT-4.6 | Même résultat depuis les 4 points d'entrée | ❌ KO | 09:25.079 | À confirmer par un humain. (a) Profil › Rafraîchir, (b) pm clear + session restaurée (recette_session.py, à la place de l'OAuth Discord humain) + Rafraîchir, (c) matrice 18595 : relevés identiques 442 wars / 5 saisons (Saison 1 à 5) / 10 alliés, « Dernière mise à jour » croissante 16:06 → 16:08 → 16:10. (d) job UpdateDataWorker forcé (cmd jobscheduler run -f -n androidx.work.systemjobscheduler, 2 fois) : relevés identiques mais « Dernière mise à jour » reste 16:10 (non postérieure) et aucun log observable : worker non confirmé. Écarts de données vs cahier (440 wars / 4 saisons) : base enrichie depuis l'import (Saison 5, wars de test). Capture de l'Accueil (b) non jugée visuellement. |
| CT-4.7 | Progression affichée au rafraîchissement | ✅ OK | 01:09.000 | Dumps ~2,5 s/pas (sync ~5 s) : vus « Récupération de l'équipe… » puis « des allies… » ; dialogue fermé ensuite ; autres libellés trop brefs, pas de vidéo screenrecord. Ordre complet à confirmer par un humain. |
| CT-4.8 | Synchro coupée : wars, saisons, alliés conservés | ✅ OK | 02:30.000 | Dialogue fermé après coupure réseau (20 s) ; après retour : 431 wars, 4 saisons, 6 alliés (membres 6), identiques à avant. Écart doc : cahier annonce 430 wars, observé 431 avant ET après (ATTENDUS liste une war n°431). Pas de pm clear (session non reconstituable sans OAuth). |
| CT-4.9 | Allié devenu membre : plus de doublon | ⛔ Bloqué | — | Écriture/lecture REST RTDB (Console) indisponible : lecture refusée (Permission denied), aucun outil d'écriture ni de réimport (§0.6) |
| CT-4.10 | Alliés sans `currentWar` bien récupérés | ✅ OK | 01:10.000 | Compteur ALLIÉS = 10 ; liste : Razmo, Syan, Hope, Miku, citystar, Matsiouzy, mattias08, iKamZ, Kira (+ Xiconnu hors écran) — pas de liste quasi vide. |
| CT-4.11 | Nœud user sans `id`  🔥 | ⛔ Bloqué | — | Écriture/lecture REST RTDB (Console) indisponible : lecture refusée (Permission denied), aucun outil d'écriture ni de réimport (§0.6) |
| CT-4.12 | Échec de synchro en mode matrice | ✅ OK | 03:20.000 | Debug 343 (0ce52ec). 99999999 en ligne puis 28695 en mode avion : toast « Échec de la synchro (récupération du joueur) » capturé (CT-4.12-1b, 2b), plus de « Joueur introuvable », jamais « Matrice activée », bouton « Entrer dans la matrice » et champ id toujours présents après 12 s / 22 s. À confirmer par un humain. |
| CT-4.13 | Mode matrice nominal | ✅ OK | — | Entrée matrice 28695 : séquence joueur → équipe → wars une seule fois, bouton « Sortir de la matrice » après synchro ; sortie : « Entrer dans la matrice » revenu. Toast « Matrice activée » non capturé (éphémère) ; champ ID absent du dump en mode actif non vérifié finement ; à confirmer par un humain |
| CT-4.14 | Échec de rafraîchissement du Profil : message | ✅ OK | 01:07.000 | Toast « Échec de la synchronisation, réessaie plus tard » vu en capture (~2 s) ; après 20 s aucun « Récupération… » ; 440 wars après retour réseau (identique à avant). À confirmer visuellement. |
| CT-4.15 | Rafraîchir les données : nominal | ✅ OK | — | Indicateur « Récupération… » présent ; 440 wars après refresh ; 10 alliés sans doublon (Profil › Équipe › Alliés) |
| CT-4.16 | Rafraîchir : double appui | ✅ OK | 00:36.000 | 4 appuis : un seul dialogue (capture 1) fermé ensuite, pid 4992, AndroidRuntime vide, 440 wars. Captures espacées de ~2 s (pas 0,5 s) : absence de toast d'échec à confirmer par un humain. |
| CT-4.17 | Rafraîchir : coupure réseau en cours | ✅ OK | 20:00.000 | Debug 343 (0ce52ec). 440 wars avant et après. 10 essais en mode avion (tap + airplane enable en 1 commande, dialogue « Récupération… » relevé par dump) : 5,28,4,4,28,4,27,5,4,27 s ; 6 fermés en 4-5 s, 4 en 27-28 s (> 25 s, mais mesure incluant ≈2-3 s de surcharge adb : cohérent avec le timeout global de 25 s, pas de blocage jusqu'au retour réseau). Borne de 25 s tolérée par l'utilisateur (timeout global conservé à 25 s). Toast d'échec non lisible sur capture (pastille en fondu seulement). |
| CT-4.18 | Transferts : rôles des membres conservés | ⛔ Bloqué | — | Écriture/lecture REST RTDB (Console) indisponible : lecture refusée (Permission denied), aucun outil d'écriture ni de réimport (§0.6) |
| CT-4.19 | Synchro journalière (worker) : délai et exécution  🧰 | ⛔ Bloqué | — | X-Horloge irréalisable : réglage de l'heure impossible sans root sur appareil physique (auto_time/date) |
| CT-5.1 | Permission de notification : accepter | ✅ OK | 00:54.534 | RAS : AUTH après Autoriser, granted=true |
| CT-5.2 | Permission de notification : refuser | ✅ OK | 00:39.892 | RAS : AUTH, granted=false |
| CT-5.3 | Notifications : première demande (Android 13+) | ✅ OK | 00:53.366 | Dialogue système vu ; clé firstTimeAskingNotifications présente après (relue via cat/strings ; la commande grep -c du cahier renvoie 0 à cause du quoting adb, avant=fichier absent après pm clear) |
| CT-5.4 | Notifications : refus définitif → popup réglages | ✅ OK | 02:11.414 | Build 337 : session Debug sans OAuth (écran de connexion › Debug › 54894 › Se connecter) OK. Après 2 refus : « Activer les notifications », « Tu dois activer les notifications dans les paramètres », « Ouvrir les paramètres » sans dialogue système ; réglages = com.android.settings ; étape 6 (user-fixed) : pas de popup, « Connexion via Discord ». Note : paquet testé .debug. |
| CT-5.5 | Notifications : Android ≤ 12 inchangé | ⏭ Non exécuté | — | Exige un appareil/AVD Android ≤ 12 ; appareil de recette en API 37 |
| CT-5.6 | Interrupteur Notifications | ✅ OK | 00:57.348 | Switch Notifications true (défaut) / false / true / false ; aucun dialogue ; clé notificationsEnabled présente dans le DataStore. Session via Debug (#337). |
| CT-5.7 | Notifications coupées depuis les réglages Android | ✅ OK | 00:38.920 | Réglages système : switch_widget true puis false ; au retour dans l'app le Switch Notifications vaut false. Réactivé ensuite dans les réglages. |
| CT-5.8 | Ouverture depuis une notification | ⛔ Bloqué | 04:51.229 | Session C-Leader (Larii 18595) via Debug OK, mais la notification n'est pas déclenchable : `cmd jobscheduler run -f -n androidx.work.systemjobscheduler` sur UpdateDataWorker est accepté, WorkManager répond « executed before schedule » (périodique ~17 h), aucune notification postée ; force-stop supprime le job. |
| CT-6.1 | Joueur avec roster : war live affichée | ❌ KO | 05:00.000 | Bannière présente : « En direct · 12 joueurs », « vs Trial Chambers Diamant », score « 297 - 277 », écart « +20 », mais le libellé annonce 12 joueurs (6 de chaque équipe) au lieu de « 6 joueurs » attendu par le cahier (écart d'attendu probable). Test war créée par Debug (7 courses). |
| CT-6.2 | Accueil réactif aux wars synchronisées | ⛔ Bloqué | — | 2e appareil (A2) non fourni |
| CT-6.3 | Filtres de l'Accueil inchangés | ✅ OK | 01:00.005 | d2a=d2b, d3a=d3b (stables), d2a≠d1 (saison 3 : 50 % vs 52,38 %), d4=d1 |
| CT-6.4 | Position moyenne : jamais « 0 » | ❌ KO | 00:40.000 | Tuile Position moy. affiche « 6,2 » (1 décimale) pour Tout l'historique, Saison 1 et Saison 4 au lieu de 6,20 / 6,18 / 6,16 ; jamais 0 ni plage (winrate 44,57 % S1 / 47,84 % hist OK, donc la vue change bien). |
| CT-6.5 | Forme récente : moyenne décimale | ✅ OK | 00:20.000 | Légendes « forme 10/5 wars vs moyenne globale » présentes ; position 6,2 (motif décimal OK) mais pas 6,20 (cf. CT-6.4). |
| CT-6.6 | Cellule de war à jour (liste Accueil) | ⛔ Bloqué | — | 2e appareil (A2) non fourni |
| CT-6.7 | Carte de salutation | ❌ KO | 00:25.000 | « Salut, Larii » et sous-titre « Harmonia · voir mon profil → » présents, mais le tap ouvre « Profil équipe » (Harmonia), pas l'écran Profil avec pseudo Larii (sous-titre vs attendu cahier ; à confirmer humain). |
| CT-6.8 | Bascule Moi / Équipe | ✅ OK | — | Équipe 52,38 %, Moi 51,49 %/86/6,2 conformes ; dumps stables sur 2 cycles |
| CT-6.9 | Momentum : fenêtre 5 / 10 | ✅ OK | 00:30.000 | 5 pastilles (D D V V V) ; 10 pastilles = 7V-0N-3D conforme ; couleurs à confirmer par un humain sur capture |
| CT-6.10 | Momentum : moins de wars que la fenêtre | ✅ OK | 03:20.002 | iKamZ (équipe 3266), S3 « Équipe » 10 dernières : 3 pastilles D (+ ligne dernier résultat), « Série de 3 défaites », pas de crash. Écart mineur : libellé d'évolution « ↗ +0 % » affiché (flèche haussière avec 0 %). À confirmer par un humain sur capture. |
| CT-6.11 | Momentum : une seule war | ✅ OK | 02:30.000 | iKamZ, S2 « Équipe » : 1 pastille V, winrate 100 % (1-0-0), aucune flèche d'évolution, pid présent |
| CT-6.12 | Indicateur d'évolution : libellé de référence | ✅ OK | 00:15.000 | S4 : « forme 10 wars vs moyenne de la saison » ; Tout l'historique : « …vs moyenne globale ». |
| CT-6.13 | Chiffres clés | ❌ KO | 00:30.000 | Équipe : winrate 52,38 % (S4) / 49,32 % (hist.) conformes mais tuile « Score moyen » affiche « +24 » (écart moyen), pas 504 ; écran Stats non comparé en détail (Individuelles par défaut). |
| CT-6.14 | Bandeau de série : victoires et défaites | ⛔ Bloqué | — | Joué partiellement : « Série de 3 défaites » vérifié pour iKamZ S3 (Larii S4 « Série de 3 victoires, record 5 » et S1 OK). L'étape 4 impose de valider une war de test (écriture irréversible dans l'historique de l'équipe 874, pas de réimport REST). |
| CT-6.15 | Trois dernières wars : Moi vs Équipe | ❌ KO | 04:10.000 | « Équipe » S4 : dernières wars Dash Team, Hades, Butiteam (attendu Talentless, Butiteam, Brigade Fantôme : jeu de données différent de ATTENDUS) ; « Moi » affiche la même liste ; « Voir tout » ouvre Wars (saison 4, 105 wars) ; filtre « Wars de Larii » non observé ; étape 4 (Xiconnu, message « Tu n'as participé… ») non jouée. |
| CT-6.16 | Bannière « En direct » : reprise | ✅ OK | 00:13.691 | Bannière → WAR EN COURS ; retour Accueil ; réouverture : dump identique (297 / 277, +20, 7 courses jouées) |
| CT-6.17 | Accueil sans aucune war | ✅ OK | 01:40.001 | iKamZ, S1 (aucune war), « Équipe » et « Moi » : écran d'accueil vide « Bienvenue, joueur de MKWorld ! », aucun NaN/Infinity/« Série de »/0 %. À confirmer par un humain sur capture. |
| CT-6.18 | Menu de saison de l'Accueil | ✅ OK | 01:00.001 | Winrate S4 52,38 % / S1 46 % / tout 49,32 % ; momentum, série (3 vict., record 5 puis 1 vict. puis record 6) et dernières wars mis à jour à chaque étape. Écart : bilan V-N-D « 55-0-50 » non exposé en texte sur l'Accueil (winrate seul) ; libellé « Série de 1 victoires » non accordé. |
| CT-6.19 | Accueil : nul comme résultat | ✅ OK | 01:00.000 | Bilan S1 46 % ; filtre Nuls : 1 war, 492 - 492, écart 0 (03/08/2025, adversaire affiché Talentless et non Brigade Fantôme comme dans le cahier) ; série S1 « Série de 1 victoires » ; pastille blanche à confirmer par un humain |
| CT-6.20 | Accueil réactif à la fin d'une war locale | ⛔ Bloqué | — | Valide une war de test dans l'historique de l'équipe 874 (écriture irréversible, pas de réimport REST). |
| CT-7.1 | Cellule de war à jour (liste Wars) | ⛔ Bloqué | — | 2e appareil (A2) non fourni |
| CT-7.2 | Rendu inchangé des cellules | ✅ OK | 01:40.000 | Cellules lues avec date, adversaire, score et écart (ex. 13/12/2026 Butiteam 538 - 446 +92 ; 427 - 557 -130), badge tournoi sur les officielles seulement ; wars 431/435 non retrouvées par numéro (adversaires du jeu réel ≠ cahier). Mise en page à confirmer par un humain sur capture. |
| CT-7.3 | Pôle Wars : dernière war visible | ✅ OK | 03:20.001 | Fin de liste atteinte (2 dumps identiques) : dernière war 01/06/2025 (vs WorstGeneration, 429 - 555) ; bord bas du texte (y=2079) au-dessus de la barre de navigation (≈2140). Cellule entièrement visible à confirmer par un humain sur capture. Le cahier attend « n° 1 » de la saison 1 (non lisible). |
| CT-7.4 | Titre et compteur | ❌ KO | 05:00.001 | Compteur de l'en-tête : 105 (S4) puis 440 (tout) conformes, mais il reste 440 après « Victoires » et « Défaites » (attendu 217 / 221) ; la liste filtrée est bien correcte (217 victoires comptées par en-têtes de mois). |
| CT-7.5 | Filtres de résultat | ✅ OK | 06:40.001 | S4 : 55 victoires, 0 nul (liste vide, pas de crash), 50 défaites (comptées par en-têtes de mois) ; tout l'historique « Nuls » : 2 wars (Brigade Fantôme 16/10/2026, Talentless 03/08/2025 : adversaires/dates différents de ceux du cahier « n° 55 / n° 335 »). |
| CT-7.6 | Regroupement par mois et tri | ✅ OK | 02:28.861 | En-têtes S2 du plus récent au plus ancien : mai 2026, avril 2026, mars 2026, février 2026, janvier 2026, décembre 2025, novembre 2025, octobre 2025, septembre 2025 |
| CT-7.7 | Bouton « + » masqué en cours de war | ✅ OK | 10:00.001 | Sans war : bouton « Nouvelle war » présent ; war de test en cours : absent et adversaire absent de l'historique ; après suppression : « Nouvelle war » de retour |
| CT-7.8 | Logo de tournoi dans la liste | ✅ OK | 01:40.001 | Logo (nœud image « Atlas League ») présent sur les cellules officielles (dont la war du 13/12/2026, Butiteam 538 - 446) et absent des amicales voisines ; à confirmer par un humain sur capture. |
| CT-7.9 | Filtre Officiels / Amicaux | ✅ OK | 11:40.001 | Officiels seuls : 80 wars ; Amicaux seuls : 360 (comptés par en-têtes de mois) ; les deux : 440. Ici un appui sur un chip le décoche (≠ lecture « sélection » du cahier). |
| CT-7.10 | Détail de war : carte de score | ✅ OK | — | Scores nets 550-409 (-10/-15, +141, 3 shocks) et 470-484 (-30/0, -14 rouge en capture, 0 shock) conformes ; adversaires affichés WorstGeneration / Hades (ATTENDUS : Hades / Black Soldiers), capture CT-7.10b.png ; verdict à confirmer par un humain |
| CT-7.11 | Détail de war : classement des joueurs | ✅ OK | 05:00.001 | Points décroissants 102/98/96/94/92/78 = 560 (brut) ; 6 lignes ; 3 shocks. Adversaire de la war du 14/11/2025 : WorstGeneration (cahier : Hades) |
| CT-7.12 | Détail de war : joueur remplacé | ⛔ Bloqué | 01:30.001 | Données divergentes du cahier : la war du 04/09/2025 (S1) est contre Hades, 541-443, sans joueur remplacé (aucun « (n) ») ; la war REMPL-LARII-SORT n'est pas identifiable (adversaire/date différents). |
| CT-7.13 | Détail de war 12p : boutons | ✅ OK | 00:30.000 | Boutons présents (content-desc « Générer le Tab (PDF) » et « Voir l'adversaire ») |
| CT-7.14 | Détail de war : liste des courses | ✅ OK | 01:00.000 | 12 tuiles (circuits, libellé « Course n » seulement dans l'écran COURSE) ; tuile 1 → « Course 1 », tuile 12 → « Course 12 » |
| CT-7.15 | Détail de course : contenu | ✅ OK | 01:00.001 | COURSE / Course 1 / circuit « Prairie Meuh Meuh » / POSITIONS & SHOCKS ; 6 joueurs avec positions 1-10 ; score 43 - 39 (+4) ; aucun éclair affiché |
| CT-7.16 | Détail de course : « Éditer » selon l'état | ✅ OK | 02:00.001 | Course 1 d'une war de test en cours : bouton « Éditer la course » présent ; Course 1 de la war validée du 14/11/2025 : absent |
| CT-7.17 | Fiche tournoi : contenu | ✅ OK | 03:20.001 | Fiche Atlas League (via logo, war du 15/12/2026) : nom, « Du 24/01/2027 au 21/03/2027 » (dates futures ?), « Traduit automatiquement », DESCRIPTION, RÈGLEMENT, « Voir sur MKCentral » ouvre Chrome ; retour OK. À confirmer par un humain (mise en forme). |
| CT-7.18 | Fiche tournoi : traduction automatique | ❌ KO | 04:53.816 | À confirmer par un humain. d1 (1 s après ouverture, après pm clear + session restaurée) contient déjà « Traduit automatiquement » + texte français : le module ML Kit survit à pm clear, prérequis « module non téléchargé » non réalisable. d2/d3/d4 conformes (d3 : « Voir la traduction » + anglais ; d4 : « Voir l'original » + français). d5 : après force-stop + avion + relance à froid, Wars affiche « 0 wars » et aucun menu de saison (saisons non chargées hors-ligne) : la fiche tournoi n'est pas rouvrable ; pas de crash (pidof non vide). |
| CT-7.19 | Fiche tournoi : règlement identique à la description | ✅ OK | 01:00.000 | Seule la fiche Atlas League a été contrôlée : Règlement distinct de la Description (liens). Les 3 autres tournois (EuroLeague, Low-Div Cup, Frontier) non localisés dans les wars officielles. |
| CT-7.20 | Fiche tournoi : infos jamais récupérées | ⏭ Non exécuté | — | à rejouer avec le proxy hôte (prérequis P-Proxy, mitmproxy) qui bloque seulement `mkcentral.net` |
| CT-7.21 | Voir par période : onglets Wars et Joueurs | ✅ OK | 01:30.002 | Onglet Wars : « 105 wars sur la période » ; Joueurs : lignes avec Wars / Participation / Score moyen / Shocks, Larii présent (102, 97,14 %) ; retour Wars OK |
| CT-7.22 | Période : plage d'un seul jour et minuit | ⛔ Bloqué | — | X-Horloge : `adb root` indisponible sur appareil physique, réglage de l'heure impossible. |
| CT-7.23 | Période sans war | ✅ OK | 01:30.001 | Période 01–07/01/2020 : « Aucune war sur cette période » dans Wars et Joueurs ; aucun NaN/Infinity ; app vivante |
| CT-7.24 | Période : taux de participation | ❌ KO | 02:00.001 | Plage 11/05→10/10/2026 : « 111 wars sur la période » au lieu de 115 (bornes de la saison 3 réelle ≠ celles du cahier ; la saison 3 du menu compte bien 115). Taux cohérents avec k/N : Larii 97 → 87,39 %, Symen 23 → 20,72 % ; Avend hors écran non relevé. |
| CT-7.25 | Période : même jour « Du » = « Au » | ⛔ Bloqué | — | X-Horloge : fuseau/heure non modifiables sans root (le fuseau Europe/Paris est déjà actif mais les wars 220/221 du cahier sont absentes du jeu réel). |
| CT-7.26 | Période : war du lendemain exclue | ✅ OK | 01:00.001 | Période 05/05→10/05/2026 : aucune war du 11/05 ; la war du 10/05 apparaît (adversaire WorstGeneration, pas « Singes en Balade » du cahier) |
| CT-7.27 | Période : dates affichées cohérentes (avec et sans saison) | ⛔ Bloqué | — | DESTRUCTIF : suppression de /seasons/3240 par REST impossible (pas d'accès REST écriture à la RTDB). |
| CT-7.28 | Période : bornes inversées | ✅ OK | 01:00.001 | Bornes inversées (Du 10/05 > Au 05/05) : l'app les permute (champs 05/05 → 10/05), même liste de 6 lignes que dans l'ordre normal, pas de crash (pid présent) |
| CT-8.1 | Rosters résolus sans réseau | ✅ OK | 00:42.204 | Mode avion : « Dash Team » sélectionné → étape 2 · Joueurs avec roster Harmonia, aucun message d'erreur réseau |
| CT-8.2 | Démarrer une war hors-ligne | ✅ OK | 04:10.000 | Hors-ligne : « Démarrer la war » → reste sur le récap (pas de WAR EN COURS) après 12 s ; toast à juger sur capture (CT-8.2.png). Réseau rétabli + double appui : un seul écran WAR EN COURS. GET currentWars/3931 non exécuté (pas d'outil REST). Constat 20/12 (rien ne se passe hors-ligne) à confirmer par un humain. |
| CT-8.3 | Démarrer sans équipe en base | ⛔ Bloqué | 02:00.000 | Équipe vidée : le bouton « Nouvelle war » disparaît de Wars ; assistant inaccessible, et quitter l'assistant pour Debug perd la sélection (barre masquée) |
| CT-8.4 | Étape Joueurs rafraîchie | ⛔ Bloqué | — | PATCH REST /users/874/54540 impossible (pas d'accès REST écriture). |
| CT-8.5 | Parcours nominal | ⛔ Bloqué | — | 2e appareil non fourni (A2) ; en plus cas WAR sur équipe 874 non dédiée (écriture dans currentWars / wars de la base de test) |
| CT-8.6 | Barre d'étapes | ✅ OK | 00:43.773 | Les 3 libellés « 1 · Adversaire », « 2 · Joueurs », « 3 · Récap » présents aux 3 étapes ; attribut selected=true non exposé par l'app (état actif non assertable par le dump, à juger sur capture). À confirmer par un humain. |
| CT-8.7 | Recherche d'adversaire : nom, tag, roster | ❌ KO | 02:00.001 | « dash » et « DASH TEAM » → Dash Team trouvé ; « Fantôme » / « fant » → Brigade Fantôme, mais « fantome » et « fantom » (sans accent) ne renvoient rien (recherche sensible aux accents) ; « zzzzqx » : liste vide sans message « Aucun résultat » dans le dump. Tag (d3) non testé. |
| CT-8.8 | Adversaire multi-roster : sélecteur | ❌ KO | 03:20.001 | Sélecteur OK : « Absolute Boo Cinema » (2 rosters mkworld) → « CHOISIR LE ROSTER » avec 2 rosters ; 2ᵉ roster → « 2 · Joueurs ». Mais au retour (flèche Retour), le champ garde « Absolute » alors que la liste affichée est la liste complète non filtrée (attendu #270 : liste filtrée sur le terme). Étape d4 (autre roster) non rejouée. |
| CT-8.9 | Adversaire mono-roster : passage automatique | ✅ OK | 00:30.001 | Dash Team (roster unique) : passage direct à « 2 · Joueurs » avec « TON ROSTER · HARMONIA » (affiché en capitales), sans « Choisir le roster » |
| CT-8.10 | Sélection de joueurs : exactement 6 | ✅ OK | 01:00.000 | 1 joueur → « 1 / 6 », 5 → « 5 / 6 », 6ᵉ → passage automatique au récap. Étapes 4-5 (7ᵉ, retrait) sans objet : le passage auto empêche un 7ᵉ appui ; le retour (« Précédent ») remet à 0 / 6 (cf. CT-8.13). |
| CT-8.11 | Sélection : alliés disponibles | ✅ OK | 03:20.002 | Membres du roster (Larii, Guyal…) en tête ; section ALLIES avec 10 alliés (Xiconnu, Razmo, Syan, Hope, Miku, citystar, Matsiouzy, mattias08, iKamZ, Kira) ; 5 membres + 1 allié (Razmo) → passage au récap, allié présent dans la line-up |
| CT-8.12 | Sélection : multi-roster activé | ✅ OK | 02:44.590 | Branche 345 (2853c77). on (init, Sheidow/2601) : étape « 2 · Joueurs » = 3 rosters (Blade, Bloom, Rise) avec Fraude et Kuru, aucun doublon. off (bascule Profil, SANS relance de l'app) : uniquement TON ROSTER · LEAF RISE (4642), 12 membres dont Sheidow, ni Fraude ni Kuru. Option rétablie sur on. |
| CT-8.13 | Retour arrière : remise à zéro | ✅ OK | 02:30.001 | Récap (Atlas League) → retour : « 0 / 6 » ; retour : étape adversaire sans équipe retenue ; nouveau parcours : tournoi « Aucun (amical) » coché. Remarque : au retour le champ garde « Dash » mais la liste n'est pas filtrée. |
| CT-8.14 | Récap : tournoi par défaut et choix | ✅ OK | 01:00.000 | Défaut « Aucun (amical) » coché ; à chaque appui seule l'option touchée porte la coche (Atlas, Low-Div, Frontier, EuroLeague, Aucun) ; récap Dash Team + 6 joueurs conservé. Logo/mise en évidence à confirmer par un humain. |
| CT-8.15 | Tournoi : choix conservé à la validation | ⛔ Bloqué | — | Valide une war dans l'historique de l'équipe 874 (irréversible, pas de réimport REST). |
| CT-8.16 | Double appui sur « Démarrer la war » | ✅ OK | 02:00.002 | Double appui (<100 ms) sur « Démarrer la war » : le dump à 0,3 s montre déjà WAR EN COURS (état du bouton non observable) ; une seule bannière « En direct » sur l'Accueil, pas de « + » sur Wars. RTDB currentWars/3931 non lu : unicité côté base non vérifiée. |
| CT-8.17 | Création : droits selon le rôle | ✅ OK | 05:00.001 | Guyal (Admin) et Larii (Leader) : bouton « Nouvelle war » présent sur Wars. Membre (AFtt11) NON testé : un Membre n'accède pas au menu Debug (Réservé staff), donc impossible d'en sortir après incarnation sans perdre la session OAuth. À confirmer par un humain pour le rôle Membre. |
| CT-8.18 | Une war déjà en cours : création impossible | ⏭ Non exécuté | — | 2ᵉ appareil (`A2`) et reproduction de l'état « non synchronisé » (cache local sans la war) |
| CT-8.19 | Interruption pendant la création | ✅ OK | 01:00.001 | Force-stop à l'étape récap (assistant) puis relance : pas de bannière « En direct » ; Wars › « + » repart à « 1 · Adversaire », sans équipe présélectionnée. GET RTDB currentWars non exécuté (pas d'outil REST) : null déduit de l'absence de bannière. |
| CT-8.20 | Même adversaire plusieurs fois le même jour | ✅ OK | 03:20.001 | Wars 433 (538 - 446, V) et 432 (427 - 557, D) le 13/12/2026, distinctes et antéchronologiques ; fiche adversaire : 28 confrontations. L'adversaire réel est « Butiteam » (le cahier dit Dash Team). |
| CT-8.21 | Adversaire = notre propre équipe ou un de nos rosters | ✅ OK | 02:33.382 | Branche 345 (2853c77). Mono (Larii, 874) : « Harmonia » → aucune équipe listée (874 filtrée). Multi (Sheidow, 2601) : équipe Leaf puis sélecteur = Leaf Blade (3963) et Leaf Bloom (4217) seulement ; Leaf Rise (4642, notre roster) absent. |
| CT-8.22 | Nombre de joueurs insuffisant pour démarrer | ⛔ Bloqué | — | Engager des joueurs par REST (PATCH /users/3266) impossible ; pas d'accès REST. |
| CT-9.1 | Fin de war propagée | ⛔ Bloqué | — | 2e appareil (A2) non fourni |
| CT-9.2 | Apparition et mise à jour en direct | ⛔ Bloqué | — | 2e appareil non fourni (A2) ; en plus cas WAR sur équipe 874 non dédiée (écriture dans currentWars / wars de la base de test) |
| CT-9.3 | Écoute limitée à la war de l'équipe | ✅ OK | 02:16.214 | delta rx wifi = 72 o sur 20 PUT (~2 Ko) vs 2443 o à vide sur 60 s (bruit de fond) ; < 10 Ko ; Accueil identique avant/après (dump). Granularité netstats grossière : à confirmer par un humain. |
| CT-9.4 | War live malformée  🔥 | ⛔ Bloqué | — | PUT/DELETE REST sur currentWars/3931 impossibles (pas d'accès REST). |
| CT-9.5 | Carte de score en cours | ✅ OK | 15:00.000 | c0 (war assistant) : « 12 courses restantes », écart 0, aucun NaN ; war de test Debug (7 courses) : « 5 courses restantes », pénalités visibles, net = brut − pénalités (297 → 267), écart cohérent. Test Debug non paramétrable (4 courses / 1 pénalité / 2 éclairs non réalisés exactement). |
| CT-9.6 | Grille des courses jouées | ✅ OK | 02:00.004 | 7 tuiles de course (war de test Debug : 7 courses, pas 5), hauteur identique 271 px pour les 7 ; 3ᵉ tuile → écran COURSE « Course 3 » |
| CT-9.7 | Annuler la war : confirmation et refus | ✅ OK | 08:20.001 | Dialogue : « Cette action supprime définitivement la war en cours et toutes ses courses. Êtes-vous sûr ? » ; « Annuler » : toujours WAR EN COURS (7 courses) ; « Supprimer la war » : retour Accueil sans « En direct ». RTDB (r1/r2) non lu. Le bouton du menu n'a pas de content-desc « Plus d'actions ». |
| CT-9.8 | Reprise après réinstallation (créateur) | ✅ OK | 02:20.372 | À confirmer par un humain. Après uninstall + install + restauration de session (recette_session.py) : bannière « WAR EN COURS » / « En direct · 12 joueurs », 4 courses (COURSES JOUÉES · 4), « Course suivante » et « Plus d'actions » présents ; GET currentWars/3931 identique avant/après. Écart cahier : « Valider la war » absent car la war de test est en cours (le bouton n'apparaît qu'en war terminée, CurrentWarScreen.kt:118) : libellé de l'Attendu à corriger. |
| CT-9.9 | Non-créateur : consultation seule | ✅ OK | 15:00.001 | Créateur Larii : « Course suivante » + menu Actions (Plus d'actions / Valider selon état) présents ; Marss (Leader) et Guyal (Admin) : WAR EN COURS, scores et courses visibles, aucun bouton d'écriture (seul « Retour »). |
| CT-10.1 | Pénalité validée toujours écrite | ✅ OK | 03:20.001 | 10 pénalités enchaînées (3 + 7 sans attente, montants et cibles alternés) : écran = -85 (nous) / -60 (adversaire), nets 212 / 217, dialogue fermé après chaque Valider, aucune perdue ni dupliquée. RTDB non lu (pas d'outil REST). |
| CT-10.2 | Annuler une pénalité | ✅ OK | 06:40.001 | Pénalité -20 sélectionnée puis « Annuler » : dialogue fermé en < 1 s, score 297 / +20 inchangé, aucune pénalité ajoutée (RTDB non lu : pas d'outil REST) |
| CT-10.3 | Pénalité puis course : une seule déduction | ✅ OK | 01:31.958 | Pénalité -15 puis course (1,3,5,8,10,12) : ['Harmonia', '27', '-15', '-13', 'DA', 'Dash Team', '40', '11 courses restantes'] ; RTDB non lu |
| CT-10.4 | Pénalité adversaire | ✅ OK | 01:32.270 | Pénalité adverse -10 puis course : ['Harmonia', '42', '+12', 'DA', 'Dash Team', '30', '-10', '11 courses restantes', 'JOUEURS'] |
| CT-10.5 | Pénalités : montants et cibles | ✅ OK | 02:00.000 | -10 nous, -15 adversaire, -20 nous : pénalités affichées -30 / -15, nets 267 / 262 (écart +5) cohérents avec 297/277 bruts (guerre de test à 7 courses, pas 42-40). 3 pénalités, aucune dupliquée à l'écran ; RTDB non lu. |
| CT-10.6 | Pénalité avant la première course | ✅ OK | 02:30.001 | Pénalité -10 sur 0 course : score nous -10, écart -10, pas de crash (pid présent) ; après course SC(1,3,5,8,10,12) : nous 32, adversaire 40, écart -8 |
| CT-10.7 | Pénalités cumulées jusqu'à un score négatif | ✅ OK | 02:00.001 | 3 × -20 sur 0 course : pénalités -60, score nous -60, écart -60 (aucun plancher) ; pid présent |
| CT-10.8 | Pénalité qui fait basculer le résultat | ⛔ Bloqué | — | Valide une war de test dans l'historique de l'équipe 874 (écriture irréversible, pas de réimport REST). |
| CT-10.9 | Remplacement toujours fonctionnel | ✅ OK | 08:20.001 | Remplacement AFtt11 → Louloutre (line-up différente de celle du cahier) : dialogue fermé après « Remplacer », retour WAR EN COURS ; Louloutre apparaît dans la course suivante, AFtt11 plus dans les joueurs courants. RTDB non lu. |
| CT-10.10 | Remplacement : choix des joueurs | ✅ OK | 06:40.000 | AFtt11 (sortant) → Louloutre (entrant) puis course 2 : Course 2 contient Louloutre sans AFtt11 ; Course 1 contient AFtt11 sans Louloutre (le cahier cite Larii, absent de la line-up de la war créée) |
| CT-10.11 | Remplacement : sans banc | ✅ OK | 03:31.263 | newAllies/3240 supprimé, Hope incarnée ; Remplacement : liste « Joueur entrant » vide, bouton REMPLACER grisé (capture) ; dump XML enabled=true non fiable ; app vivante ; newAllies réimporté |
| CT-10.12 | Remplacement : double remplacement du même poste | ✅ OK | 11:40.000 | Courses 1 / 2-3 / 4 : AFtt11 (A) puis Louloutre (B) puis Zρh (C) ; chaque joueur n'apparaît que dans les courses qui le concernent (cahier : Larii/Louloutre/Zρh ; line-up réelle AFtt11 …) |
| CT-10.13 | Remplacement après la dernière course : bloqué | ✅ OK | 05:00.001 | War de test terminée non validée (0 courses restantes) : entrée Remplacement présente mais, avec sortant et entrant choisis, « Remplacer » reste enabled=false (non cliquable) ; RTDB non lu. |
| CT-10.14 | Double appui sur Valider (pénalité) | ✅ OK | 00:11.356 | Triple appui simultané sur Valider (-15 nous) : ['Harmonia', '27', '-15', '-3', 'DA', 'Dash Team'] (une seule pénalité de 15 à l'écran) ; RTDB et tab PDF non vérifiés |
| CT-11.1 | Choix du circuit : recherche | ✅ OK | 01:07.214 | choco → Montagne Choco/Île Choco 1/Île Choco 2 (seuls circuits contenant choco) ; rDKP → Alpes DK (rDKP) + Alpes DK 2 ; zzzzqx → « Aucun résultat » sans cellule ; effacé → liste complète (48 circuits comptés en CT-11.2). Session Hope (3240) via matrice. |
| CT-11.2 | Choix du circuit : affichage | ✅ OK | 00:00.000 | 48 circuits comptés sur les dumps (47 noms+tags relevés + Pic de l'observatoire) ; images et tag en italique présents sur capture. Session Hope (3240) via matrice. À confirmer par un humain. |
| CT-11.3 | Positions : verrouillage des places prises | ✅ OK | 01:02.049 | j1 : 12 places cliquables ; j2 : place 1 absente (tuile masquée, non cliquable, 2-12 cliquables) ; j3 : places 1 et 5 masquées, 10 autres disponibles. Verrouillage = tuile masquée (pas enabled=false dans le dump). Circuit tapé enchaîne directement sur Positions (pas de bouton « Suivant · Positions »). Circuits déjà joués exclus de la grille. |
| CT-11.4 | Positions : retour = annulation de la dernière | ✅ OK | 00:45.945 | BACK/← : J4→J3 (place 3 libre, 1-2 masquées) → J2 (2 libérée) → J1 (1 libérée, 12 places) → grille Circuit ; war reste WAR EN COURS, 5 courses jouées (inchangé). Ici le tap du circuit enchaîne directement sur Positions (le BACK de J1 revient à la grille, pas de bouton Suivant). |
| CT-11.5 | Résumé : score de la course | ✅ OK | 00:00.000 | Résumé : 61 - 21 (+40) avec positions 1..6 |
| CT-11.6 | Résumé : éclairs + / − | ✅ OK | 00:24.293 | Compteur éclairs : +3 → 3 ; −3 → 0 ; −1 → 0 (plancher) ; +2 → 2 ; après Confirmer carte de score « 2 shocks », 6 courses jouées. Format du compteur = nombre simple (« 3 »), pas « ×3 ». Positions 1..6 utilisées (pas 1,3,5,8,10,12). RTDB currentWars non vérifiable (pas d'accès REST authentifié). |
| CT-11.7 | Confirmation : double appui | ✅ OK | 00:38.277 | Double tap simultané sur Confirmer (adb input tap & input tap) : 6→7 courses jouées (+1 seule), « 5 courses restantes ». RTDB non vérifiable. Partie de la war de test à 6 courses (pas d'une war neuve). |
| CT-11.8 | Nombre de courses restantes | ✅ OK | 01:45.971 | Compteur 4→3→2→1→0 « courses restantes » après chaque Confirmer (partie d'une war de test à 8 courses, pas 12 saisies depuis 0) ; « Course suivante » présent tant que n>0 ; à 0 : « Valider la war » présent et « Course suivante » absent. |
| CT-11.9 | Même circuit deux fois (repick) | ✅ OK | 00:40.619 | 2ᵉ course sur « Circuit Mario Bros. » acceptée sans blocage ni message ; « COURSES JOUÉES · 8 », deux tuiles Circuit Mario Bros. (MBC) dans la grille. Pénalité repick non testée ici (CT-10.5). |
| CT-11.10 | 13ᵉ course impossible | ✅ OK | 01:45.999 | Atteint par saisie (12 courses jouées) : « 0 courses restantes » + « Valider la war », aucun « Course suivante » (13ᵉ course impossible). Debug « Terminée non validée » non utilisé. |
| CT-11.11 | Process tué pendant la saisie | ✅ OK | 00:37.728 | Saisie en cours (circuit + 3 places, « Joueur 4 / 6 »), force-stop puis relance : bannière WAR EN COURS → « WAR EN COURS », 6 courses jouées / 6 restantes inchangées, course commencée absente. RTDB non lue. War de test à 6 courses (pas 4). |
| CT-11.12 | Saisie hors-ligne | ✅ OK | 01:39.881 | Mode avion : saisie d'une 7ᵉ course acceptée localement (« Courses jouées · 7 », 5 restantes) ; après retour réseau (30 s) toujours 7, et après force-stop/relance 7 courses (pas de doublon visible). Contenu RTDB r0/r1 non lu (pas d'accès REST) : cache local Firebase possible. |
| CT-11.13 | Éclairs : plancher à 0 | ✅ OK | 00:11.513 | Plancher OK (5 appuis « − » : compteur reste 0). Plafond à 3 éclairs par joueur et par course, affiché « ×3 » (corrigé #341 ; verdict repris du cahier, non rejoué sur appareil). |
| CT-11.14 | Éclairs ramenés à 0 : aucun `Shock` écrit | ⛔ Bloqué | 02:28.867 | RTDB currentWars non lisible (accès REST authentifié / T-CONSOLE absent) : le critère « aucun Shock écrit » ne se vérifie pas dans l'UI. A débloquer avec un accès lecture RTDB. |
| CT-11.15 | Stats d'éclairs identiques AddTrack / EditTrack | ✅ OK | 02:28.837 | Course 8 (AddTrack : j1 + + −, j2 +) : x1 pour 2 joueurs ; course 9 (sans éclair puis EditTrack : j1 +, j2 +) : x1 pour 2 joueurs ; carte de score 3 → 7 shocks (+2 +2). Stats de war validée non comparées (war non validée). Compteur affiché « x1 » dans le détail de course. |
| CT-11.16 | Éditer une course : circuit, position, éclairs | ✅ OK | 00:30.254 | Course 1 : circuit Chutes Cheep Cheep → Île Choco 1 ; Hope (6ᵉ joueur) 12 → 3 (place 2 occupée par Syan) ; +1 shock Syan. Résultat : 46 - 36 (+10) (37 + 10 − 1 = 46), carte de score 541 → 550 et « 3 shocks » ; 6 places distinctes (2,3,4,5,8,11). Valeurs différentes du cas car war de test (positions initiales 2,4,5,8,11,12). |
| CT-11.17 | Éditer : places en double impossibles | ✅ OK | 00:32.761 | L'éditeur (−/+ de position) autorise un doublon à l'écran (Hope 12→11 = Xiconnu 11) mais « Confirmer » devient non cliquable (clickable=false) : on reste sur « Éditer la course » ; état final inchangé (places distinctes). Divergence : ni place verrouillée ni échange explicite, doublon bloqué à la confirmation seulement. |
| CT-11.18 | Édition après remplacement : joueur sorti conservé | ✅ OK | 01:16.689 | Après remplacement Syan → Razmo (war de test à 12 courses, remplacement saisi après coup), édition de la course 1 : Syan (sorti) présent avec sa position, Razmo absent ; score course inchangé 52 - 30. Prise en compte effective du remplacement non vérifiée dans la liste JOUEURS ; RTDB non lue. À confirmer par un humain. |
| CT-11.19 | Édition course postérieure au remplacement | ✅ OK | 02:09.429 | Remplacement Syan → Razmo posé sur une war de test en cours, puis course 6 saisie : saisie ET édition de la course 6 listent Razmo et pas Syan (Hope, Miku, Razmo, Xiconnu, citystar, mattias08). Remplacement « Aléatoire » du Debug n'a produit aucune war (non investigué), remplacement fait via Plus d'actions. |
| CT-11.20 | Joueur sorti absent de Room : éditable | ✅ OK | 04:39.227 | Matrice 28695 (Sheidow, Leaf 2601, roster 4642 à 12 membres). War de test en cours avec remplacement (28234 Daisam sorti à la course 3). « Supprimer un joueur de Room » : toast « Joueur 28234 supprimé de Room », absent de PlayerEntity (vérifié). Relance puis ouverture de la war : joueur restauré en Room (rosterId -1, #256), Course 1 › Éditer › Positions/Shocks : ligne « Daisam » au nom non vide, position conservée (7) ; « + » position → 8, « + » éclair → valeur modifiée : les boutons réagissent. Tous les joueurs de la war présents. Nom de repli à juger sur capture : à confirmer par un humain. War supprimée ensuite (currentWars/4642). |
| CT-11.21 | Validation d'une course 12p sans perte | ✅ OK | 00:44.641 | « Confirmer » est grisé/non cliquable tant que rien n'est modifié (impossible de confirmer sans modif) ; course 1 réouverte : 6 places 2,3,4,5,8,11 et score 46 - 36 conservés. À confirmer par un humain (RTDB non lue). |
| CT-11.22 | Score hôte recalculé | ✅ OK | 00:44.238 | Pénalité −15 : score 550 → 535 ; après édition course 1 (mattias08 4→1, +6 pts) : 541 = 535 + 6, pénalité −15 déduite une seule fois (et affichée -15). Valeur hôte brute en RTDB non lue. |
| CT-11.23 | EditTrack : recherche de circuit sans résultat | ✅ OK | 00:22.290 | fr : « Aucun circuit trouvé. » ; en : « No track found. » ; champ de recherche visible (focalisé, texte saisi) ; pas de ProgressBar relevé dans le dump. Langue restaurée fr. |
| CT-11.24 | EditTrack : champ et grille synchronisés | ✅ OK | 05:15.493 | zzzzqx → « Aucun circuit trouvé. » ; champ effacé → grille complète (96 textes = 48 circuits nom+tag) ; choco → Montagne Choco, Île Choco 1, Île Choco 2 ; sélection Île Choco 1 → course 1 = Île Choco 1 ; réouverture : champ vide (placeholder) et grille complète (48). Clavier ouvert à fermer pour défiler. |
| CT-11.25 | Cellules de course : shocks | ✅ OK | 00:33.521 | Dump de la war en cours : aucun compteur « ×n » dans les tuiles de course (le « x2 » du dump est celui du joueur Hope dans la liste JOUEURS) ; carte de score « 3 shocks ». Icônes 1/2/3 éclairs par tuile non jugées visuellement, protocole 1/2/3 éclairs sur 3 nouvelles courses non rejoué (war de test préexistante). À confirmer par un humain. |
| CT-11.26 | Cellules de course : hauteur constante | ✅ OK | 00:34.159 | Cas c (war de test en cours, noms courts/longs, avec/sans éclair) : les 4 tuiles visibles ont toutes la même hauteur (271 px, bounds). Cas a et b (wars n° 129 et 151 de la base 874) non rejoués : session Hope (3240) sans ces wars. À confirmer par un humain. |
| CT-11.27 | Navigation : retour à l'Accueil depuis Actions | ✅ OK | 00:32.060 | Suppression de la war : Accueil (MOMENTUM) affiché ; BACK → focus sur NexusLauncherActivity (l'app est quittée, un seul Home en pile). Package debug fr.harmoniamk.statsmkworld.debug. |
| CT-11.28 | Navigation : validation d'une course modifiée | ✅ OK | 00:17.665 | Édition course 6 (une position modifiée) → Confirmer : retour sur « WAR EN COURS » (instance existante) ; BACK → Accueil (MOMENTUM), ni édition ni « COURSE ». Réalisé sur war de test à 6 courses (pas 4). |
| CT-11.29 | Navigation : modifications enchaînées | ✅ OK | 01:23.099 | Courses 1, 2, 3 éditées (shock +1) et confirmées, chacune retour « WAR EN COURS » ; BACK → Accueil directement (MOMENTUM) ; 2ᵉ BACK → focus NexusLauncherActivity (app quittée). War de test à 6 courses. |
| CT-12.1 | War 12p : validation | ✅ OK | 02:06.542 | War de test terminée (victoire, pénalité −10) : avant 494 (−10) / 480 (+14) ; après validation : détail 494, −10, +14, 480 (déduction une seule fois) ; liste Wars (104) : 1ʳᵉ cellule vs Reigning Racers 23/12/2026 494 - 480 +14 (V). « Valider la war » valide directement : aucun dialogue de confirmation « Valider » rencontré ; retour Accueil (pas le détail). Mot « Victoire » absent du dump du détail. |
| CT-12.2 | Victoire 12p | ✅ OK | 00:00.000 | Wars 102→103 ; liste et Accueil : 504 - 480 +24 Victoire (badge V) ; détail 504/+24/480. Écarts : après Valider la war, retour sur Accueil (pas le détail) et mot « Victoire » absent du dump du détail. |
| CT-12.3 | Défaite 12p | ✅ OK | 05:05.349 | 12×SC(2,4,6,7,9,11) : 480 - 504, écart -24 ; validation : cellule 480 - 504 (-24) présente dans « Défaites », absente de « Victoires ». Couleur rouge de l'écart à confirmer par un humain sur capture. |
| CT-12.4 | Nul exact 12p | ✅ OK | 06:50.945 | 6×SC(1,3,5,8,10,12) + 6×SC(2,4,6,7,9,11) : brut 492 ; validation : cellule 492 - 492 (écart 0), présente dans le filtre Nuls ; Wars 106 → 107 ; winrate Équipe 50 % → 49,53 % (= 53/107, nul compté au total pas aux victoires). Bilan 55-1-50 non relu (le jeu de départ a déjà changé : 3 wars validées par ce run). Pastille blanche Momentum à confirmer sur capture par un humain. |
| CT-12.5 | Validation hors-ligne | ✅ OK | 02:15.836 | Mode avion : « Valider la war » → retour Accueil (plus de WAR EN COURS), war « Gungnir » présente dans l'historique (105 → 106 wars). Après retour réseau 30 s : toujours 106, une seule cellule Gungnir. Écart avec constat 20/12 (KO) : comportement cible désormais atteint. Comptage RTDB n0/n1/n2 non vérifiable (pas d'accès REST) : à confirmer par un humain. Observation : après la validation hors-ligne, le bouton « Nouvelle war » reste absent de Wars (même après retour réseau) jusqu'au redémarrage de l'app (currentWar apparemment non vidée côté UI). |
| CT-12.6 | Validation : double appui | ✅ OK | 01:19.871 | Double tap simultané sur « Valider la war » (pas de dialogue) : compteur Wars 104 → 105 (+1) et une seule cellule « Hello AP » 23/12/2026 (aucune en doublon). Comptage via l'UI (RTDB non lue). |
| CT-12.7 | Après validation : état libéré | ✅ OK | 02:06.573 | Après validation : Accueil sans « WAR EN COURS » ni « En direct » ; Wars : bouton « Nouvelle war » présent (desc, pas « + ») ; war validée › Course 1 : pas de « Éditer la course ». |
| CT-12.8 | Validation impossible avant 12 courses | ✅ OK | 05:21.235 | Nouvelle war (Dash Team, 6 joueurs) : c0 « 12 courses restantes » + Course suivante, sans Valider ; c8 « 4 courses restantes », sans Valider ; c11 « 1 courses restantes », sans Valider ; c12 « 0 courses restantes » + « Valider la war », plus de Course suivante. |
| CT-12.9 | Date de la war : date de création | ⛔ Bloqué | — | adb root indisponible (appareil physique Pixel, build user) : impossible de régler heure/fuseau (settings put global auto_time / date) |
| CT-13.1 | Valeurs par défaut | ✅ OK | 03:41.398 | Formulaire du Tab : 6 lignes vides (12 EditText), style Dark sélectionné (capture), boutons « − ligne » désactivé. Écart : l'en-tête du formulaire ne montre pas les scores nets 550/409 (visibles dans le détail de la war : 550 (−10), 409 (−15), +141) ; war 14/11/2025 = vs WorstGeneration (cahier : Hades), Saison 2 (118 wars) ; session Larii hors matrice. |
| CT-13.2 | Lignes adverses : bornes 6 à 9 | ✅ OK | 00:55.457 | + ligne ×4 → 9 lignes (18 EditText) ; 5ᵉ appui : toujours 9 ; − ligne ×4 → 6 lignes (12 EditText), ligne 1 conserve « Adv1 » et « 100 » ; 5ᵉ appui : toujours 6. |
| CT-13.3 | Styles Dark / Light / Atlas League | ✅ OK | 02:01.346 | Trois styles générés (HLorenzi) : « Aperçu du tab » présent, aucun « injoignable » ; capture Atlas League : sans image de circuit, texte lisible, 550 / 409, pénalités −10 / −15, ±141 ; captures Dark (circuit en fond, texte blanc) et Light enregistrées. Rendu Light à confirmer par un humain. |
| CT-13.4 | Caractères spéciaux dans les noms adverses | ⛔ Bloqué | 05:44.263 | saisie Unicode (accents, emoji) impossible via adb input text ; ADBKeyBoard non installé |
| CT-13.5 | Scores adverses incohérents | ✅ OK | 01:09.685 | trop (430) : « (6 points en trop) » ; manque (420) : « (4 points manquants) », pas d'aperçu ni partage. Le champ score ne garde que les chiffres (« abc » et « -5 » filtrés, corrigé #341 ; verdict repris du cahier, non rejoué sur appareil). Process vivant (pidof). |
| CT-13.6 | Génération HLorenzi : nominal et aperçu | ✅ OK | — | Aperçu du tab généré (cap : HR/Harmonia 550, date 14 Nov 2025, classement joueurs, circuit en fond) ; pas d'erreur HLorenzi/scores ; war 14/11/2025 adverse affichée WorstGeneration (ATTENDUS : Hades) ; seul le haut de l'aperçu vu, pénalités/écart/classement individuel à confirmer par un humain |
| CT-13.7 | HLorenzi injoignable → repli classique | ✅ OK | 00:54.401 | Mode avion : « Générer le tab (HLorenzi) » → toast « Générateur HLorenzi injoignable : tab classique généré à la place » (capture) ; pas d'« Aperçu du tab » ; feuille de partage (com.android.intentresolver) ouverte ; process vivant. Qualité du tab classique à confirmer par un humain. |
| CT-13.8 | Partager le tab | ✅ OK | 01:21.423 | Aperçu généré ; « Partager le tab » : feuille système com.android.intentresolver (« Partager l'image ») ; nouvelle image enregistrée (m0 war_1797699703875.jpg → m1 war_1798036649526.png) ; process vivant. Aucune permission de stockage demandée. |
| CT-13.9 | Tab classique : contenu | ✅ OK | 00:22.795 | Mode avion : « Générer le tab (classique) » → feuille de partage (intentresolver) directe, sans écran intermédiaire ; process vivant. Contenu de l'image (550 – 409, médailles) non visualisable : à confirmer par un humain. |
| CT-13.10 | Tab : war avec joueur remplacé et pénalités | ⛔ Bloqué | 05:44.234 | war n° 89 (04/09/2025, Butiteam) introuvable dans les saisons 1 à 3 de la session Larii (date absente du défilement) ; tab n° 129 (550 – 409, pénalités −10 / −15) vérifié en CT-13.3/13.15 |
| CT-13.11 | Saisie conservée à la mise en arrière-plan | ✅ OK | 00:50.876 | 6 lignes (Adv1..Adv6 / 100,90,85,80,39,30) conservées après HOME + ouverture Réglages + relance via monkey : même formulaire, 6 noms et 6 scores présents. |
| CT-13.12 | Saisie conservée après mort du process | ✅ OK | 00:26.857 | HOME + am kill : pidof vide ; APP_SWITCH + carte de l'app : formulaire Tab (PDF) restauré avec les 6 noms et 6 scores. |
| CT-13.13 | Ligne sans nom entre deux lignes complètes | ✅ OK | 00:30.243 | Ligne 2 sans nom (score 90) : toast « Une ligne a un nom sans score, ou un score sans nom » (capture) pour HLorenzi ; pour classique pas de feuille de partage (focus MainActivity) ; ligne 3 conserve « Adv3 » / « 85 ». Message du bouton classique lu sur capture au cas 13.14 (même texte). |
| CT-13.14 | Nom seul sans score | ✅ OK | 00:30.272 | Ligne 6 : « Adv6 » sans score, « Générer le tab (classique) » : toast « Une ligne a un nom sans score, ou un score sans nom » (capture), pas d'aperçu ni de feuille de partage (focus MainActivity). |
| CT-13.15 | Lignes entièrement vides ignorées | ✅ OK | 01:20.801 | Lignes 1,3,5,7,9 remplies (A1 100, A3 90, A5 100, A7 80, A9 54 = 424), 2/4/6/8 vides : « Aperçu du tab » présent, aucun message d'erreur ; capture : 5 adversaires correctement appariés nom ↔ score, aucune ligne vide ; 550 / 409, pénalités −10 / −15, ±141. Saisie des lignes 7 et 9 à faire nom puis score séparément (clavier décale la mise en page). |
| CT-13.16 | Tab classique et HLorenzi identiques | ✅ OK | 00:16.708 | Tab classique : feuille de partage système ouverte sans erreur ; tab HLorenzi : aperçu correct (A1..A9, 550/409). Contenu de l'image classique non visible (la feuille de partage n'affiche pas d'aperçu : capture non conservée car elle expose des contacts de l'appareil) : comparaison des paires nom ↔ score à faire par un humain. |
| CT-13.17 | Tab classique : adversaire connu | ✅ OK | 00:16.748 | Même limite : en-tête de l'aperçu HLorenzi = « HR / Harmonia » vs « WorstGeneration » (roster adverse connu, logo présent) ; image du tab classique non visualisable via adb. À confirmer par un humain (le cahier cite Hades, la war du 14/11/2025 est vs WorstGeneration). |
| CT-14.1 | Saison transmise : Classements → fiche joueur | ✅ OK | 00:49.943 | Classements › Joueurs › Larii : fiche sur « Saison 3 » winrate 42,42 % ✓ ; sur « Tout l'historique » winrate 47,84 % ✓ ; position moyenne affichée 6,4 / 6,2 (attendu 6,37 / 6,20 : une seule décimale, cf. CT-14.10). |
| CT-14.2 | Saison transmise : Mes stats → enfants | ✅ OK | 00:32.676 | Stats › Individuelles › Saison 3 › « Résultats → » : « Wars de Larii · 99 » et sélecteur « Saison 3 » ✓ ; classements complets Circuits / Adversaires non ouverts (étapes 3-4 non jouées). |
| CT-14.3 | Indépendance enfant / parent | ✅ OK | 01:22.245 | Stats S4 › Résultats → › menu de saison de l'enfant « Saison 1 » (Wars de Larii · 92) ; BACK : parent « Saison 1 » ; Accueil « Saison 1 » ; Wars « 100 wars » : changement global ✓ (KO du 20/12 corrigé). |
| CT-14.4 | Deux ouvertures successives | ✅ OK | 00:46.505 | Fiche Larii : Saison 3 → 42,42 % ; réouverture en Saison 1 → 44,57 % (pas de valeur résiduelle) ; position moyenne affichée 6,4 puis 6,2 (attendu 6,18 en S1 : une seule décimale, cf. CT-14.10). |
| CT-14.5 | Sélecteurs Individuelles / Équipe | ❌ KO | 01:28.028 | Équipe : « Contributeurs » (CONTRIBUTEURS) et « Meilleurs baggeurs » (MEILLEURS BAGGEURS) présents, pas de « Distribution des positions » ✓. Individuelles : titres « Contribution » et « Distribution des positions » absents du dump (sections INDICATEURS / FORME & SÉRIES / RECORDS & SÉRIES, histogramme sans titre, contribution affichée en tuile « 19,33 % des shocks de l'équipe »). Libellés du cahier à aligner sur l'UI actuelle ou titres manquants. |
| CT-14.6 | Période : Saison / 5 dern. / 10 dern. | ✅ OK | 01:27.884 | Équipe : 1ᵉʳ onglet « Historique » en Tout l'historique, « Saison » en Saison 4 ; h5 et s5 : 3 V · 0 N · 2 D (60 %) ; h10 : 7 V · 0 N · 3 D (S4 10 dern. identique). |
| CT-14.7 | Bilan : winrate et V/N/D | ✅ OK | — | S4 105 wars 55-0-50 52,38 % ; historique 440 wars 217-2-221 49,32 % ; comptage manuel des wars (étape 4) et capture barre non faits |
| CT-14.8 | Tuiles d'indicateurs et bouton ⓘ | ✅ OK | 00:00.031 | 17 ⓘ (9 indiv. + 8 équipe) ouvrent une explication dans une boîte de dialogue et se ferment (BACK) ; EN OK, pas de troncature. Remarque : tuile Régularité en vue Équipe garde « tes scores » (texte joueur) |
| CT-14.9 | Flèches d'évolution : couleurs | ❌ KO | 00:58.034 | Proposé ko (à confirmer par un humain) : en « 5 dern. »/« 10 dern. » (S4 et S3) flèches présentes sur score (+3 ↗), position (« 0 ↘ »), participation, maps gagnées ; AUCUNE flèche sur le winrate (BILAN 60 % / 25 %) ; delta de position affiché « 0 » (arrondi entier : 5,8 vs 6,2 = -0,4) ; pas de flèche sur l'onglet « Saison » ; éclairs sans flèche (ok). Couleur position inversée non vérifiable finement (↘ vert) |
| CT-14.10 | Position moyenne : décimale | ❌ KO | 01:27.997 | Position moy. affichée avec une seule décimale : « 6,2 » en Tout l'historique, Saison 1 et Saison 4 (attendu 6,20 / 6,18 / 6,16 sur deux décimales) : 6,18 et 6,16 deviennent indiscernables. |
| CT-14.11 | Régularité, amplitude, marges | ✅ OK | 01:27.914 | Équipe Tout l'historique : régularité ±51, marge victoire +114, marge défaite -64, Score min/max affichés en écart net -254 / +294 (= 2×365−984 / 2×639−984, donc amplitude 365–639 équivalente) ; Saison 4 : ±53, +112, -74, -202 / +214 (= 391 / 599). Amplitude affichée en écarts nets, pas en scores bruts. |
| CT-14.12 | Marge de victoire sans aucune victoire | ✅ OK | 01:22.990 | Matrice 62790 (équipe Vp0), Équipe, Saison 3 : 0 V · 0 N · 3 D, winrate 0 %, marge de victoire « - », pas de NaN/Infinity, pidof non vide |
| CT-14.13 | Séries : ordre réel des wars | ❌ KO | 02:53.046 | Onglet Équipe (S4) : seulement « Record de victoires 5 / défaites 7 » dans RECORDS & SÉRIES ; aucune « série en cours » ni « invaincu depuis » dans le dump Équipe (la série n'apparaît qu'en Individuelles : « Série de 3 victoires », record 4 pour Larii). S3 / S2 non relevés. |
| CT-14.14 | Séries : deux wars le même jour | ✅ OK | 06:14.348 | Saison 2, 04/01/2026 : la war D 456-528 (n° 168) est affichée avant la war V 582-402 (n° 167) ; ordre et scores conformes. Note : noms d'adversaires affichés « Hades » / « Butiteam » (ATTENDUS : Bone Dry Dudes / altomare), écart de libellé non bloquant (scores identiques) |
| CT-14.15 | Top 6 / Bot 6 : cas exacts | ✅ OK | 01:27.942 | Équipe : Saison 4 → Top6 7, Bot6 2 ; Tout l'historique → Top6 34, Bot6 12 (conforme ATTENDUS). |
| CT-14.16 | Contribution (Individuelles) | ❌ KO | 01:28.086 | Contribution : Saison 4 : Larii 19,08 % des points (liste Contributeurs) et 19,92 % des shocks (attendu 17,22 % / 20,61 %) ; Tout l'historique : 17,69 % des points / 19,33 % des shocks (attendu 17,14 % / 21,53 %). Ligne « % des points » absente de la vue Individuelles (seule la part de shocks est affichée). Cas AFtt11 (C-Membre, aucune war) non joué. |
| CT-14.17 | Contributeurs et baggeurs (Équipe) | ✅ OK | 01:27.969 | Équipe Tout l'historique : sections « CONTRIBUTEURS » et « MEILLEURS BAGGEURS » présentes ; parts décroissantes de haut en bas (17,69 → 12,55 → 10,99 → 10,58 → 10,51 → 8,8 → … → 3,17 % des points ; 19,33 → 12,85 → 8,78 → … % des shocks) ; Symen présent (3,17 %). Somme à 100 % non vérifiée (liste défilée tronquée dans le dump) : à confirmer. |
| CT-14.18 | Histogramme des positions (vue Individuelles) | ❌ KO | 01:28.056 | Individuelles Tout l'historique : histogramme présent (12 barres, valeurs 2530 pour Top 6 + 2186 pour Bot 6 = 4716 = 393 wars × 12), mais titre « Distribution des positions » absent du dump ; somme attendue 4761 (ATTENDUS) ≠ 4716 observé (probable coquille ATTENDUS). Équipe : pas d'histogramme ✓. |
| CT-14.19 | Podiums : tri par fréquence | ✅ OK | 02:45.371 | Équipe Tout l'historique : libellés « PLUS JOUÉS » / « MOINS JOUÉS » et « PLUS AFFRONTÉS » / « MOINS AFFRONTÉS » ; 1ᵉʳ de Plus joués = Île Choco 1 (382 fois) ✓ ; 1ᵉʳ de Plus affrontés = Butiteam mais 101 wars (cahier : 106) : écart à vérifier (jeu de données ou cahier). |
| CT-14.20 | Podiums : seuil de 3 occurrences | ✅ OK | 00:49.736 | Larii/équipe 874, Tout l'historique, podium Circuits tri Winrate puis Score : aucun circuit avec Joué < 3 (minimum lu 10 ; formats « Joué n », pas de « Joué 1 fois ») ; matrice 62790, Saison 3, tri Winrate : Top 3 = circuits joués 3 fois, FLOP 3 = « Pas assez de données sur cette période pour un classement complet. » |
| CT-14.21 | Podiums : tri « Position » en vue joueur | ✅ OK | 02:45.399 | Vue Individuelles : chips du podium Circuits « Occurrences / Winrate / Position » (pas de « Score ») ; vue Équipe : « Occurrences / Winrate / Score ». Ordre croissant du Top 3 en tri Position non vérifié. |
| CT-14.22 | Lien « Résultats → » | ✅ OK | 00:38.368 | 1 : Individuelles S3 + Officiels → « Wars de Larii · 22 » = 22 wars du bilan (13V-9D), saison/filtre conservés ; 2 : pas de lien « Résultats → » en vue Équipe (cas « si présent ») |
| CT-14.23 | Pourcentages : format unique | ✅ OK | 02:45.343 | Dumps Stats complets (Individuelles et Équipe ; Saison 4 et Tout l'historique) : toutes les valeurs en % respectent ^\d+(,\d{1,2})? % (ex. 51,49 %, 52,38 %, 96,19 %, 49,32 %, 17,69 % des points) ; aucun zéro final ni 3 décimales. |
| CT-14.24 | Stats avec une seule war | ❌ KO | 01:16.957 | Équipe S2 « 5 dern. » : bilan 1 V · 0 N · 0 D (ok), pas de NaN, pidof non vide ; écarts : régularité affichée « - » (attendu ±0) et aucune tuile Score min/max (amplitude 538 non affichée avec 1 seule war). Probablement comportement voulu (cahier à ajuster) |
| CT-14.25 | Stats sans war | ❌ KO | 00:32.714 | Proposé ko (à confirmer par un humain) : S1 sans war (iKamZ/équipe Vp0), Équipe et Individuelles : pas de NaN/Infinity, pidof non vide, tuiles « - », mais BILAN affiche « 0 % » + « 0 V · 0 N · 0 D · 0 wars » et aucun message « Aucune donnée pour cette période » (état vide absent) |
| CT-14.26 | Changement de réglages très rapide | ✅ OK | 00:59.826 | Rapide à 0 ms : taps du menu de saison perdus (menu pas encore affiché), état final cohérent avec les réglages réellement pris (S4, 10 dern. = 7-0-3 conforme) ; avec 0,2-0,4 s d'écart : dump identique à ref (Équipe, S3, 10 dern., Officiels : 40 %, 4V-6D) ; dumps à 1 s stables, pas de crash |
| CT-15.1 | Les trois onglets | ✅ OK | 00:36.563 | Joueurs : « Joué 393 / Participation 89,32 % / Winrate 47,84 % / Score moyen 86 » (Larii) ; Adversaires : « Joué n / Winrate / Score moyen » (libellé « Joué », pas « n confrontations ») ; Circuits : « Joué 382 / Winrate 51,05 % / Score moyen » (Île Choco 1 ✓). Valeurs adversaires ≠ ATTENDUS/cahier : Butiteam 101 / 56,44 % (cahier 106 / 51,89 %), Dash Team 77 (65), Hades 56 (45) : à vérifier (jeu de données ou cahier périmé). |
| CT-15.2 | Joueurs : Membres et Alliés | ❌ KO | — | Section Alliés absente du classement Joueurs : seule MEMBRES, qui contient aussi des alliés (Kira, Matsiouzy, listés ALLY dans Profil › Équipe › Alliés). Membres Larii/Guyal/Nosta OK |
| CT-15.3 | Recherche par nom | ✅ OK | 00:58.156 | « l » et « L » : mêmes lignes (Larii, Guyal, Royal45, Leviossah) ; « lari » et « Larii␠ » → Larii ; « Chris / X » → ligne « Chris » (le nom complet « Chris / Xooo » n'est pas affiché en entier dans le dump) ; effacé → liste complète (Larii, Guyal, Aiko, Vava, Marss, Nosta…) ; Adversaires « butit » → Butiteam. |
| CT-15.4 | Tris (3 choix par onglet) | ❌ KO | 18:24.260 | Tris décroissants dans chaque section pour 9 dumps (Joueurs : Membres puis Alliés triés séparément ; Adversaires 30 cartes ; Circuits 40 cartes), ordre stable. Écart : Adversaires/Occurrences en tête Butiteam (101), Dash Team (77), WorstGeneration (62) ; Hades (56) 4e, attendu Butiteam 106 / Dash 65 / Hades 45 (dérive de jeu de données déjà signalée en CT-15.1/15.8). Défilement couvert partiellement (cartes tronquées non lues) |
| CT-15.5 | Curseur « occurrences minimum » | ✅ OK | 02:01.329 | Adversaires : Minimum 1 (min du curseur, pas 0) → 30+ équipes ; butée droite = « Minimum : 101 » : seule Butiteam (101) reste, aucune entrée sous le seuil ; retour à 1 : Butiteam, Dash Team, WorstGeneration, Hades, Brigade Fantôme… identique à m0. Le curseur bute à 101 (max occurrences), pas de liste vide |
| CT-15.6 | Recherche + tri + curseur combinés | ✅ OK | 00:34.872 | « e » + Winrate + Minimum 30 : Butiteam 56,44 %, WorstGeneration 50 %, Dash Team 49,35 %, Brigade Fantôme 45,65 %, Hades 41,07 %, Les Singes en Balade 40 % (tous ≥ 30, nom avec « e », décroissant) ; recherche effacée : même liste (les 6 équipes ≥ 30 contiennent toutes un « e ») ; curseur à 1 : entrées < 30 réapparaissent (Talentless 12, Addams Family…) |
| CT-15.7 | Adversaires : équipe multi-roster et wars historiques | ❌ KO | 00:30.742 | Recherche « Hades » en Adversaires : deux lignes « Hades » (Joué 56, winrate 41,07 %, +10) et (Joué 1, 0 %, −48), la 2ᵉ étant vraisemblablement la war historique n° 84 non fusionnée ; attendu une seule ligne (45 wars) incluant la war n° 84. Fiche non ouverte, équipe multi-roster 2601 non vérifiée. |
| CT-15.8 | Fiche adversaire : contenu | ❌ KO | 00:42.980 | Fiche Dash Team : sections toutes présentes (« 77 confrontations · dernier : 17/12/2026 », BILAN FACE À EUX, 5 DERNIÈRES FACE À EUX, SÉRIES & SCORES avec Série en cours / Record série de victoires / Record série de défaites / Différence moy., CIRCUITS CONTRE EUX, HISTORIQUE DES WARS) mais valeurs ≠ attendus : 77 confrontations (65), 38-0-39 (35-0-30), winrate 49,35 % (53,85 %), dernière war 17/12/2026 (15/12/2026). Même dérive que CT-15.1 (jeu de données ≠ ATTENDUS). |
| CT-15.9 | Fiche adversaire : sélecteur Joueur / Équipe | ✅ OK | 00:21.611 | Fiche Dash Team : « Équipe » → 77 confrontations · dernier 17/12/2026 ; « Joueur » → 64 confrontations (Larii) ; le sélecteur modifie bien le périmètre des stats. Valeurs absolues ≠ cahier (cf. CT-15.8). |
| CT-15.10 | Fiche adversaire : un seul affrontement | ✅ OK | 01:43.058 | 6v6 Squad : « 1 confrontations · dernier : 25/08/2025 » (pas d'accord au singulier), 100 %, 1 V · 0 N · 0 D, winrate vert ; bascule Équipe/Joueur sans crash (pidof non vide) ; podiums en tri Winrate : « Pas assez de données sur cette période pour un classement complet. » (en tri Occurrences, 3 circuits joués 1 fois sont listés) ; Hades 41,07 % en rouge, barre V/D cohérente. À confirmer par un humain |
| CT-15.11 | Fiche adversaire : « Équipe inconnue » | ✅ OK | 00:19.498 | War n° 54 (S1, 03/08/2025) : « Équipe inconnue », 445 - 539 ; « Voir l'adversaire » → fiche « Équipe inconnue · 1 confrontations · dernier 03/08/2025 », winrate 0 %, pas de crash (pidof non vide) |
| CT-15.12 | Fiche circuit : contenu | ✅ OK | 00:37.028 | Fiche Île Choco 1 : « joué 382 fois », PERFORMANCE 51,05 % (195 V · 16 N · 171 D), SCORES MOYENS (score équipe 0, position moy. 6,6, shocks 82), RÉPARTITION DES POSITIONS (12 barres), TOP/BOT ÉQUIPE et ADVERSAIRE, PILOTES, BAGGEURS, ADVERSAIRES SUR CE CIRCUIT. Valeurs de référence cahier non détaillées : contenu structurel seulement. |
| CT-15.13 | Fiche joueur (stats) | ✅ OK | 00:37.056 | Fiche joueur Larii (Classements › Joueurs) : winrate, position moyenne, points/war, Résultats →, indicateurs affichés pour la saison transmise (cf. CT-14.1 / 14.4) ; pas de comparaison valeur par valeur avec ATTENDUS. |
| CT-15.14 | Fiche d'un allié ou d'un ancien membre | ✅ OK | 00:22.440 | Hope (18V-0N-23D, 43,9 %) et mattias08 (22V-0N-16D) : fiches OK ; matrice 62790 : allié « Matsiouzy / SW4G » (3V-0N-4D, 42,86 %) OK ; aucun « null » dans les dumps, pidof non vide. Avatars : initiales dans la liste Classements, aucun avatar dans l'en-tête de fiche (pas d'image cassée). À confirmer visuellement par un humain |
| CT-15.15 | Podiums de joueurs : jamais Top = Flop | ✅ OK | 02:26.909 | Étapes 1-2 (Larii) : aucun joueur commun Top3/Flop3 sur Île Choco 1 et Dash Team (Pilotes et Baggeurs) ; étape 3 (matrice 62790, 3 membres) : fiche circuit Chemin du chêne, uniquement un TOP 3 (Razmo/iKamZ/Kira), pas de FLOP : aucune intersection |
| CT-15.16 | Alliés / membres : définition unique | ⏭ Non exécuté | — | le `rosterId` « null » est un état Room issu de l'inscription d'un compte multi-roster, ab |
| CT-15.17 | Équipe absente du DataStore : pas de bascule | ✅ OK | 02:13.009 | Roster 3931 (équipe 874, session Larii avant338), wars visibles en Saison 4. Après Debug › Vider l'équipe (DataStore) puis relance en avion : reste sur l'Accueil (nom d'équipe vide, pas de bascule), Classements › Joueurs (S4) section MEMBRES non vide (Larii, Guyal…). Saison 5 vide par construction (pas de wars S5). Contributeurs Stats non vérifiés |
| CT-15.18 | Aucune valeur `"null"` affichée | ✅ OK | 02:03.937 | Partiel : 0 nœud contenant « null » sur Accueil, Wars, Stats (Indiv./Équipe), Classements (3 onglets), Profil (Joueur/Équipe), fiches Hope, mattias08, Hades, Dash Team, Île Choco 1 (dumps avec défilement). Non joué : étape 2 (Debug › Créer une war de test, écriture sur la base, hors T-Dédiée) et Annuaire (entrée non trouvée). À confirmer par un humain |
| CT-15.19 | Podiums : 3 joueurs classés ou moins | ✅ OK | 02:26.881 | Matrice 62790 (équipe Vp0, 3 membres), Tout l'historique : Stats › Équipe Contributeurs = Kira, iKamZ, Razmo ; Meilleurs baggeurs = iKamZ, Razmo, Kira (pas de bloc Flop) ; fiche circuit Chemin du chêne › Équipe : Pilotes TOP 3 = Razmo/iKamZ/Kira, Baggeurs TOP 3, aucune ligne « Flop 3 » ni allié |
| CT-15.20 | Podiums : 4 ou 5 joueurs | ⛔ Bloqué | — | écriture REST sur /users/3266 (ajout d'alliés) puis réimport : import REST non disponible |
| CT-15.21 | Podiums : 6 joueurs et plus, toutes fiches | ❌ KO | 03:00.235 | Fiches Île Choco 1 et Dash Team (vue Équipe) : Pilotes Top3/Flop3 et Baggeurs Top3/Flop3 = 3 joueurs chacun, aucun commun (Île Choco 1 pilotes Vava/Marss/Guyal vs nsdive/Leviossah/Symen ; baggeurs Larii/Guyal/Nosta vs Arthug/Leviossah/Vava ; Dash Team pilotes Guyal/Marss/Spara vs nsdive/Leviossah/Symen ; baggeurs Larii/Nosta/Royal45 vs nsdive/Symen/Arthug). Écart : Stats › Équipe « Contributeurs » / « Meilleurs baggeurs » sont des listes classées de tous les membres (1..17), pas des podiums Top 3 / Flop 3 : étape 1 du cahier inapplicable (cahier à ajuster ou UI à confirmer) |
| CT-15.22 | Classements : changements de saison rapides | ✅ OK | 01:27.733 | ref S3 : Larii 99 wars, 42,42 % ; rapide (S1→S2→S3 avec 0,25 s entre taps, ~2 s) : dump identique, « Saison 3 » ; à 0 ms les taps du menu sont perdus (état final S4, cf. CT-14.26) ; après tri Winrate + recherche « lar » : Larii 42,42 % ; Adversaires (premier = 27 matchs ≠ 101) et Circuits : « Saison 3 » sur les 3 onglets |
| CT-15.23 | Classements : non-régression | ✅ OK | 01:17.013 | Menu : Saison 1 à Saison 4 + Tout l'historique ; Saison 2 + Minimum 5 : 19 joueurs, tous avec Joué ≥ 6 (aucun < 5) ; retour au minimum 1 : joueurs < 5 réapparaissent. Note : le curseur démarre à 1 (pas 0) |
| CT-16.1 | Onglets Joueurs / Équipes | ✅ OK | 00:30.110 | Registre : onglets « Joueurs » / « Equipes » présents ; Équipes : champ « Rechercher une équipe… » vide après « lar » côté joueurs ; « Dash » → Dash Team ; retour Joueurs : champ toujours « lar » |
| CT-16.2 | Recherche de joueurs : seuil et résultats | ✅ OK | 01:36.962 | « la » à 3 s : aucune ligne de résultat ; « lar » à 10 s : résultats (3dollarwater, 3litetylarYT, Aguilar…) ; 2 défilements : nouvelles lignes jusqu'à fin de liste (plafond 2 pages), aucun pseudo répété hors chevauchement des dumps. « Larii » n'apparaît pas dans les résultats (liste alphabétique plafonnée), contrairement à l'exemple du cahier |
| CT-16.3 | Recherche de joueurs : aucun résultat | ✅ OK | 00:33.409 | « zzzqxwv » : ProgressBar présent au 1er dump, plus de ProgressBar à 15 s, message « Aucun résultat » affiché (le message était déjà là au 1er dump, ~2 s après la saisie) ; pas d'écran vide ni de spinner infini (constat KO du 20/12 corrigé) |
| CT-16.4 | Recherche de joueurs : hors-ligne | ✅ OK | 01:19.222 | Avion on, « lar » : « Erreur réseau, réessaie » à 15 s, plus de ProgressBar, pidof non vide (constat KO du 20/12 corrigé) ; ProgressBar non observé à t0 (échec quasi immédiat, dump ≥ 1 s) ; avion off : 1er retypage à +6 s encore en erreur (réseau pas encore revenu), 2e essai : résultats (3dollarwater…) = reprise normale |
| CT-16.5 | Profil d'un joueur hors équipe | ⛔ Bloqué | — | exige un compte C-Admin réel, un compte C-Membre et une écriture/suppression REST (/newAllies) : console / import REST indisponibles |
| CT-16.6 | Profil d'un joueur : champs MKCentral manquants | ✅ OK | 00:40.468 | Partiel, à confirmer par un humain : mattias08 (sans avatar MKCentral) : initiale « M » sur disque vert, pays BE, équipe, dates, aucun « null », pidof non vide ; étape 2 (joueur sans pays ni équipe) non jouée : aucun profil de ce type repéré dans les résultats. Pas de capture conservée (barre d'état avec notifications de l'appareil) |
| CT-16.7 | Recherche d'équipes : nom, tag, locale | ✅ OK | 00:28.098 | « dash » = « DASH » : Dash Attack Cancel Up Smash (DACUS) + Dash Team (tag Dash) ; tag « dash »/« DASH » = même résultat ; avion on « butiteam » : Butiteam (BT) trouvée sans réseau ; réseau rétabli. Règle ≥ 6 joueurs non vérifiable depuis l'UI |
| CT-16.8 | Profil d'équipe (Annuaire) | ❌ KO | 00:55.144 | Proposé ko (à confirmer par un humain) : fiche « Profil équipe » OK (Dash Team, tag DASH, 11 membres, logo, joueurs, rôles) ; appui sur « blubi » → « Profil joueur » ; retour1 = fiche équipe ✓ ; retour2 = liste « Equipes » filtrée (Dash Attack Cancel Up Smash, Dash Team) mais champ affichant le placeholder « Rechercher une équipe… » au lieu de « dash » ; retour3 : sortie du Registre vers l'Accueil ✓. Capture non conservée (barre d'état de l'appareil) |
| CT-16.9 | Recherche de joueurs : dernier terme gagnant | ✅ OK | 00:30.854 | Registre : « mar » puis « io » sans attendre → champ « mario », 15 s : 100 % des lignes contiennent « mario » (3T mario, 8Bit Simomario, Adexmario…), aucune ligne « Marss »/« Mark » ; bottomsheet « Ajouter un ally » (Larii leader) : idem. Note : « Dmario » apparaît 2 fois (probablement 2 comptes distincts) |
| CT-16.10 | Recherche : debounce et seuil de 3 caractères | ⛔ Bloqué | — | non joué : comptage des requêtes MKCentral impossible (logcat muet sur le HTTP, proxy hôte requis, § 0.1) ; à confirmer par un humain |
| CT-16.11 | Fiche équipe : alliés déjà présents exclus | ✅ OK | 04:01.884 | Branche 345 (2853c77). Matrice 5052 Guyal (Harmonia, 10 alliés dont Hope et mattias08). Recherche « Hope » (pages 1 et 2 défilées) : aucune ligne « Hope » ; seuls des pseudos voisins (hope minuscule JP, HopeForYou, hopegon…). Recherche « mattias » : mattias08 absent, « Mattias » (AT) présent. Nuance : la ligne « hope » (minuscule, JP) est supposée être un autre joueur (id non visible dans le dump). |
| CT-16.12 | Annuaire : la recherche joueurs ne vide pas Équipes | ✅ OK | 01:22.001 | Après « lar » (10 s) côté Joueurs, onglet Equipes : champ vide (« Rechercher une équipe… »), liste complète alphabétique non filtrée (17 manieren…, 25 Points, Acabados team… ; Butiteam et Hades vus en défilant, Dash Team non revu au défilement) |
| CT-16.13 | Recherche de joueurs : temps de réponse | ✅ OK | 00:21.263 | Registre Joueurs « mar » : résultats présents au 1er relevé, ≈ 6 s après la saisie (t1−t0 ≤ 10 s, dump compris) ; ProgressBar non observé (trop bref) ; pas d'ANR. Étape 3 (ajout d'allié en C-Admin) non rejouée : même recherche testée en C-Leader dans CT-16.9 (résultats en < 15 s) |
| CT-17.1 | Onglet Joueur : carte et informations | ✅ OK | 00:54.862 | Profil › Joueur (Larii) : pseudo « Larii », « PROFIL MKCENTRAL », libellés Équipe (Harmonia, tag HR), Membre depuis, Code ami, Discord, Inscription, Rôle = Leader, drapeau FR. Photo/pastille/bio non jugées (aucune capture conservée : barre d'état de l'appareil). À confirmer par un humain |
| CT-17.2 | Champs absents | ✅ OK | 01:58.041 | Matrice Hope 16304 : initiale « H », FR, Leader, équipe Silent Whisper, DISCORD affiché « @ » (valeur vide : libellé non masqué, petit défaut) ; matrice mattias08 54894 : « M », BE, Membre, Discord @mattias0119 ; aucun « null », pidof non vide. Initiales/zones à confirmer par un humain (aucune capture conservée) |
| CT-17.3 | Version et dernière synchronisation | ✅ OK | 03:18.890 | versionName=4.1.1 (dumpsys) ; pied de page « Stats MKWorld · v4.1.1 » ; « Dernière mise à jour » 17:40 avant, 17:55 après « Rafraîchir les données » (postérieure) |
| CT-17.4 | Onglet Équipe : carte et informations | ✅ OK | 01:50.665 | Carte équipe : « ÉQUIPE MKCENTRAL », Harmonia, tag HR, Créée le 17 juin 2020 ; compteurs Membres 17 / Alliés 10 = 17 lignes Membres comptées (AFtt11, Aiko, Arthug, Avend, Chris, Guyal, Larii, Leviossah, Louloutre, Marss, Nosta, nsdive, Royal45, Spara, Symen, Vava, Zρh) et 10 lignes Alliés. Logo/bio non jugés (aucune capture conservée). À confirmer par un humain |
| CT-17.5 | Membres : groupés par roster, rôles réels | ✅ OK | 02:16.601 | Matrice 28695 (équipe Leaf, 28 membres) : Membres groupés en LEAF BLADE (Gohna, key, Phenix, Tøopa = 4), LEAF BLOOM (12 dont Fraude ADMIN, Kuru LEADER), LEAF RISE (12 dont Sheidow LEADER) ; appui sur Fraude → « Profil joueur » ADMIN. Écart : le cahier annonce 11 joueurs dans le roster 4217 (BLOOM : 12 comptés, compteur Membres = 28 au lieu de 27). Pastilles à confirmer par un humain |
| CT-17.6 | Alliés : liste vide | ⛔ Bloqué | — | DELETE puis réimport de /newAllies/3240 (REST) + sessions Hope/mattias08 réelles |
| CT-17.7 | Ajouter un allié : nominal et échec | ⛔ Bloqué | — | ajout d'allié réel (écriture sur 874) puis DELETE REST de /newAllies/874/12374 + mode avion : aucun nettoyage possible sans REST |
| CT-17.8 | Ajouter un allié déjà membre ou déjà allié | ✅ OK | 03:18.739 | Branche 345 (2853c77). Matrice 5052 Guyal (Harmonia). Sheet « Ajouter un ally » : « Hope » (allié) → aucune ligne « Hope » (seulement BenchoPE, hope JP, HopeForYou…) ; « Guyal » (membre) → aucun résultat. Registre : fiche Hope (FR, id 16304) « Ce joueur est un ally de l'équipe », pas de bouton « Ajouter en tant qu'ally » ; fiche Guyal : pas de bouton. Rôle fiche Guyal = Leader (MKCentral). |
| CT-17.9 | Ajout d'allié : pas de réécriture parasite | ⛔ Bloqué | — | ETag REST (curl) et console Firebase › Usage requis |
| CT-17.10 | Ajouts successifs | ⛔ Bloqué | — | ajouts d'alliés sur 874 + GET shallow / DELETE REST requis |
| CT-17.11 | Ajout d'allié : deux points d'entrée, même comportement | ⛔ Bloqué | — | créations/suppressions d'allié + GET/DELETE REST requis |
| CT-17.12 | Changer le rôle : droits | ❌ KO | 13:41.160 | Larii (session réelle) : fiche Aiko (Membre) → « Basculer en tant qu'admin » ✓ ; Marss (Leader) → aucun ✓ ; Guyal (rôle RTDB Admin) → AUCUN bouton « Basculer en tant que membre » car l'app l'affiche « Leader » (Guyal/Nosta aussi Leaders MKCentral : le code force Leader si rolePlayer.leader/manager) ✗ vs attendu . Matrice Guyal (5052) : Aiko, Nosta, Larii → aucun bouton ✓. Matrice AFtt11 : fiche Aiko non jugée (navigation instable) : à rejouer. Les droits en matrice dépendent du rôle RTDB simulé (pas d'auth réelle) |
| CT-17.13 | Matrice des droits par rôle | ✅ OK | 13:41.188 | Leader (Larii réel) : « Nouvelle war » (Wars), « Ajouter un ally », « Ajouter en tant qu'ally » (Gohna), « Basculer… » (Aiko), « Démarrer une nouvelle saison » tous présents ✓ ; Admin (matrice Guyal 5052) : « Nouvelle war », « Ajouter un ally », « Ajouter en tant qu'ally » présents, « Démarrer une nouvelle saison » et « Basculer… » absents ✓ ; Membre (matrice AFtt11 71991) : « Nouvelle war », « Ajouter un ally », « Démarrer une nouvelle saison » absents ✓ ; fiches Aiko/Gohna en Membre non vérifiées de façon concluante (navigation). À confirmer, droits simulés par matrice |
| CT-17.14 | Manager MKCentral = Leader | ⏭ Non exécuté | — | exige un compte manager MKCentral réel non leader et l'OAuth Discord, non simulables (§ 0.7) |
| CT-17.15 | Bascule de rôle : avatar conservé | ⛔ Bloqué | — | bascule de rôle sur T-Dédiée + GET /users/3240 et réimport REST requis |
| CT-17.16 | Libellés et couleurs des rôles | ✅ OK | 00:18.542 | Membres : Larii = LEADER (or), Marss = LEADER (or), Guyal = ADMIN (bleu), Aiko/AFtt11/Chris… = MEMBRE (blanc) ; Alliés : Hope = ALLY (blanc) ; couleurs vues sur capture (non conservée). À confirmer par un humain |
| CT-17.17 | Valeurs persistées inchangées  🔥🧰 | ⛔ Bloqué | — | GET /users/874, /wars/3931 et DELETE /newAllies REST requis |
| CT-17.18 | Absence de littéraux en code  🧰 | ❌ KO | 00:14.975 | grep 1 : « -1 » = const ALLY_ROSTER_ID (PlayerEntityExtension.kt:6, définition unique) ✓ ; « 123456789 » littéral unique (FetchUseCase.kt:241) ✓. grep 2 : 12 occurrences de ?.id/teamID.toString() hors définition, dont des comparaisons d'identifiants pouvant produire la chaîne « null » : PlayerProfileViewModel.kt:136/143/145 (team?.id.toString()), CurrentWarActionsViewModel.kt:86-87 (war?.id.toString() comparé à currentWar), PlayerProfileScreen.kt:260 ; RootScreen.kt:622/667/686/708 = clés Compose (sans risque Firebase). À trier par un humain |
| CT-17.19 | Multi-roster : prise en compte au redémarrage | ✅ OK | 02:17.595 | Matrice 28695 (Multi-roster initialement activé) : on = 440 wars (Tout l'historique) ; désactivation + force-stop/relance : 224 wars (off) ; persistance : interrupteur toujours false après nouvelle relance ; réactivation + relance : 440 wars, interrupteur true (état initial rétabli). La matrice reste active après relance. Ordre inversé par rapport au cahier (état initial on) |
| CT-17.20 | Multi-roster : popup à l'activation et à la désactivation | ✅ OK | 00:46.114 | Matrice 28695, Multi-roster initialement activé : appui ligne → popup « Multi-roster » + « Un redémarrage de l'application est nécessaire pour prendre en compte ce paramètre. » ; OK → interrupteur false ; 2e appui → même popup ; OK → true. Interrupteur initial déjà actif (cahier suppose éteint) : ordre désactivation puis activation, mêmes popups |
| CT-17.21 | Multi-roster : ligne et interrupteur | ✅ OK | 00:22.019 | Appui sur la ligne puis sur l'interrupteur : une seule popup « Multi-roster » à chaque fois ; état bascule identiquement (true→false→…→true, état initial rétabli) |
| CT-17.22 | Multi-roster : fermeture et traductions | ✅ OK | 01:40.528 | OK → popup fermée ; tap extérieur (20,200) → fermée ; changement d'onglet et retour : aucune popup ; EN : « Multi-roster » + « The app must be restarted for this setting to take effect. » ; locale remise en fr ; interrupteur final true (état initial) |
| CT-18.1 | Saisons : hors-ligne, rien n'est écrasé | ✅ OK | 01:17.394 | seasons/3240 identique avant/après (cmp), menu Saison 1-4 + Tout l'historique identique m1=m2 |
| CT-18.2 | Équipe sans nœud `seasons/` | ⛔ Bloqué | — | écritures sur seasons/3240 (T-Dédiée) + GET/DELETE/réimport REST requis : outil d'import REST absent |
| CT-18.3 | Plus d'outil « seed saisons » | ✅ OK | 00:19.381 | Debug / Matrice (Larii) : entrées = Créer une war de test, Mettre à jour les tags / données LariisBot / transferts, Migrer les adversaires, Diagnostiquer…, Migrer les wars officielles, Test MKWR, Test notif, Entrer dans la matrice : aucune entrée « seed » ; grep seedInitialSeasons app/src : 0 ligne |
| CT-18.4 | Nouvelle saison : bouton selon le rôle | ✅ OK | 00:19.408 | Membre AFtt11 (matrice) : pas de « Démarrer une nouvelle saison » ; Admin Guyal (matrice) : absent ; Leader Larii (réel) : bouton « Démarrer une nouvelle saison » présent ✓ (observé lors de CT-17.13 ; droits des sessions Membre/Admin simulés par matrice) |
| CT-18.5 | Nouvelle saison : confirmation et annulation | ⛔ Bloqué | — | écritures sur seasons/3240 (T-Dédiée) + GET/DELETE/réimport REST requis : outil d'import REST absent |
| CT-18.6 | Nouvelle saison sur équipe avec saisons | ⛔ Bloqué | — | écritures sur seasons/3240 (T-Dédiée) + GET/DELETE/réimport REST requis : outil d'import REST absent |
| CT-18.7 | Nouvelle saison sur équipe sans saison | ⛔ Bloqué | — | écritures sur seasons/3240 (T-Dédiée) + GET/DELETE/réimport REST requis : outil d'import REST absent |
| CT-18.8 | Première war : la saison 1 démarre automatiquement | ⛔ Bloqué | — | écritures sur seasons/3240 (T-Dédiée) + GET/DELETE/réimport REST requis : outil d'import REST absent |
| CT-18.9 | Nouvelle saison indisponible pendant une war en cours | ⛔ Bloqué | — | écritures sur seasons/3240 (T-Dédiée) + GET/DELETE/réimport REST requis : outil d'import REST absent ; mode avion + war de test (W-EnCours) |
| CT-18.10 | War validée le jour de création de saison | ⛔ Bloqué | — | écritures sur seasons/3240 (T-Dédiée) + GET/DELETE/réimport REST requis : outil d'import REST absent ; mode avion + war de test (W-EnCours) |
| CT-18.11 | Nouvelle saison hors-ligne | ⛔ Bloqué | — | écritures sur seasons/3240 (T-Dédiée) + GET/DELETE/réimport REST requis : outil d'import REST absent ; mode avion + war de test (W-EnCours) |
| CT-18.12 | Lecture `seasons/` en échec ≠ écrasement  🔥 | ✅ OK | 00:38.163 | règle seasons/3240 .read=false : dialogue fermé, écran Équipe, toast « Impossible de démarrer une nouvelle saison : lecture ou écriture des saiso… » visible ; seasons/3240 identique avant/après (cmp) ; menu Saison 1-4 sans Saison 5 ; règles restaurées. Un 1er essai sans règle effective (erreur de script) a écrit la saison 5 : réimport --team 3240 + rafraîchissement. |
| CT-18.13 | Écriture refusée par les règles  🔥 | ✅ OK | 00:38.648 | règle seasons/3240 .write=false : toast d'erreur visible, menu Saison 1-4 sans Saison 5, seasons/3240 identique avant/après (cmp, 4 saisons) ; règles restaurées |
| CT-18.14 | Parcours nominal inchangé | ⛔ Bloqué | — | écritures sur seasons/3240 (T-Dédiée) + GET/DELETE/réimport REST requis : outil d'import REST absent ; mode avion + war de test (W-EnCours) |
| CT-19.1 | Barre du bas : les cinq pôles | ✅ OK | 01:43.489 | Chaque appui sélectionne le bon pôle (nœud selected=true, un seul) avec contenu propre : Accueil « MOMENTUM », Wars « 440 wars », Statistiques « Individuelles », Classements « Joueurs », Profil « Rafraîchir les données » |
| CT-19.2 | Mémoire de position par pôle | ✅ OK | 01:16.502 | La barre du bas est masquée sur les écrans de détail (détail de war, Course 1) : le pôle ne peut donc pas être quitté depuis « Course 1 » comme décrit au cahier. Variante jouée : liste Wars défilée (07/12/2026 en tête) → Statistiques → Wars : même position (dumps identiques). Détail de war + course : retour par BACK. Cahier à ajuster (étape 1-3) ; à confirmer par un humain |
| CT-19.3 | Bouton retour depuis un pôle ≠ Accueil | ✅ OK | 00:12.915 | Statistiques → BACK : Accueil sélectionné, « MOMENTUM » affiché ; 2e BACK : mCurrentFocus = launcher (NexusLauncherActivity), app fermée |
| CT-19.4 | Flèche ← des écrans de détail | ✅ OK | 02:44.434 | 5 écrans sur 6 : détail de war, détail de course (Course 1), fiche circuit « Île Choco 1 », fiche adversaire « Dash Team », fiche joueur « Larii » : flèche ← (desc « Retour ») et KEYCODE_BACK ramènent exactement à l'écran précédent (dumps identiques). Fiche tournoi de la war n° 433 non jouée |
| CT-19.5 | Retour prédictif (Android 14+) | ✅ OK | 00:46.945 | Pixel API 34+ navigation par gestes : détail de war ; geste amorcé (x 2→350) puis annulé : même écran (dump identique) ; geste terminé (→700) : retour à la liste Wars (« 440 wars ») |
| CT-19.6 | Loupe Annuaire : Accueil et Classements uniquement | ❌ KO | 01:13.534 | Loupe « Rechercher » : présente sur Accueil (ouvre « Registre », retour = même dump) ; absente sur Wars, Statistiques, Profil ✓ ; ABSENTE aussi sur Classements ✗ (attendu : présente, ouvre le Registre ; l'entête n'a que le sélecteur de saison) |
| CT-19.7 | Mise en arrière-plan prolongée | ✅ OK | 10:21.881 | apres = avant (détail de war inchangé après 10 min en arrière-plan) ; FATAL EXCEPTION 0 ; variante process tué : l'app revient sur le détail de war restauré (pas sur l'Accueil/Momentum attendu), sans splash persistant ni crash ; war n°129 non localisée, une autre war ouverte. À confirmer par un humain |
| CT-19.8 | Filtre de saison propagé aux écrans enfants | ✅ OK | 01:56.185 | Saison 2 choisie dans Classements : fiche Larii « Saison 2 », winrate 52,48 % ✓ ; fiche Dash Team : valeurs saison 2 (24 confrontations, dernier 09/05/2026 ≠ 77 en historique) mais aucun libellé « Saison 2 » dans la fiche (adversaire et circuit n'affichent pas la saison) ; Stats › Résultats → : « Wars de Larii · 101 » + « Saison 2 » ✓ ; Wars › Voir par période : bornes 19/10/2026 – 23/12/2026 (saison 4 en cours) ✓ |
| CT-19.9 | Filtre Amicaux / Officiels : dernière case verrouillée | ✅ OK | 01:58.479 | Accueil, Wars, Statistiques, Classements : décocher « Amicaux » → seul « Officiels » reste coché ; tenter de décocher « Officiels » → inchangé (dernière case verrouillée), contenu présent (Wars : 80 wars officielles) ; état restauré. « Voir par période » : cases présentes (✓✓), verrouillage non rejoué sur cet écran |
| CT-19.10 | Filtre Amicaux / Officiels : non mémorisé, mais hérité | ❌ KO | 01:37.172 | Classements › Joueurs, « Officiels » décoché : Larii 45,34 % (≠ 47,84 %) ✓ ; fiche Larii : filtre hérité (« Amicaux » seul coché, 45,34 %) ✓ ; ✗ après Wars puis retour sur Classements (et après Accueil) : le filtre reste « Amicaux » seul (une seule coche) au lieu des deux cases cochées : le filtre persiste entre les pôles (non réinitialisé). À valider par un humain : comportement voulu ou cahier à ajuster |
| CT-19.11 | Tout décoché / tout filtré | ❌ KO | 01:41.411 | Matrice 62790 (iKamZ, équipe Vp0), Saison 1 vide, « Officiels » seul : pidof non vide, 0 FATAL EXCEPTION, jamais d'écran blanc ; message d'état vide présent sur Accueil (« Ton équipe n'a pas encore enregistré de résultats sur cette application ») ✗ absent sur Wars (« 0 wars » seul, onglets Tous/Victoires/Nuls/Défaites), Statistiques (« Performances · 0 wars », 0 %, tuiles « - ») et Classements (liste vide sans « Aucun résultat »). Écran de saison/filtres du curseur Minimum max non rejoué |
| CT-19.12 | Double lancement et reprise rapide | ✅ OK | 00:38.073 | 10 relances monkey : 0 FATAL EXCEPTION, 1 seul process, pas de Récupération en double ; reprise à chaud sur l'écran Debug (état conservé), Accueil montre « En direct · 12 joueurs » et « MOMENTUM » |
| CT-20.1 | Langue FR / EN | ❌ KO | 06:57.812 | EN : 182 textes distincts relevés sur Accueil, Wars, Stats (Indiv./Équipe), Classements (3 onglets), Registre (2 onglets), Profil : aucun « ??? », pluriel correct (« 1-win streak ») ; ✗ les 4 content-desc de la barre du bas restent en FR en anglais (« Accueil », « Statistiques », « Classements », « Profil »; « Wars » identique) : libellés d'accessibilité non traduits. Retour fr : « MOMENTUM » affiché (la série de 3 victoires n'a pas été relevée) |
| CT-20.2 | Autre langue système (ex. DE/ES) | ✅ OK | 01:17.896 | --locales de (après force-stop + relance) : Accueil = « Home », Wars « View by period », « Statistics », « Rankings », « Profile », « Players / Opponents / Tracks » (libellés EN par défaut) ; es : Accueil en EN ; aucune clé brute ; pidof non vide ; retour fr (MOMENTUM) |
| CT-20.3 | Mode sombre / clair | ✅ OK | 01:40.463 | night no puis night yes (restauré à yes) sur Accueil, Wars, Stats, Classements, Profil : 157 textes distincts identiques entre les deux thèmes, aucun écran vide, pidof non vide ; la capture « jour » (Classements) est lisible et visuellement identique au thème sombre (l'app semble ne pas suivre le thème système). Contrastes à confirmer par un humain (captures non conservées : barre d'état) |
| CT-20.4 | Petits écrans et tablettes | ✅ OK | 02:54.360 | 720x1280 d280 puis 1600x2560 d320 (écran 2560x1600 en rendu) sur Accueil, Wars, Statistiques, Classements, Profil : 0 nœud cliquable hors écran ni sur la barre du bas (tolérance 60 px : zone tactile de la barre déborde de sa hauteur visible) ; size/density réinitialisés. Écrans de war en cours / Démarrer la war non parcourus ; lisibilité des grilles à confirmer par un humain (captures non conservées : barre d'état) |
| CT-20.5 | Zones tactiles | ✅ OK | 00:41.151 | Partiel (densité 420) : Stats (boutons ⓘ), Accueil/Wars/Classements (cases Amicaux/Officiels) : 0 nœud cliquable < 48 dp. Accueil : 2 autres nœuds cliquables < 48 dp (69x44 dp en (856,1923) ; 379x34 dp en (42,2039)), hors ⓘ/cases, à identifier. Boutons « − » / « + » d'éclairs NON vérifiés : « Créer une war de test » non joué (écriture war hors équipe dédiée 3240). À confirmer par un humain |
| CT-20.6 | Mode plein écran / encoche / barre de gestes | ✅ OK | 04:50.147 | Overlay encoche « tall » activé (navbar gestural déjà actif nativement) : barre d'état h=136 px ; sur Accueil, Wars, Stats, Classements, Profil le texte le plus haut est à y=168-172 (> 136) et le bas du dernier cliquable (onglet barre du bas) à 2337 avant la zone de geste ; overlay « tall » désactivé ensuite (gestural laissé : état d'origine). Rendu edge-to-edge à confirmer par un humain (captures non conservées) |
| CT-20.7 | Images : logos d'équipes et avatars | ✅ OK | 02:49.664 | À confirmer par un humain (verdict visuel sur captures). pm clear + session Larii restaurée (recette_session.py) puis matrice 16304 Hope (effectuée avant le mode avion : onMatrix exige le réseau, CT-4.12) ; mode avion on : Accueil, Classements › Joueurs et Adversaires, Profil › Équipe › Membres : aucun « null » dans les dumps, pseudos présents avec initiales de repli (aucune image cassée sur CT-20.7-classJoueurs.png), pidof non vide ; réseau rétabli + 15 s : recapture CT-20.7-retour-reseau.png. Écart : session réelle = Larii, Hope incarné par la matrice (avatars non téléchargés hors-ligne car cache vierge après pm clear non garanti). |
| CT-20.8 | Animation Lottie : `onDismiss` une seule fois | ➖ N/A | — | non atteignable depuis l'UI : aucun appelant n'utilise `iterations = 1` avec `onDismiss` (composant couvert par la revue de code) |
| CT-20.9 | `MKText` : taille retrouvée | ✅ OK | 01:29.742 | Accueil › Équipe : « 52,38 % » h=78 px (largeur 219) en saison 4 au départ ; après Saison 1 → Tout l'historique → Saison 4 : h=78 (identique, h4 = h0) ; Wars : cellule « vs Dash Team / 17/12/2026 » 234x50 / 152x39 avant et après défilement rapide aller-retour (c1 = c0) |
| CT-21.1 | Réseau instable (coupe / reprend) | ⛔ Bloqué | — | relevé RTDB currentWars/3931 (GET REST / Console) impossible, saisie réseau instable non vérifiable côté serveur |
| CT-21.2 | Wi-Fi sans accès Internet (portail captif) | ⛔ Bloqué | — | exige adb root (iptables) et GET REST currentWars : appareil retail non rootable, accès Console absent |
| CT-21.3 | Espace de stockage presque plein | ⛔ Bloqué | — | exige adb root (appareil de recette retail non rootable) pour iptables / horloge / remplissage de /data |
| CT-21.4 | Heure du téléphone erronée | ⛔ Bloqué | — | exige adb root (appareil de recette retail non rootable) pour iptables / horloge / remplissage de /data |
| CT-21.5 | Changement de fuseau / heure d'été | ⛔ Bloqué | — | exige adb root (appareil de recette retail non rootable) pour iptables / horloge / remplissage de /data |
| CT-21.6 | Gros historique | ✅ OK | 01:10.577 | ANR : 0 ; Wars (109 wars saison 4, 5 swipes) : 368 frames, 27 janky (7,34 %) ; Stats+Classements, 3 changements de saison : 486 frames, 46 janky (9,47 %) ; PSS 235 293 Ko avant, 228 798 Ko après (pas de croissance) ; aucun écran figé. Fluidité à trancher par un humain |
| CT-21.7 | Avatars et logos hors-ligne : placeholders | ✅ OK | 01:27.984 | mode avion : Accueil/Wars/Stats/Classements/Profil sans « null », process vivant, réseau rétabli puis Accueil normal. Limites : vidage du cache d'images non effectué (commande run-as en échec), écran de war en cours non parcouru, captures non conservées (données perso) : placeholders visuels à confirmer par un humain |
| CT-22.1 | Joueur au pseudo exotique | ⛔ Bloqué | — | exige PUT REST sur /newAllies/3240 (import REST / Console absent) |
| CT-22.2 | Deux joueurs de même pseudo | ⛔ Bloqué | — | exige PUT REST sur /newAllies/3240 (import REST / Console absent) |
| CT-22.3 | Score exactement aux bornes | ✅ OK | 15:39.391 | max : 732 – 252, +480, V (12/12 maps) ; min : 252 – 732, -480, D (0/12) ; scores affichés en entier, aucun dépassement. Wars créées avec Aiko/Arthug/Chris/Guyal/Larii/Marss, amicales (écrit /wars/3931, à réimporter) |
| CT-23.1 | Auth anonyme activée  🔥 | ✅ OK | 00:01.606 | rtdb.py auth ct23-1 (branche 334) : OK signUp (idToken/localId non vides), OK lookup anonyme, OK compte supprimé, VERDICT OK |
| CT-23.2 | Règles RTDB `auth != null`  🔥 | ✅ OK | 00:02.374 | rtdb.py auth ct23-2 (branche 334, commit 5bbb931, script tel quel sans contournement) : signUp OK, anonyme GET/PUT = 401, authentifié shallow 200 / PUT 200 / GET = 1, règles racine auth != null (virgules finales tolérées), debug/ct232 absent, compte supprimé, VERDICT OK |
| CT-23.3 | Parcours complet sur build release | ⏭ Non exécuté | — | nécessite un build release signé (clé de signature) fourni par l'humain, et une connexion  |
| CT-24.1 | Premier lancement → première war validée | ⛔ Bloqué | — | exige une installation neuve + connexion Discord OAuth2 interactive (compte C-Admin) |
| CT-24.2 | Même war vue sur deux appareils en direct | ⛔ Bloqué | — | 2ᵉ appareil (A2) non fourni |
| CT-24.3 | War 12 courses avec pénalité, remplacement et éclairs | ✅ OK | 12:19.738 | 4 courses avec 1 éclair chacune, remplacement Vava→Chris, pénalité -15 appliquée à chaque camp (deux validations séparées), 8 courses, validation : détail 489 (-15) – 465 (-15), +24, 4 shocks, tab joueurs « CHRIS (8) » et « VAVA (4) », somme des points 504 = brut : pénalité déduite une seule fois, cohérent partout dans l'app. Le tab PDF (génération classique) n'a pu être relu (aucun fichier lisible produit côté appareil) : le KO du 20/12 portait sur le tab → à confirmer par un humain. Écrit /wars/3931 (à réimporter) |
| CT-24.4 | Annulation d'une war en cours | ✅ OK | 01:10.919 | war de test (3 courses) annulée via Plus d'actions › Annuler la war › Supprimer : bannière « En direct » disparue, Wars 440 / winrate 47,84 % / score moyen 86 inchangés, bouton « Nouvelle war » réapparu ; démarrage d'une seconde war non rejoué |
| CT-24.5 | Déconnexion puis reconnexion complète | ⛔ Bloqué | — | exige déconnexion puis reconnexion Discord OAuth2 interactive |
| CT-24.6 | Fin de saison : nouvelle saison puis consultation | ✅ OK | 12:16.756 | Baseline : 4 saisons. Démarrer une nouvelle saison (confirmation) : menu Saison 1–5, Saison 5 sélectionnée par défaut, 0 wars et stats Équipe/Individuelles à 0-0-0 ; war de 12 courses créée et validée le jour même : rattachée à la Saison 4 (S4 105 → 107 avec la war de CT-24.3, S5 reste à 0), conforme à la règle « war du jour de la création = saison qui vient de se terminer » ; la clause « war créée rattachée à la nouvelle saison » (lendemain) non vérifiable le jour même (horloge appareil). Écrit /seasons et /wars/3931 (à réimporter) |
| CT-24.7 | War 12 joueurs complète vs ATTENDUS.md | ✅ OK | 08:06.667 | 12 courses 1,3,5,8,10,12 : 504-480 (+24) ; war en tête de l'historique (23/12, 441 wars, 12/12 maps) ; Équipe S4 : 106 wars, 56-0-50, 52,83 %, score moyen +24 (504) conformes. Validation sans boîte de confirmation. Écrit /wars/3931 sur la base de test (à réimporter) |
| CT-24.8 | Reprise d'une war après kill de l'app | ✅ OK | 09:04.627 | 4 courses saisies, force-stop, relance : Accueil avec « En direct » et score 168-160 (4 courses) ; bannière → course 5 ajoutée (5 courses, sans doublon) ; war validée à 12 courses (504-480) dans l'historique (109 wars). Session Larii (Leader) au lieu de C-Admin ; écrit /wars/3931 (à réimporter) |
| CT-24.9 | Édition d'une course validée | ❌ KO | 00:43.819 | détail de course d'une war validée en lecture seule : aucun bouton « Éditer la course » (positions/éclairs non modifiables) ; conforme à FUNCTIONAL.md l.220 (édition seulement avant validation) mais contraire à l'étape du cahier : cas à réviser |
| CT-24.10 | Clôture de saison puis cohérence des stats | ❌ KO | 13:08.500 | Matrice Hope (3240) : baseline 4 saisons (S4 102 wars 49-1-52, hist. 430) ; après « Démarrer la saison » : menu Saison 1–5, S5 par défaut, S5 0 wars (stats à 0), hist. 430 inchangé, S4 inchangée ; MAIS la war de 12 courses (504-480) créée et validée le jour même est rattachée à la Saison 4 (S4 103 wars 50-1-52, S5 reste 0, hist. 431) alors que l'attendu la place en Saison 5 uniquement. Cohérent avec la règle « war du jour de la création de saison = saison qui vient de se terminer » (CT-24.6) : cas à réviser (attendu ou horloge). Champ end de S4 non lu (RTDB). Écrit /seasons et /wars/4031 (à réimporter) |
| CT-24.11 | Synchro multi-appareils : saisie croisée | ⛔ Bloqué | — | 2ᵉ appareil (A2) non fourni |
| CT-24.12 | Hors-ligne puis retour réseau : saisie conservée et synchronisée | ⛔ Bloqué | — | 2ᵉ appareil / lecture REST currentWars absents pour constater la synchro distante |
| CT-25.1 | Joueur remplacé : stats war vs circuit | ✅ OK | 01:50.832 | Indirect : wars remplacées (ex. 04/09/2025, tab LARII (4)) hors des wars entières de Larii (393 vs 401 avec ≥1 course) et ses courses comptées côté circuit (rCI1 : 350 courses joueur, cohérent avec ATTENDUS) ; fiche Adversaire non détaillée |
| CT-25.2 | Aucune course non courue comptée | ✅ OK | 00:00.028 | rCI1 vue Joueur : 350 courses courues par Larii (382 en vue équipe) : seules les courses réellement courues sont comptées |
| CT-25.3 | Position moyenne fiche Circuit (joueur) | ✅ OK | 00:00.028 | Positions moyennes affichées décimales et non nulles (ex. rCI1 joueur 6,6) ; cas précis 1 et 2 → 1,5 non reproduit (jeu importé) |
| CT-25.4 | Joueur remplacé : moyenne sur manches courues | ✅ OK | 00:00.030 | Indirect : rCI1 joueur 350 courses courues sur 382 (pas de dilution par les manches non courues), position moy. 6,6 cohérente avec le tableau de positions (somme 350) |
| CT-25.5 | Fiche Circuit vue équipe : position décimale | ✅ OK | 00:00.027 | Fiche Circuit vue Équipe : position moyenne décimale (rCI1 6,6 hist., 6,5 S4) |
| CT-25.6 | Pilotes (Circuit et Adversaire) : tri sur position | ✅ OK | 00:00.027 | Pilotes rCI1 : Top 3 Guyal 5 / Vava 5,4 / Aiko 5,8, Flop 3 8,5 / 7,1 / 7 ; adversaire Butiteam : Top 3 5,6 / 5,8 / 5,9, Flop 3 7,6 / 7,5 / 7 : décimales, tri sur position affichée, même logique |
| CT-25.7 | Jeu importé : volumes et saisons | ✅ OK | 01:13.973 | Titres : hist. 440, S1 100, S2 120, S3 115, S4 105 ; 4 saisons au menu, S4 par défaut ; libellés de dates des saisons non affichés dans le menu (non vérifiés) |
| CT-25.8 | Bilan d'équipe par saison (Stats › Équipe) | ✅ OK | 05:46.719 | S1 46-1-53 (46 %) ; S2 67-0-53 (55,83) ; S3 49-1-65 (42,61) ; S4 55-0-50 (52,38) ; hist. 217-2-221 (49,32) : conformes |
| CT-25.9 | Score, amplitude, régularité et marges d'équipe | ✅ OK | 00:00.041 | S4 : +24, 391–599 (min -202/max +214), ±53, +112, -74 ; hist. +24, 365–639, ±51, +114, -64 : conformes |
| CT-25.10 | Bilan de Larii (Stats › Individuelles) : wars jouées en entier seulement | ✅ OK | 00:00.000 | S1 92 41-1-50 ; S2 101 53-0-48 ; S3 99 42-1-56 ; S4 101 52-0-49 ; historique 393 188-2-203 (47,84 %) : conformes |
| CT-25.11 | Larii : position moyenne, points par war, éclairs par war | ✅ OK | 00:00.029 | S4 : pts/war 86, pos 6,2 (attendu 6,16 : affichage à 1 décimale), shocks 0,5 (0,47) ; hist. pos 6,2, 86, ±17 ; min–max non affiché sur cet écran. Arrondis d'affichage, non écart |
| CT-25.12 | Contribution de Larii | ❌ KO | 02:51.618 | Ta contribution (hist.) : 17,69 % des points (attendu ≈ 17,14 %, tolérance ±0,1) et 19,33 % des shocks (attendu ≈ 21,53 %) : écart hors tolérance ; même valeurs dans Stats › Équipe › Contributeurs (Larii 17,69 % / 19,33 %) : probable calcul sur toutes les wars (401) et non les wars entières (393) |
| CT-25.13 | Séries (équipe) | ✅ OK | 00:23.820 | Séries par saison conformes : S1 +1/V5/D8 ; S2 -2/V6/D5 ; S3 +1/V4/D6 ; S4 +3/V5/D5 ; hist. +3/V6/D8 ; Accueil (Équipe, hist.) « Série de 3 victoires, record 6 » ; « invaincu depuis » non affiché dans l'UI (non vérifié) ; flamme S4 non revue sur Accueil |
| CT-25.14 | Top 6 / Bot 6 (manches parfaites / ratées) | ✅ OK | 00:00.032 | Top6/Bot6 : hist. 34/12 ; S1 7/2 ; S2 12/5 ; S3 8/3 ; S4 7/2 conformes ; liste datée et parts 100 % non vérifiées |
| CT-25.15 | Manches gagnées et score moyen par manche (équipe) | ✅ OK | 00:00.036 | S2 : 55,9 % maps gagnées, score moy./map +2 ; hist. 52,67 %, +2 : conformes |
| CT-25.16 | Pénalités : points perdus et affichage | ✅ OK | 01:34.857 | Pénalités subies S1 60, S2 60, S3 30, S4 80, hist. 230 ; wars S2 : 26/10/2025 -30 (470-484, brut 500), 14/11/2025 550-409 (brut 560/424, 10 + 15), 10/05/2026 -20 (477-487) : déduction unique du bon camp ; repick vu sur 02/12/2026 (rGV3 ×2), autres non ouverts |
| CT-25.17 | War gagnée en brut mais perdue après pénalité | ✅ OK | 00:00.031 | 10/05/2026 : 477 (497 -20) - 487, net -10, D ; 02/12/2026 : 475 (495 -20) - 489, net -14, D ; somme des points joueurs = brut (497, 495) ; couleur rouge non contrôlée |
| CT-25.18 | Matchs nuls, dont un après pénalité | ✅ OK | 00:30.587 | Filtre Nuls : 2 wars (03/08/2025 492-492 ; 16/10/2026 487-487 après pénalité nous 10), écart 0 ; pastille/écart blancs et nul non compté comme victoire à confirmer sur capture — à confirmer par un humain |
| CT-25.19 | Forme récente : 5 et 10 dernières wars (équipe) | ✅ OK | 01:04.508 | 5 dern. : 3-0-2 60 %, score +15 vs hist., maps 61,67 %, éclairs 2,4 ; 10 dern. : 7-0-3 70 %, +17, 66,67 %, 2,2 : conformes ; flèche winrate (+10,68/+20,68 pt) et absence de couleur des éclairs à confirmer sur capture — à confirmer par un humain |
| CT-25.20 | Classement des adversaires | ❌ KO | 04:12.018 | Tri/valeurs OK pour les 21 premiers (Butiteam 106 51,89 %, Dash Team 65, Hades 45, Brigade Fantôme 26, Singes 20, Talentless 17…) mais : l'adversaire id 3221 s'affiche « WorstGeneration » (attendu Dry Shell, nom MKCentral ?), « Équipe inconnue » (99999) absente du classement (11 adversaires à 1 war au lieu de 12), « Urumyans » (2 wars) présent hors table (7 adversaires à 2 wars au lieu de 6) ; curseur 3 / 6 non vérifié exactement (curseur peu précis au tap) |
| CT-25.21 | Adversaires atypiques | ✅ OK | 00:00.029 | Hades (id 3176) listé à part de Hades 3929 (1 war), 6v6 Squad présent (war 25/08/2025), « Équipe inconnue » avec scores 445-539 dans la liste des wars (03/08/2025). À noter : absente du Classements › Adversaires (cf. CT-25.20) ; war Hades 31/08/2025 non ouverte |
| CT-25.22 | Classement des circuits et seuil des podiums | ✅ OK | 00:40.905 | Plus joués (hist.) rCI1 382, rWSh 348, rGV3 343 ; rGV2 ×1, rMC3 ×1, rGV1 ×2 ; rMC2 absent (jamais joué). Podiums winrate/score (seuil < 3 manches) et DBB non inspectés en détail |
| CT-25.23 | Fiche circuit rCI1 (vue équipe) | ✅ OK | 00:30.802 | rCI1 : joué 382, 51,05 % de manches gagnées (195-16-171), écart de score moyen 0 (41/manche), shocks 82 ; répartition des positions = 2292 = 382 × 6 |
| CT-25.24 | Fiche circuit rCI1 en vue joueur (Larii) | ✅ OK | 00:11.510 | rCI1 vue Joueur (Larii) : joué 350 fois (équipe 382), position moyenne 6,6 (6,58 attendu, arrondi à 1 décimale) |
| CT-25.25 | Classement des joueurs, membres et alliés | ✅ OK | 03:27.560 | Membres (hist.) : Larii 393, Guyal 258, Aiko 238, Vava 228, Marss 220, Nosta 209, Symen 84, Avend 1 ; alliés listés : 10 ; Spara non relevé ; membres à 0 war (AFtt11, Louloutre, Zρh) non listés (minimum 1) ; compte « 401 avec ≥1 course » non affiché |
| CT-25.26 | Larii remplacé en cours de war | ✅ OK | 00:59.973 | War 04/09/2025 (vs Butiteam) : tab « LARII (4) » 48 pts et « SYMEN (8) » 52 pts ; war absente des 393 wars entières de Larii (401 avec ≥1 course) ; l'inclusion des 4 courses dans la fiche circuit déduite du 350/382 de CT-25.24, non isolée |
| CT-25.27 | Larii entrant en cours de war | ✅ OK | 01:26.871 | War 22/12/2025 : tab « LARII (7) » 66 pts (entrant, 7 courses), « MARSS (5) » ; exclue des wars entières (393/401) |
| CT-25.28 | Double remplacement dans une même war | ✅ OK | 00:59.098 | 05/12/2026 vs WorstGeneration : Marss (7), Miku (3), Aiko (2), total 578 = somme des points ; 12/12/2026 : Leviossah (7), Vava (4), Arthug (1), brut 549 ; Kirara/Jacopo non distingués de Miku (un seul entrant à 3 courses affiché) |
| CT-25.29 | Bornes de saison à la minute près | ✅ OK | 01:01.530 | S2 = 120 wars et S3 = 115 ; la war 10/05/2026 (D, -10) est la plus récente de S2 ; 11/05/2026 (D, -96) trouvée en période ; S1+S2+S3+S4 = 440 sans doublon ; période par défaut S4 (19/10/2026) = 105 wars ; dernière S3 / première S4 non scrollées |
| CT-25.30 | Deux wars le même jour (Voir par période) | ✅ OK | 01:19.332 | Période 04/01/2026 : 2 wars ; Joueurs : Guyal 1/2, Leviossah 1/2, Spara 1/2, Vava 2/2, Larii 1/2, citystar 2/2, Aiko 2/2, Nosta 2/2 : conformes (heures non affichées) |
| CT-25.31 | Période à cheval sur deux saisons | ✅ OK | 00:54.504 | Période 10–11/05/2026 : 2 wars (D -96 et D -10), 0-0-2, sans doublon |
| CT-25.32 | Filtres Amicaux / Officiels | ✅ OK | 01:05.094 | Amicaux 360 wars 171-2-187 ; Officiels 80 wars 46-0-34 ; Stats suit le filtre ; ventilation par tournoi non visible dans l'UI (non vérifiée) |
| CT-25.33 | Wars à 6 ou 7 éclairs, un maximum par course | ✅ OK | 05:38.826 | 09/12/2025 19:30 : 6 shocks ; 04/07/2026 : 7 ; 25/11/2026 : 6 (en-tête) ; tuiles : 6 icônes éclair sans compteur ×N sur la war 09/12/2025 (capture, sans compteur ; à confirmer) |
| CT-25.34 | Circuit répété dans une war | ✅ OK | 00:00.071 | War 02/12/2026 (Butiteam, pénalisée) : rGV3 joué 2 fois (courses 6 et 11) ; prise en compte des deux manches dans la fiche circuit non isolée (comptage global rGV3 343 hist.) |
| CT-25.35 | Équipe 2601 : un roster ou les deux (mode matrice + Multi-roster) | ✅ OK | 02:03.762 | 4642 seul (28695, multi-roster off) : 224 wars, 113-1-110 (50,45 %), +16 (500) ; S1 52 / S2 62 / S3 58 / S4 52 ; 4217 seul (20230) : 216 wars, 104-1-111 (48,15 %), +12 (498) ; S 50/58/57/51 ; multi-roster on + redémarrage : 440 wars, 217-2-221 (49,32 %), +14 (499), S 102/120/115/103 (52+50, 62+58, 58+57, 52+51) ; retour équipe 874 vérifié à la sortie de matrice (cf. fin) |
| CT-25.36 | Joueur matrice 28695 (Sheidow / Useless) : stats individuelles | ✅ OK | 02:47.015 | Matrice 28695 (Sheidow / Useless) : 213 wars, 109-1-103 (51,17 %), position moy. 5,8 (5,82), points/war 91, shocks/war 0,5 (0,45) : conformes (arrondis d'affichage) |
| CT-25.37 | Joueur matrice 20230 (Fraude) : stats individuelles | ✅ OK | 03:41.943 | Matrice 20230 (Fraude) : 197 wars, 93-1-103 (47,21 %), position moy. 6,1, points/war 87 : conformes (éclairs/war non relevé) |
| CT-25.38 | Matrice 16304 (Hope) : joueur sans avatar, roster 4031 | ✅ OK | 00:36.831 | Matrice 16304 : Profil › Joueur avec initiale « H » (pas d'image), rôle Leader ; équipe Silent Whisper (3240) 6 membres / 6 alliés ; Stats › Individuelles : 406 wars, 203-2-201 (50 %), pos. 6, 88 pts/war : conformes ; pas de crash ; initiales partout (Classements, war) non revues une à une — à confirmer par un humain |
| CT-25.39 | Matrice 54894 (mattias08) : joueur sans avatar, roster 4031 | ✅ OK | 08:25.985 | Matrice 54894 : initiale « M » à la place de l'avatar (Profil, Stats), aucun crash ; rôle Membre ; équipe Silent Whisper 6 membres / 6 alliés ; Stats › Individuelles : 348 wars, 178-2-168 (51,15 %), pos. 7,1 (7,06), 74 pts/war : conformes ; Classements / détail de war non revus — à confirmer par un humain |
| CT-25.40 | Équipe 3240 (roster 4031) : volumes et bilan | ✅ OK | 07:08.537 | Matrice Hope (3240, roster 4031) : 430 wars ; S1 98 (42-1-55) ; S2 118 (60-0-58) ; S3 112 (64-0-48) ; S4 102 (49-1-52) ; hist. 215-2-213 (50 %), +4, éclairs/war 2,4, Top6 10, Bot6 11, pénalités -130 : conformes ; équipe 6 membres + 6 alliés (Profil › Équipe) |
| CT-25.41 | Rôles importés et droits (matrice sur d'autres membres) | ✅ OK | 07:54.553 | Équipe 874 (17 membres) : Larii et Marss LEADER ; Guyal et Nosta ADMIN ; les 13 autres MEMBRE ; matrice Guyal : « Nouvelle war » et « Ajouter un ally » présents, pas de « Démarrer une nouvelle saison », pas de « Changer le rôle » ; matrice Royal45 : aucun des deux. Équipe 3240 : Hope LEADER, autres MEMBRE |
| CT-25.42 | Cohérences croisées sur tout le jeu | ✅ OK | 00:00.027 | 8 wars contrôlées (04/09/2025, 26/10/2025, 14/11/2025, 10/05/2026, 25/11/2026, 02/12/2026, 05/12/2026, 12/12/2026) : brut hôte + adverse = 984 ; somme des points des joueurs = brut hôte ; écart net cohérent avec pénalités ; V+N+D = wars ; Accueil (Équipe, hist.) = Stats (Équipe) : 49,32 %, +24, 52,67 % ; unicité des places non contrôlée course par course (répartition rCI1 somme 2292 = 382×6) |
| CT-26.1 | Validation d'une course 24p sans perte | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-26.2 | Saisie 24p : scores adverses conservés | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-26.3 | Validation 24p : scores bruts stockés, nets affichés | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-26.4 | Écart et score adverse 24p | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-26.5 | Victoire = top 2 net en 24p | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-26.6 | Identifiant d'équipe hôte du score | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-26.8 | Stats circuits : non-régression mono-mode | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-26.9 | Détail de war 24p : boutons | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-26.10 | Course avec intermission (24p) | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-26.11 | 24p : carte de saisie des scores adverses | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-26.12 | 24p : cohérence des scores | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-26.13 | 24p : égalité à la 2ᵉ place | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-26.14 | Wars 24p exclues des stats de war | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-27.1 | Police au maximum | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-27.2 | TalkBack | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |
| CT-27.3 | Tuiles fiche joueur : libellés lisibles | ➖ N/A | — | hors périmètre v1 (24p / accessibilité, non livrés) |

### Anomalies ouvertes

> Issues de la recette du 20/12. 🔴 critique · 🟠 majeur · 🟡 mineur · 🔵 amélioration. Une ligne est **retirée** par le ticket qui la corrige (PR mergée) ; celles non traitées restent.

| Gravité / nature | Cas | Constat | Comportement cible |
|---|---|---|---|
| 🔴 Bug (perte de données) | CT-8.18 | Créer une war sans synchro avec une war en cours **écrase** la war existante. | Vérifier l'absence de war en cours avant toute création. |
| 🔴 Bug (droits) | CT-9.9 | N'importe quel membre a accès aux actions d'écriture d'une war en cours. | Seul le créateur de la war peut écrire. |
| 🔴 Bug | CT-24.3 | Pénalités déduites plusieurs fois sur le tab, pour chaque équipe (−45 au lieu de −15). | Une seule déduction par pénalité. |
| 🟠 Bug | CT-11.20 | Joueur sorti : score visible mais nom absent, plus éditable dans les positions/éclairs ; normal après refresh manuel. | S'assurer que tous les joueurs passés et présents de la war sont dans Room. |
| 🟠 Bug | CT-14.3 | Le changement de saison dans un écran enfant ne remonte pas au parent. | Saison **globale** : changée partout. |
| 🟠 Bug | CT-18.6 | Après création de saison, l'Accueil bugue : la barre du bas ne le rejoint plus, plusieurs retours système nécessaires. | Navigation immédiate. |
| 🟠 Bug / évolution | CT-18.8, CT-18.7 | Les wars créées avant la première saison sont orphelines. | La saison 1 démarre de facto avec la première war. |
| 🟠 Évolution | CT-18.9 | Une saison peut être créée pendant une war en cours. | Action indisponible pour tous pendant une war. |
| 🟠 Comportement | CT-12.5 | Validation hors-ligne : rien ne se passe, puis validation silencieuse au retour du réseau. | Valider en local, rediriger vers l'Accueil, synchroniser plus tard. |
| 🟡 Bug | CT-16.3, CT-16.4 | Annuaire : ni loader ni message (aucun résultat / hors-ligne), écran vide. | Loader + messages explicites. |
| 🟡 Bug | CT-2.4 | Lancement hors-ligne : l'Accueil « tourne dans le vide ». | Afficher les données locales. |
| 🟡 Bug | CT-5.8 | Un clic sur la notification n'ouvre pas l'app. | Ouverture sur l'Accueil. |
| 🟡 Bug | CT-19.9 | Accueil, Stats, Classements : décocher Amicaux **et** Officiels vide l'écran (case restée cochée). | Dernière case verrouillée, comme sur Wars. |
| 🟡 Bug | CT-18.2 | Équipe sans nœud `seasons/` : pas d'écriture mais saisons toujours présentes en local. | Cache local des saisons vidé. |
| 🔵 Suggestion | CT-10.13 | Le remplacement après la dernière course est possible mais inutile. | Bloquer l'action. |
| 🔵 Écart | CT-7.12 | Détail de war : le nombre de courses des deux joueurs remplacés n'est pas affiché entre parenthèses. | Afficher (n) à côté de chaque joueur. |
| 🔵 Écart | CT-11.1 | Recherche de circuit sans résultat : aucun message. | Message « aucun résultat ». |
| 🔵 Performance | CT-16.9, CT-16.10, CT-16.13 | Recherche dans le registre joueurs extrêmement lente. | Optimiser (index, pagination, debounce visible). |
| 🔵 Écart visuel | CT-8.5 | Transition vers la war en cours : l'écran précédent revient brièvement à l'étape 1. | Transition propre. |
| 🔵 Écart | CT-3.22 | Après déconnexion, retour parfois sur la page d'erreur du parcours d'inscription. | Retour à l'écran de connexion. |
| 🔵 Dette sécurité | CT-23.2 | Mail Firebase « règles non sécurisées » toujours reçu. | Durcissement des règles ou acquittement du mail. |
| 🔵 Écart accepté | CT-14.9, CT-14.18 | Pas de flèche d'évolution pour les éclairs ; pas d'histogramme en vue Équipe. | Comportement attendu : cas mis à jour. |

---

## 29. Annexe B — Cas retirés, fusionnés ou hors environnement de test

> Ces cas de la version initiale ne sont plus dans le cahier. À garder en tête pour les automatiser, ou les rejouer si l'environnement change.

| Ancien n° — intitulé | Sort | Motif |
|---|---|---|
| n° 3.15 — Rafraîchir sans roster mkworld | remplacé → CT-3.13 | Rafraîchir sans roster : aucune écriture RTDB parasite sans roster MKWorld |
| n° 4.1 — War sans `id` | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 4.2 — `teamOpponent` / `index` mal typés | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 4.3 — `index` stocké en nombres | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 4.4 — Position non numérique dans une course | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 4.5 — Saison malformée | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 4.6 — Cache Room : entier non numérique | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 4.7 — Log, pas de crash | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 5.1 — Joueur sans roster mkworld : pas de crash | remplacé → CT-3.13 | Accueil sans roster : atteint, sans écriture sous `users/` |
| n° 6.2 — Cellule à jour (Période et fiche Adversaire) | retiré | Cellules Période / fiche adversaire : wars terminées, non modifiables |
| n° 7.3 — Démarrer sans roster mkworld | remplacé → CT-3.13 | Sans roster : bouton « + » masqué |
| n° 12.5 — War sans course exclue des stats | fusionné → CT-12.8 | Une war ne peut être validée qu'avec 12 courses (cf. CT-12.8) |
| n° 14.6 — Migration des wars officielles : écriture refusée | retiré | La migration a eu lieu ; l'outil reste disponible dans Debug |
| n° 15.4 — `minimumVersion` relevé avec les règles | retiré | Le relèvement de `minimumVersion` est décidé par le mainteneur (couvert par CT-2.1 / CT-2.2) |
| n° 15.5 — Écriture limitée à l'équipe (si étape 3 faite) | retiré | Règles par équipe non déployées : impossible dans l'état |
| n° 16.5 — Annuaire : synchro équipes sans effacer les joueurs | retiré | Aucune synchro n'a lieu à ce moment-là |
| n° 16.9 — Transferts : départ → allié, promotion → role 0 | hors environnement de test | Action côté MKCentral (admin du site, site en production) |
| CT-11.13 — Éclairs : plancher à 0 | fusionné → CT-11.6 | Mêmes butées 0 et 3 |
| CT-11.34 — Butées des boutons du résumé | fusionné → CT-11.6 | « − » grisé à 0 déjà vérifié |
| CT-20.8 — Animation Lottie : `onDismiss` | retiré | `LottieAnimComposable` n'a ni `onDismiss` ni `iterations` |
| n° 16.10 — Transferts multi-roster : membre du 2ᵉ roster | hors environnement de test | Action côté MKCentral (admin du site, site en production) |
| n° 16.11 — Transferts : absent de tous les rosters | retiré | Impossible à tester |
| n° 17.4 — Tab classique : adversaire inconnu | retiré | Impossible de faire une war contre une équipe absente du cache |
| n° 17.13 — Worker de synchro : délai initial de nuit | fusionné → CT-4.19 | Fusionné dans « Synchro journalière (worker) » |
| n° 17.14 — Worker de synchro : délai de journée | fusionné → CT-4.19 | Fusionné dans « Synchro journalière (worker) » |
| n° 19.7 — Rotation d'écran sur chaque pôle | retiré | Rotation : portrait sur téléphone ; grand écran couvert par CT-8.32, CT-20.4, CT-20.13 |
| n° 23.5 — Positions : « Précédent » efface tout | retiré | Contradiction avec CT-11.4 : le retour annule la dernière position |
| n° 23.12 — Rotation pendant la saisie | retiré | Rotation : portrait sur téléphone ; grand écran couvert par CT-8.32, CT-20.4, CT-20.13 |
| n° 24.12 — Annulation depuis A1 pendant que A2 suit | retiré | Une seule personne (le créateur) peut éditer une war |
| n° 24.15 — Deux appareils saisissent en même temps | retiré | Une seule personne (le créateur) peut éditer une war |
| n° 24.16 — Changement de rôle pendant une war | retiré | Cas d'usage qui n'arrivera probablement jamais |
| n° 25.10 — War de 0 course validée | fusionné → CT-12.8 | Fusionné avec CT-12.8 (validation impossible avant 12 courses) |
| n° 27.13 — Fiche circuit : circuit jamais joué | retiré | Impossible : le curseur d'occurrences commence à 1, un circuit jamais joué n'est pas listé |
| n° 31.5 — Économiseur de batterie / restrictions arrière-plan | fusionné → CT-4.19 | Fusionné dans « Synchro journalière (worker) » |
| n° 32.6 — Paysage | retiré | Paysage : portrait sur téléphone ; grand écran couvert par CT-20.13 |
| n° 33.3 — Joueur renommé / changement de tag d'équipe | hors environnement de test | Action côté MKCentral (admin du site, site en production) |
| n° 33.4 — Adversaire renommé ou dissous | hors environnement de test | Action côté MKCentral (admin du site, site en production) |
| n° 33.5 — Joueur qui quitte l'équipe | hors environnement de test | Action côté MKCentral (admin du site, site en production) |
| n° 33.11 — Joueur présent dans les deux rosters | retiré | Impossible : un joueur ne peut pas être dans deux rosters MKWorld |
| n° 33.13 — Équipe à un seul joueur actif | retiré | Impossible : un joueur ne peut pas être l'unique membre de son équipe |
| n° 33.16 — Retour sur une war supprimée | retiré | Interdit : on ne supprime pas une war sur RTDB (hors cas très spécial) |
| n° 33.17 — Lien profond / Intent externe | retiré | Impossible sans lien de retour hors flux Discord |

**Chantiers d'outillage suggérés** :

- Automatiser les cas de **données corrompues** (anciennement § 4) en tests unitaires.
- Se procurer un **second compte Discord** (non lié / sans avatar) pour débloquer CT-3.2, CT-3.5, CT-3.12, CT-3.20, CT-3.16.

---

## 30. Annexe C — Cas bloqués ou non exécutés

> Cas toujours dans le cahier mais non exécutables aujourd'hui. Chacun indique ce qui le débloquerait. À rejouer dès que la condition est levée.
>
> Les cas dont seul un outil manquait sont listés sous « À rejouer » : ils ne sont plus bloqués, et leur dernier verdict (annexe A) reste inchangé tant qu'ils ne sont pas rejoués.

| Cas | Blocage | Pour le débloquer |
|---|---|---|
| CT-3.2, CT-3.5, CT-3.12, CT-3.16, CT-3.20 | Un seul compte Discord disponible, lié à MKCentral et avec avatar | Second compte Discord (non lié / sans avatar / autre joueur) |
| CT-3.13 | Aucun compte Discord lié à un joueur sans roster MKWorld | Compte MKCentral sans roster MKWorld |
| CT-5.5 | Pas d'appareil sous Android 12 ou moins | Appareil ou émulateur Android ≤ 12 (minSdk 28 : Android 9 à 12 installables) |
| CT-2.7 | Idem : plusieurs versions d'Android | Émulateurs Android 9 (minSdk 28) et plus |
| CT-2.6 | À tester à la prochaine release | Release avec données existantes |
| CT-7.20 | Blocage de `mkcentral.net` seul (RTDB joignable) non joué | Proxy hôte `P-Proxy` (mitmproxy, § 0.1) ; session Debug (`C-Leader`) sans OAuth |
| CT-21.1, CT-21.2, CT-21.3 | Réseau instable, portail captif et stockage plein trop difficiles à simuler | Outil de simulation réseau (Network Link Conditioner, proxy) et émulateur à stockage limité |
| CT-8.5, CT-9.2 | 2e appareil non fourni (A2) ; écritures sur l'équipe 874 à annuler par réimport (`rtdb.py`) | Second appareil avec le même APK |
| CT-3.11 | Exige un login (OAuth, reconnexion OAuth Discord = clic « Autoriser » sur le compte réel de l'utilisateur (Chrome connecté en larmik_), non effectué par l'agent) avec lecture users/ en échec : modification des règles RTDB (Console) ou coupure réseau synchronisée avec l'écriture, non pilotable ; mode avion seul fait échouer l'échange du token (cf. CT-3.3), pas la lecture users/. | À préciser |
| CT-3.14 | Exige un token Discord valide (OAuth humain) pour atteindre la récupération d'équipe MKCentral, puis un échec réseau ciblé + surveillance de newAllies/null (Console / lecture RTDB refusée). Remarque : le cahier ne décrit pas de cause précise d'échec (« mode avion au bon moment ou compte sans équipe »), prérequis flou ; le constat 20/12 dépendait de CT-3.3, désormais OK, donc cas de nouveau jouable avec un humain. | À préciser |
| CT-4.19 | X-Horloge irréalisable : réglage de l'heure impossible sans root sur appareil physique (auto_time/date) | À préciser |
| CT-6.2, CT-9.1, CT-24.2, CT-24.11, CT-24.12 | 2e appareil (A2) non fourni | fournir un second appareil avec le même APK |
| CT-7.22 | X-Horloge : `adb root` indisponible sur appareil physique, réglage de l'heure impossible. | Appareil rooté / émulateur AVD userdebug |
| CT-7.25 | X-Horloge : fuseau/heure non modifiables sans root (le fuseau Europe/Paris est déjà actif mais les wars 220/221 du cahier sont absentes du jeu réel). | Appareil rooté / émulateur AVD ; jeu de données conforme à ATTENDUS |
| CT-12.9 | adb root indisponible (appareil physique Pixel, build user) : impossible de régler heure/fuseau (settings put global auto_time / date) | émulateur rootable (adb root) pour changer l'heure système |
| CT-13.4 | saisie Unicode (accents, emoji) impossible via adb input text ; ADBKeyBoard non installé | installer ADBKeyBoard (saisie Unicode) |
| CT-13.10 | war n° 89 (04/09/2025, Butiteam) introuvable dans les saisons 1 à 3 de la session Larii (date absente du défilement) ; tab n° 129 (550 – 409, pénalités −10 / −15) vérifié en CT-13.3/13.15 | retrouver la war du 04/09/2025 (ou fournir son saison/numéro) |
| CT-16.10 | non joué : comptage des requêtes MKCentral impossible (logcat muet sur le HTTP, proxy hôte requis, § 0.1) ; à confirmer par un humain | Proxy hôte `P-Proxy` (mitmproxy, § 0.1) ou journal HTTP en debug |
| CT-17.9 | Onglet Usage de la console Firebase requis (absence d'écriture) | Accès humain à la console |
| CT-21.4, CT-21.5 | exige adb root (appareil de recette retail non rootable) pour iptables / horloge / remplissage de /data | AVD rootable (adb root) |
| CT-24.1 | exige une installation neuve + connexion Discord OAuth2 interactive (compte C-Admin) | session Discord de test fournie par un humain |

### À rejouer (outil disponible)

> `rtdb.py` demande sa configuration (`RTDB_SA_JSON`, `RTDB_URL`) ; les écritures hors équipe 3240 exigent `--allow-team`, sauf `currentWars` d'un roster de test.

| Cas | Avec |
|---|---|
| CT-8.3 | Debug › « Vider l'équipe au prochain démarrage de war » |
| CT-4.4, CT-4.9, CT-4.11, CT-4.18 | `rtdb.py` (CT-4.9, étape 6 : règles de lecture à modifier en console ; `P-Proxy`) |
| CT-5.8 | session Debug |
| CT-6.6, CT-7.1 | `rtdb.py patch --allow-team 874` puis réimport de `/wars/3931` |
| CT-6.14 | réimport de `/wars/3931` |
| CT-6.20, CT-10.8 | réimport de `/wars/3931` |
| CT-7.12 | réimport du jeu de référence |
| CT-7.27 | `rtdb.py delete` puis réimport sur 3240 |
| CT-8.4 | `rtdb.py patch --allow-team 874` |
| CT-8.15 | réimport de `/wars/3931` |
| CT-8.22 | `rtdb.py patch --allow-team 3266` |
| CT-9.4 | `rtdb.py put` / `delete` sur `currentWars/3931` |
| CT-11.14 | `rtdb.py get currentWars/<roster>` |
| CT-15.20 | `rtdb.py patch --allow-team 3266` puis réimport |
| CT-16.5 | `rtdb.py` sur `newAllies` + sessions Debug Admin / Membre |
| CT-17.6 | `rtdb.py` sur `newAllies/3240` + sessions Debug Hope / mattias08 |
| CT-17.7 | `rtdb.py delete --allow-team 874` + mode avion |
| CT-17.10 | `rtdb.py get` / `delete --allow-team 874` |
| CT-17.11 | `rtdb.py get` / `delete` |
| CT-17.15 | `rtdb.py get` / réimport sur 3240 |
| CT-17.17 | `rtdb.py get` / `delete --allow-team 874` |
| CT-18.2, CT-18.5, CT-18.6, CT-18.7, CT-18.8 | `rtdb.py` sur `seasons/3240` |
| CT-18.9, CT-18.10, CT-18.11, CT-18.14 | `rtdb.py` sur `seasons/3240`, mode avion, war de test |
| CT-22.1, CT-22.2 | `rtdb.py put newAllies/3240/…` |
| CT-24.5 | session Debug (déconnexion puis reconnexion sans OAuth) |

---

## 31. Annexe D — Index ticket → cas de test

> Index généré depuis les étiquettes `#NNN` des cas. Le cahier est organisé par pôle ; cet index sert à retrouver les cas d'un ticket.

| Ticket | Sujet | Cas de test |
|---|---|---|
| #104 | Synchro multi-rosters | CT-4.1, CT-4.2, CT-4.3, CT-4.4, CT-4.5 |
| #107 | Constantes métier (Role, sentinelle allié) | CT-17.15, CT-17.16, CT-17.17, CT-17.18 |
| #114 | Permission de notification | CT-5.3, CT-5.4, CT-5.5 |
| #115 | Gating de version au démarrage : cache, timeout 3 s, hors-ligne | CT-2.4 |
| #116 | Écran « mise à jour requise » | CT-2.1, CT-2.2, CT-2.3 |
| #118 | Recherche joueurs : résultats obsolètes | CT-16.9, CT-16.10, CT-16.11, CT-16.13 |
| #120 | Mode 12/24 par manche | CT-26.8 |
| #122 | Tab classique : adversaire non résolu | CT-13.17 |
| #124 | Synchro alliés avec id `"null"` | CT-3.14 |
| #126 | Échange OAuth Discord côté serveur et rotation du client secret | CT-3.1, CT-3.3, CT-3.4, CT-3.17, CT-3.41, CT-3.42 |
| #129 | Règles Firebase + auth anonyme | CT-23.1, CT-23.2, CT-23.3 |
| #144 | Unification chaîne de synchro | CT-4.1, CT-4.4, CT-4.6, CT-4.7, CT-4.13 |
| #160 | Position moyenne joueur (« 0 ») | CT-6.4, CT-25.3, CT-25.4 |
| #161 | Pôle Wars : dernière war masquée | CT-7.3 |
| #163 | manageTransferts : rôles conservés | CT-4.18 |
| #165 | `listenToCurrentWar` sur `currentWars/{rosterId}` | CT-6.1, CT-9.1, CT-9.2, CT-9.3 |
| #166 | Accueil : `getCurrentWar` rosterId vide | CT-3.13, CT-6.1 |
| #174 | Saisons : écrasement + seed S1–S3 | CT-18.1, CT-18.2, CT-18.3, CT-18.6, CT-18.7, CT-18.11 |
| #175 | AddTrack : shocks négatifs | CT-11.6, CT-11.14, CT-11.15 |
| #176 | EditTrack : position du joueur sorti perdue | CT-11.18, CT-11.19, CT-11.21, CT-26.1 |
| #177 | Login : rôle Admin remis à 0 | CT-3.8, CT-3.9, CT-3.10, CT-3.11 |
| #178 | Identifiants `"null"` RTDB | CT-3.12, CT-3.13, CT-15.18, CT-17.18, CT-26.6 |
| #179 | Lecture RTDB/cache tolérante | CT-4.11 |
| #180 | NPE Protobuf avatar / global_name | CT-3.5, CT-3.6, CT-3.7 |
| #181 | `hasPlayer` | CT-25.1, CT-25.2 |
| #182 | Scores 24p et pénalités | CT-10.3, CT-10.4, CT-11.22, CT-12.1, CT-26.2, CT-26.3, CT-26.4, CT-26.5, CT-26.6 |
| #183 | Positions moyennes en division entière | CT-6.5, CT-25.5, CT-25.6 |
| #184 | Écritures RTDB non attendues | CT-18.11, CT-18.13, CT-18.14 |
| #185 | Pénalité annulée par fermeture d'écran | CT-10.1, CT-10.2, CT-10.9 |
| #186 | Création de war | CT-3.13, CT-8.1, CT-8.2, CT-8.3, CT-8.4, CT-8.5 |
| #187 | EditTrack : recherche de circuit | CT-11.23, CT-11.24 |
| #188 | Tab : saisie / appariement | CT-13.11, CT-13.12, CT-13.13, CT-13.14, CT-13.15, CT-13.16 |
| #189 | Connexion Discord | CT-3.1, CT-3.2, CT-3.3, CT-3.4, CT-5.1, CT-5.2 |
| #190 | Profil / Équipe : allié, refresh, avatar | CT-4.8, CT-4.14, CT-17.9, CT-17.10, CT-17.11, CT-17.15 |
| #191 | Déconnexion incomplète | CT-3.19, CT-3.20, CT-3.21 |
| #192 | Annuaire : recherche joueurs vs Équipes | CT-16.9, CT-16.11, CT-16.12 |
| #193 | Saison non propagée | CT-14.1, CT-14.2, CT-14.3, CT-14.4 |
| #194 | Podiums Top / Flop disjoints | CT-15.19, CT-15.20, CT-15.21 |
| #195 | Classements : caches partagés | CT-15.22, CT-15.23 |
| #196 | Définition d'« allié » | CT-15.16, CT-15.17 |
| #197 | Cellules à hauteur fixe | CT-11.25, CT-11.26, CT-27.3 |
| #198 | Retours de navigation / doublons Home | CT-11.27, CT-11.28, CT-11.29 |
| #199 | Période : dernier jour exclu | CT-7.25, CT-7.26, CT-7.27, CT-7.28 |
| #200 | Accueil non réactif | CT-6.2, CT-6.3 |
| #201 | `WarCellViewModel` figé | CT-6.6, CT-7.1, CT-7.2 |
| #203 | Worker : délai initial | CT-4.19 |
| #209 | Libellés en dur traduits (barre du bas, Tab, cartes de stats, PDF) | CT-20.1 |
| #204 | Compose : onDismiss et MKText | CT-3.15, CT-20.9 |
| #206 | Popup Multi-roster | CT-17.20, CT-17.21, CT-17.22 |
| #207 | Droits Admin / Leader : création de war et ajout d'allié | CT-8.17, CT-17.13 |
| #226 | `toUser` écarte les users sans `currentWar` | CT-4.9, CT-4.10, CT-4.11 |
| #227 | `listenToCurrentWar` : fin de war | CT-9.1, CT-9.4 |
| #228 | `getSeasons` ne renvoie jamais null | CT-18.1, CT-18.6, CT-18.7, CT-18.12 |
| #229 | Purges locales sur lecture en échec | CT-4.8, CT-4.9 |
| #230 | Échecs de `fetchData` silencieux | CT-4.12, CT-4.13, CT-4.14 |
| #231 | EditTrack : joueur sorti inerte | CT-11.20, CT-11.21, CT-26.1 |
| #253 | Création de war : écrasement, double-clic | CT-8.2, CT-8.16, CT-8.18 |
| #254 | War en cours : écriture réservée au créateur | CT-9.9 |
| #255 | Tab : pénalités déduites plusieurs fois (cause non démontrée) | CT-10.14, CT-24.3 |
| #256 | Reconnexion / joueur sorti absent de la war | CT-3.10, CT-11.20 |
| #257 | Saison 1 à la première war, pas de nouvelle saison pendant une war | CT-18.7, CT-18.8, CT-18.9 |
| #258 | Saison globale ; navigation après création de saison (cause non reproduite) | CT-14.3, CT-18.6 |
| #259 | Timeouts Firebase hors-ligne | CT-4.17, CT-8.2, CT-18.11 |
| #260 | Validation de war hors-ligne | CT-12.5 |
| #268 | Écarts mineurs de recette (courses des remplaçants, remplacement bloqué après la 12ᵉ course, déconnexion) | CT-3.22, CT-7.12, CT-10.13 |
| #270 | Super-ticket bugs priorité 3 (adversaire, recherches, filtre, saisons, notification) | CT-2.4, CT-5.8, CT-7.27, CT-8.5, CT-8.8, CT-8.21, CT-8.22, CT-11.1, CT-16.3, CT-16.4, CT-17.7, CT-18.2, CT-19.9 |
| #275 | Placeholders des avatars et logos d'équipe hors-ligne | CT-21.7 |
| #277 | Cahier exécutable par un agent de recette (classes d'exécution, E2E de bout en bout) | CT-24.7, CT-24.8, CT-24.9, CT-24.10, CT-24.11, CT-24.12 |
| #279 | Jeu de données de test réaliste et complet (400-500 wars/équipe), liste des joueurs matrice | CT-25.7 à CT-25.40 |
| #294 | Cahier : étapes et attendus du test de fumée au format exécutable | CT-2.3, CT-3.9, CT-3.22, CT-4.13, CT-4.15, CT-6.8, CT-7.10, CT-8.5, CT-9.2, CT-10.5, CT-11.2, CT-11.5, CT-12.2, CT-13.6, CT-14.7, CT-15.2 |
| #296 | Cahier §2 : Démarrage, mise à jour et compatibilité au format exécutable | CT-2.1 à CT-2.7 |
| #297 | Cahier §3 : Connexion Discord et inscription au format exécutable | CT-3.1 à CT-3.23 |
| #298 | Cahier §4 : Synchronisation et cohérence des données au format exécutable | CT-4.1 à CT-4.12, CT-4.14, CT-4.16 à CT-4.19 |
| #299 | Cahier §5 : Notifications au format exécutable | CT-5.1 à CT-5.8 |
| #300 | Cahier §6 : Accueil au format exécutable | CT-6.1 à CT-6.20 |
| #301 | Cahier §7 : Wars : historique, détails, tournoi et période au format exécutable | CT-7.1 à CT-7.28 |
| #302 | Cahier §8 : Création d'une war au format exécutable | CT-8.1 à CT-8.22 |
| #303 | Cahier §9 : War en cours : suivi, annulation et reprise au format exécutable | CT-9.1 à CT-9.9 |
| #304 | Cahier §10 : Pénalités et remplacements au format exécutable | CT-10.1 à CT-10.14 |
| #305 | Cahier §11 : Saisie et édition d'une course au format exécutable | CT-11.1 à CT-11.29 |
| #306 | Cahier §12 : Validation d'une war et scores (12p) au format exécutable | CT-12.1 à CT-12.9 |
| #307 | Cahier §13 : Tab (PDF) au format exécutable | CT-13.1 à CT-13.17 |
| #308 | Cahier §14 : Stats (Mes stats / Équipe) au format exécutable | CT-14.1 à CT-14.26 |
| #309 | Cahier §15 : Classements et fiches détaillées au format exécutable | CT-15.1 à CT-15.23 |
| #310 | Cahier §16 : Annuaire au format exécutable | CT-16.1 à CT-16.13 |
| #311 | Cahier §17 : Profil, équipe, rôles et droits au format exécutable | CT-17.1 à CT-17.22 |
| #312 | Cahier §18 : Saisons au format exécutable | CT-18.1 à CT-18.14 |
| #313 | Cahier §19 : Navigation, filtres et état au format exécutable | CT-19.1 à CT-19.12 |
| #314 | Cahier §20 : Affichage : langues, thèmes et écrans au format exécutable | CT-20.1 à CT-20.9 |
| #315 | Cahier §21 : Robustesse : réseau, interruptions et système au format exécutable | CT-21.1 à CT-21.7 |
| #316 | Cahier §22 : Cas limites transverses au format exécutable | CT-22.1 à CT-22.3 |
| #317 | Cahier §23 : Sécurité Firebase (console) au format exécutable | CT-23.1, CT-23.2, CT-23.3 |
| #337 | Debug : session sans OAuth, accessible déconnecté (T-SESSION) | CT-3.8, CT-5.4, CT-5.6, CT-5.7, CT-5.8 |
| #338 | Debug : outils Vider l'équipe (DataStore), Supprimer un joueur de Room, Invalider le token Discord | CT-8.3, CT-15.17 |
| #341 | Saisie de course : plafond d'éclairs et caractères invalides dans les scores | CT-11.6, CT-13.5 |
| #342 | Comparaisons d'identifiants `?.id?.toString()` (pas de chaîne « null ») | CT-17.18 |
| #343 | Synchro hors-ligne : dialogue au-delà de 25 s et toast « Joueur introuvable » trompeur | CT-4.12, CT-4.17 |
| #344 | Registre : recherche insensible aux accents, requête conservée au retour | CT-8.7, CT-8.8, CT-16.8 |
| #345 | Registre : option multi-roster respectée, rosters du compte et membres exclus des sélecteurs | CT-8.12, CT-8.21, CT-16.11, CT-17.8 |
| #346 | États vides : Wars, Statistiques, Classements, recherche sans résultat | CT-8.7, CT-14.25, CT-19.11 |
| #347 | Stats : décimales de la position moyenne, flèche de winrate, delta de position, compteur après filtre | CT-6.4, CT-7.4, CT-14.10, CT-14.27 |
| #348 | Stats : contribution sur les wars entières du joueur ; causes des écarts adversaires (données) | CT-14.16, CT-14.17, CT-15.7, CT-25.12, CT-25.20 |
| #350 | Cahier de tests : attendus alignés sur l'app et le jeu de données | CT-6.1, CT-7.24, CT-14.5, CT-14.13, CT-14.18, CT-14.24, CT-15.21, CT-24.9, CT-24.10 |
| #361 | Debug : vidage différé de l'équipe au démarrage de war | CT-8.3 |
| #363 | Debug : lancer UpdateDataWorker à la demande | CT-5.8 |
| #374 | Droits : le rôle RTDB prime sur le rôle MKCentral (leader/manager = Leader) | CT-17.12, CT-17.14 |
| #375 | Classements : filtre Officiels / Amicaux réinitialisé à la sortie du pôle | CT-19.10 |
| #376 | Accueil : carte de salutation non cliquable ; « Écart moyen » en vue équipe | CT-6.7, CT-6.13 |
| #409 | Hygiène : rang ex æquo du tab, classements entiers sous le seuil, marges arrondies | CT-13.18, CT-14.11, CT-15.24 |
| #431 | Cahier : classements complets des fiches Circuit et Adversaire | CT-15.34 à CT-15.40, CT-25.6 |
| #433 | Connexion avec un compte Discord sans avatar | CT-3.5, CT-3.25 |
| #434 | Crash quand la war n'est pas d'un roster de l'équipe en cache | CT-7.29 |
| #435 | Saisie de course : places attribuées au mauvais joueur et doubles appuis | CT-11.7, CT-11.30, CT-11.31 |
| #436 | Création de war : saisie perdue, échec muet hors ligne et joueurs proposés | CT-8.2, CT-8.3, CT-8.4, CT-8.8, CT-8.17, CT-8.22, CT-8.23, CT-8.24, CT-8.25, CT-8.26, CT-8.27, CT-8.28, CT-9.11, CT-10.15, CT-17.29 |
| #437 | Écrans vides ou bloqués en attente du réseau | CT-2.9, CT-7.30, CT-7.34, CT-8.18, CT-17.26, CT-17.28 |
| #438 | Connexion et synchro des alliés : données effacées | CT-3.10, CT-3.30, CT-4.9, CT-4.23, CT-4.24, CT-4.25 |
| #439 | Démarrage et inscription : synchro en échec traitée comme un succès | CT-2.8, CT-3.1, CT-3.4, CT-3.12, CT-3.13, CT-3.18, CT-3.26, CT-3.29, CT-3.32, CT-3.33 |
| #440 | Outils Debug : rôles perdus et écritures non vérifiées en production | CT-4.12, CT-4.13, CT-4.18, CT-4.22, CT-4.29, CT-17.25 |
| #441 | Chargement infini et état réinitialisé au retour sur un écran | CT-4.20, CT-6.24, CT-11.33, CT-14.29, CT-15.27, CT-16.14, CT-17.23, CT-19.13 |
| #442 | Classements et fiches : adversaires absents et mauvais périmètre | CT-15.7, CT-15.10, CT-15.25, CT-15.26, CT-15.28, CT-15.29, CT-15.32, CT-25.20, CT-25.21 |
| #443 | Stats, périodes et saisons : valeurs fausses | CT-6.10, CT-6.22, CT-6.25, CT-7.24, CT-7.31, CT-7.32, CT-13.23, CT-14.28, CT-18.15, CT-18.16, CT-25.15, CT-25.23, CT-26.13 |
| #444 | War en cours : écritures partielles à l'annulation, au remplacement et à la validation | CT-8.29, CT-8.30, CT-9.10, CT-9.12, CT-10.15, CT-10.16, CT-10.17, CT-12.10, CT-13.5, CT-17.27, CT-17.30 |
| #445 | Synchro : lectures en échec, délais et workers | CT-4.19, CT-4.23, CT-4.26 à CT-4.28, CT-4.30 à CT-4.33 |
| #446 | Tab et ressources : partage impossible sur Android 9, rendu et icônes | CT-13.18 à CT-13.22, CT-20.10 |
| #447 | Navigation et Annuaire : retours, filtres perdus et pages mélangées | CT-6.23, CT-16.14, CT-19.14, CT-19.15 |
| #448 | Retours d'erreur, recherche et robustesse | CT-7.35, CT-8.7, CT-9.13, CT-11.32, CT-11.35, CT-15.30, CT-16.3, CT-17.7, CT-17.24, CT-17.31 |
| #449 | Cellules et composants : affichages incorrects et cibles tactiles | CT-7.33, CT-11.6, CT-20.5, CT-22.4 |
| #450 | Code mort, commentaires faux et nommage | CT-2.6 |
| #452 | Interface, textes et build | CT-2.3, CT-3.9, CT-3.16, CT-3.19, CT-3.21, CT-3.22, CT-3.23, CT-4.18, CT-9.7, CT-10.13, CT-11.7, CT-11.8, CT-11.10, CT-11.16, CT-12.8, CT-15.10, CT-15.11, CT-15.40, CT-16.1, CT-16.5, CT-16.7, CT-16.8, CT-16.9, CT-16.11, CT-16.12, CT-16.13, CT-17.6, CT-17.7, CT-17.8, CT-17.9, CT-17.10, CT-17.11, CT-17.13, CT-17.17, CT-17.31, CT-20.1, CT-24.10 |
| #453 | Passer en revue les propositions de rules de la revue initiale | CT-7.24, CT-17.32, CT-19.10, CT-23.2, CT-25.25 |
| #460 | PlayerProfileViewModel : afficher la fiche avant les lectures RTDB du rôle | CT-17.32, CT-17.33, CT-17.34 |
| #467 | Fiche adversaire : écart moyen tronqué par une division entière | CT-15.8, CT-15.10 |
| #468 | Stats Équipe : delta en points bruts sous un écart doublé | CT-14.30 |
| #469 | Fiche adversaire : score « 0 » sans war jouée en entier | CT-15.33 |
| #472 | FetchUseCase : échecs partiels silencieux et alliés sans délai global | CT-3.29, CT-4.12, CT-4.31, CT-4.34, CT-4.35, CT-4.36 |
| #488 | Pénalités : retirer une saisie erronée et fiabiliser l'identifiant d'équipe | CT-10.18 à CT-10.21 |
| #489 | Synchro : war validée hors ligne perdue et purges destructrices | CT-3.22, CT-4.4, CT-4.37, CT-12.11, CT-12.12 |
| #490 | Debug : réattribution d'adversaire et diagnostics faux en base de production | CT-17.25, CT-17.39 |
| #491 | Accueil : chargement sans fin pour un joueur sans roster mkworld | CT-3.12, CT-3.13, CT-17.42 |
| #492 | Stats individuelles : fenêtres 5 / 10 wars et explications | CT-6.4, CT-6.25, CT-14.4, CT-14.8, CT-14.10, CT-14.16, CT-14.17, CT-14.18, CT-14.25, CT-14.31, CT-14.32, CT-15.29, CT-15.33, CT-15.38, CT-15.39, CT-15.42, CT-25.1, CT-25.11, CT-25.12, CT-25.36, CT-25.37, CT-25.39 |
| #493 | Règles RTDB : overlay OBS menacé et nœud debug ouvert | CT-23.2, CT-23.7 |
| #502 | Accessibilité : cibles tactiles et rôles des composants maison | CT-20.5 |
| #503 | 24p latent : message en français, saisie écrasée et intermission perdue | CT-26.12, CT-26.16, CT-26.17 |
| #515 | Debug : bouton de migration des wars réattribuées (ids orphelins) | CT-17.43 |
| #520 | Bugs des revues : connexion, war en cours, navigation, profil, affichage, plateforme | CT-2.10, CT-2.11, CT-2.12, CT-3.11, CT-3.26, CT-3.29, CT-3.34, CT-3.35, CT-3.36, CT-3.37, CT-3.38, CT-3.39, CT-3.40, CT-4.40, CT-4.41, CT-5.9, CT-5.10, CT-5.11, CT-6.4, CT-6.26, CT-7.36, CT-7.37, CT-7.38, CT-7.41, CT-7.42, CT-7.43, CT-7.44, CT-7.45, CT-8.31, CT-8.32, CT-11.38, CT-11.39, CT-11.40, CT-11.41, CT-13.24, CT-13.25, CT-14.1, CT-14.4, CT-14.10, CT-15.41, CT-15.44, CT-17.7, CT-17.11, CT-17.36, CT-17.37, CT-17.38, CT-18.9, CT-18.11, CT-19.18, CT-19.19, CT-20.4, CT-20.13, CT-21.8, CT-25.11, CT-25.24, CT-25.36, CT-25.37, CT-25.38, CT-25.39 |
| #521 | Suggestions des revues : interface, textes et robustesse | CT-3.22, CT-7.15, CT-9.14, CT-11.1, CT-13.6, CT-15.3, CT-16.7, CT-17.6, CT-25.15, CT-25.19, CT-25.23 |
| #525 | Restes de la review : pluriels, mise en forme, drapeaux Gradle, pénalités | CT-17.43 |
| #534 | Super ticket : constats de l\'analyse du 28/12 | CT-3.4, CT-3.43, CT-3.44, CT-3.46, CT-3.47, CT-3.48, CT-4.9, CT-4.43, CT-4.44, CT-7.47, CT-8.34, CT-8.35, CT-8.36, CT-8.37, CT-9.2, CT-9.14, CT-9.16, CT-9.17, CT-9.18, CT-9.19, CT-9.20, CT-10.11, CT-10.15, CT-10.22, CT-11.43, CT-11.44, CT-11.45, CT-14.33, CT-14.35, CT-15.45, CT-17.21, CT-17.41, CT-17.44, CT-17.45, CT-17.48, CT-17.49, CT-17.50, CT-17.51, CT-17.52, CT-17.53, CT-18.17, CT-20.14, CT-20.15, CT-20.16, CT-22.6, CT-23.2, CT-23.12, CT-23.13, CT-23.14, CT-23.15, CT-26.20 |
| #535 | Super ticket : constats 🔵 de l'analyse du 28/12 | CT-3.49, CT-3.50, CT-4.15, CT-5.12, CT-6.1, CT-9.21, CT-11.5, CT-11.23, CT-13.9, CT-13.26, CT-14.36, CT-14.37, CT-15.13, CT-20.11, CT-27.2 |
| #541 | MKText : boucle de réduction de police sur « 10 dernières » (Accueil) | CT-6.9 |

**Total : 145 tickets référencés.**

---

## 32. Synthèse de la recette

| Pôle | Cas | OK | KO | Bloqué | Non exécuté |
|---|---|---|---|---|---|
| 2 Démarrage, mise à jour et compatibilité | 15 | | | | |
| 3 Connexion Discord et inscription | 51 | | | | |
| 4 Synchronisation et cohérence des données | 47 | | | | |
| 5 Notifications | 13 | | | | |
| 6 Accueil | 29 | | | | |
| 7 Wars : historique, détails, tournoi et période | 53 | | | | |
| 8 Création d'une war | 37 | | | | |
| 9 War en cours : suivi, annulation et reprise | 23 | | | | |
| 10 Pénalités et remplacements | 22 | | | | |
| 11 Saisie et édition d'une course | 45 | | | | |
| 12 Validation d'une war et scores (12p) | 12 | | | | |
| 13 Tab (PDF) | 29 | | | | |
| 14 Stats (Mes stats / Équipe) | 38 | | | | |
| 15 Classements et fiches détaillées | 49 | | | | |
| 16 Annuaire | 15 | | | | |
| 17 Profil, équipe, rôles et droits | 58 | | | | |
| 18 Saisons | 18 | | | | |
| 19 Navigation, filtres et état | 19 | | | | |
| 20 Affichage : langues, thèmes et écrans | 15 | | | | |
| 21 Robustesse : réseau, interruptions et système | 8 | | | | |
| 22 Cas limites transverses | 6 | | | | |
| 23 Sécurité Firebase (console) | 21 | | | | |
| 24 Parcours de bout en bout | 14 | | | | |
| 25 Exactitude des statistiques (jeu de données) — itération suivante | 42 | | | | |
| 26 Mode 24 joueurs (24p) — hors périmètre v1 | 0 (21 N/A) | | | | |
| 27 Accessibilité — hors périmètre v1 | 0 (3 N/A) | | | | |
| **Total (hors N/A)** | **679** | | | | |

- **Date de recette** : …  **Version testée** : …  **Testeur** : …
- **Décision** : [ ] Recette validée  [ ] Corrections à faire (voir KO)
