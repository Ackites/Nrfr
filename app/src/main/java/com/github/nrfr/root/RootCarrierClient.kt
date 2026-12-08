package com.github.nrfr.root

import android.content.Context
import com.github.nrfr.manager.CarrierConfigBackend
import com.github.nrfr.model.SimCardInfo

internal class RootCarrierClient(private val service: ICarrierRootService) : CarrierConfigBackend {
    override fun getSimCards(context: Context): List<SimCardInfo> = service.simCards.map { card ->
        val config = checkNotNull(card.getBundle("config"))
        SimCardInfo(
            slot = card.getInt("slot"),
            subId = card.getInt("subId"),
            carrierName = card.getString("carrierName").orEmpty(),
            currentConfig = config.keySet().associateWith { config.getString(it).orEmpty() }
        )
    }

    override fun setCarrierConfig(card: SimCardInfo, countryCode: String?, carrierName: String?) =
        service.setCarrierConfig(card.slot, card.subId, countryCode, carrierName)

    override fun resetCarrierConfig(card: SimCardInfo) = service.resetCarrierConfig(card.slot, card.subId)
}
