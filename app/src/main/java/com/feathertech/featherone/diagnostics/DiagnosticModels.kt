package com.feathertech.featherone.diagnostics

enum class DiagnosticStatus {
    PASS,
    WARNING,
    FAIL,
    UNAVAILABLE,
    ERROR
}

enum class DiagnosticCategory(val label: String) {
    CPU("CPU"),
    RAM("RAM"),
    STORAGE("Storage"),
    BATTERY("Battery"),
    SENSORS("Sensors"),
    CONNECTIVITY("Connectivity")
}

data class DiagnosticMetric(
    val id: String,
    val label: String,
    val valueText: String,
    val status: DiagnosticStatus,
    val detail: String? = null,
    val isEstimate: Boolean = false
)

data class DiagnosticFinding(
    val category: DiagnosticCategory,
    val title: String,
    val status: DiagnosticStatus,
    val metrics: List<DiagnosticMetric>,
    val durationMs: Long,
    val errorMessage: String? = null
)

data class DiagnosticScanReport(
    val id: String,
    val startedAtMs: Long,
    val finishedAtMs: Long,
    val cancelled: Boolean,
    val findings: List<DiagnosticFinding>,
    val appVersion: String,
    val deviceModel: String,
    val androidRelease: String
) {
    val overallStatus: DiagnosticStatus
        get() = DiagnosticThresholds.aggregate(
            findings.map { it.status } +
                if (cancelled) listOf(DiagnosticStatus.WARNING) else emptyList()
        )
}

data class ScanProgress(
    val currentIndex: Int,
    val total: Int,
    val currentLabel: String
)
