# Jeu de données de test pour la RTDB

Généré par `gen_rtdb.py` (déterministe, graine fixe) : `python3 docs/recette/test-data/gen_rtdb.py`.
Les JSON et `ATTENDUS.md` ne sont pas versionnés : lancer le script pour les produire avant l'import.
Valeurs de référence des stats : `ATTENDUS.md` (avec le tableau situations de données → wars scénario). Cas de test chiffrés : `../CAHIER_TESTS.md` (pôle « Exactitude des statistiques »). Joueurs simulables via Debug › Matrix : `JOUEURS_MATRICE.md`.

## Import par script

`python3 .claude/scripts/rtdb.py import --team 3240` (équipe dédiée) ; `--allow-team <id>` pour une autre équipe ;
`import --allow-team all` remplace les 4 nœuds en entier. `export [--team T]` produit un snapshot JSON de référence.
Config : `RTDB_SA_JSON` (JSON du compte de service, hors dépôt) et `RTDB_URL` (base de test) en variable d'environnement ou dans `local.properties`.
Gardes : `RTDB_URL` doit être en https sur l'hôte exact `stats-mkworld-debug…` (sinon refus, le jeton ne part pas) ; `python3 .claude/scripts/rtdb.py selftest` les vérifie sans réseau. Sans `--team`, `import` cible l'équipe 3240.

## Fixtures de wars (lecture sans saisie)

`python3 .claude/scripts/rtdb.py fixtures --allow-team 874` ajoute 5 wars à `/wars/3931` (18/12/2026, saison 4) sans toucher aux autres : 504-480 (CT-24.7, CT-24.9), nul 492-492 (CT-12.4), pénalité + remplacement + 4 éclairs (CT-24.3), 732-252 et 252-732 (CT-22.3). Générées sans aléa par `gen_rtdb.py` (`fixtures.json`), détaillées en fin de `ATTENDUS.md`. Elles décalent les stats de 874 (saison 4 : 110 wars, 58-1-51) : à lancer après l'import de base, remise à zéro = réimport de `/wars/3931`. Ordre : à injecter en **dernier** (grappe `G-FIXTURES` du cahier, § 0.3), après les cas qui citent S4 = 105 wars, puis réimporter `/wars/3931`.

## Import manuel (console Firebase › Realtime Database)

Sur la **base de test uniquement**. Pour chaque ligne : ⋮ à côté du nœud › *Importer un fichier JSON*.
L'import **remplace tout le nœud visé** : `/wars`, `/seasons`, `/users` et `/newAllies` sont écrasés
en entier (toutes équipes), pas seulement les quatre équipes du jeu (874, 2601, 3240, 3266).

| Fichier | Nœud cible | Contenu |
|---|---|---|
| `seasons.json` | `/seasons` | `874`, `2601`, `3240` et `3266` : 4 saisons chacune (la 4ᵉ en cours, sans `end`) |
| `users.json` | `/users` | `874` : 17 joueurs du roster 3931 (Leader : 18595, 13963 ; Admin : 5052, 26648) ; `2601` : 27 joueurs (rosters 4642, 4217 et 3963 ; Leader : 28695, 8787 ; Admin : 20230) ; `3240` : 6 joueurs du roster 4031 (Leader : 16304 Hope) ; `3266` : 3 joueurs du roster 4076 (Leader : 62790 iKamZ) |
| `newAllies.json` | `/newAllies` | `874` : 10 alliés ; `2601` : 5 alliés ; `3240` : 6 alliés ; `3266` : 4 alliés |
| `wars.json` | `/wars` | `3931` : 440 wars (S1 100, S2 120, S3 115, S4 105) ; `4642` : 224 (52, 62, 58, 52) ; `4217` : 216 (50, 58, 57, 51) ; `4031` : 430 (98, 118, 112, 102) ; `4076` : 8 (0, 1, 3, 4). Fichier de ~6 Mo : importer plutôt par sous-nœud (`/wars/3931`, etc.) si la console est lente |

Ne touche ni `currentWars`, ni `tags`, ni `debug`. Pour ne remplacer qu'une équipe, importer le sous-nœud
(ex. `/wars/3931`) avec le contenu de la clé correspondante.

## Points d'attention

- **Volumes et réalisme** : 400 à 500 wars 12p par équipe (874 : 440 ; 2601 : 440 en deux rosters ; 3240 : 430), 2 nuls par équipe, taux de victoire par saison entre 42 et 58 %, 0 à 5 pénalités par saison (presque toujours 20 pts, toujours avec un circuit rejoué), 0 à 5 éclairs par war (rarement 6-7, jamais plus d'un par course), remplacements simples ou doubles, circuits à poids inégaux (au moins 2 jamais joués, 3 joués 1 ou 2 fois par roster). Adversaires : 22 à 40 par roster (3931 : 40, 4642 : 22, 4217 : 31, 4031 : 35), occurrences en décroissance progressive (loi de Zipf décalée, sans falaise entre les plus joués et les autres ; quelques équipes à 1 ou 2 wars). Les proportions tournoi / amical et horaires sont des estimations (pas de données réelles disponibles).
- **Équipe 3266 (Vp0)** : 3 membres, wars complétées par des alliés ; saison 1 vide, saison 2 à 1 war, saison 3 à 3 défaites.
- **Roster 3963** (Leaf Blade, équipe 2601, 4 membres) : aucune war, voulu (« dernier roster sans war »).
- **Wars scénario** : les situations dont dépendent les cas du cahier sont portées par des wars identifiées (tag) dans `gen_rtdb.py` (`sc(...)`), tracées dans `ATTENDUS.md`.
- **Mapping des joueurs matrice** : MKCentral place 28695 (Sheidow) dans le roster **4642** et 20230 (Fraude) dans le roster **4217** (l'inverse de ce qui avait été annoncé). Les wars suivent MKCentral.
- **Joueurs sans avatar** : Hope (16304, aucun Discord lié) et mattias08 (54894, Discord sans avatar) sont membres du roster 4031 de l'équipe 3240 (Silent Whisper) ; ils sont aussi alliés de l'équipe 874 (`newAllies/874`). Matrice : 16304 (Leader) ou 54894 (Membre).
- `discordId` est vide partout : l'app le renseigne à la connexion. Les noms sont ceux de MKCentral.
- Les adversaires sont des `rosterId` du registre mkworld actif : ils se résolvent après une synchro (`fetchTeams`). Trois exceptions voulues dans `wars/3931` (saison 1) : un id d'équipe historique (`3176`), un id irrésoluble (`99999`) et « 6v6 Squad » (`123456789`).
- Les alliés viennent de MKCentral (`registry/players`) : l'app les relit un par un à la synchro.
- Pas de war 24p ni de war en cours dans ce jeu (à ajouter à la demande).
- Relancer une synchro purge puis réécrit le cache local depuis ces nœuds (cf. CT-4.x).
