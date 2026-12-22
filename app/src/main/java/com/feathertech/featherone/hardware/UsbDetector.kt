package com.feathertech.featherone.hardware

import android.content.Context
import android.hardware.usb.UsbConstants
import android.hardware.usb.UsbDevice
import android.hardware.usb.UsbManager
import com.feathertech.featherone.domain.model.UsbDeviceInfo

object UsbDetector {

    fun isHostSupported(context: Context): Boolean {
        return context.packageManager.hasSystemFeature(
            android.content.pm.PackageManager.FEATURE_USB_HOST
        )
    }

    fun listDevices(context: Context): List<UsbDeviceInfo> {
        if (!isHostSupported(context)) return emptyList()
        val usb = context.getSystemService(Context.USB_SERVICE) as? UsbManager
            ?: return emptyList()
        return usb.deviceList.values.map { d -> toInfo(usb, d) }
    }

    private fun toInfo(usb: UsbManager, d: UsbDevice): UsbDeviceInfo {
        val endpoints = buildString {
            for (i in 0 until d.interfaceCount) {
                val iface = d.getInterface(i)
                append("IF$i cls=${iface.interfaceClass} eps=${iface.endpointCount}")
                if (i < d.interfaceCount - 1) append("; ")
            }
        }
        return UsbDeviceInfo(
            deviceName = d.deviceName,
            manufacturer = try { d.manufacturerName } catch (_: Exception) { null },
            productName = try { d.productName } catch (_: Exception) { null },
            vendorId = d.vendorId,
            productId = d.productId,
            deviceClass = d.deviceClass,
            deviceSubclass = d.deviceSubclass,
            deviceProtocol = d.deviceProtocol,
            interfaceCount = d.interfaceCount,
            hasPermission = usb.hasPermission(d),
            endpointsSummary = endpoints.ifBlank { "—" }
        )
    }

    fun className(cls: Int): String = when (cls) {
        UsbConstants.USB_CLASS_AUDIO -> "Audio"
        UsbConstants.USB_CLASS_COMM -> "CDC"
        UsbConstants.USB_CLASS_HID -> "HID"
        UsbConstants.USB_CLASS_PRINTER -> "Printer"
        UsbConstants.USB_CLASS_MASS_STORAGE -> "Mass Storage"
        UsbConstants.USB_CLASS_HUB -> "Hub"
        UsbConstants.USB_CLASS_CDC_DATA -> "CDC Data"
        UsbConstants.USB_CLASS_CSCID -> "Smart Card"
        UsbConstants.USB_CLASS_CONTENT_SEC -> "Content Security"
        UsbConstants.USB_CLASS_VIDEO -> "Video"
        UsbConstants.USB_CLASS_WIRELESS_CONTROLLER -> "Wireless"
        UsbConstants.USB_CLASS_MISC -> "Misc"
        UsbConstants.USB_CLASS_VENDOR_SPEC -> "Vendor Spec"
        UsbConstants.USB_CLASS_PER_INTERFACE -> "Per Interface"
        else -> "Class $cls"
    }
}
