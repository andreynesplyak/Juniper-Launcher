package com.jcorp.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import com.jcorp.launcher.data.AppInfo
import com.jcorp.launcher.data.AppLanguage
import com.jcorp.launcher.data.BuiltInWindowType
import com.jcorp.launcher.data.FormFactor
import com.jcorp.launcher.data.LauncherMode
import com.jcorp.launcher.data.LauncherSettings
import com.jcorp.launcher.data.LauncherStore
import com.jcorp.launcher.ui.LauncherViewModel
import com.jcorp.launcher.ui.car.CarHomeScreen
import com.jcorp.launcher.ui.desktop.BuiltInWindowContent
import com.jcorp.launcher.ui.desktop.DesktopScreen
import com.jcorp.launcher.ui.phone.AllAppsScreen
import com.jcorp.launcher.ui.phone.PhoneBuiltInModal
import com.jcorp.launcher.ui.phone.PhoneHomeScreen
import com.jcorp.launcher.ui.theme.JCorpLauncherTheme
import com.jcorp.launcher.ui.tv.TvHomeScreen
import com.jcorp.launcher.ui.wear.WearHomeScreen
import com.jcorp.launcher.ui.xr.XrHomeScreen
import java.util.Locale

/**
 * Main entry point for the JCorp Launcher activity.
 * Manages runtime mode switching (Desktop vs. Phone), package installation broadcasts,
 * custom key shortcuts (Meta key, Alt+Tab, etc.), and runtime language localization.
 */
class MainActivity : ComponentActivity() {

    private val viewModel: LauncherViewModel by viewModels()

