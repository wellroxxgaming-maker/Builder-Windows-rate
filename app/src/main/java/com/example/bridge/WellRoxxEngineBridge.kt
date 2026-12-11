package com.example.bridge

import com.example.system.MobileShaderPreset
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

sealed class BridgeIncomingCommand {
    data class OpenGamingEngine(
        val targetPackage: String?,
        val shaderId: String?,
        val resolution: String?,
        val targetFps: Int?,
        val performanceMode: String?
    ) : BridgeIncomingCommand()

    data class OpenPackageInstaller(val targetPackage: String?) : BridgeIncomingCommand()

    data class TriggerXiaomiHook(val targetPackage: String?) : BridgeIncomingCommand()
}

/**
 * Cross-App Integration & Xiaomi Security Center Replacement Contract.
 * External companion apps and ADB scripts can bind to Well Roxx Gaming Engine
 * using these exported Intent Actions, Extras, and ContentProvider URIs.
 */
object WellRoxxEngineBridge {

    const val ACTION_LAUNCH_GAME_ENGINE = "com.aistudio.wellroxx.action.LAUNCH_GAME_ENGINE"
    const val ACTION_APPLY_SHADER_AND_TUNE = "com.aistudio.wellroxx.action.APPLY_SHADER_AND_TUNE"
    const val ACTION_HOOK_XIAOMI_GAME_TURBO = "com.aistudio.wellroxx.action.HOOK_XIAOMI_GAME_TURBO"
    const val ACTION_OPEN_PACKAGE_INSTALLER = "com.aistudio.wellroxx.action.OPEN_PACKAGE_INSTALLER"

    const val EXTRA_TARGET_PACKAGE = "target_package"
    const val EXTRA_SHADER_ID = "shader_id"
    const val EXTRA_RESOLUTION = "resolution"
    const val EXTRA_TARGET_FPS = "target_fps"
    const val EXTRA_PERFORMANCE_MODE = "performance_mode"

    const val METHOD_APPLY_TUNING = "apply_tuning"
    const val METHOD_GET_XIAOMI_OVERRIDE = "get_xiaomi_override_script"
    const val METHOD_GET_COMPANION_CONTRACT = "get_companion_contract"

    private val _incomingCommands = MutableSharedFlow<BridgeIncomingCommand>(extraBufferCapacity = 8)
    val incomingCommands: SharedFlow<BridgeIncomingCommand> = _incomingCommands.asSharedFlow()

    fun emitCommand(cmd: BridgeIncomingCommand) {
        _incomingCommands.tryEmit(cmd)
    }

    /**
     * Builds the Xiaomi Security Center (MIUI / HyperOS Game Turbo) handover & override
     * shell script. Can be executed directly via Shizuku or copied for Wireless ADB / Companion App.
     */
    fun buildXiaomiSecurityOverrideScript(
        wellRoxxPackage: String,
        targetGamePackage: String,
        shader: MobileShaderPreset,
        resolution: String,
        fps: Int,
        performanceMode: String,
        includeDisableMiuiSecurity: Boolean = false
    ): String {
        val hwCmd = HardwareShaderBridge.buildHardwareShaderHookCommand(
            packageName = targetGamePackage,
            shader = shader,
            resolution = resolution,
            fps = fps,
            performanceMode = performanceMode
        )
        val lines = mutableListOf(
            "# Well Roxx Gaming Engine — Xiaomi MIUI/HyperOS Security Center Handover",
            "settings put secure gb_boosting 0",
            "settings put secure gb_game_booster_enabled 0",
            "settings put global wellroxx_active_gaming_engine $wellRoxxPackage",
            "settings put global wellroxx_active_shader ${shader.id}",
            "settings put global wellroxx_target_fps $fps",
            "appops set $wellRoxxPackage RUN_IN_BACKGROUND allow",
            "appops set $targetGamePackage RUN_IN_BACKGROUND allow",
            hwCmd
        )
        if (includeDisableMiuiSecurity) {
            // Optional aggressive MIUI Game Turbo package handover (reversible via pm enable)
            lines.add("pm disable-user --user 0 com.xiaomi.joyose")
        }
        lines.add(
            "am start -a $ACTION_LAUNCH_GAME_ENGINE " +
                "--es $EXTRA_TARGET_PACKAGE $targetGamePackage " +
                "--es $EXTRA_SHADER_ID ${shader.id} " +
                "--es $EXTRA_RESOLUTION $resolution " +
                "--ei $EXTRA_TARGET_FPS $fps"
        )
        return lines.joinToString("\n")
    }

    fun buildWirelessAdbCompanionOneLiner(
        adbHostPort: String,
        wellRoxxPackage: String,
        targetGamePackage: String,
        shader: MobileShaderPreset,
        resolution: String,
        fps: Int,
        performanceMode: String
    ): String {
        val hwCmd = HardwareShaderBridge.buildHardwareShaderHookCommand(
            packageName = targetGamePackage,
            shader = shader,
            resolution = resolution,
            fps = fps,
            performanceMode = performanceMode
        )
        return "adb connect $adbHostPort && " +
            "adb shell \"settings put secure gb_boosting 0 ; " +
            "settings put global wellroxx_active_gaming_engine $wellRoxxPackage ; " +
            "$hwCmd ; " +
            "am start -a $ACTION_LAUNCH_GAME_ENGINE --es $EXTRA_TARGET_PACKAGE $targetGamePackage --es $EXTRA_SHADER_ID ${shader.id} --es $EXTRA_RESOLUTION $resolution --ei $EXTRA_TARGET_FPS $fps\""
    }

    fun buildCompanionContractSummary(applicationId: String): String {
        val authority = "$applicationId.engine.bridge"
        return """
            |WELL ROXX COMPANION BRIDGE CONTRACT
            |Provider URI: content://$authority/status
            |Bottles URI:  content://$authority/bottles
            |Hooks URI:    content://$authority/hooks
            |
            |Exported Intent Actions:
            |1) $ACTION_LAUNCH_GAME_ENGINE
            |2) $ACTION_APPLY_SHADER_AND_TUNE
            |3) $ACTION_HOOK_XIAOMI_GAME_TURBO
            |4) $ACTION_OPEN_PACKAGE_INSTALLER
            |
            |Extras:
            |- $EXTRA_TARGET_PACKAGE (String)
            |- $EXTRA_SHADER_ID (BLUE_HDR | TURBO_VIVID | NIGHT_TACTICAL | CRT_PC | STOCK_CLEAN)
            |- $EXTRA_RESOLUTION (320p | 480p | 540p | 720p | 1080p)
            |- $EXTRA_TARGET_FPS (30 | 60)
            |- $EXTRA_PERFORMANCE_MODE (BALANCED | TURBO)
        """.trimMargin()
    }
}
