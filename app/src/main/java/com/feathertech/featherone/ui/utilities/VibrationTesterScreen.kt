package com.feathertech.featherone.ui.utilities

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors

@Composable
fun VibrationTesterScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val vibrator = remember { getVibrator(context) }
    val hasVibrator = vibrator?.hasVibrator() == true
    var durationMs by remember { mutableFloatStateOf(200f) }
    var amplitude by remember { mutableFloatStateOf(128f) }
    var status by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose { vibrator?.cancel() }
    }

    ScreenScaffold(title = "Vibration Tester", onBack = onBack) {
        if (!hasVibrator) {
            NotSupportedMessage("Vibrator")
            return@ScreenScaffold
        }
        FcListPanel(
            listOf(
                "Hardware" to "Available",
                "Amplitude control" to if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) "Supported" else "Not supported"
            )
        )
        FcSectionTitle("Duration")
        Text("${durationMs.toInt()} ms", color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Slider(value = durationMs, onValueChange = { durationMs = it }, valueRange = 50f..2000f)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            FcSectionTitle("Intensity")
            Text("${amplitude.toInt()} / 255", color = c.text, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
            Slider(value = amplitude, onValueChange = { amplitude = it }, valueRange = 1f..255f)
        }

        FcSectionTitle("Actions")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton("Single", primary = true, onClick = {
                vibrateOnce(vibrator, durationMs.toLong(), amplitude.toInt())
                status = "Vibrated ${durationMs.toInt()} ms"
            })
            FcButton("Stop", onClick = { vibrator?.cancel(); status = "Stopped" })
        }
        Spacer(Modifier.height(8.dp))
        FcSectionTitle("Presets")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton("Short", onClick = { vibrateOnce(vibrator, 50, 180); status = "Short" })
            FcButton("Double", onClick = {
                vibratePattern(vibrator, longArrayOf(0, 100, 80, 100), 180)
                status = "Double"
            })
            FcButton("SOS", onClick = {
                // ··· --- ···
                val p = longArrayOf(0, 100, 100, 100, 100, 100, 200, 300, 100, 300, 100, 300, 200, 100, 100, 100, 100, 100)
                vibratePattern(vibrator, p, 200)
                status = "SOS pattern"
            })
        }
        if (status.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(status, color = c.ok, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}

private fun getVibrator(context: Context): Vibrator? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            vm.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    } catch (_: Exception) {
        null
    }
}

private fun vibrateOnce(v: Vibrator?, ms: Long, amp: Int) {
    if (v == null) return
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            v.vibrate(VibrationEffect.createOneShot(ms, amp.coerceIn(1, 255)))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(ms)
        }
    } catch (_: Exception) {}
}

private fun vibratePattern(v: Vibrator?, pattern: LongArray, amp: Int) {
    if (v == null) return
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val amps = IntArray(pattern.size) { i -> if (i % 2 == 0) 0 else amp }
            v.vibrate(VibrationEffect.createWaveform(pattern, amps, -1))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(pattern, -1)
        }
    } catch (_: Exception) {}
}
