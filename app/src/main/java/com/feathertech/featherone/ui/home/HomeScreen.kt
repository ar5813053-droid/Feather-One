package com.feathertech.featherone.ui.home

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
import com.feathertech.featherone.data.ToolPrefsRepository
import com.feathertech.featherone.data.ToolRegistry
import com.feathertech.featherone.ui.components.FcLcdPanel
import com.feathertech.featherone.ui.components.FcListPanel
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.navigation.Screen
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import com.feathertech.featherone.utils.DeviceInfoHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit,
    toolPrefs: ToolPrefsRepository
) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val favorites by toolPrefs.favorites.collectAsState(initial = emptyList())
    val recent by toolPrefs.recent.collectAsState(initial = emptyList())
    val tools = remember { ToolRegistry.allTools(context) }

    var batteryLevel by remember { mutableIntStateOf(-1) }
    var batteryStatus by remember { mutableStateOf("—") }
    var ramFree by remember { mutableStateOf("—") }
    var storageFree by remember { mutableStateOf("—") }
    var network by remember { mutableStateOf("—") }
    var active by remember { mutableStateOf(true) }

    LaunchedEffect(active) {
        while (active) {
            val bat = DeviceInfoHelper.getBatteryInfo(context)
            val mem = DeviceInfoHelper.getMemoryInfo(context)
            val stor = DeviceInfoHelper.getStorageInfo()
            val net = DeviceInfoHelper.getNetworkStatus(context)
            batteryLevel = bat.level
            batteryStatus = bat.status
            ramFree = DeviceInfoHelper.formatBytes(mem.availMem)
            storageFree = DeviceInfoHelper.formatBytes(stor.freeBytes)
            network = net["Type"] ?: net["Status"] ?: "—"
            delay(3000)
        }
    }
    DisposableEffect(Unit) {
        onDispose { active = false }
    }

    fun openTool(route: String, id: String? = null) {
        val toolId = id ?: tools.find { it.route == route }?.id
        if (toolId != null) {
            scope.launch { toolPrefs.recordOpen(toolId) }
        }
        onNavigate(route)
    }

    val quickAccess = listOf(
        "Sensor Monitor" to Screen.SensorMonitor.route,
        "Performance" to Screen.PerformanceMonitor.route,
        "Diagnostics" to Screen.Diagnostics.route,
        "Capture Library" to Screen.CaptureLibrary.route,
        "Tools" to Screen.Tools.route,
        "Terminal" to Screen.Terminal.route
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(8.dp)
            .padding(bottom = 90.dp)
    ) {
        FcLcdPanel {
            Text(
                text = "FEATHERONE",
                color = c.text,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )
            Text(
                text = "v1.2.0  ·  Phase 3 · Smart Dashboard",
                color = c.text2,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = DeviceInfoHelper.getDeviceModel(),
                color = c.text2,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        }

        FcSectionTitle("Live status")
        FcListPanel(
            listOf(
                "Battery" to if (batteryLevel >= 0) "$batteryLevel% · $batteryStatus" else "—",
                "RAM free" to ramFree,
                "Storage free" to storageFree,
                "Network" to network
            )
        )

        FcSectionTitle("Quick access")
        quickAccess.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                row.forEach { (label, route) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .border(2.dp, c.border, RectangleShape)
                            .background(c.surface)
                            .clickable { openTool(route) }
                            .padding(12.dp)
                    ) {
                        Text(
                            label.uppercase(),
                            color = c.text,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(4.dp))
        }

        FcSectionTitle("Favorites")
        val favTools = tools.filter { it.id in favorites }
        if (favTools.isEmpty()) {
            Text(
                "Star tools in the Tool Launcher to pin them here.",
                color = c.text2,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        } else {
            favTools.forEach { tool ->
                ToolRow(tool.name, tool.available) {
                    if (tool.available) openTool(tool.route, tool.id)
                }
            }
        }

        FcSectionTitle("Recently opened")
        val recentTools = recent.mapNotNull { id -> tools.find { it.id == id } }
        if (recentTools.isEmpty()) {
            Text(
                "No recent tools yet.",
                color = c.text2,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        } else {
            recentTools.take(6).forEach { tool ->
                ToolRow(tool.name, tool.available) {
                    if (tool.available) openTool(tool.route, tool.id)
                }
            }
        }
    }
}

@Composable
private fun ToolRow(name: String, available: Boolean, onClick: () -> Unit) {
    val c = LocalFeatherColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .border(2.dp, c.border, RectangleShape)
            .background(c.surface)
            .clickable(enabled = available, onClick = onClick)
            .padding(10.dp)
    ) {
        Text(
            name.uppercase(),
            color = if (available) c.text else c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}
