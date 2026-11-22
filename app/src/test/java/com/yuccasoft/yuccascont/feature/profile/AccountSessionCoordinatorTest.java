package com.yuccasoft.yuccascont.feature.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.feature.profile.data.ProfileRepository;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.feature.profile.domain.FeatureAccessPolicy;
import com.yuccasoft.yuccascont.feature.profile.domain.FeatureAccessPolicy.Feature;
import com.yuccasoft.yuccascont.feature.profile.session.AccountSecurityInitializer;
import com.yuccasoft.yuccascont.feature.profile.session.AccountSessionCoordinator;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class AccountSessionCoordinatorTest {
    private Account first;
    private Account second;
    private FakeRepository repository;
    private FakeInitializer initializer;
    private AccountSessionCoordinator coordinator;
    private RecordingListener listener;

    @Before
    public void setUp() {
        first = account("first");
        second = account("second");
        repository = new FakeRepository(first, Arrays.asList(first, second));
        initializer = new FakeInitializer();
        coordinator = new AccountSessionCoordinator(repository, initializer);
        listener = new RecordingListener(repository);
        coordinator.setListener(listener);
    }

    @Test
    public void failedInitializationDoesNotCommitOrPublish() {
        coordinator.switchAccount(second.getId());
        initializer.pending.fail(new IllegalStateException("failed"));

        assertSame(first, coordinator.getActiveAccount());
        assertSame(first, repository.active);
        assertFalse(repository.commitCalled);
        assertFalse(initializer.activated);
        assertNull(listener.published);
        assertTrue(listener.failed);
    }

    @Test
    public void persistenceFailureDoesNotPublish() {
        repository.commitSucceeds = false;
        coordinator.switchAccount(second.getId());
        initializer.pending.ready();

        assertSame(first, coordinator.getActiveAccount());
        assertTrue(repository.commitCalled);
        assertFalse(initializer.activated);
        assertNull(listener.published);
        assertTrue(listener.failed);
    }

    @Test
    public void commitsBeforePublishingReadyAccount() {
        coordinator.switchAccount(second.getId());
        initializer.pending.ready();

        assertTrue(repository.commitCalled);
        assertTrue(listener.observedCommitBeforePublish);
        assertTrue(initializer.activated);
        assertSame(second, coordinator.getActiveAccount());
        assertSame(second, listener.published);
    }

    @Test
    public void staleCompletionCannotSwitchToObsoleteTarget() {
        coordinator.switchAccount(second.getId());
        PendingInitialization secondAttempt = initializer.pending;
        coordinator.switchAccount(first.getId());
        PendingInitialization firstAttempt = initializer.pending;

        secondAttempt.ready();
        assertFalse(repository.commitCalled);
        firstAttempt.ready();

        assertTrue(repository.commitCalled);
        assertSame(first, repository.active);
        assertSame(first, listener.published);
    }

    @Test
    public void staleCompletionFromAnotherThreadCannotCommit() throws Exception {
        coordinator.switchAccount(second.getId());
        PendingInitialization stale = initializer.pending;
        coordinator.switchAccount(first.getId());
        PendingInitialization current = initializer.pending;
        ExecutorService executor = Executors.newSingleThreadExecutor();
        try {
            Future<?> completion = executor.submit(stale::ready);
            completion.get();
            assertFalse(repository.commitCalled);
            current.ready();
            assertTrue(repository.commitCalled);
            assertSame(first, coordinator.getActiveAccount());
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    public void forwardsLegacyScopeForMigratedAccount() {
        repository.legacy = second;
        coordinator.switchAccount(second.getId());

        assertTrue(initializer.lastLegacy);
        assertEquals(second, initializer.lastAccount);
    }

    @Test
    public void accessChangesOnlyAfterTargetSecurityActivationCompletes() {
        Account levelZero = account("level-zero", 0);
        Account levelTen = account("level-ten", 10);
        FakeRepository levelRepository = new FakeRepository(levelZero,
                Arrays.asList(levelZero, levelTen));
        FakeInitializer levelInitializer = new FakeInitializer();
        AccountSessionCoordinator levelCoordinator = new AccountSessionCoordinator(levelRepository,
                levelInitializer);
        levelCoordinator.setListener(new RecordingListener(levelRepository));

        assertFalse(FeatureAccessPolicy.canAccess(levelCoordinator.getActiveAccount(),
                Feature.PROFILE));
        levelCoordinator.switchAccount(levelTen.getId());
        assertFalse(FeatureAccessPolicy.canAccess(levelCoordinator.getActiveAccount(),
                Feature.BUSINESS));

        levelInitializer.pending.ready();

        assertTrue(levelInitializer.activated);
        assertTrue(FeatureAccessPolicy.canAccess(levelCoordinator.getActiveAccount(),
                Feature.BUSINESS));
    }

    @Test
    public void downgradeRemovesRestrictedAccessAfterSuccessfulSwitch() {
        Account levelTen = account("level-ten", 10);
        Account levelZero = account("level-zero", 0);
        FakeRepository levelRepository = new FakeRepository(levelTen,
                Arrays.asList(levelTen, levelZero));
        FakeInitializer levelInitializer = new FakeInitializer();
        AccountSessionCoordinator levelCoordinator = new AccountSessionCoordinator(levelRepository,
                levelInitializer);
        levelCoordinator.setListener(new RecordingListener(levelRepository));

        assertTrue(FeatureAccessPolicy.canAccess(levelCoordinator.getActiveAccount(),
                Feature.BUSINESS));
        levelCoordinator.switchAccount(levelZero.getId());
        levelInitializer.pending.ready();

        assertTrue(levelInitializer.activated);
        assertFalse(FeatureAccessPolicy.canAccess(levelCoordinator.getActiveAccount(),
                Feature.PROFILE));
        assertFalse(FeatureAccessPolicy.canAccess(levelCoordinator.getActiveAccount(),
                Feature.BUSINESS));
        assertTrue(FeatureAccessPolicy.canAccess(levelCoordinator.getActiveAccount(),
                Feature.EXPLORE));
    }

    private Account account(String id) {
        return account(id, 1);
    }

    private Account account(String id, int level) {
        return new Account(id, id, 0, level, "Scout", "",
                SecurityKeyReference.fromAccountSeed(id).getValue());
    }

    private static final class PendingInitialization {
        private final AccountSecurityInitializer.Listener listener;

        PendingInitialization(AccountSecurityInitializer.Listener listener) {
            this.listener = listener;
        }

        void ready() {
            listener.onReady();
        }

        void fail(Throwable failure) {
            listener.onError(failure);
        }
    }

    private static final class FakeInitializer implements AccountSecurityInitializer {
        PendingInitialization pending;
        Account lastAccount;
        boolean lastLegacy;
        boolean activated;

        @Override
        public void initialize(Account account, boolean legacyAccount, Listener listener) {
            lastAccount = account;
            lastLegacy = legacyAccount;
            pending = new PendingInitialization(listener);
        }

        @Override
        public void activate(Account account, boolean legacyAccount) {
            activated = true;
        }
    }

    private static final class FakeRepository implements ProfileRepository {
        Account active;
        Account legacy;
        final List<Account> accounts;
        boolean commitCalled;
        boolean commitSucceeds = true;

        FakeRepository(Account active, List<Account> accounts) {
            this.active = active;
            this.accounts = accounts;
        }

        @Override
        public List<Account> getAccounts() {
            return accounts;
        }

        @Override
        public Account getAccount(String accountId) {
            for (Account account : accounts) {
                if (account.getId().equals(accountId)) {
                    return account;
                }
            }
            return null;
        }

        @Override
        public Account getActiveAccount() {
            return active;
        }

        @Override
        public boolean setActiveAccount(String accountId) {
            commitCalled = true;
            if (!commitSucceeds) {
                return false;
            }
            for (Account account : accounts) {
                if (account.getId().equals(accountId)) {
                    active = account;
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean addAccount(Account account) {
            return false;
        }

        @Override
        public boolean updateAccount(Account account) {
            return false;
        }

        @Override
        public boolean removeAccount(String accountId) {
            return false;
        }

        @Override
        public boolean isLegacyAccount(Account account) {
            return account.equals(legacy);
        }
    }

    private static final class RecordingListener implements AccountSessionCoordinator.Listener {
        private final FakeRepository repository;
        Account published;
        boolean observedCommitBeforePublish;
        boolean failed;

        RecordingListener(FakeRepository repository) {
            this.repository = repository;
        }

        @Override
        public void onSwitchStarted(Account account) {
        }

        @Override
        public void onActiveAccountChanged(Account account) {
            published = account;
            observedCommitBeforePublish = repository.commitCalled;
        }

        @Override
        public void onSwitchFailed(Account account, Throwable failure) {
            failed = true;
        }
    }
}
