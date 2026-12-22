package com.feathertech.featherone.hardware

import android.content.Context
import android.os.Build
import com.feathertech.featherone.utils.DeviceInfoHelper
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object HardwareReportExporter {

    fun buildText(context: Context): String {
        val sb = StringBuilder()
        val ts = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        sb.appendLine("FeatherOne Hardware Report")
        sb.appendLine("Version: 1.4.0")
        sb.appendLine("Generated: $ts")
        sb.appendLine("Privacy: no IMEI/IMSI/phone/Android ID/MAC/precise location")
        sb.appendLine("─".repeat(40))

        sb.appendLine("\n[DEVICE]")
        sb.appendLine("Manufacturer: ${Build.MANUFACTURER}")
        sb.appendLine("Brand: ${Build.BRAND}")
        sb.appendLine("Model: ${Build.MODEL}")
        sb.appendLine("Device: ${Build.DEVICE}")
        sb.appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        sb.appendLine("Security patch: ${Build.VERSION.SECURITY_PATCH}")
        sb.appendLine("ABIs: ${Build.SUPPORTED_ABIS.joinToString()}")

        val bat = BatteryMonitor.snapshot(context)
        sb.appendLine("\n[BATTERY]")
        sb.appendLine("Percent: ${bat.percent}%")
        sb.appendLine("Status: ${bat.status}")
        sb.appendLine("Health: ${bat.health}")
        sb.appendLine("Temp: ${bat.temperatureC ?: "Unavailable"}")
        sb.appendLine("Voltage: ${bat.voltageMv ?: "Unavailable"}")
        sb.appendLine("Current: ${BatteryMonitor.formatCurrent(bat.currentUa)}")
        sb.appendLine("Power est.: ${BatteryMonitor.formatPower(bat.powerMw)}")
        sb.appendLine("Plugged: ${bat.plugged}")

        val mem = DeviceInfoHelper.getMemoryInfo(context)
        sb.appendLine("\n[MEMORY]")
        sb.appendLine("Total: ${DeviceInfoHelper.formatBytes(mem.totalMem)}")
        sb.appendLine("Available: ${DeviceInfoHelper.formatBytes(mem.availMem)}")

        val stor = DeviceInfoHelper.getStorageInfo()
        sb.appendLine("\n[STORAGE]")
        sb.appendLine("Total: ${DeviceInfoHelper.formatBytes(stor.totalBytes)}")
        sb.appendLine("Free: ${DeviceInfoHelper.formatBytes(stor.freeBytes)}")

        sb.appendLine("\n[DISPLAY]")
        DeviceInfoHelper.getDisplayInfo(context).forEach { (k, v) -> sb.appendLine("$k: $v") }

        sb.appendLine("\n[CAPABILITIES]")
        HardwareCapabilityManager.detectAll(context).forEach { cap ->
            sb.appendLine("${cap.displayName}: ${cap.status.name} — ${cap.explanation}")
        }

        sb.appendLine("\n[SENSORS]")
        SensorHelper.listSensors(context).forEach { s ->
            sb.appendLine("${s.name} (${s.vendor}) unit=${s.unit}")
        }

        val ir = IrHelper.info(context)
        sb.appendLine("\n[IR]")
        sb.appendLine("Available: ${ir.available}")
        ir.carrierRanges.forEachIndexed { i, (a, b) -> sb.appendLine("Range $i: $a–$b Hz") }

        sb.appendLine("\n[USB]")
        sb.appendLine("Host supported: ${UsbDetector.isHostSupported(context)}")
        UsbDetector.listDevices(context).forEach { d ->
            sb.appendLine("${d.productName ?: d.deviceName} VID=0x${d.vendorId.toString(16)} PID=0x${d.productId.toString(16)}")
        }

        sb.appendLine("\n─ Report offline · no cloud upload ─")
        return sb.toString()
    }

    fun buildJson(context: Context): String {
        val root = JSONObject()
        root.put("app", "FeatherOne")
        root.put("version", "1.4.0")
        root.put("generated_at", System.currentTimeMillis())
        root.put("privacy_note", "No IMEI/IMSI/phone/Android ID/MAC/precise location")
        root.put("device", JSONObject().apply {
            put("manufacturer", Build.MANUFACTURER)
            put("brand", Build.BRAND)
            put("model", Build.MODEL)
            put("android", Build.VERSION.RELEASE)
            put("api", Build.VERSION.SDK_INT)
            put("security_patch", Build.VERSION.SECURITY_PATCH)
            put("abis", JSONArray(Build.SUPPORTED_ABIS.toList()))
        })
        val bat = BatteryMonitor.snapshot(context)
        root.put("battery", JSONObject().apply {
            put("percent", bat.percent)
            put("status", bat.status)
            put("health", bat.health)
            put("temperature_c", bat.temperatureC)
            put("voltage_mv", bat.voltageMv)
            put("current_ua", bat.currentUa)
            put("power_mw_estimate", bat.powerMw)
            put("plugged", bat.plugged)
        })
        val caps = JSONArray()
        HardwareCapabilityManager.detectAll(context).forEach { c ->
            caps.put(JSONObject().apply {
                put("id", c.id)
                put("name", c.displayName)
                put("status", c.status.name)
                put("explanation", c.explanation)
            })
        }
        root.put("capabilities", caps)
        return root.toString(2)
    }

    fun buildCsv(context: Context): String {
        val sb = StringBuilder("section,key,value\n")
        fun row(section: String, key: String, value: String) {
            sb.appendLine("$section,\"$key\",\"${value.replace("\"", "\"\"")}\"")
        }
        row("meta", "version", "1.4.0")
        row("meta", "model", Build.MODEL)
        row("meta", "android", "${Build.VERSION.RELEASE}")
        val bat = BatteryMonitor.snapshot(context)
        row("battery", "percent", "${bat.percent}")
        row("battery", "status", bat.status)
        row("battery", "health", bat.health)
        row("battery", "temp_c", "${bat.temperatureC}")
        row("battery", "voltage_mv", "${bat.voltageMv}")
        row("battery", "current_ua", "${bat.currentUa}")
        HardwareCapabilityManager.detectAll(context).forEach { c ->
            row("capability", c.displayName, c.status.name)
        }
        return sb.toString()
    }
}
