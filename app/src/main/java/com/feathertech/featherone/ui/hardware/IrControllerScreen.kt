package com.feathertech.featherone.ui.hardware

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
import com.feathertech.featherone.data.RemoteCommand
import com.feathertech.featherone.data.RemoteProfile
import com.feathertech.featherone.data.RemoteProfileRepository
import com.feathertech.featherone.hardware.IrHelper
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BUTTONS = listOf(
    "power" to "Power", "vol_up" to "Vol+", "vol_down" to "Vol−", "mute" to "Mute",
    "ch_up" to "CH+", "ch_down" to "CH−", "up" to "▲", "down" to "▼",
    "left" to "◀", "right" to "▶", "ok" to "OK", "back" to "Back", "home" to "Home"
)

@Composable
fun IrControllerScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val repo = remember { RemoteProfileRepository(context) }
    val info = remember { IrHelper.info(context) }
    var profiles by remember { mutableStateOf(repo.list()) }
    var selected by remember { mutableStateOf<RemoteProfile?>(null) }
    var status by remember { mutableStateOf("") }
    var newName by remember { mutableStateOf("") }
    var history by remember { mutableStateOf(repo.history()) }
    val categories = listOf("Television", "Air conditioner", "Fan", "Projector", "Media player", "Custom")

    fun refresh() {
        profiles = repo.list()
        history = repo.history()
        selected = selected?.id?.let { id -> profiles.find { it.id == id } }
    }

    fun transmit(btnId: String, label: String) {
        val profile = selected ?: return
        val cmd = profile.commands[btnId]
        if (cmd == null) {
            status = "$label not assigned"
            return
        }
        if (!info.available) {
            status = "No IR emitter"
            return
        }
        val err = IrHelper.transmit(context, cmd.carrierHz, cmd.patternUs)
        val result = if (err == null) "API completed successfully · appliance response unverified" else "Failed: $err"
        val ts = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date())
        status = "$ts  ${cmd.name} @ ${cmd.carrierHz} Hz — $result"
        repo.addHistory(profile.name, cmd.name, result)
        history = repo.history()
    }

    ScreenScaffold(title = "IR Controller V2", onBack = onBack) {
        FcSectionTitle("Hardware")
        if (!info.available) {
            FcListPanel(listOf("IR emitter" to "Not available", "Permission" to "TRANSMIT_IR (install-time)"))
            Text("IR hardware not available. Profiles can still be managed.", color = c.warn, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        } else {
            FcListPanel(
                listOf("IR emitter" to "Available", "Permission" to "TRANSMIT_IR") +
                    info.carrierRanges.mapIndexed { i, (a, b) -> "Range ${i + 1}" to "$a – $b Hz" }.ifEmpty {
                        listOf("Ranges" to "Unknown")
                    }
            )
        }

        FcSectionTitle("Sample transmit")
        FcButton("Transmit sample pattern", primary = info.available, onClick = {
            if (!info.available) return@FcButton
            val err = IrHelper.transmit(context, 38000, IrHelper.sampleNecPowerPattern())
            status = if (err == null) "Sample: API completed · appliance response unverified"
            else "Sample failed: $err"
            repo.addHistory("Sample", "sample_pattern", status)
            history = repo.history()
        })

        FcSectionTitle("Remote profiles")
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            BasicTextField(
                value = newName,
                onValueChange = { newName = it },
                modifier = Modifier.weight(1f).border(2.dp, c.border, RectangleShape).background(c.surface).padding(8.dp),
                textStyle = TextStyle(color = c.text, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
                cursorBrush = SolidColor(c.primary),
                singleLine = true,
                decorationBox = { inner ->
                    if (newName.isEmpty()) Text("New profile name…", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                    inner()
                }
            )
            Spacer(Modifier.width(6.dp))
            FcButton("Create", primary = true, onClick = {
                val p = repo.create(newName.ifBlank { "Remote ${profiles.size + 1}" }, "Custom")
                // assign sample pattern to power by default for testing
                val withCmd = p.copy(
                    commands = mapOf(
                        "power" to RemoteCommand("Power", 38000, IrHelper.sampleNecPowerPattern())
                    ),
                    updatedAt = System.currentTimeMillis()
                )
                repo.save(withCmd)
                newName = ""
                refresh()
                selected = withCmd
            })
        }
        Spacer(Modifier.height(6.dp))
        profiles.forEach { p ->
            Row(
                Modifier.fillMaxWidth().padding(vertical = 2.dp).border(2.dp, if (selected?.id == p.id) c.primary else c.border, RectangleShape)
                    .background(c.surface).clickable { selected = p }.padding(8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(p.name.uppercase(), color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Text("${p.category} · ${p.commands.size} cmds", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                }
                Text("DEL", color = c.err, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp,
                    modifier = Modifier.clickable {
                        repo.delete(p.id)
                        if (selected?.id == p.id) selected = null
                        refresh()
                    })
            }
        }

        selected?.let { profile ->
            FcSectionTitle("Remote: ${profile.name}")
            Text("Unassigned buttons are disabled. API success ≠ appliance confirmed.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
            BUTTONS.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { (id, lab) ->
                        val assigned = profile.commands.containsKey(id)
                        FcButton(
                            lab,
                            primary = assigned && info.available,
                            enabled = assigned && info.available,
                            onClick = { transmit(id, lab) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
                Spacer(Modifier.height(4.dp))
            }
        }

        if (status.isNotEmpty()) {
            FcSectionTitle("Last transmission")
            Text(status, color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }

        FcSectionTitle("Command history")
        FcButton("Clear history", onClick = { repo.clearHistory(); history = emptyList() })
        history.take(10).forEach { (ts, cmd, res) ->
            val t = SimpleDateFormat("HH:mm:ss", Locale.US).format(Date(ts))
            Text("$t  $cmd — $res", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
        }
    }
}
