package com.example.ui.desktop

import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.example.ui.theme.BroadcastCoral
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.ThermalAmber
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

fun appIconFor(type: DesktopAppType): ImageVector = when (type) {
    DesktopAppType.THIS_PC -> Icons.Default.Computer
    DesktopAppType.PACKAGE_INSTALLER -> Icons.Default.InstallMobile
    DesktopAppType.CHROME_BROWSER -> Icons.Default.Public
    DesktopAppType.YOUTUBE -> Icons.Default.PlayCircle
    DesktopAppType.APP_VAULT -> Icons.Default.Storefront
    DesktopAppType.FILE_MANAGER -> Icons.Default.Folder
    DesktopAppType.MEDIA_STUDIO -> Icons.Default.Movie
    DesktopAppType.DRIVER_INSPECTOR -> Icons.Default.Memory
    DesktopAppType.SHADER_LAB -> Icons.Default.AutoAwesome
    DesktopAppType.GAMING_HUD -> Icons.Default.Gamepad
    DesktopAppType.STREAM_STUDIO -> Icons.Default.Cast
    DesktopAppType.TERMINAL -> Icons.Default.Terminal
    DesktopAppType.TEXT_EDITOR -> Icons.Default.Description
    DesktopAppType.TASK_MANAGER -> Icons.Default.Speed
    DesktopAppType.SETTINGS -> Icons.Default.Settings
    DesktopAppType.WEB_APP -> Icons.Default.Language
}

fun appAccentFor(type: DesktopAppType): Color = when (type) {
    DesktopAppType.PACKAGE_INSTALLER -> MintEmerald
    DesktopAppType.THIS_PC -> Color.White
    DesktopAppType.CHROME_BROWSER -> Color.White
    DesktopAppType.YOUTUBE -> BroadcastCoral
    DesktopAppType.APP_VAULT -> MintEmerald
    DesktopAppType.FILE_MANAGER -> Color(0xFFD4D4D8)
    DesktopAppType.MEDIA_STUDIO -> Color.White
    DesktopAppType.DRIVER_INSPECTOR -> MintEmerald
    DesktopAppType.SHADER_LAB -> MintEmerald
    DesktopAppType.GAMING_HUD -> MintEmerald
    DesktopAppType.STREAM_STUDIO -> BroadcastCoral
    DesktopAppType.TERMINAL -> MintEmerald
    DesktopAppType.TEXT_EDITOR -> Color(0xFFD4D4D8)
    DesktopAppType.TASK_MANAGER -> MintEmerald
    DesktopAppType.SETTINGS -> Color(0xFFD4D4D8)
    DesktopAppType.WEB_APP -> Color.White
}

