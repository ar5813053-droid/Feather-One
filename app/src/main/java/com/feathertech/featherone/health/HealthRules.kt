package com.feathertech.featherone.health

import com.feathertech.featherone.diagnostics.DiagnosticFinding
import com.feathertech.featherone.diagnostics.DiagnosticStatus
import com.feathertech.featherone.performance.PerformanceSample

/**
 * Conservative, evidence-based health rules. Unavailable ≠ failure.
 */
object HealthRules {

    private val rank = mapOf(
        HealthStatus.HEALTHY to 0,
        HealthStatus.GOOD to 1,
        HealthStatus.UNKNOWN to 2,
        HealthStatus.WARNING to 3,
        HealthStatus.CRITICAL to 4
    )

    fun worst(statuses: List<HealthStatus>): HealthStatus {
        if (statuses.isEmpty()) return HealthStatus.UNKNOWN
        return statuses.maxBy { rank[it] ?: 0 }
    }

    fun fromDiagnostics(findings: List<DiagnosticFinding>): List<HealthComponent> {
        return findings.map { f ->
            val status = when (f.status) {
                DiagnosticStatus.PASS -> HealthStatus.HEALTHY
                DiagnosticStatus.WARNING -> HealthStatus.WARNING
                DiagnosticStatus.FAIL -> HealthStatus.CRITICAL
                DiagnosticStatus.ERROR -> HealthStatus.WARNING
                DiagnosticStatus.UNAVAILABLE -> HealthStatus.UNKNOWN
            }
            val recs = mutableListOf<String>()
            when (f.status) {
                DiagnosticStatus.WARNING -> recs += "Review ${f.category.label} metrics for partial data or elevated readings."
                DiagnosticStatus.FAIL -> recs += "Address explicit ${f.category.label} fault reported by Android."
                DiagnosticStatus.UNAVAILABLE -> recs += "No action — metrics not exposed on this device/API."
                else -> {}
            }
            HealthComponent(
                id = f.category.name,
                title = f.category.label,
                status = status,
                summary = f.title + " · " + f.status.name,
                evidence = f.metrics.take(8).map { "${it.label}: ${it.valueText} (${it.status.name})" },
                recommendations = recs
            )
        }
    }

    fun fromPerformance(sample: PerformanceSample?): HealthComponent {
        if (sample == null) {
            return HealthComponent("perf", "Performance snapshot", HealthStatus.UNKNOWN, "No sample", emptyList(), emptyList())
        }
        val evidence = mutableListOf<String>()
        var status = HealthStatus.HEALTHY
        val recs = mutableListOf<String>()
        evidence += "RAM used ${"%.1f".format(sample.ramUsedPct)}%"
        if (sample.ramUsedPct >= 90f) {
            status = HealthStatus.WARNING
            recs += "High RAM use — close unused apps."
        }
        evidence += "Storage used ${"%.1f".format(sample.storageUsedPct)}%"
        if (sample.storageUsedPct >= 90f) {
            status = worst(listOf(status, HealthStatus.WARNING))
            recs += "Low free storage — clear cache or unused files."
        }
        sample.batteryTempC?.let {
            evidence += "Battery ${"%.1f".format(it)} °C"
            if (it > 45f) {
                status = worst(listOf(status, HealthStatus.WARNING))
                recs += "Battery warm — remove case, avoid charging while gaming."
            }
            if (it > 50f) {
                status = HealthStatus.CRITICAL
                recs += "Battery very hot — stop intensive use and unplug if safe."
            }
        } ?: run { evidence += "Battery temperature unavailable" }
        evidence += "Thermal: ${sample.thermalStatus}"
        if (sample.thermalCode >= 3) { // SEVERE+
            status = worst(listOf(status, HealthStatus.WARNING))
            recs += "System thermal elevation reported."
        }
        if (sample.thermalCode >= 4) {
            status = HealthStatus.CRITICAL
        }
        return HealthComponent(
            id = "perf",
            title = "Live performance",
            status = status,
            summary = "Snapshot at ${sample.timestampMs}",
            evidence = evidence,
            recommendations = recs
        )
    }

    fun assess(
        findings: List<DiagnosticFinding>,
        sample: PerformanceSample?,
        previousWarnings: Int = 0
    ): HealthAssessment {
        val components = fromDiagnostics(findings) + fromPerformance(sample)
        val overall = worst(components.map { it.status })
        val reliable = components.count { it.status != HealthStatus.UNKNOWN }
        val score = if (reliable < 3) {
            null
        } else {
            val base = when (overall) {
                HealthStatus.HEALTHY -> 95
                HealthStatus.GOOD -> 85
                HealthStatus.WARNING -> 65
                HealthStatus.CRITICAL -> 35
                HealthStatus.UNKNOWN -> 50
            }
            (base - previousWarnings.coerceAtMost(15)).coerceIn(0, 100)
        }
        val notes = mutableListOf<String>()
        if (score == null) notes += "Health score omitted — insufficient reliable metrics."
        if (previousWarnings >= 3) notes += "Repeated warnings observed recently ($previousWarnings)."
        notes += "Unavailable metrics are not treated as hardware failure."
        return HealthAssessment(
            id = java.util.UUID.randomUUID().toString().take(8),
            timestampMs = System.currentTimeMillis(),
            overall = overall,
            score = score,
            components = components,
            notes = notes
        )
    }
}
