package com.example.bridge

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.example.MainActivity

/**
 * Exported IPC Entry Activity for companion apps and ADB `am start` hook triggers.
 * Parses incoming shader/resolution/FPS/Xiaomi hook intents and forwards them straight
 * into the active Well Roxx Creations desktop workspace.
 */
class EngineHookActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val action = intent?.action.orEmpty()
        val targetPkg = intent?.getStringExtra(WellRoxxEngineBridge.EXTRA_TARGET_PACKAGE)
        val shaderId = intent?.getStringExtra(WellRoxxEngineBridge.EXTRA_SHADER_ID)
        val resolution = intent?.getStringExtra(WellRoxxEngineBridge.EXTRA_RESOLUTION)
        val targetFps = intent?.getIntExtra(WellRoxxEngineBridge.EXTRA_TARGET_FPS, 0)?.takeIf { it > 0 }
        val perfMode = intent?.getStringExtra(WellRoxxEngineBridge.EXTRA_PERFORMANCE_MODE)

        when (action) {
            WellRoxxEngineBridge.ACTION_OPEN_PACKAGE_INSTALLER -> {
                WellRoxxEngineBridge.emitCommand(
                    BridgeIncomingCommand.OpenPackageInstaller(targetPackage = targetPkg)
                )
            }
            WellRoxxEngineBridge.ACTION_HOOK_XIAOMI_GAME_TURBO -> {
                WellRoxxEngineBridge.emitCommand(
                    BridgeIncomingCommand.TriggerXiaomiHook(targetPackage = targetPkg)
                )
            }
            else -> {
                WellRoxxEngineBridge.emitCommand(
                    BridgeIncomingCommand.OpenGamingEngine(
                        targetPackage = targetPkg,
                        shaderId = shaderId,
                        resolution = resolution,
                        targetFps = targetFps,
                        performanceMode = perfMode
                    )
                )
            }
        }

        val launchMain = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(WellRoxxEngineBridge.EXTRA_TARGET_PACKAGE, targetPkg)
            putExtra(WellRoxxEngineBridge.EXTRA_SHADER_ID, shaderId)
            putExtra(WellRoxxEngineBridge.EXTRA_RESOLUTION, resolution)
            if (targetFps != null) putExtra(WellRoxxEngineBridge.EXTRA_TARGET_FPS, targetFps)
            putExtra(WellRoxxEngineBridge.EXTRA_PERFORMANCE_MODE, perfMode)
            putExtra("bridge_action", action)
        }
        startActivity(launchMain)
        finish()
    }
}