@Composable
fun DesktopShell(
    uiState: DesktopUiState,
    viewModel: DesktopViewModel,
    onRequestMediaProjection: () -> Unit,
    windowContent: @Composable (DesktopWindowInstance) -> Unit
) {
    val context = LocalContext.current

    BackHandler(
        enabled = uiState.contextMenu.visible ||
            uiState.startMenuOpen ||
            uiState.openWindows.any { !it.isMinimized }
    ) {
        when {
            uiState.contextMenu.visible -> viewModel.dismissContextMenu()
            uiState.startMenuOpen -> viewModel.closeStartMenu()
            else -> uiState.focusedWindowId?.let { viewModel.minimizeWindow(it) }
        }
    }

    val desktopCoreShortcuts = remember {
        listOf(
            DesktopShortcut("sc_pc", "This PC", DesktopAppType.THIS_PC),
            DesktopShortcut("sc_pkg", "Package Installer", DesktopAppType.PACKAGE_INSTALLER),
            DesktopShortcut("sc_yt", "YouTube", DesktopAppType.YOUTUBE),
            DesktopShortcut("sc_chrome", "Chrome", DesktopAppType.CHROME_BROWSER),
            DesktopShortcut("sc_gaming", "Gaming Engine", DesktopAppType.GAMING_HUD),
            DesktopShortcut("sc_stream", "Stream Studio", DesktopAppType.STREAM_STUDIO),
            DesktopShortcut("sc_settings", "Settings", DesktopAppType.SETTINGS)
        )
    }

    val menuShortcuts = remember {
        listOf(
            DesktopShortcut("sc_pc", "This PC", DesktopAppType.THIS_PC),
            DesktopShortcut("sc_pkg", "Package Installer", DesktopAppType.PACKAGE_INSTALLER),
            DesktopShortcut("sc_yt", "YouTube", DesktopAppType.YOUTUBE),
            DesktopShortcut("sc_chrome", "Chrome", DesktopAppType.CHROME_BROWSER),
            DesktopShortcut("sc_vault", "Games & APKs", DesktopAppType.APP_VAULT),
            DesktopShortcut("sc_files", "Vault Files", DesktopAppType.FILE_MANAGER),
            DesktopShortcut("sc_editor", "Media Studio", DesktopAppType.MEDIA_STUDIO),
            DesktopShortcut("sc_driver", "GPU & Drivers", DesktopAppType.DRIVER_INSPECTOR),
            DesktopShortcut("sc_shader", "Shader Lab", DesktopAppType.SHADER_LAB),
            DesktopShortcut("sc_gaming", "Gaming Engine", DesktopAppType.GAMING_HUD),
            DesktopShortcut("sc_stream", "Stream Studio", DesktopAppType.STREAM_STUDIO),
            DesktopShortcut("sc_term", "Terminal", DesktopAppType.TERMINAL),
            DesktopShortcut("sc_notes", "Notes Pad", DesktopAppType.TEXT_EDITOR),
            DesktopShortcut("sc_tasks", "Task Manager", DesktopAppType.TASK_MANAGER),
            DesktopShortcut("sc_settings", "Settings", DesktopAppType.SETTINGS)
        )
    }

    // Registered Games & Bottle APKs with real extracted icons appear directly on the Home desktop
    val gameShortcuts = remember(uiState.gameProfiles) {
        uiState.gameProfiles.map { game ->
            DesktopShortcut(
                id = "game_${game.id}_${game.packageName}",
                title = game.gameName,
                appType = DesktopAppType.PACKAGE_INSTALLER,
                packageName = game.packageName,
                iconPath = game.iconPath
            )
        }
    }

    val userPinnedShortcuts = remember(uiState.webApps) {
        uiState.webApps
            .filter { !it.isPreinstalled && it.pinnedToDesktop }
            .map { app ->
                DesktopShortcut(
                    id = "web_${app.id}",
                    title = app.title,
                    appType = DesktopAppType.WEB_APP,
                    webUrl = app.url
                )
            }
    }

    val youtubeMinimizedPlaying = uiState.preferences.youtubeBackgroundPlay &&
        uiState.openWindows.any { it.appType == DesktopAppType.YOUTUBE && it.isMinimized }
    var isLandscapeDesktop by remember { mutableStateOf(true) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .onPreviewKeyEvent { keyEvent ->
                val label = mapKeyLabel(keyEvent.key)
                if (label != null) {
                    when (keyEvent.type) {
                        KeyEventType.KeyDown -> {
                            viewModel.recordKeyPressed(label, true)
                            if (viewModel.handleHardwareShortcut(
                                    ctrl = keyEvent.isCtrlPressed,
                                    alt = keyEvent.isAltPressed,
                                    keyName = label
                                )
                            ) {
                                return@onPreviewKeyEvent true
                            }
                        }
                        KeyEventType.KeyUp -> {
                            viewModel.recordKeyPressed(label, false)
                        }
                    }
                }
                false
            }
    ) {
        // Pure Linux Mint Cinnamon Black & White Desktop Canvas (No photo wallpaper clutter)
        MintCinnamonMonochromeBackdrop()

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            DesktopTopBadgeBar(uiState = uiState)

            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type == PointerEventType.Press && event.buttons.isSecondaryPressed) {
                                    val pos = event.changes.firstOrNull()?.position
                                    if (pos != null) {
                                        viewModel.showContextMenu(pos.x, pos.y)
                                    }
                                }
                            }
                        }
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        viewModel.closeStartMenu()
                        viewModel.dismissContextMenu()
                    }
            ) {
                val canvasW = maxWidth
                val canvasH = maxHeight
                val isLandscape = canvasW > canvasH

                LaunchedEffect(canvasW, canvasH) {
                    isLandscapeDesktop = isLandscape
                    viewModel.updateViewportSize(canvasW, canvasH)
                }

                // Clean Desktop Icons Grid: Core Desktop Tools + Installed Bottle APKs + Pinned Web Apps
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = if (isLandscape) 82.dp else 86.dp),
                    contentPadding = PaddingValues(if (isLandscape) 10.dp else 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 10.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isLandscape) 8.dp else 10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(desktopCoreShortcuts + gameShortcuts + userPinnedShortcuts, key = { it.id }) { shortcut ->
                        DesktopIconTile(
                            shortcut = shortcut,
                            compact = isLandscape,
                            onClick = {
                                if (!shortcut.packageName.isNullOrBlank()) {
                                    viewModel.openBottleOrLaunch(shortcut.packageName, shortcut.title)
                                } else {
                                    viewModel.openOrFocusApp(
                                        appType = shortcut.appType,
                                        customTitle = shortcut.title,
                                        webUrl = shortcut.webUrl
                                    )
                                }
                            }
                        )
                    }
                }

                // Retained Windows Layer (minimized windows stay alive for YouTube audio & streams)
                uiState.openWindows.forEach { window ->
                    key(window.id) {
                        DesktopWindowFrame(
                            window = window,
                            isFocused = uiState.focusedWindowId == window.id && !window.isMinimized,
                            appIcon = appIconFor(window.appType),
                            appAccent = appAccentFor(window.appType),
                            maxWidthDp = canvasW,
                            maxHeightDp = canvasH,
                            onFocus = { viewModel.focusWindow(window.id) },
                            onMinimize = { viewModel.minimizeWindow(window.id) },
                            onToggleMaximize = { viewModel.toggleMaximizeWindow(window.id) },
                            onClose = { viewModel.closeWindow(window.id) },
                            onMove = { dx, dy -> viewModel.moveWindow(window.id, dx, dy) },
                            onResize = { dw, dh -> viewModel.resizeWindow(window.id, dw, dh) }
                        ) {
                            windowContent(window)
                        }
                    }
                }

                // Right-click Desktop Context Menu
                if (uiState.contextMenu.visible) {
                    DesktopRightClickMenu(
                        xPx = uiState.contextMenu.xPx,
                        yPx = uiState.contextMenu.yPx,
                        onDismiss = { viewModel.dismissContextMenu() },
                        onOpenThisPc = { viewModel.openOrFocusApp(DesktopAppType.THIS_PC) },
                        onOpenInstaller = { viewModel.openOrFocusApp(DesktopAppType.PACKAGE_INSTALLER) },
                        onOpenBrowser = { viewModel.openOrFocusApp(DesktopAppType.CHROME_BROWSER) },
                        onOpenStream = { viewModel.openOrFocusApp(DesktopAppType.STREAM_STUDIO) },
                        onRefresh = { viewModel.refreshTelemetryNow() },
                        onMinimizeAll = { viewModel.minimizeAllWindows() },
                        onOpenSettings = { viewModel.openOrFocusApp(DesktopAppType.SETTINGS) }
                    )
                }

                // Linux Mint Cinnamon Start Menu
                androidx.compose.animation.AnimatedVisibility(
                    visible = uiState.startMenuOpen,
                    enter = fadeIn() + slideInVertically { it / 4 },
                    exit = fadeOut() + slideOutVertically { it / 4 },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 10.dp, bottom = 6.dp, end = 10.dp)
                        .zIndex(900f)
                ) {
                    StartMenuPanel(
                        uiState = uiState,
                        shortcuts = menuShortcuts,
                        onSearchChange = { viewModel.updateStartMenuSearch(it) },
                        onLaunchShortcut = { sc ->
                            viewModel.openOrFocusApp(sc.appType, sc.title, sc.webUrl)
                        },
                        onLaunchWebApp = { app ->
                            val type = when {
                                app.url.contains("youtube.com") -> DesktopAppType.YOUTUBE
                                else -> DesktopAppType.WEB_APP
                            }
                            viewModel.openOrFocusApp(type, app.title, app.url)
                        },
                        onMinimizeAll = { viewModel.minimizeAllWindows() },
                        onToggleAccent = {
                            viewModel.setUseWindowsCyanAccent(!uiState.preferences.useWindowsCyanAccent)
                        }
                    )
                }

                // Desktop Toast Banner
                uiState.toast?.let { banner ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 10.dp, start = 16.dp, end = 16.dp)
                            .zIndex(999f),
                        shape = RoundedCornerShape(10.dp),
                        color = if (banner.isError) BroadcastCoral.copy(alpha = 0.94f) else CarbonPanel.copy(alpha = 0.96f),
                        border = BorderStroke(
                            1.dp,
                            if (banner.isError) Color.White.copy(alpha = 0.4f) else MaterialTheme.colorScheme.primary
                        ),
                        shadowElevation = 10.dp
                    ) {
                        Text(
                            text = banner.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Lightweight BOTTOM-ONLY Screencast Strip (Zero Side Overlays!)
            if (uiState.streamSession.isLive || uiState.streamSession.isScreencastActive) {
                BottomScreencastOverlayBar(
                    session = uiState.streamSession,
                    onRestoreWindow = { viewModel.openOrFocusApp(DesktopAppType.STREAM_STUDIO) },
                    onToggleMic = { viewModel.toggleStreamMicMute() },
                    onStop = { viewModel.stopLightweightStreamOverlay() }
                )
            }

            // Linux Mint Cinnamon-style Bottom Panel / Taskbar
            LinuxMintBottomPanel(
                uiState = uiState,
                isLandscape = isLandscapeDesktop,
                youtubeBgActive = youtubeMinimizedPlaying,
                onRestoreYouTube = { viewModel.openOrFocusApp(DesktopAppType.YOUTUBE) },
                onStartClick = { viewModel.toggleStartMenu() },
                onTaskbarWindowClick = { viewModel.toggleMinimizeFromTaskbar(it) },
                onQuickDriversClick = { viewModel.openOrFocusApp(DesktopAppType.DRIVER_INSPECTOR) },
                onQuickStreamClick = { viewModel.openOrFocusApp(DesktopAppType.STREAM_STUDIO) }
            )
        }
    }
}

