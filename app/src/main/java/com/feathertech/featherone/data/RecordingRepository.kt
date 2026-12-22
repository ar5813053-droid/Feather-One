package com.feathertech.featherone.data

import android.content.Context
import com.feathertech.featherone.domain.model.RecordingMeta
import com.feathertech.featherone.domain.model.SensorSample
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

class RecordingRepository(private val context: Context) {

    private val dir: File by lazy {
        File(context.filesDir, "recordings").also { if (!it.exists()) it.mkdirs() }
    }

    private val indexFile: File by lazy { File(dir, "index.json") }

    suspend fun list(): List<RecordingMeta> = withContext(Dispatchers.IO) {
        loadIndex().sortedByDescending { it.createdAt }
    }

    suspend fun get(id: String): RecordingMeta? = withContext(Dispatchers.IO) {
        loadIndex().find { it.id == id }
    }

    suspend fun loadSamples(meta: RecordingMeta): List<SensorSample> = withContext(Dispatchers.IO) {
        val f = File(dir, meta.fileName)
        if (!f.exists()) return@withContext emptyList()
        val lines = f.readLines()
        if (lines.size <= 1) return@withContext emptyList()
        lines.drop(1).mapNotNull { line ->
            val p = line.split(',')
            if (p.size < 4) return@mapNotNull null
            try {
                val ts = p[0].toLong()
                val elapsed = p[1].toLong()
                val vals = p.drop(3).dropLast(1).map { it.toFloat() }.toFloatArray()
                val acc = p.last().toIntOrNull() ?: 0
                SensorSample(ts, elapsed, vals, acc)
            } catch (_: Exception) {
                null
            }
        }
    }

    suspend fun saveRecording(
        name: String,
        sensorName: String,
        sensorType: Int,
        intervalMs: Long,
        samples: List<SensorSample>
    ): RecordingMeta = withContext(Dispatchers.IO) {
        val id = UUID.randomUUID().toString().take(8)
        val safeName = name.ifBlank { "recording_$id" }.replace(Regex("[^a-zA-Z0-9_\\- ]"), "_")
        val fileName = "${id}.csv"
        val f = File(dir, fileName)
        f.bufferedWriter().use { w ->
            val axisHeaders = when {
                samples.firstOrNull()?.values?.size == 3 -> "x,y,z"
                samples.firstOrNull()?.values?.size == 1 -> "value"
                else -> (samples.firstOrNull()?.values?.indices ?: 0 until 1)
                    .joinToString(",") { "v$it" }
            }
            w.appendLine("timestamp_ns,elapsed_ms,sensor,$axisHeaders,accuracy")
            samples.forEach { s ->
                val vals = s.values.joinToString(",")
                w.appendLine("${s.timestampNs},${s.elapsedMs},\"$sensorName\",$vals,${s.accuracy}")
            }
        }
        val duration = samples.lastOrNull()?.elapsedMs ?: 0L
        val meta = RecordingMeta(
            id = id,
            name = safeName,
            sensorName = sensorName,
            sensorType = sensorType,
            createdAt = System.currentTimeMillis(),
            durationMs = duration,
            sampleCount = samples.size,
            intervalMs = intervalMs,
            fileName = fileName
        )
        val index = loadIndex().toMutableList()
        index.add(meta)
        writeIndex(index)
        meta
    }

    suspend fun rename(id: String, newName: String): Boolean = withContext(Dispatchers.IO) {
        val index = loadIndex().toMutableList()
        val i = index.indexOfFirst { it.id == id }
        if (i < 0) return@withContext false
        index[i] = index[i].copy(name = newName.ifBlank { index[i].name })
        writeIndex(index)
        true
    }

    suspend fun delete(id: String): Boolean = withContext(Dispatchers.IO) {
        val index = loadIndex().toMutableList()
        val meta = index.find { it.id == id } ?: return@withContext false
        File(dir, meta.fileName).delete()
        index.removeAll { it.id == id }
        writeIndex(index)
        true
    }

    suspend fun exportCsvContent(meta: RecordingMeta): String = withContext(Dispatchers.IO) {
        val f = File(dir, meta.fileName)
        if (f.exists()) f.readText() else ""
    }

    suspend fun exportJsonContent(meta: RecordingMeta): String = withContext(Dispatchers.IO) {
        val samples = loadSamples(meta)
        val root = JSONObject()
        root.put("id", meta.id)
        root.put("name", meta.name)
        root.put("sensor_name", meta.sensorName)
        root.put("sensor_type", meta.sensorType)
        root.put("created_at", meta.createdAt)
        root.put("duration_ms", meta.durationMs)
        root.put("sample_count", meta.sampleCount)
        root.put("interval_ms", meta.intervalMs)
        val arr = JSONArray()
        samples.forEach { s ->
            arr.put(JSONObject().apply {
                put("timestamp_ns", s.timestampNs)
                put("elapsed_ms", s.elapsedMs)
                put("accuracy", s.accuracy)
                put("values", JSONArray(s.values.toList()))
            })
        }
        root.put("samples", arr)
        root.toString(2)
    }

    fun fileSize(meta: RecordingMeta): Long {
        val f = File(dir, meta.fileName)
        return if (f.exists()) f.length() else 0L
    }

    fun formatDate(ts: Long): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(ts))

    fun formatDuration(ms: Long): String {
        val s = ms / 1000
        val m = s / 60
        val rem = s % 60
        return if (m > 0) "${m}m ${rem}s" else "${rem}s"
    }

    private fun loadIndex(): List<RecordingMeta> {
        if (!indexFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(indexFile.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                RecordingMeta(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    sensorName = o.getString("sensorName"),
                    sensorType = o.getInt("sensorType"),
                    createdAt = o.getLong("createdAt"),
                    durationMs = o.getLong("durationMs"),
                    sampleCount = o.getInt("sampleCount"),
                    intervalMs = o.getLong("intervalMs"),
                    fileName = o.getString("fileName")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeIndex(list: List<RecordingMeta>) {
        val arr = JSONArray()
        list.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("name", m.name)
                put("sensorName", m.sensorName)
                put("sensorType", m.sensorType)
                put("createdAt", m.createdAt)
                put("durationMs", m.durationMs)
                put("sampleCount", m.sampleCount)
                put("intervalMs", m.intervalMs)
                put("fileName", m.fileName)
            })
        }
        indexFile.writeText(arr.toString())
    }
}
