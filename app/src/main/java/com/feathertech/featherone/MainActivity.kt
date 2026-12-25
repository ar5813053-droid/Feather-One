package com.feathertech.featherone
import com.feathertech.featherone.ui.device.DeviceInfoCenterScreen
import com.feathertech.featherone.ui.troubleshoot.TroubleshootScreen
import com.feathertech.featherone.ui.reports.SmartReportsScreen
import com.feathertech.featherone.ui.health.HardwareHealthScreen
import com.feathertech.featherone.ui.performance.BenchmarkLabScreen
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.feathertech.featherone.diagnostics.DiagnosticHistoryRepository
import com.feathertech.featherone.diagnostics.DiagnosticReportCache
import com.feathertech.featherone.ui.diagnostics.DiagnosticHistoryScreen
import com.feathertech.featherone.ui.diagnostics.DiagnosticFindingDetailScreen
import com.feathertech.featherone.ui.diagnostics.DiagnosticResultsScreen
import com.feathertech.featherone.ui.diagnostics.DiagnosticScanScreen
import com.feathertech.featherone.ui.diagnostics.DiagnosticsEngineScreen

import com.feathertech.featherone.ui.automation.AutomationDashboardScreen
import com.feathertech.featherone.ui.automation.EventLoggerScreen
import com.feathertech.featherone.ui.automation.RuleBuilderScreen
import com.feathertech.featherone.ui.settings.StorageManagementScreen
import com.feathertech.featherone.ui.battery.BatteryLabScreen
import com.feathertech.featherone.ui.hardware.HardwareDashboardScreen
import com.feathertech.featherone.ui.hardware.HardwareCapabilitiesScreen
import com.feathertech.featherone.ui.hardware.HardwareReportScreen
import com.feathertech.featherone.ui.utilities.ButtonTesterScreen
import com.feathertech.featherone.ui.utilities.AudioTesterScreen
import com.feathertech.featherone.ui.utilities.FlashlightScreen
import com.feathertech.featherone.ui.utilities.TouchTesterScreen
import com.feathertech.featherone.ui.utilities.DisplayTesterScreen
import com.feathertech.featherone.ui.utilities.VibrationTesterScreen
import com.feathertech.featherone.ui.diagnostics.DiagnosticsScreen
import com.feathertech.featherone.data.ToolPrefsRepository
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.feathertech.featherone.data.SettingsRepository
import com.feathertech.featherone.data.ThemeMode
import com.feathertech.featherone.ui.hardware.IrControllerScreen
import com.feathertech.featherone.ui.hardware.UsbDevicesScreen
import com.feathertech.featherone.ui.home.HomeScreen
import com.feathertech.featherone.ui.navigation.Screen
import com.feathertech.featherone.ui.navigation.bottomNavItems
import com.feathertech.featherone.ui.performance.PerformanceMonitorScreen
import com.feathertech.featherone.ui.recordings.CaptureLibraryScreen
import com.feathertech.featherone.ui.recordings.RecordingDetailScreen
import com.feathertech.featherone.ui.sensors.SensorMonitorScreen
import com.feathertech.featherone.ui.sensors.SensorRecorderScreen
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
        val toolPrefs = ToolPrefsRepository(applicationContext)
        setContent {
            val themeMode by settingsRepo.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val keepAwake by settingsRepo.keepAwake.collectAsState(initial = false)
            val darkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }
            LaunchedEffect(keepAwake) {
                if (keepAwake) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
            }
            FeatherOneTheme(darkTheme = darkTheme) {
                FeatherOneApp(settingsRepo, toolPrefs)
            }
        }
    }
}

