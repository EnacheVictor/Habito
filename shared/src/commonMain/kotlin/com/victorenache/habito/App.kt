package com.victorenache.habito

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.victorenache.habito.ui.AddHabitRoute
import com.victorenache.habito.ui.CoachRoute
import com.victorenache.habito.ui.DeepLink
import com.victorenache.habito.ui.HabitDetailRoute
import com.victorenache.habito.ui.HomeRoute
import com.victorenache.habito.ui.SettingsRoute
import com.victorenache.habito.ui.StatsRoute
import com.victorenache.habito.ui.TopLevelDestination
import com.victorenache.habito.ui.addHabitScreen.AddHabitScreen
import com.victorenache.habito.ui.coach.CoachScreen
import com.victorenache.habito.ui.components.HabitoBottomBar
import com.victorenache.habito.ui.components.PlaceholderScreen
import com.victorenache.habito.ui.details.HabitDetailScreen
import com.victorenache.habito.ui.home.HomeScreen
import com.victorenache.habito.ui.settings.SettingsScreen
import com.victorenache.habito.ui.theme.HabitoTheme

/**
 * [deepLink] opens a specific screen (e.g. from a notification);
 * [onDeepLinkHandled] is called once it has been handled.
 */
@Composable
fun App(
    deepLink: DeepLink? = null,
    onDeepLinkHandled: () -> Unit = {}
) {
    HabitoTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()

            LaunchedEffect(deepLink) {
                when (deepLink) {
                    null -> return@LaunchedEffect
                    DeepLink.Today -> navController.navigate(HomeRoute) {
                        // Back to the Today tab, dropping anything pushed on top.
                        popUpTo(HomeRoute) { inclusive = true }
                        launchSingleTop = true
                    }
                    is DeepLink.Habit -> navController.navigate(HabitDetailRoute(deepLink.habitId)) {
                        launchSingleTop = true
                    }
                }
                onDeepLinkHandled()
            }

            // The bar only shows on top-level destinations.
            val currentDestination = when {
                backStackEntry?.destination?.hasRoute<HomeRoute>() == true ->
                    TopLevelDestination.TODAY
                backStackEntry?.destination?.hasRoute<CoachRoute>() == true ->
                    TopLevelDestination.COACH
                backStackEntry?.destination?.hasRoute<StatsRoute>() == true ->
                    TopLevelDestination.STATS
                else -> null
            }

            // Hide the bar while the keyboard is up so inputs sit directly on it.
            val isKeyboardOpen = WindowInsets.ime.getBottom(LocalDensity.current) > 0

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (currentDestination != null && !isKeyboardOpen) {
                        HabitoBottomBar(
                            current = currentDestination,
                            onSelect = { destination ->
                                navController.navigate(routeFor(destination)) {
                                    // Keep a single copy of each tab on the stack.
                                    popUpTo(HomeRoute) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                },
                contentWindowInsets = WindowInsets(0)
            ) { innerPadding ->
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    // The bar's height (navigation bar included) is padded here once.
                    // Consuming it means screens' imePadding()/safeDrawing only add
                    // what the bar doesn't already cover, so nothing is counted twice.
                    modifier = Modifier
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            onOpenHabitForm = { id -> navController.navigate(AddHabitRoute(id)) },
                            onOpenHabitDetail = { id -> navController.navigate(HabitDetailRoute(id)) },
                            onOpenSettings = { navController.navigate(SettingsRoute) }
                        )
                    }
                    composable<CoachRoute> { CoachScreen() }
                    composable<StatsRoute> { PlaceholderScreen("Stats") }
                    composable<SettingsRoute> {
                        SettingsScreen(
                            onBack = { navController.popBackStack() },
                            onDataDeleted = {
                                navController.navigate(HomeRoute) {
                                    popUpTo(HomeRoute) { inclusive = true }
                                }
                            }
                        )
                    }

                    composable<AddHabitRoute> { entry ->
                        val route: AddHabitRoute = entry.toRoute()
                        AddHabitScreen(
                            habitId = route.habitId,
                            onDone = { navController.popBackStack() }
                        )
                    }
                    composable<HabitDetailRoute> { entry ->
                        val route: HabitDetailRoute = entry.toRoute()
                        HabitDetailScreen(
                            habitId = route.habitId,
                            onBack = { navController.popBackStack() }
                        )
                    }
                }
            }
        }
    }
}

private fun routeFor(destination: TopLevelDestination): Any = when (destination) {
    TopLevelDestination.TODAY -> HomeRoute
    TopLevelDestination.COACH -> CoachRoute
    TopLevelDestination.STATS -> StatsRoute
}