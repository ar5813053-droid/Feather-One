package com.feathertech.featherone

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.feathertech.featherone.data.SettingsRepository
import com.feathertech.featherone.data.ThemeMode
import com.feathertech.featherone.ui.home.HomeScreen
import com.feathertech.featherone.ui.navigation.Screen
import com.feathertech.featherone.ui.navigation.bottomNavItems
import com.feathertech.featherone.ui.settings.AboutScreen
import com.feathertech.featherone.ui.settings.SettingsScreen
import com.feathertech.featherone.ui.terminal.TerminalScreen
import com.feathertech.featherone.ui.theme.FeatherOneTheme
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import com.feathertech.featherone.ui.tools.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsRepo = SettingsRepository(applicationContext)
        setContent {
            val themeMode by settingsRepo.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val darkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            FeatherOneTheme(darkTheme = darkTheme) {
                FeatherOneApp(settingsRepo)
            }
        }
    }
}

@Composable
fun FeatherOneApp(settingsRepo: SettingsRepository) {
    val navController = rememberNavController()
    val c = LocalFeatherColors.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Scaffold(
        containerColor = c.bg,
        bottomBar = {
            if (currentRoute in bottomNavItems.map { it.route }) {
                BottomBar(
                    currentRoute = currentRoute,
                    onNavigate = { route ->
                        navController.navigate(route) {
                            popUpTo(Screen.Home.route) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
        }
    ) { padding ->
        Box(Modifier.padding(padding)) {
            NavHost(
                navController = navController,
                startDestination = Screen.Home.route
            ) {
                composable(Screen.Home.route) {
                    HomeScreen(onNavigate = { navController.navigate(it) })
                }
                composable(Screen.Tools.route) {
                    ToolsScreen(
                        onNavigate = { navController.navigate(it) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.Terminal.route) {
                    TerminalScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        settingsRepo = settingsRepo,
                        onBack = { navController.popBackStack() },
                        onAbout = { navController.navigate(Screen.About.route) }
                    )
                }
                composable(Screen.DeviceInfo.route) {
                    DeviceInfoScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.BatteryInfo.route) {
                    BatteryInfoScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.StorageInfo.route) {
                    StorageInfoScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.MemoryInfo.route) {
                    MemoryInfoScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.CpuInfo.route) {
                    CpuInfoScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.DisplayInfo.route) {
                    DisplayInfoScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.SensorInfo.route) {
                    SensorInfoScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.NetworkStatus.route) {
                    NetworkStatusScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.WifiStatus.route) {
                    WifiStatusScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.BluetoothStatus.route) {
                    BluetoothStatusScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.SystemStatus.route) {
                    SystemStatusScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.LocalNotes.route) {
                    LocalNotesScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.About.route) {
                    AboutScreen(onBack = { navController.popBackStack() })
                }
            }
        }
    }
}

@Composable
fun BottomBar(currentRoute: String?, onNavigate: (String) -> Unit) {
    val c = LocalFeatherColors.current
    Column {
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(c.border)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.lcd)
                .height(56.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            bottomNavItems.forEach { screen ->
                val selected = currentRoute == screen.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(if (selected) c.text else c.lcd)
                        .clickable { onNavigate(screen.route) }
                        .padding(4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = screen.label.uppercase(),
                        color = if (selected) c.bg else c.text,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}
