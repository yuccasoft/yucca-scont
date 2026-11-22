package com.yuccasoft.yuccascont.feature.profile.session;

import com.yuccasoft.yuccascont.feature.profile.data.ProfileRepository;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;

import java.util.List;

public final class AccountSessionCoordinator {
    public interface Listener {
        void onSwitchStarted(Account account);

        void onActiveAccountChanged(Account account);

        void onSwitchFailed(Account account, Throwable failure);
    }

    private final Object stateLock = new Object();
    private final ProfileRepository repository;
    private final AccountSecurityInitializer securityInitializer;
    private Account activeAccount;
    private int switchGeneration;
    private Listener listener = new Listener() {
        @Override
        public void onSwitchStarted(Account account) {
        }

        @Override
        public void onActiveAccountChanged(Account account) {
        }

        @Override
        public void onSwitchFailed(Account account, Throwable failure) {
        }
    };

    public AccountSessionCoordinator(ProfileRepository repository,
                                     AccountSecurityInitializer securityInitializer) {
        this.repository = repository;
        this.securityInitializer = securityInitializer;
        activeAccount = repository.getActiveAccount();
    }

    public Account getActiveAccount() {
        synchronized (stateLock) {
            return activeAccount;
        }
    }

    public void setListener(Listener listener) {
        synchronized (stateLock) {
            this.listener = listener == null ? noOpListener() : listener;
        }
    }

    public void switchAccount(String accountId) {
        Account target = findAccount(accountId);
        final int generation;
        synchronized (stateLock) {
            if (target == null) {
                listener.onSwitchFailed(null,
                        new IllegalArgumentException("Account does not exist"));
                return;
            }
            generation = ++switchGeneration;
            listener.onSwitchStarted(target);
        }
        boolean legacyAccount = repository.isLegacyAccount(target);
        securityInitializer.initialize(target, legacyAccount,
                new AccountSecurityInitializer.Listener() {
                    @Override
                    public void onReady() {
                        commitReady(target, generation);
                    }

                    @Override
                    public void onError(Throwable failure) {
                        synchronized (stateLock) {
                            if (generation == switchGeneration) {
                                listener.onSwitchFailed(target, failure);
                            }
                        }
                    }
                });
    }

    private void commitReady(Account target, int generation) {
        synchronized (stateLock) {
            if (generation != switchGeneration) {
                return;
            }
            if (!repository.setActiveAccount(target.getId())) {
                listener.onSwitchFailed(target,
                        new IllegalStateException("Unable to commit active account"));
                return;
            }
            securityInitializer.activate(target, repository.isLegacyAccount(target));
            activeAccount = target;
            listener.onActiveAccountChanged(target);
        }
    }

    private static Listener noOpListener() {
        return new Listener() {
            @Override
            public void onSwitchStarted(Account account) {
            }

            @Override
            public void onActiveAccountChanged(Account account) {
            }

            @Override
            public void onSwitchFailed(Account account, Throwable failure) {
            }
        };
    }

    private Account findAccount(String accountId) {
        if (accountId == null) {
            return null;
        }
        List<Account> accounts = repository.getAccounts();
        for (Account account : accounts) {
            if (account.getId().equals(accountId)) {
                return account;
            }
        }
        return null;
    }
}
