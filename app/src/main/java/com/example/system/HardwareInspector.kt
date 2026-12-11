package com.example.system

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.hardware.display.DisplayManager
import android.hardware.input.InputManager
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.Display
import android.view.InputDevice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class HidDeviceInfo(
    val id: Int,
    val name: String,
    val typeLabel: String, // "Keyboard", "Mouse", "Gamepad"
    val isExternal: Boolean,
    val vendorId: Int,
    val productId: Int
)

data class HardwareTelemetry(
    val deviceModel: String = "${Build.MANUFACTURER} ${Build.MODEL}",
    val androidVersion: String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
    val cpuCores: Int = Runtime.getRuntime().availableProcessors(),
    val cpuAbis: String = Build.SUPPORTED_ABIS.joinToString(", "),
    val gpuRenderer: String = "Detecting GPU...",
    val gpuVendor: String = "Detecting...",
    val glVersion: String = "OpenGL ES",
    val vulkanLevel: String = "Checking...",
    val totalRamMb: Long = 0L,
    val usedRamMb: Long = 0L,
    val deviceFreeGb: Float = 0f,
    val deviceTotalGb: Float = 0f,
    val batteryPercent: Int = 100,
    val batteryTempC: Float = 32.0f,
    val isCharging: Boolean = false,
    val refreshRateHz: Int = 60,
    val hidDevices: List<HidDeviceInfo> = emptyList()
) {
    val hasExternalKeyboard: Boolean
        get() = hidDevices.any { it.typeLabel == "Keyboard" }
    val hasExternalMouse: Boolean
        get() = hidDevices.any { it.typeLabel == "Mouse" }
    val hasGamepad: Boolean
        get() = hidDevices.any { it.typeLabel == "Gamepad" }
}

class HardwareInspector(private val context: Context) {

    private var cachedGpuInfo: Triple<String, String, String>? = null

    suspend fun collectTelemetry(): HardwareTelemetry = withContext(Dispatchers.IO) {
        val gpu = cachedGpuInfo ?: queryGlInfo().also { cachedGpuInfo = it }

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val availRamMb = memInfo.availMem / (1024L * 1024L)
        val usedRamMb = (totalRamMb - availRamMb).coerceAtLeast(0L)

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.totalBytes
        val availBytes = stat.availableBytes
        val gbDiv = 1024f * 1024f * 1024f

        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 320) ?: 320
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL

        val dm = context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
        val defaultDisplay = dm.getDisplay(Display.DEFAULT_DISPLAY)
        val refreshRate = defaultDisplay?.refreshRate?.toInt() ?: 60

        val vulkanLabel = detectVulkanSupport()
        val hidList = detectHidDevices()

        HardwareTelemetry(
            gpuRenderer = gpu.first,
            gpuVendor = gpu.second,
            glVersion = gpu.third,
            vulkanLevel = vulkanLabel,
            totalRamMb = totalRamMb,
            usedRamMb = usedRamMb,
            deviceFreeGb = availBytes / gbDiv,
            deviceTotalGb = totalBytes / gbDiv,
            batteryPercent = pct,
            batteryTempC = tempTenths / 10f,
            isCharging = charging,
            refreshRateHz = refreshRate,
            hidDevices = hidList
        )
    }

    fun detectHidDevices(): List<HidDeviceInfo> {
        val im = context.getSystemService(Context.INPUT_SERVICE) as InputManager
        val result = mutableListOf<HidDeviceInfo>()
        for (id in im.inputDeviceIds) {
            val device = InputDevice.getDevice(id) ?: continue
            if (device.isVirtual) continue
            val sources = device.sources
            val isMouse = (sources and InputDevice.SOURCE_MOUSE) == InputDevice.SOURCE_MOUSE ||
                (sources and InputDevice.SOURCE_TOUCHPAD) == InputDevice.SOURCE_TOUCHPAD
            val isKeyboard = (sources and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD &&
                device.keyboardType == InputDevice.KEYBOARD_TYPE_ALPHABETIC
            val isGamepad = (sources and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD ||
                (sources and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK

            val typeLabel = when {
                isMouse -> "Mouse"
                isKeyboard -> "Keyboard"
                isGamepad -> "Gamepad"
                else -> null
            } ?: continue

            val external = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                device.isExternal
            } else {
                true
            }

            result.add(
                HidDeviceInfo(
                    id = device.id,
                    name = device.name ?: "HID $typeLabel",
                    typeLabel = typeLabel,
                    isExternal = external,
                    vendorId = device.vendorId,
                    productId = device.productId
                )
            )
        }
        return result.distinctBy { "${it.typeLabel}:${it.name}" }
    }

    private fun detectVulkanSupport(): String {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return "Not Supported"
        val pm = context.packageManager
        val hasVulkan = pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL)
        if (!hasVulkan) return "OpenGL ES Fallback"
        val features = pm.systemAvailableFeatures
        val vulkanFeature = features.firstOrNull { it.name == PackageManager.FEATURE_VULKAN_HARDWARE_VERSION }
        val ver = vulkanFeature?.version ?: 0
        return if (ver > 0) {
            val major = ver shr 22
            val minor = (ver shr 12) and 0x3FF
            "Vulkan $major.$minor Hardware"
        } else {
            "Vulkan Hardware Accelerated"
        }
    }

    private fun queryGlInfo(): Triple<String, String, String> {
        var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
        var context: EGLContext = EGL14.EGL_NO_CONTEXT
        var surface: EGLSurface = EGL14.EGL_NO_SURFACE
        return try {
            display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
            val version = IntArray(2)
            if (!EGL14.eglInitialize(display, version, 0, version, 1)) {
                return Triple(Build.HARDWARE, Build.BOARD, "OpenGL ES 3.x")
            }
            val configAttribs = intArrayOf(
                EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RED_SIZE, 8,
                EGL14.EGL_GREEN_SIZE, 8,
                EGL14.EGL_BLUE_SIZE, 8,
                EGL14.EGL_NONE
            )
            val configs = arrayOfNulls<EGLConfig>(1)
            val numConfig = IntArray(1)
            EGL14.eglChooseConfig(display, configAttribs, 0, configs, 0, 1, numConfig, 0)
            val config = configs[0] ?: return Triple(Build.HARDWARE, Build.BOARD, "OpenGL ES 3.x")

            val ctxAttribs = intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE)
            context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
            val surfAttribs = intArrayOf(EGL14.EGL_WIDTH, 1, EGL14.EGL_HEIGHT, 1, EGL14.EGL_NONE)
            surface = EGL14.eglCreatePbufferSurface(display, config, surfAttribs, 0)
            EGL14.eglMakeCurrent(display, surface, surface, context)

            val renderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: Build.HARDWARE
            val vendor = GLES20.glGetString(GLES20.GL_VENDOR) ?: Build.MANUFACTURER
            val glVer = GLES20.glGetString(GLES20.GL_VERSION) ?: "OpenGL ES 3.0"
            Triple(renderer, vendor, glVer)
        } catch (_: Exception) {
            Triple(Build.HARDWARE, Build.BOARD, "OpenGL ES")
        } finally {
            if (display !== EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                if (surface !== EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
                if (context !== EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
                EGL14.eglTerminate(display)
            }
        }
    }
}
