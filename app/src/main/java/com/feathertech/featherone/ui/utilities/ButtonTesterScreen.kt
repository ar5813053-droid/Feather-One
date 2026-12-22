package com.feathertech.featherone.ui.utilities

import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class KeyLog(val time: String, val action: String, val code: Int, val name: String)

@Composable
fun ButtonTesterScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val logs = remember { mutableStateListOf<KeyLog>() }
    val focusRequester = remember { FocusRequester() }
    var lastEvent by remember { mutableStateOf("Waiting for key events…") }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    ScreenScaffold(title = "Button Tester", onBack = onBack) {
        Text(
            "Volume keys may be delivered to this screen when focused. Power and navigation keys are system-reserved and often cannot be captured. Android restrictions apply.",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(80.dp)
                .border(3.dp, c.primary, RectangleShape)
                .background(c.lcd)
                .focusRequester(focusRequester)
                .focusable()
                .onKeyEvent { event ->
                    val native = event.nativeKeyEvent
                    val action = when (native.action) {
                        KeyEvent.ACTION_DOWN -> "DOWN"
                        KeyEvent.ACTION_UP -> "UP"
                        else -> "OTHER"
                    }
                    val name = KeyEvent.keyCodeToString(native.keyCode)
                    val time = SimpleDateFormat("HH:mm:ss.SSS", Locale.US).format(Date())
                    lastEvent = "$action  $name (${native.keyCode})"
                    logs.add(0, KeyLog(time, action, native.keyCode, name))
                    while (logs.size > 50) logs.removeAt(logs.lastIndex)
                    // Consume volume keys so they don't change system volume while testing
                    native.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
                        native.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN
                }
                .padding(12.dp)
        ) {
            Text(
                lastEvent,
                color = c.text,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton("Refocus", primary = true, onClick = { focusRequester.requestFocus() })
            FcButton("Clear log", onClick = { logs.clear(); lastEvent = "Cleared" })
        }
        FcSectionTitle("Event log")
        if (logs.isEmpty()) {
            Text("No events yet. Press volume buttons.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        } else {
            logs.take(20).forEach { e ->
                Text(
                    "${e.time}  ${e.action}  ${e.name}",
                    color = c.text,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
            }
        }
    }
}
