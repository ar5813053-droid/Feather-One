package com.feathertech.featherone.performance

import android.content.Context
import android.os.Build
import android.os.PowerManager
import com.feathertech.featherone.hardware.BatteryMonitor
import com.feathertech.featherone.utils.DeviceInfoHelper

object PerformanceSampler {

    fun sample(context: Context): PerformanceSample {
        val mem = DeviceInfoHelper.getMemoryInfo(context)
        val stor = DeviceInfoHelper.getStorageInfo()
        val bat = BatteryMonitor.snapshot(context)
        val rt = Runtime.getRuntime()
        val thermal = thermalStatus(context)
        return PerformanceSample(
            timestampMs = System.currentTimeMillis(),
            ramUsedPct = if (mem.totalMem > 0) mem.usedMem * 100f / mem.totalMem else 0f,
            ramAvailBytes = mem.availMem,
            ramTotalBytes = mem.totalMem,
            storageUsedPct = if (stor.totalBytes > 0) stor.usedBytes * 100f / stor.totalBytes else 0f,
            storageFreeBytes = stor.freeBytes,
            storageTotalBytes = stor.totalBytes,
            batteryPercent = bat.percent,
            batteryTempC = bat.temperatureC,
            batteryVoltageMv = bat.voltageMv,
            batteryCurrentUa = bat.currentUa,
            thermalStatus = thermal.first,
            thermalCode = thermal.second,
            cpuCores = Runtime.getRuntime().availableProcessors(),
            cpuAbis = Build.SUPPORTED_ABIS.joinToString(),
            appUsedBytes = (rt.totalMemory() - rt.freeMemory()).coerceAtLeast(0)
        )
    }

    /** Returns label + PowerManager thermal status code when API 29+. */
    fun thermalStatus(context: Context): Pair<String, Int> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return "Unavailable (API < 29)" to -1
        }
        return try {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            val code = pm.currentThermalStatus
            val label = when (code) {
                PowerManager.THERMAL_STATUS_NONE -> "None"
                PowerManager.THERMAL_STATUS_LIGHT -> "Light"
                PowerManager.THERMAL_STATUS_MODERATE -> "Moderate"
                PowerManager.THERMAL_STATUS_SEVERE -> "Severe"
                PowerManager.THERMAL_STATUS_CRITICAL -> "Critical"
                PowerManager.THERMAL_STATUS_EMERGENCY -> "Emergency"
                PowerManager.THERMAL_STATUS_SHUTDOWN -> "Shutdown"
                else -> "Unknown($code)"
            }
            label to code
        } catch (_: Exception) {
            "Unavailable" to -1
        }
    }
}
