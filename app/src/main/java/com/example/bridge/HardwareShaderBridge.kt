package com.example.bridge

import com.example.system.MobileShaderPreset
import java.io.File

/**
 * Generates direct hardware GPU/Vulkan/OpenGL ES & Android GameManager shell hooks
 * corresponding to selected MobileShaderPresets, resolution (320p-1080p), and FPS (30/60),
 * and persists GLSL + GPU hook descriptors directly inside each Bottle's private directory.
 */
object HardwareShaderBridge {

    fun resolutionToDimensions(resolution: String): Pair<Int, Int> = when (resolution) {
        "320p" -> 568 to 320
        "480p" -> 854 to 480
        "540p" -> 960 to 540
        "720p" -> 1280 to 720
        else -> 1920 to 1080
    }

    fun resolutionToDownscaleRatio(resolution: String): String = when (resolution) {
        "320p" -> "0.4"
        "480p" -> "0.5"
        "540p" -> "0.6"
        "720p" -> "0.75"
        else -> "1.0"
    }

    fun buildHardwareShaderHookCommand(
        packageName: String,
        shader: MobileShaderPreset,
        resolution: String,
        fps: Int,
        performanceMode: String
    ): String {
        val (w, h) = resolutionToDimensions(resolution)
        val ratio = resolutionToDownscaleRatio(resolution)
        val modeArg = if (performanceMode.equals("TURBO", ignoreCase = true)) "performance" else "standard"
        val renderer = if (shader == MobileShaderPreset.STOCK_CLEAN) "skiagl" else "skiavk"

        // Hardware GPU driver opt-in + GameManager downscale/FPS + SurfaceFlinger saturation/shader hint
        val saturationCmd = when (shader) {
            MobileShaderPreset.BLUE_HDR -> "service call SurfaceFlinger 1022 f 1.28"
            MobileShaderPreset.TURBO_VIVID -> "service call SurfaceFlinger 1022 f 1.45"
            MobileShaderPreset.NIGHT_TACTICAL -> "service call SurfaceFlinger 1022 f 1.15"
            MobileShaderPreset.CRT_PC -> "service call SurfaceFlinger 1022 f 0.92"
            MobileShaderPreset.STOCK_CLEAN -> "service call SurfaceFlinger 1022 f 1.0"
        }

        return listOf(
            "cmd game mode $modeArg $packageName",
            "cmd game set --mode $modeArg --downscale $ratio --fps $fps $packageName",
            "settings put global updatable_driver_production_opt_in_apps $packageName",
            "settings put global game_driver_opt_in_apps $packageName",
            "setprop debug.hwui.renderer $renderer",
            "setprop debug.egl.swapinterval ${if (fps >= 60) 0 else 1}",
            "wm size ${w}x${h}",
            saturationCmd
        ).joinToString(" ; ")
    }

    fun buildResetDisplayCommand(): String {
        return "wm size reset ; service call SurfaceFlinger 1022 f 1.0"
    }

    fun buildShizukuBottleInstallAndLaunchCommand(
        apkAbsolutePath: String,
        packageName: String,
        shader: MobileShaderPreset,
        resolution: String,
        fps: Int,
        performanceMode: String,
        useFreeformWindow: Boolean = true
    ): String {
        val escapedPath = apkAbsolutePath.replace("'", "'\\''")
        val hwHook = buildHardwareShaderHookCommand(packageName, shader, resolution, fps, performanceMode)
        val launchCmd = if (useFreeformWindow) {
            "monkey -p $packageName -c android.intent.category.LAUNCHER 1"
        } else {
            "monkey -p $packageName -c android.intent.category.LAUNCHER 1"
        }
        return "pm install -r --bypass-low-target-sdk-block '$escapedPath' && appops set $packageName RUN_IN_BACKGROUND allow && $hwHook && $launchCmd"
    }

    fun buildWorkProfileContainerCommand(
        apkAbsolutePath: String,
        packageName: String,
        shader: MobileShaderPreset,
        resolution: String,
        fps: Int,
        performanceMode: String
    ): String {
        val escapedPath = apkAbsolutePath.replace("'", "'\\''")
        val hwHook = buildHardwareShaderHookCommand(packageName, shader, resolution, fps, performanceMode)
        return "pm install -r '$escapedPath' && $hwHook && am start --windowingMode 5 \$(cmd package resolve-activity --brief $packageName | tail -n 1)"
    }

    fun writeBottleGpuShaderFiles(
        bottleDir: File,
        packageName: String,
        shader: MobileShaderPreset,
        resolution: String,
        fps: Int,
        performanceMode: String
    ) {
        runCatching {
            bottleDir.mkdirs()
            val (w, h) = resolutionToDimensions(resolution)
            File(bottleDir, "gpu_hook.json").writeText(
                """
                {
                  "packageName": "$packageName",
                  "shaderId": "${shader.id}",
                  "shaderTitle": "${shader.title}",
                  "targetWidth": $w,
                  "targetHeight": $h,
                  "targetFps": $fps,
                  "performanceMode": "$performanceMode",
                  "preferredPipeline": "Vulkan / OpenGL ES 3.2",
                  "downscaleRatio": ${resolutionToDownscaleRatio(resolution)}
                }
                """.trimIndent()
            )
        }
    }
}
