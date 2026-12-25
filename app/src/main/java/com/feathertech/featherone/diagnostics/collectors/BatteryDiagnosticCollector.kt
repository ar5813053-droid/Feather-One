package com.feathertech.featherone.diagnostics.collectors

import android.content.Context
import com.feathertech.featherone.diagnostics.DiagnosticCategory
import com.feathertech.featherone.diagnostics.DiagnosticCollector
import com.feathertech.featherone.diagnostics.DiagnosticFinding
import com.feathertech.featherone.diagnostics.DiagnosticMetric
import com.feathertech.featherone.diagnostics.DiagnosticStatus
import com.feathertech.featherone.diagnostics.DiagnosticThresholds
import com.feathertech.featherone.hardware.BatteryMonitor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive

class BatteryDiagnosticCollector : DiagnosticCollector {
    override val category = DiagnosticCategory.BATTERY
    override val label = "Battery"

    override suspend fun collect(context: Context, scope: CoroutineScope): DiagnosticFinding {
        val start = System.currentTimeMillis()
        return try {
            if (!scope.isActive) {
                return DiagnosticFinding(category, "Battery Diagnostics", DiagnosticStatus.WARNING,
                    emptyList(), 0, "Cancelled")
            }
            val s = BatteryMonitor.snapshot(context)
            val metrics = mutableListOf<DiagnosticMetric>()
            metrics += DiagnosticMetric(
                "percent", "Percentage",
                if (s.percent >= 0) "${s.percent}%" else "Unavailable",
                DiagnosticThresholds.obtained(s.percent >= 0)
            )
            metrics += DiagnosticMetric("status", "Charging state", s.status, DiagnosticStatus.PASS)
            metrics += DiagnosticMetric("plugged", "Plugged source", s.plugged, DiagnosticStatus.PASS)
            val tempStatus = DiagnosticThresholds.batteryTempStatus(s.temperatureC)
            metrics += DiagnosticMetric(
                "temp", "Temperature",
                s.temperatureC?.let { String.format("%.1f °C", it) } ?: "Unavailable",
                tempStatus,
                detail = if (tempStatus == DiagnosticStatus.WARNING) "Above 45 °C" else null
            )
            metrics += DiagnosticMetric(
                "voltage", "Voltage",
                s.voltageMv?.let { "$it mV" } ?: "Unavailable",
                DiagnosticThresholds.obtained(s.voltageMv != null)
            )
            metrics += DiagnosticMetric(
                "current", "Current",
                BatteryMonitor.formatCurrent(s.currentUa),
                DiagnosticThresholds.obtained(s.currentUa != null),
                detail = "BatteryManager CURRENT_NOW when exposed"
            )
            metrics += DiagnosticMetric(
                "charge_counter", "Charge counter",
                s.chargeCounter?.toString() ?: "Unavailable",
                DiagnosticThresholds.obtained(s.chargeCounter != null)
            )
            val healthStatus = DiagnosticThresholds.batteryHealthStatus(s.health)
            metrics += DiagnosticMetric(
                "health", "Health",
                s.health,
                healthStatus,
                detail = when (healthStatus) {
                    DiagnosticStatus.FAIL -> "Explicit fault reported by Android"
                    DiagnosticStatus.UNAVAILABLE -> "Health not reported"
                    else -> null
                }
            )
            metrics += DiagnosticMetric(
                "power", "Power (estimate)",
                BatteryMonitor.formatPower(s.powerMw),
                if (s.powerMw != null) DiagnosticStatus.PASS else DiagnosticStatus.UNAVAILABLE,
                detail = "Estimated from |current| × voltage; not a calibrated instrument",
                isEstimate = true
            )
            metrics += DiagnosticMetric(
                "cycle", "Cycle count", "Unavailable", DiagnosticStatus.UNAVAILABLE,
                detail = "Not exposed by public Android APIs on most devices"
            )
            DiagnosticFinding(
                category, "Battery Diagnostics",
                DiagnosticThresholds.aggregate(metrics.map { it.status }),
                metrics, System.currentTimeMillis() - start
            )
        } catch (e: Exception) {
            DiagnosticFinding(category, "Battery Diagnostics", DiagnosticStatus.ERROR, emptyList(),
                System.currentTimeMillis() - start, e.message)
        }
    }
}
