package com.yuccasoft.yuccascont.security.key;

import com.yuccasoft.yuccascont.security.exception.SecurityException;
import com.yuccasoft.yuccascont.security.storage.AndroidKeystoreStorage;

import java.security.GeneralSecurityException;
import java.security.Signature;

public final class DeviceKeyManager {
    private final AndroidKeystoreStorage storage;

    public DeviceKeyManager(AndroidKeystoreStorage storage) {
        this.storage = storage;
    }

    public boolean hasDeviceKeyPair() throws SecurityException {
        return storage.hasDeviceKeyPair();
    }

    public DeviceKeyPair generateDeviceKeyPair() throws SecurityException {
        return storage.generateDeviceKeyPair();
    }

    public DeviceKeyPair loadDeviceKeyPair() throws SecurityException {
        return storage.loadDeviceKeyPair();
    }

    public java.security.PublicKey getPublicKey() throws SecurityException {
        return loadDeviceKeyPair().getPublicKey();
    }

    public boolean validateKeyPair(DeviceKeyPair pair) throws SecurityException {
        try {
            byte[] challenge = new byte[32];
            new java.security.SecureRandom().nextBytes(challenge);
            Signature signer = Signature.getInstance(KeyGenerationConfig.SIGNATURE_ALGORITHM);
            signer.initSign(pair.getPrivateKey());
            signer.update(challenge);
            byte[] signature = signer.sign();
            Signature verifier = Signature.getInstance(KeyGenerationConfig.SIGNATURE_ALGORITHM);
            verifier.initVerify(pair.getPublicKey());
            verifier.update(challenge);
            return verifier.verify(signature);
        } catch (GeneralSecurityException exception) {
            throw new SecurityException(SecurityException.Code.KEY_INVALIDATED,
                    "Device identity key failed its usability check", exception);
        }
    }
}