package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppSettings
import com.example.data.model.AudioDspSettings
import com.example.data.model.PlayerDeckStyle
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.levyraDataStore: DataStore<Preferences> by preferencesDataStore(name = "levyra_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val DECK_STYLE = stringPreferencesKey("deck_style")
        val GLASS_BLUR = booleanPreferencesKey("glass_blur")
        val VISUALIZER = booleanPreferencesKey("visualizer")
        val LYRICS_OFFSET = longPreferencesKey("lyrics_offset_ms")
        val ROMANIZE_LYRICS = booleanPreferencesKey("romanize_lyrics")

        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_BANDS_CSV = stringPreferencesKey("eq_bands_csv")
        val EQ_PREAMP = floatPreferencesKey("eq_preamp")
        val BASS_BOOST = intPreferencesKey("bass_boost")
        val VIRTUALIZER = intPreferencesKey("virtualizer")
        val LOUDNESS_NORM = booleanPreferencesKey("loudness_norm")
        val ACTIVE_PROFILE_ID = stringPreferencesKey("active_profile_id")
        val ACTIVE_PROFILE_NAME = stringPreferencesKey("active_profile_name")
        val GAPLESS = booleanPreferencesKey("gapless")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_sec")
    }

    val settingsFlow: Flow<AppSettings> = context.levyraDataStore.data.map { prefs ->
        val bandsCsv = prefs[Keys.EQ_BANDS_CSV]
        val parsedBands = bandsCsv?.split(",")
            ?.mapNotNull { it.trim().toFloatOrNull() }
            ?.takeIf { it.size == 10 }
            ?: List(10) { 0f }

        AppSettings(
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() }
                ?: AppThemeMode.DARK,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            deckStyle = prefs[Keys.DECK_STYLE]?.let { runCatching { PlayerDeckStyle.valueOf(it) }.getOrNull() }
                ?: PlayerDeckStyle.TURNTABLE,
            glassBlurEnabled = prefs[Keys.GLASS_BLUR] ?: true,
            visualizerEnabled = prefs[Keys.VISUALIZER] ?: true,
            lyricsOffsetMs = prefs[Keys.LYRICS_OFFSET] ?: 0L,
            romanizeLyrics = prefs[Keys.ROMANIZE_LYRICS] ?: false,
            dsp = AudioDspSettings(
                eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
                bandsDb = parsedBands,
                preampDb = prefs[Keys.EQ_PREAMP] ?: 0f,
                bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
                virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 0,
                loudnessNormalization = prefs[Keys.LOUDNESS_NORM] ?: true,
                activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "preset_flat",
                activeProfileName = prefs[Keys.ACTIVE_PROFILE_NAME] ?: "Flat Studio",
                gaplessPlayback = prefs[Keys.GAPLESS] ?: true,
                crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 3
            )
        )
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.levyraDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.levyraDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setDeckStyle(style: PlayerDeckStyle) {
        context.levyraDataStore.edit { it[Keys.DECK_STYLE] = style.name }
    }

    suspend fun setGlassBlur(enabled: Boolean) {
        context.levyraDataStore.edit { it[Keys.GLASS_BLUR] = enabled }
    }

    suspend fun setVisualizer(enabled: Boolean) {
        context.levyraDataStore.edit { it[Keys.VISUALIZER] = enabled }
    }

    suspend fun setLyricsOffset(offsetMs: Long) {
        context.levyraDataStore.edit { it[Keys.LYRICS_OFFSET] = offsetMs.coerceIn(-5000L, 5000L) }
    }

    suspend fun setRomanizeLyrics(enabled: Boolean) {
        context.levyraDataStore.edit { it[Keys.ROMANIZE_LYRICS] = enabled }
    }

    suspend fun updateDsp(transform: (AudioDspSettings) -> AudioDspSettings) {
        context.levyraDataStore.edit { prefs ->
            val currentBands = prefs[Keys.EQ_BANDS_CSV]?.split(",")
                ?.mapNotNull { it.trim().toFloatOrNull() }
                ?.takeIf { it.size == 10 }
                ?: List(10) { 0f }
            val current = AudioDspSettings(
                eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
                bandsDb = currentBands,
                preampDb = prefs[Keys.EQ_PREAMP] ?: 0f,
                bassBoostStrength = prefs[Keys.BASS_BOOST] ?: 0,
                virtualizerStrength = prefs[Keys.VIRTUALIZER] ?: 0,
                loudnessNormalization = prefs[Keys.LOUDNESS_NORM] ?: true,
                activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: "preset_flat",
                activeProfileName = prefs[Keys.ACTIVE_PROFILE_NAME] ?: "Flat Studio",
                gaplessPlayback = prefs[Keys.GAPLESS] ?: true,
                crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 3
            )
            val updated = transform(current)
            prefs[Keys.EQ_ENABLED] = updated.eqEnabled
            prefs[Keys.EQ_BANDS_CSV] = updated.bandsDb.joinToString(",")
            prefs[Keys.EQ_PREAMP] = updated.preampDb
            prefs[Keys.BASS_BOOST] = updated.bassBoostStrength.coerceIn(0, 1000)
            prefs[Keys.VIRTUALIZER] = updated.virtualizerStrength.coerceIn(0, 1000)
            prefs[Keys.LOUDNESS_NORM] = updated.loudnessNormalization
            prefs[Keys.ACTIVE_PROFILE_ID] = updated.activeProfileId
            prefs[Keys.ACTIVE_PROFILE_NAME] = updated.activeProfileName
            prefs[Keys.GAPLESS] = updated.gaplessPlayback
            prefs[Keys.CROSSFADE_SEC] = updated.crossfadeSeconds.coerceIn(0, 12)
        }
    }
}
