package com.yuccasoft.yuccascont.security.issuer;

import com.yuccasoft.yuccascont.security.certificate.CertificateRequest;
import com.yuccasoft.yuccascont.security.certificate.CertificateResult;
import com.yuccasoft.yuccascont.security.exception.SecurityException;

public final class RemoteCertificateIssuer implements CertificateIssuer {
    @Override
    public CertificateResult issueCertificate(CertificateRequest request) throws SecurityException {
        throw new SecurityException(SecurityException.Code.ISSUER_UNAVAILABLE,
                "Remote certificate issuance is not configured");
    }

    @Override
    public String getIssuerType() {
        return "remote";
    }

    @Override
    public boolean isAvailable() {
        return false;
    }
}