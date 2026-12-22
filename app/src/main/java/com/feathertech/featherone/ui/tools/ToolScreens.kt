package com.feathertech.featherone.ui.tools

import com.feathertech.featherone.ui.components.FcCard
import com.feathertech.featherone.ui.components.FcButton
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import com.feathertech.featherone.utils.DeviceInfoHelper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

@Composable
fun DeviceInfoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val items = remember {
        listOf(
            "Model" to DeviceInfoHelper.getDeviceModel(),
            "Manufacturer" to DeviceInfoHelper.getManufacturer(),
            "Device name" to DeviceInfoHelper.getDeviceName(context),
            "Android" to DeviceInfoHelper.getAndroidVersion()
        ) + DeviceInfoHelper.getBuildInfo().map { it.key to it.value }
    }
    ScreenScaffold(title = "Device Info", onBack = onBack) {
        FcListPanel(items)
    }
}

@Composable
fun BatteryInfoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val battery = remember { DeviceInfoHelper.getBatteryInfo(context) }
    ScreenScaffold(title = "Battery", onBack = onBack) {
        FcListPanel(
            listOf(
                "Level" to if (battery.level >= 0) "${battery.level}%" else "Unknown",
                "Status" to battery.status,
                "Charging" to if (battery.isCharging) "Yes" else "No",
                "Health" to battery.health,
                "Temperature" to (battery.temperature?.let { "%.1f °C".format(it) } ?: "N/A"),
                "Voltage" to (battery.voltage?.let { "$it mV" } ?: "N/A"),
                "Technology" to (battery.technology ?: "N/A")
            )
        )
    }
}

@Composable
fun StorageInfoScreen(onBack: () -> Unit) {
    val storage = remember { DeviceInfoHelper.getStorageInfo() }
    val usedPct = if (storage.totalBytes > 0)
        ((storage.usedBytes * 100) / storage.totalBytes).toInt() else 0
    ScreenScaffold(title = "Storage", onBack = onBack) {
        FcListPanel(
            listOf(
                "Total" to DeviceInfoHelper.formatBytes(storage.totalBytes),
                "Used" to DeviceInfoHelper.formatBytes(storage.usedBytes),
                "Free" to DeviceInfoHelper.formatBytes(storage.freeBytes),
                "Used %" to "$usedPct%"
            )
        )
    }
}

@Composable
fun MemoryInfoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val mem = remember { DeviceInfoHelper.getMemoryInfo(context) }
    ScreenScaffold(title = "Memory / RAM", onBack = onBack) {
        FcListPanel(
            listOf(
                "Total" to DeviceInfoHelper.formatBytes(mem.totalMem),
                "Available" to DeviceInfoHelper.formatBytes(mem.availMem),
                "Used" to DeviceInfoHelper.formatBytes(mem.usedMem),
                "Low memory" to if (mem.lowMemory) "Yes" else "No"
            )
        )
    }
}

@Composable
fun CpuInfoScreen(onBack: () -> Unit) {
    val info = remember { DeviceInfoHelper.getCpuInfo() }
    ScreenScaffold(title = "CPU", onBack = onBack) {
        if (info.isEmpty()) {
            NotSupportedMessage("CPU details")
        } else {
            FcListPanel(info.map { it.key to it.value })
        }
    }
}

@Composable
fun DisplayInfoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val info = remember { DeviceInfoHelper.getDisplayInfo(context) }
    ScreenScaffold(title = "Display", onBack = onBack) {
        FcListPanel(info.map { it.key to it.value })
    }
}

@Composable
fun SensorInfoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val sensors = remember { DeviceInfoHelper.getSensorList(context) }
    val c = LocalFeatherColors.current
    ScreenScaffold(title = "Sensors", onBack = onBack) {
        Text(
            text = "${sensors.size} sensors detected",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(8.dp))
        if (sensors.isEmpty()) {
            NotSupportedMessage("Sensors")
        } else {
            FcListPanel(sensors.mapIndexed { i, s -> "Sensor ${i + 1}" to s })
        }
    }
}

@Composable
fun NetworkStatusScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val info = remember { DeviceInfoHelper.getNetworkStatus(context) }
    ScreenScaffold(title = "Network", onBack = onBack) {
        FcListPanel(info.map { it.key to it.value })
    }
}

@Composable
fun WifiStatusScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val info = remember { DeviceInfoHelper.getWifiStatus(context) }
    ScreenScaffold(title = "Wi-Fi", onBack = onBack) {
        FcListPanel(info.map { it.key to it.value })
    }
}

@Composable
fun BluetoothStatusScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    var refreshKey by remember { mutableIntStateOf(0) }
    val needsRuntime = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val granted = remember(refreshKey) { DeviceInfoHelper.hasBluetoothConnectPermission(context) }
    val info = remember(refreshKey) { DeviceInfoHelper.getBluetoothStatus(context) }
    var permanentlyDenied by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted && activity != null) {
            permanentlyDenied = !ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                android.Manifest.permission.BLUETOOTH_CONNECT
            )
        } else {
            permanentlyDenied = false
        }
        refreshKey++
    }

    ScreenScaffold(title = "Bluetooth", onBack = onBack) {
        FcListPanel(info.map { it.key to it.value })

        if (needsRuntime && !granted) {
            Spacer(Modifier.height(12.dp))
            FcCard {
                Text(
                    "Bluetooth permission required",
                    color = c.warn,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    "BLUETOOTH_CONNECT is needed to read adapter name and address on Android 12+.",
                    color = c.text2,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FcButton(
                        text = "Grant Permission",
                        primary = true,
                        onClick = {
                            permissionLauncher.launch(android.Manifest.permission.BLUETOOTH_CONNECT)
                        }
                    )
                    if (permanentlyDenied) {
                        FcButton(
                            text = "Open Settings",
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                                context.startActivity(intent)
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        FcButton("Refresh", onClick = { refreshKey++ })
    }
}

@Composable
fun SystemStatusScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val battery = remember { DeviceInfoHelper.getBatteryInfo(context) }
    val mem = remember { DeviceInfoHelper.getMemoryInfo(context) }
    val storage = remember { DeviceInfoHelper.getStorageInfo() }
    val network = remember { DeviceInfoHelper.getNetworkStatus(context) }
    ScreenScaffold(title = "System Status", onBack = onBack) {
        FcSectionTitle("Summary")
        FcListPanel(
            listOf(
                "Device" to DeviceInfoHelper.getDeviceModel(),
                "Android" to DeviceInfoHelper.getAndroidVersion(),
                "Battery" to if (battery.level >= 0) "${battery.level}% (${battery.status})" else "—",
                "RAM free" to DeviceInfoHelper.formatBytes(mem.availMem),
                "Storage free" to DeviceInfoHelper.formatBytes(storage.freeBytes),
                "Network" to (network["Type"] ?: network["Status"] ?: "—")
            )
        )
    }
}
