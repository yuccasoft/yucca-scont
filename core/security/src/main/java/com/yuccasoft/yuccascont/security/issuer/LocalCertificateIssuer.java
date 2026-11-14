package com.yuccasoft.yuccascont.security.issuer;

import android.content.Context;
import android.content.pm.ApplicationInfo;

import com.yuccasoft.yuccascont.security.BuildConfig;
import com.yuccasoft.yuccascont.security.certificate.CertificateRequest;
import com.yuccasoft.yuccascont.security.certificate.CertificateResult;
import com.yuccasoft.yuccascont.security.exception.SecurityException;

import org.bouncycastle.asn1.x500.X500Name;
import org.bouncycastle.asn1.x509.BasicConstraints;
import org.bouncycastle.asn1.x509.Extension;
import org.bouncycastle.asn1.x509.KeyUsage;
import org.bouncycastle.cert.X509CertificateHolder;
import org.bouncycastle.cert.X509v3CertificateBuilder;
import org.bouncycastle.cert.jcajce.JcaX509CertificateConverter;
import org.bouncycastle.cert.jcajce.JcaX509ExtensionUtils;
import org.bouncycastle.cert.jcajce.JcaX509v3CertificateBuilder;
import org.bouncycastle.operator.ContentSigner;
import org.bouncycastle.operator.jcajce.JcaContentSignerBuilder;
import org.bouncycastle.operator.jcajce.JcaContentVerifierProviderBuilder;
import org.bouncycastle.pkcs.PKCS10CertificationRequest;
import org.bouncycastle.openssl.PEMParser;
import org.bouncycastle.openssl.jcajce.JcaPEMKeyConverter;
import org.bouncycastle.asn1.pkcs.PrivateKeyInfo;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigInteger;
import java.security.MessageDigest;
import java.nio.charset.StandardCharsets;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.interfaces.ECPublicKey;
import java.security.cert.X509Certificate;
import java.util.Arrays;
import java.util.Date;
import java.util.UUID;

public final class LocalCertificateIssuer implements CertificateIssuer {
    private static final String ROOT_CERT = "root-cert/test-root-ca-cert.pem";
    private static final String ROOT_KEY = "root-cert/test-root-ca-private.pem";
    private static final long CERTIFICATE_LIFETIME_MILLIS = 365L * 24 * 60 * 60 * 1000;
    private final Context context;

    public LocalCertificateIssuer(Context context) {
        this.context = context.getApplicationContext();
    }

