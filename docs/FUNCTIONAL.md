# Guide de l'application Stats MKWorld

> **Ton app de suivi et d'analyse des *wars* de Mario Kart World.**
> Ce guide s'adresse à toi, joueur ou joueuse de Mario Kart World qui dispute des matchs d'équipe. Il t'explique, pas à pas et sans aucun terme compliqué, à quoi sert l'application, comment t'y retrouver et comment profiter de toutes ses fonctionnalités. Aucune connaissance technique n'est nécessaire : si tu sais jouer une war, tu sauras utiliser l'app.

---

## Sommaire

1. [Bienvenue — à quoi sert cette application](#1-bienvenue--à-quoi-sert-cette-application)
2. [Le vocabulaire à connaître](#2-le-vocabulaire-à-connaître)
3. [Premiers pas — installation et connexion](#3-premiers-pas--installation-et-connexion)
4. [Se repérer dans l'application](#4-se-repérer-dans-lapplication)
5. [Le pôle Accueil — ton tableau de bord](#5-le-pôle-accueil--ton-tableau-de-bord)
6. [Le pôle Wars — tes matchs](#6-le-pôle-wars--tes-matchs)
7. [Le pôle Stats — tes performances en détail](#7-le-pôle-stats--tes-performances-en-détail)
8. [Le pôle Classements — comparer joueurs, adversaires et circuits](#8-le-pôle-classements--comparer-joueurs-adversaires-et-circuits)
9. [Le pôle Profil — toi, ton équipe et tes réglages](#9-le-pôle-profil--toi-ton-équipe-et-tes-réglages)
10. [L'Annuaire — rechercher un joueur ou une équipe](#10-lannuaire--rechercher-un-joueur-ou-une-équipe)
11. [Enregistrer une war, pas à pas](#11-enregistrer-une-war-pas-à-pas)
12. [Comprendre tes statistiques](#12-comprendre-tes-statistiques)
13. [Les fiches détaillées (adversaire, circuit, joueur)](#13-les-fiches-détaillées-adversaire-circuit-joueur)
14. [Le Tab (PDF) — le tableau de résultats à partager](#14-le-tab-pdf--le-tableau-de-résultats-à-partager)
15. [Rôles, saisons et réglages](#15-rôles-saisons-et-réglages)
16. [Questions fréquentes](#16-questions-fréquentes)

---

## 1. Bienvenue — à quoi sert cette application

**Stats MKWorld** est faite pour les équipes qui jouent à **Mario Kart World** en compétition, sur Nintendo Switch 2. Le jeu peut réunir jusqu'à **24 pilotes** sur une même course ; l'application connaît ses **48 circuits** (les circuits des coupes, les circuits rétro ajoutés et leurs variantes).

Quand ton équipe affronte une autre équipe dans un match organisé (une **war**), tu joues une série de courses et tu accumules des points. L'application te permet de :

- **Enregistrer chaque war**, course après course, pendant que tu joues ;
- **Retrouver l'historique** de tous tes matchs, avec le détail de chaque course ;
- **Analyser tes performances** et celles de ton équipe grâce à des statistiques claires ;
- **Comparer** les joueurs de ton équipe, les adversaires que tu rencontres et les circuits que tu joues ;
- **Générer un Tab (PDF)**, un tableau de résultats à partager avec ton équipe ou tes adversaires.

L'application ne suit **pas** ton classement solo ni tes parties classées : elle est entièrement centrée sur les **wars de ton équipe**.

**Ce qu'il te faut pour commencer :**

- Un **compte MKCentral** (le grand annuaire de la communauté Mario Kart, où sont enregistrés les joueurs et les équipes) ;
- Ton **compte Discord relié à MKCentral** : c'est par Discord que tu te connectes à l'application, qui retrouve alors automatiquement ton profil et ton équipe.

Si ces deux conditions sont remplies, tu es prêt·e. Sinon, crée d'abord ton compte MKCentral et relie-lui ton Discord.

---

## 2. Le vocabulaire à connaître

Voici les mots que tu croiseras dans l'application. Chacun est expliqué simplement. Tu peux revenir à cette section à tout moment.

| Mot | Ce que ça veut dire |
|---|---|
| **War** | Un match entre deux équipes organisées. Une war est composée d'une série de courses (12 en général). |
| **Course** | Une seule course, sur un circuit donné, à l'intérieur d'une war. |
| **12 joueurs** | Le format classique : **6 contre 6**. Ton équipe affronte **une** équipe adverse. C'est le mode principal de l'application. |
| **24 joueurs** | Le grand format : ton équipe affronte **trois** autres équipes en même temps. Les scores finaux se saisissent à la main. |
| **Position → points** | À chaque course, ta place d'arrivée rapporte des points. Une 1ʳᵉ place vaut plus qu'une 12ᵉ (voir le détail plus bas). |
| **Score** | Le total de points de ton équipe sur la war. On le compare à celui de l'adversaire. |
| **Écart** | La différence entre ton score et celui de l'adversaire. Positif (« +40 »), tu domines ; négatif (« -30 »), tu es mené·e. |
| **Pénalité** | Des points retirés à une équipe en sanction (par exemple −10, −15 ou −20). |
| **Shock** | L'objet **Éclair** récupéré en course. Très puissant : il rétrécit et ralentit tous les adversaires. Dans l'app, le **nombre de shocks obtenus** mesure la qualité du *bagging* (voir ci-dessous). Ce n'est **pas** une faute et cela **n'entre pas** dans le calcul du score. |
| **Bagging** | Rester volontairement à l'arrière pour récupérer des objets puissants — surtout l'éclair — et marquer gros en fin de course. C'est une vraie stratégie, aussi importante que de rouler devant. |
| **Front-running** | L'inverse du bagging : rouler devant et défendre la tête de course. |
| **Host** | Le joueur qui héberge la partie en ligne. S'il se déconnecte, la partie tombe. |
| **Équipe** | Ton clan, tel qu'il est enregistré sur MKCentral. Une équipe peut regrouper plusieurs *rosters*. |
| **Roster** | Une composition précise inscrite sur MKCentral. Une même équipe peut avoir plusieurs rosters (par exemple une équipe principale et une académie). Les wars sont rattachées à un roster. |
| **Tag** | L'identifiant court d'une équipe (quelques lettres), placé devant le pseudo des joueurs. Il change rarement. |
| **Tag de circuit** | Le diminutif d'un circuit utilisé par les joueurs (ex. `rDKP`, `MBC`). Il est affiché en petit et en italique sous le nom du circuit, partout où le circuit apparaît avec son image (sélection, courses jouées, podiums, classements, fiches). Pour une course avec intermission (24 joueurs), seul le circuit d'arrivée est affiché, sans tag. |
| **Allié** | Un joueur extérieur à ton équipe, venu jouer en renfort à la manière d'un invité. Il est enregistré comme allié (onglet Équipe ou profil du joueur) et peut ensuite être sélectionné pour une war. |
| **Saison** | Une période de jeu. L'application découpe l'histoire de ton équipe en saisons, et tu peux filtrer tes stats saison par saison. |
| **Winrate** | Le pourcentage de wars gagnées. Par exemple, 60 % de winrate = 6 wars gagnées sur 10. |
| **All-time** | « Depuis toujours », c'est-à-dire sur tout ton historique, sans limite de temps. Dans l'app, ce libellé n'apparaît plus tel quel : on parle de « Saison » quand une saison est sélectionnée, d'« Historique » quand « Tout l'historique » l'est. |

### Comment les points sont attribués

En **12 joueurs**, chaque place d'arrivée rapporte un nombre de points fixe. Au total, **82 points** sont distribués à chaque course.

| Place | Points | Place | Points |
|---|---|---|---|
| 1ʳᵉ | 15 | 7ᵉ | 6 |
| 2ᵉ | 12 | 8ᵉ | 5 |
| 3ᵉ | 10 | 9ᵉ | 4 |
| 4ᵉ | 9 | 10ᵉ | 3 |
| 5ᵉ | 8 | 11ᵉ | 2 |
| 6ᵉ | 7 | 12ᵉ | 1 |

Comme il y a 82 points par course, le score de l'adversaire se déduit tout seul : **score adverse = 82 × nombre de courses − ton score**. Sur une war de 12 courses, 984 points sont en jeu au total ; il faut donc dépasser **492** pour l'emporter (à égalité, c'est un match nul). Les **pénalités** viennent ensuite se retrancher : les scores affichés (historique, détail, war en cours, tab) sont toujours **pénalités déduites**, et chaque pénalité n'est déduite **qu'une seule fois**, en 12 comme en 24 joueurs.

En **24 joueurs**, comme trois équipes t'affrontent, l'application ne calcule pas les scores automatiquement : tu saisis à la fin le **score final de chaque équipe adverse**, et l'app établit le classement entre les équipes, pénalités déduites. Ton équipe **gagne** si elle termine dans les **deux premières**.

---

## 3. Premiers pas — installation et connexion

**Mise à jour obligatoire :** si ta version de l'app est trop ancienne, un message « Mise à jour nécessaire » s'affiche au lancement. « Mettre à jour » ouvre la page de l'app sur le Play Store, « Fermer » la quitte. Même sans réseau, cette vérification ne retient le démarrage que quelques secondes au plus.

Au tout premier lancement, l'application t'accompagne à travers quelques écrans de bienvenue. Laisse-toi guider : chaque étape est courte.

1. **Présentation** — Un rappel de ce qu'il te faut : un compte MKCentral et un Discord relié.
2. **Autoriser l'ouverture des liens** — Sur certains téléphones récents, l'app te propose d'ouvrir un réglage pour qu'elle puisse gérer la connexion. Suis simplement l'indication. Avant Android 12, la page s'affiche aussi, mais son bouton passe à la suite sans ouvrir de réglage.
3. **Autoriser les notifications** — Pour être prévenu·e quand tes données sont à jour. Tu peux accepter ou refuser ; si tu as déjà refusé de façon définitive, l'app n'insiste pas. Tu changeras d'avis plus tard dans les réglages. Dans tous les cas, tu passes ensuite à la connexion.
4. **Connexion Discord** — Appuie sur « Connexion ». L'app ouvre la page d'autorisation Discord habituelle. Tu autorises, et c'est tout.
5. **Récupération de ton profil** — L'application retrouve ton profil et ton équipe sur MKCentral à partir de ton Discord. Cette étape est automatique.
6. **Bienvenue !** — En cas de succès, tu es redirigé·e vers l'accueil au bout de quelques secondes.

**Si la connexion échoue :** l'app affiche une erreur avec un bouton **Recommencer** (qui te ramène à la connexion Discord) : Discord non relié à MKCentral, joueur introuvable, synchronisation de tes données qui n'aboutit pas (ton profil ou ton équipe non lus, ou délai dépassé), ou impossibilité de t'enregistrer comme membre de ton équipe. Si seuls les alliés, les adversaires, les wars ou les saisons n'ont pas pu être lus (et que tu as bien été enregistré·e comme membre), l'app s'ouvre avec les données lues. Tant qu'elle n'a pas réussi, l'app ne s'ouvre pas sur un accueil vide : au lancement suivant, tu repasses par l'inscription. Les causes les plus fréquentes sont : ton **Discord n'est pas relié à MKCentral**, un souci de **réseau**, ou un **serveur momentanément indisponible**. Vérifie d'abord que ton compte Discord est bien lié sur MKCentral, puis réessaie.

Au retour de Discord, tu reviens dans la même fenêtre de l'app : le retour système ne ramène pas à un écran de connexion précédent.

Un lien de retour Discord que l'app n'attend pas (déjà utilisé, ou d'une demande faite ailleurs) est ignoré : l'app démarre normalement. Si aucune application du téléphone ne peut ouvrir la page demandée (navigateur, réglages), un message te le dit.

Tu n'as **rien d'autre à configurer** : ni mot de passe, ni saisie manuelle de ton pseudo. Tout est récupéré depuis MKCentral.

---

## 4. Se repérer dans l'application

L'application est organisée en **cinq pôles**, accessibles par la **barre en bas de l'écran**. Chaque pôle regroupe un type d'usage :

| Pôle | Ce que tu y trouves |
|---|---|
| **Accueil** | Ton tableau de bord : l'essentiel en un coup d'œil (forme du moment, war en cours, derniers résultats). |
| **Wars** | Tous tes matchs : créer une war, suivre celle en cours, consulter l'historique et les détails. |
| **Stats** | Tes performances et celles de ton équipe, en profondeur. |
| **Classements** | Comparer les joueurs de ton équipe, les adversaires et les circuits. |
| **Profil** | Ton identité, ton équipe, les rôles et tous les réglages. |

**Passer d'un pôle à l'autre** : appuie sur l'icône correspondante dans la barre du bas (ses libellés, y compris pour l'accessibilité, suivent la langue du téléphone : français ou anglais). L'application garde en mémoire où tu en étais dans chaque pôle.

**Orientation** : sur téléphone, l'app reste en portrait. Sur tablette et pliable ouvert, à partir d'Android 16, le système ignore ce verrou : l'app pivote, sans mise en page dédiée.

**La loupe 🔍 (Annuaire)** : en haut des écrans **Accueil** et **Classements**, une icône de recherche ouvre l'**Annuaire** (titré « Registre » dans l'app), qui te permet de chercher n'importe quel joueur ou n'importe quelle équipe de MKCentral (voir le [chapitre 10](#10-lannuaire--rechercher-un-joueur-ou-une-équipe)).

**Le bouton retour** : sur les écrans de détail (une war, un circuit, un profil…), une flèche **←** en haut à gauche te ramène à l'écran précédent. Le bouton retour de ton téléphone fait la même chose. Depuis un pôle autre que l'Accueil, le retour te ramène d'abord à l'Accueil ; depuis l'Accueil, il ferme l'application.

**Le filtre par saison** : en haut de plusieurs écrans (Accueil, Wars, Stats, Classements), un **menu déroulant** te laisse choisir la saison à afficher. L'option « Tout l'historique » montre tout ; par défaut, c'est la **saison en cours** qui est sélectionnée. Changer de saison met à jour l'écran immédiatement. **La saison choisie est la même partout** : la changer dans un écran la change dans tous les autres.

---

## 5. Le pôle Accueil — ton tableau de bord

L'**Accueil** est ta page d'entrée : l'essentiel y est rassemblé pour te donner le pouls de ton équipe en quelques secondes. **Comment y accéder :** icône maison dans la barre du bas (c'est aussi l'écran affiché au lancement).

L'Accueil ne compte que les **wars 12 joueurs**, derniers résultats compris.

De haut en bas, tu y trouves :

1. **La carte de salutation** — « Salut, [ton prénom] », avec ta photo (ou tes initiales) et le nom de ton équipe (la carte n'est pas cliquable). Juste en dessous, un sélecteur **« Moi » / « Équipe »** te laisse choisir si le tableau de bord parle de **tes** performances ou de celles de **l'équipe**. Le basculement est instantané.

2. **La war en cours** — Si une war est en cours, une bannière verte **« En direct »** s'affiche avec l'adversaire, le score actuel, l'écart et le nombre de courses restantes. Appuie dessus pour **reprendre** la war là où tu l'avais laissée. En la quittant, tu retrouves l'Accueil tel que tu l'avais laissé (vue, filtres et position). (S'il n'y a aucune war en cours, cette bannière n'apparaît pas.)

3. **Le Momentum (ta dynamique)** — Un aperçu de ta forme récente. Tu peux choisir la fenêtre **« 5 dernières » ou « 10 dernières »** wars. Tu y vois (la courbe et l'indicateur d'évolution n'apparaissent qu'à partir de 2 wars) :
   - une **bande de pastilles** vertes (victoire), blanches (nul) et rouges (défaite) qui résume tes derniers résultats ;
   - une **petite courbe** de l'évolution de ton score (verte ou rouge selon que le winrate de la fenêtre est au-dessus ou au-dessous de ta moyenne, blanche s'il est égal) ;
   - un **indicateur d'évolution** de ta forme (une flèche ↗ verte ou ↘ rouge avec un pourcentage, « → 0 % » en blanc si rien ne change), qui compare ta forme récente à ta moyenne de la saison sélectionnée (« vs moyenne de la saison ») ou, avec « Tout l'historique », à ta moyenne globale (« vs moyenne globale »).

4. **Les chiffres clés** — Trois valeurs essentielles : ton **winrate**, ton **score moyen** en vue « Moi » (ou l'**écart moyen** en vue « Équipe ») et une troisième donnée (ta **position moyenne** en vue « Moi », ou le **pourcentage de courses gagnées** en vue « Équipe »). Sans aucune war jouée en entier, ton score moyen affiche « - ».

5. **La série en cours** — Si tu es sur une série de victoires (ou de défaites), un bandeau avec une **flamme** l'annonce : « Série de 4 victoires », avec le rappel de ton record. La flamme est verte pour une série de victoires, rouge pour une série de défaites.

6. **Les derniers résultats** — Les **3 dernières wars**, chacune cliquable pour ouvrir son détail ; elles suivent le sélecteur **Moi / Équipe** : en **Moi**, uniquement les wars que tu as jouées en entier (message « Tu n'as participé à aucune war sur cette période » si aucune) ; en **Équipe**, toutes les wars de l'équipe. Si la saison ou le filtre choisi ne contient aucune war, l'écran indique « Aucune war sur cette saison » (« Aucune war sur cette période » avec « Tout l'historique ») ; le message de bienvenue est réservé à une équipe qui n'a encore aucune war. Un joueur sans roster mkworld, quand aucune war n'est affichable, voit à la place un message dédié : il ne fait partie d'aucun roster Mario Kart World et est invité à rejoindre une équipe sur MKCentral, puis à utiliser « Rafraîchir les données » depuis son profil. Un lien **« Voir tout »** ouvre l'historique : filtré sur toi en vue Moi, celui de toute l'équipe (pôle Wars) en vue Équipe ; le filtre Amicaux / Officiels est repris dans les deux cas.

L'Accueil est **réactif** : une war qui se termine, est modifiée ou arrive par la synchro met à jour le tableau de bord et les cartes de war sans rouvrir l'écran.

En haut de l'écran, tu retrouves la **loupe** (vers l'Annuaire) et le **menu de saison** (pour filtrer tout le tableau de bord sur une saison précise).

### Wars amicales et wars officielles

Une war peut être rattachée à un **tournoi officiel** (Atlas League, Low-Div Cup, MKCentral Frontier, EuroLeague) au moment de sa création ; sinon elle est **amicale**. Les wars enregistrées avant cette fonctionnalité sont toutes amicales.

Sous les sélecteurs de l'Accueil, des Wars, des Stats, des Classements et de « Voir par période », deux cases **« Amicaux »** et **« Officiels »**, **cochées par défaut**, filtrent toutes les données de l'écran :

- les deux cochées : toutes les wars ;
- **Amicaux** seule : uniquement les wars sans tournoi ;
- **Officiels** seule : uniquement les wars de tournoi.

Il est impossible de tout décocher : la dernière case cochée reste cochée et l'écran n'est jamais vidé ni bloqué en chargement. Le filtre est **commun à l'Accueil, aux Wars, aux Stats et aux Classements** : changé sur l'un, il s'applique aux autres. Il n'est **pas enregistré** : après un redémarrage de l'app, les deux cases sont cochées. Un écran ouvert depuis un écran filtré (fiche d'un joueur, d'un adversaire ou d'un circuit, « voir tout », historique filtré sur un joueur, « Voir par période ») **reprend le filtre** de l'écran d'origine ; modifié dans un classement entier ouvert depuis une fiche, il ne change pas celui des pôles.

Les **informations officielles** des tournois viennent de **MKCentral** (les logos, eux, sont intégrés à l'app) : l'app récupère la **dernière saison** de chacun des quatre tournois au démarrage (tant qu'elle ne les a pas encore) puis à chaque synchronisation de nuit, donc une nouvelle saison apparaît toute seule.

**La fiche tournoi** (en appuyant sur le logo du tournoi dans la carte de score d'une war) présente le logo, le **nom officiel de la saison**, ses **dates** (« À partir du … » quand aucune date de fin n'est annoncée), l'organisateur et le mode, un bouton **« Voir sur MKCentral »**, puis la **description** et le **règlement** officiels, avec leurs titres, listes et liens cliquables. Ces textes sont publiés **en anglais** par les organisateurs : si ton téléphone est dans une autre langue prise en charge, l'app les **traduit automatiquement** (sur le téléphone, après un téléchargement unique du module de langue en Wi-Fi) et l'indique ; un bouton **« Voir l'original »** / **« Voir la traduction »** permet de basculer. Tant que la traduction n'est pas disponible (pas encore de Wi-Fi, langue non prise en charge), le texte anglais s'affiche. Le règlement n'apparaît pas s'il est identique à la description. Si les informations n'ont encore jamais pu être récupérées, la fiche l'indique.

---

## 6. Le pôle Wars — tes matchs

Le pôle **Wars** rassemble tout ce qui concerne tes matchs. **Comment y accéder :** icône drapeau dans la barre du bas.

En haut de l'écran, le sous-titre indique le **nombre de wars affichées** : il suit les filtres (saison, Amicaux / Officiels, résultat), ce n'est pas un total. À droite, un bouton **« + » (Créer une war)** te permet de lancer un nouveau match — il est réservé aux **Admins et Leaders** et disparaît tant qu'une war est déjà en cours (on ne peut suivre qu'une war à la fois). Il reste aussi masqué tant que l'app n'a pas pu lire la war en cours ou ton rôle (démarrage hors connexion, par exemple). Le détail de la création est expliqué au [chapitre 11](#11-enregistrer-une-war-pas-à-pas).

> **Où reprendre une war en cours ?** Ce n'est pas sur cet écran, mais depuis l'**Accueil** (la bannière verte « En direct »). L'historique des Wars ne montre que les wars **terminées**.

L'écran propose :

- **Des filtres de résultat** : « Tous » (par défaut), « Victoires », « Nuls », « Défaites ». Ils affinent la liste sans quitter l'écran. Ils suivent l'issue de la war : en 24 joueurs, finir dans les deux premiers est une victoire.
- **Le filtre « Amicaux » / « Officiels »** (cf. [chapitre 5](#wars-amicales-et-wars-officielles)).
- **L'historique complet** de tes wars, **regroupé par mois** et trié de la plus récente à la plus ancienne. Les deux formats (12 et 24 joueurs) apparaissent ensemble. Une war de tournoi affiche le **logo du tournoi** à côté de sa date. Appuie sur une war pour ouvrir son **détail**.
- **Un menu de saison** en haut pour n'afficher que les wars d'une saison donnée. Le compteur de wars s'ajuste à ta sélection, y compris au filtre de résultat (Victoires / Nuls / Défaites).
- **Un message d'état vide** quand la liste est vide : « Aucun résultat » si le filtre victoire / nul / défaite écarte toutes les wars, « Aucune war sur cette saison » (« Aucune war sur cette période » avec « Tout l'historique ») si la sélection n'a aucune war ou si le filtre Amicaux / Officiels les écarte toutes.

### Voir par période

En tête de l'historique, un bouton **« Voir par période »** ouvre un écran d'aide à la composition des équipes. Tu choisis **deux dates** (« Du » et « Au »), et l'app te montre, pour cette plage en **jours entiers** (de minuit le jour « Du » jusqu'à la fin du jour « Au » inclus, à l'heure de ton téléphone ; seules les wars **12 joueurs** comptent) :

- l'onglet **Wars** : toutes les wars de la période ;
- l'onglet **Joueurs** : le classement des joueurs ayant joué au moins une war **en entier** sur la période, avec le **nombre de wars jouées et le taux de participation**, le **score moyen** et le **nombre de shocks** de chacun (un joueur que l'app ne reconnaît pas y figure en « Joueur inconnu »). Comme dans les Stats, une war jouée en partie (remplacement) ne compte ni dans le nombre de wars, ni dans le score moyen ; elle compte en revanche dans le **taux de participation** (au moins une course courue). Un joueur sans aucune war entière n'est pas listé. Les shocks, eux, sont comptés.

Par défaut, la période couvre la **dernière saison commencée** (le jour où une nouvelle saison est lancée, c'est encore la précédente), ou, si ton équipe n'a aucune saison, **tout l'historique** (du jour de la première war à aujourd'hui), mais tu peux choisir n'importe quelles dates. Le calendrier parle la même langue que l'app (français, sinon anglais). C'est pratique pour décider qui aligner en fonction de qui a le plus joué récemment.

### Le détail d'une war

Depuis l'historique, appuie sur une war pour ouvrir son détail :

- **La carte de score** : ton équipe face à l'adversaire, avec la **différence de score** au centre (verte si tu gagnes, rouge si tu perds, blanche en cas de nul, surmontée du **logo du tournoi** si la war est officielle — appuie dessus pour ouvrir la **fiche du tournoi**), les **pénalités** éventuelles de chaque camp et le **total de shocks** de la war.
- **Le classement des joueurs** : chaque joueur avec ses points, **classés du meilleur au moins bon**, et son nombre de shocks le cas échéant.
- **Deux boutons** : **« Générer le Tab (PDF) »** (uniquement en 12 joueurs) pour créer un tableau de résultats à partager, et **« Voir l'adversaire »** pour ouvrir sa fiche détaillée.
- **Les courses jouées** : la liste des courses de la war, chacune cliquable pour voir le détail (circuit, positions, shocks).

### Le détail d'une course

Depuis le détail d'une war, appuie sur une course pour l'ouvrir :

- **Le circuit** joué, avec le score de la course et l'écart.
- **Les positions de chaque joueur**, avec le nombre de shocks obtenus si applicable (affiché « xn », 3 au maximum par joueur et par course).

Tant qu'une war **n'est pas encore validée**, son créateur peut **éditer** n'importe laquelle de ses courses (bouton « Éditer la course », depuis la war en cours, jamais depuis l'historique) : corriger le circuit, une position, ou le nombre de shocks (3 au maximum par joueur). Une fois la war validée, les courses ne sont plus modifiables.

---

## 7. Le pôle Stats — tes performances en détail

Le pôle **Stats** est le cœur analytique de l'application. **Comment y accéder :** icône graphe dans la barre du bas. Il présente tes performances de façon détaillée, avec deux angles de lecture au choix : **« Individuelles »** (toi) ou **« Équipe »** (le collectif).

> Toutes les statistiques portent aujourd'hui sur les **wars 12 joueurs**. Le mode 24 joueurs sera couvert plus tard.

En haut de l'écran, tu disposes de deux outils qui s'appliquent à **tout** l'écran :

- **Le sélecteur de période** : « Saison » / « 5 dern. » / « 10 dern. ». Il définit sur quelles wars les stats sont calculées. Le premier onglet prend toutes les wars de la saison choisie ; il s'appelle « Historique » quand le menu de saison est sur « Tout l'historique ».
- **Le menu de saison** : pour restreindre le calcul à une saison précise.

Ces deux réglages sont complémentaires : la saison choisit **quelles** wars comptent, la période prend les **dernières** parmi elles : en « Équipe », les 5 ou 10 dernières wars de l'équipe ; en « Individuelles », tout ce qui suit ta 5ᵉ ou 10ᵉ dernière war jouée **en entier** (celle-ci comprise), pour tout l'écran. Si tu en as joué moins, toute la sélection est prise. L'écran se met à jour immédiatement.

Voici ce que tu y trouves (le contenu s'adapte selon que tu es en « Individuelles » ou en « Équipe ») :

- **Le bilan** : ton **winrate** en grand, le décompte **Victoires / Nuls / Défaites** et une barre proportionnelle. Sur les périodes « 5 dern. » et « 10 dern. », une flèche ↗ / ↘ avec un pourcentage indique l'évolution du winrate (rien en « Saison » ni « Tout l'historique »).
- **Les indicateurs** : une grille de tuiles (score par war, position moyenne, régularité, marges, pénalités, shocks, taux de participation…). Beaucoup affichent une **flèche d'évolution** par rapport à la moyenne de toutes les wars **de la saison sélectionnée**. Chaque indicateur est expliqué au [chapitre 12](#12-comprendre-tes-statistiques).
- **Ta contribution** (en vue Individuelles) : la part des points de l'équipe que tu apportes, et ta part de shocks (ton poids dans le bagging collectif).
- **Forme & séries** puis **Records & séries** : ta dynamique du moment, tes meilleurs et pires passages, tes courses parfaites (Top 6) et complètement ratées (Bot 6).
- **La répartition des positions** (vue Individuelles seulement) : un histogramme montrant à quelles places tu finis le plus souvent.
- **Les podiums Circuits et Adversaires** : le Top 3 et le Flop 3 de tes circuits et adversaires, avec un choix de tri (par nombre de fois joué, par winrate ou par score).
  - Par **nombre de fois joué**, les deux lignes s'appellent **« Plus joués / Moins joués »** (circuits) ou **« Plus affrontés / Moins affrontés »** (adversaires) : c'est un classement de fréquence, pas de performance.
  - Par **winrate** ou **score**, seuls les circuits et adversaires joués **au moins 3 fois** sont classés, pour qu'un résultat isolé ne fausse pas le podium. Les **classements entiers** (« voir tout » des circuits et des adversaires) appliquent la même règle : triés par winrate ou score, ils masquent les éléments joués moins de 3 fois (message « pas de données » si aucun ne reste) ; triés par nombre de fois joué, ils les montrent tous. « Voir tout » reprend la période et le tri choisis.
  - Un même circuit, adversaire ou joueur (fiches circuit et adversaire) n'apparaît **jamais à la fois** dans le Top et dans le Flop. Pour les circuits et les adversaires, s'il n'y en a pas assez pour remplir une ligne, un message l'indique ; pour les pilotes et les baggeurs, le podium reste partiel et le Flop est masqué s'il est vide.
  - En vue **Individuelles**, les stats d'un circuit ne comptent que les courses **que tu as réellement courues**, et la **position moyenne** affichée est la vraie moyenne de tes places (ex. « 4,5 »). Le tri correspondant s'appelle alors **« Position »** et te classe sur cette position moyenne.
- **Contributeurs** et **Meilleurs baggeurs** (en vue Équipe) : le classement des joueurs de l'équipe selon leur part de points, puis selon leur part de shocks.

Sur beaucoup d'indicateurs, un petit **bouton d'information (ⓘ)** ouvre une explication en une phrase, pour ne jamais rester bloqué sur le sens d'une stat.

Un lien **« Résultats → »** te renvoie vers l'historique des wars filtré sur le joueur concerné.

En vue Équipe, comme sur l'Accueil, l'en-tête porte le nom de ton **roster** quand les stats n'en couvrent qu'un (Multi-roster désactivé, ou un seul roster Mario Kart World), sinon le nom de l'équipe. Un pseudo composé (« A / B ») n'affiche que le premier.

Quand la sélection entière (saison et filtre Amicaux / Officiels, quelle que soit la période) ne contient aucune war, l'écran affiche « Aucune war sur cette saison » (« Aucune war sur cette période » avec « Tout l'historique ») à la place des cartes, en vue Individuelle comme en vue Équipe. En vue Individuelle, le message suppose que tu n'as ni war jouée en entier **ni** course courue : avec des wars partielles seulement, les indicateurs de course s'affichent et la carte Bilan montre « - ».

---

## 8. Le pôle Classements — comparer joueurs, adversaires et circuits

Le pôle **Classements** te permet de comparer entre eux les joueurs, les adversaires et les circuits. **Comment y accéder :** icône barres dans la barre du bas.

L'écran propose trois onglets :

1. **Joueurs** — La liste de tous les joueurs, séparée en **Membres** (ceux de ton équipe) et **Alliés**. Pour chacun : nombre de wars jouées (en entier), **taux de participation** (wars avec au moins une course courue), winrate et score moyen. Appuie sur un joueur pour ouvrir ses **statistiques individuelles**.
2. **Adversaires** — La liste des équipes que tu as affrontées, avec le nombre de confrontations, le winrate face à elles et le score moyen. Appuie sur une équipe pour ouvrir sa **fiche détaillée**.
3. **Circuits** — La liste des circuits joués, avec le nombre de fois joué, le winrate et le score moyen. Appuie sur un circuit pour ouvrir sa **fiche détaillée**.

Quand un onglet n'a rien à lister, un message le dit : « Aucune war sur cette saison » (« Aucune war sur cette période » avec « Tout l'historique ») sans donnée, « Aucun résultat » si la recherche ou le curseur « Minimum » écarte tout, « Pas encore assez de données pour ce classement » si des entrées existent mais aucune n'atteint le nombre requis par le tri.

Sur chaque onglet, tu disposes de :

- **une recherche par nom** (sans tenir compte de la casse ni des accents) ;
- **un tri à trois choix** (par exemple : par nombre de fois joué, par winrate, par score) ;
- **le masquage des petits échantillons** : triées par winrate ou score, les entrées comptant moins de 3 occurrences sont masquées, comme dans le pôle Stats ;
- **le filtre Amicaux / Officiels** ;
- **un curseur « Minimum : N »** : il masque les entrées jouées moins de N fois, pour ne garder que celles où tu as assez de recul. Fais glisser le curseur pour choisir ton seuil ;
- **un menu de saison** en haut, pour restreindre le classement à une saison.

Toutes les listes se recalculent instantanément quand tu changes un réglage.

---

## 9. Le pôle Profil — toi, ton équipe et tes réglages

Le pôle **Profil** regroupe ton identité, celle de ton équipe et tous les réglages. **Comment y accéder :** icône utilisateur dans la barre du bas. Deux onglets : **« Joueur »** et **« Équipe »**.

### Onglet Joueur

- **Ta carte d'identité** : ta photo (ou tes initiales), ton pseudo, ton pays, ta **pastille de rôle** (Membre, Admin, Manager ou Leader, seulement si tu es dans un roster Mario Kart World de ton équipe) et ta bio. La fiche s'affiche d'abord avec les données enregistrées sur ton téléphone ; la pastille de rôle arrive ensuite (avec un réseau lent ou coupé, après quelques secondes), comme les boutons liés au rôle sur la fiche d'un autre joueur, elle-même chargée depuis MKCentral. Hors ligne, le rôle affiché est le dernier enregistré sur le téléphone. Une synchronisation (manuelle ou en tâche de fond), fiche ouverte, met à jour le rôle et le multi-roster sur place.
- **Tes informations** : ton équipe et son tag, ta date d'arrivée dans l'équipe, ton code ami, ton Discord, ta date d'inscription et ton rôle.
- **Tes réglages** :
  - **Rafraîchir les données** — Relance la récupération de tes infos (joueur, équipe, alliés, adversaires, wars, saisons) depuis MKCentral. En cas d'échec, un message « Échec de la synchronisation, réessaie plus tard » s'affiche et tes données locales sont conservées, rôles et joueurs engagés dans une war compris. C'est aussi le cas si MKCentral renvoie ton équipe sans aucun joueur. Un joueur sans roster Mario Kart World n'a pas ce message : la synchronisation s'arrête à l'équipe, la fenêtre de progression se ferme et la date de dernière synchronisation ne change pas. Le même message apparaît si seuls les alliés, les adversaires, les wars ou les saisons n'ont pas pu être lus : le reste est mis à jour, les données concernées restent celles déjà sur ton téléphone et la date de dernière synchronisation ne change pas. Les fiches MKCentral des alliés ont 5 s au total : au-delà, le message apparaît seulement si un allié jamais enregistré sur l'appareil n'a pas pu être lu ; une fiche isolée en erreur ne le déclenche pas (un tel allié apparaît à une synchro suivante). Une seule synchro tourne à la fois : si une autre est en cours, la tienne attend son tour. Sans réseau, la synchro est abandonnée 25 s au plus après son démarrage effectif : la fenêtre de progression se ferme et le message d'échec apparaît.
  - **Notifications** — Un interrupteur pour être prévenu·e quand tes données sont à jour. Si l'autorisation a déjà été refusée de façon définitive, ou si les notifications sont coupées dans le système (Android 12 ou moins), l'interrupteur propose d'ouvrir les réglages Android de l'app ; il s'allume dès que le système les autorise.
  - **Multi-roster** — Un interrupteur qui étend le calcul des stats à **tous** les rosters de l'équipe, plutôt qu'au tien seul. À chaque activation ou désactivation, une **popup** prévient qu'un **redémarrage** de l'app est nécessaire.
  - **Se déconnecter** — Après confirmation, te déconnecte et efface **toutes** tes données locales : profil, équipe, joueurs, wars, saisons, war en cours, réglages et connexion Discord. S'il reste une war à envoyer, la confirmation t'avertit qu'elle risque d'être perdue ; tu peux annuler ou te déconnecter quand même. La saison sélectionnée revient à la saison en cours. Si une synchronisation est en cours, la déconnexion attend qu'elle se termine avant d'effacer.
- **La version de l'application** et la date de la dernière synchronisation, en bas (absente tant qu'aucune synchro complète n'a réussi).

### Onglet Équipe

L'onglet s'affiche d'abord avec les données enregistrées sur ton téléphone ; les rôles à jour, les boutons puis les photos manquantes arrivent ensuite. Ton onglet Équipe se met à jour tout seul après une synchronisation, une bascule de rôle ou un ajout d'allié. Si ton équipe est introuvable sur l'appareil, l'onglet affiche « Équipe introuvable ».

- **La carte d'identité de l'équipe** : logo (ou tag), nom, tag, date de création et bio.
- **Les informations** : nombre de membres, d'alliés et date de création.
- **Deux sous-onglets « Membres » / « Alliés »** :
  - **Membres** : la liste des joueurs de l'équipe, avec leur **rôle réel** (Leader, Manager, Admin, Membre). Regroupés par roster si l'équipe en a plusieurs. Appuie sur un membre pour ouvrir sa fiche (si elle ne peut pas être chargée, un message et un bouton **Recommencer** s'affichent).
  - **Alliés** : la liste des renforts, plus un bouton **« Ajouter un allié »** (Admins et Leaders) pour en enregistrer un nouveau. Sans allié, la liste affiche « Aucun allié pour le moment ». Si l'enregistrement échoue, un message « Échec de l'ajout de l'allié » s'affiche, la fenêtre d'ajout se ferme et rien n'est ajouté (même chose depuis le profil d'un joueur). La recherche et ses résultats sont remis à zéro à chaque ouverture de la fenêtre (une recherche en cours est relancée si Android a fermé puis restauré l'app), depuis l'onglet Équipe de ton Profil (la fiche d'une équipe ouverte depuis l'Annuaire n'a pas de bouton d'ajout). Si ton rôle ne peut pas être lu (hors ligne), le même message s'affiche, depuis les deux points d'entrée ; s'il a baissé entre-temps, c'est « Ton rôle ne permet pas cette action ». Elle se lance à partir de 3 caractères : un loader s'affiche pendant la recherche, puis « Aucun résultat » s'il n'y a rien, ou un message d'erreur réseau. Les joueurs déjà membres de l'équipe ou déjà alliés n'apparaissent pas dans les résultats (exclusion par identifiant, jamais par nom).
- Si tu es **Leader**, un bouton **« Démarrer une nouvelle saison »** apparaît (voir le [chapitre 15](#15-rôles-saisons-et-réglages)).

Les **pastilles de rôle** ont chacune une couleur : **Leader** et **Manager** en or, **Admin** en bleu, **Membre / Allié** en blanc.

---

## 10. L'Annuaire — rechercher un joueur ou une équipe

L'**Annuaire** (écran titré « Registre ») te permet de chercher n'importe quel joueur ou équipe enregistré sur MKCentral, même en dehors de ton équipe. **Comment y accéder :** la **loupe 🔍** en haut des écrans Accueil et Classements.

Deux onglets :

- **Joueurs** — Tape un nom (à partir de **3 caractères**) : la recherche se lance après une courte pause de frappe, et seul le dernier terme tapé donne ses résultats. Un loader s'affiche pendant la recherche, puis le message « Aucun résultat » s'il n'y a rien ou un message d'erreur réseau (par exemple hors connexion) ; la recherche ne remonte que les premiers résultats, affine le terme pour cibler un joueur. Appuie sur un résultat pour ouvrir son profil. Depuis le profil d'un joueur qui n'est pas dans ton équipe, un Admin ou un Leader peut l'**ajouter comme allié**.
- **Équipes** — Cherche une équipe par nom ou par tag (ceux de l'équipe comme ceux de ses rosters) parmi les équipes déjà synchronisées sur ton téléphone (équipes Mario Kart World actives d'au moins 6 joueurs) ; la recherche ignore la casse et les accents. Appuie sur un résultat pour ouvrir son profil (rosters et joueurs) : les membres apparaissent avec leurs initiales, puis les photos s'affichent. Si la fiche ne peut pas être chargée, un message et un bouton **Recommencer** s'affichent. Une requête sans équipe correspondante affiche « Aucun résultat ». Les textes saisis dans les deux onglets sont conservés : au retour d'un profil, les champs et les listes filtrées sont retrouvés.

---

## 11. Enregistrer une war, pas à pas

C'est la fonctionnalité centrale de l'application : suivre une war en direct. Voici le parcours complet.

> **Qui peut créer une war ?** Les **Admins et Leaders**, dès qu'il n'y a **aucune war en cours** (le bouton reste masqué tant que l'app n'a pas pu le vérifier, hors connexion par exemple).

### Lancer une nouvelle war

Depuis le pôle **Wars**, appuie sur le bouton **« + » (Créer une war)** en haut à droite. Tu arrives sur un assistant en **trois étapes**, indiquées par une barre en haut : **1 · Adversaire → 2 · Joueurs → 3 · Récap**.

> Pour l'instant, la création se fait uniquement en **12 joueurs**. Le choix du format 24 joueurs sera réactivé plus tard.

### Étape 1 — Choisir l'adversaire

- Cherche l'équipe adverse dans le champ **« Rechercher une équipe / un tag… »**. La recherche ignore la casse et les accents et fonctionne aussi sur les noms de rosters ; « Aucun résultat » s'affiche si elle ne trouve rien. Si tu reviens à cette étape, ta recherche est conservée et la liste reste filtrée.
- **Ta propre équipe n'est pas proposée** si elle n'a qu'un roster ; si elle en a plusieurs, elle apparaît mais aucun des rosters dont tu fais partie n'est sélectionnable.
- Si aucune équipe n'est disponible sur le téléphone, un message t'invite à rafraîchir tes données depuis ton profil.
- Appuie sur l'équipe voulue.
  - Si elle n'a **qu'un seul roster**, il est retenu automatiquement et tu passes à l'étape suivante.
  - Si elle a **plusieurs rosters**, un petit sélecteur s'ouvre juste sous son nom : choisis le bon roster.

### Étape 2 — Composer ton équipe

- Sélectionne **exactement 6 joueurs** parmi ton roster (et tes alliés) ; avec l'option **Multi-roster** activée, parmi les joueurs de tous les rosters de l'équipe (l'option est relue à chaque ouverture de l'assistant). Une pastille verte ✓ apparaît sur chaque joueur choisi ; un compteur « n / 6 » suit ta progression.
- Un joueur **déjà engagé dans une autre war** encore en cours reste visible mais **grisé** : il n'est pas sélectionnable. La liste est actualisée à l'ouverture de l'assistant (en ligne). Une war terminée libère ses joueurs, même assistant ouvert ; hors ligne, un joueur peut rester grisé.
- Si ta liste (membres et alliés) compte moins de 6 joueurs disponibles, joueurs engagés non comptés, un message l'indique après le choix de l'adversaire (au bout de 5 s au plus).
- Ta saisie (adversaire, joueurs, tournoi) est conservée si tu passes l'appli en arrière-plan ou pendant une synchronisation.
- Si un joueur que tu avais choisi est engagé entre-temps dans une autre war, il est retiré de ta sélection et un message te prévient ; au Récapitulatif, tu reviens à l'étape Joueurs avec les autres joueurs toujours cochés.
- Dès que les 6 joueurs sont sélectionnés, l'assistant passe **automatiquement** à l'étape suivante. Pour changer la composition, appuie sur « Précédent » : la sélection des joueurs est vidée.

### Étape 3 — Récapitulatif

- Vérifie l'**adversaire** et ta **composition**.
- Choisis éventuellement le **tournoi** : « Aucun (amical) » est sélectionné par défaut, ou l'un des tournois officiels (avec son logo). Ce choix est **définitif** : une war terminée ne peut plus être modifiée, tournoi compris.
- Appuie sur **« Démarrer la war »** pour lancer le match. Si tu n'as pas de roster Mario Kart World ou si ton équipe est introuvable, un message l'explique et la war n'est pas lancée. Si la lecture de la war en cours est refusée par le serveur, le message « Impossible de lire la war en cours » s'affiche et la war n'est pas lancée. La war n'est pas non plus lancée si une war est déjà en cours pour ton roster (enregistrée sur l'appareil ou sur Firebase) ou si l'appli ne peut pas joindre Firebase (hors-ligne, lecture de ton rôle ou de la war en cours) : un message l'indique. Si ton rôle a baissé depuis l'ouverture de l'assistant, « Ton rôle ne permet pas cette action » s'affiche et rien n'est créé. Pendant la création, l'assistant est remplacé par un loader et le retour est sans effet, donc plusieurs appuis ne créent qu'une seule war. Si ton équipe n'a encore aucune saison, la **saison 1** démarre avec ta première war (à la date de cette war) ; si la lecture ou l'écriture des saisons échoue, la war n'est pas lancée et un message l'indique. De même, si l'envoi des joueurs échoue (connexion coupée pendant la création), la war n'est pas créée, les joueurs sont libérés et un message l'indique.

> **Bon à savoir :** si tu reviens en arrière dans l'assistant, la sélection de l'étape que tu rejoins est **remise à zéro** (revenir tout au début efface l'adversaire *et* la composition ; quitter le récapitulatif efface aussi le tournoi choisi). C'est voulu : quand tu recules, c'est pour refaire ton choix.

### La war en cours

Une fois la war lancée, tu arrives sur l'écran de suivi (si le serveur refuse la lecture de la war, il indique « Impossible de lire la war en cours » ; une war déjà affichée le reste, sans plus se mettre à jour, avec le message en tête d'écran ; « Recommencer » relance la lecture) :

L'écran s'affiche d'abord avec les joueurs connus du téléphone, puis se complète avec la composition enregistrée en ligne (remplacement ou allié ajouté depuis un autre appareil). Un remplacement, une annulation ou une validation fait sur ton téléphone n'est pas écrasé par une lecture en ligne plus ancienne. Hors ligne, un joueur remplacé sur un autre appareil peut rester affiché tant que la composition n'a pas été relue en ligne.

- **La carte de score** : ton équipe face à l'adversaire, la différence au centre (colorée, surmontée du **logo du tournoi** si la war est officielle, qui ouvre la **fiche du tournoi**), les pénalités éventuelles, le total de shocks et le **nombre de courses restantes**.
- **Les scores des joueurs** : chaque joueur avec ses points cumulés (et une pastille de shock si applicable).
- **Les actions** : un bouton principal **« Course suivante »** et un bouton **« Plus d'actions »**.
- **Les courses déjà jouées** : une grille de tuiles, une par course, avec le circuit, le score et les shocks. Appuie sur une course pour la revoir ou la corriger.

> **Tu as changé de téléphone, réinstallé l'app ou été déconnecté·e en pleine war ?** Pas de panique : si tu es bien la personne qui a créé la war, l'application **retrouve automatiquement** tes droits d'édition et tu peux reprendre la saisie.
>
> L'ancien téléphone suit la war enregistrée pour l'équipe dès qu'il l'affiche (Accueil ou war en cours) : il récupère les courses saisies ailleurs et oublie une war validée ou annulée. Exception : une saisie pas encore reçue par le serveur (hors ligne) est gardée. Si l'app a été fermée avant cet envoi, le téléphone garde sa version jusqu'à ta prochaine saisie sur cette war.

### Saisir une course

Appuie sur **« Course suivante »**. Un assistant t'accompagne :

1. **Circuit** — Cherche (sans tenir compte de la casse ni des accents) et choisis le circuit joué (« Aucun résultat » s'affiche si la recherche ne trouve rien).
2. **Positions** — La course ne se saisit qu'avec une composition de **6 joueurs** : sinon le message « Line-up incomplète » t'invite à actualiser tes données depuis ton profil. Saisis la position d'arrivée **joueur par joueur** : pour chaque joueur, appuie sur sa place (de 1 à 12). Les places déjà prises disparaissent de la grille. Après la dernière position, tu passes au résumé. Une erreur de saisie ? Le **retour** (bouton retour du téléphone ou flèche **←** en haut) annule la **dernière position saisie** : la place redevient libre et c'est de nouveau au joueur concerné. Répète-le pour annuler plusieurs positions, dans l'ordre inverse ; sans aucune position saisie, le retour te ramène à l'étape précédente. Le bouton **« Précédent »**, lui, revient directement à l'étape précédente et efface toute la saisie.
3. **Résumé** — L'app affiche le **score de la course** (calculé automatiquement) et te permet, pour chaque joueur, d'**ajouter ou retirer des shocks** (3 au maximum par joueur et par course) avec les boutons « − » et « + » (« − » est grisé à 0 éclair, « + » à 3). Appuie sur **« Confirmer »** pour enregistrer la course.

> En 24 joueurs, une étape **Intermission** s'ajoute (un second circuit enchaîné, optionnel).

### Corriger une course déjà saisie

Tu t'es trompé·e sur une place ou sur un nombre de shocks ? Tant que la war **n'est pas encore validée**, tu peux revenir sur n'importe quelle course enregistrée pour la corriger. Depuis la war en cours, sur l'appareil du créateur (jamais depuis l'historique), ouvre la course concernée puis appuie sur **« Éditer la course »**. Tu peux alors ajuster :

- le **circuit** joué (un champ de recherche filtre la liste, sans tenir compte de la casse ni des accents ; « Aucun résultat » s'affiche si rien ne correspond) ;
- les **positions** d'arrivée de chaque joueur (les places doivent rester toutes différentes) ;
- le **nombre de shocks** de chaque joueur.

Si la course n'existe plus au moment de confirmer, un message « Cette course n'existe plus » s'affiche.

En 24 joueurs, si tu changes le circuit, l'intermission de la course est conservée lorsqu'elle mène au nouveau circuit ; sinon elle est retirée sans message, et cet écran ne permet pas d'en saisir une.

Appuie sur **« Confirmer »** pour enregistrer tes corrections : le score de la war est recalculé automatiquement. Une fois la war validée, les courses ne sont plus modifiables.

### Plus d'actions : pénalités, remplacement, annulation

Le bouton **« Plus d'actions »** ouvre trois onglets :

- **Pénalités** — Applique une pénalité (−10, −15 ou −20) à ton équipe ou à l'adversaire. Choisis le montant et l'équipe visée, puis valide : les points sont déduits du score de l'équipe concernée. Sous la grille, **« Pénalités saisies »** liste les pénalités de la war en cours (écusson, équipe, montant) : le créateur peut en retirer une avec **« Retirer »**, sans confirmation, et les scores sont recalculés ; l'écran reste ouvert. Deux pénalités identiques se retirent une par une. Si le roster de la war n'est plus dans l'équipe enregistrée sur le téléphone, ton équipe apparaît comme « Équipe inconnue », ici comme sur le tab.
- **Remplacement** — Fais entrer un joueur du banc à la place d'un titulaire, en cours de war. Sélectionne le sortant et l'entrant, puis valide. Sans titulaire ou sans remplaçant à proposer, un message le dit. Indisponible une fois les 12 courses jouées (bouton grisé). Les entrants proposés viennent de tous les rosters si l'option **Multi-roster** est activée ; sinon du roster de la war et des alliés, comme à la création. Un entrant **déjà engagé dans une autre war** encore en cours reste visible mais **grisé** : il n'est pas sélectionnable (liste actualisée à l'ouverture, en ligne). Pendant l'envoi, « Remplacement en cours… » s'affiche ; en cas d'échec (hors ligne par exemple), un message « Échec du remplacement, vérifie ta connexion » apparaît et la composition affichée ne change pas. Si la connexion tombe en plein envoi, l'application demande aussitôt l'annulation de l'engagement de l'entrant : s'il part au retour du réseau, il est annulé dans la foulée.
- **Annuler la war** — Supprime définitivement la war en cours et toutes ses courses. L'onglet affiche un texte de confirmation ; un seul appui sur « Supprimer la war » supprime, sans dialogue. À utiliser si la war n'a finalement pas eu lieu.

### Valider la war

Quand les **12 courses** sont jouées :

- **En 12 joueurs**, le bouton principal devient **« Valider la war »** : appuie dessus pour l'enregistrer dans ton historique.
- **En 24 joueurs**, une carte apparaît pour **saisir le score final de chaque équipe adverse** ; le bouton devient **« Saisir & valider »**. L'app vérifie que le total des scores est cohérent avant d'enregistrer, et qu'aucun score adverse n'est resté vide.

Une fois validée, la war rejoint ton **historique** (pôle Wars) et l'écran de war en cours se libère : tu peux en créer une nouvelle. La validation fonctionne aussi **sans connexion** : la war est enregistrée sur ton téléphone et envoyée à l'équipe dès que tu es de nouveau connecté·e. Si l'application a été fermée entre-temps, l'envoi se fait à la synchronisation suivante (par exemple « Rafraîchir les données »), et la war reste dans ton historique. Se déconnecter avant cet envoi la perd : l'application t'en avertit avant de te déconnecter.

**Qui peut modifier la war en cours ?** Seul le **créateur** de la war peut ajouter ou éditer des courses, appliquer ou retirer une pénalité, remplacer un joueur et valider ou annuler. Les autres membres la suivent en lecture seule, sans ces boutons. (Les boutons demandent aussi que la war soit enregistrée sur l'appareil, et l'app ne la restaure que pour son créateur identifié : une war sans créateur enregistré n'est donc pas modifiable par tous.)

---

## 12. Comprendre tes statistiques

Cette section explique, en langage simple, **ce que veut dire chaque statistique**, comment la lire et comment t'en servir. Toutes portent sur les wars 12 joueurs. Rappels : une **war** = un match, une **course** = une course d'une war, le **winrate** = le pourcentage de wars gagnées, **all-time** = sur tout l'historique.

Tous les pourcentages sont **arrondis au centième** et affichés au même format partout, sans zéros inutiles : `50 %`, `33,5 %`, `33,33 %`. Quand des parts couvrent tout un ensemble (Top 6 / Bot 6), leur somme affichée fait **exactement 100 %**. La part de points d'un contributeur se calcule sur **ses propres wars entières** (ses points ÷ les points de l'équipe sur ces wars), sa part de shocks sur **toutes les wars où il a couru au moins une course** (ses shocks ÷ les shocks de l'équipe sur ces wars) ; les parts des contributeurs ne somment donc pas à 100 %.

Beaucoup de stats existent en deux versions selon l'angle choisi (« Individuelles » = **toi**, « Équipe » = **le collectif**). Quand la lecture diffère, c'est précisé.

### Les stats de bilan

- **Wars jouées** — Le nombre de wars prises en compte. En vue Individuelles, seule compte une war jouée **en entier** : si tu as été remplacé·e en cours de war, elle n'entre pas dans tes stats de war (bilan, winrate, points / war, parts de points, classement des contributeurs), mais les courses que tu y as courues — et seulement celles-là — comptent dans tes stats de course (position moyenne, répartition des positions, courses gagnées, Top 6 / Bot 6, circuits). Tous les **shocks** de ces courses comptent aussi (un éclair est lié à un circuit, pas à une war) : shocks / war, parts de shocks, classements de baggeurs. En « 5 dern. » / « 10 dern. », ces stats partent de ta 5ᵉ / 10ᵉ dernière war jouée en entier. Plus il est grand, plus tes autres stats sont fiables. Une stat calculée sur 3 wars est moins parlante que sur 40.
- **Taux de participation** — La part des wars de l'équipe où tu as couru **au moins une course**, remplacement compris. Il peut donc dépasser le rapport entre tes wars jouées et les wars de l'équipe. En « 5 dern. » / « 10 dern. », il porte sur les wars de l'équipe depuis ta 5ᵉ / 10ᵉ dernière war jouée en entier.
- **Winrate** — Le pourcentage de wars gagnées. 50 % = autant de victoires que de défaites ; au-dessus, tu gagnes plus que tu ne perds. Les matchs nuls comptent dans le total mais pas comme des victoires.
- **Victoires / Nuls / Défaites (V/N/D)** — Le décompte de tes résultats (affiché « V · N · D » en français, « W · T · L » en anglais ; les libellés « Tops » / « Bottoms », « Top 3 », « Bot 3 » des cartes de stats sont identiques dans les deux langues). Le résultat d'une war est déterminé par le **score final** (pénalités comprises), pas seulement par les places.
- **Points / war** (toi) — Tes points moyens par war. Plus c'est haut, mieux c'est.
- **Écart moyen** (équipe) — Ici, c'est l'**écart de score moyen** : positif (« +34 »), l'équipe domine en moyenne ; négatif, elle subit.

### Les stats de course

- **Position moyenne** (toi) — Ta place moyenne sur une course, affichée en **décimal**, arrondie à 1 décimale partout, sans zéro final (ex. « 4,5 » ; 6,18 s'affiche « 6,2 »), et calculée sur les courses que tu as réellement courues. Plus tu es **proche de la 1ʳᵉ place**, mieux c'est. C'est le seul cas où un chiffre **plus bas** est meilleur.
- **Score moyen par course** (équipe) — Les points moyens marqués par l'équipe sur une course, exprimés en écart. Plus c'est haut, mieux c'est.
- **Courses gagnées** — La part des **courses** remportées par l'équipe (en vue Individuelles : parmi celles que tu as courues). C'est utile pour repérer une équipe qui gagne les courses mais perd les wars serrées (ou l'inverse).
- **Répartition des positions** — Un histogramme montrant à quelles places tu finis le plus souvent. Concentré près de la 1ʳᵉ place = joueur de tête ; étalé = résultats variables.

### Les stats de régularité et de marge

- **Régularité** — À quel point tes scores sont constants d'une war à l'autre. Affichée en « ± X » : plus le chiffre est **bas**, plus tu es régulier·e ; plus il est haut, plus tu fais des hauts et des bas.
- **Amplitude du score (min – max)** — Ton pire et ton meilleur score sur la période (en vue Équipe, les écarts de points de l'équipe). Un grand écart signale des performances variables.
- **Moyennes de points** — Les scores et écarts moyens s'affichent avec au plus une décimale, sans être tronqués.
- **Marge moyenne de victoire** — De combien de points tu gagnes en moyenne **quand tu gagnes** (ex. « +45 »), arrondie à l'entier.
- **Marge moyenne de défaite** — De combien tu perds en moyenne **quand tu perds** (ex. « -30 »), arrondie à l'entier. L'idéal : gagner large et perdre serré.
- **Points perdus en pénalités** — Le total des points retirés à ton équipe par les pénalités. Un repère du « coût » cumulé des sanctions.

### Les séries

Toutes les séries sont calculées dans l'**ordre réel des wars** (par date).

- **Série en cours** — Combien de wars d'affilée tu as gagnées **ou** perdues, à partir de la plus récente. Un résultat inverse, ou un nul au milieu de la série, l'arrête ; un nul sur la war la plus récente est ignoré (la série précédente reste affichée).
- **Record de victoires** — Ta plus longue série de victoires consécutives (ton meilleur passage).
- **Record de défaites** — Ta plus longue série de défaites consécutives (ton pire passage).

### Top 6 et Bot 6

- **Top 6** — Une course où **les 6 joueurs de l'équipe occupent les 6 premières places** (1 à 6). C'est une course parfaite. Le compteur indique combien de fois c'est arrivé.
- **Bot 6** — L'inverse : les 6 joueurs occupent les 6 dernières places (7 à 12). Une course complètement dominée par l'adversaire.

Ce sont des cas **exacts** : une course répartie entre le haut et le bas du classement n'est ni un Top 6 ni un Bot 6. En vue Individuelles, seules comptent les courses que tu as courues.

### Le bagging et les shocks

- **Shocks / war** — Le nombre moyen d'**éclairs obtenus** (shocks) par war. C'est la mesure de ton *bagging* (rester à l'arrière pour farmer des objets puissants). Un éclair obtenu est compté même si tu ne l'utilises pas. Tous les shocks de tes courses comptent, wars partielles comprises : en vue Individuelles, la moyenne porte sur toutes les wars où tu as couru au moins une course.

  **À lire avec nuance :** un grand nombre de shocks veut dire que tu bagges beaucoup, ce qui est **précieux** pour l'équipe — mais ce n'est **pas** relié à ta position finale, et il n'y a **pas** de « baggeur attitré » : les rôles changent en pleine course (un joueur devant peut se mettre à bagger, un baggeur qui tire un bon objet peut remonter). C'est pourquoi aucune évolution n'est affichée pour cette stat : ni « plus » ni « moins » n'est forcément « mieux ». Et rappel : les shocks **n'entrent pas** dans le calcul du score. De même, une position moyenne basse ou des Bot 6 ne sont pas un mauvais signe pour un joueur qui bag.

### La contribution

- **Ta contribution** (toi) — La part des points de l'équipe que tu apportes toi-même. Dans une équipe de 6, une contribution « moyenne » tourne autour de 16-17 % ; nettement au-dessus, tu es un moteur de l'équipe. En « 5 dern. » / « 10 dern. », la part de points et la part de shocks portent sur ta période : elles peuvent différer de ta ligne du classement « Contributeurs », calculé sur les dernières wars de l'équipe.
- **Contributeurs** (équipe) — Le classement des joueurs par part de points apportés.
- **Meilleurs baggeurs** (équipe) — Le même principe, mais classé par part de shocks obtenus. Un joueur qui n'a que des wars partielles y figure (winrate « - »), pas dans les Contributeurs.

### La forme récente et son évolution

Plusieurs écrans comparent ta forme **récente** à la moyenne de toutes les wars **de la saison sélectionnée**, sous forme d'une flèche colorée avec un chiffre :

- pour le **winrate**, le **% de courses gagnées** et le **score** : une hausse est **bonne** (affichée en vert) ; la flèche du winrate n'apparaît que sur les périodes « 5 dern. » et « 10 dern. » ; en vue Équipe, le chiffre des tuiles « Écart moyen » et « Score moy./course » est la différence entre les deux écarts affichés (période choisie et toute la sélection) ;
- pour la **position moyenne** : une **baisse** est bonne (couleur inversée), puisqu'être plus proche de la 1ʳᵉ place est meilleur ; son écart s'affiche avec **une décimale** (ex. « +0,3 ») et disparaît s'il s'arrondit à 0 ;
- pour les **shocks** : le pôle Stats n'affiche aucune évolution.

**Petit échantillon :** si tu as joué moins de wars que la fenêtre demandée (par exemple 3 wars pour une fenêtre de 10), l'app affiche ce qu'elle a et **n'invente pas** d'évolution trompeuse.

---

## 13. Les fiches détaillées (adversaire, circuit, joueur)

Au-delà des chiffres globaux, l'application propose des **fiches dédiées** pour analyser un adversaire, un circuit ou un joueur en profondeur.

### La fiche d'un adversaire

**Comment y accéder :** depuis le pôle **Classements** (onglet Adversaires), ou depuis le détail d'une war (bouton « Voir l'adversaire »).

Tu y trouves tout ce que tu dois savoir avant de les affronter : le **nombre de confrontations** et la date de la dernière, le **bilan face à eux** (winrate coloré : rouge si tu es en dessous de 50 %, vert au-dessus), tes **5 dernières wars** contre eux, tes **séries** face à eux, ton **score / écart moyen** (en vue « Joueur », le score moyen et le winrate affichent « - » si tu n'as joué aucune war en entier contre eux), tes **shocks** contre eux (au total et par war ; en vue « Joueur », la moyenne porte sur toutes les wars contre eux où tu as couru au moins une course), ainsi que les **circuits qui te réussissent le mieux (ou le moins)** contre cette équipe. En vue Équipe, tu vois aussi quels **pilotes** et quels **baggeurs** de ton équipe performent le mieux face à eux : leur « Joué » compte les wars où ils ont couru au moins une course ; la position et le winrate des pilotes, comme les shocks et la part des baggeurs, portent sur toutes leurs courses (part rapportée à tous les shocks de l'équipe contre cet adversaire). Tout en bas, l'**historique** de tes wars contre cet adversaire.

Un sélecteur **« Joueur » / « Équipe »** te laisse voir ces stats de ton point de vue personnel ou de celui du collectif.

Les podiums de **circuits** (fiche adversaire) et d'**adversaires** (fiche circuit) suivent les mêmes règles que ceux du pôle Stats : classés par winrate ou score seulement à partir de **3 courses**, libellés « Plus / Moins joués » pour le tri par nombre de fois joué, et jamais le même élément dans le Top et le Flop (un message s'affiche s'il n'y en a pas assez). Ce seuil vaut aussi pour la liste entière des circuits contre un adversaire, qui reprend la vue et le tri choisis sur la fiche. En vue « Joueur », le tri des circuits par score s'appelle **« Position »** : il te classe sur ta position moyenne.

### La fiche d'un circuit

**Comment y accéder :** depuis le pôle **Classements** (onglet Circuits).

Elle rassemble tout sur un circuit : le **nombre de fois joué**, ta **performance** (winrate de course, coloré selon un seuil), le **score moyen** de l'équipe, ta **position moyenne** (« - » si tu n'as jamais couru ce circuit), tes **shocks**, la **répartition des positions** sur ce circuit, et — en vue Équipe — quels **pilotes** et **baggeurs** de ton équipe brillent sur ce circuit, ainsi que les **adversaires** rencontrés dessus. Utile pour décider quels circuits privilégier ou éviter.

### La fiche statistique d'un joueur

**Comment y accéder :** depuis le pôle **Classements** (onglet Joueurs) en appuyant sur un joueur.

Elle affiche les **mêmes statistiques que l'onglet « Individuelles » du pôle Stats**, mais pour le joueur choisi : son bilan, ses indicateurs, ses séries, sa répartition de positions, ses meilleurs circuits et adversaires. Un lien **« Résultats → »** ouvre l'historique des wars de ce joueur.

> **Le filtre de saison suit** : la saison choisie est commune à tout l'app (Accueil, Wars, Stats, Classements, « voir tout », historique filtré). Les fiches d'un adversaire ou d'un circuit gardent la saison avec laquelle elles ont été ouvertes. Seul « Voir par période » repart sur la dernière saison commencée.

---

## 14. Le Tab (PDF) — le tableau de résultats à partager

À la fin d'une war en **12 joueurs**, tu peux générer le **Tab (PDF)**, un tableau récapitulatif de résultats à partager (par exemple sur Discord).

**Comment y accéder :** depuis le détail d'une war 12 joueurs, appuie sur **« Générer le Tab (PDF) »**. (Ce bouton n'existe pas en 24 joueurs.)

- Les textes du formulaire, de l'aperçu et du tab (« Adversaire n », « Score », « Pénalité », menu de partage) suivent la langue du téléphone.
- Tu peux ajuster le **nombre de lignes adverses** (de 6 à 9) avec les boutons « − ligne » et « + ligne », utile s'il y a eu des remplaçants côté adverse.
- Renseigne le **nom et le score** de chaque joueur adverse (le score n'accepte que des chiffres ; une ligne entièrement vide est ignorée ; un nom sans score, ou l'inverse, bloque la génération, HLorenzi comme classique ; de même un score démesuré, avec le message « Un score est trop grand. »). Ta saisie est conservée à la rotation de l'écran.
- Choisis un **style** parmi ceux du générateur de HLorenzi (gb.hlorenzi.com) : **Dark** (sélectionné par défaut), **Light** (tous deux avec le circuit en fond) ou **Atlas League** (sans image de fond).
- **Lisibilité automatique** : en **Dark**, le texte est toujours **blanc** ; en **Light**, l'app choisit le texte **noir ou blanc** selon le circuit. Si le circuit est trop clair (ou trop sombre) pour que le texte se lise bien, il est légèrement voilé (assombri ou éclairci) pour garantir un bon contraste.
- Appuie sur **« Générer le tab (HLorenzi) »** : l'app vérifie que chaque ligne renseignée a un nom **et** un score (sinon un message l'indique) puis que les scores sont cohérents, envoie la war au générateur de HLorenzi et affiche un **aperçu** du tab (tags et noms des rosters, joueurs et scores, pénalités, écart entre les équipes, classement individuel ; circuit au meilleur score en fond, sauf en Atlas League). Modifier un champ, le nombre de lignes ou le style efface l'aperçu : il faut régénérer. Appuie ensuite sur **« Partager le tab »** pour ouvrir le menu de partage ; à partir d'Android 10, l'image est aussi enregistrée dans tes images (sur Android 9, elle est seulement partagée).
- Si le générateur est injoignable (pas de réseau, service indisponible), un message te prévient et l'app génère **à la place le tab classique**.
- **« Générer le tab (classique) »**, juste en dessous, génère toujours le tab de l'app, sans connexion (logos, tags, scores de chaque camp — pénalités comprises, meilleurs joueurs avec médailles), et ouvre directement le menu de partage, avec le même enregistrement dans tes images à partir d'Android 10. Les rangs au-delà des médailles s'écrivent dans la langue (« 4e » en français, « 4th » en anglais). Si la war est à égalité, aucune équipe n'est désignée vainqueur (ni couronne ni médaille d'argent en tête). La taille de police du téléphone ne change pas l'image.

- **Rang à égalité** : deux joueurs à score égal partagent le même rang (ex. 1, 2, 2, 4), l'écart de rang suivant est conservé.

**Données envoyées :** le tab HLorenzi est fabriqué par un service externe (gb2.hlorenzi.com). Pour le générer, l'app lui transmet les pseudos des joueurs (les tiens et ceux des adversaires saisis), les tags et noms des équipes, les scores et la date de la war.

Dans le détail d'une war, un joueur qui a été **remplacé** (il n'a pas joué toutes les courses de la war) voit son nombre de courses jouées indiqué entre parenthèses à côté de son nom dans le classement des joueurs (ex. « PSEUDO (7) ») ; le sortant comme l'entrant. Un joueur que l'app ne reconnaît pas apparaît sur sa propre ligne « Joueur inconnu » (détail de la war, war en cours, Tab) ; dans le détail et l'édition d'une course, sa position reste affichée sous ce même nom.

---

## 15. Rôles, saisons et réglages

### Les rôles

Chaque joueur a un **rôle** qui définit ce qu'il peut faire :

| Rôle | Ce qu'il permet |
|---|---|
| **Leader** | Tout ce que fait un Admin, plus : faire passer un membre Admin (ou un Admin Membre), démarrer une nouvelle saison. |
| **Admin** | Créer une war, ajouter un allié (onglet Équipe du Profil ou profil d'un joueur). |
| **Membre** | Consulter les stats, suivre les wars. |

Le rôle **Leader** est celui du leader **et des managers** de l'équipe sur MKCentral : ils ont tous les droits du Leader, y compris un Admin de l'app devenu leader ou manager MKCentral. Un Leader qui n'a plus ce statut sur MKCentral redevient Membre à la synchronisation. Pour les autres, le rôle défini dans l'app (Admin ou Membre) fait foi. Un manager qui n'est pas leader garde les droits du Leader mais s'affiche **« Manager »** (au lieu de « Leader ») sur sa fiche joueur et dans la liste des membres de l'équipe.

Un **allié** est un joueur extérieur à l'équipe venu jouer en renfort, à la manière d'un invité : il compte comme un simple membre et, ne faisant pas partie de l'équipe, ne peut pas la gérer.

**Important :** créer, valider, annuler une war ou remplacer un joueur ne change **jamais** le rôle de qui que ce soit.

Concrètement :

- Le bouton **« Créer une war »** est réservé aux **Admins et Leaders**, et n'apparaît que si aucune war n'est en cours ; il reste masqué tant que la war en cours ou ton rôle n'a pas pu être lu.
- L'ajout d'un allié est réservé aux **Admins et Leaders**, partout : bouton **« Ajouter en tant qu'allié »** sur le profil d'un joueur qui n'est pas déjà dans ton équipe, bouton **« Ajouter un allié »** de l'onglet Équipe.
- Le bouton **« Basculer en tant qu'admin »** / **« Basculer en tant que membre »** est réservé aux Leaders, sur le profil d'un autre membre qui n'est pas Leader (ni manager MKCentral). En cas d'échec, le message « Échec du changement de rôle, vérifie ta connexion » s'affiche et le rôle affiché ne change pas. Pendant l'envoi, « Changement de rôle… » s'affiche et un second appui est sans effet.
- **« Démarrer une nouvelle saison »** est réservé aux **Leaders** (pas aux Admins).
- Si ton rôle a baissé alors que le bouton est encore affiché, la création d'une war, l'ajout d'un allié (onglet Équipe ou profil d'un joueur) et la nouvelle saison répondent « Ton rôle ne permet pas cette action ».

### Les saisons

Une **saison** est une période de jeu de ton équipe. Les saisons de ton équipe sont celles que son Leader a démarrées ; la seule que l'app crée seule est la **saison 1**, à la première war d'une équipe sans saison. L'app te laisse **filtrer toutes tes stats** saison par saison (via le menu de saison en haut des écrans).

Si ton équipe n'a aucune saison enregistrée, le menu de saison ne propose que « Tout l'historique » et les saisons déjà présentes sur ton téléphone sont supprimées à la synchronisation.

Si tu es **Leader**, tu peux **démarrer une nouvelle saison** depuis l'onglet Équipe de ton Profil. Une confirmation t'avertit que l'action est **importante et définitive** : elle **clôt** la saison en cours (à la fin de la journée) et en **démarre** une nouvelle (le lendemain). Une saison close ne peut plus être rouverte. Une nouvelle saison est **refusée pendant une war en cours** de l'équipe (ou si l'app ne peut pas le vérifier, par exemple hors connexion) : un message l'indique et rien n'est modifié. Tant que la nouvelle saison n'a pas commencé (elle débute le lendemain), en démarrer une autre est refusé (« Une nouvelle saison est déjà lancée : elle commence demain »). Après la création, les écrans repartent sur la nouvelle saison. Si la lecture de ton rôle, ou la lecture ou l'écriture des saisons, échoue, un message l'indique et aucune saison n'est modifiée.

### Les autres réglages

- **Rafraîchir les données** — Met à jour manuellement tes infos (joueur, équipe, alliés, adversaires, wars, saisons) depuis MKCentral. En cas d'échec, un message d'erreur s'affiche (sauf pour un joueur sans roster Mario Kart World, dont la synchronisation s'arrête à l'équipe) et tes données locales sont conservées. L'app le fait aussi automatiquement en tâche de fond une fois par jour, vers 4 h, avec de nouvelles tentatives en cas d'échec.
- **Notifications** — Te préviennent quand une mise à jour de tes données est terminée. Appuyer sur la notification ouvre l'app sur l'Accueil si elle était fermée ; déjà ouverte, elle revient au premier plan sur l'écran en cours.
- **Multi-roster** — Étend le calcul des stats à tous les rosters de l'équipe. Le changement s'applique après un redémarrage de l'app, signalé par une popup à l'activation comme à la désactivation.
- **Se déconnecter** — Après confirmation (avec un avertissement s'il reste une war à envoyer), te déconnecte (la session est fermée sur le téléphone même si l'app est tuée pendant la déconnexion), efface **toutes** tes données locales (données, war en cours, réglages, connexion Discord), puis te ramène à l'écran de connexion (jamais sur la page d'erreur du parcours d'inscription). La navigation est entièrement vidée : « retour » depuis l'écran de connexion quitte l'app.
- **Fonctionnement sans connexion** — Tes données restent consultables hors ligne (elles sont enregistrées sur ton téléphone) : l'Accueil s'affiche avec ces données dès le lancement, sans attendre le réseau, comme le pôle **Wars** et les onglets **Joueur** et **Équipe** du Profil (sur l'onglet Joueur, le rôle s'ajoute ensuite ; le bouton « + » reste masqué hors connexion au démarrage). La war en cours, elle, se met à jour en temps réel dès que tu es connecté·e, ce qui permet à toute l'équipe de la suivre.

---

## 16. Questions fréquentes

**Puis-je suivre plusieurs wars à la fois ?**
Non. L'application ne gère qu'**une war en cours à la fois**. Il faut valider ou annuler la war courante avant d'en créer une nouvelle.

**Je ne vois pas le bouton pour créer une war. Pourquoi ?**
Soit une war est déjà en cours (le bouton est caché tant qu'elle n'est pas validée ou annulée), soit tu es **Membre** : seuls les Admins et Leaders créent les wars. Il est aussi masqué tant que l'app n'a pas pu lire la war en cours ou ton rôle (démarrage hors connexion, par exemple).

**Un adversaire s'affiche « Équipe inconnue ». C'est grave ?**
Non. Cela arrive quand une équipe adverse a disparu du registre ou n'a jamais été synchronisée. La war reste valable et ses scores sont intacts ; seul le nom ne peut plus être retrouvé.

**Pourquoi une même équipe peut-elle apparaître sur deux lignes dans Classements › Adversaires ?**
Chaque adversaire rencontré a sa ligne : un roster, une ancienne war enregistrée au nom de l'équipe entière, « 6v6 Squad » ou une « Équipe inconnue ». Rien n'est fusionné.

**Les shocks (éclairs) me font-ils gagner ?**
Pas directement : ils **n'entrent pas** dans le calcul du score. Ils mesurent la qualité de ton *bagging*, une stratégie précieuse, mais indépendante de ta position finale.

**Pourquoi certaines statistiques ne s'affichent pas ?**
Beaucoup de stats demandent un **minimum de wars ou de courses** pour être fiables. Si l'échantillon est trop petit, l'app préfère ne rien afficher plutôt que de donner un chiffre trompeur. Utilise le filtre de période ou le curseur d'occurrences pour ajuster.

**Le mode 24 joueurs est-il pris en charge ?**
Pas encore complètement. L'app sait suivre et afficher une war 24 joueurs, mais tu ne peux pour l'instant **créer** que des wars 12 joueurs, et les **statistiques** ne couvrent que ce format. Le 24 joueurs reviendra plus tard.

---

*Bon jeu, et bonnes wars !*
