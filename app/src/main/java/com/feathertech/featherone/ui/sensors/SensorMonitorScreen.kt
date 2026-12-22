package com.feathertech.featherone.ui.sensors

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.domain.model.SensorMeta
import com.feathertech.featherone.hardware.SensorHelper
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.flow.collectLatest
import java.util.Locale

private const val MAX_POINTS = 80

@Composable
fun SensorMonitorScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val sensors = remember { SensorHelper.listSensors(context) }
    var selected by remember { mutableStateOf<SensorMeta?>(sensors.firstOrNull()) }
    var monitoring by remember { mutableStateOf(false) }
    var rate by remember { mutableStateOf("UI") }
    var monitorElapsedMs by remember { mutableLongStateOf(0L) }
    var sampleCount by remember { mutableIntStateOf(0) }
    val histories = remember { List(3) { mutableStateListOf<Float>() } }
    var lastValues by remember { mutableStateOf(floatArrayOf()) }
    var accuracy by remember { mutableIntStateOf(0) }

    LaunchedEffect(selected, monitoring, rate) {
        histories.forEach { it.clear() }
        lastValues = floatArrayOf()
        sampleCount = 0
        monitorElapsedMs = 0
        if (!monitoring || selected == null) return@LaunchedEffect
        val delay = SensorHelper.delayUsForRate(rate)
        SensorHelper.observe(context, selected!!.type, delay).collectLatest { sample ->
            lastValues = sample.values
            accuracy = sample.accuracy
            monitorElapsedMs = sample.elapsedMs
            sampleCount++
            sample.values.forEachIndexed { i, v ->
                if (i < histories.size) {
                    histories[i].add(v)
                    while (histories[i].size > MAX_POINTS) histories[i].removeAt(0)
                }
            }
        }
    }

    ScreenScaffold(title = "Sensor Monitor", onBack = onBack) {
        if (sensors.isEmpty()) {
            NotSupportedMessage("No supported sensors")
            return@ScreenScaffold
        }

        FcSectionTitle("Select sensor")
        sensors.forEach { s ->
            val sel = selected?.type == s.type
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .border(2.dp, if (sel) c.primary else c.border, RectangleShape)
                    .background(if (sel) c.primary.copy(alpha = 0.12f) else c.surface)
                    .clickable {
                        if (!monitoring) selected = s
                    }
                    .padding(10.dp)
            ) {
                Column(Modifier.weight(1f)) {
                    Text(s.name.uppercase(), color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("${s.vendor} · ${s.unit}", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                }
            }
        }

        selected?.let { s ->
            FcSectionTitle("Sensor info")
            FcListPanel(
                listOf(
                    "Name" to s.name,
                    "Vendor" to s.vendor,
                    "Version" to s.version.toString(),
                    "Unit" to s.unit.ifBlank { "—" },
                    "Max range" to String.format(Locale.US, "%.3f", s.maxRange),
                    "Resolution" to String.format(Locale.US, "%.6f", s.resolution),
                    "Power" to String.format(Locale.US, "%.2f mA", s.power),
                    "Min delay" to "${s.minDelayUs} µs"
                )
            )

            FcSectionTitle("Live readings")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FcButton(if (monitoring) "Pause" else "Start", primary = true, onClick = { monitoring = !monitoring })
                FcButton("Reset", onClick = { histories.forEach { it.clear() } })
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("Fast", "Game", "UI", "Normal").forEach { r ->
                    FcButton(r, primary = rate == r, onClick = { if (!monitoring) rate = r })
                }
            }
            Spacer(Modifier.height(8.dp))

            if (lastValues.isNotEmpty()) {
                val labels = if (s.axes >= 3) listOf("X", "Y", "Z") else listOf("Value")
                FcListPanel(
                    labels.take(lastValues.size).mapIndexed { i, lab ->
                        lab to String.format(Locale.US, "%.4f %s", lastValues[i], s.unit)
                    } + listOf(
                        "Accuracy" to SensorHelper.accuracyLabel(accuracy),
                        "Samples" to sampleCount.toString(),
                        "Duration" to String.format(java.util.Locale.US, "%.1f s", monitorElapsedMs / 1000.0),
                        "State" to if (monitoring) "LIVE" else "PAUSED"
                    )
                )
            } else {
                Text(
                    if (monitoring) "Waiting for samples…" else "Start monitoring to see values",
                    color = c.text2,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp
                )
            }

            Spacer(Modifier.height(8.dp))
            val series = histories.take(s.axes).map { it.toList() }
            LcdGraph(series = series, heightDp = 140)
        }
    }
}
