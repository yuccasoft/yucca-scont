package com.yuccasoft.yuccascont.feature;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.yuccasoft.yuccascont.security.certificate.CertificateChainValidator;
import com.yuccasoft.yuccascont.security.certificate.CertificateManager;
import com.yuccasoft.yuccascont.security.certificate.CertificateRequest;
import com.yuccasoft.yuccascont.security.certificate.CertificateResult;
import com.yuccasoft.yuccascont.security.certificate.CertificateValidator;
import com.yuccasoft.yuccascont.security.identity.DeviceInformation;
import com.yuccasoft.yuccascont.security.issuer.LocalCertificateIssuer;
import com.yuccasoft.yuccascont.security.key.DeviceKeyPair;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.util.Locale;
import java.util.UUID;

@RunWith(AndroidJUnit4.class)
public class SecurityCertificateIssuanceTest {
    @Test
    public void locallyIssuedCertificateChainsToConfiguredTestRoot() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        LocalCertificateIssuer issuer = new LocalCertificateIssuer(context);
        assertTrue(issuer.isAvailable());

        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair pair = generator.generateKeyPair();
        String installationId = UUID.randomUUID().toString();
        DeviceInformation information = new DeviceInformation(installationId,
                "test", "test", "test", 30, "1", context.getPackageName(),
                fingerprint(pair.getPublic().getEncoded()), pair.getPublic().getAlgorithm(),
                ((ECPublicKey) pair.getPublic()).getParams().getCurve().getField().getFieldSize(),
                System.currentTimeMillis());
        CertificateRequest request = new CertificateManager().createRequest(
                new DeviceKeyPair("test-device-key", pair.getPrivate(), pair.getPublic()), information);

                CertificateResult result = issuer.issueCertificate(request);
                assertNotNull(result);
                new CertificateValidator(new CertificateChainValidator()).validate(
                                result.getCertificateChain(), issuer.loadTestRootCertificate(), pair.getPublic());
        }

        private String fingerprint(byte[] encodedKey) throws Exception {
                byte[] digest = MessageDigest.getInstance("SHA-256").digest(encodedKey);
                StringBuilder text = new StringBuilder(digest.length * 2);
                for (byte value : digest) {
                        text.append(String.format(Locale.ROOT, "%02x", value & 0xff));
                }
                return text.toString();
        }
}
