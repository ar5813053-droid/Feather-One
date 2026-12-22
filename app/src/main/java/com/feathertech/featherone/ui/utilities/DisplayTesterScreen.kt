package com.feathertech.featherone.ui.utilities

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Canvas
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.ui.components.FcButton
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.theme.LocalFeatherColors

enum class DisplayMode { MENU, SOLID, GRADIENT }

@Composable
fun DisplayTesterScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val activity = context as? Activity
    var mode by remember { mutableStateOf(DisplayMode.MENU) }
    var solid by remember { mutableStateOf(Color.Red) }
    var gradient by remember { mutableStateOf(false) }
    var brightness by remember { mutableFloatStateOf(-1f) }
    val originalBrightness = remember {
        activity?.window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.window?.let { w ->
                val lp = w.attributes
                lp.screenBrightness = originalBrightness
                w.attributes = lp
            }
        }
    }

    fun setBrightness(v: Float) {
        activity?.window?.let { w ->
            val lp = w.attributes
            lp.screenBrightness = v.coerceIn(0.01f, 1f)
            w.attributes = lp
            brightness = v
        }
    }

    if (mode != DisplayMode.MENU) {
        Box(
            Modifier
                .fillMaxSize()
                .background(if (mode == DisplayMode.SOLID) solid else Color.Black)
                .clickable {
                    mode = DisplayMode.MENU
                }
        ) {
            if (mode == DisplayMode.GRADIENT) {
                Canvas(Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)
                        )
                    )
                }
            }
            Text(
                "TAP TO EXIT",
                color = if (solid == Color.White || solid == Color.Yellow) Color.Black else Color.White,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(24.dp)
                    .border(2.dp, Color.Gray, RectangleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(12.dp)
            )
        }
        return
    }

    ScreenScaffold(title = "Display Tester", onBack = onBack) {
        Text(
            "Fullscreen color tests. Tap screen to exit a test.",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
        FcSectionTitle("Solid colors")
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(
                "RED" to Color.Red, "GREEN" to Color.Green, "BLUE" to Color.Blue,
                "WHITE" to Color.White, "BLACK" to Color.Black
            ).forEach { (lab, col) ->
                FcButton(lab, onClick = { solid = col; mode = DisplayMode.SOLID })
            }
        }
        Spacer(Modifier.height(8.dp))
        FcButton("Gray", onClick = { solid = Color.Gray; mode = DisplayMode.SOLID })
        Spacer(Modifier.height(8.dp))
        FcButton("Color gradient", primary = true, onClick = { mode = DisplayMode.GRADIENT })

        FcSectionTitle("Brightness (this screen only)")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton("25%", onClick = { setBrightness(0.25f) })
            FcButton("50%", onClick = { setBrightness(0.5f) })
            FcButton("75%", onClick = { setBrightness(0.75f) })
            FcButton("100%", onClick = { setBrightness(1f) })
        }
        Text(
            "Restored when you leave this tool. Dead-pixel inspection: use solid colors and look for stuck pixels.",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
    }
}
