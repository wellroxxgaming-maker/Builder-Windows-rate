package com.example.system

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer

enum class PhotoFilterPreset(val label: String) {
    ORIGINAL("Original"),
    MINT_CYBER("Mint Cyber"),
    VIVID_GAMING("Vivid Gaming"),
    CINEMA_NOIR("Cinema B&W"),
    WARM_SUNSET("Warm Studio")
}

object MediaEditorEngine {

    fun buildColorMatrix(
        preset: PhotoFilterPreset,
        brightness: Float,
        contrast: Float,
        saturation: Float
    ): ColorMatrix {
        val result = ColorMatrix()

        // Preset base
        val presetMatrix = ColorMatrix()
        when (preset) {
            PhotoFilterPreset.ORIGINAL -> {}
            PhotoFilterPreset.MINT_CYBER -> {
                presetMatrix.set(
                    floatArrayOf(
                        0.88f, 0f, 0f, 0f, 0f,
                        0f, 1.12f, 0f, 0f, 8f,
                        0f, 0.05f, 1.08f, 0f, 6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
            PhotoFilterPreset.VIVID_GAMING -> {
                presetMatrix.setSaturation(1.35f)
            }
            PhotoFilterPreset.CINEMA_NOIR -> {
                presetMatrix.setSaturation(0f)
            }
            PhotoFilterPreset.WARM_SUNSET -> {
                presetMatrix.set(
                    floatArrayOf(
                        1.14f, 0f, 0f, 0f, 10f,
                        0f, 1.02f, 0f, 0f, 4f,
                        0f, 0f, 0.86f, 0f, -6f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            }
        }
        result.postConcat(presetMatrix)

        val satMatrix = ColorMatrix().apply { setSaturation(saturation) }
        result.postConcat(satMatrix)

        val translate = (brightness - 1f) * 128f + (1f - contrast) * 128f
        val bcMatrix = ColorMatrix(
            floatArrayOf(
                contrast, 0f, 0f, 0f, translate,
                0f, contrast, 0f, 0f, translate,
                0f, 0f, contrast, 0f, translate,
                0f, 0f, 0f, 1f, 0f
            )
        )
        result.postConcat(bcMatrix)
        return result
    }

    suspend fun loadSampledBitmap(context: Context, uri: Uri, maxDim: Int = 1440): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, boundsOpts)
                }
                var sample = 1
                while (boundsOpts.outWidth / sample > maxDim || boundsOpts.outHeight / sample > maxDim) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, decodeOpts)
                }
            }.getOrNull()
        }

    suspend fun exportEditedPhoto(
        source: Bitmap,
        outputDir: File,
        preset: PhotoFilterPreset,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        watermarkText: String
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val outBitmap = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(outBitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(
                    buildColorMatrix(preset, brightness, contrast, saturation)
                )
            }
            canvas.drawBitmap(source, 0f, 0f, paint)

            if (watermarkText.isNotBlank()) {
                val textSizePx = (source.width * 0.036f).coerceIn(24f, 72f)
                val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb(220, 46, 204, 113)
                    textSize = textSizePx
                    typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                    setShadowLayer(4f, 2f, 2f, Color.BLACK)
                }
                canvas.drawText(watermarkText, textSizePx * 0.8f, source.height - textSizePx * 0.9f, wmPaint)
            }

            outputDir.mkdirs()
            val outFile = File(outputDir, "WRX_Edit_${System.currentTimeMillis()}.png")
            FileOutputStream(outFile).use { fos ->
                outBitmap.compress(Bitmap.CompressFormat.PNG, 95, fos)
            }
            outFile
        }
    }

    suspend fun readVideoDurationMs(context: Context, uri: Uri): Long = withContext(Dispatchers.IO) {
        runCatching {
            val retriever = MediaMetadataRetriever()
            retriever.setDataSource(context, uri)
            val dur = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            retriever.release()
            dur
        }.getOrDefault(0L)
    }

    suspend fun trimVideoToVault(
        context: Context,
        uri: Uri,
        outputDir: File,
        startMs: Long,
        endMs: Long
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            outputDir.mkdirs()
            val outFile = File(outputDir, "WRX_Clip_${System.currentTimeMillis()}.mp4")
            val extractor = MediaExtractor()
            extractor.setDataSource(context, uri, null)

            val muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val trackIndexMap = mutableMapOf<Int, Int>()
            var maxBufferSize = 512 * 1024

            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("video/") || mime.startsWith("audio/")) {
                    extractor.selectTrack(i)
                    val dstIndex = muxer.addTrack(format)
                    trackIndexMap[i] = dstIndex
                    if (format.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                        maxBufferSize = maxOf(maxBufferSize, format.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE))
                    }
                }
            }

            if (trackIndexMap.isEmpty()) {
                extractor.release()
                muxer.release()
                throw IllegalStateException("No supported audio/video tracks found.")
            }

            muxer.start()
            val startUs = startMs * 1000L
            val endUs = endMs * 1000L
            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)

            val buffer = ByteBuffer.allocate(maxBufferSize)
            val bufferInfo = MediaCodec.BufferInfo()

            while (true) {
                bufferInfo.offset = 0
                bufferInfo.size = extractor.readSampleData(buffer, 0)
                if (bufferInfo.size < 0) break

                val sampleTimeUs = extractor.sampleTime
                if (endUs > 0 && sampleTimeUs > endUs) break

                if (sampleTimeUs >= startUs) {
                    bufferInfo.presentationTimeUs = sampleTimeUs - startUs
                    @Suppress("WrongConstant")
                    bufferInfo.flags = extractor.sampleFlags
                    val srcTrack = extractor.sampleTrackIndex
                    trackIndexMap[srcTrack]?.let { dstTrack ->
                        muxer.writeSampleData(dstTrack, buffer, bufferInfo)
                    }
                }
                if (!extractor.advance()) break
            }

            muxer.stop()
            muxer.release()
            extractor.release()
            outFile
        }
    }
}
