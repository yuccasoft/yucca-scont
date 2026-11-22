package com.yuccasoft.yuccascont.feature.profile.domain;

import java.util.Objects;

public final class ImportAccountRequest {
    private final Account account;

    public ImportAccountRequest(Account account) {
        this.account = Objects.requireNonNull(account, "account");
    }

    public Account getAccount() {
        return account;
    }
}
