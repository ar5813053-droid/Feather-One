package com.feathertech.featherone.ui.diagnostics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.diagnostics.DiagnosticScanReport
import com.feathertech.featherone.diagnostics.DiagnosticThresholds
import com.feathertech.featherone.ui.components.FcListPanel
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiagnosticResultsScreen(
    report: DiagnosticScanReport,
    onOpenCategory: (String) -> Unit,
    onBack: () -> Unit
) {
    val c = LocalFeatherColors.current
    val t = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(report.finishedAtMs))
    ScreenScaffold(title = "Scan Results", onBack = onBack) {
        FcListPanel(
            listOf(
                "Overall" to report.overallStatus.name,
                "Finished" to t,
                "Cancelled" to report.cancelled.toString(),
                "Device" to report.deviceModel,
                "Android" to report.androidRelease,
                "App" to report.appVersion
            )
        )
        if (report.cancelled) {
            Text(
                "Scan was cancelled — results are partial.",
                color = c.warn, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp
            )
        }
        FcSectionTitle("Categories")
        report.findings.forEach { f ->
            val statuses = f.metrics.map { it.status }
            val partial = DiagnosticThresholds.isPartialAvailability(statuses)
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .border(2.dp, c.border, RectangleShape)
                    .background(c.surface)
                    .clickable { onOpenCategory(f.category.name) }
                    .padding(10.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(f.category.label.uppercase(), color = c.text, fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(f.status.name, color = statusColor(f.status, c), fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
                if (partial) {
                    Text(
                        DiagnosticThresholds.PARTIAL_NOTE,
                        color = c.warn,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}
