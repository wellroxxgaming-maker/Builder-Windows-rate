package com.example.ui.desktop

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

enum class WallpaperPreset(val id: String, val label: String) {
    LINUX_MINT_BLUE("LINUX_MINT_BLUE", "Linux Mint Blue (Default)"),
    BLUE_CYBER("BLUE_CYBER", "Blue Cyber OS"),
    MINT_RIBBON("MINT_RIBBON", "Dark Prism"),
    PURE_BLACK_GRID("PURE_BLACK_GRID", "Pitch Black Grid"),
    COBALT_AURORA("COBALT_AURORA", "Cobalt Aurora"),
    CUSTOM_PHOTO("CUSTOM_PHOTO", "Custom Photo")
}

enum class DesktopAppType(
    val defaultTitle: String,
    val subtitle: String,
    val category: String
) {
    THIS_PC("This PC", "Drives, Bottles & System Storage", "System"),
    PACKAGE_INSTALLER("Package Installer", "Install APKs into Bottle & ADB Hooks", "System"),
    CHROME_BROWSER("Chrome Browser", "Multi-tab Web & Web Apps", "Internet"),
    YOUTUBE("YouTube", "Background Play, Sign-In & Ad-Skip", "Media"),
    APP_VAULT("Games & APK Hub", "Play Any Game, Bottles & Web Apps", "Gaming"),
    FILE_MANAGER("Vault Files", "Parent Storage & Quota Manager", "System"),
    MEDIA_STUDIO("Photo & Video Studio", "Filters, Trim & Export", "Creator"),
    DRIVER_INSPECTOR("GPU & Driver Manager", "Drivers, Shaders & HID", "System"),
    SHADER_LAB("GPU Shader Lab", "Live Mobile GLSL Shaders", "Gaming"),
    GAMING_HUD("Gaming Engine", "Turbo, 320p-1080p & Wireless ADB", "Gaming"),
    STREAM_STUDIO("Stream Studio", "Screencast (YouTube & Kick)", "Creator"),
    TERMINAL("Mint Terminal", "Linux Shell & Device Commands", "System"),
    TEXT_EDITOR("Notes & Config Pad", "Edit .txt, .json & .cfg in Vault", "Productivity"),
    TASK_MANAGER("Task Manager", "Active Windows, RAM & FPS", "System"),
    SETTINGS("Desktop Settings", "Background Tasks, Orientation & Theme", "System"),
    WEB_APP("Web App", "Pinned Isolated Web App", "Web")
}

data class DesktopWindowInstance(
    val id: String,
    val appType: DesktopAppType,
    val title: String,
    val webUrl: String? = null,
    val offsetX: Dp = 16.dp,
    val offsetY: Dp = 16.dp,
    val width: Dp = 360.dp,
    val height: Dp = 480.dp,
    val zIndex: Int = 1,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false
)

data class BrowserTab(
    val id: String,
    val title: String,
    val url: String
)

data class StreamSessionState(
    val isLive: Boolean = false,
    val isScreencastActive: Boolean = false,
    val isMicMuted: Boolean = false,
    val isFacecamPipOn: Boolean = false,
    val elapsedSeconds: Long = 0L,
    val activePlatform: String = "YouTube Live",
    val activeIngestUrl: String = "rtmp://a.rtmp.youtube.com/live2",
    val activeResolution: String = "720p",
    val activeFps: Int = 60,
    val activeBitrateKbps: Int = 3500
)

data class DesktopShortcut(
    val id: String,
    val title: String,
    val appType: DesktopAppType,
    val webUrl: String? = null,
    val packageName: String? = null,
    val iconPath: String? = null
)

data class DesktopContextMenuState(
    val visible: Boolean = false,
    val xPx: Float = 0f,
    val yPx: Float = 0f
)

data class DesktopBannerToast(
    val id: Long = System.currentTimeMillis(),
    val message: String,
    val isError: Boolean = false
)
