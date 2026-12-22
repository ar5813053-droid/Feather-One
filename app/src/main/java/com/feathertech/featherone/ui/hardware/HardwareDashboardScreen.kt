package com.feathertech.featherone.ui.hardware

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.hardware.BatteryMonitor
import com.feathertech.featherone.hardware.HardwareCapabilityManager
import com.feathertech.featherone.hardware.IrHelper
import com.feathertech.featherone.hardware.SensorHelper
import com.feathertech.featherone.hardware.UsbDetector
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.navigation.Screen
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import com.feathertech.featherone.utils.DeviceInfoHelper

@Composable
fun HardwareDashboardScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val bat = remember { BatteryMonitor.snapshot(context) }
    val mem = remember { DeviceInfoHelper.getMemoryInfo(context) }
    val stor = remember { DeviceInfoHelper.getStorageInfo() }
    val caps = remember { HardwareCapabilityManager.detectAll(context) }
    val sensors = remember { SensorHelper.listSensors(context).size }
    val ir = remember { IrHelper.info(context) }

    ScreenScaffold(title = "Hardware Lab", onBack = onBack) {
        FcSectionTitle("Device")
        FcListPanel(
            listOf(
                "Manufacturer" to Build.MANUFACTURER,
                "Brand" to Build.BRAND,
                "Model" to Build.MODEL,
                "Android" to "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                "Security patch" to Build.VERSION.SECURITY_PATCH,
                "ABIs" to Build.SUPPORTED_ABIS.joinToString()
            )
        )
        FcSectionTitle("Processor / memory")
        FcListPanel(
            listOf(
                "Cores" to Runtime.getRuntime().availableProcessors().toString(),
                "RAM total" to DeviceInfoHelper.formatBytes(mem.totalMem),
                "RAM free" to DeviceInfoHelper.formatBytes(mem.availMem),
                "Low memory" to if (mem.lowMemory) "Yes" else "No",
                "CPU frequency" to "Unavailable"
            )
        )
        FcSectionTitle("Storage / display")
        FcListPanel(
            listOf(
                "Storage free" to DeviceInfoHelper.formatBytes(stor.freeBytes),
                "Storage total" to DeviceInfoHelper.formatBytes(stor.totalBytes)
            ) + DeviceInfoHelper.getDisplayInfo(context).map { it.key to it.value }
        )
        FcSectionTitle("Battery snapshot")
        FcListPanel(
            listOf(
                "Percent" to "${bat.percent}%",
                "Status" to bat.status,
                "Temp" to (bat.temperatureC?.let { "%.1f°C".format(it) } ?: "—"),
                "Voltage" to (bat.voltageMv?.let { "$it mV" } ?: "—")
            )
        )
        FcSectionTitle("Hardware summary")
        FcListPanel(
            listOf(
                "Sensors" to sensors.toString(),
                "USB Host" to if (UsbDetector.isHostSupported(context)) "Yes" else "No",
                "IR emitter" to if (ir.available) "Yes" else "No",
                "Capabilities OK" to caps.count { it.status.name == "AVAILABLE" }.toString()
            )
        )
        FcSectionTitle("Quick actions")
        listOf(
            "Battery Lab" to Screen.BatteryLab.route,
            "USB Inspector" to Screen.UsbInspector.route,
            "IR Controller" to Screen.IrController.route,
            "Sensor Lab" to Screen.SensorMonitor.route,
            "Capabilities" to Screen.HardwareCapabilities.route,
            "Hardware Report" to Screen.HardwareReport.route,
            "Device Utilities" to Screen.Tools.route
        ).chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { (lab, route) ->
                    Box(
                        Modifier
                            .weight(1f)
                            .border(2.dp, c.border, RectangleShape)
                            .background(c.surface)
                            .clickable { onNavigate(route) }
                            .padding(10.dp)
                    ) {
                        Text(lab.uppercase(), color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
