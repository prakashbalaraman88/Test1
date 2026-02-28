package com.dezignpool.crm.presentation.navigation

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.*
import androidx.navigation.*
import androidx.navigation.compose.*
import com.dezignpool.crm.presentation.screens.analytics.AnalyticsScreen
import com.dezignpool.crm.presentation.screens.dashboard.DashboardScreen
import com.dezignpool.crm.presentation.screens.followups.FollowUpsScreen
import com.dezignpool.crm.presentation.screens.kanban.KanbanScreen
import com.dezignpool.crm.presentation.screens.leads.LeadDetailScreen
import com.dezignpool.crm.presentation.screens.leads.LeadsListScreen
import com.dezignpool.crm.presentation.screens.onboarding.OnboardingScreen
import com.dezignpool.crm.presentation.screens.settings.SettingsScreen
import com.dezignpool.crm.presentation.screens.templates.TemplatesScreen
import com.dezignpool.crm.data.preferences.PreferencesRepository
import com.dezignpool.crm.presentation.theme.*
import androidx.hilt.navigation.compose.hiltViewModel
import com.dezignpool.crm.presentation.screens.dashboard.DashboardViewModel

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")
    object Dashboard : Screen("dashboard")
    object Leads : Screen("leads")
    object Kanban : Screen("kanban")
    object Templates : Screen("templates")
    object Analytics : Screen("analytics")
    object FollowUps : Screen("follow_ups")
    object Settings : Screen("settings")
    object LeadDetail : Screen("lead_detail/{leadId}") {
        fun createRoute(leadId: String) = "lead_detail/$leadId"
    }
}

data class NavItem(
    val screen: Screen,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

val bottomNavItems = listOf(
    NavItem(Screen.Dashboard, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    NavItem(Screen.Leads, "Leads", Icons.Filled.People, Icons.Outlined.People),
    NavItem(Screen.Kanban, "Pipeline", Icons.Filled.ViewKanban, Icons.Outlined.ViewKanban),
    NavItem(Screen.Templates, "Templates", Icons.Filled.Message, Icons.Outlined.Message),
    NavItem(Screen.Analytics, "Analytics", Icons.Filled.BarChart, Icons.Outlined.BarChart)
)

@Composable
fun DezignPoolNavGraph(
    preferencesRepository: PreferencesRepository,
    startOnboarding: Boolean = false
) {
    val navController = rememberNavController()
    val currentBackStack by navController.currentBackStackEntryAsState()
    val currentDestination = currentBackStack?.destination

    val showBottomBar = bottomNavItems.any {
        currentDestination?.route == it.screen.route
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavHost(
            navController = navController,
            startDestination = if (startOnboarding) Screen.Onboarding.route else Screen.Dashboard.route,
            enterTransition = {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f)
                ) + fadeIn(animationSpec = tween(200))
            },
            exitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { -it / 3 },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f)
                ) + fadeOut(animationSpec = tween(200))
            },
            popEnterTransition = {
                slideInHorizontally(
                    initialOffsetX = { -it / 3 },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f)
                ) + fadeIn(animationSpec = tween(200))
            },
            popExitTransition = {
                slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f)
                ) + fadeOut(animationSpec = tween(200))
            }
        ) {
            composable(
                route = Screen.Onboarding.route,
                enterTransition = { fadeIn(tween(400)) },
                exitTransition = { fadeOut(tween(400)) }
            ) {
                OnboardingScreen(
                    onComplete = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    },
                    preferencesRepository = preferencesRepository
                )
            }
            composable(Screen.Dashboard.route) {
                DashboardScreen(
                    onLeadClick = { leadId ->
                        navController.navigate(Screen.LeadDetail.createRoute(leadId))
                    },
                    onViewAllLeads = { navController.navigate(Screen.Leads.route) },
                    onAddLead = { navController.navigate(Screen.Leads.route) },
                    onFollowUpsClick = { navController.navigate(Screen.FollowUps.route) },
                    onSettingsClick = { navController.navigate(Screen.Settings.route) }
                )
            }
            composable(Screen.Leads.route) {
                LeadsListScreen(
                    onLeadClick = { leadId ->
                        navController.navigate(Screen.LeadDetail.createRoute(leadId))
                    },
                    onAddLead = {}
                )
            }
            composable(Screen.Kanban.route) {
                KanbanScreen(
                    onLeadClick = { leadId ->
                        navController.navigate(Screen.LeadDetail.createRoute(leadId))
                    }
                )
            }
            composable(Screen.Templates.route) { TemplatesScreen() }
            composable(Screen.Analytics.route) { AnalyticsScreen() }
            composable(Screen.FollowUps.route) {
                FollowUpsScreen(
                    onLeadClick = { leadId ->
                        navController.navigate(Screen.LeadDetail.createRoute(leadId))
                    },
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(onBack = { navController.popBackStack() })
            }
            composable(
                route = Screen.LeadDetail.route,
                arguments = listOf(navArgument("leadId") { type = NavType.StringType })
            ) { backStackEntry ->
                val leadId = backStackEntry.arguments?.getString("leadId") ?: ""
                LeadDetailScreen(
                    leadId = leadId,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        // Bottom navigation bar
        AnimatedVisibility(
            visible = showBottomBar,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            DezignPoolBottomBar(
                navController = navController,
                currentDestination = currentDestination
            )
        }
    }
}

@Composable
fun DezignPoolBottomBar(
    navController: NavController,
    currentDestination: NavDestination?
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(BgCard, BgSecondary)
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            PurpleAccent.copy(alpha = 0.3f),
                            TealAccent.copy(alpha = 0.1f)
                        )
                    ),
                    shape = RoundedCornerShape(28.dp)
                )
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            bottomNavItems.forEach { item ->
                val selected = currentDestination?.route == item.screen.route
                BottomNavItem(
                    item = item,
                    selected = selected,
                    onClick = {
                        if (!selected) {
                            navController.navigate(item.screen.route) {
                                popUpTo(navController.graph.startDestinationId) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    item: NavItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                if (selected) PurpleAccent.copy(alpha = 0.15f) else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = selected,
            transitionSpec = {
                fadeIn(tween(200)) togetherWith fadeOut(tween(200))
            },
            label = "nav_item_${item.label}"
        ) { isSelected ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                    contentDescription = item.label,
                    tint = if (isSelected) PurpleAccent else TextTertiary,
                    modifier = Modifier.size(22.dp)
                )
                AnimatedVisibility(visible = isSelected) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = PurpleAccent
                    )
                }
            }
        }
    }
}
