package com.feathertech.featherone.ui.terminal

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.ui.components.FcButton
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import com.feathertech.featherone.utils.DeviceInfoHelper

@Composable
fun TerminalScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    var output by remember {
        mutableStateOf(
            "FeatherOne Terminal v1.0\n─────────────\nType 'help' for commands.\nOffline mode active.\n\n"
        )
    }
    var input by remember { mutableStateOf("") }
    val history = remember { mutableStateListOf<String>() }
    var histIndex by remember { mutableIntStateOf(-1) }
    val scroll = rememberScrollState()

    fun runCommand(cmd: String) {
        val trimmed = cmd.trim()
        if (trimmed.isEmpty()) return
        history.add(trimmed)
        histIndex = history.size
        val parts = trimmed.split("\\s+".toRegex())
        val a = parts[0].lowercase()
        val reply = when (a) {
            "help" -> """
                Available commands:
                  help       - this list
                  clear      - clear screen
                  device     - device model & Android
                  battery    - battery status
                  storage    - storage usage
                  memory     - RAM status
                  network    - network status
                  version    - app version
                  uname      - system summary
                  echo ...   - print text
            """.trimIndent()
            "clear" -> {
                output = ""
                return
            }
            "device" -> "Model: ${DeviceInfoHelper.getDeviceModel()}\nManufacturer: ${DeviceInfoHelper.getManufacturer()}\n${DeviceInfoHelper.getAndroidVersion()}"
            "battery" -> {
                val b = DeviceInfoHelper.getBatteryInfo(context)
                "Level: ${b.level}%\nStatus: ${b.status}\nHealth: ${b.health}\nTemp: ${b.temperature ?: "N/A"} °C"
            }
            "storage" -> {
                val s = DeviceInfoHelper.getStorageInfo()
                "Total: ${DeviceInfoHelper.formatBytes(s.totalBytes)}\nUsed: ${DeviceInfoHelper.formatBytes(s.usedBytes)}\nFree: ${DeviceInfoHelper.formatBytes(s.freeBytes)}"
            }
            "memory" -> {
                val m = DeviceInfoHelper.getMemoryInfo(context)
                "Total: ${DeviceInfoHelper.formatBytes(m.totalMem)}\nAvail: ${DeviceInfoHelper.formatBytes(m.availMem)}\nLow: ${m.lowMemory}"
            }
            "network" -> {
                DeviceInfoHelper.getNetworkStatus(context).entries.joinToString("\n") { "${it.key}: ${it.value}" }
            }
            "version" -> "FeatherOne 1.1.1\nFeatherTech\nPhase 2.1 · Offline multitool"
            "uname" -> "FeatherOne/1.0 Android/${android.os.Build.VERSION.RELEASE} ${DeviceInfoHelper.getDeviceModel()}"
            "echo" -> parts.drop(1).joinToString(" ")
            else -> "$a: command not found. Type 'help'."
        }
        output += "feather@one:~$ $trimmed\n$reply\n\n"
    }

    LaunchedEffect(output) {
        scroll.animateScrollTo(scroll.maxValue)
    }

    ScreenScaffold(title = "Terminal", onBack = onBack) {
        // Terminal output
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 280.dp, max = 360.dp)
                .border(3.dp, c.border, RectangleShape)
                .background(c.termBg)
                .padding(8.dp)
                .verticalScroll(scroll)
        ) {
            Text(
                text = output,
                color = c.termText,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                lineHeight = 16.sp
            )
        }

        Spacer(Modifier.height(8.dp))

        // Input row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier
                    .weight(1f)
                    .border(2.dp, c.border, RectangleShape)
                    .background(c.surface)
                    .padding(10.dp),
                textStyle = TextStyle(
                    color = c.text,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                ),
                cursorBrush = SolidColor(c.primary),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = {
                        runCommand(input)
                        input = ""
                    }
                ),
                decorationBox = { inner ->
                    if (input.isEmpty()) {
                        Text(
                            "Type command…",
                            color = c.text2,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp
                        )
                    }
                    inner()
                }
            )
            Spacer(Modifier.width(6.dp))
            FcButton(
                text = "Run",
                primary = true,
                onClick = {
                    runCommand(input)
                    input = ""
                }
            )
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton(text = "Help", onClick = { runCommand("help") })
            FcButton(text = "Clear", onClick = { runCommand("clear") })
            FcButton(
                text = "↑",
                onClick = {
                    if (history.isNotEmpty()) {
                        histIndex = (histIndex - 1).coerceAtLeast(0)
                        input = history.getOrElse(histIndex) { "" }
                    }
                }
            )
        }
    }
}
