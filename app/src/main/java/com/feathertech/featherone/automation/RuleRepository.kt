package com.feathertech.featherone.automation

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class RuleRepository(context: Context) {
    private val file = File(context.filesDir, "automation_rules.json")
    private val execFile = File(context.filesDir, "automation_executions.json")
    private val maxExec = 100

    fun list(): List<AutomationRule> {
        if (!file.exists()) return emptyList()
        return try {
            val arr = JSONArray(file.readText())
            (0 until arr.length()).map { i -> parse(arr.getJSONObject(i)) }
                .sortedByDescending { it.createdAt }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun get(id: String): AutomationRule? = list().find { it.id == id }

    fun save(rule: AutomationRule) {
        val all = list().toMutableList()
        val idx = all.indexOfFirst { it.id == rule.id }
        if (idx >= 0) all[idx] = rule else all.add(rule)
        writeRules(all)
    }

    fun delete(id: String) {
        writeRules(list().filter { it.id != id })
    }

    fun create(
        name: String,
        trigger: TriggerType,
        action: ActionType,
        threshold: Float = 0f,
        sensorType: Int = -1,
        cooldownSec: Int = 60,
        hysteresis: Float = 2f
    ): AutomationRule {
        val r = AutomationRule(
            id = UUID.randomUUID().toString().take(8),
            name = name.ifBlank { "Rule" },
            enabled = true,
            trigger = trigger,
            threshold = threshold,
            sensorType = sensorType,
            action = action,
            cooldownSec = cooldownSec.coerceAtLeast(0),
            hysteresis = hysteresis.coerceAtLeast(0f)
        )
        save(r)
        return r
    }

    fun setEnabled(id: String, enabled: Boolean) {
        get(id)?.let { save(it.copy(enabled = enabled)) }
    }

    fun addExecution(record: ExecutionRecord) {
        val arr = try {
            if (execFile.exists()) JSONArray(execFile.readText()) else JSONArray()
        } catch (_: Exception) {
            JSONArray()
        }
        val next = JSONArray()
        next.put(JSONObject().apply {
            put("id", record.id)
            put("ts", record.timestampMs)
            put("ruleId", record.ruleId)
            put("ruleName", record.ruleName)
            put("success", record.success)
            put("message", record.message)
            put("dryRun", record.dryRun)
        })
        for (i in 0 until minOf(arr.length(), maxExec - 1)) next.put(arr.getJSONObject(i))
        execFile.writeText(next.toString())
    }

    fun executions(): List<ExecutionRecord> {
        if (!execFile.exists()) return emptyList()
        return try {
            val arr = JSONArray(execFile.readText())
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ExecutionRecord(
                    id = o.getString("id"),
                    timestampMs = o.getLong("ts"),
                    ruleId = o.getString("ruleId"),
                    ruleName = o.getString("ruleName"),
                    success = o.getBoolean("success"),
                    message = o.optString("message", ""),
                    dryRun = o.optBoolean("dryRun", false)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clearExecutions() {
        if (execFile.exists()) execFile.delete()
    }

    private fun parse(o: JSONObject) = AutomationRule(
        id = o.getString("id"),
        name = o.getString("name"),
        enabled = o.optBoolean("enabled", true),
        trigger = try {
            TriggerType.valueOf(o.getString("trigger"))
        } catch (_: Exception) {
            TriggerType.MANUAL
        },
        threshold = o.optDouble("threshold", 0.0).toFloat(),
        sensorType = o.optInt("sensorType", -1),
        action = try {
            ActionType.valueOf(o.getString("action"))
        } catch (_: Exception) {
            ActionType.LOG_EVENT
        },
        cooldownSec = o.optInt("cooldownSec", 60),
        hysteresis = o.optDouble("hysteresis", 2.0).toFloat(),
        durationSec = o.optInt("durationSec", 0),
        consecutiveRequired = o.optInt("consecutiveRequired", 1),
        createdAt = o.optLong("createdAt", 0L)
    )

    private fun writeRules(list: List<AutomationRule>) {
        val arr = JSONArray()
        list.forEach { r ->
            arr.put(JSONObject().apply {
                put("id", r.id)
                put("name", r.name)
                put("enabled", r.enabled)
                put("trigger", r.trigger.name)
                put("threshold", r.threshold.toDouble())
                put("sensorType", r.sensorType)
                put("action", r.action.name)
                put("cooldownSec", r.cooldownSec)
                put("hysteresis", r.hysteresis.toDouble())
                put("durationSec", r.durationSec)
                put("consecutiveRequired", r.consecutiveRequired)
                put("createdAt", r.createdAt)
            })
        }
        file.writeText(arr.toString())
    }
}
