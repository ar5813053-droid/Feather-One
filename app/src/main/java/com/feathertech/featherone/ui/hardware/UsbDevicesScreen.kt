package com.feathertech.featherone.ui.hardware

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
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
import com.feathertech.featherone.domain.model.UsbDeviceInfo
import com.feathertech.featherone.hardware.UsbDetector
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors

@Composable
fun UsbDevicesScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val hostSupported = remember { UsbDetector.isHostSupported(context) }
    var devices by remember { mutableStateOf(UsbDetector.listDevices(context)) }

    DisposableEffect(Unit) {
        if (!hostSupported) {
            onDispose { }
        } else {
            val filter = IntentFilter().apply {
                addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
            }
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    devices = UsbDetector.listDevices(context)
                }
            }
            context.registerReceiver(receiver, filter)
            onDispose {
                try { context.unregisterReceiver(receiver) } catch (_: Exception) {}
            }
        }
    }

    ScreenScaffold(title = "USB Devices", onBack = onBack) {
        if (!hostSupported) {
            NotSupportedMessage("USB Host")
            Text(
                "USB Host Not Supported on this device.",
                color = c.warn,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
            return@ScreenScaffold
        }

        FcButton("Refresh", primary = true, onClick = {
            devices = UsbDetector.listDevices(context)
        })
        Spacer(Modifier.height(8.dp))

        if (devices.isEmpty()) {
            FcCard {
                Text(
                    "No USB device connected",
                    color = c.text2,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                Text(
                    "Connect a USB OTG device and tap Refresh.",
                    color = c.text2,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
        } else {
            devices.forEach { d ->
                UsbDeviceCard(d)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun UsbDeviceCard(d: UsbDeviceInfo) {
    FcSectionTitle(d.productName ?: d.deviceName)
    FcListPanel(
        listOf(
            "Device" to d.deviceName,
            "Manufacturer" to (d.manufacturer ?: "—"),
            "Product" to (d.productName ?: "—"),
            "Vendor ID" to "0x${d.vendorId.toString(16).uppercase().padStart(4, '0')}",
            "Product ID" to "0x${d.productId.toString(16).uppercase().padStart(4, '0')}",
            "Class" to UsbDetector.className(d.deviceClass),
            "Subclass" to d.deviceSubclass.toString(),
            "Protocol" to d.deviceProtocol.toString(),
            "Interfaces" to d.interfaceCount.toString(),
            "Permission" to if (d.hasPermission) "Granted" else "Not granted",
            "Endpoints" to d.endpointsSummary
        )
    )
}
