package com.yuccasoft.yuccascont.feature.profile.session;

import android.content.Context;

import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.security.initialization.SecurityInitializationException;
import com.yuccasoft.yuccascont.security.initialization.SecurityInitializationResult;
import com.yuccasoft.yuccascont.security.initialization.SecurityInitializationState;
import com.yuccasoft.yuccascont.security.initialization.SecurityInitializer;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

public final class AndroidAccountSecurityInitializer implements AccountSecurityInitializer {
    private final Context context;

    public AndroidAccountSecurityInitializer(Context context) {
        this.context = context.getApplicationContext();
    }

    @Override
    public void initialize(Account account, boolean legacyAccount, Listener listener) {
        SecurityInitializer initializer = legacyAccount
                ? SecurityInitializer.getInstance(context)
                : SecurityInitializer.getInstance(context,
                        SecurityKeyReference.fromValue(account.getKey()));
        SecurityInitializer.Listener securityListener = new SecurityInitializer.Listener() {
            @Override
            public void onStateChanged(SecurityInitializationState state) {
            }

            @Override
            public void onComplete(SecurityInitializationResult result) {
                initializer.removeListener(this);
                if (result.isSecurityServiceReady()) {
                    listener.onReady();
                } else {
                    listener.onError(new IllegalStateException("Security service is not ready"));
                }
            }

            @Override
            public void onError(SecurityInitializationException exception) {
                initializer.removeListener(this);
                listener.onError(exception);
            }
        };
        initializer.initialize(securityListener);
    }

    @Override
    public void activate(Account account, boolean legacyAccount) {
        SecurityInitializer initializer = legacyAccount
                ? SecurityInitializer.getInstance(context)
                : SecurityInitializer.getInstance(context,
                        SecurityKeyReference.fromValue(account.getKey()));
        initializer.activate();
    }
}
