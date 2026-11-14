package com.yuccasoft.yuccascont.security.crypto;

import java.util.Arrays;

public final class SignedMessage {
    private final String messageId;
    private final String deviceIdentity;
    private final long creationTimestamp;
    private final int protocolVersion;
    private final byte[] payloadHash;
    private final byte[] signature;

    public SignedMessage(String messageId, String deviceIdentity, long creationTimestamp,
                         int protocolVersion, byte[] payloadHash, byte[] signature) {
        this.messageId = messageId;
        this.deviceIdentity = deviceIdentity;
        this.creationTimestamp = creationTimestamp;
        this.protocolVersion = protocolVersion;
        this.payloadHash = Arrays.copyOf(payloadHash, payloadHash.length);
        this.signature = Arrays.copyOf(signature, signature.length);
    }

    public String getMessageId() { return messageId; }
    public String getDeviceIdentity() { return deviceIdentity; }
    public long getCreationTimestamp() { return creationTimestamp; }
    public int getProtocolVersion() { return protocolVersion; }
    public byte[] getPayloadHash() { return Arrays.copyOf(payloadHash, payloadHash.length); }
    public byte[] getSignature() { return Arrays.copyOf(signature, signature.length); }
}