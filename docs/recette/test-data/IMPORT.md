# Jeu de données de test pour la RTDB

Généré par `gen_rtdb.py` (déterministe, graine fixe) : `python3 docs/recette/test-data/gen_rtdb.py`.
Les JSON et `ATTENDUS.md` ne sont pas versionnés : lancer le script pour les produire avant l'import.
Valeurs de référence des stats : `ATTENDUS.md`. Cas de test chiffrés : `../CAHIER_TESTS.md` (pôle « Exactitude des statistiques »).

## Import (console Firebase › Realtime Database)

Sur la **base de test uniquement**. Pour chaque ligne : ⋮ à côté du nœud › *Importer un fichier JSON*.
L'import **remplace tout le nœud visé** : `/wars`, `/seasons`, `/users` et `/newAllies` sont écrasés
en entier (toutes équipes), pas seulement les équipes 874 et 2601.

| Fichier | Nœud cible | Contenu |
|---|---|---|
| `seasons.json` | `/seasons` | `874`, `2601` et `3240` : 4 saisons chacune (la 4ᵉ en cours, sans `end`) |
| `users.json` | `/users` | `874` : 17 joueurs du roster 3931 (Leader : 18595, 13963 ; Admin : 5052, 26648) ; `2601` : 27 joueurs (Leader : 28695, 8787 ; Admin : 20230) ; `3240` : 6 joueurs du roster 4031 (Leader : 16304 Hope) |
| `newAllies.json` | `/newAllies` | `874` : 10 alliés ; `2601` : 5 alliés ; `3240` : 6 alliés |
| `wars.json` | `/wars` | `3931` : 52 wars (S1 8, S2 20, S3 14, S4 10) ; `4642` : 36 (6, 12, 10, 8) ; `4217` : 32 (6, 10, 9, 7) ; `4031` : 30 (6, 10, 8, 6) |

Ne touche ni `currentWars`, ni `tags`, ni `debug`. Pour ne remplacer qu'une équipe, importer le sous-nœud
(ex. `/wars/3931`) avec le contenu de la clé correspondante.

## Points d'attention

- **Mapping des joueurs matrice** : MKCentral place 28695 (Sheidow) dans le roster **4642** et 20230 (Fraude) dans le roster **4217** (l'inverse de ce qui avait été annoncé). Les wars suivent MKCentral.
- **Joueurs sans avatar** : Hope (16304, aucun Discord lié) et mattias08 (54894, Discord sans avatar) sont membres du roster 4031 de l'équipe 3240 (Silent Whisper) ; ils sont aussi alliés de l'équipe 874 (`newAllies/874`). Matrice : 16304 (Leader) ou 54894 (Membre).
- `discordId` est vide partout : l'app le renseigne à la connexion. Les noms sont ceux de MKCentral.
- Les adversaires sont des `rosterId` du registre mkworld actif : ils se résolvent après une synchro (`fetchTeams`). Trois exceptions voulues dans `wars/3931` (saison 1) : un id d'équipe historique (`3176`), un id irrésoluble (`99999`) et « 6v6 Squad » (`123456789`).
- Les alliés viennent de MKCentral (`registry/players`) : l'app les relit un par un à la synchro.
- Pas de war 24p ni de war en cours dans ce jeu (à ajouter à la demande).
- Relancer une synchro purge puis réécrit le cache local depuis ces nœuds (cf. CT-3.x).
