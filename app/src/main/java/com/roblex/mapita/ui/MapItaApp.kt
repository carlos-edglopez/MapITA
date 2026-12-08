package com.roblex.mapita.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.roblex.mapita.ui.components.BottomNavBar
import com.roblex.mapita.ui.components.bottomNavItems
import com.roblex.mapita.ui.map.MapScreen
import com.roblex.mapita.ui.profile.ProfileScreen
import com.roblex.mapita.ui.schedule.ScheduleScreen
import com.roblex.mapita.util.Routes

@Composable
fun MapItaApp() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        bottomBar = {
            // Only show the bottom bar on top-level screens (not on Login, Splash, etc.)
            if (bottomNavItems.any { it.route == currentRoute }) {
                BottomNavBar(
                    currentRoute = currentRoute,
                    onItemClick = { route ->
                        navController.navigate(route) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.MAP,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(Routes.MAP) { MapScreen() }
            composable(Routes.SCHEDULE) { ScheduleScreen() }
            composable(Routes.PROFILE) { ProfileScreen() }
        }
    }
}
