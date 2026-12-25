package com.feathertech.featherone.automation

/**
 * Pure evaluation logic — unit-testable without Android framework.
 */
object RuleEngine {

    /** Last armed state per rule for hysteresis (true = currently in "crossed" region). */
    private val armed = mutableMapOf<String, Boolean>()
    private val lastFireMs = mutableMapOf<String, Long>()
    private val lastEventKey = mutableMapOf<String, String>()
    private val consecutiveHits = mutableMapOf<String, Int>()

    fun clearState() {
        armed.clear()
        lastFireMs.clear()
        lastEventKey.clear()
        consecutiveHits.clear()
    }

    fun validate(rule: AutomationRule): List<String> {
        val errors = mutableListOf<String>()
        if (rule.name.isBlank()) errors += "Name required"
        if (rule.cooldownSec < 0) errors += "Cooldown cooldown invalid"
        if (rule.hysteresis < 0f) errors += "Hysteresis invalid"
        when (rule.trigger) {
            TriggerType.BATTERY_BELOW, TriggerType.BATTERY_ABOVE -> {
                if (rule.threshold !in 0f..100f) errors += "Battery threshold must be 0–100"
            }
            TriggerType.SENSOR_BELOW, TriggerType.SENSOR_ABOVE -> {
                if (rule.sensorType < 0) errors += "Sensor type required"
            }
            else -> {}
        }
        return errors
    }

    fun cooldownRemainingSec(rule: AutomationRule, nowMs: Long = System.currentTimeMillis()): Int {
        val last = lastFireMs[rule.id] ?: return 0
        val elapsed = (nowMs - last) / 1000
        val remain = rule.cooldownSec - elapsed
        return if (remain > 0) remain.toInt() else 0
    }

    fun isCooldownActive(rule: AutomationRule, nowMs: Long = System.currentTimeMillis()): Boolean =
        cooldownRemainingSec(rule, nowMs) > 0

    /**
     * Evaluate whether a battery threshold rule should fire.
     * Hysteresis: after firing BELOW, must rise above threshold+hysteresis before re-arming.
     */
    fun evaluateBatteryThreshold(
        rule: AutomationRule,
        percent: Int,
        nowMs: Long = System.currentTimeMillis()
    ): RuleEvalResult {
        val errors = validate(rule)
        if (!rule.enabled) {
            return RuleEvalResult(false, false, rule.action.name, false, 0, errors + "Rule disabled", false)
        }
        if (errors.isNotEmpty()) {
            return RuleEvalResult(false, false, rule.action.name, false, 0, errors, false)
        }
        val cd = cooldownRemainingSec(rule, nowMs)
        val isBelow = rule.trigger == TriggerType.BATTERY_BELOW
        val crossed = if (isBelow) percent.toFloat() <= rule.threshold else percent.toFloat() >= rule.threshold
        val wasArmed = armed[rule.id] ?: true
        // re-arm when leaving the band by hysteresis
        if (isBelow) {
            if (percent.toFloat() >= rule.threshold + rule.hysteresis) armed[rule.id] = true
        } else {
            if (percent.toFloat() <= rule.threshold - rule.hysteresis) armed[rule.id] = true
        }
        val currentlyArmed = armed[rule.id] ?: true
        val condition = crossed && currentlyArmed
        val would = condition && cd == 0 && rule.enabled && errors.isEmpty()
        return RuleEvalResult(
            triggerDetected = crossed,
            conditionMatched = condition,
            plannedAction = rule.action.name,
            cooldownActive = cd > 0,
            cooldownRemainingSec = cd,
            validationErrors = errors,
            wouldExecute = would
        )
    }

    fun evaluateBinaryTrigger(
        rule: TriggerType,
        event: TriggerType,
        ruleObj: AutomationRule,
        eventKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): RuleEvalResult {
        val errors = validate(ruleObj)
        if (!ruleObj.enabled) {
            return RuleEvalResult(false, false, ruleObj.action.name, false, 0, listOf("Rule disabled"), false)
        }
        val triggerDetected = rule == event
        val cd = cooldownRemainingSec(ruleObj, nowMs)
        val dup = lastEventKey[ruleObj.id] == eventKey && cd > 0
        val condition = triggerDetected && !dup
        val would = condition && cd == 0 && errors.isEmpty()
        return RuleEvalResult(
            triggerDetected = triggerDetected,
            conditionMatched = condition,
            plannedAction = ruleObj.action.name,
            cooldownActive = cd > 0,
            cooldownRemainingSec = cd,
            validationErrors = errors + if (dup) listOf("Duplicate event suppressed") else emptyList(),
            wouldExecute = would
        )
    }

