package com.jcorp.launcher.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jcorp.launcher.R
import com.jcorp.launcher.data.AppInfo
import com.jcorp.launcher.data.METRO_TILE_PALETTE
import com.jcorp.launcher.data.TileConfig
import com.jcorp.launcher.data.TileKind
import com.jcorp.launcher.ui.theme.JCorpColors

@Composable
fun SharpDialogFrame(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        var visible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { visible = true }
        val scale by animateFloatAsState(
            targetValue = if (visible) 1f else 0.85f,
            animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
            label = "dialogScale"
        )
        val alpha by animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = tween(durationMillis = 180),
            label = "dialogAlpha"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
                .background(Color(0xF50E0E0E))
                .border(1.dp, JCorpColors.BarBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF000000))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("×", color = Color.White, fontSize = 20.sp)
                }
            }
            Box(modifier = Modifier.padding(14.dp)) {
                content()
            }
        }
    }
}

@Composable
fun SharpButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    background: Color = JCorpColors.ButtonGrey,
    textColor: Color = Color.White
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.94f
            isHovered -> 1.03f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "btnScale"
    )
    val animatedBg by animateColorAsState(
        targetValue = if (isHovered || isPressed) {
            Color(
                red = (background.red * 1.18f).coerceIn(0f, 1f),
                green = (background.green * 1.18f).coerceIn(0f, 1f),
                blue = (background.blue * 1.18f).coerceIn(0f, 1f),
                alpha = background.alpha
            )
        } else background,
        animationSpec = tween(140),
        label = "btnBg"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .background(animatedBg)
            .hoverable(interactionSource)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun UsernameDialog(
    currentName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(currentName) }

    SharpDialogFrame(title = stringResource(R.string.username_title), onDismiss = onDismiss) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A1A1A))
                    .border(1.dp, JCorpColors.BarBorder)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                BasicTextField(
                    value = name,
                    onValueChange = { name = it.take(24) },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 16.sp),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                SharpButton(stringResource(R.string.cancel), onClick = onDismiss, background = Color(0xFF333333), modifier = Modifier.weight(1f))
                SharpButton(
                    stringResource(R.string.save),
                    onClick = { onSave(name.trim().ifEmpty { "User" }) },
                    background = Color(0xFF001BE0),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
fun AppPickerDialog(
    allApps: List<AppInfo>,
    onPick: (AppInfo) -> Unit,
    onClear: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allApps, query) {
        if (query.isBlank()) allApps
        else allApps.filter {
            it.label.contains(query, ignoreCase = true) ||
                it.packageName.contains(query, ignoreCase = true)
        }
    }

    SharpDialogFrame(title = stringResource(R.string.pick_app_title), onDismiss = onDismiss) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1A1A1A))
                    .border(1.dp, JCorpColors.BarBorder)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                if (query.isEmpty()) {
                    Text(stringResource(R.string.search_apps_hint), color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (onClear != null) {
                Spacer(Modifier.height(8.dp))
                SharpButton(
                    label = stringResource(R.string.clear_slot),
                    onClick = onClear,
                    background = Color(0xFF421818),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(Modifier.height(10.dp))
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF181818))
                            .clickable { onPick(app) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .background(Color(app.accentColor ?: 0xFF00C853L)),
                            contentAlignment = Alignment.Center
                        ) {
                            AppIconGraphic(app = app, size = 26.dp)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = app.label,
                                color = Color.White,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (app.isBuiltIn) stringResource(R.string.builtin_window_subtitle) else app.packageName,
                                color = Color.White.copy(alpha = 0.45f),
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TileEditorDialog(
    tile: TileConfig,
    allApps: List<AppInfo>,
    appMap: Map<String, AppInfo>,
    onUpdate: (TileConfig) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var pickingSlotIndex by remember { mutableStateOf<Int?>(null) }

    SharpDialogFrame(title = stringResource(R.string.tile_settings_title), onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
        ) {
            Text(stringResource(R.string.tile_size_and_type), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TileKind.entries.forEach { kind ->
                    val selected = tile.kind == kind
                    Box(
                        modifier = Modifier
                            .background(if (selected) Color(0xFF001BE0) else Color(0xFF262626))
                            .border(1.dp, if (selected) Color.White else Color(0xFF444444))
                            .clickable {
                                val resizedSlots = List(kind.slotCount) { idx -> tile.slots.getOrNull(idx) }
                                onUpdate(tile.copy(kind = kind, slots = resizedSlots))
                            }
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Text(stringResource(kind.labelRes), color = Color.White, fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.tile_app_slots, tile.kind.slotCount), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (i in 0 until tile.kind.slotCount) {
                    val pkg = tile.slots.getOrNull(i)
                    val app = pkg?.let { appMap[it] }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF1E1E1E))
                            .border(1.dp, Color(0xFF444444))
                            .clickable { pickingSlotIndex = i }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("#${i + 1}", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp, modifier = Modifier.width(24.dp))
                        AppIconGraphic(app = app, size = 24.dp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = app?.label ?: stringResource(R.string.pick_app_placeholder),
                            color = if (app != null) Color.White else Color.White.copy(alpha = 0.5f),
                            fontSize = 13.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(stringResource(R.string.tile_color_label), color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                METRO_TILE_PALETTE.forEach { argb ->
                    val selected = tile.colorArgb == argb
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(Color(argb))
                            .border(if (selected) 2.dp else 0.5.dp, if (selected) Color.White else Color.Black)
                            .clickable { onUpdate(tile.copy(colorArgb = argb)) }
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                SharpButton(stringResource(R.string.move_up), onClick = onMoveUp, background = Color(0xFF333333), modifier = Modifier.weight(1f))
                SharpButton(stringResource(R.string.move_down), onClick = onMoveDown, background = Color(0xFF333333), modifier = Modifier.weight(1f))
                SharpButton(stringResource(R.string.delete), onClick = onDelete, background = Color(0xFF7A1C1C), modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            SharpButton(stringResource(R.string.done), onClick = onDismiss, background = Color(0xFF001BE0), modifier = Modifier.fillMaxWidth())
        }
    }

    val activeSlot = pickingSlotIndex
    if (activeSlot != null) {
        AppPickerDialog(
            allApps = allApps,
            onPick = { app ->
                val newSlots = tile.slots.toMutableList()
                while (newSlots.size <= activeSlot) newSlots.add(null)
                newSlots[activeSlot] = app.packageName
                onUpdate(tile.copy(slots = newSlots))
                pickingSlotIndex = null
            },
            onClear = {
                val newSlots = tile.slots.toMutableList()
                while (newSlots.size <= activeSlot) newSlots.add(null)
                newSlots[activeSlot] = null
                onUpdate(tile.copy(slots = newSlots))
                pickingSlotIndex = null
            },
            onDismiss = { pickingSlotIndex = null }
        )
    }
}

@Composable
fun AppContextDialog(
    app: AppInfo,
    isDesktop: Boolean,
    isPinnedTaskbar: Boolean,
    onLaunch: () -> Unit,
    onPinHome: () -> Unit,
    onTogglePinTaskbar: () -> Unit,
    onAppInfo: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit
) {
    SharpDialogFrame(title = app.label, onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .background(Color(app.accentColor ?: 0xFF00C853L)),
                    contentAlignment = Alignment.Center
                ) {
                    AppIconGraphic(app = app, size = 30.dp)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = if (app.isBuiltIn) stringResource(R.string.builtin_module_subtitle) else app.packageName,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            SharpButton(stringResource(R.string.open), onClick = { onLaunch(); onDismiss() }, background = Color(0xFF001BE0), modifier = Modifier.fillMaxWidth())
            SharpButton(
                stringResource(if (isDesktop) R.string.pin_to_start else R.string.pin_to_home),
                onClick = { onPinHome(); onDismiss() },
                modifier = Modifier.fillMaxWidth()
            )
            if (isDesktop) {
                SharpButton(
                    stringResource(if (isPinnedTaskbar) R.string.unpin_taskbar else R.string.pin_taskbar),
                    onClick = { onTogglePinTaskbar(); onDismiss() },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (!app.isBuiltIn) {
                SharpButton(stringResource(R.string.app_info), onClick = { onAppInfo(); onDismiss() }, background = Color(0xFF333333), modifier = Modifier.fillMaxWidth())
                SharpButton(stringResource(R.string.uninstall), onClick = { onUninstall(); onDismiss() }, background = Color(0xFF6E1818), modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
