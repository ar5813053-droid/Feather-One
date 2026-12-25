package com.feathertech.featherone.diagnostics

/**
 * Pure threshold helpers — unit-testable without Android framework.
 *
 * Category aggregation rules:
 * 1. All PASS → PASS
 * 2. Any WARNING → WARNING (unless FAIL/ERROR)
 * 3. Any FAIL → FAIL
 * 4. Mix of evaluated (PASS/WARNING) + UNAVAILABLE → WARNING (partial)
 * 5. All UNAVAILABLE → UNAVAILABLE
 * 6. Any ERROR → ERROR (collector/metric unexpected failure)
 *
 * UNAVAILABLE alone never forces FAIL. Missing metrics are never converted to PASS.
 */
object DiagnosticThresholds {

    fun aggregate(statuses: List<DiagnosticStatus>): DiagnosticStatus {
        if (statuses.isEmpty()) return DiagnosticStatus.UNAVAILABLE

        val hasFail = statuses.any { it == DiagnosticStatus.FAIL }
        val hasError = statuses.any { it == DiagnosticStatus.ERROR }
        val hasWarning = statuses.any { it == DiagnosticStatus.WARNING }
        val hasPass = statuses.any { it == DiagnosticStatus.PASS }
        val hasUnavailable = statuses.any { it == DiagnosticStatus.UNAVAILABLE }

        // Explicit fault takes priority
        if (hasFail) return DiagnosticStatus.FAIL
        // Unexpected failure
        if (hasError) return DiagnosticStatus.ERROR
        // Documented soft threshold exceeded
        if (hasWarning) return DiagnosticStatus.WARNING
        // Partial: some metrics obtained, some not
        if (hasPass && hasUnavailable) return DiagnosticStatus.WARNING
        // Everything unavailable
        if (hasUnavailable && !hasPass) return DiagnosticStatus.UNAVAILABLE
        // All obtained cleanly
        if (hasPass) return DiagnosticStatus.PASS

        return DiagnosticStatus.UNAVAILABLE
    }

    /** True when at least one metric is available and at least one is not. */
    fun isPartialAvailability(statuses: List<DiagnosticStatus>): Boolean {
        if (statuses.isEmpty()) return false
        val evaluated = statuses.any {
            it == DiagnosticStatus.PASS ||
                it == DiagnosticStatus.WARNING ||
                it == DiagnosticStatus.FAIL
        }
        val missing = statuses.any { it == DiagnosticStatus.UNAVAILABLE }
        return evaluated && missing
    }

    const val PARTIAL_NOTE = "Partial diagnostics: some metrics could not be accessed."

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
