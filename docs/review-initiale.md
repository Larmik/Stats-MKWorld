# Review initiale — Stats MKWorld

Revue complète du projet, 13 zones, `master` au commit `048d578` (29/12/2026). Elle remplace la version précédente, consultable dans git. **La numérotation repart de zéro** : les R / O / M cités par des issues ou PR antérieures renvoient à l'ancienne version.
**Analyse statique seulement** : aucun build, aucun essai sur appareil, rien n'est reproduit. Tout constat est déduit de la lecture du code ; à reproduire avant correction quand le scénario est étroit.
Chemins relatifs à `app/src/main/java/fr/harmoniamk/statsmkworld/` ; `res/` = `app/src/main/res/`, `proto/` = `app/src/main/proto/` ; `app/`, `docs/`, `functions/`, `gradle*`, `database.rules.json`, `CLAUDE.md` depuis la racine. Zones : [areas/](areas/) ; vue d'ensemble : [overview.md](overview.md).
Identifiants : O = 🟠, M = 🔵 (aucun 🔴 nouveau). Suivi : entrée d'[AUDIT.md](AUDIT.md) ou issue ouverte ; « — » = non suivi. T§ / F§ / A§ = [TECHNICAL.md](TECHNICAL.md) / [FUNCTIONAL.md](FUNCTIONAL.md) / AUDIT.md ; CT = cas du cahier.

## Synthèse

| | 🔴 | 🟠 | 🔵 | Total |
|---|---|---|---|---|
| Relevés par les zones | 1 | 27 | 81 | 109 |
| Doublons entre zones (O3, O24) | 0 | −2 | 0 | −2 |
| Dette déjà suivie (A2, A4) | −1 | 0 | −1 | −2 |
| **Constats nouveaux** | **0** | **25** | **80** | **105** |

« Nouveau » = absent de l'audit et des issues ouvertes (titres seulement).

Par zone : relevés bruts, puis constats nouveaux, comptés dans la zone qui porte le code en cause.

| Zone | Brut 🔴 / 🟠 / 🔵 | Nouveaux 🔴 / 🟠 / 🔵 |
|---|---|---|
| A01 Socle | 0 / 3 / 4 | 0 / 3 / 4 |
| A02 Modèles | 0 / 0 / 5 | 0 / 0 / 5 |
| A03 Repositories, saisie d'une course | 0 / 3 / 5 | 0 / 3 / 5 |
| A04 Création, war en cours, Tab, Debug | 0 / 4 / 7 | 0 / 4 / 7 |
| A05 Profil, Annuaire, inscription | 0 / 6 / 8 | 0 / 5 / 8 |
| A06 Stats, fiche équipe, tournoi | 0 / 1 / 11 | 0 / 1 / 11 |
| A07 Accueil, Wars, détails, navigation | 0 / 4 / 6 | 0 / 4 / 6 |
| A08 Cellules et composants de stats | 0 / 2 / 9 | 0 / 2 / 9 |
| A09 UI transverse, use cases, workers | 0 / 3 / 7 | 0 / 3 / 7 |
| A10 Ressources et module `app` | 0 / 1 / 12 | 0 / 0 / 12 |
| A11 Cloud Functions | 0 / 0 / 2 | 0 / 0 / 1 |
| A12 Catalogue Gradle | 0 / 0 / 3 | 0 / 0 / 3 |
| A13 Racine du dépôt | 1 / 0 / 2 | 0 / 0 / 2 |

Rapprochements : l'inset de la barre de navigation (`ui/BaseScreen.kt:138`), relevé par A05 et A09, ne compte qu'une fois (O24). La langue des mois, relevée par A01 et A07, aussi (O3). La légende du Momentum de l'Accueil, relevée par A10 dans un fichier de A07, est comptée en A07 (O20).