    fun evaluateSensorThreshold(
        rule: AutomationRule,
        value: Float,
        nowMs: Long = System.currentTimeMillis()
    ): RuleEvalResult {
        val errors = validate(rule)
        if (!rule.enabled) {
            return RuleEvalResult(false, false, rule.action.name, false, 0, listOf("Rule disabled"), false)
        }
        val cd = cooldownRemainingSec(rule, nowMs)
        val isBelow = rule.trigger == TriggerType.SENSOR_BELOW
        val crossed = if (isBelow) value <= rule.threshold else value >= rule.threshold
        if (isBelow) {
            if (value >= rule.threshold + rule.hysteresis) armed[rule.id] = true
        } else {
            if (value <= rule.threshold - rule.hysteresis) armed[rule.id] = true
        }
        val currentlyArmed = armed[rule.id] ?: true
        val condition = crossed && currentlyArmed
        return RuleEvalResult(
            triggerDetected = crossed,
            conditionMatched = condition,
            plannedAction = rule.action.name,
            cooldownActive = cd > 0,
            cooldownRemainingSec = cd,
            validationErrors = errors,
            wouldExecute = condition && cd == 0 && errors.isEmpty()
        )
    }

    /** Mark rule as fired (updates cooldown + disarms for hysteresis). */
    fun markFired(rule: AutomationRule, eventKey: String = "", nowMs: Long = System.currentTimeMillis()) {
        lastFireMs[rule.id] = nowMs
        armed[rule.id] = false
        if (eventKey.isNotEmpty()) lastEventKey[rule.id] = eventKey
    }

    fun dryRunSafety(result: RuleEvalResult, dryRun: Boolean): Boolean {
        // During dry-run, wouldExecute is informational only — caller must not execute
        return if (dryRun) false else result.wouldExecute
    }



    /**
     * Generic numeric threshold with hysteresis, cooldown and consecutive readings.
     * crossedLow=true means fire when value <= threshold.
     */
    fun evaluateNumericThreshold(
        rule: AutomationRule,
        value: Float,
        crossedLow: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): RuleEvalResult {
        val errors = validate(rule).toMutableList()
        if (!rule.enabled) {
            return RuleEvalResult(false, false, rule.action.name, false, 0, listOf("Rule disabled"), false)
        }
        if (errors.isNotEmpty()) {
            return RuleEvalResult(false, false, rule.action.name, false, 0, errors, false)
        }
        val crossed = if (crossedLow) value <= rule.threshold else value >= rule.threshold
        if (crossedLow) {
            if (value >= rule.threshold + rule.hysteresis) {
                armed[rule.id] = true
                consecutiveHits[rule.id] = 0
            }
        } else {
            if (value <= rule.threshold - rule.hysteresis) {
                armed[rule.id] = true
                consecutiveHits[rule.id] = 0
            }
        }
        val hits = if (crossed) (consecutiveHits[rule.id] ?: 0) + 1 else 0
        consecutiveHits[rule.id] = hits
        val need = rule.consecutiveRequired.coerceAtLeast(1)
        val currentlyArmed = armed[rule.id] ?: true
        val condition = crossed && currentlyArmed && hits >= need
        val cd = cooldownRemainingSec(rule, nowMs)
        val would = condition && cd == 0
        if (would) {
            armed[rule.id] = false
            lastFireMs[rule.id] = nowMs
            consecutiveHits[rule.id] = 0
        }
        return RuleEvalResult(crossed, condition, rule.action.name, cd > 0, cd, errors, would)
    }

    fun evaluateFlagTrigger(
        rule: AutomationRule,
        flag: Boolean,
        eventKey: String,
        nowMs: Long = System.currentTimeMillis()
    ): RuleEvalResult {
        val errors = validate(rule)
        if (!rule.enabled) {
            return RuleEvalResult(false, false, rule.action.name, false, 0, listOf("Rule disabled"), false)
        }
        val cd = cooldownRemainingSec(rule, nowMs)
        val dup = lastEventKey[rule.id] == eventKey && cd > 0
        val condition = flag && !dup
        val would = condition && cd == 0 && errors.isEmpty()
        if (would) {
            lastFireMs[rule.id] = nowMs
            lastEventKey[rule.id] = eventKey
        }
        return RuleEvalResult(flag, condition, rule.action.name, cd > 0, cd, errors, would)
    }
}
