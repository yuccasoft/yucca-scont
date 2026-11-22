package com.yuccasoft.yuccascont.feature.profile.session;

import com.yuccasoft.yuccascont.feature.profile.domain.Account;

public interface AccountSecurityInitializer {
    interface Listener {
        void onReady();

        void onError(Throwable failure);
    }

    void initialize(Account account, boolean legacyAccount, Listener listener);

    default void activate(Account account, boolean legacyAccount) {
    }
}