@Composable
fun FeatherOneApp(settingsRepo: SettingsRepository, toolPrefs: ToolPrefsRepository) {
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
            NavHost(navController = navController, startDestination = Screen.Home.route) {
                composable(Screen.Home.route) {
                    HomeScreen(onNavigate = { navController.navigate(it) }, toolPrefs = toolPrefs)
                }
                composable(Screen.Tools.route) {
                    ToolsScreen(
                        onNavigate = { navController.navigate(it) },
                        onBack = { navController.popBackStack() },
                        toolPrefs = toolPrefs
                    )
                }
                composable(Screen.Terminal.route) {
                    TerminalScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.Settings.route) {
                    SettingsScreen(
                        settingsRepo = settingsRepo,
                        onBack = { navController.popBackStack() },
                        onAbout = { navController.navigate(Screen.About.route) },
                        onStorage = { navController.navigate(Screen.StorageManagement.route) }
                    )
                }
                composable(Screen.DeviceInfo.route) { DeviceInfoScreen(onBack = { navController.popBackStack() }) }
                composable(Screen.BatteryInfo.route) { BatteryInfoScreen(onBack = { navController.popBackStack() }) }
                composable(Screen.StorageInfo.route) { StorageInfoScreen(onBack = { navController.popBackStack() }) }
                composable(Screen.MemoryInfo.route) { MemoryInfoScreen(onBack = { navController.popBackStack() }) }
                composable(Screen.CpuInfo.route) { CpuInfoScreen(onBack = { navController.popBackStack() }) }
                composable(Screen.DisplayInfo.route) { DisplayInfoScreen(onBack = { navController.popBackStack() }) }
                composable(Screen.SensorInfo.route) { SensorInfoScreen(onBack = { navController.popBackStack() }) }
                composable(Screen.NetworkStatus.route) { NetworkStatusScreen(onBack = { navController.popBackStack() }) }
                composable(Screen.WifiStatus.route) { WifiStatusScreen(onBack = { navController.popBackStack() }) }
                composable(Screen.BluetoothStatus.route) { BluetoothStatusScreen(onBack = { navController.popBackStack() }) }
                composable(Screen.SystemStatus.route) { SystemStatusScreen(onBack = { navController.popBackStack() }) }
                composable(Screen.LocalNotes.route) { LocalNotesScreen(onBack = { navController.popBackStack() }) }
                composable(Screen.About.route) { AboutScreen(onBack = { navController.popBackStack() }) }
                // Phase 2
                composable(Screen.SensorMonitor.route) {
                    SensorMonitorScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.SensorRecorder.route) {
                    SensorRecorderScreen(
                        onBack = { navController.popBackStack() },
                        onOpenLibrary = { navController.navigate(Screen.CaptureLibrary.route) }
                    )
                }
                composable(Screen.CaptureLibrary.route) {
                    CaptureLibraryScreen(
                        onBack = { navController.popBackStack() },
                        onOpenDetail = { id -> navController.navigate("${Screen.RecordingDetail.route}/$id") }
                    )
                }
                composable("${Screen.RecordingDetail.route}/{id}") { entry ->
                    val id = entry.arguments?.getString("id") ?: ""
                    RecordingDetailScreen(recordingId = id, onBack = { navController.popBackStack() })
                }
                composable(Screen.UsbDevices.route) {
                    UsbDevicesScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.PerformanceMonitor.route) {
                    PerformanceMonitorScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.IrController.route) {
                    IrControllerScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.Diagnostics.route) {
                    DiagnosticsScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.VibrationTester.route) {
                    VibrationTesterScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.DisplayTester.route) {
                    DisplayTesterScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.TouchTester.route) {
                    TouchTesterScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.Flashlight.route) {
                    FlashlightScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.AudioTester.route) {
                    AudioTesterScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.ButtonTester.route) {
                    ButtonTesterScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.BatteryLab.route) {
                    BatteryLabScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.UsbInspector.route) {
                    UsbDevicesScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.HardwareDashboard.route) {
                    HardwareDashboardScreen(
                        onNavigate = { navController.navigate(it) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.HardwareCapabilities.route) {
                    HardwareCapabilitiesScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.HardwareReport.route) {
                    HardwareReportScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.AutomationDashboard.route) {
                    AutomationDashboardScreen(
                        onNavigate = { navController.navigate(it) },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.EventLogger.route) {
                    EventLoggerScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.RuleBuilder.route) {
                    RuleBuilderScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.StorageManagement.route) {
                    StorageManagementScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.DiagnosticsEngine.route) {
                    DiagnosticsEngineScreen(
                        onStartScan = { navController.navigate(Screen.DiagnosticScan.route) },
                        onHistory = { navController.navigate(Screen.DiagnosticHistory.route) },
                        onLegacyReport = { navController.navigate(Screen.Diagnostics.route) },
                        onOpenReport = { id -> navController.navigate("${Screen.DiagnosticResults.route}/$id") },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.DiagnosticScan.route) {
                    DiagnosticScanScreen(
                        onFinished = { report ->
                            navController.navigate("${Screen.DiagnosticResults.route}/${report.id}") {
                                popUpTo(Screen.DiagnosticsEngine.route) { inclusive = false }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable("${Screen.DiagnosticResults.route}/{id}") { entry ->
                    val id = entry.arguments?.getString("id").orEmpty()
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    val repo = remember { DiagnosticHistoryRepository(ctx) }
                    var report by remember {
                        mutableStateOf(DiagnosticReportCache.get(id))
                    }
                    var loadError by remember { mutableStateOf<String?>(null) }
                    LaunchedEffect(id) {
                        if (id.isBlank()) {
                            loadError = "Missing scan id"
                            return@LaunchedEffect
                        }
                        if (report == null) {
                            report = DiagnosticReportCache.get(id) ?: repo.get(id)
                        }
                        if (report == null) {
                            loadError = "Scan not found"
                        }
                    }
                    val r = report
                    if (r != null) {
                        DiagnosticResultsScreen(
                            report = r,
                            onOpenCategory = { cat ->
                                navController.navigate("${Screen.DiagnosticFindingDetail.route}/$id/$cat")
                            },
                            onBack = { navController.popBackStack() }
                        )
                    } else {
                        com.feathertech.featherone.ui.components.ScreenScaffold(
                            title = "Scan Results",
                            onBack = { navController.popBackStack() }
                        ) {
                            androidx.compose.material3.Text(
                                text = loadError ?: "Loading scan…",
                                color = com.feathertech.featherone.ui.theme.LocalFeatherColors.current.text,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                        }
                    }
                }
                composable("${Screen.DiagnosticFindingDetail.route}/{id}/{category}") { entry ->
                    val id = entry.arguments?.getString("id").orEmpty()
                    val cat = entry.arguments?.getString("category").orEmpty()
                    val ctx = androidx.compose.ui.platform.LocalContext.current
                    val repo = remember { DiagnosticHistoryRepository(ctx) }
                    var finding by remember {
                        mutableStateOf(
                            DiagnosticReportCache.get(id)?.findings?.find { it.category.name == cat }
                        )
                    }
                    var loadError by remember { mutableStateOf<String?>(null) }
                    LaunchedEffect(id, cat) {
                        if (id.isBlank() || cat.isBlank()) {
                            loadError = "Missing route args"
                            return@LaunchedEffect
                        }
                        if (finding == null) {
                            val r = DiagnosticReportCache.get(id) ?: repo.get(id)
                            finding = r?.findings?.find { it.category.name == cat }
                        }
                        if (finding == null) {
                            loadError = "Finding not found"
                        }
                    }
                    val f = finding
                    if (f != null) {
                        DiagnosticFindingDetailScreen(finding = f, onBack = { navController.popBackStack() })
                    } else {
                        com.feathertech.featherone.ui.components.ScreenScaffold(
                            title = "Finding",
                            onBack = { navController.popBackStack() }
                        ) {
                            androidx.compose.material3.Text(
                                text = loadError ?: "Loading…",
                                color = com.feathertech.featherone.ui.theme.LocalFeatherColors.current.text,
                                fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                            )
                        }
                    }
                }
                composable(Screen.DiagnosticHistory.route) {
                    DiagnosticHistoryScreen(
                        onOpen = { id -> navController.navigate("${Screen.DiagnosticResults.route}/$id") },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(Screen.BenchmarkLab.route) {
                    BenchmarkLabScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.HardwareHealth.route) {
                    HardwareHealthScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.SmartReports.route) {
                    SmartReportsScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.Troubleshoot.route) {
                    TroubleshootScreen(onBack = { navController.popBackStack() })
                }
                composable(Screen.DeviceInfoCenter.route) {
                    DeviceInfoCenterScreen(onBack = { navController.popBackStack() })
                }

            }
        }
    }
}

@Composable
fun BottomBar(currentRoute: String?, onNavigate: (String) -> Unit) {
    val c = LocalFeatherColors.current
    Column {
        Box(Modifier.fillMaxWidth().height(4.dp).background(c.border))
        Row(
            modifier = Modifier.fillMaxWidth().background(c.lcd).height(56.dp),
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
