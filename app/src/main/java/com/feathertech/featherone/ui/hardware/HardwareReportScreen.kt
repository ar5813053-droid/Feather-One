package com.feathertech.featherone.ui.hardware

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.hardware.HardwareReportExporter
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HardwareReportScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preview by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    var pending by remember { mutableStateOf<String?>(null) }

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
                    status = "Failed: ${e.message}"
                }
                pending = null
            }
        } else {
            pending = null
            if (uri == null) status = "Cancelled"
        }
    }

    ScreenScaffold(title = "Hardware Report", onBack = onBack) {
        Text(
            "Offline report. No IMEI, phone number, Android ID, MAC or precise location.",
            color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton("Preview", primary = true, onClick = {
                scope.launch { preview = withContext(Dispatchers.IO) { HardwareReportExporter.buildText(context) } }
            })
            FcButton("TXT", onClick = {
                scope.launch {
                    pending = withContext(Dispatchers.IO) { HardwareReportExporter.buildText(context) }
                    createDoc.launch("featherone-hardware.txt")
                }
            })
            FcButton("JSON", onClick = {
                scope.launch {
                    pending = withContext(Dispatchers.IO) { HardwareReportExporter.buildJson(context) }
                    createDoc.launch("featherone-hardware.json")
                }
            })
            FcButton("CSV", onClick = {
                scope.launch {
                    pending = withContext(Dispatchers.IO) { HardwareReportExporter.buildCsv(context) }
                    createDoc.launch("featherone-hardware.csv")
                }
            })
        }
        if (status.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(status, color = c.ok, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }
        preview?.let {
            Spacer(Modifier.height(8.dp))
            FcLcdPanel {
                Text(it.take(5000), color = c.text, fontFamily = FontFamily.Monospace, fontSize = 10.sp, lineHeight = 13.sp)
            }
        }
    }
}
