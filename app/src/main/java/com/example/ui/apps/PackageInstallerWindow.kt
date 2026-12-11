package com.example.ui.apps

import android.content.Intent
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.bridge.HardwareShaderBridge
import com.example.bridge.WellRoxxEngineBridge
import com.example.system.LiveGlslShaderPreview
import com.example.system.MobileShaderPreset
import com.example.ui.desktop.DesktopAppType
import com.example.ui.desktop.DesktopUiState
import com.example.ui.desktop.DesktopViewModel
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.ThermalAmber
import java.io.File
import java.util.Locale

@Composable
fun PackageInstallerWindow(
    uiState: DesktopUiState,
    viewModel: DesktopViewModel
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importToVault(it, "APKS") }
    }

    var adbHostPort by remember { mutableStateOf("127.0.0.1:5555") }

    val apkVaultItems = uiState.vaultItems.filter { it.category == "APKS" }
    val adbEnabled = remember(uiState.telemetry) { viewModel.isWirelessOrAdbEnabled() }
    val wifiAdbEnabled = remember(uiState.telemetry) { viewModel.isWirelessAdbActive() }
    val shizuku = uiState.shizukuStatus
    val activeInspection = uiState.selectedBottleInspection
    val activeShader = MobileShaderPreset.entries.firstOrNull { it.id == uiState.preferences.activeShaderId }
        ?: MobileShaderPreset.BLUE_HDR

    val storageSummary = if (uiState.preferences.parentQuotaMb <= 0L) {
        "${Formatter.formatShortFileSize(context, uiState.vaultUsedBytes)} used • Unlimited Dynamic (Device Free: ${String.format(Locale.US, "%.1f", uiState.telemetry.deviceFreeGb)} GB)"
    } else {
        "${Formatter.formatShortFileSize(context, uiState.vaultUsedBytes)} / ${uiState.preferences.parentQuotaMb} MB"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Bottle Package Installer Header (Local Storage Vault + Hardware Binding — Zero Web/Cloud Redirect)
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, MintEmerald.copy(alpha = 0.7f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.InstallMobile, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Well Roxx Bottle Package Installer", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(
                                    "Local APK Container Vault • Shizuku / Wireless ADB Hardware Bridge",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MintEmerald
                                )
                            }
                        }
                        Button(
                            onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                            colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = Color.Black),
                            modifier = Modifier.testTag("package_installer_pick_apk")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Import APK")
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            "Bottle Storage: $storageSummary. Imported APKs stay inside this app's private Bottle directory and launch via Shizuku / Wireless ADB with real GPU/Vulkan shader & GameManager hooks.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Official Shizuku SDK + Wireless ADB Privilege Bridge Card
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, if (shizuku.isReadyForDirectExec) MintEmerald else SlateBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Shizuku & Wireless ADB Bridge", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(
                            text = when {
                                shizuku.isReadyForDirectExec -> "SHIZUKU UID=${shizuku.serverUid} READY"
                                shizuku.isBinderAlive -> "SHIZUKU RUNNING (AUTH NEEDED)"
                                wifiAdbEnabled -> "WIFI ADB ON"
                                adbEnabled -> "ADB ON"
                                else -> "SHIZUKU / ADB OFF"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (shizuku.isReadyForDirectExec || adbEnabled) MintEmerald else ThermalAmber
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(
                            onClick = { viewModel.authorizeShizuku() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (shizuku.isReadyForDirectExec) Color.White else MintEmerald,
                                contentColor = Color.Black
                            ),
                            modifier = Modifier.testTag("authorize_shizuku_button")
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (shizuku.isReadyForDirectExec) "Shizuku Active" else "Authorize Shizuku")
                        }
                        OutlinedButton(onClick = { viewModel.refreshShizukuStatus() }) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Sync")
                        }
                        OutlinedButton(onClick = { viewModel.openWirelessDebuggingSettings() }) {
                            Icon(Icons.Default.DeveloperMode, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Wireless Debugging")
                        }
                        OutlinedButton(
                            onClick = {
                                val pkg = activeInspection?.packageName ?: uiState.gameProfiles.firstOrNull()?.packageName ?: "com.dts.freefireth"
                                viewModel.executeXiaomiSecurityOverride(pkg, includeDisableJoyose = false)
                            }
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Xiaomi Security Hook")
                        }
                    }

                    OutlinedTextField(
                        value = adbHostPort,
                        onValueChange = { adbHostPort = it },
                        label = { Text("Wireless ADB Host:Port (Fallback / Companion)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val targetPkg = activeInspection?.packageName ?: uiState.gameProfiles.firstOrNull()?.packageName ?: "com.dts.freefireth"
                                val cmd = WellRoxxEngineBridge.buildWirelessAdbCompanionOneLiner(
                                    adbHostPort = adbHostPort,
                                    wellRoxxPackage = context.packageName,
                                    targetGamePackage = targetPkg,
                                    shader = activeShader,
                                    resolution = uiState.preferences.engineResolution,
                                    fps = uiState.preferences.engineTargetFps,
                                    performanceMode = uiState.preferences.enginePerformanceMode
                                )
                                clipboard.setText(AnnotatedString(cmd))
                                viewModel.showToast("Copied Full Wireless ADB + Xiaomi Override Command")
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy ADB Hook")
                        }
                        OutlinedButton(
                            onClick = {
                                val contract = WellRoxxEngineBridge.buildCompanionContractSummary(context.packageName)
                                clipboard.setText(AnnotatedString(contract))
                                viewModel.showToast("Copied Companion App IPC & ContentProvider Contract")
                            }
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Companion Contract")
                        }
                        OutlinedButton(onClick = { viewModel.openXiaomiSecurityCenter() }) {
                            Text("MIUI Security App")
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
        }

        // Active Inspected Bottle Card + Direct Hardware GLSL Pipeline Surface
        if (activeInspection != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF101912),
                    border = BorderStroke(1.dp, MintEmerald)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "ACTIVE LOCAL BOTTLE • ${activeInspection.packageName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MintEmerald
                        )
                        Text(
                            "Path: ${activeInspection.relativeBottlePath} • Size: ${Formatter.formatShortFileSize(context, activeInspection.bottleSizeBytes)} • DEX: ${activeInspection.dexCount} • ABIs: ${activeInspection.nativeAbis.ifEmpty { listOf("universal") }.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                        Text(
                            "Hardware Pipeline: ${uiState.telemetry.gpuRenderer} • ${uiState.telemetry.vulkanLevel} • Shader: ${activeShader.title} (${uiState.preferences.engineResolution}@${uiState.preferences.engineTargetFps}FPS)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LiveGlslShaderPreview(
                            preset = activeShader,
                            targetFps = uiState.preferences.engineTargetFps,
                            resolutionLabel = uiState.preferences.engineResolution,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(82.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Button(
                                onClick = {
                                    viewModel.executeShizukuBottleLaunch(activeInspection.packageName, activeInspection.packageName)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = Color.Black)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Run Container (Shizuku / HW)")
                            }
                            OutlinedButton(
                                onClick = {
                                    viewModel.applyHardwareShaderAndTuning(
                                        packageName = activeInspection.packageName,
                                        shaderId = activeShader.id,
                                        resolution = uiState.preferences.engineResolution,
                                        fps = uiState.preferences.engineTargetFps,
                                        performanceMode = uiState.preferences.enginePerformanceMode
                                    )
                                }
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Inject GPU Shader")
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "LOCAL BOTTLE CONTAINERS (${uiState.gameProfiles.size} Registered • ${apkVaultItems.size} Private APKs)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Bottle APK Entries
        items(uiState.gameProfiles, key = { "bottle_${it.id}" }) { profile ->
            val matchingApk = apkVaultItems.firstOrNull { it.packageName == profile.packageName }
            val installedOnDevice = remember(profile.packageName) { viewModel.isPackageInstalled(profile.packageName) }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, if (matchingApk != null) MintEmerald.copy(alpha = 0.65f) else SlateBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val iconFile = profile.iconPath?.let { File(it) }?.takeIf { it.exists() }
                        if (iconFile != null) {
                            AsyncImage(
                                model = iconFile,
                                contentDescription = profile.gameName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            Icon(Icons.Default.Android, contentDescription = profile.gameName, tint = MintEmerald, modifier = Modifier.size(32.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.gameName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                            Text(
                                "${profile.packageName} • ${profile.targetResolution}@${profile.targetFps}fps • ${profile.shaderId}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (matchingApk != null) {
                                Text(
                                    "LOCAL BOTTLE • ${Formatter.formatShortFileSize(context, matchingApk.sizeBytes)} • v${matchingApk.versionName ?: "1.0"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintEmerald
                                )
                            }
                        }
                        Button(
                            onClick = {
                                viewModel.inspectBottle(profile.packageName)
                                viewModel.executeShizukuBottleLaunch(profile.packageName, profile.gameName)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (shizuku.isReadyForDirectExec || installedOnDevice) MintEmerald else Color.White,
                                contentColor = Color.Black
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                when {
                                    shizuku.isReadyForDirectExec && matchingApk != null -> "Shizuku Run"
                                    installedOnDevice -> "Launch HW"
                                    else -> "Inspect"
                                }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Keep-Alive", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = profile.keepAliveBackground,
                                onCheckedChange = { viewModel.setGameKeepAlive(profile, it) }
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    viewModel.applyHardwareShaderAndTuning(
                                        packageName = profile.packageName,
                                        shaderId = uiState.preferences.activeShaderId,
                                        resolution = uiState.preferences.engineResolution,
                                        fps = uiState.preferences.engineTargetFps,
                                        performanceMode = uiState.preferences.enginePerformanceMode
                                    )
                                }
                            ) {
                                Text("Apply Shader")
                            }
                            if (matchingApk != null) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.repository.createShareIntent(matchingApk)?.let {
                                            context.startActivity(Intent.createChooser(it, "Export Bottle APK"))
                                        }
                                    }
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text("Export")
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    val bottleApk = viewModel.repository.getBottleBaseApk(profile.packageName)
                                    val cmd = if (bottleApk != null) {
                                        "adb connect $adbHostPort && adb shell \"${HardwareShaderBridge.buildWorkProfileContainerCommand(bottleApk.absolutePath, profile.packageName, activeShader, uiState.preferences.engineResolution, uiState.preferences.engineTargetFps, uiState.preferences.enginePerformanceMode)}\""
                                    } else {
                                        "adb connect $adbHostPort && adb shell \"${HardwareShaderBridge.buildHardwareShaderHookCommand(profile.packageName, activeShader, uiState.preferences.engineResolution, uiState.preferences.engineTargetFps, uiState.preferences.enginePerformanceMode)}\""
                                    }
                                    clipboard.setText(AnnotatedString(cmd))
                                    viewModel.showToast("Copied Shizuku / Wireless ADB Container Hook for ${profile.gameName}")
                                }
                            ) {
                                Text("ADB Hook")
                            }
                        }
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { viewModel.openOrFocusApp(DesktopAppType.GAMING_HUD) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Open Gaming Engine & Hardware Shader Control")
            }
        }
    }
}
