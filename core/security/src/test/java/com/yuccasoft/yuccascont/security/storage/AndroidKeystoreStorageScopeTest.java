package com.yuccasoft.yuccascont.security.storage;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.security.key.KeyGenerationConfig;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class AndroidKeystoreStorageScopeTest {
    @Rule
    public final TemporaryFolder temporaryFolder = new TemporaryFolder();

    @Test
    public void legacyConstructorPreservesAliasAndCertificatePath() throws Exception {
        AndroidKeystoreStorage storage =
                new AndroidKeystoreStorage(temporaryFolder.newFolder());

        assertEquals(KeyGenerationConfig.ALIAS, storage.getKeyAlias());
        assertEquals("device-certificate-chain.bin", storage.getCertificateFile().getName());
    }

    @Test
    public void scopedConstructorUsesOpaqueHashedPaths() throws Exception {
        SecurityKeyReference reference = SecurityKeyReference.fromAccountSeed("account-one");
        AndroidKeystoreStorage storage = new AndroidKeystoreStorage(temporaryFolder.newFolder(),
                reference);

        assertTrue(storage.getKeyAlias().endsWith(reference.toScopedHash()));
        assertTrue(storage.getCertificateFile().getName().contains(reference.toScopedHash()));
        assertFalse(storage.getKeyAlias().contains(reference.getValue()));
        assertFalse(storage.getCertificateFile().getName().contains(reference.getValue()));
    }

    @Test
    public void differentReferencesHaveDifferentPhysicalScopes() throws Exception {
        SecurityKeyReference first = SecurityKeyReference.fromAccountSeed("account-one");
        SecurityKeyReference second = SecurityKeyReference.fromAccountSeed("account-two");
        java.io.File directory = temporaryFolder.newFolder();

        AndroidKeystoreStorage firstStorage = new AndroidKeystoreStorage(directory, first);
        AndroidKeystoreStorage secondStorage = new AndroidKeystoreStorage(directory, second);

        assertNotEquals(firstStorage.getKeyAlias(), secondStorage.getKeyAlias());
        assertNotEquals(firstStorage.getCertificateFile(), secondStorage.getCertificateFile());
    }

    @Test
    public void keyReferenceRejectsClearTextInput() {
        assertThrows(IllegalArgumentException.class,
                () -> SecurityKeyReference.fromValue("private-key-material"));
    }
}
