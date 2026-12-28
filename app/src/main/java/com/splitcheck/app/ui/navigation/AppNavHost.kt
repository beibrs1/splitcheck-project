package com.splitcheck.app.ui.navigation

import com.splitcheck.app.ui.theme.HeroColor
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.annotation.DrawableRes
import com.splitcheck.app.ui.theme.OnAccent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.displayCutoutPadding
import com.splitcheck.app.ui.theme.Canvas
import com.splitcheck.app.ui.theme.Accent
import com.splitcheck.app.ui.theme.CardSurface
import com.splitcheck.app.ui.theme.InkSoft
import com.splitcheck.app.ui.theme.Line
import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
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
import com.splitcheck.app.ui.assistant.AssistantScreen
import com.splitcheck.app.ui.assistant.GuideScreen
import com.splitcheck.app.ui.summary.SummaryScreen
import kotlinx.serialization.Serializable

import androidx.navigation.toRoute

@Serializable data object HomeRoute
@Serializable data class AddExpenseRoute(val expenseId: Long? = null)
@Serializable data object FriendsRoute
@Serializable data object SummaryRoute
@Serializable data object AssistantRoute
@Serializable data object GuideRoute

private data class TopLevelDestination(
    val route: Any,
    @param:StringRes val label: Int,
    @param:DrawableRes val icon: Int,
)

private val topLevelDestinations = listOf(
    TopLevelDestination(HomeRoute, R.string.nav_home, R.drawable.ic_home),
    TopLevelDestination(FriendsRoute, R.string.nav_friends, R.drawable.ic_people),
    TopLevelDestination(SummaryRoute, R.string.nav_summary, R.drawable.ic_receipt),
)

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val showNavigation = destination == null || topLevelDestinations.any { destination.isOn(it) }
    val useRail = LocalConfiguration.current.screenWidthDp >= 600

    // Полоса статус-бара всегда в цвет шапки, поэтому экранам не нужно учитывать её самим.
    Column(Modifier.fillMaxSize().background(Canvas)) {
        Spacer(Modifier.fillMaxWidth().background(HeroColor).windowInsetsTopHeight(WindowInsets.statusBars))
        Row(Modifier.weight(1f).fillMaxWidth().consumeWindowInsets(WindowInsets.statusBars)) {
            if (showNavigation && useRail) {
                NavigationRail(containerColor = CardSurface, windowInsets = WindowInsets(0, 0, 0, 0), modifier = Modifier.displayCutoutPadding().statusBarsPadding().padding(10.dp).clip(RoundedCornerShape(28.dp))) {
                    AddButton(onClick = { navController.navigate(AddExpenseRoute()) }, modifier = Modifier.padding(vertical = 12.dp))
                    topLevelDestinations.forEach { item ->
                        NavigationRailItem(
                            selected = destination.isOn(item),
                            onClick = { navController.openTopLevel(item.route) },
                            icon = { Icon(painterResource(item.icon), contentDescription = null) },
                            label = { Text(stringResource(item.label)) },
                            colors = NavigationRailItemDefaults.colors(
                                indicatorColor = Accent, selectedIconColor = OnAccent, selectedTextColor = Accent,
                                unselectedIconColor = InkSoft, unselectedTextColor = InkSoft,
                            ),
                        )
                    }
                }
            }
            Column(Modifier.weight(1f).fillMaxHeight()) {
                NavHost(
                    navController = navController,
                    startDestination = HomeRoute,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                ) {
                    composable<HomeRoute> {
                        HomeScreen(
                            onAddExpense = { navController.navigate(AddExpenseRoute()) },
                            onEditExpense = { expenseId -> navController.navigate(AddExpenseRoute(expenseId = expenseId)) },
                            onOpenFriends = { navController.openTopLevel(FriendsRoute) },
                            onOpenSummary = { navController.openTopLevel(SummaryRoute) },
                            onOpenAssistant = { navController.navigate(AssistantRoute) },
                            onOpenGuide = { navController.navigate(GuideRoute) },
                        )
                    }
                    composable<AddExpenseRoute> { backStack ->
                        val route: AddExpenseRoute = backStack.toRoute()
                        AddExpenseScreen(expenseId = route.expenseId, onBack = { navController.popBackStack() })
                    }
                    composable<FriendsRoute> { FriendsScreen() }
                    composable<SummaryRoute> { SummaryScreen() }
                    composable<AssistantRoute> {
                        AssistantScreen(onBack = { navController.popBackStack() }, onOpenGuide = { navController.navigate(GuideRoute) })
                    }
                    composable<GuideRoute> { GuideScreen(onBack = { navController.popBackStack() }) }
                }
                if (showNavigation && !useRail) {
                    BottomBar(
                        destination = destination,
                        onOpen = { navController.openTopLevel(it) },
                        onAdd = { navController.navigate(AddExpenseRoute()) },
                    )
                }
            }
        }
    }
}

/** Подписи видны всегда, а «+» доступен с любой вкладки и не перекрывает список. */
@Composable
private fun BottomBar(destination: NavDestination?, onOpen: (Any) -> Unit, onAdd: () -> Unit) {
    Column(Modifier.fillMaxWidth().background(CardSurface)) {
        HorizontalDivider(color = Line)
        Row(
            Modifier.navigationBarsPadding().fillMaxWidth().height(72.dp).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            topLevelDestinations.forEach { item ->
                val selected = destination.isOn(item)
                val content by animateColorAsState(if (selected) Accent else InkSoft, label = "tab")
                Column(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(18.dp))
                        .selectable(selected = selected, role = Role.Tab, onClick = { onOpen(item.route) }),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.background(if (selected) Accent.copy(alpha = 0.12f) else Color.Transparent, CircleShape).padding(horizontal = 16.dp, vertical = 3.dp),
                    ) { Icon(painterResource(item.icon), contentDescription = null, tint = content) }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(item.label),
                        color = content,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { AddButton(onAdd) }
        }
    }
}

@Composable
private fun AddButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier.size(54.dp),
        shape = CircleShape,
        containerColor = Accent,
        contentColor = OnAccent,
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
    ) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.home_add_expense)) }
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
