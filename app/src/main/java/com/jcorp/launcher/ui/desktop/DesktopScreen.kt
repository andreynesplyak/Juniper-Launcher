package com.jcorp.launcher.ui.desktop

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jcorp.launcher.R
import com.jcorp.launcher.data.AppInfo
import com.jcorp.launcher.data.AppLanguage
import com.jcorp.launcher.data.BuiltInWindowType
import com.jcorp.launcher.data.DesktopWindowState
import com.jcorp.launcher.data.LauncherMode
import com.jcorp.launcher.data.LauncherSettings
import com.jcorp.launcher.data.TileConfig
import com.jcorp.launcher.data.TileStyle
import com.jcorp.launcher.data.WallpaperAccent
import com.jcorp.launcher.ui.components.AppContextDialog
import com.jcorp.launcher.ui.components.AppIconGraphic
import com.jcorp.launcher.ui.components.CircleArrowIcon
import com.jcorp.launcher.ui.components.JCorpBackground
import com.jcorp.launcher.ui.components.TileEditorDialog
import com.jcorp.launcher.ui.components.TileGridLayout
import com.jcorp.launcher.ui.components.UpArrowIcon
import com.jcorp.launcher.ui.phone.AllAppsScreen
import com.jcorp.launcher.ui.theme.JCorpColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Android x86 / Desktop Mode matching Mockup 3:
 *  - Shows ONLY real installed Android apps in Start Menu, All Apps, and Taskbar
 *  - Launches apps in Freeform windows when supported by Android x86 / system
 *  - Tracks recently launched real apps on the taskbar
 *  - JCorp Settings stays cleanly accessible from "Power off ↑" -> "JCorp Settings"
 */
