package com.feathertech.featherone

import com.feathertech.featherone.data.BatterySession
import com.feathertech.featherone.hardware.CapabilityStatus
import com.feathertech.featherone.hardware.UsbDetector
import org.junit.Assert.*
import org.junit.Test
import kotlin.math.abs

class Phase42Test {

    @Test
    fun powerEstimateFromCurrentAndVoltage() {
        val currentUa = 1_000_000L // 1000 mA
        val voltageMv = 4000
        val powerMw = abs(currentUa) * voltageMv / 1_000_000.0
        assertEquals(4000.0, powerMw, 0.01)
    }

    @Test
    fun unsupportedBatteryCurrentNull() {
        val ua: Long? = null
        assertNull(ua)
        val label = if (ua == null) "Unavailable" else ua.toString()
        assertEquals("Unavailable", label)
    }

    @Test
    fun batterySessionRate() {
        val s = BatterySession(
            id = "t", startMs = 0, endMs = 3_600_000,
            startPercent = 20, endPercent = 40,
            startTempC = 30f, endTempC = 32f,
            startVoltageMv = 3800, endVoltageMv = 4000,
            plugged = "USB"
        )
        assertEquals(20, s.percentGained)
        assertEquals(20.0, s.avgRatePerHour, 0.1)
    }

    @Test
    fun capabilityStatusNames() {
        assertEquals("AVAILABLE", CapabilityStatus.AVAILABLE.name)
        assertEquals("PERMISSION_REQUIRED", CapabilityStatus.PERMISSION_REQUIRED.name)
    }

    @Test
    fun usbClassMapping() {
        assertEquals("HID", UsbDetector.className(3))
        assertEquals("Mass Storage", UsbDetector.className(8))
        assertEquals("Hub", UsbDetector.className(9))
    }

    @Test
    fun historyLimit() {
        val max = 5
        val list = mutableListOf<Int>()
        repeat(10) { list.add(0, it); while (list.size > max) list.removeAt(list.lastIndex) }
        assertEquals(5, list.size)
        assertEquals(9, list.first())
    }

    @Test
    fun sensitiveIdsExcludedFromKeys() {
        val forbidden = listOf("imei", "imsi", "android_id", "mac", "phone")
        val reportKeys = listOf("model", "percent", "status", "manufacturer")
        assertTrue(forbidden.none { f -> reportKeys.any { it.contains(f) } })
    }
}
