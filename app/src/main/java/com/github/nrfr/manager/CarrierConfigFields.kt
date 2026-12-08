package com.github.nrfr.manager

import android.content.Context
import android.os.Build
import android.os.PersistableBundle
import android.telephony.CarrierConfigManager
import android.telephony.TelephonyManager

internal fun buildCarrierOverrides(countryCode: String?, carrierName: String?): PersistableBundle =
    PersistableBundle().apply {
        if (!countryCode.isNullOrEmpty() && countryCode.length == 2) {
            putString(CarrierConfigManager.KEY_SIM_COUNTRY_ISO_OVERRIDE_STRING, countryCode.lowercase())
        }
        if (!carrierName.isNullOrEmpty()) {
            putBoolean(CarrierConfigManager.KEY_CARRIER_NAME_OVERRIDE_BOOL, true)
            putString(CarrierConfigManager.KEY_CARRIER_NAME_STRING, carrierName)
        }
    }

internal fun PersistableBundle.displayedCarrierOverrides(): Map<String, String> = buildMap {
    getString(CarrierConfigManager.KEY_SIM_COUNTRY_ISO_OVERRIDE_STRING)?.let { put("国家码", it) }
    if (getBoolean(CarrierConfigManager.KEY_CARRIER_NAME_OVERRIDE_BOOL, false)) {
        getString(CarrierConfigManager.KEY_CARRIER_NAME_STRING)?.let { put("运营商名称", it) }
    }
}

internal fun getCarrierNameBySubId(context: Context, subId: Int): String {
    val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager
        ?: return ""

    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 10 及以上使用新 API
            telephonyManager.getNetworkOperatorName(subId)
        } else {
            // Android 8-9 使用反射获取运营商名称
            val createForSubscriptionId = TelephonyManager::class.java.getMethod(
                "createForSubscriptionId",
                Int::class.javaPrimitiveType
            )
            val subTelephonyManager = createForSubscriptionId.invoke(telephonyManager, subId) as TelephonyManager
            subTelephonyManager.networkOperatorName
        }
    } catch (e: Exception) {
        // 如果获取失败，回退到默认的 TelephonyManager
        telephonyManager.networkOperatorName
    }
}
