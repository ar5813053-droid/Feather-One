package com.feathertech.featherone.ui.diagnostics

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
import com.feathertech.featherone.diagnostics.DiagnosticScanEngine
import com.feathertech.featherone.diagnostics.DiagnosticScanReport
import com.feathertech.featherone.ui.components.FcButton
import com.feathertech.featherone.ui.components.FcListPanel
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.launch

@Composable
fun DiagnosticScanScreen(
    onFinished: (DiagnosticScanReport) -> Unit,
    onBack: () -> Unit
) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val engine = remember { DiagnosticScanEngine() }
    val progress by engine.progress.collectAsState()
    val running by engine.running.collectAsState()
    val history = remember { DiagnosticHistoryRepository(context) }
    var started by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!started) {
            started = true
            engine.start(context, scope, appVersion = "1.6.1") { report ->
                scope.launch {
                    history.save(report)
                    onFinished(report)
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { engine.cancel() }
    }

    ScreenScaffold(title = "Scanning…", onBack = {
        engine.cancel()
        onBack()
    }) {
        FcSectionTitle("Progress")
        FcListPanel(
            listOf(
                "Step" to "${progress.currentIndex} / ${progress.total}",
                "Collector" to progress.currentLabel,
                "State" to if (running) "RUNNING" else "IDLE"
            )
        )
        Text(
            "Leave this screen or Cancel to stop. Partial results are kept.",
            color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp
        )
        Spacer(Modifier.height(12.dp))
        FcButton("Cancel", primary = true, onClick = {
            engine.cancel()
        })
    }
}
