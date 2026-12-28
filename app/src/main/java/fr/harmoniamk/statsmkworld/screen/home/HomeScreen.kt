package fr.harmoniamk.statsmkworld.screen.home

import android.annotation.SuppressLint
import androidx.annotation.StringRes
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.model.local.WarDetails
import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import fr.harmoniamk.statsmkworld.screen.Routes
import fr.harmoniamk.statsmkworld.screen.profile.ProfileScreen
import fr.harmoniamk.statsmkworld.screen.stats.StatsType
import fr.harmoniamk.statsmkworld.screen.stats.full.StatsFullScreen
import fr.harmoniamk.statsmkworld.screen.stats.full.StatsFullViewModel
import fr.harmoniamk.statsmkworld.screen.stats.ranking.StatsRankingScreen
import fr.harmoniamk.statsmkworld.screen.stats.ranking.StatsRankingViewModel
import fr.harmoniamk.statsmkworld.screen.warList.WarListScreen
import fr.harmoniamk.statsmkworld.screen.warList.WarListViewModel
import fr.harmoniamk.statsmkworld.screen.welcome.WelcomeScreen
import fr.harmoniamk.statsmkworld.screen.welcome.WelcomeViewModel
import fr.harmoniamk.statsmkworld.ui.Colors
import kotlinx.coroutines.flow.StateFlow

