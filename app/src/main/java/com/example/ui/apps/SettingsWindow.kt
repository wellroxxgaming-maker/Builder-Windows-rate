package com.example.ui.apps

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.system.MobileShaderPreset
import com.example.ui.desktop.DesktopUiState
import com.example.ui.desktop.DesktopViewModel
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SlateBorder
import java.io.File

@Composable
fun SettingsWindow(
    uiState: DesktopUiState,
    viewModel: DesktopViewModel
) {
    val prefs = uiState.preferences
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                "Well Roxx Settings • Linux Mint Black & White",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
        }

        // Background Running Tasks (Per-APK & Global Guardian)
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, MintEmerald.copy(alpha = 0.6f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Background Running Tasks (Per-APK & Media)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MintEmerald
                    )
                    Text(
                        "Select which apps and Bottle APKs stay kept alive in background when minimized or switched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SettingToggleRow(
                        title = "YouTube Background Play (Music While Gaming)",
                        subtitle = "Keeps YouTube songs playing when minimized or switching to games",
                        checked = prefs.youtubeBackgroundPlay,
                        onCheckedChange = { viewModel.setYoutubeBackgroundPlay(it) }
                    )
                    SettingToggleRow(
                        title = "YouTube Auto Ad-Skip",
                        subtitle = "Automatically clicks Skip Ad & clears overlay banners in YouTube window",
                        checked = prefs.youtubeAdSkipEnabled,
                        onCheckedChange = { viewModel.setYoutubeAdSkipEnabled(it) }
                    )
                }
            }
        }

        // Per-APK Background Task Switches
        items(uiState.gameProfiles, key = { "bg_apk_${it.id}" }) { profile ->
            val iconFile = profile.iconPath?.let { File(it) }?.takeIf { it.exists() }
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
                            contentDescription = profile.gameName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(30.dp).clip(RoundedCornerShape(7.dp))
                        )
                    } else {
                        Icon(
                            Icons.Default.Android,
                            contentDescription = profile.gameName,
                            tint = if (profile.keepAliveBackground) MintEmerald else Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.gameName, style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(
                            profile.packageName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val cmd = "adb shell appops set ${profile.packageName} RUN_IN_BACKGROUND allow"
                            clipboard.setText(AnnotatedString(cmd))
                            viewModel.showToast("Copied ADB Background Keep-Alive command")
                        }
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(13.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ADB")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = profile.keepAliveBackground,
                        onCheckedChange = { viewModel.setGameKeepAlive(profile, it) }
                    )
                }
            }
        }

        // Screen Orientation & Engine Resolution/FPS/Shader
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Screen Orientation (Landscape Desktop Default)", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            "LANDSCAPE" to "Landscape",
                            "AUTO" to "Auto Rotate",
                            "PORTRAIT" to "Portrait"
                        ).forEach { (mode, label) ->
                            val active = prefs.orientationMode == mode
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.Black else Color.White,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) MintEmerald else ObsidianBase)
                                    .clickable { viewModel.setOrientationMode(mode) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Text("Engine Resolution (320p–1080p) & 30/60 FPS", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("320p", "480p", "540p", "720p", "1080p").forEach { r ->
                            val active = prefs.engineResolution == r
                            Text(
                                text = r,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.Black else Color.White,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) MintEmerald else ObsidianBase)
                                    .clickable { viewModel.setEngineResolutionAndFps(r, prefs.engineTargetFps) }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                        listOf(30, 60).forEach { f ->
                            val active = prefs.engineTargetFps == f
                            Text(
                                text = "${f}FPS",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.Black else Color.White,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) Color.White else ObsidianBase)
                                    .clickable { viewModel.setEngineResolutionAndFps(prefs.engineResolution, f) }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }

                    Text("Active Mobile GLSL Shader", style = MaterialTheme.typography.titleSmall, color = Color.White)
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        MobileShaderPreset.entries.forEach { preset ->
                            val active = prefs.activeShaderId == preset.id
                            Text(
                                text = preset.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) Color.Black else Color.White,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (active) MintEmerald else ObsidianBase)
                                    .clickable { viewModel.setActiveShaderId(preset.id) }
                                    .padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // Dynamic Bottle Storage Quota (Unlimited by default, optional custom MB cap)
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Bottle & Vault Storage Limit", style = MaterialTheme.typography.titleSmall, color = Color.White)
                        Text(
                            if (prefs.parentQuotaMb <= 0L) "UNLIMITED (DYNAMIC)" else "${prefs.parentQuotaMb} MB",
                            style = MaterialTheme.typography.labelMedium,
                            color = MintEmerald
                        )
                    }
                    Text(
                        "Grows dynamically inside Well Roxx app storage as you import APKs, Bottles, edits, and streams.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SettingToggleRow(
                        title = "Unlimited Dynamic App Storage",
                        subtitle = "Allow Well Roxx private Bottle storage to grow freely up to device free space",
                        checked = prefs.parentQuotaMb <= 0L,
                        onCheckedChange = { unlimited ->
                            viewModel.setParentQuotaMb(if (unlimited) 0L else 8192L)
                        }
                    )
                    if (prefs.parentQuotaMb > 0L) {
                        Slider(
                            value = prefs.parentQuotaMb.toFloat().coerceIn(512f, 32768f),
                            onValueChange = { viewModel.setParentQuotaMb(it.toLong()) },
                            valueRange = 512f..32768f
                        )
                    }
                }
            }
        }

        // System & Gaming Preferences (No Wallpaper Clutter)
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingToggleRow(
                        title = "Free Fire Custom Mouse Mode",
                        subtitle = "Enable custom DPI mouse calibration only when playing Free Fire with a mouse",
                        checked = prefs.freeFireMouseEnabled,
                        onCheckedChange = { viewModel.setFreeFireMouseEnabled(it) }
                    )
                    SettingToggleRow(
                        title = "Linux Mint Cinnamon Green / Pure B&W Accent",
                        subtitle = "Toggle between Pure White monochrome or Linux Mint Cinnamon Green highlights",
                        checked = prefs.useWindowsCyanAccent,
                        onCheckedChange = { viewModel.setUseWindowsCyanAccent(it) }
                    )
                    SettingToggleRow(
                        title = "Show Live FPS in Top Panel",
                        subtitle = "Display real Choreographer frame rate badge",
                        checked = prefs.showFpsInTray,
                        onCheckedChange = { viewModel.setShowFpsInTray(it) }
                    )
                    SettingToggleRow(
                        title = "Auto-Clean Temp Cache on Boost",
                        subtitle = "Clear internal WebView & temp buffers when launching Gaming Boost",
                        checked = prefs.gamingBoostAutoClean,
                        onCheckedChange = { viewModel.setGamingBoostAutoClean(it) }
                    )
                }
            }
        }

        // Physical Keyboard & Mouse Shortcuts Reference
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CarbonPanel,
                border = BorderStroke(1.dp, SlateBorder)
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("PC Keyboard & Mouse Controls", style = MaterialTheme.typography.titleSmall, color = MintEmerald)
                    ShortcutRow("Meta / Ctrl + Esc", "Toggle Start Menu")
                    ShortcutRow("Alt + Tab", "Cycle & Restore Open Windows")
                    ShortcutRow("Ctrl + M", "Minimize Active Window (keeps running)")
                    ShortcutRow("Ctrl + W", "Close Active Window")
                    ShortcutRow("F11", "Maximize / Restore Active Window")
                    ShortcutRow("Mouse Right-Click", "Desktop Context Menu")
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ShortcutRow(keys: String, action: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(keys, style = MaterialTheme.typography.labelSmall, color = MintEmerald)
        Text(action, style = MaterialTheme.typography.bodySmall, color = Color.White)
    }
}
