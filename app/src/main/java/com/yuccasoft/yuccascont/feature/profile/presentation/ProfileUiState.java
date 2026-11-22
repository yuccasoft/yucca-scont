package com.yuccasoft.yuccascont.feature.profile.presentation;

import com.yuccasoft.yuccascont.feature.profile.domain.Account;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ProfileUiState {
    public enum Status {
        LOADING,
        CONTENT,
        EMPTY,
        ERROR
    }

    private final Status status;
    private final Account activeAccount;
    private final List<Account> accounts;
    private final String switchingAccountId;
    private final String errorMessage;

    private ProfileUiState(Status status, Account activeAccount, List<Account> accounts,
                           String switchingAccountId, String errorMessage) {
        this.status = status;
        this.activeAccount = activeAccount;
        this.accounts = Collections.unmodifiableList(new ArrayList<>(accounts));
        this.switchingAccountId = switchingAccountId;
        this.errorMessage = errorMessage;
    }

    public static ProfileUiState loading(Account activeAccount, List<Account> accounts,
                                         String switchingAccountId) {
        return new ProfileUiState(Status.LOADING, activeAccount, accounts,
                switchingAccountId, "");
    }

    public static ProfileUiState content(Account activeAccount, List<Account> accounts) {
        return new ProfileUiState(Status.CONTENT, activeAccount, accounts, null, "");
    }

    public static ProfileUiState empty() {
        return new ProfileUiState(Status.EMPTY, null, Collections.emptyList(), null, "");
    }

    public static ProfileUiState error(Account activeAccount, List<Account> accounts,
                                       String message) {
        return new ProfileUiState(Status.ERROR, activeAccount, accounts, null,
                message == null ? "" : message);
    }

    public Status getStatus() {
        return status;
    }

    public Account getActiveAccount() {
        return activeAccount;
    }

    public List<Account> getAccounts() {
        return accounts;
    }

    public String getSwitchingAccountId() {
        return switchingAccountId;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
