package com.github.nrfr.root;

import android.os.Bundle;
interface ICarrierRootService {
    List<Bundle> getSimCards();
    void setCarrierConfig(int slot, int subId, @nullable String countryCode, @nullable String carrierName);
    void resetCarrierConfig(int slot, int subId);
}
