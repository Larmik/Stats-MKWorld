package fr.harmoniamk.statsmkworld.screen

import fr.harmoniamk.statsmkworld.extension.ifCurrent
import androidx.compose.runtime.key
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import fr.harmoniamk.statsmkworld.extension.CourseNumberPayload
import fr.harmoniamk.statsmkworld.extension.TabDetailsPayload
import fr.harmoniamk.statsmkworld.extension.TrackPayload
import fr.harmoniamk.statsmkworld.extension.WarDetailsPayload
import fr.harmoniamk.statsmkworld.extension.entryPayload
import fr.harmoniamk.statsmkworld.extension.popBackStackFrom
import fr.harmoniamk.statsmkworld.extension.pushPayload
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.screen.addTrack.AddTrackScreen
import fr.harmoniamk.statsmkworld.screen.addTrack.AddTrackViewModel
import fr.harmoniamk.statsmkworld.screen.addWar.AddWarScreen
import fr.harmoniamk.statsmkworld.screen.addWar.AddWarViewModel
import fr.harmoniamk.statsmkworld.screen.currentWar.CurrentWarActionsScreen
import fr.harmoniamk.statsmkworld.screen.currentWar.CurrentWarScreen
import fr.harmoniamk.statsmkworld.BuildConfig
import fr.harmoniamk.statsmkworld.screen.debug.DebugScreen
import fr.harmoniamk.statsmkworld.screen.debug.DebugSessionScreen
import fr.harmoniamk.statsmkworld.screen.editTab.EditTabScreen
import fr.harmoniamk.statsmkworld.screen.editTab.EditTabViewModel
import fr.harmoniamk.statsmkworld.screen.editTrack.EditTrackScreen
import fr.harmoniamk.statsmkworld.screen.editTrack.EditTrackViewModel
import fr.harmoniamk.statsmkworld.screen.home.HomeScreen
import fr.harmoniamk.statsmkworld.screen.playerProfile.PlayerProfileScreen
import fr.harmoniamk.statsmkworld.screen.playerProfile.PlayerProfileViewModel
import fr.harmoniamk.statsmkworld.screen.registry.RegistryScreen
import fr.harmoniamk.statsmkworld.screen.signup.SignupScreen
import fr.harmoniamk.statsmkworld.screen.signup.SignupViewModel
import fr.harmoniamk.statsmkworld.screen.stats.StatsType
import fr.harmoniamk.statsmkworld.screen.stats.full.PlayerMapsRankingScreen
import fr.harmoniamk.statsmkworld.screen.stats.full.PlayerOpponentsRankingScreen
import fr.harmoniamk.statsmkworld.screen.stats.full.StatsFullScreen
import fr.harmoniamk.statsmkworld.screen.stats.full.StatsFullViewModel
import fr.harmoniamk.statsmkworld.screen.stats.map.MapBaggersRankingScreen
import fr.harmoniamk.statsmkworld.screen.stats.map.MapDetailScreen
import fr.harmoniamk.statsmkworld.screen.stats.map.MapDetailViewModel
import fr.harmoniamk.statsmkworld.screen.stats.map.MapOpponentsRankingScreen
import fr.harmoniamk.statsmkworld.screen.stats.map.MapPilotsRankingScreen
import fr.harmoniamk.statsmkworld.screen.stats.opponent.OpponentBaggersRankingScreen
import fr.harmoniamk.statsmkworld.screen.stats.opponent.OpponentDetailScreen
import fr.harmoniamk.statsmkworld.screen.stats.opponent.OpponentDetailViewModel
import fr.harmoniamk.statsmkworld.screen.stats.opponent.OpponentPilotsRankingScreen
import fr.harmoniamk.statsmkworld.screen.stats.opponent.OpponentTracksRankingScreen
import fr.harmoniamk.statsmkworld.screen.teamProfile.TeamProfileScreen
import fr.harmoniamk.statsmkworld.screen.teamProfile.TeamProfileViewModel
import fr.harmoniamk.statsmkworld.screen.tournament.TournamentScreen
import fr.harmoniamk.statsmkworld.screen.tournament.TournamentViewModel
import fr.harmoniamk.statsmkworld.screen.trackDetails.TrackDetailsScreen
import fr.harmoniamk.statsmkworld.screen.trackDetails.TrackDetailsViewModel
import fr.harmoniamk.statsmkworld.screen.warDetails.WarDetailsScreen
import fr.harmoniamk.statsmkworld.screen.warDetails.WarDetailsViewModel
import fr.harmoniamk.statsmkworld.screen.warList.WarListScreen
import fr.harmoniamk.statsmkworld.screen.warList.WarListViewModel
import fr.harmoniamk.statsmkworld.screen.warList.period.PeriodScreen
import fr.harmoniamk.statsmkworld.screen.warList.period.PeriodViewModel

