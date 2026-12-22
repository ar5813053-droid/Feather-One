package com.feathertech.featherone.hardware

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.location.LocationManager
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.content.ContextCompat

object HardwareCapabilityManager {

    fun detectAll(context: Context): List<HardwareCapability> {
        val list = mutableListOf<HardwareCapability>()
        val pm = context.packageManager

        list += HardwareCapability(
            "battery", "Battery monitoring", CapCategory.POWER.label,
            CapabilityStatus.AVAILABLE, explanation = "BatteryManager + sticky broadcast"
        )

        val usbHost = pm.hasSystemFeature(PackageManager.FEATURE_USB_HOST)
        list += HardwareCapability(
            "usb_host", "USB Host", CapCategory.PORTS.label,
            if (usbHost) CapabilityStatus.AVAILABLE else CapabilityStatus.UNAVAILABLE,
            explanation = if (usbHost) "USB OTG host supported" else "No USB Host feature"
        )

        val ir = IrHelper.info(context)
        list += HardwareCapability(
            "ir", "IR emitter", CapCategory.PORTS.label,
            if (ir.available) CapabilityStatus.AVAILABLE else CapabilityStatus.UNAVAILABLE,
            permission = "android.permission.TRANSMIT_IR",
            explanation = if (ir.available) "ConsumerIrManager present" else "No IR emitter"
        )

        val bt = BluetoothAdapter.getDefaultAdapter()
        val btStatus = when {
            bt == null -> CapabilityStatus.UNAVAILABLE
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val granted = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.BLUETOOTH_CONNECT
                ) == PackageManager.PERMISSION_GRANTED
                if (granted) CapabilityStatus.AVAILABLE else CapabilityStatus.PERMISSION_REQUIRED
            }
            else -> CapabilityStatus.AVAILABLE
        }
        list += HardwareCapability(
            "bluetooth", "Bluetooth", CapCategory.CONNECTIVITY.label, btStatus,
            permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Manifest.permission.BLUETOOTH_CONNECT else null,
            explanation = if (bt == null) "No Bluetooth adapter" else "Adapter present"
        )

        list += HardwareCapability(
            "wifi", "Wi-Fi", CapCategory.CONNECTIVITY.label,
            if (pm.hasSystemFeature(PackageManager.FEATURE_WIFI)) CapabilityStatus.AVAILABLE else CapabilityStatus.UNAVAILABLE
        )

        val nfc = try { NfcAdapter.getDefaultAdapter(context) } catch (_: Exception) { null }
        list += HardwareCapability(
            "nfc", "NFC", CapCategory.CONNECTIVITY.label,
            if (nfc != null) CapabilityStatus.AVAILABLE else CapabilityStatus.UNAVAILABLE
        )

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val hasGps = lm?.allProviders?.contains(LocationManager.GPS_PROVIDER) == true
        list += HardwareCapability(
            "gps", "GPS", CapCategory.CONNECTIVITY.label,
            if (hasGps) CapabilityStatus.AVAILABLE else CapabilityStatus.UNAVAILABLE,
            explanation = "Capability only; location permission not requested here"
        )

        val flash = hasFlash(context)
        list += HardwareCapability(
            "flashlight", "Flashlight / torch", CapCategory.MEDIA.label,
            if (flash) CapabilityStatus.AVAILABLE else CapabilityStatus.UNAVAILABLE,
            permission = Manifest.permission.CAMERA
        )

        list += HardwareCapability(
            "camera", "Camera", CapCategory.MEDIA.label,
            if (pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)) CapabilityStatus.AVAILABLE else CapabilityStatus.UNAVAILABLE
        )

        list += HardwareCapability(
            "microphone", "Microphone", CapCategory.MEDIA.label,
            if (pm.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)) CapabilityStatus.AVAILABLE else CapabilityStatus.UNAVAILABLE,
            permission = Manifest.permission.RECORD_AUDIO
        )

        val vib = hasVibrator(context)
        list += HardwareCapability(
            "vibration", "Vibration", CapCategory.INPUT.label,
            if (vib) CapabilityStatus.AVAILABLE else CapabilityStatus.UNAVAILABLE
        )

        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        fun sensorCap(id: String, name: String, type: Int) {
            val s = sm.getDefaultSensor(type)
            list += HardwareCapability(
                id, name, CapCategory.SENSORS.label,
                if (s != null) CapabilityStatus.AVAILABLE else CapabilityStatus.UNAVAILABLE,
                explanation = s?.name ?: "Not present"
            )
        }
        sensorCap("accel", "Accelerometer", Sensor.TYPE_ACCELEROMETER)
        sensorCap("gyro", "Gyroscope", Sensor.TYPE_GYROSCOPE)
        sensorCap("mag", "Magnetometer", Sensor.TYPE_MAGNETIC_FIELD)
        sensorCap("prox", "Proximity", Sensor.TYPE_PROXIMITY)
        sensorCap("light", "Ambient light", Sensor.TYPE_LIGHT)
        sensorCap("pressure", "Pressure", Sensor.TYPE_PRESSURE)

        val sensorCount = sm.getSensorList(Sensor.TYPE_ALL).size
        list += HardwareCapability(
            "sensors_count", "Sensors ($sensorCount total)", CapCategory.SENSORS.label,
            CapabilityStatus.AVAILABLE, explanation = "$sensorCount sensors reported by SensorManager"
        )

        return list
    }

    private fun hasFlash(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            cm.cameraIdList.any {
                cm.getCameraCharacteristics(it).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }
        } catch (_: Exception) {
            false
        }
    }

    private fun hasVibrator(context: Context): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator.hasVibrator()
            } else {
                @Suppress("DEPRECATION")
                (context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator).hasVibrator()
            }
        } catch (_: Exception) {
            false
        }
    }
}
