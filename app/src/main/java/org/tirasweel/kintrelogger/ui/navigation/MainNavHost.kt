package org.tirasweel.kintrelogger.ui.navigation

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import org.tirasweel.kintrelogger.ui.daily.DailyWorkoutScreen
import org.tirasweel.kintrelogger.ui.daily.DailyWorkoutViewModel
import org.tirasweel.kintrelogger.ui.exercise.ExerciseListScreen
import org.tirasweel.kintrelogger.ui.exercise.ExerciseViewModel

@Composable
fun MainNavHost(
    dailyWorkoutViewModel: DailyWorkoutViewModel,
    exerciseViewModel: ExerciseViewModel,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val screens = listOf(Screen.Daily, Screen.Exercises)

    Scaffold(
        bottomBar = {
            NavigationBar {
                screens.forEach { screen ->
                    val isSelected = currentDestination?.route == screen.route
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            if (!isSelected) {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        },
                        icon = {
                            Icon(imageVector = screen.icon, contentDescription = screen.label)
                        },
                        label = {
                            Text(screen.label)
                        }
                    )
                }
            }
        },
        modifier = modifier
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Daily.route,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable(Screen.Daily.route) {
                DailyWorkoutScreen(viewModel = dailyWorkoutViewModel)
            }
            composable(Screen.Exercises.route) {
                ExerciseListScreen(viewModel = exerciseViewModel)
            }
        }
    }
}
