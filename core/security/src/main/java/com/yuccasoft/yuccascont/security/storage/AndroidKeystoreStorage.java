package com.yuccasoft.yuccascont.security.storage;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;

import com.yuccasoft.yuccascont.security.exception.SecurityException;
import com.yuccasoft.yuccascont.security.key.DeviceKeyPair;
import com.yuccasoft.yuccascont.security.key.KeyGenerationConfig;

import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.KeyStore;
import java.security.UnrecoverableEntryException;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class AndroidKeystoreStorage implements SecurityStorage {
    private static final String CERTIFICATE_FILE = "device-certificate-chain.bin";
    private static final int MAX_CERTIFICATES = 8;
    private static final int MAX_CERTIFICATE_BYTES = 64 * 1024;

    private final File certificateFile;

    public AndroidKeystoreStorage(File noBackupDirectory) {
        certificateFile = new File(noBackupDirectory, CERTIFICATE_FILE);
    }

    public boolean hasDeviceKeyPair() throws SecurityException {
        try {
            return keyStore().containsAlias(KeyGenerationConfig.ALIAS);
        } catch (GeneralSecurityException | IOException exception) {
            throw new SecurityException(SecurityException.Code.KEY_UNAVAILABLE,
                    "Unable to inspect Android Keystore", exception);
        }
    }

    public DeviceKeyPair generateDeviceKeyPair() throws SecurityException {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance(
                    KeyGenerationConfig.KEY_ALGORITHM, "AndroidKeyStore");
            generator.initialize(new KeyGenParameterSpec.Builder(
                    KeyGenerationConfig.ALIAS,
                    KeyProperties.PURPOSE_SIGN | KeyProperties.PURPOSE_VERIFY)
                    .setAlgorithmParameterSpec(new java.security.spec.ECGenParameterSpec("secp256r1"))
                    .setDigests(KeyProperties.DIGEST_SHA256)
                    .setKeySize(KeyGenerationConfig.KEY_SIZE_BITS)
                    .build());
            KeyPair pair = generator.generateKeyPair();
            return new DeviceKeyPair(KeyGenerationConfig.ALIAS, pair.getPrivate(), pair.getPublic());
        } catch (GeneralSecurityException exception) {
            throw new SecurityException(SecurityException.Code.KEY_UNAVAILABLE,
                    "Unable to create the device key in Android Keystore", exception);
        }
    }

    public DeviceKeyPair loadDeviceKeyPair() throws SecurityException {
        try {
            KeyStore store = keyStore();
            KeyStore.Entry entry = store.getEntry(KeyGenerationConfig.ALIAS, null);
            if (!(entry instanceof KeyStore.PrivateKeyEntry)) {
                throw new SecurityException(SecurityException.Code.KEY_NOT_FOUND,
                        "Device identity key is not available");
            }
            KeyStore.PrivateKeyEntry privateEntry = (KeyStore.PrivateKeyEntry) entry;
            return new DeviceKeyPair(KeyGenerationConfig.ALIAS,
                    privateEntry.getPrivateKey(), privateEntry.getCertificate().getPublicKey());
        } catch (UnrecoverableEntryException exception) {
            throw new SecurityException(SecurityException.Code.KEY_INVALIDATED,
                    "Device identity key cannot be recovered", exception);
        } catch (GeneralSecurityException | IOException exception) {
            throw new SecurityException(SecurityException.Code.KEY_UNAVAILABLE,
                    "Unable to load device identity key", exception);
        }
    }

    @Override
    public List<X509Certificate> loadCertificateChain() throws SecurityException {
        if (!certificateFile.isFile()) {
            return new ArrayList<>();
        }
        try (DataInputStream input = new DataInputStream(new FileInputStream(certificateFile))) {
            int count = input.readInt();
            if (count < 1 || count > MAX_CERTIFICATES) {
                throw new IOException("Invalid certificate chain length");
            }
            CertificateFactory factory = CertificateFactory.getInstance("X.509");
            List<X509Certificate> chain = new ArrayList<>(count);
            for (int index = 0; index < count; index++) {
                int length = input.readInt();
                if (length < 1 || length > MAX_CERTIFICATE_BYTES) {
                    throw new IOException("Invalid certificate length");
                }
                byte[] encoded = new byte[length];
                input.readFully(encoded);
                chain.add((X509Certificate) factory.generateCertificate(
                        new ByteArrayInputStream(encoded)));
            }
            if (input.read() != -1) {
                throw new IOException("Unexpected certificate data");
            }
            return chain;
        } catch (IOException | GeneralSecurityException exception) {
            throw new SecurityException(SecurityException.Code.CERTIFICATE_INVALID,
                    "Unable to read stored device certificate", exception);
        }
    }

    @Override
    public void saveCertificateChain(List<X509Certificate> chain) throws SecurityException {
        if (chain == null || chain.isEmpty() || chain.size() > MAX_CERTIFICATES) {
            throw new SecurityException(SecurityException.Code.CERTIFICATE_INVALID,
                    "Certificate chain has an invalid length");
        }
        File temporary = new File(certificateFile.getParentFile(), CERTIFICATE_FILE + ".tmp");
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DataOutputStream output = new DataOutputStream(bytes)) {
                output.writeInt(chain.size());
                for (X509Certificate certificate : chain) {
                    byte[] encoded = certificate.getEncoded();
                    if (encoded.length > MAX_CERTIFICATE_BYTES) {
                        throw new IOException("Certificate is too large");
                    }
                    output.writeInt(encoded.length);
                    output.write(encoded);
                }
            }
            try (FileOutputStream output = new FileOutputStream(temporary)) {
                output.write(bytes.toByteArray());
                output.getFD().sync();
            }
            if (!temporary.renameTo(certificateFile)) {
                throw new IOException("Unable to atomically store certificate chain");
            }
        } catch (IOException | GeneralSecurityException exception) {
            if (temporary.exists()) {
                temporary.delete();
            }
            throw new SecurityException(SecurityException.Code.CERTIFICATE_INVALID,
                    "Unable to store device certificate", exception);
        }
    }

    private KeyStore keyStore() throws GeneralSecurityException, IOException {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        return store;
    }
}