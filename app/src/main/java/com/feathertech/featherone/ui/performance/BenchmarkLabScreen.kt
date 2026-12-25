package com.feathertech.featherone.ui.performance

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.performance.BenchmarkRepository
import com.feathertech.featherone.performance.BenchmarkResult
import com.feathertech.featherone.performance.BenchmarkRunner
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BenchmarkLabScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { BenchmarkRepository(context) }
    var running by remember { mutableStateOf(false) }
    var progress by remember { mutableStateOf("Idle") }
    var pct by remember { mutableIntStateOf(0) }
    var last by remember { mutableStateOf<BenchmarkResult?>(null) }
    var history by remember { mutableStateOf<List<BenchmarkResult>>(emptyList()) }
    var job by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(Unit) { history = repo.list() }

    DisposableEffect(Unit) {
        onDispose { job?.cancel() }
    }

    ScreenScaffold(title = "Benchmark Lab", onBack = onBack) {
        Text(
            "Bounded micro-tests only. Not a ranking or absolute score.",
            color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        FcButton(if (running) "Cancel" else "Run Benchmark", primary = true, onClick = {
            if (running) {
                job?.cancel()
                running = false
                progress = "Cancelled"
            } else {
                running = true
                progress = "Starting"
                pct = 0
                job = scope.launch {
                    val result = BenchmarkRunner.run(context, this) { label, p ->
                        progress = label
                        pct = p
                    }
                    last = result
                    repo.save(result)
                    history = repo.list()
                    running = false
                    progress = if (result.cancelled) "Cancelled" else "Done"
                }
            }
        })
        FcListPanel(
            listOf(
                "Progress" to progress,
                "Percent" to "$pct%"
            )
        )
        last?.let { r ->
            FcSectionTitle("Last result")
            FcListPanel(
                listOf(
                    "CPU" to "${r.cpuOpsMs} ms · ${r.cpuOpsCount} ops",
                    "Memory" to "${r.memAllocMs} ms · ${r.memBytes} B",
                    "Write" to "${r.storageWriteMs} ms",
                    "Read" to "${r.storageReadMs} ms",
                    "Cancelled" to r.cancelled.toString()
                )
            )
            Text(r.notes, color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
        }
        FcSectionTitle("History")
        if (history.isEmpty()) {
            Text("No saved results.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        } else {
            history.take(10).forEach { r ->
                val t = SimpleDateFormat("MM-dd HH:mm", Locale.US).format(Date(r.timestampMs))
                Text(
                    "$t · CPU ${r.cpuOpsMs}ms · W ${r.storageWriteMs}ms",
                    color = c.text, fontFamily = FontFamily.Monospace, fontSize = 11.sp
                )
            }
        }
    }
}
