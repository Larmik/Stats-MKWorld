# Cahier de tests fonctionnels — correctifs

Cahier de recette manuelle, à dérouler **application en main**, pour vérifier les tickets
correctifs de la colonne **Terminé** du board « Stats MKWorld ».

- **Périmètre actuel** : 53 tickets (#104 à #231, plus les lots #248 et #249, liste en [§ 18](#18-traçabilité-ticket--cas-de-test)).
- **Comment cocher** : remplacer `[ ]` par `[x]` (OK) ou `[!]` (KO) et noter l'écart sur la ligne `Note`.
- **Légende des types** : 📱 test sur l'appareil · 🔥 nécessite la console Firebase · 🧰 vérification technique (code / logs, pas d'UI).

> Les tests sont organisés **par parcours utilisateur**, pas par ticket : un même cas peut couvrir
> plusieurs tickets. La table de traçabilité (§ 16) garantit qu'aucun ticket n'est oublié.

---

## 0. Préparation

### 0.1 Matériel et comptes

| Réf. | Élément | Usage |
|---|---|---|
| **A1** | Appareil Android principal, build debug **ou** release à jour | tous les tests |
| **A2** | Second appareil (ou émulateur) connecté à la **même équipe** | tests de temps réel / synchro (#165, #200, #201, #227) |
| **C-Membre** | Compte Membre (rôle 0) d'une équipe | droits réduits |
| **C-Admin** | Compte Admin (rôle 1) | #177, #191, #107 |
| **C-Leader** | Compte Leader MKCentral (rôle 2) | saisons (#174, #228, #184) |
| **E-Multi** | Équipe avec **≥ 2 rosters mkworld**, dont le roster du compte **n'est pas le dernier** de la liste MKCentral | #104, #229, #144 |
| **E-Mono** | Équipe mono-roster | non-régression |
| **C-SansRoster** | Compte dont le joueur MKCentral n'a **aucun roster mkworld** | #166, #178, #186, #190 |
| **C-DiscordNonLié** | Compte Discord **non lié** à MKCentral | #189 |
| **C-SansAvatar** | Compte Discord sans `global_name` ni avatar, et/ou joueur MKCentral sans avatar | #180 |
| **Console** | Accès à la console Firebase (RTDB + Remote Config + Authentication) | tests 🔥 |
| **Réseau** | Mode avion activable ; possibilité de couper le Wi-Fi en cours d'action | tests hors-ligne |

### 0.2 Données de départ conseillées

- Une équipe avec **au moins 2 saisons** closes + la saison en cours, **au moins 10 wars** (mélange 12p/24p, amicales/officielles, victoires/défaites/nuls), dont une war **avec pénalité** et une war avec **joueur remplacé**.
- Au moins **un allié** enregistré.
- Noter l'**état initial** avant chaque section sensible (captures d'écran des stats Accueil / Classements) pour comparer.

### 0.3 Règles de conduite

1. Dérouler dans l'ordre des sections si possible (les sections 1 → 3 posent les données des suivantes).
2. Tout test hors-ligne : **rétablir le réseau** avant le test suivant.
3. Une anomalie = noter : n° du cas, appareil, version (`Profil › Joueur`, bas de page), étapes exactes, capture.
4. Ne pas tester sur une équipe de production sans prévenir : les tests de saisons (§ 14) et de purge sont **destructifs**. Utiliser une équipe de test.

---

## 1. Démarrage de l'application

### CT-1.1 — Mise à jour requise : splash relâché  📱🔥 `#116`
- **Prérequis** : Remote Config : `minimumVersion` **supérieur** au `versionCode` installé, publié.
- **Étapes** : 1. Tuer l'app. 2. La lancer.
- **Attendu** : le splash **disparaît** ; le dialogue « mise à jour requise » est visible (jamais figé sur le splash).
- Note : …
- [ ] OK [ ] KO

### CT-1.2 — Mise à jour requise : boutons  📱 `#116`
- **Prérequis** : CT-1.1.
- **Étapes** : 1. Appuyer sur **Play Store**. 2. Revenir, rouvrir l'app, appuyer sur **Fermer**.
- **Attendu** : 1. Ouverture de la fiche Play Store de l'app. 2. L'app se ferme.
- [ ] OK [ ] KO

### CT-1.3 — Démarrage nominal inchangé  📱 `#116`
- **Prérequis** : `minimumVersion` ≤ `versionCode`.
- **Étapes** : 1. Lancer l'app connectée. 2. Se déconnecter puis relancer (CT-13.8).
- **Attendu** : connecté → Accueil ; déconnecté → écran de connexion. Aucun dialogue de mise à jour.
- [ ] OK [ ] KO

---

## 2. Connexion Discord et inscription

### CT-2.1 — Un seul échange de token par code  📱🧰 `#189`
- **Prérequis** : compte non connecté ; logs Logcat filtrés sur les appels réseau (ou proxy) si dispo.
- **Étapes** : 1. Parcours de connexion jusqu'à l'autorisation Discord. 2. Au retour dans l'app, **tourner l'écran** plusieurs fois. 3. Appuyer sur retour puis revenir.
- **Attendu** : la connexion aboutit **une seule fois** ; pas de relance du flux, pas d'échec d'échange de token dû à un code déjà consommé ; l'état du tutoriel n'est pas perdu.
- [ ] OK [ ] KO

### CT-2.2 — Compte Discord non lié à MKCentral  📱 `#189`
- **Prérequis** : C-DiscordNonLié.
- **Étapes** : 1. Parcours de connexion jusqu'au retour Discord.
- **Attendu** : page **ERREUR** avec bouton **Réessayer** ; l'app ne reste **pas** bloquée sur « recherche du joueur ». Réessayer relance proprement.
- [ ] OK [ ] KO

### CT-2.3 — Échec réseau à l'échange du token  📱 `#189`
- **Étapes** : 1. Lancer la connexion. 2. Passer en **mode avion** juste après l'autorisation Discord (avant le retour dans l'app).
- **Attendu** : page **ERREUR** (pas de blocage ni de crash) ; après retour du réseau, **Réessayer** fonctionne.
- [ ] OK [ ] KO

### CT-2.4 — Permission de notification : accepter  📱 `#189`
- **Prérequis** : Android ≥ 13, permission notifications **non encore demandée** (réinstaller si besoin).
- **Étapes** : 1. Dérouler le tutoriel jusqu'à la demande de permission. 2. **Accepter**.
- **Attendu** : on arrive à l'étape **AUTH** (autorisation Discord), **jamais** sur « recherche du joueur » avant d'avoir autorisé Discord.
- [ ] OK [ ] KO

### CT-2.5 — Permission de notification : refuser  📱 `#189`
- **Prérequis** : idem CT-2.4 (réinstaller).
- **Étapes** : 1. Même parcours. 2. **Refuser**.
- **Attendu** : étape **AUTH** également ; le parcours reste possible sans notifications.
- [ ] OK [ ] KO

### CT-2.6 — Configuration et scopes OAuth  🧰 `#189`
- **Étapes** : 1. Rechercher dans le code Kotlin un `client_id` / `redirect_uri` littéral (`grep -rn "client_id\|redirect_uri" app/src/main/java`). 2. Sur l'écran d'autorisation Discord, lire les permissions demandées.
- **Attendu** : aucun littéral dans le code (config externalisée) ; seul le scope **`identify`** est demandé (ni `guilds`, ni `email`).
- [ ] OK [ ] KO

### CT-2.7 — Inscription sans `global_name` ni avatar  📱 `#180`
- **Prérequis** : C-SansAvatar.
- **Étapes** : 1. Se connecter / s'inscrire.
- **Attendu** : **aucun crash** ; le joueur est enregistré ; l'Accueil s'ouvre.
- [ ] OK [ ] KO

### CT-2.8 — Joueur sans avatar : aucune image cassée  📱 `#180`
- **Prérequis** : CT-2.7.
- **Étapes** : 1. Ouvrir **Profil › Joueur**. 2. Ouvrir **Profil › Équipe › Membres**, repérer la ligne du joueur.
- **Attendu** : initiales (ou placeholder) à la place de la photo, **pas** d'image cassée ni d'URL vide ; aucun crash à la relecture après redémarrage de l'app.
- [ ] OK [ ] KO

### CT-2.9 — Joueur avec tous les champs : valeurs inchangées  📱 `#180`
- **Étapes** : 1. Compte complet (avatar, pseudo, pays). 2. Se connecter, **redémarrer l'app**, rouvrir le profil.
- **Attendu** : pseudo, avatar, pays, code ami identiques avant/après redémarrage.
- [ ] OK [ ] KO

### CT-2.10 — Première connexion d'un Membre : rôle  📱🔥 `#177`
- **Prérequis** : compte jamais connecté, absent de `users/{teamId}` ; accès Console.
- **Étapes** : 1. Se connecter. 2. Console : ouvrir `users/{teamId}/{id}`.
- **Attendu** : nœud **créé** avec `role = 0` (ou `2` si leader/manager MKCentral).
- [ ] OK [ ] KO

