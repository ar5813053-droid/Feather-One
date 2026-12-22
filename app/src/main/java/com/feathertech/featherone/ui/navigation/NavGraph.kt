package com.feathertech.featherone.ui.navigation

sealed class Screen(val route: String, val label: String) {
    data object Home : Screen("home", "Home")
    data object Tools : Screen("tools", "Tools")
    data object Terminal : Screen("terminal", "Terminal")
    data object Settings : Screen("settings", "Settings")
    data object DeviceInfo : Screen("device_info", "Device Info")
    data object BatteryInfo : Screen("battery_info", "Battery")
    data object StorageInfo : Screen("storage_info", "Storage")
    data object MemoryInfo : Screen("memory_info", "Memory")
    data object CpuInfo : Screen("cpu_info", "CPU")
    data object DisplayInfo : Screen("display_info", "Display")
    data object SensorInfo : Screen("sensor_info", "Sensors")
    data object NetworkStatus : Screen("network_status", "Network")
    data object WifiStatus : Screen("wifi_status", "Wi-Fi")
    data object BluetoothStatus : Screen("bluetooth_status", "Bluetooth")
    data object SystemStatus : Screen("system_status", "System")
    data object LocalNotes : Screen("local_notes", "Notes")
    data object About : Screen("about", "About")
    data object SensorMonitor : Screen("sensor_monitor", "Sensor Monitor")
    data object SensorRecorder : Screen("sensor_recorder", "Sensor Recorder")
    data object CaptureLibrary : Screen("capture_library", "Capture Library")
    data object RecordingDetail : Screen("recording_detail", "Recording")
    data object UsbDevices : Screen("usb_devices", "USB Devices")
    data object PerformanceMonitor : Screen("performance_monitor", "Performance")
    data object IrController : Screen("ir_controller", "IR Controller")
    data object Diagnostics : Screen("diagnostics", "Diagnostics")
    // Phase 4.1
    data object VibrationTester : Screen("vibration_tester", "Vibration")
    data object DisplayTester : Screen("display_tester", "Display Test")
    data object TouchTester : Screen("touch_tester", "Touch Test")
    data object Flashlight : Screen("flashlight", "Flashlight")
    data object AudioTester : Screen("audio_tester", "Audio Test")
    data object ButtonTester : Screen("button_tester", "Button Test")
}

val bottomNavItems = listOf(
    Screen.Home,
    Screen.Tools,
    Screen.Terminal,
    Screen.Settings
)
