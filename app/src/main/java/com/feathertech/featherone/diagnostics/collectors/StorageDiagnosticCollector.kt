package com.feathertech.featherone.diagnostics.collectors

import android.content.Context
import com.feathertech.featherone.data.StorageManager
import com.feathertech.featherone.diagnostics.DiagnosticCategory
import com.feathertech.featherone.diagnostics.DiagnosticCollector
import com.feathertech.featherone.diagnostics.DiagnosticFinding
import com.feathertech.featherone.diagnostics.DiagnosticMetric
import com.feathertech.featherone.diagnostics.DiagnosticStatus
import com.feathertech.featherone.diagnostics.DiagnosticThresholds
import com.feathertech.featherone.utils.DeviceInfoHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive
import java.io.File

class StorageDiagnosticCollector : DiagnosticCollector {
    override val category = DiagnosticCategory.STORAGE
    override val label = "Storage"

    override suspend fun collect(context: Context, scope: CoroutineScope): DiagnosticFinding {
        val start = System.currentTimeMillis()
        return try {
            if (!scope.isActive) {
                return DiagnosticFinding(category, "Storage Diagnostics", DiagnosticStatus.WARNING,
                    emptyList(), 0, "Cancelled")
            }
            val stor = DeviceInfoHelper.getStorageInfo()
            val freeStatus = DiagnosticThresholds.storageFreeStatus(stor.freeBytes, stor.totalBytes)
            val appFootprint = StorageManager.totalBytes(context)
            val cacheBytes = dirSize(context.cacheDir)
            val metrics = listOf(
                DiagnosticMetric("total", "Internal total", DeviceInfoHelper.formatBytes(stor.totalBytes),
                    DiagnosticThresholds.obtained(stor.totalBytes > 0)),
                DiagnosticMetric("free", "Internal free", DeviceInfoHelper.formatBytes(stor.freeBytes),
                    freeStatus, detail = if (freeStatus == DiagnosticStatus.WARNING) "Below 10% free" else null),
                DiagnosticMetric("used", "Internal used", DeviceInfoHelper.formatBytes(stor.usedBytes),
                    DiagnosticThresholds.obtained(stor.totalBytes > 0)),
                DiagnosticMetric("app_files", "App-managed files", StorageManager.format(appFootprint),
                    DiagnosticStatus.PASS, detail = "FeatherOne private files only; not full device used"),
                DiagnosticMetric("cache", "App cache", DeviceInfoHelper.formatBytes(cacheBytes),
                    DiagnosticStatus.PASS, detail = "context.cacheDir")
            )
            DiagnosticFinding(category, "Storage Diagnostics",
                DiagnosticThresholds.aggregate(metrics.map { it.status }),
                metrics, System.currentTimeMillis() - start)
        } catch (e: Exception) {
            DiagnosticFinding(category, "Storage Diagnostics", DiagnosticStatus.ERROR, emptyList(),
                System.currentTimeMillis() - start, e.message)
        }
    }

    private fun dirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        return try {
            dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        } catch (_: Exception) {
            0L
        }
    }
}
