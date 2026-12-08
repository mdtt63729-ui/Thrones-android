package com.smith.pinterestgrab.prefs

import android.content.Context

enum class ThemeMode(val label: String) {
    SYSTEM("Auto"),
    LIGHT("Light"),
    DARK("Dark")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val gridColumns: Int = 2,
    val autoplayVideos: Boolean = true
)

/** Small SharedPreferences store for the Settings screen. */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("pics_settings", Context.MODE_PRIVATE)

    fun load(): AppSettings = AppSettings(
        themeMode = runCatching {
            ThemeMode.valueOf(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name) ?: ThemeMode.SYSTEM.name)
        }.getOrDefault(ThemeMode.SYSTEM),
        dynamicColor = prefs.getBoolean(KEY_DYNAMIC, false),
        gridColumns = prefs.getInt(KEY_COLUMNS, 2).coerceIn(2, 3),
        autoplayVideos = prefs.getBoolean(KEY_AUTOPLAY, true)
    )

    fun save(settings: AppSettings) {
        prefs.edit()
            .putString(KEY_THEME, settings.themeMode.name)
            .putBoolean(KEY_DYNAMIC, settings.dynamicColor)
            .putInt(KEY_COLUMNS, settings.gridColumns)
            .putBoolean(KEY_AUTOPLAY, settings.autoplayVideos)
            .apply()
    }

    private companion object {
        const val KEY_THEME = "theme_mode"
        const val KEY_DYNAMIC = "dynamic_color"
        const val KEY_COLUMNS = "grid_columns"
        const val KEY_AUTOPLAY = "autoplay_videos"
    }
}
