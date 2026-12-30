package com.jcorp.launcher.ui.xr

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jcorp.launcher.R
import com.jcorp.launcher.data.AppInfo
import com.jcorp.launcher.data.AppLanguage
import com.jcorp.launcher.data.BuiltInWindowType
import com.jcorp.launcher.data.LauncherMode
import com.jcorp.launcher.data.LauncherSettings
import com.jcorp.launcher.data.LauncherStore
import com.jcorp.launcher.data.TileConfig
import com.jcorp.launcher.data.TileStyle
import com.jcorp.launcher.data.WallpaperAccent
import com.jcorp.launcher.ui.components.AppContextDialog
import com.jcorp.launcher.ui.components.AppIconGraphic
import com.jcorp.launcher.ui.components.AppPickerDialog
import com.jcorp.launcher.ui.components.BuiltInAppGlyph
import com.jcorp.launcher.ui.components.JCorpBackground
import com.jcorp.launcher.ui.components.TileEditorDialog
import com.jcorp.launcher.ui.components.TileGridLayout
import com.jcorp.launcher.ui.desktop.BuiltInWindowContent
import com.jcorp.launcher.ui.phone.AllAppsScreen
import com.jcorp.launcher.ui.theme.JCorpLauncherTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class XrPanelRoute {
    SPACE, ALL_APPS, HUB, NOTES, CALCULATOR, SETTINGS
}

/**
 * Android XR Spatial Launcher mode:
 * - Multi-panel translucent floating glass workspace over the JCorp sweeping arc backdrop
 * - Left spatial rail orbiter: clock, greeting, spatial panel switcher
 * - Center primary spatial panel: Metro Tile grid, All Apps, or embedded JCorp utilities
 * - Right supporting spatial panel (wide XR viewports >= 920dp): live system stats & recent apps
 * - Bottom floating orbiter dock: pinned apps + quick actions
 * - Gaze/hover/focus magnification for eye-tracking, pinch, and XR controllers
 */
