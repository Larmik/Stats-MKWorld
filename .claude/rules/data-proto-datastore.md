---
name: data-proto-datastore
description: Protobuf / DataStore — setter lite sans null, chaîne vide = absent, miroir constructor(proto) + val proto, numéros de champ jamais réutilisés, ids en int64, serializer avec ReplaceFileCorruptionHandler, déconnexion = tout effacer.
paths:
  - "app/src/main/proto/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/serializers/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/model/local/Datastore*.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/model/network/mkcentral/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/repository/DataStoreRepository.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/playerProfile/PlayerProfileViewModel.kt"
---

# Protobuf et DataStore

- Un setter Protobuf lite refuse `null` : `?.let { set… }` ou `.orEmpty()`. À la lecture, chaîne
  vide = absent.
- Miroir Kotlin d'un message : `constructor(proto)` + `val proto` qui reconstruit le message.
- Champ volontairement absent du proto : le documenter en KDoc du miroir.
- Numéro de champ jamais réutilisé ni renuméroté (champ retiré → `reserved`).
- Ids en `int64`.
- Serializer DataStore déclaré avec un `ReplaceFileCorruptionHandler` : un fichier corrompu est
  remplacé par la valeur par défaut, l'app ne plante pas.

## Déconnexion

- La déconnexion efface tout l'état local : tables Room, protos (joueur, équipe, war en cours) et
  toutes les préférences, token Discord compris (révoqué puis effacé). Écart connu : audit B48.
- Une nouvelle clé de préférence ou un nouveau proto rejoint ce nettoyage.
