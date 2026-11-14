package com.yuccasoft.yuccascont.security.crypto;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertThrows;

import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.spec.ECGenParameterSpec;

public class EncryptionServiceTest {
    private final EncryptionService encryptionService = new EncryptionService();

    @Test
    public void encryptsAndDecryptsForRecipient() throws Exception {
        KeyPair recipient = newRecipientKeyPair();
        byte[] plaintext = "device enrollment payload".getBytes(StandardCharsets.UTF_8);

        byte[] envelope = encryptionService.encrypt(plaintext, recipient.getPublic());

        assertArrayEquals(plaintext, encryptionService.decrypt(envelope, recipient.getPrivate()));
    }

    @Test
    public void rejectsTamperedCiphertext() throws Exception {
        KeyPair recipient = newRecipientKeyPair();
        byte[] envelope = encryptionService.encrypt(new byte[] {1, 2, 3}, recipient.getPublic());
        envelope[envelope.length - 1] ^= 1;

        assertThrows(com.yuccasoft.yuccascont.security.exception.SecurityException.class,
                () -> encryptionService.decrypt(envelope, recipient.getPrivate()));
    }

    private KeyPair newRecipientKeyPair() throws Exception {
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        return generator.generateKeyPair();
    }
}
