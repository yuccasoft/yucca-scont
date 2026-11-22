package com.yuccasoft.yuccascont.feature.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.feature.profile.data.AccountIdentityRemover;
import com.yuccasoft.yuccascont.feature.profile.data.DefaultAccountManagement;
import com.yuccasoft.yuccascont.feature.profile.data.ProfileRepository;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.feature.profile.domain.AccountRemovalResult;
import com.yuccasoft.yuccascont.feature.profile.domain.AccountResult;
import com.yuccasoft.yuccascont.feature.profile.domain.RemoveAccountRequest;
import com.yuccasoft.yuccascont.feature.profile.domain.UpdateAccountRequest;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class DefaultAccountManagementTest {
    private Account legacy;
    private Account active;
    private Account removable;
    private FakeRepository repository;
    private RecordingIdentityRemover identityRemover;
    private DefaultAccountManagement management;

    @Before
    public void setUp() {
        legacy = account("legacy");
        active = account("active");
        removable = account("removable");
        repository = new FakeRepository(legacy, active, removable);
        repository.legacyId = legacy.getId();
        identityRemover = new RecordingIdentityRemover();
        management = new DefaultAccountManagement(repository, identityRemover);
    }

    @Test
    public void updatePreservesSecurityIdentityAssociation() {
        String replacementKey = account("other").getKey();
        AccountResult result = management.updateAccount(new UpdateAccountRequest(
                active.getId(), "Updated", 42, 3, "Pathfinder", "avatar"));

        assertTrue(result.isSuccess());
        assertEquals(active.getKey(), result.getAccount().getKey());
        assertNotEquals(replacementKey, result.getAccount().getKey());
        assertEquals("Updated", repository.getAccount(active.getId()).getName());
    }

    @Test
    public void removalRejectsActiveAccountBeforeIdentityDeletion() {
        AccountRemovalResult result = management.removeAccount(
                new RemoveAccountRequest(active.getId()));

        assertFalse(result.isSuccess());
        assertNull(identityRemover.removed);
        assertTrue(repository.accounts.contains(active));
    }

    @Test
    public void removalRejectsLegacyAccountBeforeIdentityDeletion() {
        AccountRemovalResult result = management.removeAccount(
                new RemoveAccountRequest(legacy.getId()));

        assertFalse(result.isSuccess());
        assertNull(identityRemover.removed);
        assertTrue(repository.accounts.contains(legacy));
    }

    @Test
    public void removalDeletesOnlyRequestedAccountIdentity() {
        AccountRemovalResult result = management.removeAccount(
                new RemoveAccountRequest(removable.getId()));

        assertTrue(result.isSuccess());
        assertEquals(removable.getKey(), identityRemover.removed.getValue());
        assertFalse(repository.accounts.contains(removable));
        assertTrue(repository.accounts.contains(active));
        assertTrue(repository.accounts.contains(legacy));
    }

    private Account account(String id) {
        return new Account(id, id, 0, 1, "Scout", "",
                SecurityKeyReference.fromAccountSeed(id).getValue());
    }

    private static final class RecordingIdentityRemover implements AccountIdentityRemover {
        SecurityKeyReference removed;

        @Override
        public void remove(SecurityKeyReference keyReference) {
            removed = keyReference;
        }
    }

    private static final class FakeRepository implements ProfileRepository {
        final List<Account> accounts;
        Account active;
        String legacyId;

        FakeRepository(Account legacy, Account active, Account removable) {
            accounts = new ArrayList<>();
            accounts.add(legacy);
            accounts.add(active);
            accounts.add(removable);
            this.active = active;
        }

        @Override public List<Account> getAccounts() { return new ArrayList<>(accounts); }

        @Override
        public Account getAccount(String accountId) {
            for (Account account : accounts) {
                if (account.getId().equals(accountId)) {
                    return account;
                }
            }
            return null;
        }

        @Override public Account getActiveAccount() { return active; }
        @Override public boolean setActiveAccount(String accountId) { return false; }
        @Override public boolean addAccount(Account account) { return accounts.add(account); }

        @Override
        public boolean updateAccount(Account account) {
            for (int index = 0; index < accounts.size(); index++) {
                if (accounts.get(index).getId().equals(account.getId())) {
                    accounts.set(index, account);
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean removeAccount(String accountId) {
            if (accountId.equals(active.getId())) {
                return false;
            }
            return accounts.removeIf(account -> account.getId().equals(accountId));
        }

        @Override public boolean isLegacyAccount(Account account) {
            return account != null && account.getId().equals(legacyId);
        }
    }
}
