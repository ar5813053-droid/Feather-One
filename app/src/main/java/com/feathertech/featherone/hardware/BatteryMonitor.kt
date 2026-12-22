package com.feathertech.featherone.hardware

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import kotlin.math.abs

data class BatterySnapshot(
    val percent: Int,
    val status: String,
    val health: String,
    val temperatureC: Float?,
    val voltageMv: Int?,
    val technology: String?,
    val plugged: String,
    val currentUa: Long?,
    val avgCurrentUa: Long?,
    val chargeCounter: Long?,
    val capacityMah: Int?,
    val energyCounter: Long?,
    val present: Boolean,
    val powerMw: Double?,
    val timestampMs: Long = System.currentTimeMillis()
)

object BatteryMonitor {

    fun snapshot(context: Context): BatterySnapshot {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1

        val status = when (intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
            else -> "Unknown"
        }
        val health = when (intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, -1)) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            else -> "Unknown"
        }
        val temp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)?.let {
            if (it > 0) it / 10f else null
        }
        val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)?.takeIf { it > 0 }
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
        val present = intent?.getBooleanExtra(BatteryManager.EXTRA_PRESENT, true) ?: true
        val plugged = when (intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            0 -> "Unplugged"
            else -> "Other"
        }

        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        var currentUa: Long? = null
        var avgCurrentUa: Long? = null
        var chargeCounter: Long? = null
        var energyCounter: Long? = null
        var capacityMah: Int? = null

        if (bm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            currentUa = bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW).takeIf { it != Long.MIN_VALUE && it != 0L || true }
                ?.let { v -> if (v == Long.MIN_VALUE) null else v }
            avgCurrentUa = try {
                bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE).takeIf { it != Long.MIN_VALUE }
            } catch (_: Exception) { null }
            chargeCounter = try {
                bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER).takeIf { it != Long.MIN_VALUE && it > 0 }
            } catch (_: Exception) { null }
            energyCounter = try {
                bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_ENERGY_COUNTER).takeIf { it != Long.MIN_VALUE && it > 0 }
            } catch (_: Exception) { null }
            capacityMah = try {
                val cap = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
                if (cap in 1..100) null else null // capacity property is often % not mAh
            } catch (_: Exception) { null }
        }

        // Some devices report µA, some report other scales; show as reported
        val powerMw = if (currentUa != null && voltage != null) {
            // µA * mV / 1e6 = mW; use absolute for magnitude estimate
            abs(currentUa) * voltage / 1_000_000.0
        } else null

        return BatterySnapshot(
            percent = pct,
            status = status,
            health = health,
            temperatureC = temp,
            voltageMv = voltage,
            technology = tech,
            plugged = plugged,
            currentUa = currentUa,
            avgCurrentUa = avgCurrentUa,
            chargeCounter = chargeCounter,
            capacityMah = capacityMah,
            energyCounter = energyCounter,
            present = present,
            powerMw = powerMw
        )
    }

    fun formatCurrent(ua: Long?): String {
        if (ua == null) return "Unavailable"
        val ma = ua / 1000.0
        return String.format("%.1f mA", ma)
    }

    fun formatPower(mw: Double?): String {
        if (mw == null) return "Unavailable"
        return if (mw >= 1000) String.format("%.2f W", mw / 1000.0)
        else String.format("%.0f mW", mw)
    }
}
