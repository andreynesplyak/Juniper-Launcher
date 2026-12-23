package com.jcorp.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jcorp.launcher.data.AppInfo
import com.jcorp.launcher.data.BuiltInWindowType
import com.jcorp.launcher.data.TileConfig
import com.jcorp.launcher.data.TileKind
import com.jcorp.launcher.data.TileStyle
import com.jcorp.launcher.data.WallpaperAccent
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Iconic JCorp sweeping black + curved electric-blue arc background.
 * Smoothly animates color transitions when changing wallpaper accent or dimmed state.
 */
@Composable
fun JCorpBackground(
    accent: WallpaperAccent,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
    isDesktop: Boolean = false
) {
    val alpha = if (dimmed) 0.11f else 1f
    val topArcColor by animateColorAsState(
        targetValue = accent.primary.copy(alpha = alpha),
        animationSpec = tween(durationMillis = 420),
        label = "bgTopArc"
    )
    val bottomArcColor by animateColorAsState(
        targetValue = accent.secondary.copy(alpha = alpha),
        animationSpec = tween(durationMillis = 420),
        label = "bgBottomArc"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val w = size.width
        val h = size.height

        if (isDesktop) {
            // Matches Desktop x86 Mockup 3: dramatic sweeping black S-curve between two blue arcs
            drawCircle(
                color = topArcColor,
                radius = w * 0.44f,
                center = Offset(x = w * 0.46f, y = -h * 0.14f)
            )
            drawCircle(
                color = bottomArcColor,
                radius = w * 0.42f,
                center = Offset(x = w * 0.62f, y = h * 1.15f)
            )
        } else {
            // Matches Phone Mockups 1 & 2: sweeping black separation between upper & lower arcs
            drawCircle(
                color = topArcColor,
                radius = w * 0.88f,
                center = Offset(x = w * 0.04f, y = h * 0.22f)
            )
            drawCircle(
                color = bottomArcColor,
                radius = w * 0.92f,
                center = Offset(x = w * 0.64f, y = h * 0.84f)
            )
        }
    }
}

/**
 * Circular arrow icon matching "(->) All Apps" and "(<-)" back button in mockups.
 */
