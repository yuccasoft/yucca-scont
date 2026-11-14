package com.yuccasoft.yuccascont.security.crypto;

import com.yuccasoft.yuccascont.security.exception.SecurityException;

import java.security.PublicKey;
import java.security.cert.X509Certificate;

public final class SecurityService {
    private final SigningService signingService;
    private final EncryptionService encryptionService;
    private volatile SecurityServiceState state = SecurityServiceState.NOT_INITIALIZED;

    public SecurityService(SigningService signingService, EncryptionService encryptionService) {
        this.signingService = signingService;
        this.encryptionService = encryptionService;
    }

    public synchronized void initialize() throws SecurityException {
        if (signingService.getDeviceCertificate() == null) {
            state = SecurityServiceState.ERROR;
            throw new SecurityException(SecurityException.Code.INITIALIZATION_FAILED,
                    "Security service initialization failed");
        }
        state = SecurityServiceState.READY;
    }

    public boolean isReady() { return state == SecurityServiceState.READY; }
    public SecurityServiceState getState() { return state; }

    public SignedMessage signMessage(byte[] payload) throws SecurityException {
        requireReady();
        return signingService.signMessage(payload);
    }

    public boolean verifySignature(byte[] payload, SignedMessage signedMessage,
                                   X509Certificate signerCertificate) throws SecurityException {
        requireReady();
        return signingService.verifySignature(payload, signedMessage, signerCertificate);
    }

    public byte[] encrypt(byte[] plaintext, PublicKey recipientPublicKey) throws SecurityException {
        requireReady();
        return encryptionService.encrypt(plaintext, recipientPublicKey);
    }

    public byte[] decrypt(byte[] envelope, java.security.PrivateKey recipientPrivateKey)
            throws SecurityException {
        requireReady();
        return encryptionService.decrypt(envelope, recipientPrivateKey);
    }

    public X509Certificate getDeviceCertificate() throws SecurityException {
        requireReady();
        return signingService.getDeviceCertificate();
    }

    public PublicKey getDevicePublicKey() throws SecurityException {
        requireReady();
        return signingService.getDevicePublicKey();
    }

    private void requireReady() throws SecurityException {
        if (!isReady()) {
            throw new SecurityException(SecurityException.Code.OPERATION_UNAVAILABLE,
                    "Security service is not ready");
        }
    }
}