package com.feathertech.featherone.ui.sensors

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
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
import com.feathertech.featherone.data.RecordingRepository
import com.feathertech.featherone.domain.model.SensorMeta
import com.feathertech.featherone.domain.model.SensorSample
import com.feathertech.featherone.hardware.SensorHelper
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@Composable
fun SensorRecorderScreen(onBack: () -> Unit, onOpenLibrary: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val repo = remember { RecordingRepository(context) }
    val scope = rememberCoroutineScope()
    val sensors = remember { SensorHelper.listSensors(context) }
    var selected by remember { mutableStateOf<SensorMeta?>(sensors.firstOrNull()) }
    var recording by remember { mutableStateOf(false) }
    var paused by remember { mutableStateOf(false) }
    var samples by remember { mutableStateOf(listOf<SensorSample>()) }
    var name by remember { mutableStateOf("") }
    var status by remember { mutableStateOf("") }
    var startWall by remember { mutableLongStateOf(0L) }
    var elapsedMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(selected, recording, paused) {
        if (!recording || paused || selected == null) return@LaunchedEffect
        SensorHelper.observe(context, selected!!.type, SensorHelper.delayUsForRate("UI")).collectLatest { sample ->
            if (recording && !paused) {
                samples = samples + sample
                elapsedMs = sample.elapsedMs
            }
        }
    }

    ScreenScaffold(title = "Sensor Recorder", onBack = onBack) {
        if (sensors.isEmpty()) {
            NotSupportedMessage("No supported sensors")
            return@ScreenScaffold
        }

        FcSectionTitle("Sensor")
        sensors.take(12).forEach { s ->
            val sel = selected?.type == s.type
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
                    .border(2.dp, if (sel) c.primary else c.border, RectangleShape)
                    .background(if (sel) c.primary.copy(alpha = 0.12f) else c.surface)
                    .clickable(enabled = !recording) { selected = s }
                    .padding(8.dp)
            ) {
                Text(s.name.uppercase(), color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
            }
        }

        FcSectionTitle("Recording name")
        BasicTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, c.border, RectangleShape)
                .background(c.surface)
                .padding(10.dp),
            textStyle = TextStyle(color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp),
            cursorBrush = SolidColor(c.primary),
            singleLine = true,
            decorationBox = { inner ->
                if (name.isEmpty()) Text("Optional name…", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                inner()
            }
        )

        Spacer(Modifier.height(8.dp))
        FcListPanel(
            listOf(
                "Status" to when {
                    recording && paused -> "PAUSED"
                    recording -> "RECORDING"
                    else -> "Idle"
                },
                "Samples" to samples.size.toString(),
                "Duration" to String.format(Locale.US, "%.1f s", elapsedMs / 1000.0),
                "Interval" to "~UI rate"
            )
        )

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!recording) {
                FcButton("Start", primary = true, onClick = {
                    samples = emptyList()
                    elapsedMs = 0
                    startWall = System.currentTimeMillis()
                    paused = false
                    recording = true
                    status = ""
                })
            } else {
                FcButton(if (paused) "Resume" else "Pause", onClick = { paused = !paused })
                FcButton("Stop & Save", primary = true, onClick = {
                    recording = false
                    paused = false
                    val s = selected ?: return@FcButton
                    val snap = samples
                    scope.launch {
                        if (snap.isEmpty()) {
                            status = "No samples to save"
                            return@launch
                        }
                        val meta = withContext(Dispatchers.IO) {
                            repo.saveRecording(
                                name = name.ifBlank { "${s.name}_${System.currentTimeMillis() / 1000}" },
                                sensorName = s.name,
                                sensorType = s.type,
                                intervalMs = 50,
                                samples = snap
                            )
                        }
                        status = "Saved: ${meta.name} (${meta.sampleCount} samples)"
                        samples = emptyList()
                    }
                })
            }
        }
        Spacer(Modifier.height(6.dp))
        FcButton("Open Capture Library", onClick = onOpenLibrary)
        if (status.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(status, color = c.ok, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        if (recording) {
            Spacer(Modifier.height(8.dp))
            Text(
                "● RECORDING ACTIVE — keep this screen open",
                color = c.err,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }
    }
}
