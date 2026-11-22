package com.yuccasoft.yuccascont.feature.profile.presentation;

import com.yuccasoft.yuccascont.feature.profile.domain.Account;

public final class AccountCreationUiState {
    public enum Status {
        IDLE,
        SUBMITTING,
        ERROR,
        SUCCESS
    }

    private final Status status;
    private final String name;
    private final String description;
    private final String errorMessage;
    private final Account account;

    private AccountCreationUiState(Status status, String name, String description,
                                   String errorMessage, Account account) {
        this.status = status;
        this.name = name;
        this.description = description;
        this.errorMessage = errorMessage;
        this.account = account;
    }

    public static AccountCreationUiState idle() {
        return new AccountCreationUiState(Status.IDLE, "", "", null, null);
    }

    public static AccountCreationUiState editing(String name, String description) {
        return new AccountCreationUiState(Status.IDLE, value(name), value(description), null, null);
    }

    public static AccountCreationUiState submitting(String name, String description) {
        return new AccountCreationUiState(Status.SUBMITTING, value(name), value(description),
                null, null);
    }

    public static AccountCreationUiState error(String name, String description, String message) {
        return new AccountCreationUiState(Status.ERROR, value(name), value(description), message,
                null);
    }

    public static AccountCreationUiState success(String name, String description,
                                                 Account account) {
        return new AccountCreationUiState(Status.SUCCESS, value(name), value(description), null,
                account);
    }

    public Status getStatus() { return status; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getErrorMessage() { return errorMessage; }
    public Account getAccount() { return account; }

    private static String value(String value) {
        return value == null ? "" : value;
    }
}
