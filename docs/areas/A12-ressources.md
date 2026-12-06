# A12 — Ressources Android (layout, mipmap-anydpi, raw, values)

Synthèse descriptive issue de la revue initiale (2026-12) ; constats dans `docs/review-initiale.md`.

## Rôle

Ressources non-Compose de l'app : chaînes anglaises par défaut (toute l'UI), thème de splash / thème
applicatif, icône adaptative, animations Lottie de l'onboarding et gabarits XML View utilisés
uniquement pour dessiner le tab PDF/JPEG hors écran.

## Fonctionnalités

- Libellés anglais (langue par défaut) de tous les écrans : onboarding `tuto_*`, Accueil `home_*`, Wars,
  wizard création `addwar_*`, saisie course `addtrack_*`, détail war/course, Stats `stats_*`, Classements
  `rankings_*`, fiches `opponent_detail_*` / `map_detail_*`, Profil `profile_*`, saisons, vue par période
  `period_*`, Tab `tab_*`, debug `debug_official_wars_*` (strings.xml).
- Textes d'aide des indicateurs (bouton ⓘ) `info_*` (strings.xml:474-497).
- Noms des 48 circuits, clés = tags de circuit (strings.xml:7-36 et 498-515) ; 4 tournois officiels
  (strings.xml:283-286).
- Tab classique : page 1630 px, gagnant en haut / perdant en bas, 9 lignes joueur par équipe (7 à 9
  masquées par défaut), ligne pénalité masquée par défaut, médailles couronne/argent/bronze, écart, date,
  fond circuit (`tab_bg`) (tab_pdf.xml).
- Tab détaillé (graphe MPAndroidChart + 12 vignettes de circuits) : gabarit présent mais plus branché
  (detailed_tab_pdf.xml).
- Onboarding animé : 6 animations Lottie (lien, notif, Discord, recherche, fin, échec) (`TutorialItem.kt:24-57`).
- Splash : fond `purple_700` puis bascule vers `AppTheme` (themes.xml:3-6) ; icône adaptative fond blanc
  (appicon.xml).

## Éléments clés

- `values/strings.xml` — ~512 chaînes EN ; seule `app_name` est `translatable="false"` (absente de values-fr, normal).
- `values/themes.xml` — `SplashScreen` (core-splashscreen) et `AppTheme` (AppCompat DayNight NoActionBar, forceDark coupé).
- `values/colors.xml` — 3 couleurs du gabarit Android Studio (`purple_700`, `teal_200`, `white`).
- `layout/tab_pdf.xml` — gabarit View du tab classique, ids `tab_{winner,loser}_team_{n}_player_{layout,name,score,rank,asset}`.
- `layout/detailed_tab_pdf.xml` — gabarit du tab détaillé (`LineChart` `tab_graph`, `tab_*_map`), mort.
- `mipmap-anydpi/appicon*.xml` — icônes adaptatives (fond `@color/white`, avant-plan `appicon_foreground`).
- `raw/*.json` — animations Lottie (bodymovin 5.5.x) de l'onboarding.

## Dépendances et flux

- `strings.xml` ← tout `screen/**` et `ui/**` via `stringResource(R.string.*)` ; enum `Maps` / tournois via ids.
- `tab_pdf.xml` ← `PDFRepository.generatePdf` (`PDFRepository.kt:229`) : inflate → `setPdfData` peuple les
  ids → measure/layout → dessin sur `PdfDocument` → conversion JPEG (`pdfToJpg`) → partage. Rang 4+ suffixé
  `"th"` en dur côté Kotlin (`PDFRepository.kt:201`), pénalité `"-$n"` (`:211`).
- `detailed_tab_pdf.xml` ← uniquement du code commenté (`PDFRepository.kt:247-…`, interface `:54-65`) ;
  entraîne `extension/LineChartExtension.kt` et la dépendance `MPAndroidChart` (`app/build.gradle.kts:167`),
  elles aussi orphelines.
- `raw/*` ← `screen/signup/TutorialItem.kt` (lottie-compose 6.7.1).
- `themes.xml` ← `AndroidManifest.xml:20` (`@style/SplashScreen`) ; `appicon*` ← manifest `:15,18` et
  `ContextExtension.kt:37` (petite icône de notification).
- Drawables (`rsl`, `couronne`, `silver`, `bronze`) et polices `nunito_bd*` viennent d'autres zones.

## Données et intégrations

- Aucun stockage, réseau ni secret dans la zone.
- Données rendues dans le tab : tags/noms d'équipe, pseudos, scores, pénalités, date (partagés hors app en image).
- Bibliothèques : core-splashscreen, AppCompat, lottie-compose, ConstraintLayout (tab), MPAndroidChart (mort).
- Build : `viewBinding = true` et `dataBinding = true` (`app/build.gradle.kts:73-74`) mais aucun layout
  `<layout>` ni classe Binding utilisée : le tab passe par `findViewById`.
