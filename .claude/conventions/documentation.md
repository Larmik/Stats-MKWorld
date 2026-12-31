# Documentation : `docs/`, audit et références croisées

Référence lue à la demande, appliquée par l'agent `doc-updater` (étape doc du pipeline,
`docs.enabled` de `.claude/project.json`) et par toute modification manuelle de `docs/`.

## Mise à jour de `docs/`

- La doc et la config Claude (`docs/`, `CLAUDE.md`, `.claude/`) décrivent le **code actuel** : pas
  de mention de fichier, code ou feature supprimé, pas de récit historique (git le garde). Une
  interdiction toujours utile se formule au présent sur le code actuel.
- Ne modifier que les sections impactées de `docs/AUDIT.md`, `docs/TECHNICAL.md`,
  `docs/FUNCTIONAL.md` (et `docs/overview.md`, `docs/areas/` une fois produits par `/analyse`).
- Un changement sans section d'accueil naturelle : créer directement la (sous-)section au bon
  endroit, sans demander, en restant ciblé.
- Changement purement interne : le dire dans le rapport plutôt que toucher la doc.
- Une affirmation de doc (« X est corrigé dans A, B, C ») se vérifie dans le code avant d'être
  écrite.

## Guide en ligne : `docs/guide/`

Page publique destinée aux joueurs (`index.html`, captures dans `img/`), publiée sur `gh-pages`
par `.github/workflows/guide.yml` à la fusion dans `master` : ne jamais pousser `gh-pages` à la main.

- **Toute modification de `docs/FUNCTIONAL.md`** est répercutée dans `index.html`, dans le même
  commit. Aucun changement visible d'un joueur (cas limite, détail interne) → « guide inchangé »
  dans le rapport.
- Style : joueurs qui connaissent déjà le jeu (ni jargon expliqué, ni barème) ; l'application
  seulement, une puce courte par fonction, cas limites laissés à `FUNCTIONAL.md`.
- Capture devenue fausse ou manquante : ne pas l'inventer, la signaler (« capture à refaire :
  `img/<nom>.webp` »).
- Dépôt public : toute capture ajoutée a pseudos, équipes, avatars et identifiants masqués.

## `docs/AUDIT.md` et `docs/review-initiale.md`

- Une entrée traitée est **supprimée** (pas de `[x] ✅`, l'historique est dans git). Une entrée
  partiellement traitée passe en `[~]` et ne décrit plus que le reste.
- Toute nouvelle entrée porte `chemin:ligne`, une sévérité et une ligne *Prévention :* (rule, ou
  « — ») ; compléter la matrice du § 9 si une catégorie apparaît ou si une rule est créée /
  renommée.
- Un problème découvert hors périmètre d'un ticket n'est pas corrigé en passant : la review crée
  directement son issue GitHub (label `Suggestion`), puis l'étape doc l'ajoute à l'audit avec
  *Suivi : #NN*. Pas d'entrée « Suivi : à créer ».

## Cahier de tests : `docs/recette/`

- Annexe A › « Anomalies ouvertes » : le ticket qui corrige une anomalie retire sa ligne (par `CT-x.y`) dans sa PR ; les non traitées restent. « Résultats du dernier import » est généré par `.claude/scripts/recette_annexe.py`, jamais à la main.

- `docs/recette/CAHIER_TESTS.md` est la **source** ; `CAHIER_TESTS.html` se génère par
  `python3 docs/recette/build_cahier.py` et n'est **jamais édité à la main**. Toute modification du
  `.md` est suivie de la regénération, les deux fichiers sont commités ensemble.
- Chaque PR : vérifier l'impact du diff sur les cas. Comportement, étapes ou attendu changés →
  modifier le cas ; comportement nouveau → ajouter un cas ; cas sans objet → le supprimer. Changement
  purement interne → « aucun impact cahier » dans le rapport.
- Format d'un cas : celui des cas existants du pôle (titre `CT-<pôle>.<n> — …` + types + étiquettes
  `#NNN`, prérequis, étapes, attendu, note, cases) ; légende des types dans l'intro du cahier.
  En cas d'évolution du format, le format courant du cahier fait foi.
- Numérotation : ne jamais renuméroter les cas existants (renvois `CT-x.y`, annexes) ; un nouveau cas
  prend le numéro suivant de son pôle ; un cas supprimé laisse son numéro inutilisé.
- Étiquettes `#NNN` : ajouter le ticket sur les cas qu'il crée ou modifie ; tenir à jour
  l'annexe D (index ticket → cas) et, dans l'intro, le compteur de cas et de tickets (« Périmètre actuel »).

## Références croisées

- Dans `docs/` et `.claude/`, désigner une rule par son nom de fichier (ex. `ui-compose.md`) ; le
  code n'en cite aucune (cf. `code-style.md`).
- Renommer, fusionner ou supprimer une rule → `rg "<nom>" docs .claude CLAUDE.md` et corriger
  chaque renvoi (matrice § 9 de `docs/AUDIT.md` comprise).
