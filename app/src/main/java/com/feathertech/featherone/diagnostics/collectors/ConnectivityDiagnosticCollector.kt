package com.feathertech.featherone.diagnostics.collectors

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import com.feathertech.featherone.diagnostics.DiagnosticCategory
import com.feathertech.featherone.diagnostics.DiagnosticCollector
import com.feathertech.featherone.diagnostics.DiagnosticFinding
import com.feathertech.featherone.diagnostics.DiagnosticMetric
import com.feathertech.featherone.diagnostics.DiagnosticStatus
import com.feathertech.featherone.diagnostics.DiagnosticThresholds
import com.feathertech.featherone.hardware.UsbDetector
import com.feathertech.featherone.utils.DeviceInfoHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.isActive

class ConnectivityDiagnosticCollector : DiagnosticCollector {
    override val category = DiagnosticCategory.CONNECTIVITY
    override val label = "Connectivity"

    override suspend fun collect(context: Context, scope: CoroutineScope): DiagnosticFinding {
        val start = System.currentTimeMillis()
        return try {
            if (!scope.isActive) {
                return DiagnosticFinding(category, "Connectivity Diagnostics", DiagnosticStatus.WARNING,
                    emptyList(), 0, "Cancelled")
            }
            val metrics = mutableListOf<DiagnosticMetric>()
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            if (cm == null) {
                metrics += DiagnosticMetric("net", "Network", "Unavailable", DiagnosticStatus.UNAVAILABLE)
            } else {
                val net = cm.activeNetwork
                val caps = net?.let { cm.getNetworkCapabilities(it) }
                val connected = caps != null
                metrics += DiagnosticMetric(
                    "connected", "Network connected", if (connected) "Yes" else "No",
                    DiagnosticStatus.PASS
                )
                val validated = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
                metrics += DiagnosticMetric(
                    "validated", "Validated network", if (caps == null) "Unavailable" else if (validated) "Yes" else "No",
                    if (caps == null) DiagnosticStatus.UNAVAILABLE else DiagnosticStatus.PASS,
                    detail = "System capability; not a speed test"
                )
                val transports = buildList {
                    if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) add("Wi-Fi")
                    if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true) add("Cellular")
                    if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true) add("Ethernet")
                    if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH) == true) add("Bluetooth")
                }
                metrics += DiagnosticMetric(
                    "transport", "Transports",
                    transports.joinToString().ifBlank { "None / Unavailable" },
                    DiagnosticStatus.PASS
                )
                metrics += DiagnosticMetric(
                    "wifi", "Wi-Fi transport",
                    if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) "Active" else "Not active",
                    DiagnosticStatus.PASS,
                    detail = "SSID not collected (no location permission)"
                )
            }

            // Bluetooth
            val adapter = try { BluetoothAdapter.getDefaultAdapter() } catch (_: Exception) { null }
            if (adapter == null) {
                metrics += DiagnosticMetric("bt", "Bluetooth adapter", "Unavailable", DiagnosticStatus.UNAVAILABLE)
            } else {
                metrics += DiagnosticMetric("bt_present", "Bluetooth present", "Yes", DiagnosticStatus.PASS)
                val needConnect = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                val granted = !needConnect || DeviceInfoHelper.hasBluetoothConnectPermission(context)
                if (!granted) {
                    metrics += DiagnosticMetric(
                        "bt_state", "Bluetooth state", "Permission required",
                        DiagnosticStatus.UNAVAILABLE,
                        detail = "BLUETOOTH_CONNECT not granted; adapter presence still known"
                    )
                } else {
                    val on = try { adapter.isEnabled } catch (_: Exception) { null }
                    metrics += DiagnosticMetric(
                        "bt_state", "Bluetooth enabled",
                        when (on) { true -> "Yes"; false -> "No"; null -> "Unavailable" },
                        DiagnosticThresholds.obtained(on != null)
                    )
                }
            }

            val usbHost = UsbDetector.isHostSupported(context)
            metrics += DiagnosticMetric(
                "usb_host", "USB Host", if (usbHost) "Supported" else "Not supported",
                if (usbHost) DiagnosticStatus.PASS else DiagnosticStatus.UNAVAILABLE
            )
            if (usbHost) {
                val devices = try { UsbDetector.listDevices(context) } catch (_: Exception) { emptyList() }
                metrics += DiagnosticMetric(
                    "usb_count", "USB devices connected", devices.size.toString(), DiagnosticStatus.PASS
                )
            }

            DiagnosticFinding(
                category, "Connectivity Diagnostics",
                DiagnosticThresholds.aggregate(metrics.map { it.status }),
                metrics, System.currentTimeMillis() - start
            )
        } catch (e: Exception) {
            DiagnosticFinding(category, "Connectivity Diagnostics", DiagnosticStatus.ERROR, emptyList(),
                System.currentTimeMillis() - start, e.message)
        }
    }
}
