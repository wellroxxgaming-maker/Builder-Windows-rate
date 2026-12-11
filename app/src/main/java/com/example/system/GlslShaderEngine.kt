package com.example.system

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

enum class MobileShaderPreset(
    val id: String,
    val title: String,
    val description: String,
    val overlayColorHex: Long
) {
    BLUE_HDR("BLUE_HDR", "Blue HDR Sharpen", "High-contrast cobalt & sky blue tone mapping for sharp visibility", 0x162563EB),
    TURBO_VIVID("TURBO_VIVID", "Game Turbo Vivid", "Boosts dynamic edge contrast & color pop for fast action games", 0x1838BDF8),
    NIGHT_TACTICAL("NIGHT_TACTICAL", "Night Vision Tactical", "Lifts dark shadow gamma so enemies stand out in low light", 0x1A0EA5E9),
    CRT_PC("CRT_PC", "PC Scanline Shader", "Retro monitor phosphor scanlines & subtle blue vignette", 0x1A1D4ED8),
    STOCK_CLEAN("STOCK_CLEAN", "Stock Balanced", "Standard zero-tint balanced GPU output", 0x00000000)
}

@Composable
fun LiveGlslShaderPreview(
    preset: MobileShaderPreset,
    targetFps: Int,
    resolutionLabel: String,
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(2)
                val renderer = WellRoxxGlslRenderer()
                renderer.activePreset = preset
                renderer.targetFps = targetFps
                renderer.resolutionScale = resolutionLabel
                setRenderer(renderer)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                tag = renderer
            }
        },
        update = { view ->
            (view.tag as? WellRoxxGlslRenderer)?.let { r ->
                r.activePreset = preset
                r.targetFps = targetFps
                r.resolutionScale = resolutionLabel
            }
        }
    )
}

private class WellRoxxGlslRenderer : GLSurfaceView.Renderer {
    @Volatile
    var activePreset: MobileShaderPreset = MobileShaderPreset.BLUE_HDR

    @Volatile
    var targetFps: Int = 60

    @Volatile
    var resolutionScale: String = "720p"

    private var programId = 0
    private var startTimeNs = System.nanoTime()
    private var lastFrameNs = 0L

    private val quadCoords = floatArrayOf(
        -1f, 1f,
        -1f, -1f,
        1f, 1f,
        1f, -1f
    )
    private val vertexBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(quadCoords.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .put(quadCoords)
        .apply { position(0) }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.02f, 0.03f, 0.05f, 1f)
        programId = compileProgram(VERTEX_SHADER, FRAGMENT_SHADER)
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val minIntervalNs = if (targetFps <= 30) 33_333_333L else 16_666_666L
        val now = System.nanoTime()
        val dt = now - lastFrameNs
        if (dt < minIntervalNs) {
            val sleepMs = (minIntervalNs - dt) / 1_000_000L
            if (sleepMs > 1) {
                try {
                    Thread.sleep(sleepMs.coerceAtMost(28L))
                } catch (_: InterruptedException) {
                }
            }
        }
        lastFrameNs = System.nanoTime()

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        if (programId == 0) return

        GLES20.glUseProgram(programId)
        val posHandle = GLES20.glGetAttribLocation(programId, "aPosition")
        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 2, GLES20.GL_FLOAT, false, 0, vertexBuffer)

        val timeSec = (System.nanoTime() - startTimeNs) / 1_000_000_000f
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programId, "uTime"), timeSec)
        val modeIdx = when (activePreset) {
            MobileShaderPreset.BLUE_HDR -> 0f
            MobileShaderPreset.TURBO_VIVID -> 1f
            MobileShaderPreset.NIGHT_TACTICAL -> 2f
            MobileShaderPreset.CRT_PC -> 3f
            MobileShaderPreset.STOCK_CLEAN -> 4f
        }
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programId, "uMode"), modeIdx)

        val pixelStep = when (resolutionScale) {
            "320p" -> 12.0f
            "480p" -> 6.0f
            "540p" -> 4.0f
            "720p" -> 2.0f
            else -> 1.0f
        }
        GLES20.glUniform1f(GLES20.glGetUniformLocation(programId, "uPixelStep"), pixelStep)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(posHandle)
    }

    private fun compileProgram(vs: String, fs: String): Int {
        val vShader = loadShader(GLES20.GL_VERTEX_SHADER, vs)
        val fShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fs)
        if (vShader == 0 || fShader == 0) return 0
        return GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vShader)
            GLES20.glAttachShader(prog, fShader)
            GLES20.glLinkProgram(prog)
        }
    }

    private fun loadShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            attribute vec4 aPosition;
            varying vec2 vUv;
            void main() {
                vUv = (aPosition.xy + 1.0) * 0.5;
                gl_Position = aPosition;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 vUv;
            uniform float uTime;
            uniform float uMode;
            uniform float uPixelStep;

            void main() {
                vec2 gridUv = floor(vUv * (240.0 / uPixelStep)) / (240.0 / uPixelStep);
                vec2 uv = mix(vUv, gridUv, step(1.5, uPixelStep));
                float wave = sin(uv.x * 8.0 + uTime * 2.2) * cos(uv.y * 6.0 - uTime * 1.4);
                float grid = smoothstep(0.95, 1.0, abs(sin(uv.x * 24.0))) + smoothstep(0.95, 1.0, abs(sin(uv.y * 16.0)));
                vec3 col = vec3(0.02, 0.03, 0.06);

                if (uMode < 0.5) {
                    // Blue HDR Sharpen
                    col = vec3(0.03, 0.08, 0.20) + vec3(0.10, 0.42, 0.95) * (0.35 + 0.35 * wave) + vec3(0.22, 0.74, 0.98) * grid * 0.35;
                } else if (uMode < 1.5) {
                    // Game Turbo Vivid
                    col = vec3(0.04, 0.06, 0.14) + vec3(0.05, 0.65, 1.0) * abs(wave) * 0.55 + vec3(0.15, 0.38, 0.95) * grid * 0.45;
                } else if (uMode < 2.5) {
                    // Night Tactical
                    float pulse = 0.5 + 0.5 * sin(uv.y * 12.0 - uTime * 3.0);
                    col = vec3(0.02, 0.10, 0.18) + vec3(0.08, 0.55, 0.85) * pulse * 0.35 + vec3(0.15, 0.85, 1.0) * grid * 0.25;
                } else if (uMode < 3.5) {
                    // PC Scanline
                    float scan = 0.7 + 0.3 * sin(uv.y * 220.0);
                    col = (vec3(0.03, 0.10, 0.26) + vec3(0.20, 0.55, 1.0) * abs(wave) * 0.4) * scan;
                } else {
                    // Stock Balanced
                    col = vec3(0.04, 0.07, 0.12) + vec3(0.12, 0.30, 0.58) * (0.25 + 0.15 * wave);
                }
                gl_FragColor = vec4(col, 1.0);
            }
        """
    }
}
