package com.yuccasoft.yuccascont.feature.profile.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.notification.SecurityErrorRecord;
import com.yuccasoft.yuccascont.notification.SecurityErrorRepository;
import com.yuccasoft.yuccascont.security.exception.SecurityException;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;
import com.yuccasoft.yuccascont.security.storage.AndroidKeystoreStorage;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;

@RunWith(AndroidJUnit4.class)
public class MultiAccountPersistenceTest {
    private Context context;

    @Before
    public void setUp() {
        context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences(SharedPreferencesProfileRepository.PREFERENCES,
                Context.MODE_PRIVATE).edit().clear().commit();
        context.getSharedPreferences("yuccasoft_security_errors", Context.MODE_PRIVATE)
                .edit().clear().commit();
    }

    @Test
    public void migrationCreatesStableLegacyActiveAccount() {
        SharedPreferencesProfileRepository first = new SharedPreferencesProfileRepository(context);
        Account migrated = first.getActiveAccount();

        assertNotNull(migrated);
        assertTrue(first.isLegacyAccount(migrated));
        assertEquals(1, first.getAccounts().size());

        SharedPreferencesProfileRepository restored =
                new SharedPreferencesProfileRepository(context);
        assertEquals(migrated.getId(), restored.getActiveAccount().getId());
        assertTrue(restored.isLegacyAccount(restored.getActiveAccount()));
    }

    @Test
    public void storesIndependentAccountsAndRestoresActiveSelection() {
        SharedPreferencesProfileRepository repository =
                new SharedPreferencesProfileRepository(context);
        Account first = account("first");
        Account second = account("second");

        assertTrue(repository.addAccount(first));
        assertTrue(repository.addAccount(second));
        assertTrue(repository.setActiveAccount(second.getId()));

        SharedPreferencesProfileRepository restored =
                new SharedPreferencesProfileRepository(context);
        List<Account> accounts = restored.getAccounts();
        assertEquals(3, accounts.size());
        assertEquals(second.getId(), restored.getActiveAccount().getId());
        assertNotEquals(first.getKey(), second.getKey());
        assertNotEquals(restored.getActiveAccount().getKey(),
                restored.getAccounts().get(0).getKey());
    }

    @Test
    public void updateAndRemovalRespectIdentityOwnership() {
        SharedPreferencesProfileRepository repository =
                new SharedPreferencesProfileRepository(context);
        Account legacy = repository.getActiveAccount();
        Account first = account("first");
        Account second = account("second");
        assertTrue(repository.addAccount(first));
        assertTrue(repository.addAccount(second));
        assertTrue(repository.setActiveAccount(second.getId()));

        String originalKey = first.getKey();
        Account attemptedAssociationChange = new Account(first.getId(), "Updated", 8, 2,
                "Contributor", "avatar", account("replacement").getKey());
        assertTrue(repository.updateAccount(attemptedAssociationChange));
        assertEquals(originalKey, repository.getAccount(first.getId()).getKey());
        assertFalse(repository.removeAccount(legacy.getId()));
        assertFalse(repository.removeAccount(second.getId()));
        assertTrue(repository.removeAccount(first.getId()));
        assertNull(repository.getAccount(first.getId()));
        assertNotNull(repository.getAccount(second.getId()));
        assertNotNull(repository.getAccount(legacy.getId()));
    }

    @Test
    public void deletingScopedIdentityLeavesOtherAndLegacyFilesUntouched() throws Exception {
        SecurityKeyReference first = SecurityKeyReference.fromAccountSeed("delete-first");
        SecurityKeyReference second = SecurityKeyReference.fromAccountSeed("delete-second");
        AndroidKeystoreStorage firstStorage =
                new AndroidKeystoreStorage(context.getNoBackupFilesDir(), first);
        AndroidKeystoreStorage secondStorage =
                new AndroidKeystoreStorage(context.getNoBackupFilesDir(), second);
        AndroidKeystoreStorage legacyStorage =
                new AndroidKeystoreStorage(context.getNoBackupFilesDir());
        write(firstStorage.getCertificateFile());
        write(secondStorage.getCertificateFile());
        write(legacyStorage.getCertificateFile());

        firstStorage.deleteIdentity();

        assertFalse(firstStorage.getCertificateFile().exists());
        assertTrue(secondStorage.getCertificateFile().exists());
        assertTrue(legacyStorage.getCertificateFile().exists());
        try {
            legacyStorage.deleteIdentity();
            throw new AssertionError("legacy deletion must fail");
        } catch (SecurityException expected) {
            assertEquals(SecurityException.Code.OPERATION_UNAVAILABLE, expected.getCode());
        }
    }

    @Test
    public void securityErrorsAreIsolatedAndCannotBeResolvedAcrossAccounts() {
        SecurityKeyReference firstKey = SecurityKeyReference.fromAccountSeed("errors-first");
        SecurityKeyReference secondKey = SecurityKeyReference.fromAccountSeed("errors-second");
        SecurityErrorRepository first = new SecurityErrorRepository(context, firstKey);
        SecurityErrorRepository second = new SecurityErrorRepository(context, secondKey);
        SecurityErrorRecord firstRecord = first.recordFailure(SecurityException.Code.KEY_NOT_FOUND);
        SecurityErrorRecord secondRecord = second.recordFailure(SecurityException.Code.CERTIFICATE_INVALID);

        assertNull(first.getById(secondRecord.getId()));
        assertNull(second.getById(firstRecord.getId()));
        assertEquals(1, first.getUnresolved().size());
        assertEquals(1, second.getUnresolved().size());
        first.resolveAll();
        assertEquals(0, first.getUnresolved().size());
        assertEquals(1, second.getUnresolved().size());
    }

    @Test
    public void legacyErrorPreferencesKeepExistingUnscopedKeys() {
        SecurityErrorRepository repository = new SecurityErrorRepository(context);
        SecurityErrorRecord record = repository.recordFailure(
                SecurityException.Code.INITIALIZATION_FAILED);
        SharedPreferences preferences = context.getSharedPreferences(
                "yuccasoft_security_errors", Context.MODE_PRIVATE);

        assertTrue(preferences.contains("record_" + record.getId()));
        assertTrue(preferences.contains("active_INITIALIZATION_FAILED"));
    }

    private Account account(String id) {
        return new Account(id, id, 0, 1, "Scout", "",
                SecurityKeyReference.fromAccountSeed(id).getValue());
    }

    private void write(File file) throws Exception {
        try (FileOutputStream output = new FileOutputStream(file)) {
            output.write(1);
        }
    }
}
