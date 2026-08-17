package com.victorenache.habito

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.victorenache.habito.ui.AchievementsRoute
import com.victorenache.habito.ui.AddHabitRoute
import com.victorenache.habito.ui.HabitDetailRoute
import com.victorenache.habito.ui.HomeRoute
import com.victorenache.habito.ui.SettingsRoute
import com.victorenache.habito.ui.StatsRoute
import com.victorenache.habito.ui.TopLevelDestination
import com.victorenache.habito.ui.addHabitScreen.AddHabitScreen
import com.victorenache.habito.ui.components.HabitoBottomBar
import com.victorenache.habito.ui.components.PlaceholderScreen
import com.victorenache.habito.ui.details.HabitDetailScreen
import com.victorenache.habito.ui.home.HomeScreen
import com.victorenache.habito.ui.theme.HabitoTheme

@Composable
fun App() {
    HabitoTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val navController = rememberNavController()
            val backStackEntry by navController.currentBackStackEntryAsState()

            // The bar only shows on top-level destinations.
            val currentDestination = when {
                backStackEntry?.destination?.hasRoute<HomeRoute>() == true ->
                    TopLevelDestination.TODAY
                backStackEntry?.destination?.hasRoute<StatsRoute>() == true ->
                    TopLevelDestination.STATS
                backStackEntry?.destination?.hasRoute<AchievementsRoute>() == true ->
                    TopLevelDestination.ACHIEVEMENTS
                backStackEntry?.destination?.hasRoute<SettingsRoute>() == true ->
                    TopLevelDestination.SETTINGS
                else -> null
            }

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (currentDestination != null) {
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
                    modifier = Modifier.padding(innerPadding)
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            onOpenHabitForm = { id -> navController.navigate(AddHabitRoute(id)) },
                            onOpenHabitDetail = { id -> navController.navigate(HabitDetailRoute(id)) }
                        )
                    }
                    composable<StatsRoute> { PlaceholderScreen("Stats") }
                    composable<AchievementsRoute> { PlaceholderScreen("Awards") }
                    composable<SettingsRoute> { PlaceholderScreen("Settings") }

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
    TopLevelDestination.STATS -> StatsRoute
    TopLevelDestination.ACHIEVEMENTS -> AchievementsRoute
    TopLevelDestination.SETTINGS -> SettingsRoute
}