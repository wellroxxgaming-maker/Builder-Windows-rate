package com.example.bridge

import android.os.Process
import androidx.annotation.Keep
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

/**
 * Bundled Shizuku UserService executed under ADB shell (UID 2000) or root (UID 0)
 * when authorized by the user inside Shizuku Manager.
 */
@Keep
class WellRoxxShizukuUserService : IWellRoxxShellService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun getShellUid(): Int = Process.myUid()

    override fun execCommand(command: String?): String {
        val cmd = command?.trim().orEmpty()
        if (cmd.isEmpty()) return "EMPTY_COMMAND"
        return try {
            val process = ProcessBuilder("sh", "-c", cmd)
                .redirectErrorStream(true)
                .start()
            val output = StringBuilder()
            BufferedReader(InputStreamReader(process.inputStream)).use { reader ->
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    output.appendLine(line)
                }
            }
            val code = process.waitFor()
            val body = output.toString().trim()
            if (body.isEmpty()) "EXIT=$code" else "[EXIT=$code]\n$body"
        } catch (t: Throwable) {
            "ERR: ${t.message ?: t.javaClass.simpleName}"
        }
    }
}
