package com.example.bridge

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.Build
import android.os.IBinder
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

data class ShizukuStatus(
    val isShizukuAppInstalled: Boolean = false,
    val isBinderAlive: Boolean = false,
    val isPermissionGranted: Boolean = false,
    val isUserServiceBound: Boolean = false,
    val serverUid: Int = -1,
    val serverVersion: Int = -1,
    val lastCommandLog: String = "Idle — connect Shizuku Manager or Wireless ADB (127.0.0.1:5555)"
) {
    val isReadyForDirectExec: Boolean
        get() = isBinderAlive && isPermissionGranted
}

class ShizukuManagerBridge(private val context: Context) {

    companion object {
        const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
        private const val REQUEST_CODE_SHIZUKU = 4910
    }

    private val _status = MutableStateFlow(ShizukuStatus())
    val status: StateFlow<ShizukuStatus> = _status.asStateFlow()

    @Volatile
    private var shellService: IWellRoxxShellService? = null

    private val userServiceArgs by lazy {
        Shizuku.UserServiceArgs(
            ComponentName(context.packageName, WellRoxxShizukuUserService::class.java.name)
        )
            .daemon(false)
            .processNameSuffix("shizuku_shell")
            .debuggable(BuildConfig.DEBUG)
            .version(BuildConfig.VERSION_CODE)
    }

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            if (binder != null && binder.pingBinder()) {
                val svc = IWellRoxxShellService.Stub.asInterface(binder)
                shellService = svc
                val uid = runCatching { svc.shellUid }.getOrDefault(-1)
                _status.update {
                    it.copy(
                        isUserServiceBound = true,
                        serverUid = if (uid >= 0) uid else it.serverUid,
                        lastCommandLog = "Shizuku Shell UserService connected (UID=$uid)"
                    )
                }
            }
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            shellService = null
            _status.update {
                it.copy(
                    isUserServiceBound = false,
                    lastCommandLog = "Shizuku Shell UserService disconnected"
                )
            }
        }
    }

    private val binderReceivedListener = Shizuku.OnBinderReceivedListener {
        refreshState()
        if (checkPermissionGranted()) {
            bindShellService()
        }
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        shellService = null
        _status.update {
            it.copy(
                isBinderAlive = false,
                isUserServiceBound = false,
                lastCommandLog = "Shizuku binder disconnected — open Shizuku Manager and start service"
            )
        }
    }

    private val permissionResultListener = Shizuku.OnRequestPermissionResultListener { reqCode, grantResult ->
        if (reqCode == REQUEST_CODE_SHIZUKU) {
            val granted = grantResult == PackageManager.PERMISSION_GRANTED
            _status.update {
                it.copy(
                    isPermissionGranted = granted,
                    lastCommandLog = if (granted) {
                        "Shizuku permission GRANTED — binding privileged engine service..."
                    } else {
                        "Shizuku permission DENIED by user"
                    }
                )
            }
            if (granted) {
                bindShellService()
            }
        }
    }

    fun registerListeners() {
        runCatching {
            Shizuku.addBinderReceivedListenerSticky(binderReceivedListener)
            Shizuku.addBinderDeadListener(binderDeadListener)
            Shizuku.addRequestPermissionResultListener(permissionResultListener)
        }
        refreshState()
        if (_status.value.isReadyForDirectExec) {
            bindShellService()
        }
    }

    fun unregisterListeners() {
        runCatching {
            Shizuku.removeBinderReceivedListener(binderReceivedListener)
            Shizuku.removeBinderDeadListener(binderDeadListener)
            Shizuku.removeRequestPermissionResultListener(permissionResultListener)
            if (shellService != null) {
                Shizuku.unbindUserService(userServiceArgs, serviceConnection, true)
            }
        }
        shellService = null
    }

    fun refreshState() {
        val installed = isShizukuInstalled()
        val alive = runCatching { Shizuku.pingBinder() }.getOrDefault(false)
        val granted = if (alive) checkPermissionGranted() else false
        val uid = if (alive) runCatching { Shizuku.getUid() }.getOrDefault(-1) else -1
        val ver = if (alive) runCatching { Shizuku.getVersion() }.getOrDefault(-1) else -1

        _status.update {
            it.copy(
                isShizukuAppInstalled = installed,
                isBinderAlive = alive,
                isPermissionGranted = granted,
                serverUid = uid,
                serverVersion = ver,
                isUserServiceBound = shellService?.asBinder()?.pingBinder() == true
            )
        }
    }

    fun requestPermission(): String {
        refreshState()
        val state = _status.value
        if (!state.isShizukuAppInstalled) {
            return "Shizuku Manager app is not installed. Install Shizuku and start via Wireless Debugging."
        }
        if (!state.isBinderAlive) {
            openShizukuManager()
            return "Shizuku service is not running. Opened Shizuku Manager — tap Start via Wireless Debugging."
        }
        if (state.isPermissionGranted) {
            bindShellService()
            return "Shizuku already authorized (UID=${state.serverUid}). Engine shell ready."
        }
        return runCatching {
            if (Shizuku.isPreV11()) {
                "Shizuku version is older than v11. Please update Shizuku."
            } else {
                Shizuku.requestPermission(REQUEST_CODE_SHIZUKU)
                "Requested Shizuku permission — tap Allow in popup."
            }
        }.getOrElse { err ->
            "Failed to request Shizuku permission: ${err.message}"
        }
    }

    fun openShizukuManager(): Boolean {
        val launch = context.packageManager.getLaunchIntentForPackage(SHIZUKU_PACKAGE) ?: return false
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching {
            context.startActivity(launch)
            true
        }.getOrDefault(false)
    }

    fun bindShellService() {
        if (!checkPermissionGranted()) return
        if (shellService?.asBinder()?.pingBinder() == true) return
        runCatching {
            Shizuku.bindUserService(userServiceArgs, serviceConnection)
        }.onFailure { err ->
            _status.update { it.copy(lastCommandLog = "Shizuku bind failed: ${err.message}") }
        }
    }

    suspend fun executeShellCommand(command: String): Result<String> = withContext(Dispatchers.IO) {
        refreshState()
        val state = _status.value
        if (!state.isBinderAlive) {
            return@withContext Result.failure(IllegalStateException("Shizuku service is not active. Start Shizuku or run via Wireless ADB."))
        }
        if (!state.isPermissionGranted) {
            return@withContext Result.failure(IllegalStateException("Shizuku permission not granted. Tap Authorize Shizuku first."))
        }
        var svc = shellService
        if (svc == null || !svc.asBinder().pingBinder()) {
            bindShellService()
            // Wait briefly for UserService binder delivery
            repeat(12) {
                if (shellService?.asBinder()?.pingBinder() == true) {
                    svc = shellService
                    return@repeat
                }
                Thread.sleep(100L)
            }
        }
        val activeSvc = svc
            ?: return@withContext Result.failure(IllegalStateException("Shizuku UserService still binding — try again in 1 second."))

        runCatching {
            val out = activeSvc.execCommand(command)
            _status.update { it.copy(lastCommandLog = "$ $command\n$out") }
            out
        }.onFailure { err ->
            _status.update { it.copy(lastCommandLog = "ERR running command: ${err.message}") }
        }
    }

    private fun checkPermissionGranted(): Boolean {
        return runCatching {
            if (Shizuku.isPreV11()) false
            else Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        }.getOrDefault(false)
    }

    private fun isShizukuInstalled(): Boolean {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(SHIZUKU_PACKAGE, 0)
            }
            true
        }.getOrDefault(false)
    }
}
