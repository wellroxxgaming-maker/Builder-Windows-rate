package com.example.ui.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.bridge.HardwareShaderBridge
import com.example.bridge.WellRoxxEngineBridge
import com.example.data.local.GameProfileEntity
import com.example.system.LiveGlslShaderPreview
import com.example.system.MobileShaderPreset
import com.example.ui.desktop.DesktopUiState
import com.example.ui.desktop.DesktopViewModel
import com.example.ui.theme.BroadcastCoral
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GamingGreen
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.ThermalAmber
import androidx.compose.ui.platform.LocalContext

@Composable
fun GamingHudWindow(
    uiState: DesktopUiState,
    viewModel: DesktopViewModel
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val profiles = uiState.gameProfiles
    var selectedIdx by remember { mutableIntStateOf(0) }
    val activeProfile = profiles.getOrNull(selectedIdx) ?: profiles.firstOrNull()

    var genSens by remember(activeProfile?.id) { mutableFloatStateOf((activeProfile?.generalSensitivity ?: 94).toFloat()) }
    var redDotSens by remember(activeProfile?.id) { mutableFloatStateOf((activeProfile?.redDotSensitivity ?: 88).toFloat()) }
    var mouseDpi by remember(activeProfile?.id) { mutableFloatStateOf((activeProfile?.mouseDpi ?: 800).toFloat()) }
    var crosshairStyle by remember(activeProfile?.id) { mutableStateOf(activeProfile?.crosshairStyle ?: "MINT_RING") }
    var targetRes by remember(activeProfile?.id, uiState.preferences.engineResolution) {
        mutableStateOf(activeProfile?.targetResolution ?: uiState.preferences.engineResolution)
    }
    var targetFps by remember(activeProfile?.id, uiState.preferences.engineTargetFps) {
        mutableIntStateOf(activeProfile?.targetFps ?: uiState.preferences.engineTargetFps)
    }
    var shaderId by remember(activeProfile?.id, uiState.preferences.activeShaderId) {
        mutableStateOf(activeProfile?.shaderId ?: uiState.preferences.activeShaderId)
    }

    var aimOffset by remember { mutableStateOf(Offset.Zero) }
    var lastTouchAction by remember { mutableStateOf("Touch or press WASD / Mouse Click to test") }
    var showAddDialog by remember { mutableStateOf(false) }

    val adbEnabled = remember(uiState.telemetry) { viewModel.isWirelessOrAdbEnabled() }
    val shizuku = uiState.shizukuStatus
    val activeShader = MobileShaderPreset.entries.firstOrNull { it.id == shaderId } ?: MobileShaderPreset.BLUE_HDR

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Xiaomi-Style Game Turbo Header & Mode Switcher
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF0A1426),
            border = BorderStroke(1.5.dp, ElectricCyan)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Speed, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Column {
                            Text("WELL ROXX GAME TURBO ENGINE", style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text(
                                "${uiState.liveFps} FPS • ${uiState.telemetry.batteryTempC}°C • $targetRes@${targetFps}FPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MintEmerald
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("BALANCED", "TURBO").forEach { mode ->
                            val active = uiState.preferences.enginePerformanceMode == mode
                            Text(
                                text = mode,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) ObsidianBase else Color.White,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) MintEmerald else CarbonPanel)
                                    .clickable { viewModel.setEnginePerformanceMode(mode) }
                                    .padding(horizontal = 8.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Game Selector + Add Any Game
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    profiles.forEachIndexed { idx, profile ->
                        val selected = idx == selectedIdx
                        Text(
                            text = profile.gameName,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (selected) ObsidianBase else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) MintEmerald else CarbonPanel)
                                .clickable { selectedIdx = idx }
                                .padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                    OutlinedButton(onClick = { showAddDialog = true }) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("Any Game")
                    }
                }
            }
        }

        // Resolution (320p -> 1080p), 30/60 FPS & Pre-Installed Mobile Shaders
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CarbonPanel,
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                Text("Resolution (320p–1080p) & 30 / 60 FPS Engine", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("320p", "480p", "540p", "720p", "1080p").forEach { res ->
                        val active = targetRes == res
                        Text(
                            text = res,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianBase else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) MintEmerald else ObsidianBase)
                                .clickable {
                                    targetRes = res
                                    viewModel.setEngineResolutionAndFps(res, targetFps)
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                    listOf(30, 60).forEach { fpsOpt ->
                        val active = targetFps == fpsOpt
                        Text(
                            text = "${fpsOpt}FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianBase else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) ElectricCyan else ObsidianBase)
                                .clickable {
                                    targetFps = fpsOpt
                                    viewModel.setEngineResolutionAndFps(targetRes, fpsOpt)
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Pre-Installed Game Shaders", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                }
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MobileShaderPreset.entries.forEach { preset ->
                        val active = preset.id == shaderId
                        Text(
                            text = preset.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianBase else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) MintEmerald else ObsidianBase)
                                .clickable {
                                    shaderId = preset.id
                                    viewModel.setActiveShaderId(preset.id)
                                    val pkg = activeProfile?.packageName ?: "com.dts.freefireth"
                                    viewModel.applyHardwareShaderAndTuning(
                                        packageName = pkg,
                                        shaderId = preset.id,
                                        resolution = targetRes,
                                        fps = targetFps,
                                        performanceMode = uiState.preferences.enginePerformanceMode
                                    )
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                // Direct Hardware OpenGL ES 2.0 Live Shader Surface Preview
                LiveGlslShaderPreview(
                    preset = activeShader,
                    targetFps = targetFps,
                    resolutionLabel = targetRes,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(74.dp)
                        .clip(RoundedCornerShape(8.dp))
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.runGamingBoost() },
                        modifier = Modifier.weight(1f).testTag("gaming_boost_button")
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = ThermalAmber, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Boost RAM")
                    }
                    if (activeProfile != null) {
                        Button(
                            onClick = { viewModel.executeShizukuBottleLaunch(activeProfile.packageName, activeProfile.gameName) },
                            colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = ObsidianBase),
                            modifier = Modifier.weight(1f).testTag("launch_game_button")
                        ) {
                            Icon(Icons.Default.Launch, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Play ${activeProfile.gameName}")
                        }
                    }
                }
            }
        }

        // Touch & Keyboard/Mouse HUD Test Arena with Active Shader Overlay
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .testTag("gaming_hud_arena"),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF060B14),
            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.6f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(activeShader.overlayColorHex))
                    .pointerInput(uiState.activeDriverTuning) {
                        val mult = uiState.activeDriverTuning.mouseDpiScale * uiState.activeDriverTuning.touchAimMultiplier
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            aimOffset = Offset(
                                (aimOffset.x + dragAmount.x * mult).coerceIn(-90f, 90f),
                                (aimOffset.y + dragAmount.y * mult).coerceIn(-55f, 55f)
                            )
                            lastTouchAction = "Aim (${aimOffset.x.toInt()}, ${aimOffset.y.toInt()}) • $targetRes@${targetFps}"
                        }
                    }
                    .pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.type == PointerEventType.Press) {
                                    lastTouchAction = "Touch / Pointer Fire Triggered"
                                }
                            }
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val c = center + aimOffset
                    when (crosshairStyle) {
                        "MINT_RING" -> {
                            drawCircle(MintEmerald, radius = 18f, center = c, style = Stroke(width = 3f))
                            drawCircle(ElectricCyan, radius = 4f, center = c)
                        }
                        "CROSS" -> {
                            drawLine(MintEmerald, c - Offset(20f, 0f), c - Offset(6f, 0f), strokeWidth = 3f)
                            drawLine(MintEmerald, c + Offset(6f, 0f), c + Offset(20f, 0f), strokeWidth = 3f)
                            drawLine(MintEmerald, c - Offset(0f, 20f), c - Offset(0f, 6f), strokeWidth = 3f)
                            drawLine(MintEmerald, c + Offset(0f, 6f), c + Offset(0f, 20f), strokeWidth = 3f)
                        }
                        else -> drawCircle(BroadcastCoral, radius = 6f, center = c)
                    }
                }

                Column(
                    modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    HudKeyCap("W", uiState.activeKeysPressed.contains("W")) { lastTouchAction = "Move [W]" }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        HudKeyCap("A", uiState.activeKeysPressed.contains("A")) { lastTouchAction = "Left [A]" }
                        HudKeyCap("S", uiState.activeKeysPressed.contains("S")) { lastTouchAction = "Back [S]" }
                        HudKeyCap("D", uiState.activeKeysPressed.contains("D")) { lastTouchAction = "Right [D]" }
                    }
                }

                Row(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HudKeyCap("R", uiState.activeKeysPressed.contains("R")) { lastTouchAction = "Reload [R]" }
                    HudKeyCap("SPC", uiState.activeKeysPressed.contains("SPACE")) { lastTouchAction = "Jump [SPACE]" }
                    HudKeyCap("FIRE", false, accent = BroadcastCoral) { lastTouchAction = "Fire [Touch / LMB]" }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(Color(0xBB05070B), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Keyboard,
                        contentDescription = null,
                        tint = if (uiState.telemetry.hasExternalKeyboard) MintEmerald else Color.Gray,
                        modifier = Modifier.size(13.dp)
                    )
                    Icon(
                        Icons.Default.Mouse,
                        contentDescription = null,
                        tint = if (uiState.telemetry.hasExternalMouse) MintEmerald else Color.Gray,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(lastTouchAction, style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                }
            }
        }

        // Xiaomi Security Center Replacement, Shizuku & Companion App ADB Hook Bridge Card
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CarbonPanel,
            border = BorderStroke(1.dp, if (shizuku.isReadyForDirectExec) MintEmerald else ElectricCyan.copy(alpha = 0.5f))
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Xiaomi Security Override & Shizuku Bridge", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text(
                        when {
                            shizuku.isReadyForDirectExec -> "SHIZUKU UID=${shizuku.serverUid}"
                            shizuku.isBinderAlive -> "AUTH SHIZUKU"
                            adbEnabled -> "ADB ON"
                            else -> "ADB OFF"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (shizuku.isReadyForDirectExec || adbEnabled) GamingGreen else ThermalAmber
                    )
                }
                Text(
                    "Connect Shizuku Manager or use exported Companion App IPC (`${context.packageName}.engine.bridge`) to replace MIUI/HyperOS Game Turbo with Well Roxx Gaming Engine and apply live Vulkan/OpenGL shader & FPS hooks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Button(
                        onClick = { viewModel.authorizeShizuku() },
                        colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = Color.Black)
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (shizuku.isReadyForDirectExec) "Shizuku Ready" else "Authorize Shizuku")
                    }
                    OutlinedButton(
                        onClick = {
                            val pkg = activeProfile?.packageName ?: "com.dts.freefireth"
                            viewModel.executeXiaomiSecurityOverride(pkg, includeDisableJoyose = false)
                        }
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Xiaomi Security Override")
                    }
                    OutlinedButton(
                        onClick = {
                            val pkg = activeProfile?.packageName ?: "com.dts.freefireth"
                            viewModel.applyHardwareShaderAndTuning(
                                packageName = pkg,
                                shaderId = shaderId,
                                resolution = targetRes,
                                fps = targetFps,
                                performanceMode = uiState.preferences.enginePerformanceMode
                            )
                        }
                    ) {
                        Text("Push Shader Hook")
                    }
                    OutlinedButton(onClick = { viewModel.resetHardwareDisplayHooks() }) {
                        Text("Reset Display")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = { viewModel.openWirelessDebuggingSettings() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.DeveloperMode, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Wireless ADB")
                    }
                    OutlinedButton(
                        onClick = { viewModel.openXiaomiSecurityCenter() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("MIUI Security")
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(
                        onClick = {
                            val pkg = activeProfile?.packageName ?: "com.dts.freefireth"
                            val script = WellRoxxEngineBridge.buildXiaomiSecurityOverrideScript(
                                wellRoxxPackage = context.packageName,
                                targetGamePackage = pkg,
                                shader = activeShader,
                                resolution = targetRes,
                                fps = targetFps,
                                performanceMode = uiState.preferences.enginePerformanceMode,
                                includeDisableMiuiSecurity = true
                            )
                            clipboard.setText(AnnotatedString(script))
                            viewModel.showToast("Copied Full Xiaomi Override + Shader ADB Script")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Copy Xiaomi Hook Script")
                    }
                    OutlinedButton(
                        onClick = {
                            val contract = WellRoxxEngineBridge.buildCompanionContractSummary(context.packageName)
                            clipboard.setText(AnnotatedString(contract))
                            viewModel.showToast("Copied Companion App IPC Contract")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Copy Companion IPC")
                    }
                }
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ObsidianBase,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Text(
                        text = shizuku.lastCommandLog,
                        style = MaterialTheme.typography.labelSmall,
                        color = MintEmerald,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    )
                }
            }
        }

        // Sensitivity & Free Fire Custom Mouse Setup (Free Fire + Mouse Only)
        val isFreeFireSelected = activeProfile?.packageName?.contains("freefire", ignoreCase = true) == true
        val mouseSetupActive = isFreeFireSelected && (uiState.preferences.freeFireMouseEnabled || uiState.telemetry.hasExternalMouse)

        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CarbonPanel,
            border = BorderStroke(1.dp, if (mouseSetupActive) ElectricCyan else SlateBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isFreeFireSelected) "Touch & Free Fire Custom Mouse" else "Touch Sensitivity & Crosshair",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White
                        )
                        if (isFreeFireSelected) {
                            Text(
                                "Activates custom mouse DPI only when playing Free Fire with a mouse",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (isFreeFireSelected) {
                        Text(
                            text = if (uiState.preferences.freeFireMouseEnabled) "MOUSE ON" else "TOUCH ONLY",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (uiState.preferences.freeFireMouseEnabled) ObsidianBase else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (uiState.preferences.freeFireMouseEnabled) ElectricCyan else ObsidianBase)
                                .clickable {
                                    viewModel.setFreeFireMouseEnabled(!uiState.preferences.freeFireMouseEnabled)
                                }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                HudSlider("General Touch Sensitivity", genSens.toInt(), genSens, 10f..100f) { genSens = it }
                HudSlider("Red Dot Sensitivity", redDotSens.toInt(), redDotSens, 10f..100f) { redDotSens = it }
                if (mouseSetupActive) {
                    HudSlider("Free Fire Custom Mouse DPI", mouseDpi.toInt(), mouseDpi, 400f..3200f) { mouseDpi = it }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf("MINT_RING" to "Blue Ring", "CROSS" to "Cross", "DOT" to "Dot").forEach { (id, label) ->
                        val active = crosshairStyle == id
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianBase else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) ElectricCyan else ObsidianBase)
                                .clickable { crosshairStyle = id }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    if (activeProfile != null) {
                        Button(
                            onClick = {
                                viewModel.saveGameProfile(
                                    activeProfile.copy(
                                        generalSensitivity = genSens.toInt(),
                                        redDotSensitivity = redDotSens.toInt(),
                                        mouseDpi = mouseDpi.toInt(),
                                        crosshairStyle = crosshairStyle,
                                        shaderId = shaderId,
                                        targetResolution = targetRes,
                                        targetFps = targetFps
                                    )
                                )
                            }
                        ) { Text("Save") }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var newName by remember { mutableStateOf("") }
        var newPkg by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Any Game to Engine") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Game Name") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newPkg,
                        onValueChange = { newPkg = it },
                        label = { Text("Package ID (e.g. com.game.pkg)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newName.isNotBlank() && newPkg.isNotBlank()) {
                            viewModel.saveGameProfile(
                                GameProfileEntity(
                                    gameName = newName.trim(),
                                    packageName = newPkg.trim(),
                                    generalSensitivity = 92,
                                    redDotSensitivity = 86,
                                    mouseDpi = 800,
                                    crosshairStyle = "MINT_RING",
                                    shaderId = shaderId,
                                    targetResolution = targetRes,
                                    targetFps = targetFps,
                                    hudLayoutJson = "{}"
                                )
                            )
                            showAddDialog = false
                        }
                    }
                ) { Text("Add") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HudKeyCap(
    label: String,
    pressed: Boolean,
    accent: Color = MintEmerald,
    onTap: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = if (label.length > 2) 48.dp else 36.dp, height = 36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(if (pressed) accent else Color(0xCC111827))
            .border(1.5.dp, accent, RoundedCornerShape(8.dp))
            .clickable { onTap() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (pressed) ObsidianBase else Color.White
        )
    }
}

@Composable
private fun HudSlider(
    title: String,
    displayVal: Int,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("$displayVal", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
        }
        Slider(value = value, onValueChange = onValueChange, valueRange = range)
    }
}
