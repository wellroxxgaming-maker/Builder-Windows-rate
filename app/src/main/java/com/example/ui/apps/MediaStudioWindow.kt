package com.example.ui.apps

import android.graphics.Bitmap
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.system.MediaEditorEngine
import com.example.system.PhotoFilterPreset
import com.example.ui.desktop.DesktopViewModel
import com.example.ui.theme.CarbonPanel
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.SlateBorder
import kotlinx.coroutines.launch
import java.util.Locale

@Composable
fun MediaStudioWindow(
    viewModel: DesktopViewModel
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var activeTab by remember { mutableIntStateOf(0) }

    // Photo state
    var photoBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var selectedPreset by remember { mutableStateOf(PhotoFilterPreset.ORIGINAL) }
    var brightness by remember { mutableFloatStateOf(1f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var watermark by remember { mutableStateOf("WELL ROXX") }
    var isExportingPhoto by remember { mutableStateOf(false) }

    // Video state
    var videoUri by remember { mutableStateOf<Uri?>(null) }
    var videoDurationMs by remember { mutableLongStateOf(0L) }
    var trimRange by remember { mutableStateOf(0f..1f) }
    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var isPlayingVideo by remember { mutableStateOf(false) }
    var isExportingVideo by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = MediaEditorEngine.loadSampledBitmap(context, uri)
                photoBitmap = bmp
                if (bmp == null) viewModel.showToast("Could not decode image", isError = true)
            }
        }
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            videoUri = uri
            scope.launch {
                videoDurationMs = MediaEditorEngine.readVideoDurationMs(context, uri)
                trimRange = 0f..1f
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(ObsidianBase).padding(10.dp)) {
        TabRow(
            selectedTabIndex = activeTab,
            containerColor = CarbonPanel,
            contentColor = MintEmerald
        ) {
            Tab(selected = activeTab == 0, onClick = { activeTab = 0 }, text = { Text("Photo Editor") })
            Tab(selected = activeTab == 1, onClick = { activeTab = 1 }, text = { Text("Video Trimmer") })
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (activeTab == 0) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            imagePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.testTag("pick_photo_button")
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Photo")
                    }

                    Button(
                        enabled = photoBitmap != null && !isExportingPhoto,
                        onClick = {
                            val bmp = photoBitmap ?: return@Button
                            isExportingPhoto = true
                            scope.launch {
                                val outDir = viewModel.repository.categoryDir("EDITS")
                                MediaEditorEngine.exportEditedPhoto(
                                    source = bmp,
                                    outputDir = outDir,
                                    preset = selectedPreset,
                                    brightness = brightness,
                                    contrast = contrast,
                                    saturation = saturation,
                                    watermarkText = watermark
                                ).onSuccess { file ->
                                    viewModel.registerEditedFile(file, "EDITS", "image/png")
                                }.onFailure {
                                    viewModel.showToast(it.message ?: "Export failed", isError = true)
                                }
                                isExportingPhoto = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MintEmerald, contentColor = ObsidianBase),
                        modifier = Modifier.testTag("export_photo_button")
                    ) {
                        if (isExportingPhoto) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Export PNG")
                        }
                    }
                }

                // Preview Box
                Surface(
                    modifier = Modifier.fillMaxWidth().height(190.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = CarbonPanel,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    val bmp = photoBitmap
                    if (bmp == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Select a photo to edit filters, tone & watermark", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        val androidMatrix = MediaEditorEngine.buildColorMatrix(selectedPreset, brightness, contrast, saturation)
                        val composeMatrix = ColorMatrix(androidMatrix.array)
                        Box(modifier = Modifier.fillMaxSize()) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Edited Photo Preview",
                                contentScale = ContentScale.Fit,
                                colorFilter = ColorFilter.colorMatrix(composeMatrix),
                                modifier = Modifier.fillMaxSize()
                            )
                            if (watermark.isNotBlank()) {
                                Text(
                                    text = watermark,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintEmerald,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(10.dp)
                                        .background(Color(0xAA0B0F14), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                // Filter Presets
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PhotoFilterPreset.entries.forEach { preset ->
                        val active = preset == selectedPreset
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) ObsidianBase else Color.White,
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(if (active) MintEmerald else CarbonPanel)
                                .clickable { selectedPreset = preset }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                EditorSliderRow("Brightness", brightness, 0.5f..1.5f) { brightness = it }
                EditorSliderRow("Contrast", contrast, 0.5f..1.6f) { contrast = it }
                EditorSliderRow("Saturation", saturation, 0f..2f) { saturation = it }

                OutlinedTextField(
                    value = watermark,
                    onValueChange = { watermark = it },
                    label = { Text("Creator Watermark") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        } else {
            // Video Studio
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                        modifier = Modifier.testTag("pick_video_button")
                    ) {
                        Icon(Icons.Default.Movie, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick Video")
                    }

                    Button(
                        enabled = videoUri != null && videoDurationMs > 500L && !isExportingVideo,
                        onClick = {
                            val uri = videoUri ?: return@Button
                            isExportingVideo = true
                            val startMs = (trimRange.start * videoDurationMs).toLong()
                            val endMs = (trimRange.endInclusive * videoDurationMs).toLong().coerceAtLeast(startMs + 500L)
                            scope.launch {
                                val outDir = viewModel.repository.categoryDir("EDITS")
                                MediaEditorEngine.trimVideoToVault(context, uri, outDir, startMs, endMs)
                                    .onSuccess { file ->
                                        viewModel.registerEditedFile(file, "EDITS", "video/mp4")
                                    }
                                    .onFailure {
                                        viewModel.showToast(it.message ?: "Video trim failed", isError = true)
                                    }
                                isExportingVideo = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = ObsidianBase),
                        modifier = Modifier.testTag("export_video_button")
                    ) {
                        if (isExportingVideo) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text("Trim & Save MP4")
                        }
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth().height(190.dp),
                    shape = RoundedCornerShape(10.dp),
                    color = CarbonPanel,
                    border = BorderStroke(1.dp, SlateBorder)
                ) {
                    val uri = videoUri
                    if (uri == null) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Pick a gameplay clip or reel to trim & export to Vault", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxSize()) {
                            AndroidView(
                                modifier = Modifier.fillMaxSize(),
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        setVideoURI(uri)
                                        setOnPreparedListener { mp ->
                                            mp.isLooping = true
                                            start()
                                            isPlayingVideo = true
                                        }
                                        videoViewRef = this
                                    }
                                },
                                update = { view ->
                                    videoViewRef = view
                                }
                            )
                            Button(
                                onClick = {
                                    videoViewRef?.let { vv ->
                                        if (vv.isPlaying) {
                                            vv.pause()
                                            isPlayingVideo = false
                                        } else {
                                            vv.start()
                                            isPlayingVideo = true
                                        }
                                    }
                                },
                                modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp)
                            ) {
                                Icon(if (isPlayingVideo) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play/Pause")
                            }
                        }
                    }
                }

                if (videoDurationMs > 0L) {
                    val startMs = (trimRange.start * videoDurationMs).toLong()
                    val endMs = (trimRange.endInclusive * videoDurationMs).toLong()
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CarbonPanel,
                        border = BorderStroke(1.dp, SlateBorder)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Trim Range", style = MaterialTheme.typography.titleSmall, color = Color.White)
                                Text(
                                    "${formatMs(startMs)} → ${formatMs(endMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan
                                )
                            }
                            RangeSlider(
                                value = trimRange,
                                onValueChange = { trimRange = it },
                                colors = SliderDefaults.colors(thumbColor = MintEmerald, activeTrackColor = MintEmerald)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorSliderRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(String.format(Locale.US, "%.2f", value), style = MaterialTheme.typography.labelSmall, color = MintEmerald)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = ms / 1000L
    return String.format(Locale.US, "%02d:%02d", totalSec / 60, totalSec % 60)
}