@Composable
fun DesktopScreen(
    settings: LauncherSettings,
    allApps: List<AppInfo>,
    appMap: Map<String, AppInfo>,
    startMenuTiles: List<TileConfig>,
    pinnedTaskbar: List<String>,
    recentLaunchedApps: List<String>,
    isStartMenuOpen: Boolean,
    showStartMenuAllApps: Boolean,
    searchQuery: String,
    windows: List<DesktopWindowState>,
    activeWindowId: String?,
    onToggleStartMenu: () -> Unit,
    onCloseStartMenu: () -> Unit,
    onToggleStartMenuAllApps: (Boolean) -> Unit,
    onSearchChange: (String) -> Unit,
    onLaunchItem: (String) -> Unit,
    onTaskbarItemClick: (String) -> Unit,
    onOpenWindow: (BuiltInWindowType) -> Unit,
    onFocusWindow: (String) -> Unit,
    onMoveWindow: (String, Float, Float) -> Unit,
    onResizeWindow: (String, Float, Float) -> Unit,
    onMinimizeWindow: (String) -> Unit,
    onToggleMaximizeWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onUpdateTile: (TileConfig) -> Unit,
    onMoveTile: (String, Int) -> Unit,
    onDeleteTile: (String) -> Unit,
    onAddTileForApp: (String) -> Unit,
    onTogglePinTaskbar: (String) -> Unit,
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
    var editingTileId by remember { mutableStateOf<String?>(null) }
    var showPowerMenu by remember { mutableStateOf(false) }
    var taskbarContextApp by remember { mutableStateOf<AppInfo?>(null) }
    var showClockPopup by remember { mutableStateOf(false) }

    // Live clock state
    var currentTime by remember { mutableStateOf(formatTime()) }
    var currentDate by remember(settings.language) { mutableStateOf(formatDate(settings.language)) }
    LaunchedEffect(settings.language) {
        while (true) {
            currentTime = formatTime()
            currentDate = formatDate(settings.language)
            delay(1000L)
        }
    }

    LaunchedEffect(isStartMenuOpen) {
        if (!isStartMenuOpen) showPowerMenu = false
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val taskbarHeight = 46.dp

    // Taskbar displays pinned real apps + recently launched real apps (no fake built-in apps)
    val taskbarItems = remember(pinnedTaskbar, recentLaunchedApps) {
        (pinnedTaskbar + recentLaunchedApps).distinct()
    }

    Box(modifier = modifier.fillMaxSize()) {
        JCorpBackground(accent = settings.wallpaperAccent, dimmed = false, isDesktop = true)

        Column(modifier = Modifier.fillMaxSize().padding(top = statusBarTop)) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable(
                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null
                    ) {
                        if (isStartMenuOpen) onCloseStartMenu()
                        showPowerMenu = false
                        showClockPopup = false
                    }
            ) {
                val desktopWPx = constraints.maxWidth
                val desktopHPx = constraints.maxHeight

                // Any opened utility window (e.g. JCorp Settings opened from Power off menu)
                val sortedWindows = remember(windows) {
                    windows.filter { !it.isMinimized }.sortedBy { it.zOrder }
                }
                sortedWindows.forEach { win ->
                    DesktopWindow(
                        window = win,
                        isActive = win.id == activeWindowId,
                        desktopWidthPx = desktopWPx,
                        desktopHeightPx = desktopHPx,
                        onFocus = {
                            showPowerMenu = false
                            showClockPopup = false
                            onFocusWindow(win.id)
                        },
                        onMove = { dx, dy -> onMoveWindow(win.id, dx, dy) },
                        onResize = { dw, dh -> onResizeWindow(win.id, dw, dh) },
                        onMinimize = { onMinimizeWindow(win.id) },
                        onToggleMaximize = { onToggleMaximizeWindow(win.id) },
                        onClose = { onCloseWindow(win.id) }
                    ) {
                        BuiltInWindowContent(
                            type = win.type,
                            settings = settings,
                            allApps = allApps,
                            onOpenWindow = onOpenWindow,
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

                // Start Menu popup anchored bottom-left above taskbar
                androidx.compose.animation.AnimatedVisibility(
                    visible = isStartMenuOpen,
                    enter = fadeIn(tween(180)) +
                        slideInVertically(spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow)) { it / 4 } +
                        scaleIn(initialScale = 0.88f, transformOrigin = TransformOrigin(0f, 1f)),
                    exit = fadeOut(tween(140)) +
                        slideOutVertically(tween(140)) { it / 5 } +
                        scaleOut(targetScale = 0.90f, transformOrigin = TransformOrigin(0f, 1f)),
                    modifier = Modifier.align(Alignment.BottomStart)
                ) {
                    StartMenuPopup(
                        settings = settings,
                        tiles = startMenuTiles,
                        allApps = allApps,
                        appMap = appMap,
                        showAllApps = showStartMenuAllApps,
                        searchQuery = searchQuery,
                        showPowerMenu = showPowerMenu,
                        onSearchChange = onSearchChange,
                        onToggleAllApps = onToggleStartMenuAllApps,
                        onTogglePowerMenu = { showPowerMenu = !showPowerMenu },
                        onLaunchItem = onLaunchItem,
                        onEditTile = { editingTileId = it.id },
                        onPinStartMenu = onAddTileForApp,
                        onAppInfo = onAppInfo,
                        onUninstall = onUninstall,
                        onOpenJCorpSettings = {
                            onOpenWindow(BuiltInWindowType.SETTINGS)
                            onCloseStartMenu()
                        },
                        onOpenSystemSettings = {
                            onOpenSystemSettings()
                            onCloseStartMenu()
                        },
                        onSwitchToPhone = {
                            onModeChange(LauncherMode.PHONE)
                            onCloseStartMenu()
                        }
                    )
                }

                // Clock/Date quick popup
                androidx.compose.animation.AnimatedVisibility(
                    visible = showClockPopup,
                    enter = fadeIn(tween(160)) + slideInVertically(spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) { it / 3 } + scaleIn(initialScale = 0.88f, transformOrigin = TransformOrigin(1f, 1f)),
                    exit = fadeOut(tween(120)) + slideOutVertically(tween(120)) { it / 3 } + scaleOut(targetScale = 0.90f, transformOrigin = TransformOrigin(1f, 1f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp, bottom = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(230.dp)
                            .background(Color(0xF00A0A0A))
                            .border(1.dp, JCorpColors.BarBorder)
                            .padding(14.dp)
                    ) {
                        Text(currentTime, color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Light)
                        Spacer(Modifier.height(2.dp))
                        Text(currentDate, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.date_time_settings),
                            color = Color(0xFF6EA8FE),
                            fontSize = 12.sp,
                            modifier = Modifier.clickable {
                                showClockPopup = false
                                onOpenSystemSettings()
                            }
                        )
                    }
                }
            }

            // Solid Black Taskbar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(JCorpColors.TaskbarBg)
                    .padding(bottom = navBarBottom)
                    .height(taskbarHeight)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Circular "J" Start button with glowing halo & press spring
                val startBtnInteraction = remember { MutableInteractionSource() }
                val startBtnPressed by startBtnInteraction.collectIsPressedAsState()
                val startBtnHovered by startBtnInteraction.collectIsHoveredAsState()
                val startBtnScale by animateFloatAsState(
                    targetValue = when {
                        startBtnPressed -> 0.86f
                        startBtnHovered || isStartMenuOpen -> 1.08f
                        else -> 1f
                    },
                    animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
                    label = "startBtnScale"
                )
                val startBtnBg by animateColorAsState(
                    targetValue = if (isStartMenuOpen || startBtnHovered) Color(0xFF001BE0) else JCorpColors.StartButtonBg,
                    animationSpec = tween(200),
                    label = "startBtnBg"
                )
                val startBtnBorder by animateColorAsState(
                    targetValue = if (isStartMenuOpen || startBtnHovered) Color.White else JCorpColors.StartButtonRing,
                    animationSpec = tween(200),
                    label = "startBtnBorder"
                )
                val haloAlpha by animateFloatAsState(
                    targetValue = if (isStartMenuOpen || startBtnHovered) 0.45f else 0f,
                    animationSpec = tween(240),
                    label = "haloAlpha"
                )
                Box(contentAlignment = Alignment.Center) {
                    if (haloAlpha > 0f) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .graphicsLayer { alpha = haloAlpha }
                                .clip(CircleShape)
                                .background(Color(0xFF001BE0))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .graphicsLayer { scaleX = startBtnScale; scaleY = startBtnScale }
                            .clip(CircleShape)
                            .background(startBtnBg)
                            .border(1.5.dp, startBtnBorder, CircleShape)
                            .hoverable(startBtnInteraction)
                            .clickable(interactionSource = startBtnInteraction, indication = null) {
                                showClockPopup = false
                                onToggleStartMenu()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "J",
                            color = Color.White,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(24.dp)
                        .background(JCorpColors.DividerLine)
                )

                Spacer(Modifier.width(8.dp))

                // Real installed pinned & recently launched apps on taskbar
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    taskbarItems.forEach { pkg ->
                        val app = appMap[pkg]
                        if (app != null) {
                            val isRecent = pkg in recentLaunchedApps
                            val isPinned = pkg in pinnedTaskbar
                            TaskbarIconItem(
                                app = app,
                                isOpen = isRecent,
                                isActive = isRecent && !isPinned,
                                tileStyle = settings.tileStyle,
                                onClick = {
                                    showClockPopup = false
                                    onTaskbarItemClick(pkg)
                                },
                                onLongPress = { taskbarContextApp = app }
                            )
                        }
                    }
                }

                // Live Clock
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .clickable { showClockPopup = !showClockPopup }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = currentTime,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal
                    )
                }
            }
        }
    }

    val editingTile = editingTileId?.let { id -> startMenuTiles.find { it.id == id } }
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

    val ctxApp = taskbarContextApp
    if (ctxApp != null) {
        AppContextDialog(
            app = ctxApp,
            isDesktop = true,
            isPinnedTaskbar = ctxApp.packageName in pinnedTaskbar,
            onLaunch = { onTaskbarItemClick(ctxApp.packageName) },
            onPinHome = { onAddTileForApp(ctxApp.packageName) },
            onTogglePinTaskbar = { onTogglePinTaskbar(ctxApp.packageName) },
            onAppInfo = { onAppInfo(ctxApp.packageName) },
            onUninstall = { onUninstall(ctxApp.packageName) },
            onDismiss = { taskbarContextApp = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskbarIconItem(
    app: AppInfo,
    isOpen: Boolean,
    isActive: Boolean,
    tileStyle: TileStyle,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val bg = if (tileStyle == TileStyle.GLASS) Color(0xFF1E1E1E) else Color(app.accentColor ?: 0xFF00C853L)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.86f
            isHovered -> 1.12f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "taskbarIconScale"
    )
    val barWidth by animateDpAsState(
        targetValue = when {
            isActive -> 22.dp
            isOpen -> 14.dp
            isHovered -> 10.dp
            else -> 0.dp
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "taskbarBarWidth"
    )

    Box(
        modifier = Modifier
            .size(width = 36.dp, height = 42.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .hoverable(interactionSource)
            .pointerInput(app.packageName) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                            event.changes.forEach { it.consume() }
                            onLongPress()
                        }
                    }
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongPress
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .padding(bottom = 4.dp)
                .size(28.dp)
                .background(bg)
                .then(if (isActive) Modifier.border(1.dp, Color.White) else Modifier),
            contentAlignment = Alignment.Center
        ) {
            AppIconGraphic(app = app, size = 22.dp)
        }
        if (barWidth > 0.dp) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .width(barWidth)
                    .height(2.dp)
                    .background(if (isActive) Color.White else Color(0xFF00E676))
            )
        }
    }
}

