package com.feathertech.featherone.ui.diagnostics

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.diagnostics.DiagnosticHistoryRepository
import com.feathertech.featherone.diagnostics.DiagnosticScanReport
import com.feathertech.featherone.diagnostics.DiagnosticStatus
import com.feathertech.featherone.ui.components.FcButton
import com.feathertech.featherone.ui.components.FcListPanel
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiagnosticsEngineScreen(
    onStartScan: () -> Unit,
    onHistory: () -> Unit,
    onLegacyReport: () -> Unit,
    onOpenReport: (String) -> Unit,
    onBack: () -> Unit
) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { DiagnosticHistoryRepository(context) }
    var last by remember { mutableStateOf<DiagnosticScanReport?>(null) }

    LaunchedEffect(Unit) {
        last = repo.list().firstOrNull()
    }

    ScreenScaffold(title = "Diagnostics Engine", onBack = onBack) {
        Text(
            "Offline full-device scan. Missing metrics show as Unavailable — not as failures.",
            color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        FcButton("Full Device Scan", primary = true, onClick = onStartScan)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton("History", onClick = onHistory)
            FcButton("Legacy report", onClick = onLegacyReport)
        }
        FcSectionTitle("Last scan")
        val r = last
        if (r == null) {
            Text("No scans yet.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        } else {
            val t = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(r.finishedAtMs))
            FcListPanel(
                listOf(
                    "When" to t,
                    "Overall" to r.overallStatus.name,
                    "Cancelled" to r.cancelled.toString(),
                    "Findings" to r.findings.size.toString()
                )
            )
            FcButton("Open last report", onClick = { onOpenReport(r.id) })
        }
    }
}

fun statusColor(status: DiagnosticStatus, c: com.feathertech.featherone.ui.theme.FeatherColors) = when (status) {
    DiagnosticStatus.PASS -> c.ok
    DiagnosticStatus.WARNING -> c.warn
    DiagnosticStatus.FAIL, DiagnosticStatus.ERROR -> c.err
    DiagnosticStatus.UNAVAILABLE -> c.text2
}
