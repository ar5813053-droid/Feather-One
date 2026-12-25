package com.feathertech.featherone.diagnostics

/**
 * In-memory cache so Results UI is never blank while waiting for disk IO.
 * History repository remains source of truth for persistence.
 */
object DiagnosticReportCache {
    @Volatile
    private var last: DiagnosticScanReport? = null
    private val byId = mutableMapOf<String, DiagnosticScanReport>()

    @Synchronized
    fun put(report: DiagnosticScanReport) {
        last = report
        byId[report.id] = report
        // keep cache bounded
        if (byId.size > 40) {
            val keys = byId.keys.toList().dropLast(30)
            keys.forEach { byId.remove(it) }
        }
    }

    @Synchronized
    fun get(id: String): DiagnosticScanReport? = byId[id] ?: last?.takeIf { it.id == id }

    @Synchronized
    fun lastOrNull(): DiagnosticScanReport? = last
}
