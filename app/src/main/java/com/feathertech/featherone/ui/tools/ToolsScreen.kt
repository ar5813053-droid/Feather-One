package com.feathertech.featherone.ui.tools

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
import com.feathertech.featherone.data.ToolPrefsRepository
import com.feathertech.featherone.data.ToolRegistry
import com.feathertech.featherone.domain.model.ToolCategory
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.launch

@Composable
fun ToolsScreen(
    onNavigate: (String) -> Unit,
    onBack: () -> Unit,
    toolPrefs: ToolPrefsRepository
) {
    val c = LocalFeatherColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val favorites by toolPrefs.favorites.collectAsState(initial = emptyList())
    val allTools = remember { ToolRegistry.allTools(context) }
    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf<ToolCategory?>(null) }

    val filtered = allTools.filter { tool ->
        val q = query.trim().lowercase()
        val matchesQ = q.isEmpty() ||
            tool.name.lowercase().contains(q) ||
            tool.description.lowercase().contains(q) ||
            tool.category.label.lowercase().contains(q)
        val matchesCat = category == null || tool.category == category
        matchesQ && matchesCat
    }
    val byCat = filtered.groupBy { it.category }

    ScreenScaffold(title = "Tool Launcher", onBack = onBack) {
        Text(
            text = "Phase 1–3 · Search · Favorites · Categories",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
        Spacer(Modifier.height(8.dp))

        BasicTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier
                .fillMaxWidth()
                .border(2.dp, c.border, RectangleShape)
                .background(c.surface)
                .padding(10.dp),
            textStyle = TextStyle(
                color = c.text,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            ),
            cursorBrush = SolidColor(c.primary),
            singleLine = true,
            decorationBox = { inner ->
                if (query.isEmpty()) {
                    Text("Search tools…", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 13.sp)
                }
                inner()
            }
        )

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            CategoryChip("ALL", category == null) { category = null }
            ToolCategory.entries.take(4).forEach { cat ->
                CategoryChip(cat.label.take(6).uppercase(), category == cat) {
                    category = if (category == cat) null else cat
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            ToolCategory.entries.drop(4).forEach { cat ->
                CategoryChip(cat.label.take(8).uppercase(), category == cat) {
                    category = if (category == cat) null else cat
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        if (filtered.isEmpty()) {
            Text(
                "No tools match. Clear search or choose ALL.",
                color = c.warn,
                fontFamily = FontFamily.Monospace,
                fontSize = 12.sp
            )
        } else {
            byCat.forEach { (cat, tools) ->
                FcSectionTitle(cat.label)
                tools.forEach { tool ->
                    val isFav = tool.id in favorites
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .border(2.dp, c.border, RectangleShape)
                            .background(c.surface)
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable(enabled = tool.available) {
                                    if (tool.available) {
                                        scope.launch { toolPrefs.recordOpen(tool.id) }
                                        onNavigate(tool.route)
                                    }
                                }
                        ) {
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
                        Column(horizontalAlignment = androidx.compose.ui.Alignment.End) {
                            Text(
                                text = if (isFav) "★" else "☆",
                                color = if (isFav) c.primary else c.text2,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                modifier = Modifier.clickable {
                                    scope.launch { toolPrefs.toggleFavorite(tool.id) }
                                }
                            )
                            Text(
                                text = when {
                                    !tool.available -> "N/A"
                                    tool.phase == 3 -> "P3"
                                    tool.phase == 2 -> "P2"
                                    else -> "OK"
                                },
                                color = when {
                                    !tool.available -> c.warn
                                    tool.phase >= 2 -> c.primary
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
    }
}

@Composable
private fun CategoryChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = LocalFeatherColors.current
    Box(
        modifier = Modifier
            .border(2.dp, if (selected) c.primary else c.border, RectangleShape)
            .background(if (selected) c.primary.copy(alpha = 0.2f) else c.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(
            label,
            color = c.text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
    }
}
