package com.feathertech.featherone.ui.device

import android.os.Build
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.hardware.IrHelper
import com.feathertech.featherone.hardware.SensorHelper
import com.feathertech.featherone.hardware.UsbDetector
import com.feathertech.featherone.performance.PerformanceSampler
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import com.feathertech.featherone.utils.DeviceInfoHelper

@Composable
fun DeviceInfoCenterScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val mem = remember { DeviceInfoHelper.getMemoryInfo(context) }
    val stor = remember { DeviceInfoHelper.getStorageInfo() }
    val bat = remember { DeviceInfoHelper.getBatteryInfo(context) }
    val sensors = remember { SensorHelper.listSensors(context) }
    val thermal = remember { PerformanceSampler.thermalStatus(context) }

    ScreenScaffold(title = "Device Info Center", onBack = onBack) {
        Text(
            "No IMEI, serial, or private identifiers are collected.",
            color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp
        )
        FcSectionTitle("Device")
        FcListPanel(
            listOf(
                "Model" to Build.MODEL,
                "Manufacturer" to Build.MANUFACTURER,
                "Android" to DeviceInfoHelper.getAndroidVersion(),
                "Board" to Build.BOARD,
                "Hardware" to Build.HARDWARE
            )
        )
        FcSectionTitle("CPU / Memory")
        FcListPanel(
            listOf(
                "ABIs" to Build.SUPPORTED_ABIS.joinToString(),
                "Cores" to Runtime.getRuntime().availableProcessors().toString(),
                "RAM total" to DeviceInfoHelper.formatBytes(mem.totalMem),
                "RAM avail" to DeviceInfoHelper.formatBytes(mem.availMem)
            )
        )
        FcSectionTitle("Storage / Battery")
        FcListPanel(
            listOf(
                "Storage free" to DeviceInfoHelper.formatBytes(stor.freeBytes),
                "Storage total" to DeviceInfoHelper.formatBytes(stor.totalBytes),
                "Battery" to if (bat.level >= 0) "${bat.level}%" else "Unavailable",
                "Battery tech" to (bat.technology ?: "Unavailable"),
                "Thermal" to thermal.first
            )
        )
        FcSectionTitle("Display")
        FcListPanel(DeviceInfoHelper.getDisplayInfo(context).toList())
        FcSectionTitle("Hardware capability")
        FcListPanel(
            listOf(
                "USB Host" to if (UsbDetector.isHostSupported(context)) "Yes" else "No",
                "IR" to if (IrHelper.info(context).available) "Yes" else "No",
                "Sensors listed" to sensors.size.toString()
            )
        )
        FcSectionTitle("Sensors (sample)")
        sensors.take(10).forEach {
            Text("${it.name} · ${it.vendor}", color = c.text, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }
        if (sensors.size > 10) {
            Text("+${sensors.size - 10} more", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }
        // suppress unused
    }
}
