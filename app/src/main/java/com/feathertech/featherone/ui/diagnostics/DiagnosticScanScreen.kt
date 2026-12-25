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
import com.feathertech.featherone.diagnostics.DiagnosticReportCache
import com.feathertech.featherone.diagnostics.DiagnosticScanEngine
import com.feathertech.featherone.diagnostics.DiagnosticScanReport
import com.feathertech.featherone.ui.components.FcButton
import com.feathertech.featherone.ui.components.FcListPanel
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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

    var phase by remember { mutableStateOf("Ready") }
    var errorText by remember { mutableStateOf<String?>(null) }
    var finished by remember { mutableStateOf(false) }

    // Start only after first frame so scaffold is painted; never restart on recomposition.
    LaunchedEffect(Unit) {
        phase = "Starting"
        delay(50)
        try {
            phase = "Scanning"
            engine.start(context, scope, appVersion = "1.6.1") { report ->
                scope.launch {
                    try {
                        phase = if (report.cancelled) "Cancelled" else "Saving"
                        DiagnosticReportCache.put(report)
                        withContext(Dispatchers.IO) {
                            history.save(report)
                        }
                        finished = true
                        phase = "Done"
                        onFinished(report)
                    } catch (e: Exception) {
                        errorText = e.message ?: "Failed to save/open results"
                        DiagnosticReportCache.put(report)
                        finished = true
                        onFinished(report)
                    }
                }
            }
        } catch (e: Exception) {
            errorText = e.message ?: "Failed to start scan"
            phase = "Error"
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!finished) {
                engine.cancel()
            }
        }
    }

    ScreenScaffold(
        title = "Device Scan",
        onBack = {
            engine.cancel()
            onBack()
        }
    ) {
        FcSectionTitle("Status")
        FcListPanel(
            listOf(
                "Phase" to phase,
                "Step" to "${progress.currentIndex} / ${progress.total}",
                "Collector" to progress.currentLabel.ifBlank { "—" },
                "Engine" to if (running) "RUNNING" else "IDLE"
            )
        )

        Text(
            "Scan UI is active. Collectors run offline with timeouts.",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )

        errorText?.let { err ->
            Spacer(Modifier.height(8.dp))
            Text(
                "Error: $err",
                color = c.err,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }

        Spacer(Modifier.height(12.dp))
        FcButton(
            text = if (running) "Cancel" else "Back",
            primary = true,
            onClick = {
                if (running) {
                    engine.cancel()
                    phase = "Cancelling"
                } else {
                    onBack()
                }
            }
        )
    }
}
