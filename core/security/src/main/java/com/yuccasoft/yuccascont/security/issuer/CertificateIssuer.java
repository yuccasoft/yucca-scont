package com.yuccasoft.yuccascont.security.issuer;

import com.yuccasoft.yuccascont.security.certificate.CertificateRequest;
import com.yuccasoft.yuccascont.security.certificate.CertificateResult;
import com.yuccasoft.yuccascont.security.exception.SecurityException;

public interface CertificateIssuer {
    CertificateResult issueCertificate(CertificateRequest request) throws SecurityException;

    String getIssuerType();

    boolean isAvailable();
}