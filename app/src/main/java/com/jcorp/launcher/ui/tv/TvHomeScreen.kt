package com.jcorp.launcher.ui.tv

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.jcorp.launcher.R
import com.jcorp.launcher.data.AppInfo
import com.jcorp.launcher.data.AppLanguage
import com.jcorp.launcher.data.BuiltInWindowType
import com.jcorp.launcher.data.LauncherSettings
import com.jcorp.launcher.data.TileStyle
import com.jcorp.launcher.ui.components.AppContextDialog
import com.jcorp.launcher.ui.components.AppIconGraphic
import com.jcorp.launcher.ui.components.BuiltInAppGlyph
import com.jcorp.launcher.ui.components.JCorpBackground
import com.jcorp.launcher.ui.theme.JCorpColors
import com.jcorp.launcher.ui.theme.JCorpLauncherTheme
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.ceil

/**
 * Android TV (10-foot Leanback) Launcher mode:
 * - Overscan-safe margins (48dp horizontal, 27dp vertical)
 * - Full D-pad / remote control focus navigation with high-contrast white focus ring & zoom
 * - Displays real Leanback banners when available, otherwise sharp JCorp Metro tiles
 * - Menu key or long-press opens AppContextDialog (pin/unpin favorites, app info, uninstall)
 */
