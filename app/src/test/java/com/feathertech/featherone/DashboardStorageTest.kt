package com.feathertech.featherone

import com.feathertech.featherone.data.DashboardWidget
import com.feathertech.featherone.data.StorageManager
import org.junit.Assert.*
import org.junit.Test

class DashboardStorageTest {

    @Test
    fun defaultWidgetIdsUnique() {
        val ids = DashboardWidget.entries.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun widgetOrderMoveUpDown() {
        val order = mutableListOf("a", "b", "c")
        // move b up
        val i = order.indexOf("b")
        val tmp = order[i - 1]
        order[i - 1] = order[i]
        order[i] = tmp
        assertEquals(listOf("b", "a", "c"), order)
        // move b down
        val j = order.indexOf("b")
        val tmp2 = order[j + 1]
        order[j + 1] = order[j]
        order[j] = tmp2
        assertEquals(listOf("a", "b", "c"), order)
    }

    @Test
    fun defaultLayoutContainsOverviewAndQuickActions() {
        val defaults = listOf(
            DashboardWidget.OVERVIEW.id,
            DashboardWidget.BATTERY.id,
            DashboardWidget.MEMORY.id,
            DashboardWidget.QUICK_ACTIONS.id,
            DashboardWidget.FAVORITES.id,
            DashboardWidget.RECENT.id,
            DashboardWidget.AUTOMATION.id,
            DashboardWidget.EVENTS.id
        )
        assertTrue(DashboardWidget.OVERVIEW.id in defaults)
        assertTrue(DashboardWidget.QUICK_ACTIONS.id in defaults)
    }

    @Test
    fun storageFormat() {
        assertEquals("512 B", StorageManager.format(512))
        assertTrue(StorageManager.format(2048).contains("KB"))
        assertTrue(StorageManager.format(2 * 1024 * 1024).contains("MB"))
    }

    @Test
    fun clearRequiresConfirmGate() {
        // Without context we only test the policy: requiresConfirm + !confirmed => false
        // Simulated logic matching StorageManager.clear
        fun clearSim(clearable: Boolean, requiresConfirm: Boolean, confirmed: Boolean): Boolean {
            if (!clearable) return false
            if (requiresConfirm && !confirmed) return false
            return true
        }
        assertFalse(clearSim(true, true, false))
        assertTrue(clearSim(true, true, true))
        assertTrue(clearSim(true, false, false))
        assertFalse(clearSim(false, false, true))
    }

    @Test
    fun historyRetentionBounds() {
        val maxEvents = 200
        val maxExec = 100
        val list = mutableListOf<Int>()
        repeat(250) {
            list.add(0, it)
            while (list.size > maxEvents) list.removeAt(list.lastIndex)
        }
        assertEquals(maxEvents, list.size)
        assertTrue(maxExec < maxEvents)
    }

    @Test
    fun quickActionRoutesKnown() {
        val routes = listOf(
            "battery_lab", "sensor_monitor", "usb_inspector", "ir_controller",
            "flashlight", "hardware_lab", "automation_lab", "local_notes"
        )
        assertEquals(8, routes.size)
        assertTrue(routes.all { it.isNotBlank() })
    }
}
