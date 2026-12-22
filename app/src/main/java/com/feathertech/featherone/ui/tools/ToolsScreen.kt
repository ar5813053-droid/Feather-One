package com.feathertech.featherone.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.data.ToolRegistry
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.theme.LocalFeatherColors

@Composable
fun ToolsScreen(onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val byCat = remember { ToolRegistry.byCategory(context) }

    ScreenScaffold(title = "Tools", onBack = onBack) {
        Text(
            text = "Phase 1 + Phase 2 · Offline multitool",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))

        byCat.forEach { (cat, tools) ->
            FcSectionTitle(cat.label)
            tools.forEach { tool ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .border(2.dp, c.border, RectangleShape)
                        .background(c.surface)
                        .clickable(enabled = tool.available) {
                            if (tool.available) onNavigate(tool.route)
                        }
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = tool.name.uppercase(),
                            color = if (tool.available) c.text else c.text2,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                        Text(
                            text = tool.description,
                            color = c.text2,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        )
                        if (tool.hardwareRequirement != "None") {
                            Text(
                                text = "Needs: ${tool.hardwareRequirement}",
                                color = c.warn,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            )
                        }
                    }
                    Text(
                        text = when {
                            !tool.available -> "N/A"
                            tool.phase == 2 -> "P2"
                            else -> "OK"
                        },
                        color = when {
                            !tool.available -> c.warn
                            tool.phase == 2 -> c.primary
                            else -> c.ok
                        },
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}
