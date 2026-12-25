package com.feathertech.featherone.ui.health

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.feathertech.featherone.diagnostics.DiagnosticHistoryRepository
import com.feathertech.featherone.health.HealthHistoryRepository
import com.feathertech.featherone.health.HealthRules
import com.feathertech.featherone.health.HealthStatus
import com.feathertech.featherone.performance.PerformanceSampler
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.launch

@Composable
fun HardwareHealthScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val healthRepo = remember { HealthHistoryRepository(context) }
    val diagRepo = remember { DiagnosticHistoryRepository(context) }
    var assessment by remember { mutableStateOf(healthRepo.let { null as com.feathertech.featherone.health.HealthAssessment? }) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        assessment = healthRepo.list().firstOrNull()
    }

    ScreenScaffold(title = "Hardware Health", onBack = onBack) {
        Text(
            "Evidence-based. Unavailable metrics are not failures.",
            color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp
        )
        FcButton("Assess Now", primary = true, onClick = {
            if (busy) return@FcButton
            busy = true
            scope.launch {
                val history = healthRepo.list()
                val warnings = healthRepo.recentWarningCount(history)
                val scan = diagRepo.list().firstOrNull()
                val sample = PerformanceSampler.sample(context)
                val a = HealthRules.assess(scan?.findings ?: emptyList(), sample, warnings)
                healthRepo.save(a)
                assessment = a
                busy = false
            }
        })
        assessment?.let { a ->
            FcSectionTitle("Overall")
            FcListPanel(
                listOf(
                    "Status" to a.overall.name,
                    "Score" to (a.score?.toString() ?: "n/a (insufficient data)"),
                    "Components" to a.components.size.toString()
                )
            )
            a.notes.forEach {
                Text(it, color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
            }
            FcSectionTitle("Components")
            a.components.forEach { comp ->
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp)
                        .border(2.dp, c.border, RectangleShape).background(c.surface).padding(8.dp)
                ) {
                    Text("${comp.title} · ${comp.status.name}", color = statusColorHealth(comp.status, c),
                        fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(comp.summary, color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    comp.recommendations.take(2).forEach {
                        Text("→ $it", color = c.text, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    }
                }
            }
        } ?: Text("No assessment yet.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
    }
}

private fun statusColorHealth(s: HealthStatus, c: com.feathertech.featherone.ui.theme.FeatherColors) = when (s) {
    HealthStatus.HEALTHY, HealthStatus.GOOD -> c.ok
    HealthStatus.WARNING -> c.warn
    HealthStatus.CRITICAL -> c.err
    HealthStatus.UNKNOWN -> c.text2
}
