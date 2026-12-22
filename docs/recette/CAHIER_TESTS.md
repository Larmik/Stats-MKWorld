# Cahier de tests fonctionnels

Cahier de recette, à dérouler **application en main** par un humain **ou sur émulateur par un agent** (voir « Exécution par un agent » ci-dessous), organisé par **pôle fonctionnel**. Il couvre les tickets correctifs
de la colonne **Terminé** du board « Stats MKWorld » **et** la recette exhaustive de l'application, avec ses cas limites.

> **Version interactive** : `python3 docs/recette/build_cahier.py` génère `docs/recette/CAHIER_TESTS.html` (cases, notes,
> filtres, progression, export / import des résultats), à ouvrir dans un navigateur. Le `.md` reste la source.

- **Exécution par un agent** : chaque cas est classé `auto` / `auto-script` / `semi` / `manuel` (étiquette `Exécution`, avec `Raison` si manuel) et référence ses prérequis du catalogue § 0.1 ; les grappes d'ordre et d'isolation sont en § 0.3, le format des résultats en § 0.5, les outils à créer en § 0.6. Dans la version HTML, les filtres « Exécution » isolent chaque classe.
- **Organisation** : un pôle = un domaine de l'app (Accueil, Wars, Création, Saisie, Stats, Profil…), **pas** un ticket. Les tickets restent visibles en étiquettes `#NNN` sur chaque cas et dans l'index de l'annexe D.
- **Démarrage rapide** : le [test de fumée](#1-test-de-fumée) (16 cas, ~15 min) valide l'essentiel avant une recette complète.
- **Comment cocher** : dans le `.md`, remplacer `[ ]` par `[x]` (OK) ou `[!]` (KO) et noter l'écart ; dans la version HTML, cliquer sur OK / KO / N/A et saisir la note (enregistrée dans le navigateur ; exporter le JSON pour la conserver).
- **Légende des types** : 📱 test sur l'appareil · 🔥 nécessite la console Firebase · 🧰 vérification technique (code / logs, pas d'UI) · 🎯 cas limite ou délicat, à ne pas bâcler · 🔧 nécessite un outil Debug à créer (§ 0.6).
- **Hors périmètre v1** : le **24p** et l'**accessibilité** ont chacun un pôle dédié, à ne pas dérouler tant que ces fonctionnalités ne sont pas livrées ; l'**exactitude des statistiques** (pôle 25) s'appuie sur le jeu de données étoffé (#279) : attendus recalés dans `test-data/ATTENDUS.md`.
- **Périmètre actuel** : 408 cas, 70 tickets (#104 à #231, #253 à #260, #268, #270, #275, #277, #279, #294, #296, #297, #298 et #299) plus les lots #248 et #249.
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
| **D-Import** | Jeu de test importé dans la RTDB de test | `gen_rtdb.py` puis import REST des nœuds `/wars`, `/seasons`, `/users`, `/newAllies` (cf. `test-data/IMPORT.md`) ; valeurs de référence : `ATTENDUS.md` | 🔧 T-IMPORT (script d'import REST, aujourd'hui manuel via la console) |
| **C-Membre** | Session joueur Membre (rôle 0) | menu Debug › session par joueur / rôle (ex. 54894 mattias08, équipe 3240 ; ou 71991 AFtt11, équipe 874 : rôle Membre) | 🔧 T-SESSION (session Debug par joueur et rôle) |
| **C-Admin** | Session Admin (rôle 1) | idem (ex. 5052 Guyal ou 26648 Nosta, équipe 874) | 🔧 T-SESSION |
| **C-Leader** | Session Leader MKCentral (rôle 2) | idem (ex. 18595 Larii ou 13963 Marss, équipe 874 ; 28695 Sheidow, 8787 Kuru, équipe 2601 ; 16304 Hope, équipe 3240) | 🔧 T-SESSION |
| **E-Multi** | Équipe avec ≥ 2 rosters mkworld, roster du compte non dernier | équipe 2601 du jeu de test (rosters 3963 sans war, 4217 et 4642), session sur 28695 Sheidow (roster 4642) ou 20230 Fraude (roster 4217, Admin) | 🔧 T-SESSION |
| **E-Mono** | Équipe mono-roster | équipe 874 (roster 3931, ex. 18595 Larii) ou 3240 (roster 4031, ex. 16304 Hope) | 🔧 T-SESSION |
| **C-SansRoster** | Joueur MKCentral sans roster mkworld | ids vérifiés sur MKCentral sans roster mkworld : 17360, 22094, 13110, 4511, 58431 (équipe 874, roster mk8dx seulement ; liste complète : `test-data/JOUEURS_MATRICE.md`) ; matrice : toast « Pas de roster mkworld » ; cas `manuel`/`semi` (le login OAuth reste non simulable) | 🔧 T-SESSION + 🔧 D-SansRoster (§ 0.6) |
| **C-DiscordNonLié** | Compte Discord non lié à MKCentral | session Debug simulant un `discordId` non lié ; sinon `semi` | 🔧 T-SESSION |
| **T-RevokeDiscord** | Outil Debug « Révoquer le token Discord » | menu Debug / Matrice (absent du code) | 🔧 T-RevokeDiscord (§ 0.6) |
| **C-SansAvatar** | Joueurs sans avatar : Hope (16304), mattias08 (54894) | sessions Debug sur 16304 / 54894 (équipe 3240, roster 4031) | 🔧 T-SESSION |
| **S-Matrice** | Mode matrice (compte multi-équipes) | bascule de session Debug entre joueurs du jeu de test (ex. 28695 Sheidow, 20230 Fraude, 18595 Larii) ; profils disponibles : `test-data/JOUEURS_MATRICE.md` | 🔧 T-SESSION |
| **T-Dédiée** | Équipe dédiée aux cas destructifs (saisons, purge, rôles) | équipe 3240 (6 joueurs : 20624, 16304, 54894, 19923, 16291, 4955 ; 4 saisons) ; remise à zéro = réimport de ses nœuds (`/wars/4031`, `/seasons/3240`, `/users/3240`, `/newAllies/3240`) | 🔧 T-IMPORT (réimport par équipe) |
| **I-Neuf** | Installation neuve / données effacées | `adb uninstall` puis `install`, ou `pm clear` | — |
| **I-Ancienne** | Mise à jour par-dessus une ancienne version | `adb install -r` de deux APK successifs | APK ancien à fournir |
| **N-Avion** | Réseau coupé / rétabli, réseau instable | `adb shell cmd connectivity airplane-mode enable|disable` (ou `svc wifi/data`) | — |
| **RC-MinVer** | Remote Config `minimumVersion` > ou ≤ `versionCode` | publication via l'API REST Remote Config | 🔧 T-RC (script de publication) |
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

Règles complémentaires :

1. Ordre des grappes : `G-LECTURE` → `G-WAR` → `G-RESEAU` → `G-SYSTEME` → `G-DESTRUCTIF` ; les parcours du pôle 24 en dernier (ils réimportent tout au départ).
2. Un cas `Prérequis : CT-x.y` n'est lancé que si `CT-x.y` est OK ; sinon il est `bloqué` (non joué).
3. Une anomalie = n° du cas, appareil, version (`Profil › Joueur`), étapes, capture + extrait du dump UI.
4. Aucun cas destructif sur une équipe de production.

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
| `v` | `ok` \| `ko` \| `na` \| `` | verdict (comme avant) |
| `n` | texte | note : écart observé |
| `d` | entier | horodatage ms |
| `by` | `auto` \| `semi` \| `manuel` | **qui a rendu le verdict** (un cas `auto` confirmé par un humain : `semi`) |
| `cap` | chemin / URL | capture d'écran du moment de l'assertion |
| `dump` | texte | extrait du `uiautomator dump` ayant servi à l'assertion |

`m` : `date`, `version`, `tester` (= `agent <modèle>` pour l'agent), `decision`. Clé top-level `x` (facultative) : `{ "CT-x.y": { "etat": "bloque" | "non-execute", "raison": "…" } }` pour les cas que l'agent n'a pas joués (`bloque` : prérequis irréalisable, outil 🔧 manquant ; `non-execute` : cas `manuel`) ; ils restent absents de `r`. Un cas non joué sans entrée `x` (grappe sautée, prérequis KO) est simplement absent. Les clés inconnues sont conservées à l'export.

Le HTML filtre par classe (`auto` / `auto-script` / `semi` / `manuel`) et affiche `by`, `cap` et `dump` quand ils sont présents.

### 0.6 Outils et scripts manquants (à ticketer)

Hors périmètre de ce cahier ; chacun débloque des cas `auto-script` / `auto`.

| Outil | Rôle | Cas concernés |
|---|---|---|
| 🔧 **T-SESSION** — session Debug par joueur et rôle | Se connecter comme un joueur du jeu de test avec le rôle voulu, sans OAuth | prérequis `C-*`, `E-*`, `S-Matrice` (≈ 150 cas) |
| 🔧 **T-IMPORT** — import REST du jeu de test (global et par équipe) | Préparer et remettre à zéro la base de test | `D-Import`, `T-Dédiée`, grappes `G-WAR` / `G-DESTRUCTIF` |
| 🔧 **T-RC** — publication Remote Config | Poser `minimumVersion` | CT-2.1 à CT-2.3 |
| 🔧 **T-2EMU** — lancement de 2 émulateurs | Cas multi-appareils | `A2`, CT-24.2, CT-24.11 |
| 🔧 **T-CONSOLE** — lecture Auth / règles via service account | Pôle 23 et cas 🔥 | CT-23.1, CT-23.2 |
| 🔧 **Vider le DataStore** (menu Debug) | | CT-8.3, CT-15.17 |
| 🔧 **T-RevokeDiscord** — révoquer / invalider le token Discord (menu Debug) | Simuler un token expiré | CT-3.17 |
| 🔧 **D-SansRoster** — joueur de test sans roster mkworld | Ids identifiés dans MKCentral (cf. `JOUEURS_MATRICE.md`) ; reste à simuler une connexion OAuth pour l'un d'eux | `C-SansRoster`, CT-3.12, CT-3.13 |
| ✅ **Créer une war de test** (menu Debug, #281) — en cours ou terminée non validée, résultat, éclairs, pénalité, remplacement | Prépare une war en cours sans saisie manuelle. Passe par l'UI du menu Debug (bottomsheet « Créer une war de test » : terminée ou non, victoire / défaite, éclairs, pénalité, remplacement) ; **écrase sans confirmation** une war en cours existante | cas de war en cours, de validation et de stats |
| 🔧 Réinitialiser l'état d'un joueur (rôle, `currentWar`) | confort, reprise | cas de droits et de reprise |

### 0.7 Limites de l'environnement de test

- **App verrouillée en portrait** : aucun test de rotation ni de paysage.
- **Pas de roster MKWorld** : l'inscription aboutit (Accueil atteint) sans écriture sous `users/` ; la création de war est bloquée par un toast (CT-3.13).
- **Actions réservées à l'admin MKCentral** (renommage de joueur, tag d'équipe, départ de roster, transferts) : le site MKCentral tourne en production, ces cas ne peuvent pas être testés (`manuel`).
- **OAuth Discord réel** : non automatisable ; les cas d'identité passent par la session Debug (`T-SESSION`) ou restent `semi`.
- **24p** et **accessibilité** non gérés : cas regroupés dans deux pôles à part, `manuel` (hors périmètre v1).
- **Rédaction des cas** : les étapes ont été écrites pour un humain ; toutes ne sont pas encore des actions atomiques au sens du § 0.4 (un agent les interprète). Le contrat atomique s'applique aux cas nouveaux ou réécrits ; pas de réécriture globale des 408 cas.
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
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `RC-MinVer`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : la publication de `minimumVersion` (Remote Config) est faite par l'humain, aucun outil REST côté agent
- [ ] OK [ ] KO

### CT-2.2 — Mise à jour requise : boutons  📱 `#116` `#296`
- **Prérequis** : CT-2.1 (dialogue affiché).
- **Étapes** : 1. Appuyer sur « Mettre à jour » ; dump et capture. 2. Revenir à l'app (`adb shell input keyevent KEYCODE_BACK`), la rouvrir si besoin. 3. Appuyer sur « Fermer » ; `adb shell pidof fr.harmoniamk.statsmkworld`.
- **Attendu** : après 1 : le Play Store s'ouvre sur la fiche de l'app (verdict visuel) ; après 3 : l'app n'est plus au premier plan (dump hors de l'app, ou `pidof` vide).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `RC-MinVer`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : dépend de CT-2.1 (`minimumVersion` publié par l'humain) ; l'ouverture du Play Store se juge à la capture
- [ ] OK [ ] KO

### CT-2.3 — Démarrage nominal inchangé  📱 `#116` `#294` `#296`
- **Prérequis** : `minimumVersion` ≤ `versionCode`.
- **Étapes** : 1. `adb shell am force-stop fr.harmoniamk.statsmkworld`. 2. `adb shell monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1`. 3. Attendre l'écran Accueil (dump : texte « Momentum »). 4. Dump UI complet. 5. Profil › « Déconnection » › (dialogue) « Déconnection ». 6. Répéter 1 et 2. 7. Attendre l'écran de connexion (dump).
- **Attendu** : après 3 : le dump contient « Momentum » ; après 4 : il ne contient ni « Mise à jour nécessaire » ni « L'application a besoin d'une mise à jour » ; après 7 : l'écran de connexion est affiché (aucun « Momentum »).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `RC-MinVer`, `C-Leader` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-2.4 — Lancement hors-ligne  📱🎯 `#270` `#296`
- **Étapes** : 1. Session `C-Leader`, Accueil affiché (dump contenant « Momentum »). 2. `adb shell cmd connectivity airplane-mode enable`. 3. `adb shell am force-stop fr.harmoniamk.statsmkworld`. 4. `adb shell monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1`. 5. Attendre 15 s ; dump UI ; capture. 6. `adb shell cmd connectivity airplane-mode disable`.
- **Attendu** : après 5 : le dump contient « Momentum » (Accueil sorti du loader, données Room) et au moins un pseudo de joueur du jeu de test ; il ne contient pas « Mise à jour nécessaire » ; `adb shell pidof fr.harmoniamk.statsmkworld` renvoie un pid (aucun crash).
- **Note #270** : le listener de war en cours est amorcé à vide ; hors ligne, l'Accueil sort du loader avec les données Room. Le constat KO du 20/12 (loader sans fin) est corrigé par #270.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-2.5 — Premier lancement hors-ligne  📱🎯 `#296`
- **Étapes** : 1. `adb uninstall fr.harmoniamk.statsmkworld` puis `adb install` de l'APK debug (`I-Neuf`). 2. `adb shell cmd connectivity airplane-mode enable`. 3. `adb shell monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1`. 4. Attendre 10 s ; dump UI ; capture. 5. `adb shell pidof fr.harmoniamk.statsmkworld`. 6. `adb shell cmd connectivity airplane-mode disable`.
- **Attendu** : après 4 : le dump affiche l'onboarding (« Bienvenue ! », bouton « Suivant ») ; il ne contient pas « Momentum » ; après 5 : un pid est renvoyé (aucun crash, aucun dialogue « … has stopped »). Écart accepté (recette 20/12) : hors ligne, la page OAuth Discord ne s'affiche pas et l'écran reste sur l'onboarding ; aucun message d'erreur n'est exigé.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `I-Neuf`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-2.6 — Mise à jour de l'app avec données existantes  📱🎯 `#296`
- **Étapes** : 1. Installer l'ancienne version, utiliser, puis installer la nouvelle par-dessus (sans désinstaller). 2. Lancer l'app.
- **Attendu** : migration Room et DataStore sans perte ; pas de crash au 1ᵉʳ lancement (schémas `app/schemas/`) ; Accueil et statistiques identiques à avant la mise à jour.
- **Exécution** : `manuel` · **Prérequis réf.** : `I-Ancienne`, `B-Release` · **Grappe** : `G-LECTURE` · **Raison** : l'ancien APK et le build release signé sont fournis par l'humain (aucun APK ancien disponible pour l'agent, § 0.1)
- [ ] OK [ ] KO

### CT-2.7 — Plusieurs versions d'Android  📱 `#296`
- **Étapes** : 1. Créer 4 AVD (`avdmanager`) : Android 9 (minSdk 28), 12, 14 et la dernière ; installer l'APK sur chacun (`adb -s <avd> install -r`). 2. Sur chaque AVD, dérouler le test de fumée (§ 1).
- **Attendu** : sur chaque AVD, tous les cas du test de fumée sont OK, comme sur l'émulateur principal ; aucun crash (`adb -s <avd> logcat -d -s AndroidRuntime` vide) ; la demande de permission de notification n'apparaît que sur Android 13+ (cf. CT-5.3, CT-5.5).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1` (APK installé sur chaque AVD, § 0.1), `C-Leader`, `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : création et pilotage de 4 AVD par l'humain (l'agent ne dispose que de l'appareil fourni)
- [ ] OK [ ] KO

---

## 3. Connexion Discord et inscription

> **Périmètre** : Parcours OAuth, échange de token, inscription MKCentral, rôles à la connexion, déconnexion et appareils partagés.

### CT-3.1 — Un seul échange de token par code  📱🧰 `#189` `#297`
- **Prérequis** : compte Discord lié à un joueur MKCentral, non connecté (`adb shell pm clear fr.harmoniamk.statsmkworld`).
- **Étapes** : 1. `adb logcat -c`. 2. Lancer l'app (`monkey`), parcourir l'onboarding jusqu'à « Connexion via Discord », appuyer sur « Connexion ». 3. **Humain** : autoriser l'app sur Discord. 4. Dès le retour dans l'app (dump contenant « Recherche du profil »), `adb shell input keyevent KEYCODE_BACK`. 5. Rouvrir l'app (`monkey`) ; attendre 15 s ; dump ; capture. 6. Répéter 3 à 5 en remplaçant l'appui sur retour par `adb shell input keyevent KEYCODE_HOME`.
- **Attendu** : après 5 et 6 : le dump contient soit « Tout est prêt ! » puis « Momentum » (inscription reprise), soit « Connexion via Discord » (session réinitialisée) ; il ne contient **pas** « Momentum » avec des listes vides (verdict sur la capture : Accueil sans war ni joueur = KO) ; aucun « Oups ! » dû à un code déjà consommé (un second échange du même code échouerait et afficherait « Oups ! »).
- **Constat recette 20/12** : KO. Après un retour pendant la recherche du joueur, l'app revient connectée mais la base locale est vide. La rotation de l'écran n'est plus testée (app verrouillée en portrait).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : OAuth Discord interactif (identifiants réels) ; l'agent exécute 1 à 2 et 4 à 6, l'humain fait 3 et tranche sur la capture
- [ ] OK [ ] KO

### CT-3.2 — Compte Discord non lié à MKCentral  📱 `#189` `#297`
- **Prérequis** : compte Discord **non** lié à un profil MKCentral.
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld`. 2. Lancer l'app (`monkey`), parcourir l'onboarding, appuyer sur « Connexion ». 3. **Humain** : autoriser l'app avec le compte non lié. 4. Attendre 15 s ; dump ; capture. 5. Appuyer sur « Recommencer » ; dump.
- **Attendu** : après 4 : le dump contient « Oups ! », le texte « Une erreur est survenue durant la recherche de ton profil MKCentral » et le bouton « Recommencer » ; il ne contient plus « Recherche du profil » (pas de blocage) ; après 5 : le dump contient « Connexion via Discord » et le bouton « Connexion » (flux relancé proprement).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf`, `C-DiscordNonLié`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : OAuth Discord interactif (identifiants réels) ; l'humain fait 3, l'agent assert 4 et 5
- [ ] OK [ ] KO

### CT-3.3 — Échec réseau à l'échange du token  📱 `#189` `#297`
- **Prérequis** : compte Discord lié à MKCentral.
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld`. 2. Lancer l'app (`monkey`), parcourir l'onboarding, appuyer sur « Connexion ». 3. **Humain** : valider l'autorisation Discord ; **dès** le retour de la page Discord, l'humain annonce « go ». 4. Sur « go » : `adb shell cmd connectivity airplane-mode enable`. 5. Attendre 20 s ; dump ; capture. 6. `adb shell cmd connectivity airplane-mode disable` ; attendre 5 s. 7. Appuyer sur « Recommencer » ; dump.
- **Attendu** : après 5 : le dump contient « Oups ! » et « Recommencer » (aucun écran figé sur « Recherche du profil », `adb shell pidof fr.harmoniamk.statsmkworld` renvoie un pid) ; après 7 : le dump contient « Connexion via Discord » ; une nouvelle connexion aboutit ensuite (« Tout est prêt ! »).
- **Constat recette 20/12** : KO. On reste bloqué sur « recherche du profil » : aucun écran d'erreur ni bouton de relance.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : OAuth Discord interactif (identifiants réels) et coupure au bon moment, synchronisée avec l'humain ; verdict confirmé sur la capture
- [ ] OK [ ] KO

### CT-3.4 — Configuration et scopes OAuth  🧰 `#189` `#297`
- **Étapes** : 1. `grep -rn "client_id\|redirect_uri" app/src/main/java`. 2. `grep -n "scope" app/src/main/java/fr/harmoniamk/statsmkworld/api/DiscordApi.kt`. 3. Onboarding, appuyer sur « Connexion » ; capture de l'écran d'autorisation Discord (**humain** : lire les permissions affichées).
- **Attendu** : après 1 : seules des occurrences de paramètres (`appendQueryParameter`, `@Field`) alimentées par une constante ou `BuildConfig`, aucune valeur littérale de `client_id` ; après 2 : le seul scope est `identify` ; après 3 : l'écran Discord ne liste que l'accès à l'identité (ni `guilds`, ni `email`).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf` · **Grappe** : `G-LECTURE` · **Raison** : l'écran d'autorisation Discord (3) se lit à la capture ; 1 et 2 sont automatisables
- [ ] OK [ ] KO

### CT-3.5 — Inscription sans `global_name` ni avatar  📱 `#180` `#297`
- **Prérequis** : **l'humain** utilise un vrai compte Discord sans `global_name` ni avatar, lié à un joueur MKCentral (ex. 16304 Hope, 54894 mattias08) ; `C-SansAvatar` ne couvre que les données du jeu RTDB, pas le compte Discord de l'OAuth.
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

### CT-3.8 — Première connexion d'un Membre : rôle  📱🔥 `#177` `#297`
- **Prérequis** : joueur du jeu de test dont le compte Discord est celui de l'humain, absent de `users/{teamId}`.
- **Étapes** : 1. REST : `DELETE users/3240/<id>.json` puis `GET users/3240/<id>.json` (renvoie `null`). 2. `adb shell pm clear fr.harmoniamk.statsmkworld`. 3. Lancer l'app, onboarding, « Connexion » ; **humain** : autoriser l'app. 4. Attendre « Momentum ». 5. REST : `GET users/3240/<id>/role.json`.
- **Attendu** : après 5 : la réponse vaut `0` pour un Membre (`2` si le joueur est leader ou manager MKCentral, ex. 16304 Hope) ; le nœud existe.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : l'OAuth doit se faire avec un compte Discord lié à ce joueur précis (non simulable) ; la session Debug n'exerce pas la création du nœud à la connexion
- [ ] OK [ ] KO

### CT-3.9 — Reconnexion d'un Admin : rôle conservé  📱🔥 `#177` `#294` `#297`
- **Prérequis** : C-Admin (`role = 1` en RTDB).
- **Étapes** : 1. Session `C-Admin` Guyal (5052) : capture Profil (pastille de rôle). 2. Profil › « Se déconnecter » › (dialogue) « Déconnection ». 3. Attendre l'écran de connexion. 4. Se reconnecter avec le même compte Discord (**action humaine**, OAuth). 5. Attendre l'Accueil. 6. Profil : dump + capture. 7. REST : `GET users/874/5052/role.json`.
- **Attendu** : après 7 : la réponse REST vaut `1` ; après 6 : le dump contient « Admin » dans la pastille de rôle (couleur bleue : jugée sur la capture) ; les actions réservées Admin sont encore présentes dans le dump.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `C-Admin`, `Console` · **Grappe** : `G-DESTRUCTIF` · **Raison** : session Admin (Guyal 5052) : le compte Discord de l'appareil n'est pas Admin, reconnexion à faire à la main
- [ ] OK [ ] KO

### CT-3.10 — Reconnexion en pleine war : `currentWar` conservé  📱🔥 `#177` `#256` `#297`
- **Prérequis** : session `C-Leader` (18595 Larii, équipe 874, roster 3931) engagé dans une war en cours (`W-EnCours`).
- **Étapes** : 1. Créer la war de test en cours (Debug / Matrice › « Créer une war de test », non terminée). 2. REST : `GET users/874/18595/currentWar.json` ; noter la valeur. 3. `adb shell pm clear fr.harmoniamk.statsmkworld`. 4. Rouvrir la session Debug sur 18595 ; attendre « Momentum ». 5. Appuyer sur la carte « War en cours » ; dump ; capture. 6. REST : `GET users/874/18595/currentWar.json`.
- **Attendu** : après 2 : valeur non vide ; après 5 : le dump contient « War en cours » et le pseudo « Larii » dans la war, avec les champs de saisie de position actifs (éléments cliquables) ; après 6 : la valeur est identique à celle de 2 (non effacée).
- **Constat recette 20/12** : KO. Le joueur n'est plus dans la war en cours : son score reste affiché correctement mais on ne peut plus lui sélectionner de position.
- **Note #256** : à la synchro puis à l'ouverture de la war en cours, l'engagement `currentWar` des joueurs de la war est rétabli en Room d'après RTDB ; un joueur absent de Room est ajouté (repli MKCentral).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-3.11 — Login avec lecture `users/` en échec  📱🔥 `#177` `#297`
- **Prérequis** : règle RTDB de la base de test refusant temporairement la lecture de `users/` (modifiée par l'humain dans la console).
- **Étapes** : 1. REST : `GET users/3240.json`, noter l'état. 2. **Humain** : poser la règle refusant la lecture de `users/`. 3. `adb shell pm clear fr.harmoniamk.statsmkworld`. 4. Onboarding, « Connexion » ; **humain** : autoriser l'app. 5. Attendre 30 s ; dump ; capture. 6. **Humain** : restaurer la règle. 7. REST : `GET users/3240.json`.
- **Attendu** : après 5 : le dump contient « Oups ! » ou un message d'erreur, et `adb shell pidof fr.harmoniamk.statsmkworld` renvoie un pid (aucun crash) ; après 7 : le contenu de `users/3240` est identique à celui de 1 (aucun nœud écrit ni écrasé).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `Console` · **Grappe** : `G-RESEAU` · **Raison** : OAuth Discord interactif et modification des règles RTDB (console, hors agent)
- [ ] OK [ ] KO

### CT-3.12 — Login sans roster mkworld  📱🔥 `#178` `#297`
- **Prérequis** : compte Discord lié à un joueur MKCentral sans roster mkworld (ids : `test-data/JOUEURS_MATRICE.md`).
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld`. 2. Onboarding, « Connexion » ; **humain** : autoriser l'app. 3. Attendre 30 s ; dump ; capture. 4. REST : `GET users.json?shallow=true`.
- **Attendu** : après 3 : le dump contient « Tout est prêt ! » puis « Momentum » (Accueil atteint, la connexion n'est pas refusée) et `adb shell pidof fr.harmoniamk.statsmkworld` renvoie un pid (pas de crash) ; après 4 : `users.json?shallow=true` n'a aucune clé nouvelle (aucun nœud créé).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `I-Neuf`, `D-Import`, `C-SansRoster`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : le login OAuth d'un joueur sans roster mkworld n'est pas simulable (`D-SansRoster` à ticketer) ; repasser en `auto-script` une fois un outil de session fourni
- [ ] OK [ ] KO

### CT-3.13 — Joueur sans roster MKWorld : aucune écriture RTDB parasite  📱🔥 `#166` `#178` `#186` `#297`
- **Prérequis** : **C-SansRoster**.
- **Étapes** : 1. REST : `GET users.json?shallow=true` et `GET newAllies.json?shallow=true` ; noter les clés. 2. `adb shell pm clear fr.harmoniamk.statsmkworld`. 3. Onboarding, « Connexion » ; **humain** : autoriser l'app avec le compte sans roster. 4. Attendre 30 s ; dump ; capture. 5. REST : `GET users.json?shallow=true` et `GET newAllies.json?shallow=true`. 6. Démarrer une war (Accueil › nouvelle war) ; dump immédiatement.
- **Attendu** : après 4 : le dump contient « Tout est prêt ! » puis « Momentum » (Accueil atteint) ; après 5 : mêmes clés qu'en 1 (aucune écriture RTDB parasite) ; après 6 : le toast « Impossible de démarrer la war : tu n'as pas de roster mkworld » est dans le dump (pas de war créée).
- **Remarque** : Remplace les cas « Accueil / Démarrer / Rafraîchir sans roster » : l'app se lance sans roster mais rien n'est écrit sous `users/` ; la création de war est bloquée.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf`, `D-Import`, `C-SansRoster` · **Grappe** : `G-LECTURE` · **Raison** : OAuth Discord interactif (identifiants réels) ; toast asserté par l'agent ; capture de l'Accueil à juger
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
- **Attendu** : après 2 : le dump contient « Bienvenue sur Stats MKWorld ! » et « Suivant » ; après 3 et 4 : les titres « Autoriser l'ouverture des liens » (Android 12+), « Autoriser les notifications » (Android 13+) puis « Connexion via Discord » s'affichent dans l'ordre ; sur chaque page animée, les deux captures espacées montrent l'animation à des étapes différentes (animations toujours en boucle : verdict visuel).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `I-Neuf`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE` · **Raison** : les animations en boucle se jugent à la comparaison des captures ; les titres de pages sont assertés par l'agent
- [ ] OK [ ] KO

### CT-3.16 — Utilisateur multi-profils / appareil partagé  📱 `#297`
- **Étapes** : 1. Session `C-Leader` Larii (18595, équipe 874) ; Accueil : dump → `avant.xml`. 2. Profil › « Se déconnecter » › (dialogue) « Déconnection ». 3. Attendre l'écran de connexion. 4. Ouvrir la session Debug de Hope (16304, équipe 3240, `C-Membre`) ; attendre « Momentum ». 5. Accueil, Profil, liste des wars : dump à chaque écran.
- **Attendu** : après 5 : aucun dump ne contient « Larii » ni un adversaire ou allié propre à l'équipe 874 repéré dans `avant.xml` ; le dump du Profil contient « Hope ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `C-Membre`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.17 — Token Discord expiré  📱🔥🎯🔧 `#297`
- **Prérequis** : Debug / Matrice › « Révoquer le token Discord » (🔧 `T-RevokeDiscord`, absent du code, § 0.6).
- **Étapes** : 1. Session `C-Leader` ; Accueil : dump → `avant.xml`. 2. Debug / Matrice › « Révoquer le token Discord ». 3. Profil › « Rafraîchir les données » ; attendre 20 s ; dump ; capture. 4. `adb shell pidof fr.harmoniamk.statsmkworld`. 5. Revenir à l'Accueil ; dump.
- **Attendu** : après 4 : un pid (aucun crash) ; après 3 : un message d'erreur ou la proposition de se reconnecter est dans le dump ; après 5 : le dump contient « Momentum » et les mêmes pseudos que `avant.xml` (données locales conservées).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `T-RevokeDiscord`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.18 — Appui sur le lien de retour Discord deux fois  📱🎯 `#297`
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld` ; lancer l'app (`monkey`) ; attendre « Suivant ». 2. `adb shell am start -a android.intent.action.VIEW -d "https://statsmkworld.com/?code=CODE_TEST_1" fr.harmoniamk.statsmkworld`. 3. Attendre 15 s ; dump → `un.xml`. 4. Appuyer sur « Recommencer » ; dump. 5. Rejouer la commande de 2 (même code `CODE_TEST_1`). 6. Attendre 15 s ; dump → `deux.xml`.
- **Attendu** : après 3 : `un.xml` contient « Oups ! » et « Recommencer » ; après 4 : le dump contient « Connexion via Discord » ; après 6 : `deux.xml` contient « Oups ! » et « Recommencer », sans « Momentum » (pas de session créée ni de rejeu réussi du code).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `I-Neuf`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-3.19 — Déconnexion : données vidées  📱🧰 `#191` `#297`
- **Prérequis** : session `C-Leader` (18595 Larii) avec une war en cours.
- **Étapes** : 1. Créer la war de test en cours (Debug / Matrice › « Créer une war de test »). 2. Profil : activer « Multi-roster » et « Notifications » (dump après chaque bascule). 3. `adb shell run-as fr.harmoniamk.statsmkworld ls databases files files/datastore` → `avant.txt`. 4. Profil › « Se déconnecter » › (dialogue) « Déconnection ». 5. Attendre l'écran de connexion. 6. Même commande qu'en 3 → `apres.txt`. 7. Se reconnecter en session `C-Leader` ; Profil : dump.
- **Attendu** : après 3 : `avant.txt` liste la base Room et les fichiers DataStore/protos ; après 6 : plus de base Room ni de fichier de préférence ou de proto joueur / équipe / war en cours (liste vide ou fichiers vierges) ; après 7 : les interrupteurs « Multi-roster » et « Notifications » sont revenus à leur valeur par défaut (dump), aucune war en cours sur l'Accueil.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.20 — Reconnexion avec un autre compte  📱 `#191` `#297`
- **Prérequis** : CT-3.19 (déconnexion faite, écran de connexion affiché) ; second joueur du jeu de test en session Debug.
- **Étapes** : 1. Après CT-3.19, ouvrir la session Debug de Hope (16304, équipe 3240, `C-Membre`). 2. Attendre « Momentum » ; dump ; capture. 3. Profil : dump (état des interrupteurs).
- **Attendu** : après 2 : le dump ne contient pas « War en cours » (aucune war héritée de Larii) ; après 3 : « Multi-roster » et « Notifications » à leur valeur par défaut, comme après une installation neuve ; le dump ne contient pas « Larii ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.21 — Retour depuis Signup : quitte l'app  📱 `#191` `#297`
- **Étapes** : 1. Session `C-Leader`. 2. Profil › « Se déconnecter » (seul point de déconnexion : `onDisconnect` n'est câblé que sur Profil) › (dialogue) « Déconnection ». 3. Attendre l'écran de connexion ; dump. 4. `adb shell input keyevent KEYCODE_BACK`. 5. Attendre 3 s ; `adb shell pidof fr.harmoniamk.statsmkworld` ; `adb shell dumpsys activity activities | grep -c "mResumedActivity.*statsmkworld"`.
- **Attendu** : après 3 : le dump contient « Bienvenue sur Stats MKWorld ! » ou « Connexion via Discord » (aucun « Momentum ») ; après 5 : `pidof` vide ou l'app n'est plus l'activité au premier plan (compte = 0) ; aucun écran authentifié vide n'est apparu (dump à 4 + 1 s sans « Momentum »).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.22 — Déconnexion : confirmation  📱🎯 `#268` `#294` `#297`
- **Étapes** : 1. Session `C-Leader`, Profil ; dump. 2. Appuyer sur « Se déconnecter » ; dump UI. 3. Appuyer sur « Retour » ; dump. 4. Appuyer de nouveau sur « Se déconnecter », puis sur « Déconnection » (bouton du dialogue). 5. Attendre l'écran de connexion ; dump. 6. `adb shell run-as fr.harmoniamk.statsmkworld ls databases files` (build debug).
- **Attendu** : après 2 : le dump contient « Es-tu sûr(e) de vouloir te déconnecter ? » ; après 3 : le dialogue est fermé, Profil toujours affiché ; après 5 : l'écran de connexion est affiché (aucun « Momentum ») ; après 6 : plus de base locale ni de fichier de session (cf. CT-3.19). Se reconnecter ensuite par OAuth Discord relève de l'humain.
- **Note #268** : le code OAuth consommé est abandonné à la déconnexion (`RootScreen`) ; plus de retour sur la page d'erreur d'inscription.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `X-Locale` (langue app = fr, `--locales fr`), `C-Leader` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-3.23 — Déconnexion pendant une war en cours  📱🔥🎯 `#297`
- **Prérequis** : session `C-Leader` (18595 Larii, équipe 874, roster 3931).
- **Étapes** : 1. Créer la war de test en cours (Debug / Matrice › « Créer une war de test », non terminée). 2. REST : `GET currentWars/3931.json` → `avant.json`. 3. Profil › « Se déconnecter » › (dialogue) « Déconnection ». 4. Attendre l'écran de connexion. 5. REST : `GET currentWars/3931.json` → `apres.json`. 6. Rouvrir la session Debug sur 18595 ; attendre « Momentum ». 7. Dump de l'Accueil ; capture.
- **Attendu** : après 5 : `apres.json` est identique à `avant.json` (war non détruite côté Firebase) ; après 7 : le dump contient « War en cours » (war de nouveau suivie, cf. CT-3.10).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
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

### CT-4.4 — Purge unique : war supprimée côté Firebase  📱🔥 `#104` `#144` `#298`
- **Étapes** : 1. Session `T-Dédiée` / `C-Leader` : 16304 Hope (équipe 3240, roster 4031). 2. Stats équipe, « Tout l'historique » : dump (nombre de wars). 3. REST : `GET <RTDB_URL>/wars/4031.json?shallow=true` ; retenir une clé `<warId>`. 4. REST : `DELETE <RTDB_URL>/wars/4031/<warId>.json` (`Console`). 5. Profil › « Rafraîchir les données ». 6. Attendre la fin de la synchro (dump : plus de « Récupération… »). 7. Stats équipe, « Tout l'historique » : dump. 8. REST : `GET <RTDB_URL>/wars/4031.json?shallow=true`. 9. Remise à zéro : réimporter `/wars/4031` (`T-Dédiée`).
- **Attendu** : après 2 : **430** wars ; après 7 : **429** wars (la war supprimée a disparu, les 429 autres sont conservées) ; après 8 : la clé `<warId>` est absente et le nœud compte 429 clés.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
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
- **Attendu** : le dialogue affiche, dans cet ordre, parmi « Récupération du joueur… », « Récupération de l'équipe… », « Récupération des allies… », « Récupération des adversaires… », « Récupération des wars… », « Récupération des saisons… », puis « Synchronisation terminée » ; le dernier dump ne contient aucun de ces libellés (dialogue fermé).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : certaines étapes durent moins d'une seconde et échappent à un dump (≈ 1 s par dump) : l'ordre des étapes se juge sur la vidéo
- [ ] OK [ ] KO

### CT-4.8 — Synchro coupée : wars, saisons, alliés conservés  📱 `#229` `#190` `#298`
- **Étapes** : 1. Session `T-Dédiée` / `C-Leader` : 16304 Hope (équipe 3240). 2. Relever (dumps) : nombre de wars (Stats équipe, « Tout l'historique »), entrées du menu de saison de l'Accueil, nombre d'alliés (Profil › Équipe › « Alliés »). 3. `adb shell cmd connectivity airplane-mode enable`. 4. Profil › « Rafraîchir les données ». 5. Attendre 20 s (lecture RTDB bornée à 10 s) ; dump. 6. `adb shell cmd connectivity airplane-mode disable`. 7. Mêmes relevés qu'en 2.
- **Attendu** : après 5 : le dump ne contient plus aucun libellé « Récupération… » (dialogue **fermé**) ; après 7 : **430** wars, **4** saisons, **6** alliés, identiques à 2 (rien de vidé). Message d'échec : voir CT-4.14.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `N-Avion` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-4.9 — Allié devenu membre : plus de doublon  📱🔥 `#229` `#226` `#298`
- **Étapes** : 1. Session `T-Dédiée` / `C-Leader` : 16304 Hope (équipe 3240). 2. REST : `PUT <RTDB_URL>/newAllies/3240/4955.json` avec `{"id":"4955","role":0,"discordId":"","name":"Xiconnu/Orochi"}` (4955 est déjà membre du roster 4031). 3. Profil › « Rafraîchir les données » ; attendre la fin (dump : plus de « Récupération… »). 4. Profil › Équipe › « Alliés » : dump. 5. REST : `GET <RTDB_URL>/newAllies/3240/4955.json`. 6. `adb shell cmd connectivity airplane-mode enable` ; Profil › « Rafraîchir les données » ; attendre 20 s ; `airplane-mode disable`. 7. Profil › Équipe › « Alliés » : dump. 8. Remise à zéro : réimporter `/newAllies/3240` (`T-Dédiée`).
- **Attendu** : après 4 : « Xiconnu/Orochi » n'apparaît **pas** dans « Alliés » (il est Membre : présent dans la liste des membres du Profil › Équipe, une seule fois) ; après 5 : la réponse est `null` (nœud doublon nettoyé) ; après 7 : la liste des alliés est identique à celle de 4 (échec de lecture : listes **intactes**).
- **Constat recette 20/12** : L'ancienne version (suppression d'un allié dans `newAllies`) n'avait pas de sens : un allié ne disparaît jamais, il devient Membre en rejoignant le roster.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console`, `N-Avion` · **Grappe** : `G-DESTRUCTIF`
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

### CT-4.12 — Échec de synchro en mode matrice  📱 `#230` `#298`
- **Prérequis** : accès Debug (Profil › « Debug / Matrice »).
- **Étapes** : 1. Session `S-Matrice` (18595 Larii), Profil › « Debug / Matrice ». 2. Taper « 99999999 » (id MKCentral inexistant) dans le champ d'id joueur. 3. Appuyer sur « Entrer dans la matrice » ; captures à 0,5 s, 1 s, 2 s (toast éphémère). 4. Attendre 15 s ; dump. 5. Variante réseau : `adb shell cmd connectivity airplane-mode enable` ; taper « 28695 » ; « Entrer dans la matrice » ; captures à 0,5 s, 1 s, 2 s ; attendre 20 s ; dump ; `airplane-mode disable`.
- **Attendu** : après 3 et 5 : une capture montre un toast « Échec de la synchro (étape … » et aucune ne montre « Matrice activée » ; après 4 et 5 : le dump contient le bouton « Entrer dans la matrice » et le champ d'id (mode matrice **non** activé), pas « Sortir de la matrice ».
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice`, `N-Avion` · **Grappe** : `G-RESEAU` · **Raison** : toast éphémère absent du dump UI : à juger sur capture
- [ ] OK [ ] KO

### CT-4.13 — Mode matrice nominal  📱 `#230` `#144` `#294`
- **Étapes** : 1. Session `S-Matrice` quelconque, Profil › « Debug / Matrice ». 2. Taper « 28695 » dans le champ d'id joueur. 3. Appuyer sur « Entrer dans la matrice » ; capture immédiate (toast éphémère). 4. Attendre la fin de la synchro (dump : plus de texte « Récupération… »). 5. Dump UI de la page Debug. 6. Appuyer sur « Sortir de la matrice ». 7. Attendre la fin de la synchro, dump UI.
- **Attendu** : après 3 : la capture montre le toast « Matrice activée » ; après 5 : le bouton affiche « Sortir de la matrice » et le champ d'id a disparu ; pendant 3-4 la séquence « Récupération du joueur… » → « … des wars… » → « Terminé » n'apparaît qu'**une fois** ; après 7 : le bouton affiche « Entrer dans la matrice » et le champ d'id est revenu.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `S-Matrice` · **Grappe** : `G-RESEAU` · **Raison** : toast éphémère absent du dump UI : à juger sur capture
- [ ] OK [ ] KO

### CT-4.14 — Échec de rafraîchissement du Profil : message  📱 `#230` `#190` `#298`
- **Étapes** : 1. Session `C-Leader` : 18595 Larii ; Stats équipe, « Tout l'historique » : dump (nombre de wars). 2. `adb shell cmd connectivity airplane-mode enable`. 3. Profil › « Rafraîchir les données » ; captures à 1 s, 2 s, 4 s, 8 s (toast éphémère). 4. Attendre 20 s ; dump. 5. `adb shell cmd connectivity airplane-mode disable`. 6. Stats équipe, « Tout l'historique » : dump.
- **Attendu** : après 3 : une capture montre le toast « Échec de la synchronisation, réessaie plus tard » ; après 4 : le dump ne contient aucun libellé « Récupération… » (dialogue **fermé**) ; après 6 : **440** wars, comme en 1 (wars locales toujours là).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : le message est un toast éphémère absent du dump UI : à juger sur capture ; le reste est assertable
- [ ] OK [ ] KO

### CT-4.15 — Rafraîchir les données : nominal  📱 `#294`
- **Étapes** : 1. Session `C-Leader`, Stats équipe : noter le nombre de wars (dump). 2. Profil › « Rafraîchir les données » ; dump immédiat. 3. Attendre la fin (dump : plus de « Récupération… »). 4. Stats équipe : dump. 5. Alliés : dump de la liste.
- **Attendu** : après 2 : un indicateur de progression (« Récupération… ») est présent ; après 4 : nombre de wars identique à l'étape 1 (**440** sur tout l'historique) ; après 5 : aucun pseudo d'allié en double.
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-4.16 — Rafraîchir : double appui  📱🎯 `#298`
- **Étapes** : 1. Session `C-Leader` : 18595 Larii ; Profil ; `adb logcat -c`. 2. Relever dans le dump les bornes de « Rafraîchir les données ». 3. Enchaîner 4 appuis sur ce centre en une seule commande : `adb shell "input tap <x> <y>; input tap <x> <y>; input tap <x> <y>; input tap <x> <y>"`, avec captures à 0,5 s, 1 s, 2 s, 4 s. 4. Attendre la fin (dump : plus de « Récupération… »), puis 10 s de plus. 5. `adb shell pidof fr.harmoniamk.statsmkworld` ; `adb logcat -d -s AndroidRuntime`. 6. Stats équipe, « Tout l'historique » : dump.
- **Attendu** : après 4 : le dialogue est fermé (aucun libellé « Récupération… ») ; après 5 : un pid est renvoyé, logcat `AndroidRuntime` vide ; après 6 : **440** wars ; les captures de 3 ne montrent **aucun** toast « Échec de la synchronisation » et un seul dialogue de synchro.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : l'absence de toast d'erreur parasite (éphémère, hors dump) se juge sur les captures ; crash, dialogue et valeurs sont assertés par l'agent
- [ ] OK [ ] KO

### CT-4.17 — Rafraîchir : coupure réseau en cours  📱🎯 `#259` `#298`
- **Étapes** : 1. Session `C-Leader` : 18595 Larii ; Profil ; relever les bornes de « Rafraîchir les données ». 2. En une seule commande : `adb shell "input tap <x> <y>; cmd connectivity airplane-mode enable"`. 3. Captures à 1 s, 2 s, 4 s, 8 s ; puis, toutes les 2 s pendant 30 s, un dump (réseau **toujours coupé**). 4. `adb shell cmd connectivity airplane-mode disable`. 5. Stats équipe, « Tout l'historique » : dump.
- **Attendu** : au plus **25 s** après 2, et réseau toujours coupé, le dump ne contient plus aucun libellé « Récupération… » (pas de blocage jusqu'au retour du réseau) ; une capture montre le toast « Échec de la synchronisation, réessaie plus tard » ; après 5 : **440** wars (données locales conservées, cf. CT-4.8). Si « Synchronisation terminée » est apparu avant la coupure, le cas est non concluant : le rejouer.
- **Constat recette 20/12** : KO. On reste bloqué sur la popup de synchro jusqu'au retour du réseau.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `N-Avion`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-RESEAU` · **Raison** : toast éphémère absent du dump UI : à juger sur capture ; la fermeture du dialogue est assertée par l'agent
- [ ] OK [ ] KO

### CT-4.18 — Transferts : rôles des membres conservés  📱🔥 `#163` `#298`
- **Étapes** : 1. Session `T-Dédiée` / `C-Leader` : 16304 Hope (équipe 3240, roster 4031). 2. REST : `GET <RTDB_URL>/users/3240/16304/role.json` (Leader). 3. REST : `PUT <RTDB_URL>/users/3240/54894/role.json` avec `1` (mattias08 passé Admin ; membre du roster mkworld). 4. Profil › « Rafraîchir les données » ; attendre la fin (dump : plus de « Récupération… »). 5. REST : `GET` des rôles `users/3240/16304/role.json` et `users/3240/54894/role.json`. 6. Remise à zéro : réimporter `/users/3240` (`T-Dédiée`).
- **Attendu** : après 2 : `2` ; après 5 : `2` pour 16304 et `1` pour 54894 (rôles **inchangés**, aucune remise à `0`).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `T-Dédiée`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-4.19 — Synchro journalière (worker) : délai et exécution  🧰 `#203` `#298`
- **Étapes** : 1. `adb shell settings put global auto_time 0` ; régler l'heure de l'émulateur à **02:30** (`X-Horloge`). 2. `adb shell pm clear fr.harmoniamk.statsmkworld` ; session `C-Leader`, notifications activées (Profil). 3. `adb shell dumpsys jobscheduler | grep -B2 -A12 UpdateDataWorker` : relever `<jobId>` et « Minimum latency ». 4. Refaire 1 à 3 avec l'heure à **10:00**. 5. `adb shell cmd jobscheduler run -f fr.harmoniamk.statsmkworld <jobId>` ; attendre 30 s. 6. `adb shell dumpsys notification --noredact | grep "Données mises à jour"`. 7. Restaurer l'heure (`auto_time 1`).
- **Attendu** : après 3 : latence initiale ≈ **2 h** (le worker vise 4 h : `(24 + 4 − heure) % 24`) ; après 4 : ≈ **18 h** ; après 5 : le job passe à l'état en cours puis terminé (`dumpsys jobscheduler`, sans erreur) ; après 6 : la notification « Données mises à jour » est présente (notifications actives) ; le job est contraint au réseau connecté.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `X-Horloge` · **Grappe** : `G-SYSTEME` · **Raison** : l'exécution quotidienne réelle est remplacée par un lancement forcé du job (`cmd jobscheduler run -f`)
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

### CT-5.4 — Notifications : refus définitif → popup réglages  📱 `#114` `#299`
- **Étapes** : 1. `adb shell pm clear fr.harmoniamk.statsmkworld` ; session `C-Membre` (54894 mattias08) ; Profil. 2. Appuyer sur la ligne « Notifications » ; appuyer sur « Ne pas autoriser ». 3. Appuyer de nouveau sur « Notifications » ; appuyer sur « Ne pas autoriser » (2ᵉ refus : définitif). 4. Appuyer une 3ᵉ fois sur « Notifications » ; dump. 5. Appuyer sur « Ouvrir les paramètres » ; dump ; `adb shell input keyevent KEYCODE_BACK`. 6. Signup : `adb shell pm clear fr.harmoniamk.statsmkworld` ; `adb shell pm set-permission-flags fr.harmoniamk.statsmkworld android.permission.POST_NOTIFICATIONS user-set user-fixed` ; lancer l'app (`monkey`) et avancer comme en CT-5.1 (étapes 2 à 4) ; appuyer sur « Activer » ; attendre 3 s ; dump.
- **Attendu** : après 4 : aucun dialogue système ; le dump contient « Activer les notifications », « Tu dois activer les notifications dans les paramètres » et « Ouvrir les paramètres » ; après 5 : le dump est celui des réglages de l'app (paquet `com.android.settings`) ; après 6 : aucun popup, le dump contient « Connexion via Discord » (passage à l'étape suivante **sans popup** : comportement confirmé par `SignupScreen`, qui enchaîne vers l'authentification).
- **Limite** : la branche « réglages » de Signup avec le drapeau « déjà demandée » posé n'est pas atteignable seule (le DataStore est vidé à la déconnexion et `pm clear` vide aussi le drapeau) ; l'étape 6 couvre le refus définitif système (drapeau `user-fixed`), qui passe par le même retour vers l'authentification.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre`, `I-Neuf`, `X-Locale` (langue app = fr, `--locales fr`) · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-5.5 — Notifications : Android ≤ 12 inchangé  📱 `#114` `#299`
- **Étapes** : 1. Appareil Android ≤ 12 (API ≤ 32) : installer l'APK debug, `pm clear`. 2. Onboarding : à « Autoriser les notifications », appuyer sur « Activer » ; vérifier qu'aucun dialogue système n'apparaît et que « Connexion via Discord » s'affiche. 3. Session connectée, Profil : appuyer sur « Notifications » (désactiver), puis de nouveau (activer) ; dump après chaque appui.
- **Attendu** : après 2 : pas de dialogue de permission, passage direct à l'authentification ; après 3 : l'interrupteur bascule `checked=false` puis `checked=true`, sans dialogue ni popup.
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `I-Neuf` · **Grappe** : `G-LECTURE` · **Raison** : exige un AVD Android ≤ 12 absent du catalogue § 0.1 (l'émulateur de recette est en API 33+) ; à jouer sur un appareil ou un AVD ancien
- [ ] OK [ ] KO

### CT-5.6 — Interrupteur Notifications  📱 `#299`
- **Prérequis** : Android 13+, permission accordée.
- **Étapes** : 1. `adb shell pm grant fr.harmoniamk.statsmkworld android.permission.POST_NOTIFICATIONS` ; session `C-Membre` (54894 mattias08) ; Profil › ligne « Notifications » ; dump. 2. Appuyer sur la ligne « Notifications » ; dump. 3. Appuyer de nouveau ; dump. 4. Appuyer une 3ᵉ fois ; dump. 5. `adb shell run-as fr.harmoniamk.statsmkworld sh -c 'cat files/datastore/datastore.preferences_pb | grep -a -A1 notificationsEnabled'`.
- **Attendu** : le `Switch` de la ligne « Notifications » vaut `checked=true` après 1 (défaut), `false` après 2, `true` après 3, `false` après 4 ; aucun dialogue ni popup ; après 5 : la clé `notificationsEnabled` est présente. Cas de permission : CT-5.3 et CT-5.4.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-5.7 — Notifications coupées depuis les réglages Android  📱🎯 `#299`
- **Prérequis** : CT-5.6 (permission accordée, interrupteur actif).
- **Étapes** : 1. `adb shell pm grant fr.harmoniamk.statsmkworld android.permission.POST_NOTIFICATIONS` ; session `C-Membre` ; Profil ; dump (interrupteur « Notifications » actif). 2. `adb shell am start -a android.settings.APP_NOTIFICATION_SETTINGS --es android.provider.extra.APP_PACKAGE fr.harmoniamk.statsmkworld` ; dump. 3. Appuyer sur le premier interrupteur (`android:id/switch_widget`, notifications de l'app) pour le passer à `checked=false` ; dump. 4. `adb shell input keyevent KEYCODE_BACK` jusqu'au retour dans l'app (ou `monkey -p fr.harmoniamk.statsmkworld -c android.intent.category.LAUNCHER 1`) ; attendre « Réglages » ; dump. 5. Remise à zéro : refaire 2 et 3 pour réactiver, ou `pm grant`.
- **Attendu** : après 1 : `checked=true` sur la ligne « Notifications » ; après 3 : interrupteur des réglages système `checked=false` ; après 4 : le `Switch` de la ligne « Notifications » vaut `checked=false` (état réel relu au retour au premier plan).
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Membre` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-5.8 — Ouverture depuis une notification  📱 `#270` `#299`
- **Prérequis** : notifications activées (CT-5.6) ; synchro de nuit déclenchée à la main.
- **Étapes** : 1. `adb shell pm grant fr.harmoniamk.statsmkworld android.permission.POST_NOTIFICATIONS` ; session `C-Leader` (18595 Larii) ; Profil : vérifier « Notifications » actif. 2. `adb shell dumpsys jobscheduler | grep -B2 -A12 fr.harmoniamk.statsmkworld` (WorkManager enregistre des jobs `androidx.work.impl.background.systemjob.SystemJobService` sans nom de worker : prendre le job de ce service pour le package, celui de `UpdateDataWorker` si plusieurs, sinon le plus récent) : relever `<jobId>`. 3. `adb shell am force-stop fr.harmoniamk.statsmkworld`, puis `adb shell cmd jobscheduler run -f fr.harmoniamk.statsmkworld <jobId>` ; attendre 30 s. 4. `adb shell cmd statusbar expand-notifications` ; dump. 5. Appuyer sur la notification « Données mises à jour » (titre « Stats MKWorld ») ; attendre 5 s ; dump ; `adb shell dumpsys notification --noredact | grep "Données mises à jour"`. 6. Variante en arrière-plan : lancer l'app (Profil), `adb shell input keyevent KEYCODE_HOME`, rejouer 3 (sans `force-stop`) et 4, appuyer sur la notification ; dump.
- **Attendu** : après 4 : le dump contient « Stats MKWorld » et « Données mises à jour » ; après 5 : l'app est au premier plan (paquet `fr.harmoniamk.statsmkworld`), le dump contient « Momentum » (Accueil), et la notification a disparu (`grep` vide : fermée au clic) ; après 6 : l'app revient au premier plan (paquet `fr.harmoniamk.statsmkworld` dans le dump).
- **Constat recette 20/12** : KO. L'app ne s'ouvre pas au clic sur la notification (rien ne se passe).
- **Note #270** : la notification porte un `PendingIntent` (immuable) vers `MainActivity` et se ferme au clic.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

---

## 6. Accueil

> **Périmètre** : Carte de salutation, momentum, chiffres clés, bandeau de série, dernières wars, bannière « En direct » et réactivité.

### CT-6.1 — Joueur avec roster : war live affichée  📱 `#166` `#165`
- **Prérequis** : war en cours pour l'équipe.
- **Étapes** : 1. Ouvrir l'Accueil.
- **Attendu** : la bannière de **war en cours** s'affiche avec score et écart.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.2 — Accueil réactif aux wars synchronisées  📱 `#200`
- **Prérequis** : A1 sur l'Accueil ; A2 pour valider une war (ou Console + synchro).
- **Étapes** : 1. Laisser A1 sur l'Accueil sans toucher. 2. Valider une war depuis A2. 3. Déclencher/attendre la synchro sur A1.
- **Attendu** : la war apparaît dans les **résultats récents** et les **stats** de l'Accueil **sans** changer d'écran ni de filtre.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `Console` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.3 — Filtres de l'Accueil inchangés  📱 `#200`
- **Étapes** : 1. Changer de saison. 2. Basculer Amicales / Officielles. 3. Revenir.
- **Attendu** : chaque changement met l'écran à jour immédiatement, **sans** double rafraîchissement visible ni clignotement.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.4 — Position moyenne : jamais « 0 »  📱 `#160`
- **Prérequis** : joueur ayant couru des manches avec positions 1 puis 2 (jeu de test).
- **Étapes** : 1. Accueil : tuile « position moyenne ».
- **Attendu** : **1,5** (et non « 0 » ni plage « 4 - 5 »).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.5 — Forme récente : moyenne décimale  📱 `#183`
- **Prérequis** : positions 3, 4, 4, 5, 4, 4, 3, 4, 4, 4 sur les 10 dernières courses (ou jeu équivalent).
- **Étapes** : 1. Accueil › **Forme récente**.
- **Attendu** : **3,9** (et non « 3 ») ; le delta de forme est cohérent avec les moyennes décimales.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.6 — Cellule de war à jour (liste Accueil)  📱 `#201`
- **Prérequis** : A1 sur l'Accueil (résultats récents) ; A2.
- **Étapes** : 1. Depuis A2, ajouter une **pénalité** ou corriger une course d'une war récente. 2. Synchroniser A1.
- **Attendu** : la cellule de la war sur A1 affiche le **nouveau score et écart** sans quitter l'écran.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.7 — Carte de salutation  📱
- **Étapes** : 1. Lire la carte. 2. Appuyer dessus.
- **Attendu** : « Salut, [prénom] », photo ou initiales, nom d'équipe ; ouvre le Profil.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.8 — Bascule Moi / Équipe  📱 `#294`
- **Étapes** : 1. Session `C-Leader` Larii (18595), attendre l'Accueil. 2. Appuyer sur « Équipe » ; dump UI. 3. Appuyer sur « Moi » ; dump UI. 4. Répéter 2 et 3 deux fois. 5. Comparer les dumps entre eux.
- **Attendu** : dump « Équipe » : saison 4 à 105 wars, 55-0-50, 52,38 % (ATTENDUS.md, équipe 874) ; dump « Moi » : valeurs de Larii (section « joueur de référence Larii » d'ATTENDUS.md) ; Momentum, chiffres clés, série et 3 dernières wars **différents** entre les deux dumps ; chaque dump « Équipe » (resp. « Moi ») est identique au précédent de même scope ; 3ᵉ chiffre clé : % de courses gagnées en « Équipe », position moyenne en « Moi ».
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.9 — Momentum : fenêtre 5 / 10  📱
- **Étapes** : 1. Alterner « 5 dernières » / « 10 dernières ».
- **Attendu** : le nombre de pastilles et la courbe suivent la fenêtre ; couleurs vert/blanc/rouge = victoire/nul/défaite.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-6.10 — Momentum : moins de wars que la fenêtre  📱🎯
- **Prérequis** : 3 wars seulement sur la période.
- **Étapes** : 1. Choisir « 10 dernières ».
- **Attendu** : 3 pastilles, pas d'évolution trompeuse inventée, pas de crash sur la courbe (3 points).
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-6.11 — Momentum : une seule war  📱🎯
- **Étapes** : 1. Période ne contenant qu'une war.
- **Attendu** : courbe dégénérée sans crash ; indicateur d'évolution masqué ou neutre.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.12 — Indicateur d'évolution : libellé de référence  📱
- **Étapes** : 1. Saison sélectionnée : lire le libellé. 2. « Tout l'historique » : relire.
- **Attendu** : « vs moyenne de la saison » puis « vs moyenne globale » ; flèche ↗ verte à la hausse, ↘ rouge à la baisse.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.13 — Chiffres clés  📱
- **Étapes** : 1. Comparer winrate, score moyen et 3ᵉ valeur avec Stats (même période).
- **Attendu** : valeurs identiques à celles du pôle Stats pour la même saison.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.14 — Bandeau de série : victoires et défaites  📱
- **Étapes** : 1. Équipe sur série de victoires (≥ 2) : lire le bandeau. 2. Après une défaite : relire.
- **Attendu** : flamme verte « Série de N victoires » + record ; après une défaite, flamme rouge « Série de 1 défaite » ; un nul remet à zéro (bandeau masqué).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.15 — Trois dernières wars : Moi vs Équipe  📱
- **Étapes** : 1. Vue Équipe : noter les 3 wars. 2. Vue Moi : relire. 3. « Voir tout » dans chaque vue.
- **Attendu** : Moi = uniquement les wars jouées par soi ; message « Tu n'as participé à aucune war sur cette période » si aucune ; « Voir tout » : liste filtrée sur soi (Moi) ou complète (Équipe).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.16 — Bannière « En direct » : reprise  📱
- **Étapes** : 1. War en cours, quitter l'écran de war. 2. Appuyer sur la bannière.
- **Attendu** : retour à l'écran de suivi exactement où il était (courses, score, pénalités).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.17 — Accueil sans aucune war  📱🎯
- **Prérequis** : équipe neuve ou saison sans war.
- **Étapes** : 1. Ouvrir l'Accueil dans les deux vues.
- **Attendu** : états vides lisibles, aucun « NaN », « 0 % » trompeur ni division par zéro ; pas de bandeau de série.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-6.18 — Menu de saison de l'Accueil  📱
- **Étapes** : 1. Changer de saison, puis « Tout l'historique ».
- **Attendu** : tout le tableau de bord se met à jour immédiatement (Momentum, chiffres, série, dernières wars).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-6.19 — Accueil : nul comme résultat  📱🎯
- **Prérequis** : une war nulle (score exactement 492 / 492 en 12 courses).
- **Étapes** : 1. Observer pastille, bandeau, 3 dernières.
- **Attendu** : pastille blanche ; la série en cours repart à 0 ; « Invaincu depuis » (Stats) continue.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-6.20 — Accueil réactif à la fin d'une war locale  📱
- **Étapes** : 1. Valider une war, retourner à l'Accueil sans relancer l'app.
- **Attendu** : bannière disparue, dernière war en tête des 3 dernières, chiffres recalculés.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `X-Locale` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

---

## 7. Wars : historique, détails, tournoi et période

> **Périmètre** : Liste des wars terminées, détails de war et de course, fiche tournoi, « Voir par période ».

### CT-7.1 — Cellule de war à jour (liste Wars)  📱 `#201`
- **Prérequis** : A1 sur **Wars**, A2.
- **Étapes** : mêmes manipulations que CT-6.6.
- **Attendu** : score, écart, circuits gagnés, badge tournoi se mettent à jour **en place**.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.2 — Rendu inchangé des cellules  📱 `#201`
- **Étapes** : 1. Parcourir plusieurs wars (amicale, officielle, tournoi, 24p).
- **Attendu** : roster hôte, adversaires, date, badge tournoi corrects.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-7.3 — Pôle Wars : dernière war visible  📱 `#161`
- **Étapes** : 1. Onglet Wars, défiler tout en bas.
- **Attendu** : la dernière war est entièrement visible et cliquable au-dessus de la barre de navigation ; même rendu que les autres pôles.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-7.4 — Titre et compteur  📱
- **Étapes** : 1. Ouvrir Wars. 2. Changer de saison puis de filtre résultat.
- **Attendu** : le titre indique le nombre total de wars et s'ajuste à la saison et aux filtres.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.5 — Filtres de résultat  📱
- **Étapes** : 1. Tous → Victoires → Nuls → Défaites.
- **Attendu** : la liste ne montre que les wars du résultat choisi ; « Nuls » peut être vide (état vide propre).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.6 — Regroupement par mois et tri  📱🎯
- **Prérequis** : wars sur plusieurs mois, dont une à cheval sur un changement d'année.
- **Étapes** : 1. Parcourir la liste.
- **Attendu** : sections par mois, de la plus récente à la plus ancienne, y compris sur décembre → janvier ; wars 12p et 24p mêlées.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.7 — Bouton « + » masqué en cours de war  📱
- **Étapes** : 1. Avec une war en cours, ouvrir Wars.
- **Attendu** : pas de « + » ; il revient après validation ou annulation. L'historique ne montre pas la war en cours.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.8 — Logo de tournoi dans la liste  📱
- **Étapes** : 1. Repérer une war officielle et une amicale.
- **Attendu** : logo du tournoi à côté de la date pour l'officielle seulement.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-7.9 — Filtre Officiels / Amicaux  📱
- **Étapes** : 1. Amicaux seul. 2. Officiels seul. 3. Les deux.
- **Attendu** : le compteur et la liste suivent ; les wars antérieures à la fonctionnalité sont amicales.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.10 — Détail de war : carte de score  📱 `#294`
- **Étapes** : 1. Session `C-Leader` Larii. 2. Wars › war du 14/11/2025 contre Hades (S2, n° 129 d'ATTENDUS.md) ; dump + capture. 3. Retour ; ouvrir la war du 26/10/2025 contre Black Soldiers (S2, n° 121) ; dump + capture.
- **Attendu** : war 14/11/2025 : brut 560 – 424, pénalités 10 (nous) / 15 (eux), scores nets **550 – 409**, écart **+141** affiché en vert (capture), 3 éclairs ; war 26/10/2025 : brut 500 – 484, pénalités 30 / 0, nets **470 – 484**, écart **-14** en rouge (capture), 0 éclair.
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : couleur de l'écart (vert / rouge) jugée sur capture ; textes et valeurs assertés dans le dump
- [ ] OK [ ] KO

### CT-7.11 — Détail de war : classement des joueurs  📱
- **Étapes** : 1. Lire la liste des joueurs. 2. Comparer avec la somme des points des courses.
- **Attendu** : tri du meilleur au moins bon ; égalités gérées sans clignotement ; éclairs affichés si > 0.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-7.12 — Détail de war : joueur remplacé  📱🎯 `#268`
- **Étapes** : 1. Ouvrir une war avec remplacement.
- **Attendu** : les deux joueurs (sortant et entrant) apparaissent avec leurs points respectifs et **leur nombre de courses entre parenthèses** ; total équipe cohérent.
- **Note #268** : « (n) » affiché pour tout joueur ayant couru moins de courses que la war (`WarPlayerRankingCard`).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-7.13 — Détail de war 12p : boutons  📱
- **Étapes** : 1. War 12p : repérer « Générer le Tab (PDF) » et « Voir l'adversaire ».
- **Attendu** : les deux boutons sont présents.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.14 — Détail de war : liste des courses  📱
- **Étapes** : 1. Compter les courses. 2. Ouvrir plusieurs courses.
- **Attendu** : autant de tuiles que de courses jouées, dans l'ordre ; chacune s'ouvre.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.15 — Détail de course : contenu  📱
- **Étapes** : 1. Ouvrir une course.
- **Attendu** : circuit (image, nom, tag en italique), score et écart de la course, position et éclairs de chaque joueur.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-7.16 — Détail de course : « Éditer » selon l'état  📱🎯
- **Étapes** : 1. Course d'une war **non validée** (via war en cours). 2. Course d'une war **validée** (via historique).
- **Attendu** : bouton « Éditer la course » présent en 1, absent en 2.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-7.17 — Fiche tournoi : contenu  📱
- **Étapes** : 1. War officielle › toucher le logo sur la carte de score.
- **Attendu** : logo, nom de saison, dates, organisateur, mode, bouton « Voir sur MKCentral » (ouvre le navigateur), description et règlement avec titres, listes, liens cliquables.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-7.18 — Fiche tournoi : traduction automatique  📱🎯
- **Prérequis** : téléphone en FR, Wi-Fi, module de langue non téléchargé.
- **Étapes** : 1. Ouvrir la fiche. 2. Attendre. 3. Appuyer sur « Voir l'original » / « Voir la traduction ».
- **Attendu** : anglais d'abord, puis traduction avec mention ; la bascule fonctionne ; hors Wi-Fi sans module, anglais conservé sans erreur.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `X-Locale` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-7.19 — Fiche tournoi : règlement identique à la description  📱🎯
- **Étapes** : 1. Ouvrir un tournoi dont règlement = description.
- **Attendu** : le bloc « Règlement » n'apparaît pas (pas de doublon).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.20 — Fiche tournoi : infos jamais récupérées  📱🎯
- **Prérequis** : installation neuve, hors-ligne, puis ouvrir la fiche d'une war officielle (importée).
- **Attendu** : message indiquant que les informations n'ont pas pu être récupérées, sans crash.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion`, `I-Neuf` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-7.21 — Voir par période : onglets Wars et Joueurs  📱
- **Étapes** : 1. Voir par période (saison en cours par défaut). 2. Basculer Wars / Joueurs.
- **Attendu** : Wars : liste de la plage ; Joueurs : classement avec wars jouées, taux de participation, score moyen, éclairs.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-7.22 — Période : plage d'un seul jour et minuit  📱🎯
- **Prérequis** : war lancée à 23 h 50 et validée à 00 h 10 ; choisir cette date en « Du » = « Au ».
- **Attendu** : la war est comptée selon sa date de création, une seule fois, pas de décalage lié au fuseau (cf. CT-7.25 à 6.6).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `X-Horloge` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-7.23 — Période sans war  📱🎯
- **Étapes** : 1. Choisir une plage vide.
- **Attendu** : onglets vides avec message ; pas de division par zéro dans le taux de participation.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.24 — Période : taux de participation  📱
- **Étapes** : 1. Plage avec N wars ; joueur ayant joué k wars.
- **Attendu** : k / N affiché pour chaque joueur ; tri cohérent. Noter le traitement d'un joueur remplacé en cours de war.
- **Remarque** : L'exactitude des taux de participation se vérifie dans le pôle « Exactitude des statistiques ».
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-7.25 — Période : même jour « Du » = « Au »  📱 `#199`
- **Prérequis** : des wars créées le jour J à 00 h 30, 01 h 30, midi, 23 h 30 (heure locale) ; saison ou fuseau Paris.
- **Étapes** : 1. Wars › **Période**. 2. « Du J » et « Au J ».
- **Attendu** : **toutes** les wars du jour J sont listées, y compris 0 h–2 h et 22 h–minuit.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `X-Locale`, `X-Horloge` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-7.26 — Période : war du lendemain exclue  📱 `#199`
- **Prérequis** : une war créée le J+1 à 00 h 30.
- **Étapes** : 1. « Au J ».
- **Attendu** : la war du J+1 **n'apparaît pas**.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.27 — Période : dates affichées cohérentes (avec et sans saison)  📱 `#199` `#270`
- **Étapes** : 1. Ouvrir Période : les bornes sont celles de la **saison en cours**. 2. Ouvrir le sélecteur : la date présélectionnée correspond. 3. Choisir 15/03 : le champ affiche 15/03 et le picker rouvert présélectionne 15/03. 4. Sur une équipe **sans saison**, ouvrir Période.
- **Attendu** : jamais de décalage d'un jour entre champ, picker et résultat. **Sans saison**, la plage par défaut couvre **tout l'historique** (du jour de la 1ʳᵉ war au jour en cours), pas « aujourd'hui → aujourd'hui ».
- **Constat recette 20/12** : KO. Sans saison, les dates de début et de fin sont identiques (jour en cours) : il faut sélectionner à la main tout l'historique.
- **Note #270** : sans saison, début = jour de la 1ʳᵉ war, fin = aujourd'hui.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-7.28 — Période : bornes inversées  📱 `#199`
- **Étapes** : 1. Choisir « Du » postérieur à « Au ».
- **Attendu** : plage valide (comportement conservé : bornes permutées), résultats cohérents, pas de crash.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

---

## 8. Création d'une war

> **Périmètre** : Assistant en trois étapes (adversaire, joueurs, récapitulatif), droits, tournoi et garde-fous.

### CT-8.1 — Rosters résolus sans réseau  📱 `#186`
- **Prérequis** : annuaire des équipes déjà synchronisé.
- **Étapes** : 1. **Mode avion**. 2. Wars › Nouvelle war › choisir un adversaire.
- **Attendu** : les **rosters** de l'adversaire s'affichent quand même ; aucun appel réseau au clic ni message d'erreur.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-8.2 — Démarrer une war hors-ligne  📱🔥 `#186` `#253` `#259`
- **Étapes** : 1. Mode avion. 2. Compléter la création et appuyer sur **Démarrer la war**. 3. Rétablir le réseau, recommencer en appuyant **plusieurs fois** sur Démarrer.
- **Attendu** : hors-ligne : la création n'est pas possible (pas de war en local seul) → au bout de ~5 s, toast « vérifie ta connexion et réessaie » et aucune war partielle (lectures et écritures RTDB bornées à 10 s, aucun joueur marqué engagé hors ligne) ; avec réseau : **une seule** war créée, le bouton est **désactivé** le temps de la création, puis réactivé après un refus.
- **Constat recette 20/12** : KO. Hors-ligne, il ne se passe rien. Avec réseau, des clics successifs sur Démarrer provoquent des comportements étranges. Suggestion : bloquer le bouton le temps de la requête.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-8.3 — Démarrer sans équipe en base  📱🔧 `#186`
- **Prérequis** : équipe absente du DataStore (état après échec de synchro / données vidées en Debug).
- **Étapes** : 1. Même tentative.
- **Attendu** : message d'erreur explicite, pas de war créée ni de crash.
- **Outil requis** : Debug › **vider le DataStore** (à créer, cf. § 0.6).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-8.4 — Étape Joueurs rafraîchie  📱 `#186`
- **Étapes** : 1. À l'étape Joueurs, depuis A2 modifier un utilisateur (rôle, current war) ou lancer une synchro.
- **Attendu** : la liste des joueurs se met à jour sans repasser par l'étape précédente.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-8.5 — Parcours nominal  📱 `#186` `#270` `#294`
- **Étapes** : 1. A1 et A2 (même équipe 874) sur l'Accueil, sans war. 2. Sur A1 (Larii 18595) : Wars › « + ». 3. Taper « Dash » dans la recherche d'adversaire, choisir « Dash Team ». 4. Appuyer sur Suivant ; choisir 6 joueurs ; Suivant. 5. Récapitulatif : dump ; appuyer sur « Démarrer ». 6. Capture à ~200 ms intervalles pendant la transition (loader). 7. Attendre l'écran « War en cours » sur A1. 8. Dump UI de A2 (≤ 10 s).
- **Attendu** : après 5 : le récapitulatif liste « Dash Team » et les 6 joueurs ; pendant 6 : un loader remplace le contenu de l'assistant et **aucune capture ne montre l'étape 1** (jugé sur captures) ; après 7 : l'écran « War en cours » est affiché ; après 8 : la bannière « En direct » de la war est présente sur A2 ; RTDB `currentWars` contient la war.
- **Constat recette 20/12** : OK mais léger glitch à la transition vers la war en cours : l'écran précédent revient à l'étape 1 avant de disparaître.
- **Note #270** : pendant la création, le contenu de l'assistant est remplacé par un loader (plus de retour visuel à l'étape 1).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : 2ᵉ appareil requis (`A2`) : non automatisé
- [ ] OK [ ] KO

### CT-8.6 — Barre d'étapes  📱
- **Étapes** : 1. Parcourir l'assistant.
- **Attendu** : « 1 · Adversaire → 2 · Joueurs → 3 · Récap » ; étape courante mise en évidence.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.7 — Recherche d'adversaire : nom, tag, roster  📱
- **Étapes** : 1. Chercher par nom d'équipe. 2. Par tag. 3. Par nom de roster. 4. Texte sans correspondance.
- **Attendu** : résultats pertinents dans chaque cas ; liste vide propre sinon ; insensible à la casse et aux accents.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.8 — Adversaire multi-roster : sélecteur  📱 `#270`
- **Étapes** : 1. Choisir une équipe à plusieurs rosters. 2. Choisir un roster. 3. Rouvrir et en choisir un autre.
- **Attendu** : le sélecteur s'ouvre sous le nom ; le roster retenu est celui sur lequel on a tapé ; passage à l'étape 2. **Au retour sur la sélection d'équipe**, la liste reste filtrée selon le texte de la barre de recherche.
- **Constat recette 20/12** : KO. Au retour, la barre de recherche est remplie mais la liste n'est pas filtrée (liste entière).
- **Note #270** : le terme de recherche est conservé par le VM et réappliqué à la liste.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `E-Multi` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.9 — Adversaire mono-roster : passage automatique  📱
- **Étapes** : 1. Choisir une équipe à un seul roster.
- **Attendu** : passage direct à l'étape Joueurs (cf. CT-8.2 hors-ligne).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion`, `E-Mono` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-8.10 — Sélection de joueurs : exactement 6  📱🎯
- **Étapes** : 1. Sélectionner 1 à 5 joueurs. 2. Essayer d'en sélectionner un 7ᵉ. 3. En retirer un.
- **Attendu** : compteur « n / 6 » ; passage automatique à 6 ; impossible d'en avoir 7 ; retirer un joueur ramène à l'étape (cf. note « Bon à savoir »).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.11 — Sélection : alliés disponibles  📱
- **Étapes** : 1. Équipe avec alliés : parcourir la liste.
- **Attendu** : membres du roster et alliés sont sélectionnables ; un allié compte comme un joueur normal.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.12 — Sélection : multi-roster activé  📱🎯
- **Prérequis** : **E-Multi**, option Multi-roster activée puis désactivée.
- **Étapes** : 1. Ouvrir l'étape Joueurs dans chaque cas.
- **Attendu** : liste de joueurs cohérente avec le réglage (roster seul vs équipe entière) ; pas de doublon d'un joueur présent dans deux rosters.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `E-Multi` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.13 — Retour arrière : remise à zéro  📱🎯
- **Étapes** : 1. Choisir adversaire, 6 joueurs, tournoi, puis reculer étape par étape jusqu'au début.
- **Attendu** : depuis le récap, le tournoi est effacé ; à l'étape Joueurs, la sélection est vidée ; tout au début, adversaire et composition sont effacés.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.14 — Récap : tournoi par défaut et choix  📱
- **Étapes** : 1. Lire le récap. 2. Choisir chacun des 4 tournois, puis « Aucun (amical) ».
- **Attendu** : « Aucun (amical) » par défaut ; le choix est mis en évidence avec logo ; le récap affiche adversaire et composition fidèles.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-8.15 — Tournoi : choix conservé à la validation  📱🎯
- **Étapes** : 1. Créer une war avec un tournoi, jouer, valider. 2. Vérifier liste, détail, filtres Officiels / Amicaux.
- **Attendu** : la war est officielle partout, avec le bon logo ; choix non modifiable après coup.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-8.16 — Double appui sur « Démarrer la war »  📱🎯 `#253`
- **Étapes** : 1. Appuyer très vite deux fois.
- **Attendu** : une **seule** war créée ; le bouton est **désactivé** pendant la création ; pas de comportement erratique.
- **Constat recette 20/12** : Cf. CT-8.2 : des clics successifs provoquent des comportements étranges.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-8.17 — Création : droits selon le rôle  📱🎯
- **Étapes** : 1. En **C-Membre** : ouvrir Wars. 2. En **C-Admin** et **C-Leader**.
- **Attendu** : bouton « + » **masqué pour un Membre** ; visible pour Admin et Leader.
- **Constat recette 20/12** : KO. Le « + » est affiché pour un Membre : ne pas l'afficher.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Membre`, `C-Admin`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.18 — Une war déjà en cours : création impossible  📱🎯 `#253`
- **Étapes** : 1. A2 a démarré une war. 2. Sur A1 (synchronisé), ouvrir Wars.
- **Attendu** : A1 ne propose pas de créer une seconde war ; le « + » est masqué. En état **non synchronisé**, la création vérifie qu'il n'existe pas de war en cours et **ne l'écrase pas** : toast « une war est déjà en cours », qu'elle soit enregistrée sur l'appareil ou présente sur Firebase (`currentWars/{rosterId}`).
- **Constat recette 20/12** : KO. Créée hors synchro avec une war en cours, la nouvelle war écrase l'existante : vérifier l'absence de war en cours avant toute création.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-8.19 — Interruption pendant la création  📱🎯
- **Étapes** : 1. À l'étape Joueurs, tuer l'app. 2. Relancer.
- **Attendu** : aucune war fantôme créée ; l'assistant repart de zéro.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.20 — Même adversaire plusieurs fois le même jour  📱🎯
- **Étapes** : 1. Deux wars contre la même équipe le même jour.
- **Attendu** : deux wars distinctes, ordre stable, confrontations = 2.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.21 — Adversaire = notre propre équipe ou un de nos rosters  📱🎯 `#270`
- **Étapes** : 1. Tenter de choisir comme adversaire notre équipe ou un autre de nos rosters (scrim interne).
- **Attendu** : **équipe mono-roster** : notre équipe n'apparaît pas dans la liste des adversaires ; **équipe multi-roster** : l'équipe apparaît, mais notre propre roster n'est **pas sélectionnable**.
- **Constat recette 20/12** : KO. La création d'une war contre soi-même se passe normalement.
- **Note #270** : mono-roster : équipe filtrée de la liste ; multi-roster : notre roster retiré du sélecteur.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `E-Mono` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-8.22 — Nombre de joueurs insuffisant pour démarrer  📱🎯 `#270`
- **Étapes** : 1. Équipe avec moins de 6 joueurs disponibles (membres + alliés).
- **Attendu** : impossible de valider l'étape Joueurs ; **message explicite** ; l'app n'est pas bloquée.
- **Constat recette 20/12** : KO. On ne peut pas créer la war et l'app n'est pas bloquée, mais aucun message n'avertit l'utilisateur.
- **Note #270** : toast « Pas assez de joueurs disponibles pour lancer une war (6 requis) » dès que l'adversaire est choisi.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

---

## 9. War en cours : suivi, annulation et reprise

> **Périmètre** : Synchro temps réel, carte de score, grille des courses, annulation, reprise après réinstallation et droits du créateur. Une seule personne (le créateur) édite une war.

### CT-9.1 — Fin de war propagée  📱 `#227` `#165`
- **Prérequis** : A1 et A2 affichent la war en cours (Accueil + War en cours).
- **Étapes** : 1. Sur A2, **valider** (ou **annuler**) la war.
- **Attendu** : sur A1 la war live **disparaît** de l'Accueil et de « War en cours » **sans relancer l'app**.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-9.2 — Apparition et mise à jour en direct  📱 `#165` `#294`
- **Étapes** : 1. A1 sur l'Accueil (pas de war) ; dump. 2. Sur A2 : créer une war contre « Dash Team » (6 joueurs). 3. Attendre ≤ 10 s ; dump A1. 4. Sur A2 : saisir une course (circuit au choix, positions 1, 3, 5, 8, 10, 12). 5. Attendre ≤ 10 s ; dump A1 (Accueil). 6. Sur A2 : Plus d'actions › Pénalités › −10 sur nous › Valider. 7. Attendre ≤ 10 s ; dump A1. 8. Sur A1 : appuyer sur la bannière ; dump. 9. Sur A1 : Wars ; dump.
- **Attendu** : après 1 : pas de bannière « En direct » ; après 3 : bannière « En direct » présente ; après 5 : score affiché à 1 course = 42 – 40 ; après 7 : pénalité de 10 visible ; après 8 : l'écran « War en cours » reflète 1 course et la pénalité ; après 9 : la liste ne contient **pas** la war en cours (aucune « Dash Team » à la date du jour).
- **Exécution** : `manuel` · **Prérequis réf.** : `A1`, `A2`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : 2ᵉ appareil requis (`A2`) : non automatisé
- [ ] OK [ ] KO

### CT-9.3 — Écoute limitée à la war de l'équipe  📱🔥🧰 `#165`
- **Prérequis** : outil de monitoring réseau/Firebase (onglet Usage de la console) ou logs.
- **Étapes** : 1. A1 sur l'Accueil. 2. Modifier un nœud **d'une autre équipe** (ex. `currentWars/<autre>`).
- **Attendu** : aucune réémission côté A1 (pas de recalcul ni de trafic proportionnel à la base entière).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `Console`, `W-EnCours` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-9.4 — War live malformée  🔥 `#227`
- **Étapes** : 1. Corrompre le nœud `currentWars/{rosterId}` (champ clé absent). 2. Observer A1.
- **Attendu** : **pas de crash** ; erreur journalisée (Crashlytics/log). Une simple **suppression** du nœud ne génère **pas** de log « malformée ».
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : lecture/écriture console Firebase (accès humain ou script REST à fournir)
- [ ] OK [ ] KO

### CT-9.5 — Carte de score en cours  📱
- **Étapes** : 1. Lire la carte avec 0 puis plusieurs courses.
- **Attendu** : à 0 course, écart 0 sans valeur absurde ; ensuite écart, pénalités, éclairs et courses restantes à jour.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-9.6 — Grille des courses jouées  📱
- **Étapes** : 1. Parcourir la grille, ouvrir une tuile.
- **Attendu** : circuit, score, éclairs par tuile ; ouvre le détail ; hauteur homogène.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-9.7 — Annuler la war : confirmation et refus  📱
- **Étapes** : 1. Plus d'actions › Annuler la war › refuser. 2. Recommencer et confirmer.
- **Attendu** : refus = rien ne change ; confirmation = war et courses supprimées (Firebase compris), retour à l'Accueil.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-9.8 — Reprise après réinstallation (créateur)  📱🔥
- **Étapes** : 1. Créer une war, désinstaller/réinstaller, se reconnecter avec le même compte.
- **Attendu** : droits d'édition retrouvés, saisie reprenable (cf. CT-3.10).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `I-Neuf`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-9.9 — Non-créateur : consultation seule  📱🎯 `#254`
- **Étapes** : 1. Sur A2 avec un autre compte de l'équipe, ouvrir la war en cours.
- **Attendu** : suivi en direct ; **seul le créateur** de la war a accès aux actions d'écriture (saisie, pénalité, remplacement, annulation, validation) ; les autres ne les voient pas. Une war legacy (sans créateur enregistré) reste modifiable par tous.
- **Constat recette 20/12** : KO. N'importe qui a accès aux actions d'écriture.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

---

## 10. Pénalités et remplacements

> **Périmètre** : Saisie, annulation et cumul des pénalités ; remplacement de joueurs en cours de war.

### CT-10.1 — Pénalité validée toujours écrite  📱🔥 `#185`
- **Étapes** : 1. War en cours › Plus d'actions › Pénalités. 2. Choisir −15 sur l'hôte, **Valider**. 3. Répéter **10 fois** en enchaînant vite (avec −10/−20, hôte/adversaire).
- **Attendu** : l'écran se ferme **après** l'écriture ; la pénalité figure **à chaque essai** dans la war en cours (UI + RTDB `currentWars`) ; jamais perdue.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.2 — Annuler une pénalité  📱 `#185`
- **Étapes** : 1. Ouvrir Pénalités, saisir un montant, appuyer sur **Annuler**.
- **Attendu** : retour **immédiat** ; rien écrit.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.3 — Pénalité puis course : une seule déduction  📱 `#182`
- **Étapes** : 1. War 12p. 2. Pénalité −15 sur l'hôte. 3. Saisir une course (ex. 1ʳᵉ position : 15 pts).
- **Attendu** : score hôte affiché = somme des points − **15** (jamais −30) ; `WarScore.score` en RTDB = **somme brute** des positions.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.4 — Pénalité adversaire  📱 `#182`
- **Étapes** : 1. Pénalité −10 sur l'adversaire. 2. Saisir une course.
- **Attendu** : score adverse net correct ; écart cohérent.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.5 — Pénalités : montants et cibles  📱 `#294`
- **Étapes** : 1. Session `C-Leader`, war en cours avec 1 course saisie (positions 1, 3, 5, 8, 10, 12 : 42 – 40). 2. Plus d'actions › Pénalités › −10 sur nous › Valider. 3. Plus d'actions › Pénalités › −15 sur l'adversaire › Valider. 4. Plus d'actions › Pénalités › −20 sur nous › Valider. 5. Dump UI de la war en cours. 6. REST : `GET currentWars/<roster>.json`.
- **Attendu** : dump : pénalités nous **30**, adversaire **15** ; score net nous 42 − 30 = **12**, adversaire 40 − 15 = **25** ; REST : 3 pénalités (10 et 20 côté hôte, 15 côté adversaire), aucune dupliquée.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours`, `Console` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.6 — Pénalité avant la première course  📱🎯
- **Étapes** : 1. Appliquer une pénalité sans aucune course.
- **Attendu** : acceptée, score négatif affiché sans crash ; reste cohérente après les courses.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.7 — Pénalités cumulées jusqu'à un score négatif  📱🎯
- **Étapes** : 1. Appliquer plusieurs pénalités au même camp (−20 × 3).
- **Attendu** : score affiché cohérent (peut être négatif), pas de plancher inattendu ; stat « points perdus en pénalités » = 60.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.8 — Pénalité qui fait basculer le résultat  📱🎯
- **Étapes** : 1. Arriver à un score proche de 492 ; appliquer une pénalité qui fait passer sous le seuil. 2. Valider.
- **Attendu** : le résultat (victoire/nul/défaite) tient compte de la pénalité (« score final pénalités comprises »).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.9 — Remplacement toujours fonctionnel  📱 `#185`
- **Étapes** : 1. Plus d'actions › Remplacement : valider.
- **Attendu** : retour après écriture ; joueur remplacé en effet.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.10 — Remplacement : choix des joueurs  📱
- **Étapes** : 1. Plus d'actions › Remplacement : sélectionner sortant et entrant. 2. Valider.
- **Attendu** : l'entrant prend la place du sortant pour les **courses suivantes** ; les courses passées gardent le sortant.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.11 — Remplacement : sans banc  📱🎯
- **Prérequis** : équipe de **6 joueurs actifs** exactement (aucun remplaçant disponible).
- **Étapes** : 1. Ouvrir l'onglet Remplacement.
- **Attendu** : message clair ou validation désactivée ; pas de crash.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.12 — Remplacement : double remplacement du même poste  📱🎯
- **Étapes** : 1. Remplacer A par B. 2. Remplacer B par C. 3. Saisir une course et valider la war.
- **Attendu** : trois joueurs avec leurs courses respectives dans le détail ; stats par joueur justes (A et B exclus des stats « war entière »).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.13 — Remplacement après la dernière course : bloqué  📱🎯 `#268`
- **Étapes** : 1. Après 12 courses, tenter un remplacement.
- **Attendu** : le remplacement est **indisponible** après la 12ᵉ course (action inutile) ; aucun joueur « fantôme » sans course dans les stats.
- **Note #268** : bouton de validation du remplacement désactivé quand la war compte 12 courses (`ScoringConstants.TRACKS_PER_WAR`), garde aussi dans `onSub`.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-10.14 — Double appui sur Valider (pénalité)  📱🎯 `#255`
- **Étapes** : 1. Plus d'actions › Pénalités, choisir −15 sur l'hôte. 2. Appuyer **deux à trois fois très vite** sur **Valider**. 3. Générer le tab de la war une fois validée.
- **Attendu** : **une seule** pénalité écrite (−15, jamais −30 ou −45) dans l'écran de suivi, en RTDB `currentWars` et sur le tab.
- **Note #255** : verrou anti double appui ; cause du ×3 non démontrée (hypothèse : double validation) ; **à confirmer sur appareil**.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

---

## 11. Saisie et édition d'une course

> **Périmètre** : Choix du circuit, positions, éclairs (max 3 par circuit), résumé, confirmation, édition après coup et navigation de retour.

### CT-11.1 — Choix du circuit : recherche  📱 `#270`
- **Étapes** : 1. Course suivante › taper un nom partiel, un tag (`rDKP`), un texte absurde. 2. Effacer.
- **Attendu** : filtrage par nom et par tag ; liste complète (48 circuits) quand le champ est vide ; message si rien trouvé.
- **Constat recette 20/12** : KO. Aucun message lorsque la recherche ne donne rien.
- **Note #270** : message « Aucun résultat » sous le champ quand la liste est vide.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-11.2 — Choix du circuit : affichage  📱 `#294`
- **Étapes** : 1. Session `C-Leader`, créer une war (adversaire « Dash Team », 6 joueurs). 2. Appuyer sur « Course suivante » ; attendre l'écran de choix du circuit. 3. Dump UI. 4. Faire défiler la grille jusqu'en bas, un dump par écran. 5. Capture à chaque écran.
- **Attendu** : 48 circuits au total sur l'ensemble des dumps ; chaque cellule contient un nom et un tag (texte distinct) ; en capture : image présente et tag en italique sous le nom, aucune image cassée ou vide (verdict visuel).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR` · **Raison** : images et italique non visibles dans le dump : jugés sur captures ; comptage des circuits et textes assertés dans le dump
- [ ] OK [ ] KO

### CT-11.3 — Positions : verrouillage des places prises  📱
- **Étapes** : 1. Attribuer la place 1 au 1ᵉʳ joueur. 2. Observer les places pour le joueur suivant.
- **Attendu** : place 1 verrouillée ; les autres disponibles (1 à 12).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-11.4 — Positions : retour = annulation de la dernière  📱🎯
- **Étapes** : 1. Saisir 3 positions. 2. Retour (téléphone), puis ← de l'en-tête, répétés.
- **Attendu** : chaque retour annule la dernière position et la rend libre ; à zéro position, le retour va à l'étape Circuit.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.5 — Résumé : score de la course  📱 `#294`
- **Étapes** : 1. Session `C-Leader`, war en cours (6 joueurs). 2. Course suivante › choisir un circuit. 3. Attribuer les positions 1, 2, 3, 4, 5, 6 aux 6 joueurs de l'équipe. 4. Atteindre l'écran Résumé de la course ; dump UI.
- **Attendu** : le dump contient le score **61** pour nous, **21** pour l'adversaire (82 − 61) et l'écart **+40** (61 − 21).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.6 — Résumé : éclairs + / −  📱🎯
- **Étapes** : 1. Ajouter plusieurs éclairs à un joueur. 2. Les retirer jusqu'à 0 et appuyer encore sur « − ».
- **Attendu** : plancher à 0 (cf. CT-11.13) ; pastille d'éclair cohérente ; la valeur est celle écrite à la confirmation.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-11.7 — Confirmation : double appui  📱🎯
- **Étapes** : 1. Appuyer très vite deux fois sur « Confirmer ».
- **Attendu** : une seule course enregistrée ; le nombre de courses restantes ne diminue que de 1.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-11.8 — Nombre de courses restantes  📱
- **Étapes** : 1. Enregistrer des courses une à une, observer le compteur de la carte de score.
- **Attendu** : 12 → 11 → … → 0 ; à 0, « Course suivante » devient « Valider la war ».
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.9 — Même circuit deux fois (repick)  📱🎯
- **Étapes** : 1. Choisir un circuit déjà joué dans la war.
- **Attendu** : accepté (aucun blocage) ; les stats comptent deux occurrences. Selon les règles de la communauté, un **repick** est sanctionné de **20 points** de pénalité pour l'équipe qui a voté le circuit : la pénalité se saisit manuellement (CT-10.5).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.10 — 13ᵉ course impossible  📱🎯
- **Étapes** : 1. Après 12 courses, tenter de rouvrir « Course suivante ».
- **Attendu** : bouton remplacé par la validation ; aucune 13ᵉ course saisissable.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.11 — Process tué pendant la saisie  📱🎯
- **Étapes** : 1. À mi-saisie, tuer l'app, relancer, reprendre via « En direct ».
- **Attendu** : les courses déjà **confirmées** sont intactes ; la course en cours de saisie est perdue sans corrompre la war.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-11.12 — Saisie hors-ligne  📱🎯
- **Étapes** : 1. Mode avion. 2. Confirmer une course. 3. Rétablir le réseau.
- **Attendu** : la course est visible localement ; elle part sur Firebase au retour du réseau (vérifier sur A2 / console) sans doublon.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion`, `X-Locale`, `Console` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-11.13 — Éclairs : plancher à 0  📱 `#175`
- **Étapes** : 1. Saisir une course. 2. Appuyer sur **−** pour un joueur à 0 éclair, plusieurs fois.
- **Attendu** : le compteur reste à **0** ; le maximum de 3 éclairs par circuit est respecté.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.14 — Éclairs ramenés à 0 : aucun `Shock` écrit  📱🔥 `#175`
- **Étapes** : 1. Pour un joueur : + puis −, compteur à 0. 2. Valider la course. 3. Console : `currentWars/{rosterId}` → course.
- **Attendu** : aucun `Shock` pour ce joueur ; champ `shocks` **absent** si aucun compteur > 0.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `Console`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.15 — Stats d'éclairs identiques AddTrack / EditTrack  📱 `#175`
- **Étapes** : 1. Course A saisie avec ajout/retrait d'éclairs. 2. Course B identique mais éditée via Edit. 3. Comparer les stats d'éclairs.
- **Attendu** : résultats identiques.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.16 — Éditer une course : circuit, position, éclairs  📱
- **Étapes** : 1. Éditer une course : changer le circuit, intervertir deux positions, modifier des éclairs. 2. Confirmer.
- **Attendu** : le score de la course et de la war est recalculé ; les stats suivent ; unicité des places respectée.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.17 — Éditer : places en double impossibles  📱🎯
- **Étapes** : 1. Dans l'édition, tenter d'attribuer la même place à deux joueurs.
- **Attendu** : refus ou échange explicite ; jamais deux joueurs sur la même place à l'enregistrement.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.18 — Édition après remplacement : joueur sorti conservé  📱 `#176`
- **Étapes** : 1. War 12p. 2. Saisir 2 courses. 3. **Remplacer** un joueur. 4. Éditer la **course 1**. 5. Valider sans modifier.
- **Attendu** : à l'ouverture : le joueur **sorti** apparaît avec sa position (et non le remplaçant) ; après validation : **6 positions** conservées, score hôte inchangé, RTDB complète.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.19 — Édition course postérieure au remplacement  📱 `#176`
- **Étapes** : 1. Éditer une course **jouée après** le remplacement.
- **Attendu** : le remplaçant apparaît ; le sorti non.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.20 — Joueur sorti absent de Room : éditable  📱 `#231` `#256`
- **Prérequis** : joueur sorti **absent de Room** (ex. allié supprimé localement / données vidées partiellement via Debug).
- **Étapes** : 1. Éditer la course. 2. Utiliser **±** position et **±** éclairs sur ce joueur.
- **Attendu** : les boutons **réagissent** ; le **nom** du joueur sorti est affiché (nom de repli lisible si besoin, pas de ligne vide) ; la position est conservée ; **tous les joueurs passés et présents** de la war en cours sont présents dans Room.
- **Constat recette 20/12** : KO. Le score du joueur sorti reste affiché dans la war en cours mais pas son nom ; il n'apparaît plus dans l'édition des positions/éclairs des circuits joués. Retour à la normale après un refresh manuel.
- **Note #256** : l'ouverture de la war en cours restaure en Room les joueurs référencés par ses courses (sans refresh manuel).
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `X-Locale`, `W-EnCours` · **Grappe** : `G-SYSTEME` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-11.21 — Validation d'une course 12p sans perte  📱 `#231` `#176`
- **Étapes** : 1. Éditer et valider une course en 12p.
- **Attendu** : aucune position perdue.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.22 — Score hôte recalculé  📱 `#182`
- **Étapes** : 1. Modifier une position et valider.
- **Attendu** : le score hôte est recalculé depuis les positions (brut) ; l'affichage net tient compte des pénalités **une seule fois**.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.23 — EditTrack : recherche de circuit sans résultat  📱 `#187`
- **Étapes** : 1. Modifier une course › rechercher un texte sans correspondance.
- **Attendu** : champ de recherche toujours visible, message « aucun circuit » (FR et EN), pas de spinner.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.24 — EditTrack : champ et grille synchronisés  📱 `#187`
- **Étapes** : 1. Recherche sans résultat, puis effacer/corriger la saisie. 2. Sélectionner un circuit.
- **Attendu** : les circuits réapparaissent ; après sélection, champ vide et grille complète.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-11.25 — Cellules de course : shocks  📱 `#197`
- **Étapes** : 1. Courses avec 1, 2, 3 puis 6+ shocks.
- **Attendu** : 1 à 3 icônes selon le nombre d'éclairs. **Maximum 3 éclairs par circuit** (règles du jeu) : aucun compteur ×N attendu ; pas de rognage.
- **Remarque** : Le cas « 6+ éclairs » a été retiré : impossible en jeu.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-11.26 — Cellules de course : hauteur constante  📱 `#197`
- **Étapes** : 1. Parcourir une liste de courses variées.
- **Attendu** : hauteur de `MKTrackCell` inchangée et identique pour toutes.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-11.27 — Navigation : retour à l'Accueil depuis Actions  📱 `#198`
- **Étapes** : 1. War en cours › Plus d'actions › action qui renvoie à l'Accueil. 2. Appuyer sur ←.
- **Attendu** : un seul `Home` dans la pile ; ← ne rouvre ni Actions ni la war en cours.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-11.28 — Navigation : validation d'une course modifiée  📱 `#198`
- **Étapes** : 1. Modifier une course › valider. 2. Appuyer sur ←.
- **Attendu** : retour sur l'instance existante de la war en cours ; ← ramène à l'Accueil, pas sur EditTrack ni TrackDetails.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-11.29 — Navigation : modifications enchaînées  📱 `#198`
- **Étapes** : 1. Modifier plusieurs courses à la suite. 2. Appuyer sur ← répétitivement.
- **Attendu** : la pile ne grossit pas ; pas de doublons.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

---

## 12. Validation d'une war et scores (12p)

> **Périmètre** : Résultat victoire / défaite / nul, scores nets, validation, date de la war et libération de l'état. Le 24p est traité à part.

### CT-12.1 — War 12p : validation  📱 `#182`
- **Étapes** : 1. Valider une war 12p avec pénalité.
- **Attendu** : score affiché = brut − pénalité (une fois) ; V/N/D correct.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-12.2 — Victoire 12p  📱 `#294`
- **Étapes** : 1. Session `C-Leader`, créer une war (« Dash Team », 6 joueurs). 2. Saisir 12 courses, les 6 joueurs de l'équipe aux positions 1, 3, 5, 8, 10, 12 (42 points par course, brut 504). 3. Appuyer sur « Valider la war » ; attendre l'écran de détail. 4. Dump UI.
- **Attendu** : le bouton « Valider la war » est présent après la course 12 ; le dump du détail contient **504 – 480**, écart **+24** (= 2 × 504 − 984) et le résultat « Victoire » ; l'Accueil (dump) affiche la même Victoire.
- **Exécution** : `auto-script` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-12.3 — Défaite 12p  📱
- **Étapes** : 1. Terminer avec un score < 492.
- **Attendu** : défaite ; écart négatif en rouge.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-12.4 — Nul exact 12p  📱🎯
- **Étapes** : 1. Terminer avec exactement 492 (pénalités comprises).
- **Attendu** : résultat Nul ; pastille blanche ; ne compte pas comme victoire dans le winrate mais compte dans le total.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-12.5 — Validation hors-ligne  📱🎯 `#260`
- **Étapes** : 1. Mode avion. 2. Valider. 3. Réseau rétabli.
- **Attendu** : la war est validée **en local** et l'app **redirige vers l'Accueil** (war présente dans l'historique) ; l'envoi vers Firebase reste **en attente** du réseau puis part sans doublon (vérifier sur A2). Ordre de validation : Room d'abord (historique, joueurs libérés, war en cours purgée), RTDB ensuite (file native du SDK).
- **Constat recette 20/12** : KO. Au clic hors-ligne il ne se passe rien ; au retour du réseau la validation s'effectue sans prévenir. Comportement cible : valider en local, rediriger vers l'Accueil, synchroniser plus tard.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion`, `W-EnCours` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-12.6 — Validation : double appui  📱🎯
- **Étapes** : 1. Appuyer deux fois rapidement sur « Valider la war ».
- **Attendu** : une seule war dans l'historique.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-12.7 — Après validation : état libéré  📱
- **Étapes** : 1. Valider. 2. Vérifier Accueil et Wars.
- **Attendu** : plus de bannière ; « + » visible ; courses non éditables.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-12.8 — Validation impossible avant 12 courses  📱🎯
- **Étapes** : 1. Ouvrir une war à 0 course, puis 8, puis 11 courses jouées. 2. Chercher l'action de validation.
- **Attendu** : la validation est **indisponible** tant que les 12 courses ne sont pas jouées ; aucune war de 0 course ne peut exister dans l'historique (donc pas de division par zéro).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-12.9 — Date de la war : date de création  📱🎯
- **Étapes** : 1. Valider une war à cheval sur minuit (créée avant, validée après).
- **Attendu** : la date de la war est sa **date de création** (jamais celle de la validation) ; elle est identique dans la liste, le détail, la période et le tab, même pour une war validée après minuit.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

---

## 13. Tab (PDF)

> **Périmètre** : Saisie, style, génération HLorenzi, repli classique et partage.

### CT-13.1 — Valeurs par défaut  📱
- **Étapes** : 1. Détail d'une war 12p › Générer le Tab (PDF).
- **Attendu** : 6 lignes adverses, style **Dark** sélectionné ; en-tête avec nos tags/scores.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.2 — Lignes adverses : bornes 6 à 9  📱🎯
- **Étapes** : 1. « + ligne » jusqu'à la butée, « − ligne » jusqu'à la butée.
- **Attendu** : bornes 6 et 9 respectées ; les saisies existantes conservées en ajoutant/retirant ; retirer une ligne remplie : comportement à noter.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.3 — Styles Dark / Light / Atlas League  📱
- **Étapes** : 1. Générer l'aperçu pour chaque style.
- **Attendu** : Dark et Light : circuit en fond ; Atlas League : sans image ; texte toujours lisible (Dark = blanc, Light = noir/blanc auto, voile si circuit trop clair/sombre).
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-13.4 — Caractères spéciaux dans les noms adverses  📱🎯
- **Étapes** : 1. Saisir des noms avec accents, emoji, apostrophes, très longs (30+ caractères), espaces en début/fin.
- **Attendu** : tab généré sans crash ni troncature illisible ; espaces superflus gérés ; l'aperçu reste mis en page.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-13.5 — Scores adverses incohérents  📱🎯
- **Étapes** : 1. Saisir des scores dont le total ne colle pas avec le score adverse attendu.
- **Attendu** : message d'incohérence, pas de génération ; valeurs non numériques ou négatives refusées proprement.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-13.6 — Génération HLorenzi : nominal et aperçu  📱 `#294`
- **Étapes** : 1. Session `C-Leader`. 2. Wars › war du 14/11/2025 contre Hades (n° 129). 3. Appuyer sur « Générer le Tab (PDF) ». 4. Saisir 6 lignes adverses : « Adv1 » 100, « Adv2 » 90, « Adv3 » 85, « Adv4 » 80, « Adv5 » 39, « Adv6 » 30 (total 424). 5. Appuyer sur « Générer le tab (HLorenzi) ». 6. Attendre « Aperçu du tab » ; dump + capture.
- **Attendu** : le dump contient « Aperçu du tab » et **pas** « Générateur HLorenzi injoignable » ni « Les scores des joueurs sont incorrects » ; la capture montre : tags/noms de rosters, joueurs et scores, pénalités 10 / 15, écart +141, classement individuel, circuit au meilleur score en fond (verdict visuel).
- **Exécution** : `semi` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-WAR` · **Raison** : contenu de l'aperçu = image générée, absent du dump : jugé sur capture ; accès au service HLorenzi requis
- [ ] OK [ ] KO

### CT-13.7 — HLorenzi injoignable → repli classique  📱🎯
- **Étapes** : 1. Mode avion (ou service bloqué). 2. « Générer le tab (HLorenzi) ».
- **Attendu** : message prévenant du repli ; tab classique généré à la place.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-13.8 — Partager le tab  📱
- **Étapes** : 1. « Partager le tab ». 2. Refuser/accepter la permission de stockage si demandée. 3. Partager vers Discord/Galerie.
- **Attendu** : image enregistrée dans les images et menu de partage ouvert ; pas de crash sur Android récent (stockage scopé).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.9 — Tab classique : contenu  📱
- **Étapes** : 1. « Générer le tab (classique) ».
- **Attendu** : logos, tags, scores de chaque camp pénalités comprises, meilleurs joueurs avec médailles ; menu de partage direct ; fonctionne sans réseau.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-RESEAU` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-13.10 — Tab : war avec joueur remplacé et pénalités  📱🎯
- **Étapes** : 1. Générer le tab d'une war avec remplacement et pénalités.
- **Attendu** : « Pseudo (7) » pour le joueur remplacé ; scores nets cohérents avec le détail.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-13.11 — Saisie conservée à la mise en arrière-plan  📱 `#188`
- **Étapes** : 1. Ouvrir le Tab. 2. Saisir **6 lignes** (nom + score). 3. Passer l'app en arrière-plan, ouvrir une autre app, revenir.
- **Attendu** : les 6 lignes sont **intactes** (l'app est verrouillée en portrait : plus de test de rotation).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-13.12 — Saisie conservée après mort du process  📱 `#188`
- **Prérequis** : option développeur « Ne pas conserver les activités ».
- **Étapes** : 1. Saisir 6 lignes. 2. Passer en arrière-plan, puis revenir.
- **Attendu** : saisie intacte.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-13.13 — Ligne sans nom entre deux lignes complètes  📱 `#188`
- **Étapes** : 1. Remplir ligne 1 (nom+score), ligne 2 **score seul**, ligne 3 (nom+score). 2. Générer.
- **Attendu** : message d'erreur, **aucun tab** généré, aucun décalage de score vers le nom de la ligne 3.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.14 — Nom seul sans score  📱 `#188`
- **Étapes** : 1. Une ligne avec nom, sans score. 2. Générer.
- **Attendu** : message, pas de tab.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.15 — Lignes entièrement vides ignorées  📱 `#188`
- **Étapes** : 1. Laisser des lignes totalement vides entre des lignes complètes. 2. Générer.
- **Attendu** : tab généré avec **uniquement** les lignes complètes, bien appariées.
- **Remarque** : Un tab à 6 contre 5 n'était jamais arrivé : fonctionne, à conserver.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.16 — Tab classique et HLorenzi identiques  📱 `#188`
- **Étapes** : 1. Même saisie. 2. Générer le tab classique, puis le tab HLorenzi.
- **Attendu** : mêmes paires nom ↔ score dans les deux.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-13.17 — Tab classique : adversaire connu  📱 `#122`
- **Étapes** : 1. War contre une équipe connue. 2. Comparer tab classique et tab HLorenzi.
- **Attendu** : en-tête identique (nom / tag du roster).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

---

## 14. Stats (Mes stats / Équipe)

> **Périmètre** : Bilan, indicateurs, flèches d'évolution, séries, Top/Bot 6, contributions, histogramme, podiums et saison transmise.

### CT-14.1 — Saison transmise : Classements → fiche joueur  📱 `#193`
- **Prérequis** : ≥ 2 saisons avec des chiffres différents.
- **Étapes** : 1. Classements, saison **N** (≠ en cours). 2. Ouvrir la fiche d'un joueur. 3. Idem avec **Tout l'historique**.
- **Attendu** : la fiche s'ouvre sur la saison N (puis tout l'historique) ; les chiffres correspondent.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.2 — Saison transmise : Mes stats → enfants  📱 `#193`
- **Étapes** : 1. Stats, saison N. 2. « **Résultats →** » ; 3. classement complet **Circuits** ; 4. classement complet **Adversaires**.
- **Attendu** : chaque écran enfant est sur la saison N.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.3 — Indépendance enfant / parent  📱 `#193` `#258`
- **Étapes** : 1. Dans l'enfant, changer la saison. 2. Retour.
- **Attendu** : le changement de saison est **global** : modifier la saison dans l'écran enfant la modifie aussi dans le parent et dans les autres écrans.
- **Constat recette 20/12** : KO. Comportement non voulu : la saison du parent reste inchangée alors qu'elle doit être changée partout.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.4 — Deux ouvertures successives  📱 `#193`
- **Étapes** : 1. Ouvrir une fiche joueur en saison N, retour. 2. Changer le parent en saison M, rouvrir la même fiche.
- **Attendu** : la fiche reflète M (pas de cache de N).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.5 — Sélecteurs Individuelles / Équipe  📱
- **Étapes** : 1. Alterner « Individuelles » et « Équipe ».
- **Attendu** : le contenu s'adapte (contribution seulement en Individuelles ; Contributeurs et Meilleurs baggeurs seulement en Équipe) ; aucune section vide non voulue.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.6 — Période : Saison / 5 dern. / 10 dern.  📱
- **Étapes** : 1. Parcourir les trois périodes, avec « Tout l'historique » puis une saison.
- **Attendu** : le 1ᵉʳ onglet s'appelle « Saison » ou « Historique » selon le menu ; 5 et 10 prennent les N dernières **parmi** la saison choisie.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.7 — Bilan : winrate et V/N/D  📱 `#294`
- **Étapes** : 1. Session `C-Leader`, Stats › équipe. 2. Filtrer sur la saison 4 ; dump UI. 3. Filtrer sur « Tout l'historique » ; dump UI. 4. Wars : compter les wars de l'historique filtré (une par dump défilé), dans chaque filtre.
- **Attendu** : saison 4 : 105 wars, **55-0-50**, winrate **52,38 %** ; tout l'historique : 440 wars, **217-2-221**, **49,32 %** (ATTENDUS.md, équipe 874) ; V + N + D = wars jouées dans les deux filtres ; nombre de wars comptées en 4 = bilan ; winrate = V / total (un nul n'est pas une victoire : 217/440 et non 219/440) ; proportions de la barre V/N/D cohérentes (capture).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.8 — Tuiles d'indicateurs et bouton ⓘ  📱
- **Étapes** : 1. Appuyer sur chaque ⓘ.
- **Attendu** : une explication en une phrase s'affiche et se ferme ; aucun texte tronqué ni libellé manquant (FR/EN).
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-14.9 — Flèches d'évolution : couleurs  📱🎯
- **Étapes** : 1. Observer winrate, score, % de courses gagnées, position moyenne, éclairs.
- **Attendu** : hausse = vert pour winrate/score/% ; **inversé** pour la position moyenne (baisse = bon) ; **pas de flèche d'évolution pour les éclairs**.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-14.10 — Position moyenne : décimale  📱
- **Étapes** : 1. Joueur ayant couru 2 courses en positions 4 et 5.
- **Attendu** : « 4,5 » ; jamais « 0 » ni valeur entière tronquée (CT-6.4).
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-14.11 — Régularité, amplitude, marges  📱
- **Étapes** : 1. Lire « Régularité (± X) », min – max, marges de victoire / défaite.
- **Attendu** : valeurs plausibles : min ≤ moyenne ≤ max ; marge de victoire > 0, marge de défaite < 0 ; absentes (ou « — ») sans victoire / sans défaite.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.12 — Marge de victoire sans aucune victoire  📱🎯
- **Étapes** : 1. Équipe/joueur sans victoire sur la période (5 dern.).
- **Attendu** : pas de « NaN » ni division par zéro ; état vide propre.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.13 — Séries : ordre réel des wars  📱🎯
- **Étapes** : 1. Comparer série en cours, records, « invaincu depuis » avec la liste datée des wars.
- **Attendu** : calcul dans l'ordre des dates ; un nul remet la série à zéro mais pas « Invaincu depuis » ; une défaite remet ce dernier à zéro.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.14 — Séries : deux wars le même jour  📱🎯
- **Prérequis** : deux wars créées le même jour, résultats opposés.
- **Attendu** : ordre stable (dates précises, pas seulement le jour) ; série en cours cohérente avec l'ordre réel.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.15 — Top 6 / Bot 6 : cas exacts  📱🎯
- **Étapes** : 1. Course où nos 6 joueurs sont 1-6 ; course où ils sont 7-12 ; course 1-5 + 12.
- **Attendu** : la 1ʳᵉ compte en Top 6, la 2ᵉ en Bot 6, la 3ᵉ ni l'un ni l'autre ; parts affichées sommant exactement 100 %.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.16 — Contribution (Individuelles)  📱
- **Étapes** : 1. Lire « Ta contribution » et la part d'éclairs.
- **Attendu** : autour de 16–17 % pour un joueur moyen ; part d'éclairs = 0 % sans éclairs (pas de NaN).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.17 — Contributeurs et baggeurs (Équipe)  📱
- **Étapes** : 1. Vue Équipe : lire les deux classements.
- **Attendu** : parts sommant 100 % ; tri décroissant ; joueur remplacé présent avec sa part réelle.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.18 — Histogramme des positions (vue Individuelles)  📱
- **Étapes** : 1. Lire l'histogramme en Individuelles. 2. Passer en Équipe.
- **Attendu** : Individuelles : 12 barres ; somme cohérente avec le nombre de courses courues ; aucune barre pour des courses non courues (joueur remplacé). **Équipe : pas d'histogramme** (comportement attendu).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.19 — Podiums : tri par fréquence  📱
- **Étapes** : 1. Podium Circuits puis Adversaires : tri « nombre de fois joué ».
- **Attendu** : libellés « Plus joués / Moins joués » et « Plus affrontés / Moins affrontés ».
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.20 — Podiums : seuil de 3 occurrences  📱🎯
- **Étapes** : 1. Tri par winrate ou score avec des circuits joués 1 ou 2 fois.
- **Attendu** : seuls les éléments joués ≥ 3 fois sont classés ; message si insuffisant.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.21 — Podiums : tri « Position » en vue joueur  📱
- **Étapes** : 1. Individuelles › podium Circuits › tri par score.
- **Attendu** : le tri s'appelle « Position » et classe sur la position moyenne (plus bas = meilleur).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.22 — Lien « Résultats → »  📱
- **Étapes** : 1. Appuyer sur « Résultats → » en Individuelles, puis en Équipe si présent.
- **Attendu** : historique filtré sur le joueur concerné, avec saison et filtre Amicaux/Officiels hérités.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.23 — Pourcentages : format unique  📱🎯
- **Étapes** : 1. Parcourir tous les pourcentages de l'écran.
- **Attendu** : arrondi au centième sans zéros inutiles (`50 %`, `33,5 %`, `33,33 %`), même format partout.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.24 — Stats avec une seule war  📱🎯
- **Étapes** : 1. Période « 5 dern. » sur un historique d'une war.
- **Attendu** : aucune stat absurde (régularité = ± 0, amplitude min = max) ni crash.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-14.25 — Stats sans war  📱🎯
- **Étapes** : 1. Saison vide.
- **Attendu** : écran vide lisible, aucune section cassée.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-14.26 — Changement de réglages très rapide  📱🎯
- **Étapes** : 1. Enchaîner saison, période, Individuelles/Équipe, filtres Officiels/Amicaux en < 3 s.
- **Attendu** : affichage final cohérent avec le **dernier** réglage ; pas de mélange ; pas de clignotement durable.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

---

## 15. Classements et fiches détaillées

> **Périmètre** : Onglets Joueurs / Adversaires / Circuits, recherche, tris, curseur, fiches et podiums.

### CT-15.1 — Les trois onglets  📱
- **Étapes** : 1. Joueurs, Adversaires, Circuits.
- **Attendu** : chaque onglet affiche ses colonnes (wars/occurrences, winrate, score moyen, participation pour les joueurs).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.2 — Joueurs : Membres et Alliés  📱 `#294`
- **Étapes** : 1. Session `C-Leader` Larii. 2. Classements (ou Joueurs) › onglet « Joueurs » ; dump UI. 3. Faire défiler jusqu'en bas, un dump par écran. 4. Rechercher les sections « Membres » et « Alliés » dans les dumps.
- **Attendu** : les sections « Membres » et « Alliés » existent, distinctes ; les joueurs de l'équipe 874 listés en Membres (ex. « Larii », « Guyal », « Nosta ») ; aucun pseudo présent à la fois dans Membres et dans Alliés (un allié devenu membre n'apparaît qu'une fois, CT-15.16).
- **Exécution** : `auto` · **Prérequis réf.** : `A1`, `D-Import`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.3 — Recherche par nom  📱🎯
- **Étapes** : 1. Rechercher « é », « E », un nom partiel, un nom avec emoji ou tiret.
- **Attendu** : filtrage insensible à la casse ; espace en fin de saisie toléré ; recherche vide = liste complète.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.4 — Tris (3 choix par onglet)  📱
- **Étapes** : 1. Appliquer chaque tri sur chaque onglet.
- **Attendu** : ordre décroissant correct ; égalités départagées de façon stable.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.5 — Curseur « occurrences minimum »  📱🎯
- **Étapes** : 1. Monter le curseur jusqu'au maximum. 2. Le redescendre à 0.
- **Attendu** : masque les entrées sous le seuil ; au maximum, liste vide avec message ; retour à 0 = tout revient.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.6 — Recherche + tri + curseur combinés  📱
- **Étapes** : 1. Combiner les trois réglages.
- **Attendu** : résultat = intersection logique ; réinitialiser un réglage ne casse pas les autres.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.7 — Adversaires : équipe multi-roster et wars historiques  📱🎯
- **Étapes** : 1. Parcourir la liste avec une équipe à plusieurs rosters, dont d'anciennes wars en `teamId` (B11).
- **Attendu** : un item par roster ; il n'existe **plus** de war historique au niveau équipe.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `E-Multi` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.8 — Fiche adversaire : contenu  📱
- **Étapes** : 1. Ouvrir une fiche adversaire.
- **Attendu** : nombre de confrontations, date de la dernière, winrate (rouge < 50 %, vert au-dessus), 5 dernières wars, séries, score/écart moyen, éclairs, circuits favoris/défavoris, historique complet en bas.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.9 — Fiche adversaire : sélecteur Joueur / Équipe  📱
- **Étapes** : 1. Alterner Joueur / Équipe.
- **Attendu** : stats recalculées ; pilotes et baggeurs visibles en Équipe uniquement ; libellé « Position » en Joueur.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.10 — Fiche adversaire : un seul affrontement  📱🎯
- **Étapes** : 1. Ouvrir un adversaire rencontré une seule fois.
- **Attendu** : pas de crash ; podiums avec message « pas assez de données » ; couleurs correctes.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-15.11 — Fiche adversaire : « Équipe inconnue »  📱🎯
- **Prérequis** : war contre une équipe absente du registre.
- **Étapes** : 1. Ouvrir la war › « Voir l'adversaire ».
- **Attendu** : pas de crash ; libellé « Équipe inconnue » ; scores intacts (FAQ).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.12 — Fiche circuit : contenu  📱
- **Étapes** : 1. Ouvrir une fiche circuit.
- **Attendu** : nombre de fois joué, performance colorée, score moyen, position moyenne, éclairs, répartition des positions ; en Équipe : pilotes, baggeurs et adversaires rencontrés.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.13 — Fiche joueur (stats)  📱
- **Étapes** : 1. Ouvrir un joueur depuis Classements. 2. Comparer avec le pôle Stats (Individuelles) d'un compte tel que ce joueur.
- **Attendu** : mêmes chiffres que l'onglet Individuelles pour ce joueur ; lien « Résultats → » opérationnel.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.14 — Fiche d'un allié ou d'un ancien membre  📱🎯
- **Étapes** : 1. Ouvrir un allié, puis un joueur ayant quitté l'équipe mais présent dans d'anciennes wars.
- **Attendu** : fiche cohérente, aucun avatar cassé, aucun « null » (CT-15.18).
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-15.15 — Podiums de joueurs : jamais Top = Flop  📱
- **Étapes** : 1. Pilotes/Baggeurs sur fiche circuit et adversaire avec 3, 4, 6 joueurs (cf. CT-15.19 à 16.16).
- **Attendu** : jamais le même joueur des deux côtés.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.16 — Alliés / membres : définition unique  📱 `#196`
- **Prérequis** : un membre avec `rosterId` non résolu (ex. valeur `"null"`, compte multi-roster à l'inscription) ; un allié.
- **Étapes** : 1. Classements : sections **Membres** et **Alliés**. 2. Fiche joueur › contributeurs. 3. Fiches Circuit / Adversaire.
- **Attendu** : le membre à `rosterId` non résolu reste **Membre** partout (et contributeur) ; l'allié est dans **Alliés**, exclu des Pilotes/Baggeurs.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Membre` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.17 — Équipe absente du DataStore : pas de bascule  📱🔧 `#196`
- **Prérequis** : `mkcTeam` absent (après échec de synchro initiale).
- **Étapes** : 1. Ouvrir Classements.
- **Attendu** : l'équipe n'est **pas** entièrement classée en Alliés ; contributeurs non vides.
- **Outil requis** : Debug › **vider le DataStore** (à créer, cf. § 0.6).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-15.18 — Aucune valeur `"null"` affichée  📱 `#178`
- **Étapes** : 1. Parcourir Profil, Équipe, Annuaire, listes de joueurs avec des users sans `currentWar`, `discordId` ou `name` en RTDB.
- **Attendu** : aucun texte « null » affiché ; champs vides ou masqués.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.19 — Podiums : 3 joueurs classés ou moins  📱 `#194`
- **Étapes** : 1. Classement Pilotes/Baggeurs avec ≤ 3 joueurs (ou fiche Circuit/Adversaire à faible effectif).
- **Attendu** : Top seul, aucune ligne Flop.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.20 — Podiums : 4 ou 5 joueurs  📱 `#194`
- **Étapes** : 1. Même test avec 4, puis 5 joueurs.
- **Attendu** : Flop = 1 ou 2 joueurs absents du Top, pire en premier.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.21 — Podiums : 6 joueurs et plus, toutes fiches  📱 `#194`
- **Étapes** : 1. Pilotes et Baggeurs sur Classements, fiche Circuit et fiche Adversaire avec ≥ 6 joueurs.
- **Attendu** : Top 3 et Flop 3 disjoints partout.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-15.22 — Classements : changements de saison rapides  📱 `#195`
- **Étapes** : 1. Changer de saison plusieurs fois très vite. 2. Trier / rechercher. 3. Parcourir les 4 onglets.
- **Attendu** : l'affichage correspond à la **dernière** saison choisie sur les quatre onglets ; pas de mélange de saisons.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-15.23 — Classements : non-régression  📱 `#195`
- **Étapes** : 1. Utiliser le curseur d'occurrences et le dropdown de saisons.
- **Attendu** : comportement inchangé ; dropdown de saisons toujours rempli.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

---

## 16. Annuaire

> **Périmètre** : Recherche de joueurs et d'équipes MKCentral, profils.

### CT-16.1 — Onglets Joueurs / Équipes  📱
- **Étapes** : 1. Ouvrir l'Annuaire par la loupe. 2. Alterner les onglets.
- **Attendu** : deux onglets, champs de recherche indépendants.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.2 — Recherche de joueurs : seuil et résultats  📱
- **Étapes** : 1. Taper 2 caractères. 2. Taper 3+. 3. Faire défiler pour charger d'autres pages.
- **Attendu** : rien sous 3 caractères ; résultats paginés ; pas de doublons entre pages.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.3 — Recherche de joueurs : aucun résultat  📱🎯 `#270`
- **Étapes** : 1. Taper un texte sans correspondance.
- **Attendu** : **loader** pendant la recherche, puis message « aucun résultat » ; pas de spinner infini ni d'écran vide.
- **Constat recette 20/12** : KO. L'écran reste vide : ni spinner ni message.
- **Note #270** : loader puis « Aucun résultat » (`RegistryViewModel.SearchStatus`). La recherche est plafonnée à 2 pages de résultats.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.4 — Recherche de joueurs : hors-ligne  📱🎯 `#270`
- **Étapes** : 1. Mode avion. 2. Rechercher un joueur.
- **Attendu** : **loader**, puis message d'erreur réseau explicite ; pas de crash ; reprise normale au retour du réseau.
- **Constat recette 20/12** : KO. Aucun loader ni message d'erreur : rien n'informe l'utilisateur.
- **Note #270** : loader puis « Erreur réseau, réessaie » si la 1ʳᵉ page échoue.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion`, `W-EnCours` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-16.5 — Profil d'un joueur hors équipe  📱
- **Étapes** : 1. Ouvrir un joueur d'une autre équipe. 2. En Admin/Leader : « Ajouter en allié ».
- **Attendu** : fiche (pseudo, pays, équipe…) ; ajout possible ; le joueur apparaît ensuite dans Alliés.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Admin`, `C-Leader` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.6 — Profil d'un joueur : champs MKCentral manquants  📱🎯
- **Étapes** : 1. Ouvrir un joueur sans avatar, sans pays, sans équipe.
- **Attendu** : pas de crash ; champs absents masqués (CT-3.6).
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `C-SansAvatar` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-16.7 — Recherche d'équipes : nom, tag, locale  📱
- **Étapes** : 1. Chercher par nom puis par tag, en minuscules et majuscules.
- **Attendu** : résultats parmi les équipes MK World actives d'au moins 6 joueurs synchronisées ; fonctionne hors-ligne.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion`, `X-Locale` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-16.8 — Profil d'équipe (Annuaire)  📱
- **Étapes** : 1. Ouvrir une équipe : rosters et joueurs. 2. Ouvrir un joueur depuis cette fiche.
- **Attendu** : navigation fluide, retour correct jusqu'à l'Annuaire.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-16.9 — Recherche de joueurs : dernier terme gagnant  📱 `#118` `#192`
- **Étapes** : 1. Annuaire › recherche joueurs. 2. Taper vite « mar » puis « mario ». 3. Répéter dans l'ajout d'allié (fiche équipe).
- **Attendu** : seuls les résultats de « mario » restent affichés, jamais ceux de « mar » arrivés en retard.
- **Constat recette 20/12** : OK mais la recherche dans le registre joueurs est **extrêmement lente** : optimiser (cf. cas de performance du pôle Annuaire).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.10 — Recherche : debounce et seuil de 3 caractères  📱🧰 `#118`
- **Étapes** : 1. Taper 1–2 caractères. 2. Taper 3+ caractères en continu, puis s'arrêter. 3. Observer le réseau/logs.
- **Attendu** : aucune requête MKCentral sous 3 caractères ni pendant la frappe ; une seule recherche après stabilisation ; la précédente est annulée à l'arrivée d'un nouveau terme.
- **Constat recette 20/12** : Debounce difficile à observer car la recherche est très lente.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-16.11 — Fiche équipe : alliés déjà présents exclus  📱 `#118` `#192`
- **Étapes** : 1. Fiche équipe › ajout d'allié. 2. Rechercher le nom d'un allié existant, avec des résultats sur plusieurs pages.
- **Attendu** : l'allié déjà présent n'apparaît sur **aucune** page, première page comprise.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.12 — Annuaire : la recherche joueurs ne vide pas Équipes  📱 `#192`
- **Étapes** : 1. Annuaire › saisir une recherche joueurs. 2. Passer sur l'onglet Équipes.
- **Attendu** : liste des équipes complète (ou filtrée par sa propre recherche).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-16.13 — Recherche de joueurs : temps de réponse  📱🎯 `#118`
- **Étapes** : 1. Annuaire › Joueurs, taper 3 caractères courants (« mar »). 2. Mesurer le délai d'affichage des résultats. 3. Idem dans l'ajout d'allié.
- **Attendu** : résultats affichés en quelques secondes au plus, avec un loader pendant l'attente ; frappe fluide.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

---

## 17. Profil, équipe, rôles et droits

> **Périmètre** : Onglets Joueur et Équipe, alliés, rôles, matrice des droits, multi-roster.

### CT-17.1 — Onglet Joueur : carte et informations  📱
- **Étapes** : 1. Ouvrir Profil › Joueur.
- **Attendu** : photo ou initiales, pseudo, pays, pastille de rôle, bio ; équipe + tag, date d'arrivée, code ami, Discord, date d'inscription, rôle.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-17.2 — Champs absents  📱🎯
- **Prérequis** : **C-SansAvatar**, joueur sans bio, sans pays, sans code ami.
- **Étapes** : 1. Ouvrir Profil › Joueur.
- **Attendu** : champs vides masqués ou tirets ; jamais « null » ni zones cassées (cf. CT-3.5, 2.8).
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `C-SansAvatar` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-17.3 — Version et dernière synchronisation  📱
- **Étapes** : 1. Lire le pied de page. 2. Rafraîchir. 3. Relire.
- **Attendu** : version = `versionName` installée ; date/heure de dernière synchro mise à jour après le rafraîchissement.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.4 — Onglet Équipe : carte et informations  📱
- **Étapes** : 1. Ouvrir Profil › Équipe.
- **Attendu** : logo (ou tag), nom, tag, date de création, bio ; compteurs membres / alliés cohérents avec les listes.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-17.5 — Membres : groupés par roster, rôles réels  📱
- **Prérequis** : **E-Multi**.
- **Étapes** : 1. Sous-onglet Membres.
- **Attendu** : regroupés par roster ; pastilles Leader (or) / Admin (bleu) / Membre (blanc) ; fiche d'un membre au toucher.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `C-Admin`, `C-Leader`, `E-Multi` · **Grappe** : `G-DESTRUCTIF` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-17.6 — Alliés : liste vide  📱🎯
- **Prérequis** : équipe sans allié.
- **Étapes** : 1. Sous-onglet Alliés.
- **Attendu** : état vide lisible ; bouton « Ajouter un ally » visible pour Admin/Leader seulement.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `C-Admin`, `C-Leader` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-17.7 — Ajouter un allié : nominal et échec  📱 `#270`
- **Étapes** : 1. « Ajouter un ally » › rechercher › ajouter. 2. Recommencer en mode avion.
- **Attendu** : l'allié apparaît ; **en échec** : « Échec de l'ajout de l'allié », le bottomsheet se ferme, rien n'est ajouté (CT-17.9) ; à chaque ouverture, la **recherche et les résultats sont réinitialisés** (l'allié tout juste ajouté n'est plus proposé).
- **Constat recette 20/12** : KO. En cas d'échec il ne se passe rien. De plus la recherche et le contenu du bottomsheet ne sont pas réinitialisés (l'allié ajouté reste présent dans la recherche).
- **Note #270** : échec → toast + fermeture du bottomsheet ; champ et résultats vidés à chaque ouverture.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-17.8 — Ajouter un allié déjà membre ou déjà allié  📱🎯
- **Étapes** : 1. Chercher un joueur déjà dans l'équipe ou déjà allié.
- **Attendu** : absent des résultats (CT-16.11) ; depuis sa fiche, pas de bouton « Ajouter en allié ».
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.9 — Ajout d'allié : pas de réécriture parasite  📱🔥 `#190`
- **Étapes** : 1. Ajouter un allié (Profil d'un joueur **et** Équipe › Alliés). 2. Déclencher une synchro / rafraîchissement. 3. Console : observer `newAllies/{teamId}`.
- **Attendu** : **aucune nouvelle écriture** pour cet allié après le rafraîchissement ; le sheet de l'onglet Équipe **ne se referme pas** tout seul.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `Console` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.10 — Ajouts successifs  📱 `#190`
- **Étapes** : 1. Ajouter 3 alliés à la suite. 2. Rafraîchir.
- **Attendu** : pas d'écritures multipliées ; liste d'alliés correcte, sans doublon.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.11 — Ajout d'allié : deux points d'entrée, même comportement  📱🧰 `#190`
- **Étapes** : 1. Ajouter un allié depuis : (a) le profil joueur, (b) l'onglet Équipe.
- **Attendu** : même comportement ; en cas d'échec : « Échec de l'ajout de l'allié » et rien d'ajouté.
- **Remarque** : L'outil Debug ne permet plus d'ajouter un allié (point d'entrée retiré).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.12 — Changer le rôle : droits  📱🎯
- **Étapes** : 1. En **C-Leader**, ouvrir la fiche d'un Membre puis d'un Admin ; essayer sur un autre Leader. 2. En **C-Admin** et **C-Membre**, ouvrir les mêmes fiches.
- **Attendu** : « Changer le rôle » (Admin ↔ Membre) uniquement pour le Leader sur un non-Leader ; absent sinon.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Membre`, `C-Admin`, `C-Leader` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-17.13 — Matrice des droits par rôle  📱🎯
- **Étapes** : 1. Pour chaque compte (Membre, Admin, Leader), tester : créer une war, ajouter un allié (équipe et fiche joueur), changer un rôle, nouvelle saison.
- **Attendu** : Membre : aucun ; Admin : war + allié ; Leader : tout. **Écarts connus B45** : « + » et bouton de fiche joueur encore visibles pour tous ; noter chaque écart.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Admin`, `C-Leader`, `S-Matrice` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-17.14 — Manager MKCentral = Leader  📱🔥🎯
- **Prérequis** : compte manager (non leader) d'une équipe MKCentral.
- **Étapes** : 1. Ouvrir le Profil.
- **Attendu** : pastille « Leader » affichée ; un manager MKCentral est **un Leader dans l'app** (role = 2) et a donc les droits Leader, **Nouvelle saison comprise**.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-17.15 — Bascule de rôle : avatar conservé  📱 `#190` `#107`
- **Prérequis** : C-Admin / C-Leader ; joueur cible **avec photo**.
- **Étapes** : 1. Fiche du joueur › changer son rôle (Membre ↔ Admin).
- **Attendu** : la **photo reste affichée** ; la pastille de rôle change (couleur et libellé) ; la valeur écrite en RTDB est cohérente (0 / 1).
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `C-Admin`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-17.16 — Libellés et couleurs des rôles  📱 `#107`
- **Étapes** : 1. Équipe › Membres : un Leader, un Admin, un Membre, un Allié.
- **Attendu** : Leader **or**, Admin **bleu**, Membre/Allié **blanc** ; libellés corrects.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `C-Admin`, `C-Leader` · **Grappe** : `G-DESTRUCTIF` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-17.17 — Valeurs persistées inchangées  🔥🧰 `#107`
- **Étapes** : 1. Créer un membre, un admin, un leader (login) ; ajouter un allié. 2. Console : relire `role` et `rosterId`.
- **Attendu** : Membre = **0**, Admin = **1**, Leader = **2** ; allié : `role = 0` et `rosterId = "-1"` ; équipe synthétique « 6v6 Squad » inchangée.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Admin`, `C-Leader`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : vérification code/logs : grep + logcat
- [ ] OK [ ] KO

### CT-17.18 — Absence de littéraux en code  🧰 `#107` `#178`
- **Étapes** : 1. `grep -rn '"123456789"\|"-1"' app/src/main/java` (hors définition unique). 2. `grep -rn "?.id.toString()\|?.teamID.toString()\|?.rosterID.toString()" app/src/main/java`.
- **Attendu** : aucune occurrence hors de la définition unique ; aucun site utilisé comme clé Firebase/identifiant.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : vérification code/logs : grep + logcat
- [ ] OK [ ] KO

### CT-17.19 — Multi-roster : prise en compte au redémarrage  📱
- **Étapes** : 1. Activer le Multi-roster, tuer et relancer l'app. 2. Vérifier stats et liste de joueurs.
- **Attendu** : stats étendues à tous les rosters après redémarrage ; réglage persistant.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.20 — Multi-roster : popup à l'activation et à la désactivation  📱 `#206`
- **Étapes** : 1. Profil › activer le Multi-roster, puis le désactiver.
- **Attendu** : la popup de redémarrage s'affiche dans les deux cas.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.21 — Multi-roster : ligne et interrupteur  📱 `#206`
- **Étapes** : 1. Taper sur la ligne, puis sur l'interrupteur.
- **Attendu** : même résultat : une seule popup par bascule.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-17.22 — Multi-roster : fermeture et traductions  📱 `#206`
- **Étapes** : 1. Fermer par « OK », puis par tap extérieur. 2. Revenir sur l'écran. 3. Passer l'app en EN.
- **Attendu** : popup fermée, ne réapparaît pas ; textes traduits FR/EN.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

---

## 18. Saisons

> **Périmètre** : Création de saison (rôles, hors-ligne, règles Firebase), saison 1 automatique, rattachement des wars.

### CT-18.1 — Saisons : hors-ligne, rien n'est écrasé  📱🔥 `#174` `#228`
- **Étapes** : 1. Noter `seasons/{teamId}` (Console) et le menu de saison. 2. **Mode avion**. 3. Rafraîchir. 4. Réseau OK, relire la Console.
- **Attendu** : `seasons/{teamId}` **strictement inchangé** ; saisons locales inchangées.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion`, `X-Locale`, `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.2 — Équipe sans nœud `seasons/`  📱🔥 `#174` `#270`
- **Prérequis** : équipe de test dont `seasons/{teamId}` n'existe pas.
- **Étapes** : 1. Rafraîchir.
- **Attendu** : **aucune écriture** en RTDB (pas de seed S1–S3) ; cache local des saisons vide ; le sélecteur n'affiche que « Tout l'historique ».
- **Constat recette 20/12** : KO. Aucune écriture en base, mais les saisons restent présentes en local (cache non vidé).
- **Note #270** : `fetchSeasons` vide le cache Room des saisons quand le nœud est absent (lecture en échec : rien ne change).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.3 — Plus d'outil « seed saisons »  📱🧰 `#174`
- **Étapes** : 1. Ouvrir l'écran Debug. 2. `grep -rn "seedInitialSeasons" app/src`.
- **Attendu** : plus d'entrée « seed saisons » ; aucune occurrence dans le code.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.4 — Nouvelle saison : bouton selon le rôle  📱
- **Étapes** : 1. Onglet Équipe en Membre, Admin, Leader.
- **Attendu** : bouton visible uniquement pour le Leader.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Admin`, `C-Leader` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.5 — Nouvelle saison : confirmation et annulation  📱🔥🎯
- **Étapes** : 1. Appuyer sur le bouton › refuser la confirmation. 2. Recommencer › confirmer.
- **Attendu** : refus = rien ne change ; confirmation = saison en cours close à la fin de la journée, nouvelle le lendemain ; avertissement « définitif » lisible.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-18.6 — Nouvelle saison sur équipe avec saisons  📱🔥 `#174` `#228` `#258`
- **Prérequis** : C-Leader.
- **Étapes** : 1. Profil › Équipe › **Démarrer une nouvelle saison** › confirmer. 2. Console : `seasons/{teamId}`. 3. Menu de saison.
- **Attendu** : saison courante **close** (fin de journée), nouvelle saison ouverte (lendemain) ; **historique intact** ; Room = RTDB ; l'Accueil reste **navigable immédiatement** (barre du bas, un seul retour).
- **Étapes (suite)** : 4. Appuyer sur **Accueil** (barre du bas) : 1 appui. 5. Retour système : l'app se ferme. Refaire avec le pôle **Stats** ouvert avant l'étape 1.
- **Constat recette 20/12** : KO. L'Accueil bugue après la création de saison : la barre du bas ne permet plus d'y accéder, il faut plusieurs retours système.
- **Note #258(a)** : retour à l'Accueil par `popBackStack` (état sauvegardé) ; cause non démontrée, **à confirmer sur appareil**. Un seul appui sur Accueil suffit, puis **un seul** retour système quitte l'app, y compris avec le pôle Stats ouvert avant. Après création, les écrans repartent sur la nouvelle saison (saison globale).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Leader`, `Console` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.7 — Nouvelle saison sur équipe sans saison  📱🔥 `#174` `#228` `#257`
- **Prérequis** : `seasons/{teamId}` absent.
- **Étapes** : 1. Démarrer une nouvelle saison.
- **Attendu** : création de la **saison n° 1**, qui débute à **minuit du jour du clic** (les wars du jour y sont comptées).
- **Constat recette 20/12** : OK, mais les wars créées avant la saison deviennent orphelines : voir « Première war : la saison 1 démarre automatiquement ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.8 — Première war : la saison 1 démarre automatiquement  📱🎯 `#257`
- **Étapes** : 1. Créer puis valider la première war de l'équipe (par n'importe quel roster). 2. Menu de saison, `seasons/{teamId}`.
- **Attendu** : dès la **création** de la première war, la **saison 1 démarre automatiquement** (à la date de la war ; si sa lecture ou écriture échoue : toast, war non créée) et la war y est rattachée ; aucune war **orpheline** sans saison.
- **Prérequis** : équipe **sans aucune saison**.
- **Constat recette 20/12** : Cf. CT-18.7 : les wars créées avant la première saison sont aujourd'hui orphelines.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.9 — Nouvelle saison indisponible pendant une war en cours  📱🔥🎯 `#257`
- **Étapes** : 1. Avec une war en cours, Équipe › chercher « Démarrer une nouvelle saison ». 2. Idem sur A2 (autre rôle).
- **Attendu** : le bouton reste visible au Leader mais la confirmation est **refusée** (toast « Impossible de démarrer une nouvelle saison pendant une war ») tant qu'une war est en cours sur un roster de l'équipe ; rien n'est écrit. Idem si la lecture de la war en cours échoue (hors-ligne).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion`, `C-Leader`, `W-EnCours` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.10 — War validée le jour de création de saison  📱🎯
- **Étapes** : 1. Créer une nouvelle saison (effective le lendemain). 2. Le **même jour**, valider une war créée avant.
- **Attendu** : la war compte pour la saison qui vient de se terminer (la nouvelle saison commence le lendemain) ; elle apparaît dans une seule saison.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.11 — Nouvelle saison hors-ligne  📱🔥 `#174` `#184` `#259`
- **Étapes** : 1. **Mode avion**. 2. Démarrer une nouvelle saison.
- **Attendu** : **popup fermée** d'emblée + **toast d'échec** (refus : lecture de la war en cours en échec, au bout de 10 s au plus) ; aucune écriture RTDB ; **Room inchangé** ; saison courante inchangée même après retour du réseau et rafraîchissement.
- **Constat recette 20/12** : KO. Le bouton Démarrer ne fait rien : il vaut mieux fermer la popup et afficher un toast d'erreur.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion`, `W-EnCours` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-18.12 — Lecture `seasons/` en échec ≠ écrasement  🔥 `#228`
- **Prérequis** : provoquer l'échec de lecture (règle temporairement refusant la lecture, ou réseau coupé juste avant la lecture).
- **Étapes** : 1. Démarrer une nouvelle saison.
- **Attendu** : **rien écrit** en RTDB ni Room ; toast d'erreur ; `seasons/{teamId}` non écrasé par une « saison n° 1 ».
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF` · **Raison** : lecture/écriture console Firebase (accès humain ou script REST à fournir)
- [ ] OK [ ] KO

### CT-18.13 — Écriture refusée par les règles  🔥 `#184`
- **Étapes** : 1. Règle RTDB refusant l'écriture sur `seasons/`. 2. Démarrer une saison.
- **Attendu** : toast d'erreur, Room intact ; aucun écart entre l'app et la RTDB.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF` · **Raison** : lecture/écriture console Firebase (accès humain ou script REST à fournir)
- [ ] OK [ ] KO

### CT-18.14 — Parcours nominal inchangé  📱 `#184`
- **Étapes** : 1. Réseau OK : nouvelle saison, migration, ajout d'allié, validation de war.
- **Attendu** : tout fonctionne comme avant, Room = RTDB.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

---

## 19. Navigation, filtres et état

> **Périmètre** : Barre du bas, retours, mémoire de position, filtres Amicaux / Officiels, saison propagée, double lancement.

### CT-19.1 — Barre du bas : les cinq pôles  📱
- **Étapes** : 1. Appuyer successivement sur Accueil, Wars, Stats, Classements, Profil.
- **Attendu** : chaque pôle s'ouvre, l'icône active est mise en évidence, aucun écran vide.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-19.2 — Mémoire de position par pôle  📱
- **Étapes** : 1. Dans Wars, ouvrir une war puis une course. 2. Aller sur Stats, puis revenir sur Wars.
- **Attendu** : on retrouve l'écran où l'on s'était arrêté dans Wars (état conservé).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.3 — Bouton retour depuis un pôle ≠ Accueil  📱
- **Étapes** : 1. Aller sur Stats. 2. Retour système. 3. Retour système depuis l'Accueil.
- **Attendu** : 2 → Accueil ; 3 → l'app se ferme.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.4 — Flèche ← des écrans de détail  📱
- **Étapes** : 1. Ouvrir détail war, détail course, fiche circuit, fiche adversaire, fiche joueur, fiche tournoi. 2. Appuyer sur ← puis sur le retour système.
- **Attendu** : les deux gestes ramènent exactement à l'écran précédent.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.5 — Retour prédictif (Android 14+)  📱🎯
- **Étapes** : 1. Dans un détail, amorcer le geste retour sans le terminer, puis annuler. 2. Le terminer.
- **Attendu** : pas de saut d'écran ni d'état perdu à l'annulation du geste.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.6 — Loupe Annuaire : Accueil et Classements uniquement  📱
- **Étapes** : 1. Vérifier la présence de la loupe sur les 5 pôles.
- **Attendu** : visible sur Accueil et Classements, ouvre l'Annuaire ; retour ramène au pôle d'origine.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.7 — Mise en arrière-plan prolongée  📱🎯
- **Étapes** : 1. Ouvrir l'app sur un détail. 2. Basculer 10 min vers une autre app. 3. Revenir.
- **Attendu** : retour sur le même écran ; si le process est tué, retour sur l'Accueil sans crash ni boucle de splash.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.8 — Filtre de saison propagé aux écrans enfants  📱
- **Étapes** : 1. Choisir une saison ancienne dans Classements. 2. Ouvrir joueur, adversaire, circuit, « Voir tout ».
- **Attendu** : les enfants restent sur cette saison ; « Voir par période » repart sur la saison en cours.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.9 — Filtre Amicaux / Officiels : dernière case verrouillée  📱🎯 `#270`
- **Étapes** : 1. Sur Accueil, Wars, Stats, Classements, Période : décocher Amicaux, puis tenter de décocher Officiels.
- **Attendu** : impossible de tout décocher, la dernière case cochée reste cochée, sur chacun des écrans.
- **Constat recette 20/12** : KO. Fonctionne sur Wars ; sur Accueil, Stats et Classements, tenter de décocher les deux vide l'écran (la case reste cochée).
- **Note #270** : `MKWarKindFilterRow` ne propage pas un changement sans effet (dernière case) ; plus de loader bloqué.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.10 — Filtre Amicaux / Officiels : non mémorisé, mais hérité  📱
- **Étapes** : 1. Décocher Officiels dans Classements. 2. Ouvrir une fiche joueur. 3. Quitter et rouvrir le pôle.
- **Attendu** : la fiche hérite du filtre ; la réouverture du pôle remet les deux cases cochées.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.11 — Tout décoché / tout filtré  📱🎯
- **Étapes** : 1. Combiner saison vide + Officiels seul + curseur au maximum sur chaque pôle.
- **Attendu** : jamais d'écran blanc ni de crash ; message d'état vide à chaque fois.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-19.12 — Double lancement et reprise rapide  📱🎯
- **Étapes** : 1. Lancer l'app, la quitter, la relancer aussitôt dix fois.
- **Attendu** : pas de doublon de synchro, pas de crash, splash relâché à chaque fois.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

---

## 20. Affichage : langues, thèmes et écrans

> **Périmètre** : Langues, thème sombre/clair, petits écrans, plein écran, images, animations.

### CT-20.1 — Langue FR / EN  📱
- **Étapes** : 1. Passer le téléphone en anglais, parcourir toute l'app. 2. Revenir en français.
- **Attendu** : aucun texte en dur d'une autre langue, aucun libellé manquant (`???`), traductions complètes ; pluriels corrects (1 victoire / 2 victoires).
- **Constat recette 20/12** : KO. Tout n'est pas traduit.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `X-Locale` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-20.2 — Autre langue système (ex. DE/ES)  📱
- **Étapes** : 1. Passer le téléphone dans une langue non prise en charge.
- **Attendu** : repli sur la langue par défaut (pas de crash, pas de clés brutes).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `X-Locale` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-20.3 — Mode sombre / clair  📱
- **Étapes** : 1. Basculer le thème système, parcourir les écrans.
- **Attendu** : contrastes lisibles, pas de texte noir sur fond noir, logos/icônes visibles.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-SYSTEME` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-20.4 — Petits écrans et tablettes  📱🎯
- **Étapes** : 1. Petit téléphone (≈ 5″), puis tablette / pliable.
- **Attendu** : aucune zone inaccessible ; grilles lisibles ; boutons non masqués par la barre du bas.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-20.5 — Zones tactiles  📱
- **Étapes** : 1. Utiliser « − / + » d'éclairs, ⓘ, cases Amicaux/Officiels au pouce.
- **Attendu** : cibles suffisamment grandes (~48 dp), pas de mauvais appui fréquent.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-20.6 — Mode plein écran / encoche / barre de gestes  📱
- **Étapes** : 1. Appareil à encoche et navigation par gestes.
- **Attendu** : aucun contenu masqué par l'encoche ni la barre système (edge-to-edge).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-20.7 — Images : logos d'équipes et avatars  📱🎯
- **Étapes** : 1. Parcourir listes avec équipes sans logo, avatars absents, URL invalide, mode avion.
- **Attendu** : repli propre (initiales / tag) ; pas d'image cassée ni de clignotement permanent.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `N-Avion` · **Grappe** : `G-RESEAU` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-20.8 — Animation Lottie : `onDismiss` une seule fois  📱🧰 `#204`
- **Étapes** : 1. Déclencher une animation à `iterations = 1`. 2. Observer le callback.
- **Attendu** : `onDismiss` appelé exactement une fois, à la fin de l'animation.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-20.9 — `MKText` : taille retrouvée  📱 `#204`
- **Étapes** : 1. Texte long réduit, puis texte court (score qui change, cellule réutilisée au défilement).
- **Attendu** : la taille repart de `fontSize` nominal.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

---

## 21. Robustesse : réseau, interruptions et système

> **Périmètre** : Réseau instable, portail captif, stockage plein, heure erronée, fuseaux, gros historique.

### CT-21.1 — Réseau instable (coupe / reprend)  📱🎯
- **Étapes** : 1. Pendant une saisie, alterner mode avion / réseau toutes les 5 s sur 1 min.
- **Attendu** : aucune course perdue ni dupliquée ; la synchro se rattrape à la reconnexion.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-21.2 — Wi-Fi sans accès Internet (portail captif)  📱🎯
- **Étapes** : 1. Se connecter à un Wi-Fi sans Internet. 2. Rafraîchir, rechercher un joueur, démarrer une war.
- **Attendu** : échecs gérés par les messages prévus ; pas de chargement infini.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-21.3 — Espace de stockage presque plein  📱🎯
- **Étapes** : 1. Remplir le stockage, tenter une synchro et un partage de tab.
- **Attendu** : erreurs gérées, pas de corruption de la base locale.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `X-Locale` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-21.4 — Heure du téléphone erronée  📱🎯
- **Étapes** : 1. Régler la date en avance de plusieurs jours (ou en arrière). 2. Créer une war, valider, regarder les listes et la période.
- **Attendu** : ordre des wars cohérent ; pas de plantage ; noter le classement d'une war « du futur ».
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `X-Horloge` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-21.5 — Changement de fuseau / heure d'été  📱🎯
- **Étapes** : 1. Changer le fuseau (ex. UTC → UTC+10). 2. Revisiter Période et regroupement par mois.
- **Attendu** : dates affichées cohérentes ; aucune war qui change de jour de façon incohérente dans les bornes de période.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `X-Horloge` · **Grappe** : `G-SYSTEME`
- [ ] OK [ ] KO

### CT-21.6 — Gros historique  📱🎯
- **Prérequis** : équipe avec 200+ wars (ou compte de test volumineux).
- **Étapes** : 1. Ouvrir Wars, Stats, Classements, défiler vite, changer de saison.
- **Attendu** : fluidité acceptable, pas de ANR ni d'écran figé > 2 s ; mémoire stable.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import`, `D-Volumineux` · **Grappe** : `G-DESTRUCTIF` · **Raison** : jugement de performance subjectif (hors dump UI)
- [ ] OK [ ] KO

### CT-21.7 — Avatars et logos hors-ligne : placeholders  📱🎯 `#275`
- **Prérequis** : app installée, images MKCentral jamais chargées (données effacées ou cache vidé), puis mode avion.
- **Étapes** : 1. Ouvrir Accueil, Wars, une war en cours, Stats, Classements, Profil. 2. Observer les avatars joueurs et les logos d'équipe.
- **Attendu** : aucune zone vide ni image cassée : avatar joueur → initiales sur pastille colorée ; logo d'équipe → tag (2 lettres) sur la couleur de l'équipe ; chemin absent → `default_logo`. Au retour du réseau, les vraies images remplacent les placeholders.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `N-Avion`, `I-Neuf`, `W-EnCours` · **Grappe** : `G-RESEAU` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

---

## 22. Cas limites transverses

> **Périmètre** : Pseudos exotiques, doublons de pseudo, scores aux bornes.

### CT-22.1 — Joueur au pseudo exotique  📱🎯
- **Étapes** : 1. Joueur dont le pseudo contient emoji, accents, caractères asiatiques, espaces multiples ou 25+ caractères.
- **Attendu** : affichage correct partout (listes, tab, classements) ; recherche fonctionnelle ; pas de rupture de mise en page.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-22.2 — Deux joueurs de même pseudo  📱🎯
- **Étapes** : 1. Équipe avec un membre et un allié homonymes.
- **Attendu** : distinction possible (tag/rôle) ; stats non fusionnées (identifiants distincts).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-22.3 — Score exactement aux bornes  📱🎯
- **Étapes** : 1. Course gagnée 1-2-3-4-5-6 (61 pts) puis perdue 7-12 (21 pts). 2. War 12 courses toutes à 61 / toutes à 21.
- **Attendu** : score maximal 732 / minimal 252 pour 12 courses ; aucune valeur hors bornes, pas de dépassement d'affichage.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

---

## 23. Sécurité Firebase (console)

> **Périmètre** : Auth anonyme, règles RTDB, parcours release.

### CT-23.1 — Auth anonyme activée  🔥 `#129`
- **Étapes** : 1. Console › Authentication › Sign-in method.
- **Attendu** : fournisseur **Anonymous** activé.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : lecture/écriture console Firebase (accès humain ou script REST à fournir)
- [ ] OK [ ] KO

### CT-23.2 — Règles RTDB `auth != null`  🔥 `#129`
- **Étapes** : 1. Console › RTDB › Règles. 2. Simulateur : lecture et écriture **non authentifiées** sur `wars/...`, puis authentifiées.
- **Attendu** : règles `.read` / `.write` exigent `auth != null` ; non authentifié **refusé**, authentifié accepté.
- **Constat recette 20/12** : OK mais Firebase envoie toujours le mail « règles non sécurisées » : trouver comment le faire cesser (durcissement par équipe).
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : lecture/écriture console Firebase (accès humain ou script REST à fournir)
- [ ] OK [ ] KO

### CT-23.3 — Parcours complet sur build release  📱 `#129`
- **Étapes** : 1. Installer un **build release**. 2. Connexion, war en cours temps réel, historique, alliés, saisons, tags, outils Debug.
- **Attendu** : toutes les fonctions opérationnelles avec les nouvelles règles.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import`, `B-Release`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : nécessite un build release signé / une ancienne version installée par l'humain
- [ ] OK [ ] KO

---

## 24. Parcours de bout en bout

> **Périmètre** : Scénarios complets à dérouler après les pôles : à faire en dernier.

### CT-24.1 — Premier lancement → première war validée  📱🎯
- **Prérequis** : app désinstallée puis réinstallée ; compte **C-Admin** ; réseau OK.
- **Étapes** : 1. Onboarding complet. 2. Connexion Discord. 3. Wars › « + » › adversaire › 6 joueurs › Démarrer. 4. Saisir 12 courses. 5. Valider. 6. Consulter Accueil, Wars, Stats, Classements.
- **Attendu** : aucune erreur ni écran blanc ; la war apparaît dans l'historique, l'Accueil, les Stats et les Classements avec des chiffres cohérents entre eux.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Admin`, `I-Neuf` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

### CT-24.2 — Même war vue sur deux appareils en direct  📱🎯
- **Prérequis** : **A1** et **A2** sur la même équipe.
- **Étapes** : 1. A1 démarre une war. 2. Saisir 3 courses sur A1. 3. Observer A2 sans toucher. 4. Valider sur A1.
- **Attendu** : A2 voit la bannière « En direct » apparaître, le score évoluer course après course, puis la bannière disparaître à la validation ; la war est dans l'historique de A2 après synchro.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `A2` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-24.3 — War 12 courses avec pénalité, remplacement et éclairs  📱🎯 `#255`
- **Étapes** : 1. Saisir 4 courses avec éclairs. 2. Remplacer un joueur. 3. Pénalité −15 à chaque camp. 4. Saisir les 8 dernières. 5. Valider. 6. Ouvrir le détail et générer le tab.
- **Attendu** : scores, pénalités (une seule déduction), éclairs, joueur remplacé (courses jouées entre parenthèses sur le tab) cohérents partout.
- **Constat recette 20/12** : KO. Les pénalités sont déduites plusieurs fois sur le tab, pour chaque équipe (−45 au lieu de −15). Le reste est correct.
- **Note #255** : cause non reproduite en code (somme unique `WarDetails.penaltyOf`, une seule déduction) ; **à confirmer sur appareil**.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-24.4 — Annulation d'une war en cours  📱
- **Étapes** : 1. Démarrer une war, saisir 2 courses. 2. Plus d'actions › Annuler la war › confirmer. 3. Vérifier Accueil, Wars, Stats.
- **Attendu** : la war disparaît partout, aucune trace dans les stats ; le « + » réapparaît ; une nouvelle war démarre sans résidu de la précédente.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-24.5 — Déconnexion puis reconnexion complète  📱
- **Étapes** : 1. Profil › Déconnexion. 2. Se reconnecter avec le même compte. 3. Comparer Accueil / Stats avec les captures d'avant.
- **Attendu** : toutes les données reviennent à l'identique après la synchro initiale.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-24.6 — Fin de saison : nouvelle saison puis consultation  📱🔥🎯
- **Prérequis** : **C-Leader**, équipe de test.
- **Étapes** : 1. Équipe › Démarrer une nouvelle saison › confirmer. 2. Consulter le menu de saison partout. 3. Créer une war.
- **Attendu** : la saison précédente est close, la nouvelle est sélectionnée par défaut ; les stats « saison » repartent à vide ; la war créée est rattachée à la nouvelle saison. **Une war validée le jour même de la création de saison** (le changement prend effet le lendemain) compte pour la saison qui vient de se terminer.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Leader` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-24.7 — War 12 joueurs complète vs ATTENDUS.md  📱🎯 `#277`
- **Prérequis** : `D-Import`, session `C-Leader` (Larii 18595, équipe 874), saison 4 sans war en cours. Référence : `test-data/ATTENDUS.md` (équipe 874, saison 4).
- **Étapes** : 1. Dump UI de l'Accueil, noter V-N-D, winrate, score moyen saison 4. 2. Wars › « + » › adversaire « Dash Team » › 6 joueurs de l'équipe › Démarrer. 3. Saisir 12 courses aux scores fixés par le script (jeu fixe : à chaque course, les 6 joueurs de l'équipe terminent aux positions 1, 3, 5, 8, 10 et 12 ; aucune pénalité). 4. Valider la war. 5. Dump UI du détail de war : scores, écart. 6. Dump UI de l'Accueil et des Stats équipe saison 4.
- **Attendu** : par course 15+10+8+5+3+1 = 42 points, soit un score brut de **504 – 480** (984 − 504) sur 12 courses, net identique (aucune pénalité), écart **+24**, résultat **Victoire**. Saison 4 (ATTENDUS.md : 105 wars, 55-0-50, 52,38 %, score moyen 504) devient **106 wars, 56-0-50, 52,83 %, score moyen 504** (53429 / 106 = 504.05) ; la war est la plus récente de l'historique.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Leader`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-24.8 — Reprise d'une war après kill de l'app  📱🎯 `#277`
- **Prérequis** : `D-Import`, session `C-Admin`, équipe 874.
- **Étapes** : 1. Démarrer une war et saisir 4 courses. 2. `adb shell am force-stop fr.harmoniamk.statsmkworld`. 3. Relancer l'app. 4. Dump UI de l'Accueil. 5. Appuyer sur la bannière de war en cours. 6. Saisir la course 5 puis valider la war en 12 courses.
- **Attendu** : après 3 : Accueil avec bannière « En direct » et score à 4 courses ; après 5 : 4 courses présentes, la course 5 s'ajoute (5 au total, aucune duplication) ; après 6 : la war est dans l'historique avec 12 courses.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Admin`, `W-EnCours` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-24.9 — Édition d'une course validée  📱🎯 `#277`
- **Prérequis** : `D-Import`, session `C-Leader`, war validée de l'équipe 874 (ex. CT-24.7).
- **Étapes** : 1. Ouvrir le détail de la war. 2. Ouvrir la course 3 en édition. 3. Changer la position d'un joueur (ex. 4ᵉ → 1ʳᵉ). 4. Enregistrer. 5. Revenir au détail puis aux Stats joueur.
- **Attendu** : le score de la course 3 et le score de war sont recalculés (écart = barème nouveau − ancien pour ce joueur, des deux côtés cohérents) ; le détail et le tab affichent la nouvelle position ; les stats du joueur (position moyenne) intègrent la modification ; aucune autre course modifiée.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Leader` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-24.10 — Clôture de saison puis cohérence des stats  📱🎯 `#277`
- **Prérequis** : `T-Dédiée` (équipe 3240), session `C-Leader` (Hope 16304), 4 saisons dont la 4ᵉ en cours.
- **Étapes** : 1. Dump UI du menu de saison et des stats « saison » (3240). 2. Équipe › Démarrer une nouvelle saison › confirmer. 3. Dump UI du menu de saison. 4. Dump UI des stats « saison » et « tout l'historique ». 5. Créer une war et la valider (12 courses). 6. Dump UI de Wars.
- **Attendu** : 5 saisons dont la 4ᵉ close (avec `end`) ; la 5ᵉ sélectionnée par défaut ; stats saison à 0 wars ; « tout l'historique » inchangé avant la war ; la war créée apparaît dans la saison 5 uniquement ; les totaux de la saison 4 sont inchangés (comparer à l'étape 1).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `T-Dédiée`, `C-Leader` · **Grappe** : `G-DESTRUCTIF`
- [ ] OK [ ] KO

### CT-24.11 — Synchro multi-appareils : saisie croisée  📱🎯 `#277`
- **Prérequis** : `D-Import`, `A2` (2 émulateurs), session `C-Admin` sur A1 et un autre joueur de l'équipe sur A2, équipe 874.
- **Étapes** : 1. A1 : démarrer une war. 2. A2 : dump UI de l'Accueil. 3. A1 : saisir 3 courses. 4. A2 : dump UI de l'Accueil et de la war en cours (sans toucher). 5. A1 : valider la war (12 courses). 6. A2 : dump UI de l'Accueil puis de Wars.
- **Attendu** : A2 : bannière « En direct » présente après 1 ; score égal à celui de A1 après chaque course (délai ≤ 10 s) ; bannière absente après 5 ; la war est dans l'historique de A2 avec le même score que sur A1.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `A2`, `C-Admin` · **Grappe** : `G-WAR`
- [ ] OK [ ] KO

### CT-24.12 — Hors-ligne puis retour réseau : saisie conservée et synchronisée  📱🎯 `#277`
- **Prérequis** : `D-Import`, `N-Avion`, session `C-Admin`, équipe 874, `A2` pour constater la synchro (sinon console `Console`).
- **Étapes** : 1. Démarrer une war (réseau OK). 2. `airplane-mode enable`. 3. Saisir 3 courses. 4. Dump UI : score et courses. 5. `airplane-mode disable`, attendre 15 s. 6. Observer A2 (ou lire `currentWars` par REST).
- **Attendu** : après 4 : les 3 courses sont visibles localement, aucun message bloquant ; après 6 : la war distante contient exactement 3 courses (ni perte ni doublon) avec le même score ; le réseau est rétabli à la fin (§ 0.3).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `N-Avion`, `A2`, `C-Admin`, `W-EnCours` · **Grappe** : `G-RESEAU`
- [ ] OK [ ] KO

---

## 25. Exactitude des statistiques (jeu de données) — itération suivante

> **Périmètre** : jeu de données étoffé (#279 : 400 à 500 wars 12p par équipe, wars scénario tracées) ; valeurs recalées sur `test-data/ATTENDUS.md` (régénéré par `gen_rtdb.py`). Les cas « position moyenne / moyenne décimale / joueur remplacé » (anciennement § 12) y sont rattachés ; ils nécessitent un jeu de données adapté. Attendus détaillés : `docs/recette/test-data/ATTENDUS.md`.

### CT-25.1 — Joueur remplacé : stats war vs circuit  📱 `#181`
- **Prérequis** : joueur remplacé **après 4 courses**.
- **Étapes** : 1. Stats du joueur remplacé : bilan / winrate / points par war. 2. Stats **circuit** : Stats joueur, fiche Circuit, fiche Adversaire.
- **Attendu** : la war **n'entre pas** dans son bilan/winrate/points par war ; ses **4 courses comptent** dans les stats circuit.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.2 — Aucune course non courue comptée  📱 `#181`
- **Étapes** : 1. En vue joueur, fiche Circuit d'un circuit couru par d'autres que lui dans la même war.
- **Attendu** : seules les courses réellement courues par lui sont comptées.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.3 — Position moyenne fiche Circuit (joueur)  📱 `#160`
- **Prérequis** : positions 1 et 2 sur deux manches.
- **Étapes** : 1. Fiche Circuit en vue joueur.
- **Attendu** : **1,5**, pas « 0 ».
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.4 — Joueur remplacé : moyenne sur manches courues  📱 `#160`
- **Étapes** : 1. Fiche Circuit d'un joueur remplacé en cours de war.
- **Attendu** : la moyenne n'inclut que les manches courues (aucune dilution par des manches non courues).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.5 — Fiche Circuit vue équipe : position décimale  📱 `#183`
- **Étapes** : 1. Fiche Circuit, vue **équipe**.
- **Attendu** : position moyenne d'équipe **décimale** (ex. 5,3), non arrondie à l'entier.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.6 — Pilotes (Circuit et Adversaire) : tri sur position  📱 `#183`
- **Étapes** : 1. Fiche Circuit › Pilotes. 2. Fiche Adversaire › Pilotes.
- **Attendu** : positions décimales ; tri **croissant** sur la position moyenne **affichée** ; les deux écrans donnent la même logique.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.7 — Jeu importé : volumes et saisons  📱🎯 `#279`
- **Prérequis** : import des jeux de wars (`wars.json`, ~6 Mo), des saisons, `users` et `newAllies` effectué, synchro faite en **Larii**.
- **Étapes** : Pôle Wars : lire le titre pour « Tout l'historique » puis pour chaque saison ; menu de saison.
- **Attendu** : Titre : 440 wars (tout l'historique) ; S1 : 100, S2 : 120, S3 : 115, S4 : 105. Quatre saisons au menu, **S4 sélectionnée par défaut** (en cours). Saisons : Juin–Sept 2025 · Sept 2025–Mai 2026 · Mai–Oct 2026 · depuis le 19/10/2026.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.8 — Bilan d'équipe par saison (Stats › Équipe)  📱 `#279`
- **Prérequis** : Stats › Équipe, période « Saison » (1ᵉʳ onglet), filtres Amicaux + Officiels cochés.
- **Étapes** : Parcourir S1, S2, S3, S4 puis « Tout l'historique ».
- **Attendu** : V-N-D (winrate) — S1 : 46-1-53 (46 %); S2 : 67-0-53 (55,83 %); S3 : 49-1-65 (42,61 %); S4 : 55-0-50 (52,38 %); Historique : 217-2-221 (49,32 %). La barre proportionnelle suit ces valeurs.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.9 — Score, amplitude, régularité et marges d'équipe  📱🎯 `#279`
- **Prérequis** : Stats › Équipe.
- **Étapes** : Lire score moyen, amplitude min–max, régularité, marges de victoire et de défaite, en S4 puis en « Tout l'historique ».
- **Attendu** : S4 : moyenne 504 → écart affiché +24, min–max 391 – 599, régularité ± 53, marge de victoire +112, marge de défaite -74. Historique : moyenne 504 → +24, min–max 365 – 639, régularité ± 51, marge de victoire +114, marge de défaite -64. (Scores **bruts**, pénalités non déduites ; marges **nettes**.)
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.10 — Bilan de Larii (Stats › Individuelles) : wars jouées en entier seulement  📱🎯 `#279`
- **Étapes** : Stats › Individuelles : relever « Wars jouées » et le bilan pour chaque saison.
- **Attendu** : S1 : 92 wars, 41-1-50 (44,57 %); S2 : 101 wars, 53-0-48 (52,48 %); S3 : 99 wars, 42-1-56 (42,42 %); S4 : 101 wars, 52-0-49 (51,49 %); Historique : 393 wars, 188-2-203 (47,84 %). Les wars où Larii a été remplacé, ou est entré en cours de route, n'y figurent **pas** (total équipe : 440, Larii en a 401 avec ≥ 1 course et 393 en entier).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.11 — Larii : position moyenne, points par war, éclairs par war  📱 `#279`
- **Étapes** : Stats › Individuelles : S4 puis « Tout l'historique ».
- **Attendu** : S4 : position moyenne 6,16, points/war 86, éclairs/war 0,47. Historique : position moyenne 6,20, points/war 86, éclairs/war 0,47, régularité ± 17, min–max 42 – 132. Position moyenne **décimale** (jamais « 0 », cf. CT-6.4).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.12 — Contribution de Larii  📱🎯 `#279`
- **Étapes** : Stats › Individuelles › « Ta contribution », « Tout l'historique ».
- **Attendu** : Part des points d'équipe ≈ 17,14 % (points de Larii 33845 / équipe 197492, wars entières) ; part des éclairs ≈ 21,53 % (183 / 850). Tolérance : ± 0,1 point (arrondis).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.13 — Séries (équipe)  📱🎯 `#279`
- **Prérequis** : Stats › Équipe › Records & séries ; Accueil › bandeau de série (vue Équipe).
- **Étapes** : Relever série en cours, records et « invaincu depuis », par saison. Un nul **en tête** est ignoré, un nul **dans** la série la coupe.
- **Attendu** : S1 : en cours +1, record V 5, record D 8, invaincu depuis 1 war(s); S2 : en cours -2, record V 6, record D 5, invaincu depuis 0 war(s); S3 : en cours +1, record V 4, record D 6, invaincu depuis 2 war(s); S4 : en cours +3, record V 5, record D 5, invaincu depuis 3 war(s); Historique : en cours +3, record V 6, record D 8, invaincu depuis 3 war(s). (En cours : + = victoires, − = défaites.) S3 se termine par un nul (16/10/2026 22:15, après pénalité) **ignoré** en tête : la série en cours est celle d'avant le nul. Accueil, saison S4 : flamme verte « Série de 3 victoires ».
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.14 — Top 6 / Bot 6 (manches parfaites / ratées)  📱🎯 `#279`
- **Étapes** : Stats › Équipe › Records & séries, « Tout l'historique » puis chaque saison.
- **Attendu** : Historique : Top 6 = 34, Bot 6 = 12 ; par saison (Top/Bot) : S1 7/2, S2 12/5, S3 8/3, S4 7/2. Liste datée complète : `ATTENDUS.md` (roster 3931, « Manches Top 6 et Bot 6 »). Manches repères : war 20/11/2025 23:45 (deux Top 6), war 02/09/2026 20:30 (une Bot 6), war 05/12/2026 22:30 (une Top 6). Parts affichées sommant 100 %.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.15 — Manches gagnées et score moyen par manche (équipe)  📱 `#279`
- **Étapes** : Stats › Équipe, S2 puis « Tout l'historique ».
- **Attendu** : S2 : 55,9 % de manches gagnées (> 41), score moyen par manche 42 → écart (2 × (42 − 41) = 2). Historique : 52,67 %, score moyen par manche 42.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.16 — Pénalités : points perdus et affichage  📱🎯 `#279`
- **Étapes** : Stats › Équipe › « Points perdus en pénalités » par saison ; ouvrir les wars à pénalités de S2 (détail de war).
- **Attendu** : Points perdus (pénalités **subies**) : S1 60, S2 60, S3 30, S4 80, historique 230. Wars à pénalités en S2 (3) : 26/10/2025 22:30 nous 20+nous 10; 14/11/2025 23:15 nous 10+eux 15; 10/05/2026 23:58 nous 20. Chaque pénalité déduite **une seule fois** du bon camp sur la carte de score ; chaque war pénalisée contient un circuit rejoué (repick).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.17 — War gagnée en brut mais perdue après pénalité  📱🎯 `#279`
- **Étapes** : Ouvrir 10/05/2026 23:58 et 02/12/2026 22:45 (liste Wars, détail).
- **Attendu** : 10/05/2026 23:58 : brut 497 – 487, pénalité nous 20, net -10 → **Défaite** (rouge) ; 02/12/2026 22:45 : brut 495 – 489, pénalité nous 20, net -14 → **Défaite** (rouge). Comptée comme défaite partout (liste, bilan, séries, Accueil).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.18 — Matchs nuls, dont un après pénalité  📱🎯 `#279`
- **Étapes** : Filtre « Nuls » du pôle Wars ; ouvrir les nuls.
- **Attendu** : 2 nuls : 03/08/2025 23:30 (492 – 492, pénalités 0/0), 16/10/2026 22:15 (497 – 487, pénalités 10/0). Écart « 0 » en blanc, pastille blanche, nul non compté comme victoire.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-25.19 — Forme récente : 5 et 10 dernières wars (équipe)  📱🎯 `#279`
- **Prérequis** : Stats › Équipe, période « 5 dern. » puis « 10 dern. », « Tout l'historique » ; Accueil › Momentum.
- **Étapes** : Relever winrate, score moyen, % de manches gagnées, éclairs/war et leurs flèches d'évolution.
- **Attendu** : 5 dernières : 3-0-2, winrate 60 % (+10.68 pt vs historique), score moyen 519 (+15 vs 504), manches gagnées 61,67 %, éclairs/war 2,40 ; 10 dernières : 7-0-3, winrate 70 % (+20.68 pt vs historique), score moyen 521 (+17 vs 504), manches gagnées 66,67 %, éclairs/war 2,20. Éclairs : évolution **sans couleur**.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-25.20 — Classement des adversaires  📱🎯 `#279`
- **Étapes** : Classements › Adversaires, « Tout l'historique » ; tri par nombre ; curseur « occurrences minimum » à 3 puis 6.
- **Attendu** : classement progressif (40 adversaires) : Butiteam : 106 wars, 55-0-51 (51,89 %); Dash Team : 65 wars, 35-0-30 (53,85 %); Hades : 45 wars, 15-0-30 (33,33 %); Dry Shell : 33 wars, 17-1-15 (51,52 %); Brigade Fantôme : 26 wars, 14-1-11 (53,85 %); Les Singes en Balade : 20 wars, 12-0-8 (60 %); Talentless : 17 wars, 9-0-8 (52,94 %) ; viennent ensuite altomare 14, airship gang 12, brilliant 11, Bing bong bots 9, etc., jusqu'à 6 adversaires à 2 wars et 12 à 1 war (égalités à départager ; dont Hades (id d'équipe), adversaire inconnu et 6v6 Squad, 1 war chacun). Curseur à 3 : 22 adversaires restent (le dernier à 3 wars : Arcanum Spearhead, Chicos que Lloran) ; à 6 : 16 adversaires (jusqu'à AfterDark et Addams Family, 6 wars chacun).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.21 — Adversaires atypiques  📱🎯 `#279`
- **Étapes** : Classements › Adversaires ; ouvrir les wars correspondantes (liste Wars).
- **Attendu** : Id d'équipe historique `3176` : affiché sous le nom de l'équipe Hades (niveau équipe, **à côté** du roster Hades `3929`, cf. B11) ; id `99999` : « Équipe inconnue » avec scores intacts ; id `123456789` : « 6v6 Squad » (wars amicales sans adversaire MKCentral). Dates : Hades (id d'équipe) 31/08/2025 23:00, adversaire inconnu 03/08/2025 19:30, 6v6 Squad 25/08/2025 21:30.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.22 — Classement des circuits et seuil des podiums  📱🎯 `#279`
- **Étapes** : Classements › Circuits ; Stats › Équipe › podium Circuits (tri par fois joué, winrate, score).
- **Attendu** : Plus joués : rCI1 ×382, rWSh ×348, rGV3 ×343. Circuits à moins de 3 manches (absents des podiums winrate / score, présents en tri « fois joué ») : rGV2 ×1, rMC3 ×1, rGV1 ×2. Jamais joués : DBB, rMC2. Jamais le même circuit en Top et en Flop.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.23 — Fiche circuit rCI1 (vue équipe)  📱 `#279`
- **Étapes** : Classements › Circuits › rCI1.
- **Attendu** : rCI1 joué 382 fois ; manches gagnées 51,05 % ; score moyen de manche 41 ; éclairs 82. Somme des positions du circuit = somme des courses de la liste.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.24 — Fiche circuit rCI1 en vue joueur (Larii)  📱🎯 `#279`
- **Prérequis** : Classements › Circuits › rCI1, sélecteur Joueur.
- **Étapes** : Lire « fois joué » et position moyenne ; comparer avec la vue Équipe.
- **Attendu** : Courses réellement courues par Larii : 350 (vue équipe : 382) ; position moyenne 6,58. Les manches d'une war où Larii a été remplacé comptent **uniquement** si c'est lui qui les a courues.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.25 — Classement des joueurs, membres et alliés  📱🎯 `#279`
- **Étapes** : Classements › Joueurs (Membres puis Alliés), « Tout l'historique ».
- **Attendu** : Wars jouées en entier (≥ 1 course) : Larii 393 (401), Guyal 258 (267), Aiko 238 (245), Vava / Ahri / Spirit 228 (235), Marss 220 (231), Nosta 209 (214), Spara 184 (186), Symen 84 (86). Une seule war : Avend. Sans aucune war : AFtt11, Louloutre, Zρh (membres présents dans la liste à 0 war ; alliés sans war à vérifier : absents ou à 0). Alliés listés : 10 dans la liste.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.26 — Larii remplacé en cours de war  📱🎯 `#279`
- **Étapes** : Ouvrir la war du 04/09/2025 19:45 ; fiche Larii ; fiche circuit d'un circuit couru par Larii dans cette war.
- **Attendu** : Larii a couru 4 courses sur 12 ; l'entrant (Symen) a couru les 8 autres. La war est **exclue** de ses stats de war (wars jouées, winrate, points/war) mais ses 4 courses comptent dans ses stats de circuit. Sur le tab : « Larii (4) ».
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.27 — Larii entrant en cours de war  📱🎯 `#279`
- **Étapes** : Ouvrir la war du 22/12/2025 21:30.
- **Attendu** : Larii a couru 7 courses (les dernières) ; même exclusion des stats de war ; ses courses comptent dans les circuits.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.28 — Double remplacement dans une même war  📱🎯 `#279`
- **Étapes** : Ouvrir la war du 05/12/2026 21:30 (détail, classement des joueurs, tab), puis celle du 12/12/2026 20:15 (un remplaçant ne court qu'une course).
- **Attendu** : Courses courues par les joueurs concernés : Marss 7, Miku/Kirara/Jacopo 3, Aiko 2 (le joueur entré puis ressorti apparaît avec ses courses) ; total équipe = brut 578. Seconde war : Vava / Ahri / Spirit 4, Leviossah 7, Arthug 1, dont un joueur à **1 seule course**, brut 549. Jamais de triple remplacement.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.29 — Bornes de saison à la minute près  📱🎯 `#279`
- **Étapes** : Menu de saison S2 puis S3 ; ouvrir les wars du 10/05/2026 23:58 et du 11/05/2026 00:03.
- **Attendu** : La war du 10/05/2026 23:58 est en **S2** (dernière de la saison, résultat D), celle du 11/05/2026 00:03 en **S3** (première, résultat D) ; aucune n'est dans les deux ; S2 = 120 wars, S3 = 115. Même chose pour la war du 19/10/2026 20:30, première de S4.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.30 — Deux wars le même jour (Voir par période)  📱🎯 `#279`
- **Étapes** : Wars › Voir par période › Du 04/01/2026 Au 04/01/2026.
- **Attendu** : 2 wars (22:30, 23:30) : onglet Wars = ces 2 wars ; onglet Joueurs : Guyal 1/2, Leviossah 1/2, Spara 1/2, Vava / Ahri / Spirit 2/2, Larii 1/2, citystar 2/2, Aiko 2/2, Nosta 2/2. Bornes en jours entiers (minuit → fin de journée).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.31 — Période à cheval sur deux saisons  📱🎯 `#279`
- **Étapes** : Wars › Voir par période › Du 10/05/2026 Au 11/05/2026.
- **Attendu** : 2 wars (celles de 23:58 et 00:03), résultats D et D → 0-0-2 ; la plage couvre deux saisons sans doublon.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.32 — Filtres Amicaux / Officiels  📱🎯 `#279`
- **Étapes** : Pôle Wars et Stats : Amicaux seul, Officiels seul, puis les deux.
- **Attendu** : Amicaux : 360 wars (171-2-187) ; Officiels : 80 wars (46-0-34) ; par tournoi : ATLAS_LEAGUE 42 (23-0-19); EUROLEAGUE 15 (9-0-6); LOW_DIV_CUP 13 (9-0-4); MKC_FRONTIER 10 (5-0-5). Les wars de S1 sont toutes amicales. Les chiffres de Stats et Classements suivent le filtre.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.33 — Wars à 6 ou 7 éclairs, un maximum par course  📱🎯 `#279`
- **Étapes** : Ouvrir 09/12/2025 19:30, 04/07/2026 22:45, 25/11/2026 22:45 (détail, tuiles de courses).
- **Attendu** : 09/12/2025 19:30 : 6 éclairs, 04/07/2026 22:45 : 7 éclairs, 25/11/2026 22:45 : 6 éclairs. Au total 9 wars à 6 éclairs ou plus (liste : `ATTENDUS.md`). Jamais plus d'**un** éclair par course : les tuiles affichent une icône sans compteur ×N ; le total de la carte = somme des courses. Les autres wars en ont 0 à 5.
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-25.34 — Circuit répété dans une war  📱🎯 `#279`
- **Étapes** : Ouvrir la war du 02/12/2026 22:45 (pénalisée : contient un repick) ; fiche du circuit répété.
- **Attendu** : Circuit rGV3 joué deux fois dans la war ; la fiche circuit compte les **deux** manches. Toute war pénalisée contient un circuit rejoué (pas forcément de suite).
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.35 — Équipe 2601 : un roster ou les deux (mode matrice + Multi-roster)  📱🎯 `#279`
- **Prérequis** : Debug › Matrix avec 28695 (roster 4642) puis 20230 (roster 4217).
- **Étapes** : Dans chaque matrice : Accueil / Stats › Équipe en saison S4 puis « Tout l'historique » ; activer le Multi-roster, **redémarrer**, relire.
- **Attendu** : 4642 seul (matrice 28695) : 224 wars, 113-1-110 (50,45 %), score moyen 500 ; 4217 seul (matrice 20230) : 216 wars, 104-1-111 (48,15 %), score moyen 498 ; Multi-roster activé : 440 wars, 217-2-221 (49,32 %), score moyen 499. Par roster : S1 4642 52 / 4217 50; S2 4642 62 / 4217 58; S3 4642 58 / 4217 57; S4 4642 52 / 4217 51. Multi-roster : les wars des deux rosters s'additionnent sans doublon ; sortir de la matrice (retour Larii) restitue les stats de l'équipe 874. Le roster 3963 (Leaf Blade) n'a aucune war.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.36 — Joueur matrice 28695 (Sheidow / Useless) : stats individuelles  📱 `#279`
- **Prérequis** : Matrice 28695.
- **Étapes** : Stats › Individuelles, « Tout l'historique ».
- **Attendu** : 213 wars entières, 109-1-103 (51,17 %), position moyenne 5,82, points/war 91, éclairs/war 0,45.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.37 — Joueur matrice 20230 (Fraude) : stats individuelles  📱 `#279`
- **Prérequis** : Matrice 20230.
- **Étapes** : Stats › Individuelles, « Tout l'historique ».
- **Attendu** : 197 wars entières, 93-1-103 (47,21 %), position moyenne 6,10, points/war 87, éclairs/war 0,57.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.38 — Matrice 16304 (Hope) : joueur sans avatar, roster 4031  📱🎯 `#279`
- **Prérequis** : Debug › Matrix avec 16304 (Hope : aucun Discord lié, aucun avatar).
- **Étapes** : Accueil, Profil › Joueur, Profil › Équipe › Membres, Classements › Joueurs, détail d'une war, Stats › Individuelles (« Tout l'historique »).
- **Attendu** : Initiales à la place de la photo partout, aucune image cassée ni crash ; équipe Silent Whisper (3240) avec 6 membres et 6 alliés ; 406 wars entières, 203-2-201 (50 %), position moyenne 6,04, points/war 88, éclairs/war 0,47. Rôle : Leader (2).
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `C-Leader`, `C-SansAvatar`, `S-Matrice` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-25.39 — Matrice 54894 (mattias08) : joueur sans avatar, roster 4031  📱🎯 `#279`
- **Prérequis** : Debug › Matrix avec 54894 (mattias08 : Discord sans avatar).
- **Étapes** : Accueil, Profil › Joueur, Profil › Équipe › Membres, Classements › Joueurs, détail d'une war, Stats › Individuelles (« Tout l'historique »).
- **Attendu** : Initiales à la place de la photo partout, aucune image cassée ni crash ; équipe Silent Whisper (3240) avec 6 membres et 6 alliés ; 348 wars entières, 178-2-168 (51,15 %), position moyenne 7,06, points/war 74, éclairs/war 0,51. Rôle : Membre (0).
- **Exécution** : `semi` · **Prérequis réf.** : `D-Import`, `C-SansAvatar`, `S-Matrice` · **Grappe** : `G-LECTURE` · **Raison** : assertion partiellement visuelle : capture à juger
- [ ] OK [ ] KO

### CT-25.40 — Équipe 3240 (roster 4031) : volumes et bilan  📱 `#279`
- **Prérequis** : Matrice Hope (16304).
- **Étapes** : Pôle Wars et Stats › Équipe, chaque saison puis « Tout l'historique ».
- **Attendu** : 430 wars : S1 98 wars (42-1-55), S2 118 wars (60-0-58), S3 112 wars (64-0-48), S4 102 wars (49-1-52). Historique : 215-2-213 (50 %), score moyen 494 → écart +4, éclairs/war 2,38, Top 6 10, Bot 6 11, pénalités subies 130. Équipe d'exactement 6 membres : tout remplacement se fait avec un **allié**.
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `S-Matrice` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.41 — Rôles importés et droits (matrice sur d'autres membres)  📱🎯
- **Étapes** : Profil › Équipe › Membres ; matrice sur Guyal (5052), puis Royal45 (7617).
- **Attendu** : Rôles (équipe 3240 : Hope Leader, les autres Membre) : Larii 18595 **Leader (2)**, Marss 13963 **Leader (2)**, Guyal 5052 et Nosta 26648 **Admin (1)**, tous les autres Membre (0). Guyal : peut créer une war et ajouter un allié, pas « Changer le rôle » ni « Nouvelle saison ». Royal45 : ni l'un ni l'autre (écart B45 : boutons encore visibles, cf. CT-17.13).
- **Exécution** : `auto-script` · **Prérequis réf.** : `D-Import`, `C-Admin`, `C-Leader`, `S-Matrice` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

### CT-25.42 — Cohérences croisées sur tout le jeu  📱🎯🧰
- **Étapes** : Pour 5 wars au choix : lire score hôte, score adverse, somme des points des joueurs, écart ; comparer Accueil et Stats pour la même saison.
- **Attendu** : Brut hôte + brut adverse = **984** ; somme des points des 6 joueurs (hors remplacements : tous les joueurs de la war) = brut hôte ; écart net = `2 × brut − 984 − pénalités nous + pénalités eux` ; V + N + D = nombre de wars ; chaque place (1 à 12) unique par course ; Accueil (Équipe) et Stats (Équipe) donnent le **même** winrate et le même score moyen pour une saison donnée.
- **Exécution** : `auto` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE`
- [ ] OK [ ] KO

---

## 26. Mode 24 joueurs (24p) — hors périmètre v1

> **Périmètre** : **Le 24p n'est pas géré pour l'instant.** Ce pôle regroupe tous les cas 24p, à dérouler quand la fonctionnalité sera livrée.

### CT-26.1 — Validation d'une course 24p sans perte  📱 `#231` `#176`
- **Étapes** : 1. Éditer et valider une course dans une war 24 joueurs.
- **Attendu** : aucune position perdue.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-26.2 — Saisie 24p : scores adverses conservés  📱 `#182`
- **Étapes** : 1. War 24p ; saisir les scores finaux des équipes adverses. 2. Saisir une nouvelle course (ou en éditer une).
- **Attendu** : les scores adverses saisis **ne sont pas supprimés**.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-26.3 — Validation 24p : scores bruts stockés, nets affichés  📱🔥 `#182`
- **Prérequis** : war 24p avec pénalité.
- **Étapes** : 1. « Saisir & valider ». 2. Console : `wars/.../{id}` scores. 3. Consulter la cellule (historique, détail).
- **Attendu** : valeurs **brutes** stockées ; affichage **net** ; classement et écarts cohérents partout (historique, war en cours, détail).
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import`, `Console`, `W-EnCours` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-26.4 — Écart et score adverse 24p  📱 `#182`
- **Étapes** : 1. Ouvrir une war 24p validée.
- **Attendu** : écart calculé sur le barème 24p ; **aucune** war 24p comptée « nul » par erreur.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-26.5 — Victoire = top 2 net en 24p  📱 `#182`
- **Prérequis** : plusieurs wars 24p.
- **Étapes** : 1. Compter les victoires (hôte dans le **top 2** net) dans la liste. 2. Comparer au **bilan V/N/D** (Stats), au **winrate de forme** et aux **séries**.
- **Attendu** : mêmes victoires comptées partout.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-26.6 — Identifiant d'équipe hôte du score  📱🔥 `#178` `#182`
- **Étapes** : 1. Valider une war 24p. 2. Console : `WarScore` de l'hôte.
- **Attendu** : `teamId` du score hôte = **rosterId hôte** de la war (jamais `"null"`).
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import`, `Console` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-26.7 — Stats circuits : liste mixte 12p / 24p  📱 `#120`
- **Étapes** : 1. Équipe avec wars 12p **et** 24p sur un même circuit. 2. Fiche Circuit et classement Circuits.
- **Attendu** : chaque manche est comptée avec le barème de **sa** war (points, différence de score) ; pas de barème de la dernière war appliqué à toutes.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-26.8 — Stats circuits : non-régression mono-mode  📱 `#120`
- **Étapes** : 1. Comparer classement Circuits 12p, 24p et stats circuits de la fiche avec les captures d'avant (§ 0.2).
- **Attendu** : valeurs strictement identiques.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-26.9 — Détail de war 24p : boutons  📱
- **Étapes** : 1. War 24p : repérer « Générer le Tab (PDF) » et « Voir l'adversaire ».
- **Attendu** : pas de bouton Tab ; « Voir l'adversaire » présent.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-26.10 — Course avec intermission (24p)  📱🎯
- **Prérequis** : war 24p avec intermission.
- **Étapes** : 1. Ouvrir la course.
- **Attendu** : seul le circuit d'arrivée est affiché, sans tag.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-26.11 — 24p : carte de saisie des scores adverses  📱
- **Prérequis** : war 24p (seed ou compte de test ; la création 24p est désactivée dans l'UI).
- **Étapes** : 1. Après 12 courses, lire l'écran de fin.
- **Attendu** : carte « score final de chaque équipe adverse », bouton « Saisir & valider ».
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-26.12 — 24p : cohérence des scores  📱🎯
- **Étapes** : 1. Saisir des scores dont le total est incohérent. 2. Puis cohérents.
- **Attendu** : refus avec message en 1 ; enregistrement en 2 (cf. CT-26.2 à 10.4).
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-26.13 — 24p : égalité à la 2ᵉ place  📱🎯
- **Étapes** : 1. Saisir des scores faisant égaliser notre équipe avec la 2ᵉ / 3ᵉ.
- **Attendu** : règle de départage cohérente avec « top 2 net = victoire » ; noter le résultat observé.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-26.14 — Wars 24p exclues des stats de war  📱🎯
- **Prérequis** : historique mêlant 12p et 24p.
- **Étapes** : 1. Comparer « Wars jouées » avec le nombre de wars 12p seulement.
- **Attendu** : le bilan ne compte que les 12p (stats de circuits : manche par manche selon la war, cf. CT-26.7).
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

---

## 27. Accessibilité — hors périmètre v1

> **Périmètre** : **L'accessibilité n'est pas gérée pour le moment.** Cas conservés pour plus tard.

### CT-27.1 — Police au maximum  📱🎯
- **Étapes** : 1. Taille de police et taille d'affichage au maximum. 2. Parcourir Accueil, Stats, saisie de course, Tab.
- **Attendu** : pas de texte coupé sur les actions essentielles ; défilement possible partout ; CT-27.3 respecté.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-27.2 — TalkBack  📱🎯
- **Étapes** : 1. Activer TalkBack, parcourir boutons, tuiles de positions, interrupteurs.
- **Attendu** : éléments interactifs annoncés avec un libellé ; icônes utiles décrites ; ordre de focus logique.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

### CT-27.3 — Tuiles fiche joueur : libellés lisibles  📱 `#197`
- **Étapes** : 1. Fiche joueur. 2. Police système à l'échelle 1 puis au maximum.
- **Attendu** : libellés sur 2 lignes entièrement visibles ; toutes les tuiles d'une grille gardent la même hauteur.
- **Exécution** : `manuel` · **Prérequis réf.** : `D-Import` · **Grappe** : `G-LECTURE` · **Raison** : hors périmètre v1 (24p / accessibilité, non livrés)
- [ ] OK [ ] KO

---

## 28. Annexe A — Anomalies relevées à la recette du 20/12

> Issues de la première recette (20 KO + écarts constatés sur des cas OK). Chaque ligne renvoie au cas du cahier qui la vérifiera après correction. 🔴 critique · 🟠 majeur · 🟡 mineur · 🔵 amélioration. À transformer en tickets (skill `issue`).

| Gravité / nature | Cas | Constat | Comportement cible |
|---|---|---|---|
| 🔴 Bug (perte de données) | CT-8.18 | Créer une war sans synchro avec une war en cours **écrase** la war existante. | Vérifier l'absence de war en cours avant toute création. |
| 🔴 Bug (droits) | CT-9.9 | N'importe quel membre a accès aux actions d'écriture d'une war en cours. | Seul le créateur de la war peut écrire. |
| 🔴 Bug | CT-24.3 | Pénalités déduites plusieurs fois sur le tab, pour chaque équipe (−45 au lieu de −15). | Une seule déduction par pénalité. |
| 🔴 Bug (inscription) | CT-3.1, CT-3.3, CT-3.14 | Un retour pendant la recherche joueur laisse l'app connectée avec une base locale vide ; après un échec réseau on reste bloqué sur « recherche du profil » (aucune écriture, pas de Réessayer). | Erreur explicite + Réessayer ; jamais de session à moitié construite. |
| 🔴 Bug | CT-3.10 | Après reconnexion, le joueur n'est plus dans la war en cours : son score reste mais on ne peut plus lui sélectionner de position. | Joueur toujours engagé et éditable. |
| 🟠 Bug | CT-11.20 | Joueur sorti : score visible mais nom absent, plus éditable dans les positions/éclairs ; normal après refresh manuel. | S'assurer que tous les joueurs passés et présents de la war sont dans Room. |
| 🟠 Bug | CT-14.3 | Le changement de saison dans un écran enfant ne remonte pas au parent. | Saison **globale** : changée partout. |
| 🟠 Bug | CT-18.6 | Après création de saison, l'Accueil bugue : la barre du bas ne le rejoint plus, plusieurs retours système nécessaires. | Navigation immédiate. |
| 🟠 Bug | CT-18.11 | Hors-ligne, « Démarrer » ne fait rien. | Fermer la popup + toast d'erreur. |
| 🟠 Bug / évolution | CT-18.8, CT-18.7 | Les wars créées avant la première saison sont orphelines. | La saison 1 démarre de facto avec la première war. |
| 🟠 Évolution | CT-18.9 | Une saison peut être créée pendant une war en cours. | Action indisponible pour tous pendant une war. |
| 🟠 Comportement | CT-12.5 | Validation hors-ligne : rien ne se passe, puis validation silencieuse au retour du réseau. | Valider en local, rediriger vers l'Accueil, synchroniser plus tard. |
| 🟠 Bug | CT-8.2, CT-8.16 | Clics successifs sur « Démarrer la war » : comportements étranges ; hors-ligne : rien ne se passe. | Bouton bloqué pendant la requête ; message clair hors-ligne. |
| 🟠 Bug | CT-8.22 | Pas assez de joueurs : création impossible mais aucun message. | Message explicite. |
| 🟠 Bug | CT-8.21 | On peut créer une war contre sa propre équipe. | Mono-roster : équipe masquée. Multi-roster : notre roster non sélectionnable. |
| 🟠 Bug (B45) | CT-8.17 | Le « + » de création est visible pour un Membre. | Masqué pour un Membre. |
| 🟡 Bug | CT-8.8 | Retour à la sélection d'équipe : barre remplie mais liste non filtrée. | Liste filtrée (ou champ vidé). |
| 🟡 Bug | CT-17.7 | Ajout d'allié en échec : aucun retour ; recherche et résultats non réinitialisés à la réouverture. | Erreur affichée + bottomsheet fermé ; état réinitialisé à chaque ouverture. |
| 🟡 Bug | CT-4.17 | Rafraîchissement sans réseau : popup de synchro bloquée jusqu'au retour du réseau. | Échec signalé, popup fermée. |
| 🟡 Bug | CT-16.3, CT-16.4 | Annuaire : ni loader ni message (aucun résultat / hors-ligne), écran vide. | Loader + messages explicites. |
| 🟡 Bug | CT-2.4 | Lancement hors-ligne : l'Accueil « tourne dans le vide ». | Afficher les données locales. |
| 🟡 Bug | CT-5.8 | Un clic sur la notification n'ouvre pas l'app. | Ouverture sur l'Accueil. |
| 🟡 Bug | CT-19.9 | Accueil, Stats, Classements : décocher Amicaux **et** Officiels vide l'écran (case restée cochée). | Dernière case verrouillée, comme sur Wars. |
| 🟡 Bug | CT-18.2 | Équipe sans nœud `seasons/` : pas d'écriture mais saisons toujours présentes en local. | Cache local des saisons vidé. |
| 🟡 Bug | CT-7.27 | Période sans saison : début = fin = aujourd'hui. | Plage par défaut = tout l'historique. |
| 🟡 Bug | CT-20.1 | Traductions incomplètes. | Tout traduit (FR/EN). |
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
| n° 7.3 — Démarrer sans roster mkworld | remplacé → CT-3.13 | Démarrer sans roster : toast « Impossible de démarrer la war » |
| n° 12.5 — War sans course exclue des stats | fusionné → CT-12.8 | Une war ne peut être validée qu'avec 12 courses (cf. CT-12.8) |
| n° 14.6 — Migration des wars officielles : écriture refusée | retiré | La migration a eu lieu : l'outil de migration peut être supprimé |
| n° 15.4 — `minimumVersion` relevé avec les règles | retiré | Le relèvement de `minimumVersion` est décidé par le mainteneur (couvert par CT-2.1 / CT-2.2) |
| n° 15.5 — Écriture limitée à l'équipe (si étape 3 faite) | retiré | Règles par équipe non déployées : impossible dans l'état |
| n° 16.5 — Annuaire : synchro équipes sans effacer les joueurs | retiré | Aucune synchro n'a lieu à ce moment-là |
| n° 16.9 — Transferts : départ → allié, promotion → role 0 | hors environnement de test | Action côté MKCentral (admin du site, site en production) |
| n° 16.10 — Transferts multi-roster : membre du 2ᵉ roster | hors environnement de test | Action côté MKCentral (admin du site, site en production) |
| n° 16.11 — Transferts : absent de tous les rosters | retiré | Impossible à tester |
| n° 17.4 — Tab classique : adversaire inconnu | retiré | Impossible de faire une war contre une équipe absente du cache |
| n° 17.13 — Worker de synchro : délai initial de nuit | fusionné → CT-4.19 | Fusionné dans « Synchro journalière (worker) » |
| n° 17.14 — Worker de synchro : délai de journée | fusionné → CT-4.19 | Fusionné dans « Synchro journalière (worker) » |
| n° 19.7 — Rotation d'écran sur chaque pôle | retiré | Rotation : app verrouillée en portrait |
| n° 23.5 — Positions : « Précédent » efface tout | retiré | Contradiction avec CT-11.4 : le retour annule la dernière position |
| n° 23.12 — Rotation pendant la saisie | retiré | Rotation : app verrouillée en portrait |
| n° 24.12 — Annulation depuis A1 pendant que A2 suit | retiré | Une seule personne (le créateur) peut éditer une war |
| n° 24.15 — Deux appareils saisissent en même temps | retiré | Une seule personne (le créateur) peut éditer une war |
| n° 24.16 — Changement de rôle pendant une war | retiré | Cas d'usage qui n'arrivera probablement jamais |
| n° 25.10 — War de 0 course validée | fusionné → CT-12.8 | Fusionné avec CT-12.8 (validation impossible avant 12 courses) |
| n° 27.13 — Fiche circuit : circuit jamais joué | retiré | Impossible : le curseur d'occurrences commence à 1, un circuit jamais joué n'est pas listé |
| n° 31.5 — Économiseur de batterie / restrictions arrière-plan | fusionné → CT-4.19 | Fusionné dans « Synchro journalière (worker) » |
| n° 32.6 — Paysage | retiré | Paysage : app verrouillée en portrait |
| n° 33.3 — Joueur renommé / changement de tag d'équipe | hors environnement de test | Action côté MKCentral (admin du site, site en production) |
| n° 33.4 — Adversaire renommé ou dissous | hors environnement de test | Action côté MKCentral (admin du site, site en production) |
| n° 33.5 — Joueur qui quitte l'équipe | hors environnement de test | Action côté MKCentral (admin du site, site en production) |
| n° 33.11 — Joueur présent dans les deux rosters | retiré | Impossible : un joueur ne peut pas être dans deux rosters MKWorld |
| n° 33.13 — Équipe à un seul joueur actif | retiré | Impossible : un joueur ne peut pas être l'unique membre de son équipe |
| n° 33.16 — Retour sur une war supprimée | retiré | Interdit : on ne supprime pas une war sur RTDB (hors cas très spécial) |
| n° 33.17 — Lien profond / Intent externe | retiré | Impossible sans lien de retour hors flux Discord |

**Chantiers d'outillage suggérés** :

- Automatiser les cas de **données corrompues** (anciennement § 4) en tests unitaires.
- Ajouter au menu Debug : vider le DataStore, révoquer le token Discord (§ 0.6).
- Se procurer un **second compte Discord** (non lié / sans avatar) pour débloquer CT-3.2, CT-3.5, CT-3.12, CT-3.20, CT-3.16.

---

## 30. Annexe C — Cas bloqués (N/A conservés)

> Cas toujours dans le cahier mais non exécutables aujourd'hui. Chacun indique ce qui le débloquerait. À rejouer dès que la condition est levée.

| Cas | Blocage | Pour le débloquer |
|---|---|---|
| CT-3.2, CT-3.5, CT-3.12, CT-3.16, CT-3.20 | Un seul compte Discord disponible, lié à MKCentral et avec avatar | Second compte Discord (non lié / sans avatar / autre joueur) |
| CT-3.13 | Aucun compte Discord lié à un joueur sans roster MKWorld | Compte MKCentral sans roster MKWorld |
| CT-8.3, CT-15.17 | Impossible de vider le DataStore | Outil Debug « vider le DataStore » (§ 0.6) |
| CT-3.17 | Impossible de révoquer le token Discord | `T-RevokeDiscord` (§ 0.6) |
| CT-5.5 | Pas d'appareil sous Android 12 ou moins | Appareil ou émulateur Android ≤ 12 (le minSdk passera à 12) |
| CT-2.7 | Idem : plusieurs versions d'Android | Émulateurs, une fois le minSdk relevé |
| CT-20.4 | Pas de petit écran ni de tablette | Émulateur petit écran / tablette |
| CT-2.6 | À tester à la prochaine release | Release avec données existantes |
| CT-7.18 | Module de langue de traduction déjà installé | Désinstaller le module / appareil vierge |
| CT-7.20 | Installation hors-ligne impossible : le parcours de connexion bloque sur OAuth | Dépend de l'anomalie sur la connexion (CT-3.1, CT-3.3) |
| CT-10.11 | Aucune équipe de test n'a exactement 6 joueurs actifs | Équipe de test de 6 joueurs dans le jeu de données |
| CT-13.9 | Tab classique volontairement mis de côté | Remise en service du tab classique |
| CT-15.11 | « Équipe inconnue » non reproduit | Scénario de reproduction à trouver |
| CT-21.1, CT-21.2, CT-21.3 | Réseau instable, portail captif et stockage plein trop difficiles à simuler | Outil de simulation réseau (Network Link Conditioner, proxy) et émulateur à stockage limité |
| CT-27.1, CT-27.2, CT-27.3 | Accessibilité non gérée | Livraison de l'accessibilité (pôle 27) |

---

## 31. Annexe D — Index ticket → cas de test

> Index généré depuis les étiquettes `#NNN` des cas. Le cahier est organisé par pôle ; cet index sert à retrouver les cas d'un ticket.

| Ticket | Sujet | Cas de test |
|---|---|---|
| #104 | Synchro multi-rosters | CT-4.1, CT-4.2, CT-4.3, CT-4.4, CT-4.5 |
| #107 | Constantes métier (Role, sentinelle allié) | CT-17.15, CT-17.16, CT-17.17, CT-17.18 |
| #114 | Permission de notification | CT-5.3, CT-5.4, CT-5.5 |
| #116 | Écran « mise à jour requise » | CT-2.1, CT-2.2, CT-2.3 |
| #118 | Recherche joueurs : résultats obsolètes | CT-16.9, CT-16.10, CT-16.11, CT-16.13 |
| #120 | Mode 12/24 par manche | CT-26.7, CT-26.8 |
| #122 | Tab classique : adversaire non résolu | CT-13.17 |
| #124 | Synchro alliés avec id `"null"` | CT-3.14 |
| #129 | Règles Firebase + auth anonyme | CT-23.1, CT-23.2, CT-23.3 |
| #144 | Unification chaîne de synchro | CT-4.1, CT-4.4, CT-4.6, CT-4.7, CT-4.13 |
| #160 | Position moyenne joueur (« 0 ») | CT-6.4, CT-25.3, CT-25.4 |
| #161 | Pôle Wars : dernière war masquée | CT-7.3 |
| #163 | manageTransferts : rôles conservés | CT-4.18 |
| #165 | `listenToCurrentWar` sur `currentWars/{rosterId}` | CT-6.1, CT-9.1, CT-9.2, CT-9.3 |
| #166 | Accueil : `getCurrentWar` rosterId vide | CT-3.13, CT-6.1 |
| #174 | Saisons : écrasement + seed S1–S3 | CT-18.1, CT-18.2, CT-18.3, CT-18.6, CT-18.7, CT-18.11 |
| #175 | AddTrack : shocks négatifs | CT-11.13, CT-11.14, CT-11.15 |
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
| #204 | Compose : onDismiss et MKText | CT-3.15, CT-20.8, CT-20.9 |
| #206 | Popup Multi-roster | CT-17.20, CT-17.21, CT-17.22 |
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

**Total : 70 tickets référencés.**

---

## 32. Synthèse de la recette

| Pôle | Cas | OK | KO | N/A |
|---|---|---|---|---|
| 2 Démarrage, mise à jour et compatibilité | 7 | | | |
| 3 Connexion Discord et inscription | 23 | | | |
| 4 Synchronisation et cohérence des données | 19 | | | |
| 5 Notifications | 8 | | | |
| 6 Accueil | 20 | | | |
| 7 Wars : historique, détails, tournoi et période | 28 | | | |
| 8 Création d'une war | 22 | | | |
| 9 War en cours : suivi, annulation et reprise | 9 | | | |
| 10 Pénalités et remplacements | 14 | | | |
| 11 Saisie et édition d'une course | 29 | | | |
| 12 Validation d'une war et scores (12p) | 9 | | | |
| 13 Tab (PDF) | 17 | | | |
| 14 Stats (Mes stats / Équipe) | 26 | | | |
| 15 Classements et fiches détaillées | 23 | | | |
| 16 Annuaire | 13 | | | |
| 17 Profil, équipe, rôles et droits | 22 | | | |
| 18 Saisons | 14 | | | |
| 19 Navigation, filtres et état | 12 | | | |
| 20 Affichage : langues, thèmes et écrans | 9 | | | |
| 21 Robustesse : réseau, interruptions et système | 7 | | | |
| 22 Cas limites transverses | 3 | | | |
| 23 Sécurité Firebase (console) | 3 | | | |
| 24 Parcours de bout en bout | 12 | | | |
| 25 Exactitude des statistiques (jeu de données) — itération suivante | 42 | | | |
| 26 Mode 24 joueurs (24p) — hors périmètre v1 | 14 | | | |
| 27 Accessibilité — hors périmètre v1 | 3 | | | |
| **Total** | **408** | | | |

- **Date de recette** : …  **Version testée** : …  **Testeur** : …
- **Décision** : [ ] Recette validée  [ ] Corrections à faire (voir KO)
