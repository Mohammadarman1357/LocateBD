package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.locateBdDataStore: DataStore<Preferences> by preferencesDataStore(name = "locatebd_prefs")

data class AppPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val language: AppLanguage = AppLanguage.ENGLISH,
    val demoModeEnabled: Boolean = false,
    val biometricLockEnabled: Boolean = false,
    val reducedMotion: Boolean = false,
    val callScreeningEnabled: Boolean = false
)

class PreferencesManager(context: Context) {

    private val dataStore = context.applicationContext.locateBdDataStore

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val DEMO_MODE = booleanPreferencesKey("demo_mode")
        val BIOMETRIC_LOCK = booleanPreferencesKey("biometric_lock")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val CALL_SCREENING_ENABLED = booleanPreferencesKey("call_screening_enabled")
    }

    val preferences: Flow<AppPreferences> = dataStore.data.map { prefs ->
        val themeRaw = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val langRaw = prefs[Keys.LANGUAGE] ?: AppLanguage.ENGLISH.code
        AppPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themeMode = ThemeMode.entries.firstOrNull { it.name == themeRaw } ?: ThemeMode.DARK,
            language = AppLanguage.entries.firstOrNull { it.code == langRaw } ?: AppLanguage.ENGLISH,
            demoModeEnabled = prefs[Keys.DEMO_MODE] ?: false,
            biometricLockEnabled = prefs[Keys.BIOMETRIC_LOCK] ?: false,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            callScreeningEnabled = prefs[Keys.CALL_SCREENING_ENABLED] ?: false
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLanguage(language: AppLanguage) {
        dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setDemoModeEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.DEMO_MODE] = enabled }
    }

    suspend fun setBiometricLockEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.BIOMETRIC_LOCK] = enabled }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        dataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setCallScreeningEnabled(enabled: Boolean) {
        dataStore.edit { it[Keys.CALL_SCREENING_ENABLED] = enabled }
    }
}
