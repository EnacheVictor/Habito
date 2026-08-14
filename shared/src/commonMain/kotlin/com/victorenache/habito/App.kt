package com.victorenache.habito

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.victorenache.habito.ui.AddHabitRoute
import com.victorenache.habito.ui.HabitDetailRoute
import com.victorenache.habito.ui.HomeRoute
import com.victorenache.habito.ui.addHabitScreen.AddHabitScreen
import com.victorenache.habito.ui.details.HabitDetailScreen
import com.victorenache.habito.ui.home.HomeScreen
import com.victorenache.habito.ui.theme.HabitoTheme

@Composable
fun App() {
    HabitoTheme  {
        Surface(modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            val navController = rememberNavController()

            NavHost(
                navController = navController,
                startDestination = HomeRoute
            ) {
                composable<HomeRoute> {
                    HomeScreen(
                        onOpenHabitForm = { id -> navController.navigate(AddHabitRoute(id)) },
                        onOpenHabitDetail = { id -> navController.navigate(HabitDetailRoute(id)) }
                    )
                }

                composable<AddHabitRoute> { backStackEntry ->
                    val route: AddHabitRoute = backStackEntry.toRoute()
                    AddHabitScreen(
                        habitId = route.habitId,
                        onDone = { navController.popBackStack() }
                    )
                }

                composable<HabitDetailRoute> { backStackEntry ->
                    val route: HabitDetailRoute = backStackEntry.toRoute()
                    HabitDetailScreen(
                        habitId = route.habitId,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}