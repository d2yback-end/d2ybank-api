package com.d2y.bank.common.enums;

public enum ChannelType {

    MOBILE_APP,
    WEB_BANKING,
    CMS_INTERNAL,
    ATM,
    EDC,
    API_PARTNER;

    public boolean isInternalChannel() {
        return this == CMS_INTERNAL;
    }
}
