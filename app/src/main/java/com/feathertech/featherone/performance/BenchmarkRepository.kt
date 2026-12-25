package com.feathertech.featherone.performance

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class BenchmarkRepository(context: Context) {
    private val dir = context.applicationContext.filesDir
    private val file = File(dir, "benchmark_results.json")
    private val max = 20

    suspend fun list(): List<BenchmarkResult> = withContext(Dispatchers.IO) { readAll() }

    suspend fun save(result: BenchmarkResult) = withContext(Dispatchers.IO) {
        val list = readAll().toMutableList()
        list.add(0, result)
        while (list.size > max) list.removeAt(list.lastIndex)
        writeAtomic(list)
    }

    private fun readAll(): List<BenchmarkResult> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).mapNotNull { i ->
                try {
                    val o = arr.getJSONObject(i)
                    BenchmarkResult(
                        id = o.getString("id"),
                        timestampMs = o.getLong("timestampMs"),
                        cpuOpsMs = o.optLong("cpuOpsMs"),
                        cpuOpsCount = o.optLong("cpuOpsCount"),
                        memAllocMs = o.optLong("memAllocMs"),
                        memBytes = o.optLong("memBytes"),
                        storageWriteMs = o.optLong("storageWriteMs"),
                        storageReadMs = o.optLong("storageReadMs"),
                        storageBytes = o.optLong("storageBytes"),
                        cancelled = o.optBoolean("cancelled"),
                        notes = o.optString("notes", "")
                    )
                } catch (_: Exception) { null }
            }
        } catch (_: Exception) { emptyList() }
    }

    private fun writeAtomic(list: List<BenchmarkResult>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id); put("timestampMs", r.timestampMs)
                put("cpuOpsMs", r.cpuOpsMs); put("cpuOpsCount", r.cpuOpsCount)
                put("memAllocMs", r.memAllocMs); put("memBytes", r.memBytes)
                put("storageWriteMs", r.storageWriteMs); put("storageReadMs", r.storageReadMs)
                put("storageBytes", r.storageBytes); put("cancelled", r.cancelled)
                put("notes", r.notes)
            })
        }
        val tmp = File(dir, "benchmark_results.json.tmp")
        try {
            tmp.writeText(arr.toString())
            if (!tmp.renameTo(file)) {
                file.writeText(tmp.readText())
                tmp.delete()
            }
        } catch (_: Exception) {
            try { tmp.delete() } catch (_: Exception) {}
        }
    }
}
