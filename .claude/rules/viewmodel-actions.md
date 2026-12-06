---
name: viewmodel-actions
description: VM — state en lecture seule, écritures et navigation dans des actions à événement one-shot, flow.first() pour une action ponctuelle, _state local sans écrasement, loader retiré sur tout chemin.
paths:
  - "app/src/main/java/**/*ViewModel.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/**"
---

# ViewModels : état, actions et événements one-shot

- La chaîne `state = … .stateIn(…)` ne fait que lire et calculer ; écritures et navigation vont
  dans des actions (`launch`).
- Action ponctuelle qui lit un Flow DataStore/Room : `viewModelScope.launch { flow.first() }`,
  jamais `flow.onEach { écriture }.launchIn`.
- Après une écriture, le VM émet un événement one-shot (`MutableSharedFlow`) et l'écran navigue à
  sa réception ; jamais `popBackStack` juste après avoir lancé l'écriture.
- `_state` ne porte que les champs UI locaux ; fusion avec la source par `combine`, ou `mergeWith`
  dont aucune émission n'écrase un champ calculé ni un état bloquant (mise à jour forcée).
- Un loader / dialog d'attente est retiré sur tous les chemins (succès, échec, `null`).
