---
name: data-proto-datastore
description: Protobuf / DataStore — setter lite sans null, chaîne vide = absent, miroir constructor(proto) + val proto, numéros de champ jamais réutilisés, ids typés selon la source, proto vide = null, serializer avec ReplaceFileCorruptionHandler, déconnexion = tout effacer.
paths:
  - "app/src/main/proto/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/serializers/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/model/network/mkcentral/**"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/repository/DataStoreRepository.kt"
  - "app/src/main/java/fr/harmoniamk/statsmkworld/screen/playerProfile/PlayerProfileViewModel.kt"
---

# Protobuf et DataStore

- Un setter Protobuf lite refuse `null` : `?.let { set… }` ou `.orEmpty()`. À la lecture, chaîne
  vide = absent.
- Miroir Kotlin d'un message `MKC*` : `constructor(proto)` + `val proto` qui reconstruit le message ;
  la war passe par `serializers/WarProtoMapper`.
- Champ volontairement absent du proto : le documenter en KDoc du miroir.
- Numéro de champ jamais réutilisé ni renuméroté (champ retiré → `reserved`).
- Ids MKCentral de `mkc_*.proto` en `int64` ; dans `war.proto`, même type qu'en RTDB (war, course et
  position en `int64` ; équipe, joueur et tournoi en `string`).
- Un proto vide s'expose en `null`, pas en objet d'id 0 ; sous-message : `hasXxx()` avant conversion.
- Serializer DataStore **et DataStore de préférences** déclarés avec un `ReplaceFileCorruptionHandler` : un fichier corrompu est
  remplacé par la valeur par défaut, l'app ne plante pas.

## Déconnexion

- La déconnexion efface tout l'état local : tables Room, protos (joueur, équipe, war en cours) et
  toutes les préférences, token Discord compris (lu, effacé, puis révoqué : une app tuée pendant
  l'attente réseau ne garde pas de session ouverte).
- Une nouvelle clé de préférence ou un nouveau proto rejoint ce nettoyage.
- L'état en mémoire des repositories `@Singleton` (`SeasonRepository.seasonFilter`) est remis à zéro.
- La déconnexion exclut toute synchro en cours, workers compris (même verrou ou annulation),
  avant d'effacer.
- La confirmation avertit de toute donnée non reçue par RTDB : `pendingWars` et
  `hasUnsentCurrentWar()`.
