package com.feathertech.featherone.data

import android.content.Context
import android.hardware.ConsumerIrManager
import android.hardware.usb.UsbManager
import android.os.Build
import com.feathertech.featherone.domain.model.ToolCategory
import com.feathertech.featherone.domain.model.ToolDefinition
import com.feathertech.featherone.ui.navigation.Screen

object ToolRegistry {

    fun allTools(context: Context? = null): List<ToolDefinition> {
        val hasIr = context?.let { hasIrHardware(it) } ?: true
        val hasUsbHost = context?.let { hasUsbHost(it) } ?: true

        return listOf(
            // Phase 1
            ToolDefinition("device_info", "Device Information", "Model, build and system identity", ToolCategory.DEVICE, Screen.DeviceInfo.route, phase = 1),
            ToolDefinition("battery", "Battery Information", "Level, health, temperature, voltage", ToolCategory.DEVICE, Screen.BatteryInfo.route, phase = 1),
            ToolDefinition("storage", "Storage Information", "Internal storage usage", ToolCategory.STORAGE, Screen.StorageInfo.route, phase = 1),
            ToolDefinition("memory", "RAM / Memory", "Total and available memory", ToolCategory.PERFORMANCE, Screen.MemoryInfo.route, phase = 1),
            ToolDefinition("cpu", "CPU Information", "Architecture and cores", ToolCategory.PERFORMANCE, Screen.CpuInfo.route, phase = 1),
            ToolDefinition("display", "Display Information", "Resolution and density", ToolCategory.DEVICE, Screen.DisplayInfo.route, phase = 1),
            ToolDefinition("sensors_list", "Sensor Information", "List of available sensors", ToolCategory.SENSORS, Screen.SensorInfo.route, phase = 1),
            ToolDefinition("network", "Network Status", "Active network type", ToolCategory.CONNECTIVITY, Screen.NetworkStatus.route, phase = 1),
            ToolDefinition("wifi", "Wi-Fi Status", "SSID, RSSI, link speed", ToolCategory.CONNECTIVITY, Screen.WifiStatus.route, phase = 1),
            ToolDefinition("bluetooth", "Bluetooth Status", "Adapter state", ToolCategory.CONNECTIVITY, Screen.BluetoothStatus.route, phase = 1),
            ToolDefinition("system", "System Status", "Quick system summary", ToolCategory.SYSTEM, Screen.SystemStatus.route, phase = 1),
            ToolDefinition("notes", "Local Notes", "Offline text notes", ToolCategory.UTILITIES, Screen.LocalNotes.route, phase = 1),
            ToolDefinition("terminal", "Terminal", "Built-in command interface", ToolCategory.COMPUTING, Screen.Terminal.route, phase = 1),

            // Phase 2
            ToolDefinition(
                "sensor_monitor", "Sensor Monitor", "Live readings and graphs",
                ToolCategory.SENSORS, Screen.SensorMonitor.route, phase = 2
            ),
            ToolDefinition(
                "sensor_recorder", "Sensor Recorder", "Record sensor data to CSV",
                ToolCategory.SENSORS, Screen.SensorRecorder.route, phase = 2
            ),
            ToolDefinition(
                "capture_library", "Capture Library", "Saved sensor recordings",
                ToolCategory.STORAGE, Screen.CaptureLibrary.route, phase = 2
            ),
            ToolDefinition(
                "usb_devices", "USB Devices", "USB OTG device detection",
                ToolCategory.HARDWARE, Screen.UsbDevices.route,
                hardwareRequirement = "USB Host",
                available = hasUsbHost,
                phase = 2
            ),
            ToolDefinition(
                "performance", "Performance Monitor", "Live RAM, battery, storage",
                ToolCategory.PERFORMANCE, Screen.PerformanceMonitor.route, phase = 2
            ),
            ToolDefinition(
                "ir_controller", "IR Controller", "Built-in IR transmitter",
                ToolCategory.HARDWARE, Screen.IrController.route,
                hardwareRequirement = "Consumer IR",
                available = hasIr,
                phase = 2
            ),
            // Phase 3
            ToolDefinition(
                "diagnostics", "Device Diagnostics", "Local report with export",
                ToolCategory.SYSTEM, Screen.Diagnostics.route, phase = 3
            ),
            ToolDefinition(
                "diagnostics_engine", "Diagnostics Engine", "Full device scan · PASS/WARN/FAIL",
                ToolCategory.SYSTEM, Screen.DiagnosticsEngine.route, phase = 5
            ),
            ToolDefinition(
                "benchmark_lab", "Benchmark Lab", "Bounded CPU/mem/storage micro-tests",
                ToolCategory.SYSTEM, Screen.BenchmarkLab.route, phase = 5
            ),
            ToolDefinition(
                "hardware_health", "Hardware Health", "Evidence-based health assessment",
                ToolCategory.SYSTEM, Screen.HardwareHealth.route, phase = 5
            ),
            ToolDefinition(
                "smart_reports", "Smart Reports", "Diagnostics + health + export",
                ToolCategory.SYSTEM, Screen.SmartReports.route, phase = 5
            ),
            ToolDefinition(
                "troubleshoot", "Troubleshoot", "Offline rule-based guidance",
                ToolCategory.SYSTEM, Screen.Troubleshoot.route, phase = 5
            ),
            ToolDefinition(
                "device_info_center", "Device Info Center", "Hardware inventory (no private IDs)",
                ToolCategory.SYSTEM, Screen.DeviceInfoCenter.route, phase = 5
            ),

            // Phase 4.1 Device Utilities
            ToolDefinition(
                "vibration", "Vibration Tester", "Vibrate patterns and duration",
                ToolCategory.DEVICE_UTILITIES, Screen.VibrationTester.route, phase = 4
            ),
            ToolDefinition(
                "display_test", "Display Tester", "Color, gradient and dead-pixel screens",
                ToolCategory.DEVICE_UTILITIES, Screen.DisplayTester.route, phase = 4
            ),
            ToolDefinition(
                "touch_test", "Touchscreen Tester", "Multi-touch trails and coordinates",
                ToolCategory.DEVICE_UTILITIES, Screen.TouchTester.route, phase = 4
            ),
            ToolDefinition(
                "flashlight", "Flashlight Controller", "Torch on/off and timed modes",
                ToolCategory.DEVICE_UTILITIES, Screen.Flashlight.route,
                hardwareRequirement = "Camera flash",
                phase = 4
            ),
            ToolDefinition(
                "audio_test", "Audio Tester", "Tone, channels and mic level",
                ToolCategory.DEVICE_UTILITIES, Screen.AudioTester.route,
                hardwareRequirement = "Speaker / mic",
                phase = 4
            ),
            ToolDefinition(
                "button_test", "Button Tester", "Volume and key event viewer",
                ToolCategory.DEVICE_UTILITIES, Screen.ButtonTester.route, phase = 4
            ),
            // Phase 4.2
            ToolDefinition(
                "battery_lab", "Battery Lab", "Live graphs and charging sessions",
                ToolCategory.PERFORMANCE, Screen.BatteryLab.route, phase = 4
            ),
            ToolDefinition(
                "usb_inspector", "USB Inspector V2", "Devices, permission, events",
                ToolCategory.HARDWARE, Screen.UsbInspector.route,
                hardwareRequirement = "USB Host",
                available = hasUsbHost,
                phase = 4
            ),
            ToolDefinition(
                "hardware_lab", "Hardware Lab", "Unified hardware dashboard",
                ToolCategory.HARDWARE, Screen.HardwareDashboard.route, phase = 4
            ),
            ToolDefinition(
                "capabilities", "Hardware Capabilities", "Capability detection matrix",
                ToolCategory.HARDWARE, Screen.HardwareCapabilities.route, phase = 4
            ),
            ToolDefinition(
                "hw_report", "Hardware Report", "Export hardware report",
                ToolCategory.SYSTEM, Screen.HardwareReport.route, phase = 4
            ),
            // Phase 4.3
            ToolDefinition(
                "automation_lab", "Automation Lab", "Rules, events, monitoring",
                ToolCategory.SYSTEM, Screen.AutomationDashboard.route, phase = 4
            ),
            ToolDefinition(
                "event_logger", "Event Logger", "Searchable event history",
                ToolCategory.SYSTEM, Screen.EventLogger.route, phase = 4
            ),
            ToolDefinition(
                "rule_builder", "Rule Builder", "When → condition → action",
                ToolCategory.SYSTEM, Screen.RuleBuilder.route, phase = 4
            )
        )
    }

    fun byCategory(context: Context?): Map<ToolCategory, List<ToolDefinition>> =
        allTools(context).groupBy { it.category }

    private fun hasIrHardware(context: Context): Boolean {
        return try {
            val ir = context.getSystemService(Context.CONSUMER_IR_SERVICE) as? ConsumerIrManager
            ir?.hasIrEmitter() == true
        } catch (_: Exception) {
            false
        }
    }

    private fun hasUsbHost(context: Context): Boolean {
        return try {
            context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_USB_HOST)
        } catch (_: Exception) {
            false
        }
    }
}
