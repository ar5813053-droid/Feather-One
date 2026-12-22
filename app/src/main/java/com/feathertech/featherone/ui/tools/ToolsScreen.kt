package com.feathertech.featherone.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.navigation.Screen
import com.feathertech.featherone.ui.theme.LocalFeatherColors

data class ToolItem(val name: String, val category: String, val route: String, val available: Boolean = true)

@Composable
fun ToolsScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val tools = listOf(
        ToolItem("Device Information", "System", Screen.DeviceInfo.route),
        ToolItem("Battery Information", "System", Screen.BatteryInfo.route),
        ToolItem("Storage Information", "System", Screen.StorageInfo.route),
        ToolItem("RAM / Memory", "System", Screen.MemoryInfo.route),
        ToolItem("CPU Information", "System", Screen.CpuInfo.route),
        ToolItem("Display Information", "System", Screen.DisplayInfo.route),
        ToolItem("Sensor Information", "Sensors", Screen.SensorInfo.route),
        ToolItem("Network Status", "Connectivity", Screen.NetworkStatus.route),
        ToolItem("Wi-Fi Status", "Connectivity", Screen.WifiStatus.route),
        ToolItem("Bluetooth Status", "Connectivity", Screen.BluetoothStatus.route),
        ToolItem("System Status", "System", Screen.SystemStatus.route),
        ToolItem("Local Notes", "Utilities", Screen.LocalNotes.route),
        ToolItem("Terminal", "Computing", Screen.Terminal.route)
    )

    ScreenScaffold(title = "Tools", onBack = onBack) {
        Text(
            text = "Phase 1 · Local utilities only",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))

        tools.groupBy { it.category }.forEach { (cat, items) ->
            FcSectionTitle(cat)
            items.forEach { tool ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .border(2.dp, c.border, RectangleShape)
                        .background(c.surface)
                        .clickable { onNavigate(tool.route) }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = tool.name.uppercase(),
                        color = c.text,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (tool.available) "AVAILABLE" else "N/A",
                        color = if (tool.available) c.ok else c.warn,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}
