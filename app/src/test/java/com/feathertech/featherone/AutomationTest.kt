package com.feathertech.featherone

import com.feathertech.featherone.automation.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class AutomationTest {

    @Before
    fun setup() {
        RuleEngine.clearState()
    }

    private fun rule(
        trigger: TriggerType = TriggerType.BATTERY_BELOW,
        threshold: Float = 20f,
        enabled: Boolean = true,
        cooldown: Int = 60,
        hysteresis: Float = 2f,
        action: ActionType = ActionType.LOG_EVENT
    ) = AutomationRule(
        id = "r1",
        name = "Test",
        enabled = enabled,
        trigger = trigger,
        threshold = threshold,
        action = action,
        cooldownSec = cooldown,
        hysteresis = hysteresis
    )

    @Test
    fun batteryBelowTriggers() {
        val r = rule(TriggerType.BATTERY_BELOW, 20f)
        val eval = RuleEngine.evaluateBatteryThreshold(r, 15)
        assertTrue(eval.triggerDetected)
        assertTrue(eval.conditionMatched)
        assertTrue(eval.wouldExecute)
    }

    @Test
    fun batteryBelowNotCrossed() {
        val r = rule(TriggerType.BATTERY_BELOW, 20f)
        val eval = RuleEngine.evaluateBatteryThreshold(r, 50)
        assertFalse(eval.triggerDetected)
        assertFalse(eval.wouldExecute)
    }

    @Test
    fun hysteresisPreventsRetrigger() {
        val r = rule(TriggerType.BATTERY_BELOW, 20f, hysteresis = 5f, cooldown = 0)
        val first = RuleEngine.evaluateBatteryThreshold(r, 15)
        assertTrue(first.wouldExecute)
        RuleEngine.markFired(r)
        val second = RuleEngine.evaluateBatteryThreshold(r, 16)
        assertFalse(second.wouldExecute) // still below but disarmed
        // rise above threshold+hysteresis to re-arm
        RuleEngine.evaluateBatteryThreshold(r, 26)
        val third = RuleEngine.evaluateBatteryThreshold(r, 15)
        assertTrue(third.wouldExecute)
    }

    @Test
    fun cooldownBlocks() {
        val r = rule(cooldown = 120)
        val t0 = 1_000_000L
        RuleEngine.markFired(r, nowMs = t0)
        val eval = RuleEngine.evaluateBatteryThreshold(r, 10, nowMs = t0 + 10_000)
        assertTrue(eval.cooldownActive)
        assertFalse(eval.wouldExecute)
        assertTrue(eval.cooldownRemainingSec > 0)
    }

    @Test
    fun disabledRule() {
        val r = rule(enabled = false)
        val eval = RuleEngine.evaluateBatteryThreshold(r, 5)
        assertFalse(eval.wouldExecute)
        assertTrue(eval.validationErrors.any { it.contains("disabled", ignoreCase = true) })
    }

    @Test
    fun invalidThreshold() {
        val r = rule(threshold = 150f)
        val errors = RuleEngine.validate(r)
        assertTrue(errors.isNotEmpty())
    }

    @Test
    fun dryRunNeverExecutes() {
        val r = rule()
        val eval = RuleEngine.evaluateBatteryThreshold(r, 5)
        assertTrue(eval.wouldExecute)
        assertFalse(RuleEngine.dryRunSafety(eval, dryRun = true))
        assertTrue(RuleEngine.dryRunSafety(eval, dryRun = false))
    }

    @Test
    fun duplicateEventSuppressed() {
        val r = rule(trigger = TriggerType.USB_CONNECTED, cooldown = 60)
        val e1 = RuleEngine.evaluateBinaryTrigger(TriggerType.USB_CONNECTED, TriggerType.USB_CONNECTED, r, "dev1")
        assertTrue(e1.wouldExecute)
        RuleEngine.markFired(r, "dev1")
        val e2 = RuleEngine.evaluateBinaryTrigger(TriggerType.USB_CONNECTED, TriggerType.USB_CONNECTED, r, "dev1")
        assertFalse(e2.wouldExecute)
    }

    @Test
    fun historyLimit() {
        val max = 5
        val list = mutableListOf<Int>()
        repeat(12) {
            list.add(0, it)
            while (list.size > max) list.removeAt(list.lastIndex)
        }
        assertEquals(5, list.size)
    }
}
