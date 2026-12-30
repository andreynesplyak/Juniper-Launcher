package com.jcorp.launcher.data

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.jcorp.launcher.R
import java.util.UUID

enum class AppLanguage(val tag: String, val nativeName: String) {
    SYSTEM("", "System"),
    EN("en", "English"),
    UK("uk", "Українська"),
    RU("ru", "Русский"),
    PL("pl", "Polski"),
    KK("kk", "Қазақша"),
    BE("be", "Беларуская")
}

enum class LauncherMode(@param:StringRes val labelRes: Int) {
    AUTO(R.string.mode_auto),
    PHONE(R.string.mode_phone),
    DESKTOP(R.string.desktop_mode),
    WEAR(R.string.mode_wear),
    TV(R.string.mode_tv),
    CAR(R.string.mode_car),
    XR(R.string.mode_xr)
}

enum class WallpaperAccent(@param:StringRes val labelRes: Int, val primary: Color, val secondary: Color) {
    ELECTRIC_BLUE(R.string.wallpaper_blue, Color(0xFF001BE0), Color(0xFF0013B8)),
    EMERALD(R.string.wallpaper_green, Color(0xFF00B84D), Color(0xFF008A38)),
    CYAN(R.string.wallpaper_cyan, Color(0xFF0099CC), Color(0xFF006699)),
    VIOLET(R.string.wallpaper_violet, Color(0xFF6618E0), Color(0xFF420AA8)),
    CRIMSON(R.string.wallpaper_crimson, Color(0xFFD01030), Color(0xFF900A20)),
    GRAPHITE(R.string.wallpaper_graphite, Color(0xFF283040), Color(0xFF1A202B))
}

enum class TileStyle(@param:StringRes val labelRes: Int) {
    COLORED(R.string.style_colored),
    GLASS(R.string.style_glass)
}

enum class TileKind(
    @param:StringRes val labelRes: Int,
    val spanCols: Int,
    val spanRows: Int,
    val slotCount: Int
) {
    WIDE_2X1(R.string.tile_wide_2x1, 2, 1, 1),
    TALL_1X2(R.string.tile_tall_1x2, 1, 2, 1),
    LARGE_2X2(R.string.tile_large_2x2, 2, 2, 1),
    SQUARE_1X1(R.string.tile_square_1x1, 1, 1, 1),
    SPLIT_2X2(R.string.tile_split_2x2, 1, 1, 4),
    SPLIT_H2(R.string.tile_split_h2, 1, 1, 2),
    SPLIT_H3(R.string.tile_split_h3, 1, 1, 3),
    SPLIT_V2(R.string.tile_split_v2, 1, 1, 2),
    SPLIT_V3(R.string.tile_split_v3, 1, 1, 3)
}

enum class BuiltInWindowType(
    val id: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val shortLabelRes: Int
) {
    HUB("jcorp://hub", R.string.builtin_hub, R.string.builtin_hub_short),
    EXPLORER("jcorp://explorer", R.string.builtin_explorer, R.string.builtin_explorer_short),
    NOTES("jcorp://notes", R.string.builtin_notes, R.string.builtin_notes_short),
    CALCULATOR("jcorp://calculator", R.string.builtin_calculator, R.string.builtin_calculator_short),
    SETTINGS("jcorp://settings", R.string.builtin_settings, R.string.builtin_settings_short);

    companion object {
        fun fromId(id: String): BuiltInWindowType? = entries.find { it.id == id }
    }
}

data class TileConfig(
    val id: String = UUID.randomUUID().toString(),
    val kind: TileKind = TileKind.SQUARE_1X1,
    val slots: List<String?> = List(kind.slotCount) { null },
    val colorArgb: Long? = null
)

data class AppInfo(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap? = null,
    val banner: ImageBitmap? = null,
    val accentColor: Long? = null,
    val isBuiltIn: Boolean = false,
    val builtInType: BuiltInWindowType? = null
)

data class DesktopWindowState(
    val id: String = UUID.randomUUID().toString(),
    val type: BuiltInWindowType,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val zOrder: Int = 0
)

data class LauncherSettings(
    val username: String = "User",
    val mode: LauncherMode = LauncherMode.AUTO,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val wallpaperAccent: WallpaperAccent = WallpaperAccent.ELECTRIC_BLUE,
    val tileStyle: TileStyle = TileStyle.COLORED,
    val freeformLaunch: Boolean = true,
    val notesText: String = ""
)

val BUILT_IN_SETTINGS_APP = AppInfo(
    packageName = BuiltInWindowType.SETTINGS.id,
    label = "JCorp Settings",
    accentColor = 0xFF3949ABL,
    isBuiltIn = true,
    builtInType = BuiltInWindowType.SETTINGS
)

val METRO_TILE_PALETTE: List<Long> = listOf(
    0xFF00C853L, // Bright Metro Green
    0xFF64DD17L, // Lime Green
    0xFF00E676L, // Vivid Mint Green
    0xFF2E7D32L, // Forest Green
    0xFF8BC34AL, // Olive Lime
    0xFF00897BL, // Teal
    0xFF0097A7L, // Deep Cyan
    0xFF1E88E5L, // Electric Blue
    0xFF3949ABL, // Indigo
    0xFF5E35B1L, // Deep Violet
    0xFFD81B60L, // Magenta
    0xFFEF6C00L, // Amber Orange
    0xFF6D6818L, // Warm Olive
    0xFF212121L  // Charcoal Glass
)