    @Override
    public CertificateResult issueCertificate(CertificateRequest request) throws SecurityException {
        if (!isAvailable()) {
            throw new SecurityException(SecurityException.Code.ISSUER_UNAVAILABLE,
                    "Local test certificate issuer is disabled");
        }
        try {
            String installationId = request.getInstallationId();
            UUID parsedInstallationId = UUID.fromString(installationId);
            UUID.fromString(request.getRequestId());
            if (request.getProtocolVersion() != CertificateRequest.PROTOCOL_VERSION
                    || !parsedInstallationId.toString().equals(installationId)
                    || request.getDeviceInformation() == null
                    || !installationId.equals(request.getDeviceInformation().getInstallationId())) {
                throw new IllegalArgumentException("Invalid enrollment request");
            }
            PKCS10CertificationRequest csr = new PKCS10CertificationRequest(request.getCsr());
            if (!csr.isSignatureValid(new JcaContentVerifierProviderBuilder()
                    .build(csr.getSubjectPublicKeyInfo()))) {
                throw new IllegalArgumentException("CSR proof of possession failed");
            }
            X500Name expectedSubject = new X500Name("CN=" + request.getInstallationId());
            if (!csr.getSubject().equals(expectedSubject)) {
                throw new IllegalArgumentException("CSR subject violates enrollment policy");
            }
            java.security.PublicKey requestedKey = new JcaPEMKeyConverter()
                    .getPublicKey(csr.getSubjectPublicKeyInfo());
            if (!(requestedKey instanceof ECPublicKey)
                    || ((ECPublicKey) requestedKey).getParams().getCurve().getField()
                    .getFieldSize() != 256
                    || !"EC".equals(request.getDeviceInformation().getKeyAlgorithm())
                    || request.getDeviceInformation().getKeySizeBits() != 256
                    || !MessageDigest.isEqual(
                    fingerprint(requestedKey.getEncoded()).getBytes(StandardCharsets.US_ASCII),
                    request.getDeviceInformation().getPublicKeyFingerprint()
                        .getBytes(StandardCharsets.US_ASCII))) {
                throw new IllegalArgumentException("CSR key violates enrollment policy");
                    }
            X509Certificate root = loadRootCertificate();
            root.checkValidity();
            boolean[] rootUsage = root.getKeyUsage();
            if (root.getBasicConstraints() < 0 || rootUsage == null
                    || rootUsage.length <= 5 || !rootUsage[5]) {
                throw new IllegalArgumentException("Test root certificate cannot issue certificates");
            }
            PrivateKey rootKey = loadRootPrivateKey();
            Date notBefore = new Date(System.currentTimeMillis() - 60_000);
            Date notAfter = new Date(System.currentTimeMillis() + CERTIFICATE_LIFETIME_MILLIS);
            BigInteger serial = new BigInteger(159, new SecureRandom()).setBit(0);
            X509v3CertificateBuilder builder = new JcaX509v3CertificateBuilder(
                    X500Name.getInstance(root.getSubjectX500Principal().getEncoded()),
                    serial, notBefore, notAfter,
                    csr.getSubject(), csr.getSubjectPublicKeyInfo());
            JcaX509ExtensionUtils extensions = new JcaX509ExtensionUtils();
            builder.addExtension(Extension.basicConstraints, true, new BasicConstraints(false));
            builder.addExtension(Extension.keyUsage, true, new KeyUsage(KeyUsage.digitalSignature));
            builder.addExtension(Extension.subjectKeyIdentifier, false,
                    extensions.createSubjectKeyIdentifier(csr.getSubjectPublicKeyInfo()));
            builder.addExtension(Extension.authorityKeyIdentifier, false,
                    extensions.createAuthorityKeyIdentifier(root.getPublicKey()));
            ContentSigner signer = new JcaContentSignerBuilder("SHA256withECDSA").build(rootKey);
            X509Certificate certificate = new JcaX509CertificateConverter()
                    .getCertificate(builder.build(signer));
            certificate.verify(root.getPublicKey());
            return new CertificateResult(Arrays.asList(certificate, root));
        } catch (SecurityException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new SecurityException(SecurityException.Code.CERTIFICATE_INVALID,
                    "Local certificate issuance failed", exception);
        }
    }

    @Override
    public String getIssuerType() {
        return "debug-local-test";
    }

    public X509Certificate loadTestRootCertificate() throws SecurityException {
        if (!isAvailable()) {
            throw new SecurityException(SecurityException.Code.ISSUER_UNAVAILABLE,
                    "Local test certificate issuer is disabled");
        }
        try {
            return loadRootCertificate();
        } catch (Exception exception) {
            throw new SecurityException(SecurityException.Code.CERTIFICATE_INVALID,
                    "Unable to load the test root certificate", exception);
        }
    }

    @Override
    public boolean isAvailable() {
        if (!BuildConfig.TEST_ISSUER_ENABLED
            || (context.getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) == 0) {
            return false;
        }
        try (InputStream ignored = context.getAssets().open(ROOT_KEY);
             InputStream cert = context.getAssets().open(ROOT_CERT)) {
            return true;
        } catch (Exception exception) {
            return false;
        }
    }

    private X509Certificate loadRootCertificate() throws Exception {
        try (InputStream input = context.getAssets().open(ROOT_CERT)) {
            return (X509Certificate) java.security.cert.CertificateFactory.getInstance("X.509")
                    .generateCertificate(input);
        }
    }

    private PrivateKey loadRootPrivateKey() throws Exception {
        try (PEMParser parser = new PEMParser(new InputStreamReader(
                context.getAssets().open(ROOT_KEY), StandardCharsets.US_ASCII))) {
            Object object = parser.readObject();
            if (!(object instanceof PrivateKeyInfo)) {
                throw new IllegalArgumentException("Test CA key must be unencrypted PKCS#8");
            }
            return new JcaPEMKeyConverter().getPrivateKey((PrivateKeyInfo) object);
        }
    }

    private String fingerprint(byte[] encodedKey) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(encodedKey);
        StringBuilder value = new StringBuilder(digest.length * 2);
        for (byte item : digest) {
            value.append(String.format(java.util.Locale.ROOT, "%02x", item & 0xff));
        }
        return value.toString();
    }
}