package com.milista.app.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.milista.app.model.AppSettings
import com.milista.app.model.BackgroundType
import com.milista.app.model.HomeSection
import com.milista.app.model.SystemFontOption
import com.milista.app.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "mi_lista_settings")

/**
 * Persistencia reactiva de preferencias de apariencia, fuentes, fondo y pantalla de inicio.
 */
class AppPreferences(private val context: Context) {

    private object Keys {
        val APP_TITLE = stringPreferencesKey("app_title")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = longPreferencesKey("accent_color")
        val TEXT_SCALE = floatPreferencesKey("text_scale")
        val SELECTED_FONT_ID = stringPreferencesKey("selected_font_id")
        val BG_TYPE = stringPreferencesKey("bg_type")
        val BG_PATH = stringPreferencesKey("bg_path")
        val BG_OPACITY = floatPreferencesKey("bg_opacity")
        val BG_BLUR = floatPreferencesKey("bg_blur")
        val BG_VIDEO_MUTED = booleanPreferencesKey("bg_video_muted")
        val HOME_ORDER = stringPreferencesKey("home_order")
        val HOME_HIDDEN = stringPreferencesKey("home_hidden")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val rawOrder = prefs[Keys.HOME_ORDER]
        val parsedOrder = rawOrder
            ?.split(",")
            ?.mapNotNull { HomeSection.fromId(it) }
            ?.distinct()
            ?.toMutableList()
            ?: HomeSection.defaultOrder.toMutableList()
        // Asegura que todas las secciones existan aunque se hayan añadido nuevas
        HomeSection.entries.forEach { section ->
            if (section !in parsedOrder) parsedOrder.add(section)
        }

        val hidden = prefs[Keys.HOME_HIDDEN]
            ?.split(",")
            ?.mapNotNull { HomeSection.fromId(it) }
            ?.toSet()
            ?: emptySet()

        val themeMode = runCatching {
            ThemeMode.valueOf(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM)

        val bgType = runCatching {
            BackgroundType.valueOf(prefs[Keys.BG_TYPE] ?: BackgroundType.NONE.name)
        }.getOrDefault(BackgroundType.NONE)

        AppSettings(
            appTitle = prefs[Keys.APP_TITLE]?.takeIf { it.isNotBlank() } ?: "Mi Lista",
            themeMode = themeMode,
            accentColorHex = prefs[Keys.ACCENT_COLOR] ?: 0xFF0F766E,
            textScale = (prefs[Keys.TEXT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.35f),
            selectedFontId = prefs[Keys.SELECTED_FONT_ID] ?: SystemFontOption.DEFAULT.id,
            backgroundType = bgType,
            backgroundPath = prefs[Keys.BG_PATH],
            backgroundOpacity = (prefs[Keys.BG_OPACITY] ?: 0.25f).coerceIn(0f, 1f),
            backgroundBlur = (prefs[Keys.BG_BLUR] ?: 0f).coerceIn(0f, 25f),
            backgroundVideoMuted = prefs[Keys.BG_VIDEO_MUTED] ?: true,
            homeOrder = parsedOrder,
            hiddenHomeSections = hidden
        )
    }

    suspend fun setAppTitle(title: String) {
        context.dataStore.edit { it[Keys.APP_TITLE] = title.trim().ifBlank { "Mi Lista" } }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentColor(colorHex: Long) {
        context.dataStore.edit { it[Keys.ACCENT_COLOR] = colorHex }
    }

    suspend fun setTextScale(scale: Float) {
        context.dataStore.edit { it[Keys.TEXT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    }

    suspend fun setSelectedFontId(fontId: String) {
        context.dataStore.edit { it[Keys.SELECTED_FONT_ID] = fontId }
    }

    suspend fun setBackground(path: String?, type: BackgroundType) {
        context.dataStore.edit { prefs ->
            prefs[Keys.BG_TYPE] = type.name
            if (path.isNullOrBlank()) {
                prefs.remove(Keys.BG_PATH)
            } else {
                prefs[Keys.BG_PATH] = path
            }
        }
    }

    suspend fun setBackgroundOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.BG_OPACITY] = opacity.coerceIn(0f, 1f) }
    }

    suspend fun setBackgroundBlur(blur: Float) {
        context.dataStore.edit { it[Keys.BG_BLUR] = blur.coerceIn(0f, 25f) }
    }

    suspend fun setBackgroundVideoMuted(muted: Boolean) {
        context.dataStore.edit { it[Keys.BG_VIDEO_MUTED] = muted }
    }

    suspend fun setHomeOrder(order: List<HomeSection>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HOME_ORDER] = order.joinToString(",") { it.id }
        }
    }

    suspend fun setHiddenHomeSections(hidden: Set<HomeSection>) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HOME_HIDDEN] = hidden.joinToString(",") { it.id }
        }
    }
}
