package com.feathertech.featherone.ui.battery

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.data.BatterySession
import com.feathertech.featherone.data.BatterySessionRepository
import com.feathertech.featherone.hardware.BatteryMonitor
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.delay
import java.util.Locale

private const val MAX_POINTS = 180

@Composable
fun BatteryLabScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val sessionRepo = remember { BatterySessionRepository(context) }
    var monitoring by remember { mutableStateOf(false) }
    var rangeMin by remember { mutableIntStateOf(5) }
    val pctHist = remember { mutableStateListOf<Float>() }
    val tempHist = remember { mutableStateListOf<Float>() }
    val voltHist = remember { mutableStateListOf<Float>() }
    val currHist = remember { mutableStateListOf<Float>() }
    val powerHist = remember { mutableStateListOf<Float>() }
    var snap by remember { mutableStateOf(BatteryMonitor.snapshot(context)) }
    var sessionActive by remember { mutableStateOf(false) }
    // fix - use BatterySnapshot
    var sessionStartSnap by remember { mutableStateOf<com.feathertech.featherone.hardware.BatterySnapshot?>(null) }
    var sessionStartMs by remember { mutableLongStateOf(0L) }
    var status by remember { mutableStateOf("") }
    var sessions by remember { mutableStateOf(sessionRepo.list()) }

    val maxPts = when (rangeMin) {
        1 -> 60
        5 -> 150
        15 -> MAX_POINTS
        else -> MAX_POINTS
    }

    LaunchedEffect(monitoring) {
        while (monitoring) {
            val s = BatteryMonitor.snapshot(context)
            snap = s
            if (s.percent >= 0) {
                pctHist.add(s.percent.toFloat()); while (pctHist.size > maxPts) pctHist.removeAt(0)
            }
            s.temperatureC?.let { tempHist.add(it); while (tempHist.size > maxPts) tempHist.removeAt(0) }
            s.voltageMv?.let { voltHist.add(it.toFloat()); while (voltHist.size > maxPts) voltHist.removeAt(0) }
            s.currentUa?.let { currHist.add((it / 1000.0).toFloat()); while (currHist.size > maxPts) currHist.removeAt(0) }
            s.powerMw?.let { powerHist.add(it.toFloat()); while (powerHist.size > maxPts) powerHist.removeAt(0) }
            delay(2000)
        }
    }
    DisposableEffect(Unit) { onDispose { monitoring = false } }

    fun clearGraphs() {
        pctHist.clear(); tempHist.clear(); voltHist.clear(); currHist.clear(); powerHist.clear()
    }

    ScreenScaffold(title = "Battery Lab", onBack = onBack) {
        FcSectionTitle("Live readings")
        FcListPanel(
            listOf(
                "Percent" to if (snap.percent >= 0) "${snap.percent}%" else "Unavailable",
                "Status" to snap.status,
                "Health" to snap.health,
                "Temperature" to (snap.temperatureC?.let { "%.1f °C".format(it) } ?: "Unavailable"),
                "Voltage" to (snap.voltageMv?.let { "$it mV" } ?: "Unavailable"),
                "Technology" to (snap.technology ?: "Unavailable"),
                "Source" to snap.plugged,
                "Current" to BatteryMonitor.formatCurrent(snap.currentUa),
                "Avg current" to BatteryMonitor.formatCurrent(snap.avgCurrentUa),
                "Charge counter" to (snap.chargeCounter?.toString() ?: "Unavailable"),
                "Power (est.)" to BatteryMonitor.formatPower(snap.powerMw),
                "Present" to if (snap.present) "Yes" else "No",
                "Capacity mAh" to (snap.capacityMah?.toString() ?: "Unavailable"),
                "Cycle count" to "Unavailable"
            )
        )

        FcSectionTitle("Monitoring")
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(1 to "1m", 5 to "5m", 15 to "15m", 30 to "30m").forEach { (m, lab) ->
                FcButton(lab, primary = rangeMin == m, onClick = { rangeMin = m })
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton(if (monitoring) "Pause" else "Start", primary = true, onClick = { monitoring = !monitoring })
            FcButton("Clear graphs", onClick = { clearGraphs() })
        }

        if (pctHist.isNotEmpty()) {
            FcSectionTitle("Percent")
            LcdGraph(listOf(pctHist.toList()), heightDp = 70, yMin = 0f, yMax = 100f)
        }
        if (tempHist.isNotEmpty()) {
            FcSectionTitle("Temperature °C")
            LcdGraph(listOf(tempHist.toList()), heightDp = 60)
        }
        if (voltHist.isNotEmpty()) {
            FcSectionTitle("Voltage mV")
            LcdGraph(listOf(voltHist.toList()), heightDp = 60)
        }
        if (currHist.isNotEmpty()) {
            FcSectionTitle("Current mA (signed as reported)")
            LcdGraph(listOf(currHist.toList()), heightDp = 60)
        }
        if (powerHist.isNotEmpty()) {
            FcSectionTitle("Power estimate mW")
            LcdGraph(listOf(powerHist.toList()), heightDp = 60)
            Text("Power is estimated from voltage × |current|; not a calibrated instrument.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
        }

        FcSectionTitle("Charging session")
        if (!sessionActive) {
            FcButton("Start session", primary = true, onClick = {
                sessionStartSnap = BatteryMonitor.snapshot(context)
                sessionStartMs = System.currentTimeMillis()
                sessionActive = true
                status = "Session started"
            })
        } else {
            val start = sessionStartSnap
            val now = snap
            if (start != null) {
                val gained = now.percent - start.percent
                val dur = System.currentTimeMillis() - sessionStartMs
                FcListPanel(
                    listOf(
                        "Start %" to "${start.percent}%",
                        "Now %" to "${now.percent}%",
                        "Gained" to "$gained%",
                        "Duration" to String.format(Locale.US, "%.1f min", dur / 60000.0),
                        "Note" to "Rate is approximate only"
                    )
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FcButton("Stop & save", primary = true, onClick = {
                    val start = sessionStartSnap ?: return@FcButton
                    val end = BatteryMonitor.snapshot(context)
                    val s = BatterySession(
                        id = BatterySessionRepository.newId(),
                        startMs = sessionStartMs,
                        endMs = System.currentTimeMillis(),
                        startPercent = start.percent,
                        endPercent = end.percent,
                        startTempC = start.temperatureC,
                        endTempC = end.temperatureC,
                        startVoltageMv = start.voltageMv,
                        endVoltageMv = end.voltageMv,
                        plugged = end.plugged
                    )
                    sessionRepo.save(s)
                    sessions = sessionRepo.list()
                    sessionActive = false
                    status = "Session saved (estimate only)"
                })
                FcButton("Cancel", onClick = { sessionActive = false; status = "Session cancelled" })
            }
        }

        FcSectionTitle("Diagnostics")
        val warnings = buildList {
            if (snap.health == "Overheat" || (snap.temperatureC != null && snap.temperatureC > 45f))
                add("High temperature reported")
            if (snap.currentUa == null) add("Current sensor unavailable on this device/API")
            if (snap.voltageMv == null) add("Voltage unavailable")
            add("Health: ${snap.health}")
            add("Charging source: ${snap.plugged}")
        }
        warnings.forEach {
            Text("• $it", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }

        FcSectionTitle("Session history")
        if (sessions.isEmpty()) {
            Text("No saved sessions.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        } else {
            sessions.take(8).forEach { s ->
                Text(
                    "${s.startPercent}%→${s.endPercent}%  ${s.percentGained}%  ${"%.1f".format(s.durationMs / 60000.0)} min  ~${"%.1f".format(s.avgRatePerHour)} %/h",
                    color = c.text, fontFamily = FontFamily.Monospace, fontSize = 11.sp
                )
            }
        }
        if (status.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(status, color = c.ok, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}
