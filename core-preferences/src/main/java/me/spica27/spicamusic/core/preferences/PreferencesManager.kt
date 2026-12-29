package me.spica27.spicamusic.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

class PreferencesManager(
    private val context: Context,
) {
    private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

    /**
     * 仅用于首帧渲染所需的小型同步缓存。
     *
     * DataStore 仍然负责正式设置；这里保存播放器上一次封面 URI 与主题色，避免冷启动时
     * 先使用默认蓝色、随后再解码封面并重建整套动态色板造成明显卡顿和闪色。
     */
    private val renderCache by lazy {
        context.getSharedPreferences("render_cache", Context.MODE_PRIVATE)
    }

    object Keys {
        val PLAYER_HAPTICS_ENABLED = booleanPreferencesKey("player_haptics_enabled")
        val PLAYER_HAPTICS_STRENGTH = stringPreferencesKey("player_haptics_strength")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val GLASS_EFFECTS = stringPreferencesKey("glass_effects")
        val THEME_COLOR_STYLE = stringPreferencesKey("theme_color_style")
        val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
        val BACKGROUND_PLAYBACK = booleanPreferencesKey("background_playback")
        val RESUME_ON_HEADSET = booleanPreferencesKey("resume_on_headset")
        val FADE_ENABLED = booleanPreferencesKey("fade_enabled")
        val FADE_DURATION_MS = stringPreferencesKey("fade_duration_ms")
        val HIFI_MODE = booleanPreferencesKey("hifi_mode")
        val USB_DAC_OUTPUT = booleanPreferencesKey("usb_dac_output")
        val CLOUD_AUDIO_CACHE_MIB = stringPreferencesKey("cloud_audio_cache_mib")
        val NETEASE_AUDIO_QUALITY = stringPreferencesKey("netease_audio_quality")
        val QQ_AUDIO_QUALITY = stringPreferencesKey("qq_audio_quality")
        val LYRICON_ENABLED = booleanPreferencesKey("lyricon_enabled")
        val TOP_DISPLAY_MODE = stringPreferencesKey("top_display_mode")
        val DYNAMIC_SPECTRUM_BACKGROUND = stringPreferencesKey("dynamic_spectrum_background")
        val DYNAMIC_COVER_TYPE = stringPreferencesKey("dynamic_cover_type")
        val PROGRESS_BAR_STYLE = stringPreferencesKey("progress_bar_style")
        val FINDER_HERO_SOURCE = stringPreferencesKey("finder_hero_source")
        val MUSIC_SONG_SORT_ID = stringPreferencesKey("music_song_sort_id")
        val MUSIC_ALBUM_SORT_ID = stringPreferencesKey("music_album_sort_id")
        val MUSIC_ARTIST_SORT_ID = stringPreferencesKey("music_artist_sort_id")
        val SEARCH_HISTORY = stringPreferencesKey("search_history")
        val LYRICS_TEXT_ALIGNMENT = stringPreferencesKey("lyrics_text_alignment")
        val LYRICS_TEXT_SCALE = stringPreferencesKey("lyrics_text_scale")
        val LYRICS_ACTIVE_LINE_POSITION = stringPreferencesKey("lyrics_active_line_position")
        val LYRICS_ACTIVE_LINE_SCALE = stringPreferencesKey("lyrics_active_line_scale")
        val LYRICS_LINE_SPACING = stringPreferencesKey("lyrics_line_spacing")
        val LYRICS_FONT_ID = stringPreferencesKey("lyrics_font_id")
        val LYRICS_CUSTOM_FONTS = stringPreferencesKey("lyrics_custom_fonts")
        val WAVY_PROGRESS_DEFAULT_APPLIED = booleanPreferencesKey("wavy_progress_default_applied")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val REVERB_ENABLED = booleanPreferencesKey("reverb_enabled")
        val REVERB_LEVEL = stringPreferencesKey("reverb_level")
        val REVERB_ROOM_SIZE = stringPreferencesKey("reverb_room_size")
        val LOUDNESS_NORMALIZATION_ENABLED = booleanPreferencesKey("loudness_normalization_enabled")
        val SCAN_MIN_DURATION_SEC = stringPreferencesKey("scan_min_duration_sec")
        val SCAN_MAX_DURATION_SEC = stringPreferencesKey("scan_max_duration_sec")
        val SCAN_MIN_FILE_SIZE_KB = stringPreferencesKey("scan_min_file_size_kb")
        val SCAN_ENABLED_FORMATS = stringPreferencesKey("scan_enabled_formats")
        val SCAN_LAST_COMPLETED_AT = stringPreferencesKey("scan_last_completed_at")
    }

    data class CachedPlayerTheme(
        val artworkUri: String,
        val argb: Int,
    )

    fun getCachedPlayerTheme(): CachedPlayerTheme? {
        val artworkUri = renderCache.getString(RENDER_CACHE_ARTWORK_URI, null).orEmpty()
        if (artworkUri.isBlank() || !renderCache.contains(RENDER_CACHE_THEME_ARGB)) return null
        return CachedPlayerTheme(
            artworkUri = artworkUri,
            argb = renderCache.getInt(RENDER_CACHE_THEME_ARGB, DEFAULT_PLAYER_THEME_ARGB),
        )
    }

    fun setCachedPlayerTheme(
        artworkUri: String,
        argb: Int,
    ) {
        if (artworkUri.isBlank()) return
        renderCache
            .edit()
            .putString(RENDER_CACHE_ARTWORK_URI, artworkUri)
            .putInt(RENDER_CACHE_THEME_ARGB, argb)
            .apply()
    }

    /**
     * Theme mode is needed before DataStore can emit its first value; otherwise a fixed light app
     * on a dark system renders one dark frame during cold start. The SharedPreferences entry is a
     * first-frame cache only, while DataStore remains the source of truth.
     */
    fun getInitialThemeMode(): String {
        return renderCache.getString(RENDER_CACHE_THEME_MODE, null).orEmpty()
    }

    fun getBoolean(
        key: Preferences.Key<Boolean>,
        defaultValue: Boolean = false,
    ): Flow<Boolean> =
        context.dataStore.data.map { preferences ->
            preferences[key] ?: defaultValue
        }.distinctUntilChanged()
            .onEach { value ->
                renderCache.edit().putBoolean(BOOLEAN_CACHE_PREFIX + key.name, value).apply()
            }

    fun getCachedBoolean(
        key: Preferences.Key<Boolean>,
        defaultValue: Boolean = false,
    ): Boolean = renderCache.getBoolean(BOOLEAN_CACHE_PREFIX + key.name, defaultValue)

    suspend fun setBoolean(
        key: Preferences.Key<Boolean>,
        value: Boolean,
    ) {
        context.dataStore.edit { preferences ->
            preferences[key] = value
        }
        renderCache.edit().putBoolean(BOOLEAN_CACHE_PREFIX + key.name, value).apply()
    }

    fun getString(
        key: Preferences.Key<String>,
        defaultValue: String = "",
    ): Flow<String> =
        context.dataStore.data.map { preferences ->
            preferences[key] ?: defaultValue
        }.distinctUntilChanged()
            .onEach { value ->
                renderCache.edit().putString(STRING_CACHE_PREFIX + key.name, value).apply()
            }

    /**
     * Returns the last persisted value before Compose produces its first frame.
     *
     * DataStore remains the source of truth. The small SharedPreferences mirror only prevents a
     * cold start from first composing a default value and then replacing the whole section when
     * DataStore emits the user's saved value.
     */
    fun getInitialString(
        key: Preferences.Key<String>,
        defaultValue: String = "",
    ): String = renderCache.getString(STRING_CACHE_PREFIX + key.name, null) ?: defaultValue

    /**
     * Copies one DataStore snapshot into the non-authoritative first-frame cache. Call this before
     * installing Compose content so initial state is stable without blocking composition.
     */
    suspend fun preloadRenderCache() {
        val preferences = context.dataStore.data.first()
        val editor = renderCache.edit()
        preferences.asMap().forEach { (key, value) ->
            when (value) {
                is String -> editor.putString(STRING_CACHE_PREFIX + key.name, value)
                is Boolean -> editor.putBoolean(BOOLEAN_CACHE_PREFIX + key.name, value)
            }
        }
        preferences[Keys.THEME_MODE]
            ?.takeIf { it.isNotBlank() }
            ?.let { editor.putString(RENDER_CACHE_THEME_MODE, it) }
        editor.commit()
    }

    suspend fun setString(
        key: Preferences.Key<String>,
        value: String,
    ) {
        context.dataStore.edit { preferences ->
            preferences[key] = value
        }
        renderCache
            .edit()
            .putString(STRING_CACHE_PREFIX + key.name, value)
            .apply {
                if (key == Keys.THEME_MODE) putString(RENDER_CACHE_THEME_MODE, value)
            }.apply()
    }

    fun getFloat(
        key: Preferences.Key<String>,
        defaultValue: Float = 0f,
    ): Flow<Float> =
        context.dataStore.data.map { preferences ->
            preferences[key]?.toFloatOrNull() ?: defaultValue
        }

    suspend fun setFloat(
        key: Preferences.Key<String>,
        value: Float,
    ) {
        context.dataStore.edit { preferences ->
            preferences[key] = value.toString()
        }
    }

    fun getFloatList(
        key: Preferences.Key<String>,
        defaultValue: List<Float> = emptyList(),
    ): Flow<List<Float>> =
        context.dataStore.data.map { preferences ->
            val serialized = preferences[key]
            if (serialized.isNullOrEmpty()) {
                defaultValue
            } else {
                serialized.split(",").mapNotNull { it.toFloatOrNull() }.ifEmpty { defaultValue }
            }
        }

    suspend fun setFloatList(
        key: Preferences.Key<String>,
        value: List<Float>,
    ) {
        context.dataStore.edit { preferences ->
            preferences[key] = value.joinToString(",")
        }
    }

    // Explicit portable preferences: no account credentials, file grants, or device-local fonts.
    private val portableBooleans = listOf(Keys.DARK_MODE, Keys.KEEP_SCREEN_ON, Keys.BACKGROUND_PLAYBACK, Keys.RESUME_ON_HEADSET, Keys.FADE_ENABLED, Keys.HIFI_MODE, Keys.USB_DAC_OUTPUT, Keys.LYRICON_ENABLED, Keys.WAVY_PROGRESS_DEFAULT_APPLIED, Keys.EQ_ENABLED, Keys.REVERB_ENABLED, Keys.LOUDNESS_NORMALIZATION_ENABLED)
    private val portableStrings = listOf(Keys.MUSIC_SONG_SORT_ID, Keys.MUSIC_ALBUM_SORT_ID, Keys.MUSIC_ARTIST_SORT_ID, Keys.THEME_MODE, Keys.THEME_COLOR_STYLE, Keys.GLASS_EFFECTS, Keys.FADE_DURATION_MS, Keys.CLOUD_AUDIO_CACHE_MIB, Keys.NETEASE_AUDIO_QUALITY, Keys.QQ_AUDIO_QUALITY, Keys.TOP_DISPLAY_MODE, Keys.DYNAMIC_SPECTRUM_BACKGROUND, Keys.DYNAMIC_COVER_TYPE, Keys.PROGRESS_BAR_STYLE, Keys.FINDER_HERO_SOURCE, Keys.LYRICS_TEXT_ALIGNMENT, Keys.LYRICS_TEXT_SCALE, Keys.LYRICS_ACTIVE_LINE_SCALE, Keys.LYRICS_ACTIVE_LINE_POSITION, Keys.LYRICS_LINE_SPACING, Keys.EQ_BANDS, Keys.REVERB_LEVEL, Keys.REVERB_ROOM_SIZE, Keys.SCAN_MIN_DURATION_SEC, Keys.SCAN_MAX_DURATION_SEC, Keys.SCAN_MIN_FILE_SIZE_KB, Keys.SCAN_ENABLED_FORMATS)

    suspend fun exportPortableSettings(): Pair<Map<String, Boolean>, Map<String, String>> {
        val snapshot = context.dataStore.data.first()
        return portableBooleans.mapNotNull { key -> snapshot[key]?.let { key.name to it } }.toMap() to
            portableStrings.mapNotNull { key -> snapshot[key]?.let { key.name to it } }.toMap()
    }

    suspend fun restorePortableSettings(booleans: Map<String, Boolean>, strings: Map<String, String>) {
        require(strings.values.all { it.length <= 4096 })
        context.dataStore.edit { preferences ->
            portableBooleans.forEach { key -> booleans[key.name]?.let { preferences[key] = it } }
            portableStrings.forEach { key -> strings[key.name]?.let { preferences[key] = it } }
        }
        preloadRenderCache()
    }

    private companion object {
        const val RENDER_CACHE_ARTWORK_URI = "player_theme_artwork_uri"
        const val RENDER_CACHE_THEME_ARGB = "player_theme_argb"
        const val RENDER_CACHE_THEME_MODE = "theme_mode"
        const val BOOLEAN_CACHE_PREFIX = "boolean_"
        const val STRING_CACHE_PREFIX = "string_"
        const val DEFAULT_PLAYER_THEME_ARGB = 0xFF2196F3.toInt()
    }
}
