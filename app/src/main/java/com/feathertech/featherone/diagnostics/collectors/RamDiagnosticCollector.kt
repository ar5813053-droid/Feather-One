package com.feathertech.featherone.diagnostics.collectors

import android.content.Context
import com.feathertech.featherone.diagnostics.DiagnosticCategory
import com.feathertech.featherone.diagnostics.DiagnosticCollector
import com.feathertech.featherone.diagnostics.DiagnosticFinding
import com.feathertech.featherone.diagnostics.DiagnosticMetric
import com.feathertech.featherone.diagnostics.DiagnosticStatus
import com.feathertech.featherone.diagnostics.DiagnosticThresholds
import com.feathertech.featherone.utils.DeviceInfoHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive

class RamDiagnosticCollector : DiagnosticCollector {
    override val category = DiagnosticCategory.RAM
    override val label = "RAM"

    override suspend fun collect(context: Context, scope: CoroutineScope): DiagnosticFinding {
        val start = System.currentTimeMillis()
        return try {
            if (!scope.isActive) {
                return DiagnosticFinding(category, "RAM Diagnostics", DiagnosticStatus.WARNING, emptyList(),
                    0, "Cancelled")
            }
            val mem = DeviceInfoHelper.getMemoryInfo(context)
            val metrics = listOf(
                DiagnosticMetric("total", "Total RAM", DeviceInfoHelper.formatBytes(mem.totalMem),
                    DiagnosticThresholds.obtained(mem.totalMem > 0)),
                DiagnosticMetric("avail", "Available RAM", DeviceInfoHelper.formatBytes(mem.availMem),
                    DiagnosticThresholds.obtained(mem.availMem > 0)),
                DiagnosticMetric("used", "Used RAM (approx.)", DeviceInfoHelper.formatBytes(mem.usedMem),
                    DiagnosticThresholds.obtained(mem.totalMem > 0),
                    detail = "Approximate: total − available", isEstimate = true),
                DiagnosticMetric("low", "Low-memory flag", if (mem.lowMemory) "true" else "false",
                    DiagnosticThresholds.lowMemoryStatus(mem.lowMemory),
                    detail = "From ActivityManager.MemoryInfo.lowMemory")
            )
            DiagnosticFinding(category, "RAM Diagnostics",
                DiagnosticThresholds.aggregate(metrics.map { it.status }),
                metrics, System.currentTimeMillis() - start)
        } catch (e: Exception) {
            DiagnosticFinding(category, "RAM Diagnostics", DiagnosticStatus.ERROR, emptyList(),
                System.currentTimeMillis() - start, e.message)
        }
    }
}