### CT-2.11 — Reconnexion d'un Admin : rôle conservé  📱🔥 `#177`
- **Prérequis** : C-Admin (`role = 1` en RTDB).
- **Étapes** : 1. Profil › **Déconnexion**. 2. Se reconnecter avec le même compte. 3. Console : relire `users/{teamId}/{id}.role`.
- **Attendu** : `role` reste **1** ; la pastille de rôle affichée est **Admin** (bleu) ; les actions Admin restent disponibles.
- [ ] OK [ ] KO

### CT-2.12 — Reconnexion en pleine war : `currentWar` conservé  📱🔥 `#177`
- **Prérequis** : un joueur engagé dans une **war en cours** (`users/.../currentWar` renseigné).
- **Étapes** : 1. Se déconnecter / reconnecter ce joueur (ou réinstaller l'app). 2. Regarder la war en cours.
- **Attendu** : le joueur est **toujours** dans la war en cours ; `currentWar` non effacé en RTDB ; `name` et `discordId` éventuellement rafraîchis.
- [ ] OK [ ] KO

### CT-2.13 — Login avec lecture `users/` en échec  📱🔥 `#177`
- **Prérequis** : possibilité de provoquer l'échec (règle RTDB temporairement refusant la lecture de `users/`, ou coupure réseau juste avant l'écriture).
- **Étapes** : 1. Tenter une connexion dans cette condition.
- **Attendu** : **aucun nœud** `users/...` écrit ni écrasé ; message d'erreur ou page ERREUR ; pas de crash.
- [ ] OK [ ] KO

### CT-2.14 — Login sans roster mkworld  📱🔥 `#178`
- **Prérequis** : C-SansRoster.
- **Étapes** : 1. Se connecter. 2. Console : chercher un nœud `users/null`.
- **Attendu** : **aucun** nœud `users/null` créé ; l'app ne plante pas ; Accueil atteignable.
- [ ] OK [ ] KO

### CT-2.15 — Équipe non récupérée à l'inscription  📱🔥 `#124`
- **Prérequis** : provoquer l'échec de récupération de l'équipe MKCentral (mode avion au bon moment, ou compte sans équipe).
- **Étapes** : 1. Lancer l'inscription / synchro. 2. Console : surveiller `newAllies/null`.
- **Attendu** : aucune lecture ni écriture sur `newAllies/null` ; la synchro des alliés n'est **pas lancée** ; pas de crash.
- [ ] OK [ ] KO

---

## 3. Synchronisation des données

> Déclencheurs d'une synchro complète : inscription, **Profil › Rafraîchir les données**, tâche de fond quotidienne, entrée/sortie du **mode matrice** (Debug).

### CT-3.1 — Multi-roster : toutes les wars présentes  📱 `#104` `#144`
- **Prérequis** : E-Multi, compte dont le roster n'est **pas** le dernier de la liste.
- **Étapes** : 1. Profil › **Rafraîchir les données**. 2. Aller sur **Accueil**, **Wars**, **Stats**, **Classements**.
- **Attendu** : les wars **du roster du joueur** sont présentes (pas de liste vide ou tronquée) ; les stats correspondent à l'historique attendu.
- [ ] OK [ ] KO

