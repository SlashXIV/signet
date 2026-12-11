package com.gabrielifrim.signet.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gabrielifrim.signet.core.domain.AppThemeMode
import com.gabrielifrim.signet.core.domain.PageTheme
import com.gabrielifrim.signet.core.domain.ScrollMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.signetSettingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "signet_settings",
)

data class SignetUserSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val expressiveMotion: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val defaultPageTheme: PageTheme = PageTheme.ORIGINAL,
    val defaultScrollMode: ScrollMode = ScrollMode.CONTINUOUS_VERTICAL,
    val keepScreenOn: Boolean = false,
    /** null = BRIGHTNESS_OVERRIDE_NONE (système) ; 0.05..1.0 = surcharge manuelle optionnelle. */
    val manualBrightness: Float? = null,
    val preservePhotosInDark: Boolean = true,
    val reflowFontScalePercent: Int = 100,
)

@Singleton
class SignetSettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val EXPRESSIVE_MOTION = booleanPreferencesKey("expressive_motion")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DEFAULT_PAGE_THEME = stringPreferencesKey("default_page_theme")
        val DEFAULT_SCROLL_MODE = stringPreferencesKey("default_scroll_mode")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val MANUAL_BRIGHTNESS = floatPreferencesKey("manual_brightness")
        val PRESERVE_PHOTOS_IN_DARK = booleanPreferencesKey("preserve_photos_in_dark")
        val REFLOW_FONT_SCALE = intPreferencesKey("reflow_font_scale")
    }

    val settingsFlow: Flow<SignetUserSettings> = context.signetSettingsDataStore.data.map { prefs ->
        SignetUserSettings(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { name -> AppThemeMode.entries.firstOrNull { it.name == name } }
                ?: AppThemeMode.SYSTEM,
            expressiveMotion = prefs[Keys.EXPRESSIVE_MOTION] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            defaultPageTheme = prefs[Keys.DEFAULT_PAGE_THEME]
                ?.let { name -> PageTheme.entries.firstOrNull { it.name == name } }
                ?: PageTheme.ORIGINAL,
            defaultScrollMode = prefs[Keys.DEFAULT_SCROLL_MODE]
                ?.let { name -> ScrollMode.entries.firstOrNull { it.name == name } }
                ?: ScrollMode.CONTINUOUS_VERTICAL,
            keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: false,
            manualBrightness = prefs[Keys.MANUAL_BRIGHTNESS]?.takeIf { it in 0.05f..1f },
            preservePhotosInDark = prefs[Keys.PRESERVE_PHOTOS_IN_DARK] ?: true,
            reflowFontScalePercent = (prefs[Keys.REFLOW_FONT_SCALE] ?: 100).coerceIn(80, 200),
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.signetSettingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setExpressiveMotion(expressive: Boolean) {
        context.signetSettingsDataStore.edit { it[Keys.EXPRESSIVE_MOTION] = expressive }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.signetSettingsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDefaultPageTheme(theme: PageTheme) {
        context.signetSettingsDataStore.edit { it[Keys.DEFAULT_PAGE_THEME] = theme.name }
    }

    suspend fun setDefaultScrollMode(mode: ScrollMode) {
        context.signetSettingsDataStore.edit { it[Keys.DEFAULT_SCROLL_MODE] = mode.name }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.signetSettingsDataStore.edit { it[Keys.KEEP_SCREEN_ON] = enabled }
    }

    suspend fun setManualBrightness(value: Float?) {
        context.signetSettingsDataStore.edit { prefs ->
            if (value == null) {
                prefs.remove(Keys.MANUAL_BRIGHTNESS)
            } else {
                prefs[Keys.MANUAL_BRIGHTNESS] = value.coerceIn(0.05f, 1f)
            }
        }
    }

    suspend fun setPreservePhotosInDark(enabled: Boolean) {
        context.signetSettingsDataStore.edit { it[Keys.PRESERVE_PHOTOS_IN_DARK] = enabled }
    }

    suspend fun setReflowFontScalePercent(percent: Int) {
        context.signetSettingsDataStore.edit { it[Keys.REFLOW_FONT_SCALE] = percent.coerceIn(80, 200) }
    }
}
