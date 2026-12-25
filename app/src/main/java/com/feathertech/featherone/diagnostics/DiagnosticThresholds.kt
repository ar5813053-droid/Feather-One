package com.feathertech.featherone.diagnostics

/**
 * Pure threshold helpers — unit-testable without Android framework.
 */
object DiagnosticThresholds {

    private val severity = mapOf(
        DiagnosticStatus.PASS to 0,
        DiagnosticStatus.UNAVAILABLE to 1,
        DiagnosticStatus.WARNING to 2,
        DiagnosticStatus.ERROR to 3,
        DiagnosticStatus.FAIL to 4
    )

    fun aggregate(statuses: List<DiagnosticStatus>): DiagnosticStatus {
        if (statuses.isEmpty()) return DiagnosticStatus.UNAVAILABLE
        return statuses.maxBy { severity[it] ?: 0 }
    }

    fun storageFreeStatus(freeBytes: Long, totalBytes: Long): DiagnosticStatus {
        if (totalBytes <= 0L) return DiagnosticStatus.UNAVAILABLE
        val ratio = freeBytes.toDouble() / totalBytes.toDouble()
        return if (ratio < 0.10) DiagnosticStatus.WARNING else DiagnosticStatus.PASS
    }

    fun lowMemoryStatus(lowMemory: Boolean): DiagnosticStatus =
        if (lowMemory) DiagnosticStatus.WARNING else DiagnosticStatus.PASS

    fun batteryTempStatus(tempC: Float?): DiagnosticStatus {
        if (tempC == null) return DiagnosticStatus.UNAVAILABLE
        return if (tempC > 45f) DiagnosticStatus.WARNING else DiagnosticStatus.PASS
    }

    fun batteryHealthStatus(health: String?): DiagnosticStatus {
        if (health.isNullOrBlank() || health.equals("Unknown", true)) {
            return DiagnosticStatus.UNAVAILABLE
        }
        return when (health.uppercase()) {
            "OVERHEAT", "DEAD" -> DiagnosticStatus.FAIL
            else -> DiagnosticStatus.PASS
        }
    }

    fun obtained(valuePresent: Boolean): DiagnosticStatus =
        if (valuePresent) DiagnosticStatus.PASS else DiagnosticStatus.UNAVAILABLE
}
