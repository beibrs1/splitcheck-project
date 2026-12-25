package com.splitcheck.app.ui.navigation

import com.splitcheck.app.ui.theme.Strong
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.splitcheck.app.ui.theme.Canvas
import com.splitcheck.app.ui.theme.Lime
import com.splitcheck.app.ui.theme.Night
import com.splitcheck.app.ui.theme.Violet
import com.splitcheck.app.ui.theme.White
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.splitcheck.app.R
import com.splitcheck.app.ui.addexpense.AddExpenseScreen
import com.splitcheck.app.ui.friends.FriendsScreen
import com.splitcheck.app.ui.home.HomeScreen
import com.splitcheck.app.ui.summary.SummaryScreen
import kotlinx.serialization.Serializable

import androidx.navigation.toRoute

@Serializable data object HomeRoute
@Serializable data class AddExpenseRoute(val expenseId: Long? = null)
@Serializable data object FriendsRoute
@Serializable data object SummaryRoute

private data class TopLevelDestination(
    val route: Any,
    @param:StringRes val label: Int,
    val icon: ImageVector,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(HomeRoute, R.string.nav_home, Icons.Filled.Home),
    TopLevelDestination(FriendsRoute, R.string.nav_friends, Icons.Filled.Person),
    TopLevelDestination(SummaryRoute, R.string.nav_summary, Icons.AutoMirrored.Filled.List),
)

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showNavigation = destination?.hasRoute(AddExpenseRoute::class) != true
    val useRail = LocalConfiguration.current.screenWidthDp >= 600

    Row(Modifier.fillMaxSize().background(Canvas)) {
        if (showNavigation && useRail) {
            NavigationRail(containerColor = Strong, modifier = Modifier.statusBarsPadding().padding(10.dp).clip(RoundedCornerShape(28.dp))) {
                Spacer(Modifier.height(12.dp))
                topLevelDestinations.forEach { item ->
                    NavigationRailItem(
                        selected = destination.isOn(item),
                        onClick = { navController.openTopLevel(item.route) },
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(stringResource(item.label)) },
                        colors = NavigationRailItemDefaults.colors(
                            indicatorColor = Lime, selectedIconColor = Night, selectedTextColor = Lime,
                            unselectedIconColor = White.copy(alpha = 0.6f), unselectedTextColor = White.copy(alpha = 0.6f),
                        ),
                    )
                }
            }
        }
        Box(Modifier.weight(1f).fillMaxHeight()) {
            NavHost(
                navController = navController,
                startDestination = HomeRoute,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = if (showNavigation && !useRail) BottomBarSpace + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else 0.dp),
            ) {
                composable<HomeRoute> {
                    HomeScreen(
                        onAddExpense = { navController.navigate(AddExpenseRoute()) },
                        onEditExpense = { expenseId -> navController.navigate(AddExpenseRoute(expenseId = expenseId)) },
                    )
                }
                composable<AddExpenseRoute> { backStack ->
                    val route: AddExpenseRoute = backStack.toRoute()
                    AddExpenseScreen(expenseId = route.expenseId, onBack = { navController.popBackStack() })
                }
                composable<FriendsRoute> { FriendsScreen() }
                composable<SummaryRoute> { SummaryScreen() }
            }
            if (showNavigation && !useRail) {
                FloatingBar(
                    destination = destination,
                    onOpen = { navController.openTopLevel(it) },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}

private val BottomBarSpace = 96.dp

@Composable
private fun FloatingBar(destination: NavDestination?, onOpen: (Any) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 12.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .height(68.dp)
            .shadow(16.dp, RoundedCornerShape(34.dp), ambientColor = Violet, spotColor = Violet)
            .clip(RoundedCornerShape(34.dp))
            .background(Strong)
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        topLevelDestinations.forEach { item ->
            val selected = destination.isOn(item)
            val background by animateColorAsState(if (selected) Lime else Strong, label = "tab")
            val content by animateColorAsState(if (selected) Night else White.copy(alpha = 0.6f), label = "tabContent")
            Row(
                Modifier
                    .weight(if (selected) 1.6f else 1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(26.dp))
                    .background(background)
                    .selectable(selected = selected, role = Role.Tab, onClick = { onOpen(item.route) }),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(item.icon, contentDescription = if (selected) null else stringResource(item.label), tint = content)
                AnimatedVisibility(selected) {
                    Text(
                        stringResource(item.label),
                        color = content,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

private fun NavDestination?.isOn(item: TopLevelDestination): Boolean =
    this?.hierarchy?.any { it.hasRoute(item.route::class) } == true

private fun NavHostController.openTopLevel(route: Any) {
    navigate(route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
