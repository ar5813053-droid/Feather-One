package com.feathertech.featherone.ui.utilities

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.*
import kotlin.math.sin

@Composable
fun AudioTesterScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var freq by remember { mutableFloatStateOf(440f) }
    var playing by remember { mutableStateOf(false) }
    var micLevel by remember { mutableFloatStateOf(0f) }
    var micActive by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var track by remember { mutableStateOf<AudioTrack?>(null) }
    var record by remember { mutableStateOf<AudioRecord?>(null) }
    var playJob by remember { mutableStateOf<Job?>(null) }
    var micJob by remember { mutableStateOf<Job?>(null) }

    fun stopTone() {
        playJob?.cancel()
        playJob = null
        try { track?.stop() } catch (_: Exception) {}
        try { track?.release() } catch (_: Exception) {}
        track = null
        playing = false
    }

    fun stopMic() {
        micJob?.cancel()
        micJob = null
        try { record?.stop() } catch (_: Exception) {}
        try { record?.release() } catch (_: Exception) {}
        record = null
        micActive = false
        micLevel = 0f
    }

    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) status = "Mic permission granted" else status = "Mic permission denied"
    }

    DisposableEffect(Unit) {
        onDispose {
            stopTone()
            stopMic()
        }
    }

    fun startTone(left: Boolean = true, right: Boolean = true) {
        stopTone()
        val sampleRate = 22050
        val durationSec = 2
        val n = sampleRate * durationSec
        val buf = ShortArray(n * 2)
        val amp = 0.2 // safe default volume
        for (i in 0 until n) {
            val s = (sin(2.0 * Math.PI * freq * i / sampleRate) * Short.MAX_VALUE * amp).toInt().toShort()
            buf[i * 2] = if (left) s else 0
            buf[i * 2 + 1] = if (right) s else 0
        }
        val at = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                    .build()
            )
            .setBufferSizeInBytes(buf.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        at.write(buf, 0, buf.size)
        at.play()
        track = at
        playing = true
        status = "Playing ${freq.toInt()} Hz"
        playJob = scope.launch {
            delay((durationSec * 1000).toLong())
            stopTone()
            status = "Tone finished"
        }
    }

    fun startMic() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        stopMic()
        val sr = 16000
        val minBuf = AudioRecord.getMinBufferSize(sr, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        if (minBuf <= 0) {
            status = "Mic not available"
            return
        }
        try {
            val ar = AudioRecord(
                MediaRecorder.AudioSource.MIC, sr,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf * 2
            )
            if (ar.state != AudioRecord.STATE_INITIALIZED) {
                ar.release()
                status = "Mic init failed"
                return
            }
            ar.startRecording()
            record = ar
            micActive = true
            status = "Mic metering…"
            micJob = scope.launch(Dispatchers.Default) {
                val buf = ShortArray(minBuf)
                while (isActive) {
                    val n = ar.read(buf, 0, buf.size)
                    if (n > 0) {
                        var sum = 0.0
                        for (i in 0 until n) sum += kotlin.math.abs(buf[i].toDouble())
                        val avg = (sum / n / Short.MAX_VALUE).toFloat()
                        withContext(Dispatchers.Main) { micLevel = avg.coerceIn(0f, 1f) }
                    }
                    delay(50)
                }
            }
        } catch (e: Exception) {
            status = "Mic error: ${e.message}"
        }
    }

    ScreenScaffold(title = "Audio Tester", onBack = onBack) {
        FcSectionTitle("Tone generator")
        Text("Frequency ${freq.toInt()} Hz · safe volume", color = c.text, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
        Slider(value = freq, onValueChange = { freq = it }, valueRange = 200f..2000f)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton("Both", primary = true, onClick = { startTone(true, true) })
            FcButton("Left", onClick = { startTone(true, false) })
            FcButton("Right", onClick = { startTone(false, true) })
            FcButton("Stop", onClick = { stopTone(); status = "Stopped" })
        }
        FcSectionTitle("Microphone level")
        Text(
            "Permission requested only when you start metering. No silent background recording.",
            color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp
        )
        FcListPanel(listOf("Level" to "%.0f%%".format(micLevel * 100), "Mic" to if (micActive) "Active" else "Off"))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton(if (micActive) "Stop mic" else "Start mic", primary = true, onClick = {
                if (micActive) { stopMic(); status = "Mic stopped" } else startMic()
            })
        }
        if (status.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(status, color = c.ok, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}
