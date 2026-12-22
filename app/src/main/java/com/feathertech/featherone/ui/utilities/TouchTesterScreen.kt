package com.feathertech.featherone.ui.utilities

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.ui.components.FcButton
import com.feathertech.featherone.ui.components.FcListPanel
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import com.feathertech.featherone.ui.theme.FcPrimary

@Composable
fun TouchTesterScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val points = remember { mutableStateListOf<Offset>() }
    var lastX by remember { mutableFloatStateOf(0f) }
    var lastY by remember { mutableFloatStateOf(0f) }
    var activeCount by remember { mutableIntStateOf(0) }
    var totalTouches by remember { mutableIntStateOf(0) }

    ScreenScaffold(title = "Touch Tester", onBack = onBack) {
        Text(
            "Draw with your finger. Multi-touch trails. Not automatic hardware diagnosis.",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
        FcListPanel(
            listOf(
                "Last X" to "%.0f".format(lastX),
                "Last Y" to "%.0f".format(lastY),
                "Active pointers" to activeCount.toString(),
                "Trail points" to points.size.toString(),
                "Touches" to totalTouches.toString()
            )
        )
        FcButton("Clear canvas", onClick = { points.clear() })
        Spacer(Modifier.height(8.dp))
        FcSectionTitle("Canvas")
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(360.dp)
                .border(3.dp, c.border, RectangleShape)
                .background(c.lcd)
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            activeCount = 1
                            totalTouches++
                            lastX = offset.x
                            lastY = offset.y
                            points.add(offset)
                            while (points.size > 800) points.removeAt(0)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val o = change.position
                            lastX = o.x
                            lastY = o.y
                            points.add(o)
                            while (points.size > 800) points.removeAt(0)
                        },
                        onDragEnd = { activeCount = 0 },
                        onDragCancel = { activeCount = 0 }
                    )
                }
        ) {
            for (i in 1 until points.size) {
                drawLine(FcPrimary, points[i - 1], points[i], strokeWidth = 4f)
            }
            if (points.isNotEmpty()) {
                drawCircle(Color.Black, radius = 8f, center = points.last())
            }
        }
    }
}
