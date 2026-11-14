package com.yuccasoft.yuccascont.security.certificate;

import com.yuccasoft.yuccascont.security.exception.SecurityException;

import java.security.PublicKey;
import java.security.cert.X509Certificate;
import java.util.List;

public final class CertificateValidator {
    private final CertificateChainValidator chainValidator;

    public CertificateValidator(CertificateChainValidator chainValidator) {
        this.chainValidator = chainValidator;
    }

    public void validate(List<X509Certificate> chain, X509Certificate trustedRoot,
                         PublicKey expectedDevicePublicKey) throws SecurityException {
        chainValidator.validate(chain, trustedRoot);
        X509Certificate certificate = chain.get(0);
        if (!certificate.getPublicKey().equals(expectedDevicePublicKey)) {
            throw new SecurityException(SecurityException.Code.CERTIFICATE_INVALID,
                    "Device certificate does not match the current device key");
        }
        if (certificate.getBasicConstraints() >= 0) {
            throw new SecurityException(SecurityException.Code.CERTIFICATE_INVALID,
                    "Device certificate has CA privileges");
        }
        boolean[] usage = certificate.getKeyUsage();
        if (usage == null || usage.length == 0 || !usage[0]) {
            throw new SecurityException(SecurityException.Code.CERTIFICATE_INVALID,
                    "Device certificate is not authorized for digital signatures");
        }
    }
}