package com.feathertech.featherone.ui.utilities

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Composable
fun FlashlightScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cm = remember { context.getSystemService(Context.CAMERA_SERVICE) as CameraManager }
    val cameraId = remember { findFlashCameraId(cm) }
    var torchOn by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var blinkJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    fun setTorch(on: Boolean) {
        if (cameraId == null) {
            status = "No flash camera"
            return
        }
        try {
            cm.setTorchMode(cameraId, on)
            torchOn = on
            status = if (on) "Torch ON" else "Torch OFF"
        } catch (e: Exception) {
            status = "Torch error: ${e.message}"
            torchOn = false
        }
    }

    fun stopBlink() {
        blinkJob?.cancel()
        blinkJob = null
        setTorch(false)
    }

    DisposableEffect(Unit) {
        onDispose {
            blinkJob?.cancel()
            try {
                if (cameraId != null) cm.setTorchMode(cameraId, false)
            } catch (_: Exception) {}
        }
    }

    ScreenScaffold(title = "Flashlight", onBack = onBack) {
        if (cameraId == null) {
            NotSupportedMessage("Camera flash")
            Text("Flash hardware not available or busy.", color = c.warn, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            return@ScreenScaffold
        }
        FcListPanel(listOf("Camera ID" to cameraId, "State" to if (torchOn) "ON" else "OFF"))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton(if (torchOn) "Turn OFF" else "Turn ON", primary = true, onClick = {
                stopBlink()
                setTorch(!torchOn)
            })
            FcButton("Stop", onClick = { stopBlink(); status = "Stopped" })
        }
        Spacer(Modifier.height(8.dp))
        FcSectionTitle("Timed / presets (slow)")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton("5s ON", onClick = {
                stopBlink()
                setTorch(true)
                blinkJob = scope.launch {
                    delay(5000)
                    setTorch(false)
                    status = "Timed off"
                }
            })
            FcButton("Slow blink", onClick = {
                stopBlink()
                blinkJob = scope.launch {
                    while (isActive) {
                        setTorch(true)
                        delay(800)
                        setTorch(false)
                        delay(800)
                    }
                }
                status = "Slow blink"
            })
            FcButton("SOS", onClick = {
                stopBlink()
                blinkJob = scope.launch {
                    // slow SOS: 3 short, 3 long, 3 short
                    suspend fun flash(onMs: Long, offMs: Long) {
                        setTorch(true); delay(onMs); setTorch(false); delay(offMs)
                    }
                    repeat(3) { flash(200, 200) }
                    delay(300)
                    repeat(3) { flash(600, 200) }
                    delay(300)
                    repeat(3) { flash(200, 200) }
                    status = "SOS done"
                }
            })
        }
        if (status.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(status, color = c.ok, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Text(
            "Torch turns off when you leave this screen. Rapid flashing is avoided.",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
    }
}

private fun findFlashCameraId(cm: CameraManager): String? {
    return try {
        cm.cameraIdList.firstOrNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    } catch (_: Exception) {
        null
    }
}
