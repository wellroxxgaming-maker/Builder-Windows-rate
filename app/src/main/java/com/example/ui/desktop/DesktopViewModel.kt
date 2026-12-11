package com.example.ui.desktop

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.Choreographer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.bridge.BridgeIncomingCommand
import com.example.bridge.HardwareShaderBridge
import com.example.bridge.ShizukuManagerBridge
import com.example.bridge.ShizukuStatus
import com.example.bridge.WellRoxxEngineBridge
import com.example.data.local.AppDatabase
import com.example.data.local.BottleInspection
import com.example.data.local.DesktopPreferences
import com.example.data.local.DesktopPreferencesState
import com.example.data.local.DriverPackEntity
import com.example.data.local.GameProfileEntity
import com.example.data.local.StreamProfileEntity
import com.example.data.local.VaultItemEntity
import com.example.data.local.VaultStorageManager
import com.example.data.local.WebAppEntity
import com.example.data.local.WellRoxxRepository
import com.example.stream.StreamCaptureService
import com.example.stream.StreamSessionBridge
import com.example.system.ActiveDriverTuning
import com.example.system.DriverConfigEngine
import com.example.system.HardwareInspector
import com.example.system.HardwareTelemetry
import com.example.system.MobileShaderPreset
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

data class DesktopUiState(
    val openWindows: List<DesktopWindowInstance> = emptyList(),
    val focusedWindowId: String? = null,
    val startMenuOpen: Boolean = false,
    val startMenuSearch: String = "",
    val contextMenu: DesktopContextMenuState = DesktopContextMenuState(),
    val browserTabs: List<BrowserTab> = listOf(
        BrowserTab("tab_1", "Google Search", "https://www.google.com"),
        BrowserTab("tab_2", "GitHub", "https://github.com")
    ),
    val activeBrowserTabId: String = "tab_1",
    val telemetry: HardwareTelemetry = HardwareTelemetry(),
    val liveFps: Int = 60,
    val vaultItems: List<VaultItemEntity> = emptyList(),
    val vaultUsedBytes: Long = 0L,
    val categorySizes: Map<String, Long> = emptyMap(),
    val webApps: List<WebAppEntity> = emptyList(),
    val driverPacks: List<DriverPackEntity> = emptyList(),
    val activeDriverTuning: ActiveDriverTuning = ActiveDriverTuning(),
    val streamProfiles: List<StreamProfileEntity> = emptyList(),
    val gameProfiles: List<GameProfileEntity> = emptyList(),
    val preferences: DesktopPreferencesState = DesktopPreferencesState(),
    val streamSession: StreamSessionState = StreamSessionState(),
    val activeKeysPressed: Set<String> = emptySet(),
    val selectedBottleInspection: BottleInspection? = null,
    val shizukuStatus: ShizukuStatus = ShizukuStatus(),
    val toast: DesktopBannerToast? = null
)

class DesktopViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getInstance(application)
    private val storage = VaultStorageManager(application)
    private val prefs = DesktopPreferences(application)
    val repository = WellRoxxRepository(db, storage, prefs)
    private val hardwareInspector = HardwareInspector(application)
    val shizukuBridge = ShizukuManagerBridge(application)

    private val _windowState = MutableStateFlow(WindowManagerState())
    private val _telemetry = MutableStateFlow(HardwareTelemetry())
    private val _liveFps = MutableStateFlow(60)
    private val _categorySizes = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val _streamSession = MutableStateFlow(StreamSessionState())
    private val _activeKeys = MutableStateFlow<Set<String>>(emptySet())
    private val _selectedBottleInspection = MutableStateFlow<BottleInspection?>(null)
    private val _toast = MutableStateFlow<DesktopBannerToast?>(null)

    private var nextZIndex = 10
    private var viewportWidthDp: Dp = 400.dp
    private var viewportHeightDp: Dp = 720.dp

    private data class WindowManagerState(
        val openWindows: List<DesktopWindowInstance> = emptyList(),
        val focusedWindowId: String? = null,
        val startMenuOpen: Boolean = false,
        val startMenuSearch: String = "",
        val contextMenu: DesktopContextMenuState = DesktopContextMenuState(),
        val browserTabs: List<BrowserTab> = listOf(
            BrowserTab("tab_1", "Google Search", "https://www.google.com"),
            BrowserTab("tab_2", "GitHub", "https://github.com")
        ),
        val activeBrowserTabId: String = "tab_1"
    )

    val uiState: StateFlow<DesktopUiState> = combine(
        _windowState,
        _telemetry,
        _liveFps,
        repository.vaultItems,
        repository.vaultTotalSizeBytes,
        _categorySizes,
        repository.webApps,
        repository.driverPacks,
        repository.streamProfiles,
        repository.gameProfiles,
        repository.preferences,
        _streamSession,
        _activeKeys,
        _selectedBottleInspection,
        shizukuBridge.status,
        _toast
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val wm = values[0] as WindowManagerState
        val tel = values[1] as HardwareTelemetry
        val fps = values[2] as Int
        val items = values[3] as List<VaultItemEntity>
        val usedBytes = values[4] as Long
        val catSizes = values[5] as Map<String, Long>
        val apps = values[6] as List<WebAppEntity>
        val drivers = values[7] as List<DriverPackEntity>
        val streams = values[8] as List<StreamProfileEntity>
        val games = values[9] as List<GameProfileEntity>
        val prefState = values[10] as DesktopPreferencesState
        val streamSess = values[11] as StreamSessionState
        val keys = values[12] as Set<String>
        val bottleInsp = values[13] as BottleInspection?
        val shizuku = values[14] as ShizukuStatus
        val banner = values[15] as DesktopBannerToast?

        DesktopUiState(
            openWindows = wm.openWindows,
            focusedWindowId = wm.focusedWindowId,
            startMenuOpen = wm.startMenuOpen,
            startMenuSearch = wm.startMenuSearch,
            contextMenu = wm.contextMenu,
            browserTabs = wm.browserTabs,
            activeBrowserTabId = wm.activeBrowserTabId,
            telemetry = tel,
            liveFps = fps,
            vaultItems = items,
            vaultUsedBytes = usedBytes,
            categorySizes = catSizes,
            webApps = apps,
            driverPacks = drivers,
            activeDriverTuning = DriverConfigEngine.resolveActiveTuning(drivers),
            streamProfiles = streams,
            gameProfiles = games,
            preferences = prefState,
            streamSession = streamSess,
            activeKeysPressed = keys,
            selectedBottleInspection = bottleInsp,
            shizukuStatus = shizuku,
            toast = banner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DesktopUiState()
    )

    init {
        shizukuBridge.registerListeners()
        viewModelScope.launch {
            repository.seedInitialDataIfEmpty()
            refreshCategorySizes()
        }
        startTelemetryLoop()
        startFpsSampler()
        startStreamTimerLoop()
        observeCaptureService()
        observeBridgeCommands()
    }

    override fun onCleared() {
        super.onCleared()
        shizukuBridge.unregisterListeners()
    }

    private fun observeBridgeCommands() {
        viewModelScope.launch {
            WellRoxxEngineBridge.incomingCommands.collect { cmd ->
                when (cmd) {
                    is BridgeIncomingCommand.OpenGamingEngine -> {
                        if (!cmd.shaderId.isNullOrBlank()) {
                            repository.setActiveShaderId(cmd.shaderId)
                        }
                        if (!cmd.resolution.isNullOrBlank() || cmd.targetFps != null) {
                            val cur = uiState.value.preferences
                            repository.setEngineResolutionAndFps(
                                cmd.resolution ?: cur.engineResolution,
                                cmd.targetFps ?: cur.engineTargetFps
                            )
                        }
                        if (!cmd.performanceMode.isNullOrBlank()) {
                            repository.setEnginePerformanceMode(cmd.performanceMode)
                        }
                        openOrFocusApp(DesktopAppType.GAMING_HUD)
                        val pkg = cmd.targetPackage
                        if (!pkg.isNullOrBlank()) {
                            applyHardwareShaderAndTuning(
                                packageName = pkg,
                                shaderId = cmd.shaderId ?: uiState.value.preferences.activeShaderId,
                                resolution = cmd.resolution ?: uiState.value.preferences.engineResolution,
                                fps = cmd.targetFps ?: uiState.value.preferences.engineTargetFps,
                                performanceMode = cmd.performanceMode ?: uiState.value.preferences.enginePerformanceMode
                            )
                        }
                    }
                    is BridgeIncomingCommand.OpenPackageInstaller -> {
                        if (!cmd.targetPackage.isNullOrBlank()) {
                            inspectBottle(cmd.targetPackage)
                        }
                        openOrFocusApp(DesktopAppType.PACKAGE_INSTALLER)
                    }
                    is BridgeIncomingCommand.TriggerXiaomiHook -> {
                        openOrFocusApp(DesktopAppType.GAMING_HUD)
                        executeXiaomiSecurityOverride(
                            targetPackage = cmd.targetPackage ?: "com.dts.freefireth",
                            includeDisableJoyose = false
                        )
                    }
                }
            }
        }
    }

    fun updateViewportSize(widthDp: Dp, heightDp: Dp) {
        viewportWidthDp = widthDp
        viewportHeightDp = heightDp
    }

    private fun startTelemetryLoop() {
        viewModelScope.launch {
            while (true) {
                _telemetry.value = hardwareInspector.collectTelemetry()
                delay(2500L)
            }
        }
    }

    private fun startFpsSampler() {
        var frameCount = 0
        var lastWindowNs = System.nanoTime()
        val callback = object : Choreographer.FrameCallback {
            override fun doFrame(frameTimeNanos: Long) {
                frameCount++
                val elapsed = frameTimeNanos - lastWindowNs
                if (elapsed >= 1_000_000_000L) {
                    val fps = ((frameCount * 1_000_000_000L) / elapsed).toInt().coerceIn(1, 144)
                    _liveFps.value = fps
                    frameCount = 0
                    lastWindowNs = frameTimeNanos
                }
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
        Choreographer.getInstance().postFrameCallback(callback)
    }

    private fun observeCaptureService() {
        viewModelScope.launch {
            StreamSessionBridge.isCaptureServiceRunning.collect { running ->
                _streamSession.update { s ->
                    if (!running && s.isScreencastActive) {
                        s.copy(isScreencastActive = false, isLive = false)
                    } else s.copy(isScreencastActive = running)
                }
            }
        }
    }

    private fun startStreamTimerLoop() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                _streamSession.update { s ->
                    if (s.isLive || s.isScreencastActive) {
                        s.copy(elapsedSeconds = s.elapsedSeconds + 1L)
                    } else s
                }
            }
        }
    }

    fun refreshTelemetryNow() {
        viewModelScope.launch {
            _telemetry.value = hardwareInspector.collectTelemetry()
            refreshCategorySizes()
            showToast("Hardware & HID telemetry refreshed")
        }
    }

    private suspend fun refreshCategorySizes() {
        _categorySizes.value = repository.getCategorySizes()
    }

    fun openOrFocusApp(
        appType: DesktopAppType,
        customTitle: String? = null,
        webUrl: String? = null
    ) {
        _windowState.update { state ->
            val existing = if (appType == DesktopAppType.WEB_APP && webUrl != null) {
                state.openWindows.firstOrNull { it.appType == appType && it.webUrl == webUrl }
            } else if (appType != DesktopAppType.WEB_APP) {
                state.openWindows.firstOrNull { it.appType == appType }
            } else null

            if (appType == DesktopAppType.YOUTUBE && uiState.value.preferences.youtubeBackgroundPlay) {
                syncBackgroundMediaService(true, "YouTube")
            }

            if (existing != null) {
                val z = ++nextZIndex
                val updated = state.openWindows.map {
                    if (it.id == existing.id) it.copy(isMinimized = false, zIndex = z) else it
                }
                state.copy(
                    openWindows = updated,
                    focusedWindowId = existing.id,
                    startMenuOpen = false,
                    contextMenu = DesktopContextMenuState()
                )
            } else {
                val isWide = viewportWidthDp >= 640.dp
                val isShortPhoneLandscape = viewportHeightDp < 520.dp
                val defaultW = if (isWide) 560.dp else (viewportWidthDp - 20.dp).coerceAtLeast(280.dp)
                val defaultH = (viewportHeightDp - 24.dp).coerceIn(200.dp, 460.dp)
                val stagger = (state.openWindows.size % 4) * 12
                val startX = if (isWide && !isShortPhoneLandscape) (36 + stagger).dp else 8.dp
                val startY = if (isWide && !isShortPhoneLandscape) (16 + stagger / 2).dp else 8.dp
                val z = ++nextZIndex
                val newWin = DesktopWindowInstance(
                    id = "${appType.name}_${UUID.randomUUID().toString().take(6)}",
                    appType = appType,
                    title = customTitle ?: appType.defaultTitle,
                    webUrl = webUrl,
                    offsetX = startX,
                    offsetY = startY,
                    width = defaultW,
                    height = defaultH,
                    zIndex = z,
                    isMinimized = false,
                    isMaximized = isShortPhoneLandscape || !isWide
                )
                state.copy(
                    openWindows = state.openWindows + newWin,
                    focusedWindowId = newWin.id,
                    startMenuOpen = false,
                    contextMenu = DesktopContextMenuState()
                )
            }
        }
    }

    fun focusWindow(windowId: String) {
        _windowState.update { state ->
            val z = ++nextZIndex
            state.copy(
                openWindows = state.openWindows.map {
                    if (it.id == windowId) it.copy(zIndex = z, isMinimized = false) else it
                },
                focusedWindowId = windowId,
                startMenuOpen = false,
                contextMenu = DesktopContextMenuState()
            )
        }
    }

    fun toggleMinimizeFromTaskbar(windowId: String) {
        _windowState.update { state ->
            val target = state.openWindows.firstOrNull { it.id == windowId } ?: return@update state
            if (target.isMinimized || state.focusedWindowId != windowId) {
                val z = ++nextZIndex
                state.copy(
                    openWindows = state.openWindows.map {
                        if (it.id == windowId) it.copy(isMinimized = false, zIndex = z) else it
                    },
                    focusedWindowId = windowId,
                    startMenuOpen = false
                )
            } else {
                val nextFocused = state.openWindows
                    .filter { it.id != windowId && !it.isMinimized }
                    .maxByOrNull { it.zIndex }?.id
                state.copy(
                    openWindows = state.openWindows.map {
                        if (it.id == windowId) it.copy(isMinimized = true) else it
                    },
                    focusedWindowId = nextFocused,
                    startMenuOpen = false
                )
            }
        }
    }

    fun minimizeWindow(windowId: String) {
        _windowState.update { state ->
            val nextFocused = state.openWindows
                .filter { it.id != windowId && !it.isMinimized }
                .maxByOrNull { it.zIndex }?.id
            state.copy(
                openWindows = state.openWindows.map {
                    if (it.id == windowId) it.copy(isMinimized = true) else it
                },
                focusedWindowId = nextFocused
            )
        }
    }

    fun minimizeAllWindows() {
        _windowState.update { state ->
            state.copy(
                openWindows = state.openWindows.map { it.copy(isMinimized = true) },
                focusedWindowId = null,
                startMenuOpen = false,
                contextMenu = DesktopContextMenuState()
            )
        }
    }

    fun toggleMaximizeWindow(windowId: String) {
        _windowState.update { state ->
            val z = ++nextZIndex
            state.copy(
                openWindows = state.openWindows.map {
                    if (it.id == windowId) it.copy(isMaximized = !it.isMaximized, zIndex = z) else it
                },
                focusedWindowId = windowId
            )
        }
    }

    fun closeWindow(windowId: String) {
        _windowState.update { state ->
            val closing = state.openWindows.firstOrNull { it.id == windowId }
            if (closing?.appType == DesktopAppType.YOUTUBE) {
                syncBackgroundMediaService(false)
            }
            val remaining = state.openWindows.filterNot { it.id == windowId }
            val nextFocused = remaining.filter { !it.isMinimized }.maxByOrNull { it.zIndex }?.id
            state.copy(
                openWindows = remaining,
                focusedWindowId = nextFocused
            )
        }
    }

    fun moveWindow(windowId: String, deltaX: Dp, deltaY: Dp) {
        _windowState.update { state ->
            state.copy(
                openWindows = state.openWindows.map { win ->
                    if (win.id == windowId && !win.isMaximized) {
                        val maxX = (viewportWidthDp - 120.dp).coerceAtLeast(0.dp)
                        val maxY = (viewportHeightDp - 80.dp).coerceAtLeast(0.dp)
                        win.copy(
                            offsetX = (win.offsetX + deltaX).coerceIn(0.dp, maxX),
                            offsetY = (win.offsetY + deltaY).coerceIn(0.dp, maxY)
                        )
                    } else win
                }
            )
        }
    }

    fun resizeWindow(windowId: String, deltaW: Dp, deltaH: Dp) {
        _windowState.update { state ->
            state.copy(
                openWindows = state.openWindows.map { win ->
                    if (win.id == windowId && !win.isMaximized) {
                        win.copy(
                            width = (win.width + deltaW).coerceIn(260.dp, viewportWidthDp),
                            height = (win.height + deltaH).coerceIn(180.dp, viewportHeightDp)
                        )
                    } else win
                }
            )
        }
    }

    fun cycleFocusedWindow() {
        _windowState.update { state ->
            if (state.openWindows.isEmpty()) return@update state
            val currentIdx = state.openWindows.indexOfFirst { it.id == state.focusedWindowId }
            val nextIdx = (currentIdx + 1) % state.openWindows.size
            val nextWin = state.openWindows[nextIdx]
            val z = ++nextZIndex
            state.copy(
                openWindows = state.openWindows.map {
                    if (it.id == nextWin.id) it.copy(isMinimized = false, zIndex = z) else it
                },
                focusedWindowId = nextWin.id,
                startMenuOpen = false
            )
        }
    }

    fun toggleStartMenu() {
        _windowState.update {
            it.copy(
                startMenuOpen = !it.startMenuOpen,
                contextMenu = DesktopContextMenuState()
            )
        }
    }

    fun closeStartMenu() {
        _windowState.update { it.copy(startMenuOpen = false) }
    }

    fun updateStartMenuSearch(query: String) {
        _windowState.update { it.copy(startMenuSearch = query) }
    }

    fun showContextMenu(xPx: Float, yPx: Float) {
        _windowState.update {
            it.copy(
                contextMenu = DesktopContextMenuState(visible = true, xPx = xPx, yPx = yPx),
                startMenuOpen = false
            )
        }
    }

    fun dismissContextMenu() {
        _windowState.update { it.copy(contextMenu = DesktopContextMenuState()) }
    }

    // Browser Tab operations
    fun addBrowserTab(url: String = "https://www.google.com", title: String = "New Tab") {
        val newTab = BrowserTab(
            id = "tab_${UUID.randomUUID().toString().take(6)}",
            title = title,
            url = if (url.startsWith("http")) url else "https://$url"
        )
        _windowState.update {
            it.copy(
                browserTabs = it.browserTabs + newTab,
                activeBrowserTabId = newTab.id
            )
        }
    }

    fun selectBrowserTab(tabId: String) {
        _windowState.update { it.copy(activeBrowserTabId = tabId) }
    }

    fun closeBrowserTab(tabId: String) {
        _windowState.update { state ->
            if (state.browserTabs.size <= 1) return@update state
            val remaining = state.browserTabs.filterNot { it.id == tabId }
            val active = if (state.activeBrowserTabId == tabId) remaining.last().id else state.activeBrowserTabId
            state.copy(browserTabs = remaining, activeBrowserTabId = active)
        }
    }

    fun updateBrowserTabInfo(tabId: String, title: String?, url: String?) {
        _windowState.update { state ->
            state.copy(
                browserTabs = state.browserTabs.map { tab ->
                    if (tab.id == tabId) {
                        tab.copy(
                            title = title?.takeIf { it.isNotBlank() }?.take(22) ?: tab.title,
                            url = url ?: tab.url
                        )
                    } else tab
                }
            )
        }
    }

    // Vault & WebApps & Drivers
    fun importToVault(uri: Uri, category: String) {
        viewModelScope.launch {
            val quotaMb = uiState.value.preferences.parentQuotaMb
            repository.importFileIntoVault(uri, category, quotaMb)
                .onSuccess { item ->
                    refreshCategorySizes()
                    if (category.equals("APKS", ignoreCase = true) && !item.packageName.isNullOrBlank()) {
                        inspectBottle(item.packageName)
                        showToast("Installed inside Bottle (app storage only): ${item.name}")
                    } else {
                        showToast("Installed into Parent Vault: ${item.name}")
                    }
                }
                .onFailure { err ->
                    showToast(err.message ?: "Import failed", isError = true)
                }
        }
    }

    fun inspectBottle(packageName: String) {
        viewModelScope.launch {
            _selectedBottleInspection.value = repository.inspectBottle(packageName)
        }
    }

    fun openBottleWorkspace(packageName: String, displayName: String) {
        inspectBottle(packageName)
        openOrFocusApp(DesktopAppType.PACKAGE_INSTALLER, "Bottle • $displayName")
    }

    fun registerEditedFile(file: File, category: String, mimeType: String) {
        viewModelScope.launch {
            repository.registerGeneratedVaultFile(file, file.name, category, mimeType)
            refreshCategorySizes()
            showToast("Saved to Vault/${category.lowercase()}: ${file.name}")
        }
    }

    fun deleteVaultItem(item: VaultItemEntity) {
        viewModelScope.launch {
            repository.deleteVaultItem(item)
            refreshCategorySizes()
            showToast("Deleted ${item.name} from Vault")
        }
    }

    fun renameVaultItem(item: VaultItemEntity, newName: String) {
        viewModelScope.launch {
            if (repository.renameVaultItem(item, newName)) {
                showToast("Renamed to $newName")
            } else {
                showToast("Could not rename file", isError = true)
            }
        }
    }

    fun pinWebApp(title: String, url: String, category: String = "GAMING") {
        viewModelScope.launch {
            repository.pinWebApp(title, url, category)
            showToast("Pinned \"$title\" to Desktop & Start Menu")
        }
    }

    fun removeWebApp(app: WebAppEntity) {
        viewModelScope.launch {
            repository.removeWebApp(app.id)
            showToast("Removed ${app.title}")
        }
    }

    fun toggleDriverPack(pack: DriverPackEntity) {
        viewModelScope.launch {
            if (pack.isActive) {
                repository.deactivateDriverPack(pack)
                showToast("Deactivated ${pack.name}")
            } else {
                repository.activateDriverPack(pack)
                refreshCategorySizes()
                showToast("Installed & Activated ${pack.name}")
            }
        }
    }

    fun saveDriverPack(pack: DriverPackEntity, activateImmediately: Boolean = true) {
        viewModelScope.launch {
            repository.saveDriverPack(pack, activateImmediately)
            refreshCategorySizes()
            showToast(
                if (activateImmediately) "Saved & Activated ${pack.name}"
                else "Saved config pack ${pack.name}"
            )
        }
    }

    fun deleteDriverPack(pack: DriverPackEntity) {
        viewModelScope.launch {
            repository.deleteDriverPack(pack)
            refreshCategorySizes()
            showToast("Removed driver pack ${pack.name}")
        }
    }

    fun createDriverPackShareIntent(pack: DriverPackEntity): Intent? {
        return repository.exportDriverPackIntent(pack)
    }

    // Preferences
    fun setParentQuotaMb(quotaMb: Long) {
        viewModelScope.launch { repository.setParentQuotaMb(quotaMb) }
    }

    fun setUseWindowsCyanAccent(enabled: Boolean) {
        viewModelScope.launch { repository.setUseWindowsCyanAccent(enabled) }
    }

    fun setShowFpsInTray(enabled: Boolean) {
        viewModelScope.launch { repository.setShowFpsInTray(enabled) }
    }

    fun setGamingBoostAutoClean(enabled: Boolean) {
        viewModelScope.launch { repository.setGamingBoostAutoClean(enabled) }
    }

    fun setWallpaperPreset(presetId: String) {
        viewModelScope.launch {
            repository.setWallpaperPreset(presetId)
            showToast("Desktop wallpaper updated")
        }
    }

    fun importCustomWallpaper(uri: Uri) {
        viewModelScope.launch {
            val quotaMb = uiState.value.preferences.parentQuotaMb
            repository.importCustomWallpaper(uri, quotaMb)
                .onSuccess {
                    refreshCategorySizes()
                    showToast("Custom wallpaper saved inside Parent Vault")
                }
                .onFailure { err ->
                    showToast(err.message ?: "Failed to set wallpaper", isError = true)
                }
        }
    }

    fun setActiveShaderId(shaderId: String) {
        viewModelScope.launch {
            repository.setActiveShaderId(shaderId)
            showToast("Mobile Shader activated: $shaderId")
        }
    }

    fun setEngineResolutionAndFps(resolution: String, fps: Int) {
        viewModelScope.launch {
            repository.setEngineResolutionAndFps(resolution, fps)
            showToast("Gaming Engine target: $resolution @ ${fps}FPS")
        }
    }

    fun setEnginePerformanceMode(mode: String) {
        viewModelScope.launch {
            repository.setEnginePerformanceMode(mode)
            showToast("Performance Mode: $mode")
        }
    }

    fun setOrientationMode(mode: String) {
        viewModelScope.launch {
            repository.setOrientationMode(mode)
            showToast("Display Orientation: $mode")
        }
    }

    fun setFreeFireMouseEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setFreeFireMouseEnabled(enabled)
            showToast(if (enabled) "Free Fire Mouse Setup ON" else "Free Fire Mouse Setup OFF (Touch Mode)")
        }
    }

    fun setYoutubeBackgroundPlay(enabled: Boolean) {
        viewModelScope.launch {
            repository.setYoutubeBackgroundPlay(enabled)
            syncBackgroundMediaService(enabled)
            showToast(if (enabled) "YouTube Background Play ON" else "YouTube Background Play OFF")
        }
    }

    fun setYoutubeAdSkipEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setYoutubeAdSkipEnabled(enabled)
            showToast(if (enabled) "YouTube Auto Ad-Skip ON" else "YouTube Auto Ad-Skip OFF")
        }
    }

    fun syncBackgroundMediaService(active: Boolean, title: String = "YouTube Background Audio") {
        val app = getApplication<Application>()
        if (active) {
            val intent = Intent(app, com.example.stream.BackgroundMediaService::class.java).apply {
                putExtra(com.example.stream.BackgroundMediaService.EXTRA_TITLE, title)
            }
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    app.startForegroundService(intent)
                } else {
                    app.startService(intent)
                }
            }
        } else {
            val stop = Intent(app, com.example.stream.BackgroundMediaService::class.java).apply {
                action = com.example.stream.BackgroundMediaService.ACTION_STOP
            }
            runCatching { app.startService(stop) }
        }
    }

    fun isWirelessOrAdbEnabled(): Boolean {
        val resolver = getApplication<Application>().contentResolver
        val adbOn = runCatching {
            Settings.Global.getInt(resolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)
        val wifiAdbOn = runCatching {
            Settings.Global.getInt(resolver, "adb_wifi_enabled", 0) == 1
        }.getOrDefault(false)
        return adbOn || wifiAdbOn
    }

    fun isWirelessAdbActive(): Boolean {
        return runCatching {
            Settings.Global.getInt(getApplication<Application>().contentResolver, "adb_wifi_enabled", 0) == 1
        }.getOrDefault(false)
    }

    fun openWirelessDebuggingSettings() {
        val app = getApplication<Application>()
        val devIntent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching {
            app.startActivity(devIntent)
            showToast("Opening Developer / Wireless Debugging settings")
        }.onFailure {
            val fallback = Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            runCatching { app.startActivity(fallback) }
        }
    }

    fun openXiaomiSecurityCenter() {
        val app = getApplication<Application>()
        val miuiIntent = app.packageManager.getLaunchIntentForPackage("com.miui.securitycenter")
        if (miuiIntent != null) {
            miuiIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(miuiIntent)
            showToast("Opening Xiaomi Security / Game Turbo")
        } else {
            val fallback = Intent(Settings.ACTION_APPLICATION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                app.startActivity(fallback)
                showToast("Xiaomi Security package not present; opened Android App Settings")
            }
        }
    }

    // Gaming & Booster
    fun saveGameProfile(profile: GameProfileEntity) {
        viewModelScope.launch {
            repository.saveGameProfile(profile)
            showToast("Saved ${profile.gameName} profile (${profile.targetResolution}@${profile.targetFps}fps)")
        }
    }

    fun setGameKeepAlive(profile: GameProfileEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setGameKeepAlive(profile, enabled)
            if (enabled) {
                syncBackgroundMediaService(true, "${profile.gameName} Bottle Task")
            }
            showToast(
                if (enabled) "${profile.gameName}: Background Task Keep-Alive ON"
                else "${profile.gameName}: Background Task Keep-Alive OFF"
            )
        }
    }

    fun runGamingBoost() {
        viewModelScope.launch {
            val cleared = repository.clearTempCaches()
            _telemetry.value = hardwareInspector.collectTelemetry()
            val kb = cleared / 1024L
            showToast("Boost active • Freed ${kb} KB temp cache • Ready for gaming")
        }
    }

    fun isPackageInstalled(packageName: String): Boolean {
        val pm = getApplication<Application>().packageManager
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageInfo(packageName, 0)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun authorizeShizuku() {
        val msg = shizukuBridge.requestPermission()
        showToast(msg)
    }

    fun refreshShizukuStatus() {
        shizukuBridge.refreshState()
        val s = shizukuBridge.status.value
        showToast(
            when {
                s.isReadyForDirectExec -> "Shizuku Ready (UID=${s.serverUid}, v${s.serverVersion})"
                s.isBinderAlive -> "Shizuku running — tap Authorize Shizuku"
                s.isShizukuAppInstalled -> "Shizuku installed but stopped — start via Wireless Debugging"
                else -> "Shizuku Manager not installed"
            }
        )
    }

    fun applyHardwareShaderAndTuning(
        packageName: String,
        shaderId: String,
        resolution: String,
        fps: Int,
        performanceMode: String
    ) {
        viewModelScope.launch {
            val shader = MobileShaderPreset.entries.firstOrNull { it.id == shaderId } ?: MobileShaderPreset.BLUE_HDR
            repository.persistBottleGpuShader(packageName, shader, resolution, fps, performanceMode)
            val hwCmd = HardwareShaderBridge.buildHardwareShaderHookCommand(
                packageName = packageName,
                shader = shader,
                resolution = resolution,
                fps = fps,
                performanceMode = performanceMode
            )
            if (shizukuBridge.status.value.isReadyForDirectExec) {
                shizukuBridge.executeShellCommand(hwCmd)
                    .onSuccess {
                        showToast("Applied ${shader.title} ($resolution@${fps}FPS) via Shizuku GPU/GameManager hook")
                    }
                    .onFailure { err ->
                        showToast("Saved Bottle GPU config • Shizuku: ${err.message}", isError = true)
                    }
            } else {
                showToast("Saved ${shader.title} ($resolution@${fps}FPS) to Bottle GPU hook • Authorize Shizuku to push live")
            }
        }
    }

    fun resetHardwareDisplayHooks() {
        viewModelScope.launch {
            val cmd = HardwareShaderBridge.buildResetDisplayCommand()
            if (shizukuBridge.status.value.isReadyForDirectExec) {
                shizukuBridge.executeShellCommand(cmd)
                    .onSuccess { showToast("Reset display wm size & SurfaceFlinger shader via Shizuku") }
                    .onFailure { showToast(it.message ?: "Reset failed", isError = true) }
            } else {
                showToast("Authorize Shizuku or run: $cmd")
            }
        }
    }

    fun executeXiaomiSecurityOverride(
        targetPackage: String,
        includeDisableJoyose: Boolean = false
    ) {
        viewModelScope.launch {
            val prefsState = uiState.value.preferences
            val shader = MobileShaderPreset.entries.firstOrNull { it.id == prefsState.activeShaderId }
                ?: MobileShaderPreset.BLUE_HDR
            val script = WellRoxxEngineBridge.buildXiaomiSecurityOverrideScript(
                wellRoxxPackage = getApplication<Application>().packageName,
                targetGamePackage = targetPackage,
                shader = shader,
                resolution = prefsState.engineResolution,
                fps = prefsState.engineTargetFps,
                performanceMode = prefsState.enginePerformanceMode,
                includeDisableMiuiSecurity = includeDisableJoyose
            )
            if (shizukuBridge.status.value.isReadyForDirectExec) {
                val runnableLines = script.lines()
                    .filter { it.isNotBlank() && !it.startsWith("#") && !it.startsWith("am start") }
                    .joinToString(" ; ")
                shizukuBridge.executeShellCommand(runnableLines)
                    .onSuccess {
                        showToast("Xiaomi Security handover applied via Shizuku — Well Roxx Gaming Engine active")
                    }
                    .onFailure { err ->
                        showToast("Xiaomi handover error: ${err.message}", isError = true)
                    }
            } else {
                showToast("Authorize Shizuku to run Xiaomi Security override live, or copy ADB Hook script")
            }
        }
    }

    fun executeShizukuBottleLaunch(packageName: String, displayName: String) {
        viewModelScope.launch {
            val prefsState = uiState.value.preferences
            val shader = MobileShaderPreset.entries.firstOrNull { it.id == prefsState.activeShaderId }
                ?: MobileShaderPreset.BLUE_HDR
            repository.persistBottleGpuShader(
                packageName = packageName,
                shader = shader,
                resolution = prefsState.engineResolution,
                fps = prefsState.engineTargetFps,
                performanceMode = prefsState.enginePerformanceMode
            )

            val bottleApk = repository.getBottleBaseApk(packageName)
            val shizukuReady = shizukuBridge.status.value.isReadyForDirectExec

            if (shizukuReady && bottleApk != null) {
                val cmd = HardwareShaderBridge.buildShizukuBottleInstallAndLaunchCommand(
                    apkAbsolutePath = bottleApk.absolutePath,
                    packageName = packageName,
                    shader = shader,
                    resolution = prefsState.engineResolution,
                    fps = prefsState.engineTargetFps,
                    performanceMode = prefsState.enginePerformanceMode
                )
                showToast("Provisioning $displayName via Shizuku + Hardware Shader...")
                shizukuBridge.executeShellCommand(cmd)
                    .onSuccess {
                        showToast("Launched $displayName with ${shader.title} (${prefsState.engineResolution}@${prefsState.engineTargetFps})")
                    }
                    .onFailure { err ->
                        showToast("Shizuku launch failed: ${err.message}", isError = true)
                    }
                return@launch
            }

            if (isPackageInstalled(packageName)) {
                if (shizukuReady) {
                    val hwCmd = HardwareShaderBridge.buildHardwareShaderHookCommand(
                        packageName = packageName,
                        shader = shader,
                        resolution = prefsState.engineResolution,
                        fps = prefsState.engineTargetFps,
                        performanceMode = prefsState.enginePerformanceMode
                    )
                    shizukuBridge.executeShellCommand(hwCmd)
                }
                val app = getApplication<Application>()
                val launchIntent = app.packageManager.getLaunchIntentForPackage(packageName)
                if (launchIntent != null) {
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    app.startActivity(launchIntent)
                    showToast("Launching $displayName with ${shader.title}...")
                    return@launch
                }
            }

            // Never redirect to Web/Cloud or Play Store for a Bottle APK; open Bottle Inspector with Shizuku/ADB bridge
            openBottleWorkspace(packageName, displayName)
            showToast("Authorize Shizuku or run Wireless ADB bridge to execute $displayName container")
        }
    }

    fun openBottleOrLaunch(packageName: String, displayName: String) {
        val hasBottleApk = uiState.value.vaultItems.any { it.category == "APKS" && it.packageName == packageName }
        if (hasBottleApk) {
            if (shizukuBridge.status.value.isReadyForDirectExec || isPackageInstalled(packageName)) {
                executeShizukuBottleLaunch(packageName, displayName)
            } else {
                openBottleWorkspace(packageName, displayName)
            }
            return
        }
        val app = getApplication<Application>()
        val launchIntent = app.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            executeShizukuBottleLaunch(packageName, displayName)
        } else {
            openBottleWorkspace(packageName, displayName)
        }
    }

    fun launchInstalledAppOrStore(packageName: String, displayName: String) {
        val app = getApplication<Application>()
        val launchIntent = app.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            app.startActivity(launchIntent)
            showToast("Launching $displayName...")
        } else {
            val storeIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching {
                app.startActivity(storeIntent)
                showToast("Opening $displayName in Play Store")
            }.onFailure {
                showToast("Unable to open store link for $displayName", isError = true)
            }
        }
    }

    // Stream Studio & Lightweight Floating Overlay
    fun selectStreamProfile(profile: StreamProfileEntity) {
        _streamSession.update {
            it.copy(
                activePlatform = profile.platform,
                activeIngestUrl = profile.ingestUrl,
                activeResolution = profile.resolution,
                activeFps = profile.fps,
                activeBitrateKbps = profile.bitrateKbps
            )
        }
    }

    fun saveStreamProfile(profile: StreamProfileEntity) {
        viewModelScope.launch {
            repository.saveStreamProfile(profile)
            selectStreamProfile(profile)
            showToast("Saved stream preset: ${profile.name}")
        }
    }

    fun startLightweightStreamOverlay(withForegroundCapture: Boolean) {
        val app = getApplication<Application>()
        val current = _streamSession.value
        if (withForegroundCapture) {
            val svcIntent = Intent(app, StreamCaptureService::class.java).apply {
                putExtra(StreamCaptureService.EXTRA_PROFILE_NAME, "${current.activePlatform} (${current.activeResolution}@${current.activeFps})")
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                app.startForegroundService(svcIntent)
            } else {
                app.startService(svcIntent)
            }
        }
        _streamSession.update {
            it.copy(
                isLive = true,
                isScreencastActive = withForegroundCapture || it.isScreencastActive,
                elapsedSeconds = if (it.isLive) it.elapsedSeconds else 0L
            )
        }
        showToast("Screencast active on bottom bar (${current.activePlatform})")
    }

    fun stopLightweightStreamOverlay() {
        val app = getApplication<Application>()
        val stopIntent = Intent(app, StreamCaptureService::class.java).apply {
            action = StreamCaptureService.ACTION_STOP
        }
        app.startService(stopIntent)
        _streamSession.update {
            it.copy(
                isLive = false,
                isScreencastActive = false,
                elapsedSeconds = 0L
            )
        }
        showToast("Screencast stopped")
    }

    fun toggleStreamMicMute() {
        _streamSession.update { it.copy(isMicMuted = !it.isMicMuted) }
    }

    fun toggleCameraOverlay() {
        _streamSession.update { it.copy(isFacecamPipOn = !it.isFacecamPipOn) }
    }

    // Physical Keyboard HUD tracking
    fun recordKeyPressed(keyLabel: String, pressed: Boolean) {
        _activeKeys.update { current ->
            if (pressed) current + keyLabel else current - keyLabel
        }
    }

    fun handleHardwareShortcut(ctrl: Boolean, alt: Boolean, keyName: String): Boolean {
        return when {
            (ctrl && keyName == "ESC") || keyName == "META" -> {
                toggleStartMenu()
                true
            }
            alt && keyName == "TAB" -> {
                cycleFocusedWindow()
                true
            }
            ctrl && keyName == "W" -> {
                uiState.value.focusedWindowId?.let { closeWindow(it) }
                true
            }
            ctrl && keyName == "M" -> {
                uiState.value.focusedWindowId?.let { minimizeWindow(it) }
                true
            }
            keyName == "F11" -> {
                uiState.value.focusedWindowId?.let { toggleMaximizeWindow(it) }
                true
            }
            keyName == "ESCAPE" && uiState.value.startMenuOpen -> {
                closeStartMenu()
                true
            }
            else -> false
        }
    }

    fun showToast(message: String, isError: Boolean = false) {
        val newToast = DesktopBannerToast(message = message, isError = isError)
        _toast.value = newToast
        viewModelScope.launch {
            delay(3200L)
            if (_toast.value?.id == newToast.id) {
                _toast.value = null
            }
        }
    }
}
