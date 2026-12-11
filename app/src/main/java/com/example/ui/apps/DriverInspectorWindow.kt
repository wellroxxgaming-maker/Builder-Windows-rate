package com.example.ui.apps

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.local.DriverPackEntity
import com.example.system.DriverConfigEngine
import com.example.system.ParsedDriverConfig
import com.example.ui.desktop.DesktopUiState
import com.example.ui.desktop.DesktopViewModel
import com.example.ui.theme.BroadcastCoral
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.ThermalAmber
import java.util.Locale

@Composable
fun DriverInspectorWindow(
    uiState: DesktopUiState,
    viewModel: DesktopViewModel
) {
    val context = LocalContext.current
    val tel = uiState.telemetry
    val tuning = uiState.activeDriverTuning
    val ramPct = if (tel.totalRamMb > 0) (tel.usedRamMb.toFloat() / tel.totalRamMb.toFloat()).coerceIn(0f, 1f) else 0f

    var selectedCategory by remember { mutableStateOf("ALL") }
    var editingPack by remember { mutableStateOf<DriverPackEntity?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var inspectingPack by remember { mutableStateOf<DriverPackEntity?>(null) }

    val driverPackPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importToVault(it, "DRIVERS") }
    }

    val categories = listOf("ALL", "GPU_SHADER", "HID_MOUSE", "TOUCH_POLLING", "AUDIO_DSP")
    val filteredPacks = remember(uiState.driverPacks, selectedCategory) {
        if (selectedCategory == "ALL") uiState.driverPacks
        else uiState.driverPacks.filter { it.category == selectedCategory }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("GPU, Hardware & Driver Manager", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("${tel.deviceModel} • ${tel.androidVersion}", style = MaterialTheme.typography.bodySmall, color = ElectricCyan)
                }
                IconButton(onClick = { viewModel.refreshTelemetryNow() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh Hardware", tint = MintEmerald)
                }
            }
        }

        // Active Runtime Tuning Summary
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFF10241D),
                border = BorderStroke(1.dp, MintEmerald.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("ACTIVE RUNTIME TUNING PROFILE", style = MaterialTheme.typography.labelMedium, color = MintEmerald)
                    SpecRow("GPU Target", "${tuning.gpuRendererLabel} • ${tuning.targetFpsCap} FPS")
                    SpecRow("Mouse HID Scale", "${String.format(Locale.US, "%.2fx", tuning.mouseDpiScale)} (${tuning.mouseAccelLabel})")
                    SpecRow("Touch Polling", "${tuning.touchPollingHz} Hz • ${tuning.touchAimCurve} aim")
                    SpecRow("Broadcast Audio DSP", "${tuning.audioSampleRateHz / 1000} kHz • ${tuning.audioBitrateKbps} kbps")
                }
            }
        }

        // GPU & Graphics Card
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Memory, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("REAL-TIME GPU & DISPLAY TELEMETRY", style = MaterialTheme.typography.labelMedium, color = MintEmerald)
                    }
                    SpecRow("GPU Renderer", tel.gpuRenderer)
                    SpecRow("GPU Vendor", tel.gpuVendor)
                    SpecRow("OpenGL ES", tel.glVersion)
                    SpecRow("Vulkan Driver", tel.vulkanLevel)
                    SpecRow("CPU Topology", "${tel.cpuCores} Cores (${tel.cpuAbis})")
                    SpecRow("Display / Live FPS", "${tel.refreshRateHz} Hz • ${uiState.liveFps} FPS")
                    SpecRow("Battery & Thermal", "${tel.batteryPercent}% • ${tel.batteryTempC}°C")
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("System RAM", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${tel.usedRamMb} / ${tel.totalRamMb} MB", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                    }
                    LinearProgressIndicator(
                        progress = { ramPct },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = ElectricCyan,
                        trackColor = ObsidianBase
                    )
                }
            }
        }

        // Connected Physical Keyboard / Mouse HID Devices
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("CONNECTED KEYBOARD, MOUSE & HID DRIVERS", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                    if (tel.hidDevices.isEmpty()) {
                        Text(
                            "No external USB OTG or Bluetooth keyboard/mouse detected yet. Connect any USB/BT keyboard or mouse to use PC desktop & gaming controls.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        tel.hidDevices.forEach { dev ->
                            val icon = when (dev.typeLabel) {
                                "Keyboard" -> Icons.Default.Keyboard
                                "Mouse" -> Icons.Default.Mouse
                                else -> Icons.Default.Gamepad
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(ObsidianBase)
                                    .padding(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(icon, contentDescription = dev.typeLabel, tint = MintEmerald, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dev.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                    Text(
                                        "${dev.typeLabel} • VID:${dev.vendorId} PID:${dev.productId} • ${if (dev.isExternal) "External HID" else "Built-in"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text("ACTIVE", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                            }
                        }
                    }
                }
            }
        }

        // Driver & Tuning Config Packs Header + Create/Import
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Driver & Tuning Config Packs", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(
                            "Create, tune, import & export real .json packs stored inside Parent Vault.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            isCreatingNew = true
                            editingPack = DriverPackEntity(
                                name = "Custom Pro Config",
                                category = if (selectedCategory == "ALL") "GPU_SHADER" else selectedCategory,
                                version = "v1.0.0",
                                summary = "Custom Well Roxx hardware & sensitivity pack",
                                configPayload = ParsedDriverConfig(
                                    category = if (selectedCategory == "ALL") "GPU_SHADER" else selectedCategory
                                ).toPrettyJson(
                                    "Custom Pro Config",
                                    "v1.0.0",
                                    "Custom Well Roxx hardware & sensitivity pack"
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = ObsidianBase),
                        modifier = Modifier.testTag("create_driver_pack_button")
                    ) {
                        Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Create Pack")
                    }

                    OutlinedButton(
                        onClick = { driverPackPicker.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.testTag("import_driver_pack_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Import .json")
                    }
                }

                // Category Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val active = cat == selectedCategory
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianBase else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) ElectricCyan else CarbonPanel)
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        items(filteredPacks, key = { it.id }) { pack ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, if (pack.isActive) MintEmerald else SlateBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (pack.isActive) Icons.Default.CheckCircle else Icons.Default.Tune,
                            contentDescription = pack.name,
                            tint = if (pack.isActive) MintEmerald else ThermalAmber,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(pack.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text("${pack.category} • ${pack.version}", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                            Text(pack.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Button(
                            onClick = { viewModel.toggleDriverPack(pack) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (pack.isActive) Color(0xFF233042) else MintEmerald,
                                contentColor = if (pack.isActive) Color.White else ObsidianBase
                            )
                        ) {
                            Text(
                                text = when {
                                    pack.isActive -> "Active"
                                    pack.isInstalled -> "Enable"
                                    else -> "Install"
                                }
                            )
                        }
                    }

                    // Action Bar: Tune, Inspect JSON, Export .json, Delete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                isCreatingNew = false
                                editingPack = pack
                            }
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Tune")
                        }
                        OutlinedButton(
                            onClick = { inspectingPack = pack }
                        ) {
                            Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("JSON")
                        }
                        OutlinedButton(
                            onClick = {
                                val intent = viewModel.createDriverPackShareIntent(pack)
                                if (intent != null) {
                                    context.startActivity(Intent.createChooser(intent, "Export Driver Pack"))
                                }
                            }
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Export")
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.deleteDriverPack(pack) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Pack", tint = BroadcastCoral, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    // Structured Driver & Tuning Config Builder / Editor Dialog
    editingPack?.let { target ->
        DriverPackEditorDialog(
            initialPack = target,
            isNew = isCreatingNew,
            onDismiss = { editingPack = null },
            onSave = { savedPack, activate ->
                viewModel.saveDriverPack(savedPack, activateImmediately = activate)
                editingPack = null
            }
        )
    }

    // Inspect Raw JSON Config Dialog
    inspectingPack?.let { pack ->
        val pretty = remember(pack) {
            DriverConfigEngine.parsePayload(pack.category, pack.configPayload)
                .toPrettyJson(pack.name, pack.version, pack.summary)
        }
        AlertDialog(
            onDismissRequest = { inspectingPack = null },
            title = { Text("${pack.name} (.json)") },
            text = {
                Text(
                    text = pretty,
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                    modifier = Modifier.verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(onClick = { inspectingPack = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun DriverPackEditorDialog(
    initialPack: DriverPackEntity,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (DriverPackEntity, Boolean) -> Unit
) {
    val parsedInit = remember(initialPack.id, initialPack.category) {
        DriverConfigEngine.parsePayload(initialPack.category, initialPack.configPayload)
    }

    var name by remember { mutableStateOf(initialPack.name) }
    var version by remember { mutableStateOf(initialPack.version) }
    var summary by remember { mutableStateOf(initialPack.summary) }
    var category by remember { mutableStateOf(initialPack.category) }

    // GPU fields
    var rendererMode by remember { mutableStateOf(parsedInit.rendererMode) }
    var targetFps by remember { mutableIntStateOf(parsedInit.targetFps) }
    var vsyncMode by remember { mutableStateOf(parsedInit.vsyncMode) }
    var thermalGuard by remember { mutableStateOf(parsedInit.thermalGuard) }

    // Mouse HID fields
    var rawInput by remember { mutableStateOf(parsedInit.rawInput) }
    var dpiScale by remember { mutableFloatStateOf(parsedInit.dpiScale) }
    var accelCurve by remember { mutableStateOf(parsedInit.accelCurve) }

    // Touch Polling fields
    var pollingTargetHz by remember { mutableIntStateOf(parsedInit.pollingTargetHz) }
    var deadzone by remember { mutableFloatStateOf(parsedInit.deadzone) }
    var aimCurve by remember { mutableStateOf(parsedInit.aimCurve) }

    // Audio DSP fields
    var sampleRateHz by remember { mutableIntStateOf(parsedInit.sampleRateHz) }
    var noiseGateDb by remember { mutableIntStateOf(parsedInit.noiseGateDb) }
    var audioBitrateKbps by remember { mutableIntStateOf(parsedInit.audioBitrateKbps) }

    val builtConfig = ParsedDriverConfig(
        category = category,
        rendererMode = rendererMode,
        targetFps = targetFps,
        vsyncMode = vsyncMode,
        thermalGuard = thermalGuard,
        rawInput = rawInput,
        dpiScale = (dpiScale * 100).toInt() / 100f,
        accelCurve = accelCurve,
        pollingTargetHz = pollingTargetHz,
        deadzone = (deadzone * 100).toInt() / 100f,
        aimCurve = aimCurve,
        sampleRateHz = sampleRateHz,
        noiseGateDb = noiseGateDb,
        audioBitrateKbps = audioBitrateKbps
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Create Driver & Tuning Pack" else "Tune ${initialPack.name}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Pack Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = version,
                        onValueChange = { version = it },
                        label = { Text("Version") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Summary") },
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Pack Type", style = MaterialTheme.typography.labelSmall, color = ElectricCyan)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("GPU_SHADER", "HID_MOUSE", "TOUCH_POLLING", "AUDIO_DSP").forEach { cat ->
                        val active = category == cat
                        Text(
                            text = cat,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianBase else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) MintEmerald else ObsidianBase)
                                .clickable { category = cat }
                                .padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }
                }

                when (category) {
                    "GPU_SHADER" -> {
                        Text("Renderer Profile", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                        ChipSelector(
                            options = listOf("vulkan_preferred", "opengl_es3", "hardware_layer"),
                            selected = rendererMode,
                            onSelect = { rendererMode = it }
                        )
                        Text("Target Frame Cap (FPS)", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                        ChipSelector(
                            options = listOf("60", "90", "120"),
                            selected = targetFps.toString(),
                            onSelect = { targetFps = it.toIntOrNull() ?: 60 }
                        )
                        Text("V-Sync Mode", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                        ChipSelector(
                            options = listOf("adaptive", "off", "locked"),
                            selected = vsyncMode,
                            onSelect = { vsyncMode = it }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Thermal Guard", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = thermalGuard, onCheckedChange = { thermalGuard = it })
                        }
                    }

                    "HID_MOUSE" -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("1:1 Raw Mouse Input", style = MaterialTheme.typography.bodySmall)
                            Switch(checked = rawInput, onCheckedChange = { rawInput = it })
                        }
                        Text("Mouse DPI Multiplier: ${String.format(Locale.US, "%.2fx", dpiScale)}", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                        Slider(value = dpiScale, onValueChange = { dpiScale = it }, valueRange = 0.5f..2.5f)
                        Text("Acceleration Curve", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                        ChipSelector(
                            options = listOf("flat", "precision", "flick"),
                            selected = accelCurve,
                            onSelect = { accelCurve = it }
                        )
                    }

                    "TOUCH_POLLING" -> {
                        Text("Touch Polling Target", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                        ChipSelector(
                            options = listOf("120", "240", "360"),
                            selected = pollingTargetHz.toString(),
                            onSelect = { pollingTargetHz = it.toIntOrNull() ?: 240 }
                        )
                        Text("Aim Curve", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                        ChipSelector(
                            options = listOf("linear", "exponential", "pro_headshot"),
                            selected = aimCurve,
                            onSelect = { aimCurve = it }
                        )
                        Text("Stick / Drag Deadzone: ${String.format(Locale.US, "%.2f", deadzone)}", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                        Slider(value = deadzone, onValueChange = { deadzone = it }, valueRange = 0f..0.20f)
                    }

                    "AUDIO_DSP" -> {
                        Text("Sample Rate (Hz)", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                        ChipSelector(
                            options = listOf("44100", "48000"),
                            selected = sampleRateHz.toString(),
                            onSelect = { sampleRateHz = it.toIntOrNull() ?: 48000 }
                        )
                        Text("Stream Audio Bitrate (kbps)", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                        ChipSelector(
                            options = listOf("96", "128", "192"),
                            selected = audioBitrateKbps.toString(),
                            onSelect = { audioBitrateKbps = it.toIntOrNull() ?: 128 }
                        )
                        Text("Noise Gate Threshold: $noiseGateDb dB", style = MaterialTheme.typography.labelSmall, color = MintEmerald)
                        Slider(value = noiseGateDb.toFloat(), onValueChange = { noiseGateDb = it.toInt() }, valueRange = -60f..-20f)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val finalName = name.ifBlank { "Custom Config Pack" }
                    val finalVer = version.ifBlank { "v1.0" }
                    val finalSummary = summary.ifBlank { "Well Roxx tuning pack" }
                    val json = builtConfig.toPrettyJson(finalName, finalVer, finalSummary)
                    onSave(
                        initialPack.copy(
                            name = finalName,
                            category = category,
                            version = finalVer,
                            summary = finalSummary,
                            configPayload = json
                        ),
                        true
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = ObsidianBase)
            ) {
                Text("Save & Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun ChipSelector(
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        options.forEach { opt ->
            val active = opt == selected
            Text(
                text = opt,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) ObsidianBase else Color.White,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (active) ElectricCyan else ObsidianBase)
                    .clickable { onSelect(opt) }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(8.dp))
        Text(value, style = MaterialTheme.typography.labelSmall, color = Color.White)
    }
}
