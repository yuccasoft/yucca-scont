package com.yuccasoft.yuccascont.feature.profile.domain;

public interface AccountManagement {
    AccountListResult retrieveAccounts();

    AccountResult currentAccount();

    AccountResult createAccount(CreateAccountRequest request);

    default AccountResult prepareCreatedAccount(CreateAccountRequest request) {
        return AccountResult.failure("Prepared account creation is not supported");
    }

    default AccountResult persistCreatedAccount(Account account) {
        return AccountResult.failure("Prepared account persistence is not supported");
    }

    AccountResult importAccount(ImportAccountRequest request);

    AccountResult updateAccount(UpdateAccountRequest request);

    AccountRemovalResult removeAccount(RemoveAccountRequest request);
}
