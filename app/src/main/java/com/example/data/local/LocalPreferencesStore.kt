package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.boxMediaDataStore: DataStore<Preferences> by preferencesDataStore(name = "boxmedia_prefs")

class LocalPreferencesStore(private val context: Context) {

    private val themeKey = stringPreferencesKey("theme_mode")
    private val regionKey = stringPreferencesKey("region_code")
    private val onlyMyPlatformsKey = booleanPreferencesKey("only_my_platforms")
    private val telegramApiIdKey = stringPreferencesKey("telegram_api_id")
    private val telegramApiHashKey = stringPreferencesKey("telegram_api_hash")

    val themeModeFlow: Flow<ThemeMode> = context.boxMediaDataStore.data.map { prefs ->
        ThemeMode.fromNameOrDefault(prefs[themeKey], ThemeMode.DARK)
    }

    val regionCodeFlow: Flow<String> = context.boxMediaDataStore.data.map { prefs ->
        prefs[regionKey] ?: "ES"
    }

    val onlyMyPlatformsFlow: Flow<Boolean> = context.boxMediaDataStore.data.map { prefs ->
        prefs[onlyMyPlatformsKey] ?: false
    }

    val telegramApiIdFlow: Flow<String> = context.boxMediaDataStore.data.map { prefs ->
        prefs[telegramApiIdKey] ?: ""
    }

    val telegramApiHashFlow: Flow<String> = context.boxMediaDataStore.data.map { prefs ->
        prefs[telegramApiHashKey] ?: ""
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.boxMediaDataStore.edit { it[themeKey] = mode.name }
    }

    suspend fun setRegionCode(code: String) {
        context.boxMediaDataStore.edit { it[regionKey] = code.uppercase().take(5).ifBlank { "ES" } }
    }

    suspend fun setOnlyMyPlatforms(enabled: Boolean) {
        context.boxMediaDataStore.edit { it[onlyMyPlatformsKey] = enabled }
    }

    suspend fun setTelegramCredentials(apiId: String, apiHash: String) {
        context.boxMediaDataStore.edit {
            it[telegramApiIdKey] = apiId.trim()
            it[telegramApiHashKey] = apiHash.trim()
        }
    }

    suspend fun clearTelegramCredentials() {
        context.boxMediaDataStore.edit {
            it.remove(telegramApiIdKey)
            it.remove(telegramApiHashKey)
        }
    }
}
