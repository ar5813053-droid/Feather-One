package com.feathertech.featherone.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.data.SettingsRepository
import com.feathertech.featherone.data.ThemeMode
import com.feathertech.featherone.ui.components.FcButton
import com.feathertech.featherone.ui.components.FcListPanel
import com.feathertech.featherone.ui.components.FcSectionTitle
import com.feathertech.featherone.ui.components.ScreenScaffold
import com.feathertech.featherone.ui.theme.LocalFeatherColors
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    settingsRepo: SettingsRepository,
    onBack: () -> Unit,
    onAbout: () -> Unit
) {
    val c = LocalFeatherColors.current
    val scope = rememberCoroutineScope()
    val themeMode by settingsRepo.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
    val haptic by settingsRepo.hapticEnabled.collectAsState(initial = true)
    val sound by settingsRepo.soundEnabled.collectAsState(initial = false)

    ScreenScaffold(title = "Settings", onBack = onBack) {
        FcSectionTitle("Appearance")
        ThemeOption(
            label = "Light",
            selected = themeMode == ThemeMode.LIGHT,
            onClick = { scope.launch { settingsRepo.setThemeMode(ThemeMode.LIGHT) } }
        )
        ThemeOption(
            label = "Dark (Night LCD)",
            selected = themeMode == ThemeMode.DARK,
            onClick = { scope.launch { settingsRepo.setThemeMode(ThemeMode.DARK) } }
        )
        ThemeOption(
            label = "System",
            selected = themeMode == ThemeMode.SYSTEM,
            onClick = { scope.launch { settingsRepo.setThemeMode(ThemeMode.SYSTEM) } }
        )

        FcSectionTitle("Feedback")
        ToggleRow(
            label = "Haptic feedback",
            checked = haptic,
            onToggle = { scope.launch { settingsRepo.setHaptic(it) } }
        )
        ToggleRow(
            label = "Sound feedback",
            checked = sound,
            onToggle = { scope.launch { settingsRepo.setSound(it) } }
        )

        FcSectionTitle("About")
        FcListPanel(
            listOf(
                "Application" to "FeatherOne",
                "Version" to "1.0.0",
                "Developer" to "FeatherTech",
                "Architecture" to "Modular, offline-first",
                "UI" to "Kotlin + Jetpack Compose"
            )
        )
        Spacer(Modifier.height(8.dp))
        FcButton(text = "About FeatherOne", onClick = onAbout)
    }
}

@Composable
private fun ThemeOption(label: String, selected: Boolean, onClick: () -> Unit) {
    val c = LocalFeatherColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .border(2.dp, if (selected) c.primary else c.border, RectangleShape)
            .background(if (selected) c.primary.copy(alpha = 0.15f) else c.surface)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (selected) "●" else "○",
            color = if (selected) c.primary else c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = label.uppercase(),
            color = c.text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onToggle: (Boolean) -> Unit) {
    val c = LocalFeatherColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .border(2.dp, c.border, RectangleShape)
            .background(c.surface)
            .clickable { onToggle(!checked) }
            .padding(12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label.uppercase(),
            color = c.text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
        Text(
            text = if (checked) "[ON]" else "[OFF]",
            color = if (checked) c.primary else c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    ScreenScaffold(title = "About", onBack = onBack) {
        Text(
            text = "FEATHERONE",
            color = c.text,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp
        )
        Text(
            text = "Phase 1 prototype",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
        Spacer(Modifier.height(12.dp))
        FcListPanel(
            listOf(
                "Version" to "1.0.0",
                "Developer" to "FeatherTech",
                "Package" to "com.feathertech.featherone",
                "Architecture" to "Modular, offline-first",
                "UI framework" to "Jetpack Compose",
                "Language" to "Kotlin",
                "AI dependency" to "None",
                "Cloud dependency" to "None",
                "Root required" to "No",
                "External HW" to "Not required (Phase 1)"
            )
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "Inspired by portable digital multitools. Phase 1 focuses on safe, local device utilities with a retro hardware-inspired interface.",
            color = c.text2,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            fontSize = 12.sp
        )
    }
}
