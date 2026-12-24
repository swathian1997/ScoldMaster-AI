package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.model.ComedyMode
import com.example.ui.components.RoastCardStudioSheet
import com.example.ui.screens.ChatHistoryScreen
import com.example.ui.screens.HallOfBurnsScreen
import com.example.ui.screens.RoastChatScreen
import com.example.ui.viewmodel.ScoldMasterViewModel

object Routes {
    const val CHAT = "roast_chat"
    const val HISTORY = "chat_history"
    const val FAVORITES = "hall_of_burns"
}

private data class NavDestinationItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val NAV_ITEMS = listOf(
    NavDestinationItem(
        route = Routes.CHAT,
        label = "Roast Chat",
        selectedIcon = Icons.Filled.Forum,
        unselectedIcon = Icons.Outlined.Forum
    ),
    NavDestinationItem(
        route = Routes.HISTORY,
        label = "Archives",
        selectedIcon = Icons.Filled.History,
        unselectedIcon = Icons.Outlined.History
    ),
    NavDestinationItem(
        route = Routes.FAVORITES,
        label = "Hall of Burns",
        selectedIcon = Icons.Filled.Star,
        unselectedIcon = Icons.Outlined.StarBorder
    )
)

@Composable
fun ScoldMasterApp(
    viewModel: ScoldMasterViewModel = viewModel()
) {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val activeSessionId by viewModel.activeSessionId.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val aiTurnState by viewModel.aiTurnState.collectAsStateWithLifecycle()
    val roastCardPreview by viewModel.roastCardPreview.collectAsStateWithLifecycle()

    val activeMode = ComedyMode.fromName(activeSession?.activeModeName)

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimary,
                                    indicatorColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("nav_${item.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        NAV_ITEMS.forEach { item ->
                            val selected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                modifier = Modifier.testTag("rail_${item.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.CHAT,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.CHAT) {
                        RoastChatScreen(
                            messages = messages,
                            activeMode = activeMode,
                            aiTurnState = aiTurnState,
                            onSendMessage = viewModel::sendUserInput,
                            onSelectMode = viewModel::setComedyMode,
                            onStartNewChat = { viewModel.startNewSession(activeMode) },
                            onToggleBookmark = viewModel::toggleBookmark,
                            onShareCard = viewModel::openRoastCardForMessage,
                            onRetryError = viewModel::retryFailedPrompt,
                            onDismissError = viewModel::dismissError
                        )
                    }

                    composable(Routes.HISTORY) {
                        ChatHistoryScreen(
                            sessions = sessions,
                            activeSessionId = activeSessionId,
                            onSelectSession = { sessionId ->
                                viewModel.selectSession(sessionId)
                                navigateToTab(Routes.CHAT)
                            },
                            onCreateSession = {
                                viewModel.startNewSession(ComedyMode.AUTO)
                                navigateToTab(Routes.CHAT)
                            },
                            onDeleteSession = viewModel::deleteSession
                        )
                    }

                    composable(Routes.FAVORITES) {
                        HallOfBurnsScreen(
                            favorites = favorites,
                            onShareCard = viewModel::openRoastCardForFavorite,
                            onRemoveFavorite = viewModel::removeFavorite
                        )
                    }
                }
            }
        }
    }

    roastCardPreview?.let { preview ->
        RoastCardStudioSheet(
            previewData = preview,
            onDismiss = viewModel::dismissRoastCardPreview
        )
    }
}
