package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AirplanemodeActive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.SatelliteAlt
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.components.AasmanLogoMark
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FlightsScreen
import com.example.ui.screens.NotificationsDialog
import com.example.ui.screens.ObjectDetailBottomSheet
import com.example.ui.screens.OnboardingFlowScreen
import com.example.ui.screens.SatellitesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeatherScreen
import com.example.ui.theme.Aasman360Theme
import com.example.ui.viewmodel.MainViewModel

object Routes {
    const val HOME = "home"
    const val EXPLORE = "explore"
    const val SATELLITES = "satellites"
    const val FLIGHTS = "flights"
    const val WEATHER = "weather"
    const val AI = "ai"
    const val SETTINGS = "settings"
}

private data class NavTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val PrimaryTabs = listOf(
    NavTab(Routes.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home),
    NavTab(Routes.EXPLORE, "Explore", Icons.Rounded.Explore, Icons.Outlined.Explore),
    NavTab(Routes.SATELLITES, "Satellites", Icons.Rounded.SatelliteAlt, Icons.Outlined.SatelliteAlt),
    NavTab(Routes.FLIGHTS, "Flights", Icons.Rounded.AirplanemodeActive, Icons.Outlined.AirplanemodeActive),
    NavTab(Routes.WEATHER, "Weather", Icons.Rounded.WbCloudy, Icons.Outlined.WbCloudy),
    NavTab(Routes.AI, "AI", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as AasmanApp).container
        setContent {
            val viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(appContainer))
            val settings by viewModel.settings.collectAsStateWithLifecycle()

            Aasman360Theme(themeMode = settings.themeMode) {
                if (!settings.onboardingCompleted) {
                    OnboardingFlowScreen(viewModel = viewModel)
                } else {
                    AasmanMainShell(viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
fun AasmanMainShell(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: Routes.HOME

    var exploreInitialMode by remember { mutableIntStateOf(0) }
    var satellitesInitialIss by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    val selectedDetail by viewModel.selectedDetail.collectAsStateWithLifecycle()

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val isSettingsRoute = currentRoute == Routes.SETTINGS

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useNavRail && !isSettingsRoute) {
                    NavigationBar {
                        PrimaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab.route == Routes.EXPLORE) exploreInitialMode = 0
                                    if (tab.route == Routes.SATELLITES) satellitesInitialIss = false
                                    navigateToTab(tab.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.route}")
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
            ) {
                if (useNavRail && !isSettingsRoute) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        header = {
                            AasmanLogoMark(size = 32.dp, modifier = Modifier.padding(vertical = 8.dp))
                        }
                    ) {
                        PrimaryTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab.route == Routes.EXPLORE) exploreInitialMode = 0
                                    if (tab.route == Routes.SATELLITES) satellitesInitialIss = false
                                    navigateToTab(tab.route)
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, fontSize = 11.sp) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            DashboardScreen(
                                viewModel = viewModel,
                                onOpenExploreSky = {
                                    exploreInitialMode = 0
                                    navigateToTab(Routes.EXPLORE)
                                },
                                onOpenEarthMap = {
                                    exploreInitialMode = 1
                                    navigateToTab(Routes.EXPLORE)
                                },
                                onOpenSatellites = {
                                    satellitesInitialIss = false
                                    navigateToTab(Routes.SATELLITES)
                                },
                                onOpenIssTracker = {
                                    satellitesInitialIss = true
                                    navigateToTab(Routes.SATELLITES)
                                },
                                onOpenFlights = { navigateToTab(Routes.FLIGHTS) },
                                onOpenWeather = { navigateToTab(Routes.WEATHER) },
                                onOpenAi = { navigateToTab(Routes.AI) },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                                onOpenNotifications = { showNotifications = true }
                            )
                        }
                        composable(Routes.EXPLORE) {
                            ExploreScreen(
                                viewModel = viewModel,
                                initialSubMode = exploreInitialMode
                            )
                        }
                        composable(Routes.SATELLITES) {
                            SatellitesScreen(
                                viewModel = viewModel,
                                initialFocusIss = satellitesInitialIss
                            )
                        }
                        composable(Routes.FLIGHTS) {
                            FlightsScreen(viewModel = viewModel)
                        }
                        composable(Routes.WEATHER) {
                            WeatherScreen(viewModel = viewModel)
                        }
                        composable(Routes.AI) {
                            AiAssistantScreen(
                                viewModel = viewModel,
                                onOpenSettingsForToken = { navController.navigate(Routes.SETTINGS) }
                            )
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    selectedDetail?.let { detail ->
        ObjectDetailBottomSheet(
            detail = detail,
            viewModel = viewModel,
            onDismiss = { viewModel.closeDetail() },
            onAskAi = { navigateToTab(Routes.AI) }
        )
    }

    if (showNotifications) {
        NotificationsDialog(
            viewModel = viewModel,
            onDismiss = { showNotifications = false }
        )
    }
}
