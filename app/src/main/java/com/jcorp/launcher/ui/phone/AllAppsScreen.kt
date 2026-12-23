package com.jcorp.launcher.ui.phone

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jcorp.launcher.R
import com.jcorp.launcher.data.AppInfo
import com.jcorp.launcher.data.TileStyle
import com.jcorp.launcher.data.WallpaperAccent
import com.jcorp.launcher.ui.components.AppContextDialog
import com.jcorp.launcher.ui.components.AppIconGraphic
import com.jcorp.launcher.ui.components.CircleArrowIcon
import com.jcorp.launcher.ui.components.JCorpBackground
import com.jcorp.launcher.ui.theme.JCorpColors

/**
 * All Apps Drawer matching Mockup 2:
 *  - Dimmed black + dark-blue curved arc wallpaper
 *  - Top bar: square grey "(<-)" back button + dark bordered centered "Search" box
 *  - Vertical scrollable list with square app icon + large clean white app name
 */
@Composable
fun AllAppsScreen(
    apps: List<AppInfo>,
    searchQuery: String,
    wallpaperAccent: WallpaperAccent,
    tileStyle: TileStyle,
    onSearchChange: (String) -> Unit,
    onBack: () -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onPinHome: (AppInfo) -> Unit,
    onAppInfo: (AppInfo) -> Unit,
    onUninstall: (AppInfo) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    var contextApp by remember { mutableStateOf<AppInfo?>(null) }

    val filtered = remember(apps, searchQuery) {
        if (searchQuery.isBlank()) apps
        else apps.filter {
            it.label.contains(searchQuery, ignoreCase = true) ||
                it.packageName.contains(searchQuery, ignoreCase = true)
        }
    }

    val statusTop = if (compact) 0.dp else WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottom = if (compact) 0.dp else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = modifier.fillMaxSize()) {
        if (!compact) {
            JCorpBackground(accent = wallpaperAccent, dimmed = true, isDesktop = false)
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(top = if (compact) 8.dp else statusTop + 8.dp)
                .padding(horizontal = if (compact) 8.dp else 12.dp)
        ) {
            val backInteraction = remember { MutableInteractionSource() }
            val backPressed by backInteraction.collectIsPressedAsState()
            val backScale by animateFloatAsState(
                if (backPressed) 0.88f else 1f,
                spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                label = "backScale"
            )
            // Top bar matching Mockup 2: square grey back button + centered bordered Search bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 38.dp else 44.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 38.dp else 44.dp)
                        .graphicsLayer { scaleX = backScale; scaleY = backScale }
                        .background(JCorpColors.ButtonGrey)
                        .clickable(interactionSource = backInteraction, indication = null, onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    CircleArrowIcon(pointsRight = false, size = if (compact) 18.dp else 20.dp)
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (compact) 38.dp else 44.dp)
                        .background(JCorpColors.BarDark)
                        .border(1.dp, JCorpColors.BarBorder)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.search),
                            color = Color.White.copy(alpha = 0.88f),
                            fontSize = if (compact) 14.sp else 16.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                color = Color.White,
                                fontSize = if (compact) 14.sp else 16.sp,
                                textAlign = TextAlign.Center
                            ),
                            cursorBrush = SolidColor(Color.White),
                            modifier = Modifier.weight(1f)
                        )
                        AnimatedVisibility(
                            visible = searchQuery.isNotEmpty(),
                            enter = fadeIn() + scaleIn(),
                            exit = fadeOut() + scaleOut()
                        ) {
                            Text(
                                text = "×",
                                color = Color.White.copy(alpha = 0.8f),
                                fontSize = 18.sp,
                                modifier = Modifier
                                    .clickable { onSearchChange("") }
                                    .padding(start = 6.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(if (compact) 8.dp else 14.dp))

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = navBottom + 14.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 10.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    AllAppsRow(
                        app = app,
                        tileStyle = tileStyle,
                        compact = compact,
                        onClick = { onLaunchApp(app) },
                        onLongPress = { contextApp = app },
                        modifier = Modifier.animateItem()
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 40.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(R.string.nothing_found),
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }

    val selected = contextApp
    if (selected != null) {
        AppContextDialog(
            app = selected,
            isDesktop = compact,
            isPinnedTaskbar = false,
            onLaunch = { onLaunchApp(selected) },
            onPinHome = { onPinHome(selected) },
            onTogglePinTaskbar = {},
            onAppInfo = { onAppInfo(selected) },
            onUninstall = { onUninstall(selected) },
            onDismiss = { contextApp = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AllAppsRow(
    app: AppInfo,
    tileStyle: TileStyle,
    compact: Boolean,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iconBoxSize = if (compact) 38.dp else 54.dp
    val bgColor = if (tileStyle == TileStyle.GLASS) {
        Color(0xD91A1A1A)
    } else {
        Color(app.accentColor ?: 0xFF00C853L)
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.94f
            isHovered -> 1.025f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "appRowScale"
    )
    val tiltZ by animateFloatAsState(
        targetValue = if (isPressed) -2.5f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "appRowTilt"
    )
    val iconScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.88f
            isHovered -> 1.08f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "appRowIconScale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationZ = tiltZ
            }
            .hoverable(interactionSource)
            .pointerInput(Unit) {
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
            )
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(iconBoxSize)
                .background(bgColor)
                .then(
                    if (tileStyle == TileStyle.GLASS || isHovered) Modifier.border(0.75.dp, Color.White.copy(alpha = if (isHovered) 0.8f else 0.28f))
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale }) {
                AppIconGraphic(app = app, size = if (compact) 28.dp else 40.dp)
            }
        }
        Spacer(Modifier.width(if (compact) 10.dp else 14.dp))
        Text(
            text = app.label,
            color = Color.White,
            fontSize = if (compact) 15.sp else 20.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}
