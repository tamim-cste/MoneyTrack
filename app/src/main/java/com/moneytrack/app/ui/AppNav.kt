package com.moneytrack.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Category as CategoryIcon
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.moneytrack.app.AppContainer
import com.moneytrack.app.data.Kind
import com.moneytrack.app.ui.screens.*

object Routes {
    const val HOME = "home"
    const val HISTORY = "history"
    const val REPORTS = "reports"
    const val CATEGORIES = "categories"
    const val SETTINGS = "settings"
    const val FORM = "form?id={id}&kind={kind}"
    fun form(kind: String = Kind.EXPENSE, id: Long = -1) = "form?id=$id&kind=$kind"
}

private data class NavTab(val route: String, val label: String, val icon: ImageVector)

@Composable
fun AppNav(container: AppContainer) {
    val currency by container.settings.currencyFlow.collectAsStateWithLifecycle()
    val warn by container.settings.warnFlow.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route

    val tabs = listOf(
        NavTab(Routes.HOME, "Home", Icons.Filled.Home),
        NavTab(Routes.HISTORY, "History", Icons.Filled.Receipt),
        NavTab(Routes.REPORTS, "Reports", Icons.Filled.BarChart),
        NavTab(Routes.CATEGORIES, "Sources", Icons.Filled.CategoryIcon)
    )

    CompositionLocalProvider(LocalCurrency provides currency, LocalWarnPercent provides warn) {
        Scaffold(bottomBar = {
            if (tabs.any { it.route == route }) {
                NavigationBar {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = {
                                nav.navigate(t.route) {
                                    popUpTo(Routes.HOME) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(t.icon, t.label) },
                            label = { Text(t.label) }
                        )
                    }
                }
            }
        }) { pad ->
            NavHost(nav, startDestination = Routes.HOME, modifier = Modifier.padding(pad)) {
                composable(Routes.HOME) { HomeScreen(nav) }
                composable(Routes.HISTORY) { HistoryScreen(nav) }
                composable(Routes.REPORTS) { ReportsScreen() }
                composable(Routes.CATEGORIES) { CategoriesScreen() }
                composable(Routes.SETTINGS) { SettingsScreen(nav, container) }
                composable(
                    Routes.FORM,
                    arguments = listOf(
                        navArgument("id") { type = NavType.LongType; defaultValue = -1L },
                        navArgument("kind") { type = NavType.StringType; defaultValue = Kind.EXPENSE }
                    )
                ) { entry ->
                    TxnFormScreen(
                        nav,
                        entry.arguments?.getLong("id") ?: -1L,
                        entry.arguments?.getString("kind") ?: Kind.EXPENSE
                    )
                }
            }
        }
    }
}
