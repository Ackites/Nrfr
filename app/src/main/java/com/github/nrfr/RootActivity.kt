package com.github.nrfr

import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.github.nrfr.root.CarrierRootService
import com.github.nrfr.root.ICarrierRootService
import com.github.nrfr.root.RootCarrierClient
import com.github.nrfr.ui.screens.AboutScreen
import com.github.nrfr.ui.screens.AuthorizationScreen
import com.github.nrfr.ui.screens.MainScreen
import com.github.nrfr.ui.theme.NrfrTheme
import com.topjohnwu.superuser.Shell
import com.topjohnwu.superuser.ipc.RootService
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class RootActivity : ComponentActivity() {
    private var manager by mutableStateOf<RootCarrierClient?>(null)
    private var connecting by mutableStateOf(false)
    private var status by mutableStateOf("请在 Root 管理器中授权 Nrfr。")
    private var showAbout by mutableStateOf(false)
    private var connection: ServiceConnection? = null
    private var connectionTimeout: Job? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NrfrTheme {
                val currentManager = manager
                when {
                    showAbout -> AboutScreen(onBack = { showAbout = false })
                    currentManager != null -> MainScreen(
                        backend = currentManager,
                        rootMode = true,
                        onSwitchAuthorization = ::useShizuku,
                        onShowAbout = { showAbout = true }
                    )
                    else -> AuthorizationScreen(
                        title = "Nrfr Root",
                        message = status,
                        switchLabel = "切换到 Shizuku",
                        onSwitch = ::useShizuku
                    ) {
                        Button(onClick = ::connectRoot, enabled = !connecting) {
                            Text(if (connecting) "正在连接" else "连接 Root 服务")
                        }
                    }
                }
            }
        }
        connectRoot()
    }

    private fun useShizuku() {
        preferRoot(false)
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun connectRoot() {
        if (connecting || manager != null) return
        connecting = true
        status = "等待 Root 管理器授权。"
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    Shell.getCachedShell()?.takeUnless { it.isRoot }?.close()
                }
            } catch (_: IOException) {
                status = "无法重新连接 Root 授权，请重启应用后重试。"
                connecting = false
                return@launch
            }
            // A denied request may create a plain shell. Never use it for the root service.
            Shell.getShell { shell ->
                if (isDestroyed || isFinishing) return@getShell
                if (!shell.isRoot) {
                    connecting = false
                    status = "未获得 Root 权限，请在 Root 管理器中检查授权。"
                    return@getShell
                }
                bindRoot()
            }
        }
    }

    private fun bindRoot() {
        val attempt = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                if (connection !== this || isDestroyed) {
                    RootService.unbind(this)
                    return
                }
                connectionTimeout?.cancel()
                connecting = false
                manager = RootCarrierClient(ICarrierRootService.Stub.asInterface(binder))
            }

            override fun onServiceDisconnected(name: ComponentName) {
                if (connection !== this) return
                connectionTimeout?.cancel()
                connection = null
                manager = null
                connecting = false
                status = "Root 服务已断开，请重新连接。"
            }
        }
        connection = attempt
        try {
            RootService.bind(Intent(this, CarrierRootService::class.java), attempt)
        } catch (error: RuntimeException) {
            connection = null
            connecting = false
            status = error.message ?: "Root 服务启动失败。"
            return
        }
        if (manager != null) return
        connectionTimeout = lifecycleScope.launch {
            delay(12_000)
            if (connection === attempt && manager == null) {
                connection = null
                connecting = false
                status = "Root 服务启动超时，请检查 Root 管理器中的授权后重试。"
                RootService.unbind(attempt)
            }
        }
    }

    override fun onDestroy() {
        connectionTimeout?.cancel()
        val previous = connection
        connection = null
        previous?.let(RootService::unbind)
        super.onDestroy()
    }
}
