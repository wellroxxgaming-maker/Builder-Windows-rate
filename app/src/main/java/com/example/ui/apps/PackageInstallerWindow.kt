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
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeveloperMode
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.ui.desktop.DesktopAppType
import com.example.ui.desktop.DesktopUiState
import com.example.ui.desktop.DesktopViewModel
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.ThermalAmber
import java.io.File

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
    var webBottleTargetName by remember { mutableStateOf<String?>(null) }
    var webBottleUrlInput by remember { mutableStateOf("https://poki.com") }

    val apkVaultItems = uiState.vaultItems.filter { it.category == "APKS" }
    val adbEnabled = remember(uiState.telemetry) { viewModel.isWirelessOrAdbEnabled() }
    val wifiAdbEnabled = remember(uiState.telemetry) { viewModel.isWirelessAdbActive() }
    val activeInspection = uiState.selectedBottleInspection

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Bottle Package Installer Header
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
                                    "Isolated inside THIS app's storage only • Never installs onto external phone apps",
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
                            "Total App Vault + Bottles Used: ${Formatter.formatShortFileSize(context, uiState.vaultUsedBytes)} / ${uiState.preferences.parentQuotaMb} MB (Only this app's internal storage increases). Full native 3D Android APKs (.so engines) cannot execute directly inside an unprivileged app's RAM due to Android OS UID isolation; run HTML5/Cloud games inside Well Roxx or use Wireless ADB Work Profile for native binaries.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Active Inspected Bottle Card
        if (activeInspection != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF101912),
                    border = BorderStroke(1.dp, MintEmerald)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            "ACTIVE BOTTLE CONTAINER • ${activeInspection.packageName}",
                            style = MaterialTheme.typography.titleSmall,
                            color = MintEmerald
                        )
                        Text(
                            "Private Path: ${activeInspection.relativeBottlePath} • Storage Inside App: ${Formatter.formatShortFileSize(context, activeInspection.bottleSizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White
                        )
                        Text(
                            "External Phone Install: OFF (Isolated inside Well Roxx) • DEX: ${activeInspection.dexCount} • ABIs: ${activeInspection.nativeAbis.ifEmpty { listOf("universal") }.joinToString(", ")}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    webBottleTargetName = activeInspection.packageName
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = Color.Black)
                            ) {
                                Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Run Web/Cloud Bottle In-App")
                            }
                            if (viewModel.isPackageInstalled(activeInspection.packageName)) {
                                OutlinedButton(
                                    onClick = { viewModel.launchInstalledAppOrStore(activeInspection.packageName, activeInspection.packageName) }
                                ) {
                                    Text("Launch Phone Copy")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Wireless Debugging & Android Hook Control Panel
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Wireless Debugging (ADB) Hook Bridge", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(
                            text = when {
                                wifiAdbEnabled -> "WIFI ADB ON"
                                adbEnabled -> "USB/ADB ON"
                                else -> "ADB OFF"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (adbEnabled) MintEmerald else ThermalAmber
                        )
                    }
                    OutlinedTextField(
                        value = adbHostPort,
                        onValueChange = { adbHostPort = it },
                        label = { Text("Wireless Debugging IP:Port") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = { viewModel.openWirelessDebuggingSettings() }) {
                            Icon(Icons.Default.DeveloperMode, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Wireless Debugging")
                        }
                        OutlinedButton(onClick = { viewModel.openXiaomiSecurityCenter() }) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Xiaomi Security")
                        }
                        OutlinedButton(
                            onClick = {
                                val res = when (uiState.preferences.engineResolution) {
                                    "320p" -> "568x320"
                                    "480p" -> "854x480"
                                    "540p" -> "960x540"
                                    "720p" -> "1280x720"
                                    else -> "1920x1080"
                                }
                                val hookCmd = "adb connect $adbHostPort && adb shell wm size $res && adb shell cmd game mode performance com.dts.freefireth"
                                clipboard.setText(AnnotatedString(hookCmd))
                                viewModel.showToast("Copied Wireless ADB Hook Command")
                            }
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy Hook CMD")
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "BOTTLE CONTAINERS (${uiState.gameProfiles.size} Desktop Bottles • ${apkVaultItems.size} Private APKs)",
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
                                "${profile.packageName} • ${profile.targetResolution}@${profile.targetFps}fps",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (matchingApk != null) {
                                Text(
                                    "IN-APP BOTTLE ONLY • ${Formatter.formatShortFileSize(context, matchingApk.sizeBytes)} • NOT ON PHONE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintEmerald
                                )
                            }
                        }
                        Button(
                            onClick = {
                                if (matchingApk != null) {
                                    viewModel.inspectBottle(profile.packageName)
                                } else {
                                    viewModel.openBottleOrLaunch(profile.packageName, profile.gameName)
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (matchingApk != null || installedOnDevice) MintEmerald else Color.White,
                                contentColor = Color.Black
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                when {
                                    matchingApk != null -> "Inspect Bottle"
                                    installedOnDevice -> "Play"
                                    else -> "Open Bottle"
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
                            Text("Background Keep-Alive", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            Spacer(modifier = Modifier.width(6.dp))
                            Switch(
                                checked = profile.keepAliveBackground,
                                onCheckedChange = { viewModel.setGameKeepAlive(profile, it) }
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                onClick = { webBottleTargetName = profile.gameName }
                            ) {
                                Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Web Run")
                            }
                            if (matchingApk != null) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.repository.createShareIntent(matchingApk)?.let {
                                            context.startActivity(Intent.createChooser(it, "Optional Export APK"))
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
                                    val cmd = "adb connect $adbHostPort && adb shell appops set ${profile.packageName} RUN_IN_BACKGROUND allow && adb shell cmd game mode performance ${profile.packageName}"
                                    clipboard.setText(AnnotatedString(cmd))
                                    viewModel.showToast("Copied ADB Hook for ${profile.gameName}")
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
                Text("Open Gaming Engine & Touch/Mouse Calibration")
            }
        }
    }

    webBottleTargetName?.let { target ->
        AlertDialog(
            onDismissRequest = { webBottleTargetName = null },
            title = { Text("Run $target Inside App Bottle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Enter a Web / Cloud Gaming / HTML5 URL to play $target completely inside an isolated Well Roxx Desktop window (zero external install).",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = webBottleUrlInput,
                        onValueChange = { webBottleUrlInput = it },
                        label = { Text("Game / Cloud Play URL") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val url = webBottleUrlInput.trim().ifBlank { "https://poki.com" }
                        viewModel.openOrFocusApp(DesktopAppType.WEB_APP, "$target (Bottle)", url)
                        webBottleTargetName = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = Color.Black)
                ) { Text("Run Inside Bottle") }
            },
            dismissButton = {
                TextButton(onClick = { webBottleTargetName = null }) { Text("Cancel") }
            }
        )
    }
}
