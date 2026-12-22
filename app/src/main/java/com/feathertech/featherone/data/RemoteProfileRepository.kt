package com.feathertech.featherone.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

data class RemoteCommand(
    val name: String,
    val carrierHz: Int,
    val patternUs: IntArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is RemoteCommand) return false
        return name == other.name && carrierHz == other.carrierHz && patternUs.contentEquals(other.patternUs)
    }
    override fun hashCode() = name.hashCode() * 31 + carrierHz + patternUs.contentHashCode()
}

data class RemoteProfile(
    val id: String,
    val name: String,
    val category: String,
    val favorite: Boolean,
    val commands: Map<String, RemoteCommand>, // button id -> command
    val updatedAt: Long
)

class RemoteProfileRepository(context: Context) {
    private val file = File(context.filesDir, "ir_remote_profiles.json")
    private val histFile = File(context.filesDir, "ir_command_history.json")
    private val maxHistory = 80

    fun list(): List<RemoteProfile> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { i -> parseProfile(arr.getJSONObject(i)) }
                .sortedByDescending { it.updatedAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun get(id: String): RemoteProfile? = list().find { it.id == id }

    fun save(profile: RemoteProfile) {
        val all = list().toMutableList()
        val idx = all.indexOfFirst { it.id == profile.id }
        if (idx >= 0) all[idx] = profile else all.add(profile)
        writeAll(all)
    }

    fun delete(id: String) {
        writeAll(list().filter { it.id != id })
    }

    fun create(name: String, category: String): RemoteProfile {
        val p = RemoteProfile(
            id = UUID.randomUUID().toString().take(8),
            name = name.ifBlank { "Remote" },
            category = category,
            favorite = false,
            commands = emptyMap(),
            updatedAt = System.currentTimeMillis()
        )
        save(p)
        return p
    }

    fun addHistory(profile: String, command: String, result: String) {
        val arr = try {
            if (histFile.exists()) JSONArray(histFile.readText()) else JSONArray()
        } catch (_: Exception) {
            JSONArray()
        }
        val next = JSONArray()
        next.put(JSONObject().apply {
            put("ts", System.currentTimeMillis())
            put("profile", profile)
            put("command", command)
            put("result", result)
        })
        for (i in 0 until minOf(arr.length(), maxHistory - 1)) next.put(arr.getJSONObject(i))
        histFile.writeText(next.toString())
    }

    fun history(): List<Triple<Long, String, String>> {
        if (!histFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(histFile.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Triple(o.getLong("ts"), "${o.optString("profile")} · ${o.optString("command")}", o.optString("result"))
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clearHistory() {
        if (histFile.exists()) histFile.delete()
    }

    private fun parseProfile(o: JSONObject): RemoteProfile {
        val cmds = mutableMapOf<String, RemoteCommand>()
        val cObj = o.optJSONObject("commands") ?: JSONObject()
        cObj.keys().forEach { key ->
            val c = cObj.getJSONObject(key)
            val patArr = c.getJSONArray("pattern")
            val pattern = IntArray(patArr.length()) { patArr.getInt(it) }
            cmds[key] = RemoteCommand(c.getString("name"), c.getInt("carrierHz"), pattern)
        }
        return RemoteProfile(
            id = o.getString("id"),
            name = o.getString("name"),
            category = o.optString("category", "Custom"),
            favorite = o.optBoolean("favorite", false),
            commands = cmds,
            updatedAt = o.optLong("updatedAt", 0L)
        )
    }

    private fun writeAll(list: List<RemoteProfile>) {
        val arr = JSONArray()
        list.forEach { p ->
            arr.put(JSONObject().apply {
                put("id", p.id)
                put("name", p.name)
                put("category", p.category)
                put("favorite", p.favorite)
                put("updatedAt", p.updatedAt)
                val cmds = JSONObject()
                p.commands.forEach { (k, v) ->
                    cmds.put(k, JSONObject().apply {
                        put("name", v.name)
                        put("carrierHz", v.carrierHz)
                        put("pattern", JSONArray(v.patternUs.toList()))
                    })
                }
                put("commands", cmds)
            })
        }
        file.writeText(arr.toString())
    }
}
