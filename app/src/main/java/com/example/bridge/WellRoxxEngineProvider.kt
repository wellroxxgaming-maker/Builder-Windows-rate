package com.example.bridge

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import com.example.data.local.AppDatabase
import com.example.data.local.DesktopPreferences
import com.example.system.MobileShaderPreset
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Exported Cross-App Integration ContentProvider so external companion apps
 * and ADB (`adb shell content query --uri content://<pkg>.engine.bridge/status`)
 * can query Well Roxx Gaming Engine status, Bottle containers, and Xiaomi ADB hooks,
 * or invoke `call()` methods to apply shader/FPS tuning live.
 */
class WellRoxxEngineProvider : ContentProvider() {

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val ctx = context ?: return MatrixCursor(arrayOf("error"))
        val prefs = DesktopPreferences(ctx)
        val state = runBlocking { prefs.state.first() }
        val db = AppDatabase.getInstance(ctx)

        return when (uri.lastPathSegment?.lowercase()) {
            "bottles" -> {
                val cursor = MatrixCursor(
                    arrayOf("id", "game_name", "package_name", "shader_id", "resolution", "fps", "keep_alive", "icon_path")
                )
                val profiles = runBlocking { db.gameProfileDao().observeAll().first() }
                profiles.forEach { p ->
                    cursor.addRow(
                        arrayOf<Any?>(
                            p.id,
                            p.gameName,
                            p.packageName,
                            p.shaderId,
                            p.targetResolution,
                            p.targetFps,
                            if (p.keepAliveBackground) 1 else 0,
                            p.iconPath ?: ""
                        )
                    )
                }
                cursor
            }

            "hooks" -> {
                val targetPkg = selectionArgs?.firstOrNull()?.takeIf { it.isNotBlank() } ?: "com.dts.freefireth"
                val shader = MobileShaderPreset.entries.firstOrNull { it.id == state.activeShaderId }
                    ?: MobileShaderPreset.BLUE_HDR
                val script = WellRoxxEngineBridge.buildXiaomiSecurityOverrideScript(
                    wellRoxxPackage = ctx.packageName,
                    targetGamePackage = targetPkg,
                    shader = shader,
                    resolution = state.engineResolution,
                    fps = state.engineTargetFps,
                    performanceMode = state.enginePerformanceMode,
                    includeDisableMiuiSecurity = false
                )
                val hwCmd = HardwareShaderBridge.buildHardwareShaderHookCommand(
                    packageName = targetPkg,
                    shader = shader,
                    resolution = state.engineResolution,
                    fps = state.engineTargetFps,
                    performanceMode = state.enginePerformanceMode
                )
                MatrixCursor(arrayOf("target_package", "xiaomi_override_script", "hardware_shader_cmd", "bridge_contract")).apply {
                    addRow(
                        arrayOf(
                            targetPkg,
                            script,
                            hwCmd,
                            WellRoxxEngineBridge.buildCompanionContractSummary(ctx.packageName)
                        )
                    )
                }
            }

            else -> {
                // Default: /status
                MatrixCursor(
                    arrayOf(
                        "engine_name",
                        "package_name",
                        "active_shader",
                        "resolution",
                        "target_fps",
                        "performance_mode",
                        "quota_mb"
                    )
                ).apply {
                    addRow(
                        arrayOf<Any?>(
                            "Well Roxx Gaming Engine",
                            ctx.packageName,
                            state.activeShaderId,
                            state.engineResolution,
                            state.engineTargetFps,
                            state.enginePerformanceMode,
                            state.parentQuotaMb
                        )
                    )
                }
            }
        }
    }

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val ctx = context ?: return Bundle()
        val prefs = DesktopPreferences(ctx)
        val out = Bundle()
        when (method) {
            WellRoxxEngineBridge.METHOD_APPLY_TUNING -> {
                val shaderId = extras?.getString(WellRoxxEngineBridge.EXTRA_SHADER_ID)
                val res = extras?.getString(WellRoxxEngineBridge.EXTRA_RESOLUTION)
                val fps = extras?.getInt(WellRoxxEngineBridge.EXTRA_TARGET_FPS, 0)?.takeIf { it > 0 }
                val mode = extras?.getString(WellRoxxEngineBridge.EXTRA_PERFORMANCE_MODE)
                val targetPkg = extras?.getString(WellRoxxEngineBridge.EXTRA_TARGET_PACKAGE) ?: arg
                runBlocking {
                    val cur = prefs.state.first()
                    if (!shaderId.isNullOrBlank()) prefs.setActiveShaderId(shaderId)
                    if (!res.isNullOrBlank() || fps != null) {
                        prefs.setEngineResolutionAndFps(res ?: cur.engineResolution, fps ?: cur.engineTargetFps)
                    }
                    if (!mode.isNullOrBlank()) prefs.setEnginePerformanceMode(mode)
                }
                WellRoxxEngineBridge.emitCommand(
                    BridgeIncomingCommand.OpenGamingEngine(
                        targetPackage = targetPkg,
                        shaderId = shaderId,
                        resolution = res,
                        targetFps = fps,
                        performanceMode = mode
                    )
                )
                out.putBoolean("ok", true)
                out.putString("status", "Applied Well Roxx tuning profile")
            }

            WellRoxxEngineBridge.METHOD_GET_XIAOMI_OVERRIDE -> {
                val state = runBlocking { prefs.state.first() }
                val targetPkg = extras?.getString(WellRoxxEngineBridge.EXTRA_TARGET_PACKAGE)
                    ?: arg?.takeIf { it.isNotBlank() }
                    ?: "com.dts.freefireth"
                val shader = MobileShaderPreset.entries.firstOrNull { it.id == state.activeShaderId }
                    ?: MobileShaderPreset.BLUE_HDR
                val script = WellRoxxEngineBridge.buildXiaomiSecurityOverrideScript(
                    wellRoxxPackage = ctx.packageName,
                    targetGamePackage = targetPkg,
                    shader = shader,
                    resolution = state.engineResolution,
                    fps = state.engineTargetFps,
                    performanceMode = state.enginePerformanceMode
                )
                out.putBoolean("ok", true)
                out.putString("script", script)
            }

            WellRoxxEngineBridge.METHOD_GET_COMPANION_CONTRACT -> {
                out.putBoolean("ok", true)
                out.putString("contract", WellRoxxEngineBridge.buildCompanionContractSummary(ctx.packageName))
            }

            else -> {
                out.putBoolean("ok", false)
                out.putString("error", "Unknown bridge method: $method")
            }
        }
        return out
    }

    override fun getType(uri: Uri): String = "vnd.android.cursor.dir/vnd.${context?.packageName}.wellroxx.engine"
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
