package com.yuccasoft.yuccascont.feature.profile.domain;

public final class AccountRemovalResult {
    private final String removedAccountId;
    private final String error;

    private AccountRemovalResult(String removedAccountId, String error) {
        this.removedAccountId = removedAccountId;
        this.error = error;
    }

    public static AccountRemovalResult success(String accountId) {
        return new AccountRemovalResult(accountId, null);
    }

    public static AccountRemovalResult failure(String error) {
        return new AccountRemovalResult(null, error == null ? "Account removal failed" : error);
    }

    public boolean isSuccess() { return error == null; }
    public String getRemovedAccountId() { return removedAccountId; }
    public String getError() { return error; }
}
