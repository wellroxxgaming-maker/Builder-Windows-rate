package com.example

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import com.example.bridge.BridgeIncomingCommand
import com.example.bridge.WellRoxxEngineBridge
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.apps.ChromeBrowserWindow
import com.example.ui.apps.DriverInspectorWindow
import com.example.ui.apps.FileManagerWindow
import com.example.ui.apps.GamingHudWindow
import com.example.ui.apps.MediaStudioWindow
import com.example.ui.apps.MintTerminalWindow
import com.example.ui.apps.PackageInstallerWindow
import com.example.ui.apps.SettingsWindow
import com.example.ui.apps.ShaderLabWindow
import com.example.ui.apps.SingleWebAppWindow
import com.example.ui.apps.StreamStudioWindow
import com.example.ui.apps.TaskManagerWindow
import com.example.ui.apps.TextEditorWindow
import com.example.ui.apps.ThisPcWindow
import com.example.ui.apps.VaultAndStoreWindow
import com.example.ui.desktop.DesktopAppType
import com.example.ui.desktop.DesktopShell
import com.example.ui.desktop.DesktopViewModel
import com.example.ui.theme.BroadcastCoral
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.WellRoxxTheme

class MainActivity : ComponentActivity() {

    private fun dispatchCompanionIntent(incoming: Intent?) {
        val safeIntent = incoming ?: return
        val bridgeAction = safeIntent.getStringExtra("bridge_action") ?: safeIntent.action ?: return
        val targetPkg = safeIntent.getStringExtra(WellRoxxEngineBridge.EXTRA_TARGET_PACKAGE)
        val shaderId = safeIntent.getStringExtra(WellRoxxEngineBridge.EXTRA_SHADER_ID)
        val resolution = safeIntent.getStringExtra(WellRoxxEngineBridge.EXTRA_RESOLUTION)
        val fps = safeIntent.getIntExtra(WellRoxxEngineBridge.EXTRA_TARGET_FPS, 0).takeIf { it > 0 }
        val perfMode = safeIntent.getStringExtra(WellRoxxEngineBridge.EXTRA_PERFORMANCE_MODE)

        when (bridgeAction) {
            WellRoxxEngineBridge.ACTION_OPEN_PACKAGE_INSTALLER -> {
                WellRoxxEngineBridge.emitCommand(BridgeIncomingCommand.OpenPackageInstaller(targetPkg))
            }
            WellRoxxEngineBridge.ACTION_HOOK_XIAOMI_GAME_TURBO -> {
                WellRoxxEngineBridge.emitCommand(BridgeIncomingCommand.TriggerXiaomiHook(targetPkg))
            }
            WellRoxxEngineBridge.ACTION_LAUNCH_GAME_ENGINE,
            WellRoxxEngineBridge.ACTION_APPLY_SHADER_AND_TUNE -> {
                WellRoxxEngineBridge.emitCommand(
                    BridgeIncomingCommand.OpenGamingEngine(
                        targetPackage = targetPkg,
                        shaderId = shaderId,
                        resolution = resolution,
                        targetFps = fps,
                        performanceMode = perfMode
                    )
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dispatchCompanionIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        dispatchCompanionIntent(intent)
        setContent {
            val viewModel: DesktopViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val context = LocalContext.current

            LaunchedEffect(uiState.preferences.orientationMode) {
                requestedOrientation = when (uiState.preferences.orientationMode) {
                    "PORTRAIT" -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                    "AUTO" -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                    else -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                }
            }

            val projectionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                if (result.resultCode == Activity.RESULT_OK) {
                    viewModel.startLightweightStreamOverlay(withForegroundCapture = true)
                } else {
                    viewModel.startLightweightStreamOverlay(withForegroundCapture = false)
                }
            }

            val notificationPermLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) {
                val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                projectionLauncher.launch(mpm.createScreenCaptureIntent())
            }

            val requestStreamCapture: () -> Unit = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else {
                    val mpm = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                    projectionLauncher.launch(mpm.createScreenCaptureIntent())
                }
            }

            WellRoxxTheme(
                useWindowsCyanAccent = uiState.preferences.useWindowsCyanAccent
            ) {
                DesktopShell(
                    uiState = uiState,
                    viewModel = viewModel,
                    onRequestMediaProjection = requestStreamCapture
                ) { window ->
                    when (window.appType) {
                        DesktopAppType.THIS_PC -> ThisPcWindow(
                            uiState = uiState,
                            viewModel = viewModel
                        )

                        DesktopAppType.PACKAGE_INSTALLER -> PackageInstallerWindow(
                            uiState = uiState,
                            viewModel = viewModel
                        )

                        DesktopAppType.CHROME_BROWSER -> ChromeBrowserWindow(
                            uiState = uiState,
                            viewModel = viewModel
                        )

                        DesktopAppType.YOUTUBE -> SingleWebAppWindow(
                            initialUrl = "https://m.youtube.com",
                            accentColor = BroadcastCoral,
                            quickLinks = listOf(
                                "Home" to "https://m.youtube.com",
                                "Sign In" to "https://accounts.google.com/ServiceLogin?service=youtube",
                                "Gaming" to "https://m.youtube.com/gaming",
                                "Music" to "https://music.youtube.com",
                                "Live" to "https://m.youtube.com/channel/UC4R8DWoMoI7CAwX8_LjQHig"
                            ),
                            isYouTubeMode = true,
                            backgroundPlayEnabled = uiState.preferences.youtubeBackgroundPlay,
                            adSkipEnabled = uiState.preferences.youtubeAdSkipEnabled,
                            onToggleBackgroundPlay = { viewModel.setYoutubeBackgroundPlay(it) },
                            onToggleAdSkip = { viewModel.setYoutubeAdSkipEnabled(it) }
                        )

                        DesktopAppType.APP_VAULT -> VaultAndStoreWindow(
                            uiState = uiState,
                            viewModel = viewModel
                        )

                        DesktopAppType.FILE_MANAGER -> FileManagerWindow(
                            uiState = uiState,
                            viewModel = viewModel
                        )

                        DesktopAppType.MEDIA_STUDIO -> MediaStudioWindow(
                            viewModel = viewModel
                        )

                        DesktopAppType.DRIVER_INSPECTOR -> DriverInspectorWindow(
                            uiState = uiState,
                            viewModel = viewModel
                        )

                        DesktopAppType.SHADER_LAB -> ShaderLabWindow(
                            uiState = uiState,
                            viewModel = viewModel
                        )

                        DesktopAppType.GAMING_HUD -> GamingHudWindow(
                            uiState = uiState,
                            viewModel = viewModel
                        )

                        DesktopAppType.STREAM_STUDIO -> StreamStudioWindow(
                            uiState = uiState,
                            viewModel = viewModel,
                            onRequestMediaProjection = requestStreamCapture,
                            onMinimizeToBottomBar = { viewModel.minimizeWindow(window.id) }
                        )

                        DesktopAppType.TERMINAL -> MintTerminalWindow(
                            uiState = uiState,
                            viewModel = viewModel
                        )

                        DesktopAppType.TEXT_EDITOR -> TextEditorWindow(
                            viewModel = viewModel
                        )

                        DesktopAppType.TASK_MANAGER -> TaskManagerWindow(
                            uiState = uiState,
                            viewModel = viewModel
                        )

                        DesktopAppType.SETTINGS -> SettingsWindow(
                            uiState = uiState,
                            viewModel = viewModel
                        )

                        DesktopAppType.WEB_APP -> SingleWebAppWindow(
                            initialUrl = window.webUrl ?: "https://www.google.com",
                            accentColor = ElectricCyan
                        )
                    }
                }
            }
        }
    }
}
