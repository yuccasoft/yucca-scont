package com.yuccasoft.yuccascont.security.crypto;

import com.yuccasoft.yuccascont.security.certificate.CertificateChainValidator;
import com.yuccasoft.yuccascont.security.certificate.CertificateValidator;
import com.yuccasoft.yuccascont.security.exception.SecurityException;
import com.yuccasoft.yuccascont.security.key.DeviceKeyPair;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.cert.X509Certificate;
import java.util.List;
import java.util.UUID;

public final class SigningService {
    private static final int PROTOCOL_VERSION = 1;
    private DeviceKeyPair keyPair;
    private X509Certificate deviceCertificate;
    private List<X509Certificate> certificateChain;
    private X509Certificate trustedRoot;

    public synchronized void initialize(DeviceKeyPair keyPair, List<X509Certificate> chain,
                                        X509Certificate trustedRoot) throws SecurityException {
        CertificateValidator validator = new CertificateValidator(new CertificateChainValidator());
        validator.validate(chain, trustedRoot, keyPair.getPublicKey());
        this.keyPair = keyPair;
        this.certificateChain = chain;
        this.deviceCertificate = chain.get(0);
        this.trustedRoot = trustedRoot;
    }

    public SignedMessage signMessage(byte[] payload) throws SecurityException {
        ensureReady();
        try {
            String messageId = UUID.randomUUID().toString();
            long created = System.currentTimeMillis();
            byte[] payloadHash = MessageDigest.getInstance("SHA-256").digest(payload);
            String identity = fingerprint(keyPair.getPublicKey().getEncoded());
            byte[] canonical = canonicalBytes(messageId, identity, created, payloadHash);
            Signature signer = Signature.getInstance("SHA256withECDSA");
            signer.initSign(keyPair.getPrivateKey());
            signer.update(canonical);
            return new SignedMessage(messageId, identity, created, PROTOCOL_VERSION,
                    payloadHash, signer.sign());
        } catch (GeneralSecurityException | IOException exception) {
            throw new SecurityException(SecurityException.Code.OPERATION_UNAVAILABLE,
                    "Unable to sign message", exception);
        }
    }

    public boolean verifySignature(byte[] payload, SignedMessage signedMessage,
                                   X509Certificate signerCertificate) throws SecurityException {
        try {
            byte[] payloadHash = MessageDigest.getInstance("SHA-256").digest(payload);
            if (signedMessage.getProtocolVersion() != PROTOCOL_VERSION
                    || !MessageDigest.isEqual(payloadHash, signedMessage.getPayloadHash())
                    || !fingerprint(signerCertificate.getPublicKey().getEncoded())
                    .equals(signedMessage.getDeviceIdentity())) {
                return false;
            }
            Signature verifier = Signature.getInstance("SHA256withECDSA");
            verifier.initVerify(signerCertificate.getPublicKey());
            verifier.update(canonicalBytes(signedMessage.getMessageId(),
                    signedMessage.getDeviceIdentity(), signedMessage.getCreationTimestamp(),
                    signedMessage.getPayloadHash()));
            return verifier.verify(signedMessage.getSignature());
        } catch (GeneralSecurityException | IOException exception) {
            throw new SecurityException(SecurityException.Code.OPERATION_UNAVAILABLE,
                    "Unable to verify message signature", exception);
        }
    }

    public X509Certificate getDeviceCertificate() throws SecurityException {
        ensureReady();
        return deviceCertificate;
    }

    public PublicKey getDevicePublicKey() throws SecurityException {
        ensureReady();
        return keyPair.getPublicKey();
    }

    private byte[] canonicalBytes(String messageId, String identity, long created, byte[] payloadHash)
            throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream output = new DataOutputStream(bytes)) {
            output.write("YUCCA-SIGN".getBytes(StandardCharsets.US_ASCII));
            output.writeInt(PROTOCOL_VERSION);
            writeString(output, messageId);
            writeString(output, identity);
            output.writeLong(created);
            output.writeInt(payloadHash.length);
            output.write(payloadHash);
        }
        return bytes.toByteArray();
    }

    private void writeString(DataOutputStream output, String value) throws IOException {
        byte[] encoded = value.getBytes(StandardCharsets.UTF_8);
        output.writeInt(encoded.length);
        output.write(encoded);
    }

    private String fingerprint(byte[] encodedKey) throws GeneralSecurityException {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(encodedKey);
        StringBuilder value = new StringBuilder(digest.length * 2);
        for (byte item : digest) {
            value.append(String.format(java.util.Locale.ROOT, "%02x", item & 0xff));
        }
        return value.toString();
    }

    private void ensureReady() throws SecurityException {
        if (keyPair == null || deviceCertificate == null || certificateChain == null || trustedRoot == null) {
            throw new SecurityException(SecurityException.Code.OPERATION_UNAVAILABLE,
                    "Signing service is not initialized");
        }
    }
}