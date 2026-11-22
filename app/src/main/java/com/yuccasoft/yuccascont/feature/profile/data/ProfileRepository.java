package com.yuccasoft.yuccascont.feature.profile.data;

import com.yuccasoft.yuccascont.feature.profile.domain.Account;

import java.util.List;

public interface ProfileRepository {
    List<Account> getAccounts();

    Account getAccount(String accountId);

    Account getActiveAccount();

    boolean setActiveAccount(String accountId);

    boolean addAccount(Account account);

    boolean updateAccount(Account account);

    boolean removeAccount(String accountId);

    boolean isLegacyAccount(Account account);
}
