package com.github.nrfr.manager

import android.content.Context
import com.github.nrfr.model.SimCardInfo

internal interface CarrierConfigBackend {
    fun getSimCards(context: Context): List<SimCardInfo>
    fun setCarrierConfig(card: SimCardInfo, countryCode: String?, carrierName: String?)
    fun resetCarrierConfig(card: SimCardInfo)
}

internal object ShizukuCarrierBackend : CarrierConfigBackend {
    override fun getSimCards(context: Context) = CarrierConfigManager.getSimCards(context)

    override fun setCarrierConfig(card: SimCardInfo, countryCode: String?, carrierName: String?) =
        CarrierConfigManager.setCarrierConfig(card.subId, countryCode, carrierName)

    override fun resetCarrierConfig(card: SimCardInfo) = CarrierConfigManager.resetCarrierConfig(card.subId)
}
