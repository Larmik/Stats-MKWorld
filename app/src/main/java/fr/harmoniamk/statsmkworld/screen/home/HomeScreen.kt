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
import fr.harmoniamk.statsmkworld.screen.profile.ProfileScreen
import fr.harmoniamk.statsmkworld.screen.stats.StatsType
import fr.harmoniamk.statsmkworld.screen.stats.full.StatsFullScreen
import fr.harmoniamk.statsmkworld.screen.stats.full.StatsFullViewModel
import fr.harmoniamk.statsmkworld.screen.stats.ranking.StatsRankingScreen
import fr.harmoniamk.statsmkworld.screen.stats.ranking.StatsRankingViewModel
import fr.harmoniamk.statsmkworld.screen.warList.WarListScreen
import fr.harmoniamk.statsmkworld.screen.warList.WarListViewModel
import fr.harmoniamk.statsmkworld.screen.welcome.WelcomeScreen
import fr.harmoniamk.statsmkworld.ui.Colors

enum class BottomNavItem(var icon: Int, var route: String, @StringRes val labelRes: Int) {
    WELCOME(R.drawable.ic_home, "Home/Welcome", R.string.nav_home),
    WARS(R.drawable.ic_wars, "Home/WarList", R.string.nav_wars),
    STATS(R.drawable.stats, "Home/Stats", R.string.nav_stats),
    RANKINGS(R.drawable.ic_podium, "Home/Rankings", R.string.nav_rankings),
    PROFILE(R.drawable.ic_profile, "Home/Profile", R.string.nav_profile),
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
    onResults: (seasonNumber: Int?, kindFilter: WarKindFilter) -> Unit,
    // « Classement entier » Circuits/Adversaires du pôle Stats → classement scopé.
    // `isTeam` = portée courante (Équipe vs Individuel).
    onMapsRanking: (isTeam: Boolean, seasonNumber: Int?, kindFilter: WarKindFilter) -> Unit,
    onOpponentsRanking: (isTeam: Boolean, seasonNumber: Int?, kindFilter: WarKindFilter) -> Unit,
    onDisconnect: () -> Unit,
    onDebug: () -> Unit
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    // Filtre Amicaux / Officiels des Classements remis à zéro à la sortie du pôle (pas à l'ouverture d'une fiche).
    val rankingViewModel: StatsRankingViewModel = hiltViewModel(key = "rankings")
    // Propriétaire du VM Stats : l'entrée Home, pour que les classements entiers le réutilisent.
    val homeOwner = checkNotNull(LocalViewModelStoreOwner.current)
    val onRankings = currentDestination?.hierarchy?.any { it.route == BottomNavItem.RANKINGS.route } == true
    // Destination nulle à la première composition (pas encore de back stack) : ne pas réinitialiser.
    LaunchedEffect(onRankings, currentDestination == null) {
        if (currentDestination != null && !onRankings) rankingViewModel.resetKindFilter()
    }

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
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    )
                }
            }
        },

        content = {
            NavHost(navController = navController, startDestination = "Home/Welcome") {
                composable(route = "Home/Welcome") {
                    WelcomeScreen(
                        onCurrentWar = onCurrentWar,
                        onWarDetailsClick = onWarDetailsClick,
                        // Vue Moi → historique filtré « me » (graphe racine, comme « Résultats → » des Stats) ;
                        // vue Équipe → pôle Wars.
                        onWarListClick = { isPlayer, seasonNumber, kindFilter ->
                            when (isPlayer) {
                                true -> onResults(seasonNumber, kindFilter)
                                else -> {
                                    navController.navigate("Home/WarList")
                                    // Route d'onglet sans argument : filtre déposé sur la nouvelle entrée.
                                    navController.currentBackStackEntry?.savedStateHandle?.set("kind", kindFilter.routeSegment)
                                }
                            }
                        },
                        onSearch = onSearch
                    )
                }
                composable(route = "Home/WarList") {
                    // Pôle Wars : historique complet de l'équipe (userId = null).
                    WarListScreen(
                        viewModel = hiltViewModel(
                            key = "warlist-all",
                            creationCallback = { factory: WarListViewModel.Factory ->
                                factory.create(userId = null, initialKindFilter = WarKindFilter.fromRouteSegment(it.savedStateHandle["kind"]))
                            }
                        ),
                        onWarDetailsClick = onWarDetailsClick,
                        onAddWar = onAddWar,
                        onPeriodView = onPeriodView
                    )
                }
                composable(route = "Home/Stats") {
                    // Pôle Stats : onglets Individuelles/Équipe du joueur courant
                    // (userId = null → le VM le résout).
                    StatsFullScreen(
                        viewModel = hiltViewModel(
                            viewModelStoreOwner = homeOwner,
                            key = "me-stats",
                            creationCallback = { factory: StatsFullViewModel.Factory ->
                                factory.create(userId = null, showTabs = true, initialKindFilter = WarKindFilter())
                            }
                        ),
                        onResults = onResults,
                        onMapsSeeAll = onMapsRanking,
                        onOpponentsSeeAll = onOpponentsRanking
                    )
                }
                composable(route = "Home/Rankings") {
                    // Pôle Classements : sous-onglets Joueurs/Adversaires/Circuits ; les
                    // lignes mènent aux fiches via onStats.
                    StatsRankingScreen(
                        viewModel = rankingViewModel,
                        onStats = onStats
                    )
                }
                composable(route = "Home/Profile") {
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
