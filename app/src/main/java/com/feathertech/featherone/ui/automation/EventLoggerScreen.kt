package com.feathertech.featherone.ui.automation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import com.feathertech.featherone.automation.EventCategory
import com.feathertech.featherone.automation.EventLogRepository
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun EventLoggerScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val repo = remember { EventLogRepository(context) }
    var events by remember { mutableStateOf(repo.list()) }
    var query by remember { mutableStateOf("") }
    var cat by remember { mutableStateOf<EventCategory?>(null) }
    var status by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val createDoc = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val content = pending
        if (uri != null && content != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { it.write(content.toByteArray()) }
                    }
                    status = "Exported"
                } catch (e: Exception) {
                    status = "Export failed: ${e.message}"
                }
                pending = null
            }
        } else pending = null
    }

    val filtered = events.filter {
        val q = query.lowercase()
        (q.isEmpty() || it.title.lowercase().contains(q) || it.detail.lowercase().contains(q)) &&
            (cat == null || it.category == cat)
    }

    ScreenScaffold(title = "Event Logger", onBack = onBack) {
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().border(2.dp, c.border, RectangleShape).background(c.surface).padding(10.dp),
            textStyle = TextStyle(color = c.text, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
            cursorBrush = SolidColor(c.primary),
            singleLine = true,
            decorationBox = { inner ->
                if (query.isEmpty()) Text("Search events…", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                inner()
            }
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FcButton("ALL", primary = cat == null, onClick = { cat = null })
            EventCategory.entries.take(4).forEach { ec ->
                FcButton(ec.label.take(4).uppercase(), primary = cat == ec, onClick = { cat = if (cat == ec) null else ec })
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton("Refresh", onClick = { events = repo.list() })
            FcButton("Clear", onClick = { repo.clear(); events = emptyList() })
            FcButton("JSON", onClick = {
                pending = repo.exportJson()
                createDoc.launch("featherone-events.json")
            })
            FcButton("CSV", onClick = {
                pending = repo.exportCsv()
                createDoc.launch("featherone-events.csv")
            })
        }
        if (status.isNotEmpty()) {
            Text(status, color = c.ok, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        Spacer(Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            Text("No events.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
        } else {
            filtered.take(40).forEach { e ->
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp).border(2.dp, c.border, RectangleShape)
                        .background(c.surface).padding(8.dp)
                ) {
                    val t = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(e.timestampMs))
                    Text("[$t] ${e.category.label}", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    Text(e.title, color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    if (e.detail.isNotEmpty()) {
                        Text(e.detail, color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
