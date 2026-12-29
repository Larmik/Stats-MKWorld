# Joueurs simulables via Debug › Matrix

Chaque entrée a été **vérifiée sur MKCentral** le 22/12/2026 (`https://mkcentral.com/api/registry/players/{id}` et `registry/teams/{id}` : roster mkworld, Discord lié / avatar / `global_name`, drapeau Leader). Aucune donnée n'est inventée : une valeur absente de cette liste n'est pas garantie. Les données MKCentral évoluent (transferts, avatars) : revérifier avant une recette si la liste date.

Usage : Debug › Matrix, saisir l'id. L'app lit le joueur MKCentral, son **premier roster mkworld** et son équipe, crée le user RTDB s'il manque (rôle = Leader si le drapeau Leader ou Manager MKCentral est vrai, sinon Membre) puis synchronise. « Rôle (jeu RTDB) » = rôle du nœud `/users` généré par `gen_rtdb.py`, **valable avant toute synchro** : la synchro écrit Leader pour un leader ou manager MKCentral, repasse Membre un Leader sans ce statut, et conserve sinon le rôle ; « — » = joueur sans entrée `/users` dans le jeu (allié simple, ou équipe hors jeu : aucune donnée RTDB, équipe neuve, saisons absentes). Pas de roster mkworld : toast « Pas de roster mkworld » ; id inconnu (ex. `999999999`, HTTP 404) : toast « Joueur introuvable ».

## Profils types

| Profil | id recommandés | Remarque |
|---|---|---|
| Mono-roster | 18595 Larii (874), 16304 Hope (3240) | équipe à un seul roster mkworld |
| Multi-roster (équipe 2601 : rosters 3963, 4217, 4642) | 28695 Sheidow (4642), 20230 Fraude (4217), 12374 Gohna (3963, sans war) | le roster du joueur n'est pas toujours le dernier de la liste de l'équipe |
| Leader | 18595, 13963 (874) ; 28695, 8787 (2601) ; 16304 (3240) ; 62790 (3266) | rôle RTDB du jeu, avant toute synchro ; 13963 est aussi Leader MKCentral, 18595 non (Membre après synchro s'il n'est pas manager : à vérifier) |
| Admin | 5052 Guyal, 26648 Nosta (874) ; 20230 Fraude (2601) | rôle RTDB du jeu, avant toute synchro ; Guyal et Nosta sont Leaders MKCentral : Leader après synchro |
| Membre | 71991 AFtt11 (874), 54894 mattias08 (3240), 76090 Kira (3266) | |
| Sans avatar (initiales) | 16304 Hope (aucun Discord lié), 54894 mattias08 (Discord sans avatar) | équipe 3240, 6 membres |
| Sans `global_name` | 68381 georgio / gio (équipe 2601, roster 4642) | Discord lié, avatar présent |
| Sans roster mkworld (roster mk8dx seulement) | 17360 LRDB, 22094 Daraen, 13110 KirxshA, 4511 MXL, 58431 Shogui | toast « Pas de roster mkworld » ; 22094, 13110, 4511, 58431 sans Discord |
| Sans aucun roster | 88028 !!! Floowy, 79189 !? | Discord lié, aucune équipe |
| Équipe < 6 joueurs avec données | 62790 iKamZ, 76090 Kira, 9478 Razmo (équipe 3266, 3 membres) | saison 1 vide, saison 2 à 1 war |
| Équipe < 6 joueurs sans données | 33745 Matsiouzy / SW4G (leader), 72999 Rosety (équipe 3194, 2 membres) | équipe neuve : aucune war, aucune saison |
| Équipe de 1, 5 membres sans données | 47956 AsuraVT (3150, 1 membre), 46651 Beefy (Leader, 3799, 1 membre), 12324 Pow3r (Leader) / 30819 spoon (3582, 5 membres) | équipe neuve (RTDB vide après import) |
| Allié d'une autre équipe | 62790 iKamZ, 76090 Kira, 9478 Razmo (alliés des équipes 874, 2601, 3240) ; 33745, 72999 (alliés de 874, 3240, 3266) | membres de leur propre équipe sur MKCentral |
| Joueur ayant un roster mkworld hors jeu et un roster mk8dx | 22576 SouKo (mkworld 3785, mk8dx 874), 39311 Demiurge (leader, mkworld 4402, mk8dx 2601) | équipes sans données RTDB |

## Joueurs du jeu de test RTDB

### Équipe 874 (roster 3931)

