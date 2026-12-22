package com.feathertech.featherone.automation

import android.content.Context
import android.media.AudioAttributes
import android.media.ToneGenerator
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.UUID

/**
 * Executes actions when rules fire. Caller decides dry-run vs real.
 */
object AutomationController {

    fun executeAction(
        context: Context,
        rule: AutomationRule,
        dryRun: Boolean,
        ruleRepo: RuleRepository,
        eventLog: EventLogRepository
    ): ExecutionRecord {
        if (dryRun) {
            val rec = ExecutionRecord(
                id = UUID.randomUUID().toString().take(8),
                timestampMs = System.currentTimeMillis(),
                ruleId = rule.id,
                ruleName = rule.name,
                success = true,
                message = "Dry-run: would ${rule.action.name} (not executed)",
                dryRun = true
            )
            ruleRepo.addExecution(rec)
            eventLog.add(EventCategory.AUTOMATION, "Dry-run: ${rule.name}", rec.message)
            return rec
        }

        val result = try {
            when (rule.action) {
                ActionType.IN_APP_ALERT -> {
                    // Surface via event log; UI can observe recent executions
                    eventLog.add(EventCategory.AUTOMATION, "Alert: ${rule.name}", "In-app alert")
                    true to "In-app alert logged"
                }
                ActionType.LOCAL_NOTIFICATION -> {
                    // Notification requires POST_NOTIFICATIONS on 13+; attempt best-effort
                    val ok = tryNotify(context, rule.name)
                    eventLog.add(EventCategory.AUTOMATION, "Notification: ${rule.name}", if (ok) "Posted" else "Permission or API unavailable")
                    ok to if (ok) "Notification posted" else "Notification unavailable"
                }
                ActionType.LOG_EVENT -> {
                    eventLog.add(EventCategory.AUTOMATION, "Rule fired: ${rule.name}", rule.trigger.name)
                    true to "Event logged"
                }
                ActionType.ALERT_TONE -> {
                    playSafeTone()
                    eventLog.add(EventCategory.AUTOMATION, "Tone: ${rule.name}", "Played")
                    true to "Tone played"
                }
                ActionType.VIBRATE -> {
                    vibrateBrief(context)
                    eventLog.add(EventCategory.AUTOMATION, "Vibrate: ${rule.name}", "Vibrated")
                    true to "Vibrated"
                }
            }
        } catch (e: Exception) {
            false to (e.message ?: "Action failed")
        }

        val rec = ExecutionRecord(
            id = UUID.randomUUID().toString().take(8),
            timestampMs = System.currentTimeMillis(),
            ruleId = rule.id,
            ruleName = rule.name,
            success = result.first,
            message = result.second,
            dryRun = false
        )
        ruleRepo.addExecution(rec)
        if (!result.first) {
            eventLog.add(EventCategory.AUTOMATION, "Action failed: ${rule.name}", result.second)
        }
        return rec
    }

    private fun playSafeTone() {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_ALARM, 40) // safe low volume 0-100
            tg.startTone(ToneGenerator.TONE_PROP_BEEP, 200)
            // release after tone
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                try { tg.release() } catch (_: Exception) {}
            }, 400)
        } catch (_: Exception) {}
    }

    private fun vibrateBrief(context: Context) {
        try {
            val v = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(120, 100))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(120)
            }
        } catch (_: Exception) {}
    }

    private fun tryNotify(context: Context, title: String): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = androidx.core.content.ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.POST_NOTIFICATIONS
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                if (!granted) return false
            }
            val channelId = "feather_automation"
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = android.app.NotificationChannel(
                    channelId, "Automation", android.app.NotificationManager.IMPORTANCE_DEFAULT
                )
                nm.createNotificationChannel(ch)
            }
            val notif = androidx.core.app.NotificationCompat.Builder(context, channelId)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("FeatherOne")
                .setContentText(title)
                .setPriority(androidx.core.app.NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()
            nm.notify((System.currentTimeMillis() % 100000).toInt(), notif)
            true
        } catch (_: Exception) {
            false
        }
    }
}
