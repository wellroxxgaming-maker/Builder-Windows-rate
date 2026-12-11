package com.example.data.local

import android.content.Intent
import android.net.Uri
import com.example.system.DriverConfigEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class WellRoxxRepository(
    private val db: AppDatabase,
    private val storage: VaultStorageManager,
    private val prefs: DesktopPreferences
) {
    val vaultItems: Flow<List<VaultItemEntity>> = db.vaultItemDao().observeAll()
    val vaultTotalSizeBytes: Flow<Long> = db.vaultItemDao().observeTotalSizeBytes()
    val webApps: Flow<List<WebAppEntity>> = db.webAppDao().observeAll()
    val driverPacks: Flow<List<DriverPackEntity>> = db.driverPackDao().observeAll()
    val streamProfiles: Flow<List<StreamProfileEntity>> = db.streamProfileDao().observeAll()
    val gameProfiles: Flow<List<GameProfileEntity>> = db.gameProfileDao().observeAll()
    val preferences: Flow<DesktopPreferencesState> = prefs.state

    suspend fun seedInitialDataIfEmpty() = withContext(Dispatchers.IO) {
        if (db.webAppDao().count() == 0) {
            listOf(
                WebAppEntity(
                    title = "YouTube",
                    url = "https://m.youtube.com",
                    category = "PREINSTALLED",
                    pinnedToDesktop = true,
                    isPreinstalled = true,
                    accentHex = "#EF4444"
                ),
                WebAppEntity(
                    title = "Chrome Search",
                    url = "https://www.google.com",
                    category = "PREINSTALLED",
                    pinnedToDesktop = true,
                    isPreinstalled = true,
                    accentHex = "#38BDF8"
                ),
                WebAppEntity(
                    title = "GitHub Workspace",
                    url = "https://github.com",
                    category = "CREATOR",
                    pinnedToDesktop = true,
                    isPreinstalled = true,
                    accentHex = "#2ECC71"
                ),
                WebAppEntity(
                    title = "Play Store Web",
                    url = "https://play.google.com/store/games",
                    category = "GAMING",
                    pinnedToDesktop = false,
                    isPreinstalled = true,
                    accentHex = "#2ECC71"
                ),
                WebAppEntity(
                    title = "Cloud Gaming Hub",
                    url = "https://poki.com",
                    category = "GAMING",
                    pinnedToDesktop = false,
                    isPreinstalled = true,
                    accentHex = "#F59E0B"
                )
            ).forEach { db.webAppDao().insert(it) }
        }

        if (db.driverPackDao().count() == 0) {
            listOf(
                DriverPackEntity(
                    name = "Vulkan Low-Overhead Shader Profile",
                    category = "GPU_SHADER",
                    version = "v2.4.1-WRX",
                    summary = "Tunes in-app WebView/OpenGL frame pacing & reduces shader stall spikes.",
                    configPayload = """{"renderer":"vulkan_preferred","vsync":"adaptive","shader_cache":"vault_isolated"}""",
                    isInstalled = true,
                    isActive = true,
                    sizeBytes = 24_576L
                ),
                DriverPackEntity(
                    name = "Adreno / Mali Desktop Composition Profile",
                    category = "GPU_SHADER",
                    version = "v1.9.0",
                    summary = "Balanced thermal profile for multi-window compositing during gaming.",
                    configPayload = """{"composition":"hardware_layer","max_fps":90,"thermal_guard":true}""",
                    isInstalled = true,
                    isActive = false,
                    sizeBytes = 18_432L
                ),
                DriverPackEntity(
                    name = "USB/BT Raw-Input Mouse Acceleration Curve",
                    category = "HID_MOUSE",
                    version = "v3.1.0",
                    summary = "1:1 linear mouse pointer mapping for external OTG & Bluetooth mice.",
                    configPayload = """{"raw_input":true,"dpi_scale":1.0,"accel":"flat"}""",
                    isInstalled = true,
                    isActive = true,
                    sizeBytes = 12_288L
                ),
                DriverPackEntity(
                    name = "Free Fire PC-Feel Touch & Keybind Driver",
                    category = "TOUCH_POLLING",
                    version = "v4.0.2",
                    summary = "Optimizes WASD + aim-zone sensitivity curves and touch HUD response.",
                    configPayload = """{"polling_target_hz":240,"deadzone":0.04,"aim_assist_curve":"linear"}""",
                    isInstalled = true,
                    isActive = true,
                    sizeBytes = 16_384L
                ),
                DriverPackEntity(
                    name = "Low-Latency Broadcast Audio DSP Profile",
                    category = "AUDIO_DSP",
                    version = "v1.5.0",
                    summary = "48kHz stereo voice clarity preset for Well Roxx Stream Studio.",
                    configPayload = """{"sample_rate":48000,"noise_gate_db":-42,"bitrate_kbps":128}""",
                    isInstalled = false,
                    isActive = false,
                    sizeBytes = 32_768L
                )
            ).forEach { pack ->
                db.driverPackDao().insert(pack)
                writeDriverJsonFile(pack)
            }
        }

        if (db.streamProfileDao().count() == 0) {
            listOf(
                StreamProfileEntity(
                    name = "YouTube Live — Screencast 720p60",
                    platform = "YouTube Live",
                    ingestUrl = "rtmp://a.rtmp.youtube.com/live2",
                    streamKeyHint = "yt-xxxx-xxxx-xxxx",
                    resolution = "720p",
                    fps = 60,
                    bitrateKbps = 3500,
                    isDefault = true
                ),
                StreamProfileEntity(
                    name = "Kick — Low-Latency Screencast",
                    platform = "Kick",
                    ingestUrl = "rtmps://fa723fc1b171.global-contribute.live-video.net/app/",
                    streamKeyHint = "sk_us-west-xxxxxx",
                    resolution = "720p",
                    fps = 60,
                    bitrateKbps = 3200,
                    isDefault = false
                )
            ).forEach { db.streamProfileDao().insert(it) }
        }

        if (db.gameProfileDao().count() == 0) {
            listOf(
                GameProfileEntity(
                    gameName = "Free Fire",
                    packageName = "com.dts.freefireth",
                    generalSensitivity = 94,
                    redDotSensitivity = 88,
                    mouseDpi = 800,
                    crosshairStyle = "MINT_RING",
                    hudLayoutJson = """{"wasd":[0.16,0.72],"fire":[0.85,0.68],"scope":[0.88,0.44],"jump":[0.74,0.80]}"""
                ),
                GameProfileEntity(
                    gameName = "Free Fire MAX",
                    packageName = "com.dts.freefiremax",
                    generalSensitivity = 96,
                    redDotSensitivity = 90,
                    mouseDpi = 850,
                    crosshairStyle = "CROSS",
                    hudLayoutJson = """{"wasd":[0.16,0.72],"fire":[0.85,0.68],"scope":[0.88,0.44],"jump":[0.74,0.80]}"""
                ),
                GameProfileEntity(
                    gameName = "BGMI / PUBG Mobile",
                    packageName = "com.pubg.imobile",
                    generalSensitivity = 82,
                    redDotSensitivity = 74,
                    mouseDpi = 1000,
                    crosshairStyle = "DOT",
                    hudLayoutJson = """{"wasd":[0.15,0.74],"fire":[0.86,0.66],"scope":[0.90,0.42],"jump":[0.75,0.82]}"""
                )
            ).forEach { db.gameProfileDao().insert(it) }
        }
    }

    suspend fun importFileIntoVault(
        uri: Uri,
        category: String,
        quotaMb: Long
    ): Result<VaultItemEntity> {
        val quotaBytes = quotaMb * 1024L * 1024L
        return storage.importUriToVault(uri, category, quotaBytes).map { imported ->
            val relativePath = imported.file.relativeTo(storage.vaultRoot).path
            val entity = VaultItemEntity(
                name = imported.displayName,
                category = category.uppercase(),
                relativePath = relativePath,
                mimeType = imported.mimeType,
                sizeBytes = imported.sizeBytes,
                packageName = imported.packageName,
                versionName = imported.versionName
            )
            val id = db.vaultItemDao().insert(entity)
            if (category.equals("APKS", ignoreCase = true) && !entity.packageName.isNullOrBlank()) {
                val existing = db.gameProfileDao().getByPackageName(entity.packageName)
                val cleanLabel = imported.appLabel?.takeIf { it.isNotBlank() }
                    ?: entity.name.substringBeforeLast('.').ifBlank { entity.packageName }
                if (existing == null) {
                    db.gameProfileDao().insert(
                        GameProfileEntity(
                            gameName = cleanLabel,
                            packageName = entity.packageName,
                            generalSensitivity = 92,
                            redDotSensitivity = 86,
                            mouseDpi = 800,
                            crosshairStyle = "MINT_RING",
                            hudLayoutJson = "{}",
                            iconPath = imported.iconPath
                        )
                    )
                } else if (imported.iconPath != null) {
                    db.gameProfileDao().update(existing.copy(iconPath = imported.iconPath, gameName = cleanLabel))
                }
            }
            if (category.equals("DRIVERS", ignoreCase = true)) {
                val payload = runCatching { imported.file.readText().take(2048) }.getOrDefault("{}")
                val (parsedName, parsedCategory, parsedVersion) = DriverConfigEngine.extractImportMetadata(
                    payload,
                    imported.displayName.substringBeforeLast('.')
                )
                db.driverPackDao().insert(
                    DriverPackEntity(
                        name = parsedName,
                        category = parsedCategory,
                        version = parsedVersion,
                        summary = "Imported driver config pack stored in Parent Vault.",
                        configPayload = payload,
                        isInstalled = true,
                        isActive = false,
                        sizeBytes = imported.sizeBytes
                    )
                )
            }
            entity.copy(id = id.toInt())
        }
    }

    suspend fun inspectBottle(packageName: String): BottleInspection? =
        storage.inspectBottle(packageName)

    fun getBottleBaseApk(packageName: String): File? =
        storage.getBottleBaseApk(packageName)

    fun persistBottleGpuShader(
        packageName: String,
        shader: com.example.system.MobileShaderPreset,
        resolution: String,
        fps: Int,
        performanceMode: String
    ) {
        com.example.bridge.HardwareShaderBridge.writeBottleGpuShaderFiles(
            bottleDir = storage.bottleDirFor(packageName),
            packageName = packageName,
            shader = shader,
            resolution = resolution,
            fps = fps,
            performanceMode = performanceMode
        )
    }

    suspend fun setGameKeepAlive(profile: GameProfileEntity, enabled: Boolean) = withContext(Dispatchers.IO) {
        db.gameProfileDao().updateKeepAlive(profile.id, enabled)
        storage.writeBottleConfig(
            bottleDir = storage.bottleDirFor(profile.packageName),
            packageName = profile.packageName,
            appLabel = profile.gameName,
            versionName = "bottle",
            resolution = profile.targetResolution,
            fps = profile.targetFps,
            keepAlive = enabled
        )
    }

    suspend fun registerGeneratedVaultFile(
        file: File,
        displayName: String,
        category: String,
        mimeType: String
    ): VaultItemEntity {
        val rel = file.relativeTo(storage.vaultRoot).path
        val entity = VaultItemEntity(
            name = displayName,
            category = category.uppercase(),
            relativePath = rel,
            mimeType = mimeType,
            sizeBytes = file.length()
        )
        val id = db.vaultItemDao().insert(entity)
        return entity.copy(id = id.toInt())
    }

    suspend fun deleteVaultItem(item: VaultItemEntity) {
        storage.deleteVaultFile(item.relativePath)
        db.vaultItemDao().deleteById(item.id)
    }

    suspend fun renameVaultItem(item: VaultItemEntity, newName: String): Boolean {
        val renamed = storage.renameVaultFile(item.relativePath, newName) ?: return false
        val newRel = renamed.relativeTo(storage.vaultRoot).path
        db.vaultItemDao().update(item.copy(name = renamed.name, relativePath = newRel))
        return true
    }

    fun resolveVaultFile(relativePath: String): File = storage.resolveFile(relativePath)

    fun categoryDir(category: String): File = storage.categoryDir(category)

    fun createShareIntent(item: VaultItemEntity): Intent? =
        storage.createShareIntent(item.relativePath, item.mimeType)

    suspend fun getCategorySizes(): Map<String, Long> = storage.computeCategoryBreakdown()

    suspend fun clearTempCaches(): Long = storage.clearTempCaches()

    suspend fun pinWebApp(title: String, url: String, category: String = "GAMING") {
        db.webAppDao().insert(
            WebAppEntity(
                title = title.ifBlank { "Web App" },
                url = if (url.startsWith("http")) url else "https://$url",
                category = category,
                pinnedToDesktop = true,
                isPreinstalled = false
            )
        )
    }

    suspend fun removeWebApp(id: Int) = db.webAppDao().deleteUserApp(id)

    suspend fun activateDriverPack(pack: DriverPackEntity) = withContext(Dispatchers.IO) {
        writeDriverJsonFile(pack)
        db.driverPackDao().deactivateCategory(pack.category)
        db.driverPackDao().installAndActivate(pack.id)
    }

    suspend fun deactivateDriverPack(pack: DriverPackEntity) {
        db.driverPackDao().deactivateById(pack.id)
    }

    suspend fun saveDriverPack(pack: DriverPackEntity, activateImmediately: Boolean): DriverPackEntity =
        withContext(Dispatchers.IO) {
            val file = writeDriverJsonFile(pack)
            val sizedPack = pack.copy(
                sizeBytes = file.length(),
                isInstalled = true,
                updatedAt = System.currentTimeMillis()
            )
            val id = db.driverPackDao().insert(sizedPack).toInt()
            val finalPack = if (sizedPack.id == 0) sizedPack.copy(id = id) else sizedPack
            if (activateImmediately) {
                db.driverPackDao().deactivateCategory(finalPack.category)
                db.driverPackDao().installAndActivate(finalPack.id)
            }
            finalPack
        }

    suspend fun deleteDriverPack(pack: DriverPackEntity) = withContext(Dispatchers.IO) {
        driverPackFile(pack).delete()
        db.driverPackDao().deleteById(pack.id)
    }

    fun exportDriverPackIntent(pack: DriverPackEntity): Intent? {
        val file = writeDriverJsonFile(pack)
        val relPath = file.relativeTo(storage.vaultRoot).path
        return storage.createShareIntent(relPath, "application/json")
    }

    private fun driverPackFile(pack: DriverPackEntity): File {
        val safeName = pack.name.replace(Regex("[^a-zA-Z0-9._-]"), "_").lowercase()
        return File(storage.categoryDir("DRIVERS"), "$safeName.json")
    }

    private fun writeDriverJsonFile(pack: DriverPackEntity): File {
        val file = driverPackFile(pack)
        file.parentFile?.mkdirs()
        file.writeText(pack.configPayload)
        return file
    }

    suspend fun saveStreamProfile(profile: StreamProfileEntity) {
        db.streamProfileDao().insert(profile)
    }

    suspend fun deleteStreamProfile(id: Int) {
        db.streamProfileDao().deleteById(id)
    }

    suspend fun saveGameProfile(profile: GameProfileEntity) {
        if (profile.id == 0) db.gameProfileDao().insert(profile)
        else db.gameProfileDao().update(profile)
    }

    suspend fun importCustomWallpaper(uri: Uri, quotaMb: Long): Result<String> {
        val result = importFileIntoVault(uri, "MEDIA", quotaMb)
        return result.map { item ->
            val absPath = storage.resolveFile(item.relativePath).absolutePath
            prefs.setWallpaper("CUSTOM_PHOTO", absPath)
            absPath
        }
    }

    suspend fun setParentQuotaMb(quotaMb: Long) = prefs.setParentQuotaMb(quotaMb)
    suspend fun setUseWindowsCyanAccent(enabled: Boolean) = prefs.setUseWindowsCyanAccent(enabled)
    suspend fun setShowFpsInTray(enabled: Boolean) = prefs.setShowFpsInTray(enabled)
    suspend fun setGamingBoostAutoClean(enabled: Boolean) = prefs.setGamingBoostAutoClean(enabled)
    suspend fun setWallpaperPreset(presetId: String) = prefs.setWallpaper(presetId)
    suspend fun setActiveShaderId(shaderId: String) = prefs.setActiveShaderId(shaderId)
    suspend fun setEngineResolutionAndFps(resolution: String, fps: Int) =
        prefs.setEngineResolutionAndFps(resolution, fps)
    suspend fun setEnginePerformanceMode(mode: String) = prefs.setEnginePerformanceMode(mode)
    suspend fun setOrientationMode(mode: String) = prefs.setOrientationMode(mode)
    suspend fun setFreeFireMouseEnabled(enabled: Boolean) = prefs.setFreeFireMouseEnabled(enabled)
    suspend fun setYoutubeBackgroundPlay(enabled: Boolean) = prefs.setYoutubeBackgroundPlay(enabled)
    suspend fun setYoutubeAdSkipEnabled(enabled: Boolean) = prefs.setYoutubeAdSkipEnabled(enabled)
}
