package com.yuccasoft.yuccascont.feature.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.feature.profile.data.AccountIdentityRemover;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.feature.profile.domain.AccountListResult;
import com.yuccasoft.yuccascont.feature.profile.domain.AccountManagement;
import com.yuccasoft.yuccascont.feature.profile.domain.AccountRemovalResult;
import com.yuccasoft.yuccascont.feature.profile.domain.AccountResult;
import com.yuccasoft.yuccascont.feature.profile.domain.CreateAccountRequest;
import com.yuccasoft.yuccascont.feature.profile.domain.ImportAccountRequest;
import com.yuccasoft.yuccascont.feature.profile.domain.RemoveAccountRequest;
import com.yuccasoft.yuccascont.feature.profile.domain.UpdateAccountRequest;
import com.yuccasoft.yuccascont.feature.profile.session.AccountCreationCoordinator;
import com.yuccasoft.yuccascont.feature.profile.session.AccountSecurityInitializer;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

import org.junit.Before;
import org.junit.Test;

public class AccountCreationCoordinatorTest {
    private FakeAccountManagement management;
    private PendingInitializer initializer;
    private RecordingListener listener;
    private RecordingIdentityRemover identityRemover;
    private AccountCreationCoordinator coordinator;

    @Before
    public void setUp() {
        management = new FakeAccountManagement();
        initializer = new PendingInitializer();
        listener = new RecordingListener();
        identityRemover = new RecordingIdentityRemover();
        coordinator = new AccountCreationCoordinator(management, initializer, identityRemover);
        coordinator.setListener(listener);
    }

    @Test
    public void preventsDuplicateSubmissionWhileSecurityIsInitializing() {
        assertTrue(coordinator.submit(request("Ari")));
        assertFalse(coordinator.submit(request("Other")));

        assertEquals(1, listener.started);
        assertEquals(1, management.created);
    }

    @Test
    public void publishesOnlyAfterSecurityInitializationWithoutActivating() {
        coordinator.submit(request("Ari"));

        assertNull(listener.success);
        initializer.listener.onReady();

        assertNotNull(listener.success);
        assertEquals(1, initializer.level0Account);
        assertEquals("Ari", listener.success.getName());
        assertEquals(0, listener.success.getLevel());
        assertNotEquals(management.active.getKey(), listener.success.getKey());
        assertTrue(management.retrieveAccounts().getAccounts().contains(listener.success));
        assertEquals(management.active.getId(), management.current.getId());
        assertEquals(0, initializer.activations);
    }

    @Test
    public void securityFailureCleansIdentityWithoutPersistingAccount() {
        coordinator.submit(request("Ari"));
        Account created = initializer.account;

        assertNull(management.createdAccount);
        initializer.listener.onError(new IllegalStateException("security failed"));

        assertEquals(created.getKey(), identityRemover.removed.getValue());
        assertNull(management.createdAccount);
        assertNotNull(listener.failure);
        assertEquals(management.active, management.current);
    }

    @Test
    public void repositoryFailureCleansReadyIdentityAndDoesNotTouchActiveAccount() {
        management.persistFailure = true;
        coordinator.submit(request("Ari"));
        Account created = initializer.account;

        initializer.listener.onReady();

        assertNotNull(listener.failure);
        assertEquals(created.getKey(), identityRemover.removed.getValue());
        assertNull(management.createdAccount);
        assertEquals(management.active, management.current);
    }

    @Test
    public void createdAccountsHaveUniqueIdsKeysAndOptionalDescriptions() {
        coordinator.submit(request("Ari", "A neighbor"));
        Account first = initializer.account;
        initializer.listener.onReady();
        initializer.listener = null;
        coordinator.submit(request("Mina"));
        Account second = initializer.account;

        assertNotEquals(first.getId(), second.getId());
        assertNotEquals(first.getKey(), second.getKey());
        assertEquals("A neighbor", first.getDescription());
        assertTrue(second.getDescription().isEmpty());
    }

    private static CreateAccountRequest request(String name) {
        return request(name, "");
    }

    private static CreateAccountRequest request(String name, String description) {
        return new CreateAccountRequest(name, description, "Community Scout", "");
    }

    private static final class RecordingListener implements AccountCreationCoordinator.Listener {
        int started;
        Account success;
        Throwable failure;

        @Override public void onCreationStarted() { started++; }
        @Override public void onCreationSucceeded(Account account) { success = account; }
        @Override public void onCreationFailed(String message, Throwable throwable) {
            failure = throwable == null ? new IllegalStateException(message) : throwable;
        }
    }

    private static final class PendingInitializer implements AccountSecurityInitializer {
        Account account;
        Listener listener;
        int calls;
        int activations;
        int level0Account;

        @Override
        public void initialize(Account account, boolean legacyAccount, Listener listener) {
            this.account = account;
            this.listener = listener;
            calls++;
            if (account.getLevel() == 0) {
                level0Account++;
            }
        }

        @Override
        public void activate(Account account, boolean legacyAccount) {
            activations++;
        }
    }

    private static final class RecordingIdentityRemover implements AccountIdentityRemover {
        SecurityKeyReference removed;

        @Override
        public void remove(SecurityKeyReference keyReference) {
            removed = keyReference;
        }
    }

    private static final class FakeAccountManagement implements AccountManagement {
        final Account active = new Account("active", "Current", 0, 2, "Scout", "",
                SecurityKeyReference.fromAccountSeed("active").getValue());
        Account current = active;
        Account createdAccount;
        boolean persistFailure;
        int created;

        @Override
        public AccountResult createAccount(CreateAccountRequest request) {
            AccountResult prepared = prepareCreatedAccount(request);
            return prepared.isSuccess() ? persistCreatedAccount(prepared.getAccount()) : prepared;
        }

        @Override
        public AccountResult prepareCreatedAccount(CreateAccountRequest request) {
            created++;
            return AccountResult.success(new Account(SecurityKeyReference.create().getValue(),
                    request.getName(), request.getDescription(), 0, 0,
                    request.getLevelName(), request.getAvatar(),
                    SecurityKeyReference.create().getValue()));
        }

        @Override
        public AccountResult persistCreatedAccount(Account account) {
            if (persistFailure) {
                return AccountResult.failure("storage failed");
            }
            createdAccount = account;
            return AccountResult.success(account);
        }

        @Override
        public AccountRemovalResult removeAccount(RemoveAccountRequest request) {
            return AccountRemovalResult.failure("not used by creation");
        }

        @Override public AccountListResult retrieveAccounts() {
            java.util.List<Account> accounts = new java.util.ArrayList<>();
            accounts.add(active);
            if (createdAccount != null) {
                accounts.add(createdAccount);
            }
            return AccountListResult.success(accounts);
        }
        @Override public AccountResult currentAccount() { return AccountResult.success(current); }
        @Override public AccountResult importAccount(ImportAccountRequest request) { return AccountResult.failure("unused"); }
        @Override public AccountResult updateAccount(UpdateAccountRequest request) { return AccountResult.failure("unused"); }
    }
}
