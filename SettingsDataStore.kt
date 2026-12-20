package com.solverai.app.data.local

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.solverai.app.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "solver_settings")

data class AppSettings(
    val apiKey: String = "",
    val baseUrl: String = DEFAULT_BASE_URL,
    val modelName: String = DEFAULT_MODEL,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val fontScale: Float = 1.0f
) {
    companion object {
        const val DEFAULT_BASE_URL = "https://generativelanguage.googleapis.com/"
        const val DEFAULT_MODEL = "gemini-3.5-flash-lite"
    }
}

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val API_KEY = stringPreferencesKey("api_key")
        val BASE_URL = stringPreferencesKey("base_url")
        val MODEL_NAME = stringPreferencesKey("model_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val FONT_SCALE = floatPreferencesKey("font_scale")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            apiKey = prefs[Keys.API_KEY].orEmpty(),
            baseUrl = prefs[Keys.BASE_URL]?.ifBlank { AppSettings.DEFAULT_BASE_URL }
                ?: AppSettings.DEFAULT_BASE_URL,
            modelName = prefs[Keys.MODEL_NAME]?.ifBlank { AppSettings.DEFAULT_MODEL }
                ?: AppSettings.DEFAULT_MODEL,
            themeMode = ThemeMode.fromName(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name),
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f
        )
    }

    suspend fun save(settings: AppSettings) {
        context.dataStore.edit { prefs ->
            prefs[Keys.API_KEY] = settings.apiKey.trim()
            val normalizedUrl = settings.baseUrl.trim().let {
                if (it.isEmpty()) AppSettings.DEFAULT_BASE_URL
                else if (it.endsWith("/")) it else "$it/"
            }
            prefs[Keys.BASE_URL] = normalizedUrl
            prefs[Keys.MODEL_NAME] = settings.modelName.trim().ifEmpty { AppSettings.DEFAULT_MODEL }
            prefs[Keys.THEME_MODE] = settings.themeMode.name
            prefs[Keys.FONT_SCALE] = settings.fontScale.coerceIn(0.85f, 1.35f)
        }
    }
}
