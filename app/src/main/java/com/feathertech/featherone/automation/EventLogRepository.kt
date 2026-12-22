package com.feathertech.featherone.automation

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class EventLogRepository(context: Context) {
    private val file = File(context.filesDir, "automation_events.json")
    private val maxEvents = 200

    fun list(): List<LoggedEvent> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                LoggedEvent(
                    id = o.getString("id"),
                    timestampMs = o.getLong("ts"),
                    category = try {
                        EventCategory.valueOf(o.getString("cat"))
                    } catch (_: Exception) {
                        EventCategory.SYSTEM
                    },
                    title = o.getString("title"),
                    detail = o.optString("detail", "")
                )
            }.sortedByDescending { it.timestampMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun add(category: EventCategory, title: String, detail: String = "") {
        val all = list().toMutableList()
        all.add(
            0,
            LoggedEvent(
                id = UUID.randomUUID().toString().take(8),
                timestampMs = System.currentTimeMillis(),
                category = category,
                title = title,
                detail = detail
            )
        )
        write(all.take(maxEvents))
    }

    fun clear() {
        if (file.exists()) file.delete()
    }

    fun exportJson(): String {
        val arr = JSONArray()
        list().forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("timestamp_ms", e.timestampMs)
                put("category", e.category.name)
                put("title", e.title)
                put("detail", e.detail)
            })
        }
        return arr.toString(2)
    }

    fun exportCsv(): String {
        val sb = StringBuilder("id,timestamp_ms,category,title,detail\n")
        list().forEach { e ->
            sb.appendLine("${e.id},${e.timestampMs},${e.category.name},\"${e.title.replace("\"", "\"\"")}\",\"${e.detail.replace("\"", "\"\"")}\"")
        }
        return sb.toString()
    }

    private fun write(list: List<LoggedEvent>) {
        val arr = JSONArray()
        list.forEach { e ->
            arr.put(JSONObject().apply {
                put("id", e.id)
                put("ts", e.timestampMs)
                put("cat", e.category.name)
                put("title", e.title)
                put("detail", e.detail)
            })
        }
        file.writeText(arr.toString())
    }
}
