package com.jcorp.launcher.ui.wear

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.rotary.onRotaryScrollEvent
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Devices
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
import com.jcorp.launcher.data.WallpaperAccent
import com.jcorp.launcher.ui.components.AppContextDialog
import com.jcorp.launcher.ui.components.AppIconGraphic
import com.jcorp.launcher.ui.components.BuiltInAppGlyph
import com.jcorp.launcher.ui.theme.JCorpLauncherTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Wear OS Launcher mode:
 * - Pure OLED black canvas with subtle JCorp accent arc
 * - Round/square screen safe padding
 * - Rotary bezel/crown scrolling via [onRotaryScrollEvent]
 * - Large thumb-friendly Metro app tiles + quick access to JCorp Settings
 */
@Composable
fun WearHomeScreen(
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
    val config = LocalConfiguration.current
    val isRound = FormFactor.isRoundScreen(config)
    val horizontalPad = if (isRound) 20.dp else 10.dp
    val verticalPad = if (isRound) 24.dp else 10.dp

    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()

    var showListMode by rememberSaveable { mutableStateOf(false) }
    var contextApp by remember { mutableStateOf<AppInfo?>(null) }

    var currentTime by remember { mutableStateOf(formatWearTime()) }
    var currentDate by remember(settings.language) { mutableStateOf(formatWearDate(settings.language)) }
    LaunchedEffect(settings.language) {
        while (true) {
            currentTime = formatWearTime()
            currentDate = formatWearDate(settings.language)
            delay(15_000L)
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    val orderedApps = remember(allApps, pinnedPackages) {
        val pinnedSet = pinnedPackages.toSet()
        val pinned = allApps.filter { it.packageName in pinnedSet }
        val rest = allApps.filterNot { it.packageName in pinnedSet }
        pinned + rest
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .onRotaryScrollEvent { event ->
                scope.launch { listState.scrollBy(event.verticalScrollPixels) }
                true
            }
            .focusRequester(focusRequester)
            .focusable()
    ) {
        // Battery-friendly subtle JCorp curved arcs for OLED watch faces
        WearAccentBackground(accent = settings.wallpaperAccent, isRound = isRound)

        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(
                start = horizontalPad,
                end = horizontalPad,
                top = verticalPad,
                bottom = verticalPad + 14.dp
            ),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            // Live Clock Header
            item(key = "wear_clock") {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    Text(
                        text = currentTime,
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Light,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = currentDate,
                        color = settings.wallpaperAccent.primary.copy(alpha = 0.95f),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // View toggle chip (Grid vs List)
            item(key = "wear_toggle") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(bottom = 4.dp)
                ) {
                    WearPillButton(
                        label = stringResource(if (showListMode) R.string.tiles else R.string.all_apps),
                        background = Color(0xFF222222),
                        onClick = { showListMode = !showListMode }
                    )
                    WearPillButton(
                        label = stringResource(R.string.builtin_settings_short),
                        background = settings.wallpaperAccent.primary.copy(alpha = 0.85f),
                        onClick = { onOpenBuiltIn(BuiltInWindowType.SETTINGS) }
                    )
                }
            }

            if (orderedApps.isEmpty()) {
                item(key = "wear_empty") {
                    Text(
                        text = stringResource(R.string.toast_no_apps),
                        color = Color.White.copy(alpha = 0.65f),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                }
            } else if (showListMode) {
                items(orderedApps, key = { it.packageName }) { app ->
                    WearAppListRow(
                        app = app,
                        tileStyle = settings.tileStyle,
                        isRound = isRound,
                        onClick = { onLaunchApp(app.packageName) },
                        onLongPress = { contextApp = app }
                    )
                }
            } else {
                val rows = orderedApps.chunked(2)
                items(rows.size, key = { "row_$it" }) { rowIdx ->
                    val pair = rows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEach { app ->
                            WearMetroTile(
                                app = app,
                                tileStyle = settings.tileStyle,
                                onClick = { onLaunchApp(app.packageName) },
                                onLongPress = { contextApp = app },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }

            // Bottom quick JCorp built-in utility shortcuts
            item(key = "wear_utilities") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    WearUtilityDot(BuiltInWindowType.HUB, Color(0xFF001BE0), onOpenBuiltIn)
                    WearUtilityDot(BuiltInWindowType.NOTES, Color(0xFF00C853), onOpenBuiltIn)
                    WearUtilityDot(BuiltInWindowType.CALCULATOR, Color(0xFF00897B), onOpenBuiltIn)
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
private fun WearAccentBackground(accent: WallpaperAccent, isRound: Boolean) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = accent.primary.copy(alpha = 0.28f),
            radius = w * (if (isRound) 0.56f else 0.62f),
            center = Offset(x = w * 0.14f, y = h * 0.08f)
        )
        drawCircle(
            color = accent.secondary.copy(alpha = 0.22f),
            radius = w * 0.5f,
            center = Offset(x = w * 0.9f, y = h * 0.95f)
        )
    }
}

@Composable
private fun WearPillButton(
    label: String,
    background: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .background(background)
            .border(0.75.dp, Color.White.copy(alpha = 0.35f))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WearMetroTile(
    app: AppInfo,
    tileStyle: TileStyle,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (tileStyle == TileStyle.GLASS) Color(0xCC1B1B1B) else Color(app.accentColor ?: 0xFF00C853L)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.9f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "wearTileScale"
    )

    Column(
        modifier = modifier
            .height(64.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(bgColor)
            .border(0.75.dp, Color.White.copy(alpha = if (pressed) 0.9f else 0.25f))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = onLongPress
            )
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AppIconGraphic(app = app, size = 28.dp)
        Spacer(Modifier.height(3.dp))
        Text(
            text = app.label,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WearAppListRow(
    app: AppInfo,
    tileStyle: TileStyle,
    isRound: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val bg = if (tileStyle == TileStyle.GLASS) Color(0xCC1A1A1A) else Color(app.accentColor ?: 0xFF00C853L)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (isRound) Modifier.clip(CircleShape) else Modifier)
            .background(Color(0xD9151515))
            .border(0.75.dp, Color.White.copy(alpha = 0.22f), if (isRound) CircleShape else androidx.compose.ui.graphics.RectangleShape)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .background(bg, if (isRound) CircleShape else androidx.compose.ui.graphics.RectangleShape),
            contentAlignment = Alignment.Center
        ) {
            AppIconGraphic(app = app, size = 22.dp)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            text = app.label,
            color = Color.White,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun WearUtilityDot(
    type: BuiltInWindowType,
    color: Color,
    onClick: (BuiltInWindowType) -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            .clickable { onClick(type) },
        contentAlignment = Alignment.Center
    ) {
        BuiltInAppGlyph(type = type, modifier = Modifier.size(18.dp))
    }
}

private fun formatWearTime(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun formatWearDate(language: AppLanguage): String {
    val locale = if (language == AppLanguage.SYSTEM) Locale.getDefault() else Locale.forLanguageTag(language.tag)
    return SimpleDateFormat("EEE, d MMM", locale).format(Date())
}

@Preview(name = "Wear OS Round", device = "spec:width=227dp,height=227dp,isRound=true,dpi=240")
@Preview(name = "Wear OS Square", device = "spec:width=180dp,height=180dp,dpi=240")
@Composable
private fun WearHomePreview() {
    val sample = listOf(
        AppInfo("com.android.chrome", "Browser", accentColor = 0xFF1E88E5L),
        AppInfo("com.android.settings", "Settings", accentColor = 0xFF0097A7L),
        AppInfo("com.google.android.apps.maps", "Maps", accentColor = 0xFF00C853L),
        AppInfo("com.android.music", "Music", accentColor = 0xFFD81B60L)
    )
    JCorpLauncherTheme {
        WearHomeScreen(
            settings = LauncherSettings(username = "Andrew"),
            allApps = sample,
            pinnedPackages = listOf(sample.first().packageName),
            onLaunchApp = {},
            onTogglePin = {},
            onOpenBuiltIn = {},
            onAppInfo = {},
            onUninstall = {}
        )
    }
}
