package com.example.ui.apps

import android.content.Intent
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Launch
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.GameProfileEntity
import com.example.ui.desktop.DesktopAppType
import com.example.ui.desktop.DesktopUiState
import com.example.ui.desktop.DesktopViewModel
import com.example.ui.theme.BroadcastCoral
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.ThermalAmber
import java.io.File

private data class StoreCatalogEntry(
    val name: String,
    val packageName: String,
    val category: String,
    val summary: String
)

@Composable
fun VaultAndStoreWindow(
    uiState: DesktopUiState,
    viewModel: DesktopViewModel
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var newWebAppTitle by remember { mutableStateOf("") }
    var newWebAppUrl by remember { mutableStateOf("") }
    var showAddGameDialog by remember { mutableStateOf(false) }

    val apkPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        uri?.let { viewModel.importToVault(it, "APKS") }
    }

    val quotaBytes = uiState.preferences.parentQuotaMb * 1024L * 1024L
    val usedPct = if (quotaBytes > 0) (uiState.vaultUsedBytes.toFloat() / quotaBytes.toFloat()).coerceIn(0f, 1f) else 0f

    val curatedCatalog = remember {
        listOf(
            StoreCatalogEntry("Garena Free Fire", "com.dts.freefireth", "Battle Royale", "Launch or open Store"),
            StoreCatalogEntry("Free Fire MAX", "com.dts.freefiremax", "Battle Royale HD", "Launch or open Store"),
            StoreCatalogEntry("BGMI / PUBG Mobile", "com.pubg.imobile", "Battle Royale", "Launch or open Store"),
            StoreCatalogEntry("Call of Duty Mobile", "com.activision.callofduty.shooter", "FPS Action", "Launch or open Store"),
            StoreCatalogEntry("Mobile Legends", "com.mobile.legends", "MOBA", "Launch or open Store"),
            StoreCatalogEntry("YouTube", "com.google.android.youtube", "Video & Background Play", "Launch or open Store"),
            StoreCatalogEntry("YouTube ReVanced", "app.revanced.android.youtube", "Background Player", "Launch if installed or import APK"),
            StoreCatalogEntry("MicroG Services", "app.revanced.android.gms", "Account Companion", "Launch if installed or import APK"),
            StoreCatalogEntry("Google Chrome", "com.android.chrome", "Browser", "Pre-installed & Store link")
        )
    }

    val apkItems = uiState.vaultItems.filter { it.category == "APKS" }

    // Single scrollable LazyColumn so headers + tabs + items never clip on compact landscape screens
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase),
        contentPadding = PaddingValues(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Parent Vault & Universal Game Hub", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(
                            text = if (uiState.preferences.parentQuotaMb <= 0L) {
                                "${Formatter.formatShortFileSize(context, uiState.vaultUsedBytes)} / Unlimited"
                            } else {
                                "${Formatter.formatShortFileSize(context, uiState.vaultUsedBytes)} / ${uiState.preferences.parentQuotaMb} MB"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MintEmerald
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { usedPct },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = MintEmerald,
                        trackColor = ObsidianBase
                    )
                }
            }
        }

        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = CarbonPanel,
                contentColor = MintEmerald
            ) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Games (${uiState.gameProfiles.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("APK Vault (${apkItems.size})") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Web & Store") })
            }
        }

        when (selectedTab) {
            0 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Games & imported APKs auto-appear as Desktop icons.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f).padding(end = 6.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { viewModel.openOrFocusApp(DesktopAppType.PACKAGE_INSTALLER) }) {
                                Icon(Icons.Default.InstallMobile, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Installer")
                            }
                            Button(
                                onClick = { showAddGameDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = Color.Black)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Game")
                            }
                        }
                    }
                }

                items(uiState.gameProfiles, key = { it.id }) { game ->
                    val installed = remember(game.packageName) { viewModel.isPackageInstalled(game.packageName) }
                    val iconFile = game.iconPath?.let { File(it) }?.takeIf { it.exists() }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarbonPanel,
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (iconFile != null) {
                                AsyncImage(
                                    model = iconFile,
                                    contentDescription = game.gameName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                                )
                            } else {
                                Icon(Icons.Default.Gamepad, contentDescription = game.gameName, tint = MintEmerald, modifier = Modifier.size(26.dp))
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(game.gameName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(
                                    "${game.targetResolution}@${game.targetFps}fps • Shader: ${game.shaderId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintEmerald
                                )
                            }
                            OutlinedButton(onClick = { viewModel.openOrFocusApp(DesktopAppType.SHADER_LAB) }) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = "Shader", modifier = Modifier.size(14.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = { viewModel.openBottleOrLaunch(game.packageName, game.gameName) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (installed) MintEmerald else Color.White,
                                    contentColor = Color.Black
                                )
                            ) {
                                Icon(if (installed) Icons.Default.Launch else Icons.Default.Download, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (installed) "Play" else "Bottle")
                            }
                        }
                    }
                }
            }

            1 -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Import any Game, MicroG, or YouTube .apk into isolated Parent Vault Bottles.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { viewModel.openOrFocusApp(DesktopAppType.PACKAGE_INSTALLER) }) {
                                Text("Bottle Installer")
                            }
                            Button(
                                onClick = { apkPicker.launch(arrayOf("application/vnd.android.package-archive", "*/*")) },
                                colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = Color.Black),
                                modifier = Modifier.testTag("import_apk_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Import APK")
                            }
                        }
                    }
                }

                if (apkItems.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = CarbonPanel,
                            border = BorderStroke(1.dp, SlateBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Default.Android, contentDescription = null, tint = MintEmerald, modifier = Modifier.size(34.dp))
                                Spacer(modifier = Modifier.height(6.dp))
                                Text("No APKs in Parent Vault yet", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(
                                    "Import any .apk file here to provision a Bottle, extract its real icon onto the Desktop, and launch or export.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(apkItems, key = { it.id }) { apk ->
                        val pkgInstalled = remember(apk.packageName) {
                            !apk.packageName.isNullOrBlank() && viewModel.isPackageInstalled(apk.packageName)
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CarbonPanel,
                            border = BorderStroke(1.dp, SlateBorder)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Android, contentDescription = apk.name, tint = MintEmerald, modifier = Modifier.size(26.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(apk.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                        Text(
                                            "${apk.packageName ?: "Archive"} • v${apk.versionName ?: "?"} • ${Formatter.formatShortFileSize(context, apk.sizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteVaultItem(apk) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete APK", tint = BroadcastCoral)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Button(
                                        colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = Color.Black),
                                        onClick = {
                                            val pkg = apk.packageName
                                            if (!pkg.isNullOrBlank()) {
                                                viewModel.saveGameProfile(
                                                    GameProfileEntity(
                                                        gameName = apk.name.substringBeforeLast('.'),
                                                        packageName = pkg,
                                                        generalSensitivity = 90,
                                                        redDotSensitivity = 85,
                                                        mouseDpi = 800,
                                                        crosshairStyle = "MINT_RING",
                                                        shaderId = uiState.preferences.activeShaderId,
                                                        targetResolution = uiState.preferences.engineResolution,
                                                        targetFps = uiState.preferences.engineTargetFps,
                                                        hudLayoutJson = "{}"
                                                    )
                                                )
                                                viewModel.openBottleWorkspace(pkg, apk.name.substringBeforeLast('.'))
                                            }
                                        }
                                    ) { Text(if (pkgInstalled) "Inspect / Play" else "Open Bottle") }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.repository.createShareIntent(apk)?.let {
                                                context.startActivity(Intent.createChooser(it, "Share / Send to Installer"))
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Share APK")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newWebAppTitle,
                            onValueChange = { newWebAppTitle = it },
                            label = { Text("Web Game / App") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = newWebAppUrl,
                            onValueChange = { newWebAppUrl = it },
                            label = { Text("https://...") },
                            singleLine = true,
                            modifier = Modifier.weight(1.3f)
                        )
                        Button(
                            onClick = {
                                if (newWebAppUrl.isNotBlank()) {
                                    viewModel.pinWebApp(newWebAppTitle.ifBlank { "Web Game" }, newWebAppUrl)
                                    newWebAppTitle = ""
                                    newWebAppUrl = ""
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = Color.Black)
                        ) { Text("Pin") }
                    }
                }

                items(uiState.webApps, key = { "web_${it.id}" }) { app ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarbonPanel,
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Language, contentDescription = app.title, tint = Color.White, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.title, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(app.url, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    val type = if (app.url.contains("youtube.com")) DesktopAppType.YOUTUBE else DesktopAppType.WEB_APP
                                    viewModel.openOrFocusApp(type, app.title, app.url)
                                }
                            ) { Text("Play") }
                            if (!app.isPreinstalled) {
                                IconButton(onClick = { viewModel.removeWebApp(app) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remove", tint = ThermalAmber)
                                }
                            }
                        }
                    }
                }

                items(curatedCatalog, key = { it.packageName }) { item ->
                    val installed = remember(item.packageName) { viewModel.isPackageInstalled(item.packageName) }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarbonPanel,
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = item.name,
                                tint = if (installed) MintEmerald else Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(item.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(
                                onClick = { viewModel.launchInstalledAppOrStore(item.packageName, item.name) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (installed) MintEmerald else Color.White,
                                    contentColor = Color.Black
                                )
                            ) {
                                Text(if (installed) "Launch" else "Store")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddGameDialog) {
        var gameTitle by remember { mutableStateOf("") }
        var pkgName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddGameDialog = false },
            title = { Text("Add Any Game to Well Roxx") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = gameTitle,
                        onValueChange = { gameTitle = it },
                        label = { Text("Game Name (e.g. Minecraft, GTA, Roblox)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pkgName,
                        onValueChange = { pkgName = it },
                        label = { Text("Android Package ID (e.g. com.mojang.minecraftpe)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (gameTitle.isNotBlank() && pkgName.isNotBlank()) {
                            viewModel.saveGameProfile(
                                GameProfileEntity(
                                    gameName = gameTitle.trim(),
                                    packageName = pkgName.trim(),
                                    generalSensitivity = 90,
                                    redDotSensitivity = 85,
                                    mouseDpi = 800,
                                    crosshairStyle = "MINT_RING",
                                    shaderId = uiState.preferences.activeShaderId,
                                    targetResolution = uiState.preferences.engineResolution,
                                    targetFps = uiState.preferences.engineTargetFps,
                                    hudLayoutJson = "{}"
                                )
                            )
                            showAddGameDialog = false
                        }
                    }
                ) { Text("Add Game") }
            },
            dismissButton = {
                TextButton(onClick = { showAddGameDialog = false }) { Text("Cancel") }
            }
        )
    }
}
