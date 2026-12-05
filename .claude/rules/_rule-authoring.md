---
name: rule-authoring
description: Écrire ou modifier une rule, un agent ou un skill — frontmatter name / description d'une ligne / paths, corps court et impératif, un sujet, budgets de lignes et de caractères. Chargée à l'édition de .claude/.
paths:
  - ".claude/rules/**"
  - ".claude/agents/**"
  - ".claude/skills/**"
  - "CLAUDE.md"
---

# Écrire les rules, agents et skills

Chaque ligne d'un fichier toujours chargé se paie **à chaque tour de chaque session**.

## Budgets

| Élément | Budget | Pourquoi |
|---|---|---|
| `CLAUDE.md` | ≤ 40 lignes | relu à chaque tour de chaque session |
| `description` d'un skill / agent | ≤ 200 caractères | dans le contexte de chaque session et sous-agent |
| corps d'agent | ≤ 60 lignes | prompt système de chaque lancement |
| corps de skill | ≤ 80 lignes, le reste en `references/` | chargé à chaque invocation |
| rule | ≤ 80 lignes, un sujet | chargée pour le reste de la session dès qu'un fichier correspondant est lu |
| retour d'un sous-agent | ≤ 20 lignes | reste dans le contexte de l'appelant jusqu'au bout |

Chaque tour relit tout le contexte : moins de tours vaut mieux que des tours plus courts. Une
chaîne d'étapes mécaniques va dans `.claude/scripts/`, appelée une fois.

## Rules (`.claude/rules/**/*.md`, sous-dossiers acceptés ; ici à plat)

- Frontmatter : `name` (= nom du fichier), `description` (la rule en une ligne : la review lit les
  frontmatters d'abord et n'ouvre un corps que si ses globs touchent le diff), `paths`.
- **Toujours un `paths`** : sans lui, la rule se charge à chaque session ; un YAML invalide la
  fait charger sans condition. Globs un par ligne, entre guillemets, chemins complets, **sans
  accolades**, vérifiés sur l'arborescence réelle.
- Le process (git, tickets, doc) va dans `.claude/conventions/`, lu à la demande.
- Nom préfixé par le domaine (`ui-`, `data-`, `stats-`, `viewmodel-`, `build-`) ; un sujet lié aux
  mêmes fichiers rejoint la rule existante.
- Français, ton neutre ; puces prescriptives (« Faire X », « Ne pas faire Y »), une idée par puce ;
  le *pourquoi* en une ligne quand il évite une mauvaise « correction » ; au plus un exemple court
  par consigne. Référence courte : `#NN` (ticket) ou audit `X12`, pas de récit.
- Une rule énonce ce que la review signalera. Un goût qu'aucune rule n'énonce n'est jamais 🟠.
- Le code ne cite aucune rule (cf. `code-style.md`) ; dans `docs/` et `.claude/`, une rule se
  désigne par son nom de fichier.

## Agents et skills

- La `description` du frontmatter est toujours en contexte : précise mais courte ; le corps ne se
  charge qu'à l'usage.
- Le détail rare va dans `references/*.md`, chargé sous condition (cf.
  `review/references/re-review.md`).
- Étapes mécaniques répétables → un script déterministe que le LLM lance, pas de la prose qu'il
  re-dérive à chaque fois.
- Les sous-agents rendent des résumés courts et structurés ; le détail va dans des fichiers `tmp/`.
