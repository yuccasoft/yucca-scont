package com.yuccasoft.yuccascont.feature.profile.data;

import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.feature.profile.domain.AccountListResult;
import com.yuccasoft.yuccascont.feature.profile.domain.AccountManagement;
import com.yuccasoft.yuccascont.feature.profile.domain.AccountRemovalResult;
import com.yuccasoft.yuccascont.feature.profile.domain.AccountResult;
import com.yuccasoft.yuccascont.feature.profile.domain.CreateAccountRequest;
import com.yuccasoft.yuccascont.feature.profile.domain.ImportAccountRequest;
import com.yuccasoft.yuccascont.feature.profile.domain.RemoveAccountRequest;
import com.yuccasoft.yuccascont.feature.profile.domain.UpdateAccountRequest;
import com.yuccasoft.yuccascont.security.exception.SecurityException;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

import java.util.UUID;

public final class DefaultAccountManagement implements AccountManagement {
    private final ProfileRepository repository;
    private final AccountIdentityRemover identityRemover;

    public DefaultAccountManagement(ProfileRepository repository,
                                     AccountIdentityRemover identityRemover) {
        if (repository == null || identityRemover == null) {
            throw new IllegalArgumentException("dependencies are required");
        }
        this.repository = repository;
        this.identityRemover = identityRemover;
    }

    @Override
    public AccountListResult retrieveAccounts() {
        try {
            return AccountListResult.success(repository.getAccounts());
        } catch (RuntimeException exception) {
            return AccountListResult.failure(exception.getLocalizedMessage());
        }
    }

    @Override
    public AccountResult currentAccount() {
        Account active = repository.getActiveAccount();
        return active == null ? AccountResult.failure("No active account")
                : AccountResult.success(active);
    }

    @Override
    public AccountResult createAccount(CreateAccountRequest request) {
        AccountResult prepared = prepareCreatedAccount(request);
        return prepared.isSuccess() ? persistCreatedAccount(prepared.getAccount()) : prepared;
    }

    @Override
    public AccountResult prepareCreatedAccount(CreateAccountRequest request) {
        if (request == null) {
            return AccountResult.failure("Create request is required");
        }
        Account account = new Account(UUID.randomUUID().toString(), request.getName(),
                request.getDescription(), 0, 0, request.getLevelName(), request.getAvatar(),
                SecurityKeyReference.create().getValue());
        return AccountResult.success(account);
    }

    @Override
    public AccountResult persistCreatedAccount(Account account) {
        return account != null && repository.addAccount(account)
                ? AccountResult.success(account)
                : AccountResult.failure("Unable to create account");
    }

    @Override
    public AccountResult importAccount(ImportAccountRequest request) {
        if (request == null) {
            return AccountResult.failure("Import request is required");
        }
        Account account = request.getAccount();
        return repository.addAccount(account) ? AccountResult.success(account)
                : AccountResult.failure("Unable to import account");
    }

    @Override
    public AccountResult updateAccount(UpdateAccountRequest request) {
        if (request == null) {
            return AccountResult.failure("Update request is required");
        }
        Account existing = repository.getAccount(request.getAccountId());
        if (existing == null) {
            return AccountResult.failure("Account does not exist");
        }
        String description = request.hasDescription()
                ? request.getDescription() : existing.getDescription();
        Account updated = new Account(existing.getId(), request.getName(), description,
                request.getXp(), request.getLevel(), request.getLevelName(),
                request.getAvatar(), existing.getKey());
        return repository.updateAccount(updated) ? AccountResult.success(updated)
                : AccountResult.failure("Unable to update account");
    }

    @Override
    public AccountRemovalResult removeAccount(RemoveAccountRequest request) {
        if (request == null) {
            return AccountRemovalResult.failure("Remove request is required");
        }
        Account account = repository.getAccount(request.getAccountId());
        if (account == null) {
            return AccountRemovalResult.failure("Account does not exist");
        }
        Account active = repository.getActiveAccount();
        if (active != null && active.getId().equals(account.getId())) {
            return AccountRemovalResult.failure("Active account cannot be removed");
        }
        if (repository.isLegacyAccount(account)) {
            return AccountRemovalResult.failure("Legacy account cannot be removed");
        }
        if (!repository.removeAccount(account.getId())) {
            return AccountRemovalResult.failure("Unable to remove account");
        }
        try {
            identityRemover.remove(SecurityKeyReference.fromValue(account.getKey()));
            return AccountRemovalResult.success(account.getId());
        } catch (SecurityException exception) {
            return AccountRemovalResult.failure("Account removed but identity cleanup failed");
        }
    }
}