@Composable
fun CircleArrowIcon(
    pointsRight: Boolean,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    size: Dp = 20.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val strokePx = this.size.minDimension * 0.075f
        val r = (this.size.minDimension - strokePx) / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        drawCircle(
            color = color,
            radius = r,
            center = center,
            style = Stroke(width = strokePx)
        )

        val dir = if (pointsRight) 1f else -1f
        val lineHalf = r * 0.48f
        val startX = center.x - dir * lineHalf
        val endX = center.x + dir * lineHalf
        drawLine(
            color = color,
            start = Offset(startX, center.y),
            end = Offset(endX, center.y),
            strokeWidth = strokePx,
            cap = StrokeCap.Round
        )

        val headSize = r * 0.34f
        val path = Path().apply {
            moveTo(endX - dir * headSize, center.y - headSize * 0.85f)
            lineTo(endX, center.y)
            lineTo(endX - dir * headSize, center.y + headSize * 0.85f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Crisp upward arrow for "Power off ↑" in Desktop Start Menu.
 */
@Composable
fun UpArrowIcon(
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    size: Dp = 14.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val s = this.size.minDimension
        val stroke = s * 0.11f
        drawLine(
            color = color,
            start = Offset(s * 0.5f, s * 0.88f),
            end = Offset(s * 0.5f, s * 0.14f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
        val path = Path().apply {
            moveTo(s * 0.22f, s * 0.42f)
            lineTo(s * 0.5f, s * 0.14f)
            lineTo(s * 0.78f, s * 0.42f)
        }
        drawPath(
            path = path,
            color = color,
            style = Stroke(width = stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Clean sharp geometric vector icons for built-in JCorp desktop utilities.
 */
@Composable
fun BuiltInAppGlyph(
    type: BuiltInWindowType,
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = (minOf(w, h) * 0.08f).coerceAtLeast(1.5f)
        when (type) {
            BuiltInWindowType.HUB -> {
                // 2x2 Metro window logo
                val gap = w * 0.10f
                val cell = (w * 0.70f - gap) / 2f
                val ox = (w - (cell * 2 + gap)) / 2f
                val oy = (h - (cell * 2 + gap)) / 2f
                drawRect(tint, Offset(ox, oy), androidx.compose.ui.geometry.Size(cell, cell))
                drawRect(tint, Offset(ox + cell + gap, oy), androidx.compose.ui.geometry.Size(cell, cell))
                drawRect(tint, Offset(ox, oy + cell + gap), androidx.compose.ui.geometry.Size(cell, cell))
                drawRect(tint, Offset(ox + cell + gap, oy + cell + gap), androidx.compose.ui.geometry.Size(cell, cell))
            }
            BuiltInWindowType.EXPLORER -> {
                // Sharp folder glyph
                val path = Path().apply {
                    moveTo(w * 0.14f, h * 0.28f)
                    lineTo(w * 0.42f, h * 0.28f)
                    lineTo(w * 0.50f, h * 0.38f)
                    lineTo(w * 0.86f, h * 0.38f)
                    lineTo(w * 0.86f, h * 0.76f)
                    lineTo(w * 0.14f, h * 0.76f)
                    close()
                }
                drawPath(path, tint, style = Stroke(stroke, join = StrokeJoin.Miter))
            }
            BuiltInWindowType.NOTES -> {
                // Sharp lined document
                drawRect(
                    color = tint,
                    topLeft = Offset(w * 0.22f, h * 0.16f),
                    size = androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.68f),
                    style = Stroke(stroke)
                )
                drawLine(tint, Offset(w * 0.32f, h * 0.36f), Offset(w * 0.68f, h * 0.36f), stroke)
                drawLine(tint, Offset(w * 0.32f, h * 0.50f), Offset(w * 0.68f, h * 0.50f), stroke)
                drawLine(tint, Offset(w * 0.32f, h * 0.64f), Offset(w * 0.56f, h * 0.64f), stroke)
            }
            BuiltInWindowType.CALCULATOR -> {
                // Calculator outline + 2x2 buttons
                drawRect(
                    color = tint,
                    topLeft = Offset(w * 0.22f, h * 0.14f),
                    size = androidx.compose.ui.geometry.Size(w * 0.56f, h * 0.72f),
                    style = Stroke(stroke)
                )
                drawRect(
                    color = tint,
                    topLeft = Offset(w * 0.32f, h * 0.24f),
                    size = androidx.compose.ui.geometry.Size(w * 0.36f, h * 0.14f)
                )
                val dot = w * 0.11f
                drawRect(tint, Offset(w * 0.33f, h * 0.48f), androidx.compose.ui.geometry.Size(dot, dot))
                drawRect(tint, Offset(w * 0.56f, h * 0.48f), androidx.compose.ui.geometry.Size(dot, dot))
                drawRect(tint, Offset(w * 0.33f, h * 0.65f), androidx.compose.ui.geometry.Size(dot, dot))
                drawRect(tint, Offset(w * 0.56f, h * 0.65f), androidx.compose.ui.geometry.Size(dot, dot))
            }
            BuiltInWindowType.SETTINGS -> {
                // Sharp gear/slider icon
                val cx = w / 2f
                val cy = h / 2f
                drawCircle(tint, radius = minOf(w, h) * 0.22f, center = Offset(cx, cy), style = Stroke(stroke))
                for (i in 0 until 8) {
                    val angle = Math.toRadians(i * 45.0)
                    val r1 = minOf(w, h) * 0.24f
                    val r2 = minOf(w, h) * 0.36f
                    drawLine(
                        color = tint,
                        start = Offset(cx + (kotlin.math.cos(angle) * r1).toFloat(), cy + (kotlin.math.sin(angle) * r1).toFloat()),
                        end = Offset(cx + (kotlin.math.cos(angle) * r2).toFloat(), cy + (kotlin.math.sin(angle) * r2).toFloat()),
                        strokeWidth = stroke * 1.4f,
                        cap = StrokeCap.Butt
                    )
                }
            }
        }
    }
}

/**
 * Displays either a real installed app icon or a built-in JCorp geometric icon.
 */
@Composable
fun AppIconGraphic(
    app: AppInfo?,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        when {
            app == null -> {
                Text(
                    text = "+",
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = (size.value * 0.55f).sp,
                    fontWeight = FontWeight.Light
                )
            }
            app.isBuiltIn && app.builtInType != null -> {
                BuiltInAppGlyph(
                    type = app.builtInType,
                    modifier = Modifier.fillMaxSize(0.88f)
                )
            }
            app.icon != null -> {
                Image(
                    bitmap = app.icon,
                    contentDescription = app.label,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.label.take(1).uppercase(),
                        color = Color.White,
                        fontSize = (size.value * 0.45f).sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private data class PlacedTile(
    val tile: TileConfig,
    val col: Int,
    val row: Int,
    val spanCols: Int,
    val spanRows: Int
)

/**
 * Custom 3-column Metro tile grid packer that arranges 1x1, 2x1, 1x2, and 2x2 tiles
 * with exact square units and uniform gaps (matching Mockups 1 & 3).
 */
@Composable
fun TileGridLayout(
    tiles: List<TileConfig>,
    columns: Int = 3,
    spacing: Dp = 10.dp,
    appMap: Map<String, AppInfo>,
    tileStyle: TileStyle,
    modifier: Modifier = Modifier,
    onSlotClick: (tile: TileConfig, slotIndex: Int, app: AppInfo?) -> Unit,
    onTileLongPress: (tile: TileConfig) -> Unit
) {
    val placed = remember(tiles, columns) {
        val occupied = mutableSetOf<Pair<Int, Int>>()
        val result = mutableListOf<PlacedTile>()
        for (tile in tiles) {
            val sc = tile.kind.spanCols.coerceAtMost(columns)
            val sr = tile.kind.spanRows
            var row = 0
            var found = false
            while (!found) {
                for (col in 0..(columns - sc)) {
                    var fits = true
                    for (dc in 0 until sc) {
                        for (dr in 0 until sr) {
                            if ((row + dr to col + dc) in occupied) {
                                fits = false
                                break
                            }
                        }
                        if (!fits) break
                    }
                    if (fits) {
                        for (dc in 0 until sc) {
                            for (dr in 0 until sr) {
                                occupied.add(row + dr to col + dc)
                            }
                        }
                        result.add(PlacedTile(tile, col, row, sc, sr))
                        found = true
                        break
                    }
                }
                if (!found) row++
            }
        }
        result
    }

    val spacingPx = with(LocalDensity.current) { spacing.roundToPx() }

    Layout(
        modifier = modifier,
        content = {
            placed.forEachIndexed { index, (tile, _, _, _, _) ->
                TileCard(
                    tile = tile,
                    appMap = appMap,
                    tileStyle = tileStyle,
                    onSlotClick = { slotIdx, app -> onSlotClick(tile, slotIdx, app) },
                    onTileLongPress = { onTileLongPress(tile) },
                    staggerIndex = index
                )
            }
        }
    ) { measurables, constraints ->
        val totalWidth = constraints.maxWidth
        val cellSize = ((totalWidth - spacingPx * (columns - 1)).coerceAtLeast(1)) / columns
        val totalRows = placed.maxOfOrNull { it.row + it.spanRows } ?: 0
        val totalHeight = if (totalRows == 0) 0 else totalRows * cellSize + (totalRows - 1) * spacingPx

        val placeables = measurables.mapIndexed { index, measurable ->
            val pt = placed[index]
            val w = pt.spanCols * cellSize + (pt.spanCols - 1) * spacingPx
            val h = pt.spanRows * cellSize + (pt.spanRows - 1) * spacingPx
            measurable.measure(Constraints.fixed(w, h))
        }

        layout(totalWidth, totalHeight) {
            placeables.forEachIndexed { index, placeable ->
                val pt = placed[index]
                val x = pt.col * (cellSize + spacingPx)
                val y = pt.row * (cellSize + spacingPx)
                placeable.placeRelative(x, y)
            }
        }
    }
}

@Composable
private fun TileCard(
    tile: TileConfig,
    appMap: Map<String, AppInfo>,
    tileStyle: TileStyle,
    onSlotClick: (slotIndex: Int, app: AppInfo?) -> Unit,
    onTileLongPress: () -> Unit,
    staggerIndex: Int = 0
) {
    val slotApps = tile.slots.map { pkg -> pkg?.let { appMap[it] } }

    fun slotBg(index: Int, app: AppInfo?): Color {
        if (tileStyle == TileStyle.GLASS) {
            return Color(0xD0141414)
        }
        val baseLong = app?.accentColor ?: tile.colorArgb ?: 0xFF00C853L
        val base = Color(baseLong)
        // Slight shade shift on multi-slot splits so strips stay distinct like Mockup 1
        return if (tile.kind.slotCount > 1 && index % 2 == 1) {
            Color(
                red = (base.red * 0.84f).coerceIn(0f, 1f),
                green = (base.green * 0.84f).coerceIn(0f, 1f),
                blue = (base.blue * 0.84f).coerceIn(0f, 1f),
                alpha = 0.94f
            )
        } else {
            base.copy(alpha = 0.94f)
        }
    }

    when (tile.kind) {
        TileKind.WIDE_2X1,
        TileKind.TALL_1X2,
        TileKind.LARGE_2X2,
        TileKind.SQUARE_1X1 -> {
            SingleTileSlot(
                app = slotApps.firstOrNull(),
                backgroundColor = slotBg(0, slotApps.firstOrNull()),
                tileStyle = tileStyle,
                isLarge = tile.kind == TileKind.LARGE_2X2,
                isWide = tile.kind == TileKind.WIDE_2X1,
                isTall = tile.kind == TileKind.TALL_1X2,
                compact = false,
                showLabel = true,
                staggerIndex = staggerIndex,
                onClick = { onSlotClick(0, slotApps.firstOrNull()) },
                onLongPress = onTileLongPress,
                modifier = Modifier.fillMaxSize()
            )
        }

        TileKind.SPLIT_2X2 -> {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    SingleTileSlot(
                        app = slotApps.getOrNull(0),
                        backgroundColor = slotBg(0, slotApps.getOrNull(0)),
                        tileStyle = tileStyle,
                        compact = true,
                        showLabel = false,
                        staggerIndex = staggerIndex,
                        onClick = { onSlotClick(0, slotApps.getOrNull(0)) },
                        onLongPress = onTileLongPress,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    SingleTileSlot(
                        app = slotApps.getOrNull(1),
                        backgroundColor = slotBg(1, slotApps.getOrNull(1)),
                        tileStyle = tileStyle,
                        compact = true,
                        showLabel = false,
                        staggerIndex = staggerIndex + 1,
                        onClick = { onSlotClick(1, slotApps.getOrNull(1)) },
                        onLongPress = onTileLongPress,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
                Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    SingleTileSlot(
                        app = slotApps.getOrNull(2),
                        backgroundColor = slotBg(2, slotApps.getOrNull(2)),
                        tileStyle = tileStyle,
                        compact = true,
                        showLabel = false,
                        staggerIndex = staggerIndex + 2,
                        onClick = { onSlotClick(2, slotApps.getOrNull(2)) },
                        onLongPress = onTileLongPress,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                    SingleTileSlot(
                        app = slotApps.getOrNull(3),
                        backgroundColor = slotBg(3, slotApps.getOrNull(3)),
                        tileStyle = tileStyle,
                        compact = true,
                        showLabel = false,
                        staggerIndex = staggerIndex + 3,
                        onClick = { onSlotClick(3, slotApps.getOrNull(3)) },
                        onLongPress = onTileLongPress,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }

        TileKind.SPLIT_H2, TileKind.SPLIT_H3 -> {
            Column(modifier = Modifier.fillMaxSize()) {
                for (i in 0 until tile.kind.slotCount) {
                    SingleTileSlot(
                        app = slotApps.getOrNull(i),
                        backgroundColor = slotBg(i, slotApps.getOrNull(i)),
                        tileStyle = tileStyle,
                        compact = true,
                        horizontalStrip = true,
                        showLabel = true,
                        staggerIndex = staggerIndex + i,
                        onClick = { onSlotClick(i, slotApps.getOrNull(i)) },
                        onLongPress = onTileLongPress,
                        modifier = Modifier.weight(1f).fillMaxWidth()
                    )
                }
            }
        }

        TileKind.SPLIT_V2, TileKind.SPLIT_V3 -> {
            Row(modifier = Modifier.fillMaxSize()) {
                for (i in 0 until tile.kind.slotCount) {
                    SingleTileSlot(
                        app = slotApps.getOrNull(i),
                        backgroundColor = slotBg(i, slotApps.getOrNull(i)),
                        tileStyle = tileStyle,
                        compact = true,
                        showLabel = false,
                        staggerIndex = staggerIndex + i,
                        onClick = { onSlotClick(i, slotApps.getOrNull(i)) },
                        onLongPress = onTileLongPress,
                        modifier = Modifier.weight(1f).fillMaxHeight()
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SingleTileSlot(
    app: AppInfo?,
    backgroundColor: Color,
    tileStyle: TileStyle,
    modifier: Modifier = Modifier,
    isLarge: Boolean = false,
    isWide: Boolean = false,
    isTall: Boolean = false,
    compact: Boolean = false,
    horizontalStrip: Boolean = false,
    showLabel: Boolean = true,
    staggerIndex: Int = 0,
    onClick: () -> Unit,
    onLongPress: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val isPressed by interactionSource.collectIsPressedAsState()

    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(staggerIndex) {
        val entranceDelay = (staggerIndex * 24).coerceAtMost(320).toLong()
        if (entranceDelay > 0) delay(entranceDelay)
        appeared = true
    }

    val entranceScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.85f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
        label = "tileEntranceScale"
    )
    val entranceAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 240),
        label = "tileEntranceAlpha"
    )
    val pressScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.92f
            isHovered -> 1.03f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "tilePressScale"
    )

    // 3D Perspective Tilt on Press & Hover
    val tiltX by animateFloatAsState(
        targetValue = when {
            isPressed -> -5f
            isHovered -> -2f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "tileTiltX"
    )
    val tiltY by animateFloatAsState(
        targetValue = when {
            isPressed -> 5f
            isHovered -> 2f
            else -> 0f
        },
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "tileTiltY"
    )

    val iconScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.88f
            isHovered -> 1.08f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "iconScale"
    )

    val animatedBg by animateColorAsState(
        targetValue = backgroundColor,
        animationSpec = tween(durationMillis = 240),
        label = "tileBgColor"
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            isPressed -> Color.White
            isHovered -> Color.White.copy(alpha = 0.9f)
            tileStyle == TileStyle.GLASS -> Color.White.copy(alpha = 0.28f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 160),
        label = "tileBorderColor"
    )

    val iconSize = when {
        horizontalStrip -> 20.dp
        compact -> 26.dp
        isLarge -> 76.dp
        isWide -> 56.dp
        isTall -> 52.dp
        else -> 44.dp
    }

    val topGlow = Color(
        red = (animatedBg.red * 1.22f).coerceIn(0f, 1f),
        green = (animatedBg.green * 1.22f).coerceIn(0f, 1f),
        blue = (animatedBg.blue * 1.22f).coerceIn(0f, 1f),
        alpha = animatedBg.alpha
    )
    val bottomShade = Color(
        red = (animatedBg.red * 0.68f).coerceIn(0f, 1f),
        green = (animatedBg.green * 0.68f).coerceIn(0f, 1f),
        blue = (animatedBg.blue * 0.68f).coerceIn(0f, 1f),
        alpha = animatedBg.alpha
    )

    // Animated Sheen Highlight Sweep for extra glossy depth
    val infiniteTransition = rememberInfiniteTransition(label = "tileSheen")
    val sheenProgress by infiniteTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheenFloat"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = entranceScale * pressScale
                scaleX = s
                scaleY = s
                rotationX = tiltX
                rotationY = tiltY
                cameraDistance = 16f * density
                alpha = entranceAlpha
            }
            .clipToBounds()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(topGlow, animatedBg, bottomShade)
                )
            )
            .border(
                width = if (isHovered || isPressed) 1.5.dp else 0.75.dp,
                color = borderColor
            )
            .hoverable(interactionSource)
            .pointerInput(Unit) {
                // Support desktop right-click on Android x86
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
        // Subtle dotted Metro texture matching mockups
        if (tileStyle == TileStyle.COLORED) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 16.dp.toPx()
                val cols = ceil(size.width / step).toInt()
                val rows = ceil(size.height / step).toInt()
                val dotRadius = 2.dp.toPx()
                val dotColor = Color.White.copy(alpha = 0.08f)
                for (r in 0..rows) {
                    for (c in 0..cols) {
                        drawCircle(
                            color = dotColor,
                            radius = dotRadius,
                            center = Offset(c * step + step * 0.5f, r * step + step * 0.5f)
                        )
                    }
                }
            }
        }

        // Glossy Sheen Overlay when Hovered or Pressed
        if (isHovered || isPressed) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val sheenX = size.width * sheenProgress
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (isPressed) 0.22f else 0.12f),
                            Color.Transparent
                        ),
                        start = Offset(sheenX - size.width * 0.3f, 0f),
                        end = Offset(sheenX + size.width * 0.3f, size.height)
                    )
                )
            }
        }

        if (horizontalStrip) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale }) {
                    AppIconGraphic(app = app, size = iconSize)
                }
                if (showLabel && app != null) {
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = app.label,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (compact) 4.dp else 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
            ) {
                Box(modifier = Modifier.graphicsLayer { scaleX = iconScale; scaleY = iconScale }) {
                    AppIconGraphic(app = app, size = iconSize)
                }
                if (showLabel && !compact && app != null) {
                    Spacer(Modifier.height(if (isLarge) 10.dp else 6.dp))
                    Text(
                        text = app.label,
                        color = Color.White,
                        fontSize = when {
                            isLarge -> 16.sp
                            isWide -> 14.sp
                            else -> 12.sp
                        },
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
