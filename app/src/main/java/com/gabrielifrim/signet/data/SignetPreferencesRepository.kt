package com.gabrielifrim.signet.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.gabrielifrim.signet.core.domain.AppThemeMode
import com.gabrielifrim.signet.core.domain.PageTheme
import com.gabrielifrim.signet.core.domain.ReadingPosition
import com.gabrielifrim.signet.core.ui.motion.AmbianceMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private val Context.signetDataStore: DataStore<Preferences> by preferencesDataStore(name = "signet_prefs")

data class SignetSettings(
    val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    val ambianceMode: AmbianceMode = AmbianceMode.EXPRESSIVE,
    val hapticsEnabled: Boolean = true,
    val defaultPageTheme: PageTheme = PageTheme.ORIGINAL,
)

@Serializable
private data class StoredReadingPosition(
    val documentKey: String,
    val displayName: String,
    val uriString: String,
    val pageIndex: Int,
    val pageCount: Int,
    val zoomScale: Float,
    val normalizedOffsetX: Float,
    val normalizedOffsetY: Float,
    val pageThemeName: String,
    val lastOpenedEpochMs: Long,
) {
    fun toDomain(): ReadingPosition = ReadingPosition(
        documentKey = documentKey,
        displayName = displayName,
        uriString = uriString,
        pageIndex = pageIndex,
        pageCount = pageCount,
        zoomScale = zoomScale,
        normalizedOffsetX = normalizedOffsetX,
        normalizedOffsetY = normalizedOffsetY,
        pageTheme = PageTheme.entries.firstOrNull { it.name == pageThemeName } ?: PageTheme.ORIGINAL,
        lastOpenedEpochMs = lastOpenedEpochMs,
    )

    companion object {
        fun fromDomain(pos: ReadingPosition): StoredReadingPosition = StoredReadingPosition(
            documentKey = pos.documentKey,
            displayName = pos.displayName,
            uriString = pos.uriString,
            pageIndex = pos.pageIndex,
            pageCount = pos.pageCount,
            zoomScale = pos.zoomScale,
            normalizedOffsetX = pos.normalizedOffsetX,
            normalizedOffsetY = pos.normalizedOffsetY,
            pageThemeName = pos.pageTheme.name,
            lastOpenedEpochMs = pos.lastOpenedEpochMs,
        )
    }
}

@Singleton
class SignetPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AMBIANCE_MODE = stringPreferencesKey("ambiance_mode")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val DEFAULT_PAGE_THEME = stringPreferencesKey("default_page_theme")
        val READING_POSITIONS_JSON = stringPreferencesKey("reading_positions_json")
    }

    val settingsFlow: Flow<SignetSettings> = context.signetDataStore.data.map { prefs ->
        SignetSettings(
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { name -> AppThemeMode.entries.firstOrNull { it.name == name } }
                ?: AppThemeMode.SYSTEM,
            ambianceMode = prefs[Keys.AMBIANCE_MODE]
                ?.let { name -> AmbianceMode.entries.firstOrNull { it.name == name } }
                ?: AmbianceMode.EXPRESSIVE,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            defaultPageTheme = prefs[Keys.DEFAULT_PAGE_THEME]
                ?.let { name -> PageTheme.entries.firstOrNull { it.name == name } }
                ?: PageTheme.ORIGINAL,
        )
    }

    val recentPositionsFlow: Flow<List<ReadingPosition>> = context.signetDataStore.data.map { prefs ->
        decodePositions(prefs[Keys.READING_POSITIONS_JSON])
            .values
            .map { it.toDomain() }
            .sortedByDescending { it.lastOpenedEpochMs }
    }

    suspend fun getPosition(documentKey: String): ReadingPosition? {
        val prefs = context.signetDataStore.data.first()
        return decodePositions(prefs[Keys.READING_POSITIONS_JSON])[documentKey]?.toDomain()
    }

    suspend fun savePosition(position: ReadingPosition) {
        context.signetDataStore.edit { prefs ->
            val current = decodePositions(prefs[Keys.READING_POSITIONS_JSON]).toMutableMap()
            current[position.documentKey] = StoredReadingPosition.fromDomain(position)
            // Conserve les 40 documents les plus récents
            val trimmed = current.values
                .sortedByDescending { it.lastOpenedEpochMs }
                .take(40)
                .associateBy { it.documentKey }
            prefs[Keys.READING_POSITIONS_JSON] = json.encodeToString(trimmed)
        }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.signetDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAmbianceMode(mode: AmbianceMode) {
        context.signetDataStore.edit { it[Keys.AMBIANCE_MODE] = mode.name }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.signetDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setDefaultPageTheme(theme: PageTheme) {
        context.signetDataStore.edit { it[Keys.DEFAULT_PAGE_THEME] = theme.name }
    }

    private fun decodePositions(raw: String?): Map<String, StoredReadingPosition> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            json.decodeFromString<Map<String, StoredReadingPosition>>(raw)
        }.getOrDefault(emptyMap())
    }
}