@Composable
fun RootScreen(startDestination: String, code: String, onDisconnected: () -> Unit, onBack: () -> Unit) {
    val navController = rememberNavController()
    // Déconnexion : la pile est vidée, « retour » depuis Signup quitte l'app.
    // Le code OAuth déjà consommé est abandonné : retour sur l'écran de connexion, pas sur l'erreur.
    val onDisconnect: () -> Unit = {
        onDisconnected()
        navController.navigate(Routes.SIGNUP) { popUpTo(0) { inclusive = true } }
    }
    NavHost(
        modifier = Modifier.fillMaxSize(),
        navController = navController,
        startDestination = startDestination,
        enterTransition = { slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(700)) },
        exitTransition = { slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(700)) },
        popEnterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                tween(700)
            )
        },
        popExitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.End,
                tween(700)
            )
        }

    ) {

        composable(route = Routes.SIGNUP) { entry ->
            // Nouveau code OAuth : écran et VM repartent de zéro.
            key(code) {
                SignupScreen(
                    viewModel = hiltViewModel(
                        key = code,
                        creationCallback = { factory: SignupViewModel.Factory ->
                            factory.create(code)
                        }
                    ),
                    onBack = onBack,
                    onNext = { navController.ifCurrent(entry) { navigate(Routes.HOME) { popUpTo(0) { inclusive = true } } } },
                    onDebug = { navController.ifCurrent(entry) { navigate("Signup/Debug") } }
                )
            }
        }

        // Session sans OAuth : route atteignable seulement via le bouton Debug (build debug).
        if (BuildConfig.DEBUG) composable(route = "Signup/Debug") {
            DebugSessionScreen(onSession = { navController.navigate(Routes.HOME) { popUpTo(0) { inclusive = true } } })
        }

        composable(route = Routes.HOME) { entry ->
            HomeScreen(
                onBack = onBack,
                onPlayerProfile = { navController.ifCurrent(entry) { navigate("Player/Profile/$it") } },
                onAddWar = { navController.ifCurrent(entry) { navigate("Home/AddWar/$it") } },
                onCurrentWar = { navController.ifCurrent(entry) { navigate("Home/CurrentWar") } },
                onWarDetailsClick = {
                    navController.ifCurrent(entry) {
                        pushPayload(WarDetailsPayload, it)
                        navigate("Home/WarDetails")
                    }
                },
                // « Voir par période » : écran de graphe racine par-dessus le pôle Wars.
                // Filtre Amicaux/Officiels propagé aux enfants en segment de route `{kind}`.
                onPeriodView = { kindFilter -> navController.ifCurrent(entry) { navigate("Home/Period/${kindFilter.routeSegment}") } },
                onStats = { type ->
                    // userId (nullable) sème le mode initial Indiv/Équipe ; « null » = Équipe.
                    when (type) {
                        is StatsType.PlayerStats -> navController.ifCurrent(entry) { navigate("Statsfull/${type.userId}/${type.kindFilter.routeSegment}") }
                        // Saison propagée en segment de route : « all » = tout l'historique.
                        is StatsType.OpponentStats -> navController.ifCurrent(entry) { navigate("Opponent/${type.teamId}/${type.userId ?: "null"}/${type.seasonNumber ?: "all"}/${type.kindFilter.routeSegment}") }
                        is StatsType.MapStats -> navController.ifCurrent(entry) { navigate("Map/${type.trackIndex?.joinToString(",").orEmpty()}/${type.userId ?: "null"}/${type.seasonNumber ?: "all"}/${type.kindFilter.routeSegment}") }
                    }
                },
                onSearch = { navController.ifCurrent(entry) { navigate("Home/Registry") } },
                // « Résultats → » du pôle Stats : historique filtré sur « me », graphe racine.
                onResults = { kindFilter -> navController.ifCurrent(entry) { navigate("Home/WarList/me/${kindFilter.routeSegment}") } },
                // « Classement entier » Circuits/Adversaires du pôle Stats : scopé « me »
                // (joueur courant), isTeam = portée Équipe, graphe racine.
                onMapsRanking = { isTeam, kindFilter, window, sort -> navController.ifCurrent(entry) { navigate("Statsfull/me/${kindFilter.routeSegment}/Maps/$isTeam/$window/$sort") } },
                onOpponentsRanking = { isTeam, kindFilter, window, sort -> navController.ifCurrent(entry) { navigate("Statsfull/me/${kindFilter.routeSegment}/Opponents/$isTeam/$window/$sort") } },
                onDisconnect = onDisconnect,
                onDebug = { navController.ifCurrent(entry) { navigate("Player/Profile/Debug") } }
            )
        }

        composable(route = "Home/Registry") { entry ->
            RegistryScreen(
                onBack = { navController.popBackStackFrom(entry) },
                onPlayerProfile = { navController.ifCurrent(entry) { navigate("Player/Profile/$it") } },
                onTeamProfile = { navController.ifCurrent(entry) { navigate("Team/Profile/$it") } }
            )
        }

        // Fiche détail ADVERSAIRE. teamId = id d'opposant ; userId (« null » = Équipe)
        // sème le mode initial Indiv/Équipe.
        statsComposable("Opponent", "teamId") { args ->
            OpponentDetailScreen(
                viewModel = args.opponentViewModel(),
                onBack = { navController.popBackStackFrom(args.entry) },
                onWarDetailsClick = {
                    navController.ifCurrent(args.entry) {
                        pushPayload(WarDetailsPayload, it)
                        navigate("Home/WarDetails")
                    }
                },
                onTracksRanking = { navController.ifCurrent(args.entry) { navigate("Opponent/${args.path}/Tracks") } },
                onPilotsRanking = { navController.ifCurrent(args.entry) { navigate("Opponent/${args.path}/Pilots") } },
                onBaggersRanking = { navController.ifCurrent(args.entry) { navigate("Opponent/${args.path}/Baggers") } }
            )
        }

        // Classements complets face à l'adversaire (« Voir en entier »).
        statsComposable("Opponent", "teamId", "/Tracks") { args ->
            // VM de la fiche : mode et tri conservés.
            val fiche = remember { navController.getBackStackEntry("Opponent/{teamId}/{userId}/{season}/{kind}") }
            OpponentTracksRankingScreen(viewModel = args.opponentViewModel(owner = fiche), onBack = { navController.popBackStackFrom(args.entry) })
        }
        statsComposable("Opponent", "teamId", "/Pilots") { args ->
            OpponentPilotsRankingScreen(viewModel = args.opponentViewModel("-pilots"), onBack = { navController.popBackStackFrom(args.entry) })
        }
        statsComposable("Opponent", "teamId", "/Baggers") { args ->
            OpponentBaggersRankingScreen(viewModel = args.opponentViewModel("-baggers"), onBack = { navController.popBackStackFrom(args.entry) })
        }

        // Fiche détail CIRCUIT. trackIndex = index(es) de map (CSV) ;
        // userId (« null » = Équipe) sème le mode initial.
        statsComposable("Map", "trackIndex", normalizeId = ::normalizeMapId) { args ->
            MapDetailScreen(
                viewModel = args.mapViewModel(),
                onBack = { navController.popBackStackFrom(args.entry) },
                onPilotsRanking = { navController.ifCurrent(args.entry) { navigate("Map/${args.path}/Pilots") } },
                onBaggersRanking = { navController.ifCurrent(args.entry) { navigate("Map/${args.path}/Baggers") } },
                onOpponentsRanking = { navController.ifCurrent(args.entry) { navigate("Map/${args.path}/Opponents") } }
            )
        }

        // Classements complets sur le circuit (« Voir en entier »).
        statsComposable("Map", "trackIndex", "/Pilots", ::normalizeMapId) { args ->
            MapPilotsRankingScreen(viewModel = args.mapViewModel("-pilots"), onBack = { navController.popBackStackFrom(args.entry) })
        }
        statsComposable("Map", "trackIndex", "/Baggers", ::normalizeMapId) { args ->
            MapBaggersRankingScreen(viewModel = args.mapViewModel("-baggers"), onBack = { navController.popBackStackFrom(args.entry) })
        }
        statsComposable("Map", "trackIndex", "/Opponents", ::normalizeMapId) { args ->
            MapOpponentsRankingScreen(viewModel = args.mapViewModel("-opponents"), onBack = { navController.popBackStackFrom(args.entry) })
        }

        // Stats détaillées d'un joueur donné (variante « pour un joueur » des Individuelles).
        composable(
            route = "Statsfull/{userId}/{kind}",
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType },
                navArgument("kind") { type = NavType.StringType }
            )
        ) { entry ->
            val userId = entry.arguments?.getString("userId")
            val kind = entry.arguments?.getString("kind")
            StatsFullScreen(
                viewModel = hiltViewModel(
                    key = statsFullKey(userId),
                    creationCallback = { factory: StatsFullViewModel.Factory ->
                        factory.create(userId = userId, showTabs = false, initialKindFilter = WarKindFilter.fromRouteSegment(kind))
                    }
                ),
                onBack = { navController.popBackStackFrom(entry) },
                // « Résultats → » : historique filtré sur CE joueur.
                onResults = { kindFilter -> navController.ifCurrent(entry) { navigate("Home/WarList/$userId/${kindFilter.routeSegment}") } },
                // « Classement entier » Circuits/Adversaires scopé à CE joueur.
                // showTabs=false ⇒ toujours Individuelles ⇒ isTeam = false.
                onMapsSeeAll = { isTeam, kindFilter, window, sort -> navController.ifCurrent(entry) { navigate("Statsfull/$userId/${kindFilter.routeSegment}/Maps/$isTeam/$window/$sort") } },
                onOpponentsSeeAll = { isTeam, kindFilter, window, sort -> navController.ifCurrent(entry) { navigate("Statsfull/$userId/${kindFilter.routeSegment}/Opponents/$isTeam/$window/$sort") } }
            )
        }

        // Classement complet des CIRCUITS scopé à un joueur/équipe.
        // userId « me » ⇒ joueur courant.
        composable(
            route = "Statsfull/{userId}/{kind}/Maps/{isTeam}/{window}/{sort}",
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType },
                navArgument("kind") { type = NavType.StringType },
                navArgument("isTeam") { type = NavType.BoolType },
                navArgument("window") { type = NavType.IntType },
                navArgument("sort") { type = NavType.IntType }
            )
        ) {
            val userIdArg = it.arguments?.getString("userId")?.takeIf { id -> id != Routes.ME_ID }
            val kind = it.arguments?.getString("kind")
            val isTeam = it.arguments?.getBoolean("isTeam") == true
            val statsFullOwner = rememberStatsFullOwner(navController, it, userIdArg)
            PlayerMapsRankingScreen(
                viewModel = hiltViewModel(
                    viewModelStoreOwner = statsFullOwner,
                    key = statsFullKey(userIdArg),
                    creationCallback = { factory: StatsFullViewModel.Factory ->
                        factory.create(userId = userIdArg, showTabs = userIdArg == null, initialKindFilter = WarKindFilter.fromRouteSegment(kind))
                    }
                ),
                isTeam = isTeam,
                window = it.arguments?.getInt("window") ?: 0,
                initialSort = it.arguments?.getInt("sort") ?: 0,
                onBack = { navController.popBackStackFrom(it) }
            )
        }

        // Classement complet des ADVERSAIRES scopé à un joueur/équipe.
        composable(
            route = "Statsfull/{userId}/{kind}/Opponents/{isTeam}/{window}/{sort}",
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType },
                navArgument("kind") { type = NavType.StringType },
                navArgument("isTeam") { type = NavType.BoolType },
                navArgument("window") { type = NavType.IntType },
                navArgument("sort") { type = NavType.IntType }
            )
        ) {
            val userIdArg = it.arguments?.getString("userId")?.takeIf { id -> id != Routes.ME_ID }
            val kind = it.arguments?.getString("kind")
            val isTeam = it.arguments?.getBoolean("isTeam") == true
            val statsFullOwner = rememberStatsFullOwner(navController, it, userIdArg)
            PlayerOpponentsRankingScreen(
                viewModel = hiltViewModel(
                    viewModelStoreOwner = statsFullOwner,
                    key = statsFullKey(userIdArg),
                    creationCallback = { factory: StatsFullViewModel.Factory ->
                        factory.create(userId = userIdArg, showTabs = userIdArg == null, initialKindFilter = WarKindFilter.fromRouteSegment(kind))
                    }
                ),
                isTeam = isTeam,
                window = it.arguments?.getInt("window") ?: 0,
                initialSort = it.arguments?.getInt("sort") ?: 0,
                onBack = { navController.popBackStackFrom(it) }
            )
        }

        // Historique des wars filtré sur un joueur, graphe racine (back → StatsFull).
        // `userId` = id du joueur, ou « me » = joueur courant (résolu par le VM).
        composable(
            route = "Home/WarList/{userId}/{kind}",
            arguments = listOf(
                navArgument("userId") { type = NavType.StringType },
                navArgument("kind") { type = NavType.StringType }
            )
        ) { entry ->
            val userId = entry.arguments?.getString("userId")
            val kind = entry.arguments?.getString("kind")
            WarListScreen(
                viewModel = hiltViewModel(
                    key = "warlist-$userId-$kind",
                    creationCallback = { factory: WarListViewModel.Factory ->
                        factory.create(userId = userId, initialKindFilter = WarKindFilter.fromRouteSegment(kind))
                    }
                ),
                onWarDetailsClick = { warDetails ->
                    navController.ifCurrent(entry) {
                        pushPayload(WarDetailsPayload, warDetails)
                        navigate("Home/WarDetails")
                    }
                },
                onAddWar = { navController.ifCurrent(entry) { navigate("Home/AddWar/$it") } },
                onBack = { navController.popBackStackFrom(entry) }
            )
        }

        // « Voir par période », graphe racine (pas de bottombar).
        composable(
            route = "Home/Period/{kind}",
            arguments = listOf(navArgument("kind") { type = NavType.StringType })
        ) { entry ->
            val kind = entry.arguments?.getString("kind")
            PeriodScreen(
                viewModel = hiltViewModel(
                    key = "period-$kind",
                    creationCallback = { factory: PeriodViewModel.Factory ->
                        factory.create(initialKindFilter = WarKindFilter.fromRouteSegment(kind))
                    }
                ),
                onWarDetailsClick = { warDetails ->
                    navController.ifCurrent(entry) {
                        pushPayload(WarDetailsPayload, warDetails)
                        navigate("Home/WarDetails")
                    }
                },
                onBack = { navController.popBackStackFrom(entry) }
            )
        }

        composable(
            route = "Player/Profile/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entry ->
            val id = entry.arguments?.getString("id")
            PlayerProfileScreen(
                viewModel = hiltViewModel(
                    key = id.toString(),
                    creationCallback = { factory: PlayerProfileViewModel.Factory ->
                        factory.create(id.toString())
                    }
                ),
                onBack = { navController.popBackStackFrom(entry) },
                onDisconnect = onDisconnect,
                onDebug = { navController.ifCurrent(entry) { navigate("Player/Profile/Debug") } }
            )
        }

        composable(
            route = "Team/Profile/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entry ->
            val id = entry.arguments?.getString("id")
            TeamProfileScreen(
                viewModel = hiltViewModel(
                    key = id.toString(),
                    creationCallback = { factory: TeamProfileViewModel.Factory ->
                        factory.create(id.toString())
                    }),
                onBack = { navController.popBackStackFrom(entry) },
                onPlayerClick = { navController.ifCurrent(entry) { navigate("Player/Profile/$it") } }
            )
        }

        composable(
            route = "Home/AddWar/{is24p}",
            arguments = listOf(navArgument("is24p") { type = NavType.BoolType })

        ) { entry ->
            // L'argument sème le mode initial du VM ; la bascule 12/24 se fait en interne
            // (état réactif, sans re-navigation).
            val is24p = entry.arguments?.getBoolean("is24p")
            AddWarScreen(
                viewModel = hiltViewModel(
                    creationCallback = { factory: AddWarViewModel.Factory -> factory.create(is24p = is24p == true) }
                ),
                onBack = {
                navController.popBackStackFrom(entry)
            }, onCurrentWar = {
                if (navController.popBackStackFrom(entry))
                    navController.navigate(route = "Home/CurrentWar")
            })
        }

        composable(route = "Home/CurrentWar") { entry ->
            val backToHome: () -> Unit = { navController.popBackStack(Routes.HOME, inclusive = false) }
            CurrentWarScreen(
                onBack = backToHome,
                onAddTrack = { navController.ifCurrent(entry) { navigate("Home/CurrentWar/AddTrack/$it") } },
                onActions = { navController.ifCurrent(entry) { navigate("Home/CurrentWar/Actions") } },
                onTrackDetails = { track, courseNumber ->
                    navController.ifCurrent(entry) {
                        pushPayload(TrackPayload, track)
                        pushPayload(CourseNumberPayload, courseNumber)
                        navigate("Home/TrackDetails/true")
                    }
                },
                onWarValidated = backToHome,
                onTournament = { navController.ifCurrent(entry) { navigate("Tournament/${it.name}") } },
            )
        }

        composable(
            route = "Home/CurrentWar/AddTrack/{is24p}",
            arguments = listOf(navArgument("is24p") { type = NavType.BoolType })

        ) {
            val is24p = it.arguments?.getBoolean("is24p")

            AddTrackScreen(
                viewModel = hiltViewModel { factory: AddTrackViewModel.Factory ->
                    factory.create(is24p = is24p == true)
                },
                onBack = { navController.popBackStackFrom(it) }
            )
        }

        composable(route = "Home/CurrentWar/Actions") {
            CurrentWarActionsScreen(onBack = { navController.popBackStackFrom(it) }, onBackToWelcome = {
                navController.popBackStack(Routes.HOME, inclusive = false)
            })
        }

        composable(route = "Home/WarDetails") { entry ->
            val war = navController.entryPayload(entry, WarDetailsPayload)
            WarDetailsScreen(
                viewModel = hiltViewModel(
                    key = "${war?.war?.id}",
                    creationCallback = { factory: WarDetailsViewModel.Factory ->
                        factory.create(war)
                    }
                ),
                onBack = { navController.popBackStackFrom(entry) },
                onTrackClick = { track, courseNumber ->
                    navController.ifCurrent(entry) {
                        pushPayload(TrackPayload, track)
                        pushPayload(CourseNumberPayload, courseNumber)
                        navigate("Home/TrackDetails/false")
                    }
                },
                onTab = {
                    navController.ifCurrent(entry) {
                        pushPayload(TabDetailsPayload, it)
                        navigate("Home/WarDetails/Tab")
                    }
                },
                // « Voir l'adversaire » → fiche adversaire. opponentId = rosterId ;
                // userId « null » = portée Équipe.
                onOpponent = { opponentId ->
                    // Depuis une war : pas de contexte de saison → tout l'historique (« all »).
                    navController.ifCurrent(entry) { navigate("Opponent/$opponentId/null/all/${WarKindFilter().routeSegment}") }
                },
                onTournament = { navController.ifCurrent(entry) { navigate("Tournament/${it.name}") } }
            )
        }

        // Fiche tournoi officiel ; id = Tournament.name.
        composable(
            route = "Tournament/{id}",
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) {
            val id = it.arguments?.getString("id")
            TournamentScreen(
                viewModel = hiltViewModel(
                    key = id.orEmpty(),
                    creationCallback = { factory: TournamentViewModel.Factory ->
                        factory.create(id.orEmpty())
                    }),
                onBack = { navController.popBackStackFrom(it) }
            )
        }

        composable("Home/WarDetails/Tab") {
            val details = navController.entryPayload(it, TabDetailsPayload)
            EditTabScreen(
                viewModel = hiltViewModel(
                    key = "${details?.war?.id}",
                    creationCallback = { factory: EditTabViewModel.Factory ->
                        factory.create(details)
                    }
                ), onBack = { navController.popBackStackFrom(it) }
            )
        }

        composable(
            route = "Home/TrackDetails/{editing}",
            arguments = listOf(navArgument("editing") { type = NavType.BoolType })

        ) { entry ->
            val track = navController.entryPayload(entry, TrackPayload)
            val courseNumber = navController.entryPayload(entry, CourseNumberPayload) ?: 0
            val editing = entry.arguments?.getBoolean("editing") == true
            TrackDetailsScreen(
                viewModel = hiltViewModel(
                    key = "${track?.track?.id}-$editing-$courseNumber",
                    creationCallback = { factory: TrackDetailsViewModel.Factory ->
                        factory.create(track, editing, courseNumber)
                    }
                ),
                onBack = { navController.popBackStackFrom(entry) },
                onEditTrack = { details, is24p ->
                    navController.ifCurrent(entry) {
                        pushPayload(TrackPayload, details)
                        navigate("Home/EditTrack/$is24p")
                    }
                }
            )
        }

        composable(
            route = "Home/EditTrack/{is24p}",
            arguments = listOf(navArgument("is24p") { type = NavType.BoolType })

        ) { entry ->
            val track = navController.entryPayload(entry, TrackPayload)
            val is24p = entry.arguments?.getBoolean("is24p")
            EditTrackScreen(
                viewModel = hiltViewModel(
                    key = "${track?.track?.id}-$is24p",
                    creationCallback = { factory: EditTrackViewModel.Factory ->
                        factory.create(track, is24p == true)
                    }
                ),
                onBack = { navController.popBackStackFrom(entry) },
                onBackToCurrent = {
                    if (!navController.popBackStack("Home/CurrentWar", inclusive = false))
                        navController.navigate("Home/CurrentWar") {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                },
            )
        }
        composable("Player/Profile/Debug") {
            DebugScreen { navController.popBackStackFrom(it) }
        }

    }
}