enum class BottomNavItem(val icon: Int, val route: String, @StringRes val labelRes: Int) {
    WELCOME(R.drawable.ic_home, Routes.WELCOME, R.string.home),
    WARS(R.drawable.ic_wars, Routes.WAR_LIST, R.string.wars),
    STATS(R.drawable.stats, Routes.STATS, R.string.statistics),
    RANKINGS(R.drawable.ic_podium, Routes.RANKINGS, R.string.rankings),
    PROFILE(R.drawable.ic_profile, Routes.PROFILE, R.string.profile),
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun HomeScreen(
    onBack: () -> Unit,
    onPlayerProfile: (String) -> Unit,
    onAddWar: (Boolean) -> Unit,
    onCurrentWar: () -> Unit,
    onWarDetailsClick: (WarDetails) -> Unit,
    // Ouvre « Voir par période » depuis le pôle Wars → graphe racine. Les callbacks vers
    // un écran enfant portent le filtre Amicaux/Officiels du pôle d'origine.
    onPeriodView: (WarKindFilter) -> Unit,
    onStats: (StatsType) -> Unit,
    onSearch: () -> Unit,
    // Historique filtré sur « me » sur le graphe racine : « Résultats → » des Stats, « Voir tout » Accueil vue Moi.
    onResults: (kindFilter: WarKindFilter) -> Unit,
    // « Classement entier » Circuits/Adversaires du pôle Stats → classement scopé.
    // `isTeam` = portée courante (Équipe vs Individuel).
    onMapsRanking: (isTeam: Boolean, kindFilter: WarKindFilter, window: Int, sort: Int) -> Unit,
    onOpponentsRanking: (isTeam: Boolean, kindFilter: WarKindFilter, window: Int, sort: Int) -> Unit,
    onDisconnect: () -> Unit,
    onDebug: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Filtre Amicaux / Officiels commun aux pôles (segment de route, conservé avec l'écran).
    val kindSegment = rememberSaveable { mutableStateOf(WarKindFilter().routeSegment) }
    val rankingViewModel: StatsRankingViewModel = hiltViewModel(key = "rankings")
    // Propriétaire du VM Stats : l'entrée Home, pour que les classements entiers le réutilisent.
    val homeOwner = checkNotNull(LocalViewModelStoreOwner.current)

    // Hors Accueil, ← ramène à l'Accueil (racine) ; depuis l'Accueil, ← quitte.
    val onWelcome = currentDestination?.hierarchy?.any { it.route == BottomNavItem.WELCOME.route } == true
    // Dépile jusqu'à l'Accueil (toujours présent, racine) : sans re-navigation.
    val backToWelcome: () -> Unit = {
        navController.popBackStack(BottomNavItem.WELCOME.route, inclusive = false, saveState = true)
    }
    BackHandler {
        when (onWelcome) {
            true -> onBack()
            else -> backToWelcome()
        }
    }
    // Ouvre un pôle en reprenant son état, sans l'empiler deux fois.
    val openPole: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }
    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = Colors.black) {
                BottomNavItem.entries.forEach { screen ->
                    val selected = currentDestination?.hierarchy?.any { it.route == screen.route } == true
                    NavigationBarItem(
                        icon = {
                            Icon(
                                painter = painterResource(id = screen.icon),
                                contentDescription = stringResource(screen.labelRes),
                                modifier = Modifier.size(25.dp)
                            )
                        },
                        selected = selected,
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Colors.black,
                            unselectedIconColor = Colors.white,
                            indicatorColor = Colors.white
                        ),
                        onClick = {
                            if (screen == BottomNavItem.WELCOME) {
                                backToWelcome()
                            } else {
                                openPole(screen.route)
                            }
                        }
                    )
                }
            }
        },

        content = {
            NavHost(navController = navController, startDestination = Routes.WELCOME) {
                composable(route = Routes.WELCOME) {
                    val welcomeViewModel: WelcomeViewModel = hiltViewModel()
                    SharedKindFilter(kindSegment, welcomeViewModel.kindFilter, welcomeViewModel::onKindFilterChange)
                    WelcomeScreen(
                        viewModel = welcomeViewModel,
                        onCurrentWar = onCurrentWar,
                        onWarDetailsClick = onWarDetailsClick,
                        // Vue Moi → historique filtré « me » (graphe racine, comme « Résultats → » des Stats) ;
                        // vue Équipe → pôle Wars.
                        onWarListClick = { isPlayer, kindFilter ->
                            when (isPlayer) {
                                true -> onResults(kindFilter)
                                else -> openPole(BottomNavItem.WARS.route)
                            }
                        },
                        onSearch = onSearch
                    )
                }
                composable(route = Routes.WAR_LIST) {
                    // Pôle Wars : historique complet de l'équipe (userId = null).
                    val warListViewModel = hiltViewModel(
                        key = "warlist-all",
                        creationCallback = { factory: WarListViewModel.Factory ->
                            factory.create(userId = null, initialKindFilter = WarKindFilter.fromRouteSegment(kindSegment.value))
                        }
                    )
                    SharedKindFilter(kindSegment, warListViewModel.kindFilter, warListViewModel::onKindFilterChange)
                    WarListScreen(
                        viewModel = warListViewModel,
                        onWarDetailsClick = onWarDetailsClick,
                        onAddWar = onAddWar,
                        onPeriodView = onPeriodView
                    )
                }
                composable(route = Routes.STATS) {
                    // Pôle Stats : onglets Individuelles/Équipe du joueur courant
                    // (userId = null → le VM le résout).
                    val statsViewModel = hiltViewModel(
                        viewModelStoreOwner = homeOwner,
                        key = "me-stats",
                        creationCallback = { factory: StatsFullViewModel.Factory ->
                            factory.create(userId = null, showTabs = true, initialKindFilter = WarKindFilter.fromRouteSegment(kindSegment.value))
                        }
                    )
                    SharedKindFilter(kindSegment, statsViewModel.kindFilter, statsViewModel::onKindFilterChange)
                    StatsFullScreen(
                        viewModel = statsViewModel,
                        onResults = onResults,
                        onMapsSeeAll = onMapsRanking,
                        onOpponentsSeeAll = onOpponentsRanking
                    )
                }
                composable(route = Routes.RANKINGS) {
                    // Pôle Classements : sous-onglets Joueurs/Adversaires/Circuits ; les
                    // lignes mènent aux fiches via onStats.
                    SharedKindFilter(kindSegment, rankingViewModel.kindFilter, rankingViewModel::onKindFilterChange)
                    StatsRankingScreen(
                        viewModel = rankingViewModel,
                        onStats = onStats
                    )
                }
                composable(route = Routes.PROFILE) {
                    // Pôle Profil : onglets fusionnés Joueur/Équipe.
                    ProfileScreen(
                        onBack = backToWelcome,
                        onPlayerClick = onPlayerProfile,
                        onDisconnect = onDisconnect,
                        onDebug = onDebug
                    )
                }
            }
        }
    )
}

/** Applique au pôle qui s'ouvre le filtre [shared], puis y reporte les changements faits sur ce pôle. */
@Composable
private fun SharedKindFilter(
    shared: MutableState<String>,
    local: StateFlow<WarKindFilter>,
    onChange: (WarKindFilter) -> Unit
) {
    LaunchedEffect(local) {
        onChange(WarKindFilter.fromRouteSegment(shared.value))
        local.collect { shared.value = it.routeSegment }
    }
}
