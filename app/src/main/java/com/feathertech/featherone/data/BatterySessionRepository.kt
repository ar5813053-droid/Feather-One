package com.feathertech.featherone.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class BatterySession(
    val id: String,
    val startMs: Long,
    val endMs: Long,
    val startPercent: Int,
    val endPercent: Int,
    val startTempC: Float?,
    val endTempC: Float?,
    val startVoltageMv: Int?,
    val endVoltageMv: Int?,
    val plugged: String
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0)
    val percentGained: Int get() = endPercent - startPercent
    /** Approximate % per hour — estimate only. */
    val avgRatePerHour: Double
        get() {
            val h = durationMs / 3_600_000.0
            return if (h > 0.01) percentGained / h else 0.0
        }
}

class BatterySessionRepository(context: Context) {
    private val file = File(context.filesDir, "battery_sessions.json")
    private val maxSessions = 40

    fun list(): List<BatterySession> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                BatterySession(
                    id = o.getString("id"),
                    startMs = o.getLong("startMs"),
                    endMs = o.getLong("endMs"),
                    startPercent = o.getInt("startPercent"),
                    endPercent = o.getInt("endPercent"),
                    startTempC = o.optDouble("startTempC").takeIf { !it.isNaN() }?.toFloat(),
                    endTempC = o.optDouble("endTempC").takeIf { !it.isNaN() }?.toFloat(),
                    startVoltageMv = if (o.has("startVoltageMv") && !o.isNull("startVoltageMv")) o.getInt("startVoltageMv") else null,
                    endVoltageMv = if (o.has("endVoltageMv") && !o.isNull("endVoltageMv")) o.getInt("endVoltageMv") else null,
                    plugged = o.optString("plugged", "—")
                )
            }.sortedByDescending { it.startMs }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun save(session: BatterySession) {
        val all = list().toMutableList()
        all.add(0, session)
        write(all.take(maxSessions))
    }

    fun clear() {
        if (file.exists()) file.delete()
    }

    fun exportCsv(): String {
        val sb = StringBuilder("id,start_ms,end_ms,duration_ms,start_pct,end_pct,gained,rate_per_hour,plugged\n")
        list().forEach { s ->
            sb.appendLine("${s.id},${s.startMs},${s.endMs},${s.durationMs},${s.startPercent},${s.endPercent},${s.percentGained},${"%.2f".format(s.avgRatePerHour)},${s.plugged}")
        }
        return sb.toString()
    }

    private fun write(list: List<BatterySession>) {
        val arr = JSONArray()
        list.forEach { s ->
            arr.put(JSONObject().apply {
                put("id", s.id)
                put("startMs", s.startMs)
                put("endMs", s.endMs)
                put("startPercent", s.startPercent)
                put("endPercent", s.endPercent)
                if (s.startTempC != null) put("startTempC", s.startTempC.toDouble()) else put("startTempC", JSONObject.NULL)
                if (s.endTempC != null) put("endTempC", s.endTempC.toDouble()) else put("endTempC", JSONObject.NULL)
                if (s.startVoltageMv != null) put("startVoltageMv", s.startVoltageMv) else put("startVoltageMv", JSONObject.NULL)
                if (s.endVoltageMv != null) put("endVoltageMv", s.endVoltageMv) else put("endVoltageMv", JSONObject.NULL)
                put("plugged", s.plugged)
            })
        }
        file.writeText(arr.toString())
    }

    companion object {
        fun newId() = UUID.randomUUID().toString().take(8)
    }
}
