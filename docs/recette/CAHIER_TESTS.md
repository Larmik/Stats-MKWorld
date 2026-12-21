# Cahier de tests fonctionnels

Cahier de recette manuelle, à dérouler **application en main**, organisé par **pôle fonctionnel**. Il couvre les tickets correctifs
de la colonne **Terminé** du board « Stats MKWorld » **et** la recette exhaustive de l'application, avec ses cas limites.

> **Version interactive** : `python3 docs/recette/build_cahier.py` génère `docs/recette/CAHIER_TESTS.html` (cases, notes,
> filtres, progression, export / import des résultats), à ouvrir dans un navigateur. Le `.md` reste la source.

- **Organisation** : un pôle = un domaine de l'app (Accueil, Wars, Création, Saisie, Stats, Profil…), **pas** un ticket. Les tickets restent visibles en étiquettes `#NNN` sur chaque cas et dans l'index de l'annexe D.
- **Démarrage rapide** : le [test de fumée](#1-test-de-fumée) (16 cas, ~15 min) valide l'essentiel avant une recette complète.
- **Comment cocher** : dans le `.md`, remplacer `[ ]` par `[x]` (OK) ou `[!]` (KO) et noter l'écart ; dans la version HTML, cliquer sur OK / KO / N/A et saisir la note (enregistrée dans le navigateur ; exporter le JSON pour la conserver).
- **Légende des types** : 📱 test sur l'appareil · 🔥 nécessite la console Firebase · 🧰 vérification technique (code / logs, pas d'UI) · 🎯 cas limite ou délicat, à ne pas bâcler · 🔧 nécessite un outil Debug à créer (§ 0.4).
- **Hors périmètre v1** : le **24p** et l'**accessibilité** ont chacun un pôle dédié, à ne pas dérouler tant que ces fonctionnalités ne sont pas livrées ; l'**exactitude des statistiques** sur jeu de données est reportée à une itération ultérieure.
- **Périmètre actuel** : 405 cas, 95 tickets (#22 à #231) plus les lots #248 et #249 et le ticket #253.
- **Version 1** : issue de la première recette du 20/12/2026 (434 cas initiaux → regroupés par pôle, cas impossibles retirés, comportements cibles précisés ; cf. annexes A à C).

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
| **C-SansAvatar** | Compte Discord sans `global_name` ni avatar, et/ou joueur MKCentral sans avatar : **Hope (16304)**, sans Discord lié ni avatar, et **mattias08 (54894)**, Discord sans avatar, tous deux du roster 4031 (équipe 3240) du jeu de test, en matrice | #180 |
| **Console** | Accès à la console Firebase (RTDB + Remote Config + Authentication) | tests 🔥 |
| **Réseau** | Mode avion activable ; possibilité de couper le Wi-Fi en cours d'action | tests hors-ligne |

### 0.2 Données de départ conseillées

- Une équipe avec **au moins 2 saisons** closes + la saison en cours, **au moins 10 wars** (**12p uniquement : le 24p n'est pas géré**, amicales/officielles, victoires/défaites/nuls), dont une war **avec pénalité** et une war avec **joueur remplacé**.
- Au moins **un allié** enregistré.
- Noter l'**état initial** avant chaque section sensible (captures d'écran des stats Accueil / Classements) pour comparer.

### 0.3 Règles de conduite

1. Dérouler dans l'ordre des pôles si possible (Démarrage, Connexion et Synchronisation posent les données des suivants) ; les **parcours de bout en bout** se font en dernier.
2. Tout test hors-ligne : **rétablir le réseau** avant le test suivant.
3. Une anomalie = noter : n° du cas, appareil, version (`Profil › Joueur`, bas de page), étapes exactes, capture.
4. Ne pas tester sur une équipe de production sans prévenir : les tests du pôle **Saisons** et de purge sont **destructifs**. Utiliser une équipe de test.

### 0.4 Outils Debug à prévoir

Plusieurs cas sont bloqués faute d'un moyen simple de provoquer l'état voulu : les ajouter au **menu Debug** (build debug uniquement) les rend exécutables. Ils sont repérés par l'icône 🔧.

| Outil | Cas concernés |
|---|---|
| **Vider le DataStore** (équipe, saison, préférences) | CT-8.3, CT-15.17 |
| **Révoquer / invalider le token Discord** | CT-3.17 |
| Réinitialiser l'état d'un joueur (rôle, `currentWar`) | confort, cas de droits et de reprise |

### 0.5 Limites de l'environnement de test

Ces contraintes expliquent certains cas absents ou marqués N/A (détail en annexe) :

- **App verrouillée en portrait** : aucun test de rotation ni de paysage.
- **Pas de roster MKWorld = pas d'app** : l'inscription n'aboutit pas, donc aucun cas « Accueil / création sans roster ».
- **Actions réservées à l'admin MKCentral** (renommage de joueur, tag d'équipe, départ de roster, transferts) : le site MKCentral tourne en production, ces cas ne peuvent pas être testés.
- **Second compte Discord** non disponible : cas « compte non lié », « sans avatar », « autre compte » en attente.
- **24p** et **accessibilité** non gérés : cas regroupés dans deux pôles à part, hors périmètre v1.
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

### CT-2.1 — Mise à jour requise : splash relâché  📱🔥 `#116`
- **Prérequis** : Remote Config : `minimumVersion` **supérieur** au `versionCode` installé, publié.
- **Étapes** : 1. Tuer l'app. 2. La lancer.
- **Attendu** : le splash **disparaît** ; le dialogue « mise à jour requise » est visible (jamais figé sur le splash).
- Note : …
- [ ] OK [ ] KO

### CT-2.2 — Mise à jour requise : boutons  📱 `#116`
- **Prérequis** : CT-2.1.
- **Étapes** : 1. Appuyer sur **Play Store**. 2. Revenir, rouvrir l'app, appuyer sur **Fermer**.
- **Attendu** : 1. Ouverture de la fiche Play Store de l'app. 2. L'app se ferme.
- [ ] OK [ ] KO

### CT-2.3 — Démarrage nominal inchangé  📱 `#116`
- **Prérequis** : `minimumVersion` ≤ `versionCode`.
- **Étapes** : 1. Lancer l'app connectée. 2. Se déconnecter puis relancer (CT-3.19).
- **Attendu** : connecté → Accueil ; déconnecté → écran de connexion. Aucun dialogue de mise à jour.
- [ ] OK [ ] KO

### CT-2.4 — Lancement hors-ligne  📱🎯
- **Étapes** : 1. Mode avion. 2. Tuer l'app et la lancer.
- **Attendu** : l'app démarre sur l'Accueil avec les données locales ; pas de blocage sur le splash.
- **Constat recette 20/12** : KO. Le splash n'est pas bloqué mais l'Accueil « tourne dans le vide » (loader sans fin).
- [ ] OK [ ] KO

### CT-2.5 — Premier lancement hors-ligne  📱🎯
- **Étapes** : 1. Installation neuve, mode avion, ouvrir l'app.
- **Attendu** : onboarding possible ; erreur de connexion claire avec « Réessayer » ; aucun crash.
- **Constat recette 20/12** : Écart accepté : la page OAuth Discord ne s'affiche pas, on reste sur le Log in.
- [ ] OK [ ] KO

### CT-2.6 — Mise à jour de l'app avec données existantes  📱🎯
- **Étapes** : 1. Installer l'ancienne version, utiliser, puis installer la nouvelle par-dessus (sans désinstaller).
- **Attendu** : migration Room et DataStore sans perte ; pas de crash au 1ᵉʳ lancement (schémas `app/schemas/`).
- [ ] OK [ ] KO

### CT-2.7 — Plusieurs versions d'Android  📱
- **Étapes** : 1. Dérouler le parcours 18.1 sur Android 8/9 (min SDK), 12, 14 et la dernière.
- **Attendu** : mêmes résultats ; permissions, notifications, stockage et retour adaptés à chaque version.
- [ ] OK [ ] KO

---

## 3. Connexion Discord et inscription

> **Périmètre** : Parcours OAuth, échange de token, inscription MKCentral, rôles à la connexion, déconnexion et appareils partagés.

### CT-3.1 — Un seul échange de token par code  📱🧰 `#189`
- **Prérequis** : compte non connecté ; logs Logcat filtrés sur les appels réseau (ou proxy) si dispo.
- **Étapes** : 1. Parcours de connexion jusqu'à l'autorisation Discord. 2. Au retour dans l'app, appuyer sur **retour** pendant la recherche du joueur MKCentral, puis revenir. 3. Répéter en quittant l'app pendant la recherche.
- **Attendu** : la connexion aboutit **une seule fois** ; pas de relance du flux ni d'échec d'échange de token (code déjà consommé) ; au retour dans l'app, l'utilisateur n'est **pas** « connecté avec une base locale vide » : soit l'inscription reprend, soit la session est proprement réinitialisée.
- **Constat recette 20/12** : KO. Après un retour pendant la recherche du joueur, l'app revient connectée mais la base locale est vide. La rotation de l'écran n'est plus testée (app verrouillée en portrait).
- [ ] OK [ ] KO

### CT-3.2 — Compte Discord non lié à MKCentral  📱 `#189`
- **Prérequis** : C-DiscordNonLié.
- **Étapes** : 1. Parcours de connexion jusqu'au retour Discord.
- **Attendu** : page **ERREUR** avec bouton **Réessayer** ; l'app ne reste **pas** bloquée sur « recherche du joueur ». Réessayer relance proprement.
- [ ] OK [ ] KO

### CT-3.3 — Échec réseau à l'échange du token  📱 `#189`
- **Étapes** : 1. Lancer la connexion. 2. Passer en **mode avion** juste après l'autorisation Discord (avant le retour dans l'app).
- **Attendu** : page **ERREUR** (pas de blocage ni de crash) ; après retour du réseau, **Réessayer** fonctionne.
- **Constat recette 20/12** : KO. On reste bloqué sur « recherche du profil » : aucun écran d'erreur ni bouton Réessayer.
- [ ] OK [ ] KO

### CT-3.4 — Configuration et scopes OAuth  🧰 `#189`
- **Étapes** : 1. Rechercher dans le code Kotlin un `client_id` / `redirect_uri` littéral (`grep -rn "client_id\|redirect_uri" app/src/main/java`). 2. Sur l'écran d'autorisation Discord, lire les permissions demandées.
- **Attendu** : aucun littéral dans le code (config externalisée) ; seul le scope **`identify`** est demandé (ni `guilds`, ni `email`).
- [ ] OK [ ] KO

### CT-3.5 — Inscription sans `global_name` ni avatar  📱 `#180`
- **Prérequis** : C-SansAvatar.
- **Étapes** : 1. Se connecter / s'inscrire.
- **Attendu** : **aucun crash** ; le joueur est enregistré ; l'Accueil s'ouvre.
- [ ] OK [ ] KO

### CT-3.6 — Joueur sans avatar : aucune image cassée  📱 `#180`
- **Prérequis** : CT-3.5.
- **Étapes** : 1. Ouvrir **Profil › Joueur**. 2. Ouvrir **Profil › Équipe › Membres**, repérer la ligne du joueur.
- **Attendu** : initiales (ou placeholder) à la place de la photo, **pas** d'image cassée ni d'URL vide ; aucun crash à la relecture après redémarrage de l'app.
- [ ] OK [ ] KO

### CT-3.7 — Joueur avec tous les champs : valeurs inchangées  📱 `#180`
- **Étapes** : 1. Compte complet (avatar, pseudo, pays). 2. Se connecter, **redémarrer l'app**, rouvrir le profil.
- **Attendu** : pseudo, avatar, pays, code ami identiques avant/après redémarrage.
- [ ] OK [ ] KO

### CT-3.8 — Première connexion d'un Membre : rôle  📱🔥 `#177`
- **Prérequis** : compte jamais connecté, absent de `users/{teamId}` ; accès Console.
- **Étapes** : 1. Se connecter. 2. Console : ouvrir `users/{teamId}/{id}`.
- **Attendu** : nœud **créé** avec `role = 0` (ou `2` si leader/manager MKCentral).
- [ ] OK [ ] KO

### CT-3.9 — Reconnexion d'un Admin : rôle conservé  📱🔥 `#177`
- **Prérequis** : C-Admin (`role = 1` en RTDB).
- **Étapes** : 1. Profil › **Déconnexion**. 2. Se reconnecter avec le même compte. 3. Console : relire `users/{teamId}/{id}.role`.
- **Attendu** : `role` reste **1** ; la pastille de rôle affichée est **Admin** (bleu) ; les actions Admin restent disponibles.
- [ ] OK [ ] KO

### CT-3.10 — Reconnexion en pleine war : `currentWar` conservé  📱🔥 `#177`
- **Prérequis** : un joueur engagé dans une **war en cours** (`users/.../currentWar` renseigné).
- **Étapes** : 1. Se déconnecter / reconnecter ce joueur (ou réinstaller l'app). 2. Regarder la war en cours.
- **Attendu** : le joueur est **toujours** dans la war en cours **et peut toujours saisir ses positions/éclairs** ; `currentWar` non effacé en RTDB ; `name` et `discordId` éventuellement rafraîchis.
- **Constat recette 20/12** : KO. Le joueur n'est plus dans la war en cours : son score reste affiché correctement mais on ne peut plus lui sélectionner de position.
- [ ] OK [ ] KO

### CT-3.11 — Login avec lecture `users/` en échec  📱🔥 `#177`
- **Prérequis** : possibilité de provoquer l'échec (règle RTDB temporairement refusant la lecture de `users/`, ou coupure réseau juste avant l'écriture).
- **Étapes** : 1. Tenter une connexion dans cette condition.
- **Attendu** : **aucun nœud** `users/...` écrit ni écrasé ; message d'erreur ou page ERREUR ; pas de crash.
- [ ] OK [ ] KO

### CT-3.12 — Login sans roster mkworld  📱🔥 `#178`
- **Prérequis** : C-SansRoster.
- **Étapes** : 1. Se connecter. 2. Console : chercher un nœud `users/null`.
- **Attendu** : **aucun** nœud `users/null` créé ; l'app ne plante pas ; Accueil atteignable.
- [ ] OK [ ] KO

### CT-3.13 — Joueur sans roster MKWorld : inscription refusée  📱🔥 `#166` `#178` `#186`
- **Prérequis** : **C-SansRoster**.
- **Étapes** : 1. Parcours de connexion Discord jusqu'à la recherche du joueur MKCentral. 2. Terminer l'inscription.
- **Attendu** : l'inscription **n'aboutit pas** et un message clair explique qu'un roster MKWorld est requis ; l'app n'est **pas utilisable** sans roster ; aucune écriture RTDB parasite.
- **Remarque** : Remplace les cas « Accueil / Démarrer / Rafraîchir sans roster » : cet état est inatteignable depuis l'app.
- [ ] OK [ ] KO

### CT-3.14 — Équipe non récupérée à l'inscription  📱🔥 `#124`
- **Prérequis** : provoquer l'échec de récupération de l'équipe MKCentral (mode avion au bon moment, ou compte sans équipe).
- **Étapes** : 1. Lancer l'inscription / synchro. 2. Console : surveiller `newAllies/null`.
- **Attendu** : aucune lecture ni écriture sur `newAllies/null` ; la synchro des alliés n'est **pas lancée** ; pas de crash.
- **Constat recette 20/12** : Non exécutable tant que CT-3.3 est KO : on reste bloqué sur la recherche du profil, aucune écriture n'a lieu.
- [ ] OK [ ] KO

### CT-3.15 — Tutoriel d'inscription inchangé  📱 `#204`
- **Étapes** : 1. Parcourir le tutoriel d'inscription.
- **Attendu** : animations toujours en boucle.
- [ ] OK [ ] KO

### CT-3.16 — Utilisateur multi-profils / appareil partagé  📱
- **Étapes** : 1. Se déconnecter, se connecter avec un autre compte Discord.
- **Attendu** : aucune donnée de l'ancien compte visible (CT-3.20).
- [ ] OK [ ] KO

### CT-3.17 — Token Discord expiré  📱🔥🎯🔧
- **Étapes** : 1. Laisser le token expirer (ou le révoquer côté Discord). 2. Lancer une synchro.
- **Attendu** : l'app ne plante pas ; message ou reconnexion proposée ; données locales conservées.
- **Outil requis** : Debug › **révoquer / invalider le token Discord** (à créer, cf. § 0.4).
- [ ] OK [ ] KO

### CT-3.18 — Appui sur le lien de retour Discord deux fois  📱🎯
- **Étapes** : 1. Rejouer un lien de retour Discord déjà utilisé.
- **Attendu** : erreur avec « Réessayer » (cf. CT-3.1), pas de double session.
- [ ] OK [ ] KO

### CT-3.19 — Déconnexion : données vidées  📱🧰 `#191`
- **Étapes** : 1. Régler des préférences (matrix, multi-roster, notifications, 24p) et avoir une war en cours. 2. Profil › **Déconnexion**. 3. Inspecter (App Inspection) DataStore, protos, Room.
- **Attendu** : préférences (token Discord compris), protos joueur/équipe/war en cours, tables Room **tous vides**.
- [ ] OK [ ] KO

