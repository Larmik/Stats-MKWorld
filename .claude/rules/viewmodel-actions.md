---
name: viewmodel-actions
description: VM — state en lecture seule, écritures et navigation dans des actions à événement one-shot, flow.first() pour une action ponctuelle, _state local sans écrasement, loader retiré sur tout chemin, garde anti double appui, war écrite en local d'abord.
paths:
  - "app/src/main/java/**/*ViewModel.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/**"
---

# ViewModels : état, actions et événements one-shot

- La chaîne `state = … .stateIn(…)` ne fait que lire et calculer ; écritures et navigation vont
  dans des actions (`launch`).
- Action ponctuelle qui lit un Flow DataStore/Room : `viewModelScope.launch { flow.first() }`,
  jamais `flow.onEach { écriture }.launchIn`.
- Navigation, partage ou ouverture d'un écran système, résultat de permission (après une écriture ou
  une source, ex. war supprimée) : événement émis par
  un `Channel` conflaté, l'écran navigue à sa réception, jamais juste après avoir lancé
  l'écriture. `MutableSharedFlow` seulement pour un message perdable (toast).
- Source et saisie fusionnées par `mergedStateIn` : `_state` est la seule source de vérité. Les
  actions repartent de `_state.value` ; une source qui relance aussi, sans écraser la saisie ni un
  état bloquant (mise à jour forcée). État neuf admis si le VM ne porte aucun champ saisi.
- Une chaîne passée à `mergedStateIn` se relance après 5 s sans collecteur : elle part de
  `_state.value.copy(…)` (ou de la dernière valeur gardée dans le VM, réémise par `onStart`, pour
  éviter un clignotement à la reprise) et ne réécrit aucun champ saisi, dérivés compris (étape, joueur courant).
- Source RTDB ou réseau d'un `combine` d'affichage : amorcée (`onStart { emit(null) }`) ou lue à
  part, pour que Room s'affiche seul.
- Un loader / dialog d'attente est retiré sur tous les chemins (succès, échec, `null`).
- `loading = true` seulement si la valeur change vraiment : un `StateFlow` n'émet pas une valeur égale.
- Écriture suivie d'une navigation : garde anti double appui dans le VM, événement émis après la
  dernière écriture (la navigation annule `viewModelScope`).
- Écriture d'une war, en cours comprise (saisie, pénalité, édition) : DataStore / Room d'abord, RTDB
  ensuite, sans lecture réseau bloquante avant. Exception, libération des joueurs à l'annulation
  et à la validation : cf. `data-repositories.md` § Écriture.
- Suite d'écritures qui doit aller au bout (création, validation, annulation, remplacement) : sous
  `withContext(NonCancellable)`.
- Une écriture de la war en cours repart de `dataStoreRepository.war` relu dans l'action ; war
  absente ou d'un autre id → message, aucune écriture.
- Action gardée par le rôle : `currentRoleOrNull()`, `null` → message d'erreur, rôle insuffisant →
  `team_role_insufficient`, jamais de sortie muette. `currentRole()` est réservé à l'affichage.
- Données synchronisées ou modifiables ailleurs : observer leur `Flow` (ou `lastUpdate`), pas une
  lecture unique par `firstOrNull()`. Exception : un écran qui agrège des wars lit joueurs et
  équipes ponctuellement (la synchro les écrit avant les wars).
- Pas de `filter { … }.firstOrNull()` sur un flow DataStore ou Room (il ne se termine jamais) :
  `first()`, puis test.
- L'état initial porte `loading` ou `isLoaded` ; l'état vide attend la première émission.
- Joueur sans roster mkworld ou sans équipe : cas supporté, pas filtré par `mapNotNull` dans un flux
  d'écran.
- Une action de saisie est ignorée tant que la source n'a pas rempli l'état.
- La war locale du créateur est réalignée sur RTDB à chaque émission (`syncLocalWar`), effacée
  quand le nœud disparaît, sauf écriture locale non confirmée.