| id | Nom MKCentral | Équipe / roster mkworld | Rôle (jeu RTDB) | Leader MKCentral | Manager MKCentral | Particularités | Cas du cahier couverts |
|---|---|---|---|---|---|---|---|
| 71991 | AFtt11 | Harmonia (874) / roster 3931 | Membre | non | à vérifier | allié de 3240, 3266 | `C-Membre` ; membre sans aucune war (CT-25.25) |
| 23402 | Aiko | Harmonia (874) / roster 3931 | Membre | non | à vérifier | 2 roster(s) mk8dx en plus (ignoré(s)) | — |
| 6108 | Arthug | Harmonia (874) / roster 3931 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 53558 | Avend | Harmonia (874) / roster 3931 | Membre | non | à vérifier | — | une seule war (CT-25.25) |
| 23217 | Chris / Xooo | Harmonia (874) / roster 3931 | Membre | non | à vérifier | — | — |
| 5052 | Guyal | Harmonia (874) / roster 3931 | Admin | oui | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | `C-Admin`, CT-25.41 |
| 18595 | Larii | Harmonia (874) / roster 3931 | Leader | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | CT-25.10 à 25.12, 25.24, 25.26 à 25.28 ; `C-Leader`, `E-Mono`, CT-4.5, CT-24.7 |
| 6101 | Leviossah | Harmonia (874) / roster 3931 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 54540 | Louloutre | Harmonia (874) / roster 3931 | Membre | non | à vérifier | allié de 3266 | membre sans aucune war (CT-25.25) |
| 13963 | Marss | Harmonia (874) / roster 3931 | Leader | oui | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | `C-Leader` |
| 26648 | Nosta | Harmonia (874) / roster 3931 | Admin | oui | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | `C-Admin` |
| 5540 | nsdive | Harmonia (874) / roster 3931 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 7617 | Royal45 | Harmonia (874) / roster 3931 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | CT-25.41 (Membre sans droits) |
| 14533 | Spara | Harmonia (874) / roster 3931 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 61506 | Symen | Harmonia (874) / roster 3931 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 17470 | Vava / Ahri / Spirit | Harmonia (874) / roster 3931 | Membre | oui | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 55508 | Zρh | Harmonia (874) / roster 3931 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | membre sans aucune war (CT-25.25) |

### Équipe 2601 (rosters 4642, 4217, 3963)

| id | Nom MKCentral | Équipe / roster mkworld | Rôle (jeu RTDB) | Leader MKCentral | Manager MKCentral | Particularités | Cas du cahier couverts |
|---|---|---|---|---|---|---|---|
| 28695 | Sheidow / Useless | Leaf (2601) / roster 4642 | Leader | oui | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | `C-Leader`, `E-Multi`, CT-25.35, 25.36 |
| 36237 | Aqua / Hiroto Kiyama | Leaf (2601) / roster 4642 | Membre | oui | à vérifier | 2 roster(s) mk8dx en plus (ignoré(s)) | — |
| 28234 | Daisam/Pawmot | Leaf (2601) / roster 4642 | Membre | oui | à vérifier | 2 roster(s) mk8dx en plus (ignoré(s)) | — |
| 22520 | anto | Leaf (2601) / roster 4642 | Membre | non | à vérifier | — | — |
| 83102 | dipshaaLex | Leaf (2601) / roster 4642 | Membre | non | à vérifier | — | — |
| 17774 | Fireball | Leaf (2601) / roster 4642 | Membre | non | à vérifier | 2 roster(s) mk8dx en plus (ignoré(s)) | — |
| 68381 | georgio / gio | Leaf (2601) / roster 4642 | Membre | non | à vérifier | Discord sans `global_name`; 1 roster(s) mk8dx en plus (ignoré(s)) | Discord sans `global_name` : CT-3.5 |
| 45 | Joubak | Leaf (2601) / roster 4642 | Membre | non | à vérifier | 2 roster(s) mk8dx en plus (ignoré(s)) | — |
| 27712 | Maze/SadHam/Zagreus | Leaf (2601) / roster 4642 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 56124 | MeøwZz/Zenøn/Beerus | Leaf (2601) / roster 4642 | Membre | non | à vérifier | — | — |
| 68897 | Nvga | Leaf (2601) / roster 4642 | Membre | non | à vérifier | — | membre sans aucune war (roster 4642) |
| 4429 | Rune/ovant | Leaf (2601) / roster 4642 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 20230 | Fraude | Leaf (2601) / roster 4217 | Admin | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | `C-Admin`, `E-Multi`, CT-25.35, 25.37 |
| 67946 | Aruo / Limule Tempest | Leaf (2601) / roster 4217 | Membre | oui | à vérifier | — | — |
| 23081 | Azrok | Leaf (2601) / roster 4217 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 8787 | Kuru / Yuta Okkotsu | Leaf (2601) / roster 4217 | Leader | oui | à vérifier | 2 roster(s) mk8dx en plus (ignoré(s)) | `C-Leader`, `E-Multi` |
| 71 | Luis/Origin | Leaf (2601) / roster 4217 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 42592 | Nissou | Leaf (2601) / roster 4217 | Membre | non | à vérifier | — | — |
| 35438 | norsk | Leaf (2601) / roster 4217 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 9708 | Piero | Leaf (2601) / roster 4217 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 9944 | RhayKou | Leaf (2601) / roster 4217 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 9643 | wox | Leaf (2601) / roster 4217 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | — |
| 42065 | Yotano / Grotono | Leaf (2601) / roster 4217 | Membre | oui | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | membre sans aucune war (roster 4217) |
| 12374 | Gohna | Leaf (2601) / roster 3963 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | `E-Multi` : roster sans war (CT-4.3), équipe multi-roster |
| 43429 | key | Leaf (2601) / roster 3963 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | idem 12374 (CT-4.3) |
| 251 | Phenix | Leaf (2601) / roster 3963 | Membre | non | à vérifier | — | idem 12374 (CT-4.3) |
| 374 | Tøopa | Leaf (2601) / roster 3963 | Membre | non | à vérifier | — | idem 12374 (CT-4.3) |

