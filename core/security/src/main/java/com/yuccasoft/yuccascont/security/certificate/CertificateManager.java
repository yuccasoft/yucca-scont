package com.yuccasoft.yuccascont.security.certificate;

import com.yuccasoft.yuccascont.security.exception.SecurityException;
import com.yuccasoft.yuccascont.security.identity.DeviceInformation;
import com.yuccasoft.yuccascont.security.key.DeviceKeyPair;

import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.pkcs.jcajce.JcaPKCS10CertificationRequestBuilder;

import java.security.GeneralSecurityException;
import java.security.Signature;
import java.util.UUID;

public final class CertificateManager {
    public CertificateRequest createRequest(DeviceKeyPair pair, DeviceInformation information)
            throws SecurityException {
        try {
            X500Name subject = new X500Name("CN=" + information.getInstallationId());
            JcaPKCS10CertificationRequestBuilder builder = new JcaPKCS10CertificationRequestBuilder(
                    subject, pair.getPublicKey());
            ContentSigner signer = new JcaContentSignerBuilder("SHA256withECDSA")
                    .build(pair.getPrivateKey());
            byte[] csr = builder.build(signer).getEncoded();
            return new CertificateRequest(csr, information, information.getInstallationId(),
                    UUID.randomUUID().toString(), System.currentTimeMillis(),
                    CertificateRequest.PROTOCOL_VERSION);
        } catch (Exception exception) {
            throw new SecurityException(SecurityException.Code.CERTIFICATE_INVALID,
                    "Unable to create certificate signing request", exception);
        }
    }
}