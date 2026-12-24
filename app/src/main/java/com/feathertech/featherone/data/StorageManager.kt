package com.feathertech.featherone.data

import android.content.Context
import java.io.File

data class StorageBucket(
    val id: String,
    val label: String,
    val bytes: Long,
    val fileCount: Int,
    val clearable: Boolean,
    val requiresConfirm: Boolean,
    val description: String
)

object StorageManager {

    private val managedFiles = listOf(
        "notes.json" to Triple("notes", "Notes", true),
        "captures" to Triple("captures", "Sensor captures", true), // dir
        "battery_sessions.json" to Triple("battery_sessions", "Battery sessions", false),
        "ir_remote_profiles.json" to Triple("ir_profiles", "IR remote profiles", true),
        "ir_command_history.json" to Triple("ir_history", "IR command history", false),
        "automation_events.json" to Triple("auto_events", "Automation events", false),
        "automation_rules.json" to Triple("auto_rules", "Automation rules", true),
        "automation_executions.json" to Triple("auto_exec", "Automation executions", false),
        "dashboard_layout.json" to Triple("dashboard", "Dashboard layout", false),
        "tool_prefs.json" to Triple("tool_prefs", "Favorites / recent", false)
    )

    fun buckets(context: Context): List<StorageBucket> {
        val dir = context.filesDir
        val list = mutableListOf<StorageBucket>()

        fun sizeOf(f: File): Pair<Long, Int> {
            if (!f.exists()) return 0L to 0
            return if (f.isDirectory) {
                val files = f.walkTopDown().filter { it.isFile }.toList()
                files.sumOf { it.length() } to files.size
            } else {
                f.length() to 1
            }
        }

        // Notes may be in different file - check common names
        val noteCandidates = listOf("notes.json", "local_notes.json", "notes.txt")
        var notesBytes = 0L
        var notesCount = 0
        noteCandidates.forEach { name ->
            val f = File(dir, name)
            if (f.exists()) {
                notesBytes += f.length()
                notesCount++
            }
        }
        list += StorageBucket(
            "notes", "Notes", notesBytes, notesCount, clearable = true, requiresConfirm = true,
            description = "User notes — explicit confirmation required"
        )

        val capturesDir = File(dir, "captures")
        val captureFiles = dir.listFiles()?.filter {
            it.name.endsWith(".csv") || it.name.endsWith(".json") && it.name.contains("record", true)
        } ?: emptyList()
        val capBytes = (if (capturesDir.exists()) sizeOf(capturesDir).first else 0L) +
            captureFiles.sumOf { it.length() }
        val capCount = (if (capturesDir.exists()) sizeOf(capturesDir).second else 0) + captureFiles.size
        list += StorageBucket(
            "captures", "Captures / recordings", capBytes, capCount, clearable = true, requiresConfirm = true,
            description = "Sensor recordings — explicit confirmation required"
        )

        fun addFile(name: String, id: String, label: String, confirm: Boolean, desc: String) {
            val f = File(dir, name)
            val (b, n) = sizeOf(f)
            list += StorageBucket(id, label, b, n, clearable = true, requiresConfirm = confirm, description = desc)
        }

        addFile("battery_sessions.json", "battery_sessions", "Battery sessions", false, "Charging session history")
        addFile("ir_remote_profiles.json", "ir_profiles", "IR remote profiles", true, "Saved remote profiles — confirm before clear")
        addFile("ir_command_history.json", "ir_history", "IR command history", false, "Bounded IR transmission log")
        addFile("automation_events.json", "auto_events", "Automation events", false, "Event logger history")
        addFile("automation_rules.json", "auto_rules", "Automation rules", true, "Saved rules — confirm before clear")
        addFile("automation_executions.json", "auto_exec", "Automation executions", false, "Rule execution history")
        addFile("dashboard_layout.json", "dashboard", "Dashboard layout", false, "Widget order and visibility")

        // DataStore / prefs may live in shared_prefs
        val prefsDir = File(context.applicationInfo.dataDir, "shared_prefs")
        val prefsBytes = if (prefsDir.exists()) prefsDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
        list += StorageBucket(
            "prefs", "App preferences", prefsBytes, if (prefsBytes > 0) 1 else 0,
            clearable = false, requiresConfirm = false,
            description = "Settings and DataStore — not cleared from this screen"
        )

        return list
    }

    fun totalBytes(context: Context): Long = buckets(context).sumOf { it.bytes }

    fun format(bytes: Long): String {
        if (bytes < 1024) return "$bytes B"
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0)
        return String.format("%.2f MB", bytes / (1024.0 * 1024.0))
    }

    /**
     * Clear a bucket. Returns false if requires confirmation was not acknowledged
     * or if bucket is not clearable.
     */
    fun clear(context: Context, bucketId: String, confirmed: Boolean): Boolean {
        val bucket = buckets(context).find { it.id == bucketId } ?: return false
        if (!bucket.clearable) return false
        if (bucket.requiresConfirm && !confirmed) return false

        val dir = context.filesDir
        when (bucketId) {
            "notes" -> {
                listOf("notes.json", "local_notes.json", "notes.txt").forEach {
                    File(dir, it).delete()
                }
            }
            "captures" -> {
                File(dir, "captures").deleteRecursively()
                dir.listFiles()?.filter {
                    it.name.endsWith(".csv") || (it.name.endsWith(".json") && it.name.contains("record", true))
                }?.forEach { it.delete() }
            }
            "battery_sessions" -> File(dir, "battery_sessions.json").delete()
            "ir_profiles" -> File(dir, "ir_remote_profiles.json").delete()
            "ir_history" -> File(dir, "ir_command_history.json").delete()
            "auto_events" -> File(dir, "automation_events.json").delete()
            "auto_rules" -> File(dir, "automation_rules.json").delete()
            "auto_exec" -> File(dir, "automation_executions.json").delete()
            "dashboard" -> File(dir, "dashboard_layout.json").delete()
            else -> return false
        }
        return true
    }
}
