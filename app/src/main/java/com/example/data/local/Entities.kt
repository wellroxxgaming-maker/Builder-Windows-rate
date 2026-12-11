package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vault_items")
data class VaultItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String, // "APKS", "MEDIA", "EDITS", "STREAMS", "DRIVERS"
    val relativePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val packageName: String? = null,
    val versionName: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "web_apps")
data class WebAppEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val url: String,
    val category: String, // "PREINSTALLED", "GAMING", "CREATOR", "UTILITY"
    val pinnedToDesktop: Boolean = true,
    val isPreinstalled: Boolean = false,
    val accentHex: String = "#38BDF8",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "driver_packs")
data class DriverPackEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val category: String, // "GPU_SHADER", "HID_MOUSE", "TOUCH_POLLING", "AUDIO_DSP"
    val version: String,
    val summary: String,
    val configPayload: String,
    val isInstalled: Boolean = false,
    val isActive: Boolean = false,
    val sizeBytes: Long = 0L,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "stream_profiles")
data class StreamProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val platform: String, // "YouTube Live", "Kick"
    val ingestUrl: String,
    val streamKeyHint: String,
    val resolution: String, // "320p", "480p", "720p", "1080p"
    val fps: Int,
    val bitrateKbps: Int,
    val isDefault: Boolean = false
)

@Entity(tableName = "game_profiles")
data class GameProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val gameName: String,
    val packageName: String,
    val generalSensitivity: Int,
    val redDotSensitivity: Int,
    val mouseDpi: Int,
    val crosshairStyle: String, // "MINT_RING", "CROSS", "DOT"
    val shaderId: String = "BLUE_HDR",
    val targetResolution: String = "720p",
    val targetFps: Int = 60,
    val hudLayoutJson: String,
    val iconPath: String? = null,
    val keepAliveBackground: Boolean = false,
    val lastLaunchedAt: Long = 0L
)