### Équipe 3240 (roster 4031)

| id | Nom MKCentral | Équipe / roster mkworld | Rôle (jeu RTDB) | Leader MKCentral | Manager MKCentral | Particularités | Cas du cahier couverts |
|---|---|---|---|---|---|---|---|
| 20624 | citystar | Silent Whisper (3240) / roster 4031 | Membre | non | à vérifier | allié de 874 | — |
| 16304 | Hope | Silent Whisper (3240) / roster 4031 | Leader | non | à vérifier | Discord non lié; 1 roster(s) mk8dx en plus (ignoré(s)); allié de 874 | `C-Leader`, `C-SansAvatar`, `T-Dédiée`, CT-25.38, CT-3.6, CT-24.10 |
| 54894 | mattias08 | Silent Whisper (3240) / roster 4031 | Membre | non | à vérifier | Discord sans avatar; 1 roster(s) mk8dx en plus (ignoré(s)); allié de 874 | `C-Membre`, `C-SansAvatar`, CT-25.39, CT-3.6 |
| 19923 | Miku/Kirara/Jacopo | Silent Whisper (3240) / roster 4031 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)); allié de 874 | — |
| 16291 | Syan | Silent Whisper (3240) / roster 4031 | Membre | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)); allié de 874 | — |
| 4955 | Xiconnu/Orochi | Silent Whisper (3240) / roster 4031 | Membre | non | à vérifier | allié de 874, 2601 | — |

### Équipe 3266 (roster 4076, 3 membres)

| id | Nom MKCentral | Équipe / roster mkworld | Rôle (jeu RTDB) | Leader MKCentral | Manager MKCentral | Particularités | Cas du cahier couverts |
|---|---|---|---|---|---|---|---|
| 62790 | iKamZ | Vp0 (3266) / roster 4076 | Leader | non | à vérifier | allié de 874, 2601, 3240 | `C-Leader` ; équipe < 6 joueurs : CT-8.22, CT-10.11, CT-15.19 ; saison vide / 1 war : CT-6.10, 6.11, 6.17, 14.24, 14.25 |
| 76090 | Kira | Vp0 (3266) / roster 4076 | Membre | non | à vérifier | allié de 874, 2601, 3240 | équipe < 6 joueurs (idem 62790) |
| 9478 | Razmo | Vp0 (3266) / roster 4076 | Membre | non | à vérifier | 2 roster(s) mk8dx en plus (ignoré(s)); allié de 874, 2601, 3240 | équipe < 6 joueurs (idem 62790) |

### Alliés du jeu de test (membres d'une autre équipe)

| id | Nom MKCentral | Équipe / roster mkworld | Rôle (jeu RTDB) | Leader MKCentral | Manager MKCentral | Particularités | Cas du cahier couverts |
|---|---|---|---|---|---|---|---|
| 76090 | Kira | Vp0 (3266) / roster 4076 | Membre | non | à vérifier | allié de 874, 2601, 3240 | équipe < 6 joueurs (idem 62790) |
| 9478 | Razmo | Vp0 (3266) / roster 4076 | Membre | non | à vérifier | 2 roster(s) mk8dx en plus (ignoré(s)); allié de 874, 2601, 3240 | équipe < 6 joueurs (idem 62790) |
| 33745 | Matsiouzy / SW4G | zтιx (3194) / roster 3960 | — | oui | à vérifier | 3 roster(s) mk8dx en plus (ignoré(s)); allié de 874, 3240, 3266 | — |
| 72999 | Rosety | zтιx (3194) / roster 3960 | — | non | à vérifier | allié de 2601, 3240, 3266 | — |
| 4955 | Xiconnu/Orochi | Silent Whisper (3240) / roster 4031 | Membre | non | à vérifier | allié de 874, 2601 | — |

