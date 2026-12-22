package com.feathertech.featherone.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.ui.theme.LocalFeatherColors

@Composable
fun FcButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    enabled: Boolean = true
) {
    val c = LocalFeatherColors.current
    Box(
        modifier = modifier
            .border(2.dp, c.border, RectangleShape)
            .background(if (primary) c.primary else c.surface)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text.uppercase(),
            color = if (primary) c.text else c.text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
fun FcCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalFeatherColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(2.dp, c.border, RectangleShape)
            .background(c.surface)
            .padding(8.dp),
        content = content
    )
}

@Composable
fun FcLcdPanel(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalFeatherColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .border(3.dp, c.border, RectangleShape)
            .background(c.lcd)
            .padding(8.dp),
        content = content
    )
}

@Composable
fun FcSectionTitle(title: String) {
    val c = LocalFeatherColors.current
    Text(
        text = title.uppercase(),
        color = c.text,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 4.dp)
            .border(width = 0.dp, color = c.border)
    )
    Box(
        Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(c.border)
    )
    Spacer(Modifier.height(6.dp))
}

@Composable
fun FcRowItem(label: String, value: String) {
    val c = LocalFeatherColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            color = c.text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun FcListPanel(items: List<Pair<String, String>>) {
    val c = LocalFeatherColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, c.border, RectangleShape)
            .background(c.surface)
    ) {
        items.forEachIndexed { index, (label, value) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = label,
                    color = c.text2,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = value,
                    color = c.text,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }
            if (index < items.lastIndex) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(c.border.copy(alpha = 0.4f))
                )
            }
        }
    }
}

@Composable
fun FcMetricCard(label: String, value: String, unit: String = "") {
    val c = LocalFeatherColors.current
    Column(
        modifier = Modifier
            .border(2.dp, c.border, RectangleShape)
            .background(c.surface)
            .padding(8.dp)
            .widthIn(min = 100.dp),
        horizontalAlignment = Alignment.Start
    ) {
        Text(
            text = label.uppercase(),
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                color = c.text,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp
            )
            if (unit.isNotEmpty()) {
                Text(
                    text = " $unit",
                    color = c.text2,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
    }
}

@Composable
fun ScreenScaffold(
    title: String,
    onBack: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = LocalFeatherColors.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.bg)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(c.lcd)
                .border(width = 0.dp, color = c.border)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                Box(
                    modifier = Modifier
                        .border(2.dp, c.border)
                        .background(c.surface)
                        .clickable { onBack() }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("‹", color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = title.uppercase(),
                color = c.text,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(c.border)
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(8.dp)
                .padding(bottom = 80.dp),
            content = content
        )
    }
}

@Composable
fun NotSupportedMessage(feature: String = "This feature") {
    val c = LocalFeatherColors.current
    FcCard {
        Text(
            text = "$feature is not supported on this device.",
            color = c.warn,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}