@Composable
private fun MintCinnamonMonochromeBackdrop() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF15191F),
                        Color(0xFF080A0D),
                        ObsidianBase
                    )
                )
            )
    ) {
        // Minimalist Linux Mint Cinnamon Emblem Watermark in pure B&W + Mint Green
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension * 0.16f).coerceIn(48f, 120f)
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = Color(0x18FFFFFF),
                radius = radius,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = MintEmerald.copy(alpha = 0.08f),
                radius = radius * 0.84f,
                center = center
            )

            // Stylized Mint "lm" Cinnamon crest curve inside emblem
            val path = Path().apply {
                moveTo(center.x - radius * 0.36f, center.y - radius * 0.28f)
                lineTo(center.x - radius * 0.36f, center.y + radius * 0.25f)
                lineTo(center.x + radius * 0.34f, center.y + radius * 0.25f)
            }
            drawPath(
                path = path,
                color = Color(0x28FFFFFF),
                style = Stroke(width = 4.dp.toPx())
            )
            drawRect(
                color = MintEmerald.copy(alpha = 0.16f),
                topLeft = Offset(center.x - radius * 0.12f, center.y - radius * 0.16f),
                size = Size(radius * 0.42f, radius * 0.30f)
            )
        }
    }
}

@Composable
private fun DesktopTopBadgeBar(uiState: DesktopUiState) {
    val activeDrivers = uiState.driverPacks.count { it.isActive }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBase.copy(alpha = 0.94f))
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(MintEmerald)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "WELL ROXX • LINUX MINT",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "• $activeDrivers Drivers • ${uiState.preferences.activeShaderId} • ${uiState.preferences.engineResolution}@${uiState.preferences.engineTargetFps}",
                style = MaterialTheme.typography.labelSmall,
                color = MintEmerald,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (uiState.telemetry.hasExternalKeyboard) {
                HidPillBadge(icon = Icons.Default.Keyboard, label = "KB")
            }
            if (uiState.telemetry.hasExternalMouse) {
                HidPillBadge(icon = Icons.Default.Mouse, label = "MOUSE")
            }
            if (uiState.preferences.showFpsInTray) {
                Text(
                    text = "${uiState.liveFps} FPS",
                    style = MaterialTheme.typography.labelSmall,
                    color = MintEmerald
                )
            }
        }
    }
}

