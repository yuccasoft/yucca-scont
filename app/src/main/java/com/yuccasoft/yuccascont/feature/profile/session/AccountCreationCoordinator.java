package com.yuccasoft.yuccascont.feature.profile.session;

import com.yuccasoft.yuccascont.feature.profile.data.AccountIdentityRemover;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.feature.profile.domain.AccountManagement;
import com.yuccasoft.yuccascont.feature.profile.domain.AccountResult;
import com.yuccasoft.yuccascont.feature.profile.domain.CreateAccountRequest;
import com.yuccasoft.yuccascont.security.exception.SecurityException;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

public final class AccountCreationCoordinator {
    public interface Listener {
        void onCreationStarted();

        void onCreationSucceeded(Account account);

        void onCreationFailed(String message, Throwable failure);
    }

    private final Object stateLock = new Object();
    private final AccountManagement accountManagement;
    private final AccountSecurityInitializer securityInitializer;
    private final AccountIdentityRemover identityRemover;
    private Listener listener = new NoOpListener();
    private boolean submitting;

    public AccountCreationCoordinator(AccountManagement accountManagement,
                                      AccountSecurityInitializer securityInitializer,
                                      AccountIdentityRemover identityRemover) {
        if (accountManagement == null || securityInitializer == null || identityRemover == null) {
            throw new IllegalArgumentException("dependencies are required");
        }
        this.accountManagement = accountManagement;
        this.securityInitializer = securityInitializer;
        this.identityRemover = identityRemover;
    }

    public void setListener(Listener listener) {
        synchronized (stateLock) {
            this.listener = listener == null ? new NoOpListener() : listener;
        }
    }

    public boolean submit(CreateAccountRequest request) {
        synchronized (stateLock) {
            if (submitting) {
                return false;
            }
            submitting = true;
            listener.onCreationStarted();
        }
        if (request == null) {
            finishFailure("Create request is required", new IllegalArgumentException(
                    "Create request is required"));
            return true;
        }
        AccountResult result;
        try {
            result = accountManagement.prepareCreatedAccount(request);
        } catch (RuntimeException exception) {
            finishFailure("Unable to create account", exception);
            return true;
        }
        if (result == null || !result.isSuccess() || result.getAccount() == null) {
            String message = result == null ? "Unable to create account" : result.getError();
            finishFailure(message, null);
            return true;
        }
        Account account = result.getAccount();
        try {
            securityInitializer.initialize(account, false,
                    new AccountSecurityInitializer.Listener() {
                        @Override
                        public void onReady() {
                            persistReadyAccount(account);
                        }

                        @Override
                        public void onError(Throwable failure) {
                            cleanupAndFail(account, "Unable to initialize account security",
                                    failure);
                        }
                    });
        } catch (RuntimeException exception) {
            cleanupAndFail(account, "Unable to initialize account security", exception);
        }
        return true;
    }

    private void persistReadyAccount(Account account) {
        AccountResult persisted;
        try {
            persisted = accountManagement.persistCreatedAccount(account);
        } catch (RuntimeException exception) {
            cleanupAndFail(account, "Unable to persist account", exception);
            return;
        }
        if (persisted == null || !persisted.isSuccess()) {
            String message = persisted == null ? "Unable to persist account"
                    : persisted.getError();
            cleanupAndFail(account, message, null);
            return;
        }
        finishSuccess(account);
    }

    private void finishSuccess(Account account) {
        synchronized (stateLock) {
            if (!submitting) {
                return;
            }
            submitting = false;
            listener.onCreationSucceeded(account);
        }
    }

    private void cleanupAndFail(Account account, String message, Throwable failure) {
        synchronized (stateLock) {
            if (!submitting) {
                return;
            }
        }
        String finalMessage = message;
        try {
            identityRemover.remove(SecurityKeyReference.fromValue(account.getKey()));
        } catch (SecurityException | RuntimeException exception) {
            finalMessage += ". Security cleanup failed";
        }
        finishFailure(finalMessage, failure);
    }

    private void finishFailure(String message, Throwable failure) {
        synchronized (stateLock) {
            if (!submitting) {
                return;
            }
            submitting = false;
            listener.onCreationFailed(message, failure);
        }
    }

    private static final class NoOpListener implements Listener {
        @Override public void onCreationStarted() { }
        @Override public void onCreationSucceeded(Account account) { }
        @Override public void onCreationFailed(String message, Throwable failure) { }
    }
}
