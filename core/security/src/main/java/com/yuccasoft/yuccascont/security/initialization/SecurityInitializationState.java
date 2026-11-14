package com.yuccasoft.yuccascont.security.initialization;

public enum SecurityInitializationState {
    NOT_STARTED,
    CHECKING_KEY,
    GENERATING_KEY,
    LOADING_KEY,
    COLLECTING_DEVICE_INFO,
    GENERATING_CSR,
    REQUESTING_CERTIFICATE,
    VALIDATING_CERTIFICATE,
    SAVING_CERTIFICATE,
    INITIALIZING_CRYPTO_SERVICE,
    READY,
    ERROR
}