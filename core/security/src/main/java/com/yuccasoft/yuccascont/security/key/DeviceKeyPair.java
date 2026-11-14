package com.yuccasoft.yuccascont.security.key;

import java.security.PrivateKey;
import java.security.PublicKey;

public final class DeviceKeyPair {
    private final String alias;
    private final PrivateKey privateKey;
    private final PublicKey publicKey;

    public DeviceKeyPair(String alias, PrivateKey privateKey, PublicKey publicKey) {
        this.alias = alias;
        this.privateKey = privateKey;
        this.publicKey = publicKey;
    }

    public String getAlias() {
        return alias;
    }

    public PrivateKey getPrivateKey() {
        return privateKey;
    }

    public PublicKey getPublicKey() {
        return publicKey;
    }
}