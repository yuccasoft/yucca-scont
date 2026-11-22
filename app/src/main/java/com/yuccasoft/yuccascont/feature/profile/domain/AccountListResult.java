package com.yuccasoft.yuccascont.feature.profile.domain;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class AccountListResult {
    private final List<Account> accounts;
    private final String error;

    private AccountListResult(List<Account> accounts, String error) {
        this.accounts = accounts == null ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(accounts));
        this.error = error;
    }

    public static AccountListResult success(List<Account> accounts) {
        return new AccountListResult(accounts, null);
    }

    public static AccountListResult failure(String error) {
        return new AccountListResult(null, error == null ? "Account retrieval failed" : error);
    }

    public boolean isSuccess() { return error == null; }
    public List<Account> getAccounts() { return accounts; }
    public String getError() { return error; }
}
