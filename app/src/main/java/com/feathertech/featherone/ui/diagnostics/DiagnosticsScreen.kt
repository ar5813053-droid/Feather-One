package com.feathertech.featherone.ui.diagnostics

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import com.feathertech.featherone.utils.DeviceInfoHelper
import com.feathertech.featherone.utils.DiagnosticsReport
import com.feathertech.featherone.hardware.SensorHelper
import com.feathertech.featherone.hardware.IrHelper
import com.feathertech.featherone.hardware.UsbDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun DiagnosticsScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reportPreview by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf("") }
    var pendingExport by remember { mutableStateOf<Pair<String, String>?>(null) } // mime to content

    val createDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("*/*")
    ) { uri ->
        val pending = pendingExport
        if (uri != null && pending != null) {
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(pending.second.toByteArray(Charsets.UTF_8))
                        }
                    }
                    status = "Exported successfully"
                } catch (e: Exception) {
                    status = "Export failed: ${e.message}"
                }
                pendingExport = null
            }
        } else {
            pendingExport = null
            if (uri == null) status = "Export cancelled"
        }
    }

    val battery = remember { DeviceInfoHelper.getBatteryInfo(context) }
    val mem = remember { DeviceInfoHelper.getMemoryInfo(context) }
    val stor = remember { DeviceInfoHelper.getStorageInfo() }
    val sensors = remember { SensorHelper.listSensors(context) }
    val ir = remember { IrHelper.info(context) }
    val usbHost = remember { UsbDetector.isHostSupported(context) }

    ScreenScaffold(title = "Diagnostics", onBack = onBack) {
        Text(
            "Local offline report. Unavailable metrics are marked clearly.",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))

        FcSectionTitle("Summary")
        FcListPanel(
            listOf(
                "Model" to DeviceInfoHelper.getDeviceModel(),
                "Android" to DeviceInfoHelper.getAndroidVersion(),
                "Battery" to if (battery.level >= 0) "${battery.level}% · ${battery.status}" else "Unavailable",
                "RAM free" to DeviceInfoHelper.formatBytes(mem.availMem),
                "Storage free" to DeviceInfoHelper.formatBytes(stor.freeBytes),
                "Sensors" to "${sensors.size} detected",
                "USB Host" to if (usbHost) "Supported" else "Not supported",
                "IR Emitter" to if (ir.available) "Available" else "Not available",
                "CPU frequency" to "Unavailable"
            )
        )

        FcSectionTitle("Export")
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FcButton("Export TXT", primary = true, onClick = {
                scope.launch {
                    val text = withContext(Dispatchers.IO) { DiagnosticsReport.buildText(context) }
                    pendingExport = "text/plain" to text
                    createDoc.launch("featherone-diagnostics.txt")
                }
            })
            FcButton("Export JSON", onClick = {
                scope.launch {
                    val json = withContext(Dispatchers.IO) { DiagnosticsReport.buildJson(context) }
                    pendingExport = "application/json" to json
                    createDoc.launch("featherone-diagnostics.json")
                }
            })
            FcButton(
                if (reportPreview == null) "Preview" else "Hide",
                onClick = {
                    if (reportPreview == null) {
                        scope.launch {
                            reportPreview = withContext(Dispatchers.IO) {
                                DiagnosticsReport.buildText(context)
                            }
                        }
                    } else {
                        reportPreview = null
                    }
                }
            )
        }

        if (status.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(status, color = c.ok, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        }

        reportPreview?.let { preview ->
            Spacer(Modifier.height(12.dp))
            FcSectionTitle("Preview")
            FcLcdPanel {
                Text(
                    preview.take(4000) + if (preview.length > 4000) "\n…(truncated)" else "",
                    color = c.text,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 14.sp
                )
            }
        }
    }
}
