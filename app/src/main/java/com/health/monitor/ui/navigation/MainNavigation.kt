package com.health.monitor.ui.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.health.monitor.HealthApp
import com.health.monitor.ui.screens.analysis.AnalysisScreen
import com.health.monitor.ui.screens.community.CommunityScreen
import com.health.monitor.ui.screens.dashboard.DashboardScreen
import com.health.monitor.ui.screens.login.LoginScreen
import com.health.monitor.ui.screens.metrics.MetricsScreen
import com.health.monitor.ui.screens.period.PeriodScreen
import com.health.monitor.ui.screens.pregnancy.appointments.AppointmentScreen
import com.health.monitor.ui.screens.pregnancy.contractions.ContractionScreen
import com.health.monitor.ui.screens.pregnancy.hub.PregnancyHubScreen
import com.health.monitor.ui.screens.pregnancy.kicks.KickCountScreen
import com.health.monitor.ui.screens.pregnancy.start.PregnancyStartScreen
import com.health.monitor.ui.screens.pregnancy.symptoms.PregnancySymptomsScreen
import com.health.monitor.ui.screens.settings.SettingsScreen

data class BottomNavItem(val route: String, val label: String, val icon: ImageVector)

val bottomNavItems = listOf(
    BottomNavItem(NavRoutes.DASHBOARD, "首页", Icons.Default.Home),
    BottomNavItem(NavRoutes.PERIOD, "经期", Icons.Default.CalendarMonth),
    BottomNavItem(NavRoutes.METRICS, "指标", Icons.Default.MonitorHeart),
    BottomNavItem(NavRoutes.PREGNANCY, "孕期", Icons.Default.BabyChangingStation),
    BottomNavItem(NavRoutes.ANALYSIS, "更多", Icons.Default.MoreHoriz)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainNavigation(app: HealthApp, userId: Long) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val showBottomBar = currentDestination?.route in bottomNavItems.map { it.route }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    bottomNavItems.forEach { item ->
                        val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                        NavigationBarItem(
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label, style = MaterialTheme.typography.labelSmall) },
                            selected = selected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer
                            )
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = NavRoutes.DASHBOARD,
            modifier = Modifier.padding(paddingValues)
        ) {
            composable(NavRoutes.DASHBOARD) { DashboardScreen(app, userId, navController) }
            composable(NavRoutes.PERIOD) { PeriodScreen(app, userId) }
            composable(NavRoutes.METRICS) { MetricsScreen(app, userId) }
            composable(NavRoutes.PREGNANCY) { PregnancyHubScreen(app, userId, navController) }
            composable(NavRoutes.PREGNANCY_START) { PregnancyStartScreen(app, userId, navController) }
            composable(NavRoutes.KICKS) { KickCountScreen(app, userId) }
            composable(NavRoutes.CONTRACTIONS) { ContractionScreen(app, userId) }
            composable(NavRoutes.PREGNANCY_SYMPTOMS) { PregnancySymptomsScreen(app, userId) }
            composable(NavRoutes.APPOINTMENTS) { AppointmentScreen(app, userId) }
            composable(NavRoutes.ANALYSIS) { AnalysisScreen(app, userId) }
            composable(NavRoutes.COMMUNITY) { CommunityScreen(app, userId) }
            composable(NavRoutes.SETTINGS) { SettingsScreen(app, userId, onLogout = {
                navController.navigate(NavRoutes.LOGIN) { popUpTo(0) { inclusive = true } }
            })}
        }
    }
}

@Composable
fun AppNavigation(app: HealthApp) {
    val navController = rememberNavController()
    val prefs = app.getSharedPreferences("health_prefs", 0)
    var isLoggedIn by remember { mutableStateOf(prefs.getLong("user_id", -1L) > 0) }
    var currentUserId by remember { mutableStateOf(prefs.getLong("user_id", -1L)) }

    NavHost(
        navController = navController,
        startDestination = if (isLoggedIn) NavRoutes.MAIN else NavRoutes.LOGIN
    ) {
        composable(NavRoutes.LOGIN) {
            LoginScreen(app) { userId ->
                prefs.edit().putLong("user_id", userId).apply()
                currentUserId = userId
                isLoggedIn = true
                navController.navigate(NavRoutes.MAIN) { popUpTo(0) { inclusive = true } }
            }
        }
        composable(NavRoutes.MAIN) {
            if (isLoggedIn && currentUserId > 0) {
                MainNavigation(app, currentUserId)
            }
        }
    }
}
