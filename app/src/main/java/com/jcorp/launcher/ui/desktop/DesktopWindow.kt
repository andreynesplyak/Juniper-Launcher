package com.jcorp.launcher.ui.desktop

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jcorp.launcher.data.DesktopWindowState
import com.jcorp.launcher.ui.components.BuiltInAppGlyph
import com.jcorp.launcher.ui.theme.JCorpColors

/**
 * Floating Desktop Window matching Mockup 3 with smooth open, focus, maximize/restore,
 * and traffic-light press animations.
 */
@Composable
fun DesktopWindow(
    window: DesktopWindowState,
    isActive: Boolean,
    desktopWidthPx: Int,
    desktopHeightPx: Int,
    onFocus: () -> Unit,
    onMove: (dxDp: Float, dyDp: Float) -> Unit,
    onResize: (dwDp: Float, dhDp: Float) -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    var appeared by remember(window.id) { mutableStateOf(false) }
    LaunchedEffect(window.id) { appeared = true }

    val openScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.84f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "winOpenScale"
    )
    val openAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "winOpenAlpha"
    )

    val targetXDp = if (window.isMaximized) 0.dp else window.xDp.dp
    val targetYDp = if (window.isMaximized) 0.dp else window.yDp.dp
    val targetWDp = if (window.isMaximized) with(density) { desktopWidthPx.toDp() } else window.widthDp.dp
    val targetHDp = if (window.isMaximized) with(density) { desktopHeightPx.toDp() } else window.heightDp.dp

    val animatedXDp by animateDpAsState(targetXDp, spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.75f), label = "winX")
    val animatedYDp by animateDpAsState(targetYDp, spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.75f), label = "winY")
    val animatedWDp by animateDpAsState(targetWDp, spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.75f), label = "winW")
    val animatedHDp by animateDpAsState(targetHDp, spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.75f), label = "winH")

    val animatedShadow by animateDpAsState(
        targetValue = if (isActive) 24.dp else 6.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium),
        label = "winShadow"
    )

    val greenDot by animateColorAsState(
        targetValue = if (isActive) JCorpColors.DotGreenActive else JCorpColors.DotGreenInactive,
        animationSpec = tween(180),
        label = "dotGreen"
    )
    val yellowDot by animateColorAsState(
        targetValue = if (isActive) JCorpColors.DotYellowActive else JCorpColors.DotYellowInactive,
        animationSpec = tween(180),
        label = "dotYellow"
    )
    val redDot by animateColorAsState(
        targetValue = if (isActive) JCorpColors.DotRedActive else JCorpColors.DotRedInactive,
        animationSpec = tween(180),
        label = "dotRed"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) Color.White.copy(alpha = 0.32f) else Color.Black.copy(alpha = 0.6f),
        animationSpec = tween(180),
        label = "winBorder"
    )

    val xPx = with(density) { animatedXDp.roundToPx() }
    val yPx = with(density) { animatedYDp.roundToPx() }

    Box(
        modifier = Modifier
            .offset { IntOffset(xPx, yPx) }
            .width(animatedWDp)
            .height(animatedHDp)
            .graphicsLayer {
                scaleX = openScale
                scaleY = openScale
                alpha = openAlpha
            }
            .shadow(animatedShadow)
            .border(width = 0.75.dp, color = borderColor)
            .pointerInput(window.id) {
                detectTapGestures(onPress = {
                    onFocus()
                    tryAwaitRelease()
                })
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Black title bar with drag & double-tap maximize
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .background(JCorpColors.WindowTitleBar)
                    .pointerInput(window.id, window.isMaximized) {
                        detectDragGestures(
                            onDragStart = { onFocus() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dxDp = dragAmount.x / density.density
                                val dyDp = dragAmount.y / density.density
                                onMove(dxDp, dyDp)
                            }
                        )
                    }
                    .pointerInput(window.id) {
                        detectTapGestures(
                            onDoubleTap = { onToggleMaximize() },
                            onTap = { onFocus() }
                        )
                    }
                    .padding(horizontal = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BuiltInAppGlyph(
                    type = window.type,
                    tint = Color.White.copy(alpha = if (isActive) 0.9f else 0.45f),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = stringResource(window.type.titleRes),
                    color = Color.White.copy(alpha = if (isActive) 0.92f else 0.48f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrafficLightDot(color = greenDot, onClick = onToggleMaximize)
                    TrafficLightDot(color = yellowDot, onClick = onMinimize)
                    TrafficLightDot(color = redDot, onClick = onClose)
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(
                        brush = Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to JCorpColors.WindowContentTop.copy(alpha = 0.95f),
                                0.48f to JCorpColors.WindowContentMid.copy(alpha = 0.92f),
                                1.0f to JCorpColors.WindowContentBottom.copy(alpha = 0.97f)
                            )
                        )
                    )
            ) {
                content()
            }
        }

        if (!window.isMaximized) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(20.dp)
                    .pointerInput(window.id) {
                        detectDragGestures(
                            onDragStart = { onFocus() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val dwDp = dragAmount.x / density.density
                                val dhDp = dragAmount.y / density.density
                                onResize(dwDp, dhDp)
                            }
                        )
                    },
                contentAlignment = Alignment.BottomEnd
            ) {
                Canvas(modifier = Modifier.size(12.dp).padding(1.dp)) {
                    val c = Color.White.copy(alpha = if (isActive) 0.55f else 0.2f)
                    drawLine(c, Offset(size.width, 0f), Offset(0f, size.height), strokeWidth = 1.4f)
                    drawLine(c, Offset(size.width, size.height * 0.45f), Offset(size.width * 0.45f, size.height), strokeWidth = 1.4f)
                }
            }
        }
    }
}

@Composable
private fun TrafficLightDot(
    color: Color,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.75f
            isHovered -> 1.22f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "dotScale"
    )
    val borderWidth by animateDpAsState(
        targetValue = if (isHovered) 1.dp else 0.dp,
        animationSpec = tween(140),
        label = "dotBorder"
    )

    Box(
        modifier = Modifier
            .size(15.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(color)
            .then(if (borderWidth > 0.dp) Modifier.border(borderWidth, Color.White.copy(alpha = 0.7f), CircleShape) else Modifier)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    )
}