## Joueurs hors jeu de test RTDB (équipes sans données : « équipe neuve »)

Ces joueurs n'ont aucune war, saison ni user dans la RTDB de test après import : la matrice crée le user (Membre, ou Leader si Leader MKCentral) puis synchronise une équipe vide. Aucun besoin d'import ; ne rien écrire dans leur équipe (équipes réelles de MKCentral).

| id | Nom MKCentral | Équipe / roster mkworld | Rôle (jeu RTDB) | Leader MKCentral | Manager MKCentral | Particularités | Cas du cahier couverts |
|---|---|---|---|---|---|---|---|
| 17360 | LRDB / LOGOBI / Sossis | aucun roster mkworld (mk8dx : Harmonia 874) | — | — | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | toast « Pas de roster mkworld » ; profil de `C-SansRoster` (CT-3.12, 3.13) |
| 22094 | Daraen | aucun roster mkworld (mk8dx : Harmonia 874) | — | — | à vérifier | Discord non lié; 1 roster(s) mk8dx en plus (ignoré(s)) | idem 17360 ; sans Discord |
| 13110 | KirxshA | aucun roster mkworld (mk8dx : Harmonia 874) | — | — | à vérifier | Discord non lié; 1 roster(s) mk8dx en plus (ignoré(s)) | idem 17360 ; sans Discord |
| 4511 | MXL | aucun roster mkworld (mk8dx : Harmonia 874) | — | — | à vérifier | Discord non lié; 1 roster(s) mk8dx en plus (ignoré(s)) | idem 17360 ; sans Discord |
| 58431 | Shogui | aucun roster mkworld (mk8dx : Harmonia 874) | — | — | à vérifier | Discord non lié; 2 roster(s) mk8dx en plus (ignoré(s)) | idem 17360 ; sans Discord, 2 rosters mk8dx |
| 88028 | !!! Floowy | aucun roster mkworld, aucun roster | — | — | à vérifier | — | aucun roster : toast « Pas de roster mkworld » |
| 79189 | !? | aucun roster mkworld, aucun roster | — | — | à vérifier | — | aucun roster : toast « Pas de roster mkworld » |
| 47956 | AsuraVT | Blue Shell Cab (3150) / roster 3882 | — | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | équipe neuve, 1 membre : CT-6.17, CT-14.25, CT-18.x (saisons absentes), CT-8.22 |
| 46651 | Beefy | .io (3799) / roster 4883 | — | oui | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | équipe neuve, 1 membre, Leader (rôle créé Leader à la matrice) |
| 12324 | Pow3r | coughing baby (3582) / roster 4558 | — | oui | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | équipe neuve, 5 membres, Leader : CT-8.22, CT-15.20 |
| 30819 | spoon | coughing baby (3582) / roster 4558 | — | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | équipe neuve, 5 membres, Membre : CT-15.20 |
| 22576 | SouKo | La Hoop (1493) / roster 3785 | — | non | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | équipe neuve (La Hoop) |
| 39311 | Demiurge | CynAqua (2790) / roster 4402 | — | oui | à vérifier | 1 roster(s) mk8dx en plus (ignoré(s)) | équipe neuve (CynAqua), Leader |
| 75162 | !! HAND !! | YAP (3505) / roster 4449 | — | non | à vérifier | — | équipe neuve (YAP) |

## Limites

- Le login OAuth d'un joueur sans roster mkworld ou d'un compte Discord non lié n'est **pas** simulable par la matrice (seulement l'identité MKCentral) : cf. `D-SansRoster`, `C-DiscordNonLié` (§ 0.1 du cahier).
- Deux rosters mkworld pour un même joueur : aucun cas trouvé (MKCentral l'interdit) ; « multi-roster » = équipe à plusieurs rosters.
- Hope (16304) a aussi un roster mk8dx (équipe 2856 Whisper), ignoré par l'app ; mattias08 (54894) : Hope et mattias08 sont les seuls profils sans avatar du jeu de test.
- Les ids hors jeu de test sont des joueurs réels : ne pas modifier leurs données MKCentral.
