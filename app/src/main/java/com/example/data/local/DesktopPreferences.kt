package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.desktopDataStore: DataStore<Preferences> by preferencesDataStore(name = "wellroxx_desktop_prefs")

data class DesktopPreferencesState(
    val parentQuotaMb: Long = 0L, // 0 = Unlimited dynamic growth inside app storage
    val useWindowsCyanAccent: Boolean = false,
    val showFpsInTray: Boolean = true,
    val showHidInTray: Boolean = true,
    val gamingBoostAutoClean: Boolean = true,
    val activeCrosshairIndex: Int = 0,
    val wallpaperPresetId: String = "LINUX_MINT_BLUE",
    val customWallpaperPath: String = "",
    val activeShaderId: String = "BLUE_HDR",
    val engineResolution: String = "720p",
    val engineTargetFps: Int = 60,
    val enginePerformanceMode: String = "TURBO",
    val orientationMode: String = "LANDSCAPE",
    val freeFireMouseEnabled: Boolean = false,
    val youtubeBackgroundPlay: Boolean = true,
    val youtubeAdSkipEnabled: Boolean = true
)

class DesktopPreferences(private val context: Context) {
    private object Keys {
        val PARENT_QUOTA_MB = longPreferencesKey("parent_quota_mb")
        val USE_WINDOWS_CYAN = booleanPreferencesKey("use_windows_cyan")
        val SHOW_FPS_TRAY = booleanPreferencesKey("show_fps_tray")
        val SHOW_HID_TRAY = booleanPreferencesKey("show_hid_tray")
        val GAMING_BOOST_CLEAN = booleanPreferencesKey("gaming_boost_clean")
        val CROSSHAIR_INDEX = intPreferencesKey("crosshair_index")
        val WALLPAPER_PRESET = stringPreferencesKey("wallpaper_preset")
        val CUSTOM_WALLPAPER_PATH = stringPreferencesKey("custom_wallpaper_path")
        val ACTIVE_SHADER_ID = stringPreferencesKey("active_shader_id")
        val ENGINE_RESOLUTION = stringPreferencesKey("engine_resolution")
        val ENGINE_TARGET_FPS = intPreferencesKey("engine_target_fps")
        val ENGINE_PERF_MODE = stringPreferencesKey("engine_perf_mode")
        val ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
        val FREE_FIRE_MOUSE = booleanPreferencesKey("free_fire_mouse")
        val YOUTUBE_BG_PLAY = booleanPreferencesKey("youtube_bg_play")
        val YOUTUBE_AD_SKIP = booleanPreferencesKey("youtube_ad_skip")
    }

    val state: Flow<DesktopPreferencesState> = context.desktopDataStore.data.map { prefs ->
        DesktopPreferencesState(
            parentQuotaMb = prefs[Keys.PARENT_QUOTA_MB] ?: 0L,
            useWindowsCyanAccent = prefs[Keys.USE_WINDOWS_CYAN] ?: false,
            showFpsInTray = prefs[Keys.SHOW_FPS_TRAY] ?: true,
            showHidInTray = prefs[Keys.SHOW_HID_TRAY] ?: true,
            gamingBoostAutoClean = prefs[Keys.GAMING_BOOST_CLEAN] ?: true,
            activeCrosshairIndex = prefs[Keys.CROSSHAIR_INDEX] ?: 0,
            wallpaperPresetId = prefs[Keys.WALLPAPER_PRESET] ?: "LINUX_MINT_BLUE",
            customWallpaperPath = prefs[Keys.CUSTOM_WALLPAPER_PATH] ?: "",
            activeShaderId = prefs[Keys.ACTIVE_SHADER_ID] ?: "BLUE_HDR",
            engineResolution = prefs[Keys.ENGINE_RESOLUTION] ?: "720p",
            engineTargetFps = prefs[Keys.ENGINE_TARGET_FPS] ?: 60,
            enginePerformanceMode = prefs[Keys.ENGINE_PERF_MODE] ?: "TURBO",
            orientationMode = prefs[Keys.ORIENTATION_MODE] ?: "LANDSCAPE",
            freeFireMouseEnabled = prefs[Keys.FREE_FIRE_MOUSE] ?: false,
            youtubeBackgroundPlay = prefs[Keys.YOUTUBE_BG_PLAY] ?: true,
            youtubeAdSkipEnabled = prefs[Keys.YOUTUBE_AD_SKIP] ?: true
        )
    }

    suspend fun setParentQuotaMb(quotaMb: Long) {
        context.desktopDataStore.edit {
            it[Keys.PARENT_QUOTA_MB] = if (quotaMb <= 0L) 0L else quotaMb.coerceIn(512L, 65536L)
        }
    }

    suspend fun setUseWindowsCyanAccent(enabled: Boolean) {
        context.desktopDataStore.edit { it[Keys.USE_WINDOWS_CYAN] = enabled }
    }

    suspend fun setShowFpsInTray(enabled: Boolean) {
        context.desktopDataStore.edit { it[Keys.SHOW_FPS_TRAY] = enabled }
    }

    suspend fun setGamingBoostAutoClean(enabled: Boolean) {
        context.desktopDataStore.edit { it[Keys.GAMING_BOOST_CLEAN] = enabled }
    }

    suspend fun setWallpaper(presetId: String, customPath: String = "") {
        context.desktopDataStore.edit {
            it[Keys.WALLPAPER_PRESET] = presetId
            if (customPath.isNotBlank()) it[Keys.CUSTOM_WALLPAPER_PATH] = customPath
        }
    }

    suspend fun setActiveShaderId(shaderId: String) {
        context.desktopDataStore.edit { it[Keys.ACTIVE_SHADER_ID] = shaderId }
    }

    suspend fun setEngineResolutionAndFps(resolution: String, fps: Int) {
        context.desktopDataStore.edit {
            it[Keys.ENGINE_RESOLUTION] = resolution
            it[Keys.ENGINE_TARGET_FPS] = fps
        }
    }

    suspend fun setEnginePerformanceMode(mode: String) {
        context.desktopDataStore.edit { it[Keys.ENGINE_PERF_MODE] = mode }
    }

    suspend fun setOrientationMode(mode: String) {
        context.desktopDataStore.edit { it[Keys.ORIENTATION_MODE] = mode }
    }

    suspend fun setFreeFireMouseEnabled(enabled: Boolean) {
        context.desktopDataStore.edit { it[Keys.FREE_FIRE_MOUSE] = enabled }
    }

    suspend fun setYoutubeBackgroundPlay(enabled: Boolean) {
        context.desktopDataStore.edit { it[Keys.YOUTUBE_BG_PLAY] = enabled }
    }

    suspend fun setYoutubeAdSkipEnabled(enabled: Boolean) {
        context.desktopDataStore.edit { it[Keys.YOUTUBE_AD_SKIP] = enabled }
    }
}
