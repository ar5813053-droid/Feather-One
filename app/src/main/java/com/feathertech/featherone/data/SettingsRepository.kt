package com.feathertech.featherone.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "feather_settings")

enum class ThemeMode { LIGHT, DARK, SYSTEM }
enum class LayoutSize { COMPACT, STANDARD, LARGE }
enum class FontScale { SMALL, NORMAL, LARGE }

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val HAPTIC = booleanPreferencesKey("haptic")
        val SOUND = booleanPreferencesKey("sound")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val LAYOUT = stringPreferencesKey("layout")
        val KEEP_AWAKE = booleanPreferencesKey("keep_awake")
        val GRAPH_REFRESH_MS = intPreferencesKey("graph_refresh_ms")
        val PERF_REFRESH_MS = intPreferencesKey("perf_refresh_ms")
    }

    val themeMode: Flow<ThemeMode> = context.dataStore.data.map { prefs ->
        when (prefs[Keys.THEME] ?: "SYSTEM") {
            "LIGHT" -> ThemeMode.LIGHT
            "DARK" -> ThemeMode.DARK
            else -> ThemeMode.SYSTEM
        }
    }

    val hapticEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.HAPTIC] ?: true }
    val soundEnabled: Flow<Boolean> = context.dataStore.data.map { it[Keys.SOUND] ?: false }
    val fontScale: Flow<FontScale> = context.dataStore.data.map {
        when (it[Keys.FONT_SCALE] ?: "NORMAL") {
            "SMALL" -> FontScale.SMALL
            "LARGE" -> FontScale.LARGE
            else -> FontScale.NORMAL
        }
    }
    val layoutSize: Flow<LayoutSize> = context.dataStore.data.map {
        when (it[Keys.LAYOUT] ?: "STANDARD") {
            "COMPACT" -> LayoutSize.COMPACT
            "LARGE" -> LayoutSize.LARGE
            else -> LayoutSize.STANDARD
        }
    }
    val keepAwake: Flow<Boolean> = context.dataStore.data.map { it[Keys.KEEP_AWAKE] ?: false }
    val graphRefreshMs: Flow<Int> = context.dataStore.data.map { it[Keys.GRAPH_REFRESH_MS] ?: 100 }
    val perfRefreshMs: Flow<Int> = context.dataStore.data.map { it[Keys.PERF_REFRESH_MS] ?: 2000 }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME] = mode.name }
    }
    suspend fun setHaptic(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTIC] = enabled }
    }
    suspend fun setSound(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND] = enabled }
    }
    suspend fun setFontScale(scale: FontScale) {
        context.dataStore.edit { it[Keys.FONT_SCALE] = scale.name }
    }
    suspend fun setLayoutSize(size: LayoutSize) {
        context.dataStore.edit { it[Keys.LAYOUT] = size.name }
    }
    suspend fun setKeepAwake(enabled: Boolean) {
        context.dataStore.edit { it[Keys.KEEP_AWAKE] = enabled }
    }
    suspend fun setGraphRefreshMs(ms: Int) {
        context.dataStore.edit { it[Keys.GRAPH_REFRESH_MS] = ms }
    }
    suspend fun setPerfRefreshMs(ms: Int) {
        context.dataStore.edit { it[Keys.PERF_REFRESH_MS] = ms }
    }
}
