package com.feathertech.featherone.ui.troubleshoot

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.troubleshoot.TroubleshootKnowledge
import com.feathertech.featherone.ui.components.*
import com.feathertech.featherone.ui.theme.LocalFeatherColors

@Composable
fun TroubleshootScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    var query by remember { mutableStateOf("") }
    val articles = remember(query) { TroubleshootKnowledge.match(query) }

    ScreenScaffold(title = "Troubleshoot", onBack = onBack) {
        Text(
            "Offline rule-based tips. Not cloud AI. Always shows related finding context.",
            color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp
        )
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = query,
            onValueChange = { query = it },
            textStyle = TextStyle(color = c.text, fontFamily = FontFamily.Monospace, fontSize = 13.sp),
            modifier = Modifier.fillMaxWidth().border(2.dp, c.border).background(c.surface).padding(8.dp),
            decorationBox = { inner ->
                if (query.isEmpty()) Text("Filter…", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                inner()
            }
        )
        articles.forEach { a ->
            Column(
                Modifier.fillMaxWidth().padding(vertical = 4.dp)
                    .border(2.dp, c.border, RectangleShape).background(c.surface).padding(8.dp)
            ) {
                Text(a.title, color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text("Related: ${a.relatedFinding}", color = c.warn, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
                a.steps.forEachIndexed { i, s ->
                    Text("${i + 1}. $s", color = c.text, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
                Text("Safety: ${a.safety}", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 10.sp)
            }
        }
    }
}
