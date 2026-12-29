---
name: stats-calculs
description: "Stats : justesse avant rendu, Top6/Bot6 exacts, score stocké brut / affiché net, victoire 24p = top 2, war partielle = hors stats war, ses courses comptées (bagging compris), pourcentages via percentOf / percentShares / toPercentString, intermission via displayedMap, classements à seuil commun."
paths:
  - "app/src/main/java/fr/harmoniamk/statsmkworld/extension/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/model/local/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/model/firebase/WarTrack.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/stats/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/welcome/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/warList/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/addTrack/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/editTrack/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/ui/stats/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/ui/cells/**"
---

# Calcul et affichage des statistiques

## Justesse avant tout
- Valeurs correctes et vérifiables, jamais sacrifiées au rendu ; données réelles, aucune démo.
## Périmètre des stats

- Top 6 / Bot 6 (12p) : manche avec `teamScore == 61` / `teamScore == 21`, égalité exacte, pas un
  seuil.
- `WarScore.score` est stocké brut ; les pénalités vivent uniquement dans `war.penalties`, jamais
  retranchées de `WarScore`.
- Un score de war affiché (cellule, carte, détail, tab, classement 24p) est net des pénalités,
  calculé dans `WarDetails` (`scoreHostWithPenalties`, `penaltyAdjustedScore`) ; une pénalité n'est
  déduite qu'une seule fois, en 12p comme en 24p. Brut seulement pour un contrôle de saisie (somme
  1728 en 24p).
  Exception : moyenne, min, max (CT-25.9) et régularité (écart-type, ≥ 2 wars) bruts ; marges nettes.
- Victoire 24p (définition unique) : l'équipe hôte est dans le top 2 des équipes au classement des
  scores d'équipe, pénalités nettées ; égalité de frontière défavorable à l'hôte. `WarDetails.outcome()` est la seule
  définition V/N/D, jamais le signe de `scoreMargin()` (en 24p, une 2ᵉ place gagne avec un écart
  négatif).
- Participants d'une course = ses `positions`, jamais le `currentWar` des joueurs.
- War incomplète pour un joueur (remplacé) :
  - stats war (bilan, winrate, points / war et leurs parts, Contributeurs) : war exclue (`War.playedWholeWar`) ;
  - stats de course et de circuit (positions, courses gagnées, Top 6 / Bot 6) : ses courses jouées (`WarTrack.hasPlayer`) ;
  - bagging (éclair lié à un circuit, pas à une war) : tous comptent ; éclairs / war et parts sur les wars avec ≥ 1 course
    (`War.playedAnyTrack`) des deux côtés, sauf « Baggeurs contre eux » (÷ total d'équipe) ; « joué » adversaire : idem.
- « A participé » (taux de participation) = au moins une course courue, pas la war entière.
- « N dernières wars » : du joueur en vue individuelle, de l'équipe sinon ; une fenêtre par écran.
- Série en cours : un nul en tête est ignoré, un nul au milieu l'arrête.

## Pourcentages (#99)

- Calcul isolé (winrate, participation) → `Int.percentOf(total)` (`Double` au centième, `0.0` si
  total nul). Jamais de `* 100 /` entier.
- Score moyen : `Double` jusqu'à l'affichage, comme les positions ; jamais de division entière.
- Répartition de plusieurs parts d'un même total (Top 6 / Bot 6, parts de points ou de shocks) →
  `List<Int>.percentShares(total)` : les parts couvrant tout le total somment à 100 %. Parts
  partielles (alliés exclus, `PlayerEntity.isAlly`) : passer le vrai `total`. Dénominateur propre à
  chaque joueur (contributeurs) → `percentOf`, sans somme à 100 %.
- Affichage → `Double.toPercentString(signed)` (`50 %`, `33,5 %`, espace insécable, `+` pour un
  delta). Jamais de `"$x%"` local.
- Champs en `Double` ; tris, seuils (`winrateColor`) et deltas portent sur ces valeurs.

## Course avec intermission (#101)

- Une course 24p avec intermission porte `[intermission, circuit choisi]`. Partout où une course
  est représentée (cellule, en-tête, podium d'un `TrackStats`) : dernier circuit, sans tag, via
  `List<Maps>.displayedMap()` / `displayedTag()`. Jamais de `firstOrNull()` / `.name` local.
- Grille de sélection de circuits : chaque cellule garde son tag.

## Classements et positions moyennes (#102)

- Position moyenne = vraie moyenne des positions (`Double`), affichée à 1 décimale
  arrondie partout, jamais
  déduite d'une moyenne de points. En vue joueur, ne moyenner que les manches courues
  (`WarTrack.hasPlayer`).
- Toute moyenne hors pourcentage s'affiche par `Double.toCompactString()`, jamais `"%.1f"`.
- Top/Flop de performance : seuil `Stats.MIN_RANKING_SAMPLE` partout ; tri sur la valeur affichée
  (vue joueur → `sortedByTrackScore`). Une liste complète triée par winrate / score applique
  aussi `MIN_RANKING_SAMPLE`.
- Circuits et adversaires : Top et Flop disjoints (`flopExcludingTop()`) ; sous 3 entrées,
  message (`PodiumSectionCard(completeRowsOnly = true)`), jamais de podium tronqué. Podiums
  pilotes / baggeurs : podium partiel, flop disjoint du top (`flopExcludingTop()`), masqué si vide.
- Le libellé suit le critère (tri « score » en vue joueur = « Position »). Un tri de fréquence se
  libelle « Plus / Moins joués » (ou « affrontés »), pas « Top / Flop ».
