package com.feathertech.featherone.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class DashboardWidget(val id: String, val label: String) {
    OVERVIEW("overview", "Device overview"),
    BATTERY("battery", "Battery"),
    MEMORY("memory", "Memory"),
    STORAGE("storage", "Storage"),
    HARDWARE("hardware", "Hardware capabilities"),
    SENSORS("sensors", "Sensor overview"),
    EVENTS("events", "Recent events"),
    AUTOMATION("automation", "Automation status"),
    RECENT("recent", "Recent tools"),
    FAVORITES("favorites", "Favorites"),
    QUICK_ACTIONS("quick_actions", "Quick Actions")
}

class DashboardPrefsRepository(context: Context) {
    private val file = File(context.filesDir, "dashboard_layout.json")

    fun defaultOrder(): List<String> = listOf(
        DashboardWidget.OVERVIEW.id,
        DashboardWidget.BATTERY.id,
        DashboardWidget.MEMORY.id,
        DashboardWidget.QUICK_ACTIONS.id,
        DashboardWidget.FAVORITES.id,
        DashboardWidget.RECENT.id,
        DashboardWidget.AUTOMATION.id,
        DashboardWidget.EVENTS.id
    )

    fun loadOrder(): List<String> {
        if (!file.exists()) return defaultOrder()
        return try {
            val o = JSONObject(file.readText())
            val arr = o.getJSONArray("order")
            (0 until arr.length()).map { arr.getString(it) }
                .filter { id -> DashboardWidget.entries.any { it.id == id } }
                .ifEmpty { defaultOrder() }
        } catch (_: Exception) {
            defaultOrder()
        }
    }

    fun loadEnabled(): Set<String> {
        if (!file.exists()) return defaultOrder().toSet()
        return try {
            val o = JSONObject(file.readText())
            if (!o.has("enabled")) return loadOrder().toSet()
            val arr = o.getJSONArray("enabled")
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        } catch (_: Exception) {
            defaultOrder().toSet()
        }
    }

    fun save(order: List<String>, enabled: Set<String>) {
        val o = JSONObject()
        o.put("order", JSONArray(order))
        o.put("enabled", JSONArray(enabled.toList()))
        file.writeText(o.toString())
    }

    fun moveUp(id: String) {
        val o2 = loadOrder().toMutableList()
        val idx = o2.indexOf(id)
        if (idx > 0) {
            val tmp = o2[idx - 1]
            o2[idx - 1] = o2[idx]
            o2[idx] = tmp
            save(o2, loadEnabled())
        }
    }

    fun moveDown(id: String) {
        val o2 = loadOrder().toMutableList()
        val idx = o2.indexOf(id)
        if (idx >= 0 && idx < o2.lastIndex) {
            val tmp = o2[idx + 1]
            o2[idx + 1] = o2[idx]
            o2[idx] = tmp
            save(o2, loadEnabled())
        }
    }

    fun toggle(id: String) {
        val en = loadEnabled().toMutableSet()
        if (id in en) en.remove(id) else en.add(id)
        // ensure in order
        val order = loadOrder().toMutableList()
        if (id !in order) order.add(id)
        save(order, en)
    }

    fun restoreDefaults() {
        save(defaultOrder(), defaultOrder().toSet())
    }

    fun quickActionIds(): List<String> {
        if (!file.exists()) return defaultQuickActions()
        return try {
            val o = JSONObject(file.readText())
            if (!o.has("quick")) return defaultQuickActions()
            val arr = o.getJSONArray("quick")
            (0 until arr.length()).map { arr.getString(it) }
        } catch (_: Exception) {
            defaultQuickActions()
        }
    }

    fun saveQuickActions(ids: List<String>) {
        val o = try {
            if (file.exists()) JSONObject(file.readText()) else JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }
        o.put("order", JSONArray(loadOrder()))
        o.put("enabled", JSONArray(loadEnabled().toList()))
        o.put("quick", JSONArray(ids))
        file.writeText(o.toString())
    }

    fun defaultQuickActions() = listOf(
        "battery_lab", "sensor_monitor", "usb_inspector", "ir_controller",
        "flashlight", "hardware_lab", "automation_lab", "local_notes"
    )
}
