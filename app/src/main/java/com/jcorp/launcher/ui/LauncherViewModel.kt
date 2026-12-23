package com.jcorp.launcher.ui

import android.app.Application
import android.content.res.Configuration
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jcorp.launcher.R
import com.jcorp.launcher.data.AppInfo
import com.jcorp.launcher.data.AppLanguage
import com.jcorp.launcher.data.AppRepository
import com.jcorp.launcher.data.BuiltInWindowType
import com.jcorp.launcher.data.DesktopWindowState
import com.jcorp.launcher.data.LauncherMode
import com.jcorp.launcher.data.LauncherSettings
import com.jcorp.launcher.data.LauncherStore
import com.jcorp.launcher.data.METRO_TILE_PALETTE
import com.jcorp.launcher.data.TileConfig
import com.jcorp.launcher.data.TileKind
import com.jcorp.launcher.data.TileStyle
import com.jcorp.launcher.data.WallpaperAccent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale

data class LauncherUiState(
    val settings: LauncherSettings = LauncherSettings(),
    val installedApps: List<AppInfo> = emptyList(),
    val appMap: Map<String, AppInfo> = emptyMap(),
    val phoneTiles: List<TileConfig> = emptyList(),
    val startMenuTiles: List<TileConfig> = emptyList(),
    val pinnedTaskbar: List<String> = emptyList(),
    val recentLaunchedApps: List<String> = emptyList(),
    val showPhoneAllApps: Boolean = false,
    val searchQuery: String = "",
    val isStartMenuOpen: Boolean = false,
    val showStartMenuAllApps: Boolean = false,
    val desktopWindows: List<DesktopWindowState> = emptyList(),
    val activeWindowId: String? = null,
    val isLoading: Boolean = true
)

class LauncherViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val store = LauncherStore(application)
    private var zCounter = 10
    private var launchCounter = 0

    private val _uiState = MutableStateFlow(
        LauncherUiState(
            settings = store.loadSettings()
        )
    )
    val uiState: StateFlow<LauncherUiState> = _uiState.asStateFlow()

    init {
        reloadApps()
    }

    fun reloadApps(changedPackage: String? = null) {
        if (changedPackage != null) {
            repository.clearCacheForPackage(changedPackage)
        }
        viewModelScope.launch {
            val apps = repository.loadInstalledApps()
            val map = apps.associateBy { it.packageName }

            val needsMigration = store.needsRealAppsMigration()
            val loadedPhone = if (needsMigration) null else store.loadPhoneTiles()
            val loadedStart = if (needsMigration) null else store.loadStartMenuTiles()
            val loadedPinned = if (needsMigration) null else store.loadPinnedTaskbar()

            val phoneHasOnlyBuiltIn = loadedPhone != null && loadedPhone.all { tile ->
                tile.slots.all { it == null || it.startsWith("jcorp://") }
            }
            val startHasBuiltIn = loadedStart != null && loadedStart.any { tile ->
                tile.slots.any { it != null && it.startsWith("jcorp://") }
            }
            val pinnedHasBuiltIn = loadedPinned != null && loadedPinned.any { it.startsWith("jcorp://") }

            val phoneTiles = if (loadedPhone == null || phoneHasOnlyBuiltIn) {
                LauncherStore.createDefaultPhoneTiles(apps).also { store.savePhoneTiles(it) }
            } else loadedPhone

            val startTiles = if (loadedStart == null || startHasBuiltIn) {
                LauncherStore.createDefaultStartMenuTiles(apps).also { store.saveStartMenuTiles(it) }
            } else loadedStart

            val pinned = if (loadedPinned == null || pinnedHasBuiltIn) {
                LauncherStore.createDefaultPinnedTaskbar(apps).also { store.savePinnedTaskbar(it) }
            } else loadedPinned

            if (needsMigration || phoneHasOnlyBuiltIn || startHasBuiltIn || pinnedHasBuiltIn) {
                store.markLayoutMigrated()
            }

            _uiState.update {
                it.copy(
                    installedApps = apps,
                    appMap = map,
                    phoneTiles = phoneTiles,
                    startMenuTiles = startTiles,
                    pinnedTaskbar = pinned,
                    isLoading = false
                )
            }
        }
    }

    fun launchItem(packageName: String, isDesktopMode: Boolean) {
        val builtIn = BuiltInWindowType.fromId(packageName)
        if (builtIn != null) {
            openBuiltInWindow(builtIn)
            closeStartMenu()
            return
        }
        val launched = repository.launchApp(
            packageName = packageName,
            useFreeform = isDesktopMode && _uiState.value.settings.freeformLaunch,
            windowIndex = launchCounter++
        )
        if (launched) {
            if (isDesktopMode) {
                _uiState.update { state ->
                    val updatedRecent = (state.recentLaunchedApps + packageName)
                        .distinct()
                        .takeLast(8)
                    state.copy(recentLaunchedApps = updatedRecent)
                }
            }
            closeStartMenu()
        }
    }

    fun openBuiltInWindow(type: BuiltInWindowType) {
        _uiState.update { state ->
            val existing = state.desktopWindows.firstOrNull { it.type == type }
            if (existing != null) {
                zCounter++
                val updated = state.desktopWindows.map { win ->
                    if (win.id == existing.id) {
                        win.copy(isMinimized = false, zOrder = zCounter)
                    } else win
                }
                state.copy(
                    desktopWindows = updated,
                    activeWindowId = existing.id,
                    isStartMenuOpen = false,
                    showStartMenuAllApps = false
                )
            } else {
                zCounter++
                val offset = (state.desktopWindows.size % 5) * 32f
                val defaultSize = when (type) {
                    BuiltInWindowType.CALCULATOR -> 310f to 410f
                    BuiltInWindowType.NOTES -> 360f to 290f
                    BuiltInWindowType.EXPLORER -> 520f to 360f
                    BuiltInWindowType.SETTINGS -> 500f to 460f
                    BuiltInWindowType.HUB -> 470f to 320f
                }
                val newWin = DesktopWindowState(
                    type = type,
                    xDp = 140f + offset,
                    yDp = 36f + offset,
                    widthDp = defaultSize.first,
                    heightDp = defaultSize.second,
                    zOrder = zCounter
                )
                state.copy(
                    desktopWindows = state.desktopWindows + newWin,
                    activeWindowId = newWin.id,
                    isStartMenuOpen = false,
                    showStartMenuAllApps = false
                )
            }
        }
    }

    fun focusWindow(id: String) {
        zCounter++
        _uiState.update { state ->
            state.copy(
                desktopWindows = state.desktopWindows.map { win ->
                    if (win.id == id) win.copy(isMinimized = false, zOrder = zCounter) else win
                },
                activeWindowId = id,
                isStartMenuOpen = false,
                showStartMenuAllApps = false
            )
        }
    }

    fun moveWindow(id: String, dxDp: Float, dyDp: Float) {
        _uiState.update { state ->
            state.copy(
                desktopWindows = state.desktopWindows.map { win ->
                    if (win.id == id && !win.isMaximized) {
                        win.copy(
                            xDp = (win.xDp + dxDp).coerceAtLeast(-win.widthDp + 120f),
                            yDp = (win.yDp + dyDp).coerceAtLeast(0f)
                        )
                    } else win
                }
            )
        }
    }

    fun resizeWindow(id: String, dwDp: Float, dhDp: Float) {
        _uiState.update { state ->
            state.copy(
                desktopWindows = state.desktopWindows.map { win ->
                    if (win.id == id && !win.isMaximized) {
                        win.copy(
                            widthDp = (win.widthDp + dwDp).coerceIn(240f, 1400f),
                            heightDp = (win.heightDp + dhDp).coerceIn(180f, 900f)
                        )
                    } else win
                }
            )
        }
    }

    fun minimizeWindow(id: String) {
        _uiState.update { state ->
            val updated = state.desktopWindows.map { win ->
                if (win.id == id) win.copy(isMinimized = true) else win
            }
            val nextActive = updated
                .filter { !it.isMinimized }
                .maxByOrNull { it.zOrder }?.id
            state.copy(desktopWindows = updated, activeWindowId = nextActive)
        }
    }

    fun toggleMaximizeWindow(id: String) {
        zCounter++
        _uiState.update { state ->
            state.copy(
                desktopWindows = state.desktopWindows.map { win ->
                    if (win.id == id) {
                        win.copy(isMaximized = !win.isMaximized, isMinimized = false, zOrder = zCounter)
                    } else win
                },
                activeWindowId = id
            )
        }
    }

    fun closeWindow(id: String) {
        _uiState.update { state ->
            val updated = state.desktopWindows.filterNot { it.id == id }
            val nextActive = updated
                .filter { !it.isMinimized }
                .maxByOrNull { it.zOrder }?.id
            state.copy(desktopWindows = updated, activeWindowId = nextActive)
        }
    }

    fun cycleActiveWindow() {
        val windows = _uiState.value.desktopWindows
        if (windows.isEmpty()) return
        val currentIdx = windows.indexOfFirst { it.id == _uiState.value.activeWindowId }
        val next = windows[(currentIdx + 1) % windows.size]
        focusWindow(next.id)
    }

    fun onTaskbarItemClick(packageName: String, isDesktopMode: Boolean) {
        val builtIn = BuiltInWindowType.fromId(packageName)
        if (builtIn != null) {
            val existing = _uiState.value.desktopWindows.firstOrNull { it.type == builtIn }
            if (existing == null) {
                openBuiltInWindow(builtIn)
            } else if (_uiState.value.activeWindowId == existing.id && !existing.isMinimized) {
                minimizeWindow(existing.id)
            } else {
                focusWindow(existing.id)
            }
        } else {
            launchItem(packageName, isDesktopMode)
        }
    }

    fun openPhoneAllApps() {
        _uiState.update { it.copy(showPhoneAllApps = true, searchQuery = "") }
    }

    fun closePhoneAllApps() {
        _uiState.update { it.copy(showPhoneAllApps = false, searchQuery = "") }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleStartMenu() {
        _uiState.update {
            val next = !it.isStartMenuOpen
            it.copy(
                isStartMenuOpen = next,
                showStartMenuAllApps = false,
                searchQuery = ""
            )
        }
    }

    fun closeStartMenu() {
        _uiState.update {
            it.copy(isStartMenuOpen = false, showStartMenuAllApps = false, searchQuery = "")
        }
    }

    fun toggleStartMenuAllApps(show: Boolean) {
        _uiState.update { it.copy(showStartMenuAllApps = show, searchQuery = "") }
    }

    // --- Tile Management ---

    fun updateTile(isDesktop: Boolean, updated: TileConfig) {
        _uiState.update { state ->
            if (isDesktop) {
                val list = state.startMenuTiles.map { if (it.id == updated.id) updated else it }
                store.saveStartMenuTiles(list)
                state.copy(startMenuTiles = list)
            } else {
                val list = state.phoneTiles.map { if (it.id == updated.id) updated else it }
                store.savePhoneTiles(list)
                state.copy(phoneTiles = list)
            }
        }
    }

    fun moveTile(isDesktop: Boolean, tileId: String, delta: Int) {
        _uiState.update { state ->
            val current = if (isDesktop) state.startMenuTiles else state.phoneTiles
            val idx = current.indexOfFirst { it.id == tileId }
            if (idx == -1) return@update state
            val target = (idx + delta).coerceIn(0, current.lastIndex)
            if (target == idx) return@update state
            val mutable = current.toMutableList()
            val item = mutable.removeAt(idx)
            mutable.add(target, item)
            if (isDesktop) {
                store.saveStartMenuTiles(mutable)
                state.copy(startMenuTiles = mutable)
            } else {
                store.savePhoneTiles(mutable)
                state.copy(phoneTiles = mutable)
            }
        }
    }

    fun deleteTile(isDesktop: Boolean, tileId: String) {
        _uiState.update { state ->
            if (isDesktop) {
                val list = state.startMenuTiles.filterNot { it.id == tileId }
                store.saveStartMenuTiles(list)
                state.copy(startMenuTiles = list)
            } else {
                val list = state.phoneTiles.filterNot { it.id == tileId }
                store.savePhoneTiles(list)
                state.copy(phoneTiles = list)
            }
        }
    }

    fun addTileForApp(isDesktop: Boolean, packageName: String) {
        val app = _uiState.value.appMap[packageName]
        val newTile = TileConfig(
            kind = TileKind.SQUARE_1X1,
            slots = listOf(packageName),
            colorArgb = app?.accentColor ?: METRO_TILE_PALETTE.random()
        )
        _uiState.update { state ->
            if (isDesktop) {
                val list = state.startMenuTiles + newTile
                store.saveStartMenuTiles(list)
                state.copy(startMenuTiles = list)
            } else {
                val list = state.phoneTiles + newTile
                store.savePhoneTiles(list)
                state.copy(phoneTiles = list)
            }
        }
        val res = if (isDesktop) R.string.toast_added_start else R.string.toast_added_home
        Toast.makeText(getApplication(), localizedString(res), Toast.LENGTH_SHORT).show()
    }

    fun togglePinTaskbar(packageName: String) {
        _uiState.update { state ->
            val updated = if (packageName in state.pinnedTaskbar) {
                state.pinnedTaskbar.filterNot { it == packageName }
            } else {
                state.pinnedTaskbar + packageName
            }
            val updatedRecent = if (packageName in state.pinnedTaskbar) {
                state.recentLaunchedApps.filterNot { it == packageName }
            } else {
                state.recentLaunchedApps
            }
            store.savePinnedTaskbar(updated)
            state.copy(pinnedTaskbar = updated, recentLaunchedApps = updatedRecent)
        }
    }

    // --- Settings ---

    fun updateUsername(name: String) = updateSettings { it.copy(username = name.ifBlank { "User" }) }
    fun updateMode(mode: LauncherMode) = updateSettings { it.copy(mode = mode) }
    fun updateLanguage(language: AppLanguage) = updateSettings { it.copy(language = language) }
    fun updateWallpaperAccent(accent: WallpaperAccent) = updateSettings { it.copy(wallpaperAccent = accent) }
    fun updateTileStyle(style: TileStyle) = updateSettings { it.copy(tileStyle = style) }
    fun updateFreeformLaunch(enabled: Boolean) = updateSettings { it.copy(freeformLaunch = enabled) }
    fun updateNotes(text: String) = updateSettings { it.copy(notesText = text) }

    fun resetLayouts() {
        store.resetLayouts()
        val apps = _uiState.value.installedApps
        val phoneTiles = LauncherStore.createDefaultPhoneTiles(apps)
        val startTiles = LauncherStore.createDefaultStartMenuTiles(apps)
        val pinned = LauncherStore.createDefaultPinnedTaskbar(apps)
        store.savePhoneTiles(phoneTiles)
        store.saveStartMenuTiles(startTiles)
        store.savePinnedTaskbar(pinned)
        _uiState.update {
            it.copy(
                phoneTiles = phoneTiles,
                startMenuTiles = startTiles,
                pinnedTaskbar = pinned,
                recentLaunchedApps = emptyList()
            )
        }
        Toast.makeText(getApplication(), localizedString(R.string.toast_layout_reset), Toast.LENGTH_SHORT).show()
    }

    fun openAppInfo(pkg: String) = repository.openAppInfo(pkg)
    fun requestUninstall(pkg: String) = repository.requestUninstall(pkg)
    fun openSystemSettings() = repository.openSystemSettings()
    fun openDefaultLauncherChooser() = repository.openDefaultLauncherChooser()

    private fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        _uiState.update { state ->
            val updated = transform(state.settings)
            store.saveSettings(updated)
            state.copy(settings = updated)
        }
    }

    private fun localizedString(resId: Int): String {
        val app = getApplication<Application>()
        val lang = _uiState.value.settings.language
        if (lang == AppLanguage.SYSTEM) return app.getString(resId)
        val config = Configuration(app.resources.configuration)
        config.setLocale(Locale.forLanguageTag(lang.tag))
        return app.createConfigurationContext(config).getString(resId)
    }
}
