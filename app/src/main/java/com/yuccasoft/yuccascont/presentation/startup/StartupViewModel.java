package com.yuccasoft.yuccascont.presentation.startup;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.yuccasoft.yuccascont.feature.profile.data.SharedPreferencesProfileRepository;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.notification.SecurityErrorRepository;
import com.yuccasoft.yuccascont.notification.SecurityNotificationManager;
import com.yuccasoft.yuccascont.security.initialization.SecurityInitializationState;
import com.yuccasoft.yuccascont.security.initialization.SecurityInitializer;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

public final class StartupViewModel extends ViewModel {
    private final SecurityInitializer initializer;
    private final SecurityErrorRepository errors;
    private final SecurityNotificationManager notifications;
    private final MutableLiveData<StartupState> state = new MutableLiveData<>(StartupState.STARTING);
    private final SecurityInitializer.Listener listener = new SecurityInitializer.Listener() {
        @Override
        public void onStateChanged(SecurityInitializationState initializationState) {
            if (initializationState == SecurityInitializationState.ERROR) {
                return;
            }
            state.setValue(toStartupState(initializationState));
        }

        @Override
        public void onComplete(com.yuccasoft.yuccascont.security.initialization
                .SecurityInitializationResult result) {
            initializer.activate();
            errors.resolveAll();
            notifications.cancelAll();
            state.setValue(StartupState.READY);
        }

        @Override
        public void onError(com.yuccasoft.yuccascont.security.initialization
                .SecurityInitializationException exception) {
            notifications.show(errors.recordFailure(exception.getCode()));
            state.setValue(StartupState.ERROR);
        }
    };

    public StartupViewModel(Context context) {
        Context applicationContext = context.getApplicationContext();
        SharedPreferencesProfileRepository profiles =
                new SharedPreferencesProfileRepository(applicationContext);
        Account activeAccount = profiles.getActiveAccount();
        initializer = activeAccount != null && !profiles.isLegacyAccount(activeAccount)
                ? SecurityInitializer.getInstance(applicationContext,
                        SecurityKeyReference.fromValue(activeAccount.getKey()))
                : SecurityInitializer.getInstance(applicationContext);
        errors = new SecurityErrorRepository(context);
        notifications = new SecurityNotificationManager(context);
    }

    public LiveData<StartupState> getState() {
        return state;
    }

    public void startInitialization() {
        initializer.initialize(listener);
    }

    @Override
    protected void onCleared() {
        initializer.removeListener(listener);
    }

    private StartupState toStartupState(SecurityInitializationState initializationState) {
        switch (initializationState) {
            case CHECKING_KEY:
                return StartupState.CHECKING_KEY;
            case GENERATING_KEY:
                return StartupState.GENERATING_KEY;
            case LOADING_KEY:
                return StartupState.LOADING_KEY;
            case COLLECTING_DEVICE_INFO:
                return StartupState.COLLECTING_DEVICE_INFO;
            case GENERATING_CSR:
                return StartupState.GENERATING_CSR;
            case REQUESTING_CERTIFICATE:
                return StartupState.REQUESTING_CERTIFICATE;
            case VALIDATING_CERTIFICATE:
                return StartupState.VALIDATING_CERTIFICATE;
            case SAVING_CERTIFICATE:
                return StartupState.SAVING_CERTIFICATE;
            case INITIALIZING_CRYPTO_SERVICE:
                return StartupState.INITIALIZING_CRYPTO_SERVICE;
            case READY:
                return StartupState.READY;
            case ERROR:
                return StartupState.ERROR;
            case NOT_STARTED:
            default:
                return StartupState.STARTING;
        }
    }
}