package com.feathertech.featherone.ui.performance

import android.os.SystemClock
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import com.feathertech.featherone.utils.DeviceInfoHelper
import com.feathertech.featherone.performance.PerformanceSampler
import com.feathertech.featherone.hardware.BatteryMonitor
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun PerformanceMonitorScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    var refreshMs by remember { mutableIntStateOf(2000) }
    var active by remember { mutableStateOf(true) }

    var ramPct by remember { mutableFloatStateOf(0f) }
    var batLevel by remember { mutableIntStateOf(-1) }
    var batTemp by remember { mutableStateOf("—") }
    var batStatus by remember { mutableStateOf("—") }
    var batVolt by remember { mutableStateOf("—") }
    var storagePct by remember { mutableFloatStateOf(0f) }
    var ramText by remember { mutableStateOf("—") }
    var storageText by remember { mutableStateOf("—") }
    var appMem by remember { mutableStateOf("—") }
    var uptime by remember { mutableStateOf("—") }
    var thermal by remember { mutableStateOf("—") }
    var batCurrent by remember { mutableStateOf("—") }
    val ramHistory = remember { mutableStateListOf<Float>() }
    val batHistory = remember { mutableStateListOf<Float>() }

    val cores = remember { Runtime.getRuntime().availableProcessors() }
    val arch = remember { android.os.Build.SUPPORTED_ABIS.joinToString() }

    LaunchedEffect(active, refreshMs) {
        while (active) {
            val mem = DeviceInfoHelper.getMemoryInfo(context)
            val bat = DeviceInfoHelper.getBatteryInfo(context)
            val snap = BatteryMonitor.snapshot(context)
            val sample = PerformanceSampler.sample(context)
            val stor = DeviceInfoHelper.getStorageInfo()
            val rt = Runtime.getRuntime()

            val usedRamPct = if (mem.totalMem > 0) (mem.usedMem * 100f / mem.totalMem) else 0f
            ramPct = usedRamPct
            ramText = "${DeviceInfoHelper.formatBytes(mem.availMem)} free / ${DeviceInfoHelper.formatBytes(mem.totalMem)}"
            appMem = DeviceInfoHelper.formatBytes(rt.totalMemory() - rt.freeMemory())

            batLevel = bat.level
            batStatus = bat.status
            batTemp = bat.temperature?.let { String.format(Locale.US, "%.1f °C", it) } ?: "Unavailable"
            batVolt = bat.voltage?.let { "$it mV" } ?: "Unavailable"
            batCurrent = BatteryMonitor.formatCurrent(snap.currentUa)
            thermal = sample.thermalStatus

            storagePct = if (stor.totalBytes > 0) stor.usedBytes * 100f / stor.totalBytes else 0f
            storageText = "${DeviceInfoHelper.formatBytes(stor.freeBytes)} free / ${DeviceInfoHelper.formatBytes(stor.totalBytes)}"

            val up = SystemClock.elapsedRealtime()
            val h = up / 3_600_000
            val m = (up % 3_600_000) / 60_000
            uptime = "${h}h ${m}m"

            ramHistory.add(usedRamPct)
            while (ramHistory.size > 40) ramHistory.removeAt(0)
            if (bat.level >= 0) {
                batHistory.add(bat.level.toFloat())
                while (batHistory.size > 40) batHistory.removeAt(0)
            }

            delay(refreshMs.toLong())
        }
    }

    DisposableEffect(Unit) {
        onDispose { active = false }
    }

    ScreenScaffold(title = "Performance", onBack = onBack) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(1000 to "1s", 2000 to "2s", 5000 to "5s").forEach { (ms, label) ->
                FcButton(label, primary = refreshMs == ms, onClick = { refreshMs = ms })
            }
            FcButton(if (active) "Pause" else "Resume", onClick = { active = !active })
        }

        FcSectionTitle("Memory")
        FcListPanel(
            listOf(
                "RAM" to ramText,
                "Usage" to String.format(Locale.US, "%.0f%%", ramPct),
                "App heap" to appMem
            )
        )
        LcdGraph(series = listOf(ramHistory.toList()), heightDp = 80, yMin = 0f, yMax = 100f)

        FcSectionTitle("Battery")
        FcListPanel(
            listOf(
                "Level" to if (batLevel >= 0) "$batLevel%" else "Unavailable",
                "Status" to batStatus,
                "Temperature" to batTemp,
                "Voltage" to batVolt,
                "Current" to batCurrent
            )
        )
        if (batHistory.isNotEmpty()) {
            LcdGraph(series = listOf(batHistory.toList()), heightDp = 60, yMin = 0f, yMax = 100f)
        }

        FcSectionTitle("Storage")
        FcListPanel(
            listOf(
                "Storage" to storageText,
                "Used" to String.format(Locale.US, "%.0f%%", storagePct)
            )
        )

        FcSectionTitle("CPU / System")
        FcListPanel(
            listOf(
                "Cores" to cores.toString(),
                "Architecture" to arch,
                "Thermal" to thermal,
                "CPU frequency" to "Unavailable",
                "Uptime" to uptime
            )
        )
        Text(
            "CPU frequency is restricted on modern Android without root. Not fabricated.",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontSize = 10.sp
        )
    }
}
