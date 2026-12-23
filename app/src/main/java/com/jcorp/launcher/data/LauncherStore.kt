package com.jcorp.launcher.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LauncherStore(context: Context) {

    private val prefs = context.getSharedPreferences("jcorp_launcher_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): LauncherSettings {
        val username = prefs.getString(KEY_USERNAME, null)?.takeIf { it.isNotBlank() } ?: "User"
        val mode = prefs.getString(KEY_MODE, LauncherMode.AUTO.name)
            ?.let { runCatching { LauncherMode.valueOf(it) }.getOrNull() }
            ?: LauncherMode.AUTO
        val language = prefs.getString(KEY_LANGUAGE, AppLanguage.SYSTEM.name)
            ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
            ?: AppLanguage.SYSTEM
        val accent = prefs.getString(KEY_WALLPAPER_ACCENT, WallpaperAccent.ELECTRIC_BLUE.name)
            ?.let { runCatching { WallpaperAccent.valueOf(it) }.getOrNull() }
            ?: WallpaperAccent.ELECTRIC_BLUE
        val tileStyle = prefs.getString(KEY_TILE_STYLE, TileStyle.COLORED.name)
            ?.let { runCatching { TileStyle.valueOf(it) }.getOrNull() }
            ?: TileStyle.COLORED
        val freeform = prefs.getBoolean(KEY_FREEFORM, true)
        val notes = prefs.getString(KEY_NOTES, null) ?: ""

        return LauncherSettings(
            username = username,
            mode = mode,
            language = language,
            wallpaperAccent = accent,
            tileStyle = tileStyle,
            freeformLaunch = freeform,
            notesText = notes
        )
    }

    fun saveSettings(settings: LauncherSettings) {
        prefs.edit()
            .putString(KEY_USERNAME, settings.username)
            .putString(KEY_MODE, settings.mode.name)
            .putString(KEY_LANGUAGE, settings.language.name)
            .putString(KEY_WALLPAPER_ACCENT, settings.wallpaperAccent.name)
            .putString(KEY_TILE_STYLE, settings.tileStyle.name)
            .putBoolean(KEY_FREEFORM, settings.freeformLaunch)
            .putString(KEY_NOTES, settings.notesText)
            .apply()
    }

    fun needsRealAppsMigration(): Boolean {
        return prefs.getInt(KEY_LAYOUT_VERSION, 1) < CURRENT_LAYOUT_VERSION
    }

    fun markLayoutMigrated() {
        prefs.edit().putInt(KEY_LAYOUT_VERSION, CURRENT_LAYOUT_VERSION).apply()
    }

    fun loadPhoneTiles(): List<TileConfig>? {
        val raw = prefs.getString(KEY_PHONE_TILES, null) ?: return null
        return parseTiles(raw)
    }

    fun savePhoneTiles(tiles: List<TileConfig>) {
        prefs.edit().putString(KEY_PHONE_TILES, serializeTiles(tiles)).apply()
    }

    fun loadStartMenuTiles(): List<TileConfig>? {
        val raw = prefs.getString(KEY_START_TILES, null) ?: return null
        return parseTiles(raw)
    }

    fun saveStartMenuTiles(tiles: List<TileConfig>) {
        prefs.edit().putString(KEY_START_TILES, serializeTiles(tiles)).apply()
    }

    fun loadPinnedTaskbar(): List<String>? {
        val raw = prefs.getString(KEY_TASKBAR_PINNED, null) ?: return null
        return try {
            val arr = JSONArray(raw)
            List(arr.length()) { arr.getString(it) }
        } catch (_: Exception) {
            null
        }
    }

    fun savePinnedTaskbar(packages: List<String>) {
        val arr = JSONArray()
        packages.forEach { arr.put(it) }
        prefs.edit().putString(KEY_TASKBAR_PINNED, arr.toString()).apply()
    }

    fun resetLayouts() {
        prefs.edit()
            .remove(KEY_PHONE_TILES)
            .remove(KEY_START_TILES)
            .remove(KEY_TASKBAR_PINNED)
            .putInt(KEY_LAYOUT_VERSION, CURRENT_LAYOUT_VERSION)
            .apply()
    }

    private fun serializeTiles(tiles: List<TileConfig>): String {
        val array = JSONArray()
        for (tile in tiles) {
            val obj = JSONObject()
            obj.put("id", tile.id)
            obj.put("kind", tile.kind.name)
            if (tile.colorArgb != null) obj.put("color", tile.colorArgb)
            val slotsArr = JSONArray()
            tile.slots.forEach { slot -> slotsArr.put(slot ?: JSONObject.NULL) }
            obj.put("slots", slotsArr)
            array.put(obj)
        }
        return array.toString()
    }

    private fun parseTiles(raw: String): List<TileConfig>? {
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<TileConfig>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id")
                val kind = runCatching {
                    TileKind.valueOf(obj.getString("kind"))
                }.getOrDefault(TileKind.SQUARE_1X1)
                val color = if (obj.has("color") && !obj.isNull("color")) obj.getLong("color") else null
                val slotsJson = obj.optJSONArray("slots")
                val slots = List(kind.slotCount) { idx ->
                    if (slotsJson != null && idx < slotsJson.length() && !slotsJson.isNull(idx)) {
                        slotsJson.getString(idx)
                    } else null
                }
                result.add(TileConfig(id = id, kind = kind, slots = slots, colorArgb = color))
            }
            result
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val CURRENT_LAYOUT_VERSION = 2
        private const val KEY_LAYOUT_VERSION = "layout_version"
        private const val KEY_USERNAME = "username"
        private const val KEY_MODE = "launcher_mode"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_WALLPAPER_ACCENT = "wallpaper_accent"
        private const val KEY_TILE_STYLE = "tile_style"
        private const val KEY_FREEFORM = "freeform_launch"
        private const val KEY_NOTES = "notes_text"
        private const val KEY_PHONE_TILES = "phone_tiles"
        private const val KEY_START_TILES = "start_tiles"
        private const val KEY_TASKBAR_PINNED = "taskbar_pinned"

        /**
         * Seeds Phone home layout from Mockup 1 using real installed apps only.
         */
        fun createDefaultPhoneTiles(availableApps: List<AppInfo>): List<TileConfig> {
            val pool = availableApps.map { it.packageName }.distinct()
            var cursor = 0
            fun nextApp(): String? {
                if (pool.isEmpty()) return null
                val item = pool[cursor % pool.size]
                cursor++
                return item
            }

            return listOf(
                TileConfig(kind = TileKind.WIDE_2X1, slots = listOf(nextApp()), colorArgb = 0xFF00C853L),
                TileConfig(kind = TileKind.SPLIT_2X2, slots = listOf(nextApp(), nextApp(), nextApp(), nextApp()), colorArgb = 0xFF00E676L),
                TileConfig(kind = TileKind.TALL_1X2, slots = listOf(nextApp()), colorArgb = 0xFF00E500L),
                TileConfig(kind = TileKind.TALL_1X2, slots = listOf(nextApp()), colorArgb = 0xFF64DD17L),
                TileConfig(kind = TileKind.SPLIT_H3, slots = listOf(nextApp(), nextApp(), nextApp()), colorArgb = 0xFF00897BL),
                TileConfig(kind = TileKind.SPLIT_V2, slots = listOf(nextApp(), nextApp()), colorArgb = 0xFF7CB342L),
                TileConfig(kind = TileKind.LARGE_2X2, slots = listOf(nextApp()), colorArgb = 0xFF9CCC15L),
                TileConfig(kind = TileKind.SPLIT_H2, slots = listOf(nextApp(), nextApp()), colorArgb = 0xFF00BFA5L),
                TileConfig(kind = TileKind.SPLIT_V3, slots = listOf(nextApp(), nextApp(), nextApp()), colorArgb = 0xFF2E7D32L),
                TileConfig(kind = TileKind.SQUARE_1X1, slots = listOf(nextApp()), colorArgb = 0xFF66BB6AL),
                TileConfig(kind = TileKind.SQUARE_1X1, slots = listOf(nextApp()), colorArgb = 0xFF1B8A00L),
                TileConfig(kind = TileKind.SQUARE_1X1, slots = listOf(nextApp()), colorArgb = 0xFF00E500L)
            )
        }

        /**
         * Seeds Desktop Start Menu 3x3 layout from Mockup 3 using real installed apps only.
         */
        fun createDefaultStartMenuTiles(availableApps: List<AppInfo>): List<TileConfig> {
            val pool = availableApps.map { it.packageName }.distinct()
            var cursor = 0
            fun nextApp(): String? {
                if (pool.isEmpty()) return null
                val item = pool[cursor % pool.size]
                cursor++
                return item
            }

            return listOf(
                TileConfig(kind = TileKind.WIDE_2X1, slots = listOf(nextApp()), colorArgb = 0xFF009B2AL),
                TileConfig(kind = TileKind.TALL_1X2, slots = listOf(nextApp()), colorArgb = 0xFF42D000L),
                TileConfig(kind = TileKind.SQUARE_1X1, slots = listOf(nextApp()), colorArgb = 0xFF8BE87EL),
                TileConfig(kind = TileKind.SQUARE_1X1, slots = listOf(nextApp()), colorArgb = 0xFF00D65CL),
                TileConfig(kind = TileKind.SQUARE_1X1, slots = listOf(nextApp()), colorArgb = 0xFF00D800L),
                TileConfig(kind = TileKind.SQUARE_1X1, slots = listOf(nextApp()), colorArgb = 0xFF3FD800L),
                TileConfig(kind = TileKind.SQUARE_1X1, slots = listOf(nextApp()), colorArgb = 0xFF7BE875L)
            )
        }

        /**
         * Pins real installed apps to the Desktop taskbar by default.
         */
        fun createDefaultPinnedTaskbar(availableApps: List<AppInfo>): List<String> {
            return availableApps.take(5).map { it.packageName }
        }
    }
}