/** Arguments communs des routes Opponent / Map : `<id>/{userId}/{season}/{kind}`. */
private class StatsRouteArgs(val entry: NavBackStackEntry, val id: String, val userId: String?, val season: String?, val kind: String?) {
    val path get() = "$id/$userId/$season/$kind"
    val seasonNumber get() = season.toSeasonNumber()
    val kindFilter get() = WarKindFilter.fromRouteSegment(kind)
}

private fun normalizeMapId(rawId: String): String =
    rawId.split(",").mapNotNull { it.toIntOrNull() }.joinToString(",")

/** Route `<base>/{<idArg>}/{userId}/{season}/{kind}<suffix>` ; pour Map, `normalizeId` normalise l'id (CSV pour Map). */
private fun NavGraphBuilder.statsComposable(
    base: String,
    idArg: String,
    suffix: String = "",
    normalizeId: (String) -> String = { it },
    content: @Composable (StatsRouteArgs) -> Unit
) {
    composable(
        route = "$base/{$idArg}/{userId}/{season}/{kind}$suffix",
        arguments = listOf(
            navArgument(idArg) { type = NavType.StringType },
            navArgument("userId") { type = NavType.StringType; nullable = true },
            navArgument("season") { type = NavType.StringType },
            navArgument("kind") { type = NavType.StringType }
        )
    ) {
        val rawId = it.arguments?.getString(idArg).orEmpty()
        val id = normalizeId(rawId)
        content(
            StatsRouteArgs(
                entry = it,
                id = id,
                userId = it.arguments?.getString("userId"),
                season = it.arguments?.getString("season"),
                kind = it.arguments?.getString("kind")
            )
        )
    }
}

