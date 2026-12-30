package com.jcorp.launcher.ui.desktop

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jcorp.launcher.R
import com.jcorp.launcher.data.AppInfo
import com.jcorp.launcher.data.AppLanguage
import com.jcorp.launcher.data.BuiltInWindowType
import com.jcorp.launcher.data.LauncherMode
import com.jcorp.launcher.data.LauncherSettings
import com.jcorp.launcher.data.TileStyle
import com.jcorp.launcher.data.WallpaperAccent
import com.jcorp.launcher.ui.components.AppIconGraphic
import com.jcorp.launcher.ui.components.BuiltInAppGlyph
import com.jcorp.launcher.ui.components.SharpButton
import com.jcorp.launcher.ui.theme.JCorpColors

@Composable
fun BuiltInWindowContent(
    type: BuiltInWindowType,
    settings: LauncherSettings,
    allApps: List<AppInfo>,
    onOpenWindow: (BuiltInWindowType) -> Unit,
    onLaunchApp: (AppInfo) -> Unit,
    onNotesChange: (String) -> Unit,
    onUsernameChange: (String) -> Unit,
    onModeChange: (LauncherMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onWallpaperAccentChange: (WallpaperAccent) -> Unit,
    onTileStyleChange: (TileStyle) -> Unit,
    onFreeformChange: (Boolean) -> Unit,
    onResetLayouts: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onSetDefaultLauncher: () -> Unit
) {
    when (type) {
        BuiltInWindowType.HUB -> HubWindowContent(
            settings = settings,
            appCount = allApps.size,
            onOpenWindow = onOpenWindow
        )
        BuiltInWindowType.EXPLORER -> ExplorerWindowContent(
            allApps = allApps,
            freeformEnabled = settings.freeformLaunch,
            onLaunchApp = onLaunchApp
        )
        BuiltInWindowType.NOTES -> NotesWindowContent(
            text = settings.notesText,
            onTextChange = onNotesChange
        )
        BuiltInWindowType.CALCULATOR -> CalculatorWindowContent()
        BuiltInWindowType.SETTINGS -> SettingsWindowContent(
            settings = settings,
            onUsernameChange = onUsernameChange,
            onModeChange = onModeChange,
            onLanguageChange = onLanguageChange,
            onWallpaperAccentChange = onWallpaperAccentChange,
            onTileStyleChange = onTileStyleChange,
            onFreeformChange = onFreeformChange,
            onResetLayouts = onResetLayouts,
            onOpenSystemSettings = onOpenSystemSettings,
            onSetDefaultLauncher = onSetDefaultLauncher
        )
    }
}

@Composable
private fun HubWindowContent(
    settings: LauncherSettings,
    appCount: Int,
    onOpenWindow: (BuiltInWindowType) -> Unit
) {
    val context = LocalContext.current
    val config = LocalConfiguration.current
    val sysInfo = remember {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalMb = memInfo.totalMem / (1024 * 1024)
        val availMb = memInfo.availMem / (1024 * 1024)

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100 / scale) else -1

        val abi = Build.SUPPORTED_ABIS.firstOrNull() ?: "unknown"
        Triple(abi, "$availMb / $totalMb MB", if (batteryPct >= 0) "$batteryPct%" else "—")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = stringResource(R.string.hello_user, settings.username),
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium
        )
        Text(
            text = "JCorp Launcher • Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            color = Color.White.copy(alpha = 0.72f),
            fontSize = 12.sp
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(stringResource(R.string.stat_arch), sysInfo.first, Modifier.weight(1f))
            StatTile(stringResource(R.string.stat_screen), "${config.screenWidthDp}×${config.screenHeightDp}dp", Modifier.weight(1f))
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatTile(stringResource(R.string.stat_ram), sysInfo.second, Modifier.weight(1f))
            StatTile(stringResource(R.string.stat_battery), sysInfo.third, Modifier.weight(1f))
            StatTile(stringResource(R.string.stat_apps), "$appCount", Modifier.weight(0.8f))
        }

        Spacer(Modifier.height(2.dp))
        Text(stringResource(R.string.quick_launch_windows), color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            QuickTile(BuiltInWindowType.EXPLORER, Color(0xFF00B0FF), onOpenWindow, Modifier.weight(1f))
            QuickTile(BuiltInWindowType.NOTES, Color(0xFF00C853), onOpenWindow, Modifier.weight(1f))
            QuickTile(BuiltInWindowType.CALCULATOR, Color(0xFF009688), onOpenWindow, Modifier.weight(1f))
            QuickTile(BuiltInWindowType.SETTINGS, Color(0xFF3949AB), onOpenWindow, Modifier.weight(1f))
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .background(Color(0x99000000))
            .border(0.75.dp, Color.White.copy(alpha = 0.25f))
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(label, color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp, maxLines = 1)
        Spacer(Modifier.height(2.dp))
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickTile(
    type: BuiltInWindowType,
    color: Color,
    onOpen: (BuiltInWindowType) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(60.dp)
            .background(color.copy(alpha = 0.88f))
            .clickable { onOpen(type) }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        BuiltInAppGlyph(type = type, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(4.dp))
        Text(stringResource(type.shortLabelRes), color = Color.White, fontSize = 11.sp, maxLines = 1)
    }
}

@Composable
private fun ExplorerWindowContent(
    allApps: List<AppInfo>,
    freeformEnabled: Boolean,
    onLaunchApp: (AppInfo) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(allApps, query) {
        if (query.isBlank()) allApps
        else allApps.filter { it.label.contains(query, ignoreCase = true) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .background(Color(0xBB000000))
                    .border(1.dp, JCorpColors.BarBorder)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                if (query.isEmpty()) {
                    Text(stringResource(R.string.search_apps_hint), color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
                }
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                    cursorBrush = SolidColor(Color.White),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Text(
                text = stringResource(if (freeformEnabled) R.string.windows_on else R.string.windows_off),
                color = if (freeformEnabled) Color(0xFF00E676) else Color.White.copy(alpha = 0.6f),
                fontSize = 11.sp
            )
        }

        Spacer(Modifier.height(10.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 86.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(filtered, key = { it.packageName }) { app ->
                Column(
                    modifier = Modifier
                        .background(Color(0x88000000))
                        .border(0.5.dp, Color.White.copy(alpha = 0.18f))
                        .clickable { onLaunchApp(app) }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(Color(app.accentColor ?: 0xFF00C853L)),
                        contentAlignment = Alignment.Center
                    ) {
                        AppIconGraphic(app = app, size = 30.dp)
                    }
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = app.label,
                        color = Color.White,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun NotesWindowContent(
    text: String,
    onTextChange: (String) -> Unit
) {
    val defaultText = stringResource(R.string.default_notes_text)
    val effectiveText = if (text.isEmpty()) defaultText else text
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8090909))
            .padding(12.dp)
    ) {
        BasicTextField(
            value = effectiveText,
            onValueChange = onTextChange,
            textStyle = TextStyle(
                color = Color.White,
                fontSize = 13.sp,
                lineHeight = 19.sp,
                fontFamily = FontFamily.SansSerif
            ),
            cursorBrush = SolidColor(Color(0xFF00E676)),
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
private fun CalculatorWindowContent() {
    val errorLabel = stringResource(R.string.calc_error)
    var display by remember { mutableStateOf("0") }
    var firstOperand by remember { mutableStateOf<Double?>(null) }
    var pendingOp by remember { mutableStateOf<String?>(null) }
    var resetNext by remember { mutableStateOf(false) }

    fun formatResult(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return errorLabel
        return if (value % 1.0 == 0.0 && kotlin.math.abs(value) < 1e12) {
            value.toLong().toString()
        } else {
            value.toString().take(12)
        }
    }

    fun press(key: String) {
        when (key) {
            "C" -> {
                display = "0"
                firstOperand = null
                pendingOp = null
                resetNext = false
            }
            "⌫" -> {
                display = if (display.length <= 1 || display == errorLabel) "0" else display.dropLast(1)
            }
            "+", "-", "×", "÷" -> {
                firstOperand = display.toDoubleOrNull() ?: 0.0
                pendingOp = key
                resetNext = true
            }
            "=" -> {
                val a = firstOperand
                val b = display.toDoubleOrNull()
                val op = pendingOp
                if (a != null && b != null && op != null) {
                    val res = when (op) {
                        "+" -> a + b
                        "-" -> a - b
                        "×" -> a * b
                        "÷" -> if (b == 0.0) Double.NaN else a / b
                        else -> b
                    }
                    display = formatResult(res)
                    firstOperand = null
                    pendingOp = null
                    resetNext = true
                }
            }
            "." -> {
                if (resetNext) {
                    display = "0."
                    resetNext = false
                } else if (!display.contains(".")) {
                    display += "."
                }
            }
            else -> {
                if (display == "0" || resetNext || display == errorLabel) {
                    display = key
                    resetNext = false
                } else if (display.length < 12) {
                    display += key
                }
            }
        }
    }

    val rows = listOf(
        listOf("C", "⌫", "÷"),
        listOf("7", "8", "9", "×"),
        listOf("4", "5", "6", "-"),
        listOf("1", "2", "3", "+"),
        listOf("0", ".", "=")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD0A0A0A))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .background(Color(0xFF000000))
                .border(1.dp, Color(0xFF444444))
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = display,
                color = Color.White,
                fontSize = 28.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
        }

        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { key ->
                    val weight = if (key == "0" || key == "C") 2f else 1f
                    val bg = when (key) {
                        "=" -> Color(0xFF001BE0)
                        "+", "-", "×", "÷" -> Color(0xFF2B2B2B)
                        "C" -> Color(0xFF5A1A1A)
                        else -> Color(0xFF1A1A1A)
                    }
                    val calcInteraction = remember { MutableInteractionSource() }
                    val calcPressed by calcInteraction.collectIsPressedAsState()
                    val calcScale by animateFloatAsState(
                        targetValue = if (calcPressed) 0.91f else 1f,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                        label = "calcKeyScale"
                    )
                    Box(
                        modifier = Modifier
                            .weight(weight)
                            .fillMaxSize()
                            .graphicsLayer { scaleX = calcScale; scaleY = calcScale }
                            .background(bg)
                            .border(0.5.dp, Color(0xFF3A3A3A))
                            .clickable(interactionSource = calcInteraction, indication = null) { press(key) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(key, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsWindowContent(
    settings: LauncherSettings,
    onUsernameChange: (String) -> Unit,
    onModeChange: (LauncherMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onWallpaperAccentChange: (WallpaperAccent) -> Unit,
    onTileStyleChange: (TileStyle) -> Unit,
    onFreeformChange: (Boolean) -> Unit,
    onResetLayouts: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onSetDefaultLauncher: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD0B0B0B))
            .verticalScroll(rememberScrollState())
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(stringResource(R.string.username_title), color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF181818))
                .border(1.dp, JCorpColors.BarBorder)
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            BasicTextField(
                value = settings.username,
                onValueChange = { onUsernameChange(it.take(24)) },
                singleLine = true,
                textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text(stringResource(R.string.language_label), color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AppLanguage.entries.forEach { lang ->
                val selected = settings.language == lang
                val label = if (lang == AppLanguage.SYSTEM) stringResource(R.string.language_system) else lang.nativeName
                val chipBg by animateColorAsState(
                    targetValue = if (selected) Color(0xFF001BE0) else Color(0xFF222222),
                    animationSpec = tween(180),
                    label = "langChipBg"
                )
                val chipBorder by animateColorAsState(
                    targetValue = if (selected) Color.White else Color(0xFF444444),
                    animationSpec = tween(180),
                    label = "langChipBorder"
                )
                Box(
                    modifier = Modifier
                        .background(chipBg)
                        .border(1.dp, chipBorder)
                        .clickable { onLanguageChange(lang) }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(label, color = Color.White, fontSize = 12.sp, maxLines = 1)
                }
            }
        }

        Text(stringResource(R.string.interface_mode), color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            LauncherMode.entries.forEach { mode ->
                val selected = settings.mode == mode
                Box(
                    modifier = Modifier
                        .background(if (selected) Color(0xFF001BE0) else Color(0xFF222222))
                        .border(1.dp, if (selected) Color.White else Color(0xFF444444))
                        .clickable { onModeChange(mode) }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(mode.labelRes), color = Color.White, fontSize = 12.sp, maxLines = 1)
                }
            }
        }
        if (settings.mode == LauncherMode.AUTO) {
            val context = LocalContext.current
            val config = LocalConfiguration.current
            val detected = remember(config) {
                com.jcorp.launcher.data.FormFactor.detectDeviceMode(context, config)
            }
            Text(
                text = stringResource(R.string.mode_auto_detected, stringResource(detected.labelRes)),
                color = Color(0xFF00E676),
                fontSize = 11.sp
            )
        }

        Text(stringResource(R.string.tile_style), color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            TileStyle.entries.forEach { style ->
                val selected = settings.tileStyle == style
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(if (selected) Color(0xFF001BE0) else Color(0xFF222222))
                        .border(1.dp, if (selected) Color.White else Color(0xFF444444))
                        .clickable { onTileStyleChange(style) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(stringResource(style.labelRes), color = Color.White, fontSize = 12.sp, maxLines = 1)
                }
            }
        }

        Text(stringResource(R.string.wallpaper_color), color = Color.White.copy(alpha = 0.72f), fontSize = 12.sp)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            WallpaperAccent.entries.forEach { accent ->
                val selected = settings.wallpaperAccent == accent
                Row(
                    modifier = Modifier
                        .background(if (selected) Color(0xFF262626) else Color(0xFF171717))
                        .border(if (selected) 1.5.dp else 0.75.dp, if (selected) Color.White else Color(0xFF444444))
                        .clickable { onWallpaperAccentChange(accent) }
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(14.dp).background(accent.primary))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(accent.labelRes), color = Color.White, fontSize = 11.sp)
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF161616))
                .border(0.75.dp, Color(0xFF333333))
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.freeform_title), color = Color.White, fontSize = 13.sp)
                Text(
                    stringResource(R.string.freeform_desc),
                    color = Color.White.copy(alpha = 0.55f),
                    fontSize = 10.sp
                )
            }
            Switch(
                checked = settings.freeformLaunch,
                onCheckedChange = onFreeformChange,
                colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF001BE0))
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            SharpButton(
                label = stringResource(R.string.set_default_launcher),
                onClick = onSetDefaultLauncher,
                background = Color(0xFF001BE0),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                SharpButton(
                    label = stringResource(R.string.android_settings),
                    onClick = onOpenSystemSettings,
                    background = Color(0xFF333333),
                    modifier = Modifier.weight(1f)
                )
                SharpButton(
                    label = stringResource(R.string.reset_tiles),
                    onClick = onResetLayouts,
                    background = Color(0xFF5A1A1A),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
