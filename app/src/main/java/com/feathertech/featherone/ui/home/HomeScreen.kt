package com.feathertech.featherone.ui.home

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.automation.EventLogRepository
import com.feathertech.featherone.automation.RuleRepository
import com.feathertech.featherone.data.DashboardPrefsRepository
import com.feathertech.featherone.data.DashboardWidget
import com.feathertech.featherone.data.ToolPrefsRepository
import com.feathertech.featherone.data.ToolRegistry
import com.feathertech.featherone.hardware.BatteryMonitor
import com.feathertech.featherone.hardware.IrHelper
import com.feathertech.featherone.hardware.SensorHelper
import com.feathertech.featherone.hardware.UsbDetector
import com.feathertech.featherone.ui.components.FcButton
import com.feathertech.featherone.ui.components.FcLcdPanel
import com.feathertech.featherone.ui.components.FcListPanel
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.navigation.Screen
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import com.feathertech.featherone.utils.DeviceInfoHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    toolPrefs: ToolPrefsRepository
) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dashPrefs = remember { DashboardPrefsRepository(context) }
    val favorites by toolPrefs.favorites.collectAsState(initial = emptyList())
    val recent by toolPrefs.recent.collectAsState(initial = emptyList())
    val tools = remember { ToolRegistry.allTools(context) }

    var widgetOrder by remember { mutableStateOf(dashPrefs.loadOrder()) }
    var widgetEnabled by remember { mutableStateOf(dashPrefs.loadEnabled()) }
    var editMode by remember { mutableStateOf(false) }
    var lastUpdated by remember { mutableStateOf("—") }

    // Snapshot state — updated on refresh, not continuous heavy work
    var model by remember { mutableStateOf(Build.MODEL) }
    var androidVer by remember { mutableStateOf("${Build.VERSION.RELEASE}") }
    var batteryPct by remember { mutableIntStateOf(-1) }
    var batteryTemp by remember { mutableStateOf<String>("Unavailable") }
    var batteryStatus by remember { mutableStateOf("—") }
    var ramFree by remember { mutableStateOf("—") }
    var ramTotal by remember { mutableStateOf("—") }
    var storageFree by remember { mutableStateOf("—") }
    var sensorCount by remember { mutableIntStateOf(0) }
    var irAvail by remember { mutableStateOf("—") }
    var usbHost by remember { mutableStateOf("—") }
    var btAvail by remember { mutableStateOf("—") }
    var autoRules by remember { mutableIntStateOf(0) }
    var autoEnabled by remember { mutableIntStateOf(0) }
    var recentEvents by remember { mutableStateOf<List<String>>(emptyList()) }

    fun refresh() {
        scope.launch {
            withContext(Dispatchers.Default) {
                val bat = BatteryMonitor.snapshot(context)
                val mem = DeviceInfoHelper.getMemoryInfo(context)
                val stor = DeviceInfoHelper.getStorageInfo()
                val sensors = SensorHelper.listSensors(context).size
                val ir = IrHelper.info(context)
                val rules = RuleRepository(context).list()
                val events = EventLogRepository(context).list().take(5)
                withContext(Dispatchers.Main) {
                    model = Build.MODEL
                    androidVer = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
                    batteryPct = bat.percent
                    batteryTemp = bat.temperatureC?.let { String.format("%.1f °C", it) } ?: "Unavailable"
                    batteryStatus = bat.status
                    ramFree = DeviceInfoHelper.formatBytes(mem.availMem)
                    ramTotal = DeviceInfoHelper.formatBytes(mem.totalMem)
                    storageFree = DeviceInfoHelper.formatBytes(stor.freeBytes)
                    sensorCount = sensors
                    irAvail = if (ir.available) "Available" else "Unavailable"
                    usbHost = if (UsbDetector.isHostSupported(context)) "Available" else "Unavailable"
                    btAvail = try {
                        if (android.bluetooth.BluetoothAdapter.getDefaultAdapter() != null) "Available" else "Unavailable"
                    } catch (_: Exception) { "Unavailable" }
                    autoRules = rules.size
                    autoEnabled = rules.count { it.enabled }
                    recentEvents = events.map {
                        val t = SimpleDateFormat("HH:mm", Locale.US).format(Date(it.timestampMs))
                        "$t ${it.title}"
                    }
                    lastUpdated = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        refresh()
        // Light periodic refresh only while on home — 8s, not aggressive
        while (true) {
            delay(8000)
            refresh()
        }
    }

    fun openTool(route: String, id: String? = null) {
        val toolId = id ?: tools.find { it.route == route }?.id
        if (toolId != null) scope.launch { toolPrefs.recordOpen(toolId) }
        onNavigate(route)
    }

    val quickMap = remember {
        mapOf(
            "battery_lab" to ("Battery Lab" to Screen.BatteryLab.route),
            "sensor_monitor" to ("Sensor Lab" to Screen.SensorMonitor.route),
            "usb_inspector" to ("USB Inspector" to Screen.UsbInspector.route),
            "ir_controller" to ("IR Controller" to Screen.IrController.route),
            "flashlight" to ("Flashlight" to Screen.Flashlight.route),
            "vibration" to ("Vibration" to Screen.VibrationTester.route),
            "audio_test" to ("Audio" to Screen.AudioTester.route),
            "hardware_lab" to ("Hardware Lab" to Screen.HardwareDashboard.route),
            "automation_lab" to ("Automation" to Screen.AutomationDashboard.route),
            "event_logger" to ("Events" to Screen.EventLogger.route),
            "local_notes" to ("Notes" to Screen.LocalNotes.route),
            "capture_library" to ("Captures" to Screen.CaptureLibrary.route)
        )
    }
    val quickIds = remember { dashPrefs.quickActionIds() }

    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(12.dp)
    ) {
        Text(
            "FEATHERONE",
            color = c.text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )
        Text(
            "v1.6.0  ·  Phase 4.4 · Dashboard V2",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
        Text(
            "Updated $lastUpdated",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton("Refresh", primary = true, onClick = { refresh() })
            FcButton(if (editMode) "Done" else "Layout", onClick = { editMode = !editMode })
            if (editMode) {
                FcButton("Defaults", onClick = {
                    dashPrefs.restoreDefaults()
                    widgetOrder = dashPrefs.loadOrder()
                    widgetEnabled = dashPrefs.loadEnabled()
                })
            }
        }
        Spacer(Modifier.height(8.dp))

        val visible = widgetOrder.filter { it in widgetEnabled }
        visible.forEach { wid ->
            if (editMode) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        DashboardWidget.entries.find { it.id == wid }?.label ?: wid,
                        color = c.text,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        modifier = Modifier.weight(1f)
                    )
                    FcButton("↑", onClick = {
                        dashPrefs.moveUp(wid)
                        widgetOrder = dashPrefs.loadOrder()
                    })
                    FcButton("↓", onClick = {
                        dashPrefs.moveDown(wid)
                        widgetOrder = dashPrefs.loadOrder()
                    })
                    FcButton("Hide", onClick = {
                        dashPrefs.toggle(wid)
                        widgetEnabled = dashPrefs.loadEnabled()
                    })
                }
            }
            when (wid) {
                DashboardWidget.OVERVIEW.id -> {
                    FcSectionTitle("Overview")
                    FcListPanel(
                        listOf(
                            "Model" to model,
                            "Android" to androidVer,
                            "Battery" to if (batteryPct >= 0) "$batteryPct% · $batteryStatus" else "Unavailable",
                            "Temp" to batteryTemp,
                            "RAM free" to ramFree,
                            "Storage free" to storageFree,
                            "Sensors" to sensorCount.toString(),
                            "IR" to irAvail,
                            "USB Host" to usbHost,
                            "Bluetooth" to btAvail
                        )
                    )
                }
                DashboardWidget.BATTERY.id -> {
                    FcSectionTitle("Battery")
                    FcLcdPanel {
                        Text(
                            if (batteryPct >= 0) "$batteryPct%  $batteryStatus  $batteryTemp" else "Unavailable",
                            color = c.text,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
                DashboardWidget.MEMORY.id -> {
                    FcSectionTitle("Memory")
                    FcListPanel(listOf("Free" to ramFree, "Total" to ramTotal))
                }
                DashboardWidget.STORAGE.id -> {
                    FcSectionTitle("Storage")
                    FcListPanel(listOf("Available" to storageFree))
                }
                DashboardWidget.HARDWARE.id -> {
                    FcSectionTitle("Hardware")
                    FcListPanel(
                        listOf(
                            "IR" to irAvail,
                            "USB Host" to usbHost,
                            "Bluetooth" to btAvail,
                            "Sensors" to sensorCount.toString()
                        )
                    )
                }
                DashboardWidget.SENSORS.id -> {
                    FcSectionTitle("Sensors")
                    FcListPanel(listOf("Count" to sensorCount.toString()))
                }
                DashboardWidget.EVENTS.id -> {
                    FcSectionTitle("Recent events")
                    if (recentEvents.isEmpty()) {
                        Text("No events yet.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    } else {
                        recentEvents.forEach {
                            Text(it, color = c.text, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                        }
                    }
                }
                DashboardWidget.AUTOMATION.id -> {
                    FcSectionTitle("Automation")
                    FcListPanel(
                        listOf(
                            "Rules" to autoRules.toString(),
                            "Enabled" to autoEnabled.toString(),
                            "Monitoring" to "User-controlled (open Automation Lab)"
                        )
                    )
                }
                DashboardWidget.RECENT.id -> {
                    FcSectionTitle("Recent tools")
                    val recentTools = recent.mapNotNull { id -> tools.find { it.id == id } }.take(5)
                    if (recentTools.isEmpty()) {
                        Text("None yet.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    } else {
                        recentTools.forEach { t ->
                            Text(
                                t.name.uppercase(),
                                color = c.text,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { openTool(t.route, t.id) }
                                    .padding(vertical = 4.dp)
                            )
                        }
                    }
                }
                DashboardWidget.FAVORITES.id -> {
                    FcSectionTitle("Favorites")
                    val favTools = favorites.mapNotNull { id -> tools.find { it.id == id } }.take(6)
                    if (favTools.isEmpty()) {
                        Text("Star tools in the launcher.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    } else {
                        favTools.chunked(2).forEach { row ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                row.forEach { t ->
                                    Box(
                                        Modifier
                                            .weight(1f)
                                            .border(2.dp, c.border, RectangleShape)
                                            .background(c.surface)
                                            .clickable { openTool(t.route, t.id) }
                                            .padding(8.dp)
                                    ) {
                                        Text(t.name.uppercase(), color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                    }
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(4.dp))
                        }
                    }
                }
                DashboardWidget.QUICK_ACTIONS.id -> {
                    FcSectionTitle("Quick Actions")
                    quickIds.mapNotNull { quickMap[it] }.chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { (lab, route) ->
                                Box(
                                    Modifier
                                        .weight(1f)
                                        .border(2.dp, c.border, RectangleShape)
                                        .background(c.surface)
                                        .clickable { openTool(route) }
                                        .padding(8.dp)
                                ) {
                                    Text(lab.uppercase(), color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                                }
                            }
                            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                        Spacer(Modifier.height(4.dp))
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
        }

        if (editMode) {
            FcSectionTitle("Hidden widgets")
            DashboardWidget.entries.filter { it.id !in widgetEnabled }.forEach { w ->
                FcButton("Show ${w.label}", onClick = {
                    dashPrefs.toggle(w.id)
                    widgetEnabled = dashPrefs.loadEnabled()
                    widgetOrder = dashPrefs.loadOrder()
                })
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}
