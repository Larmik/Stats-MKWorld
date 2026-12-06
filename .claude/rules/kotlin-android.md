---
name: kotlin-android
description: Android — I/O bloquante hors thread principal (withContext(IO) / flowOn), pas de CoroutineScope sans coroutine, Context en receveur et non en paramètre, @Inject constructor partout.
paths:
  - "app/src/**/*.kt"
---

# Kotlin / Android

## Threading

- Travail bloquant (fichier, (dé)sérialisation, base, réseau) hors thread principal :
  `withContext(Dispatchers.IO) { … }` dans une `suspend fun`, ou `.flowOn(Dispatchers.IO)` sur un flow.
- `flowOn` n'agit que sur l'**amont** : les opérateurs placés après tournent dans le contexte du
  collecteur.
- Pas de `withContext(Dispatchers.Main)` autour d'appels non bloquants ; si une garantie de thread
  principal est vraiment nécessaire, `Dispatchers.Main.immediate`.
- Calcul CPU d'agrégation dans un VM : `Dispatchers.Default`, cf. `viewmodel.md`.
- Ne pas implémenter `CoroutineScope` dans un singleton, un UseCase ou un worker sans y lancer de
  coroutine : le dispatcher déclaré ne s'applique pas aux `suspend fun`.

## `Context` en receveur, jamais en paramètre

`fun Context.copyToClipboard(label: String, content: String)`, pas
`fun copyToClipboard(context: Context, …)` ; utiliser le `this` implicite ; placer l'extension
dans `ContextExtension.kt`.

## Injection

Toute classe construite par Hilt déclare un `@Inject constructor` (`@Singleton` si unique). Jamais
de dépendance construite à la main, jamais de `@Provides` qui n'appelle qu'un constructeur ; les
modules gardent `@Binds`, et `@Provides` pour ce que Hilt ne sait pas construire.
Existant en tort : les `*LocalDataSource` qui font `MKDatabase.getInstance(context)` ; cible = un
module `@Provides` de la base et des DAO.
