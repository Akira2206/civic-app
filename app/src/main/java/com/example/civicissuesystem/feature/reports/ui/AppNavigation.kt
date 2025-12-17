package com.example.civicissuesystem.feature.reports.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.civicissuesystem.data.SocketManager
import com.example.civicissuesystem.feature.auth.ui.AccountScreen
import com.example.civicissuesystem.feature.auth.ui.AuthScreen
import com.example.civicissuesystem.feature.settings.ui.SettingsScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    // --- ADDED: Check login state to determine the start route ---
    // This runs once when navigation is first composed.
    // By this time, MainApplication has run and SocketManager.init() has
    // already populated the user from SharedPreferences if they exist.
    val isLoggedIn = remember { SocketManager.getAuthUser() != null }
    val startRoute = if (isLoggedIn) "logged_in_flow" else "auth_flow"
    // --- END OF ADDED LOGIC ---

    // --- MODIFIED: Use the dynamic startRoute ---
    NavHost(navController = navController, startDestination = startRoute) {
        composable("auth_flow") {
            AuthScreen(navController = navController)
        }
        composable("logged_in_flow") {
            MyReportsScreen(navController = navController)
        }
        composable("create_report") {
            CreateReportScreen(navController = navController)
        }
        composable("account") {
            AccountScreen(navController = navController)
        }
        composable("settings") {
            SettingsScreen(navController = navController)
        }
    }
}