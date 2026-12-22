package com.feathertech.featherone.utils

import android.content.Context
import com.feathertech.featherone.hardware.SensorHelper
import com.feathertech.featherone.hardware.UsbDetector
import com.feathertech.featherone.hardware.IrHelper
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DiagnosticsReport {

    fun buildText(context: Context): String {
        val sb = StringBuilder()
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        sb.appendLine("FeatherOne Device Diagnostics")
        sb.appendLine("Generated: $ts")
        sb.appendLine("App: FeatherOne 1.2.0")
        sb.appendLine("─".repeat(40))

        sb.appendLine()
        sb.appendLine("[DEVICE]")
        sb.appendLine("Model: ${DeviceInfoHelper.getDeviceModel()}")
        sb.appendLine("Manufacturer: ${DeviceInfoHelper.getManufacturer()}")
        sb.appendLine("Android: ${DeviceInfoHelper.getAndroidVersion()}")
        DeviceInfoHelper.getBuildInfo().forEach { (k, v) -> sb.appendLine("$k: $v") }

        sb.appendLine()
        sb.appendLine("[BATTERY]")
        val bat = DeviceInfoHelper.getBatteryInfo(context)
        sb.appendLine("Level: ${if (bat.level >= 0) "${bat.level}%" else "Unavailable"}")
        sb.appendLine("Status: ${bat.status}")
        sb.appendLine("Health: ${bat.health}")
        sb.appendLine("Temperature: ${bat.temperature?.let { "$it °C" } ?: "Unavailable"}")
        sb.appendLine("Voltage: ${bat.voltage?.let { "$it mV" } ?: "Unavailable"}")
        sb.appendLine("Technology: ${bat.technology ?: "Unavailable"}")

        sb.appendLine()
        sb.appendLine("[MEMORY]")
        val mem = DeviceInfoHelper.getMemoryInfo(context)
        sb.appendLine("Total: ${DeviceInfoHelper.formatBytes(mem.totalMem)}")
        sb.appendLine("Available: ${DeviceInfoHelper.formatBytes(mem.availMem)}")
        sb.appendLine("Used: ${DeviceInfoHelper.formatBytes(mem.usedMem)}")
        sb.appendLine("Low memory: ${mem.lowMemory}")

        sb.appendLine()
        sb.appendLine("[STORAGE]")
        val stor = DeviceInfoHelper.getStorageInfo()
        sb.appendLine("Total: ${DeviceInfoHelper.formatBytes(stor.totalBytes)}")
        sb.appendLine("Free: ${DeviceInfoHelper.formatBytes(stor.freeBytes)}")
        sb.appendLine("Used: ${DeviceInfoHelper.formatBytes(stor.usedBytes)}")

        sb.appendLine()
        sb.appendLine("[CPU]")
        DeviceInfoHelper.getCpuInfo().forEach { (k, v) -> sb.appendLine("$k: $v") }
        sb.appendLine("CPU frequency: Unavailable (restricted without root)")

        sb.appendLine()
        sb.appendLine("[DISPLAY]")
        DeviceInfoHelper.getDisplayInfo(context).forEach { (k, v) -> sb.appendLine("$k: $v") }

        sb.appendLine()
        sb.appendLine("[NETWORK]")
        DeviceInfoHelper.getNetworkStatus(context).forEach { (k, v) -> sb.appendLine("$k: $v") }

        sb.appendLine()
        sb.appendLine("[SENSORS]")
        val sensors = SensorHelper.listSensors(context)
        sb.appendLine("Count: ${sensors.size}")
        sensors.forEach { s ->
            sb.appendLine("- ${s.name} (${s.vendor}) unit=${s.unit} range=${s.maxRange}")
        }

        sb.appendLine()
        sb.appendLine("[HARDWARE FEATURES]")
        sb.appendLine("USB Host: ${if (UsbDetector.isHostSupported(context)) "Supported" else "Not supported"}")
        val ir = IrHelper.info(context)
        sb.appendLine("IR Emitter: ${if (ir.available) "Available" else "Not available"}")
        if (ir.carrierRanges.isNotEmpty()) {
            ir.carrierRanges.forEachIndexed { i, (min, max) ->
                sb.appendLine("IR range ${i + 1}: $min–$max Hz")
            }
        }

        sb.appendLine()
        sb.appendLine("─".repeat(40))
        sb.appendLine("Metrics marked Unavailable are restricted by Android or absent on this device.")
        sb.appendLine("Report generated offline by FeatherOne. No cloud upload.")
        return sb.toString()
    }

    fun buildJson(context: Context): String {
        val root = JSONObject()
        root.put("app", "FeatherOne")
        root.put("version", "1.2.0")
        root.put("generated_at", System.currentTimeMillis())
        root.put("device", JSONObject().apply {
            put("model", DeviceInfoHelper.getDeviceModel())
            put("manufacturer", DeviceInfoHelper.getManufacturer())
            put("android", DeviceInfoHelper.getAndroidVersion())
            DeviceInfoHelper.getBuildInfo().forEach { (k, v) -> put(k, v) }
        })
        val bat = DeviceInfoHelper.getBatteryInfo(context)
        root.put("battery", JSONObject().apply {
            put("level", bat.level)
            put("status", bat.status)
            put("health", bat.health)
            put("temperature_c", bat.temperature)
            put("voltage_mv", bat.voltage)
            put("technology", bat.technology)
        })
        val mem = DeviceInfoHelper.getMemoryInfo(context)
        root.put("memory", JSONObject().apply {
            put("total_bytes", mem.totalMem)
            put("available_bytes", mem.availMem)
            put("used_bytes", mem.usedMem)
            put("low_memory", mem.lowMemory)
        })
        val stor = DeviceInfoHelper.getStorageInfo()
        root.put("storage", JSONObject().apply {
            put("total_bytes", stor.totalBytes)
            put("free_bytes", stor.freeBytes)
            put("used_bytes", stor.usedBytes)
        })
        root.put("cpu", JSONObject().apply {
            DeviceInfoHelper.getCpuInfo().forEach { (k, v) -> put(k, v) }
            put("frequency", JSONObject.NULL)
            put("frequency_note", "Unavailable without root")
        })
        root.put("display", JSONObject().apply {
            DeviceInfoHelper.getDisplayInfo(context).forEach { (k, v) -> put(k, v) }
        })
        root.put("network", JSONObject().apply {
            DeviceInfoHelper.getNetworkStatus(context).forEach { (k, v) -> put(k, v) }
        })
        val sensorsArr = JSONArray()
        SensorHelper.listSensors(context).forEach { s ->
            sensorsArr.put(JSONObject().apply {
                put("name", s.name)
                put("vendor", s.vendor)
                put("type", s.type)
                put("unit", s.unit)
                put("max_range", s.maxRange.toDouble())
                put("resolution", s.resolution.toDouble())
            })
        }
        root.put("sensors", sensorsArr)
        root.put("hardware", JSONObject().apply {
            put("usb_host", UsbDetector.isHostSupported(context))
            put("ir_emitter", IrHelper.info(context).available)
        })
        return root.toString(2)
    }
}