@Composable
private fun StartMenuPopup(
    settings: LauncherSettings,
    tiles: List<TileConfig>,
    allApps: List<AppInfo>,
    appMap: Map<String, AppInfo>,
    showAllApps: Boolean,
    searchQuery: String,
    showPowerMenu: Boolean,
    onSearchChange: (String) -> Unit,
    onToggleAllApps: (Boolean) -> Unit,
    onTogglePowerMenu: () -> Unit,
    onLaunchItem: (String) -> Unit,
    onEditTile: (TileConfig) -> Unit,
    onPinStartMenu: (String) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    onOpenJCorpSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onSwitchToPhone: () -> Unit
) {
    Box(
        modifier = Modifier
            .width(310.dp)
            .height(360.dp)
            .background(JCorpColors.StartMenuBg)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                AnimatedContent(
                    targetState = showAllApps,
                    transitionSpec = {
                        if (targetState) {
                            (slideInHorizontally(tween(220)) { it / 3 } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(180)) { -it / 4 } + fadeOut(tween(140)))
                        } else {
                            (slideInHorizontally(tween(220)) { -it / 3 } + fadeIn(tween(180))) togetherWith
                                (slideOutHorizontally(tween(180)) { it / 4 } + fadeOut(tween(140)))
                        }
                    },
                    label = "startMenuContent"
                ) { showingApps ->
                    if (showingApps) {
                        AllAppsScreen(
                            apps = allApps,
                            searchQuery = searchQuery,
                            wallpaperAccent = settings.wallpaperAccent,
                            tileStyle = settings.tileStyle,
                            onSearchChange = onSearchChange,
                            onBack = { onToggleAllApps(false) },
                            onLaunchApp = { onLaunchItem(it.packageName) },
                            onPinHome = { onPinStartMenu(it.packageName) },
                            onAppInfo = { onAppInfo(it.packageName) },
                            onUninstall = { onUninstall(it.packageName) },
                            compact = true
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(10.dp)
                        ) {
                            TileGridLayout(
                                tiles = tiles,
                                columns = 3,
                                spacing = 8.dp,
                                appMap = appMap,
                                tileStyle = settings.tileStyle,
                                onSlotClick = { tile, _, app ->
                                    if (app != null) onLaunchItem(app.packageName)
                                    else onEditTile(tile)
                                },
                                onTileLongPress = onEditTile,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            }

            val powerArrowRotation by animateFloatAsState(
                targetValue = if (showPowerMenu) 180f else 0f,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
                label = "powerArrowRot"
            )

            // Bottom Grey Action Bar matching Mockup 3
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .background(Color(0xFF141414)),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(JCorpColors.ButtonGrey)
                        .clickable { onToggleAllApps(!showAllApps) }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircleArrowIcon(pointsRight = !showAllApps, size = 15.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(if (showAllApps) R.string.tiles else R.string.all_apps),
                        color = Color.White,
                        fontSize = 12.sp
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxHeight()
                        .background(JCorpColors.ButtonGrey)
                        .clickable(onClick = onTogglePowerMenu)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = stringResource(R.string.power_off), color = Color.White, fontSize = 12.sp)
                    Spacer(Modifier.width(5.dp))
                    UpArrowIcon(
                        size = 12.dp,
                        modifier = Modifier.graphicsLayer { rotationZ = powerArrowRotation }
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showPowerMenu,
            enter = fadeIn(tween(150)) + slideInVertically { it / 2 } + scaleIn(initialScale = 0.94f, transformOrigin = TransformOrigin(1f, 1f)),
            exit = fadeOut(tween(120)) + slideOutVertically { it / 2 } + scaleOut(targetScale = 0.94f, transformOrigin = TransformOrigin(1f, 1f)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 32.dp)
        ) {
            Column(
                modifier = Modifier
                    .width(195.dp)
                    .background(Color(0xF5121212))
                    .border(1.dp, JCorpColors.BarBorder)
            ) {
                PowerMenuItem(stringResource(R.string.jcorp_settings), onClick = onOpenJCorpSettings)
                PowerMenuItem(stringResource(R.string.android_settings), onClick = onOpenSystemSettings)
                PowerMenuItem(stringResource(R.string.phone_mode), onClick = onSwitchToPhone)
            }
        }
    }
}

@Composable
private fun PowerMenuItem(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp)
    ) {
        Text(text = label, color = Color.White, fontSize = 12.sp)
    }
}

private fun formatTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun formatDate(language: AppLanguage): String {
    val locale = if (language == AppLanguage.SYSTEM) Locale.getDefault() else Locale.forLanguageTag(language.tag)
    return SimpleDateFormat("EEEE, d MMMM yyyy", locale).format(Date())
}
