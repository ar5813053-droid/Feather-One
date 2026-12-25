package com.feathertech.featherone.health

enum class HealthStatus {
    HEALTHY, GOOD, WARNING, CRITICAL, UNKNOWN
}

data class HealthComponent(
    val id: String,
    val title: String,
    val status: HealthStatus,
    val summary: String,
    val evidence: List<String>,
    val recommendations: List<String>
)

data class HealthAssessment(
    val id: String,
    val timestampMs: Long,
    val overall: HealthStatus,
    val score: Int?, // null when insufficient reliable data
    val components: List<HealthComponent>,
    val notes: List<String>
)
