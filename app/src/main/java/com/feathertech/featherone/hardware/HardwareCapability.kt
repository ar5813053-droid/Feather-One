package com.feathertech.featherone.hardware

enum class CapabilityStatus {
    AVAILABLE,
    UNAVAILABLE,
    PERMISSION_REQUIRED,
    PERMISSION_DENIED,
    UNSUPPORTED_API,
    UNKNOWN
}

data class HardwareCapability(
    val id: String,
    val displayName: String,
    val category: String,
    val status: CapabilityStatus,
    val permission: String? = null,
    val explanation: String = ""
)

enum class CapCategory(val label: String) {
    POWER("Power"),
    CONNECTIVITY("Connectivity"),
    SENSORS("Sensors"),
    MEDIA("Media"),
    INPUT("Input"),
    PORTS("Ports")
}
