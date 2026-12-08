package com.github.nrfr.manager

import android.content.Context
import android.os.PersistableBundle
import android.os.ServiceManager
import android.os.SystemClock
import android.telephony.CarrierConfigManager
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import com.android.internal.telephony.ICarrierConfigLoader
import com.github.nrfr.model.SimCardInfo

internal object RootCarrierConfigManager {
    fun getSimCards(context: Context): List<SimCardInfo> {
        return (1..2).mapNotNull { slot ->
            val subId = activeSubscription(slot) ?: return@mapNotNull null
            SimCardInfo(
                slot,
                subId,
                getCarrierNameBySubId(context, subId),
                getCurrentConfig(context, subId)
            )
        }
    }

    private fun activeSubscription(slot: Int): Int? =
        SubscriptionManager.getSubId(slot - 1)?.firstOrNull()?.takeIf { it >= 0 }

    private fun simReady(context: Context, slot: Int): Boolean {
        val state = context.getSystemService(TelephonyManager::class.java)?.getSimState(slot - 1)
        return state == TelephonyManager.SIM_STATE_READY || state == TelephonyManager.SIM_STATE_LOADED
    }

    private fun requireCurrentSim(slot: Int, subId: Int) {
        check(activeSubscription(slot) == subId) { "SIM 卡已变更，请重新选择" }
    }

    private fun getCurrentConfig(context: Context, subId: Int): Map<String, String> {
        try {
            val config = carrierConfigLoader().getConfigForSubId(subId, context.packageName) ?: return emptyMap()

            return config.displayedCarrierOverrides()
        } catch (e: Exception) {
            return emptyMap()
        }
    }

    fun setCarrierConfig(context: Context, slot: Int, subId: Int, countryCode: String?, carrierName: String?) {
        requireCurrentSim(slot, subId)
        check(simReady(context, slot)) { "SIM 卡尚未就绪" }
        val bundle = buildCarrierOverrides(countryCode, carrierName)

        require(!bundle.isEmpty) { "请选择国家码或运营商名称" }
        val before = carrierConfigLoader().getConfigForSubId(subId, context.packageName)
        if (before.matches(bundle)) return

        requireCurrentSim(slot, subId)
        overrideCarrierConfig(subId, bundle)

        // The phone service applies the request asynchronously.
        repeat(20) { attempt ->
            if (attempt > 0) SystemClock.sleep(150)
            val current = carrierConfigLoader().getConfigForSubId(subId, context.packageName)
            if (current.matches(bundle)) return
        }
        error("系统未回读到临时覆盖")
    }

    private fun PersistableBundle?.matches(expected: PersistableBundle): Boolean =
        this != null && expected.keySet().all { key ->
            if (key == CarrierConfigManager.KEY_CARRIER_NAME_OVERRIDE_BOOL) {
                getBoolean(key) == expected.getBoolean(key)
            } else {
                getString(key) == expected.getString(key)
            }
        }

    fun resetCarrierConfig(slot: Int, subId: Int) {
        requireCurrentSim(slot, subId)
        overrideCarrierConfig(subId, null)
    }

    private fun overrideCarrierConfig(subId: Int, bundle: PersistableBundle?) {
        carrierConfigLoader().overrideConfig(subId, bundle, false)
    }

    private fun carrierConfigLoader(): ICarrierConfigLoader {
        // libsu starts this process via app_process, without the app telephony initializer.
        val binder = checkNotNull(ServiceManager.getService(Context.CARRIER_CONFIG_SERVICE)) {
            "电话配置服务未就绪"
        }
        return ICarrierConfigLoader.Stub.asInterface(binder)
    }
}
