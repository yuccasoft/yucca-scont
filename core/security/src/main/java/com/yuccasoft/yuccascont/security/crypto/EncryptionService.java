package com.yuccasoft.yuccascont.security.crypto;

import com.yuccasoft.yuccascont.security.exception.SecurityException;

import org.bouncycastle.crypto.generators.HKDFBytesGenerator;
import org.bouncycastle.crypto.params.HKDFParameters;
import org.bouncycastle.crypto.digests.SHA256Digest;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.interfaces.ECPublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.KeyAgreement;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class EncryptionService {
    private static final int MAGIC = 0x59454E43;
    private static final int VERSION = 1;
    private static final int MAX_ENVELOPE_BYTES = 16 * 1024 * 1024;
    private static final int SALT_BYTES = 16;
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final byte[] INFO = "yuccasoft-hybrid-encryption-v1".getBytes(StandardCharsets.US_ASCII);
    private final SecureRandom random = new SecureRandom();

    public byte[] encrypt(byte[] plaintext, PublicKey recipientPublicKey) throws SecurityException {
        try {
            if (!(recipientPublicKey instanceof ECPublicKey)) {
                throw new GeneralSecurityException("Recipient key must be an EC public key");
            }
            KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
            generator.initialize(new ECGenParameterSpec("secp256r1"), random);
            KeyPair ephemeral = generator.generateKeyPair();
            byte[] salt = randomBytes(SALT_BYTES);
            byte[] nonce = randomBytes(NONCE_BYTES);
            byte[] ephemeralPublic = ephemeral.getPublic().getEncoded();
            byte[] key = deriveKey(ephemeral.getPrivate(), recipientPublicKey, salt);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(TAG_BITS, nonce));
            cipher.updateAAD(aad(ephemeralPublic, salt, nonce));
            byte[] ciphertext = cipher.doFinal(plaintext);
            return encode(ephemeralPublic, salt, nonce, ciphertext);
        } catch (GeneralSecurityException | IOException exception) {
            throw new SecurityException(SecurityException.Code.OPERATION_UNAVAILABLE,
                    "Unable to encrypt payload", exception);
        }
    }

    public byte[] decrypt(byte[] envelope, PrivateKey recipientPrivateKey) throws SecurityException {
        byte[] key = null;
        try {
            Envelope parsed = decode(envelope);
            PublicKey ephemeralPublic = KeyFactory.getInstance("EC")
                    .generatePublic(new X509EncodedKeySpec(parsed.ephemeralPublic));
            key = deriveKey(recipientPrivateKey, ephemeralPublic, parsed.salt);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(key, "AES"),
                    new GCMParameterSpec(TAG_BITS, parsed.nonce));
            cipher.updateAAD(aad(parsed.ephemeralPublic, parsed.salt, parsed.nonce));
            return cipher.doFinal(parsed.ciphertext);
        } catch (GeneralSecurityException | IOException exception) {
            throw new SecurityException(SecurityException.Code.OPERATION_UNAVAILABLE,
                    "Unable to decrypt payload", exception);
        } finally {
            if (key != null) {
                Arrays.fill(key, (byte) 0);
            }
        }
    }

    private byte[] deriveKey(PrivateKey privateKey, PublicKey publicKey, byte[] salt)
            throws GeneralSecurityException {
        KeyAgreement agreement = KeyAgreement.getInstance("ECDH");
        agreement.init(privateKey);
        agreement.doPhase(publicKey, true);
        byte[] shared = agreement.generateSecret();
        try {
            byte[] output = new byte[32];
            HKDFBytesGenerator hkdf = new HKDFBytesGenerator(new SHA256Digest());
            hkdf.init(new HKDFParameters(shared, salt, INFO));
            hkdf.generateBytes(output, 0, output.length);
            return output;
        } finally {
            Arrays.fill(shared, (byte) 0);
        }
    }

    private byte[] aad(byte[] ephemeralPublic, byte[] salt, byte[] nonce) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream output = new DataOutputStream(bytes)) {
            output.writeInt(MAGIC);
            output.writeByte(VERSION);
            output.writeInt(ephemeralPublic.length);
            output.write(ephemeralPublic);
            output.write(salt);
            output.write(nonce);
        } catch (IOException impossible) {
            throw new IllegalStateException(impossible);
        }
        return bytes.toByteArray();
    }

    private byte[] encode(byte[] ephemeralPublic, byte[] salt, byte[] nonce, byte[] ciphertext)
            throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream output = new DataOutputStream(bytes)) {
            output.write(aad(ephemeralPublic, salt, nonce));
            output.writeInt(ciphertext.length);
            output.write(ciphertext);
        }
        return bytes.toByteArray();
    }

    private Envelope decode(byte[] encoded) throws IOException {
        if (encoded == null || encoded.length < 4 + 1 + 4 + SALT_BYTES + NONCE_BYTES + 4 + 16
                || encoded.length > MAX_ENVELOPE_BYTES) {
            throw new IOException("Invalid encrypted envelope size");
        }
        try (DataInputStream input = new DataInputStream(new ByteArrayInputStream(encoded))) {
            if (input.readInt() != MAGIC || input.readUnsignedByte() != VERSION) {
                throw new IOException("Unsupported encrypted envelope");
            }
            int publicLength = input.readInt();
            if (publicLength < 64 || publicLength > 1024) {
                throw new IOException("Invalid ephemeral key size");
            }
            byte[] publicKey = new byte[publicLength];
            input.readFully(publicKey);
            byte[] salt = new byte[SALT_BYTES];
            byte[] nonce = new byte[NONCE_BYTES];
            input.readFully(salt);
            input.readFully(nonce);
            int ciphertextLength = input.readInt();
            if (ciphertextLength < 16 || ciphertextLength > MAX_ENVELOPE_BYTES
                    || ciphertextLength != input.available()) {
                throw new IOException("Invalid ciphertext size");
            }
            byte[] ciphertext = new byte[ciphertextLength];
            input.readFully(ciphertext);
            return new Envelope(publicKey, salt, nonce, ciphertext);
        }
    }

    private byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        random.nextBytes(bytes);
        return bytes;
    }

    private static final class Envelope {
        private final byte[] ephemeralPublic;
        private final byte[] salt;
        private final byte[] nonce;
        private final byte[] ciphertext;

        private Envelope(byte[] ephemeralPublic, byte[] salt, byte[] nonce, byte[] ciphertext) {
            this.ephemeralPublic = ephemeralPublic;
            this.salt = salt;
            this.nonce = nonce;
            this.ciphertext = ciphertext;
        }
    }
}