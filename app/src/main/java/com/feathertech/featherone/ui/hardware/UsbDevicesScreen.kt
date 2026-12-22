package com.feathertech.featherone.ui.hardware

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.usb.UsbManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.domain.model.UsbDeviceInfo
import com.feathertech.featherone.hardware.UsbDetector
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val ACTION_USB_PERMISSION = "com.feathertech.featherone.USB_PERMISSION"

@Composable
fun UsbDevicesScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val hostSupported = remember { UsbDetector.isHostSupported(context) }
    var devices by remember { mutableStateOf(UsbDetector.listDevices(context)) }
    var selected by remember { mutableStateOf<UsbDeviceInfo?>(null) }
    val events = remember { mutableStateListOf<String>() }
    val usb = remember { context.getSystemService(Context.USB_SERVICE) as? UsbManager }

    fun log(msg: String) {
        val t = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        events.add(0, "$t  $msg")
        while (events.size > 40) events.removeAt(events.lastIndex)
    }

    DisposableEffect(Unit) {
        if (!hostSupported) {
            onDispose { }
        } else {
            val filter = IntentFilter().apply {
                addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED)
                addAction(UsbManager.ACTION_USB_DEVICE_DETACHED)
                addAction(ACTION_USB_PERMISSION)
            }
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    when (intent?.action) {
                        UsbManager.ACTION_USB_DEVICE_ATTACHED -> {
                            log("Device connected")
                            devices = UsbDetector.listDevices(context)
                        }
                        UsbManager.ACTION_USB_DEVICE_DETACHED -> {
                            log("Device disconnected")
                            devices = UsbDetector.listDevices(context)
                            selected = null
                        }
                        ACTION_USB_PERMISSION -> {
                            val granted = intent.getBooleanExtra(UsbManager.EXTRA_PERMISSION_GRANTED, false)
                            log(if (granted) "Permission granted" else "Permission denied")
                            devices = UsbDetector.listDevices(context)
                        }
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            } else {
                context.registerReceiver(receiver, filter)
            }
            onDispose {
                try { context.unregisterReceiver(receiver) } catch (_: Exception) {}
            }
        }
    }

    ScreenScaffold(title = "USB Inspector", onBack = onBack) {
        if (!hostSupported) {
            NotSupportedMessage("USB Host")
            Text("USB Host Not Supported on this device.", color = c.warn, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            return@ScreenScaffold
        }
        FcButton("Refresh", primary = true, onClick = {
            devices = UsbDetector.listDevices(context)
            log("List refreshed")
        })
        Spacer(Modifier.height(8.dp))
        if (devices.isEmpty()) {
            FcCard {
                Text("No USB device connected", color = c.text2, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        } else {
            devices.forEach { d ->
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 3.dp).border(2.dp, c.border, RectangleShape)
                        .background(if (selected?.deviceName == d.deviceName) c.primary.copy(alpha = 0.12f) else c.surface)
                        .clickable { selected = d }.padding(10.dp)
                ) {
                    Text((d.productName ?: d.deviceName).uppercase(), color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(
                        "VID 0x${d.vendorId.toString(16).uppercase().padStart(4,'0')} (${d.vendorId})  PID 0x${d.productId.toString(16).uppercase().padStart(4,'0')} (${d.productId})",
                        color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp
                    )
                    Text(
                        "${UsbDetector.className(d.deviceClass)} · ${if (d.hasPermission) "Permission OK" else "No permission"}",
                        color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp
                    )
                }
            }
        }

        selected?.let { d ->
            FcSectionTitle("Device details")
            FcListPanel(
                listOf(
                    "Name" to d.deviceName,
                    "Manufacturer" to (d.manufacturer ?: "—"),
                    "Product" to (d.productName ?: "—"),
                    "Vendor ID" to "0x${d.vendorId.toString(16).uppercase()} / ${d.vendorId}",
                    "Product ID" to "0x${d.productId.toString(16).uppercase()} / ${d.productId}",
                    "Class" to "${UsbDetector.className(d.deviceClass)} (${d.deviceClass})",
                    "Subclass" to d.deviceSubclass.toString(),
                    "Protocol" to d.deviceProtocol.toString(),
                    "Interfaces" to d.interfaceCount.toString(),
                    "Permission" to if (d.hasPermission) "Granted" else "Not granted",
                    "Endpoints" to d.endpointsSummary,
                    "Serial" to "Only with permission · not shown by default"
                )
            )
            if (!d.hasPermission && usb != null) {
                FcButton("Request permission", primary = true, onClick = {
                    try {
                        val device = usb.deviceList.values.find { it.deviceName == d.deviceName }
                        if (device != null) {
                            val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M)
                                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
                            else PendingIntent.FLAG_UPDATE_CURRENT
                            val pi = PendingIntent.getBroadcast(context, 0, Intent(ACTION_USB_PERMISSION), flags)
                            log("Permission requested")
                            usb.requestPermission(device, pi)
                        }
                    } catch (e: Exception) {
                        log("Permission error: ${e.message}")
                    }
                })
            }
        }

        FcSectionTitle("Events")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton("Clear", onClick = { events.clear() })
        }
        if (events.isEmpty()) {
            Text("No events yet.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        } else {
            events.take(15).forEach {
                Text(it, color = c.text, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
            }
        }
    }
}
