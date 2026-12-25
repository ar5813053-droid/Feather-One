package com.feathertech.featherone.ui.automation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.automation.*
import com.feathertech.featherone.hardware.BatteryMonitor
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import java.util.UUID

@Composable
fun RuleBuilderScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val ruleRepo = remember { RuleRepository(context) }
    val eventLog = remember { EventLogRepository(context) }
    var rules by remember { mutableStateOf(ruleRepo.list()) }
    var name by remember { mutableStateOf("") }
    var trigger by remember { mutableStateOf(TriggerType.BATTERY_BELOW) }
    var action by remember { mutableStateOf(ActionType.LOG_EVENT) }
    var threshold by remember { mutableFloatStateOf(20f) }
    var cooldown by remember { mutableFloatStateOf(60f) }
    var hysteresis by remember { mutableFloatStateOf(2f) }
    var dryResult by remember { mutableStateOf<RuleEvalResult?>(null) }
    var status by remember { mutableStateOf("") }

    fun refresh() { rules = ruleRepo.list() }

    ScreenScaffold(title = "Rule Builder", onBack = onBack) {
        Text("When → Condition → Action · Cooldown & hysteresis applied", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp)

        FcSectionTitle("Name")
        BasicTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth().border(2.dp, c.border, RectangleShape).background(c.surface).padding(10.dp),
            textStyle = TextStyle(color = c.text, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
            cursorBrush = SolidColor(c.primary),
            singleLine = true,
            decorationBox = { inner ->
                if (name.isEmpty()) Text("Rule name…", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                inner()
            }
        )

        FcSectionTitle("Trigger")
        TriggerType.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { t ->
                    FcButton(
                        t.name.replace('_', ' ').take(18),
                        primary = trigger == t,
                        onClick = { trigger = t },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(4.dp))
        }

        if (trigger == TriggerType.BATTERY_BELOW || trigger == TriggerType.BATTERY_ABOVE ||
            trigger == TriggerType.SENSOR_BELOW || trigger == TriggerType.SENSOR_ABOVE
        ) {
            FcSectionTitle("Threshold: ${threshold.toInt()}")
            Slider(value = threshold, onValueChange = { threshold = it }, valueRange = 0f..100f)
        }

        FcSectionTitle("Cooldown: ${cooldown.toInt()}s · Hysteresis: ${hysteresis.toInt()}")
        Slider(value = cooldown, onValueChange = { cooldown = it }, valueRange = 0f..300f)
        Slider(value = hysteresis, onValueChange = { hysteresis = it }, valueRange = 0f..20f)

        FcSectionTitle("Action")
        ActionType.entries.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { a ->
                    FcButton(
                        a.name.replace('_', ' ').take(16),
                        primary = action == a,
                        onClick = { action = a },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(4.dp))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton("Save rule", primary = true, onClick = {
                val r = ruleRepo.create(
                    name = name.ifBlank { "Rule ${rules.size + 1}" },
                    trigger = trigger,
                    action = action,
                    threshold = threshold,
                    cooldownSec = cooldown.toInt(),
                    hysteresis = hysteresis
                )
                val errs = RuleEngine.validate(r)
                if (errs.isNotEmpty()) {
                    status = "Saved with warnings: ${errs.joinToString()}"
                } else {
                    status = "Saved: ${r.name}"
                }
                name = ""
                refresh()
            })
            FcButton("Dry-run", onClick = {
                val draft = AutomationRule(
                    id = "dry",
                    name = name.ifBlank { "Draft" },
                    enabled = true,
                    trigger = trigger,
                    threshold = threshold,
                    action = action,
                    cooldownSec = cooldown.toInt(),
                    hysteresis = hysteresis
                )
                val pct = BatteryMonitor.snapshot(context).percent
                val sample = com.feathertech.featherone.performance.PerformanceSampler.sample(context)
                dryResult = when (trigger) {
                    TriggerType.BATTERY_BELOW, TriggerType.BATTERY_ABOVE ->
                        RuleEngine.evaluateBatteryThreshold(draft, pct.coerceAtLeast(0))
                    TriggerType.STORAGE_LOW ->
                        RuleEngine.evaluateNumericThreshold(draft, sample.storageUsedPct, crossedLow = false)
                    TriggerType.RAM_LOW ->
                        RuleEngine.evaluateNumericThreshold(draft, 100f - sample.ramUsedPct, crossedLow = true)
                    TriggerType.BATTERY_TEMP_HIGH ->
                        RuleEngine.evaluateNumericThreshold(
                            draft, sample.batteryTempC ?: 0f, crossedLow = false
                        )
                    TriggerType.THERMAL_ELEVATED ->
                        RuleEngine.evaluateNumericThreshold(draft, sample.thermalCode.toFloat(), crossedLow = false)
                    TriggerType.DIAGNOSTIC_WARNING, TriggerType.DIAGNOSTIC_FAIL,
                    TriggerType.PERFORMANCE_WARNING_REPEAT ->
                        RuleEngine.evaluateFlagTrigger(draft, false, "dry_${trigger.name}")
                    TriggerType.MANUAL ->
                        RuleEvalResult(true, true, action.name, false, 0, emptyList(), true)
                    else ->
                        RuleEvalResult(false, false, action.name, false, 0, listOf("Dry-run demo limited for this trigger"), false)
                }
                // Never execute actions in dry-run path
                val safe = RuleEngine.dryRunSafety(dryResult!!, dryRun = true)
                AutomationController.executeAction(context, draft, dryRun = true, ruleRepo, eventLog)
                status = if (!safe) "Dry-run complete — no actions executed" else "ERROR: dry-run safety failed"
            })
            FcButton("Manual fire", onClick = {
                val enabled = rules.filter { it.enabled && it.trigger == TriggerType.MANUAL }
                if (enabled.isEmpty()) {
                    status = "No enabled MANUAL rules"
                } else {
                    enabled.forEach { r ->
                        val eval = RuleEngine.evaluateBinaryTrigger(TriggerType.MANUAL, TriggerType.MANUAL, r, "manual_${System.currentTimeMillis()}")
                        if (eval.wouldExecute) {
                            RuleEngine.markFired(r, "manual")
                            AutomationController.executeAction(context, r, false, ruleRepo, eventLog)
                        }
                    }
                    status = "Manual trigger processed"
                    refresh()
                }
            })
        }

        dryResult?.let { r ->
            FcSectionTitle("Dry-run result")
            FcListPanel(
                listOf(
                    "Trigger detected" to r.triggerDetected.toString(),
                    "Condition matched" to r.conditionMatched.toString(),
                    "Planned action" to r.plannedAction,
                    "Cooldown" to if (r.cooldownActive) "${r.cooldownRemainingSec}s" else "None",
                    "Would execute" to r.wouldExecute.toString(),
                    "Errors" to (r.validationErrors.joinToString().ifEmpty { "None" })
                )
            )
        }

        if (status.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(status, color = c.ok, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        FcSectionTitle("Saved rules")
        if (rules.isEmpty()) {
            Text("No rules yet.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        } else {
            rules.forEach { r ->
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp).border(2.dp, c.border, RectangleShape)
                        .background(c.surface).padding(8.dp)
                ) {
                    Text(r.name.uppercase(), color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text(
                        "${r.trigger.name} → ${r.action.name}  thr=${r.threshold}  cd=${r.cooldownSec}s",
                        color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FcButton(if (r.enabled) "Disable" else "Enable", onClick = {
                            ruleRepo.setEnabled(r.id, !r.enabled)
                            refresh()
                        })
                        FcButton("Delete", onClick = {
                            ruleRepo.delete(r.id)
                            refresh()
                        })
                    }
                }
            }
        }
    }
}
