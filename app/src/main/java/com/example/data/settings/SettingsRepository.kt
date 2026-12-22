package com.example.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppearanceMode
import com.example.ui.theme.CustomGlassTheme
import com.example.ui.theme.deserializeCustomThemes
import com.example.ui.theme.serializeCustomThemes
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "glass_calc_settings")

enum class AppLanguage(val displayName: String, val code: String) {
    ENGLISH("English", "en"),
    SPANISH("Español", "es"),
    FRENCH("Français", "fr"),
    GERMAN("Deutsch", "de")
}

data class UserPreferences(
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val notificationsEnabled: Boolean = false,
    val soundEffectsEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val decimalPrecision: Int = 10,
    val performanceModeEnabled: Boolean = false,
    val deviceUnregistered: Boolean = false,
    val customThemesJson: String = "[]",
    val activeCustomThemeId: String? = null
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val APPEARANCE = stringPreferencesKey("appearance_mode")
        val LANGUAGE = stringPreferencesKey("app_language")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val SOUND_EFFECTS = booleanPreferencesKey("sound_effects_enabled")
        val HAPTICS = booleanPreferencesKey("haptics_enabled")
        val DECIMAL_PRECISION = intPreferencesKey("decimal_precision")
        val PERFORMANCE_MODE = booleanPreferencesKey("performance_mode_enabled")
        val DEVICE_UNREGISTERED = booleanPreferencesKey("device_unregistered")
        val CUSTOM_THEMES_JSON = stringPreferencesKey("custom_themes_json")
        val ACTIVE_CUSTOM_THEME_ID = stringPreferencesKey("active_custom_theme_id")
    }

    val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
        UserPreferences(
            appearanceMode = prefs[Keys.APPEARANCE]?.let {
                runCatching { AppearanceMode.valueOf(it) }.getOrNull()
            } ?: AppearanceMode.DARK,
            language = prefs[Keys.LANGUAGE]?.let {
                runCatching { AppLanguage.valueOf(it) }.getOrNull()
            } ?: AppLanguage.ENGLISH,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS] ?: false,
            soundEffectsEnabled = prefs[Keys.SOUND_EFFECTS] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            decimalPrecision = (prefs[Keys.DECIMAL_PRECISION] ?: 10).coerceIn(2, 10),
            performanceModeEnabled = prefs[Keys.PERFORMANCE_MODE] ?: false,
            deviceUnregistered = prefs[Keys.DEVICE_UNREGISTERED] ?: false,
            customThemesJson = prefs[Keys.CUSTOM_THEMES_JSON] ?: "[]",
            activeCustomThemeId = prefs[Keys.ACTIVE_CUSTOM_THEME_ID]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun setAppearanceMode(mode: AppearanceMode) {
        context.dataStore.edit {
            it[Keys.APPEARANCE] = mode.name
            it.remove(Keys.ACTIVE_CUSTOM_THEME_ID)
        }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS] = enabled }
    }

    suspend fun setSoundEffectsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_EFFECTS] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setDecimalPrecision(precision: Int) {
        context.dataStore.edit { it[Keys.DECIMAL_PRECISION] = precision.coerceIn(2, 10) }
    }

    suspend fun setPerformanceModeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PERFORMANCE_MODE] = enabled }
    }

    suspend fun setDeviceUnregistered(unregistered: Boolean) {
        context.dataStore.edit { it[Keys.DEVICE_UNREGISTERED] = unregistered }
    }

    suspend fun saveCustomTheme(theme: CustomGlassTheme, setActive: Boolean = true) {
        context.dataStore.edit { prefs ->
            val current = deserializeCustomThemes(prefs[Keys.CUSTOM_THEMES_JSON] ?: "[]")
            val updated = (listOf(theme) + current.filterNot { it.id == theme.id }).take(20)
            prefs[Keys.CUSTOM_THEMES_JSON] = serializeCustomThemes(updated)
            if (setActive) {
                prefs[Keys.ACTIVE_CUSTOM_THEME_ID] = theme.id
            }
        }
    }

    suspend fun setActiveCustomThemeId(themeId: String?) {
        context.dataStore.edit { prefs ->
            if (themeId.isNullOrBlank()) {
                prefs.remove(Keys.ACTIVE_CUSTOM_THEME_ID)
            } else {
                prefs[Keys.ACTIVE_CUSTOM_THEME_ID] = themeId
            }
        }
    }

    suspend fun deleteCustomTheme(themeId: String) {
        context.dataStore.edit { prefs ->
            val current = deserializeCustomThemes(prefs[Keys.CUSTOM_THEMES_JSON] ?: "[]")
            val updated = current.filterNot { it.id == themeId }
            prefs[Keys.CUSTOM_THEMES_JSON] = serializeCustomThemes(updated)
            if (prefs[Keys.ACTIVE_CUSTOM_THEME_ID] == themeId) {
                prefs.remove(Keys.ACTIVE_CUSTOM_THEME_ID)
            }
        }
    }
}
