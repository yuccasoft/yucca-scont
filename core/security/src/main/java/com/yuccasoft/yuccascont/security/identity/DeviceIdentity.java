package com.yuccasoft.yuccascont.security.identity;

import com.yuccasoft.yuccascont.security.key.DeviceKeyPair;

import java.security.cert.X509Certificate;
import java.util.List;

public final class DeviceIdentity {
    private final DeviceKeyPair keyPair;
    private final List<X509Certificate> certificateChain;
    private final DeviceInformation information;

    public DeviceIdentity(DeviceKeyPair keyPair, List<X509Certificate> certificateChain,
                          DeviceInformation information) {
        this.keyPair = keyPair;
        this.certificateChain = certificateChain;
        this.information = information;
    }

    public DeviceKeyPair getKeyPair() { return keyPair; }
    public List<X509Certificate> getCertificateChain() { return certificateChain; }
    public X509Certificate getCertificate() { return certificateChain.get(0); }
    public DeviceInformation getInformation() { return information; }
}