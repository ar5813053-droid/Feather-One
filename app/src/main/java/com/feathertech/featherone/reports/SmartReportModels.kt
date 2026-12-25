package com.feathertech.featherone.reports

data class SmartReport(
    val id: String,
    val timestampMs: Long,
    val appVersion: String,
    val deviceModel: String,
    val manufacturer: String,
    val androidRelease: String,
    val diagnosticSummary: String,
    val performanceSummary: String,
    val healthOverall: String,
    val healthScore: Int?,
    val warnings: List<String>,
    val unavailable: List<String>,
    val recommendations: List<String>,
    val rawJsonExtra: String = ""
)
