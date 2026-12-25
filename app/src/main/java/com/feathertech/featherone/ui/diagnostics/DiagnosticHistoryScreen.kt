package com.feathertech.featherone.ui.diagnostics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import com.feathertech.featherone.diagnostics.DiagnosticHistoryRepository
import com.feathertech.featherone.diagnostics.DiagnosticScanReport
import com.feathertech.featherone.ui.components.FcButton
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiagnosticHistoryScreen(
    onOpen: (String) -> Unit,
    onBack: () -> Unit
) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repo = remember { DiagnosticHistoryRepository(context) }
    var items by remember { mutableStateOf<List<DiagnosticScanReport>>(emptyList()) }
    var confirmId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { items = repo.list() }

    ScreenScaffold(title = "Scan History", onBack = onBack) {
        if (items.isEmpty()) {
            Text("No saved scans.", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 12.sp)
            return@ScreenScaffold
        }
        items.forEach { r ->
            val t = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(r.finishedAtMs))
            val warns = r.findings.count { it.status.name == "WARNING" || it.status.name == "FAIL" || it.status.name == "ERROR" }
            Column(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).border(2.dp, c.border, RectangleShape)
                    .background(c.surface).padding(10.dp)
            ) {
                Text("$t · ${r.overallStatus.name}", color = c.text, fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold, fontSize = 12.sp,
                    modifier = Modifier.clickable { onOpen(r.id) })
                Text(
                    "Findings ${r.findings.size} · issues $warns · cancelled ${r.cancelled}",
                    color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp
                )
                if (confirmId == r.id) {
                    Text("Delete this scan?", color = c.warn, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FcButton("Yes", primary = true, onClick = {
                            scope.launch {
                                repo.delete(r.id)
                                items = repo.list()
                                confirmId = null
                            }
                        })
                        FcButton("No", onClick = { confirmId = null })
                    }
                } else {
                    FcButton("Delete", onClick = { confirmId = r.id })
                }
            }
        }
    }
}