@Composable
private fun HidPillBadge(icon: ImageVector, label: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.12f))
            .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = "$label connected", tint = Color.White, modifier = Modifier.size(11.dp))
        Spacer(modifier = Modifier.width(3.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@Composable
private fun DesktopIconTile(
    shortcut: DesktopShortcut,
    compact: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val isHovered by interaction.collectIsHoveredAsState()
    val isGameShortcut = !shortcut.packageName.isNullOrBlank()
    val accent = if (isGameShortcut) MintEmerald else appAccentFor(shortcut.appType)
    val icon = if (isGameShortcut) Icons.Default.Gamepad else appIconFor(shortcut.appType)
    val extractedIconFile = shortcut.iconPath?.let { File(it) }?.takeIf { it.exists() }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (isHovered) CarbonPanel.copy(alpha = 0.85f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (isHovered) accent.copy(alpha = 0.85f) else Color.Transparent,
                shape = RoundedCornerShape(10.dp)
            )
            .hoverable(interaction)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .padding(vertical = if (compact) 6.dp else 9.dp, horizontal = 5.dp)
            .testTag("desktop_icon_${shortcut.id}"),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(if (compact) 42.dp else 48.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(CarbonPanel)
                .border(1.dp, accent.copy(alpha = 0.55f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            if (extractedIconFile != null) {
                AsyncImage(
                    model = extractedIconFile,
                    contentDescription = shortcut.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(11.dp))
                )
            } else {
                Icon(
                    imageVector = icon,
                    contentDescription = shortcut.title,
                    tint = accent,
                    modifier = Modifier.size(if (compact) 22.dp else 25.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = shortcut.title,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BottomScreencastOverlayBar(
    session: StreamSessionState,
    onRestoreWindow: () -> Unit,
    onToggleMic: () -> Unit,
    onStop: () -> Unit
) {
    val mins = session.elapsedSeconds / 60
    val secs = session.elapsedSeconds % 60
    val timerText = String.format(Locale.US, "%02d:%02d", mins, secs)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("bottom_screencast_bar"),
        color = ObsidianBase,
        border = BorderStroke(1.dp, if (session.isLive) BroadcastCoral.copy(alpha = 0.85f) else MintEmerald)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (session.isLive) BroadcastCoral else MintEmerald)
                )
                Text(
                    text = "CAST • ${session.activePlatform} • $timerText • ${session.activeResolution}@${session.activeFps}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(
                    imageVector = if (session.isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                    contentDescription = "Toggle Mic",
                    tint = if (session.isMicMuted) ThermalAmber else MintEmerald,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onToggleMic() }
                )
                Icon(
                    imageVector = Icons.Default.OpenInFull,
                    contentDescription = "Open Stream Studio",
                    tint = Color.White,
                    modifier = Modifier
                        .size(19.dp)
                        .clickable { onRestoreWindow() }
                )
                Icon(
                    imageVector = Icons.Default.Stop,
                    contentDescription = "Stop Screencast",
                    tint = BroadcastCoral,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { onStop() }
                )
            }
        }
    }
}

@Composable
private fun LinuxMintBottomPanel(
    uiState: DesktopUiState,
    isLandscape: Boolean,
    youtubeBgActive: Boolean,
    onRestoreYouTube: () -> Unit,
    onStartClick: () -> Unit,
    onTaskbarWindowClick: (String) -> Unit,
    onQuickDriversClick: () -> Unit,
    onQuickStreamClick: () -> Unit
) {
    var timeText by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            timeText = fmt.format(Date())
            delay(10_000L)
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isLandscape) 42.dp else 52.dp),
        color = CarbonPanel,
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val startInteraction = remember { MutableInteractionSource() }
            val startHovered by startInteraction.collectIsHoveredAsState()
            Row(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(
                        if (uiState.startMenuOpen || startHovered) {
                            MintEmerald.copy(alpha = 0.25f)
                        } else {
                            ObsidianBase
                        }
                    )
                    .border(
                        1.dp,
                        if (uiState.startMenuOpen) MintEmerald else SlateBorder,
                        RoundedCornerShape(7.dp)
                    )
                    .hoverable(startInteraction)
                    .pointerHoverIcon(PointerIcon.Hand)
                    .clickable { onStartClick() }
                    .padding(horizontal = 10.dp)
                    .testTag("start_menu_button"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.GridView,
                    contentDescription = "Menu",
                    tint = MintEmerald,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Menu",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Open & Minimized Taskbar Window Pills
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(uiState.openWindows, key = { it.id }) { win ->
                    val isFocused = uiState.focusedWindowId == win.id && !win.isMinimized
                    val accent = appAccentFor(win.appType)
                    Column(
                        modifier = Modifier
                            .height(32.dp)
                            .widthIn(min = 86.dp, max = 148.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                when {
                                    isFocused -> Color(0xFF1F242C)
                                    win.isMinimized -> Color(0xFF0A0C0F)
                                    else -> ObsidianBase
                                }
                            )
                            .border(
                                1.dp,
                                if (isFocused) MintEmerald else SlateBorder,
                                RoundedCornerShape(7.dp)
                            )
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { onTaskbarWindowClick(win.id) }
                            .padding(horizontal = 8.dp)
                            .testTag("taskbar_pill_${win.appType.name}"),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = appIconFor(win.appType),
                                contentDescription = win.title,
                                tint = accent,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = win.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (win.isMinimized) MaterialTheme.colorScheme.onSurfaceVariant else Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(2.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    when {
                                        isFocused -> MintEmerald
                                        win.isMinimized -> Color.White.copy(alpha = 0.4f)
                                        else -> SlateBorder
                                    }
                                )
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // System Tray
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(ObsidianBase)
                    .border(1.dp, SlateBorder, RoundedCornerShape(7.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                if (youtubeBgActive) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(5.dp))
                            .background(BroadcastCoral.copy(alpha = 0.22f))
                            .clickable { onRestoreYouTube() }
                            .padding(horizontal = 5.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = "YouTube Background Play Active",
                            tint = BroadcastCoral,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text("YT BG", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
                if (uiState.streamSession.isLive) {
                    Icon(
                        imageVector = Icons.Default.Cast,
                        contentDescription = "Screencast Active",
                        tint = BroadcastCoral,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onQuickStreamClick() }
                    )
                }
                Icon(
                    imageVector = Icons.Default.Memory,
                    contentDescription = "Hardware & Drivers",
                    tint = MintEmerald,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onQuickDriversClick() }
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (uiState.telemetry.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                        contentDescription = "Battery",
                        tint = MintEmerald,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${uiState.telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
                Text(
                    text = timeText.ifBlank { "12:00" },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun StartMenuPanel(
    uiState: DesktopUiState,
    shortcuts: List<DesktopShortcut>,
    onSearchChange: (String) -> Unit,
    onLaunchShortcut: (DesktopShortcut) -> Unit,
    onLaunchWebApp: (com.example.data.local.WebAppEntity) -> Unit,
    onMinimizeAll: () -> Unit,
    onToggleAccent: () -> Unit
) {
    val context = LocalContext.current
    val q = uiState.startMenuSearch.trim().lowercase()
    val filteredApps = shortcuts.filter {
        q.isBlank() || it.title.lowercase().contains(q) || it.appType.subtitle.lowercase().contains(q)
    }
    val filteredWebs = uiState.webApps.filter {
        q.isBlank() || it.title.lowercase().contains(q) || it.category.lowercase().contains(q)
    }

    val quotaBytes = uiState.preferences.parentQuotaMb * 1024L * 1024L
    val usedPct = if (quotaBytes > 0) (uiState.vaultUsedBytes.toFloat() / quotaBytes.toFloat()).coerceIn(0f, 1f) else 0f

    Surface(
        modifier = Modifier
            .widthIn(max = 390.dp)
            .fillMaxWidth(0.92f)
            .heightIn(max = 400.dp)
            .testTag("start_menu_panel"),
        shape = RoundedCornerShape(14.dp),
        color = GraphiteSurface.copy(alpha = 0.99f),
        border = BorderStroke(1.dp, MintEmerald.copy(alpha = 0.7f)),
        shadowElevation = 18.dp
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Well Roxx Creations",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White
                    )
                    Text(
                        text = "Linux Mint Cinnamon • B&W Edition",
                        style = MaterialTheme.typography.bodySmall,
                        color = MintEmerald
                    )
                }
                Text(
                    text = if (uiState.preferences.useWindowsCyanAccent) "Mint Green" else "Pure B&W",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.Black,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (uiState.preferences.useWindowsCyanAccent) MintEmerald else Color.White)
                        .clickable { onToggleAccent() }
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = uiState.startMenuSearch,
                onValueChange = onSearchChange,
                placeholder = { Text("Search apps, Bottles, drivers...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_menu_search")
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                item {
                    Text(
                        text = "SYSTEM, BOTTLES & STUDIO APPS",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(filteredApps, key = { it.id }) { sc ->
                    val accent = appAccentFor(sc.appType)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(CarbonPanel)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { onLaunchShortcut(sc) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(appIconFor(sc.appType), contentDescription = sc.title, tint = accent, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(sc.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text(sc.appType.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                if (filteredWebs.isNotEmpty()) {
                    item {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "ISOLATED WEB APPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(filteredWebs, key = { "sm_web_${it.id}" }) { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(ObsidianBase)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable { onLaunchWebApp(app) }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Language, contentDescription = app.title, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(app.title, style = MaterialTheme.typography.bodyMedium, color = Color.White, modifier = Modifier.weight(1f))
                            Text(app.category, style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(CarbonPanel)
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Parent Vault Storage", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        if (uiState.preferences.parentQuotaMb <= 0L) {
                            "${Formatter.formatShortFileSize(context, uiState.vaultUsedBytes)} / Unlimited"
                        } else {
                            "${Formatter.formatShortFileSize(context, uiState.vaultUsedBytes)} / ${uiState.preferences.parentQuotaMb} MB"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MintEmerald
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { usedPct },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = MintEmerald,
                    trackColor = ObsidianBase
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(CarbonPanel)
                        .clickable { onMinimizeAll() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Minimize, contentDescription = "Show Desktop", tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Show Desktop", style = MaterialTheme.typography.bodySmall, color = Color.White)
                }
                Text(
                    text = uiState.telemetry.deviceModel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        }
    }
}

@Composable
private fun DesktopRightClickMenu(
    xPx: Float,
    yPx: Float,
    onDismiss: () -> Unit,
    onOpenThisPc: () -> Unit,
    onOpenInstaller: () -> Unit,
    onOpenBrowser: () -> Unit,
    onOpenStream: () -> Unit,
    onRefresh: () -> Unit,
    onMinimizeAll: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        modifier = Modifier
            .offset { IntOffset(xPx.roundToInt().coerceAtLeast(8), yPx.roundToInt().coerceAtLeast(8)) }
            .width(220.dp)
            .zIndex(950f),
        shape = RoundedCornerShape(10.dp),
        color = CarbonPanel,
        border = BorderStroke(1.dp, MintEmerald.copy(alpha = 0.7f)),
        shadowElevation = 12.dp
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            ContextMenuItem(Icons.Default.Computer, "Open This PC") { onOpenThisPc(); onDismiss() }
            ContextMenuItem(Icons.Default.InstallMobile, "Open Package Installer") { onOpenInstaller(); onDismiss() }
            ContextMenuItem(Icons.Default.Public, "New Chrome Window") { onOpenBrowser(); onDismiss() }
            ContextMenuItem(Icons.Default.Cast, "Open Screencast Studio") { onOpenStream(); onDismiss() }
            ContextMenuItem(Icons.Default.Refresh, "Refresh Hardware & HID") { onRefresh(); onDismiss() }
            ContextMenuItem(Icons.Default.Minimize, "Minimize All Windows") { onMinimizeAll(); onDismiss() }
            ContextMenuItem(Icons.Default.Settings, "Desktop Settings") { onOpenSettings(); onDismiss() }
        }
    }
}

@Composable
private fun ContextMenuItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = MintEmerald, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodySmall, color = Color.White)
    }
}

private fun mapKeyLabel(key: Key): String? = when (key) {
    Key.W -> "W"
    Key.A -> "A"
    Key.S -> "S"
    Key.D -> "D"
    Key.R -> "R"
    Key.M -> "M"
    Key.Spacebar -> "SPACE"
    Key.ShiftLeft, Key.ShiftRight -> "SHIFT"
    Key.Tab -> "TAB"
    Key.Escape -> "ESC"
    Key.F11 -> "F11"
    Key.MetaLeft, Key.MetaRight -> "META"
    else -> null
}
