package com.feathertech.featherone.diagnostics

import android.content.Context
import android.os.Build
import com.feathertech.featherone.diagnostics.collectors.BatteryDiagnosticCollector
import com.feathertech.featherone.diagnostics.collectors.ConnectivityDiagnosticCollector
import com.feathertech.featherone.diagnostics.collectors.CpuDiagnosticCollector
import com.feathertech.featherone.diagnostics.collectors.RamDiagnosticCollector
import com.feathertech.featherone.diagnostics.collectors.SensorDiagnosticCollector
import com.feathertech.featherone.diagnostics.collectors.StorageDiagnosticCollector
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID

class DiagnosticScanEngine(
    private val collectors: List<DiagnosticCollector> = defaultCollectors()
) {
    private val _progress = MutableStateFlow(ScanProgress(0, collectors.size, "Idle"))
    val progress: StateFlow<ScanProgress> = _progress.asStateFlow()

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    private var job: Job? = null

    fun start(
        context: Context,
        scope: CoroutineScope,
        appVersion: String = "1.6.1",
        onFinished: (DiagnosticScanReport) -> Unit
    ) {
        if (_running.value) return
        job?.cancel()
        val appContext = context.applicationContext
        val started = System.currentTimeMillis()
        val findings = mutableListOf<DiagnosticFinding>()
        var cancelled = false
        _running.value = true
        _progress.value = ScanProgress(0, collectors.size, "Starting…")

        job = scope.launch(Dispatchers.Default) {
            try {
                collectors.forEachIndexed { index, collector ->
                    if (!isActive) {
                        cancelled = true
                        return@forEachIndexed
                    }
                    _progress.value = ScanProgress(index + 1, collectors.size, collector.label)
                    val finding = withTimeoutOrNull(COLLECTOR_TIMEOUT_MS) {
                        try {
                            collector.collect(appContext, this)
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (e: Exception) {
                            DiagnosticFinding(
                                collector.category,
                                "${collector.label} Diagnostics",
                                DiagnosticStatus.ERROR,
                                emptyList(),
                                0,
                                e.message
                            )
                        }
                    } ?: DiagnosticFinding(
                        collector.category,
                        "${collector.label} Diagnostics",
                        DiagnosticStatus.UNAVAILABLE,
                        listOf(
                            DiagnosticMetric(
                                "timeout", "Collector", "Timed out",
                                DiagnosticStatus.UNAVAILABLE,
                                detail = "Exceeded ${COLLECTOR_TIMEOUT_MS} ms"
                            )
                        ),
                        COLLECTOR_TIMEOUT_MS,
                        "Timeout"
                    )
                    findings.add(finding)
                }
                if (!isActive) cancelled = true
            } catch (_: CancellationException) {
                cancelled = true
            } finally {
                _running.value = false
                _progress.value = ScanProgress(
                    findings.size, collectors.size,
                    if (cancelled) "Cancelled" else "Done"
                )
                val report = DiagnosticScanReport(
                    id = UUID.randomUUID().toString().take(8),
                    startedAtMs = started,
                    finishedAtMs = System.currentTimeMillis(),
                    cancelled = cancelled,
                    findings = findings.toList(),
                    appVersion = appVersion,
                    deviceModel = Build.MODEL,
                    androidRelease = Build.VERSION.RELEASE
                )
                withContext(NonCancellable + Dispatchers.Main) {
                    try {
                        onFinished(report)
                    } catch (_: Exception) {
                        // UI may already be gone; report is still persisted by caller when possible
                    }
                }
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _running.value = false
    }

    companion object {
        const val COLLECTOR_TIMEOUT_MS = 4_000L

        fun defaultCollectors(): List<DiagnosticCollector> = listOf(
            CpuDiagnosticCollector(),
            RamDiagnosticCollector(),
            StorageDiagnosticCollector(),
            BatteryDiagnosticCollector(),
            SensorDiagnosticCollector(),
            ConnectivityDiagnosticCollector()
        )
    }
}
