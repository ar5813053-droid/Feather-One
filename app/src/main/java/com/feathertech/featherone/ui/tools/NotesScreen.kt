package com.feathertech.featherone.ui.tools

import android.content.Context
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
import com.feathertech.featherone.ui.components.FcButton
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.theme.LocalFeatherColors

@Composable
fun LocalNotesScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("feather_notes", Context.MODE_PRIVATE) }
    var text by remember { mutableStateOf(prefs.getString("notes", "") ?: "") }
    var saved by remember { mutableStateOf(false) }

    ScreenScaffold(title = "Local Notes", onBack = onBack) {
        Text(
            text = "Stored locally on device. Offline only.",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))
        BasicTextField(
            value = text,
            onValueChange = { text = it; saved = false },
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 200.dp)
                .border(2.dp, c.border, RectangleShape)
                .background(c.surface)
                .padding(10.dp),
            textStyle = TextStyle(
                color = c.text,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            ),
            cursorBrush = SolidColor(c.primary)
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FcButton(
                text = if (saved) "Saved" else "Save",
                primary = true,
                onClick = {
                    prefs.edit().putString("notes", text).apply()
                    saved = true
                }
            )
            FcButton(
                text = "Clear",
                onClick = {
                    text = ""
                    prefs.edit().remove("notes").apply()
                    saved = false
                }
            )
        }
    }
}
