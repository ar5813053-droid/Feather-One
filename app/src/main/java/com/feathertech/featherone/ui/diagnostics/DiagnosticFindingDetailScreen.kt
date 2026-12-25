package com.feathertech.featherone.ui.diagnostics

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.diagnostics.DiagnosticFinding
import com.feathertech.featherone.diagnostics.DiagnosticThresholds
import com.feathertech.featherone.ui.components.FcListPanel
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.theme.LocalFeatherColors

@Composable
fun DiagnosticFindingDetailScreen(
    finding: DiagnosticFinding,
    onBack: () -> Unit
) {
    val c = LocalFeatherColors.current
    ScreenScaffold(title = finding.category.label, onBack = onBack) {
        Text(finding.title, color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(
            "Status: ${finding.status.name} · ${finding.durationMs} ms",
            color = statusColor(finding.status, c),
            fontFamily = FontFamily.Monospace, fontSize = 12.sp
        )
        if (DiagnosticThresholds.isPartialAvailability(finding.metrics.map { it.status })) {
            Text(
                DiagnosticThresholds.PARTIAL_NOTE,
                color = c.warn,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
        }
        finding.errorMessage?.let {
            Text("Error: $it", color = c.err, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }
        Spacer(Modifier.height(8.dp))
        FcSectionTitle("Metrics")
        finding.metrics.forEach { m ->
            val value = buildString {
                append(m.valueText)
                if (m.isEstimate) append(" (estimate)")
            }
            FcListPanel(
                listOf(
                    m.label to value,
                    "Status" to m.status.name
                )
            )
            m.detail?.let {
                Text(it, color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
