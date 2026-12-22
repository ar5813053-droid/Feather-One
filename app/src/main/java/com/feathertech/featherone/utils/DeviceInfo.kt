package com.feathertech.featherone.utils

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import android.util.DisplayMetrics
import android.view.WindowManager
import java.io.File
import java.util.Locale

data class BatteryInfo(
    val level: Int,
    val isCharging: Boolean,
    val status: String,
    val health: String,
    val temperature: Float?,
    val voltage: Int?,
    val technology: String?
)

data class StorageInfo(
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long
)

data class MemoryInfo(
    val totalMem: Long,
    val availMem: Long,
    val usedMem: Long,
    val lowMemory: Boolean
)

object DeviceInfoHelper {

    fun getDeviceModel(): String = Build.MODEL
    fun getManufacturer(): String = Build.MANUFACTURER
    fun getAndroidVersion(): String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    fun getDeviceName(context: Context): String {
        return try {
            Settings.Global.getString(context.contentResolver, "device_name")
                ?: Build.MODEL
        } catch (_: Exception) {
            Build.MODEL
        }
    }

    fun getBatteryInfo(context: Context): BatteryInfo {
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
            BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE -> "Failure"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }
        val temp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, -1)?.let {
            if (it > 0) it / 10f else null
        }
        val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1)?.takeIf { it > 0 }
        val tech = intent?.getStringExtra(BatteryManager.EXTRA_TECHNOLOGY)
        val charging = status == "Charging" || status == "Full"
        return BatteryInfo(pct, charging, status, health, temp, voltage, tech)
    }

    fun getStorageInfo(): StorageInfo {
        val path = Environment.getDataDirectory()
        val stat = StatFs(path.path)
        val total = stat.blockCountLong * stat.blockSizeLong
        val free = stat.availableBlocksLong * stat.blockSizeLong
        return StorageInfo(total, free, total - free)
    }

    fun getMemoryInfo(context: Context): MemoryInfo {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        val total = mi.totalMem
        val avail = mi.availMem
        return MemoryInfo(total, avail, total - avail, mi.lowMemory)
    }

    fun getCpuInfo(): Map<String, String> {
        val map = linkedMapOf<String, String>()
        map["Architecture"] = Build.SUPPORTED_ABIS.joinToString()
        map["Hardware"] = Build.HARDWARE
        map["Board"] = Build.BOARD
        try {
            val cores = Runtime.getRuntime().availableProcessors()
            map["Cores"] = cores.toString()
        } catch (_: Exception) {}
        try {
            File("/proc/cpuinfo").readLines().forEach { line ->
                if (line.startsWith("Hardware") || line.startsWith("model name") || line.startsWith("Processor")) {
                    val parts = line.split(":", limit = 2)
                    if (parts.size == 2) map[parts[0].trim()] = parts[1].trim()
                }
            }
        } catch (_: Exception) {}
        return map
    }

    fun getDisplayInfo(context: Context): Map<String, String> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        val map = linkedMapOf<String, String>()
        map["Resolution"] = "${metrics.widthPixels} × ${metrics.heightPixels}"
        map["Density"] = String.format(Locale.US, "%.1f dpi", metrics.densityDpi.toFloat())
        map["Scaled density"] = String.format(Locale.US, "%.2f", metrics.scaledDensity)
        map["Refresh"] = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                "${wm.defaultDisplay.mode.refreshRate.toInt()} Hz"
            } catch (_: Exception) {
                "Unknown"
            }
        } else "Unknown"
        return map
    }

    fun getSensorList(context: Context): List<String> {
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        return sm.getSensorList(Sensor.TYPE_ALL).map { "${it.name} (${it.vendor})" }.sorted()
    }

    fun getNetworkStatus(context: Context): Map<String, String> {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val map = linkedMapOf<String, String>()
        val network = cm.activeNetwork
        if (network == null) {
            map["Status"] = "Offline"
            return map
        }
        val caps = cm.getNetworkCapabilities(network)
        if (caps == null) {
            map["Status"] = "Unknown"
            return map
        }
        val type = when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Cellular"
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            else -> "Other"
        }
        map["Status"] = "Connected"
        map["Type"] = type
        map["Validated"] = if (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)) "Yes" else "No"
        return map
    }

    fun getWifiStatus(context: Context): Map<String, String> {
        val map = linkedMapOf<String, String>()
        try {
            val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
            @Suppress("DEPRECATION")
            val info = wifi.connectionInfo
            map["Enabled"] = if (wifi.isWifiEnabled) "Yes" else "No"
            if (info != null && info.networkId != -1) {
                @Suppress("DEPRECATION")
                val ssid = info.ssid?.replace("\"", "") ?: "Unknown"
                map["SSID"] = if (ssid == "<unknown ssid>") "Hidden / permission needed" else ssid
                map["RSSI"] = "${info.rssi} dBm"
                map["Link speed"] = "${info.linkSpeed} Mbps"
                map["Frequency"] = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    "${info.frequency} MHz"
                } else "N/A"
            } else {
                map["Connection"] = "Not connected"
            }
        } catch (e: SecurityException) {
            map["Error"] = "Permission denied"
        } catch (e: Exception) {
            map["Error"] = e.message ?: "Unavailable"
        }
        return map
    }

    fun hasBluetoothConnectPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            androidx.core.content.ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.BLUETOOTH_CONNECT
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun getBluetoothStatus(context: Context): Map<String, String> {
        val map = linkedMapOf<String, String>()
        try {
            val adapter = android.bluetooth.BluetoothAdapter.getDefaultAdapter()
            if (adapter == null) {
                map["Hardware"] = "Not supported on this device"
                map["Status"] = "Unavailable"
                return map
            }
            map["Hardware"] = "Available"
            val needsRuntime = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            val granted = hasBluetoothConnectPermission(context)
            map["Permission"] = when {
                !needsRuntime -> "Not required (pre-Android 12)"
                granted -> "Granted"
                else -> "Required"
            }
            if (needsRuntime && !granted) {
                map["Enabled"] = "—"
                map["Name"] = "Permission needed"
                map["Address"] = "Permission needed"
                return map
            }
            map["Enabled"] = try {
                if (adapter.isEnabled) "Yes" else "No"
            } catch (_: SecurityException) {
                "Permission needed"
            }
            map["Name"] = try {
                adapter.name ?: "Unknown"
            } catch (_: SecurityException) {
                "Permission needed"
            }
            map["Address"] = try {
                @Suppress("DEPRECATION")
                val addr = adapter.address
                when {
                    addr.isNullOrBlank() -> "Address unavailable"
                    // Android placeholder / restricted MAC
                    addr.equals("02:00:00:00:00:00", ignoreCase = true) -> "Address unavailable"
                    else -> addr
                }
            } catch (_: SecurityException) {
                "Permission needed"
            }
        } catch (e: SecurityException) {
            map["Status"] = "Permission denied (BLUETOOTH_CONNECT)"
        } catch (e: Exception) {
            map["Status"] = e.message ?: "Unavailable"
        }
        return map
    }

    fun formatBytes(bytes: Long): String {
        val kb = 1024.0
        val mb = kb * 1024
        val gb = mb * 1024
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun getBuildInfo(): Map<String, String> {
        return linkedMapOf(
            "Brand" to Build.BRAND,
            "Device" to Build.DEVICE,
            "Product" to Build.PRODUCT,
            "Hardware" to Build.HARDWARE,
            "Board" to Build.BOARD,
            "Bootloader" to Build.BOOTLOADER,
            "Fingerprint" to Build.FINGERPRINT.take(40) + "…",
            "ID" to Build.ID,
            "Tags" to Build.TAGS,
            "Type" to Build.TYPE,
            "User" to Build.USER,
            "Host" to Build.HOST,
            "Time" to Build.TIME.toString()
        )
    }
}
