# Stats MKWorld — vue d'ensemble

Porte d'entrée de la doc : ce qu'est l'app, comment le code est découpé, où chercher la suite.
Chaque fait détaillé vit dans un seul document de référence :

| Document | Contenu |
|---|---|
| [FUNCTIONAL.md](FUNCTIONAL.md) | Guide utilisateur : écrans, parcours, rôles, lecture des stats |
| [TECHNICAL.md](TECHNICAL.md) | Version et SDK (§ 1), stack, architecture, modèles, scoring, stats, persistance, RTDB, APIs, synchro, workers, build, secrets |
| [AUDIT.md](AUDIT.md) | Problèmes ouverts suivis (sévérité, `chemin:ligne`, prévention, issue) |
| [review-initiale.md](review-initiale.md) | Revue complète zone par zone (🔴/🟠/🔵) contre les rules |
| [areas/](areas/) | Fiche par zone de code : contenu, flux, points d'attention |

## Qu'est-ce que c'est

- App Android (Kotlin, Compose Material3) de suivi des *wars* — matchs d'équipe 6v6 — de Mario Kart
  World : saisie course par course, synchro temps réel Firebase, statistiques joueurs / équipes /
  circuits / adversaires.
- Identité portée par MKCentral (registre communautaire), connexion par Discord OAuth2.
- Offline-first : cache Room + DataStore alimenté par synchro ; la war en cours vit en Firebase RTDB.
- Utilisateurs : joueurs d'équipes compétitives avec compte MKCentral lié à Discord. Rôles Leader /
  Admin / Membre et alliés : [FUNCTIONAL.md § 15](FUNCTIONAL.md#15-rôles-saisons-et-réglages) ;
  stockage des rôles : [TECHNICAL.md § 11](TECHNICAL.md#11-repositories).
- Fonctionnalités : 5 pôles (Accueil, Wars, Stats, Classements, Profil), Annuaire, saisie de war,
  Tab, fiches détaillées — [FUNCTIONAL.md](FUNCTIONAL.md) ; écran Debug —
  [TECHNICAL.md § 17](TECHNICAL.md#17-records-du-monde-scraping).

## Architecture

MVVM en couches câblé par Hilt ([TECHNICAL.md § 3-4](TECHNICAL.md#3-architecture-générale)) :
Screen (Compose) ↔ ViewModel (`StateFlow`) → `FetchUseCase` / repositories → data sources
(Room, DataStore, Retrofit) + SDK Firebase.

| Zone | Contenu | Fiche |
|---|---|---|
| A03 Socle | `activity/`, `application/`, `api/`, `database/`, `datasource/`, `extension/`, `app/schemas/` | [A03](areas/A03-socle.md) |
| A04 Modèles | `model/` (firebase, local, network, selectors, `ScoringConstants`) | [A04](areas/A04-modeles.md) |
| A05 Repositories | `repository/` + `screen/addTrack/` | [A05](areas/A05-repositories-addtrack.md) |
| A06 War, Debug, Home | `screen/{addWar,currentWar,editTrack,editTab,debug,home}/` | [A06](areas/A06-ecrans-war-debug-home.md) |
| A07 Profil | `screen/{playerProfile,profile,registry,signup}/` | [A07](areas/A07-profil-annuaire-onboarding.md) |
| A08 Stats | `screen/stats/` | [A08](areas/A08-stats-classements.md) |
| A09 Navigation | `RootScreen`, `welcome`, `warList`, `warDetails`, `trackDetails`, `teamProfile`, `tournament`, `serializers/` | [A09](areas/A09-navigation-consultation.md) |
| A10 Cellules | `ui/cells/`, `ui/stats/` | [A10](areas/A10-ui-cellules-stats.md) |
| A11 UI & synchro | `ui/*.kt`, `usecase/`, `worker/`, `proto/`, `res/drawable/` | [A11](areas/A11-ui-transverse-synchro-workers.md) |
| A12 Ressources | `res/{layout,mipmap-anydpi,raw,values}/` | [A12](areas/A12-ressources.md) |
| A13 Module app | `app/build.gradle.kts`, manifeste, R8, `res/xml/`, `values-fr/` | [A13](areas/A13-config-module-app.md) |
| A15 Gradle | `gradle/libs.versions.toml`, wrapper | [A15](areas/A15-gradle.md) |
| A16 Racine | `build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `.gitignore`, `CLAUDE.md` | [A16](areas/A16-racine.md) |

Non analysées : `.idea/`, `.kotlin/` (suivi à tort, audit G4), `docs/`.

### Flux principaux (détail dans TECHNICAL)

- **Démarrage** (§ 5) : `MainActivity` → `MainViewModel` (auth Firebase anonyme, `minimumVersion`,
  deep link OAuth, enfile `InitStatsWorker`) → `RootScreen` (`Home` ou `Signup`), qui enfile
  `UpdateDataWorker` (§ 14).
- **Synchro** (§ 13) : `FetchUseCase.fetchData` — MKCentral → DataStore proto + Room ; RTDB
  `users` / `newAllies` / `wars` / `seasons` → Room.
- **War en cours** (§ 7, § 11) : AddWar → DataStore `war.pb` + `currentWars/{rosterId}` →
  CurrentWar écoute la RTDB → AddTrack / EditTrack / Actions → validation vers `wars/{rosterId}` +
  Room. Seul le créateur édite (`restoreCurrentWarIfHost` après réinstallation).
- **Stats** (§ 9) : Room `getWars()` + filtres → `mapLatest` → `withContext(Default)` →
  `WarDetails` → `withFullStats` / `withTrackStats`.
- **Tab** (§ 15) : `EditTabViewModel` → `LorenziRepository` (PNG HLorenzi) ou `PDFRepository`
  (`tab_pdf.xml` → PDF → JPEG) → partage.

## Glossaire (correspondances code)

Vocabulaire utilisateur : [FUNCTIONAL.md § 2](FUNCTIONAL.md#2-le-vocabulaire-à-connaître).

| Terme | Dans le code |
|---|---|
| 12p / 24p | `teamOpponent.size > 1` ⇒ 24p (aucune autre source, pas de constante) |
| Course / manche | `WarTrack` ; `index` = ordinal(s) de `Maps` (2 éléments = intermission 24p) |
| Roster | `rosterId` : clé des wars (hôte et adversaires) ; joueurs et saisons au `teamId` |
| Allié | Joueur extérieur venu en renfort (invité) : `rosterId = "-1"`, nœud `newAllies/{teamId}`, rôle 0 |
| Shock / éclair | `Shock(playerId, count)`, hors score |
| Hôte | `War.teamHost` ; `playerHostId` = joueur créateur |
| Amical / Officiel | `War.tournamentId` nul / renseigné (`Tournament`) |
| Matrix mode | Préférence `matrixMode` : synchro en se faisant passer pour un autre joueur (Debug) |
| 6v6 Squad | Équipe synthétique id `123456789`, adversaire hors MKCentral |
| LariisBot | Bot Discord externe ; outil Debug qui réécrit nom / `discordId` des `users` |

## Points d'attention

Suivis dans [AUDIT.md](AUDIT.md) ; inventaire complet dans [review-initiale.md](review-initiale.md).

- **Sécurité** : secret Discord dans l'APK (A4), règles RTDB à durcir (A2), sauvegarde non filtrée (A5).
- **Écritures destructives** : synchro qui ne garde que la dernière roster (B27), saisons écrasées
  sur lecture en échec (B41), rôle remis à 0 au login (B44) ou par les transferts (B39).
- **Justesse des stats** : shocks négatifs (B42), édition de course qui perd le joueur remplacé
  (B43), positions moyennes (B34), 24p non couvert (B35).
- **Décisions produit non appliquées** : création de war réservée aux Admin / Leader (B45),
  pénalité déduite une seule fois et scores 24p nets (B46), war incomplète comptée en stats circuit
  seulement (B47), déconnexion totale (B48), allié = renfort extérieur `rosterId == "-1"` (B49).
