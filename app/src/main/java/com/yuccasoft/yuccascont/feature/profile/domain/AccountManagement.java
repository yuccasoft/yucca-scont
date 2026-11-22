package com.yuccasoft.yuccascont.feature.profile.domain;

public interface AccountManagement {
    AccountListResult retrieveAccounts();

    AccountResult currentAccount();

    AccountResult createAccount(CreateAccountRequest request);

    AccountResult importAccount(ImportAccountRequest request);

    AccountResult updateAccount(UpdateAccountRequest request);

    AccountRemovalResult removeAccount(RemoveAccountRequest request);
}
