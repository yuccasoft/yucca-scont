package com.yuccasoft.yuccascont.feature.profile.domain;

public final class AccountResult {
    private final Account account;
    private final String error;

    private AccountResult(Account account, String error) {
        this.account = account;
        this.error = error;
    }

    public static AccountResult success(Account account) {
        return new AccountResult(account, null);
    }

    public static AccountResult failure(String error) {
        return new AccountResult(null, error == null ? "Account operation failed" : error);
    }

    public boolean isSuccess() { return error == null; }
    public Account getAccount() { return account; }
    public String getError() { return error; }
}