### CT-3.2 — Multi-roster : option « Multi-roster » activée  📱 `#104`
- **Prérequis** : CT-3.1.
- **Étapes** : 1. Activer **Multi-roster** (Profil). 2. Redémarrer l'app. 3. Consulter Wars / Stats.
- **Attendu** : les wars de **tous** les rosters sont présentes (pas seulement d'un seul).
- [ ] OK [ ] KO

### CT-3.3 — Dernier roster sans war  📱 `#104`
- **Prérequis** : E-Multi dont le dernier roster n'a **aucune** war.
- **Étapes** : 1. Rafraîchir.
- **Attendu** : la table n'est **pas** vidée : les wars des autres rosters restent.
- [ ] OK [ ] KO

### CT-3.4 — Purge unique : war supprimée côté Firebase  📱🔥 `#104` `#144`
- **Étapes** : 1. Console : supprimer une war (`wars/{rosterId}/{warId}`). 2. Rafraîchir dans l'app.
- **Attendu** : la war **disparaît** localement ; toutes les autres sont conservées.
- [ ] OK [ ] KO

### CT-3.5 — Mono-roster : non-régression  📱 `#104`
- **Prérequis** : E-Mono.
- **Étapes** : 1. Rafraîchir. 2. Comparer Accueil, Stats, liste Wars avec l'état initial.
- **Attendu** : identiques.
- [ ] OK [ ] KO

### CT-3.6 — Même résultat depuis les 4 points d'entrée  📱 `#144`
- **Étapes** : 1. Lancer une synchro depuis : (a) Profil › Rafraîchir, (b) inscription d'un nouveau compte, (c) mode matrice (Debug), (d) tâche de fond (forcer via Debug ou attendre). 2. Comparer à chaque fois : nombre de wars, saisons, alliés, date de dernière synchro.
- **Attendu** : résultats **identiques** ; les **saisons** sont aussi synchronisées depuis le Profil (ce n'était pas le cas avant) ; la date de dernière synchro est mise à jour.
- [ ] OK [ ] KO

### CT-3.7 — Progression affichée au rafraîchissement  📱 `#144`
- **Étapes** : 1. Lancer Profil › Rafraîchir et observer le dialogue.
- **Attendu** : le dialogue indique les **étapes successives** puis se ferme à la fin.
- [ ] OK [ ] KO

### CT-3.8 — Synchro coupée : wars, saisons, alliés conservés  📱 `#229` `#190`
- **Étapes** : 1. Noter nombre de wars / saisons / alliés. 2. Lancer Rafraîchir, **couper le réseau** en cours de route (ou mode avion avant). 3. Constater, puis rétablir le réseau.
- **Attendu** : message d'échec ; dialogue **fermé** ; wars, saisons, alliés **inchangés** (rien de vidé).
- [ ] OK [ ] KO

### CT-3.9 — Allié retiré de `newAllies`  📱🔥 `#229` `#226`
- **Étapes** : 1. Console : supprimer un allié de `newAllies/{teamId}`. 2. Rafraîchir **réseau OK** → l'allié disparaît localement. 3. Rétablir l'allié ; refaire, mais rafraîchir **en mode avion** (échec).
- **Attendu** : 2. disparaît **uniquement** quand la lecture réussit ; 3. un échec laisse la liste d'alliés intacte.
- [ ] OK [ ] KO

### CT-3.10 — Alliés sans `currentWar` bien récupérés  📱🔥 `#226`
- **Prérequis** : alliés et users **sans** `currentWar` en RTDB (cas normal : champ omis).
- **Étapes** : 1. Rafraîchir. 2. **Profil › Équipe › Alliés** ; Annuaire / sélection des joueurs à la création de war.
- **Attendu** : **tous** les alliés/membres de `newAllies/{teamId}` et `users/{teamId}` sont listés (pas une liste quasi vide).
- [ ] OK [ ] KO

### CT-3.11 — Nœud user sans `id`  🔥 `#226` `#179`
- **Étapes** : 1. Console : créer sous `users/{teamId}` un nœud sans champ `id`. 2. Rafraîchir.
- **Attendu** : le nœud est **ignoré** sans crash ; les autres users sont chargés.
- [ ] OK [ ] KO

### CT-3.12 — Échec de synchro en mode matrice  📱 `#230`
- **Prérequis** : accès Debug ; joueur MKCentral **introuvable** (id invalide ou réseau coupé).
- **Étapes** : 1. Debug › activer le **mode matrice**.
- **Attendu** : **toast d'erreur** ; le mode matrice n'est **pas** activé (pas de toast « Matrice activée »).
- [ ] OK [ ] KO

### CT-3.13 — Mode matrice nominal  📱 `#230` `#144`
- **Étapes** : 1. Activer le mode matrice réseau OK. 2. Le désactiver.
- **Attendu** : activation avec toast « Matrice activée » ; synchro unique (pas de double récupération visible) ; sortie propre.
- [ ] OK [ ] KO

### CT-3.14 — Échec de rafraîchissement du Profil : message  📱 `#230` `#190`
- **Étapes** : 1. Mode avion. 2. Profil › Rafraîchir.
- **Attendu** : message « Échec de la synchronisation… » ; dialogue de chargement **fermé** ; wars locales **toujours là**.
- [ ] OK [ ] KO

### CT-3.15 — Rafraîchir sans roster mkworld  📱 `#190`
- **Prérequis** : C-SansRoster.
- **Étapes** : 1. Profil › Rafraîchir.
- **Attendu** : le loader **disparaît** (pas d'attente infinie).
- [ ] OK [ ] KO

### CT-3.16 — Saisons : hors-ligne, rien n'est écrasé  📱🔥 `#174` `#228`
- **Étapes** : 1. Noter `seasons/{teamId}` (Console) et le menu de saison. 2. **Mode avion**. 3. Rafraîchir. 4. Réseau OK, relire la Console.
- **Attendu** : `seasons/{teamId}` **strictement inchangé** ; saisons locales inchangées.
- [ ] OK [ ] KO

### CT-3.17 — Équipe sans nœud `seasons/`  📱🔥 `#174`
- **Prérequis** : équipe de test dont `seasons/{teamId}` n'existe pas.
- **Étapes** : 1. Rafraîchir.
- **Attendu** : **aucune écriture** en RTDB (pas de seed S1–S3) ; cache local des saisons vide ; le sélecteur n'affiche que « Tout l'historique ».
- [ ] OK [ ] KO

### CT-3.18 — Plus d'outil « seed saisons »  📱🧰 `#174`
- **Étapes** : 1. Ouvrir l'écran Debug. 2. `grep -rn "seedInitialSeasons" app/src`.
- **Attendu** : plus d'entrée « seed saisons » ; aucune occurrence dans le code.
- [ ] OK [ ] KO

---

## 4. Lecture tolérante des données (RTDB et cache)

> Tests 🔥 : on **injecte des données malformées** dans la console, sur une équipe de test.

### CT-4.1 — War sans `id`  🔥 `#179`
- **Étapes** : 1. Dupliquer une war sous `wars/{rosterId}/` en **supprimant** `id`. 2. Rafraîchir.
- **Attendu** : la war malformée est **ignorée** ; toutes les autres wars sont lues et visibles.
- [ ] OK [ ] KO

### CT-4.2 — `teamOpponent` / `index` mal typés  🔥 `#179`
- **Étapes** : 1. Mettre un `teamOpponent` numérique ou un objet à la place d'une chaîne, sur une war. 2. Sur une autre, mettre un `index` mal typé. 3. Rafraîchir.
- **Attendu** : seules ces wars sont ignorées ; le reste est synchronisé ; pas de crash.
- [ ] OK [ ] KO

### CT-4.3 — `index` stocké en nombres  🔥 `#179`
- **Étapes** : 1. Sur une war, remplacer `index` (liste de chaînes) par une liste de **nombres**. 2. Rafraîchir et ouvrir la war.
- **Attendu** : la war est lue ; les courses sont dans le bon ordre.
- [ ] OK [ ] KO

### CT-4.4 — Position non numérique dans une course  🔥 `#179`
- **Étapes** : 1. Dans une course d'une war, mettre `position: "abc"` pour un joueur. 2. Rafraîchir, ouvrir la war.
- **Attendu** : **seule cette course** est ignorée ; les autres courses de la war restent présentes.
- [ ] OK [ ] KO

### CT-4.5 — Saison malformée  🔥 `#179`
- **Étapes** : 1. Rendre une saison illisible (date non numérique). 2. Rafraîchir.
- **Attendu** : les autres saisons restent lues ; le menu de saison reste alimenté.
- [ ] OK [ ] KO

### CT-4.6 — Cache Room : entier non numérique  🧰 `#179`
- **Prérequis** : debug build + inspecteur de base (App Inspection) ou outil Debug.
- **Étapes** : 1. Dans la colonne JSON `warTracks` d'une war, remplacer un entier par `"x"`. 2. Relancer l'app, ouvrir la war.
- **Attendu** : la liste des courses **n'est pas vidée** ; au pire la valeur fautive vaut 0.
- [ ] OK [ ] KO

### CT-4.7 — Log, pas de crash  🧰 `#179` `#226`
- **Étapes** : 1. Rejouer CT-4.1 à CT-4.5, consulter les logs.
- **Attendu** : chaque élément ignoré est **journalisé** ; aucun crash.
- [ ] OK [ ] KO

---

## 5. Accueil

### CT-5.1 — Joueur sans roster mkworld : pas de crash  📱🔥 `#166`
- **Prérequis** : C-SansRoster ; une **war live existe** pour une autre équipe.
- **Étapes** : 1. Ouvrir l'app. 2. Rester sur l'Accueil.
- **Attendu** : Accueil affiché **sans crash** ; aucune war en cours affichée ; aucun appel Firebase sur `currentWars/` (vérif. Logcat/Console).
- [ ] OK [ ] KO

### CT-5.2 — Joueur avec roster : war live affichée  📱 `#166` `#165`
- **Prérequis** : war en cours pour l'équipe.
- **Étapes** : 1. Ouvrir l'Accueil.
- **Attendu** : la bannière de **war en cours** s'affiche avec score et écart.
- [ ] OK [ ] KO

### CT-5.3 — Accueil réactif aux wars synchronisées  📱 `#200`
- **Prérequis** : A1 sur l'Accueil ; A2 pour valider une war (ou Console + synchro).
- **Étapes** : 1. Laisser A1 sur l'Accueil sans toucher. 2. Valider une war depuis A2. 3. Déclencher/attendre la synchro sur A1.
- **Attendu** : la war apparaît dans les **résultats récents** et les **stats** de l'Accueil **sans** changer d'écran ni de filtre.
- [ ] OK [ ] KO

### CT-5.4 — Filtres de l'Accueil inchangés  📱 `#200`
- **Étapes** : 1. Changer de saison. 2. Basculer Amicales / Officielles. 3. Revenir.
- **Attendu** : chaque changement met l'écran à jour immédiatement, **sans** double rafraîchissement visible ni clignotement.
- [ ] OK [ ] KO

### CT-5.5 — Position moyenne : jamais « 0 »  📱 `#160`
- **Prérequis** : joueur ayant couru des manches avec positions 1 puis 2 (jeu de test).
- **Étapes** : 1. Accueil : tuile « position moyenne ».
- **Attendu** : **1,5** (et non « 0 » ni plage « 4 - 5 »).
- [ ] OK [ ] KO

### CT-5.6 — Forme récente : moyenne décimale  📱 `#183`
- **Prérequis** : positions 3, 4, 4, 5, 4, 4, 3, 4, 4, 4 sur les 10 dernières courses (ou jeu équivalent).
- **Étapes** : 1. Accueil › **Forme récente**.
- **Attendu** : **3,9** (et non « 3 ») ; le delta de forme est cohérent avec les moyennes décimales.
- [ ] OK [ ] KO

### CT-5.7 — Cellule de war à jour (liste Accueil)  📱 `#201`
- **Prérequis** : A1 sur l'Accueil (résultats récents) ; A2.
- **Étapes** : 1. Depuis A2, ajouter une **pénalité** ou corriger une course d'une war récente. 2. Synchroniser A1.
- **Attendu** : la cellule de la war sur A1 affiche le **nouveau score et écart** sans quitter l'écran.
- [ ] OK [ ] KO

---

## 6. Wars : liste, période, détail

### CT-6.1 — Cellule de war à jour (liste Wars)  📱 `#201`
- **Prérequis** : A1 sur **Wars**, A2.
- **Étapes** : mêmes manipulations que CT-5.7.
- **Attendu** : score, écart, circuits gagnés, badge tournoi se mettent à jour **en place**.
- [ ] OK [ ] KO

### CT-6.2 — Cellule à jour (Période et fiche Adversaire)  📱 `#201`
- **Étapes** : 1. Ouvrir **Wars › Période** puis la **fiche d'un adversaire** affichant la war modifiée. 2. Modifier la war depuis A2 + synchro.
- **Attendu** : mise à jour en place dans les deux écrans.
- [ ] OK [ ] KO

### CT-6.3 — Rendu inchangé des cellules  📱 `#201`
- **Étapes** : 1. Parcourir plusieurs wars (amicale, officielle, tournoi, 24p).
- **Attendu** : roster hôte, adversaires, date, badge tournoi corrects.
- [ ] OK [ ] KO

### CT-6.4 — Période : même jour « Du » = « Au »  📱 `#199`
- **Prérequis** : des wars créées le jour J à 00 h 30, 01 h 30, midi, 23 h 30 (heure locale) ; saison ou fuseau Paris.
- **Étapes** : 1. Wars › **Période**. 2. « Du J » et « Au J ».
- **Attendu** : **toutes** les wars du jour J sont listées, y compris 0 h–2 h et 22 h–minuit.
- [ ] OK [ ] KO

### CT-6.5 — Période : war du lendemain exclue  📱 `#199`
- **Prérequis** : une war créée le J+1 à 00 h 30.
- **Étapes** : 1. « Au J ».
- **Attendu** : la war du J+1 **n'apparaît pas**.
- [ ] OK [ ] KO

### CT-6.6 — Période : dates affichées cohérentes  📱 `#199`
- **Étapes** : 1. Ouvrir Période : les bornes sont celles de la **saison en cours**. 2. Ouvrir le sélecteur : la date présélectionnée correspond. 3. Choisir 15/03 : le champ affiche 15/03 et le picker rouvert présélectionne 15/03.
- **Attendu** : jamais de décalage d'un jour entre champ, picker et résultat.
- [ ] OK [ ] KO

### CT-6.7 — Période : bornes inversées  📱 `#199`
- **Étapes** : 1. Choisir « Du » postérieur à « Au ».
- **Attendu** : plage valide (comportement conservé : bornes permutées), résultats cohérents, pas de crash.
- [ ] OK [ ] KO

---

## 7. Création d'une war

### CT-7.1 — Rosters résolus sans réseau  📱 `#186`
- **Prérequis** : annuaire des équipes déjà synchronisé.
- **Étapes** : 1. **Mode avion**. 2. Wars › Nouvelle war › choisir un adversaire.
- **Attendu** : les **rosters** de l'adversaire s'affichent quand même ; aucun appel réseau au clic ni message d'erreur.
- [ ] OK [ ] KO

### CT-7.2 — Adversaire mono-roster hors-ligne : bon rosterId  📱🔥 `#186`
- **Étapes** : 1. Mode avion. 2. Choisir une équipe adverse à **un seul** roster mkworld, compléter et démarrer la war. 3. Console (ou diagnostic) : lire `currentWars/{rosterId}.teamOpponent`.
- **Attendu** : `teamOpponent` = **rosterId** de l'adversaire (et non le teamId).
- [ ] OK [ ] KO

### CT-7.3 — Démarrer sans roster mkworld  📱 `#186`
- **Prérequis** : C-SansRoster.
- **Étapes** : 1. Tenter de créer une war et appuyer sur **Démarrer la war**.
- **Attendu** : un **message** s'affiche (plus d'inaction silencieuse).
- [ ] OK [ ] KO

### CT-7.4 — Démarrer sans équipe en base  📱 `#186`
- **Prérequis** : équipe absente du DataStore (état après échec de synchro / données vidées en Debug).
- **Étapes** : 1. Même tentative.
- **Attendu** : message d'erreur, pas de war créée ni de crash.
- [ ] OK [ ] KO

### CT-7.5 — Étape Joueurs rafraîchie  📱 `#186`
- **Étapes** : 1. À l'étape Joueurs, depuis A2 modifier un utilisateur (rôle, current war) ou lancer une synchro.
- **Attendu** : la liste des joueurs se met à jour sans repasser par l'étape précédente.
- [ ] OK [ ] KO

### CT-7.6 — Parcours nominal  📱 `#186`
- **Étapes** : 1. Adversaire → Joueurs → Récapitulatif → Démarrer.
- **Attendu** : war créée, visible en direct sur A1 et A2.
- [ ] OK [ ] KO

---

## 8. War en cours : temps réel, saisie, pénalités

### CT-8.1 — Fin de war propagée  📱 `#227` `#165`
- **Prérequis** : A1 et A2 affichent la war en cours (Accueil + War en cours).
- **Étapes** : 1. Sur A2, **valider** (ou **annuler**) la war.
- **Attendu** : sur A1 la war live **disparaît** de l'Accueil et de « War en cours » **sans relancer l'app**.
- [ ] OK [ ] KO

### CT-8.2 — Apparition et mise à jour en direct  📱 `#165`
- **Étapes** : 1. A1 sur l'Accueil (pas de war). 2. A2 crée une war. 3. A2 ajoute une course, une pénalité.
- **Attendu** : A1 voit apparaître la war, puis les mises à jour, dans l'Accueil, « War en cours » et la liste des wars.
- [ ] OK [ ] KO

### CT-8.3 — Écoute limitée à la war de l'équipe  📱🔥🧰 `#165`
- **Prérequis** : outil de monitoring réseau/Firebase (onglet Usage de la console) ou logs.
- **Étapes** : 1. A1 sur l'Accueil. 2. Modifier un nœud **d'une autre équipe** (ex. `currentWars/<autre>`).
- **Attendu** : aucune réémission côté A1 (pas de recalcul ni de trafic proportionnel à la base entière).
- [ ] OK [ ] KO

### CT-8.4 — War live malformée  🔥 `#227`
- **Étapes** : 1. Corrompre le nœud `currentWars/{rosterId}` (champ clé absent). 2. Observer A1.
- **Attendu** : **pas de crash** ; erreur journalisée (Crashlytics/log). Une simple **suppression** du nœud ne génère **pas** de log « malformée ».
- [ ] OK [ ] KO

### CT-8.5 — Pénalité validée toujours écrite  📱🔥 `#185`
- **Étapes** : 1. War en cours › Plus d'actions › Pénalités. 2. Choisir −15 sur l'hôte, **Valider**. 3. Répéter **10 fois** en enchaînant vite (avec −10/−20, hôte/adversaire).
- **Attendu** : l'écran se ferme **après** l'écriture ; la pénalité figure **à chaque essai** dans la war en cours (UI + RTDB `currentWars`) ; jamais perdue.
- [ ] OK [ ] KO

### CT-8.6 — Annuler une pénalité  📱 `#185`
- **Étapes** : 1. Ouvrir Pénalités, saisir un montant, appuyer sur **Annuler**.
- **Attendu** : retour **immédiat** ; rien écrit.
- [ ] OK [ ] KO

### CT-8.7 — Remplacement toujours fonctionnel  📱 `#185`
- **Étapes** : 1. Plus d'actions › Remplacement : valider.
- **Attendu** : retour après écriture ; joueur remplacé en effet.
- [ ] OK [ ] KO

### CT-8.8 — Pénalité puis course : une seule déduction  📱 `#182`
- **Étapes** : 1. War 12p. 2. Pénalité −15 sur l'hôte. 3. Saisir une course (ex. 1ʳᵉ position : 15 pts).
- **Attendu** : score hôte affiché = somme des points − **15** (jamais −30) ; `WarScore.score` en RTDB = **somme brute** des positions.
- [ ] OK [ ] KO

### CT-8.9 — Pénalité adversaire  📱 `#182`
- **Étapes** : 1. Pénalité −10 sur l'adversaire. 2. Saisir une course.
- **Attendu** : score adverse net correct ; écart cohérent.
- [ ] OK [ ] KO

### CT-8.10 — Éclairs : plancher à 0  📱 `#175`
- **Étapes** : 1. Saisir une course. 2. Appuyer sur **−** pour un joueur à 0 éclair, plusieurs fois.
- **Attendu** : le compteur reste à **0**.
- [ ] OK [ ] KO

### CT-8.11 — Éclairs ramenés à 0 : aucun `Shock` écrit  📱🔥 `#175`
- **Étapes** : 1. Pour un joueur : + puis −, compteur à 0. 2. Valider la course. 3. Console : `currentWars/{rosterId}` → course.
- **Attendu** : aucun `Shock` pour ce joueur ; champ `shocks` **absent** si aucun compteur > 0.
- [ ] OK [ ] KO

### CT-8.12 — Stats d'éclairs identiques AddTrack / EditTrack  📱 `#175`
- **Étapes** : 1. Course A saisie avec ajout/retrait d'éclairs. 2. Course B identique mais éditée via Edit. 3. Comparer les stats d'éclairs.
- **Attendu** : résultats identiques.
- [ ] OK [ ] KO

---

## 9. Édition d'une course

### CT-9.1 — Édition après remplacement : joueur sorti conservé  📱 `#176`
- **Étapes** : 1. War 12p. 2. Saisir 2 courses. 3. **Remplacer** un joueur. 4. Éditer la **course 1**. 5. Valider sans modifier.
- **Attendu** : à l'ouverture : le joueur **sorti** apparaît avec sa position (et non le remplaçant) ; après validation : **6 positions** conservées, score hôte inchangé, RTDB complète.
- [ ] OK [ ] KO

### CT-9.2 — Édition course postérieure au remplacement  📱 `#176`
- **Étapes** : 1. Éditer une course **jouée après** le remplacement.
- **Attendu** : le remplaçant apparaît ; le sorti non.
- [ ] OK [ ] KO

### CT-9.3 — Joueur sorti absent de Room : éditable  📱 `#231`
- **Prérequis** : joueur sorti **absent de Room** (ex. allié supprimé localement / données vidées partiellement via Debug).
- **Étapes** : 1. Éditer la course. 2. Utiliser **±** position et **±** éclairs sur ce joueur.
- **Attendu** : les boutons **réagissent** ; un **nom de repli lisible** est affiché (pas de ligne vide) ; la position est conservée.
- [ ] OK [ ] KO

### CT-9.4 — Validation 12p et 24p sans perte  📱 `#231` `#176`
- **Étapes** : 1. Éditer et valider une course en 12p. 2. Idem en 24p (war 24 joueurs).
- **Attendu** : aucune position perdue dans les deux modes.
- [ ] OK [ ] KO

### CT-9.5 — Score hôte recalculé  📱 `#182`
- **Étapes** : 1. Modifier une position et valider.
- **Attendu** : le score hôte est recalculé depuis les positions (brut) ; l'affichage net tient compte des pénalités **une seule fois**.
- [ ] OK [ ] KO

---

## 10. Validation d'une war 24p et scores

### CT-10.1 — Saisie 24p : scores adverses conservés  📱 `#182`
- **Étapes** : 1. War 24p ; saisir les scores finaux des équipes adverses. 2. Saisir une nouvelle course (ou en éditer une).
- **Attendu** : les scores adverses saisis **ne sont pas supprimés**.
- [ ] OK [ ] KO

### CT-10.2 — Validation 24p : scores bruts stockés, nets affichés  📱🔥 `#182`
- **Prérequis** : war 24p avec pénalité.
- **Étapes** : 1. « Saisir & valider ». 2. Console : `wars/.../{id}` scores. 3. Consulter la cellule (historique, détail).
- **Attendu** : valeurs **brutes** stockées ; affichage **net** ; classement et écarts cohérents partout (historique, war en cours, détail).
- [ ] OK [ ] KO

### CT-10.3 — Écart et score adverse 24p  📱 `#182`
- **Étapes** : 1. Ouvrir une war 24p validée.
- **Attendu** : écart calculé sur le barème 24p ; **aucune** war 24p comptée « nul » par erreur.
- [ ] OK [ ] KO

### CT-10.4 — Victoire = top 2 net en 24p  📱 `#182`
- **Prérequis** : plusieurs wars 24p.
- **Étapes** : 1. Compter les victoires (hôte dans le **top 2** net) dans la liste. 2. Comparer au **bilan V/N/D** (Stats), au **winrate de forme** et aux **séries**.
- **Attendu** : mêmes victoires comptées partout.
- [ ] OK [ ] KO

### CT-10.5 — War 12p : validation  📱 `#182`
- **Étapes** : 1. Valider une war 12p avec pénalité.
- **Attendu** : score affiché = brut − pénalité (une fois) ; V/N/D correct.
- [ ] OK [ ] KO

### CT-10.6 — Identifiant d'équipe hôte du score  📱🔥 `#178` `#182`
- **Étapes** : 1. Valider une war 24p. 2. Console : `WarScore` de l'hôte.
- **Attendu** : `teamId` du score hôte = **rosterId hôte** de la war (jamais `"null"`).
- [ ] OK [ ] KO

---

## 11. Tab (PDF)

### CT-11.1 — Saisie conservée à la rotation  📱 `#188`
- **Étapes** : 1. Ouvrir le Tab. 2. Saisir **6 lignes** (nom + score). 3. Tourner l'écran.
- **Attendu** : les 6 lignes sont **intactes**.
- [ ] OK [ ] KO

### CT-11.2 — Saisie conservée après mort du process  📱 `#188`
- **Prérequis** : option développeur « Ne pas conserver les activités ».
- **Étapes** : 1. Saisir 6 lignes. 2. Passer en arrière-plan, puis revenir.
- **Attendu** : saisie intacte.
- [ ] OK [ ] KO

### CT-11.3 — Ligne sans nom entre deux lignes complètes  📱 `#188`
- **Étapes** : 1. Remplir ligne 1 (nom+score), ligne 2 **score seul**, ligne 3 (nom+score). 2. Générer.
- **Attendu** : message d'erreur, **aucun tab** généré, aucun décalage de score vers le nom de la ligne 3.
- [ ] OK [ ] KO

### CT-11.4 — Nom seul sans score  📱 `#188`
- **Étapes** : 1. Une ligne avec nom, sans score. 2. Générer.
- **Attendu** : message, pas de tab.
- [ ] OK [ ] KO

### CT-11.5 — Lignes entièrement vides ignorées  📱 `#188`
- **Étapes** : 1. Laisser des lignes totalement vides entre des lignes complètes. 2. Générer.
- **Attendu** : tab généré avec **uniquement** les lignes complètes, bien appariées.
- [ ] OK [ ] KO

### CT-11.6 — Tab classique et HLorenzi identiques  📱 `#188`
- **Étapes** : 1. Même saisie. 2. Générer le tab classique, puis le tab HLorenzi.
- **Attendu** : mêmes paires nom ↔ score dans les deux.
- [ ] OK [ ] KO

---

## 12. Stats, fiches et classements

### CT-12.1 — Saison transmise : Classements → fiche joueur  📱 `#193`
- **Prérequis** : ≥ 2 saisons avec des chiffres différents.
- **Étapes** : 1. Classements, saison **N** (≠ en cours). 2. Ouvrir la fiche d'un joueur. 3. Idem avec **Tout l'historique**.
- **Attendu** : la fiche s'ouvre sur la saison N (puis tout l'historique) ; les chiffres correspondent.
- [ ] OK [ ] KO

### CT-12.2 — Saison transmise : Mes stats → enfants  📱 `#193`
- **Étapes** : 1. Stats, saison N. 2. « **Résultats →** » ; 3. classement complet **Circuits** ; 4. classement complet **Adversaires**.
- **Attendu** : chaque écran enfant est sur la saison N.
- [ ] OK [ ] KO

### CT-12.3 — Indépendance enfant / parent  📱 `#193`
- **Étapes** : 1. Dans l'enfant, changer la saison. 2. Retour.
- **Attendu** : la saison du **parent est inchangée**.
- [ ] OK [ ] KO

### CT-12.4 — Deux ouvertures successives  📱 `#193`
- **Étapes** : 1. Ouvrir une fiche joueur en saison N, retour. 2. Changer le parent en saison M, rouvrir la même fiche.
- **Attendu** : la fiche reflète M (pas de cache de N).
- [ ] OK [ ] KO

### CT-12.5 — War sans course exclue des stats  📱🔥 `#181`
- **Étapes** : 1. Créer puis valider (ou synchroniser) une war **sans aucune course** (via Console). 2. Consulter bilan, winrate, points par war d'un joueur.
- **Attendu** : cette war n'apparaît dans les stats war d'**aucun** joueur.
- [ ] OK [ ] KO

### CT-12.6 — Joueur remplacé : stats war vs circuit  📱 `#181`
- **Prérequis** : joueur remplacé **après 4 courses**.
- **Étapes** : 1. Stats du joueur remplacé : bilan / winrate / points par war. 2. Stats **circuit** : Stats joueur, fiche Circuit, fiche Adversaire.
- **Attendu** : la war **n'entre pas** dans son bilan/winrate/points par war ; ses **4 courses comptent** dans les stats circuit.
- [ ] OK [ ] KO

### CT-12.7 — Aucune course non courue comptée  📱 `#181`
- **Étapes** : 1. En vue joueur, fiche Circuit d'un circuit couru par d'autres que lui dans la même war.
- **Attendu** : seules les courses réellement courues par lui sont comptées.
- [ ] OK [ ] KO

### CT-12.8 — Position moyenne fiche Circuit (joueur)  📱 `#160`
- **Prérequis** : positions 1 et 2 sur deux manches.
- **Étapes** : 1. Fiche Circuit en vue joueur.
- **Attendu** : **1,5**, pas « 0 ».
- [ ] OK [ ] KO

### CT-12.9 — Joueur remplacé : moyenne sur manches courues  📱 `#160`
- **Étapes** : 1. Fiche Circuit d'un joueur remplacé en cours de war.
- **Attendu** : la moyenne n'inclut que les manches courues (aucune dilution par des manches non courues).
- [ ] OK [ ] KO

### CT-12.10 — Fiche Circuit vue équipe : position décimale  📱 `#183`
- **Étapes** : 1. Fiche Circuit, vue **équipe**.
- **Attendu** : position moyenne d'équipe **décimale** (ex. 5,3), non arrondie à l'entier.
- [ ] OK [ ] KO

### CT-12.11 — Pilotes (Circuit et Adversaire) : tri sur position  📱 `#183`
- **Étapes** : 1. Fiche Circuit › Pilotes. 2. Fiche Adversaire › Pilotes.
- **Attendu** : positions décimales ; tri **croissant** sur la position moyenne **affichée** ; les deux écrans donnent la même logique.
- [ ] OK [ ] KO

### CT-12.12 — Alliés / membres : définition unique  📱 `#196`
- **Prérequis** : un membre avec `rosterId` non résolu (ex. valeur `"null"`, compte multi-roster à l'inscription) ; un allié.
- **Étapes** : 1. Classements : sections **Membres** et **Alliés**. 2. Fiche joueur › contributeurs. 3. Fiches Circuit / Adversaire.
- **Attendu** : le membre à `rosterId` non résolu reste **Membre** partout (et contributeur) ; l'allié est dans **Alliés**, exclu des Pilotes/Baggeurs.
- [ ] OK [ ] KO

### CT-12.13 — Équipe absente du DataStore : pas de bascule  📱 `#196`
- **Prérequis** : `mkcTeam` absent (après échec de synchro initiale).
- **Étapes** : 1. Ouvrir Classements.
- **Attendu** : l'équipe n'est **pas** entièrement classée en Alliés ; contributeurs non vides.
- [ ] OK [ ] KO

### CT-12.14 — Aucune valeur `"null"` affichée  📱 `#178`
- **Étapes** : 1. Parcourir Profil, Équipe, Annuaire, listes de joueurs avec des users sans `currentWar`, `discordId` ou `name` en RTDB.
- **Attendu** : aucun texte « null » affiché ; champs vides ou masqués.
- [ ] OK [ ] KO

---

## 13. Profil et équipe

### CT-13.1 — Ajout d'allié : pas de réécriture parasite  📱🔥 `#190`
- **Étapes** : 1. Ajouter un allié (Profil d'un joueur **et** Équipe › Alliés). 2. Déclencher une synchro / rafraîchissement. 3. Console : observer `newAllies/{teamId}`.
- **Attendu** : **aucune nouvelle écriture** pour cet allié après le rafraîchissement ; le sheet de l'onglet Équipe **ne se referme pas** tout seul.
- [ ] OK [ ] KO

### CT-13.2 — Ajouts successifs  📱 `#190`
- **Étapes** : 1. Ajouter 3 alliés à la suite. 2. Rafraîchir.
- **Attendu** : pas d'écritures multipliées ; liste d'alliés correcte, sans doublon.
- [ ] OK [ ] KO

### CT-13.3 — Un seul parcours d'ajout  📱🧰 `#190`
- **Étapes** : 1. Ajouter un allié depuis : (a) profil joueur, (b) onglet Équipe, (c) outil Debug.
- **Attendu** : même comportement ; en cas d'échec : « Échec de l'ajout de l'allié » et rien d'ajouté.
- [ ] OK [ ] KO

### CT-13.4 — Bascule de rôle : avatar conservé  📱 `#190` `#107`
- **Prérequis** : C-Admin / C-Leader ; joueur cible **avec photo**.
- **Étapes** : 1. Fiche du joueur › changer son rôle (Membre ↔ Admin).
- **Attendu** : la **photo reste affichée** ; la pastille de rôle change (couleur et libellé) ; la valeur écrite en RTDB est cohérente (0 / 1).
- [ ] OK [ ] KO

### CT-13.5 — Libellés et couleurs des rôles  📱 `#107`
- **Étapes** : 1. Équipe › Membres : un Leader, un Admin, un Membre, un Allié.
- **Attendu** : Leader **or**, Admin **bleu**, Membre/Allié **blanc** ; libellés corrects.
- [ ] OK [ ] KO

### CT-13.6 — Valeurs persistées inchangées  🔥🧰 `#107`
- **Étapes** : 1. Créer un membre, un admin, un leader (login) ; ajouter un allié. 2. Console : relire `role` et `rosterId`.
- **Attendu** : Membre = **0**, Admin = **1**, Leader = **2** ; allié : `role = 0` et `rosterId = "-1"` ; équipe synthétique « 6v6 Squad » inchangée.
- [ ] OK [ ] KO

### CT-13.7 — Absence de littéraux en code  🧰 `#107` `#178`
- **Étapes** : 1. `grep -rn '"123456789"\|"-1"' app/src/main/java` (hors définition unique). 2. `grep -rn "?.id.toString()\|?.teamID.toString()\|?.rosterID.toString()" app/src/main/java`.
- **Attendu** : aucune occurrence hors de la définition unique ; aucun site utilisé comme clé Firebase/identifiant.
- [ ] OK [ ] KO

### CT-13.8 — Déconnexion : données vidées  📱🧰 `#191`
- **Étapes** : 1. Régler des préférences (matrix, multi-roster, notifications, 24p) et avoir une war en cours. 2. Profil › **Déconnexion**. 3. Inspecter (App Inspection) DataStore, protos, Room.
- **Attendu** : préférences (token Discord compris), protos joueur/équipe/war en cours, tables Room **tous vides**.
- [ ] OK [ ] KO

### CT-13.9 — Reconnexion avec un autre compte  📱 `#191`
- **Étapes** : 1. Après CT-13.8, se connecter avec **un autre compte**.
- **Attendu** : réglages **par défaut** ; aucune war en cours héritée du précédent.
- [ ] OK [ ] KO

### CT-13.10 — Retour depuis Signup : quitte l'app  📱 `#191`
- **Étapes** : 1. Se déconnecter depuis **chaque** point de déconnexion (Profil + l'autre point de l'app). 2. Sur l'écran de connexion, appuyer sur **retour**.
- **Attendu** : l'app **se ferme** (pas de retour vers des écrans authentifiés vides).
- [ ] OK [ ] KO

---

## 14. Saisons et cohérence des écritures distantes

> ⚠️ Destructif : équipe de test et compte Leader uniquement.

### CT-14.1 — Nouvelle saison sur équipe avec saisons  📱🔥 `#174` `#228`
- **Prérequis** : C-Leader.
- **Étapes** : 1. Profil › Équipe › **Démarrer une nouvelle saison** › confirmer. 2. Console : `seasons/{teamId}`. 3. Menu de saison.
- **Attendu** : saison courante **close** (fin de journée), nouvelle saison ouverte (lendemain) ; **historique intact** ; Room = RTDB.
- [ ] OK [ ] KO

### CT-14.2 — Nouvelle saison sur équipe sans saison  📱🔥 `#174` `#228`
- **Prérequis** : `seasons/{teamId}` absent.
- **Étapes** : 1. Démarrer une nouvelle saison.
- **Attendu** : création de la **saison n° 1**.
- [ ] OK [ ] KO

### CT-14.3 — Nouvelle saison hors-ligne  📱🔥 `#174` `#184`
- **Étapes** : 1. **Mode avion**. 2. Démarrer une nouvelle saison.
- **Attendu** : **toast d'échec** ; aucune écriture RTDB ; **Room inchangé** ; saison courante inchangée même après retour du réseau et rafraîchissement.
- [ ] OK [ ] KO

### CT-14.4 — Lecture `seasons/` en échec ≠ écrasement  🔥 `#228`
- **Prérequis** : provoquer l'échec de lecture (règle temporairement refusant la lecture, ou réseau coupé juste avant la lecture).
- **Étapes** : 1. Démarrer une nouvelle saison.
- **Attendu** : **rien écrit** en RTDB ni Room ; toast d'erreur ; `seasons/{teamId}` non écrasé par une « saison n° 1 ».
- [ ] OK [ ] KO

### CT-14.5 — Écriture refusée par les règles  🔥 `#184`
- **Étapes** : 1. Règle RTDB refusant l'écriture sur `seasons/`. 2. Démarrer une saison.
- **Attendu** : toast d'erreur, Room intact ; aucun écart entre l'app et la RTDB.
- [ ] OK [ ] KO

### CT-14.6 — Migration des wars officielles : écriture refusée  🔥🧰 `#184`
- **Prérequis** : outil de migration (Debug).
- **Étapes** : 1. Refuser l'écriture sur `wars/...`. 2. Lancer la migration.
- **Attendu** : Room **ne contient pas** les wars non écrites ; le bilan **signale l'échec**.
- [ ] OK [ ] KO

### CT-14.7 — Parcours nominal inchangé  📱 `#184`
- **Étapes** : 1. Réseau OK : nouvelle saison, migration, ajout d'allié, validation de war.
- **Attendu** : tout fonctionne comme avant, Room = RTDB.
- [ ] OK [ ] KO

---

## 15. Sécurité Firebase (console)

### CT-15.1 — Auth anonyme activée  🔥 `#129`
- **Étapes** : 1. Console › Authentication › Sign-in method.
- **Attendu** : fournisseur **Anonymous** activé.
- [ ] OK [ ] KO

### CT-15.2 — Règles RTDB `auth != null`  🔥 `#129`
- **Étapes** : 1. Console › RTDB › Règles. 2. Simulateur : lecture et écriture **non authentifiées** sur `wars/...`, puis authentifiées.
- **Attendu** : règles `.read` / `.write` exigent `auth != null` ; non authentifié **refusé**, authentifié accepté.
- [ ] OK [ ] KO

### CT-15.3 — Parcours complet sur build release  📱 `#129`
- **Étapes** : 1. Installer un **build release**. 2. Connexion, war en cours temps réel, historique, alliés, saisons, tags, outils Debug.
- **Attendu** : toutes les fonctions opérationnelles avec les nouvelles règles.
- [ ] OK [ ] KO

### CT-15.4 — `minimumVersion` relevé avec les règles  🔥 `#129` `#116`
- **Étapes** : 1. Console › Remote Config.
- **Attendu** : `minimumVersion` a été relevé en même temps que la publication des règles ; une ancienne version reçoit l'écran « mise à jour requise » (cf. CT-1.1).
- [ ] OK [ ] KO

### CT-15.5 — Écriture limitée à l'équipe (si étape 3 faite)  🔥 `#129`
- **Étapes** : 1. Simulateur : écriture sous le `teamId` d'une **autre** équipe avec un uid de l'équipe A.
- **Attendu** : refusée. *Sans objet si le durcissement par équipe n'est pas déployé : cocher « N/A ».*
- [ ] OK [ ] KO [ ] N/A

---

## 16. Lot 1/2 : recherche, données joueurs et classements (#248)

### CT-16.1 — Recherche de joueurs : dernier terme gagnant  📱 `#118` `#192`
- **Étapes** : 1. Annuaire › recherche joueurs. 2. Taper vite « mar » puis « mario ». 3. Répéter dans l'ajout d'allié (fiche équipe).
- **Attendu** : seuls les résultats de « mario » restent affichés, jamais ceux de « mar » arrivés en retard.
- [ ] OK [ ] KO

### CT-16.2 — Recherche : debounce et seuil de 3 caractères  📱🧰 `#118`
- **Étapes** : 1. Taper 1–2 caractères. 2. Taper 3+ caractères en continu, puis s'arrêter. 3. Observer le réseau/logs.
- **Attendu** : aucune requête MKCentral sous 3 caractères ni pendant la frappe ; une seule recherche après stabilisation ; la précédente est annulée à l'arrivée d'un nouveau terme.
- [ ] OK [ ] KO

### CT-16.3 — Fiche équipe : alliés déjà présents exclus  📱 `#118` `#192`
- **Étapes** : 1. Fiche équipe › ajout d'allié. 2. Rechercher le nom d'un allié existant, avec des résultats sur plusieurs pages.
- **Attendu** : l'allié déjà présent n'apparaît sur **aucune** page, première page comprise.
- [ ] OK [ ] KO

### CT-16.4 — Annuaire : la recherche joueurs ne vide pas Équipes  📱 `#192`
- **Étapes** : 1. Annuaire › saisir une recherche joueurs. 2. Passer sur l'onglet Équipes.
- **Attendu** : liste des équipes complète (ou filtrée par sa propre recherche).
- [ ] OK [ ] KO

### CT-16.5 — Annuaire : synchro équipes sans effacer les joueurs  📱 `#192`
- **Étapes** : 1. Recherche joueurs affichée. 2. Déclencher une synchro mettant à jour la table équipes.
- **Attendu** : les résultats joueurs restent affichés.
- [ ] OK [ ] KO

### CT-16.6 — Stats circuits : liste mixte 12p / 24p  📱 `#120`
- **Étapes** : 1. Équipe avec wars 12p **et** 24p sur un même circuit. 2. Fiche Circuit et classement Circuits.
- **Attendu** : chaque manche est comptée avec le barème de **sa** war (points, différence de score) ; pas de barème de la dernière war appliqué à toutes.
- [ ] OK [ ] KO

### CT-16.7 — Stats circuits : non-régression mono-mode  📱 `#120`
- **Étapes** : 1. Comparer classement Circuits 12p, 24p et stats circuits de la fiche avec les captures d'avant (§ 0.2).
- **Attendu** : valeurs strictement identiques.
- [ ] OK [ ] KO

### CT-16.8 — Transferts : rôles des membres conservés  📱🔥 `#163`
- **Étapes** : 1. Console : un Admin/Leader présent dans un roster mkworld. 2. Relancer la synchro (rafraîchir).
- **Attendu** : `users/{teamId}/{id}.role` inchangé ; plus de remise à 0.
- [ ] OK [ ] KO

### CT-16.9 — Transferts : départ → allié, promotion → role 0  📱🔥 `#163` `#202`
- **Étapes** : 1. Retirer un membre du roster MKCentral, ajouter un allié au roster. 2. Synchroniser.
- **Attendu** : le membre parti devient allié (jamais supprimé) ; l'allié promu est écrit avec `role = 0`.
- [ ] OK [ ] KO

### CT-16.10 — Transferts multi-roster : membre du 2ᵉ roster  📱🔥 `#202`
- **Étapes** : 1. Équipe **E-Multi**, joueur présent dans le 2ᵉ roster seulement. 2. Synchroniser.
- **Attendu** : aucun passage par `newAllies` ni `rosterId = "-1"` ; branches membre / parti exclusives.
- [ ] OK [ ] KO

### CT-16.11 — Transferts : absent de tous les rosters  📱🔥 `#202`
- **Étapes** : 1. Joueur présent en base mais dans aucun roster mkworld de l'équipe. 2. Synchroniser.
- **Attendu** : il devient allié, jamais supprimé de Room.
- [ ] OK [ ] KO

### CT-16.12 — EditTrack : recherche de circuit sans résultat  📱 `#187`
- **Étapes** : 1. Modifier une course › rechercher un texte sans correspondance.
- **Attendu** : champ de recherche toujours visible, message « aucun circuit » (FR et EN), pas de spinner.
- [ ] OK [ ] KO

### CT-16.13 — EditTrack : champ et grille synchronisés  📱 `#187`
- **Étapes** : 1. Recherche sans résultat, puis effacer/corriger la saisie. 2. Sélectionner un circuit.
- **Attendu** : les circuits réapparaissent ; après sélection, champ vide et grille complète.
- [ ] OK [ ] KO

### CT-16.14 — Podiums : 3 joueurs classés ou moins  📱 `#194`
- **Étapes** : 1. Classement Pilotes/Baggeurs avec ≤ 3 joueurs (ou fiche Circuit/Adversaire à faible effectif).
- **Attendu** : Top seul, aucune ligne Flop.
- [ ] OK [ ] KO

### CT-16.15 — Podiums : 4 ou 5 joueurs  📱 `#194`
- **Étapes** : 1. Même test avec 4, puis 5 joueurs.
- **Attendu** : Flop = 1 ou 2 joueurs absents du Top, pire en premier.
- [ ] OK [ ] KO

### CT-16.16 — Podiums : 6 joueurs et plus, toutes fiches  📱 `#194`
- **Étapes** : 1. Pilotes et Baggeurs sur Classements, fiche Circuit et fiche Adversaire avec ≥ 6 joueurs.
- **Attendu** : Top 3 et Flop 3 disjoints partout.
- [ ] OK [ ] KO

### CT-16.17 — Classements : changements de saison rapides  📱 `#195`
- **Étapes** : 1. Changer de saison plusieurs fois très vite. 2. Trier / rechercher. 3. Parcourir les 4 onglets.
- **Attendu** : l'affichage correspond à la **dernière** saison choisie sur les quatre onglets ; pas de mélange de saisons.
- [ ] OK [ ] KO

### CT-16.18 — Classements : non-régression  📱 `#195`
- **Étapes** : 1. Utiliser le curseur d'occurrences et le dropdown de saisons.
- **Attendu** : comportement inchangé ; dropdown de saisons toujours rempli.
- [ ] OK [ ] KO

---

## 17. Lot 2/2 : navigation, UI Compose, worker et notifications (#249)

### CT-17.1 — Notifications : première demande (Android 13+)  📱 `#114`
- **Étapes** : 1. Appareil Android 13+, app neuve. 2. Onboarding (Signup) › activer les notifications.
- **Attendu** : dialogue système affiché ; le flag « déjà demandée » est posé.
- [ ] OK [ ] KO

### CT-17.2 — Notifications : refus définitif → popup réglages  📱 `#114`
- **Étapes** : 1. Refuser la permission jusqu'au refus définitif. 2. Réessayer depuis le **Profil**, puis depuis l'onboarding.
- **Attendu** : Profil : popup « ouvrir les réglages ». Signup : le cas « réglages » passe à l'étape suivante **sans popup** (point à confirmer).
- [ ] OK [ ] KO

### CT-17.3 — Notifications : Android ≤ 12 inchangé  📱 `#114`
- **Étapes** : 1. Appareil Android ≤ 12 : activer/désactiver depuis l'onboarding et le Profil.
- **Attendu** : comportement identique à avant.
- [ ] OK [ ] KO

### CT-17.4 — Tab classique : adversaire inconnu  📱 `#122`
- **Étapes** : 1. War contre une équipe absente du cache. 2. Générer le tab classique.
- **Attendu** : en-tête adverse « Équipe inconnue » / « ??? », sans logo, sans crash ni champ vide.
- [ ] OK [ ] KO

### CT-17.5 — Tab classique : adversaire connu  📱 `#122`
- **Étapes** : 1. War contre une équipe connue. 2. Comparer tab classique et tab HLorenzi.
- **Attendu** : en-tête identique (nom / tag du roster).
- [ ] OK [ ] KO

### CT-17.6 — Pôle Wars : dernière war visible  📱 `#161`
- **Étapes** : 1. Onglet Wars, défiler tout en bas.
- **Attendu** : la dernière war est entièrement visible et cliquable au-dessus de la barre de navigation ; même rendu que les autres pôles.
- [ ] OK [ ] KO

### CT-17.7 — Tuiles fiche joueur : libellés lisibles  📱 `#197`
- **Étapes** : 1. Fiche joueur. 2. Police système à l'échelle 1 puis au maximum.
- **Attendu** : libellés sur 2 lignes entièrement visibles ; toutes les tuiles d'une grille gardent la même hauteur.
- [ ] OK [ ] KO

### CT-17.8 — Cellules de course : shocks  📱 `#197`
- **Étapes** : 1. Courses avec 1, 2, 3 puis 6+ shocks.
- **Attendu** : 1 à 3 icônes ; 6+ → une icône et « ×6 » (valeur réelle), sans rognage. **À vérifier** : le compteur peut déborder de sa colonne de 20 dp.
- [ ] OK [ ] KO

### CT-17.9 — Cellules de course : hauteur constante  📱 `#197`
- **Étapes** : 1. Parcourir une liste de courses variées.
- **Attendu** : hauteur de `MKTrackCell` inchangée et identique pour toutes.
- [ ] OK [ ] KO

### CT-17.10 — Navigation : retour à l'Accueil depuis Actions  📱 `#198`
- **Étapes** : 1. War en cours › Plus d'actions › action qui renvoie à l'Accueil. 2. Appuyer sur ←.
- **Attendu** : un seul `Home` dans la pile ; ← ne rouvre ni Actions ni la war en cours.
- [ ] OK [ ] KO

### CT-17.11 — Navigation : validation d'une course modifiée  📱 `#198`
- **Étapes** : 1. Modifier une course › valider. 2. Appuyer sur ←.
- **Attendu** : retour sur l'instance existante de la war en cours ; ← ramène à l'Accueil, pas sur EditTrack ni TrackDetails.
- [ ] OK [ ] KO

### CT-17.12 — Navigation : modifications enchaînées  📱 `#198`
- **Étapes** : 1. Modifier plusieurs courses à la suite. 2. Appuyer sur ← répétitivement.
- **Attendu** : la pile ne grossit pas ; pas de doublons.
- [ ] OK [ ] KO

### CT-17.13 — Worker de synchro : délai initial de nuit  🧰 `#203`
- **Étapes** : 1. Lancer l'app à 1 h (ou simuler 0–3 h). 2. App Inspection › Background Task Inspector.
- **Attendu** : première synchro planifiée à 4 h le même jour (1 h → 3 h, 3 h → 1 h, 4 h → 0 h).
- [ ] OK [ ] KO

### CT-17.14 — Worker de synchro : délai de journée  🧰 `#203`
- **Étapes** : 1. Lancer l'app à 10 h, puis 23 h.
- **Attendu** : délai de 18 h puis 5 h ; jamais plus de 24 h.
- [ ] OK [ ] KO

### CT-17.15 — Animation Lottie : `onDismiss` une seule fois  📱🧰 `#204`
- **Étapes** : 1. Déclencher une animation à `iterations = 1`. 2. Observer le callback.
- **Attendu** : `onDismiss` appelé exactement une fois, à la fin de l'animation.
- [ ] OK [ ] KO

### CT-17.16 — `MKText` : taille retrouvée  📱 `#204`
- **Étapes** : 1. Texte long réduit, puis texte court (score qui change, cellule réutilisée au défilement).
- **Attendu** : la taille repart de `fontSize` nominal.
- [ ] OK [ ] KO

### CT-17.17 — Tutoriel d'inscription inchangé  📱 `#204`
- **Étapes** : 1. Parcourir le tutoriel d'inscription.
- **Attendu** : animations toujours en boucle.
- [ ] OK [ ] KO

### CT-17.18 — Multi-roster : popup à l'activation et à la désactivation  📱 `#206`
- **Étapes** : 1. Profil › activer le Multi-roster, puis le désactiver.
- **Attendu** : la popup de redémarrage s'affiche dans les deux cas.
- [ ] OK [ ] KO

### CT-17.19 — Multi-roster : ligne et interrupteur  📱 `#206`
- **Étapes** : 1. Taper sur la ligne, puis sur l'interrupteur.
- **Attendu** : même résultat : une seule popup par bascule.
- [ ] OK [ ] KO

### CT-17.20 — Multi-roster : fermeture et traductions  📱 `#206`
- **Étapes** : 1. Fermer par « OK », puis par tap extérieur. 2. Revenir sur l'écran. 3. Passer l'app en EN.
- **Attendu** : popup fermée, ne réapparaît pas ; textes traduits FR/EN.
- [ ] OK [ ] KO

---

## 18. Traçabilité ticket → cas de test

| Ticket | Sujet | Cas de test |
|---|---|---|
| #104 | Synchro multi-rosters | CT-3.1, 3.2, 3.3, 3.4, 3.5 |
| #107 | Constantes métier (Role, sentinelle allié) | CT-13.4, 13.5, 13.6, 13.7 |
| #116 | Écran « mise à jour requise » | CT-1.1, 1.2, 1.3, 15.4 |
| #124 | Synchro alliés avec id `"null"` | CT-2.15 |
| #129 | Règles Firebase + auth anonyme | CT-15.1 → 15.5 |
| #144 | Unification chaîne de synchro | CT-3.1, 3.4, 3.6, 3.7, 3.13 |
| #160 | Position moyenne joueur (« 0 ») | CT-5.5, 12.8, 12.9 |
| #165 | `listenToCurrentWar` sur `currentWars/{rosterId}` | CT-5.2, 8.1, 8.2, 8.3 |
| #166 | Accueil : `getCurrentWar` rosterId vide | CT-5.1, 5.2 |
| #174 | Saisons : écrasement + seed S1–S3 | CT-3.16, 3.17, 3.18, 14.1, 14.2, 14.3 |
| #175 | AddTrack : shocks négatifs | CT-8.10, 8.11, 8.12 |
| #176 | EditTrack : position du joueur sorti perdue | CT-9.1, 9.2, 9.4 |
| #177 | Login : rôle Admin remis à 0 | CT-2.10, 2.11, 2.12, 2.13 |
| #178 | Identifiants `"null"` RTDB | CT-2.14, 10.6, 12.14, 13.7 |
| #179 | Lecture RTDB/cache tolérante | CT-3.11, 4.1 → 4.7 |
| #180 | NPE Protobuf avatar / global_name | CT-2.7, 2.8, 2.9 |
| #181 | `hasPlayer` | CT-12.5, 12.6, 12.7 |
| #182 | Scores 24p et pénalités | CT-8.8, 8.9, 9.5, 10.1 → 10.6 |
| #183 | Positions moyennes en division entière | CT-5.6, 12.10, 12.11 |
| #184 | Écritures RTDB non attendues | CT-14.3, 14.5, 14.6, 14.7 |
| #185 | Pénalité annulée par fermeture d'écran | CT-8.5, 8.6, 8.7 |
| #186 | Création de war | CT-7.1 → 7.6 |
| #188 | Tab : saisie / appariement | CT-11.1 → 11.6 |
| #189 | Connexion Discord | CT-2.1 → 2.6 |
| #190 | Profil / Équipe : allié, refresh, avatar | CT-3.8, 3.14, 3.15, 13.1 → 13.4 |
| #191 | Déconnexion incomplète | CT-13.8, 13.9, 13.10 |
| #193 | Saison non propagée | CT-12.1 → 12.4 |
| #196 | Définition d'« allié » | CT-12.12, 12.13 |
| #199 | Période : dernier jour exclu | CT-6.4 → 6.7 |
| #200 | Accueil non réactif | CT-5.3, 5.4 |
| #201 | `WarCellViewModel` figé | CT-5.7, 6.1, 6.2, 6.3 |
| #226 | `toUser` écarte les users sans `currentWar` | CT-3.9, 3.10, 3.11 |
| #227 | `listenToCurrentWar` : fin de war | CT-8.1, 8.4 |
| #228 | `getSeasons` ne renvoie jamais null | CT-14.1, 14.2, 14.4 |
| #229 | Purges locales sur lecture en échec | CT-3.8, 3.9 |
| #230 | Échecs de `fetchData` silencieux | CT-3.12, 3.13, 3.14 |
| #231 | EditTrack : joueur sorti inerte | CT-9.3, 9.4 |
| #118 | Recherche joueurs : résultats obsolètes | CT-16.1, 16.2, 16.3 |
| #120 | Mode 12/24 par manche | CT-16.6, 16.7 |
| #163 | manageTransferts : rôles conservés | CT-16.8, 16.9 |
| #187 | EditTrack : recherche de circuit | CT-16.12, 16.13 |
| #192 | Annuaire : recherche joueurs vs Équipes | CT-16.1, 16.3, 16.4, 16.5 |
| #194 | Podiums Top / Flop disjoints | CT-16.14, 16.15, 16.16 |
| #195 | Classements : caches partagés | CT-16.17, 16.18 |
| #202 | manageTransferts : multi-roster | CT-16.9, 16.10, 16.11 |
| #114 | Permission de notification | CT-17.1, 17.2, 17.3 |
| #122 | Tab classique : adversaire non résolu | CT-17.4, 17.5 |
| #161 | Pôle Wars : dernière war masquée | CT-17.6 |
| #197 | Cellules à hauteur fixe | CT-17.7, 17.8, 17.9 |
| #198 | Retours de navigation / doublons Home | CT-17.10, 17.11, 17.12 |
| #203 | Worker : délai initial | CT-17.13, 17.14 |
| #204 | Compose : onDismiss et MKText | CT-17.15, 17.16, 17.17 |
| #206 | Popup Multi-roster | CT-17.18, 17.19, 17.20 |

**Total : 53 tickets couverts.**

---

## 19. Synthèse de la recette

| Section | Cas | OK | KO | N/A |
|---|---|---|---|---|
| 1 Démarrage | 3 | | | |
| 2 Connexion / inscription | 15 | | | |
| 3 Synchronisation | 18 | | | |
| 4 Lecture tolérante | 7 | | | |
| 5 Accueil | 7 | | | |
| 6 Wars / période | 7 | | | |
| 7 Création de war | 6 | | | |
| 8 War en cours | 12 | | | |
| 9 Édition de course | 5 | | | |
| 10 Validation 24p / scores | 6 | | | |
| 11 Tab | 6 | | | |
| 12 Stats / classements | 14 | | | |
| 13 Profil / équipe | 10 | | | |
| 14 Saisons / écritures | 7 | | | |
| 15 Sécurité Firebase | 5 | | | |
| 16 Lot 1/2 (#248) | 18 | | | |
| 17 Lot 2/2 (#249) | 20 | | | |
| **Total** | **166** | | | |

- **Date de recette** : …  **Version testée** : …  **Testeur** : …
- **Décision** : [ ] Recette validée  [ ] Corrections à faire (voir KO)