**Déjà suivis, à ne pas ticketer de nouveau** : A2 (#267 ; #129 fermée), A4 (#126), B35 (#31), C2 (#125), C5 (#127), P10 (#541), T1 à T3 (#110), D1.

### À savoir avant la prochaine recette

**La synchro écrase les rôles du jeu de test** (A03, `usecase/FetchUseCase.kt:229-234`). `fetchTeam` recalcule le rôle de chaque membre et l'écrit dans `users/{teamId}` : leader ou manager MKCentral → Leader ; Leader sans ce statut → Membre ; sinon rôle conservé. Une seule synchro, par n'importe quel membre, suffit, et l'effet dure jusqu'au réimport de `/users`. Ce n'est pas un défaut de l'app, mais les profils `C-Admin` et `C-Leader` du cahier ne tiennent plus : détail et cas touchés dans [Cahier de tests](#rôles-du-jeu-de-test-écrasés-par-la-synchro).

## 🔴 Bloquants

Aucun nouveau. Un seul relevé (A13), **dette déjà suivie, non recomptée** :

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| A2 | Les règles ne vérifient ni équipe ni rôle. Tout compte anonyme peut lire toute la base (dont `discordId` de `users`), se donner le rôle Leader, modifier ou supprimer une par une les wars et les membres de n'importe quelle équipe, et effacer `seasons/{teamId}`. | `build-release-securite.md` § Règles RTDB | `database.rules.json:3,7,15,23,30,36` | A13 | **A2**, #267 (#129 fermée) |

## 🟠 Importants

### A01 — Socle

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O1 | `toWar()` ne protège que `getValue` : les `filter` qui suivent sont hors du `runCatching`. Une liste RTDB à trous (`tracks`, `positions`, `shocks`, `penalties`, `scores`) donne des éléments `null` (vérifié dans le SDK `firebase-database` 22.0.1), donc une `NullPointerException` au lieu de `null`. Elle sort de `getWars` (`FirebaseRepository.kt:201`) et fait échouer la lecture de toutes les wars, sans repli dans `fetchWars` ; dans `listenToCurrentWar` (`:225`), elle part du callback Firebase, sans interception. Aucune écriture de l'app produisant un trou n'a été trouvée : le cas suppose une donnée modifiée à la main ou par un outil externe, que les `.validate` acceptent. | `data-repositories.md` § Lecture et parsing RTDB | `extension/DataSnapshotExtension.kt:18-31` | A01 | — (voisin de C2, #125) |
| O2 | Le résultat de la permission passe par un `MutableSharedFlow` sans replay. Si l'activité est recréée pendant le dialogue système, le résultat arrive avant que `SignupScreen` ne collecte : il est perdu et l'inscription reste sur la page des notifications, jusqu'à un nouvel appui. Le Profil n'est pas touché (`onResume` relit l'état). Déduit du code, non reproduit sur appareil. | `viewmodel-actions.md` (`MutableSharedFlow` réservé au message perdable) | `activity/MainActivity.kt:39-46`, `screen/signup/SignupScreen.kt:71` | A01 | — |
| O3 | `displayedString` et l'en-tête de mois de Wars formatent avec `Locale.getDefault()`, alors que les textes retombent sur l'anglais hors `en` / `fr`. Sur un téléphone en allemand : « Dezember 2026 » dans une interface anglaise (Wars, date de création d'équipe). « Voir par période » corrige déjà ce cas pour son calendrier (`app_language`). | `ui-strings.md` | `extension/DateExtension.kt:11`, `screen/warList/WarListViewModel.kt:183`, `screen/teamProfile/TeamProfileScreen.kt:216` | A01, A07 | — |

### A03 — Repositories, saisie d'une course

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O4 | « Confirmer » une course ressuscite une war terminée. Si le créateur annule ou valide la war sur un autre appareil, `CurrentWarViewModel`, resté dans la pile, efface la copie locale (`CurrentWarViewModel.kt:104`), mais `filterNotNull` laisse l'ancienne war dans `details` et `onValidate` la réécrit en DataStore et dans `currentWars/`. Correctif : relire `dataStoreRepository.war` à la confirmation, comme `EditTrackViewModel.kt:157-163`. | `viewmodel-actions.md` | `screen/addTrack/AddTrackViewModel.kt:98`, `:273-293` | A03 | — |
| O5 | Un joueur sorti de la line-up pendant la saisie garde sa position : `positions` n'est jamais filtrée sur `players`. À 6 positions, le Résumé s'ouvre avec le sorti et sans un des 6 joueurs actuels, et la course est enregistrée ainsi. Rare : remplacement fait sur un autre appareil. | `viewmodel-actions.md` | `screen/addTrack/AddTrackViewModel.kt:105-111`, `:222`, `:281` | A03 | — |
| O6 | `startFirstSeasonIfNone` ignore `teamId` en lisant Room : les saisons d'une ancienne équipe, restées en cache après une lecture `seasons/` en échec, suffisent à renvoyer `true`. La première war de la nouvelle équipe est alors créée sans saison 1. Rare : changement d'équipe et échec partiel. Correctif : filtrer sur `SeasonEntity.teamId`. | `data-repositories.md` | `repository/SeasonRepository.kt:96` | A03 | — |

### A04 — Création, war en cours, Tab, Debug

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O7 | L'écran de war en cours n'a que RTDB pour source d'affichage : la war du DataStore ne sert qu'à `buttonsVisible`. Le SDK n'a pas de persistance disque (aucun `setPersistenceEnabled`), donc après la mort du process et une restauration hors ligne, `details` reste `null` et le loader tourne sans message ni relance, alors que la war est sur le téléphone. | `viewmodel-actions` (source RTDB amorcée) | `screen/currentWar/CurrentWarViewModel.kt:93-109` ; `screen/currentWar/CurrentWarScreen.kt:81-85` | A04 | — |
| O8 | `shareLorenziTab` n'a pas de garde anti double appui, contrairement à `generateClassicPdf` (`classicJob`) : deux appuis rapides lancent deux écritures (deux images en galerie dès Android 10) et deux feuilles de partage. | `viewmodel-actions` | `screen/editTab/EditTabViewModel.kt:122-130` | A04 | — |
| O9 | Le partage du tab passe par un `MutableSharedFlow` sans replay : si l'activité est recréée pendant la génération, l'émission sans collecteur est perdue. L'image est écrite, le partage ne s'ouvre pas et rien ne l'indique. | `viewmodel-actions` (`Channel` conflaté, `SharedFlow` pour un toast seulement) | `screen/editTab/EditTabViewModel.kt:70,126,150` | A04 | — |
| O10 | `sessionStarted`, qui déclenche la navigation après connexion, est aussi un `MutableSharedFlow` : événement perdu si l'activité est recréée pendant la synchro, l'écran reste ouvert session faite. Build debug seulement. | `viewmodel-actions` | `screen/debug/DebugSessionViewModel.kt:25,47` | A04 | — |

### A05 — Profil, Annuaire, inscription

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O11 | Bascule de rôle avec un rôle lu mais insuffisant : le loader s'affiche puis disparaît sans message. Seul un rôle illisible donne un toast ; `team_role_insufficient` existe et sert ailleurs | `viewmodel-actions.md` (jamais de sortie muette) | `screen/playerProfile/PlayerProfileViewModel.kt:267-268` | A05 | — |
| O12 | L'avertissement de déconnexion ne lit que `pendingWars`. Une war en cours non reçue par RTDB (`hasUnsentCurrentWar()`) est effacée sans avertir ; la persistance RTDB n'étant pas activée, les courses sont perdues si l'app est tuée avant l'envoi | `data-proto-datastore.md` § Déconnexion (cas non énoncé) | `screen/playerProfile/PlayerProfileViewModel.kt:333` | A05 | — |
| O13 | « Ajouter en tant qu'allié » se fie à Room : pour un allié ajouté ailleurs depuis la dernière synchro, `writeAlly` réécrit le nœud entier (`setValue`, `currentWar` nul) et efface son engagement dans une war | `data-firebase-users.md` (réécriture par `updateChildren`) | `screen/playerProfile/PlayerProfileViewModel.kt:241`, `repository/FirebaseRepository.kt:401` | A05 | — |
| O14 | `onAddAlly` sans garde anti double appui ni loader : hors ligne, rien ne s'affiche pendant la lecture du rôle (jusqu'à 10 s d'authentification puis 10 s de lecture) et chaque appui relance l'action. `TeamProfileViewModel.addAlly` a la garde | `viewmodel-actions.md` | `screen/playerProfile/PlayerProfileViewModel.kt:233` | A05 | — |
| O15 | Annuaire : après « Erreur réseau, réessaie », aucun moyen de relancer le même terme (`distinctUntilChanged`, pas de bouton) ; il faut modifier la saisie | `ui-components.md` (échec : `onRetry`) | `screen/registry/RegistryViewModel.kt:44`, `screen/registry/RegistryScreen.kt:95` | A05 | — |

### A06 — Stats, fiche équipe, tournoi

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O16 | « Forme & séries » : sans évolution sur 10 wars (joueur sans war entière), le texte `%1$s · record %2$d` reçoit une chaîne vide et la carte affiche « · record 0 », séparateur orphelin. | `stats-calculs` (affichage juste) | `screen/stats/full/StatsFullScreen.kt:745-747` | A06 | — |

### A07 — Accueil, Wars, détails, navigation

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O17 | Accueil : `MKCTeam.color` est un index de palette (1 à 39), mais il est passé à `Color(Long)`, qui le lit comme un ARGB : alpha 0, donc fond du médaillon transparent. Visible quand le joueur n'a pas de photo ou qu'elle ne charge pas. Les autres écrans utilisent `toTeamColor()`. | `ui-roster-player.md` | `screen/welcome/WelcomeScreen.kt:133`, `screen/welcome/WelcomeViewModel.kt:155` | A07 | — |
| O18 | Détail de course : un seul éclair affiche l'icône et « ×1 » ; la rule demande l'icône seule, « ×n » à partir de 2 (respecté par le détail de war et la war en cours). | `stats-shocks-bagging.md` | `screen/trackDetails/TrackDetailsScreen.kt:134-147` | A07 | — |
| O19 | Classement joueurs : nom sans `weight(1f, fill = false)` devant l'icône d'éclair. Un nom qui remplit la tuile ne laisse aucune largeur à l'icône ni au compteur. Déduit des règles de mesure de `Row`, à confirmer sur appareil. | `ui-cell-layout.md` | `screen/warDetails/WarDetailsScreen.kt:147-163` | A07 | — |
| O20 | Momentum : la légende annonce toujours 5 ou 10 wars (`count`), alors que la courbe s'affiche dès 2 wars avec les seules wars disponibles. Avec 3 wars, on lit « évolution du score sur 5 wars » ; la forme `one` du pluriel n'est jamais atteinte. Passer `values.size`. | `ui-strings` (libellé compté) | `screen/welcome/WelcomeScreen.kt:318` | A10 (code de A07) | — |

### A08 — Cellules et composants de stats

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O21 | Carte Informations : la valeur (nom d'équipe) est mesurée sans `weight` avant son suffixe (tag). Un nom plus large que la demi-tuile prend toute la largeur : le tag rétrécit jusqu'à disparaître. Déduit du code, non vu sur appareil. | `ui-cell-layout` (`weight(1f, fill = false)`) | `ui/cells/ProfileCells.kt:172-178` | A08 | — |
| O22 | Cellule 24p : un score dont le `teamId` ne correspond à aucun adversaire est attribué à l'équipe hôte (`?: teamHost`). Un id orphelin, cas prévu par la réparation Debug, affiche donc deux fois l'hôte au lieu d'une équipe inconnue. 24p seulement. | `ui-roster-player` (dégrader en `TeamEntity.unknown`) | `ui/cells/WarCell.kt:133` | A08 | — |

### A09 — UI transverse, use cases, workers

| | Constat | Rule | Fichier:ligne | Zone | Suivi |
|---|---|---|---|---|---|
| O23 | Membre parti jamais converti en allié si une synchro passe avant l'action Debug. `fetchTeam` supprime de Room tout non-allié absent de l'équipe MKCentral ; `manageTransferts` ne parcourt que les joueurs de Room, donc l'ignore et renvoie un succès. La synchro étant quotidienne, c'est le cas courant : il reste dans `users/` et ses wars passées affichent « Joueur inconnu ». Contournement : « Diagnostiquer les joueurs manquants » puis « Ajouter en allié », qui laisse le nœud `users/` | `data-firebase-users.md` § Transferts | `usecase/FetchUseCase.kt:241-243` ; `repository/DiagnosticRepository.kt:530` | A09 | — |
| O24 | Transverse : aucun inset de barre de navigation ni de clavier alors que l'edge-to-edge est actif. `BaseScreen` ne réserve que 16 dp en bas et aucun écran ne compense : avec 3 boutons (48 dp), la fin des grilles de l'Annuaire et les boutons fixes en bas (récap de création de war, résumé de course) passent en partie sous la barre. Relu à la consolidation : seul l'inset haut est traité. Non constaté sur appareil. | aucune (rule à compléter) | `ui/BaseScreen.kt:132-138`, `activity/MainActivity.kt:71`, `screen/addWar/AddWarScreen.kt:334`, `screen/registry/RegistryScreen.kt:96`, `:116` | A05, A09 | — |
| O25 | Étape 6 bis sans sous-délai : une lecture MKCentral (5 s au plus) par joueur absent de Room, en séquence, dans le délai global de 25 s. Fiches lentes : le délai expire alors que tout est déjà écrit, la synchro est déclarée en échec, et la connexion aussi (`login` renvoie `null`) malgré `allowPartial` | `data-network.md` (boucle par élément sous `withTimeoutOrNull`) | `usecase/FetchUseCase.kt:175-177`, `271-281` | A09 | — |

O18 : la rule fixe déjà l'icône seule pour un éclair, mais CT-11.15 attend « ×1 » ; corriger le code et le cas ensemble.

## 🔵 Améliorations, par thème

### Écritures, synchro et données (8)

- **M1** Équipe écrite dans le DataStore avant la lecture de `users/` : en échec, DataStore et Room portent deux équipes différentes. Limite documentée, évitable en déplaçant l'écriture. — `usecase/FetchUseCase.kt:202-206` (A09 ; `data-repositories.md`)
- **M2** Seul le délai dépassé est intercepté : une autre exception (écriture Room ou DataStore, stockage plein) remonte à l'appelant ; `onRefresh` n'a qu'un `finally`. Plantage possible, non reproduit. — `usecase/FetchUseCase.kt:114-125` (A09)
- **M3** Tournoi illisible : la reprise rejoue toute la synchro, pourtant réussie, et la notification est perdue si l'échec persiste. — `worker/UpdateDataWorker.kt:43` (A09 ; `worker.md`)
- **M4** Résultat de `updateUserRole` ignoré : Room peut porter un rôle non écrit en RTDB jusqu'à la synchro suivante. — `usecase/FetchUseCase.kt:234` (A09 ; `data-repositories.md` § Écriture)
- **M5** La war de test peut opposer deux rosters de la même équipe : seul le roster courant est écarté, alors qu'`AddWarViewModel.kt:294` les exclut tous. Outil Debug, probabilité infime. — `repository/DiagnosticRepository.kt:442` (A03)
- **M6** `seasons/{teamId}` et `tags` ne valident que leurs enfants : une valeur simple (`1`), sans enfant, est acceptée et remplace la liste. Impact limité : le nœud `seasons` est déjà effaçable (A2), `tags` est réservé. Un `.validate` `newData.hasChildren()` sur le conteneur suffit. — `database.rules.json:35-40,42-47` (A13 ; `build-release-securite.md` § Règles RTDB)
- **M7** Réponse Discord lisible mais sans `access_token` : `unavailable` est renvoyé sans aucun journal, contrairement aux autres échecs Discord. — `functions/index.js:82` (A11)
- **M8** Position du joueur sur une course lue par `firstOrNull` dans `Stats`, `singleOrNull` dans `MapStats` : résultats différents si une course porte deux positions du même joueur (donnée anormale, non observée). — `model/local/Stats.kt:155`, `:245`, `:336` (A02 ; `code-style.md` (un seul exemplaire à partir de 2 sites))

### État des ViewModels, événements et recherche (8)

- **M9** Saisies de la session Debug en `remember` : perdues à la recréation, alors que `DebugScreen` utilise `rememberSaveable` pour le même champ. — `screen/debug/DebugSessionScreen.kt:31-32` (A04 ; `ui-compose`)
- **M10** `onAuth`, `showNotif` et `restartRequired` en `MutableSharedFlow` alors que ce ne sont pas des toasts (perte possible pendant une recréation, fenêtre très courte). — `screen/signup/SignupViewModel.kt:53`, `:56`, `screen/playerProfile/PlayerProfileViewModel.kt:107`, `:110` (A05 ; `viewmodel-actions.md`)
- **M11** Le terme n'est pas nettoyé : 3 espaces lancent une recherche, « lar » puis « lar␣ » en lance deux. — `screen/registry/RegistryViewModel.kt:46` (A05)
- **M12** Nouvelle saison sans garde anti double appui, contrairement à `addAlly`. Le dialogue se ferme dès le premier appui ; effet non reproduit. — `screen/teamProfile/TeamProfileViewModel.kt:268` (A06 ; `viewmodel-actions`)
- **M13** `_state.value` écrit dans la chaîne `state` au lieu d'un `emit`. — `screen/teamProfile/TeamProfileViewModel.kt:156` (A06 ; `viewmodel-actions`)
- **M14** Détails de war et de course : `State` sans `loading` ni `isLoaded`, écran vide sous l'en-tête jusqu'à la première émission. Pour une war stockée de moins de 12 courses, `withPlayersList` sans `preloadedPlayers` lit la RTDB (délai de 10 s hors ligne) avant tout affichage ; la validation exigeant 12 courses, le cas est limité à des données atypiques. — `screen/warDetails/WarDetailsViewModel.kt:35-53`, `screen/trackDetails/TrackDetailsViewModel.kt:44-51` (A07 ; `viewmodel-actions.md`)
- **M15** Wars : le sous-titre affiche « 0 war(s) » avant le premier calcul, alors que l'état vide attend `isLoaded`. — `screen/warList/WarListScreen.kt:78-81` (A07 ; `viewmodel-actions.md`)
- **M16** Accueil : une émission de la war en cours pendant un recalcul recombine l'ancien résultat (`loading = false`, ancien filtre) ; le chargement disparaît brièvement, puis le nouveau résultat arrive. — `screen/welcome/WelcomeViewModel.kt:170` (A07 ; `viewmodel-actions.md`)

### Composants, mise en page et rendu (11)

- **M17** Clé des adversaires au Récap faite du tag et du nom, pas d'un id : deux rosters homonymes donneraient une clé en double. Possible en 24p seulement, création masquée. — `screen/addWar/AddWarScreen.kt:346` (A04 ; `ui-compose`)
- **M18** Styles de texte en dur, dont deux fois `fontSize = 11` avec blanc à 40 %. — `screen/playerProfile/PlayerProfileScreen.kt:245-247`, `:313-315`, `:320-321` (A05 ; `ui-components.md`)
- **M19** `item {}` dont la carte peut ne rien afficher : l'espacement de la liste est doublé à cet endroit. — `screen/stats/full/StatsFullScreen.kt:314, 316, 318` (A06)
- **M20** Conversions `toPodiumEntry` refaites à chaque recomposition, sans `remember`. — `screen/stats/opponent/OpponentDetailScreen.kt:137, 152, 161` ; `screen/stats/map/MapDetailScreen.kt:127, 136, 145` (A06 ; `ui-compose`)
- **M21** Sélecteur Occurrences / Winrate / Score recopié quatre fois, avec deux libellés (« Score », « Score moy. »). — `screen/stats/full/StatsFullScreen.kt:640` ; `screen/stats/opponent/OpponentDetailScreen.kt:282` ; `screen/stats/full/PlayerMapsRankingScreen.kt:65` ; `screen/stats/full/PlayerOpponentsRankingScreen.kt:63` (A06 ; `ui-components`)
- **M22** Titre de `StatCard` sans `weight` devant `titleTrailing` : même risque de compression du lien avec un titre long ou une grande police ; rendu non vérifié. — `ui/stats/MKStatCard.kt:63-67` (A08 ; `ui-cell-layout`)
- **M23** Bouton ⓘ : `contentDescription` donne le libellé de la stat, pas l'action. CT-14.8 repère les boutons par ce libellé, à adapter en même temps. — `ui/stats/MKStatInfoButton.kt:49` (A08 ; `ui-components`)
- **M24** `Colors.white.copy(alpha = 0.66f)` recopie le jeton `Colors.white66`. — `ui/stats/MKPodiumCell.kt:86` (A08 ; `ui-components`)
- **M25** `MKTeamLogo` : `modifier` non transmis au placeholder. Sans effet visible aujourd'hui (seul appelant : `clip(CircleShape)`). — `ui/MKAsyncImage.kt:71-83` (A09 ; `ui-components.md`)
- **M26** `supportsRtl="true"` alors que l'app n'a que deux langues écrites de gauche à droite et qu'aucune icône n'est `autoMirrored` : sous un système en arabe, l'anglais serait affiché dans une mise en page inversée, flèche de retour non retournée. Déduit du manifeste, non testé sur appareil. — `app/src/main/AndroidManifest.xml:19` (A10)
- **M27** `ic_search` est la seule icône tracée en noir et sans `tint` ; sans effet visible, `BaseScreen` la teinte en blanc. — `res/drawable/ic_search.xml:7` (A10)

### Textes et formats affichés (14)

- **M28** Libellés comptés en `<string>` et non en `<plurals>` : `addwar_rosters_count` (toujours > 1) et `debug_official_wars_confirm`. — `screen/addWar/AddWarScreen.kt:217` ; `screen/debug/DebugScreen.kt:470` (A04 ; `ui-strings`)
- **M29** Nom de joueur manquant affiché brut, sans `displayName`. — `screen/debug/DebugScreen.kt:426` (A04 ; `ui-roster-player`)
- **M30** Loader de déconnexion titré « Se déconnecter » (libellé du bouton), affiché jusqu'à la fin de la révocation (70 s au plus sur réseau muet). — `screen/playerProfile/PlayerProfileViewModel.kt:347`, `:361` (A05 ; `ui-strings.md`)
- **M31** Page d'erreur : « trois raisons principales » qui omettent l'échec de synchro et l'écriture du membre refusée, cités par F §3. — `res/values/strings.xml` et `res/values-fr/strings.xml` (`tuto_7_message`) (A05 ; `ui-strings.md`)
- **M32** Date de création en `dd MMMM yyyy`, alors que la même date est en `dd/MM/yyyy` plus haut sur la fiche. — `screen/teamProfile/TeamProfileScreen.kt:216` (A06 ; `ui-strings`)
- **M33** Lecture de la war en cours en échec : le toast annonce une war en cours. Refus voulu, message trompeur. — `screen/teamProfile/TeamProfileViewModel.kt:280` (A06)
- **M34** Sous le seuil, les classements entiers circuits et adversaires d'un joueur affichent `stats_no_data` ; celui des circuits d'un adversaire affiche `stats_podium_not_enough`. — `screen/stats/full/PlayerMapsRankingScreen.kt:76` ; `screen/stats/full/PlayerOpponentsRankingScreen.kt:73` ; `screen/stats/opponent/OpponentTracksRankingScreen.kt:43` (A06)
- **M35** Curseur au-dessus de 1 : « Aucun résultat » même quand c'est le seuil de 3 qui vide la liste. — `screen/stats/ranking/StatsRankingScreen.kt:149` (A06)
- **M36** Score de course composé sur place (« 61-21 »), alors que le détail affiche `displayedResult` (« 61 - 21 »). CT-11.5 fige le premier format. — `ui/cells/MKTrackCell.kt:158` (A08 ; `code-style`)
- **M37** Message d'échec de synchro différent selon la langue : « réessaie plus tard » en français, « please try again » en anglais. — `res/values/strings.xml:505` (A10 ; `ui-strings`)
- **M38** `%d` non positionnel, alors que tous les autres formats utilisent `%1$d`. — `res/values/strings.xml:304-305`, `res/values-fr/strings.xml:304-305` (A10)
- **M39** Apostrophes mélangées en anglais : `’` dans 7 textes `info_*`, `\'` partout ailleurs. — `res/values/strings.xml:469-480` (A10)
- **M40** « Can't start the war » et « Could not start the war » pour la même famille d'erreurs (un seul « Impossible de démarrer la war » en français). — `res/values/strings.xml:506-511` (A10)
- **M41** Clés en double à valeur identique : `debug_sheet_shocks` = `shocks` dans les deux langues ; en français, `debug_sheet_sub` = `substitution` et `average_score_short` = `form_score`. — `res/values-fr/strings.xml:101, 156, 384, 408, 556, 559` (A10 ; `ui-strings`)

### Duplication, nommage et code mort (15)

- **M42** Extensions à appelant unique : `toSeason`, `enqueueOneTime`, `withTrackStats`. — `extension/DataSnapshotExtension.kt:15`, `extension/ContextExtension.kt:92`, `extension/ListExtension.kt:142` (A01 ; `code-style.md` § Fichiers d'extensions)
- **M43** `rankPilots` et `rankBaggers` sont des fonctions top-level sans récepteur, placées dans le fichier des extensions de `List`. — `extension/ListExtension.kt:186`, `:208` (A01 ; `code-style.md` § Fichiers d'extensions)
- **M44** `MkworldCandidate.teamId` renseigné mais jamais lu. — `model/local/UnknownOpponentDiagnostic.kt:60` (A02 ; `scope.md` (pas de code mort))
- **M45** Le paramètre `teamId` de `getWars`, `writeWar`, `deleteWar`, `getCurrentWar`, `hasCurrentWar`, `listenToCurrentWar`, `deleteCurrentWar` et `syncLocalWar` est un id de **roster** ; ailleurs dans la même interface, c'est un id d'équipe. — `repository/FirebaseRepository.kt:78-96` (A03 ; `code-style.md` § Nommage)
- **M46** `onValueChange` reconstruit la map à la main avec trois branches ; `+` ou `-` sur la map suffit. — `screen/currentWar/CurrentWarViewModel.kt:149-164` (A04 ; `code-style`)
- **M47** Règle « leader ou manager = Leader » recopiée sur plusieurs sites ; fiche et liste des membres ne donnent pas la même priorité au rôle RTDB. — `screen/playerProfile/PlayerProfileViewModel.kt:179`, `screen/teamProfile/TeamProfileViewModel.kt:214-216`, `usecase/FetchUseCase.kt:230` (A05 ; `code-style.md` (extraire à partir de 2 sites))
- **M48** `onDisconnect` et `onDebug` de `PlayerProfileScreen` sans effet : la route ne reçoit jamais `me`, donc jamais les réglages. — `screen/playerProfile/PlayerProfileScreen.kt:69-70`, `screen/RootScreen.kt:314-315` (A05 ; `code-style.md` (code mort))
- **M49** Médaillon d'icône de 44 dp écrit deux fois dans le fichier. — `screen/stats/full/StatsFullScreen.kt:705, 736` (A06 ; `code-style`)
- **M50** Clé du VM Stats partagé écrite deux fois : `statsFullKey` (privée) et `"me-stats"` en dur dans `HomeScreen` ; une divergence casserait le partage sans erreur. — `screen/RootScreen.kt:602`, `screen/home/HomeScreen.kt:181` (A07 ; `code-style.md`)
- **M51** Motif de route de la fiche adversaire recopié en dur au lieu d'être partagé avec `statsComposable`. — `screen/RootScreen.kt:188` (A07 ; `ui-compose.md`)
- **M52** `initialsOf` et `playerAvatarColor` : aides sur `String` utilisées par de nombreux écrans et par `extension/`, mais logées dans deux fichiers de composants. — `ui/stats/MKPodiumCell.kt:147` ; `ui/cells/MKListRow.kt:37` (A08 ; `code-style`)
- **M53** `TeamCrest` et `MKTeamLogo` : deux logos d'équipe avec la même règle de repli (couleur, tag à 2 lettres) recopiée. Le paramètre `color` de `TeamCrest` n'est passé par aucun appelant. — `ui/cells/TeamCrest.kt:20-31` ; `ui/MKAsyncImage.kt:71-84` (A08 ; `ui-components`, `code-style`)
- **M54** Ligne 12p (écusson, « vs … », score, écart) écrite deux fois, pour la war terminée et la war en cours. — `ui/cells/WarCell.kt:63-95` ; `ui/cells/CurrentWarCell.kt:51-82` (A08 ; `code-style`)
- **M55** `PlayerCell.player` est nullable, avec un clic sans effet si `null` ; ses deux appelants passent toujours un joueur. — `ui/cells/PlayerCell.kt:31` (A08 ; `kotlin-style`)
- **M56** `roster_name` du joueur stocké et non nullable, jamais lu hors du miroir. — `proto/mkc_player.proto:43` (A09 ; `data-network.md` § DTO)

### Build, R8 et configuration (7)

- **M57** `libs.material` gardée pour `colorSecondary`, qu'aucune vue Material ne lit (aucun import `com.google.android.material`), et pour un `ConstraintLayout` transitif à deux enfants, remplaçable par un `FrameLayout`. Le retrait des deux supprimerait la dépendance ; à valider par un build. — `app/build.gradle.kts:92`, `res/layout/tab_pdf.xml:26`, `res/values/themes.xml:13` (A10 ; `build-gradle` (dépendance sans usage))
- **M58** `tab_pdf.xml` : `android:src="@drawable/rsl"` toujours remplacé à l'exécution (`TabRenderer.kt:54`), donc plutôt `tools:src` ; `10.dp` au lieu de `10dp` ; indentation et lignes vides irrégulières. — `res/layout/tab_pdf.xml:41, 197, 360-365` (A10 ; `ui-strings` (valeurs d'exemple en `tools:`))
- **M59** Règles R8 larges ou génériques, à réévaluer avec #127 : `-keep class androidx.datastore.** {*;}`, `-keepclassmembers class **.R$*`, 12 `-dontwarn androidx.window.*`. Utilité non vérifiée, faute de build release. — `app/proguard-rules.pro:38, 50, 90-101` (A10 ; `build-release-securite` (« rester ciblé ») ; suivi #127)
- **M60** Clés de `[versions]` nommées d'après un artefact et non la famille : `coilCompose`, `datastorePreferences` (sert aussi à `datastore`), `lottieCompose`, `navigationCompose`, `hiltAndroid`, `protobufKotlinLite` (sert aussi à `protoc`), `roomRuntime` (sert aussi à `room-compiler`), `junitVersion` (AndroidX Test, à côté de `junit`). — `gradle/libs.versions.toml:3,10,12,13,15,20,25,26` (A12 ; `build-gradle` (clé = nom de la famille))
- **M61** `hilt-navigation-compose` ne sert que par transitivité : les 13 imports de `hiltViewModel` viennent de `androidx.hilt.lifecycle.viewmodel.compose`, donc de `hilt-lifecycle-viewmodel-compose`, non déclaré. Déclarer cet artefact à la place. — `gradle/libs.versions.toml:54` ; `ui/BaseScreen.kt:33` (A12)
- **M62** `protobuf-kotlin-lite` déclaré alors que seule la génération `java` lite est active, sans DSL Kotlin : `protobuf-javalite`, qu'il tire, suffit. À confirmer par un build. — `gradle/libs.versions.toml:79` ; `app/build.gradle.kts:163-167` (A12 ; `build-gradle` (dépendance sans usage))
- **M63** Prérequis `google-services.json` absent de la section Build : un clone neuf échoue alors que le texte annonce un seul blocage, le SDK. — `CLAUDE.md` § Build (A13)

### Commentaires et mise en forme (17)

- **M64** Commentaire périmé : les rosters serviraient au « regroupement des stats » par équipe parente, alors que `withFullTeamStats` donne une ligne par id d'opposant, sans fusion. — `database/entities/TeamEntity.kt:18-20` (A01 ; `code-style.md` § Commentaires)
- **M65** Commentaire d'historique (« Même nom "mk_db" : les données locales existantes sont conservées ») : décrit une transition passée, pas le code. — `database/DatabaseModule.kt:21` (A01 ; `code-style.md` § Commentaires)
- **M66** Commentaires sur un écart d'éclairs « neutre » qui n'existe pas dans `FormStats`. — `model/local/Stats.kt:265` (A02 ; `code-style.md` (décrire le code actuel))
- **M67** En-têtes de section décoratifs et en anglais (« 12 players », « 24 players »). — `model/local/WarDetails.kt:25`, `:52` (A02 ; `code-style.md`)
- **M68** Commentaires d'historique ou de consigne (« pour ne pas casser les sites d'appel », « ne pas réintroduire de tri parallèle »). — `model/local/Stats.kt:22-24`, `:27-28` (A02 ; `code-style.md`)
- **M69** KDoc de `WorkerRepositoryInterface` limitée aux tâches « ponctuelles » alors qu'elle enfile aussi la synchro périodique. — `repository/WorkerRepository.kt:22-25` (A03 ; `code-style.md` § Commentaires)
- **M70** Imports hors ordre en tête de fichier. — `repository/DataStoreRepository.kt:3-4` (A03 ; `code-style.md`)
- **M71** Commentaires verbeux ou en capitales (« MUTUALISÉE », répété). — `screen/addTrack/AddTrackScreen.kt:193`, `:225` (A03 ; `code-style.md` § Commentaires)
- **M72** Commentaires : numérotation des sections qui saute de 3 à 5 ; KDoc qui justifie la mutualisation par « ≥ 2 appelants ». — `screen/currentWar/CurrentWarScreen.kt:144` ; `screen/addWar/AddWarViewModel.kt:221` (A04 ; `code-style`)
- **M73** Accolades mal indentées en fin de `BaseScreen` / `MKBottomSheet`. — `screen/debug/DebugScreen.kt:274-277` (A04 ; `code-style`)
- **M74** `@OptIn(ExperimentalFoundationApi)` sans API expérimentale visible dans le fichier (retrait à confirmer par un build) ; KDoc « ally » au lieu d'« allié ». — `screen/profile/ProfileScreen.kt:28`, `:30` (A05 ; `code-style.md`)
- **M75** Commentaire obsolète : `Pair(1,"Allies")` n'existe plus. — `screen/stats/ranking/StatsRankingViewModel.kt:165` (A06 ; `code-style`)
- **M76** KDoc en pavé qui cite des détails d'implémentation (« Logique mono-consommateur → dans le VM », « pas flowOn »). — `screen/warList/period/PeriodViewModel.kt:39-44`, `screen/warList/WarListViewModel.kt:161-164` (A07 ; `code-style.md`)
- **M77** KDoc de `StatCard` limitée au pôle Stats et aux fiches, alors que la carte sert aussi au Profil et aux wars. — `ui/stats/MKStatCard.kt:43-46` (A08 ; `code-style`)
- **M78** Forme : lignes de 160 à 240 caractères, `,)` en fin d'appel. — `usecase/FetchUseCase.kt:235`, `:279`, `:330` ; `ui/MKText.kt:19` ; `ui/MKLoaderDialog.kt:18` (A09 ; `code-style.md`)
- **M79** Commentaires de section périmés ou incomplets : « maps », « (bis) » ; le commentaire d'`app_language` n'existe qu'en anglais. Les clés ajoutées après la ligne 501 n'ont plus de section. — `res/values/strings.xml:131, 149, 652` (A10 ; `code-style` (limité au Kotlin))
- **M80** Commentaires R8 au passé (« jadis en `.*` », crash de `MKCPlayerResponse`) : ils racontent l'historique au lieu de décrire la règle. — `app/proguard-rules.pro:13, 24-26` (A10 ; `code-style` (limité au Kotlin))

### Déjà suivi, non recompté

- **A4** (#126) App Check non imposé : le quota des Cloud Functions se contourne en recréant des comptes anonymes. — `functions/index.js:16` (A11)

## Documentation

Écarts doc ↔ code, dédoublonnés (45, plus 8 limites). Le code fait foi ; rien n'est appliqué.

### TECHNICAL.md (T)

- T§2 (L66) — modifier — « Moshi (codegen KSP) » est incomplet : les convertisseurs Room utilisent la réflexion (`moshi-kotlin`, `KotlinJsonAdapterFactory`), ce que dit déjà L936 : `gradle/libs.versions.toml:84`, `database/converters/MoshiListConverter.kt:8`. (A12)
- T§3 (helpers du roster hôte) — modifier la signature : `hostDisplayTeam(id, unknownName)` — `extension/MKCTeamExtension.kt:17`. (A01)
- T§3 « Gestion des States Compose » (L136) — modifier — `teamSearch` / `playerSearch` n'existent plus ; les champs sont `teamQuery` / `playerQuery`, et « plus de `remember` » raconte l'historique : `screen/registry/RegistryScreen.kt:60-61`. (A05)
- T§4 — supprimer « plus de `MKDatabase.getInstance(context)` » et, § 10, « ne porte plus de singleton statique » : historique, sans objet dans le code — `database/MKDatabase.kt:28`. (A01)
- T§4 (L161) — modifier : `LoginUseCase` et `CurrentRoleUseCase` sont aussi `@Singleton` — `usecase/LoginUseCase.kt:42`, `usecase/CurrentRoleUseCase.kt:27`. (A09)
- T§5 « AddWar — liste des adversaires » (L257) — modifier — `MKSearchStatus` est rendu par `TeamProfileScreen` (`AddAllySheet`) et `RegistryScreen`, pas par `ProfileScreen` : `screen/registry/RegistryScreen.kt:95`, `screen/teamProfile/TeamProfileScreen.kt:116`. (A05)
- T§5, table des routes (L236) — modifier — `Player/Profile/{id}` ne reçoit jamais `me` : tous les appels passent un id : `screen/RootScreen.kt:134`, `:166`, `:332` ; `me` ne sert qu'au pôle : `screen/profile/ProfileScreen.kt:40`. (A05)
- T§5 « Voir par période » (L259) — modifier — le `combine` porte aussi `_kindFilter` ; pas de `_state` dans ce VM ; filtre `!is24p` et non `teamOpponent.size == 1` : `screen/warList/period/PeriodViewModel.kt:87-91,110`. (A07)
- T§5 (L269) — modifier — l'en-tête de `StatsFullScreen` passe par `PlayerMedallion` pour un joueur, pas par `MKAsyncImage` + `MKTeamCrestPlaceholder` : `ui/stats/MKStatCard.kt:118-126`. (A08)
- T§5 (L263) — modifier `MKTeamLogo(team, size)` : un paramètre `modifier` existe, non transmis au placeholder ; ajouter `RegistryScreen` aux consommateurs — `ui/MKAsyncImage.kt:71`, `screen/registry/RegistryScreen.kt:148`. (A09)
- T§6 « Identité MKCentral » (L337) — modifier — `MKCTeamRoster` n'a ni `teamId` ni `mode` ; filtrable par `game` seul : `model/network/mkcentral/MKCTeamRoster.kt:8-15`. (A02)
- T§7 (Helpers, `forRoster`) — modifier la liste des utilisateurs : ajouter `MapDetailViewModel` et `OpponentDetailViewModel` (le § 9.12 le dit déjà) — `screen/stats/map/MapDetailViewModel.kt:108`, `screen/stats/opponent/OpponentDetailViewModel.kt:132`. (A01)
- T§7 (L409) — modifier — l'échec tracé est celui de `syncLocalWar`, `restoreCurrentWarIfHost` n'existe plus : `screen/welcome/WelcomeViewModel.kt:175-183`. (A07)
- T§7 (L409) — modifier — état vide de l'Accueil : `period_empty` avec « Tout l'historique », `empty_wars` seulement pour une saison : `screen/welcome/WelcomeScreen.kt:184`. (A07)
- T§7 (L408) — modifier — la clé de la cellule de war est `war-{id}`, pas `war.id` : `ui/cells/WarCell.kt:45`. (A08)
- T§8 « Calculs en 24p » (L495) — modifier — sans scores, le défaut n'est pas `[0,0,0]` mais une entrée à 0 par équipe, hôte compris (4 en 24p) ; T §9.2 est juste : `model/local/WarDetails.kt:56-59`. (A02)
- T§9.1 (L573) — modifier — `opponentScore` n'est ni privé ni « non affiché » : propriété publique, affichée par `MKTrackCell` : `model/local/WarDetails.kt:127`, `ui/cells/MKTrackCell.kt:158`. (A02)
- T§9.1 (L575) — modifier — `displayedResult` est lu par `TrackDetailsScreen`, pas par `MKTrackCell` (qui compose son texte) : `screen/trackDetails/TrackDetailsScreen.kt:161`, `ui/cells/MKTrackCell.kt:158`. (A02, A08)
- T§9.2 (L605) — modifier — `penaltyOf` est utilisée par `TabRenderer`, plus par `PDFRepository` ; ajouter `WarSummaryCells` : `repository/render/TabRenderer.kt:112`, `ui/cells/WarSummaryCells.kt:82`. (A02)
- T§9.2 (L609) — modifier : `AddTrackViewModel` ne relit pas la war du DataStore à la confirmation, il part de la dernière copie reçue (`screen/addTrack/AddTrackViewModel.kt:100`, `:273`) ; seul `EditTrackViewModel` la relit (`screen/editTrack/EditTrackViewModel.kt:157`). (A03)
- T§9.2 (L588) — modifier — `WarCellViewModel` reprend `WarDetails.date` sans la reformater : `ui/cells/WarCellViewModel.kt:56`. (A08)
- T§9.7 (`averagePoints`, `sizeOrOne`) — modifier : la moyenne vient de `averageScoreOf` (`average()`, `null` si vide), pas de `warScores.sizeOrOne()` ; `sizeOrOne` ne sert plus qu'à `MapStats.teamScore` — `model/local/Stats.kt:231`, `:333`. (A01)
- T§9.7 (L728) — modifier — « shocks → neutre (pas de couleur) » : aucun écart d'éclairs n'est calculé ni affiché : `model/local/Stats.kt:288-291`, `screen/stats/full/StatsFullScreen.kt:446`. (A02, A06)
- T§9.9 (« Nav — `onOpponent` ») — modifier — condition du Tab = `!is24p` ; retirer « expose un nouveau callback » (historique) : `screen/warDetails/WarDetailsScreen.kt:93`. (A07)
- T§9.9 (L789) — modifier — en 24p, `MKTrackCell` n'affiche que le score, sans écart : `ui/cells/MKTrackCell.kt:158-168`. (A08)
- T§9.9 (L812) — supprimer `InitStatsWorker` des consommateurs de wars triées : il ne lit aucune war — `worker/InitStatsWorker.kt:32-49`. (A09)
- T§9.11 (`playerLogo`, `teamLogo`) — modifier : « préfixés `https://mkcentral.com` » ; le VM transmet le chemin tel quel, le composant préfixe — `screen/stats/full/StatsFullViewModel.kt:224-225`. (A06, A08)
- T§10 (DAO) — supprimer « `@Insert(REPLACE)` » de `PlayerDao` : seul `@Upsert` existe — `database/dao/PlayerDao.kt:30`. (A01)
- T§10 (DAO) — ajouter `UPDATE PlayerEntity SET currentWar='' WHERE currentWar=(:warId)` (`releaseCurrentWar`) — `database/dao/PlayerDao.kt:21`. (A01)
- T§11 (L980) — modifier : `awaitSnapshot()` s'appuie sur `Task.awaitResult()`, pas sur un `suspendCancellableCoroutine` propre (`repository/FirebaseRepository.kt:154`). (A03)
- T§11 SeasonRepository (L1018) — ajouter : la saison sélectionnée (`seasonFilter`, `select`), décrite seulement en § 9.11 (`repository/SeasonRepository.kt:30`). (A03)
- T§12 (L1091) — modifier — « Quota commun aux deux fonctions » est faux : chaque fonction 2e génération est déployée comme un service distinct, avec ses propres instances ; la `Map` de module n'est donc pas partagée. Le quota réel est de 10 appels par uid, **par fonction** et par instance — `functions/index.js:19`. Déduit du modèle de déploiement, non mesuré. (A11)
- T§12 (L1091) — ajouter — le quota est décompté avant le contrôle des paramètres : un appel invalide le consomme — `functions/index.js:31`, `65-66`. (A11)
- T§15 (L1223) — modifier — la doc dit la saisie des scores en `toIntOrNull() ?: 0` ; le code refuse un score non convertible avec `tab_score_too_big` : `screen/editTab/EditTabViewModel.kt:164-169`. (A04)
- T§17 (« En build debug seulement ») — modifier — ajouter « Lancer la synchro (worker) », classé par la doc parmi les outils toujours visibles : `screen/debug/DebugScreen.kt:246-249`. (A04)

### FUNCTIONAL.md (F)

- F§7 (L256) — modifier — le message « pas assez » vaut pour circuits et adversaires ; pilotes et baggeurs gardent un podium partiel et un Flop masqué s'il est vide : `ui/stats/MKPodiumSectionCard.kt:50-65`. (A08)
- F§11 « Annuler la war … (avec une confirmation) » — modifier — la confirmation est le texte de l'onglet ; un seul appui sur « Supprimer la war » supprime, sans dialogue : `screen/currentWar/CurrentWarActionsScreen.kt:254-279`. (A04)
- F§12 « Le bagging et les shocks » (L486) — modifier — « l'évolution de cette stat s'affiche sans couleur » : aucune évolution affichée (L500 est juste) : `screen/stats/full/StatsFullScreen.kt:446`. (A02, A06)
- F§12 (L447) — modifier — « Tops », « Bottoms », « Top 3 » et « Bot 3 » ne « suivent » pas la langue : les libellés sont identiques en français et en anglais, et le Tab ne les affiche pas — `res/values/strings.xml` et `res/values-fr/strings.xml` (`stats_tops`, `stats_bottoms`, `stats_top_n`, `stats_bot_n`) ; usages dans `ui/stats/MKTopBottomStatsCard.kt:34-69` et `ui/stats/MKDistributionCard.kt:75-76` seulement. (A10)

### AUDIT.md (A)

- A§1 A4 (L33) — modifier — même précision « par fonction » sur le quota — `functions/index.js:19`. (A11)

### CLAUDE.md et données de test

- `test-data/JOUEURS_MATRICE.md` L5 — modifier : le user est créé Leader si leader **ou manager** (`usecase/LoginUseCase.kt:94`), et le rôle du jeu n'est pas prioritaire : la synchro applique d'abord les drapeaux MKCentral (`usecase/FetchUseCase.kt:229`). (A03)
- `test-data/JOUEURS_MATRICE.md` — ajouter : une colonne « Manager MKCentral », sans laquelle le rôle après synchro ne se déduit pas (`model/network/mkcentral/MKCTeamPlayer.kt:12`). (A03)
- `CLAUDE.md` § Build — modifier : « Sans `local.properties` le build passe ; seul l'emplacement du SDK bloque » omet `app/google-services.json`, exigé par le plugin `google-services` (déjà dit en T§18) — `CLAUDE.md` § Build, `app/build.gradle.kts:10`. (A13)
- `CLAUDE.md` § Layout — ajouter : `api/`, `activity/`, `application/`, `serializers/`, présents dans le package et non cités. (A13)
- `docs/recette/test-data/IMPORT.md` (L29) — modifier : « pas seulement les équipes 874 et 2601 », alors que le jeu couvre aussi 3240 et 3266. (inventaire doc, non confronté au code)

### Limites à documenter seulement si le constat n'est pas corrigé

- **O1** · A§5 C2 — ajouter : une liste RTDB à trous lève une exception hors du `runCatching` (O1) — `extension/DataSnapshotExtension.kt:20`. (A01)
- **O7** · F§11 (War en cours) — ajouter — hors ligne après fermeture de l'app, la war en cours ne s'affiche pas, même si elle est sur le téléphone : `screen/currentWar/CurrentWarViewModel.kt:98`. (A04)
- **O11** · T§5 « Fiche joueur » (L267) et F §15 — ajouter — bascule de rôle avec un rôle qui a baissé : aucun message, contrairement aux trois autres actions gardées : `screen/playerProfile/PlayerProfileViewModel.kt:268`. (A05)
- **O12** · F§9 « Se déconnecter » — modifier — l'avertissement ne couvre que les wars validées à envoyer, pas une war en cours dont la saisie n'est pas reçue : `screen/playerProfile/PlayerProfileViewModel.kt:333`. (A05)
- **O18** · F§6 « Le détail d'une course » (L227) — modifier — le compteur s'affiche « ×n », pas « xn » (format `shock_count_format`) : `screen/trackDetails/TrackDetailsScreen.kt:141`. (A07)
- **O23** · T§13 (L1166) — ajouter la limite : un partant déjà retiré de Room par une synchro n'est plus vu par `manageTransferts` — `usecase/FetchUseCase.kt:241-243`, `repository/DiagnosticRepository.kt:530`. (A09)
- **O24** · T§5 (L265) — ajouter la limite : hors pôles, `BaseScreen` ne réserve que 16 dp en bas, sans inset de barre de navigation — `ui/BaseScreen.kt:138`. (A09)
- **O25** · T§13 (L1156) — ajouter : les fiches lues par `restoreCurrentWarPlayers` n'ont pas de sous-délai propre (seuls avatars et alliés en ont un) — `usecase/FetchUseCase.kt:271-281`. (A09)

## Cahier de tests

### Rôles du jeu de test écrasés par la synchro

Mécanisme décrit en [synthèse](#à-savoir-avant-la-prochaine-recette). État attendu d'après les drapeaux de `docs/recette/test-data/JOUEURS_MATRICE.md` (A03, A05) :

| Joueurs | Jeu importé | Après une synchro | Certitude |
|---|---|---|---|
| 5052 Guyal, 26648 Nosta | Admin | Leader | sûr (Leader MKCentral) |
| 17470 Vava ; 36237, 28234, 67946, 42065 (équipe 2601) | Membre | Leader | sûr (Leader MKCentral) |
| 18595 Larii, 16304 Hope, 62790 iKamZ | Leader | Membre, **sauf** s'ils sont managers | à vérifier : drapeau manager non relevé |
| 20230 Fraude | Admin | Admin, **sauf** s'il est manager | à vérifier : idem |
| 13963, 28695, 8787 | Leader | Leader | sûr |

« Sûr » vaut si les drapeaux du fichier sont à jour. Annexe A : CT-17.12 a vu Guyal « Leader », mais CT-17.13, 17.16, 18.4 et 25.41 y sont OK avec Guyal Admin, verdicts non reproductibles avec le code actuel.

À modifier :

- § 0.1 `C-Admin` — prendre un Admin RTDB ni leader ni manager MKCentral (20230 Fraude si son drapeau manager est faux, sinon un membre passé à 1 par `rtdb.py`), pas 5052 ni 26648. (A03)
- § 0.1 `C-Leader` — citer d'abord 13963, 28695, 8787 ; garder 18595, 16304 et 62790 seulement si leur statut de manager est vérifié. § 0.2 : dire que la colonne « Rôle » vaut avant toute synchro. (A03)
- CT-3.9, CT-17.13, CT-17.16, CT-18.4, CT-25.41 — l'attendu « Guyal Admin » est faux après synchro ; changer de joueur. CT-25.41 : « tous les autres Membre » est faux aussi pour 17470. (A03, A05)
- CT-17.12 — l'étape 2 attend Guyal Leader, l'étape 4 l'utilise comme `C-Admin` sans bouton « Basculer… » : contradictoire ; l'équipe 874 n'a aucun Admin hors direction, en créer un par `rtdb.py`. (A03, A05)
- CT-17.17 — relever `users/874` juste après l'import et avant toute session, sinon Guyal vaut 2. (A03, A05)
- CT-17.5 — « les autres Membre » est faux pour 36237, 28234, 67946 et 42065. (A03)
- CT-8.17, CT-9.9 — verdict inchangé (les deux rôles créent une war), mais Guyal n'y teste plus le rôle Admin. (A03)
- CT-4.18 — l'étape 2 attend 2 pour 16304 après une entrée en matrice : vrai seulement s'il est manager. (A03)
- CT-3.16 — Hope y est `C-Membre`, § 0.1 le classe `C-Leader`. (A03)

### Couverture manquante (38)

- War RTDB dont `tracks`, `positions`, `penalties` ou `scores` a un trou (index absent). CT-9.4 ne teste qu'une war sans champ clé, filtrée sans erreur — `extension/DataSnapshotExtension.kt:20-30`. (A01)
- Activité recréée (taille de police, thème) pendant le dialogue de permission de l'inscription, puis réponse. CT-3.48 ne recrée l'activité que pendant la synchro et la déconnexion — `activity/MainActivity.kt:39-46`. (A01)
- « Mettre à jour » sans Play Store ni navigateur : message, pas de plantage. CT-3.32 ne couvre que l'autorisation Discord — `activity/MainActivity.kt:85`. (A01)
- Course à égalité 41 – 41 : comptée « nulle » dans le bilan de la fiche circuit et non gagnée dans « Courses gagnées » : `model/local/Stats.kt:166`, `model/local/Stats.kt:331`. (A02)
- Saisie : war annulée ou validée sur un second appareil du créateur pendant l'assistant, puis « Confirmer » ; attendu : aucune écriture (pendant de CT-11.45, qui ne couvre que l'édition ; O4). (A03)
- Saisie : joueur remplacé sur un second appareil après avoir reçu sa position (O5). (A03)
- Synchro : rôle Leader RTDB d'un non-dirigeant MKCentral remis à 0, et leader MKCentral à 0 ou 1 passé à 2, avec lecture de `users/{teamId}`. CT-17.14 n'en couvre qu'une partie et est `manuel`. (A03)
- Première war après un changement d'équipe dont la lecture des saisons a échoué (O6). (A03)
- War en cours, app tuée puis rouverte **hors ligne** : CT-9.17 rouvre l'écran sans tuer l'app, et aucun cas lu ne couvre ce chemin — `screen/currentWar/CurrentWarViewModel.kt:93-109`. (A04)
- Double appui sur « Partager le tab » : CT-13.25 ne couvre que le tab classique — `screen/editTab/EditTabViewModel.kt:122-130`. (A04)
- Changement de style, de champ ou de lignes **pendant** « Génération… » : la génération est annulée et le bouton redevient actif ; CT-13.6 ne modifie qu'après l'aperçu — `screen/editTab/EditTabViewModel.kt:87-90`. (A04)
- Recréation de l'activité pendant la génération ou l'écriture du tab — `screen/editTab/EditTabViewModel.kt:70`. (A04)
- Aperçu des wars officielles : « Annuler » vide l'aperçu sans écriture ; CT-17.47 ne joue que la confirmation — `screen/debug/DebugViewModel.kt:314-316`. (A04)
- Bascule de rôle alors que son propre rôle a baissé (bouton encore affiché) ; `CT-17.50` ne couvre qu'allié et saison : `screen/playerProfile/PlayerProfileViewModel.kt:268`. (A05)
- Déconnexion avec une war en cours saisie hors ligne et non reçue : `screen/playerProfile/PlayerProfileViewModel.kt:333`. (A05)
- Ajout en allié depuis la fiche d'un joueur déjà allié et engagé, ajouté par un autre téléphone depuis la dernière synchro : `repository/FirebaseRepository.kt:401`. (A05)
- Double appui et attente hors ligne sur « Ajouter en tant qu'allié » : `screen/playerProfile/PlayerProfileViewModel.kt:233`. (A05)
- Carte « Forme & séries » d'un joueur sans war entière : CT-14.32 crée la situation mais ne vérifie pas ce texte — `screen/stats/full/StatsFullScreen.kt:745-747`. (A06)
- Classements › Joueurs : un joueur n'ayant que des wars partielles est absent, alors qu'il figure dans « Meilleurs baggeurs » — `screen/stats/ranking/StatsRankingViewModel.kt:173`. (A06)
- Classements : curseur à 2, tri winrate, entrées toutes sous 3 : message affiché — `screen/stats/ranking/StatsRankingScreen.kt:149`. (A06)
- Accueil, joueur sans photo ou photo non chargée : fond du médaillon de salutation à la couleur de l'équipe. CT-20.7 passe par cet écran sans contrôler le fond : `screen/welcome/WelcomeScreen.kt:133`. (A07)
- Détail de war : pseudo long avec éclairs, icône et compteur visibles : `screen/warDetails/WarDetailsScreen.kt:147-163`. (A07)
- Détail de course : joueur à 1 éclair (icône seule attendue par la rule), puis à 2 ou 3 : `screen/trackDetails/TrackDetailsScreen.kt:134-147`. (A07)
- Période : plage choisie conservée après ouverture d'une war puis retour : `screen/warList/period/PeriodViewModel.kt:88`. (A07)
- Carte Informations du Profil avec un nom d'équipe long : le tag doit rester lisible (O21 ; CT-17.51 ne couvre que la ligne de membre) — `ui/cells/ProfileCells.kt:172-178`. (A08)
- Bannière « En direct · 24 joueurs » et son rendu en 24p, à classer au pôle 26 (N/A v1) — `ui/cells/CurrentWarBanner.kt:46`, `ui/cells/CurrentWarCell.kt:87-118`. (A08)
- War 24p avec un score orphelin dans la liste (pôle 26, O22) — `ui/cells/WarCell.kt:133`. (A08)
- Transfert après synchro : membre parti de MKCentral, « Rafraîchir les données », puis « Mettre à jour les transferts » ; vérifier `newAllies/`, `users/` et son nom dans les wars passées — `usecase/FetchUseCase.kt:241`. CT-4.38 ne vérifie que sa disparition de la liste. (A09)
- Synchro avec war en cours et plusieurs joueurs absents de Room, fiches MKCentral lentes : la synchro doit aboutir — `usecase/FetchUseCase.kt:271`. CT-4.35 ne couvre que les alliés. (A09)
- Tournoi illisible pendant le worker alors que la synchro réussit : ni notification, nouvelle tentative — `worker/UpdateDataWorker.kt:43`. (A09)
- Accueil, Momentum avec 2 à 4 wars : aucun cas ne contrôle le nombre annoncé sous la courbe (« évolution du score sur N wars ») — `screen/welcome/WelcomeScreen.kt:318`. (A10)
- Langue système écrite de droite à gauche (arabe, hébreu) : l'interface reste en anglais, mais `supportsRtl="true"` laisse le système inverser la mise en page — `app/src/main/AndroidManifest.xml:19`. CT-20.2 ne couvre que l'allemand et l'espagnol. (A10)
- `revokeDiscordToken` authentifié avec `token` absent, vide ou de plus de 512 caractères → `INVALID_ARGUMENT` ; seul l'appel sans session est couvert (CT-23.10) — `functions/index.js:88`. (A11)
- `codeVerifier` fourni mais vide, non textuel ou trop long → `INVALID_ARGUMENT` — `functions/index.js:73`. (A11)
- Secret serveur erroné sur le projet de test → `INTERNAL`, et « Oups ! » dans l'app — `functions/index.js:56`. (A11)
- CT-23.14 ne teste la forme que sur `users`. Ajouter `newAllies`, `wars`, `currentWars`, `seasons/{teamId}/0` et `tags/0` (compte inscrit dans `tagWriters/`) — `database.rules.json:16,24,31,38,45`. (A13)
- Écriture de `{"currentWar":""}` sans `id` sur `users` et `newAllies`, acceptée (chemin de `releaseCurrentWar`) — `database.rules.json:8,16`. (A13)
- `PUT seasons/ct239` avec une valeur simple (`1`), acceptée aujourd'hui (M6) — `database.rules.json:35-40`. (A13)

### Cas à modifier (40, dont 9 ci-dessus)

- CT-3.2 : ajouter le prérequis `F-Discord`. Sans fonctions déployées, l'échange échoue aussi sur « Oups ! » : le cas passerait sans avoir testé le compte non lié — `functions/index.js:64`. (A11)
- CT-3.15 : les pages « liens » et « notifications » s'affichent sur toutes les versions, pas seulement Android 12+ / 13+ (cf. `CT-3.45`, `CT-5.5`) : `screen/signup/SignupScreen.kt:46`. (A05)
- CT-3.41, CT-3.49, CT-3.50 : le code n'écrit aucun journal en cas de succès ; la preuve « un appel à l'heure de… » dépend des seuls journaux de la plateforme. À confirmer sur un projet déployé — `functions/index.js:86-91`. (A11)
- CT-3.44 : « Se déconnecter » est inaccessible pendant « Rafraîchir les données » (dialogue modal non refermable) ; lancer la synchro par Debug › « Lancer la synchro (worker) » : `screen/playerProfile/PlayerProfileScreen.kt:131`, `ui/MKLoaderDialog.kt:14`. (A05)
- CT-4.38 : ajouter l'attendu sur les wars passées du joueur parti (nom ou « Joueur inconnu »). (A09)
- CT-7.2 : l'attendu ne vérifie ni la pastille V/N/D, ni l'écart, ni « Courses gagnées : n/12 » — `ui/cells/WarCell.kt:72-93`. (A08)
- CT-7.15 — l'étape 2 ouvre une course d'une war en cours : ajouter `W-EnCours` aux prérequis et passer en grappe `G-WAR` (`screen/trackDetails/TrackDetailsScreen.kt:86`). (A07)
- CT-7.23 — onglet Joueurs : attendre précisément « Aucune war sur cette période », comme l'onglet Wars (`screen/warList/period/PeriodScreen.kt:107-114`). (A07)
- CT-7.24 — « triée selon la colonne triée » : préciser le tri, wars jouées en entier décroissantes, sans choix de colonne (`screen/warList/period/PeriodViewModel.kt:148`). (A07)
- CT-8.15 : l'étape 1 propose « Créer une war de test **avec tournoi** », option absente de `TestWarParams` ; ne garder que la war créée par l'assistant — `screen/debug/DebugScreen.kt:339-346`. (A04)
- CT-9.5 : écart « `0` (ou `+0`) » ; le code n'affiche que « 0 » — `ui/cells/WarSummaryCells.kt:221`. (A08)
- CT-11.3 — une place prise est absente de l'arbre d'accessibilité (`screen/addTrack/AddTrackScreen.kt:449`) : l'assertion est « absente du dump ». (A03)
- CT-11.15 : attend « ×1 » pour un éclair, contraire à la rule ; adapter avec la correction de O18 — `screen/trackDetails/TrackDetailsScreen.kt:134-147`. (A07, A08)
- CT-11.20 — « remplacement d'un allié sorti » est irréalisable par la war de test, qui ne tire que des joueurs du roster (`repository/DiagnosticRepository.kt:439`) : prendre un titulaire sorti. (A03)
- CT-14.8 : repère les boutons ⓘ par le libellé de la stat ; adapter si M23 est corrigé — `ui/stats/MKStatInfoButton.kt:49`. (A08)
- CT-15.3 : `e` attend « Chris / Xooo » ; la cellule n'affiche que le premier pseudo, comme le dit CT-14.33. Attendre « Chris » (la recherche porte bien sur le nom complet) — `screen/stats/ranking/StatsRankingScreen.kt:193`, `screen/stats/ranking/StatsRankingViewModel.kt:265`. (A06)
- CT-15.10 : « Pas assez de données… » n'est pas garanti au tri Occurrences, affiché par défaut et sans seuil. Ajouter une étape « tri Winrate ou Score » — `screen/stats/opponent/OpponentDetailViewModel.kt:207-210`. (A06)
- CT-16.4 : l'étape 3 (« effacer puis retaper ») contourne l'absence de relance ; à revoir si le constat est corrigé : `screen/registry/RegistryViewModel.kt:44`. (A05)
- CT-17.1, `CT-17.4`, `CT-17.33` : libellés d'informations et badge MKCentral sont en majuscules dans le dump (« MEMBRE DEPUIS », « PROFIL MKCENTRAL ») ; comparer sans casse, comme `CT-17.16` : `ui/cells/ProfileCells.kt:171`, `:88`. (A05)
- CT-18.9, étape 4 : préciser le second toast possible. Rôle lu mais war illisible : « Impossible de démarrer une nouvelle saison pendant une war » — `screen/teamProfile/TeamProfileViewModel.kt:280`. (A06)
- CT-20.1, étape 1 : exclure de la liste surveillée les valeurs trop courtes (`win_short` « V », `tie_short` « N », `loss_short` « D », `app_language` et `pdf_rank_locale` « fr »), qui donnent de faux positifs dans un dump anglais — `res/values-fr/strings.xml:128-130, 636, 652`. (A10)
- CT-20.1, relevé anglais : « Tops » / « Bottoms » et « Top 3 » sont identiques dans les deux langues, ils ne prouvent pas la traduction — `res/values-fr/strings.xml:628-631`. (A10)
- CT-20.2 : en allemand ou espagnol, vérifier aussi les mois de Wars et la date de création d'équipe (O3). CT-20.14 ne couvre que « Voir par période » — `extension/DateExtension.kt:11`, `screen/warList/WarListViewModel.kt:183`. (A01, A07)
- CT-20.6 : ajouter la navigation à 3 boutons et les écrans hors pôles (récap de création de war, résumé de course, dernière ligne de l'Annuaire) (O24). Le passage noté OK n'a porté que sur les 5 pôles, en gestes — `ui/BaseScreen.kt:138`. (A05, A09)
- CT-23.2 : l'étape 3 fait un `PUT currentWars/ct232` avec `1` et attend 200. Le `.validate` exige `id`, `teamHost`, `teamOpponent` : la réponse sera 401. Envoyer `{"id":1,"teamHost":"ct232","teamOpponent":["y"]}` et adapter le dernier `GET` — `database.rules.json:31`. (A13)
- CT-23.4 : le `PUT wars/4031/ct234` avec `{"id":"ct234"}` est refusé pour sa forme (401), non pour le droit d'accès ; l'attendu « 200 avec les règles actuelles » est faux pour cette requête et masque le défaut visé. Envoyer un corps complet — `database.rules.json:24`. (A13)
- CT-23.15 : préciser que le quota est propre à chaque fonction ; les appels à `revokeDiscordToken` ne s'ajoutent pas à ceux de `exchangeDiscordCode` — `functions/index.js:19`. (A11)
- CT-25.14 : l'étape 4 lit « Distribution des positions » alors que le cas reste en « Équipe », où cette carte n'existe pas (cf. `CT-14.18`) ; préciser « Individuelles » ou une fiche : `screen/stats/full/StatsFullScreen.kt:314`. (A02, A08)
- (N/A v1) `CT-26.14` : retirer « ses courses comptent dans les circuits, CT-26.7 », même preuve que ce cas. (A02)
- Synthèse (L5334-5367) : 617 cas hors N/A annoncés, 643 comptés par les titres ; écarts aux pôles 3, 5, 8, 9, 10, 11, 13, 14, 17, 20, 23 et 26. (inventaire doc)
- Annexe A : 260 des 666 cas n'ont aucune ligne de résultat, et les verdicts précèdent les tickets récents ; à rejouer plutôt qu'à réécrire. (inventaire doc)

### Cas obsolètes (3)

- (N/A v1) `CT-26.7` : les courses 24p n'entrent ni dans Classements › Circuits ni dans la fiche circuit : `screen/stats/ranking/StatsRankingViewModel.kt:159`, `screen/stats/map/MapDetailViewModel.kt:111`. (A02)
- CT-11.42, note « Risque connu : les joueurs ne sont relus que sur une nouvelle émission de la war » — à supprimer : les joueurs Room sont observés (`screen/addTrack/AddTrackViewModel.kt:103`). (A03)
- CT-7.27 — supprimer le « Constat recette 20/12 : KO » : sans saison, la plage part bien de la 1ʳᵉ war (`screen/warList/period/PeriodViewModel.kt:172`). Le cas reste valable. (A07)

### Pôles non vérifiés

- **Lus par aucune zone, donc non vérifiés** : pôle 24 (Parcours de bout en bout, CT-24.1 à 24.14), § 1 Fumée (renvois aux pôles), annexes B, C et D. Vus par le seul inventaire de la doc.
- Annexe A : consultée seulement pour les cas de rôles.
- Pôles 2 à 23 et 25 à 27 : lus en entier par au moins une zone, sauf une partie de CT-25.3 en A06 (pôle relu par A02 et A08). Les valeurs du pôle 25 n'ont pas été recalculées.
- Lu ne veut pas dire joué : aucun cas n'a été exécuté.
