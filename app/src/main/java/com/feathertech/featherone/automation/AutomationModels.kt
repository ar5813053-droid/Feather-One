package com.feathertech.featherone.automation

enum class EventCategory(val label: String) {
    BATTERY("Battery"),
    USB("USB"),
    BLUETOOTH("Bluetooth"),
    SENSOR("Sensor"),
    AUTOMATION("Automation"),
    SYSTEM("System"),
    DIAGNOSTIC("Diagnostic"),
    PERFORMANCE("Performance")
}

data class LoggedEvent(
    val id: String,
    val timestampMs: Long,
    val category: EventCategory,
    val title: String,
    val detail: String
)

enum class TriggerType {
    BATTERY_BELOW,
    BATTERY_ABOVE,
    CHARGING_CONNECTED,
    CHARGING_DISCONNECTED,
    USB_CONNECTED,
    USB_DISCONNECTED,
    SENSOR_BELOW,
    SENSOR_ABOVE,
    MANUAL,
    // Phase 5.5
    STORAGE_LOW,
    RAM_LOW,
    BATTERY_TEMP_HIGH,
    THERMAL_ELEVATED,
    DIAGNOSTIC_WARNING,
    DIAGNOSTIC_FAIL,
    PERFORMANCE_WARNING_REPEAT
}

enum class ActionType {
    IN_APP_ALERT,
    LOCAL_NOTIFICATION,
    LOG_EVENT,
    ALERT_TONE,
    VIBRATE
}

data class AutomationRule(
    val id: String,
    val name: String,
    val enabled: Boolean,
    val trigger: TriggerType,
    val threshold: Float = 0f,
    val sensorType: Int = -1,
    val action: ActionType,
    val cooldownSec: Int = 60,
    val hysteresis: Float = 2f,
    val durationSec: Int = 0,
    val consecutiveRequired: Int = 1,
    val createdAt: Long = System.currentTimeMillis()
)

data class ExecutionRecord(
    val id: String,
    val timestampMs: Long,
    val ruleId: String,
    val ruleName: String,
    val success: Boolean,
    val message: String,
    val dryRun: Boolean
)

data class RuleEvalResult(
    val triggerDetected: Boolean,
    val conditionMatched: Boolean,
    val plannedAction: String,
    val cooldownActive: Boolean,
    val cooldownRemainingSec: Int,
    val validationErrors: List<String>,
    val wouldExecute: Boolean
)
