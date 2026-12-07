package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.i18n.AppLanguage
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "research_flash_prefs")

data class UserSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val aiEnabled: Boolean = false,
    val aiConsentGranted: Boolean = false,
    val aiEndpointUrl: String = "https://api.openai.com/v1/chat/completions",
    val aiModel: String = "gpt-4o-mini",
    val aiUserApiKey: String = ""
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val AI_CONSENT = booleanPreferencesKey("ai_consent_granted")
        val AI_ENDPOINT = stringPreferencesKey("ai_endpoint_url")
        val AI_MODEL = stringPreferencesKey("ai_model")
        val AI_USER_API_KEY = stringPreferencesKey("ai_user_api_key")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            themeMode = runCatching {
                ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name)
            }.getOrDefault(ThemeMode.DARK),
            language = runCatching {
                AppLanguage.valueOf(prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.name)
            }.getOrDefault(AppLanguage.ENGLISH),
            aiEnabled = prefs[Keys.AI_ENABLED] ?: false,
            aiConsentGranted = prefs[Keys.AI_CONSENT] ?: false,
            aiEndpointUrl = prefs[Keys.AI_ENDPOINT] ?: "https://api.openai.com/v1/chat/completions",
            aiModel = prefs[Keys.AI_MODEL] ?: "gpt-4o-mini",
            aiUserApiKey = prefs[Keys.AI_USER_API_KEY] ?: ""
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun updateAiConfig(
        enabled: Boolean,
        consentGranted: Boolean,
        endpointUrl: String,
        model: String,
        userApiKey: String
    ) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AI_ENABLED] = enabled
            prefs[Keys.AI_CONSENT] = consentGranted
            prefs[Keys.AI_ENDPOINT] = endpointUrl.trim().ifEmpty { "https://api.openai.com/v1/chat/completions" }
            prefs[Keys.AI_MODEL] = model.trim().ifEmpty { "gpt-4o-mini" }
            prefs[Keys.AI_USER_API_KEY] = userApiKey.trim()
        }
    }
}
