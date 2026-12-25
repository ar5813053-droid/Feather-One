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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.feathertech.featherone.data.FontScale
import com.feathertech.featherone.data.LayoutSize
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
    onAbout: () -> Unit,
    onStorage: () -> Unit = {}
) {
    val c = LocalFeatherColors.current
    val scope = rememberCoroutineScope()
    val themeMode by settingsRepo.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
    val haptic by settingsRepo.hapticEnabled.collectAsState(initial = true)
    val sound by settingsRepo.soundEnabled.collectAsState(initial = false)
    val fontScale by settingsRepo.fontScale.collectAsState(initial = FontScale.NORMAL)
    val layout by settingsRepo.layoutSize.collectAsState(initial = LayoutSize.STANDARD)
    val keepAwake by settingsRepo.keepAwake.collectAsState(initial = false)
    val perfRefresh by settingsRepo.perfRefreshMs.collectAsState(initial = 2000)

    ScreenScaffold(title = "Settings", onBack = onBack) {
        FcSectionTitle("Appearance")
        ThemeOption("Light", themeMode == ThemeMode.LIGHT) {
            scope.launch { settingsRepo.setThemeMode(ThemeMode.LIGHT) }
        }
        ThemeOption("Dark (Night LCD)", themeMode == ThemeMode.DARK) {
            scope.launch { settingsRepo.setThemeMode(ThemeMode.DARK) }
        }
        ThemeOption("System", themeMode == ThemeMode.SYSTEM) {
            scope.launch { settingsRepo.setThemeMode(ThemeMode.SYSTEM) }
        }

        FcSectionTitle("Display")
        Text("Font size", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(FontScale.SMALL to "Small", FontScale.NORMAL to "Normal", FontScale.LARGE to "Large").forEach { (v, lab) ->
                FcButton(lab, primary = fontScale == v, onClick = {
                    scope.launch { settingsRepo.setFontScale(v) }
                })
            }
        }
        Spacer(Modifier.height(6.dp))
        Text("Layout", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(LayoutSize.COMPACT to "Compact", LayoutSize.STANDARD to "Standard", LayoutSize.LARGE to "Large").forEach { (v, lab) ->
                FcButton(lab, primary = layout == v, onClick = {
                    scope.launch { settingsRepo.setLayoutSize(v) }
                })
            }
        }
        Spacer(Modifier.height(6.dp))
        ToggleRow("Keep screen awake (in-app)", keepAwake) {
            scope.launch { settingsRepo.setKeepAwake(it) }
        }
        Text("Perf monitor refresh", color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf(1000 to "1s", 2000 to "2s", 5000 to "5s").forEach { (ms, lab) ->
                FcButton(lab, primary = perfRefresh == ms, onClick = {
                    scope.launch { settingsRepo.setPerfRefreshMs(ms) }
                })
            }
        }

        FcSectionTitle("Feedback")
        ToggleRow("Haptic feedback", haptic) { scope.launch { settingsRepo.setHaptic(it) } }
        ToggleRow("Sound feedback", sound) { scope.launch { settingsRepo.setSound(it) } }

        FcSectionTitle("Data")
        FcButton("Storage management", primary = true, onClick = onStorage)
        Text(
            "Clear histories and view app-managed storage. Notes/captures need confirmation.",
            color = c.text2, fontFamily = FontFamily.Monospace, fontSize = 11.sp
        )

        FcSectionTitle("About")
        FcListPanel(
            listOf(
                "Application" to "FeatherOne",
                "Version" to "1.6.1 (stable debug signing)",
                "Developer" to "FeatherTech",
                "Architecture" to "Modular, offline-first",
                "UI" to "Kotlin + Jetpack Compose"
            )
        )
        Spacer(Modifier.height(8.dp))
        FcButton("About FeatherOne", onClick = onAbout)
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
        Text(if (selected) "●" else "○", color = if (selected) c.primary else c.text2, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Spacer(Modifier.width(10.dp))
        Text(label.uppercase(), color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
        Text(label.uppercase(), color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(if (checked) "[ON]" else "[OFF]", color = if (checked) c.primary else c.text2, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val c = LocalFeatherColors.current
    ScreenScaffold(title = "About", onBack = onBack) {
        Text("FEATHERONE", color = c.text, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 20.sp)
        Text("Phase 3 · Smart dashboard multitool", color = c.text2, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        Spacer(Modifier.height(12.dp))
        FcListPanel(
            listOf(
                "Version" to "1.6.1",
                "Developer" to "FeatherTech",
                "Package" to "com.feathertech.featherone",
                "Architecture" to "Modular, offline-first",
                "UI framework" to "Jetpack Compose",
                "Language" to "Kotlin",
                "AI dependency" to "None",
                "Cloud dependency" to "None",
                "Root required" to "No"
            )
        )
    }
}
