package com.feathertech.featherone.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.feathertech.featherone.ui.components.FcLcdPanel
import com.feathertech.featherone.ui.components.FcListPanel
import com.feathertech.featherone.ui.components.FcMetricCard
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.navigation.Screen
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import com.feathertech.featherone.utils.DeviceInfoHelper

@Composable
fun HomeScreen(
    onNavigate: (String) -> Unit
) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val battery by remember { mutableStateOf(DeviceInfoHelper.getBatteryInfo(context)) }
    val memory by remember { mutableStateOf(DeviceInfoHelper.getMemoryInfo(context)) }
    val storage by remember { mutableStateOf(DeviceInfoHelper.getStorageInfo()) }
    val network by remember { mutableStateOf(DeviceInfoHelper.getNetworkStatus(context)) }

    val menuItems = listOf(
        "Device Info" to Screen.DeviceInfo.route,
        "Battery" to Screen.BatteryInfo.route,
        "Sensor Monitor" to Screen.SensorMonitor.route,
        "Sensor Recorder" to Screen.SensorRecorder.route,
        "Capture Library" to Screen.CaptureLibrary.route,
        "Performance" to Screen.PerformanceMonitor.route,
        "USB Devices" to Screen.UsbDevices.route,
        "IR Controller" to Screen.IrController.route,
        "Storage" to Screen.StorageInfo.route,
        "Memory / RAM" to Screen.MemoryInfo.route,
        "Sensors" to Screen.SensorInfo.route,
        "Network" to Screen.NetworkStatus.route,
        "Notes" to Screen.LocalNotes.route,
        "Terminal" to Screen.Terminal.route,
        "Tools" to Screen.Tools.route,
        "Settings" to Screen.Settings.route
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
            .verticalScroll(rememberScrollState())
            .padding(8.dp)
            .padding(bottom = 90.dp)
    ) {
        // Branding LCD
        FcLcdPanel {
            Text(
                text = "FEATHERONE",
                color = c.text,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )
            Text(
                text = "v1.1.1  ·  Phase 2.1",
                color = c.text2,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "One Platform. Multiple Instruments.",
                color = c.text2,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp
            )
        }

        FcSectionTitle("Device status")
        FcListPanel(
            listOf(
                "Model" to DeviceInfoHelper.getDeviceModel(),
                "Manufacturer" to DeviceInfoHelper.getManufacturer(),
                "Android" to DeviceInfoHelper.getAndroidVersion(),
                "Network" to (network["Type"] ?: network["Status"] ?: "—"),
                "Battery" to if (battery.level >= 0) "${battery.level}% · ${battery.status}" else "—"
            )
        )

        FcSectionTitle("Quick metrics")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FcMetricCard(
                label = "Battery",
                value = if (battery.level >= 0) "${battery.level}" else "—",
                unit = "%",
                modifier = Modifier.weight(1f)
            )
            FcMetricCard(
                label = "RAM free",
                value = DeviceInfoHelper.formatBytes(memory.availMem).replace(" ", ""),
                unit = "",
                modifier = Modifier.weight(1f)
            )
            FcMetricCard(
                label = "Storage free",
                value = DeviceInfoHelper.formatBytes(storage.freeBytes).replace(" ", ""),
                unit = "",
                modifier = Modifier.weight(1f)
            )
        }

        FcSectionTitle("Main menu")
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            menuItems.chunked(2).forEach { row ->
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
                                .clickable { onNavigate(route) }
                                .padding(12.dp)
                        ) {
                            Text(
                                text = label.uppercase(),
                                color = c.text,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                    if (row.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun FcMetricCard(
    label: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    val c = LocalFeatherColors.current
    Column(
        modifier = modifier
            .border(2.dp, c.border, RectangleShape)
            .background(c.surface)
            .padding(8.dp)
    ) {
        Text(
            text = label.uppercase(),
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
        Text(
            text = value + if (unit.isNotEmpty()) " $unit" else "",
            color = c.text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp
        )
    }
}
