package com.example.ui.apps

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cast
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.StreamProfileEntity
import com.example.ui.desktop.DesktopUiState
import com.example.ui.desktop.DesktopViewModel
import com.example.ui.theme.BroadcastCoral
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SlateBorder
import java.util.Locale

@Composable
fun StreamStudioWindow(
    uiState: DesktopUiState,
    viewModel: DesktopViewModel,
    onRequestMediaProjection: () -> Unit,
    onMinimizeToBottomBar: () -> Unit
) {
    val context = LocalContext.current
    val session = uiState.streamSession
    val profiles = uiState.streamProfiles

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPerm = result[Manifest.permission.CAMERA] ?: hasCameraPerm
    }

    var selectedPlatform by remember(session.activePlatform) {
        mutableStateOf(if (session.activePlatform == "Kick") "Kick" else "YouTube Live")
    }
    var ingestUrl by remember(session.activeIngestUrl) { mutableStateOf(session.activeIngestUrl) }
    var streamKey by remember { mutableStateOf("") }
    var resolution by remember(session.activeResolution) { mutableStateOf(session.activeResolution) }
    var fps by remember(session.activeFps) { mutableIntStateOf(session.activeFps) }

    val mins = session.elapsedSeconds / 60
    val secs = session.elapsedSeconds % 60
    val timer = String.format(Locale.US, "%02d:%02d", mins, secs)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBase)
            .verticalScroll(rememberScrollState())
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // ONLY YouTube Live & Kick
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("YouTube Live", "Kick").forEach { plat ->
                val active = selectedPlatform == plat
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            selectedPlatform = plat
                            val match = profiles.firstOrNull { it.platform == plat }
                            if (match != null) {
                                viewModel.selectStreamProfile(match)
                            } else {
                                ingestUrl = if (plat == "Kick") {
                                    "rtmps://fa723fc1b171.global-contribute.live-video.net/app/"
                                } else {
                                    "rtmp://a.rtmp.youtube.com/live2"
                                }
                            }
                        },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) ElectricCyan.copy(alpha = 0.22f) else CarbonPanel,
                    border = BorderStroke(1.5.dp, if (active) MintEmerald else SlateBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (plat == "Kick") Color(0xFF53FC18) else BroadcastCoral)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(plat, style = MaterialTheme.typography.titleSmall, color = Color.White)
                    }
                }
            }
        }

        // Screencast Primary Preview Card (with optional small Facecam PiP)
        Surface(
            modifier = Modifier.fillMaxWidth().height(170.dp),
            shape = RoundedCornerShape(12.dp),
            color = CarbonPanel,
            border = BorderStroke(1.dp, if (session.isLive) BroadcastCoral else MintEmerald.copy(alpha = 0.5f))
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ScreenShare,
                        contentDescription = "Screencast Mode",
                        tint = if (session.isScreencastActive) MintEmerald else ElectricCyan,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = if (session.isScreencastActive) {
                            "SCREENCASTING LIVE • $selectedPlatform"
                        } else {
                            "Screencast Mode Ready ($resolution @ ${fps}FPS)"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White
                    )
                    Text(
                        text = "Lightweight bottom-docked bar only • Zero side overlays",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Live Status Chip
                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC05070B))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (session.isLive) BroadcastCoral else MintEmerald)
                    )
                    Text(
                        text = if (session.isLive) "CAST $timer • $resolution@${fps}" else "READY • $resolution@${fps}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }

                // Optional Facecam PiP preview inside Stream Studio window
                if (session.isFacecamPipOn && hasCameraPerm) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(width = 92.dp, height = 68.dp),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, MintEmerald)
                    ) {
                        CameraPreviewSurface(modifier = Modifier.fillMaxSize())
                    }
                }
            }
        }

        // Screencast & Bottom Bar Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = {
                    if (session.isLive) {
                        viewModel.stopLightweightStreamOverlay()
                    } else {
                        onRequestMediaProjection()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (session.isLive) BroadcastCoral else MintEmerald,
                    contentColor = if (session.isLive) Color.White else ObsidianBase
                ),
                modifier = Modifier.weight(1f).testTag("stream_go_live_button")
            ) {
                Icon(if (session.isLive) Icons.Default.Stop else Icons.Default.Cast, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(if (session.isLive) "Stop Screencast" else "Start Screencast")
            }

            OutlinedButton(
                onClick = onMinimizeToBottomBar,
                modifier = Modifier.testTag("stream_minimize_overlay_button")
            ) {
                Text("Minimize to Bottom")
            }
        }

        // Mic + Optional Facecam Toggles
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.toggleStreamMicMute() },
                modifier = Modifier.weight(1f)
            ) {
                Icon(if (session.isMicMuted) Icons.Default.MicOff else Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (session.isMicMuted) "Mic Muted" else "Mic Active")
            }
            OutlinedButton(
                onClick = {
                    if (!hasCameraPerm) {
                        val perms = buildList {
                            add(Manifest.permission.CAMERA)
                            add(Manifest.permission.RECORD_AUDIO)
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                add(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }.toTypedArray()
                        permLauncher.launch(perms)
                    } else {
                        viewModel.toggleCameraOverlay()
                    }
                },
                modifier = Modifier.weight(1f)
            ) {
                Icon(if (session.isFacecamPipOn) Icons.Default.Videocam else Icons.Default.VideocamOff, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(if (session.isFacecamPipOn) "Facecam On" else "Facecam Off")
            }
        }

        // Screencast Quality & Stream Key (320p -> 1080p, 30 / 60 FPS)
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = CarbonPanel,
            border = BorderStroke(1.dp, SlateBorder)
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("$selectedPlatform Screencast Config", style = MaterialTheme.typography.titleSmall, color = Color.White)
                OutlinedTextField(
                    value = ingestUrl,
                    onValueChange = { ingestUrl = it },
                    label = { Text("$selectedPlatform RTMP/RTMPS URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = streamKey,
                    onValueChange = { streamKey = it },
                    label = { Text("Stream Key (kept private)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("320p", "480p", "540p", "720p", "1080p").forEach { res ->
                        val active = resolution == res
                        Text(
                            text = res,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianBase else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) MintEmerald else ObsidianBase)
                                .clickable { resolution = res }
                                .padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    listOf(30, 60).forEach { targetFps ->
                        val active = fps == targetFps
                        Text(
                            text = "${targetFps} FPS",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianBase else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (active) ElectricCyan else ObsidianBase)
                                .clickable { fps = targetFps }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                    Spacer(modifier = Modifier.weight(1f))
                    Button(
                        onClick = {
                            val bitrate = when (resolution) {
                                "320p" -> 900
                                "480p" -> 1600
                                "540p" -> 2200
                                "720p" -> 3500
                                else -> 5500
                            }
                            viewModel.saveStreamProfile(
                                StreamProfileEntity(
                                    name = "$selectedPlatform • $resolution@${fps}",
                                    platform = selectedPlatform,
                                    ingestUrl = ingestUrl,
                                    streamKeyHint = if (streamKey.isBlank()) "saved-key" else "••••${streamKey.takeLast(4)}",
                                    resolution = resolution,
                                    fps = fps,
                                    bitrateKbps = bitrate
                                )
                            )
                        }
                    ) { Text("Save") }
                }
            }
        }
    }
}

@Composable
private fun CameraPreviewSurface(modifier: Modifier = Modifier) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val previewView = remember { PreviewView(context) }

    DisposableEffect(lifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        val executor = ContextCompat.getMainExecutor(context)
        var boundProvider: ProcessCameraProvider? = null
        providerFuture.addListener({
            runCatching {
                val provider = providerFuture.get()
                boundProvider = provider
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }
                val selector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview)
            }
        }, executor)

        onDispose {
            boundProvider?.unbindAll()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = modifier
    )
}
