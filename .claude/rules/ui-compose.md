---
name: ui-compose
description: "Compose : clés de liste primitives et stables, bon type de State, collectAsStateWithLifecycle, switch = état (pas de re-navigation), retour par popUpTo / popBackStack, wizard piloté par un onStepChange unique du VM."
paths:
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/ui/**"
---

# Compose : clés de liste, State, collecte, switch, navigation et wizard

## Clés de `LazyList` / `LazyGrid`

- La valeur de `key = { … }` est stockable dans un `Bundle` : `String`, `Int`, `Long`… Jamais
  un objet, une `data class` ni une `sealed class` (crash `Type of the key … is not supported`).
- Clé = identifiant primitif stable (`it.id`, `it.war.id`, `it.name` pour un enum) ; composite →
  `String` (`"${it.teamId}-${it.type}"`).
- Modèle sans id stable (`WarPenalty`, lignes de formulaire) ou `items(count)` à plage fixe
  (positions 1..12) : pas de clé exigée (une clé sur une plage fixe est tolérée).
- Jamais de clé recalculée à chaque frame (`UUID.randomUUID()`).
- Un helper `LazyListScope` à clés reçoit un préfixe ou un id de l'appelant.
- Carte conditionnelle dans une liste à `spacedBy` : la condition entoure l'`item {}`.

## Type de State

| Besoin | Outil |
|---|---|
| État UI éphémère possédé par le composable | `remember { mutableStateOf(…) }` |
| …qui doit survivre rotation / mort du process | `rememberSaveable { mutableStateOf(…) }` |
| Dérivation d'un `State` qui change plus souvent que sa sortie (scroll, saisie) | `remember { derivedStateOf { … } }` |
| Dérivation simple (entrée ≈ sortie) | `val x = …` en composition |
| Dérivation d'un paramètre (non-`State`) | `remember(key) { … }` |
| Donnée métier / état d'écran | `StateFlow` du VM |

- Ne pas envelopper de `derivedStateOf` une valeur dérivée de `state.value` dans un bloc qui lit
  déjà `state.value` : utiliser un `val` ou extraire un sous-composable.
- Tri/conversion dérivé d'un `State` (ex. `sortedByDescending` + `toPodiumEntry`) : dans
  `remember(sortIndex, source)`.
- Collecte d'un `StateFlow` : utiliser `collectAsStateWithLifecycle()`, pas `collectAsState()`.

## Switch, segmented, onglet interne

- Un contrôle qui change le contenu du même écran modifie un état (local ou VM) ; ne jamais
  re-naviguer vers la même route pour « recharger » la variante.
- Un argument de nav (ex. `is24p` de `Home/AddWar/{is24p}`) ne fait que semer la valeur initiale ;
  le toggle bascule ensuite l'état interne du VM (`AddWarViewModel.onModeChange` : champ privé
  `is24p` + `State.is24p`).

## Navigation

- Revenir à une destination déjà empilée : `popBackStack(route, false)` ou `popUpTo(route)` +
  `launchSingleTop`. Déconnexion : `popUpTo(0) { inclusive = true }`.
- Payload de navigation mémorisé par entrée ; retour gardé contre le double appui.
- Objet passé entre écrans : `@Parcelize` seul (sans `Serializable`), par `pushPayload` /
  `entryPayload` (`NavPayload`) ; dépiler par `popBackStackFrom(entry)`.
- `navigate` sur appui : par `ifCurrent(entry)` (`extension/NavControllerExtension.kt`) ; route et
  suffixe pris dans `Routes`, jamais en dur.
- Pas de `BackHandler` qui ne fait que dépiler : le `NavHost` le fait.
- Un filtre `kind` du parent est transmis en segment de route à tout enfant qui l'affiche ; la
  saison est globale (`SeasonRepository`, cf. `viewmodel-filtres.md`).

## Wizard à étapes sur un seul écran

- L'étape courante est un état du VM (`State.step` + `MKStepper`), pas une destination.
- Centraliser avant/arrière dans une seule `onStepChange(step)` appelée par Précédent,
  `BackHandler` et le clic stepper : `step >= current` → rien à réinitialiser ; `step < current`
  → réinitialiser la sélection de l'étape rejointe.
- Exception, étape de saisie unitaire séquentielle (Positions d'AddTrack) : le back système /
  appbar annule d'abord la dernière saisie (fonction VM dédiée, `onUndoLastPosition()`) et ne
  recule d'étape que sans saisie ; « Précédent » reste un retour d'étape via `onStepChange`.
- Revenir à la première étape = remise à zéro complète (corps de reset mutualisé).
- Références : `AddWarViewModel.onStepChange` (`resetOpponentSelection` partagé avec `onModeChange`,
  `resetPlayerSelection`), `AddTrackViewModel.onStepChange` (`resetTrack/Intermission/Positions`).
- Le gating du stepper reste indépendant.

## Modificateurs et recherche

- `clip` avant `clickable` ; le fond peut précéder `clip` s'il reçoit la même forme.
- Saisie tenue par `rememberSaveable` et par le VM : une seule source, ou réémission au VM à la
  restauration.
- Recherche locale : `String.normalized()` des deux côtés, et état vide.