### CT-3.20 — Reconnexion avec un autre compte  📱 `#191`
- **Étapes** : 1. Après CT-3.19, se connecter avec **un autre compte**.
- **Attendu** : réglages **par défaut** ; aucune war en cours héritée du précédent.
- **Prérequis** : **C-DiscordNonLié** ou second compte Discord (indisponible pour l'instant : cf. § 0.1).
- [ ] OK [ ] KO

### CT-3.21 — Retour depuis Signup : quitte l'app  📱 `#191`
- **Étapes** : 1. Se déconnecter depuis **chaque** point de déconnexion (Profil + l'autre point de l'app). 2. Sur l'écran de connexion, appuyer sur **retour**.
- **Attendu** : l'app **se ferme** (pas de retour vers des écrans authentifiés vides).
- [ ] OK [ ] KO

### CT-3.22 — Déconnexion : confirmation  📱🎯
- **Étapes** : 1. Appuyer sur « Déconnexion » : y a-t-il une confirmation ? 2. Confirmer.
- **Attendu** : retour à l'écran de connexion ; toutes les données locales effacées (cf. CT-3.19) ; **noter** l'absence éventuelle de confirmation (appui accidentel).
- **Constat recette 20/12** : OK mais on revient parfois sur la page d'erreur du parcours d'inscription (dernière page) après la déconnexion.
- [ ] OK [ ] KO

### CT-3.23 — Déconnexion pendant une war en cours  📱🔥🎯
- **Étapes** : 1. War en cours. 2. Se déconnecter. 3. Se reconnecter.
- **Attendu** : la war n'est pas détruite côté Firebase ; elle est de nouveau suivie après reconnexion (CT-3.10).
- [ ] OK [ ] KO

---

## 4. Synchronisation et cohérence des données

> **Périmètre** : Chaîne de synchro (multi-roster, matrice, rafraîchissement manuel), purges, lecture tolérante, transferts MKCentral et worker journalier. Les cas de données corrompues sont en annexe (candidats à l'automatisation).

### CT-4.1 — Multi-roster : toutes les wars présentes  📱 `#104` `#144`
- **Prérequis** : E-Multi, compte dont le roster n'est **pas** le dernier de la liste.
- **Étapes** : 1. Profil › **Rafraîchir les données**. 2. Aller sur **Accueil**, **Wars**, **Stats**, **Classements**.
- **Attendu** : les wars **du roster du joueur** sont présentes (pas de liste vide ou tronquée) ; les stats correspondent à l'historique attendu.
- [ ] OK [ ] KO

### CT-4.2 — Multi-roster : option « Multi-roster » activée  📱 `#104`
- **Prérequis** : CT-4.1.
- **Étapes** : 1. Activer **Multi-roster** (Profil). 2. Redémarrer l'app. 3. Consulter Wars / Stats.
- **Attendu** : les wars de **tous** les rosters sont présentes (pas seulement d'un seul).
- [ ] OK [ ] KO

### CT-4.3 — Dernier roster sans war  📱 `#104`
- **Prérequis** : E-Multi dont le dernier roster n'a **aucune** war.
- **Étapes** : 1. Rafraîchir.
- **Attendu** : la table n'est **pas** vidée : les wars des autres rosters restent.
- [ ] OK [ ] KO

### CT-4.4 — Purge unique : war supprimée côté Firebase  📱🔥 `#104` `#144`
- **Étapes** : 1. Console : supprimer une war (`wars/{rosterId}/{warId}`). 2. Rafraîchir dans l'app.
- **Attendu** : la war **disparaît** localement ; toutes les autres sont conservées.
- [ ] OK [ ] KO

### CT-4.5 — Mono-roster : non-régression  📱 `#104`
- **Prérequis** : E-Mono.
- **Étapes** : 1. Rafraîchir. 2. Comparer Accueil, Stats, liste Wars avec l'état initial.
- **Attendu** : identiques.
- [ ] OK [ ] KO

### CT-4.6 — Même résultat depuis les 4 points d'entrée  📱 `#144`
- **Étapes** : 1. Lancer une synchro depuis : (a) Profil › Rafraîchir, (b) inscription d'un nouveau compte, (c) mode matrice (Debug), (d) tâche de fond (forcer via Debug ou attendre). 2. Comparer à chaque fois : nombre de wars, saisons, alliés, date de dernière synchro.
- **Attendu** : résultats **identiques** ; les **saisons** sont aussi synchronisées depuis le Profil (ce n'était pas le cas avant) ; la date de dernière synchro est mise à jour.
- [ ] OK [ ] KO

### CT-4.7 — Progression affichée au rafraîchissement  📱 `#144`
- **Étapes** : 1. Lancer Profil › Rafraîchir et observer le dialogue.
- **Attendu** : le dialogue indique les **étapes successives** puis se ferme à la fin.
- [ ] OK [ ] KO

### CT-4.8 — Synchro coupée : wars, saisons, alliés conservés  📱 `#229` `#190`
- **Étapes** : 1. Noter nombre de wars / saisons / alliés. 2. Lancer Rafraîchir, **couper le réseau** en cours de route (ou mode avion avant). 3. Constater, puis rétablir le réseau.
- **Attendu** : message d'échec ; dialogue **fermé** ; wars, saisons, alliés **inchangés** (rien de vidé).
- [ ] OK [ ] KO

### CT-4.9 — Allié devenu membre : plus de doublon  📱🔥 `#229` `#226`
- **Étapes** : 1. Un allié de l'équipe rejoint le roster MKCentral (ou le faire côté données). 2. Rafraîchir **réseau OK**. 3. Rafraîchir en **mode avion** (échec).
- **Attendu** : 2. le joueur apparaît **Membre** (et non plus Allié) ; un allié ne peut **pas** être effacé autrement ; 3. un échec de lecture laisse les listes membres/alliés **intactes**.
- **Constat recette 20/12** : L'ancienne version (suppression d'un allié dans `newAllies`) n'avait pas de sens : un allié ne disparaît jamais, il devient Membre en rejoignant le roster.
- [ ] OK [ ] KO

### CT-4.10 — Alliés sans `currentWar` bien récupérés  📱🔥 `#226`
- **Prérequis** : alliés et users **sans** `currentWar` en RTDB (cas normal : champ omis).
- **Étapes** : 1. Rafraîchir. 2. **Profil › Équipe › Alliés** ; Annuaire / sélection des joueurs à la création de war.
- **Attendu** : **tous** les alliés/membres de `newAllies/{teamId}` et `users/{teamId}` sont listés (pas une liste quasi vide).
- [ ] OK [ ] KO

### CT-4.11 — Nœud user sans `id`  🔥 `#226` `#179`
- **Étapes** : 1. Console : créer sous `users/{teamId}` un nœud sans champ `id`. 2. Rafraîchir.
- **Attendu** : le nœud est **ignoré** sans crash ; les autres users sont chargés.
- [ ] OK [ ] KO

### CT-4.12 — Échec de synchro en mode matrice  📱 `#230`
- **Prérequis** : accès Debug ; joueur MKCentral **introuvable** (id invalide ou réseau coupé).
- **Étapes** : 1. Debug › activer le **mode matrice**.
- **Attendu** : **toast d'erreur** ; le mode matrice n'est **pas** activé (pas de toast « Matrice activée »).
- [ ] OK [ ] KO

### CT-4.13 — Mode matrice nominal  📱 `#230` `#144`
- **Étapes** : 1. Activer le mode matrice réseau OK. 2. Le désactiver.
- **Attendu** : activation avec toast « Matrice activée » ; synchro unique (pas de double récupération visible) ; sortie propre.
- [ ] OK [ ] KO

### CT-4.14 — Échec de rafraîchissement du Profil : message  📱 `#230` `#190`
- **Étapes** : 1. Mode avion. 2. Profil › Rafraîchir.
- **Attendu** : message « Échec de la synchronisation… » ; dialogue de chargement **fermé** ; wars locales **toujours là**.
- [ ] OK [ ] KO

### CT-4.15 — Rafraîchir les données : nominal  📱
- **Étapes** : 1. Appuyer sur « Rafraîchir les données ».
- **Attendu** : indicateur de progression, puis données à jour ; aucun doublon de wars ni d'alliés.
- [ ] OK [ ] KO

### CT-4.16 — Rafraîchir : double appui  📱🎯
- **Étapes** : 1. Appuyer plusieurs fois rapidement.
- **Attendu** : une seule synchro à la fois ; pas de crash ni de message d'erreur parasite.
- [ ] OK [ ] KO

### CT-4.17 — Rafraîchir : coupure réseau en cours  📱🎯
- **Étapes** : 1. Lancer le rafraîchissement, activer le mode avion aussitôt.
- **Attendu** : « Échec de la synchronisation, réessaie plus tard » ; données locales conservées (CT-4.8) ; la popup de synchro **se ferme** (pas de blocage indéfini).
- **Constat recette 20/12** : KO. On reste bloqué sur la popup de synchro jusqu'au retour du réseau.
- [ ] OK [ ] KO

### CT-4.18 — Transferts : rôles des membres conservés  📱🔥 `#163` `#202`
- **Étapes** : 1. Console : un Admin/Leader présent dans un roster mkworld, y compris un 2ᵉ roster. 2. Relancer la synchro (rafraîchir).
- **Attendu** : `users/{teamId}/{id}.role` inchangé ; plus de remise à 0.
- [ ] OK [ ] KO

### CT-4.19 — Synchro journalière (worker) : délai et exécution  🧰 `#203`
- **Étapes** : 1. Observer le worker (Logcat / WorkManager) à l'installation de nuit, puis de jour. 2. Laisser tourner une journée.
- **Attendu** : délai initial adapté (nuit / journée) ; la synchro journalière s'exécute et notifie si les notifications sont actives.
- [ ] OK [ ] KO

### CT-4.20 — Nœud `tags/` : tag de roster pour chaque roster de war  📱🔥 `#164`
- **Prérequis** : équipe avec ≥ 2 rosters mkworld ; une war contre un adversaire connu.
- **Étapes** : 1. Rafraîchir les données. 2. Console : ouvrir le nœud `tags/`.
- **Attendu** : `tags/` contient, pour chaque roster mkworld (hôte et adversaires de nos wars), une entrée `{tag du roster, id du roster}` ; aucune entrée indexée par id d'équipe ; mis à jour par la synchro sans action manuelle.
- [ ] OK [ ] KO

---

## 5. Notifications

> **Périmètre** : Permission, interrupteur, notification de synchro et ouverture depuis la notification.

### CT-5.1 — Permission de notification : accepter  📱 `#189`
- **Prérequis** : Android ≥ 13, permission notifications **non encore demandée** (réinstaller si besoin).
- **Étapes** : 1. Dérouler le tutoriel jusqu'à la demande de permission. 2. **Accepter**.
- **Attendu** : on arrive à l'étape **AUTH** (autorisation Discord), **jamais** sur « recherche du joueur » avant d'avoir autorisé Discord.
- [ ] OK [ ] KO

### CT-5.2 — Permission de notification : refuser  📱 `#189`
- **Prérequis** : idem CT-5.1 (réinstaller).
- **Étapes** : 1. Même parcours. 2. **Refuser**.
- **Attendu** : étape **AUTH** également ; le parcours reste possible sans notifications.
- [ ] OK [ ] KO

### CT-5.3 — Notifications : première demande (Android 13+)  📱 `#114`
- **Étapes** : 1. Appareil Android 13+, app neuve. 2. Onboarding (Signup) › activer les notifications.
- **Attendu** : dialogue système affiché ; le flag « déjà demandée » est posé.
- [ ] OK [ ] KO

### CT-5.4 — Notifications : refus définitif → popup réglages  📱 `#114`
- **Étapes** : 1. Refuser la permission jusqu'au refus définitif. 2. Réessayer depuis le **Profil**, puis depuis l'onboarding.
- **Attendu** : Profil : popup « ouvrir les réglages ». Signup : le cas « réglages » passe à l'étape suivante **sans popup** (point à confirmer).
- [ ] OK [ ] KO

### CT-5.5 — Notifications : Android ≤ 12 inchangé  📱 `#114`
- **Étapes** : 1. Appareil Android ≤ 12 : activer/désactiver depuis l'onboarding et le Profil.
- **Attendu** : comportement identique à avant.
- [ ] OK [ ] KO

### CT-5.6 — Interrupteur Notifications  📱
- **Étapes** : 1. Activer, désactiver, réactiver.
- **Attendu** : état de l'interrupteur fidèle au réglage réel du système ; cf. CT-5.3 à 17.3 pour les cas de permission.
- [ ] OK [ ] KO

### CT-5.7 — Notifications coupées depuis les réglages Android  📱🎯
- **Étapes** : 1. Désactiver la notification de l'app dans les réglages système. 2. Revenir dans l'app.
- **Attendu** : l'interrupteur reflète l'état réel (désactivé) au retour au premier plan.
- [ ] OK [ ] KO

### CT-5.8 — Ouverture depuis une notification  📱
- **Prérequis** : notifications activées, synchro de nuit déclenchée.
- **Étapes** : 1. Appuyer sur la notification « données à jour ».
- **Attendu** : l'app s'ouvre (ou revient au premier plan) sur l'Accueil.
- **Constat recette 20/12** : KO. L'app ne s'ouvre pas au clic sur la notification (rien ne se passe).
- [ ] OK [ ] KO

---

## 6. Accueil

> **Périmètre** : Carte de salutation, momentum, chiffres clés, bandeau de série, dernières wars, bannière « En direct » et réactivité.

### CT-6.1 — Joueur avec roster : war live affichée  📱 `#166` `#165`
- **Prérequis** : war en cours pour l'équipe.
- **Étapes** : 1. Ouvrir l'Accueil.
- **Attendu** : la bannière de **war en cours** s'affiche avec score et écart.
- [ ] OK [ ] KO

### CT-6.2 — Accueil réactif aux wars synchronisées  📱 `#200`
- **Prérequis** : A1 sur l'Accueil ; A2 pour valider une war (ou Console + synchro).
- **Étapes** : 1. Laisser A1 sur l'Accueil sans toucher. 2. Valider une war depuis A2. 3. Déclencher/attendre la synchro sur A1.
- **Attendu** : la war apparaît dans les **résultats récents** et les **stats** de l'Accueil **sans** changer d'écran ni de filtre.
- [ ] OK [ ] KO

### CT-6.3 — Filtres de l'Accueil inchangés  📱 `#200`
- **Étapes** : 1. Changer de saison. 2. Basculer Amicales / Officielles. 3. Revenir.
- **Attendu** : chaque changement met l'écran à jour immédiatement, **sans** double rafraîchissement visible ni clignotement.
- [ ] OK [ ] KO

### CT-6.4 — Position moyenne : jamais « 0 »  📱 `#160`
- **Prérequis** : joueur ayant couru des manches avec positions 1 puis 2 (jeu de test).
- **Étapes** : 1. Accueil : tuile « position moyenne ».
- **Attendu** : **1,5** (et non « 0 » ni plage « 4 - 5 »).
- [ ] OK [ ] KO

### CT-6.5 — Forme récente : moyenne décimale  📱 `#183`
- **Prérequis** : positions 3, 4, 4, 5, 4, 4, 3, 4, 4, 4 sur les 10 dernières courses (ou jeu équivalent).
- **Étapes** : 1. Accueil › **Forme récente**.
- **Attendu** : **3,9** (et non « 3 ») ; le delta de forme est cohérent avec les moyennes décimales.
- [ ] OK [ ] KO

### CT-6.6 — Cellule de war à jour (liste Accueil)  📱 `#201`
- **Prérequis** : A1 sur l'Accueil (résultats récents) ; A2.
- **Étapes** : 1. Depuis A2, ajouter une **pénalité** ou corriger une course d'une war récente. 2. Synchroniser A1.
- **Attendu** : la cellule de la war sur A1 affiche le **nouveau score et écart** sans quitter l'écran.
- [ ] OK [ ] KO

### CT-6.7 — Carte de salutation  📱
- **Étapes** : 1. Lire la carte. 2. Appuyer dessus.
- **Attendu** : « Salut, [prénom] », photo ou initiales, nom d'équipe ; ouvre le Profil.
- [ ] OK [ ] KO

### CT-6.8 — Bascule Moi / Équipe  📱 `#23`
- **Étapes** : 1. Alterner Moi / Équipe plusieurs fois.
- **Attendu** : changement instantané du Momentum, des chiffres clés (3ᵉ valeur : position moyenne vs % de courses gagnées), de la série et des 3 dernières wars.
- [ ] OK [ ] KO

### CT-6.9 — Momentum : fenêtre 5 / 10  📱 `#23`
- **Étapes** : 1. Alterner « 5 dernières » / « 10 dernières ».
- **Attendu** : le nombre de pastilles et la courbe suivent la fenêtre ; couleurs vert/blanc/rouge = victoire/nul/défaite.
- [ ] OK [ ] KO

### CT-6.10 — Momentum : moins de wars que la fenêtre  📱🎯
- **Prérequis** : 3 wars seulement sur la période.
- **Étapes** : 1. Choisir « 10 dernières ».
- **Attendu** : 3 pastilles, pas d'évolution trompeuse inventée, pas de crash sur la courbe (3 points).
- [ ] OK [ ] KO

### CT-6.11 — Momentum : une seule war  📱🎯
- **Étapes** : 1. Période ne contenant qu'une war.
- **Attendu** : courbe dégénérée sans crash ; indicateur d'évolution masqué ou neutre.
- [ ] OK [ ] KO

### CT-6.12 — Indicateur d'évolution : libellé de référence  📱 `#100`
- **Étapes** : 1. Saison sélectionnée : lire le libellé. 2. « Tout l'historique » : relire.
- **Attendu** : « vs moyenne de la saison » puis « vs moyenne globale » ; flèche ↗ verte à la hausse, ↘ rouge à la baisse.
- [ ] OK [ ] KO

### CT-6.13 — Chiffres clés  📱 `#23`
- **Étapes** : 1. Comparer winrate, score moyen et 3ᵉ valeur avec Stats (même période).
- **Attendu** : valeurs identiques à celles du pôle Stats pour la même saison.
- [ ] OK [ ] KO

### CT-6.14 — Bandeau de série : victoires et défaites  📱 `#23`
- **Étapes** : 1. Équipe sur série de victoires (≥ 2) : lire le bandeau. 2. Après une défaite : relire.
- **Attendu** : flamme verte « Série de N victoires » + record ; après une défaite, flamme rouge « Série de 1 défaite » ; un nul remet à zéro (bandeau masqué).
- [ ] OK [ ] KO

### CT-6.15 — Trois dernières wars : Moi vs Équipe  📱 `#23` `#98`
- **Étapes** : 1. Vue Équipe : noter les 3 wars. 2. Vue Moi : relire. 3. « Voir tout » dans chaque vue.
- **Attendu** : Moi = uniquement les wars jouées par soi ; message « Tu n'as participé à aucune war sur cette période » si aucune ; « Voir tout » : liste filtrée sur soi (Moi) ou complète (Équipe).
- [ ] OK [ ] KO

### CT-6.16 — Bannière « En direct » : reprise  📱 `#23`
- **Étapes** : 1. War en cours, quitter l'écran de war. 2. Appuyer sur la bannière.
- **Attendu** : retour à l'écran de suivi exactement où il était (courses, score, pénalités).
- [ ] OK [ ] KO

### CT-6.17 — Accueil sans aucune war  📱🎯
- **Prérequis** : équipe neuve ou saison sans war.
- **Étapes** : 1. Ouvrir l'Accueil dans les deux vues.
- **Attendu** : états vides lisibles, aucun « NaN », « 0 % » trompeur ni division par zéro ; pas de bandeau de série.
- [ ] OK [ ] KO

### CT-6.18 — Menu de saison de l'Accueil  📱 `#70`
- **Étapes** : 1. Changer de saison, puis « Tout l'historique ».
- **Attendu** : tout le tableau de bord se met à jour immédiatement (Momentum, chiffres, série, dernières wars).
- [ ] OK [ ] KO

### CT-6.19 — Accueil : nul comme résultat  📱🎯
- **Prérequis** : une war nulle (score exactement 492 / 492 en 12 courses).
- **Étapes** : 1. Observer pastille, bandeau, 3 dernières.
- **Attendu** : pastille blanche ; la série en cours repart à 0 ; « Invaincu depuis » (Stats) continue.
- [ ] OK [ ] KO

### CT-6.20 — Accueil réactif à la fin d'une war locale  📱
- **Étapes** : 1. Valider une war, retourner à l'Accueil sans relancer l'app.
- **Attendu** : bannière disparue, dernière war en tête des 3 dernières, chiffres recalculés.
- [ ] OK [ ] KO

---

## 7. Wars : historique, détails, tournoi et période

> **Périmètre** : Liste des wars terminées, détails de war et de course, fiche tournoi, « Voir par période ».

### CT-7.1 — Cellule de war à jour (liste Wars)  📱 `#201`
- **Prérequis** : A1 sur **Wars**, A2.
- **Étapes** : mêmes manipulations que CT-6.6.
- **Attendu** : score, écart, circuits gagnés, badge tournoi se mettent à jour **en place**.
- [ ] OK [ ] KO

### CT-7.2 — Rendu inchangé des cellules  📱 `#201`
- **Étapes** : 1. Parcourir plusieurs wars (amicale, officielle, tournoi, 24p).
- **Attendu** : roster hôte, adversaires, date, badge tournoi corrects.
- [ ] OK [ ] KO

### CT-7.3 — Pôle Wars : dernière war visible  📱 `#161`
- **Étapes** : 1. Onglet Wars, défiler tout en bas.
- **Attendu** : la dernière war est entièrement visible et cliquable au-dessus de la barre de navigation ; même rendu que les autres pôles.
- [ ] OK [ ] KO

### CT-7.4 — Titre et compteur  📱 `#24`
- **Étapes** : 1. Ouvrir Wars. 2. Changer de saison puis de filtre résultat.
- **Attendu** : le titre indique le nombre total de wars et s'ajuste à la saison et aux filtres.
- [ ] OK [ ] KO

### CT-7.5 — Filtres de résultat  📱 `#24`
- **Étapes** : 1. Tous → Victoires → Nuls → Défaites.
- **Attendu** : la liste ne montre que les wars du résultat choisi ; « Nuls » peut être vide (état vide propre).
- [ ] OK [ ] KO

### CT-7.6 — Regroupement par mois et tri  📱🎯
- **Prérequis** : wars sur plusieurs mois, dont une à cheval sur un changement d'année.
- **Étapes** : 1. Parcourir la liste.
- **Attendu** : sections par mois, de la plus récente à la plus ancienne, y compris sur décembre → janvier ; wars 12p et 24p mêlées.
- [ ] OK [ ] KO

### CT-7.7 — Bouton « + » masqué en cours de war  📱 `#24`
- **Étapes** : 1. Avec une war en cours, ouvrir Wars.
- **Attendu** : pas de « + » ; il revient après validation ou annulation. L'historique ne montre pas la war en cours.
- [ ] OK [ ] KO

### CT-7.8 — Logo de tournoi dans la liste  📱 `#103`
- **Étapes** : 1. Repérer une war officielle et une amicale.
- **Attendu** : logo du tournoi à côté de la date pour l'officielle seulement.
- [ ] OK [ ] KO

### CT-7.9 — Filtre Officiels / Amicaux  📱 `#103`
- **Étapes** : 1. Amicaux seul. 2. Officiels seul. 3. Les deux.
- **Attendu** : le compteur et la liste suivent ; les wars antérieures à la fonctionnalité sont amicales.
- [ ] OK [ ] KO

### CT-7.10 — Détail de war : carte de score  📱 `#24` `#48`
- **Étapes** : 1. Ouvrir une war avec pénalités et éclairs.
- **Attendu** : équipes, différence centrale (verte si victoire, rouge sinon), pénalités de chaque camp, total d'éclairs ; scores nets (pénalités déduites).
- [ ] OK [ ] KO

### CT-7.11 — Détail de war : classement des joueurs  📱 `#48`
- **Étapes** : 1. Lire la liste des joueurs. 2. Comparer avec la somme des points des courses.
- **Attendu** : tri du meilleur au moins bon ; égalités gérées sans clignotement ; éclairs affichés si > 0.
- [ ] OK [ ] KO

### CT-7.12 — Détail de war : joueur remplacé  📱🎯
- **Étapes** : 1. Ouvrir une war avec remplacement.
- **Attendu** : les deux joueurs (sortant et entrant) apparaissent avec leurs points respectifs et **leur nombre de courses entre parenthèses** ; total équipe cohérent.
- **Constat recette 20/12** : KO. Le nombre de courses des deux joueurs n'apparaît pas entre parenthèses.
- [ ] OK [ ] KO

### CT-7.13 — Détail de war 12p : boutons  📱 `#24` `#48`
- **Étapes** : 1. War 12p : repérer « Générer le Tab (PDF) » et « Voir l'adversaire ».
- **Attendu** : les deux boutons sont présents.
- [ ] OK [ ] KO

### CT-7.14 — Détail de war : liste des courses  📱 `#48`
- **Étapes** : 1. Compter les courses. 2. Ouvrir plusieurs courses.
- **Attendu** : autant de tuiles que de courses jouées, dans l'ordre ; chacune s'ouvre.
- [ ] OK [ ] KO

### CT-7.15 — Détail de course : contenu  📱 `#24` `#47`
- **Étapes** : 1. Ouvrir une course.
- **Attendu** : circuit (image, nom, tag en italique), score et écart de la course, position et éclairs de chaque joueur.
- [ ] OK [ ] KO

### CT-7.16 — Détail de course : « Éditer » selon l'état  📱🎯 `#47`
- **Étapes** : 1. Course d'une war **non validée** (via war en cours). 2. Course d'une war **validée** (via historique).
- **Attendu** : bouton « Éditer la course » présent en 1, absent en 2.
- [ ] OK [ ] KO

### CT-7.17 — Fiche tournoi : contenu  📱 `#152`
- **Étapes** : 1. War officielle › toucher le logo sur la carte de score.
- **Attendu** : logo, nom de saison, dates, organisateur, mode, bouton « Voir sur MKCentral » (ouvre le navigateur), description et règlement avec titres, listes, liens cliquables.
- [ ] OK [ ] KO

### CT-7.18 — Fiche tournoi : traduction automatique  📱🎯 `#152`
- **Prérequis** : téléphone en FR, Wi-Fi, module de langue non téléchargé.
- **Étapes** : 1. Ouvrir la fiche. 2. Attendre. 3. Appuyer sur « Voir l'original » / « Voir la traduction ».
- **Attendu** : anglais d'abord, puis traduction avec mention ; la bascule fonctionne ; hors Wi-Fi sans module, anglais conservé sans erreur.
- [ ] OK [ ] KO

### CT-7.19 — Fiche tournoi : règlement identique à la description  📱🎯 `#152`
- **Étapes** : 1. Ouvrir un tournoi dont règlement = description.
- **Attendu** : le bloc « Règlement » n'apparaît pas (pas de doublon).
- [ ] OK [ ] KO

### CT-7.20 — Fiche tournoi : infos jamais récupérées  📱🎯 `#152`
- **Prérequis** : installation neuve, hors-ligne, puis ouvrir la fiche d'une war officielle (importée).
- **Attendu** : message indiquant que les informations n'ont pas pu être récupérées, sans crash.
- [ ] OK [ ] KO

### CT-7.21 — Voir par période : onglets Wars et Joueurs  📱 `#80`
- **Étapes** : 1. Voir par période (saison en cours par défaut). 2. Basculer Wars / Joueurs.
- **Attendu** : Wars : liste de la plage ; Joueurs : classement avec wars jouées, taux de participation, score moyen, éclairs.
- [ ] OK [ ] KO

### CT-7.22 — Période : plage d'un seul jour et minuit  📱🎯 `#80`
- **Prérequis** : war lancée à 23 h 50 et validée à 00 h 10 ; choisir cette date en « Du » = « Au ».
- **Attendu** : la war est comptée selon sa date de création, une seule fois, pas de décalage lié au fuseau (cf. CT-7.25 à 6.6).
- [ ] OK [ ] KO

### CT-7.23 — Période sans war  📱🎯 `#80`
- **Étapes** : 1. Choisir une plage vide.
- **Attendu** : onglets vides avec message ; pas de division par zéro dans le taux de participation.
- [ ] OK [ ] KO

### CT-7.24 — Période : taux de participation  📱 `#78` `#80`
- **Étapes** : 1. Plage avec N wars ; joueur ayant joué k wars.
- **Attendu** : k / N affiché pour chaque joueur ; tri cohérent. Noter le traitement d'un joueur remplacé en cours de war.
- **Remarque** : L'exactitude des taux de participation se vérifie dans le pôle « Exactitude des statistiques ».
- [ ] OK [ ] KO

### CT-7.25 — Période : même jour « Du » = « Au »  📱 `#199`
- **Prérequis** : des wars créées le jour J à 00 h 30, 01 h 30, midi, 23 h 30 (heure locale) ; saison ou fuseau Paris.
- **Étapes** : 1. Wars › **Période**. 2. « Du J » et « Au J ».
- **Attendu** : **toutes** les wars du jour J sont listées, y compris 0 h–2 h et 22 h–minuit.
- [ ] OK [ ] KO

### CT-7.26 — Période : war du lendemain exclue  📱 `#199`
- **Prérequis** : une war créée le J+1 à 00 h 30.
- **Étapes** : 1. « Au J ».
- **Attendu** : la war du J+1 **n'apparaît pas**.
- [ ] OK [ ] KO

### CT-7.27 — Période : dates affichées cohérentes (avec et sans saison)  📱 `#199`
- **Étapes** : 1. Ouvrir Période : les bornes sont celles de la **saison en cours**. 2. Ouvrir le sélecteur : la date présélectionnée correspond. 3. Choisir 15/03 : le champ affiche 15/03 et le picker rouvert présélectionne 15/03. 4. Sur une équipe **sans saison**, ouvrir Période.
- **Attendu** : jamais de décalage d'un jour entre champ, picker et résultat. **Sans saison**, la plage par défaut couvre **tout l'historique** (du jour de la 1ʳᵉ war au jour en cours), pas « aujourd'hui → aujourd'hui ».
- **Constat recette 20/12** : KO. Sans saison, les dates de début et de fin sont identiques (jour en cours) : il faut sélectionner à la main tout l'historique.
- [ ] OK [ ] KO

### CT-7.28 — Période : bornes inversées  📱 `#199`
- **Étapes** : 1. Choisir « Du » postérieur à « Au ».
- **Attendu** : plage valide (comportement conservé : bornes permutées), résultats cohérents, pas de crash.
- [ ] OK [ ] KO

### CT-7.29 — Debug : migration rétroactive des wars officielles  📱🔥 `#156`
- **Prérequis** : build debug ; wars amicales créées aux dates du calendrier des tournois (heure de Paris).
- **Étapes** : 1. Menu Debug › « Migrer les wars officielles ». 2. Relancer la synchro, ouvrir la liste des wars. 3. Relancer l'outil une seconde fois.
- **Attendu** : les wars aux dates du calendrier reçoivent leur tournoi (logo dans la liste, filtre Officiels) ; les autres restent amicales ; récap affiché ; seconde exécution sans effet.
- [ ] OK [ ] KO

---

## 8. Création d'une war

> **Périmètre** : Assistant en trois étapes (adversaire, joueurs, récapitulatif), droits, tournoi et garde-fous.

### CT-8.1 — Rosters résolus sans réseau  📱 `#186`
- **Prérequis** : annuaire des équipes déjà synchronisé.
- **Étapes** : 1. **Mode avion**. 2. Wars › Nouvelle war › choisir un adversaire.
- **Attendu** : les **rosters** de l'adversaire s'affichent quand même ; aucun appel réseau au clic ni message d'erreur.
- [ ] OK [ ] KO

### CT-8.2 — Démarrer une war hors-ligne  📱🔥 `#186` `#253`
- **Étapes** : 1. Mode avion. 2. Compléter la création et appuyer sur **Démarrer la war**. 3. Rétablir le réseau, recommencer en appuyant **plusieurs fois** sur Démarrer.
- **Attendu** : hors-ligne : la création n'est pas possible (pas de war en local seul) → au bout de ~5 s, toast « vérifie ta connexion et réessaie » et aucune war partielle ; avec réseau : **une seule** war créée, le bouton est **désactivé** le temps de la création, puis réactivé après un refus.
- **Constat recette 20/12** : KO. Hors-ligne, il ne se passe rien. Avec réseau, des clics successifs sur Démarrer provoquent des comportements étranges. Suggestion : bloquer le bouton le temps de la requête.
- [ ] OK [ ] KO

### CT-8.3 — Démarrer sans équipe en base  📱🔧 `#186`
- **Prérequis** : équipe absente du DataStore (état après échec de synchro / données vidées en Debug).
- **Étapes** : 1. Même tentative.
- **Attendu** : message d'erreur explicite, pas de war créée ni de crash.
- **Outil requis** : Debug › **vider le DataStore** (à créer, cf. § 0.4).
- [ ] OK [ ] KO

### CT-8.4 — Étape Joueurs rafraîchie  📱 `#186`
- **Étapes** : 1. À l'étape Joueurs, depuis A2 modifier un utilisateur (rôle, current war) ou lancer une synchro.
- **Attendu** : la liste des joueurs se met à jour sans repasser par l'étape précédente.
- [ ] OK [ ] KO

### CT-8.5 — Parcours nominal  📱 `#186` `#42` `#91`
- **Étapes** : 1. Adversaire → Joueurs → Récapitulatif → Démarrer.
- **Attendu** : war créée, visible en direct sur A1 et A2.
- **Constat recette 20/12** : OK mais léger glitch à la transition vers la war en cours : l'écran précédent revient à l'étape 1 avant de disparaître.
- [ ] OK [ ] KO

### CT-8.6 — Barre d'étapes  📱 `#42`
- **Étapes** : 1. Parcourir l'assistant.
- **Attendu** : « 1 · Adversaire → 2 · Joueurs → 3 · Récap » ; étape courante mise en évidence.
- [ ] OK [ ] KO

### CT-8.7 — Recherche d'adversaire : nom, tag, roster  📱 `#42`
- **Étapes** : 1. Chercher par nom d'équipe. 2. Par tag. 3. Par nom de roster. 4. Texte sans correspondance.
- **Attendu** : résultats pertinents dans chaque cas ; liste vide propre sinon ; insensible à la casse et aux accents.
- [ ] OK [ ] KO

### CT-8.8 — Adversaire multi-roster : sélecteur  📱 `#42`
- **Étapes** : 1. Choisir une équipe à plusieurs rosters. 2. Choisir un roster. 3. Rouvrir et en choisir un autre.
- **Attendu** : le sélecteur s'ouvre sous le nom ; le roster retenu est celui sur lequel on a tapé ; passage à l'étape 2. **Au retour sur la sélection d'équipe**, la liste reste filtrée selon le texte de la barre de recherche.
- **Constat recette 20/12** : KO. Au retour, la barre de recherche est remplie mais la liste n'est pas filtrée (liste entière).
- [ ] OK [ ] KO

### CT-8.9 — Adversaire mono-roster : passage automatique  📱
- **Étapes** : 1. Choisir une équipe à un seul roster.
- **Attendu** : passage direct à l'étape Joueurs (cf. CT-8.2 hors-ligne).
- [ ] OK [ ] KO

### CT-8.10 — Sélection de joueurs : exactement 6  📱🎯 `#42`
- **Étapes** : 1. Sélectionner 1 à 5 joueurs. 2. Essayer d'en sélectionner un 7ᵉ. 3. En retirer un.
- **Attendu** : compteur « n / 6 » ; passage automatique à 6 ; impossible d'en avoir 7 ; retirer un joueur ramène à l'étape (cf. note « Bon à savoir »).
- [ ] OK [ ] KO

### CT-8.11 — Sélection : alliés disponibles  📱
- **Étapes** : 1. Équipe avec alliés : parcourir la liste.
- **Attendu** : membres du roster et alliés sont sélectionnables ; un allié compte comme un joueur normal.
- [ ] OK [ ] KO

### CT-8.12 — Sélection : multi-roster activé  📱🎯
- **Prérequis** : **E-Multi**, option Multi-roster activée puis désactivée.
- **Étapes** : 1. Ouvrir l'étape Joueurs dans chaque cas.
- **Attendu** : liste de joueurs cohérente avec le réglage (roster seul vs équipe entière) ; pas de doublon d'un joueur présent dans deux rosters.
- [ ] OK [ ] KO

### CT-8.13 — Retour arrière : remise à zéro  📱🎯
- **Étapes** : 1. Choisir adversaire, 6 joueurs, tournoi, puis reculer étape par étape jusqu'au début.
- **Attendu** : depuis le récap, le tournoi est effacé ; à l'étape Joueurs, la sélection est vidée ; tout au début, adversaire et composition sont effacés.
- [ ] OK [ ] KO

### CT-8.14 — Récap : tournoi par défaut et choix  📱 `#103`
- **Étapes** : 1. Lire le récap. 2. Choisir chacun des 4 tournois, puis « Aucun (amical) ».
- **Attendu** : « Aucun (amical) » par défaut ; le choix est mis en évidence avec logo ; le récap affiche adversaire et composition fidèles.
- [ ] OK [ ] KO

### CT-8.15 — Tournoi : choix conservé à la validation  📱🎯 `#103`
- **Étapes** : 1. Créer une war avec un tournoi, jouer, valider. 2. Vérifier liste, détail, filtres Officiels / Amicaux.
- **Attendu** : la war est officielle partout, avec le bon logo ; choix non modifiable après coup.
- [ ] OK [ ] KO

### CT-8.16 — Double appui sur « Démarrer la war »  📱🎯 `#253`
- **Étapes** : 1. Appuyer très vite deux fois.
- **Attendu** : une **seule** war créée ; le bouton est **désactivé** pendant la création ; pas de comportement erratique.
- **Constat recette 20/12** : Cf. CT-8.2 : des clics successifs provoquent des comportements étranges.
- [ ] OK [ ] KO

### CT-8.17 — Création : droits selon le rôle  📱🎯
- **Étapes** : 1. En **C-Membre** : ouvrir Wars. 2. En **C-Admin** et **C-Leader**.
- **Attendu** : bouton « + » **masqué pour un Membre** ; visible pour Admin et Leader.
- **Constat recette 20/12** : KO. Le « + » est affiché pour un Membre : ne pas l'afficher.
- [ ] OK [ ] KO

### CT-8.18 — Une war déjà en cours : création impossible  📱🎯 `#253`
- **Étapes** : 1. A2 a démarré une war. 2. Sur A1 (synchronisé), ouvrir Wars.
- **Attendu** : A1 ne propose pas de créer une seconde war ; le « + » est masqué. En état **non synchronisé**, la création vérifie qu'il n'existe pas de war en cours et **ne l'écrase pas** : toast « une war est déjà en cours », qu'elle soit enregistrée sur l'appareil ou présente sur Firebase (`currentWars/{rosterId}`).
- **Constat recette 20/12** : KO. Créée hors synchro avec une war en cours, la nouvelle war écrase l'existante : vérifier l'absence de war en cours avant toute création.
- [ ] OK [ ] KO

### CT-8.19 — Interruption pendant la création  📱🎯
- **Étapes** : 1. À l'étape Joueurs, tuer l'app. 2. Relancer.
- **Attendu** : aucune war fantôme créée ; l'assistant repart de zéro.
- [ ] OK [ ] KO

### CT-8.20 — Même adversaire plusieurs fois le même jour  📱🎯
- **Étapes** : 1. Deux wars contre la même équipe le même jour.
- **Attendu** : deux wars distinctes, ordre stable, confrontations = 2.
- [ ] OK [ ] KO

### CT-8.21 — Adversaire = notre propre équipe ou un de nos rosters  📱🎯
- **Étapes** : 1. Tenter de choisir comme adversaire notre équipe ou un autre de nos rosters (scrim interne).
- **Attendu** : **équipe mono-roster** : notre équipe n'apparaît pas dans la liste des adversaires ; **équipe multi-roster** : l'équipe apparaît, mais notre propre roster n'est **pas sélectionnable**.
- **Constat recette 20/12** : KO. La création d'une war contre soi-même se passe normalement.
- [ ] OK [ ] KO

### CT-8.22 — Nombre de joueurs insuffisant pour démarrer  📱🎯
- **Étapes** : 1. Équipe avec moins de 6 joueurs disponibles (membres + alliés).
- **Attendu** : impossible de valider l'étape Joueurs ; **message explicite** ; l'app n'est pas bloquée.
- **Constat recette 20/12** : KO. On ne peut pas créer la war et l'app n'est pas bloquée, mais aucun message n'avertit l'utilisateur.
- [ ] OK [ ] KO

---

## 9. War en cours : suivi, annulation et reprise

> **Périmètre** : Synchro temps réel, carte de score, grille des courses, annulation, reprise après réinstallation et droits du créateur. Une seule personne (le créateur) édite une war.

### CT-9.1 — Fin de war propagée  📱 `#227` `#165`
- **Prérequis** : A1 et A2 affichent la war en cours (Accueil + War en cours).
- **Étapes** : 1. Sur A2, **valider** (ou **annuler**) la war.
- **Attendu** : sur A1 la war live **disparaît** de l'Accueil et de « War en cours » **sans relancer l'app**.
- [ ] OK [ ] KO

### CT-9.2 — Apparition et mise à jour en direct  📱 `#165`
- **Étapes** : 1. A1 sur l'Accueil (pas de war). 2. A2 crée une war. 3. A2 ajoute une course, une pénalité.
- **Attendu** : A1 voit apparaître la war, puis les mises à jour, dans l'Accueil (bannière) et l'écran « War en cours ». La liste des wars n'affiche **que** les wars terminées.
- [ ] OK [ ] KO

### CT-9.3 — Écoute limitée à la war de l'équipe  📱🔥🧰 `#165`
- **Prérequis** : outil de monitoring réseau/Firebase (onglet Usage de la console) ou logs.
- **Étapes** : 1. A1 sur l'Accueil. 2. Modifier un nœud **d'une autre équipe** (ex. `currentWars/<autre>`).
- **Attendu** : aucune réémission côté A1 (pas de recalcul ni de trafic proportionnel à la base entière).
- [ ] OK [ ] KO

### CT-9.4 — War live malformée  🔥 `#227`
- **Étapes** : 1. Corrompre le nœud `currentWars/{rosterId}` (champ clé absent). 2. Observer A1.
- **Attendu** : **pas de crash** ; erreur journalisée (Crashlytics/log). Une simple **suppression** du nœud ne génère **pas** de log « malformée ».
- [ ] OK [ ] KO

### CT-9.5 — Carte de score en cours  📱 `#24` `#43`
- **Étapes** : 1. Lire la carte avec 0 puis plusieurs courses.
- **Attendu** : à 0 course, écart 0 sans valeur absurde ; ensuite écart, pénalités, éclairs et courses restantes à jour.
- [ ] OK [ ] KO

### CT-9.6 — Grille des courses jouées  📱 `#43`
- **Étapes** : 1. Parcourir la grille, ouvrir une tuile.
- **Attendu** : circuit, score, éclairs par tuile ; ouvre le détail ; hauteur homogène.
- [ ] OK [ ] KO

### CT-9.7 — Annuler la war : confirmation et refus  📱 `#24` `#45`
- **Étapes** : 1. Plus d'actions › Annuler la war › refuser. 2. Recommencer et confirmer.
- **Attendu** : refus = rien ne change ; confirmation = war et courses supprimées (Firebase compris), retour à l'Accueil.
- [ ] OK [ ] KO

### CT-9.8 — Reprise après réinstallation (créateur)  📱🔥
- **Étapes** : 1. Créer une war, désinstaller/réinstaller, se reconnecter avec le même compte.
- **Attendu** : droits d'édition retrouvés, saisie reprenable (cf. CT-3.10).
- [ ] OK [ ] KO

### CT-9.9 — Non-créateur : consultation seule  📱🎯
- **Étapes** : 1. Sur A2 avec un autre compte de l'équipe, ouvrir la war en cours.
- **Attendu** : suivi en direct ; **seul le créateur** de la war a accès aux actions d'écriture (saisie, pénalité, remplacement, annulation, validation) ; les autres ne les voient pas.
- **Constat recette 20/12** : KO. N'importe qui a accès aux actions d'écriture.
- [ ] OK [ ] KO

---

## 10. Pénalités et remplacements

> **Périmètre** : Saisie, annulation et cumul des pénalités ; remplacement de joueurs en cours de war.

### CT-10.1 — Pénalité validée toujours écrite  📱🔥 `#185`
- **Étapes** : 1. War en cours › Plus d'actions › Pénalités. 2. Choisir −15 sur l'hôte, **Valider**. 3. Répéter **10 fois** en enchaînant vite (avec −10/−20, hôte/adversaire).
- **Attendu** : l'écran se ferme **après** l'écriture ; la pénalité figure **à chaque essai** dans la war en cours (UI + RTDB `currentWars`) ; jamais perdue.
- [ ] OK [ ] KO

### CT-10.2 — Annuler une pénalité  📱 `#185`
- **Étapes** : 1. Ouvrir Pénalités, saisir un montant, appuyer sur **Annuler**.
- **Attendu** : retour **immédiat** ; rien écrit.
- [ ] OK [ ] KO

### CT-10.3 — Pénalité puis course : une seule déduction  📱 `#182`
- **Étapes** : 1. War 12p. 2. Pénalité −15 sur l'hôte. 3. Saisir une course (ex. 1ʳᵉ position : 15 pts).
- **Attendu** : score hôte affiché = somme des points − **15** (jamais −30) ; `WarScore.score` en RTDB = **somme brute** des positions.
- [ ] OK [ ] KO

### CT-10.4 — Pénalité adversaire  📱 `#182`
- **Étapes** : 1. Pénalité −10 sur l'adversaire. 2. Saisir une course.
- **Attendu** : score adverse net correct ; écart cohérent.
- [ ] OK [ ] KO

### CT-10.5 — Pénalités : montants et cibles  📱 `#45`
- **Étapes** : 1. Plus d'actions › Pénalités : −10 à nous, −15 à l'adversaire, −20 à nous.
- **Attendu** : chaque pénalité déduite une seule fois du bon camp ; affichage des pénalités sur la carte.
- [ ] OK [ ] KO

### CT-10.6 — Pénalité avant la première course  📱🎯
- **Étapes** : 1. Appliquer une pénalité sans aucune course.
- **Attendu** : acceptée, score négatif affiché sans crash ; reste cohérente après les courses.
- [ ] OK [ ] KO

### CT-10.7 — Pénalités cumulées jusqu'à un score négatif  📱🎯
- **Étapes** : 1. Appliquer plusieurs pénalités au même camp (−20 × 3).
- **Attendu** : score affiché cohérent (peut être négatif), pas de plancher inattendu ; stat « points perdus en pénalités » = 60.
- [ ] OK [ ] KO

### CT-10.8 — Pénalité qui fait basculer le résultat  📱🎯
- **Étapes** : 1. Arriver à un score proche de 492 ; appliquer une pénalité qui fait passer sous le seuil. 2. Valider.
- **Attendu** : le résultat (victoire/nul/défaite) tient compte de la pénalité (« score final pénalités comprises »).
- [ ] OK [ ] KO

### CT-10.9 — Remplacement toujours fonctionnel  📱 `#185`
- **Étapes** : 1. Plus d'actions › Remplacement : valider.
- **Attendu** : retour après écriture ; joueur remplacé en effet.
- [ ] OK [ ] KO

### CT-10.10 — Remplacement : choix des joueurs  📱 `#45`
- **Étapes** : 1. Plus d'actions › Remplacement : sélectionner sortant et entrant. 2. Valider.
- **Attendu** : l'entrant prend la place du sortant pour les **courses suivantes** ; les courses passées gardent le sortant.
- [ ] OK [ ] KO

### CT-10.11 — Remplacement : sans banc  📱🎯
- **Prérequis** : équipe de **6 joueurs actifs** exactement (aucun remplaçant disponible).
- **Étapes** : 1. Ouvrir l'onglet Remplacement.
- **Attendu** : message clair ou validation désactivée ; pas de crash.
- [ ] OK [ ] KO

### CT-10.12 — Remplacement : double remplacement du même poste  📱🎯
- **Étapes** : 1. Remplacer A par B. 2. Remplacer B par C. 3. Saisir une course et valider la war.
- **Attendu** : trois joueurs avec leurs courses respectives dans le détail ; stats par joueur justes (A et B exclus des stats « war entière »).
- [ ] OK [ ] KO

### CT-10.13 — Remplacement après la dernière course : bloqué  📱🎯
- **Étapes** : 1. Après 12 courses, tenter un remplacement.
- **Attendu** : le remplacement est **indisponible** après la 12ᵉ course (action inutile) ; aucun joueur « fantôme » sans course dans les stats.
- **Constat recette 20/12** : KO. L'action est techniquement possible mais sans effet : il serait plus propre de la bloquer.
- [ ] OK [ ] KO

---

## 11. Saisie et édition d'une course

> **Périmètre** : Choix du circuit, positions, éclairs (max 3 par circuit), résumé, confirmation, édition après coup et navigation de retour.

### CT-11.1 — Choix du circuit : recherche  📱 `#44`
- **Étapes** : 1. Course suivante › taper un nom partiel, un tag (`rDKP`), un texte absurde. 2. Effacer.
- **Attendu** : filtrage par nom et par tag ; liste complète (48 circuits) quand le champ est vide ; message si rien trouvé.
- **Constat recette 20/12** : KO. Aucun message lorsque la recherche ne donne rien.
- [ ] OK [ ] KO

### CT-11.2 — Choix du circuit : affichage  📱 `#44`
- **Étapes** : 1. Parcourir la grille.
- **Attendu** : image, nom, tag en italique sous le nom ; aucune image cassée.
- [ ] OK [ ] KO

### CT-11.3 — Positions : verrouillage des places prises  📱 `#44`
- **Étapes** : 1. Attribuer la place 1 au 1ᵉʳ joueur. 2. Observer les places pour le joueur suivant.
- **Attendu** : place 1 verrouillée ; les autres disponibles (1 à 12).
- [ ] OK [ ] KO

### CT-11.4 — Positions : retour = annulation de la dernière  📱🎯 `#169`
- **Étapes** : 1. Saisir 3 positions. 2. Retour (téléphone), puis ← de l'en-tête, répétés.
- **Attendu** : chaque retour annule la dernière position et la rend libre ; à zéro position, le retour va à l'étape Circuit.
- [ ] OK [ ] KO

### CT-11.5 — Résumé : score de la course  📱 `#44`
- **Étapes** : 1. Saisir des positions connues (ex. 1, 2, 3, 4, 5, 6).
- **Attendu** : score = 15+12+10+9+8+7 = 61 ; écart = 61 − (82 − 61) = +40.
- [ ] OK [ ] KO

### CT-11.6 — Résumé : éclairs + / −  📱🎯 `#44`
- **Étapes** : 1. Ajouter plusieurs éclairs à un joueur. 2. Les retirer jusqu'à 0 et appuyer encore sur « − ».
- **Attendu** : plancher à 0 (cf. CT-11.13) ; pastille d'éclair cohérente ; la valeur est celle écrite à la confirmation.
- [ ] OK [ ] KO

### CT-11.7 — Confirmation : double appui  📱🎯
- **Étapes** : 1. Appuyer très vite deux fois sur « Confirmer ».
- **Attendu** : une seule course enregistrée ; le nombre de courses restantes ne diminue que de 1.
- [ ] OK [ ] KO

### CT-11.8 — Nombre de courses restantes  📱
- **Étapes** : 1. Enregistrer des courses une à une, observer le compteur de la carte de score.
- **Attendu** : 12 → 11 → … → 0 ; à 0, « Course suivante » devient « Valider la war ».
- [ ] OK [ ] KO

### CT-11.9 — Même circuit deux fois (repick)  📱🎯
- **Étapes** : 1. Choisir un circuit déjà joué dans la war.
- **Attendu** : accepté (aucun blocage) ; les stats comptent deux occurrences. Selon les règles de la communauté, un **repick** est sanctionné de **20 points** de pénalité pour l'équipe qui a voté le circuit : la pénalité se saisit manuellement (CT-10.5).
- [ ] OK [ ] KO

### CT-11.10 — 13ᵉ course impossible  📱🎯
- **Étapes** : 1. Après 12 courses, tenter de rouvrir « Course suivante ».
- **Attendu** : bouton remplacé par la validation ; aucune 13ᵉ course saisissable.
- [ ] OK [ ] KO

### CT-11.11 — Process tué pendant la saisie  📱🎯
- **Étapes** : 1. À mi-saisie, tuer l'app, relancer, reprendre via « En direct ».
- **Attendu** : les courses déjà **confirmées** sont intactes ; la course en cours de saisie est perdue sans corrompre la war.
- [ ] OK [ ] KO

### CT-11.12 — Saisie hors-ligne  📱🎯
- **Étapes** : 1. Mode avion. 2. Confirmer une course. 3. Rétablir le réseau.
- **Attendu** : la course est visible localement ; elle part sur Firebase au retour du réseau (vérifier sur A2 / console) sans doublon.
- [ ] OK [ ] KO

### CT-11.13 — Éclairs : plancher à 0  📱 `#175`
- **Étapes** : 1. Saisir une course. 2. Appuyer sur **−** pour un joueur à 0 éclair, plusieurs fois.
- **Attendu** : le compteur reste à **0** ; le maximum de 3 éclairs par circuit est respecté.
- [ ] OK [ ] KO

### CT-11.14 — Éclairs ramenés à 0 : aucun `Shock` écrit  📱🔥 `#175`
- **Étapes** : 1. Pour un joueur : + puis −, compteur à 0. 2. Valider la course. 3. Console : `currentWars/{rosterId}` → course.
- **Attendu** : aucun `Shock` pour ce joueur ; champ `shocks` **absent** si aucun compteur > 0.
- [ ] OK [ ] KO

### CT-11.15 — Stats d'éclairs identiques AddTrack / EditTrack  📱 `#175`
- **Étapes** : 1. Course A saisie avec ajout/retrait d'éclairs. 2. Course B identique mais éditée via Edit. 3. Comparer les stats d'éclairs.
- **Attendu** : résultats identiques.
- [ ] OK [ ] KO

### CT-11.16 — Éditer une course : circuit, position, éclairs  📱 `#46`
- **Étapes** : 1. Éditer une course : changer le circuit, intervertir deux positions, modifier des éclairs. 2. Confirmer.
- **Attendu** : le score de la course et de la war est recalculé ; les stats suivent ; unicité des places respectée.
- [ ] OK [ ] KO

### CT-11.17 — Éditer : places en double impossibles  📱🎯 `#46`
- **Étapes** : 1. Dans l'édition, tenter d'attribuer la même place à deux joueurs.
- **Attendu** : refus ou échange explicite ; jamais deux joueurs sur la même place à l'enregistrement.
- [ ] OK [ ] KO

### CT-11.18 — Édition après remplacement : joueur sorti conservé  📱 `#176`
- **Étapes** : 1. War 12p. 2. Saisir 2 courses. 3. **Remplacer** un joueur. 4. Éditer la **course 1**. 5. Valider sans modifier.
- **Attendu** : à l'ouverture : le joueur **sorti** apparaît avec sa position (et non le remplaçant) ; après validation : **6 positions** conservées, score hôte inchangé, RTDB complète.
- [ ] OK [ ] KO

### CT-11.19 — Édition course postérieure au remplacement  📱 `#176`
- **Étapes** : 1. Éditer une course **jouée après** le remplacement.
- **Attendu** : le remplaçant apparaît ; le sorti non.
- [ ] OK [ ] KO

### CT-11.20 — Joueur sorti absent de Room : éditable  📱 `#231`
- **Prérequis** : joueur sorti **absent de Room** (ex. allié supprimé localement / données vidées partiellement via Debug).
- **Étapes** : 1. Éditer la course. 2. Utiliser **±** position et **±** éclairs sur ce joueur.
- **Attendu** : les boutons **réagissent** ; le **nom** du joueur sorti est affiché (nom de repli lisible si besoin, pas de ligne vide) ; la position est conservée ; **tous les joueurs passés et présents** de la war en cours sont présents dans Room.
- **Constat recette 20/12** : KO. Le score du joueur sorti reste affiché dans la war en cours mais pas son nom ; il n'apparaît plus dans l'édition des positions/éclairs des circuits joués. Retour à la normale après un refresh manuel.
- [ ] OK [ ] KO

### CT-11.21 — Validation d'une course 12p sans perte  📱 `#231` `#176`
- **Étapes** : 1. Éditer et valider une course en 12p.
- **Attendu** : aucune position perdue.
- [ ] OK [ ] KO

### CT-11.22 — Score hôte recalculé  📱 `#182`
- **Étapes** : 1. Modifier une position et valider.
- **Attendu** : le score hôte est recalculé depuis les positions (brut) ; l'affichage net tient compte des pénalités **une seule fois**.
- [ ] OK [ ] KO

### CT-11.23 — EditTrack : recherche de circuit sans résultat  📱 `#187`
- **Étapes** : 1. Modifier une course › rechercher un texte sans correspondance.
- **Attendu** : champ de recherche toujours visible, message « aucun circuit » (FR et EN), pas de spinner.
- [ ] OK [ ] KO

### CT-11.24 — EditTrack : champ et grille synchronisés  📱 `#187`
- **Étapes** : 1. Recherche sans résultat, puis effacer/corriger la saisie. 2. Sélectionner un circuit.
- **Attendu** : les circuits réapparaissent ; après sélection, champ vide et grille complète.
- [ ] OK [ ] KO

### CT-11.25 — Cellules de course : shocks  📱 `#197`
- **Étapes** : 1. Courses avec 1, 2, 3 puis 6+ shocks.
- **Attendu** : 1 à 3 icônes selon le nombre d'éclairs. **Maximum 3 éclairs par circuit** (règles du jeu) : aucun compteur ×N attendu ; pas de rognage.
- **Remarque** : Le cas « 6+ éclairs » a été retiré : impossible en jeu.
- [ ] OK [ ] KO

### CT-11.26 — Cellules de course : hauteur constante  📱 `#197`
- **Étapes** : 1. Parcourir une liste de courses variées.
- **Attendu** : hauteur de `MKTrackCell` inchangée et identique pour toutes.
- [ ] OK [ ] KO

### CT-11.27 — Navigation : retour à l'Accueil depuis Actions  📱 `#198`
- **Étapes** : 1. War en cours › Plus d'actions › action qui renvoie à l'Accueil. 2. Appuyer sur ←.
- **Attendu** : un seul `Home` dans la pile ; ← ne rouvre ni Actions ni la war en cours.
- [ ] OK [ ] KO

### CT-11.28 — Navigation : validation d'une course modifiée  📱 `#198`
- **Étapes** : 1. Modifier une course › valider. 2. Appuyer sur ←.
- **Attendu** : retour sur l'instance existante de la war en cours ; ← ramène à l'Accueil, pas sur EditTrack ni TrackDetails.
- [ ] OK [ ] KO

### CT-11.29 — Navigation : modifications enchaînées  📱 `#198`
- **Étapes** : 1. Modifier plusieurs courses à la suite. 2. Appuyer sur ← répétitivement.
- **Attendu** : la pile ne grossit pas ; pas de doublons.
- [ ] OK [ ] KO

### CT-11.30 — Tag du circuit sous son nom  📱 `#101`
- **Étapes** : 1. Parcourir les écrans montrant un circuit avec image et nom : choix du circuit, résumé de course, détail de course, détail de war, podiums circuits, fiche circuit. 2. Comparer avec les podiums joueurs / adversaires.
- **Attendu** : le tag (ex. `rDKP`) s'affiche sous le nom, plus petit et en italique, sur une ligne ; nom sur 2 lignes non coupé ; rien de plus pour joueurs et adversaires.
- [ ] OK [ ] KO

---

## 12. Validation d'une war et scores (12p)

> **Périmètre** : Résultat victoire / défaite / nul, scores nets, validation, date de la war et libération de l'état. Le 24p est traité à part.

### CT-12.1 — War 12p : validation  📱 `#182`
- **Étapes** : 1. Valider une war 12p avec pénalité.
- **Attendu** : score affiché = brut − pénalité (une fois) ; V/N/D correct.
- [ ] OK [ ] KO

### CT-12.2 — Victoire 12p  📱
- **Étapes** : 1. Terminer avec un score > 492. 2. Valider.
- **Attendu** : « Valider la war » ; résultat Victoire partout ; écart = 2 × score − 984.
- [ ] OK [ ] KO

### CT-12.3 — Défaite 12p  📱
- **Étapes** : 1. Terminer avec un score < 492.
- **Attendu** : défaite ; écart négatif en rouge.
- [ ] OK [ ] KO

### CT-12.4 — Nul exact 12p  📱🎯
- **Étapes** : 1. Terminer avec exactement 492 (pénalités comprises).
- **Attendu** : résultat Nul ; pastille blanche ; ne compte pas comme victoire dans le winrate mais compte dans le total.
- [ ] OK [ ] KO

### CT-12.5 — Validation hors-ligne  📱🎯
- **Étapes** : 1. Mode avion. 2. Valider. 3. Réseau rétabli.
- **Attendu** : la war est validée **en local** et l'app **redirige vers l'Accueil** (war présente dans l'historique) ; l'envoi vers Firebase reste **en attente** du réseau puis part sans doublon (vérifier sur A2).
- **Constat recette 20/12** : KO. Au clic hors-ligne il ne se passe rien ; au retour du réseau la validation s'effectue sans prévenir. Comportement cible : valider en local, rediriger vers l'Accueil, synchroniser plus tard.
- [ ] OK [ ] KO

### CT-12.6 — Validation : double appui  📱🎯
- **Étapes** : 1. Appuyer deux fois rapidement sur « Valider la war ».
- **Attendu** : une seule war dans l'historique.
- [ ] OK [ ] KO

### CT-12.7 — Après validation : état libéré  📱
- **Étapes** : 1. Valider. 2. Vérifier Accueil et Wars.
- **Attendu** : plus de bannière ; « + » visible ; courses non éditables.
- [ ] OK [ ] KO

### CT-12.8 — Validation impossible avant 12 courses  📱🎯
- **Étapes** : 1. Ouvrir une war à 0 course, puis 8, puis 11 courses jouées. 2. Chercher l'action de validation.
- **Attendu** : la validation est **indisponible** tant que les 12 courses ne sont pas jouées ; aucune war de 0 course ne peut exister dans l'historique (donc pas de division par zéro).
- [ ] OK [ ] KO

### CT-12.9 — Date de la war : date de création  📱🎯
- **Étapes** : 1. Valider une war à cheval sur minuit (créée avant, validée après).
- **Attendu** : la date de la war est sa **date de création** (jamais celle de la validation) ; elle est identique dans la liste, le détail, la période et le tab, même pour une war validée après minuit.
- [ ] OK [ ] KO

---

## 13. Tab (PDF)

> **Périmètre** : Saisie, style, génération HLorenzi, repli classique et partage.

### CT-13.1 — Valeurs par défaut  📱 `#49`
- **Étapes** : 1. Détail d'une war 12p › Générer le Tab (PDF).
- **Attendu** : 6 lignes adverses, style **Dark** sélectionné ; en-tête avec nos tags/scores.
- [ ] OK [ ] KO

### CT-13.2 — Lignes adverses : bornes 6 à 9  📱🎯 `#49`
- **Étapes** : 1. « + ligne » jusqu'à la butée, « − ligne » jusqu'à la butée.
- **Attendu** : bornes 6 et 9 respectées ; les saisies existantes conservées en ajoutant/retirant ; retirer une ligne remplie : comportement à noter.
- [ ] OK [ ] KO

### CT-13.3 — Styles Dark / Light / Atlas League  📱 `#105`
- **Étapes** : 1. Générer l'aperçu pour chaque style.
- **Attendu** : Dark et Light : circuit en fond ; Atlas League : sans image ; texte toujours lisible (Dark = blanc, Light = noir/blanc auto, voile si circuit trop clair/sombre).
- [ ] OK [ ] KO

### CT-13.4 — Caractères spéciaux dans les noms adverses  📱🎯
- **Étapes** : 1. Saisir des noms avec accents, emoji, apostrophes, très longs (30+ caractères), espaces en début/fin.
- **Attendu** : tab généré sans crash ni troncature illisible ; espaces superflus gérés ; l'aperçu reste mis en page.
- [ ] OK [ ] KO

### CT-13.5 — Scores adverses incohérents  📱🎯
- **Étapes** : 1. Saisir des scores dont le total ne colle pas avec le score adverse attendu.
- **Attendu** : message d'incohérence, pas de génération ; valeurs non numériques ou négatives refusées proprement.
- [ ] OK [ ] KO

### CT-13.6 — Génération HLorenzi : nominal et aperçu  📱 `#105`
- **Étapes** : 1. Remplir 6 lignes cohérentes. 2. « Générer le tab (HLorenzi) ».
- **Attendu** : aperçu avec tags/noms de rosters, joueurs et scores, pénalités, écart, classement individuel, circuit au meilleur score en fond (hors Atlas).
- [ ] OK [ ] KO

### CT-13.7 — HLorenzi injoignable → repli classique  📱🎯 `#105`
- **Étapes** : 1. Mode avion (ou service bloqué). 2. « Générer le tab (HLorenzi) ».
- **Attendu** : message prévenant du repli ; tab classique généré à la place.
- [ ] OK [ ] KO

### CT-13.8 — Partager le tab  📱 `#105`
- **Étapes** : 1. « Partager le tab ». 2. Refuser/accepter la permission de stockage si demandée. 3. Partager vers Discord/Galerie.
- **Attendu** : image enregistrée dans les images et menu de partage ouvert ; pas de crash sur Android récent (stockage scopé).
- [ ] OK [ ] KO

### CT-13.9 — Tab classique : contenu  📱 `#49` `#85`
- **Étapes** : 1. « Générer le tab (classique) ».
- **Attendu** : logos, tags, scores de chaque camp pénalités comprises, meilleurs joueurs avec médailles ; menu de partage direct ; fonctionne sans réseau.
- [ ] OK [ ] KO

### CT-13.10 — Tab : war avec joueur remplacé et pénalités  📱🎯 `#84` `#85`
- **Étapes** : 1. Générer le tab d'une war avec remplacement et pénalités.
- **Attendu** : « Pseudo (7) » pour le joueur remplacé ; scores nets cohérents avec le détail.
- [ ] OK [ ] KO

### CT-13.11 — Saisie conservée à la mise en arrière-plan  📱 `#188`
- **Étapes** : 1. Ouvrir le Tab. 2. Saisir **6 lignes** (nom + score). 3. Passer l'app en arrière-plan, ouvrir une autre app, revenir.
- **Attendu** : les 6 lignes sont **intactes** (l'app est verrouillée en portrait : plus de test de rotation).
- [ ] OK [ ] KO

### CT-13.12 — Saisie conservée après mort du process  📱 `#188`
- **Prérequis** : option développeur « Ne pas conserver les activités ».
- **Étapes** : 1. Saisir 6 lignes. 2. Passer en arrière-plan, puis revenir.
- **Attendu** : saisie intacte.
- [ ] OK [ ] KO

### CT-13.13 — Ligne sans nom entre deux lignes complètes  📱 `#188`
- **Étapes** : 1. Remplir ligne 1 (nom+score), ligne 2 **score seul**, ligne 3 (nom+score). 2. Générer.
- **Attendu** : message d'erreur, **aucun tab** généré, aucun décalage de score vers le nom de la ligne 3.
- [ ] OK [ ] KO

### CT-13.14 — Nom seul sans score  📱 `#188`
- **Étapes** : 1. Une ligne avec nom, sans score. 2. Générer.
- **Attendu** : message, pas de tab.
- [ ] OK [ ] KO

### CT-13.15 — Lignes entièrement vides ignorées  📱 `#188`
- **Étapes** : 1. Laisser des lignes totalement vides entre des lignes complètes. 2. Générer.
- **Attendu** : tab généré avec **uniquement** les lignes complètes, bien appariées.
- **Remarque** : Un tab à 6 contre 5 n'était jamais arrivé : fonctionne, à conserver.
- [ ] OK [ ] KO

### CT-13.16 — Tab classique et HLorenzi identiques  📱 `#188`
- **Étapes** : 1. Même saisie. 2. Générer le tab classique, puis le tab HLorenzi.
- **Attendu** : mêmes paires nom ↔ score dans les deux.
- [ ] OK [ ] KO

### CT-13.17 — Tab classique : adversaire connu  📱 `#122`
- **Étapes** : 1. War contre une équipe connue. 2. Comparer tab classique et tab HLorenzi.
- **Attendu** : en-tête identique (nom / tag du roster).
- [ ] OK [ ] KO

---

## 14. Stats (Mes stats / Équipe)

> **Périmètre** : Bilan, indicateurs, flèches d'évolution, séries, Top/Bot 6, contributions, histogramme, podiums et saison transmise.

### CT-14.1 — Saison transmise : Classements → fiche joueur  📱 `#193`
- **Prérequis** : ≥ 2 saisons avec des chiffres différents.
- **Étapes** : 1. Classements, saison **N** (≠ en cours). 2. Ouvrir la fiche d'un joueur. 3. Idem avec **Tout l'historique**.
- **Attendu** : la fiche s'ouvre sur la saison N (puis tout l'historique) ; les chiffres correspondent.
- [ ] OK [ ] KO

### CT-14.2 — Saison transmise : Mes stats → enfants  📱 `#193`
- **Étapes** : 1. Stats, saison N. 2. « **Résultats →** » ; 3. classement complet **Circuits** ; 4. classement complet **Adversaires**.
- **Attendu** : chaque écran enfant est sur la saison N.
- [ ] OK [ ] KO

### CT-14.3 — Indépendance enfant / parent  📱 `#193`
- **Étapes** : 1. Dans l'enfant, changer la saison. 2. Retour.
- **Attendu** : le changement de saison est **global** : modifier la saison dans l'écran enfant la modifie aussi dans le parent et dans les autres écrans.
- **Constat recette 20/12** : KO. Comportement non voulu : la saison du parent reste inchangée alors qu'elle doit être changée partout.
- [ ] OK [ ] KO

### CT-14.4 — Deux ouvertures successives  📱 `#193`
- **Étapes** : 1. Ouvrir une fiche joueur en saison N, retour. 2. Changer le parent en saison M, rouvrir la même fiche.
- **Attendu** : la fiche reflète M (pas de cache de N).
- [ ] OK [ ] KO

### CT-14.5 — Sélecteurs Individuelles / Équipe  📱 `#25`
- **Étapes** : 1. Alterner « Individuelles » et « Équipe ».
- **Attendu** : le contenu s'adapte (contribution seulement en Individuelles ; Contributeurs et Meilleurs baggeurs seulement en Équipe) ; aucune section vide non voulue.
- [ ] OK [ ] KO

### CT-14.6 — Période : Saison / 5 dern. / 10 dern.  📱 `#68` `#91` `#100`
- **Étapes** : 1. Parcourir les trois périodes, avec « Tout l'historique » puis une saison.
- **Attendu** : le 1ᵉʳ onglet s'appelle « Saison » ou « Historique » selon le menu ; 5 et 10 prennent les N dernières **parmi** la saison choisie.
- [ ] OK [ ] KO

### CT-14.7 — Bilan : winrate et V/N/D  📱 `#25` `#36`
- **Étapes** : 1. Comparer le bilan avec le décompte manuel des wars de l'historique filtré.
- **Attendu** : V + N + D = wars jouées ; winrate = V / total ; barre proportionnelle juste ; un nul n'est pas une victoire.
- [ ] OK [ ] KO

### CT-14.8 — Tuiles d'indicateurs et bouton ⓘ  📱 `#36` `#87`
- **Étapes** : 1. Appuyer sur chaque ⓘ.
- **Attendu** : une explication en une phrase s'affiche et se ferme ; aucun texte tronqué ni libellé manquant (FR/EN).
- [ ] OK [ ] KO

### CT-14.9 — Flèches d'évolution : couleurs  📱🎯
- **Étapes** : 1. Observer winrate, score, % de courses gagnées, position moyenne, éclairs.
- **Attendu** : hausse = vert pour winrate/score/% ; **inversé** pour la position moyenne (baisse = bon) ; **pas de flèche d'évolution pour les éclairs**.
- [ ] OK [ ] KO

### CT-14.10 — Position moyenne : décimale  📱
- **Étapes** : 1. Joueur ayant couru 2 courses en positions 4 et 5.
- **Attendu** : « 4,5 » ; jamais « 0 » ni valeur entière tronquée (CT-6.4).
- [ ] OK [ ] KO

### CT-14.11 — Régularité, amplitude, marges  📱 `#36`
- **Étapes** : 1. Lire « Régularité (± X) », min – max, marges de victoire / défaite.
- **Attendu** : valeurs plausibles : min ≤ moyenne ≤ max ; marge de victoire > 0, marge de défaite < 0 ; absentes (ou « — ») sans victoire / sans défaite.
- [ ] OK [ ] KO

### CT-14.12 — Marge de victoire sans aucune victoire  📱🎯
- **Étapes** : 1. Équipe/joueur sans victoire sur la période (5 dern.).
- **Attendu** : pas de « NaN » ni division par zéro ; état vide propre.
- [ ] OK [ ] KO

### CT-14.13 — Séries : ordre réel des wars  📱🎯
- **Étapes** : 1. Comparer série en cours, records, « invaincu depuis » avec la liste datée des wars.
- **Attendu** : calcul dans l'ordre des dates ; un nul remet la série à zéro mais pas « Invaincu depuis » ; une défaite remet ce dernier à zéro.
- [ ] OK [ ] KO

### CT-14.14 — Séries : deux wars le même jour  📱🎯
- **Prérequis** : deux wars créées le même jour, résultats opposés.
- **Attendu** : ordre stable (dates précises, pas seulement le jour) ; série en cours cohérente avec l'ordre réel.
- [ ] OK [ ] KO

### CT-14.15 — Top 6 / Bot 6 : cas exacts  📱🎯 `#64` `#91` `#102`
- **Étapes** : 1. Course où nos 6 joueurs sont 1-6 ; course où ils sont 7-12 ; course 1-5 + 12.
- **Attendu** : la 1ʳᵉ compte en Top 6, la 2ᵉ en Bot 6, la 3ᵉ ni l'un ni l'autre ; parts affichées sommant exactement 100 %.
- [ ] OK [ ] KO

### CT-14.16 — Contribution (Individuelles)  📱 `#25`
- **Étapes** : 1. Lire « Ta contribution » et la part d'éclairs.
- **Attendu** : autour de 16–17 % pour un joueur moyen ; part d'éclairs = 0 % sans éclairs (pas de NaN).
- [ ] OK [ ] KO

### CT-14.17 — Contributeurs et baggeurs (Équipe)  📱 `#25` `#69`
- **Étapes** : 1. Vue Équipe : lire les deux classements.
- **Attendu** : parts sommant 100 % ; tri décroissant ; joueur remplacé présent avec sa part réelle.
- [ ] OK [ ] KO

### CT-14.18 — Histogramme des positions (vue Individuelles)  📱 `#25` `#36`
- **Étapes** : 1. Lire l'histogramme en Individuelles. 2. Passer en Équipe.
- **Attendu** : Individuelles : 12 barres ; somme cohérente avec le nombre de courses courues ; aucune barre pour des courses non courues (joueur remplacé). **Équipe : pas d'histogramme** (comportement attendu).
- [ ] OK [ ] KO

### CT-14.19 — Podiums : tri par fréquence  📱 `#102`
- **Étapes** : 1. Podium Circuits puis Adversaires : tri « nombre de fois joué ».
- **Attendu** : libellés « Plus joués / Moins joués » et « Plus affrontés / Moins affrontés ».
- [ ] OK [ ] KO

### CT-14.20 — Podiums : seuil de 3 occurrences  📱🎯 `#102`
- **Étapes** : 1. Tri par winrate ou score avec des circuits joués 1 ou 2 fois.
- **Attendu** : seuls les éléments joués ≥ 3 fois sont classés ; message si insuffisant.
- [ ] OK [ ] KO

### CT-14.21 — Podiums : tri « Position » en vue joueur  📱
- **Étapes** : 1. Individuelles › podium Circuits › tri par score.
- **Attendu** : le tri s'appelle « Position » et classe sur la position moyenne (plus bas = meilleur).
- [ ] OK [ ] KO

### CT-14.22 — Lien « Résultats → »  📱
- **Étapes** : 1. Appuyer sur « Résultats → » en Individuelles, puis en Équipe si présent.
- **Attendu** : historique filtré sur le joueur concerné, avec saison et filtre Amicaux/Officiels hérités.
- [ ] OK [ ] KO

### CT-14.23 — Pourcentages : format unique  📱🎯 `#99`
- **Étapes** : 1. Parcourir tous les pourcentages de l'écran.
- **Attendu** : arrondi au centième sans zéros inutiles (`50 %`, `33,5 %`, `33,33 %`), même format partout.
- [ ] OK [ ] KO

### CT-14.24 — Stats avec une seule war  📱🎯
- **Étapes** : 1. Période « 5 dern. » sur un historique d'une war.
- **Attendu** : aucune stat absurde (régularité = ± 0, amplitude min = max) ni crash.
- [ ] OK [ ] KO

### CT-14.25 — Stats sans war  📱🎯
- **Étapes** : 1. Saison vide.
- **Attendu** : écran vide lisible, aucune section cassée.
- [ ] OK [ ] KO

### CT-14.26 — Changement de réglages très rapide  📱🎯 `#73`
- **Étapes** : 1. Enchaîner saison, période, Individuelles/Équipe, filtres Officiels/Amicaux en < 3 s.
- **Attendu** : affichage final cohérent avec le **dernier** réglage ; pas de mélange ; pas de clignotement durable.
- [ ] OK [ ] KO

### CT-14.27 — Taux de participation (Individuelles et classement joueurs)  📱 `#78`
- **Étapes** : 1. Mes stats › Individuelles : lire la tuile « Taux de participation », changer de période (Saison / 5 / 10). 2. Classements › Joueurs : lire la 4ᵉ ligne des cellules. 3. Période sans war d'équipe.
- **Attendu** : taux = wars jouées par le joueur / wars de l'équipe sur la période active, en % ; suit saison et fenêtre ; `0 %` sans war d'équipe, sans crash.
- [ ] OK [ ] KO

---

## 15. Classements et fiches détaillées

> **Périmètre** : Onglets Joueurs / Adversaires / Circuits, recherche, tris, curseur, fiches et podiums.

### CT-15.1 — Les trois onglets  📱 `#26`
- **Étapes** : 1. Joueurs, Adversaires, Circuits.
- **Attendu** : chaque onglet affiche ses colonnes (wars/occurrences, winrate, score moyen, participation pour les joueurs).
- [ ] OK [ ] KO

### CT-15.2 — Joueurs : Membres et Alliés  📱 `#26`
- **Étapes** : 1. Parcourir la liste.
- **Attendu** : séparation Membres / Alliés ; un allié devenu membre n'apparaît qu'une fois (CT-15.16).
- [ ] OK [ ] KO

### CT-15.3 — Recherche par nom  📱🎯 `#26`
- **Étapes** : 1. Rechercher « é », « E », un nom partiel, un nom avec emoji ou tiret.
- **Attendu** : filtrage insensible à la casse ; espace en fin de saisie toléré ; recherche vide = liste complète.
- [ ] OK [ ] KO

### CT-15.4 — Tris (3 choix par onglet)  📱 `#26`
- **Étapes** : 1. Appliquer chaque tri sur chaque onglet.
- **Attendu** : ordre décroissant correct ; égalités départagées de façon stable.
- [ ] OK [ ] KO

### CT-15.5 — Curseur « occurrences minimum »  📱🎯 `#26`
- **Étapes** : 1. Monter le curseur jusqu'au maximum. 2. Le redescendre à 0.
- **Attendu** : masque les entrées sous le seuil ; au maximum, liste vide avec message ; retour à 0 = tout revient.
- [ ] OK [ ] KO

### CT-15.6 — Recherche + tri + curseur combinés  📱 `#26`
- **Étapes** : 1. Combiner les trois réglages.
- **Attendu** : résultat = intersection logique ; réinitialiser un réglage ne casse pas les autres.
- [ ] OK [ ] KO

### CT-15.7 — Adversaires : équipe multi-roster et wars historiques  📱🎯
- **Étapes** : 1. Parcourir la liste avec une équipe à plusieurs rosters, dont d'anciennes wars en `teamId` (B11).
- **Attendu** : un item par roster ; il n'existe **plus** de war historique au niveau équipe.
- [ ] OK [ ] KO

### CT-15.8 — Fiche adversaire : contenu  📱 `#27` `#64` `#67`
- **Étapes** : 1. Ouvrir une fiche adversaire.
- **Attendu** : nombre de confrontations, date de la dernière, winrate (rouge < 50 %, vert au-dessus), 5 dernières wars, séries, score/écart moyen, éclairs, circuits favoris/défavoris, historique complet en bas.
- [ ] OK [ ] KO

### CT-15.9 — Fiche adversaire : sélecteur Joueur / Équipe  📱 `#27`
- **Étapes** : 1. Alterner Joueur / Équipe.
- **Attendu** : stats recalculées ; pilotes et baggeurs visibles en Équipe uniquement ; libellé « Position » en Joueur.
- [ ] OK [ ] KO

### CT-15.10 — Fiche adversaire : un seul affrontement  📱🎯
- **Étapes** : 1. Ouvrir un adversaire rencontré une seule fois.
- **Attendu** : pas de crash ; podiums avec message « pas assez de données » ; couleurs correctes.
- [ ] OK [ ] KO

### CT-15.11 — Fiche adversaire : « Équipe inconnue »  📱🎯
- **Prérequis** : war contre une équipe absente du registre.
- **Étapes** : 1. Ouvrir la war › « Voir l'adversaire ».
- **Attendu** : pas de crash ; libellé « Équipe inconnue » ; scores intacts (FAQ).
- [ ] OK [ ] KO

### CT-15.12 — Fiche circuit : contenu  📱 `#27` `#64` `#67` `#69`
- **Étapes** : 1. Ouvrir une fiche circuit.
- **Attendu** : nombre de fois joué, performance colorée, score moyen, position moyenne, éclairs, répartition des positions ; en Équipe : pilotes, baggeurs et adversaires rencontrés.
- [ ] OK [ ] KO

### CT-15.13 — Fiche joueur (stats)  📱 `#65`
- **Étapes** : 1. Ouvrir un joueur depuis Classements. 2. Comparer avec le pôle Stats (Individuelles) d'un compte tel que ce joueur.
- **Attendu** : mêmes chiffres que l'onglet Individuelles pour ce joueur ; lien « Résultats → » opérationnel.
- [ ] OK [ ] KO

### CT-15.14 — Fiche d'un allié ou d'un ancien membre  📱🎯
- **Étapes** : 1. Ouvrir un allié, puis un joueur ayant quitté l'équipe mais présent dans d'anciennes wars.
- **Attendu** : fiche cohérente, aucun avatar cassé, aucun « null » (CT-15.18).
- [ ] OK [ ] KO

### CT-15.15 — Podiums de joueurs : jamais Top = Flop  📱 `#102`
- **Étapes** : 1. Pilotes/Baggeurs sur fiche circuit et adversaire avec 3, 4, 6 joueurs (cf. CT-15.19 à 16.16).
- **Attendu** : jamais le même joueur des deux côtés.
- [ ] OK [ ] KO

### CT-15.16 — Alliés / membres : définition unique  📱 `#196`
- **Prérequis** : un membre avec `rosterId` non résolu (ex. valeur `"null"`, compte multi-roster à l'inscription) ; un allié.
- **Étapes** : 1. Classements : sections **Membres** et **Alliés**. 2. Fiche joueur › contributeurs. 3. Fiches Circuit / Adversaire.
- **Attendu** : le membre à `rosterId` non résolu reste **Membre** partout (et contributeur) ; l'allié est dans **Alliés**, exclu des Pilotes/Baggeurs.
- [ ] OK [ ] KO

### CT-15.17 — Équipe absente du DataStore : pas de bascule  📱🔧 `#196`
- **Prérequis** : `mkcTeam` absent (après échec de synchro initiale).
- **Étapes** : 1. Ouvrir Classements.
- **Attendu** : l'équipe n'est **pas** entièrement classée en Alliés ; contributeurs non vides.
- **Outil requis** : Debug › **vider le DataStore** (à créer, cf. § 0.4).
- [ ] OK [ ] KO

### CT-15.18 — Aucune valeur `"null"` affichée  📱 `#178`
- **Étapes** : 1. Parcourir Profil, Équipe, Annuaire, listes de joueurs avec des users sans `currentWar`, `discordId` ou `name` en RTDB.
- **Attendu** : aucun texte « null » affiché ; champs vides ou masqués.
- [ ] OK [ ] KO

### CT-15.19 — Podiums : 3 joueurs classés ou moins  📱 `#194`
- **Étapes** : 1. Classement Pilotes/Baggeurs avec ≤ 3 joueurs (ou fiche Circuit/Adversaire à faible effectif).
- **Attendu** : Top seul, aucune ligne Flop.
- [ ] OK [ ] KO

### CT-15.20 — Podiums : 4 ou 5 joueurs  📱 `#194`
- **Étapes** : 1. Même test avec 4, puis 5 joueurs.
- **Attendu** : Flop = 1 ou 2 joueurs absents du Top, pire en premier.
- [ ] OK [ ] KO

### CT-15.21 — Podiums : 6 joueurs et plus, toutes fiches  📱 `#194`
- **Étapes** : 1. Pilotes et Baggeurs sur Classements, fiche Circuit et fiche Adversaire avec ≥ 6 joueurs.
- **Attendu** : Top 3 et Flop 3 disjoints partout.
- [ ] OK [ ] KO

### CT-15.22 — Classements : changements de saison rapides  📱 `#195`
- **Étapes** : 1. Changer de saison plusieurs fois très vite. 2. Trier / rechercher. 3. Parcourir les 4 onglets.
- **Attendu** : l'affichage correspond à la **dernière** saison choisie sur les quatre onglets ; pas de mélange de saisons.
- [ ] OK [ ] KO

### CT-15.23 — Classements : non-régression  📱 `#195`
- **Étapes** : 1. Utiliser le curseur d'occurrences et le dropdown de saisons.
- **Attendu** : comportement inchangé ; dropdown de saisons toujours rempli.
- [ ] OK [ ] KO

---

## 16. Annuaire

> **Périmètre** : Recherche de joueurs et d'équipes MKCentral, profils.

### CT-16.1 — Onglets Joueurs / Équipes  📱 `#22`
- **Étapes** : 1. Ouvrir l'Annuaire par la loupe. 2. Alterner les onglets.
- **Attendu** : deux onglets, champs de recherche indépendants.
- [ ] OK [ ] KO

### CT-16.2 — Recherche de joueurs : seuil et résultats  📱
- **Étapes** : 1. Taper 2 caractères. 2. Taper 3+. 3. Faire défiler pour charger d'autres pages.
- **Attendu** : rien sous 3 caractères ; résultats paginés ; pas de doublons entre pages.
- [ ] OK [ ] KO

### CT-16.3 — Recherche de joueurs : aucun résultat  📱🎯
- **Étapes** : 1. Taper un texte sans correspondance.
- **Attendu** : **loader** pendant la recherche, puis message « aucun résultat » ; pas de spinner infini ni d'écran vide.
- **Constat recette 20/12** : KO. L'écran reste vide : ni spinner ni message.
- [ ] OK [ ] KO

### CT-16.4 — Recherche de joueurs : hors-ligne  📱🎯
- **Étapes** : 1. Mode avion. 2. Rechercher un joueur.
- **Attendu** : **loader**, puis message d'erreur réseau explicite ; pas de crash ; reprise normale au retour du réseau.
- **Constat recette 20/12** : KO. Aucun loader ni message d'erreur : rien n'informe l'utilisateur.
- [ ] OK [ ] KO

### CT-16.5 — Profil d'un joueur hors équipe  📱
- **Étapes** : 1. Ouvrir un joueur d'une autre équipe. 2. En Admin/Leader : « Ajouter en allié ».
- **Attendu** : fiche (pseudo, pays, équipe…) ; ajout possible ; le joueur apparaît ensuite dans Alliés.
- [ ] OK [ ] KO

### CT-16.6 — Profil d'un joueur : champs MKCentral manquants  📱🎯
- **Étapes** : 1. Ouvrir un joueur sans avatar, sans pays, sans équipe.
- **Attendu** : pas de crash ; champs absents masqués (CT-3.6).
- [ ] OK [ ] KO

### CT-16.7 — Recherche d'équipes : nom, tag, locale  📱
- **Étapes** : 1. Chercher par nom puis par tag, en minuscules et majuscules.
- **Attendu** : résultats parmi les équipes MK World actives d'au moins 6 joueurs synchronisées ; fonctionne hors-ligne.
- [ ] OK [ ] KO

### CT-16.8 — Profil d'équipe (Annuaire)  📱
- **Étapes** : 1. Ouvrir une équipe : rosters et joueurs. 2. Ouvrir un joueur depuis cette fiche.
- **Attendu** : navigation fluide, retour correct jusqu'à l'Annuaire.
- [ ] OK [ ] KO

### CT-16.9 — Recherche de joueurs : dernier terme gagnant  📱 `#118` `#192`
- **Étapes** : 1. Annuaire › recherche joueurs. 2. Taper vite « mar » puis « mario ». 3. Répéter dans l'ajout d'allié (fiche équipe).
- **Attendu** : seuls les résultats de « mario » restent affichés, jamais ceux de « mar » arrivés en retard.
- **Constat recette 20/12** : OK mais la recherche dans le registre joueurs est **extrêmement lente** : optimiser (cf. cas de performance du pôle Annuaire).
- [ ] OK [ ] KO

### CT-16.10 — Recherche : debounce et seuil de 3 caractères  📱🧰 `#118`
- **Étapes** : 1. Taper 1–2 caractères. 2. Taper 3+ caractères en continu, puis s'arrêter. 3. Observer le réseau/logs.
- **Attendu** : aucune requête MKCentral sous 3 caractères ni pendant la frappe ; une seule recherche après stabilisation ; la précédente est annulée à l'arrivée d'un nouveau terme.
- **Constat recette 20/12** : Debounce difficile à observer car la recherche est très lente.
- [ ] OK [ ] KO

### CT-16.11 — Fiche équipe : alliés déjà présents exclus  📱 `#118` `#192`
- **Étapes** : 1. Fiche équipe › ajout d'allié. 2. Rechercher le nom d'un allié existant, avec des résultats sur plusieurs pages.
- **Attendu** : l'allié déjà présent n'apparaît sur **aucune** page, première page comprise.
- [ ] OK [ ] KO

### CT-16.12 — Annuaire : la recherche joueurs ne vide pas Équipes  📱 `#192`
- **Étapes** : 1. Annuaire › saisir une recherche joueurs. 2. Passer sur l'onglet Équipes.
- **Attendu** : liste des équipes complète (ou filtrée par sa propre recherche).
- [ ] OK [ ] KO

### CT-16.13 — Recherche de joueurs : temps de réponse  📱🎯 `#118`
- **Étapes** : 1. Annuaire › Joueurs, taper 3 caractères courants (« mar »). 2. Mesurer le délai d'affichage des résultats. 3. Idem dans l'ajout d'allié.
- **Attendu** : résultats affichés en quelques secondes au plus, avec un loader pendant l'attente ; frappe fluide.
- [ ] OK [ ] KO

---

## 17. Profil, équipe, rôles et droits

> **Périmètre** : Onglets Joueur et Équipe, alliés, rôles, matrice des droits, multi-roster.

### CT-17.1 — Onglet Joueur : carte et informations  📱 `#28`
- **Étapes** : 1. Ouvrir Profil › Joueur.
- **Attendu** : photo ou initiales, pseudo, pays, pastille de rôle, bio ; équipe + tag, date d'arrivée, code ami, Discord, date d'inscription, rôle.
- [ ] OK [ ] KO

### CT-17.2 — Champs absents  📱🎯
- **Prérequis** : **C-SansAvatar**, joueur sans bio, sans pays, sans code ami.
- **Étapes** : 1. Ouvrir Profil › Joueur.
- **Attendu** : champs vides masqués ou tirets ; jamais « null » ni zones cassées (cf. CT-3.5, 2.8).
- [ ] OK [ ] KO

### CT-17.3 — Version et dernière synchronisation  📱
- **Étapes** : 1. Lire le pied de page. 2. Rafraîchir. 3. Relire.
- **Attendu** : version = `versionName` installée ; date/heure de dernière synchro mise à jour après le rafraîchissement.
- [ ] OK [ ] KO

### CT-17.4 — Onglet Équipe : carte et informations  📱 `#28`
- **Étapes** : 1. Ouvrir Profil › Équipe.
- **Attendu** : logo (ou tag), nom, tag, date de création, bio ; compteurs membres / alliés cohérents avec les listes.
- [ ] OK [ ] KO

### CT-17.5 — Membres : groupés par roster, rôles réels  📱 `#28`
- **Prérequis** : **E-Multi**.
- **Étapes** : 1. Sous-onglet Membres.
- **Attendu** : regroupés par roster ; pastilles Leader (or) / Admin (bleu) / Membre (blanc) ; fiche d'un membre au toucher.
- [ ] OK [ ] KO

### CT-17.6 — Alliés : liste vide  📱🎯
- **Prérequis** : équipe sans allié.
- **Étapes** : 1. Sous-onglet Alliés.
- **Attendu** : état vide lisible ; bouton « Ajouter un ally » visible pour Admin/Leader seulement.
- [ ] OK [ ] KO

### CT-17.7 — Ajouter un allié : nominal et échec  📱 `#28`
- **Étapes** : 1. « Ajouter un ally » › rechercher › ajouter. 2. Recommencer en mode avion.
- **Attendu** : l'allié apparaît ; **en échec** : « Échec de l'ajout de l'allié », le bottomsheet se ferme, rien n'est ajouté (CT-17.9) ; à chaque ouverture, la **recherche et les résultats sont réinitialisés** (l'allié tout juste ajouté n'est plus proposé).
- **Constat recette 20/12** : KO. En cas d'échec il ne se passe rien. De plus la recherche et le contenu du bottomsheet ne sont pas réinitialisés (l'allié ajouté reste présent dans la recherche).
- [ ] OK [ ] KO

### CT-17.8 — Ajouter un allié déjà membre ou déjà allié  📱🎯
- **Étapes** : 1. Chercher un joueur déjà dans l'équipe ou déjà allié.
- **Attendu** : absent des résultats (CT-16.11) ; depuis sa fiche, pas de bouton « Ajouter en allié ».
- [ ] OK [ ] KO

### CT-17.9 — Ajout d'allié : pas de réécriture parasite  📱🔥 `#190`
- **Étapes** : 1. Ajouter un allié (Profil d'un joueur **et** Équipe › Alliés). 2. Déclencher une synchro / rafraîchissement. 3. Console : observer `newAllies/{teamId}`.
- **Attendu** : **aucune nouvelle écriture** pour cet allié après le rafraîchissement ; le sheet de l'onglet Équipe **ne se referme pas** tout seul.
- [ ] OK [ ] KO

### CT-17.10 — Ajouts successifs  📱 `#190`
- **Étapes** : 1. Ajouter 3 alliés à la suite. 2. Rafraîchir.
- **Attendu** : pas d'écritures multipliées ; liste d'alliés correcte, sans doublon.
- [ ] OK [ ] KO

### CT-17.11 — Ajout d'allié : deux points d'entrée, même comportement  📱🧰 `#190`
- **Étapes** : 1. Ajouter un allié depuis : (a) le profil joueur, (b) l'onglet Équipe.
- **Attendu** : même comportement ; en cas d'échec : « Échec de l'ajout de l'allié » et rien d'ajouté.
- **Remarque** : L'outil Debug ne permet plus d'ajouter un allié (point d'entrée retiré).
- [ ] OK [ ] KO

### CT-17.12 — Changer le rôle : droits  📱🎯 `#28`
- **Étapes** : 1. En **C-Leader**, ouvrir la fiche d'un Membre puis d'un Admin ; essayer sur un autre Leader. 2. En **C-Admin** et **C-Membre**, ouvrir les mêmes fiches.
- **Attendu** : « Changer le rôle » (Admin ↔ Membre) uniquement pour le Leader sur un non-Leader ; absent sinon.
- [ ] OK [ ] KO

### CT-17.13 — Matrice des droits par rôle  📱🎯
- **Étapes** : 1. Pour chaque compte (Membre, Admin, Leader), tester : créer une war, ajouter un allié (équipe et fiche joueur), changer un rôle, nouvelle saison.
- **Attendu** : Membre : aucun ; Admin : war + allié ; Leader : tout. **Écarts connus B45** : « + » et bouton de fiche joueur encore visibles pour tous ; noter chaque écart.
- [ ] OK [ ] KO

### CT-17.14 — Manager MKCentral = Leader  📱🔥🎯
- **Prérequis** : compte manager (non leader) d'une équipe MKCentral.
- **Étapes** : 1. Ouvrir le Profil.
- **Attendu** : pastille « Leader » affichée ; un manager MKCentral est **un Leader dans l'app** (role = 2) et a donc les droits Leader, **Nouvelle saison comprise**.
- [ ] OK [ ] KO

### CT-17.15 — Bascule de rôle : avatar conservé  📱 `#190` `#107`
- **Prérequis** : C-Admin / C-Leader ; joueur cible **avec photo**.
- **Étapes** : 1. Fiche du joueur › changer son rôle (Membre ↔ Admin).
- **Attendu** : la **photo reste affichée** ; la pastille de rôle change (couleur et libellé) ; la valeur écrite en RTDB est cohérente (0 / 1).
- [ ] OK [ ] KO

### CT-17.16 — Libellés et couleurs des rôles  📱 `#107`
- **Étapes** : 1. Équipe › Membres : un Leader, un Admin, un Membre, un Allié.
- **Attendu** : Leader **or**, Admin **bleu**, Membre/Allié **blanc** ; libellés corrects.
- [ ] OK [ ] KO

### CT-17.17 — Valeurs persistées inchangées  🔥🧰 `#107`
- **Étapes** : 1. Créer un membre, un admin, un leader (login) ; ajouter un allié. 2. Console : relire `role` et `rosterId`.
- **Attendu** : Membre = **0**, Admin = **1**, Leader = **2** ; allié : `role = 0` et `rosterId = "-1"` ; équipe synthétique « 6v6 Squad » inchangée.
- [ ] OK [ ] KO

### CT-17.18 — Absence de littéraux en code  🧰 `#107` `#178`
- **Étapes** : 1. `grep -rn '"123456789"\|"-1"' app/src/main/java` (hors définition unique). 2. `grep -rn "?.id.toString()\|?.teamID.toString()\|?.rosterID.toString()" app/src/main/java`.
- **Attendu** : aucune occurrence hors de la définition unique ; aucun site utilisé comme clé Firebase/identifiant.
- [ ] OK [ ] KO

### CT-17.19 — Multi-roster : prise en compte au redémarrage  📱
- **Étapes** : 1. Activer le Multi-roster, tuer et relancer l'app. 2. Vérifier stats et liste de joueurs.
- **Attendu** : stats étendues à tous les rosters après redémarrage ; réglage persistant.
- [ ] OK [ ] KO

### CT-17.20 — Multi-roster : popup à l'activation et à la désactivation  📱 `#206`
- **Étapes** : 1. Profil › activer le Multi-roster, puis le désactiver.
- **Attendu** : la popup de redémarrage s'affiche dans les deux cas.
- [ ] OK [ ] KO

### CT-17.21 — Multi-roster : ligne et interrupteur  📱 `#206`
- **Étapes** : 1. Taper sur la ligne, puis sur l'interrupteur.
- **Attendu** : même résultat : une seule popup par bascule.
- [ ] OK [ ] KO

### CT-17.22 — Multi-roster : fermeture et traductions  📱 `#206`
- **Étapes** : 1. Fermer par « OK », puis par tap extérieur. 2. Revenir sur l'écran. 3. Passer l'app en EN.
- **Attendu** : popup fermée, ne réapparaît pas ; textes traduits FR/EN.
- [ ] OK [ ] KO

---

## 18. Saisons

> **Périmètre** : Création de saison (rôles, hors-ligne, règles Firebase), saison 1 automatique, rattachement des wars.

### CT-18.1 — Saisons : hors-ligne, rien n'est écrasé  📱🔥 `#174` `#228`
- **Étapes** : 1. Noter `seasons/{teamId}` (Console) et le menu de saison. 2. **Mode avion**. 3. Rafraîchir. 4. Réseau OK, relire la Console.
- **Attendu** : `seasons/{teamId}` **strictement inchangé** ; saisons locales inchangées.
- [ ] OK [ ] KO

### CT-18.2 — Équipe sans nœud `seasons/`  📱🔥 `#174`
- **Prérequis** : équipe de test dont `seasons/{teamId}` n'existe pas.
- **Étapes** : 1. Rafraîchir.
- **Attendu** : **aucune écriture** en RTDB (pas de seed S1–S3) ; cache local des saisons vide ; le sélecteur n'affiche que « Tout l'historique ».
- **Constat recette 20/12** : KO. Aucune écriture en base, mais les saisons restent présentes en local (cache non vidé).
- [ ] OK [ ] KO

### CT-18.3 — Plus d'outil « seed saisons »  📱🧰 `#174`
- **Étapes** : 1. Ouvrir l'écran Debug. 2. `grep -rn "seedInitialSeasons" app/src`.
- **Attendu** : plus d'entrée « seed saisons » ; aucune occurrence dans le code.
- [ ] OK [ ] KO

### CT-18.4 — Nouvelle saison : bouton selon le rôle  📱 `#30`
- **Étapes** : 1. Onglet Équipe en Membre, Admin, Leader.
- **Attendu** : bouton visible uniquement pour le Leader.
- [ ] OK [ ] KO

### CT-18.5 — Nouvelle saison : confirmation et annulation  📱🔥🎯 `#30`
- **Étapes** : 1. Appuyer sur le bouton › refuser la confirmation. 2. Recommencer › confirmer.
- **Attendu** : refus = rien ne change ; confirmation = saison en cours close à la fin de la journée, nouvelle le lendemain ; avertissement « définitif » lisible.
- [ ] OK [ ] KO

### CT-18.6 — Nouvelle saison sur équipe avec saisons  📱🔥 `#174` `#228` `#30`
- **Prérequis** : C-Leader.
- **Étapes** : 1. Profil › Équipe › **Démarrer une nouvelle saison** › confirmer. 2. Console : `seasons/{teamId}`. 3. Menu de saison.
- **Attendu** : saison courante **close** (fin de journée), nouvelle saison ouverte (lendemain) ; **historique intact** ; Room = RTDB ; l'Accueil reste **navigable immédiatement** (barre du bas, un seul retour).
- **Constat recette 20/12** : KO. L'Accueil bugue après la création de saison : la barre du bas ne permet plus d'y accéder, il faut plusieurs retours système.
- [ ] OK [ ] KO

### CT-18.7 — Nouvelle saison sur équipe sans saison  📱🔥 `#174` `#228` `#30`
- **Prérequis** : `seasons/{teamId}` absent.
- **Étapes** : 1. Démarrer une nouvelle saison.
- **Attendu** : création de la **saison n° 1**.
- **Constat recette 20/12** : OK, mais les wars créées avant la saison deviennent orphelines : voir « Première war : la saison 1 démarre automatiquement ».
- [ ] OK [ ] KO

### CT-18.8 — Première war : la saison 1 démarre automatiquement  📱🎯
- **Étapes** : 1. Créer puis valider la première war de l'équipe (par n'importe quel roster). 2. Menu de saison, `seasons/{teamId}`.
- **Attendu** : dès que la première war est validée, la **saison 1 démarre automatiquement** et la war y est rattachée ; aucune war **orpheline** sans saison.
- **Prérequis** : équipe **sans aucune saison**.
- **Constat recette 20/12** : Cf. CT-18.7 : les wars créées avant la première saison sont aujourd'hui orphelines.
- [ ] OK [ ] KO

### CT-18.9 — Nouvelle saison indisponible pendant une war en cours  📱🔥🎯
- **Étapes** : 1. Avec une war en cours, Équipe › chercher « Démarrer une nouvelle saison ». 2. Idem sur A2 (autre rôle).
- **Attendu** : l'action est **indisponible pour tout le monde** (bouton masqué ou désactivé avec explication) tant qu'une war est en cours.
- [ ] OK [ ] KO

### CT-18.10 — War validée le jour de création de saison  📱🎯
- **Étapes** : 1. Créer une nouvelle saison (effective le lendemain). 2. Le **même jour**, valider une war créée avant.
- **Attendu** : la war compte pour la saison qui vient de se terminer (la nouvelle saison commence le lendemain) ; elle apparaît dans une seule saison.
- [ ] OK [ ] KO

### CT-18.11 — Nouvelle saison hors-ligne  📱🔥 `#174` `#184`
- **Étapes** : 1. **Mode avion**. 2. Démarrer une nouvelle saison.
- **Attendu** : **popup fermée** + **toast d'échec** ; aucune écriture RTDB ; **Room inchangé** ; saison courante inchangée même après retour du réseau et rafraîchissement.
- **Constat recette 20/12** : KO. Le bouton Démarrer ne fait rien : il vaut mieux fermer la popup et afficher un toast d'erreur.
- [ ] OK [ ] KO

### CT-18.12 — Lecture `seasons/` en échec ≠ écrasement  🔥 `#228`
- **Prérequis** : provoquer l'échec de lecture (règle temporairement refusant la lecture, ou réseau coupé juste avant la lecture).
- **Étapes** : 1. Démarrer une nouvelle saison.
- **Attendu** : **rien écrit** en RTDB ni Room ; toast d'erreur ; `seasons/{teamId}` non écrasé par une « saison n° 1 ».
- [ ] OK [ ] KO

### CT-18.13 — Écriture refusée par les règles  🔥 `#184`
- **Étapes** : 1. Règle RTDB refusant l'écriture sur `seasons/`. 2. Démarrer une saison.
- **Attendu** : toast d'erreur, Room intact ; aucun écart entre l'app et la RTDB.
- [ ] OK [ ] KO

### CT-18.14 — Parcours nominal inchangé  📱 `#184`
- **Étapes** : 1. Réseau OK : nouvelle saison, migration, ajout d'allié, validation de war.
- **Attendu** : tout fonctionne comme avant, Room = RTDB.
- [ ] OK [ ] KO

---

## 19. Navigation, filtres et état

> **Périmètre** : Barre du bas, retours, mémoire de position, filtres Amicaux / Officiels, saison propagée, double lancement.

### CT-19.1 — Barre du bas : les cinq pôles  📱 `#22`
- **Étapes** : 1. Appuyer successivement sur Accueil, Wars, Stats, Classements, Profil.
- **Attendu** : chaque pôle s'ouvre, l'icône active est mise en évidence, aucun écran vide.
- [ ] OK [ ] KO

### CT-19.2 — Mémoire de position par pôle  📱
- **Étapes** : 1. Dans Wars, ouvrir une war puis une course. 2. Aller sur Stats, puis revenir sur Wars.
- **Attendu** : on retrouve l'écran où l'on s'était arrêté dans Wars (état conservé).
- [ ] OK [ ] KO

### CT-19.3 — Bouton retour depuis un pôle ≠ Accueil  📱 `#22`
- **Étapes** : 1. Aller sur Stats. 2. Retour système. 3. Retour système depuis l'Accueil.
- **Attendu** : 2 → Accueil ; 3 → l'app se ferme.
- [ ] OK [ ] KO

### CT-19.4 — Flèche ← des écrans de détail  📱 `#22`
- **Étapes** : 1. Ouvrir détail war, détail course, fiche circuit, fiche adversaire, fiche joueur, fiche tournoi. 2. Appuyer sur ← puis sur le retour système.
- **Attendu** : les deux gestes ramènent exactement à l'écran précédent.
- [ ] OK [ ] KO

### CT-19.5 — Retour prédictif (Android 14+)  📱🎯
- **Étapes** : 1. Dans un détail, amorcer le geste retour sans le terminer, puis annuler. 2. Le terminer.
- **Attendu** : pas de saut d'écran ni d'état perdu à l'annulation du geste.
- [ ] OK [ ] KO

### CT-19.6 — Loupe Annuaire : Accueil et Classements uniquement  📱 `#22`
- **Étapes** : 1. Vérifier la présence de la loupe sur les 5 pôles.
- **Attendu** : visible sur Accueil et Classements, ouvre l'Annuaire ; retour ramène au pôle d'origine.
- [ ] OK [ ] KO

### CT-19.7 — Mise en arrière-plan prolongée  📱🎯
- **Étapes** : 1. Ouvrir l'app sur un détail. 2. Basculer 10 min vers une autre app. 3. Revenir.
- **Attendu** : retour sur le même écran ; si le process est tué, retour sur l'Accueil sans crash ni boucle de splash.
- [ ] OK [ ] KO

### CT-19.8 — Filtre de saison propagé aux écrans enfants  📱 `#70`
- **Étapes** : 1. Choisir une saison ancienne dans Classements. 2. Ouvrir joueur, adversaire, circuit, « Voir tout ».
- **Attendu** : les enfants restent sur cette saison ; « Voir par période » repart sur la saison en cours.
- [ ] OK [ ] KO

### CT-19.9 — Filtre Amicaux / Officiels : dernière case verrouillée  📱🎯 `#103`
- **Étapes** : 1. Sur Accueil, Wars, Stats, Classements, Période : décocher Amicaux, puis tenter de décocher Officiels.
- **Attendu** : impossible de tout décocher, la dernière case cochée reste cochée, sur chacun des écrans.
- **Constat recette 20/12** : KO. Fonctionne sur Wars ; sur Accueil, Stats et Classements, tenter de décocher les deux vide l'écran (la case reste cochée).
- [ ] OK [ ] KO

### CT-19.10 — Filtre Amicaux / Officiels : non mémorisé, mais hérité  📱
- **Étapes** : 1. Décocher Officiels dans Classements. 2. Ouvrir une fiche joueur. 3. Quitter et rouvrir le pôle.
- **Attendu** : la fiche hérite du filtre ; la réouverture du pôle remet les deux cases cochées.
- [ ] OK [ ] KO

### CT-19.11 — Tout décoché / tout filtré  📱🎯
- **Étapes** : 1. Combiner saison vide + Officiels seul + curseur au maximum sur chaque pôle.
- **Attendu** : jamais d'écran blanc ni de crash ; message d'état vide à chaque fois.
- [ ] OK [ ] KO

### CT-19.12 — Double lancement et reprise rapide  📱🎯
- **Étapes** : 1. Lancer l'app, la quitter, la relancer aussitôt dix fois.
- **Attendu** : pas de doublon de synchro, pas de crash, splash relâché à chaque fois.
- [ ] OK [ ] KO

---

## 20. Affichage : langues, thèmes et écrans

> **Périmètre** : Langues, thème sombre/clair, petits écrans, plein écran, images, animations.

### CT-20.1 — Langue FR / EN  📱
- **Étapes** : 1. Passer le téléphone en anglais, parcourir toute l'app. 2. Revenir en français.
- **Attendu** : aucun texte en dur d'une autre langue, aucun libellé manquant (`???`), traductions complètes ; pluriels corrects (1 victoire / 2 victoires).
- **Constat recette 20/12** : KO. Tout n'est pas traduit.
- [ ] OK [ ] KO

### CT-20.2 — Autre langue système (ex. DE/ES)  📱
- **Étapes** : 1. Passer le téléphone dans une langue non prise en charge.
- **Attendu** : repli sur la langue par défaut (pas de crash, pas de clés brutes).
- [ ] OK [ ] KO

### CT-20.3 — Mode sombre / clair  📱
- **Étapes** : 1. Basculer le thème système, parcourir les écrans.
- **Attendu** : contrastes lisibles, pas de texte noir sur fond noir, logos/icônes visibles.
- [ ] OK [ ] KO

### CT-20.4 — Petits écrans et tablettes  📱🎯
- **Étapes** : 1. Petit téléphone (≈ 5″), puis tablette / pliable.
- **Attendu** : aucune zone inaccessible ; grilles lisibles ; boutons non masqués par la barre du bas.
- [ ] OK [ ] KO

### CT-20.5 — Zones tactiles  📱
- **Étapes** : 1. Utiliser « − / + » d'éclairs, ⓘ, cases Amicaux/Officiels au pouce.
- **Attendu** : cibles suffisamment grandes (~48 dp), pas de mauvais appui fréquent.
- [ ] OK [ ] KO

### CT-20.6 — Mode plein écran / encoche / barre de gestes  📱
- **Étapes** : 1. Appareil à encoche et navigation par gestes.
- **Attendu** : aucun contenu masqué par l'encoche ni la barre système (edge-to-edge).
- [ ] OK [ ] KO

### CT-20.7 — Images : logos d'équipes et avatars  📱🎯
- **Étapes** : 1. Parcourir listes avec équipes sans logo, avatars absents, URL invalide, mode avion.
- **Attendu** : repli propre (initiales / tag) ; pas d'image cassée ni de clignotement permanent.
- [ ] OK [ ] KO

### CT-20.8 — Animation Lottie : `onDismiss` une seule fois  📱🧰 `#204`
- **Étapes** : 1. Déclencher une animation à `iterations = 1`. 2. Observer le callback.
- **Attendu** : `onDismiss` appelé exactement une fois, à la fin de l'animation.
- [ ] OK [ ] KO

### CT-20.9 — `MKText` : taille retrouvée  📱 `#204`
- **Étapes** : 1. Texte long réduit, puis texte court (score qui change, cellule réutilisée au défilement).
- **Attendu** : la taille repart de `fontSize` nominal.
- [ ] OK [ ] KO

---

## 21. Robustesse : réseau, interruptions et système

> **Périmètre** : Réseau instable, portail captif, stockage plein, heure erronée, fuseaux, gros historique.

### CT-21.1 — Réseau instable (coupe / reprend)  📱🎯
- **Étapes** : 1. Pendant une saisie, alterner mode avion / réseau toutes les 5 s sur 1 min.
- **Attendu** : aucune course perdue ni dupliquée ; la synchro se rattrape à la reconnexion.
- [ ] OK [ ] KO

### CT-21.2 — Wi-Fi sans accès Internet (portail captif)  📱🎯
- **Étapes** : 1. Se connecter à un Wi-Fi sans Internet. 2. Rafraîchir, rechercher un joueur, démarrer une war.
- **Attendu** : échecs gérés par les messages prévus ; pas de chargement infini.
- [ ] OK [ ] KO

### CT-21.3 — Espace de stockage presque plein  📱🎯
- **Étapes** : 1. Remplir le stockage, tenter une synchro et un partage de tab.
- **Attendu** : erreurs gérées, pas de corruption de la base locale.
- [ ] OK [ ] KO

### CT-21.4 — Heure du téléphone erronée  📱🎯
- **Étapes** : 1. Régler la date en avance de plusieurs jours (ou en arrière). 2. Créer une war, valider, regarder les listes et la période.
- **Attendu** : ordre des wars cohérent ; pas de plantage ; noter le classement d'une war « du futur ».
- [ ] OK [ ] KO

### CT-21.5 — Changement de fuseau / heure d'été  📱🎯
- **Étapes** : 1. Changer le fuseau (ex. UTC → UTC+10). 2. Revisiter Période et regroupement par mois.
- **Attendu** : dates affichées cohérentes ; aucune war qui change de jour de façon incohérente dans les bornes de période.
- [ ] OK [ ] KO

### CT-21.6 — Gros historique  📱🎯
- **Prérequis** : équipe avec 200+ wars (ou compte de test volumineux).
- **Étapes** : 1. Ouvrir Wars, Stats, Classements, défiler vite, changer de saison.
- **Attendu** : fluidité acceptable, pas de ANR ni d'écran figé > 2 s ; mémoire stable.
- [ ] OK [ ] KO

---

## 22. Cas limites transverses

> **Périmètre** : Pseudos exotiques, doublons de pseudo, scores aux bornes.

### CT-22.1 — Joueur au pseudo exotique  📱🎯
- **Étapes** : 1. Joueur dont le pseudo contient emoji, accents, caractères asiatiques, espaces multiples ou 25+ caractères.
- **Attendu** : affichage correct partout (listes, tab, classements) ; recherche fonctionnelle ; pas de rupture de mise en page.
- [ ] OK [ ] KO

### CT-22.2 — Deux joueurs de même pseudo  📱🎯
- **Étapes** : 1. Équipe avec un membre et un allié homonymes.
- **Attendu** : distinction possible (tag/rôle) ; stats non fusionnées (identifiants distincts).
- [ ] OK [ ] KO

### CT-22.3 — Score exactement aux bornes  📱🎯
- **Étapes** : 1. Course gagnée 1-2-3-4-5-6 (61 pts) puis perdue 7-12 (21 pts). 2. War 12 courses toutes à 61 / toutes à 21.
- **Attendu** : score maximal 732 / minimal 252 pour 12 courses ; aucune valeur hors bornes, pas de dépassement d'affichage.
- [ ] OK [ ] KO

### CT-22.4 — Pseudo à plusieurs alias séparés par des slashs  📱🎯 `#79`
- **Prérequis** : joueur MKCentral dont le nom est `A / B / C` (ou `A/B/C`) ; un joueur mono-pseudo.
- **Étapes** : 1. Repérer ce joueur dans médaillon, line-up, listes de wars, classements, fiche joueur, détail de war.
- **Attendu** : seul le premier pseudo (`A`, espaces retirés) s'affiche partout ; mono-pseudo inchangé ; nom vide sans crash.
- [ ] OK [ ] KO

---

## 23. Sécurité Firebase (console)

> **Périmètre** : Auth anonyme, règles RTDB, parcours release.

### CT-23.1 — Auth anonyme activée  🔥 `#129`
- **Étapes** : 1. Console › Authentication › Sign-in method.
- **Attendu** : fournisseur **Anonymous** activé.
- [ ] OK [ ] KO

### CT-23.2 — Règles RTDB `auth != null`  🔥 `#129`
- **Étapes** : 1. Console › RTDB › Règles. 2. Simulateur : lecture et écriture **non authentifiées** sur `wars/...`, puis authentifiées.
- **Attendu** : règles `.read` / `.write` exigent `auth != null` ; non authentifié **refusé**, authentifié accepté.
- **Constat recette 20/12** : OK mais Firebase envoie toujours le mail « règles non sécurisées » : trouver comment le faire cesser (durcissement par équipe).
- [ ] OK [ ] KO

### CT-23.3 — Parcours complet sur build release  📱 `#129`
- **Étapes** : 1. Installer un **build release**. 2. Connexion, war en cours temps réel, historique, alliés, saisons, tags, outils Debug.
- **Attendu** : toutes les fonctions opérationnelles avec les nouvelles règles.
- [ ] OK [ ] KO

---

## 24. Parcours de bout en bout

> **Périmètre** : Scénarios complets à dérouler après les pôles : à faire en dernier.

### CT-24.1 — Premier lancement → première war validée  📱🎯
- **Prérequis** : app désinstallée puis réinstallée ; compte **C-Admin** ; réseau OK.
- **Étapes** : 1. Onboarding complet. 2. Connexion Discord. 3. Wars › « + » › adversaire › 6 joueurs › Démarrer. 4. Saisir 12 courses. 5. Valider. 6. Consulter Accueil, Wars, Stats, Classements.
- **Attendu** : aucune erreur ni écran blanc ; la war apparaît dans l'historique, l'Accueil, les Stats et les Classements avec des chiffres cohérents entre eux.
- [ ] OK [ ] KO

### CT-24.2 — Même war vue sur deux appareils en direct  📱🎯
- **Prérequis** : **A1** et **A2** sur la même équipe.
- **Étapes** : 1. A1 démarre une war. 2. Saisir 3 courses sur A1. 3. Observer A2 sans toucher. 4. Valider sur A1.
- **Attendu** : A2 voit la bannière « En direct » apparaître, le score évoluer course après course, puis la bannière disparaître à la validation ; la war est dans l'historique de A2 après synchro.
- [ ] OK [ ] KO

### CT-24.3 — War 12 courses avec pénalité, remplacement et éclairs  📱🎯
- **Étapes** : 1. Saisir 4 courses avec éclairs. 2. Remplacer un joueur. 3. Pénalité −15 à chaque camp. 4. Saisir les 8 dernières. 5. Valider. 6. Ouvrir le détail et générer le tab.
- **Attendu** : scores, pénalités (une seule déduction), éclairs, joueur remplacé (courses jouées entre parenthèses sur le tab) cohérents partout.
- **Constat recette 20/12** : KO. Les pénalités sont déduites plusieurs fois sur le tab, pour chaque équipe (−45 au lieu de −15). Le reste est correct.
- [ ] OK [ ] KO

### CT-24.4 — Annulation d'une war en cours  📱
- **Étapes** : 1. Démarrer une war, saisir 2 courses. 2. Plus d'actions › Annuler la war › confirmer. 3. Vérifier Accueil, Wars, Stats.
- **Attendu** : la war disparaît partout, aucune trace dans les stats ; le « + » réapparaît ; une nouvelle war démarre sans résidu de la précédente.
- [ ] OK [ ] KO

### CT-24.5 — Déconnexion puis reconnexion complète  📱
- **Étapes** : 1. Profil › Déconnexion. 2. Se reconnecter avec le même compte. 3. Comparer Accueil / Stats avec les captures d'avant.
- **Attendu** : toutes les données reviennent à l'identique après la synchro initiale.
- [ ] OK [ ] KO

### CT-24.6 — Fin de saison : nouvelle saison puis consultation  📱🔥🎯
- **Prérequis** : **C-Leader**, équipe de test.
- **Étapes** : 1. Équipe › Démarrer une nouvelle saison › confirmer. 2. Consulter le menu de saison partout. 3. Créer une war.
- **Attendu** : la saison précédente est close, la nouvelle est sélectionnée par défaut ; les stats « saison » repartent à vide ; la war créée est rattachée à la nouvelle saison. **Une war validée le jour même de la création de saison** (le changement prend effet le lendemain) compte pour la saison qui vient de se terminer.
- [ ] OK [ ] KO

---

## 25. Exactitude des statistiques (jeu de données) — itération suivante

> **Périmètre** : **Reporté** : à jouer quand le jeu de données sera plus robuste et représentatif des différents cas. Les cas « position moyenne / moyenne décimale / joueur remplacé » (anciennement § 12) y sont rattachés ; ils nécessitent un jeu de données adapté. Attendus détaillés : `docs/recette/test-data/ATTENDUS.md`.

### CT-25.1 — Joueur remplacé : stats war vs circuit  📱 `#181`
- **Prérequis** : joueur remplacé **après 4 courses**.
- **Étapes** : 1. Stats du joueur remplacé : bilan / winrate / points par war. 2. Stats **circuit** : Stats joueur, fiche Circuit, fiche Adversaire.
- **Attendu** : la war **n'entre pas** dans son bilan/winrate/points par war ; ses **4 courses comptent** dans les stats circuit.
- [ ] OK [ ] KO

### CT-25.2 — Aucune course non courue comptée  📱 `#181`
- **Étapes** : 1. En vue joueur, fiche Circuit d'un circuit couru par d'autres que lui dans la même war.
- **Attendu** : seules les courses réellement courues par lui sont comptées.
- [ ] OK [ ] KO

### CT-25.3 — Position moyenne fiche Circuit (joueur)  📱 `#160`
- **Prérequis** : positions 1 et 2 sur deux manches.
- **Étapes** : 1. Fiche Circuit en vue joueur.
- **Attendu** : **1,5**, pas « 0 ».
- [ ] OK [ ] KO

### CT-25.4 — Joueur remplacé : moyenne sur manches courues  📱 `#160`
- **Étapes** : 1. Fiche Circuit d'un joueur remplacé en cours de war.
- **Attendu** : la moyenne n'inclut que les manches courues (aucune dilution par des manches non courues).
- [ ] OK [ ] KO

### CT-25.5 — Fiche Circuit vue équipe : position décimale  📱 `#183`
- **Étapes** : 1. Fiche Circuit, vue **équipe**.
- **Attendu** : position moyenne d'équipe **décimale** (ex. 5,3), non arrondie à l'entier.
- [ ] OK [ ] KO

### CT-25.6 — Pilotes (Circuit et Adversaire) : tri sur position  📱 `#183`
- **Étapes** : 1. Fiche Circuit › Pilotes. 2. Fiche Adversaire › Pilotes.
- **Attendu** : positions décimales ; tri **croissant** sur la position moyenne **affichée** ; les deux écrans donnent la même logique.
- [ ] OK [ ] KO

### CT-25.7 — Jeu importé : volumes et saisons  📱🎯
- **Prérequis** : import des 3 jeux de wars, des saisons, `users` et `newAllies` effectué, synchro faite en **Larii**.
- **Étapes** : Pôle Wars : lire le titre pour « Tout l'historique » puis pour chaque saison ; menu de saison.
- **Attendu** : Titre : 52 wars (tout l'historique) ; S1 : 8, S2 : 20, S3 : 14, S4 : 10. Quatre saisons au menu, **S4 sélectionnée par défaut** (en cours). Saisons : Juin–Sept 2025 · Sept 2025–Mai 2026 · Mai–Oct 2026 · depuis le 19/10/2026.
- [ ] OK [ ] KO

### CT-25.8 — Bilan d'équipe par saison (Stats › Équipe)  📱
- **Prérequis** : Stats › Équipe, période « Saison » (1ᵉʳ onglet), filtres Amicaux + Officiels cochés.
- **Étapes** : Parcourir S1, S2, S3, S4 puis « Tout l'historique ».
- **Attendu** : V-N-D (winrate) — S1 : 3-1-4 (37,5 %); S2 : 11-2-7 (55 %); S3 : 6-1-7 (42,86 %); S4 : 6-1-3 (60 %); Historique : 26-5-21 (50 %). La barre proportionnelle suit ces valeurs.
- [ ] OK [ ] KO

### CT-25.9 — Score, amplitude, régularité et marges d'équipe  📱🎯
- **Prérequis** : Stats › Équipe.
- **Étapes** : Lire score moyen, amplitude min–max, régularité, marges de victoire et de défaite, en S4 puis en « Tout l'historique ».
- **Attendu** : S4 : moyenne 516 → écart affiché +48, min–max 419 – 589, régularité ± 53, marge de victoire +120, marge de défaite -93. Historique : moyenne 508 → +32, min–max 419 – 599, régularité ± 50, marge de victoire +116, marge de défaite -70. (Scores **bruts**, pénalités non déduites ; marges **nettes**.)
- [ ] OK [ ] KO

### CT-25.10 — Bilan de Larii (Stats › Individuelles) : wars jouées en entier seulement  📱🎯
- **Étapes** : Stats › Individuelles : relever « Wars jouées » et le bilan pour chaque saison.
- **Attendu** : S1 : 7 wars, 3-1-3 (42,86 %); S2 : 17 wars, 9-2-6 (52,94 %); S3 : 12 wars, 4-1-7 (33,33 %); S4 : 7 wars, 4-1-2 (57,14 %); Historique : 43 wars, 20-5-18 (46,51 %). Les wars où Larii a été remplacé, ou est entré en cours de route, n'y figurent **pas** (total équipe : 52, Larii en a 47 avec ≥ 1 course et 43 en entier).
- [ ] OK [ ] KO

### CT-25.11 — Larii : position moyenne, points par war, éclairs par war  📱
- **Étapes** : Stats › Individuelles : S4 puis « Tout l'historique ».
- **Attendu** : S4 : position moyenne 6,21, points/war 86, éclairs/war 0,29. Historique : position moyenne 6,25, points/war 85, éclairs/war 0,28, régularité ± 18, min–max 48 – 121. Position moyenne **décimale** (jamais « 0 », cf. CT-6.4).
- [ ] OK [ ] KO

### CT-25.12 — Contribution de Larii  📱🎯
- **Étapes** : Stats › Individuelles › « Ta contribution », « Tout l'historique ».
- **Attendu** : Part des points d'équipe ≈ 16,94 % (points de Larii 3685 / équipe 21747, wars entières) ; part des éclairs ≈ 14,12 % (12 / 85). Tolérance : ± 0,1 point (arrondis).
- [ ] OK [ ] KO

### CT-25.13 — Séries (équipe)  📱🎯
- **Prérequis** : Stats › Équipe › Records & séries ; Accueil › bandeau de série (vue Équipe).
- **Étapes** : Relever série en cours, records et « invaincu depuis », par saison. Un nul **en tête** est ignoré, un nul **dans** la série la coupe.
- **Attendu** : S1 : en cours +1, record V 1, record D 2, invaincu depuis 1 war(s); S2 : en cours -1, record V 4, record D 2, invaincu depuis 0 war(s); S3 : en cours +1, record V 2, record D 2, invaincu depuis 1 war(s); S4 : en cours +2, record V 2, record D 1, invaincu depuis 2 war(s); Historique : en cours +2, record V 4, record D 3, invaincu depuis 2 war(s). (En cours : + = victoires, − = défaites.) Accueil, saison S4 : flamme verte « Série de 2 victoires ».
- [ ] OK [ ] KO

### CT-25.14 — Top 6 / Bot 6 (manches parfaites / ratées)  📱🎯
- **Étapes** : Stats › Équipe › Records & séries, « Tout l'historique » puis chaque saison.
- **Attendu** : Historique : Top 6 = 8, Bot 6 = 4 ; par saison (Top/Bot) : S1 1/0, S2 2/2, S3 2/1, S4 3/1. Manches Top 6 : 10/09/2025 22:00 (course 5), 27/02/2026 20:15 (course 6), 27/02/2026 20:15 (course 8), 30/05/2026 20:45 (course 4), 24/06/2026 21:15 (course 3), 07/11/2026 22:15 (course 10), 14/11/2026 20:30 (course 4), 16/11/2026 20:45 (course 3). Manches Bot 6 : 17/11/2025 20:00 (course 8), 24/02/2026 20:30 (course 9), 10/07/2026 20:45 (course 3), 02/11/2026 21:30 (course 8). Parts affichées sommant 100 %.
- [ ] OK [ ] KO

### CT-25.15 — Manches gagnées et score moyen par manche (équipe)  📱
- **Étapes** : Stats › Équipe, S2 puis « Tout l'historique ».
- **Attendu** : S2 : 58,33 % de manches gagnées (> 41), score moyen par manche 42 → écart (2 × (42 − 41) = 2). Historique : 55,93 %, score moyen par manche 42.
- [ ] OK [ ] KO

### CT-25.16 — Pénalités : points perdus et affichage  📱🎯
- **Étapes** : Stats › Équipe › « Points perdus en pénalités » par saison ; ouvrir les wars à pénalités de S2 (détail de war).
- **Attendu** : Points perdus (pénalités **subies**) : S1 65, S2 70, S3 50, S4 60, historique 245. Wars à pénalités en S2 (4) : 30/01/2026 21:15 nous 10+eux 15; 16/02/2026 20:30 nous 10; 10/04/2026 22:30 nous 20+nous 10; 10/05/2026 23:58 nous 20. Chaque pénalité déduite **une seule fois** du bon camp sur la carte de score.
- [ ] OK [ ] KO

### CT-25.17 — War gagnée en brut mais perdue après pénalité  📱🎯
- **Étapes** : Ouvrir 10/05/2026 23:58 et 11/11/2026 20:30 (liste Wars, détail).
- **Attendu** : 10/05/2026 23:58 : brut 496 – 488, pénalité nous 20, net -12 → **Défaite** (rouge) ; 11/11/2026 20:30 : brut 500 – 484, pénalité nous 20, net -4 → **Défaite** (rouge). Comptée comme défaite partout (liste, bilan, séries, Accueil).
- [ ] OK [ ] KO

### CT-25.18 — Matchs nuls, dont un après pénalité  📱🎯
- **Étapes** : Filtre « Nuls » du pôle Wars ; ouvrir les nuls.
- **Attendu** : 5 nuls : 05/08/2025 22:45 (492 – 492, pénalités 0/0), 16/02/2026 20:30 (497 – 487, pénalités 10/0), 21/03/2026 22:15 (492 – 492, pénalités 0/0), 24/06/2026 21:15 (492 – 492, pénalités 0/0), 07/11/2026 22:15 (492 – 492, pénalités 0/0). Écart « 0 » en blanc, pastille blanche, nul non compté comme victoire.
- [ ] OK [ ] KO

### CT-25.19 — Forme récente : 5 et 10 dernières wars (équipe)  📱🎯
- **Prérequis** : Stats › Équipe, période « 5 dern. » puis « 10 dern. », « Tout l'historique » ; Accueil › Momentum.
- **Étapes** : Relever winrate, score moyen, % de manches gagnées, éclairs/war et leurs flèches d'évolution.
- **Attendu** : 5 dernières : 4-0-1, winrate 80 % (+30.00 pt vs historique), score moyen 540 (+32 vs 508), manches gagnées 70 %, éclairs/war 2,00 ; 10 dernières : 6-1-3, winrate 60 % (+10.00 pt vs historique), score moyen 516 (+8 vs 508), manches gagnées 58,33 %, éclairs/war 1,80. Éclairs : évolution **sans couleur**.
- [ ] OK [ ] KO

### CT-25.20 — Classement des adversaires  📱🎯
- **Étapes** : Classements › Adversaires, « Tout l'historique » ; tri par nombre ; curseur « occurrences minimum » à 3 puis 6.
- **Attendu** : Les Singes en Balade : 11 wars, 4-1-6 (36,36 %); Dry Shell : 10 wars, 4-1-5 (40 %); Dash Team : 9 wars, 5-1-3 (55,56 %); Butiteam : 9 wars, 3-2-4 (33,33 %); Hades : 8 wars, 8-0-0 (100 %); Brigade Fantôme : 2 wars, 1-0-1 (50 %); Hades (id d'équipe) : 1 wars, 0-0-1 (0 %); adversaire inconnu : 1 wars, 0-0-1 (0 %); 6v6 Squad : 1 wars, 1-0-0 (100 %). Curseur à 3 : les adversaires à moins de 3 wars disparaissent ; à 6 : Les Singes en Balade, Dry Shell, Dash Team, Butiteam, Hades restent.
- [ ] OK [ ] KO

### CT-25.21 — Adversaires atypiques  📱🎯
- **Étapes** : Classements › Adversaires ; ouvrir les wars correspondantes (liste Wars).
- **Attendu** : Id d'équipe historique `3176` : affiché sous le nom de l'équipe Hades (niveau équipe, **à côté** du roster Hades `3929`, cf. B11) ; id `99999` : « Équipe inconnue » avec scores intacts ; id `123456789` : « 6v6 Squad » (wars amicales sans adversaire MKCentral). Dates : Hades (id d'équipe) 24/06/2025 22:30, adversaire inconnu 20/07/2025 21:15, 6v6 Squad 11/08/2025 22:00.
- [ ] OK [ ] KO

### CT-25.22 — Classement des circuits et seuil des podiums  📱🎯
- **Étapes** : Classements › Circuits ; Stats › Équipe › podium Circuits (tri par fois joué, winrate, score).
- **Attendu** : Plus joués : CC ×31, rDKP ×30, rSGB ×28. Circuits à moins de 3 manches (absents des podiums winrate / score, présents en tri « fois joué ») : SSS2 ×1, rAF2 ×1. Jamais joués : rDKP2, rKTB2. Jamais le même circuit en Top et en Flop.
- [ ] OK [ ] KO

### CT-25.23 — Fiche circuit CC (vue équipe)  📱
- **Étapes** : Classements › Circuits › CC.
- **Attendu** : Joué 31 fois ; manches gagnées 58,06 % ; score moyen de manche 43 ; éclairs 6. Somme des positions du circuit = somme des courses de la liste.
- [ ] OK [ ] KO

### CT-25.24 — Fiche circuit rDKP en vue joueur (Larii)  📱🎯
- **Prérequis** : Classements › Circuits › rDKP, sélecteur Joueur.
- **Étapes** : Lire « fois joué » et position moyenne ; comparer avec la vue Équipe.
- **Attendu** : Courses réellement courues par Larii : 26 (vue équipe : 30) ; position moyenne 7,92. Les manches d'une war où Larii a été remplacé comptent **uniquement** si c'est lui qui les a courues.
- [ ] OK [ ] KO

### CT-25.25 — Classement des joueurs, membres et alliés  📱🎯
- **Étapes** : Classements › Joueurs (Membres puis Alliés), « Tout l'historique ».
- **Attendu** : Wars jouées en entier (≥ 1 course) : Larii 43 (47), Aiko 30 (32), Guyal 29 (30), Marss 24 (28), Vava / Ahri / Spirit 22 (26), Spara 23 (25), Nosta 17 (22), Symen 14 (15). Sans aucune war : AFtt11, Louloutre, Zρh (membres sans war présents, alliés sans war à vérifier : absents ou à 0). Alliés listés : 10 dans la liste.
- [ ] OK [ ] KO

### CT-25.26 — Larii remplacé en cours de war  📱🎯
- **Étapes** : Ouvrir la war du 04/03/2026 20:45 ; fiche Larii ; fiche circuit d'un circuit couru par Larii dans cette war.
- **Attendu** : Larii a couru 4 courses sur 12 ; l'entrant a couru les 8 autres. La war est **exclue** de ses stats de war (wars jouées, winrate, points/war) mais ses 4 courses comptent dans ses stats de circuit. Sur le tab : « Larii (4) ».
- [ ] OK [ ] KO

### CT-25.27 — Larii entrant en cours de war  📱🎯
- **Étapes** : Ouvrir la war du 20/10/2025 21:45.
- **Attendu** : Larii a couru 5 courses (les dernières) ; même exclusion des stats de war ; ses courses comptent dans les circuits.
- [ ] OK [ ] KO

### CT-25.28 — Double remplacement dans une même war  📱🎯
- **Étapes** : Ouvrir la war du 07/11/2026 22:15 (détail, classement des joueurs, tab).
- **Attendu** : Joueurs et courses courues : Syan 5, Miku/Kirara/Jacopo 2, Nosta 5. Le joueur entré puis ressorti apparaît avec ses courses ; total équipe = brut 492.
- [ ] OK [ ] KO

### CT-25.29 — Bornes de saison à la minute près  📱🎯
- **Étapes** : Menu de saison S2 puis S3 ; ouvrir les wars du 10/05/2026 23:58 et du 11/05/2026 00:03.
- **Attendu** : La war du 10/05/2026 23:58 est en **S2** (dernière de la saison, résultat D), celle du 11/05/2026 00:03 en **S3** (première, résultat D) ; aucune n'est dans les deux ; S2 = 20 wars, S3 = 14. Même chose pour la war du 19/10/2026 20:30, première de S4.
- [ ] OK [ ] KO

### CT-25.30 — Deux wars le même jour (Voir par période)  📱🎯
- **Étapes** : Wars › Voir par période › Du 04/01/2026 Au 04/01/2026.
- **Attendu** : 2 wars (22:30, 23:30) : onglet Wars = ces 2 wars ; onglet Joueurs : Marss 1/2, Spara 1/2, Vava / Ahri / Spirit 1/2, Larii 2/2, Chris / Xooo 1/2, Aiko 1/2. Bornes en jours entiers (minuit → fin de journée).
- [ ] OK [ ] KO

### CT-25.31 — Période à cheval sur deux saisons  📱🎯
- **Étapes** : Wars › Voir par période › Du 10/05/2026 Au 11/05/2026.
- **Attendu** : 2 wars (celles de 23:58 et 00:03), 0-0-2 ; la plage couvre deux saisons sans doublon.
- [ ] OK [ ] KO

### CT-25.32 — Filtres Amicaux / Officiels  📱🎯
- **Étapes** : Pôle Wars et Stats : Amicaux seul, Officiels seul, puis les deux.
- **Attendu** : Amicaux : 42 wars (22-3-17) ; Officiels : 10 wars (4-2-4) ; par tournoi : ATLAS_LEAGUE 4 (2-1-1), EUROLEAGUE 1 (0-0-1), LOW_DIV_CUP 3 (1-1-1), MKC_FRONTIER 2 (1-0-1). Les wars de S1 sont toutes amicales. Les chiffres de Stats et Classements suivent le filtre.
- [ ] OK [ ] KO

### CT-25.33 — Wars à 6 ou 7 éclairs, un maximum par course  📱🎯
- **Étapes** : Ouvrir 04/03/2026 20:45, 28/08/2026 22:00, 13/09/2026 20:30 (détail, tuiles de courses).
- **Attendu** : 04/03/2026 20:45 : 6 éclairs, 28/08/2026 22:00 : 6 éclairs, 13/09/2026 20:30 : 6 éclairs. Jamais plus d'**un** éclair par course : les tuiles affichent une icône sans compteur ×N ; le total de la carte = somme des courses. Les autres wars en ont 0 à 5.
- [ ] OK [ ] KO

### CT-25.34 — Circuit répété dans une war  📱🎯
- **Étapes** : Ouvrir la war du 11/11/2026 20:30 ; fiche du circuit répété.
- **Attendu** : Circuit rCM joué deux fois dans la war ; la fiche circuit compte les **deux** manches.
- [ ] OK [ ] KO

### CT-25.35 — Équipe 2601 : un roster ou les deux (mode matrice + Multi-roster)  📱🎯
- **Prérequis** : Debug › Matrix avec 28695 (roster 4642) puis 20230 (roster 4217).
- **Étapes** : Dans chaque matrice : Accueil / Stats › Équipe en saison S4 puis « Tout l'historique » ; activer le Multi-roster, **redémarrer**, relire.
- **Attendu** : 4642 seul (matrice 28695) : 36 wars, 18-4-14 (50 %), score moyen 507 ; 4217 seul (matrice 20230) : 32 wars, 17-3-12 (53,12 %), score moyen 501 ; Multi-roster activé : 68 wars, 35-7-26 (51,47 %), score moyen 504. Par roster : S1 4642 6 / 4217 6 ; S2 4642 12 / 4217 10 ; S3 4642 10 / 4217 9 ; S4 4642 8 / 4217 7. Multi-roster : les wars des deux rosters s'additionnent sans doublon ; sortir de la matrice (retour Larii) restitue les stats de l'équipe 874.
- [ ] OK [ ] KO

### CT-25.36 — Joueur matrice 28695 (Sheidow / Useless) : stats individuelles  📱
- **Prérequis** : Matrice 28695.
- **Étapes** : Stats › Individuelles, « Tout l'historique ».
- **Attendu** : 31 wars entières, 15-3-13 (48,39 %), position moyenne 6,02, points/war 88, éclairs/war 0,68.
- [ ] OK [ ] KO

### CT-25.37 — Joueur matrice 20230 (Fraude) : stats individuelles  📱
- **Prérequis** : Matrice 20230.
- **Étapes** : Stats › Individuelles, « Tout l'historique ».
- **Attendu** : 28 wars entières, 14-3-11 (50 %), position moyenne 6,06, points/war 87, éclairs/war 0,43.
- [ ] OK [ ] KO

### CT-25.38 — Matrice 16304 (Hope) : joueur sans avatar, roster 4031  📱🎯
- **Prérequis** : Debug › Matrix avec 16304 (Hope : aucun Discord lié, aucun avatar).
- **Étapes** : Accueil, Profil › Joueur, Profil › Équipe › Membres, Classements › Joueurs, détail d'une war, Stats › Individuelles (« Tout l'historique »).
- **Attendu** : Initiales à la place de la photo partout, aucune image cassée ni crash ; équipe Silent Whisper (3240) avec 6 membres et 6 alliés ; 28 wars entières, 13-4-11 (46,43 %), position moyenne 6,04, points/war 88, éclairs/war 0,39. Rôle : Leader (2).
- [ ] OK [ ] KO

### CT-25.39 — Matrice 54894 (mattias08) : joueur sans avatar, roster 4031  📱🎯
- **Prérequis** : Debug › Matrix avec 54894 (mattias08 : Discord sans avatar).
- **Étapes** : Accueil, Profil › Joueur, Profil › Équipe › Membres, Classements › Joueurs, détail d'une war, Stats › Individuelles (« Tout l'historique »).
- **Attendu** : Initiales à la place de la photo partout, aucune image cassée ni crash ; équipe Silent Whisper (3240) avec 6 membres et 6 alliés ; 25 wars entières, 11-4-10 (44 %), position moyenne 7,04, points/war 73, éclairs/war 0,60. Rôle : Membre (0).
- [ ] OK [ ] KO

### CT-25.40 — Équipe 3240 (roster 4031) : volumes et bilan  📱
- **Prérequis** : Matrice Hope (16304).
- **Étapes** : Pôle Wars et Stats › Équipe, chaque saison puis « Tout l'historique ».
- **Attendu** : 30 wars : S1 6 wars (2-1-3); S2 10 wars (6-1-3); S3 8 wars (3-1-4); S4 6 wars (3-1-2). Historique : 14-4-12 (46,67 %), score moyen 495 → écart +6, éclairs/war 2,27, Top 6 5, Bot 6 4, pénalités subies 270. Équipe d'exactement 6 membres : tout remplacement se fait avec un **allié**.
- [ ] OK [ ] KO

### CT-25.41 — Rôles importés et droits (matrice sur d'autres membres)  📱🎯
- **Étapes** : Profil › Équipe › Membres ; matrice sur Guyal (5052), puis Royal45 (7617).
- **Attendu** : Rôles (équipe 3240 : Hope Leader, les autres Membre) : Larii 18595 **Leader (2)**, Marss 13963 **Leader (2)**, Guyal 5052 et Nosta 26648 **Admin (1)**, tous les autres Membre (0). Guyal : peut créer une war et ajouter un allié, pas « Changer le rôle » ni « Nouvelle saison ». Royal45 : ni l'un ni l'autre (écart B45 : boutons encore visibles, cf. CT-17.13).
- [ ] OK [ ] KO

### CT-25.42 — Cohérences croisées sur tout le jeu  📱🎯🧰
- **Étapes** : Pour 5 wars au choix : lire score hôte, score adverse, somme des points des joueurs, écart ; comparer Accueil et Stats pour la même saison.
- **Attendu** : Brut hôte + brut adverse = **984** ; somme des points des 6 joueurs (hors remplacements : tous les joueurs de la war) = brut hôte ; écart net = `2 × brut − 984 − pénalités nous + pénalités eux` ; V + N + D = nombre de wars ; chaque place (1 à 12) unique par course ; Accueil (Équipe) et Stats (Équipe) donnent le **même** winrate et le même score moyen pour une saison donnée.
- [ ] OK [ ] KO

---

## 26. Mode 24 joueurs (24p) — hors périmètre v1

> **Périmètre** : **Le 24p n'est pas géré pour l'instant.** Ce pôle regroupe tous les cas 24p, à dérouler quand la fonctionnalité sera livrée.

### CT-26.1 — Validation d'une course 24p sans perte  📱 `#231` `#176`
- **Étapes** : 1. Éditer et valider une course dans une war 24 joueurs.
- **Attendu** : aucune position perdue.
- [ ] OK [ ] KO

### CT-26.2 — Saisie 24p : scores adverses conservés  📱 `#182`
- **Étapes** : 1. War 24p ; saisir les scores finaux des équipes adverses. 2. Saisir une nouvelle course (ou en éditer une).
- **Attendu** : les scores adverses saisis **ne sont pas supprimés**.
- [ ] OK [ ] KO

### CT-26.3 — Validation 24p : scores bruts stockés, nets affichés  📱🔥 `#182`
- **Prérequis** : war 24p avec pénalité.
- **Étapes** : 1. « Saisir & valider ». 2. Console : `wars/.../{id}` scores. 3. Consulter la cellule (historique, détail).
- **Attendu** : valeurs **brutes** stockées ; affichage **net** ; classement et écarts cohérents partout (historique, war en cours, détail).
- [ ] OK [ ] KO

### CT-26.4 — Écart et score adverse 24p  📱 `#182`
- **Étapes** : 1. Ouvrir une war 24p validée.
- **Attendu** : écart calculé sur le barème 24p ; **aucune** war 24p comptée « nul » par erreur.
- [ ] OK [ ] KO

### CT-26.5 — Victoire = top 2 net en 24p  📱 `#182`
- **Prérequis** : plusieurs wars 24p.
- **Étapes** : 1. Compter les victoires (hôte dans le **top 2** net) dans la liste. 2. Comparer au **bilan V/N/D** (Stats), au **winrate de forme** et aux **séries**.
- **Attendu** : mêmes victoires comptées partout.
- [ ] OK [ ] KO

### CT-26.6 — Identifiant d'équipe hôte du score  📱🔥 `#178` `#182`
- **Étapes** : 1. Valider une war 24p. 2. Console : `WarScore` de l'hôte.
- **Attendu** : `teamId` du score hôte = **rosterId hôte** de la war (jamais `"null"`).
- [ ] OK [ ] KO

### CT-26.7 — Stats circuits : liste mixte 12p / 24p  📱 `#120`
- **Étapes** : 1. Équipe avec wars 12p **et** 24p sur un même circuit. 2. Fiche Circuit et classement Circuits.
- **Attendu** : chaque manche est comptée avec le barème de **sa** war (points, différence de score) ; pas de barème de la dernière war appliqué à toutes.
- [ ] OK [ ] KO

### CT-26.8 — Stats circuits : non-régression mono-mode  📱 `#120`
- **Étapes** : 1. Comparer classement Circuits 12p, 24p et stats circuits de la fiche avec les captures d'avant (§ 0.2).
- **Attendu** : valeurs strictement identiques.
- [ ] OK [ ] KO

### CT-26.9 — Détail de war 24p : boutons  📱
- **Étapes** : 1. War 24p : repérer « Générer le Tab (PDF) » et « Voir l'adversaire ».
- **Attendu** : pas de bouton Tab ; « Voir l'adversaire » présent.
- [ ] OK [ ] KO

### CT-26.10 — Course avec intermission (24p)  📱🎯
- **Prérequis** : war 24p avec intermission.
- **Étapes** : 1. Ouvrir la course.
- **Attendu** : seul le circuit d'arrivée est affiché, sans tag.
- [ ] OK [ ] KO

### CT-26.11 — 24p : carte de saisie des scores adverses  📱
- **Prérequis** : war 24p (seed ou compte de test ; la création 24p est désactivée dans l'UI).
- **Étapes** : 1. Après 12 courses, lire l'écran de fin.
- **Attendu** : carte « score final de chaque équipe adverse », bouton « Saisir & valider ».
- [ ] OK [ ] KO

### CT-26.12 — 24p : cohérence des scores  📱🎯
- **Étapes** : 1. Saisir des scores dont le total est incohérent. 2. Puis cohérents.
- **Attendu** : refus avec message en 1 ; enregistrement en 2 (cf. CT-26.2 à 10.4).
- [ ] OK [ ] KO

### CT-26.13 — 24p : égalité à la 2ᵉ place  📱🎯
- **Étapes** : 1. Saisir des scores faisant égaliser notre équipe avec la 2ᵉ / 3ᵉ.
- **Attendu** : règle de départage cohérente avec « top 2 net = victoire » ; noter le résultat observé.
- [ ] OK [ ] KO

### CT-26.14 — Wars 24p exclues des stats de war  📱🎯
- **Prérequis** : historique mêlant 12p et 24p.
- **Étapes** : 1. Comparer « Wars jouées » avec le nombre de wars 12p seulement.
- **Attendu** : le bilan ne compte que les 12p (stats de circuits : manche par manche selon la war, cf. CT-26.7).
- [ ] OK [ ] KO

---

## 27. Accessibilité — hors périmètre v1

> **Périmètre** : **L'accessibilité n'est pas gérée pour le moment.** Cas conservés pour plus tard.

### CT-27.1 — Police au maximum  📱🎯
- **Étapes** : 1. Taille de police et taille d'affichage au maximum. 2. Parcourir Accueil, Stats, saisie de course, Tab.
- **Attendu** : pas de texte coupé sur les actions essentielles ; défilement possible partout ; CT-27.3 respecté.
- [ ] OK [ ] KO

### CT-27.2 — TalkBack  📱🎯
- **Étapes** : 1. Activer TalkBack, parcourir boutons, tuiles de positions, interrupteurs.
- **Attendu** : éléments interactifs annoncés avec un libellé ; icônes utiles décrites ; ordre de focus logique.
- [ ] OK [ ] KO

### CT-27.3 — Tuiles fiche joueur : libellés lisibles  📱 `#197`
- **Étapes** : 1. Fiche joueur. 2. Police système à l'échelle 1 puis au maximum.
- **Attendu** : libellés sur 2 lignes entièrement visibles ; toutes les tuiles d'une grille gardent la même hauteur.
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
| n° 3.15 — Rafraîchir sans roster mkworld | remplacé → CT-3.13 | Rafraîchir sans roster : état inatteignable (l'inscription n'aboutit pas sans roster MKWorld) |
| n° 4.1 — War sans `id` | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 4.2 — `teamOpponent` / `index` mal typés | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 4.3 — `index` stocké en nombres | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 4.4 — Position non numérique dans une course | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 4.5 — Saison malformée | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 4.6 — Cache Room : entier non numérique | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 4.7 — Log, pas de crash | candidat à l'automatisation | Données corrompues extrêmement improbables : à automatiser plutôt que tester à la main |
| n° 5.1 — Joueur sans roster mkworld : pas de crash | remplacé → CT-3.13 | Accueil sans roster : l'app n'est pas utilisable sans roster MKWorld |
| n° 6.2 — Cellule à jour (Période et fiche Adversaire) | retiré | Cellules Période / fiche adversaire : wars terminées, non modifiables |
| n° 7.3 — Démarrer sans roster mkworld | remplacé → CT-3.13 | Démarrer sans roster : l'app n'est pas utilisable sans roster MKWorld |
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
- Ajouter au menu Debug : vider le DataStore, révoquer le token Discord (§ 0.4).
- Se procurer un **second compte Discord** (non lié / sans avatar) pour débloquer CT-3.2, CT-3.5, CT-3.12, CT-3.20, CT-3.16.
- Étoffer le **jeu de données** (`docs/recette/test-data/`) pour jouer le pôle « Exactitude des statistiques ».

---

## 30. Annexe C — Cas bloqués (N/A conservés)

> Cas toujours dans le cahier mais non exécutables aujourd'hui. Chacun indique ce qui le débloquerait. À rejouer dès que la condition est levée.

| Cas | Blocage | Pour le débloquer |
|---|---|---|
| CT-3.2, CT-3.5, CT-3.12, CT-3.16, CT-3.20 | Un seul compte Discord disponible, lié à MKCentral et avec avatar | Second compte Discord (non lié / sans avatar / autre joueur) |
| CT-3.13 | À vérifier : l'inscription semble échouer sans roster MKWorld | Compte MKCentral sans roster MKWorld |
| CT-8.3, CT-15.17 | Impossible de vider le DataStore | Outil Debug « vider le DataStore » (§ 0.4) |
| CT-3.17 | Impossible de révoquer le token Discord | Outil Debug « révoquer le token » (§ 0.4) |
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
| #22 | Refonte navigation 5 pôles | CT-16.1, CT-19.1, CT-19.3, CT-19.4, CT-19.6 |
| #23 | Écran Accueil / Dashboard | CT-6.8, CT-6.9, CT-6.13, CT-6.14, CT-6.15, CT-6.16 |
| #24 | Pôle Wars : flux war + historique | CT-7.4, CT-7.5, CT-7.7, CT-7.10, CT-7.13, CT-7.15, CT-9.5, CT-9.7 |
| #25 | Écran Statistiques Individuelles / Équipe | CT-14.5, CT-14.7, CT-14.16, CT-14.17, CT-14.18 |
| #26 | Écran Classements | CT-15.1, CT-15.2, CT-15.3, CT-15.4, CT-15.5, CT-15.6 |
| #27 | Fiches détail Adversaire et Circuit | CT-15.8, CT-15.9, CT-15.12 |
| #28 | Profil : identité et statistiques | CT-17.1, CT-17.4, CT-17.5, CT-17.7, CT-17.12 |
| #30 | Saisons : modèle et gestion depuis le profil | CT-18.4, CT-18.5, CT-18.6, CT-18.7 |
| #36 | Affinages StatsFullScreen | CT-14.7, CT-14.8, CT-14.11, CT-14.18 |
| #42 | Refonte AddWar | CT-8.5, CT-8.6, CT-8.7, CT-8.8, CT-8.10 |
| #43 | Refonte CurrentWar | CT-9.5, CT-9.6 |
| #44 | Refonte AddTrack | CT-11.1, CT-11.2, CT-11.3, CT-11.5, CT-11.6 |
| #45 | Refonte Actions de war | CT-9.7, CT-10.5, CT-10.10 |
| #46 | Refonte EditTrack | CT-11.16, CT-11.17 |
| #47 | Refonte TrackDetails | CT-7.15, CT-7.16 |
| #48 | Refonte WarDetails | CT-7.10, CT-7.11, CT-7.13, CT-7.14 |
| #49 | Refonte EditTab | CT-13.1, CT-13.2, CT-13.9 |
| #64 | Tops/bots adversaire | CT-14.15, CT-15.8, CT-15.12 |
| #65 | Classements : clic joueur → fiche | CT-15.13 |
| #67 | Repasses stats (sections, diffs) | CT-15.8, CT-15.12 |
| #68 | Sélecteur de période global | CT-14.6 |
| #69 | Classement des baggeurs | CT-14.17, CT-15.12 |
| #70 | Filtrage par saison | CT-6.18, CT-19.8 |
| #73 | Lenteurs au changement de sélecteur | CT-14.26 |
| #78 | Taux de participation | CT-7.24, CT-14.27 |
| #79 | Pseudo : premier alias seul | CT-22.4 |
| #80 | Voir par période | CT-7.21, CT-7.22, CT-7.23, CT-7.24 |
| #84 | Tab PDF : crash, remplaçants/pénalités | CT-13.10 |
| #85 | Refonte génération du Tab | CT-13.9, CT-13.10 |
| #87 | Bouton ⓘ des stats | CT-14.8 |
| #91 | Retours finaux avant MEP | CT-8.5, CT-14.6, CT-14.15 |
| #98 | Derniers résultats Moi/Équipe | CT-6.15 |
| #99 | Pourcentages à 2 décimales | CT-14.23 |
| #100 | Libellé « All-time » selon la saison | CT-6.12, CT-14.6 |
| #101 | Tag du circuit sous son nom | CT-11.30 |
| #102 | Top / Flop 3 cohérents | CT-14.15, CT-14.19, CT-14.20, CT-15.15 |
| #103 | Tournois officiels + filtre | CT-7.8, CT-7.9, CT-8.14, CT-8.15, CT-19.9 |
| #104 | Synchro multi-rosters | CT-4.1, CT-4.2, CT-4.3, CT-4.4, CT-4.5 |
| #105 | Tab via l'API HLorenzi | CT-13.3, CT-13.6, CT-13.7, CT-13.8 |
| #107 | Constantes métier (Role, sentinelle allié) | CT-17.15, CT-17.16, CT-17.17, CT-17.18 |
| #114 | Permission de notification | CT-5.3, CT-5.4, CT-5.5 |
| #116 | Écran « mise à jour requise » | CT-2.1, CT-2.2, CT-2.3 |
| #118 | Recherche joueurs : résultats obsolètes | CT-16.9, CT-16.10, CT-16.11, CT-16.13 |
| #120 | Mode 12/24 par manche | CT-26.7, CT-26.8 |
| #122 | Tab classique : adversaire non résolu | CT-13.17 |
| #124 | Synchro alliés avec id `"null"` | CT-3.14 |
| #129 | Règles Firebase + auth anonyme | CT-23.1, CT-23.2, CT-23.3 |
| #144 | Unification chaîne de synchro | CT-4.1, CT-4.4, CT-4.6, CT-4.7, CT-4.13 |
| #152 | Détails des tournois (API MKCentral) | CT-7.17, CT-7.18, CT-7.19, CT-7.20 |
| #156 | Debug : migration des wars officielles | CT-7.29 |
| #160 | Position moyenne joueur (« 0 ») | CT-6.4, CT-25.3, CT-25.4 |
| #161 | Pôle Wars : dernière war masquée | CT-7.3 |
| #163 | manageTransferts : rôles conservés | CT-4.18 |
| #164 | Nœud `tags/` indexé par roster | CT-4.20 |
| #165 | `listenToCurrentWar` sur `currentWars/{rosterId}` | CT-6.1, CT-9.1, CT-9.2, CT-9.3 |
| #166 | Accueil : `getCurrentWar` rosterId vide | CT-3.13, CT-6.1 |
| #169 | Positions : back annule la dernière | CT-11.4 |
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
| #202 | manageTransferts : multi-roster | CT-4.18 |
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

**Total : 96 tickets référencés.**

---

## 32. Synthèse de la recette

| Pôle | Cas | OK | KO | N/A |
|---|---|---|---|---|
| 2 Démarrage, mise à jour et compatibilité | 7 | | | |
| 3 Connexion Discord et inscription | 23 | | | |
| 4 Synchronisation et cohérence des données | 20 | | | |
| 5 Notifications | 8 | | | |
| 6 Accueil | 20 | | | |
| 7 Wars : historique, détails, tournoi et période | 29 | | | |
| 8 Création d'une war | 22 | | | |
| 9 War en cours : suivi, annulation et reprise | 9 | | | |
| 10 Pénalités et remplacements | 13 | | | |
| 11 Saisie et édition d'une course | 30 | | | |
| 12 Validation d'une war et scores (12p) | 9 | | | |
| 13 Tab (PDF) | 17 | | | |
| 14 Stats (Mes stats / Équipe) | 27 | | | |
| 15 Classements et fiches détaillées | 23 | | | |
| 16 Annuaire | 13 | | | |
| 17 Profil, équipe, rôles et droits | 22 | | | |
| 18 Saisons | 14 | | | |
| 19 Navigation, filtres et état | 12 | | | |
| 20 Affichage : langues, thèmes et écrans | 9 | | | |
| 21 Robustesse : réseau, interruptions et système | 6 | | | |
| 22 Cas limites transverses | 4 | | | |
| 23 Sécurité Firebase (console) | 3 | | | |
| 24 Parcours de bout en bout | 6 | | | |
| 25 Exactitude des statistiques (jeu de données) — itération suivante | 42 | | | |
| 26 Mode 24 joueurs (24p) — hors périmètre v1 | 14 | | | |
| 27 Accessibilité — hors périmètre v1 | 3 | | | |
| **Total** | **405** | | | |

- **Date de recette** : …  **Version testée** : …  **Testeur** : …
- **Décision** : [ ] Recette validée  [ ] Corrections à faire (voir KO)