@Composable
fun TvHomeScreen(
    settings: LauncherSettings,
    allApps: List<AppInfo>,
    pinnedPackages: List<String>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onLaunchApp: (String) -> Unit,
    onTogglePin: (String) -> Unit,
    onOpenBuiltIn: (BuiltInWindowType) -> Unit,
    onAppInfo: (String) -> Unit,
    onUninstall: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Home, 1 = All Apps
    var contextApp by remember { mutableStateOf<AppInfo?>(null) }
    val firstTileFocus = remember { FocusRequester() }

    var currentTime by remember { mutableStateOf(formatTvTime()) }
    var currentDate by remember(settings.language) { mutableStateOf(formatTvDate(settings.language)) }
    LaunchedEffect(settings.language) {
        while (true) {
            currentTime = formatTvTime()
            currentDate = formatTvDate(settings.language)
            delay(10_000L)
        }
    }

    val favoriteApps = remember(allApps, pinnedPackages) {
        val pinnedSet = pinnedPackages.toSet()
        val pinned = allApps.filter { it.packageName in pinnedSet }
        if (pinned.isNotEmpty()) pinned else allApps.take(6)
    }

    val filteredApps = remember(allApps, searchQuery) {
        if (searchQuery.isBlank()) allApps
        else allApps.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    LaunchedEffect(selectedTab, favoriteApps.size) {
        if (selectedTab == 0 && favoriteApps.isNotEmpty()) {
            runCatching { firstTileFocus.requestFocus() }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        JCorpBackground(accent = settings.wallpaperAccent, dimmed = false, isDesktop = true)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 48.dp, vertical = 27.dp)
        ) {
            // Top 10-foot Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.hello_user, settings.username),
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Light,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                    TvTabButton(
                        label = stringResource(R.string.tv_tab_home),
                        selected = selectedTab == 0,
                        accent = settings.wallpaperAccent.primary,
                        onClick = { selectedTab = 0 }
                    )
                    TvTabButton(
                        label = stringResource(R.string.all_apps),
                        selected = selectedTab == 1,
                        accent = settings.wallpaperAccent.primary,
                        onClick = { selectedTab = 1 }
                    )
                    TvTabButton(
                        label = stringResource(R.string.settings),
                        selected = false,
                        accent = settings.wallpaperAccent.primary,
                        onClick = { onOpenBuiltIn(BuiltInWindowType.SETTINGS) }
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = currentTime,
                        color = Color.White,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Light
                    )
                    Text(
                        text = currentDate,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 13.sp
                    )
                }
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    // Favorites / Pinned row
                    item(key = "tv_favorites") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.tv_favorites),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                            ) {
                                itemsIndexed(favoriteApps, key = { _, app -> "fav_${app.packageName}" }) { idx, app ->
                                    TvAppBannerCard(
                                        app = app,
                                        tileStyle = settings.tileStyle,
                                        onClick = { onLaunchApp(app.packageName) },
                                        onMenu = { contextApp = app },
                                        modifier = Modifier
                                            .width(224.dp)
                                            .then(if (idx == 0) Modifier.focusRequester(firstTileFocus) else Modifier)
                                    )
                                }
                            }
                        }
                    }

                    // Built-in JCorp modules row
                    item(key = "tv_utilities") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = stringResource(R.string.tv_jcorp_tools),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                val utils = listOf(
                                    BuiltInWindowType.HUB to Color(0xFF001BE0),
                                    BuiltInWindowType.EXPLORER to Color(0xFF0097A7),
                                    BuiltInWindowType.NOTES to Color(0xFF00C853),
                                    BuiltInWindowType.CALCULATOR to Color(0xFF00897B),
                                    BuiltInWindowType.SETTINGS to Color(0xFF3949AB)
                                )
                                itemsIndexed(utils, key = { _, pair -> pair.first.id }) { _, (type, color) ->
                                    TvUtilityCard(
                                        type = type,
                                        color = color,
                                        onClick = { onOpenBuiltIn(type) }
                                    )
                                }
                            }
                        }
                    }

                    // Quick Apps preview grid
                    if (allApps.isNotEmpty()) {
                        item(key = "tv_more_apps_header") {
                            Text(
                                text = stringResource(R.string.all_apps),
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        val rows = allApps.take(12).chunked(4)
                        itemsIndexed(rows, key = { idx, _ -> "tv_row_$idx" }) { _, row ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                row.forEach { app ->
                                    TvAppBannerCard(
                                        app = app,
                                        tileStyle = settings.tileStyle,
                                        onClick = { onLaunchApp(app.packageName) },
                                        onMenu = { contextApp = app },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(4 - row.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            } else {
                // All Apps tab with search box + adaptive D-pad grid
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp)
                        .background(Color(0xCC111111))
                        .border(1.dp, JCorpColors.BarBorder)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search_apps_hint),
                            color = Color.White.copy(alpha = 0.55f),
                            fontSize = 16.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                        cursorBrush = SolidColor(Color.White),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 180.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    contentPadding = PaddingValues(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredApps, key = { it.packageName }) { app ->
                        TvAppBannerCard(
                            app = app,
                            tileStyle = settings.tileStyle,
                            onClick = { onLaunchApp(app.packageName) },
                            onMenu = { contextApp = app }
                        )
                    }
                }
            }

            // Remote hint footer
            Text(
                text = stringResource(R.string.tv_remote_hint),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp)
            )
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
private fun TvTabButton(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val bg by animateColorAsState(
        targetValue = when {
            focused -> Color.White
            selected -> accent
            else -> Color(0xAA1C1C1C)
        },
        animationSpec = tween(150),
        label = "tvTabBg"
    )
    val textColor by animateColorAsState(
        targetValue = if (focused) Color.Black else Color.White,
        animationSpec = tween(150),
        label = "tvTabText"
    )
    val scale by animateFloatAsState(
        targetValue = if (focused) 1.05f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "tvTabScale"
    )

    Box(
        modifier = Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .onFocusChanged { focused = it.isFocused }
            .background(bg)
            .border(if (focused) 2.dp else 1.dp, if (focused) Color.White else Color.White.copy(alpha = 0.35f))
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp)
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TvAppBannerCard(
    app: AppInfo,
    tileStyle: TileStyle,
    onClick: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()
    val active = isFocused || isHovered

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.96f
            active -> 1.07f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "tvCardScale"
    )

    val baseColor = if (tileStyle == TileStyle.GLASS) Color(0xD91A1A1A) else Color(app.accentColor ?: 0xFF00C853L)

    Box(
        modifier = modifier
            .aspectRatio(16f / 9f)
            .zIndex(if (active) 2f else 0f)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clipToBounds()
            .hoverable(interactionSource)
            .focusable(interactionSource = interactionSource)
            .onPreviewKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown &&
                    (event.key == Key.Menu || event.key == Key.Settings)
                ) {
                    onMenu()
                    true
                } else {
                    false
                }
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onMenu
            )
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(baseColor.copy(alpha = 0.96f), baseColor.copy(alpha = 0.72f))
                )
            )
            .border(
                width = if (active) 3.dp else 1.dp,
                color = if (active) Color.White else Color.White.copy(alpha = 0.25f)
            )
    ) {
        if (app.banner != null) {
            Image(
                bitmap = app.banner,
                contentDescription = app.label,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC000000)))
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = app.label,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            if (tileStyle == TileStyle.COLORED) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 18.dp.toPx()
                    val cols = ceil(size.width / step).toInt()
                    val rows = ceil(size.height / step).toInt()
                    for (r in 0..rows) {
                        for (c in 0..cols) {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.08f),
                                radius = 2.dp.toPx(),
                                center = Offset(c * step + step * 0.5f, r * step + step * 0.5f)
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                AppIconGraphic(app = app, size = 44.dp)
                Spacer(Modifier.height(8.dp))
                Text(
                    text = app.label,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TvUtilityCard(
    type: BuiltInWindowType,
    color: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.07f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "tvUtilScale"
    )

    Row(
        modifier = Modifier
            .width(172.dp)
            .height(64.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .focusable(interactionSource = interactionSource)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .background(color.copy(alpha = 0.9f))
            .border(if (isFocused) 3.dp else 1.dp, if (isFocused) Color.White else Color.White.copy(alpha = 0.25f))
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        BuiltInAppGlyph(type = type, modifier = Modifier.size(26.dp))
        Text(
            text = stringResource(type.titleRes),
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatTvTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun formatTvDate(language: AppLanguage): String {
    val locale = if (language == AppLanguage.SYSTEM) Locale.getDefault() else Locale.forLanguageTag(language.tag)
    return SimpleDateFormat("EEEE, d MMMM", locale).format(Date())
}

@Preview(name = "Android TV 1080p", device = Devices.TV_1080p)
@Composable
private fun TvHomePreview() {
    val sample = listOf(
        AppInfo("com.google.android.youtube.tv", "YouTube", accentColor = 0xFFD01030L),
        AppInfo("com.android.chrome", "Browser", accentColor = 0xFF1E88E5L),
        AppInfo("com.android.settings", "Settings", accentColor = 0xFF0097A7L),
        AppInfo("com.google.android.documentsui", "Files", accentColor = 0xFF00C853L),
        AppInfo("com.android.music", "Music", accentColor = 0xFF5E35B1L)
    )
    JCorpLauncherTheme {
        TvHomeScreen(
            settings = LauncherSettings(username = "Andrew"),
            allApps = sample,
            pinnedPackages = sample.take(3).map { it.packageName },
            searchQuery = "",
            onSearchChange = {},
            onLaunchApp = {},
            onTogglePin = {},
            onOpenBuiltIn = {},
            onAppInfo = {},
            onUninstall = {}
        )
    }
}