@Composable
private fun StatsRouteArgs.opponentViewModel(
    tag: String = "",
    owner: ViewModelStoreOwner = checkNotNull(LocalViewModelStoreOwner.current)
): OpponentDetailViewModel = hiltViewModel(
    viewModelStoreOwner = owner,
    key = "$id-$userId-$season-$kind$tag",
    creationCallback = { factory: OpponentDetailViewModel.Factory ->
        factory.create(teamId = id, initialUserId = userId, seasonNumber = seasonNumber, kindFilter = kindFilter)
    }
)

@Composable
private fun StatsRouteArgs.mapViewModel(tag: String = ""): MapDetailViewModel = hiltViewModel(
    key = "$id-$userId-$season-$kind$tag",
    creationCallback = { factory: MapDetailViewModel.Factory ->
        factory.create(trackIndex = id.split(",").mapNotNull { it.toIntOrNull() }, initialUserId = userId, seasonNumber = seasonNumber, kindFilter = kindFilter)
    }
)

/** Décode le segment de route « saison » : « all »/null → null (tout l'historique). */
private fun String?.toSeasonNumber(): Int? = this?.takeIf { it != "all" }?.toIntOrNull()
// Clé du VM Stats partagé entre la fiche (« Statsfull ») et ses classements entiers.
private fun statsFullKey(userId: String?) = "${userId ?: Routes.ME_ID}-stats"

// Entrée qui porte le VM Stats : Home pour « me », sinon la fiche joueur d'où l'on vient.
@Composable
private fun rememberStatsFullOwner(navController: NavHostController, current: NavBackStackEntry, userId: String?): ViewModelStoreOwner =
    remember(userId) {
        // Repli sur l'entrée courante si l'entrée parente n'est plus dans la pile.
        runCatching {
            navController.getBackStackEntry(if (userId == null) Routes.HOME else "Statsfull/{userId}/{kind}")
        }.getOrDefault(current)
    }
