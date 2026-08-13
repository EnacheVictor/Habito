package com.victorenache.habito

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.victorenache.habito.ui.AddHabitRoute
import com.victorenache.habito.ui.HomeRoute
import com.victorenache.habito.ui.addHabitScreen.AddHabitScreen
import com.victorenache.habito.ui.home.HomeScreen
import com.victorenache.habito.ui.theme.HabitoTheme

@Composable
fun App() {
    HabitoTheme  {
        Surface(modifier = Modifier.fillMaxSize()) {
            val navController = rememberNavController()

            NavHost(
                navController = navController,
                startDestination = HomeRoute
            ) {
                composable<HomeRoute> {
                    HomeScreen(
                        onAddHabit = { navController.navigate(AddHabitRoute) }
                    )
                }

                composable<AddHabitRoute> {
                    AddHabitScreen(
                        onDone = { navController.popBackStack() }
                    )
                }
            }
        }
    }
}