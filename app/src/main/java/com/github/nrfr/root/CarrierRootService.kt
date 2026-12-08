package com.github.nrfr.root

import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.Process
import android.os.TelephonyServiceManager
import android.telephony.TelephonyFrameworkInitializer
import android.util.Log
import com.github.nrfr.manager.RootCarrierConfigManager
import com.topjohnwu.superuser.ipc.RootService

class CarrierRootService : RootService() {
    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            TelephonyFrameworkInitializer.getTelephonyServiceManager() == null
        ) {
            // The standalone root process does not inherit the zygote's telephony initialization.
            TelephonyFrameworkInitializer.setTelephonyServiceManager(TelephonyServiceManager())
        }
    }

    private val endpoint = object : ICarrierRootService.Stub() {
        override fun getSimCards(): List<Bundle> = asRoot {
            RootCarrierConfigManager.getSimCards(this@CarrierRootService).map { card ->
                Bundle().apply {
                    putInt("slot", card.slot)
                    putInt("subId", card.subId)
                    putString("carrierName", card.carrierName)
                    putBundle("config", Bundle().apply {
                        card.currentConfig.forEach { (key, value) -> putString(key, value) }
                    })
                }
            }
        }

        override fun setCarrierConfig(slot: Int, subId: Int, countryCode: String?, carrierName: String?) =
            asRoot { RootCarrierConfigManager.setCarrierConfig(this@CarrierRootService, slot, subId, countryCode, carrierName) }

        override fun resetCarrierConfig(slot: Int, subId: Int) =
            asRoot { RootCarrierConfigManager.resetCarrierConfig(slot, subId) }
    }

    override fun onBind(intent: Intent): IBinder = endpoint

    private fun <T> asRoot(operation: () -> T): T {
        check(Process.myUid() == 0) { "Root 服务未以 UID 0 启动" }
        if (Binder.getCallingUid() != applicationInfo.uid) {
            throw SecurityException("调用者未经授权")
        }
        val identity = Binder.clearCallingIdentity()
        return try {
            operation()
        } catch (error: Exception) {
            Log.w("NrfrRoot", "CarrierConfig request failed", error)
            throw error
        } finally {
            Binder.restoreCallingIdentity(identity)
        }
    }
}
