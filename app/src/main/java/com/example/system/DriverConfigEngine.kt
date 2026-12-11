package com.example.system

import com.example.data.local.DriverPackEntity
import org.json.JSONObject

data class ParsedDriverConfig(
    val category: String = "GPU_SHADER",
    val rendererMode: String = "vulkan_preferred",
    val targetFps: Int = 90,
    val vsyncMode: String = "adaptive",
    val thermalGuard: Boolean = true,
    val rawInput: Boolean = true,
    val dpiScale: Float = 1.0f,
    val accelCurve: String = "flat",
    val pollingTargetHz: Int = 240,
    val deadzone: Float = 0.04f,
    val aimCurve: String = "linear",
    val sampleRateHz: Int = 48000,
    val noiseGateDb: Int = -42,
    val audioBitrateKbps: Int = 128
) {
    fun toPrettyJson(packName: String, version: String, summary: String): String {
        val obj = JSONObject().apply {
            put("pack_name", packName)
            put("version", version)
            put("category", category)
            put("summary", summary)
            when (category) {
                "GPU_SHADER" -> {
                    put("renderer", rendererMode)
                    put("target_fps", targetFps)
                    put("vsync", vsyncMode)
                    put("thermal_guard", thermalGuard)
                    put("shader_cache", "vault_isolated")
                }
                "HID_MOUSE" -> {
                    put("raw_input", rawInput)
                    put("dpi_scale", dpiScale.toDouble())
                    put("accel", accelCurve)
                }
                "TOUCH_POLLING" -> {
                    put("polling_target_hz", pollingTargetHz)
                    put("deadzone", deadzone.toDouble())
                    put("aim_curve", aimCurve)
                }
                "AUDIO_DSP" -> {
                    put("sample_rate", sampleRateHz)
                    put("noise_gate_db", noiseGateDb)
                    put("bitrate_kbps", audioBitrateKbps)
                }
            }
        }
        return obj.toString(2)
    }
}

data class ActiveDriverTuning(
    val gpuRendererLabel: String = "Default",
    val targetFpsCap: Int = 60,
    val mouseDpiScale: Float = 1.0f,
    val mouseAccelLabel: String = "System",
    val touchPollingHz: Int = 120,
    val touchAimMultiplier: Float = 1.0f,
    val touchAimCurve: String = "linear",
    val audioBitrateKbps: Int = 128,
    val audioSampleRateHz: Int = 48000
)

object DriverConfigEngine {

    fun parsePayload(category: String, rawJson: String): ParsedDriverConfig {
        val base = ParsedDriverConfig(category = category)
        return runCatching {
            val obj = JSONObject(rawJson)
            val resolvedCat = obj.optString("category", category).ifBlank { category }
            base.copy(
                category = resolvedCat,
                rendererMode = obj.optString("renderer", base.rendererMode),
                targetFps = obj.optInt("target_fps", obj.optInt("max_fps", base.targetFps)),
                vsyncMode = obj.optString("vsync", base.vsyncMode),
                thermalGuard = obj.optBoolean("thermal_guard", base.thermalGuard),
                rawInput = obj.optBoolean("raw_input", base.rawInput),
                dpiScale = obj.optDouble("dpi_scale", base.dpiScale.toDouble()).toFloat().coerceIn(0.4f, 3.0f),
                accelCurve = obj.optString("accel", base.accelCurve),
                pollingTargetHz = obj.optInt("polling_target_hz", base.pollingTargetHz),
                deadzone = obj.optDouble("deadzone", base.deadzone.toDouble()).toFloat().coerceIn(0f, 0.25f),
                aimCurve = obj.optString("aim_curve", obj.optString("aim_assist_curve", base.aimCurve)),
                sampleRateHz = obj.optInt("sample_rate", base.sampleRateHz),
                noiseGateDb = obj.optInt("noise_gate_db", base.noiseGateDb),
                audioBitrateKbps = obj.optInt("bitrate_kbps", base.audioBitrateKbps)
            )
        }.getOrDefault(base)
    }

    fun extractImportMetadata(rawText: String, fallbackName: String): Triple<String, String, String> {
        return runCatching {
            val obj = JSONObject(rawText)
            val name = obj.optString("pack_name", fallbackName).ifBlank { fallbackName }
            val cat = obj.optString("category", "").ifBlank {
                when {
                    obj.has("dpi_scale") || obj.has("raw_input") -> "HID_MOUSE"
                    obj.has("polling_target_hz") || obj.has("aim_curve") -> "TOUCH_POLLING"
                    obj.has("sample_rate") || obj.has("noise_gate_db") -> "AUDIO_DSP"
                    else -> "GPU_SHADER"
                }
            }
            val ver = obj.optString("version", "Imported")
            Triple(name, cat, ver)
        }.getOrDefault(Triple(fallbackName, "GPU_SHADER", "Imported"))
    }

    fun resolveActiveTuning(packs: List<DriverPackEntity>): ActiveDriverTuning {
        val active = packs.filter { it.isActive }
        var result = ActiveDriverTuning()

        active.firstOrNull { it.category == "GPU_SHADER" }?.let { pack ->
            val cfg = parsePayload(pack.category, pack.configPayload)
            result = result.copy(
                gpuRendererLabel = cfg.rendererMode,
                targetFpsCap = cfg.targetFps
            )
        }

        active.firstOrNull { it.category == "HID_MOUSE" }?.let { pack ->
            val cfg = parsePayload(pack.category, pack.configPayload)
            result = result.copy(
                mouseDpiScale = cfg.dpiScale,
                mouseAccelLabel = cfg.accelCurve
            )
        }

        active.firstOrNull { it.category == "TOUCH_POLLING" }?.let { pack ->
            val cfg = parsePayload(pack.category, pack.configPayload)
            val curveMult = when (cfg.aimCurve) {
                "pro_headshot" -> 1.35f
                "exponential" -> 1.18f
                else -> 1.0f
            }
            result = result.copy(
                touchPollingHz = cfg.pollingTargetHz,
                touchAimMultiplier = curveMult,
                touchAimCurve = cfg.aimCurve
            )
        }

        active.firstOrNull { it.category == "AUDIO_DSP" }?.let { pack ->
            val cfg = parsePayload(pack.category, pack.configPayload)
            result = result.copy(
                audioBitrateKbps = cfg.audioBitrateKbps,
                audioSampleRateHz = cfg.sampleRateHz
            )
        }

        return result
    }
}
