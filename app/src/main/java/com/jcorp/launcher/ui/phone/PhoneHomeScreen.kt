package com.jcorp.launcher.ui.phone

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jcorp.launcher.R
import com.jcorp.launcher.data.AppInfo
import com.jcorp.launcher.data.BuiltInWindowType
import com.jcorp.launcher.data.LauncherSettings
import com.jcorp.launcher.data.TileConfig
import com.jcorp.launcher.ui.components.AppPickerDialog
import com.jcorp.launcher.ui.components.CircleArrowIcon
import com.jcorp.launcher.ui.components.JCorpBackground
import com.jcorp.launcher.ui.components.SharpButton
import com.jcorp.launcher.ui.components.TileEditorDialog
import com.jcorp.launcher.ui.components.TileGridLayout
import com.jcorp.launcher.ui.components.UsernameDialog
import com.jcorp.launcher.ui.theme.JCorpColors

/**
 * Phone Home Screen matching Mockup 1:
 *  - Black + vibrant blue curved arc background
 *  - Top bar: bordered "Hello, {username}" box + grey "(->) All Apps" button
 *  - Scrollable 3-column Metro tile grid with wide, tall, large, square, and split tiles
 */
@Composable
fun PhoneHomeScreen(
    settings: LauncherSettings,
    tiles: List<TileConfig>,
    allApps: List<AppInfo>,
    appMap: Map<String, AppInfo>,
    onAllAppsClick: () -> Unit,
    onLaunchItem: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onUsernameSave: (String) -> Unit,
    onUpdateTile: (TileConfig) -> Unit,
    onMoveTile: (String, Int) -> Unit,
    onDeleteTile: (String) -> Unit,
    onAddTileForApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingTileId by remember { mutableStateOf<String?>(null) }
    var showUsernameDialog by remember { mutableStateOf(false) }
    var showAddTilePicker by remember { mutableStateOf(false) }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val scrollState = rememberScrollState()

    Box(modifier = modifier.fillMaxSize()) {
        JCorpBackground(accent = settings.wallpaperAccent, dimmed = false, isDesktop = false)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = statusBarTop + 8.dp)
                .padding(horizontal = 12.dp)
        ) {
            // Top bar matching Mockup 1: "Hello, {username}" + "-> All Apps"
            val userInteraction = remember { MutableInteractionSource() }
            val userPressed by userInteraction.collectIsPressedAsState()
            val userScale by animateFloatAsState(
                if (userPressed) 0.97f else 1f,
                spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
                label = "userBarScale"
            )
            val allAppsInteraction = remember { MutableInteractionSource() }
            val allAppsPressed by allAppsInteraction.collectIsPressedAsState()
            val allAppsScale by animateFloatAsState(
                if (allAppsPressed) 0.94f else 1f,
                spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium),
                label = "allAppsBtnScale"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .graphicsLayer { scaleX = userScale; scaleY = userScale }
                        .background(JCorpColors.BarDark)
                        .border(1.dp, JCorpColors.BarBorder)
                        .clickable(interactionSource = userInteraction, indication = null) { showUsernameDialog = true }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = stringResource(R.string.hello_user, settings.username),
                        color = Color.White,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier
                        .height(44.dp)
                        .graphicsLayer { scaleX = allAppsScale; scaleY = allAppsScale }
                        .background(JCorpColors.ButtonGrey)
                        .clickable(interactionSource = allAppsInteraction, indication = null, onClick = onAllAppsClick)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircleArrowIcon(pointsRight = true, size = 19.dp)
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = stringResource(R.string.all_apps),
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        maxLines = 1
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // Scrollable Metro tile grid
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(scrollState)
            ) {
                TileGridLayout(
                    tiles = tiles,
                    columns = 3,
                    spacing = 12.dp,
                    appMap = appMap,
                    tileStyle = settings.tileStyle,
                    onSlotClick = { tile, _, app ->
                        if (app != null) {
                            onLaunchItem(app.packageName)
                        } else {
                            editingTileId = tile.id
                        }
                    },
                    onTileLongPress = { tile ->
                        editingTileId = tile.id
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(18.dp))

                // Subtle bottom utility row for adding tiles or opening JCorp Settings
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = navBarBottom + 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SharpButton(
                        label = stringResource(R.string.add_tile),
                        onClick = { showAddTilePicker = true },
                        background = Color(0xAA1A1A1A),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, Color(0x66FFFFFF))
                    )
                    SharpButton(
                        label = stringResource(R.string.settings),
                        onClick = onOpenSettings,
                        background = Color(0xAA1A1A1A),
                        modifier = Modifier
                            .weight(1f)
                            .border(1.dp, Color(0x66FFFFFF))
                    )
                }
            }
        }
    }

    val editingTile = editingTileId?.let { id -> tiles.find { it.id == id } }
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

    if (showUsernameDialog) {
        UsernameDialog(
            currentName = settings.username,
            onSave = {
                onUsernameSave(it)
                showUsernameDialog = false
            },
            onDismiss = { showUsernameDialog = false }
        )
    }

    if (showAddTilePicker) {
        AppPickerDialog(
            allApps = allApps,
            onPick = { app ->
                onAddTileForApp(app.packageName)
                showAddTilePicker = false
            },
            onDismiss = { showAddTilePicker = false }
        )
    }
}

/**
 * Convenience helper for Phone mode to display a built-in window as a full screen overlay.
 */
@Composable
fun PhoneBuiltInModal(
    type: BuiltInWindowType,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A))
            .padding(top = statusBarTop, bottom = navBarBottom)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .background(Color.Black)
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(34.dp)
                    .background(JCorpColors.ButtonGrey)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                CircleArrowIcon(pointsRight = false, size = 18.dp)
            }
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(type.titleRes),
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            content()
        }
    }
}
