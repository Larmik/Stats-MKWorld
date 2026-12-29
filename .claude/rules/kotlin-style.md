---
name: kotlin-style
description: "Kotlin : ?.let plutôt que gardes, pas de !!, pas de var capturée mutée, toIntOrNull pour la saisie, getQueryParameter, pas de fonction locale, when exhaustif."
paths:
  - "app/src/**/*.kt"
---

# Style Kotlin : nullables, état mutable, saisie, fonctions locales, when

## Nullables

- Préférer `obj?.let { … }` à `if (obj == null) return` ; fusionner les gardes suivantes dans un
  seul `if` du bloc (cf. `FirebaseRepository.syncLocalWar`).
- Toléré : `val x = obj ?: return@launch` pour sortir tôt d'un long bloc de coroutine ; early-return
  sur une condition non nullable (`if (list.isEmpty()) return`).
- Pas plus de deux `?.let` imbriqués : `?:` avec valeur par défaut ou décomposer.
- Pas de `?.toString()` pour fabriquer un identifiant (`"null"`) : `team?.let { fetchAllies(it.id.toString()) }`.
- Pas de `!!` : `?.let`, `?:` avec repli, `filterNotNull()` / `mapNotNull` en amont, ou smart-cast.

```kotlin
war?.let { doSomething(it) }   // au lieu de : if (war == null) return ; doSomething(war)
```

## État mutable et saisie

- Ne pas réassigner une `var` extérieure dans un `map` / `flatMap` / `forEach` pour la relire
  dans un opérateur suivant : porter la valeur dans l'élément (`Pair`, data class).
- Paramètre d'une URI (deep link, redirection OAuth) → `uri.getQueryParameter("nom")`, jamais un
  `split("?")` / `split("=")` : l'ordre et le nombre de paramètres ne sont pas garantis.
- Texte saisi → `toIntOrNull()` / `toLongOrNull()` avec repli explicite, jamais `toInt()` ; saisie numérique
  filtrée par `in '0'..'9'`, pas `isDigit()`.

## Pas de fonction locale

Ne pas déclarer de fonction dans une fonction, un `when` ou un `init`. Par ordre de préférence :

1. inline du corps si l'usage est unique ;
2. fonction membre privée si l'appelant est membre d'une classe ;
3. fonction top-level privée à paramètre explicite sinon.

Une lambda passée à un opérateur n'est pas une fonction locale.

## `when` et états

- Chaque branche d'un `when` sur un état / une `sealed class` est traitée, état terminal compris
  (pas de `else -> {}` qui avale un cas).