@Composable
fun XrHomeScreen(
    settings: LauncherSettings,
    allApps: List<AppInfo>,
    appMap: Map<String, AppInfo>,
    tiles: List<TileConfig>,
    pinnedDock: List<String>,
    recentApps: List<String>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onLaunchItem: (String) -> Unit,
    onUpdateTile: (TileConfig) -> Unit,
    onMoveTile: (String, Int) -> Unit,
    onDeleteTile: (String) -> Unit,
    onAddTileForApp: (String) -> Unit,
    onTogglePinDock: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onModeChange: (LauncherMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onWallpaperAccentChange: (WallpaperAccent) -> Unit,
    onTileStyleChange: (TileStyle) -> Unit,
    onFreeformChange: (Boolean) -> Unit,
    onResetLayouts: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    modifier: Modifier = Modifier
) {
    var routeName by rememberSaveable { mutableStateOf(XrPanelRoute.SPACE.name) }
    val activeRoute = remember(routeName) {
        runCatching { XrPanelRoute.valueOf(routeName) }.getOrDefault(XrPanelRoute.SPACE)
    }
    var editingTileId by remember { mutableStateOf<String?>(null) }
    var showAddTilePicker by remember { mutableStateOf(false) }
    var dockContextApp by remember { mutableStateOf<AppInfo?>(null) }

    var currentTime by remember { mutableStateOf(formatXrTime()) }
    var currentDate by remember(settings.language) { mutableStateOf(formatXrDate(settings.language)) }
    LaunchedEffect(settings.language) {
        while (true) {
            currentTime = formatXrTime()
            currentDate = formatXrDate(settings.language)
            delay(10_000L)
        }
    }

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val panelShape = RoundedCornerShape(18.dp)
    val glassBorder = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = 0.42f),
            settings.wallpaperAccent.primary.copy(alpha = 0.55f),
            Color.White.copy(alpha = 0.14f)
        )
    )

    val dockItems = remember(pinnedDock, recentApps) {
        (pinnedDock + recentApps).distinct()
    }

    Box(modifier = modifier.fillMaxSize()) {
        JCorpBackground(accent = settings.wallpaperAccent, dimmed = false, isDesktop = true)
        // Subtle spatial vignette for floating depth contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color.Transparent, Color(0x88000000))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusTop + 18.dp, bottom = navBottom + 14.dp, start = 20.dp, end = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                val showSupportingPanel = maxWidth >= 920.dp
                val showRail = maxWidth >= 600.dp
                val useFourCols = maxWidth >= 800.dp

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Left Spatial Navigation Rail
                    if (showRail) {
                        Column(
                            modifier = Modifier
                                .width(190.dp)
                                .fillMaxHeight()
                                .clip(panelShape)
                                .background(Color(0xC90D1017))
                                .border(1.dp, glassBorder, panelShape)
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = currentTime,
                                    color = Color.White,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Light
                                )
                                Text(
                                    text = currentDate,
                                    color = Color.White.copy(alpha = 0.68f),
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = stringResource(R.string.hello_user, settings.username),
                                    color = settings.wallpaperAccent.primary.copy(alpha = 0.95f),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                                )

                                XrRailItem(stringResource(R.string.xr_space), activeRoute == XrPanelRoute.SPACE, settings.wallpaperAccent.primary) {
                                    routeName = XrPanelRoute.SPACE.name
                                }
                                XrRailItem(stringResource(R.string.all_apps), activeRoute == XrPanelRoute.ALL_APPS, settings.wallpaperAccent.primary) {
                                    routeName = XrPanelRoute.ALL_APPS.name
                                }
                                XrRailItem(stringResource(R.string.builtin_hub_short), activeRoute == XrPanelRoute.HUB, settings.wallpaperAccent.primary, BuiltInWindowType.HUB) {
                                    routeName = XrPanelRoute.HUB.name
                                }
                                XrRailItem(stringResource(R.string.builtin_notes_short), activeRoute == XrPanelRoute.NOTES, settings.wallpaperAccent.primary, BuiltInWindowType.NOTES) {
                                    routeName = XrPanelRoute.NOTES.name
                                }
                                XrRailItem(stringResource(R.string.builtin_calculator_short), activeRoute == XrPanelRoute.CALCULATOR, settings.wallpaperAccent.primary, BuiltInWindowType.CALCULATOR) {
                                    routeName = XrPanelRoute.CALCULATOR.name
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                XrRailItem(stringResource(R.string.settings), activeRoute == XrPanelRoute.SETTINGS, settings.wallpaperAccent.primary, BuiltInWindowType.SETTINGS) {
                                    routeName = XrPanelRoute.SETTINGS.name
                                }
                                XrRailItem(stringResource(R.string.add_tile), false, settings.wallpaperAccent.primary) {
                                    showAddTilePicker = true
                                }
                            }
                        }
                    }

                    // Center Primary Spatial Panel
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(panelShape)
                            .background(Color(0xC20A0D14))
                            .border(1.dp, glassBorder, panelShape)
                            .padding(16.dp)
                    ) {
                        when (activeRoute) {
                            XrPanelRoute.SPACE -> {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(R.string.xr_workspace_title),
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        if (!showRail) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                XrSmallAction(stringResource(R.string.all_apps)) { routeName = XrPanelRoute.ALL_APPS.name }
                                                XrSmallAction(stringResource(R.string.builtin_settings_short)) { routeName = XrPanelRoute.SETTINGS.name }
                                            }
                                        }
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .verticalScroll(rememberScrollState())
                                    ) {
                                        TileGridLayout(
                                            tiles = tiles,
                                            columns = if (useFourCols) 4 else 3,
                                            spacing = 12.dp,
                                            appMap = appMap,
                                            tileStyle = settings.tileStyle,
                                            onSlotClick = { tile, _, app ->
                                                if (app != null) onLaunchItem(app.packageName)
                                                else editingTileId = tile.id
                                            },
                                            onTileLongPress = { editingTileId = it.id },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }

                            XrPanelRoute.ALL_APPS -> {
                                AllAppsScreen(
                                    apps = allApps,
                                    searchQuery = searchQuery,
                                    wallpaperAccent = settings.wallpaperAccent,
                                    tileStyle = settings.tileStyle,
                                    onSearchChange = onSearchChange,
                                    onBack = { routeName = XrPanelRoute.SPACE.name },
                                    onLaunchApp = { onLaunchItem(it.packageName) },
                                    onPinHome = { onAddTileForApp(it.packageName) },
                                    onAppInfo = { onAppInfo(it.packageName) },
                                    onUninstall = { onUninstall(it.packageName) },
                                    compact = true,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            else -> {
                                val builtIn = when (activeRoute) {
                                    XrPanelRoute.HUB -> BuiltInWindowType.HUB
                                    XrPanelRoute.NOTES -> BuiltInWindowType.NOTES
                                    XrPanelRoute.CALCULATOR -> BuiltInWindowType.CALCULATOR
                                    XrPanelRoute.SETTINGS -> BuiltInWindowType.SETTINGS
                                }
                                Column(modifier = Modifier.fillMaxSize()) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stringResource(builtIn.titleRes),
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                        XrSmallAction(stringResource(R.string.xr_space)) {
                                            routeName = XrPanelRoute.SPACE.name
                                        }
                                    }
                                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                        BuiltInWindowContent(
                                            type = builtIn,
                                            settings = settings,
                                            allApps = allApps,
                                            onOpenWindow = { type ->
                                                routeName = when (type) {
                                                    BuiltInWindowType.HUB -> XrPanelRoute.HUB.name
                                                    BuiltInWindowType.EXPLORER -> XrPanelRoute.ALL_APPS.name
                                                    BuiltInWindowType.NOTES -> XrPanelRoute.NOTES.name
                                                    BuiltInWindowType.CALCULATOR -> XrPanelRoute.CALCULATOR.name
                                                    BuiltInWindowType.SETTINGS -> XrPanelRoute.SETTINGS.name
                                                }
                                            },
                                            onLaunchApp = { onLaunchItem(it.packageName) },
                                            onNotesChange = onNotesChange,
                                            onUsernameChange = onUsernameChange,
                                            onModeChange = onModeChange,
                                            onLanguageChange = onLanguageChange,
                                            onWallpaperAccentChange = onWallpaperAccentChange,
                                            onTileStyleChange = onTileStyleChange,
                                            onFreeformChange = onFreeformChange,
                                            onResetLayouts = onResetLayouts,
                                            onOpenSystemSettings = onOpenSystemSettings,
                                            onSetDefaultLauncher = onSetDefaultLauncher
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Right Supporting Spatial Panel (System & Recent Apps)
                    if (showSupportingPanel) {
                        XrSupportingPanel(
                            appCount = allApps.size,
                            recentApps = recentApps.mapNotNull { appMap[it] }.ifEmpty { allApps.take(4) },
                            accent = settings.wallpaperAccent.primary,
                            glassBorder = glassBorder,
                            shape = panelShape,
                            onLaunchApp = { onLaunchItem(it.packageName) },
                            onOpenSystemSettings = onOpenSystemSettings
                        )
                    }
                }
            }

            // Bottom Floating Spatial Orbiter Dock
            Row(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clip(RoundedCornerShape(26.dp))
                    .background(Color(0xD60C1018))
                    .border(1.dp, glassBorder, RoundedCornerShape(26.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                XrDockChip(
                    label = "J",
                    color = settings.wallpaperAccent.primary,
                    onClick = {
                        routeName = if (activeRoute == XrPanelRoute.ALL_APPS) {
                            XrPanelRoute.SPACE.name
                        } else {
                            XrPanelRoute.ALL_APPS.name
                        }
                    }
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(dockItems.take(8), key = { "xr_dock_$it" }) { pkg ->
                        val app = appMap[pkg]
                        if (app != null) {
                            XrDockAppButton(
                                app = app,
                                tileStyle = settings.tileStyle,
                                onClick = { onLaunchItem(app.packageName) },
                                onLongPress = { dockContextApp = app }
                            )
                        }
                    }
                }
                XrDockChip(
                    label = "⚙",
                    color = Color(0xFF283040),
                    onClick = { routeName = XrPanelRoute.SETTINGS.name }
                )
            }
        }
    }

    val editingTile = editingTileId?.let { id -> tiles.find { it.id == id } }
    if (editingTile != null) {
        TileEditorDialog(
            tile = editingTile,
            allApps = allApps,
            appMap = appMap,
            onUpdate = onUpdateTile,
            onMoveUp = { onMoveTile(editingTile.id, -1) },
            onMoveDown = { onMoveTile(editingTile.id, 1) },
            onDelete = {
                onDeleteTile(editingTile.id)
                editingTileId = null
            },
            onDismiss = { editingTileId = null }
        )
    }

    if (showAddTilePicker) {
        AppPickerDialog(
            allApps = allApps,
            onPick = { app ->
                onAddTileForApp(app.packageName)
                showAddTilePicker = false
            },
            onDismiss = { showAddTilePicker = false }
        )
    }

    val ctx = dockContextApp
    if (ctx != null) {
        AppContextDialog(
            app = ctx,
            isDesktop = true,
            isPinnedTaskbar = ctx.packageName in pinnedDock,
            onLaunch = { onLaunchItem(ctx.packageName) },
            onPinHome = { onAddTileForApp(ctx.packageName) },
            onTogglePinTaskbar = { onTogglePinDock(ctx.packageName) },
            onAppInfo = { onAppInfo(ctx.packageName) },
            onUninstall = { onUninstall(ctx.packageName) },
            onDismiss = { dockContextApp = null }
        )
    }
}

@Composable
private fun XrRailItem(
    label: String,
    selected: Boolean,
    accent: Color,
    glyph: BuiltInWindowType? = null,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bg by animateColorAsState(
        targetValue = when {
            selected -> accent.copy(alpha = 0.85f)
            isHovered || isFocused -> Color.White.copy(alpha = 0.16f)
            else -> Color.Transparent
        },
        animationSpec = tween(150),
        label = "xrRailBg"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                width = if (isFocused) 1.5.dp else 0.75.dp,
                color = if (isFocused) Color.White else if (selected) Color.White.copy(alpha = 0.45f) else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .hoverable(interactionSource)
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (glyph != null) {
            BuiltInAppGlyph(type = glyph, modifier = Modifier.size(16.dp))
        }
        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun XrSupportingPanel(
    appCount: Int,
    recentApps: List<AppInfo>,
    accent: Color,
    glassBorder: Brush,
    shape: RoundedCornerShape,
    onLaunchApp: (AppInfo) -> Unit,
    onOpenSystemSettings: () -> Unit
) {
    val context = LocalContext.current
    val batteryPct = remember(context) {
        runCatching {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
            if (level >= 0 && scale > 0) "${level * 100 / scale}%" else "—"
        }.getOrDefault("—")
    }
    val freeRam = remember(context) {
        runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            "${mi.availMem / (1024 * 1024)} MB"
        }.getOrDefault("—")
    }

    Column(
        modifier = Modifier
            .width(230.dp)
            .fillMaxHeight()
            .clip(shape)
            .background(Color(0xC90D1017))
            .border(1.dp, glassBorder, shape)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = stringResource(R.string.xr_status_panel),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )
            XrStatRow(stringResource(R.string.stat_battery), batteryPct)
            XrStatRow(stringResource(R.string.stat_ram), freeRam)
            XrStatRow(stringResource(R.string.stat_apps), appCount.toString())

            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.xr_recent_apps),
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
            recentApps.forEach { app ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x551F2430))
                        .clickable { onLaunchApp(app) }
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(Color(app.accentColor ?: 0xFF00C853L), RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIconGraphic(app = app, size = 20.dp)
                    }
                    Text(
                        text = app.label,
                        color = Color.White,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(accent.copy(alpha = 0.78f))
                .clickable(onClick = onOpenSystemSettings)
                .padding(vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = stringResource(R.string.android_settings),
                color = Color.White,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun XrStatRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x55000000))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
        Text(value, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun XrSmallAction(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xAA262B38))
            .border(0.75.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(label, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun XrDockChip(label: String, color: Color, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = if (hovered) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "xrDockChipScale"
    )
    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(14.dp))
            .background(color)
            .border(1.dp, Color.White.copy(alpha = if (hovered) 0.9f else 0.35f), RoundedCornerShape(14.dp))
            .hoverable(interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun XrDockAppButton(
    app: AppInfo,
    tileStyle: TileStyle,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val hovered by interactionSource.collectIsHoveredAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.9f
            hovered -> 1.16f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "xrDockAppScale"
    )
    val bg = if (tileStyle == TileStyle.GLASS) Color(0xFF1F2430) else Color(app.accentColor ?: 0xFF00C853L)
    Box(
        modifier = Modifier
            .size(40.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(1.dp, Color.White.copy(alpha = if (hovered) 0.95f else 0.25f), RoundedCornerShape(10.dp))
            .hoverable(interactionSource)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongPress
            ),
        contentAlignment = Alignment.Center
    ) {
        AppIconGraphic(app = app, size = 28.dp)
    }
}

private fun formatXrTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun formatXrDate(language: AppLanguage): String {
    val locale = if (language == AppLanguage.SYSTEM) Locale.getDefault() else Locale.forLanguageTag(language.tag)
    return SimpleDateFormat("EEEE, d MMMM", locale).format(Date())
}

@Preview(name = "Android XR Spatial", device = "spec:width=1280dp,height=800dp,dpi=160")
@Composable
private fun XrHomePreview() {
    val sample = listOf(
        AppInfo("com.android.chrome", "Chrome", accentColor = 0xFF1E88E5L),
        AppInfo("com.android.settings", "Settings", accentColor = 0xFF0097A7L),
        AppInfo("com.google.android.documentsui", "Files", accentColor = 0xFF00C853L),
        AppInfo("com.android.camera2", "Camera", accentColor = 0xFF2E7D32L),
        AppInfo("com.android.gallery3d", "Gallery", accentColor = 0xFF64DD17L),
        AppInfo("com.android.calculator2", "Calculator", accentColor = 0xFF00897BL)
    )
    JCorpLauncherTheme {
        XrHomeScreen(
            settings = LauncherSettings(username = "Andrew"),
            allApps = sample,
            appMap = sample.associateBy { it.packageName },
            tiles = LauncherStore.createDefaultStartMenuTiles(sample),
            pinnedDock = sample.take(4).map { it.packageName },
            recentApps = sample.take(2).map { it.packageName },
            searchQuery = "",
            onSearchChange = {},
            onLaunchItem = {},
            onUpdateTile = {},
            onMoveTile = { _, _ -> },
            onDeleteTile = {},
            onAddTileForApp = {},
            onTogglePinDock = {},
            onAppInfo = {},
            onUninstall = {},
            onNotesChange = {},
            onUsernameChange = {},
            onModeChange = {},
            onLanguageChange = {},
            onWallpaperAccentChange = {},
            onTileStyleChange = {},
            onFreeformChange = {},
            onResetLayouts = {},
            onOpenSystemSettings = {},
            onSetDefaultLauncher = {}
        )
    }
}
