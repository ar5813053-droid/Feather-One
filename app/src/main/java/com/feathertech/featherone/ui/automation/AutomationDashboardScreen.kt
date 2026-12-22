package com.feathertech.featherone.ui.automation

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.automation.*
import com.feathertech.featherone.hardware.BatteryMonitor
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.navigation.Screen
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AutomationDashboardScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val ruleRepo = remember { RuleRepository(context) }
    val eventLog = remember { EventLogRepository(context) }
    var rules by remember { mutableStateOf(ruleRepo.list()) }
    var events by remember { mutableStateOf(eventLog.list()) }
    var execs by remember { mutableStateOf(ruleRepo.executions()) }
    var monitoring by remember { mutableStateOf(false) }
    var lastAlert by remember { mutableStateOf("") }
    var lastPct by remember { mutableIntStateOf(-1) }

    LaunchedEffect(monitoring) {
        while (monitoring) {
            val snap = BatteryMonitor.snapshot(context)
            if (snap.percent >= 0 && snap.percent != lastPct) {
                if (lastPct >= 0) {
                    eventLog.add(EventCategory.BATTERY, "Battery ${lastPct}% → ${snap.percent}%")
                }
                lastPct = snap.percent
                rules.filter { it.enabled }.forEach { rule ->
                    if (rule.trigger == TriggerType.BATTERY_BELOW || rule.trigger == TriggerType.BATTERY_ABOVE) {
                        val eval = RuleEngine.evaluateBatteryThreshold(rule, snap.percent)
                        if (eval.wouldExecute) {
                            RuleEngine.markFired(rule)
                            val rec = AutomationController.executeAction(context, rule, dryRun = false, ruleRepo, eventLog)
                            if (rule.action == ActionType.IN_APP_ALERT) {
                                lastAlert = "ALERT: ${rule.name} — ${rec.message}"
                            }
                        }
                    }
                    if (rule.trigger == TriggerType.CHARGING_CONNECTED && snap.plugged != "Unplugged") {
                        val key = "chg_${snap.plugged}"
                        val eval = RuleEngine.evaluateBinaryTrigger(
                            rule.trigger, TriggerType.CHARGING_CONNECTED, rule, key
                        )
                        if (eval.wouldExecute) {
                            RuleEngine.markFired(rule, key)
                            eventLog.add(EventCategory.BATTERY, "Charging connected", snap.plugged)
                            AutomationController.executeAction(context, rule, false, ruleRepo, eventLog)
                        }
                    }
                    if (rule.trigger == TriggerType.CHARGING_DISCONNECTED && snap.plugged == "Unplugged") {
                        val key = "chg_off"
                        val eval = RuleEngine.evaluateBinaryTrigger(
                            rule.trigger, TriggerType.CHARGING_DISCONNECTED, rule, key
                        )
                        if (eval.wouldExecute) {
                            RuleEngine.markFired(rule, key)
                            eventLog.add(EventCategory.BATTERY, "Charging disconnected")
                            AutomationController.executeAction(context, rule, false, ruleRepo, eventLog)
                        }
                    }
                }
                rules = ruleRepo.list()
                events = eventLog.list()
                execs = ruleRepo.executions()
            }
            delay(3000)
        }
    }
    DisposableEffect(Unit) {
        onDispose { monitoring = false }
    }

    ScreenScaffold(title = "Automation Lab", onBack = onBack) {
        Text(
            "Foreground monitoring only. Stops when you leave or disable. No background claims.",
            color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp
        )
        FcListPanel(
            listOf(
                "Total rules" to rules.size.toString(),
                "Enabled" to rules.count { it.enabled }.toString(),
                "Monitoring" to if (monitoring) "ACTIVE" else "OFF",
                "Events" to events.size.toString(),
                "Executions" to execs.size.toString(),
                "Failed" to execs.count { !it.success && !it.dryRun }.toString()
            )
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton(
                if (monitoring) "Stop monitoring" else "Start monitoring",
                primary = true,
                onClick = {
                    monitoring = !monitoring
                    if (monitoring) {
                        eventLog.add(EventCategory.SYSTEM, "Automation monitoring started")
                        lastPct = BatteryMonitor.snapshot(context).percent
                    } else {
                        eventLog.add(EventCategory.SYSTEM, "Automation monitoring stopped")
                    }
                    events = eventLog.list()
                }
            )
            FcButton("Rules", onClick = { onNavigate(Screen.RuleBuilder.route) })
            FcButton("Events", onClick = { onNavigate(Screen.EventLogger.route) })
        }
        if (lastAlert.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(lastAlert, color = c.warn, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        FcSectionTitle("Recent events")
        events.take(6).forEach { e ->
            val t = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(e.timestampMs))
            Text("$t  [${e.category.label}] ${e.title}", color = c.text, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }
        FcSectionTitle("Recent executions")
        execs.take(6).forEach { e ->
            val t = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(e.timestampMs))
            val tag = if (e.dryRun) "DRY" else if (e.success) "OK" else "FAIL"
            Text("$t  [$tag] ${e.ruleName}: ${e.message}", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        }
    }
}
