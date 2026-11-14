package com.yuccasoft.yuccascont.security.certificate;

import com.yuccasoft.yuccascont.security.exception.SecurityException;

import java.security.cert.X509Certificate;
import java.security.cert.CertPath;
import java.security.cert.CertPathValidator;
import java.security.cert.CertificateFactory;
import java.security.cert.PKIXParameters;
import java.security.cert.TrustAnchor;
import java.util.Collections;
import java.util.List;

public final class CertificateChainValidator {
    public void validate(List<X509Certificate> chain, X509Certificate trustedRoot)
            throws SecurityException {
        if (chain == null || chain.isEmpty() || chain.size() > 8 || trustedRoot == null) {
            throw invalid("Certificate chain is incomplete");
        }
        try {
            trustedRoot.checkValidity();
            if (trustedRoot.getBasicConstraints() < 0) {
                throw invalid("Trusted certificate is not a CA");
            }
            boolean[] rootUsage = trustedRoot.getKeyUsage();
            if (rootUsage == null || rootUsage.length <= 5 || !rootUsage[5]) {
                throw invalid("Trusted certificate is not authorized to sign certificates");
            }
            trustedRoot.verify(trustedRoot.getPublicKey());

            int pathLength = chain.size();
            if (chain.get(chain.size() - 1).equals(trustedRoot)) {
                pathLength--;
            }
            if (pathLength < 1) {
                throw invalid("Certificate chain does not contain a device certificate");
            }
            List<X509Certificate> pathCertificates = chain.subList(0, pathLength);
            for (X509Certificate certificate : pathCertificates) {
                certificate.checkValidity();
            }
            CertificateFactory factory = CertificateFactory.getInstance("X.509");
            CertPath path = factory.generateCertPath(pathCertificates);
            PKIXParameters parameters = new PKIXParameters(Collections.singleton(
                    new TrustAnchor(trustedRoot, null)));
            parameters.setRevocationEnabled(false);
            CertPathValidator.getInstance("PKIX").validate(path, parameters);
        } catch (SecurityException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new SecurityException(SecurityException.Code.CERTIFICATE_INVALID,
                    "Certificate chain validation failed", exception);
        }
    }

    private SecurityException invalid(String message) {
        return new SecurityException(SecurityException.Code.CERTIFICATE_INVALID, message);
    }
}