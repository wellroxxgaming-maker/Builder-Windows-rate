package com.example.ui.apps

import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.system.LiveGlslShaderPreview
import com.example.system.MobileShaderPreset
import com.example.ui.desktop.DesktopAppType
import com.example.ui.desktop.DesktopUiState
import com.example.ui.desktop.DesktopViewModel
import com.example.ui.theme.BroadcastCoral
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.ThermalAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun ThisPcWindow(
    uiState: DesktopUiState,
    viewModel: DesktopViewModel
) {
    val context = LocalContext.current
    val tel = uiState.telemetry
    val quotaBytes = uiState.preferences.parentQuotaMb * 1024L * 1024L
    val vaultPct = if (quotaBytes > 0) (uiState.vaultUsedBytes.toFloat() / quotaBytes.toFloat()).coerceIn(0f, 1f) else 0f
    val devUsedGb = (tel.deviceTotalGb - tel.deviceFreeGb).coerceAtLeast(0f)
    val devPct = if (tel.deviceTotalGb > 0f) (devUsedGb / tel.deviceTotalGb).coerceIn(0f, 1f) else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Computer, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("This PC — Well Roxx Workstation", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("${tel.deviceModel} • ${tel.androidVersion}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                }
            }
        }

        // Virtual Drives (Windows style C:, D:, E:, Z:)
        item {
            Text("DEVICES AND DRIVES", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DriveCard(
                    letter = "C:",
                    title = "WellRoxx System & Vault",
                    subtitle = "${Formatter.formatShortFileSize(context, uiState.vaultUsedBytes)} used of ${uiState.preferences.parentQuotaMb} MB quota (Isolated)",
                    progress = vaultPct,
                    accent = MintEmerald,
                    onClick = { viewModel.openOrFocusApp(DesktopAppType.FILE_MANAGER) }
                )
                DriveCard(
                    letter = "D:",
                    title = "APK & Games Library",
                    subtitle = "${uiState.vaultItems.count { it.category == "APKS" }} APK packages • ${uiState.gameProfiles.size} Game Profiles",
                    progress = 0.35f,
                    accent = ElectricCyan,
                    onClick = { viewModel.openOrFocusApp(DesktopAppType.APP_VAULT) }
                )
                DriveCard(
                    letter = "E:",
                    title = "Media, Edits & Streams",
                    subtitle = "${uiState.vaultItems.count { it.category in listOf("MEDIA", "EDITS", "STREAMS") }} files inside Parent Vault",
                    progress = 0.25f,
                    accent = ThermalAmber,
                    onClick = { viewModel.openOrFocusApp(DesktopAppType.MEDIA_STUDIO) }
                )
                DriveCard(
                    letter = "Z:",
                    title = "Host Device Storage (Read-Only Telemetry)",
                    subtitle = String.format(Locale.US, "%.1f GB free of %.1f GB", tel.deviceFreeGb, tel.deviceTotalGb),
                    progress = devPct,
                    accent = Color(0xFF64748B),
                    onClick = { viewModel.openOrFocusApp(DesktopAppType.DRIVER_INSPECTOR) }
                )
            }
        }

        // Quick PC Tools
        item {
            Text("QUICK WORKSTATION TOOLS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickFolderChip("Mint Terminal", Icons.Default.Terminal) { viewModel.openOrFocusApp(DesktopAppType.TERMINAL) }
                QuickFolderChip("GPU Shaders", Icons.Default.AutoAwesome) { viewModel.openOrFocusApp(DesktopAppType.SHADER_LAB) }
                QuickFolderChip("Task Manager", Icons.Default.Memory) { viewModel.openOrFocusApp(DesktopAppType.TASK_MANAGER) }
                QuickFolderChip("Gaming Engine", Icons.Default.Gamepad) { viewModel.openOrFocusApp(DesktopAppType.GAMING_HUD) }
            }
        }

        // Connected Hardware Peripherals
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("HARDWARE & PERIPHERALS", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Keyboard, contentDescription = null, tint = if (tel.hasExternalKeyboard) MintEmerald else Color.Gray, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (tel.hasExternalKeyboard) "Keyboard Connected" else "No External KB", style = MaterialTheme.typography.bodySmall, color = Color.White)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Mouse, contentDescription = null, tint = if (tel.hasExternalMouse) MintEmerald else Color.Gray, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (tel.hasExternalMouse) "Mouse Connected" else "No External Mouse", style = MaterialTheme.typography.bodySmall, color = Color.White)
                        }
                    }
                    Text("GPU: ${tel.gpuRenderer} • ${tel.vulkanLevel}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun DriveCard(
    letter: String,
    title: String,
    subtitle: String,
    progress: Float,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = CarbonPanel,
        border = BorderStroke(1.dp, SlateBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(letter, style = MaterialTheme.typography.titleSmall, color = accent)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(5.dp))
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                    color = accent,
                    trackColor = ObsidianBase
                )
            }
        }
    }
}

