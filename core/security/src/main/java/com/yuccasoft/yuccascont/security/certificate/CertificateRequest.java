package com.yuccasoft.yuccascont.security.certificate;

import com.yuccasoft.yuccascont.security.identity.DeviceInformation;

import java.util.Arrays;

public final class CertificateRequest {
    public static final int PROTOCOL_VERSION = 1;

    private final byte[] csr;
    private final DeviceInformation deviceInformation;
    private final String installationId;
    private final String requestId;
    private final long requestTimestamp;
    private final int protocolVersion;

    public CertificateRequest(byte[] csr, DeviceInformation deviceInformation,
                              String installationId, String requestId,
                              long requestTimestamp, int protocolVersion) {
        this.csr = Arrays.copyOf(csr, csr.length);
        this.deviceInformation = deviceInformation;
        this.installationId = installationId;
        this.requestId = requestId;
        this.requestTimestamp = requestTimestamp;
        this.protocolVersion = protocolVersion;
    }

    public byte[] getCsr() { return Arrays.copyOf(csr, csr.length); }
    public DeviceInformation getDeviceInformation() { return deviceInformation; }
    public String getInstallationId() { return installationId; }
    public String getRequestId() { return requestId; }
    public long getRequestTimestamp() { return requestTimestamp; }
    public int getProtocolVersion() { return protocolVersion; }
}