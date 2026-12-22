package com.feathertech.featherone.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

/**
 * Persistent favorites and recent tool history (tool IDs).
 */
class ToolPrefsRepository(private val context: Context) {

    private object Keys {
        val FAVORITES = stringPreferencesKey("tool_favorites")
        val RECENT = stringPreferencesKey("tool_recent")
    }

    val favorites: Flow<List<String>> = context.dataStore.data.map { prefs ->
        parseList(prefs[Keys.FAVORITES])
    }

    val recent: Flow<List<String>> = context.dataStore.data.map { prefs ->
        parseList(prefs[Keys.RECENT])
    }

    suspend fun toggleFavorite(toolId: String) {
        context.dataStore.edit { prefs ->
            val list = parseList(prefs[Keys.FAVORITES]).toMutableList()
            if (list.contains(toolId)) list.remove(toolId) else list.add(0, toolId)
            prefs[Keys.FAVORITES] = encodeList(list.distinct())
        }
    }

    suspend fun isFavorite(toolId: String, current: List<String>): Boolean = toolId in current

    suspend fun recordOpen(toolId: String) {
        context.dataStore.edit { prefs ->
            val list = parseList(prefs[Keys.RECENT]).toMutableList()
            list.remove(toolId)
            list.add(0, toolId)
            prefs[Keys.RECENT] = encodeList(list.take(12))
        }
    }

    private fun parseList(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { arr.getString(it) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun encodeList(list: List<String>): String {
        val arr = JSONArray()
        list.forEach { arr.put(it) }
        return arr.toString()
    }
}
