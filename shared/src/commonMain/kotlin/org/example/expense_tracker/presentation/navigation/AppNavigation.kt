package org.example.expense_tracker.presentation.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import org.example.expense_tracker.presentation.screen.addedit.AddEditScreen
import org.example.expense_tracker.presentation.screen.budget.BudgetScreen
import org.example.expense_tracker.presentation.screen.categories.CategoriesScreen
import org.example.expense_tracker.presentation.screen.home.HomeScreen
import org.example.expense_tracker.presentation.screen.settings.SettingsScreen
import org.example.expense_tracker.presentation.screen.stats.StatsScreen
import org.example.expense_tracker.presentation.screen.transactions.TransactionsScreen

private val navConfig = SavedStateConfiguration { serializersModule = RouteSerializersModule }

private data class TabItem(val route: Route, val label: String, val icon: ImageVector)

private val Tabs = listOf(
    TabItem(Route.Home, "Home", Icons.Rounded.Home),
    TabItem(Route.Transactions, "History", Icons.AutoMirrored.Rounded.ReceiptLong),
    TabItem(Route.Stats, "Stats", Icons.Rounded.Insights),
    TabItem(Route.Settings, "Settings", Icons.Rounded.Settings),
)

/** Tab switches cross-fade; detail screens slide in from the right. */
private val tabTransition = NavDisplay.transitionSpec { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) } +
    NavDisplay.popTransitionSpec { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) }

/** Add/Edit opens and closes with a simple cross-fade. */
private val addEditTransition = NavDisplay.transitionSpec {
    fadeIn(tween(300)) togetherWith fadeOut(tween(300))
} + NavDisplay.popTransitionSpec {
    fadeIn(tween(300)) togetherWith fadeOut(tween(300))
} + NavDisplay.predictivePopTransitionSpec {
    fadeIn(tween(300)) togetherWith fadeOut(tween(300))
}

/** Switches tab keeping Home as the root, so Back from any tab returns to Home. */
private fun NavBackStack<NavKey>.selectTab(tab: Route) {
    if (lastOrNull() == tab) return
    while (size > 1) removeAt(lastIndex)
    if (tab != Route.Home) add(tab)
}

@Composable
fun AppNavigation() {
    val backStack = rememberNavBackStack(navConfig, Route.Home)
    val current = backStack.lastOrNull()
    val showBottomBar = current in TopLevelRoutes

    Column(Modifier.fillMaxSize()) {
        NavDisplay(
            backStack = backStack,
            modifier = Modifier.weight(1f),
            onBack = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) },
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            transitionSpec = {
                slideInHorizontally(tween(300)) { it } togetherWith slideOutHorizontally(tween(300)) { -it / 4 } + fadeOut(tween(300))
            },
            popTransitionSpec = {
                slideInHorizontally(tween(300)) { -it / 4 } + fadeIn(tween(300)) togetherWith slideOutHorizontally(tween(300)) { it }
            },
            predictivePopTransitionSpec = {
                slideInHorizontally(tween(300)) { -it / 4 } + fadeIn(tween(300)) togetherWith slideOutHorizontally(tween(300)) { it }
            },
            entryProvider = entryProvider {
                entry<Route.Home>(metadata = tabTransition) {
                    HomeScreen(
                        onAddTransaction = { backStack.add(Route.AddEdit()) },
                        onOpenTransaction = { id -> backStack.add(Route.AddEdit(id)) },
                        onSeeAll = { backStack.selectTab(Route.Transactions) },
                        onOpenBudget = { backStack.add(Route.Budget) },
                    )
                }
                entry<Route.Transactions>(metadata = tabTransition) {
                    TransactionsScreen(onOpenTransaction = { id -> backStack.add(Route.AddEdit(id)) })
                }
                entry<Route.Stats>(metadata = tabTransition) {
                    StatsScreen()
                }
                entry<Route.Settings>(metadata = tabTransition) {
                    SettingsScreen(
                        onOpenCategories = { backStack.add(Route.Categories) },
                        onOpenBudget = { backStack.add(Route.Budget) },
                    )
                }
                entry<Route.AddEdit>(metadata = addEditTransition) { key ->
                    AddEditScreen(
                        transactionId = key.transactionId,
                        onBack = { backStack.remove(key) },
                        onManageCategories = { backStack.add(Route.Categories) },
                    )
                }
                entry<Route.Categories> {
                    CategoriesScreen(onBack = { backStack.remove(Route.Categories) })
                }
                entry<Route.Budget> {
                    BudgetScreen(onBack = { backStack.remove(Route.Budget) })
                }
            },
        )

        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically { it },
            exit = slideOutVertically { it },
        ) {
            NavigationBar(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp,
            ) {
                Tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = current == tab.route,
                        onClick = { backStack.selectTab(tab.route) },
                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                        label = { Text(tab.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                }
            }
        }
    }
}
