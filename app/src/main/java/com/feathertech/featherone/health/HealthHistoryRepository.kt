package com.feathertech.featherone.health

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class HealthHistoryRepository(context: Context) {
    private val dir = context.applicationContext.filesDir
    private val file = File(dir, "health_assessments.json")
    private val max = 30

    suspend fun list(): List<HealthAssessment> = withContext(Dispatchers.IO) { readAll() }

    suspend fun save(a: HealthAssessment) = withContext(Dispatchers.IO) {
        val list = readAll().toMutableList()
        list.add(0, a)
        while (list.size > max) list.removeAt(list.lastIndex)
        writeAtomic(list)
    }

    fun recentWarningCount(list: List<HealthAssessment>, window: Int = 5): Int {
        return list.take(window).count {
            it.overall == HealthStatus.WARNING || it.overall == HealthStatus.CRITICAL
        }
    }

    private fun readAll(): List<HealthAssessment> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                try {
                    val o = arr.getJSONObject(i)
                    val comps = o.optJSONArray("components") ?: JSONArray()
                    val components = (0 until comps.length()).map { j ->
                        val c = comps.getJSONObject(j)
                        HealthComponent(
                            id = c.optString("id"),
                            title = c.optString("title"),
                            status = statusOf(c.optString("status")),
                            summary = c.optString("summary"),
                            evidence = jsonStringList(c.optJSONArray("evidence")),
                            recommendations = jsonStringList(c.optJSONArray("recommendations"))
                        )
                    }
                    HealthAssessment(
                        id = o.getString("id"),
                        timestampMs = o.getLong("timestampMs"),
                        overall = statusOf(o.optString("overall")),
                        score = if (o.has("score") && !o.isNull("score")) o.getInt("score") else null,
                        components = components,
                        notes = jsonStringList(o.optJSONArray("notes"))
                    )
                } catch (_: Exception) { null }
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun writeAtomic(list: List<HealthAssessment>) {
        val arr = JSONArray()
        list.forEach { a ->
            arr.put(JSONObject().apply {
                put("id", a.id); put("timestampMs", a.timestampMs)
                put("overall", a.overall.name)
                if (a.score != null) put("score", a.score) else put("score", JSONObject.NULL)
                put("notes", JSONArray(a.notes))
                put("components", JSONArray().also { ja ->
                    a.components.forEach { c ->
                        ja.put(JSONObject().apply {
                            put("id", c.id); put("title", c.title); put("status", c.status.name)
                            put("summary", c.summary)
                            put("evidence", JSONArray(c.evidence))
                            put("recommendations", JSONArray(c.recommendations))
                        })
                    }
                })
            })
        }
        val tmp = File(dir, "health_assessments.json.tmp")
        try {
            tmp.writeText(arr.toString())
            if (!tmp.renameTo(file)) { file.writeText(tmp.readText()); tmp.delete() }
        } catch (_: Exception) { try { tmp.delete() } catch (_: Exception) {} }
    }

    private fun statusOf(s: String) = try { HealthStatus.valueOf(s) } catch (_: Exception) { HealthStatus.UNKNOWN }
    private fun jsonStringList(a: JSONArray?): List<String> {
        if (a == null) return emptyList()
        return (0 until a.length()).map { a.optString(it) }
    }
}
