package com.feathertech.featherone.domain.model

enum class ToolCategory(val label: String) {
    DEVICE("Device"),
    SENSORS("Sensors"),
    PERFORMANCE("Performance"),
    HARDWARE("Hardware"),
    STORAGE("Storage"),
    UTILITIES("Utilities"),
    DEVICE_UTILITIES("Device Utilities"),
    SYSTEM("System"),
    CONNECTIVITY("Connectivity"),
    COMPUTING("Computing")
}

data class ToolDefinition(
    val id: String,
    val name: String,
    val description: String,
    val category: ToolCategory,
    val route: String,
    val hardwareRequirement: String = "None",
    val minSdk: Int = 26,
    val available: Boolean = true,
    val phase: Int = 1
)

data class SensorMeta(
    val type: Int,
    val name: String,
    val vendor: String,
    val version: Int,
    val maxRange: Float,
    val resolution: Float,
    val power: Float,
    val minDelayUs: Int,
    val unit: String,
    val axes: Int // 1 or 3 typically
)

data class SensorSample(
    val timestampNs: Long,
    val elapsedMs: Long,
    val values: FloatArray,
    val accuracy: Int
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SensorSample) return false
        return timestampNs == other.timestampNs && accuracy == other.accuracy && values.contentEquals(other.values)
    }
    override fun hashCode(): Int = timestampNs.hashCode() * 31 + values.contentHashCode()
}

data class RecordingMeta(
    val id: String,
    val name: String,
    val sensorName: String,
    val sensorType: Int,
    val createdAt: Long,
    val durationMs: Long,
    val sampleCount: Int,
    val intervalMs: Long,
    val fileName: String
)

data class UsbDeviceInfo(
    val deviceName: String,
    val manufacturer: String?,
    val productName: String?,
    val vendorId: Int,
    val productId: Int,
    val deviceClass: Int,
    val deviceSubclass: Int,
    val deviceProtocol: Int,
    val interfaceCount: Int,
    val hasPermission: Boolean,
    val endpointsSummary: String
)
