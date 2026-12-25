package com.feathertech.featherone.reports

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SmartReportRepository(context: Context) {
    private val dir = context.applicationContext.filesDir
    private val file = File(dir, "smart_reports.json")
    private val max = 25

    suspend fun list(): List<SmartReport> = withContext(Dispatchers.IO) { readAll() }
    suspend fun get(id: String): SmartReport? = withContext(Dispatchers.IO) { readAll().find { it.id == id } }

    suspend fun save(r: SmartReport) = withContext(Dispatchers.IO) {
        val list = readAll().toMutableList()
        list.removeAll { it.id == r.id }
        list.add(0, r)
        while (list.size > max) list.removeAt(list.lastIndex)
        writeAtomic(list)
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        writeAtomic(readAll().filter { it.id != id })
    }

    private fun readAll(): List<SmartReport> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                try {
                    val o = arr.getJSONObject(i)
                    SmartReport(
                        id = o.getString("id"),
                        timestampMs = o.getLong("timestampMs"),
                        appVersion = o.optString("appVersion"),
                        deviceModel = o.optString("deviceModel"),
                        manufacturer = o.optString("manufacturer"),
                        androidRelease = o.optString("androidRelease"),
                        diagnosticSummary = o.optString("diagnosticSummary"),
                        performanceSummary = o.optString("performanceSummary"),
                        healthOverall = o.optString("healthOverall"),
                        healthScore = if (o.has("healthScore") && !o.isNull("healthScore")) o.getInt("healthScore") else null,
                        warnings = strings(o.optJSONArray("warnings")),
                        unavailable = strings(o.optJSONArray("unavailable")),
                        recommendations = strings(o.optJSONArray("recommendations"))
                    )
                } catch (_: Exception) { null }
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun writeAtomic(list: List<SmartReport>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id); put("timestampMs", r.timestampMs)
                put("appVersion", r.appVersion); put("deviceModel", r.deviceModel)
                put("manufacturer", r.manufacturer); put("androidRelease", r.androidRelease)
                put("diagnosticSummary", r.diagnosticSummary)
                put("performanceSummary", r.performanceSummary)
                put("healthOverall", r.healthOverall)
                if (r.healthScore != null) put("healthScore", r.healthScore) else put("healthScore", JSONObject.NULL)
                put("warnings", JSONArray(r.warnings))
                put("unavailable", JSONArray(r.unavailable))
                put("recommendations", JSONArray(r.recommendations))
            })
        }
        val tmp = File(dir, "smart_reports.json.tmp")
        try {
            tmp.writeText(arr.toString())
            if (!tmp.renameTo(file)) { file.writeText(tmp.readText()); tmp.delete() }
        } catch (_: Exception) { try { tmp.delete() } catch (_: Exception) {} }
    }

    private fun strings(a: JSONArray?): List<String> {
        if (a == null) return emptyList()
        return (0 until a.length()).map { a.optString(it) }
    }
}
