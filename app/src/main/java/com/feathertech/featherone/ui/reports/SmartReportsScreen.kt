package com.feathertech.featherone.ui.reports

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.diagnostics.DiagnosticHistoryRepository
import com.feathertech.featherone.health.HealthHistoryRepository
import com.feathertech.featherone.health.HealthRules
import com.feathertech.featherone.performance.PerformanceSampler
import com.feathertech.featherone.reports.SmartReport
import com.feathertech.featherone.reports.SmartReportBuilder
import com.feathertech.featherone.reports.SmartReportRepository
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SmartReportsScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val reportRepo = remember { SmartReportRepository(context) }
    val diagRepo = remember { DiagnosticHistoryRepository(context) }
    val healthRepo = remember { HealthHistoryRepository(context) }
    var reports by remember { mutableStateOf<List<SmartReport>>(emptyList()) }
    var selected by remember { mutableStateOf<SmartReport?>(null) }
    var compareId by remember { mutableStateOf<String?>(null) }
    var exportPayload by remember { mutableStateOf<Pair<String, String>?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    val createDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val payload = exportPayload
        if (uri != null && payload != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(payload.second.toByteArray(Charsets.UTF_8))
                        }
                    }
                    message = "Exported ${payload.first}"
                } catch (e: Exception) {
                    message = "Export failed: ${e.message}"
                }
            }
        }
    }

    LaunchedEffect(Unit) { reports = reportRepo.list() }

    ScreenScaffold(title = "Smart Reports", onBack = onBack) {
        FcButton("Generate Report", primary = true, onClick = {
            scope.launch {
                val scan = diagRepo.list().firstOrNull()
                val sample = PerformanceSampler.sample(context)
                val hist = healthRepo.list()
                val health = hist.firstOrNull()
                    ?: HealthRules.assess(scan?.findings ?: emptyList(), sample, healthRepo.recentWarningCount(hist))
                val r = SmartReportBuilder.build(context, scan, sample, health)
                reportRepo.save(r)
                reports = reportRepo.list()
                selected = r
                message = "Report ${r.id} saved"
            }
        })
        message?.let {
            Text(it, color = c.ok, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }
        FcSectionTitle("History")
        reports.forEach { r ->
            val t = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(r.timestampMs))
            FcButton("$t · ${r.healthOverall} · ${r.id}", onClick = { selected = r })
        }
        selected?.let { r ->
            FcSectionTitle("Selected ${r.id}")
            FcListPanel(
                listOf(
                    "Device" to "${r.manufacturer} ${r.deviceModel}",
                    "Health" to "${r.healthOverall} / ${r.healthScore ?: "n/a"}",
                    "Diag" to r.diagnosticSummary,
                    "Perf" to r.performanceSummary
                )
            )
            if (r.warnings.isNotEmpty()) {
                Text("Warnings: ${r.warnings.joinToString()}", color = c.warn, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
            }
            Spacer(Modifier.height(6.dp))
            FcButton("Export TXT", onClick = {
                exportPayload = "txt" to SmartReportBuilder.toTxt(r)
                createDoc.launch("featherone_report_${r.id}.txt")
            })
            FcButton("Export JSON", onClick = {
                exportPayload = "json" to SmartReportBuilder.toJson(r)
                createDoc.launch("featherone_report_${r.id}.json")
            })
            FcButton("Export CSV", onClick = {
                exportPayload = "csv" to SmartReportBuilder.toCsv(r)
                createDoc.launch("featherone_report_${r.id}.csv")
            })
            if (compareId == null) {
                FcButton("Mark for compare", onClick = { compareId = r.id })
            } else if (compareId != r.id) {
                val other = reports.find { it.id == compareId }
                if (other != null) {
                    FcSectionTitle("Compare ${other.id} vs ${r.id}")
                    FcListPanel(
                        listOf(
                            "Health" to "${other.healthOverall} → ${r.healthOverall}",
                            "Score" to "${other.healthScore ?: "n/a"} → ${r.healthScore ?: "n/a"}",
                            "Warnings" to "${other.warnings.size} → ${r.warnings.size}"
                        )
                    )
                }
                FcButton("Clear compare", onClick = { compareId = null })
            }
        }
    }
}
