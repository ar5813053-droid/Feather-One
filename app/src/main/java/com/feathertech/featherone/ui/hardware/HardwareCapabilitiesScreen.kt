package com.feathertech.featherone.ui.hardware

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
import com.feathertech.featherone.hardware.CapabilityStatus
import com.feathertech.featherone.hardware.HardwareCapabilityManager
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors

@Composable
fun HardwareCapabilitiesScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<CapabilityStatus?>(null) }
    var caps by remember { mutableStateOf(HardwareCapabilityManager.detectAll(context)) }

    val filtered = caps.filter {
        val q = query.lowercase()
        (q.isEmpty() || it.displayName.lowercase().contains(q) || it.category.lowercase().contains(q)) &&
            (filter == null || it.status == filter)
    }

    ScreenScaffold(title = "Capabilities", onBack = onBack) {
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().border(2.dp, c.border, RectangleShape).background(c.surface).padding(10.dp),
            textStyle = TextStyle(color = c.text, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
            cursorBrush = SolidColor(c.primary),
            singleLine = true,
            decorationBox = { inner ->
                if (query.isEmpty()) Text("Search…", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                inner()
            }
        )
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FcButton("ALL", primary = filter == null, onClick = { filter = null })
            FcButton("OK", primary = filter == CapabilityStatus.AVAILABLE, onClick = { filter = CapabilityStatus.AVAILABLE })
            FcButton("N/A", primary = filter == CapabilityStatus.UNAVAILABLE, onClick = { filter = CapabilityStatus.UNAVAILABLE })
            FcButton("PERM", primary = filter == CapabilityStatus.PERMISSION_REQUIRED, onClick = { filter = CapabilityStatus.PERMISSION_REQUIRED })
            FcButton("Refresh", onClick = { caps = HardwareCapabilityManager.detectAll(context) })
        }
        Spacer(Modifier.height(8.dp))
        filtered.groupBy { it.category }.forEach { (cat, items) ->
            FcSectionTitle(cat)
            items.forEach { cap ->
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp).border(2.dp, c.border, RectangleShape).background(c.surface).padding(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(cap.displayName.uppercase(), color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(cap.status.name, color = when (cap.status) {
                            CapabilityStatus.AVAILABLE -> c.ok
                            CapabilityStatus.UNAVAILABLE -> c.text2
                            else -> c.warn
                        }, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                    if (cap.explanation.isNotEmpty()) {
                        Text(cap.explanation, color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    }
                    if (cap.permission != null) {
                        Text("Perm: ${cap.permission}", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                    }
                }
            }
        }
    }
}
