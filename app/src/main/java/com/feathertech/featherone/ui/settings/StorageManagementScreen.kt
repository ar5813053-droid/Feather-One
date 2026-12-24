package com.feathertech.featherone.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.data.StorageBucket
import com.feathertech.featherone.data.StorageManager
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors

@Composable
fun StorageManagementScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    var buckets by remember { mutableStateOf(StorageManager.buckets(context)) }
    var confirmId by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }

    fun reload() {
        buckets = StorageManager.buckets(context)
    }

    ScreenScaffold(title = "Storage Management", onBack = onBack) {
        Text(
            "FeatherOne-managed local data only. Notes, captures and profiles need confirmation.",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
        FcListPanel(
            listOf("App-managed total" to StorageManager.format(StorageManager.totalBytes(context)))
        )
        FcSectionTitle("Retention")
        Text(
            "Histories are bounded (events ≤200, IR ≤80, battery sessions ≤40, executions ≤100). Graphs use fixed buffers.",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )

        buckets.forEach { b ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .border(2.dp, c.border, RectangleShape)
                    .background(c.surface)
                    .padding(10.dp)
            ) {
                Text(b.label.uppercase(), color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(
                    "${StorageManager.format(b.bytes)} · ${b.fileCount} file(s)",
                    color = c.text2,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.sp
                )
                Text(b.description, color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                if (b.clearable) {
                    Spacer(Modifier.height(6.dp))
                    if (confirmId == b.id) {
                        Text("Confirm clear ${b.label}?", color = c.warn, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FcButton("Yes, clear", primary = true, onClick = {
                                val ok = StorageManager.clear(context, b.id, confirmed = true)
                                status = if (ok) "Cleared ${b.label}" else "Clear failed"
                                confirmId = null
                                reload()
                            })
                            FcButton("Cancel", onClick = { confirmId = null })
                        }
                    } else {
                        FcButton(
                            if (b.requiresConfirm) "Clear (confirm)…" else "Clear",
                            onClick = {
                                if (b.requiresConfirm) {
                                    confirmId = b.id
                                } else {
                                    StorageManager.clear(context, b.id, confirmed = true)
                                    status = "Cleared ${b.label}"
                                    reload()
                                }
                            }
                        )
                    }
                }
            }
        }

        if (status.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(status, color = c.ok, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
    }
}
