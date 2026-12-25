package com.feathertech.featherone.diagnostics.collectors

import android.content.Context
import android.os.Build
import com.feathertech.featherone.diagnostics.DiagnosticCategory
import com.feathertech.featherone.diagnostics.DiagnosticCollector
import com.feathertech.featherone.diagnostics.DiagnosticFinding
import com.feathertech.featherone.diagnostics.DiagnosticMetric
import com.feathertech.featherone.diagnostics.DiagnosticStatus
import com.feathertech.featherone.diagnostics.DiagnosticThresholds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive
import java.io.File

class CpuDiagnosticCollector : DiagnosticCollector {
    override val category = DiagnosticCategory.CPU
    override val label = "CPU"

    override suspend fun collect(context: Context, scope: CoroutineScope): DiagnosticFinding {
        val start = System.currentTimeMillis()
        return try {
            if (!scope.isActive) {
                return finding(emptyList(), start, cancelled = true)
            }
            val metrics = mutableListOf<DiagnosticMetric>()
            val abis = Build.SUPPORTED_ABIS.joinToString()
            metrics += DiagnosticMetric("abi", "Supported ABIs", abis.ifBlank { "Unavailable" },
                DiagnosticThresholds.obtained(abis.isNotBlank()))
            val cores = Runtime.getRuntime().availableProcessors()
            metrics += DiagnosticMetric("cores", "Logical processors", cores.toString(), DiagnosticStatus.PASS)
            metrics += DiagnosticMetric("hardware", "Build.HARDWARE", Build.HARDWARE.ifBlank { "Unavailable" },
                DiagnosticThresholds.obtained(Build.HARDWARE.isNotBlank()))
            metrics += DiagnosticMetric("board", "Build.BOARD", Build.BOARD.ifBlank { "Unavailable" },
                DiagnosticThresholds.obtained(Build.BOARD.isNotBlank()))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val soc = Build.SOC_MODEL
                metrics += DiagnosticMetric("soc", "SoC model", soc.ifBlank { "Unavailable" },
                    DiagnosticThresholds.obtained(soc.isNotBlank()))
            } else {
                metrics += DiagnosticMetric("soc", "SoC model", "Unavailable", DiagnosticStatus.UNAVAILABLE,
                    detail = "Requires API 31+")
            }
            val freq = readCpuFreqKhz()
            metrics += if (freq != null) {
                DiagnosticMetric("freq", "CPU frequency (kHz)", freq.toString(), DiagnosticStatus.PASS,
                    detail = "Read from sysfs when accessible")
            } else {
                DiagnosticMetric("freq", "CPU frequency", "Unavailable", DiagnosticStatus.UNAVAILABLE,
                    detail = "sysfs not accessible on this device/Android")
            }
            finding(metrics, start)
        } catch (e: Exception) {
            DiagnosticFinding(category, "CPU Diagnostics", DiagnosticStatus.ERROR, emptyList(),
                System.currentTimeMillis() - start, e.message)
        }
    }

    private fun finding(metrics: List<DiagnosticMetric>, start: Long, cancelled: Boolean = false) =
        DiagnosticFinding(
            category, "CPU Diagnostics",
            if (cancelled) DiagnosticStatus.WARNING else DiagnosticThresholds.aggregate(metrics.map { it.status }),
            metrics, System.currentTimeMillis() - start,
            if (cancelled) "Cancelled" else null
        )

    private fun readCpuFreqKhz(): Long? {
        val paths = listOf(
            "/sys/devices/system/cpu/cpu0/cpufreq/scaling_cur_freq",
            "/sys/devices/system/cpu/cpu0/cpufreq/cpuinfo_cur_freq"
        )
        for (p in paths) {
            try {
                val f = File(p)
                if (f.canRead()) {
                    val v = f.readText().trim().toLongOrNull()
                    if (v != null && v > 0) return v
                }
            } catch (_: Exception) { }
        }
        return null
    }
}
