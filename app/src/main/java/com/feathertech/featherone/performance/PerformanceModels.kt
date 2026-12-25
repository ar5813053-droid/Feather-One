package com.feathertech.featherone.performance

data class PerformanceSample(
    val timestampMs: Long,
    val ramUsedPct: Float,
    val ramAvailBytes: Long,
    val ramTotalBytes: Long,
    val storageUsedPct: Float,
    val storageFreeBytes: Long,
    val storageTotalBytes: Long,
    val batteryPercent: Int,
    val batteryTempC: Float?,
    val batteryVoltageMv: Int?,
    val batteryCurrentUa: Long?,
    val thermalStatus: String,
    val thermalCode: Int,
    val cpuCores: Int,
    val cpuAbis: String,
    val appUsedBytes: Long
)

data class BenchmarkResult(
    val id: String,
    val timestampMs: Long,
    val cpuOpsMs: Long,
    val cpuOpsCount: Long,
    val memAllocMs: Long,
    val memBytes: Long,
    val storageWriteMs: Long,
    val storageReadMs: Long,
    val storageBytes: Long,
    val cancelled: Boolean,
    val notes: String
)
