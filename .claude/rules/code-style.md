---
name: code-style
description: Style de code — commentaires français courts sur le code actuel (sans n° de ticket ni renvoi de rule), KDoc seulement si utile, pas de log, extraire à partir de 2 sites, extensions dans le fichier du récepteur, nommage.
paths:
  - "app/src/**/*.kt"
---

# Style de code

## Commentaires

- **Français**, courts : ce que fait l'élément et pourquoi un choix non évident a été fait ; jamais
  de paraphrase (`// incrémente le compteur`), de redondance avec le nom, de pavé ni d'en-tête
  décoratif (`// ----`). Suivre la densité de commentaires du fichier.
- Décrire le **code actuel** : aucune mention de code ou feature supprimé (« remplace l'ancien X »,
  « ex-Y », « retiré en … »), aucun historique ; git garde le passé.
- Aucun numéro de ticket, aucun renvoi à une rule (ni numéro ni chemin). Existant : ne jamais en
  ajouter ; retirer ceux des lignes touchées par un ticket, pas de purge hors ticket.
- Garder l'info à valeur : piège métier, invariant, raison d'un choix (« throttle MKCentral →
  séquentiel », « garde-fou anti-wipe ») ; condenser un commentaire verbeux plutôt que le supprimer.
- KDoc sur un élément public non trivial, surtout un **contrat** (interface de repository / data
  source / API) : une phrase, puis `@param` / `@return` seulement s'ils disent ce que la signature
  ne dit pas (unité, format, sens d'un `null`). Pas de KDoc sur un trivial ; pas de reprise en masse.

```kotlin
/** Membres de l'équipe ; `null` si la lecture échoue, liste vide si le nœud est absent. */
suspend fun getMembers(teamId: String): List<User>?
```

## Pas de code mort ni de log

- Pas de code commenté « pour plus tard » (exception : désactivation assumée, motif en une ligne,
  ex. segmenté 12/24 d'`AddWarScreen`).
- Pas de log de debug, `println` ni `Log.*` laissé : les événements passent par l'écran debug,
  Analytics ou Crashlytics.

## Extraire à partir de 2 sites

Vaut pour une constante, un helper privé, une extension, une méthode de UseCase et un composable.

- **Un seul** site → inline (commentaire court si le littéral mérite une explication). Aucune
  constante dont la valeur n'est utilisée qu'une fois : création justifiée seulement à partir de
  2 usages. Interdit d'ajouter une constante « pour plus tard » ou « pour nommer » une valeur à
  usage unique (nom → commentaire). Exception : une instance d'objet coûteuse à construire (`Regex`,
  Moshi) reste en `private val` même à usage unique, pour ne pas la recréer à chaque appel. Autre exception : les jetons de design (`Colors`,
  `MKShapes`, `TextStyles`, `Spacing`) et l'URL de base d'un contrat Retrofit (`BASE_URL`). Un one-liner trivial ne justifie pas un helper même appelé deux
  fois (ex. `mkcPlayer.firstOrNull()?.id ?: 0L`).
- **≥ 2** sites distincts → un seul exemplaire partagé, surtout s'ils doivent rester cohérents.
- Déclinaisons : composables → `ui-components.md` ; littéraux métier → `constantes-metier.md` ;
  UseCase / repository → `architecture.md`.

## Fichiers d'extensions

- Une extension va dans le fichier de son récepteur (`List<…>` → `extension/ListExtension.kt`,
  `String` → `StringExtension.kt`, `War` → `WarExtension.kt`, `Int` → `IntegerExtension.kt`,
  `Double` → `DoubleExtension.kt`, `Flow` → `FlowExtension.kt`, `MKCTeam` → `MKCTeamExtension.kt`) ;
  nouveau `XxxExtension.kt` seulement pour un récepteur non couvert. Jamais de `Utils.kt` fourre-tout.
- Interdit : une extension top-level dans un écran, un modèle ou le fichier d'un autre récepteur.
- Une extension est un calcul pur sur son récepteur ; toute lecture de source (repository,
  DataStore, Firebase) va dans un repository ou un UseCase.
- Usage unique → pas d'extension : inline, ou fonction membre / top-level privée (pas de fonction
  locale, cf. `kotlin-style.md`).

## Nommage

| Élément | Nom | Exemple |
|---|---|---|
| Contrat | `<Nom>Interface` | `FirebaseRepositoryInterface` |
| Implémentation | `<Nom>` | `FirebaseRepository` |
| Module Hilt | `<Nom>Module` | `DataStoreRepositoryModule` |
| Suffixes de couche | `…Repository`, `…UseCase`, `…DataSource`, `…ViewModel`, `…Screen`, `…Cell` | `FetchUseCase` |
| Primitive transverse de `ui/` (bouton, texte, champ, dialog, sélecteur) | préfixe `MK` | `MKButton`, `MKText` |
| Cellule / carte métier de `ui/cells/`, `ui/stats/` | suffixe `Cell` / `Card` ; exempte du préfixe `MK` (existant non renommé) | `WarCell`, `StatCard` |
| Fichier d'extensions | `<Type>Extension.kt` | `WarExtension.kt` |

- Squelettes, utilitaires et composants génériques d'UI (`BaseScreen`, `OnLifecycleEvent`,
  `LottieAnimComposable`, `TournamentBadge`) : exemptés de préfixe / suffixe.
- Paramètre nommé d'après son rôle (`score`, `teamId`, `warDetails`), jamais une lettre ; tolérés :
  `it`, un index court (`i`, `n`) dans un scope minuscule.
- Suivre le nommage, le format et les idiomes du fichier et de ses voisins.
