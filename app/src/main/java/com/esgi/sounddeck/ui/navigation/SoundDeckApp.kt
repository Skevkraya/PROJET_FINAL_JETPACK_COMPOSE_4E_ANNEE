package com.esgi.sounddeck.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.esgi.sounddeck.R
import com.esgi.sounddeck.ui.detail.SoundDetailRoute
import com.esgi.sounddeck.ui.edit.EditRoute
import com.esgi.sounddeck.ui.library.LibraryRoute
import com.esgi.sounddeck.ui.record.RecordRoute
import com.esgi.sounddeck.ui.search.SearchRoute
import com.esgi.sounddeck.ui.settings.SettingsScreen
import com.esgi.sounddeck.ui.soundboard.SoundboardRoute

/** Root of the app: top bar, bottom navigation bar on the tabs, and the navigation host. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundDeckApp() {
    val navController = rememberNavController()

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val currentTab = TopLevelDestination.entries.firstOrNull { it.route == currentRoute }
    val isOnTab = currentTab != null

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titleFor(currentRoute)) },
                navigationIcon = {
                    if (!isOnTab) {
                        IconButton(onClick = { navController.navigateUp() }) {
                            Icon(painterResource(R.drawable.ic_arrow_back), contentDescription = "Retour")
                        }
                    }
                },
                actions = {
                    if (currentRoute != Routes.SETTINGS) {
                        IconButton(onClick = { navController.navigate(Routes.SETTINGS) }) {
                            Icon(painterResource(R.drawable.ic_settings), contentDescription = "Paramètres")
                        }
                    }
                },
            )
        },
        bottomBar = {
            if (isOnTab) {
                NavigationBar {
                    TopLevelDestination.entries.forEach { tab ->
                        NavigationBarItem(
                            selected = tab == currentTab,
                            onClick = { navController.navigateToTab(tab) },
                            icon = { Icon(painterResource(tab.icon), contentDescription = null) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.SOUNDBOARD,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.SOUNDBOARD) { SoundboardRoute() }
            composable(Routes.LIBRARY) {
                LibraryRoute(
                    onOpenSound = { soundId -> navController.navigate(Routes.detail(soundId)) },
                    onRecord = { navController.navigateToTab(TopLevelDestination.RECORD) },
                    onSearch = { navController.navigateToTab(TopLevelDestination.SEARCH) },
                )
            }
            composable(Routes.SEARCH) { SearchRoute() }
            composable(Routes.RECORD) { RecordRoute() }
            composable(Routes.SETTINGS) { SettingsScreen() }

            composable(
                route = Routes.DETAIL,
                arguments = listOf(navArgument(Routes.SOUND_ID_ARG) { type = NavType.LongType }),
            ) { entry ->
                val soundId = entry.arguments?.getLong(Routes.SOUND_ID_ARG) ?: 0L
                SoundDetailRoute(
                    onBack = { navController.navigateUp() },
                    onEdit = { navController.navigate(Routes.edit(soundId)) },
                )
            }
            composable(
                route = Routes.EDIT,
                arguments = listOf(navArgument(Routes.SOUND_ID_ARG) { type = NavType.LongType }),
            ) {
                EditRoute(
                    // The copy replaces both the editor and the original's detail:
                    // going back from it returns to where the original was opened from.
                    onSaved = { copyId ->
                        navController.navigate(Routes.detail(copyId)) {
                            popUpTo(Routes.DETAIL) { inclusive = true }
                        }
                    },
                    onCancel = { navController.navigateUp() },
                )
            }
        }
    }
}

/**
 * Switches tab without stacking them: back from any tab returns to the soundboard, then leaves the app.
 * Each tab keeps its state (scroll, search, filters) when the user comes back to it.
 */
private fun NavHostController.navigateToTab(tab: TopLevelDestination) {
    navigate(tab.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

private fun titleFor(route: String?): String = when (route) {
    Routes.SOUNDBOARD -> "Mon soundboard"
    Routes.LIBRARY -> "Bibliothèque"
    Routes.SEARCH -> "Recherche"
    Routes.RECORD -> "Enregistrer"
    Routes.SETTINGS -> "Paramètres"
    Routes.DETAIL -> "Détail du son"
    Routes.EDIT -> "Éditer le son"
    else -> "SoundDeck"
}