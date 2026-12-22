package com.feathertech.featherone.ui.sensors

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
import com.feathertech.featherone.domain.model.SensorMeta
import com.feathertech.featherone.hardware.SensorHelper
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

private const val MAX_POINTS = 100

private class AxisStats {
    var min = Float.POSITIVE_INFINITY
    var max = Float.NEGATIVE_INFINITY
    var sum = 0.0
    var count = 0
    fun add(v: Float) {
        min = min(min, v)
        max = max(max, v)
        sum += v
        count++
    }
    fun avg(): Float = if (count == 0) 0f else (sum / count).toFloat()
    fun reset() {
        min = Float.POSITIVE_INFINITY
        max = Float.NEGATIVE_INFINITY
        sum = 0.0
        count = 0
    }
}

@Composable
fun SensorMonitorScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sensors = remember { SensorHelper.listSensors(context) }
    val selectedIds = remember { mutableStateListOf<Int>() }
    var monitoring by remember { mutableStateOf(false) }
    var rate by remember { mutableStateOf("UI") }
    var zoom by remember { mutableFloatStateOf(1f) }
    val histories = remember { mutableStateMapOf<Int, List<MutableList<Float>>>() }
    val lastValues = remember { mutableStateMapOf<Int, FloatArray>() }
    val stats = remember { mutableStateMapOf<Int, List<AxisStats>>() }
    var sampleCount by remember { mutableIntStateOf(0) }
    var monitorElapsedMs by remember { mutableLongStateOf(0L) }
    var observedHz by remember { mutableFloatStateOf(0f) }
    var jobs by remember { mutableStateOf<List<Job>>(emptyList()) }
    var sampleTimes by remember { mutableStateOf(listOf<Long>()) }

    fun clearStats() {
        stats.values.forEach { axes -> axes.forEach { it.reset() } }
        histories.values.forEach { series -> series.forEach { it.clear() } }
        sampleCount = 0
        monitorElapsedMs = 0
        observedHz = 0f
        sampleTimes = emptyList()
    }

    fun stopMonitoring() {
        jobs.forEach { it.cancel() }
        jobs = emptyList()
        monitoring = false
    }

    fun startMonitoring() {
        if (selectedIds.isEmpty()) return
        stopMonitoring()
        clearStats()
        monitoring = true
        val delay = SensorHelper.delayUsForRate(rate)
        val started = System.nanoTime()
        val newJobs = selectedIds.map { type ->
            val meta = sensors.find { it.type == type }
            val axes = meta?.axes ?: 3
            histories[type] = List(axes) { mutableStateListOf() }
            stats[type] = List(axes) { AxisStats() }
            scope.launch {
                SensorHelper.observe(context, type, delay).collectLatest { sample ->
                    if (!monitoring) return@collectLatest
                    lastValues[type] = sample.values
                    monitorElapsedMs = (System.nanoTime() - started) / 1_000_000L
                    sampleCount++
                    val now = System.currentTimeMillis()
                    sampleTimes = (sampleTimes + now).takeLast(20)
                    if (sampleTimes.size >= 2) {
                        val dt = (sampleTimes.last() - sampleTimes.first()).coerceAtLeast(1)
                        observedHz = (sampleTimes.size - 1) * 1000f / dt
                    }
                    sample.values.forEachIndexed { i, v ->
                        stats[type]?.getOrNull(i)?.add(v)
                        val hist = histories[type]?.getOrNull(i) ?: return@forEachIndexed
                        hist.add(v)
                        while (hist.size > MAX_POINTS) hist.removeAt(0)
                    }
                }
            }
        }
        jobs = newJobs
    }

    DisposableEffect(Unit) {
        onDispose { stopMonitoring() }
    }

    ScreenScaffold(title = "Sensor Lab", onBack = onBack) {
        if (sensors.isEmpty()) {
            NotSupportedMessage("No supported sensors")
            return@ScreenScaffold
        }

        FcSectionTitle("Select sensors (multi)")
        sensors.forEach { s ->
            val sel = s.type in selectedIds
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .border(2.dp, if (sel) c.primary else c.border, RectangleShape)
                    .background(if (sel) c.primary.copy(alpha = 0.12f) else c.surface)
                    .clickable(enabled = !monitoring) {
                        if (sel) selectedIds.remove(s.type) else selectedIds.add(s.type)
                    }
                    .padding(8.dp)
            ) {
                Text(
                    "${if (sel) "●" else "○"} ${s.name.uppercase()}",
                    color = c.text,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp
                )
            }
        }

        FcSectionTitle("Controls")
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("Fast", "Game", "UI", "Normal").forEach { r ->
                FcButton(r, primary = rate == r, onClick = { if (!monitoring) rate = r })
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!monitoring) {
                FcButton("Start", primary = true, onClick = { startMonitoring() })
            } else {
                FcButton("Pause", onClick = { stopMonitoring(); monitoring = false })
            }
            FcButton("Stop", onClick = { stopMonitoring(); clearStats() })
            FcButton("Clear stats", onClick = { clearStats() })
            FcButton(if (zoom < 1.5f) "Zoom+" else "Zoom reset", onClick = {
                zoom = if (zoom < 1.5f) 2f else 1f
            })
        }

        FcListPanel(
            listOf(
                "State" to if (monitoring) "LIVE" else "STOPPED",
                "Sensors" to selectedIds.size.toString(),
                "Samples" to sampleCount.toString(),
                "Duration" to String.format(Locale.US, "%.1f s", monitorElapsedMs / 1000.0),
                "Observed rate" to String.format(Locale.US, "%.1f Hz", observedHz)
            )
        )

        selectedIds.forEach { type ->
            val meta = sensors.find { it.type == type } ?: return@forEach
            FcSectionTitle(meta.name)
            FcListPanel(
                listOf(
                    "Vendor" to meta.vendor,
                    "Unit" to meta.unit.ifBlank { "—" },
                    "Resolution" to String.format(Locale.US, "%.6f", meta.resolution),
                    "Max range" to String.format(Locale.US, "%.3f", meta.maxRange)
                )
            )
            val vals = lastValues[type]
            if (vals != null) {
                val labels = if (meta.axes >= 3) listOf("X", "Y", "Z") else listOf("Value")
                val rows = labels.take(vals.size).mapIndexed { i, lab ->
                    val st = stats[type]?.getOrNull(i)
                    lab to String.format(
                        Locale.US, "%.4f  min=%.3f max=%.3f avg=%.3f",
                        vals[i],
                        st?.min?.takeIf { it.isFinite() } ?: 0f,
                        st?.max?.takeIf { it.isFinite() } ?: 0f,
                        st?.avg() ?: 0f
                    )
                }
                FcListPanel(rows)
            }
            val series = histories[type]?.map { it.toList() } ?: emptyList()
            if (series.isNotEmpty()) {
                val display = if (zoom > 1.5f) series.map { it.takeLast(MAX_POINTS / 2) } else series
                LcdGraph(series = display, heightDp = 100)
            }
        }
    }
}
