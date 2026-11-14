package com.yuccasoft.yuccascont.security.certificate;

import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class CertificateResult {
    private final List<X509Certificate> certificateChain;

    public CertificateResult(List<X509Certificate> certificateChain) {
        this.certificateChain = Collections.unmodifiableList(new ArrayList<>(certificateChain));
    }

    public X509Certificate getCertificate() { return certificateChain.get(0); }
    public List<X509Certificate> getCertificateChain() { return certificateChain; }
}