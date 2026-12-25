package com.feathertech.featherone.diagnostics

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class DiagnosticHistoryRepository(context: Context) {
    private val dir = context.applicationContext.filesDir
    private val file = File(dir, "diagnostic_scans.json")
    private val maxRecords = 30

    suspend fun list(): List<DiagnosticScanReport> = withContext(Dispatchers.IO) {
        readAll()
    }

    suspend fun get(id: String): DiagnosticScanReport? = withContext(Dispatchers.IO) {
        readAll().find { it.id == id }
    }

    suspend fun save(report: DiagnosticScanReport) = withContext(Dispatchers.IO) {
        val current = readAll().toMutableList()
        current.removeAll { it.id == report.id }
        current.add(0, report)
        while (current.size > maxRecords) current.removeAt(current.lastIndex)
        writeAtomic(current)
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        val current = readAll().filter { it.id != id }
        writeAtomic(current)
    }

    private fun readAll(): List<DiagnosticScanReport> {
        if (!file.exists()) return emptyList()
        return try {
            val text = file.readText()
            if (text.isBlank()) return emptyList()
            val arr = JSONArray(text)
            (0 until arr.length()).mapNotNull { i ->
                try {
                    parseReport(arr.getJSONObject(i))
                } catch (_: Exception) {
                    null
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeAtomic(list: List<DiagnosticScanReport>) {
        val arr = JSONArray()
        list.forEach { arr.put(toJson(it)) }
        val tmp = File(dir, "diagnostic_scans.json.tmp")
        try {
            tmp.writeText(arr.toString())
            if (!tmp.renameTo(file)) {
                // fallback copy if rename fails across filesystems
                file.writeText(tmp.readText())
                tmp.delete()
            }
        } catch (_: Exception) {
            // Preserve previous valid history on write failure
            try { tmp.delete() } catch (_: Exception) {}
        }
    }

    private fun toJson(r: DiagnosticScanReport): JSONObject = JSONObject().apply {
        put("id", r.id)
        put("startedAtMs", r.startedAtMs)
        put("finishedAtMs", r.finishedAtMs)
        put("cancelled", r.cancelled)
        put("appVersion", r.appVersion)
        put("deviceModel", r.deviceModel)
        put("androidRelease", r.androidRelease)
        val findings = JSONArray()
        r.findings.forEach { f ->
            findings.put(JSONObject().apply {
                put("category", f.category.name)
                put("title", f.title)
                put("status", f.status.name)
                put("durationMs", f.durationMs)
                put("errorMessage", f.errorMessage)
                val metrics = JSONArray()
                f.metrics.forEach { m ->
                    metrics.put(JSONObject().apply {
                        put("id", m.id)
                        put("label", m.label)
                        put("valueText", m.valueText)
                        put("status", m.status.name)
                        put("detail", m.detail)
                        put("isEstimate", m.isEstimate)
                    })
                }
                put("metrics", metrics)
            })
        }
        put("findings", findings)
    }

    private fun parseReport(o: JSONObject): DiagnosticScanReport {
        val findingsArr = o.optJSONArray("findings") ?: JSONArray()
        val findings = (0 until findingsArr.length()).map { i ->
            val f = findingsArr.getJSONObject(i)
            val metricsArr = f.optJSONArray("metrics") ?: JSONArray()
            val metrics = (0 until metricsArr.length()).map { j ->
                val m = metricsArr.getJSONObject(j)
                DiagnosticMetric(
                    id = m.getString("id"),
                    label = m.getString("label"),
                    valueText = m.getString("valueText"),
                    status = statusOf(m.optString("status")),
                    detail = m.optString("detail", null).takeIf { it.isNotEmpty() && it != "null" },
                    isEstimate = m.optBoolean("isEstimate", false)
                )
            }
            DiagnosticFinding(
                category = categoryOf(f.optString("category")),
                title = f.optString("title"),
                status = statusOf(f.optString("status")),
                metrics = metrics,
                durationMs = f.optLong("durationMs"),
                errorMessage = f.optString("errorMessage", null).takeIf { it.isNotEmpty() && it != "null" }
            )
        }
        return DiagnosticScanReport(
            id = o.getString("id"),
            startedAtMs = o.getLong("startedAtMs"),
            finishedAtMs = o.getLong("finishedAtMs"),
            cancelled = o.optBoolean("cancelled", false),
            findings = findings,
            appVersion = o.optString("appVersion", "—"),
            deviceModel = o.optString("deviceModel", "—"),
            androidRelease = o.optString("androidRelease", "—")
        )
    }

    private fun statusOf(s: String) = try {
        DiagnosticStatus.valueOf(s)
    } catch (_: Exception) {
        DiagnosticStatus.UNAVAILABLE
    }

    private fun categoryOf(s: String) = try {
        DiagnosticCategory.valueOf(s)
    } catch (_: Exception) {
        DiagnosticCategory.CPU
    }
}
