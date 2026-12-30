package com.jcorp.launcher.ui.car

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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.jcorp.launcher.data.FormFactor
import com.jcorp.launcher.data.LauncherSettings
import com.jcorp.launcher.data.TileStyle
import com.jcorp.launcher.ui.components.AppContextDialog
import com.jcorp.launcher.ui.components.AppIconGraphic
import com.jcorp.launcher.ui.components.CircleArrowIcon
import com.jcorp.launcher.ui.components.JCorpBackground
import com.jcorp.launcher.ui.theme.JCorpColors
import com.jcorp.launcher.ui.theme.JCorpLauncherTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Android Auto / Android Automotive OS mode:
 * - High-contrast, low-distraction Metro layout with large touch targets (>= 72dp)
 * - Adapts dock placement (left side rail on wide head units, bottom bar on portrait displays)
 * - Rotary controller & touch focus rings
 * - Respects display cutout & uncontrollable system bar insets
 * - Shows explicit back affordance when sub-view is open or when AAOS display compatibility
 *   does not supply one.
 */
@Composable
fun CarHomeScreen(
    settings: LauncherSettings,
    allApps: List<AppInfo>,
    pinnedPackages: List<String>,
    onLaunchApp: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onOpenBuiltIn: (BuiltInWindowType) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val hasDisplayCompat = remember(context) { FormFactor.hasCarDisplayCompatibility(context) }

    var activeTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Home, 1 = All Apps
    var contextApp by remember { mutableStateOf<AppInfo?>(null) }

    var currentTime by remember { mutableStateOf(formatCarTime()) }
    var currentDate by remember(settings.language) { mutableStateOf(formatCarDate(settings.language)) }
    LaunchedEffect(settings.language) {
        while (true) {
            currentTime = formatCarTime()
            currentDate = formatCarDate(settings.language)
            delay(15_000L)
        }
    }

    val statusPad = WindowInsets.statusBars.asPaddingValues()
    val navPad = WindowInsets.navigationBars.asPaddingValues()
    val cutoutPad = WindowInsets.displayCutout.asPaddingValues()
    val topInset = maxOf(statusPad.calculateTopPadding(), cutoutPad.calculateTopPadding())
    val bottomInset = maxOf(navPad.calculateBottomPadding(), cutoutPad.calculateBottomPadding())

    val quickApps = remember(allApps, pinnedPackages) {
        val pinnedSet = pinnedPackages.toSet()
        val pinned = allApps.filter { it.packageName in pinnedSet }
        if (pinned.isNotEmpty()) pinned else allApps.take(8)
    }

    Box(modifier = modifier.fillMaxSize()) {
        JCorpBackground(accent = settings.wallpaperAccent, dimmed = true, isDesktop = true)

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = topInset, bottom = bottomInset)
        ) {
            val useSideRail = maxWidth >= 640.dp

            if (useSideRail) {
                Row(modifier = Modifier.fillMaxSize()) {
                    CarSideRail(
                        currentTime = currentTime,
                        currentDate = currentDate,
                        activeTab = activeTab,
                        accent = settings.wallpaperAccent.primary,
                        showBack = activeTab != 0 && !hasDisplayCompat,
                        onBack = { activeTab = 0 },
                        onSelectTab = { activeTab = it },
                        onOpenSettings = { onOpenBuiltIn(BuiltInWindowType.SETTINGS) }
                    )
                    CarMainArea(
                        settings = settings,
                        activeTab = activeTab,
                        quickApps = quickApps,
                        allApps = allApps,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = { contextApp = it },
                        onOpenAllApps = { activeTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxSize()) {
                    CarMainArea(
                        settings = settings,
                        activeTab = activeTab,
                        quickApps = quickApps,
                        allApps = allApps,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = { contextApp = it },
                        onOpenAllApps = { activeTab = 1 },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                    CarBottomDock(
                        currentTime = currentTime,
                        activeTab = activeTab,
                        accent = settings.wallpaperAccent.primary,
                        showBack = activeTab != 0 && !hasDisplayCompat,
                        onBack = { activeTab = 0 },
                        onSelectTab = { activeTab = it },
                        onOpenSettings = { onOpenBuiltIn(BuiltInWindowType.SETTINGS) }
                    )
                }
            }
        }
    }

    val selected = contextApp
    if (selected != null) {
        AppContextDialog(
            app = selected,
            isDesktop = true,
            isPinnedTaskbar = selected.packageName in pinnedPackages,
            onLaunch = { onLaunchApp(selected.packageName) },
            onPinHome = { onTogglePin(selected.packageName) },
            onTogglePinTaskbar = { onTogglePin(selected.packageName) },
            onAppInfo = { onAppInfo(selected.packageName) },
            onUninstall = { onUninstall(selected.packageName) },
            onDismiss = { contextApp = null }
        )
    }
}

@Composable
private fun CarSideRail(
    currentTime: String,
    currentDate: String,
    activeTab: Int,
    accent: Color,
    showBack: Boolean,
    onBack: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onOpenSettings: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(126.dp)
            .fillMaxHeight()
            .background(Color(0xEE080808))
            .border(width = 1.dp, color = Color(0xFF2E2E2E))
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = currentTime,
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = currentDate,
                color = Color.White.copy(alpha = 0.68f),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(16.dp))

            if (showBack) {
                CarDockButton(
                    label = stringResource(R.string.car_back),
                    selected = false,
                    accent = accent,
                    onClick = onBack,
                    modifier = Modifier.fillMaxWidth(),
                    leadingIcon = { CircleArrowIcon(pointsRight = false, size = 18.dp) }
                )
                Spacer(Modifier.height(8.dp))
            }

            CarDockButton(
                label = stringResource(R.string.tv_tab_home),
                selected = activeTab == 0,
                accent = accent,
                onClick = { onSelectTab(0) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            CarDockButton(
                label = stringResource(R.string.builtin_explorer_short),
                selected = activeTab == 1,
                accent = accent,
                onClick = { onSelectTab(1) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        CarDockButton(
            label = stringResource(R.string.builtin_settings_short),
            selected = false,
            accent = accent,
            onClick = onOpenSettings,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CarBottomDock(
    currentTime: String,
    activeTab: Int,
    accent: Color,
    showBack: Boolean,
    onBack: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onOpenSettings: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .background(Color(0xEE080808))
            .border(width = 1.dp, color = Color(0xFF2E2E2E))
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = currentTime,
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(end = 6.dp)
        )
        if (showBack) {
            CarDockButton(
                label = stringResource(R.string.car_back),
                selected = false,
                accent = accent,
                onClick = onBack,
                leadingIcon = { CircleArrowIcon(pointsRight = false, size = 18.dp) }
            )
        }
        CarDockButton(
            label = stringResource(R.string.tv_tab_home),
            selected = activeTab == 0,
            accent = accent,
            onClick = { onSelectTab(0) },
            modifier = Modifier.weight(1f)
        )
        CarDockButton(
            label = stringResource(R.string.builtin_explorer_short),
            selected = activeTab == 1,
            accent = accent,
            onClick = { onSelectTab(1) },
            modifier = Modifier.weight(1f)
        )
        CarDockButton(
            label = stringResource(R.string.builtin_settings_short),
            selected = false,
            accent = accent,
            onClick = onOpenSettings,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun CarDockButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val bg by animateColorAsState(
        targetValue = if (selected) accent else Color(0xFF1F1F1F),
        animationSpec = tween(160),
        label = "carDockBg"
    )
    Row(
        modifier = modifier
            .height(54.dp)
            .focusable(interactionSource = interactionSource)
            .background(bg)
            .border(if (isFocused) 3.dp else 1.dp, if (isFocused) Color.White else Color(0xFF4A4A4A))
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (leadingIcon != null) {
            leadingIcon()
            Spacer(Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CarMainArea(
    settings: LauncherSettings,
    activeTab: Int,
    quickApps: List<AppInfo>,
    allApps: List<AppInfo>,
    onLaunchApp: (String) -> Unit,
    onLongPressApp: (AppInfo) -> Unit,
    onOpenAllApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = stringResource(if (activeTab == 0) R.string.car_dashboard_title else R.string.all_apps),
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = stringResource(R.string.car_safe_hint),
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 13.sp
                )
            }
            if (activeTab == 0) {
                Row(
                    modifier = Modifier
                        .height(52.dp)
                        .background(JCorpColors.ButtonGrey)
                        .border(1.dp, Color.White.copy(alpha = 0.35f))
                        .clickable(onClick = onOpenAllApps)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CircleArrowIcon(pointsRight = true, size = 20.dp)
                    Text(
                        text = stringResource(R.string.all_apps),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (activeTab == 0) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 190.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(quickApps, key = { it.packageName }) { app ->
                    CarBigTile(
                        app = app,
                        tileStyle = settings.tileStyle,
                        onClick = { onLaunchApp(app.packageName) },
                        onLongPress = { onLongPressApp(app) }
                    )
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(allApps, key = { it.packageName }) { app ->
                    CarAppRow(
                        app = app,
                        tileStyle = settings.tileStyle,
                        onClick = { onLaunchApp(app.packageName) },
                        onLongPress = { onLongPressApp(app) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CarBigTile(
    app: AppInfo,
    tileStyle: TileStyle,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.95f else if (isFocused || isHovered) 1.03f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "carTileScale"
    )
    val accentColor = Color(app.accentColor ?: 0xFF00C853L)
    val bgColor = if (tileStyle == TileStyle.GLASS) Color(0xE6141414) else accentColor.copy(alpha = 0.92f)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .hoverable(interactionSource)
            .focusable(interactionSource = interactionSource)
            .background(bgColor)
            .border(
                width = if (isFocused || isHovered) 3.dp else 1.dp,
                color = if (isFocused || isHovered) Color.White else Color.White.copy(alpha = 0.3f)
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongPress
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (tileStyle == TileStyle.GLASS) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(accentColor)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AppIconGraphic(app = app, size = 48.dp)
            Text(
                text = app.label,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CarAppRow(
    app: AppInfo,
    tileStyle: TileStyle,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val accentColor = Color(app.accentColor ?: 0xFF00C853L)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .focusable(interactionSource = interactionSource)
            .background(Color(0xE0141414))
            .border(
                width = if (isFocused) 3.dp else 1.dp,
                color = if (isFocused) Color.White else Color.White.copy(alpha = 0.24f)
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongPress
            )
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .background(if (tileStyle == TileStyle.GLASS) Color(0xFF222222) else accentColor),
            contentAlignment = Alignment.Center
        ) {
            AppIconGraphic(app = app, size = 36.dp)
        }
        Text(
            text = app.label,
            color = Color.White,
            fontSize = 19.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun formatCarTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun formatCarDate(language: AppLanguage): String {
    val locale = if (language == AppLanguage.SYSTEM) Locale.getDefault() else Locale.forLanguageTag(language.tag)
    return SimpleDateFormat("EEE, d MMM", locale).format(Date())
}

@Preview(name = "Android Auto Landscape", device = "spec:width=1024dp,height=600dp,dpi=160")
@Composable
private fun CarHomePreview() {
    val sample = listOf(
        AppInfo("com.google.android.apps.maps", "Maps", accentColor = 0xFF00C853L),
        AppInfo("com.spotify.music", "Music", accentColor = 0xFF1DB954L),
        AppInfo("com.android.dialer", "Phone", accentColor = 0xFF1E88E5L),
        AppInfo("com.android.settings", "Settings", accentColor = 0xFF0097A7L),
        AppInfo("com.android.messages", "Messages", accentColor = 0xFF00897BL),
        AppInfo("com.google.android.podcasts", "Podcasts", accentColor = 0xFF5E35B1L)
    )
    JCorpLauncherTheme {
        CarHomeScreen(
            settings = LauncherSettings(username = "Andrew"),
            allApps = sample,
            pinnedPackages = sample.map { it.packageName },
            onLaunchApp = {},
            onTogglePin = {},
            onOpenBuiltIn = {},
            onAppInfo = {},
            onUninstall = {}
        )
    }
}
