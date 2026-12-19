package com.pulsebrief

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Newspaper
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.pulsebrief.data.repository.PulseBriefRepository
import com.pulsebrief.domain.model.AppSettings
import com.pulsebrief.ui.components.FloatingNavItem
import com.pulsebrief.ui.components.LocalHazeState
import com.pulsebrief.ui.components.M3eFloatingNavBar
import com.pulsebrief.ui.library.LibraryScreen
import com.pulsebrief.ui.reader.ReaderScreen
import com.pulsebrief.ui.settings.SettingsScreen
import com.pulsebrief.ui.theme.PulseBriefTheme
import com.pulsebrief.ui.today.TodayScreen
import dev.chrisbanes.haze.HazeState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = (application as PulseBriefApp).container.repository
        setContent {
            val settings by repository.settingsFlow.collectAsState(initial = AppSettings())
            PulseBriefTheme(
                themeMode = settings.themeMode,
                useDynamicColor = settings.useDynamicColor,
                accentPalette = settings.accentPalette,
                expressiveMotion = settings.expressiveMotion
            ) {
                PulseBriefRoot(repository = repository, settings = settings)
            }
        }
    }
}

private object Routes {
    const val TODAY = "today"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
    const val READER = "reader/{articleId}"
    fun reader(articleId: String) = "reader/$articleId"
}

@Composable
private fun PulseBriefRoot(
    repository: PulseBriefRepository,
    settings: AppSettings
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.TODAY
    val sharedHazeState = remember { HazeState() }

    var selectedDateKey by rememberSaveable { mutableStateOf(repository.todayDateKey()) }

    val navItems = remember {
        listOf(
            FloatingNavItem(Routes.TODAY, "今日", Icons.Outlined.Newspaper, Icons.Rounded.Newspaper),
            FloatingNavItem(Routes.LIBRARY, "归档", Icons.Outlined.Bookmarks, Icons.Rounded.Bookmarks),
            FloatingNavItem(Routes.SETTINGS, "设置", Icons.Outlined.Settings, Icons.Rounded.Settings)
        )
    }
    val showBottomBar = currentRoute in listOf(Routes.TODAY, Routes.LIBRARY, Routes.SETTINGS)

    CompositionLocalProvider(LocalHazeState provides sharedHazeState) {
        Box(modifier = Modifier.fillMaxSize()) {
            NavHost(
                navController = navController,
                startDestination = Routes.TODAY,
                modifier = Modifier.fillMaxSize()
            ) {
                composable(Routes.TODAY) {
                    TodayScreen(
                        repository = repository,
                        selectedDateKey = selectedDateKey,
                        onSelectDateKey = { selectedDateKey = it },
                        onOpenArticle = { id -> navController.navigate(Routes.reader(id)) }
                    )
                }
                composable(Routes.LIBRARY) {
                    LibraryScreen(
                        repository = repository,
                        onOpenArticle = { id -> navController.navigate(Routes.reader(id)) },
                        onOpenBriefDate = { dateKey ->
                            selectedDateKey = dateKey
                            navController.navigate(Routes.TODAY) {
                                popUpTo(Routes.TODAY) { inclusive = true }
                            }
                        }
                    )
                }
                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        repository = repository,
                        settings = settings
                    )
                }
                composable(
                    route = Routes.READER,
                    arguments = listOf(navArgument("articleId") { type = NavType.StringType })
                ) { entry ->
                    val articleId = entry.arguments?.getString("articleId").orEmpty()
                    ReaderScreen(
                        articleId = articleId,
                        repository = repository,
                        settings = settings,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            if (showBottomBar) {
                M3eFloatingNavBar(
                    items = navItems,
                    selectedRoute = currentRoute,
                    onSelect = { route ->
                        if (route != currentRoute) {
                            navController.navigate(route) {
                                popUpTo(Routes.TODAY) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}
