package com.yuccasoft.yuccascont.feature.profile.domain;

public final class RemoveAccountRequest {
    private final String accountId;

    public RemoveAccountRequest(String accountId) {
        if (accountId == null || accountId.trim().isEmpty()) {
            throw new IllegalArgumentException("accountId is required");
        }
        this.accountId = accountId;
    }

    public String getAccountId() {
        return accountId;
    }
}