    // BroadcastReceiver to listen for application installation, removal, and package updates
    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val pkg = intent?.data?.schemeSpecificPart
            viewModel.reloadApps(changedPackage = pkg)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Enable edge-to-edge layout with transparent status and navigation bars
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
        }

        // Register package receiver to dynamically refresh app list on package changes
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(packageReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(packageReceiver, filter)
        }

        setContent {
            val state by viewModel.uiState.collectAsState()
            val baseContext = LocalContext.current
            val baseConfig = LocalConfiguration.current

            // Dynamically create context configuration when app language is overridden in settings
            val localizedPair = remember(state.settings.language, baseConfig) {
                val lang = state.settings.language
                if (lang == AppLanguage.SYSTEM) {
                    baseContext to baseConfig
                } else {
                    val newConfig = Configuration(baseConfig).apply {
                        setLocale(Locale.forLanguageTag(lang.tag))
                    }
                    baseContext.createConfigurationContext(newConfig) to newConfig
                }
            }

            CompositionLocalProvider(
                LocalContext provides localizedPair.first,
                LocalConfiguration provides localizedPair.second
            ) {
                JCorpLauncherTheme {
                    val config = localizedPair.second
                    val effectiveMode = remember(state.settings.mode, config, baseContext) {
                        FormFactor.resolveEffectiveMode(baseContext, config, state.settings.mode)
                    }

                    var activeBuiltInModal by remember { mutableStateOf<BuiltInWindowType?>(null) }

                    // Intercept system Back button to handle UI navigation hierarchy
                    BackHandler(
                        enabled = activeBuiltInModal != null || state.showPhoneAllApps || state.isStartMenuOpen
                    ) {
                        when {
                            activeBuiltInModal != null -> activeBuiltInModal = null
                            state.showStartMenuAllApps -> viewModel.toggleStartMenuAllApps(false)
                            state.isStartMenuOpen -> viewModel.closeStartMenu()
                            state.showPhoneAllApps -> viewModel.closePhoneAllApps()
                        }
                    }

                    // Shared helper for displaying built-in tools/settings modal on Phone/Wear/TV/Car
                    val modalOverlay: @Composable (BuiltInWindowType, Boolean) -> Unit = { modalType, isDesktopLike ->
                        PhoneBuiltInModal(
                            type = modalType,
                            onClose = { activeBuiltInModal = null }
                        ) {
                            BuiltInWindowContent(
                                type = modalType,
                                settings = state.settings,
                                allApps = state.installedApps,
                                onOpenWindow = { activeBuiltInModal = it },
                                onLaunchApp = { app ->
                                    val builtIn = app.builtInType
                                    if (builtIn != null) activeBuiltInModal = builtIn
                                    else viewModel.launchItem(app.packageName, isDesktopMode = isDesktopLike)
                                },
                                onNotesChange = viewModel::updateNotes,
                                onUsernameChange = viewModel::updateUsername,
                                onModeChange = { newMode ->
                                    viewModel.updateMode(newMode)
                                    activeBuiltInModal = null
                                },
                                onLanguageChange = viewModel::updateLanguage,
                                onWallpaperAccentChange = viewModel::updateWallpaperAccent,
                                onTileStyleChange = viewModel::updateTileStyle,
                                onFreeformChange = viewModel::updateFreeformLaunch,
                                onResetLayouts = viewModel::resetLayouts,
                                onOpenSystemSettings = viewModel::openSystemSettings,
                                onSetDefaultLauncher = viewModel::openDefaultLauncherChooser
                            )
                        }
                    }

                    // Animate smooth depth zoom transition when switching between form-factor modes
                    AnimatedContent(
                        targetState = effectiveMode,
                        transitionSpec = {
                            (fadeIn(tween(300)) + scaleIn(initialScale = 0.92f, transformOrigin = TransformOrigin(0.5f, 0.5f))) togetherWith
                                (fadeOut(tween(220)) + scaleOut(targetScale = 1.04f, transformOrigin = TransformOrigin(0.5f, 0.5f)))
                        },
                        label = "modeTransition"
                    ) { mode ->
                        when (mode) {
                            LauncherMode.DESKTOP -> {
                                DesktopScreen(
                                    settings = state.settings,
                                    allApps = state.installedApps,
                                    appMap = state.appMap,
                                    startMenuTiles = state.startMenuTiles,
                                    pinnedTaskbar = state.pinnedTaskbar,
                                    recentLaunchedApps = state.recentLaunchedApps,
                                    isStartMenuOpen = state.isStartMenuOpen,
                                    showStartMenuAllApps = state.showStartMenuAllApps,
                                    searchQuery = state.searchQuery,
                                    windows = state.desktopWindows,
                                    activeWindowId = state.activeWindowId,
                                    onToggleStartMenu = viewModel::toggleStartMenu,
                                    onCloseStartMenu = viewModel::closeStartMenu,
                                    onToggleStartMenuAllApps = viewModel::toggleStartMenuAllApps,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onLaunchItem = { pkg -> viewModel.launchItem(pkg, isDesktopMode = true) },
                                    onTaskbarItemClick = { pkg -> viewModel.onTaskbarItemClick(pkg, isDesktopMode = true) },
                                    onOpenWindow = viewModel::openBuiltInWindow,
                                    onFocusWindow = viewModel::focusWindow,
                                    onMoveWindow = viewModel::moveWindow,
                                    onResizeWindow = viewModel::resizeWindow,
                                    onMinimizeWindow = viewModel::minimizeWindow,
                                    onToggleMaximizeWindow = viewModel::toggleMaximizeWindow,
                                    onCloseWindow = viewModel::closeWindow,
                                    onUpdateTile = { tile -> viewModel.updateTile(isDesktop = true, updated = tile) },
                                    onMoveTile = { id, delta -> viewModel.moveTile(isDesktop = true, tileId = id, delta = delta) },
                                    onDeleteTile = { id -> viewModel.deleteTile(isDesktop = true, tileId = id) },
                                    onAddTileForApp = { pkg -> viewModel.addTileForApp(isDesktop = true, packageName = pkg) },
                                    onTogglePinTaskbar = viewModel::togglePinTaskbar,
                                    onAppInfo = viewModel::openAppInfo,
                                    onUninstall = viewModel::requestUninstall,
                                    onNotesChange = viewModel::updateNotes,
                                    onUsernameChange = viewModel::updateUsername,
                                    onModeChange = viewModel::updateMode,
                                    onLanguageChange = viewModel::updateLanguage,
                                    onWallpaperAccentChange = viewModel::updateWallpaperAccent,
                                    onTileStyleChange = viewModel::updateTileStyle,
                                    onFreeformChange = viewModel::updateFreeformLaunch,
                                    onResetLayouts = viewModel::resetLayouts,
                                    onOpenSystemSettings = viewModel::openSystemSettings,
                                    onSetDefaultLauncher = viewModel::openDefaultLauncherChooser,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            LauncherMode.WEAR -> {
                                val modal = activeBuiltInModal
                                if (modal != null) {
                                    modalOverlay(modal, false)
                                } else {
                                    WearHomeScreen(
                                        settings = state.settings,
                                        allApps = state.installedApps,
                                        pinnedPackages = state.pinnedTaskbar,
                                        onLaunchApp = { pkg -> viewModel.launchItem(pkg, isDesktopMode = false) },
                                        onTogglePin = viewModel::togglePinTaskbar,
                                        onOpenBuiltIn = { activeBuiltInModal = it },
                                        onAppInfo = viewModel::openAppInfo,
                                        onUninstall = viewModel::requestUninstall,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            LauncherMode.TV -> {
                                val modal = activeBuiltInModal
                                if (modal != null) {
                                    modalOverlay(modal, false)
                                } else {
                                    TvHomeScreen(
                                        settings = state.settings,
                                        allApps = state.installedApps,
                                        pinnedPackages = state.pinnedTaskbar,
                                        searchQuery = state.searchQuery,
                                        onSearchChange = viewModel::updateSearchQuery,
                                        onLaunchApp = { pkg -> viewModel.launchItem(pkg, isDesktopMode = false) },
                                        onTogglePin = viewModel::togglePinTaskbar,
                                        onOpenBuiltIn = { activeBuiltInModal = it },
                                        onAppInfo = viewModel::openAppInfo,
                                        onUninstall = viewModel::requestUninstall,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            LauncherMode.CAR -> {
                                val modal = activeBuiltInModal
                                if (modal != null) {
                                    modalOverlay(modal, false)
                                } else {
                                    CarHomeScreen(
                                        settings = state.settings,
                                        allApps = state.installedApps,
                                        pinnedPackages = state.pinnedTaskbar,
                                        onLaunchApp = { pkg -> viewModel.launchItem(pkg, isDesktopMode = false) },
                                        onTogglePin = viewModel::togglePinTaskbar,
                                        onOpenBuiltIn = { activeBuiltInModal = it },
                                        onAppInfo = viewModel::openAppInfo,
                                        onUninstall = viewModel::requestUninstall,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }

                            LauncherMode.XR -> {
                                XrHomeScreen(
                                    settings = state.settings,
                                    allApps = state.installedApps,
                                    appMap = state.appMap,
                                    tiles = state.startMenuTiles,
                                    pinnedDock = state.pinnedTaskbar,
                                    recentApps = state.recentLaunchedApps,
                                    searchQuery = state.searchQuery,
                                    onSearchChange = viewModel::updateSearchQuery,
                                    onLaunchItem = { pkg -> viewModel.launchItem(pkg, isDesktopMode = true) },
                                    onUpdateTile = { tile -> viewModel.updateTile(isDesktop = true, updated = tile) },
                                    onMoveTile = { id, delta -> viewModel.moveTile(isDesktop = true, tileId = id, delta = delta) },
                                    onDeleteTile = { id -> viewModel.deleteTile(isDesktop = true, tileId = id) },
                                    onAddTileForApp = { pkg -> viewModel.addTileForApp(isDesktop = true, packageName = pkg) },
                                    onTogglePinDock = viewModel::togglePinTaskbar,
                                    onAppInfo = viewModel::openAppInfo,
                                    onUninstall = viewModel::requestUninstall,
                                    onNotesChange = viewModel::updateNotes,
                                    onUsernameChange = viewModel::updateUsername,
                                    onModeChange = viewModel::updateMode,
                                    onLanguageChange = viewModel::updateLanguage,
                                    onWallpaperAccentChange = viewModel::updateWallpaperAccent,
                                    onTileStyleChange = viewModel::updateTileStyle,
                                    onFreeformChange = viewModel::updateFreeformLaunch,
                                    onResetLayouts = viewModel::resetLayouts,
                                    onOpenSystemSettings = viewModel::openSystemSettings,
                                    onSetDefaultLauncher = viewModel::openDefaultLauncherChooser,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            LauncherMode.PHONE, LauncherMode.AUTO -> {
                                // Render Phone Metro grid / drawer / modal views
                                val phoneScreen = when {
                                    activeBuiltInModal != null -> 2
                                    state.showPhoneAllApps -> 1
                                    else -> 0
                                }
                                AnimatedContent(
                                    targetState = phoneScreen,
                                    transitionSpec = {
                                        if (targetState > initialState) {
                                            (slideInVertically(spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) { it / 6 } +
                                                scaleIn(initialScale = 0.92f) + fadeIn(tween(220))) togetherWith
                                                (scaleOut(targetScale = 1.04f) + fadeOut(tween(180)))
                                        } else {
                                            (scaleIn(initialScale = 1.04f) + fadeIn(tween(200))) togetherWith
                                                (slideOutVertically(spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)) { it / 6 } +
                                                    scaleOut(targetScale = 0.92f) + fadeOut(tween(180)))
                                        }
                                    },
                                    label = "phoneScreenTransition"
                                ) { screen ->
                                    when (screen) {
                                        2 -> modalOverlay(activeBuiltInModal ?: BuiltInWindowType.SETTINGS, false)
                                        1 -> {
                                            AllAppsScreen(
                                                apps = state.installedApps,
                                                searchQuery = state.searchQuery,
                                                wallpaperAccent = state.settings.wallpaperAccent,
                                                tileStyle = state.settings.tileStyle,
                                                onSearchChange = viewModel::updateSearchQuery,
                                                onBack = viewModel::closePhoneAllApps,
                                                onLaunchApp = { app -> viewModel.launchItem(app.packageName, isDesktopMode = false) },
                                                onPinHome = { app -> viewModel.addTileForApp(isDesktop = false, packageName = app.packageName) },
                                                onAppInfo = { app -> viewModel.openAppInfo(app.packageName) },
                                                onUninstall = { app -> viewModel.requestUninstall(app.packageName) },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        else -> {
                                            PhoneHomeScreen(
                                                settings = state.settings,
                                                tiles = state.phoneTiles,
                                                allApps = state.installedApps,
                                                appMap = state.appMap,
                                                onAllAppsClick = viewModel::openPhoneAllApps,
                                                onLaunchItem = { pkg ->
                                                    val builtIn = BuiltInWindowType.fromId(pkg)
                                                    if (builtIn != null) activeBuiltInModal = builtIn
                                                    else viewModel.launchItem(pkg, isDesktopMode = false)
                                                },
                                                onOpenSettings = { activeBuiltInModal = BuiltInWindowType.SETTINGS },
                                                onUsernameSave = viewModel::updateUsername,
                                                onUpdateTile = { tile -> viewModel.updateTile(isDesktop = false, updated = tile) },
                                                onMoveTile = { id, delta -> viewModel.moveTile(isDesktop = false, tileId = id, delta = delta) },
                                                onDeleteTile = { id -> viewModel.deleteTile(isDesktop = false, tileId = id) },
                                                onAddTileForApp = { pkg -> viewModel.addTileForApp(isDesktop = false, packageName = pkg) },
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Handle physical keyboard shortcuts (Super/Meta key, Alt+Tab, Escape, Ctrl+Space)
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        val state = viewModel.uiState.value
        val isCtrl = event?.isCtrlPressed == true
        val isAlt = event?.isAltPressed == true

        when {
            // Meta key, Ctrl+Space, or Alt+F1 opens/closes the Start Menu
            keyCode == KeyEvent.KEYCODE_META_LEFT ||
                keyCode == KeyEvent.KEYCODE_META_RIGHT ||
                (isCtrl && keyCode == KeyEvent.KEYCODE_SPACE) ||
                (isAlt && keyCode == KeyEvent.KEYCODE_F1) -> {
                viewModel.toggleStartMenu()
                return true
            }
            // Escape key closes the Start Menu or its sub-views
            keyCode == KeyEvent.KEYCODE_ESCAPE && state.isStartMenuOpen -> {
                if (state.showStartMenuAllApps) viewModel.toggleStartMenuAllApps(false)
                else viewModel.closeStartMenu()
                return true
            }
            // Alt+Tab or Ctrl+Tab cycles through open desktop windows
            (isAlt || isCtrl) && keyCode == KeyEvent.KEYCODE_TAB -> {
                viewModel.cycleActiveWindow()
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onDestroy() {
        // Unregister package broadcast receiver to prevent context leaks
        runCatching { unregisterReceiver(packageReceiver) }
        super.onDestroy()
    }
}

// Sample preview app data used for Compose Previews
private val SAMPLE_PREVIEW_APPS = listOf(
    AppInfo("com.android.chrome", "Chrome", accentColor = 0xFF1E88E5L),
    AppInfo("com.android.settings", "Settings", accentColor = 0xFF0097A7L),
    AppInfo("com.google.android.documentsui", "Files", accentColor = 0xFF00C853L),
    AppInfo("com.android.camera2", "Camera", accentColor = 0xFF2E7D32L),
    AppInfo("com.android.gallery3d", "Gallery", accentColor = 0xFF64DD17L),
    AppInfo("com.android.calculator2", "Calculator", accentColor = 0xFF00897BL)
)

// Compose UI Previews
@Preview(name = "Phone Home", device = Devices.PHONE, showSystemUi = true)
@Composable
fun PhoneHomePreview() {
    JCorpLauncherTheme {
        val tiles = LauncherStore.createDefaultPhoneTiles(SAMPLE_PREVIEW_APPS)
        PhoneHomeScreen(
            settings = LauncherSettings(username = "Andrew"),
            tiles = tiles,
            allApps = SAMPLE_PREVIEW_APPS,
            appMap = SAMPLE_PREVIEW_APPS.associateBy { it.packageName },
            onAllAppsClick = {},
            onLaunchItem = {},
            onOpenSettings = {},
            onUsernameSave = {},
            onUpdateTile = {},
            onMoveTile = { _, _ -> },
            onDeleteTile = {},
            onAddTileForApp = {}
        )
    }
}

@Preview(name = "Phone All Apps", device = Devices.PHONE, showSystemUi = true)
@Composable
fun PhoneAllAppsPreview() {
    JCorpLauncherTheme {
        AllAppsScreen(
            apps = SAMPLE_PREVIEW_APPS,
            searchQuery = "",
            wallpaperAccent = LauncherSettings().wallpaperAccent,
            tileStyle = LauncherSettings().tileStyle,
            onSearchChange = {},
            onBack = {},
            onLaunchApp = {},
            onPinHome = {},
            onAppInfo = {},
            onUninstall = {}
        )
    }
}

@Preview(name = "Desktop x86", device = "spec:width=1280dp,height=800dp,dpi=160")
@Composable
fun DesktopX86Preview() {
    JCorpLauncherTheme {
        val startTiles = LauncherStore.createDefaultStartMenuTiles(SAMPLE_PREVIEW_APPS)
        DesktopScreen(
            settings = LauncherSettings(username = "Andrew"),
            allApps = SAMPLE_PREVIEW_APPS,
            appMap = SAMPLE_PREVIEW_APPS.associateBy { it.packageName },
            startMenuTiles = startTiles,
            pinnedTaskbar = LauncherStore.createDefaultPinnedTaskbar(SAMPLE_PREVIEW_APPS),
            recentLaunchedApps = listOf(SAMPLE_PREVIEW_APPS.first().packageName),
            isStartMenuOpen = true,
            showStartMenuAllApps = false,
            searchQuery = "",
            windows = emptyList(),
            activeWindowId = null,
            onToggleStartMenu = {},
            onCloseStartMenu = {},
            onToggleStartMenuAllApps = {},
            onSearchChange = {},
            onLaunchItem = {},
            onTaskbarItemClick = {},
            onOpenWindow = {},
            onFocusWindow = {},
            onMoveWindow = { _, _, _ -> },
            onResizeWindow = { _, _, _ -> },
            onMinimizeWindow = {},
            onToggleMaximizeWindow = {},
            onCloseWindow = {},
            onUpdateTile = {},
            onMoveTile = { _, _ -> },
            onDeleteTile = {},
            onAddTileForApp = {},
            onTogglePinTaskbar = {},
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
