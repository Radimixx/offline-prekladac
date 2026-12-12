package cz.offline.prekladac.ui.navigation

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cz.offline.prekladac.R
import cz.offline.prekladac.ui.history.HistoryScreen
import cz.offline.prekladac.ui.history.HistoryViewModel
import cz.offline.prekladac.ui.models.ModelsScreen
import cz.offline.prekladac.ui.models.ModelsViewModel
import cz.offline.prekladac.ui.translator.TranslatorScreen
import cz.offline.prekladac.ui.translator.TranslatorViewModel

private enum class TopLevelDestination(
    val route: String,
    @StringRes val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TRANSLATOR("translator", R.string.nav_translator, Icons.Filled.Translate, Icons.Outlined.Translate),
    HISTORY("history", R.string.nav_history, Icons.Filled.History, Icons.Outlined.History),
    MODELS("models", R.string.nav_models, Icons.Filled.CloudDownload, Icons.Outlined.CloudDownload)
}

private fun NavHostController.navigateToTopLevel(route: String) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Hlavní navigace se spodní lištou. ViewModely jsou vázané na Activity,
 * takže stav překladače přežije přepínání záložek.
 */
@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    val translatorViewModel: TranslatorViewModel = viewModel(factory = TranslatorViewModel.Factory)
    val historyViewModel: HistoryViewModel = viewModel(factory = HistoryViewModel.Factory)
    val modelsViewModel: ModelsViewModel = viewModel(factory = ModelsViewModel.Factory)

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            NavigationBar {
                TopLevelDestination.entries.forEach { destination ->
                    val selected = currentRoute == destination.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = { navController.navigateToTopLevel(destination.route) },
                        icon = {
                            Icon(
                                imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                contentDescription = null
                            )
                        },
                        label = { Text(stringResource(destination.labelRes)) }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = TopLevelDestination.TRANSLATOR.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(TopLevelDestination.TRANSLATOR.route) {
                TranslatorScreen(viewModel = translatorViewModel)
            }
            composable(TopLevelDestination.HISTORY.route) {
                HistoryScreen(
                    viewModel = historyViewModel,
                    onOpenEntry = { entry ->
                        translatorViewModel.loadFromHistory(entry)
                        navController.navigateToTopLevel(TopLevelDestination.TRANSLATOR.route)
                    }
                )
            }
            composable(TopLevelDestination.MODELS.route) {
                ModelsScreen(viewModel = modelsViewModel)
            }
        }
    }
}