@Composable
private fun QuickFolderChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CarbonPanel)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = MintEmerald, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}

@Composable
fun MintTerminalWindow(
    uiState: DesktopUiState,
    viewModel: DesktopViewModel
) {
    val context = LocalContext.current
    val lines = remember {
        mutableStateListOf(
            "Well Roxx Creations OS [Linux Mint Cinnamon / Android Hybrid]",
            "Type 'help' for available commands (neofetch, ls, gpuinfo, fps, shaders, hid, boost, clear)."
        )
    }
    var commandInput by remember { mutableStateOf("") }

    fun executeCommand(raw: String) {
        val cmd = raw.trim()
        if (cmd.isEmpty()) return
        lines.add("wellroxx@desktop:~$ $cmd")
        val tel = uiState.telemetry
        when (cmd.lowercase()) {
            "clear" -> lines.clear()
            "help" -> {
                lines.add("Commands: neofetch | uname -a | ls | vault | gpuinfo | fps | hid | shaders | boost | open <app> | clear")
            }
            "neofetch" -> {
                lines.add("   __        ______  __  __   Well Roxx Creations OS")
                lines.add("   \\ \\      / /  _ \\ \\ \\/ /   Host: ${tel.deviceModel}")
                lines.add("    \\ \\ /\\ / /| |_) | \\  /    Kernel: ${tel.androidVersion}")
                lines.add("     \\ V  V / |  _ <  /  \\    GPU: ${tel.gpuRenderer}")
                lines.add("      \\_/\\_/  |_| \\_\\/_/\\_\\   Resolution: ${uiState.preferences.engineResolution}@${uiState.preferences.engineTargetFps}fps")
                lines.add("   RAM: ${tel.usedRamMb}MB / ${tel.totalRamMb}MB | Shader: ${uiState.preferences.activeShaderId}")
            }
            "uname -a" -> lines.add("Linux wellroxx-mint 6.x ${tel.cpuAbis} WellRoxxOS")
            "gpuinfo" -> {
                lines.add("Renderer: ${tel.gpuRenderer} (${tel.gpuVendor})")
                lines.add("OpenGL: ${tel.glVersion} | Vulkan: ${tel.vulkanLevel}")
            }
            "fps" -> lines.add("Live FPS: ${uiState.liveFps} | Display Hz: ${tel.refreshRateHz} | Engine Cap: ${uiState.preferences.engineTargetFps}")
            "shaders" -> lines.add("Active Mobile GLSL Shader: ${uiState.preferences.activeShaderId} (320p-1080p capable)")
            "hid" -> {
                if (tel.hidDevices.isEmpty()) lines.add("No external HID Keyboard/Mouse connected.")
                else tel.hidDevices.forEach { lines.add("HID [${it.typeLabel}] ${it.name} VID:${it.vendorId}") }
            }
            "ls", "vault" -> {
                lines.add("Parent Vault: ${Formatter.formatShortFileSize(context, uiState.vaultUsedBytes)} / ${uiState.preferences.parentQuotaMb} MB")
                if (uiState.vaultItems.isEmpty()) lines.add("  (empty vault)")
                else uiState.vaultItems.take(15).forEach { lines.add("  [${it.category}] ${it.name} (${Formatter.formatShortFileSize(context, it.sizeBytes)})") }
            }
            "boost" -> {
                viewModel.runGamingBoost()
                lines.add("Running cache purge & hardware telemetry refresh...")
            }
            else -> {
                if (cmd.lowercase().startsWith("open ")) {
                    val target = cmd.drop(5).trim().lowercase()
                    when {
                        target.contains("chrome") -> viewModel.openOrFocusApp(DesktopAppType.CHROME_BROWSER)
                        target.contains("youtube") -> viewModel.openOrFocusApp(DesktopAppType.YOUTUBE)
                        target.contains("pc") -> viewModel.openOrFocusApp(DesktopAppType.THIS_PC)
                        target.contains("shader") -> viewModel.openOrFocusApp(DesktopAppType.SHADER_LAB)
                        target.contains("game") -> viewModel.openOrFocusApp(DesktopAppType.GAMING_HUD)
                        target.contains("stream") -> viewModel.openOrFocusApp(DesktopAppType.STREAM_STUDIO)
                        else -> lines.add("Unknown app '$target'")
                    }
                    lines.add("Launched $target")
                } else {
                    lines.add("bash: $cmd: command not found (try 'help')")
                }
            }
        }
        commandInput = ""
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF030508))
            .padding(10.dp)
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items(lines) { line ->
                Text(
                    text = line,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (line.startsWith("wellroxx@")) MintEmerald else Color(0xFFCBD5E1)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(
                value = commandInput,
                onValueChange = { commandInput = it },
                placeholder = { Text("Enter command (e.g. neofetch)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { executeCommand(commandInput) }),
                modifier = Modifier.weight(1f).testTag("terminal_input")
            )
            Button(onClick = { executeCommand(commandInput) }) {
                Text("Run")
            }
        }
    }
}

@Composable
fun TextEditorWindow(
    viewModel: DesktopViewModel
) {
    val scope = rememberCoroutineScope()
    var fileName by remember { mutableStateOf("notes_wellroxx.txt") }
    var bodyText by remember { mutableStateOf("# Well Roxx Creations Notes\n\n- Resolution Target: 720p @ 60 FPS\n- Saved inside Parent Vault/edits\n") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = fileName,
                onValueChange = { fileName = it },
                label = { Text("Filename (.txt / .json / .cfg)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    scope.launch {
                        val safe = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "note.txt" }
                        val dir = viewModel.repository.categoryDir("EDITS")
                        val file = File(dir, safe)
                        withContext(Dispatchers.IO) {
                            dir.mkdirs()
                            file.writeText(bodyText)
                        }
                        viewModel.registerEditedFile(file, "EDITS", "text/plain")
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = ObsidianBase)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Save")
            }
        }
        OutlinedTextField(
            value = bodyText,
            onValueChange = { bodyText = it },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            textStyle = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
fun TaskManagerWindow(
    uiState: DesktopUiState,
    viewModel: DesktopViewModel
) {
    val tel = uiState.telemetry
    val ramPct = if (tel.totalRamMb > 0) (tel.usedRamMb.toFloat() / tel.totalRamMb.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CarbonPanel,
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("RAM: ${tel.usedRamMb} / ${tel.totalRamMb} MB", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Text("${uiState.liveFps} FPS • ${tel.cpuCores} Cores", style = MaterialTheme.typography.labelMedium, color = MintEmerald)
                }
                LinearProgressIndicator(
                    progress = { ramPct },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = MintEmerald,
                    trackColor = ObsidianBase
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    OutlinedButton(onClick = { viewModel.runGamingBoost() }) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = ThermalAmber, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Clean Temp Memory")
                    }
                }
            }
        }

        Text("ACTIVE WINDOWS (${uiState.openWindows.size})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(uiState.openWindows, key = { it.id }) { win ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CarbonPanel,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(win.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text(
                                if (win.isMinimized) "Minimized (Running in background)" else "Active Window",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (win.isMinimized) ThermalAmber else MintEmerald
                            )
                        }
                        OutlinedButton(onClick = { viewModel.focusWindow(win.id) }) {
                            Text("Focus")
                        }
                        IconButton(onClick = { viewModel.closeWindow(win.id) }) {
                            Icon(Icons.Default.Close, contentDescription = "End Task", tint = BroadcastCoral)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShaderLabWindow(
    uiState: DesktopUiState,
    viewModel: DesktopViewModel
) {
    val activeShader = MobileShaderPreset.entries.firstOrNull { it.id == uiState.preferences.activeShaderId }
        ?: MobileShaderPreset.BLUE_HDR
    val res = uiState.preferences.engineResolution
    val fps = uiState.preferences.engineTargetFps

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Mobile OpenGL ES Shader Lab", style = MaterialTheme.typography.titleMedium, color = Color.White)
        Text(
            "Real compiled GLSL fragment shaders running directly on ${uiState.telemetry.gpuRenderer}. Select a shader pack and resolution/FPS target.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // Live GPU GLSL Render Canvas
        Surface(
            modifier = Modifier.fillMaxWidth().height(175.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color.Black,
            border = BorderStroke(1.5.dp, MintEmerald)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                LiveGlslShaderPreview(
                    preset = activeShader,
                    targetFps = fps,
                    resolutionLabel = res,
                    modifier = Modifier.fillMaxSize()
                )
                Text(
                    text = "${activeShader.title} • $res @ ${fps}FPS (${uiState.liveFps} live)",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                        .background(Color(0xBB05070B), RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }

        // Resolution (320p to 1080p) & 30/60 FPS Controls
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CarbonPanel,
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Render Resolution & Frame Rate", style = MaterialTheme.typography.titleSmall, color = ElectricCyan)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("320p", "480p", "540p", "720p", "1080p").forEach { r ->
                        val active = r == res
                        Text(
                            text = r,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianBase else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) MintEmerald else ObsidianBase)
                                .clickable { viewModel.setEngineResolutionAndFps(r, fps) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 60).forEach { f ->
                        val active = f == fps
                        Text(
                            text = "$f FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianBase else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) ElectricCyan else ObsidianBase)
                                .clickable { viewModel.setEngineResolutionAndFps(res, f) }
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Pre-installed Shader Packs
        MobileShaderPreset.entries.forEach { preset ->
            val active = preset.id == activeShader.id
            Surface(
                modifier = Modifier.fillMaxWidth().clickable { viewModel.setActiveShaderId(preset.id) },
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, if (active) MintEmerald else SlateBorder)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = if (active) MintEmerald else ElectricCyan, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(preset.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (active) {
                        Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                    }
                }
            }
        }
    }
}
