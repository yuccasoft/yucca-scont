package com.yuccasoft.yuccascont.security.key;

public final class KeyGenerationConfig {
    public static final String ALIAS = "yuccasoft.device.identity.v1";
    public static final String KEY_ALGORITHM = "EC";
    public static final String SIGNATURE_ALGORITHM = "SHA256withECDSA";
    public static final int KEY_SIZE_BITS = 256;

    private KeyGenerationConfig() {
    }
}