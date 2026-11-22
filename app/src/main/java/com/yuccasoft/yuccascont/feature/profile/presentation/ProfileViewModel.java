package com.yuccasoft.yuccascont.feature.profile.presentation;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.yuccasoft.yuccascont.feature.profile.data.ProfileRepository;
import com.yuccasoft.yuccascont.feature.profile.data.SharedPreferencesProfileRepository;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.feature.profile.session.AccountSecurityInitializer;
import com.yuccasoft.yuccascont.feature.profile.session.AccountSessionCoordinator;
import com.yuccasoft.yuccascont.feature.profile.session.AndroidAccountSecurityInitializer;

import java.util.List;

public final class ProfileViewModel extends AndroidViewModel {
    private final ProfileRepository repository;
    private final AccountSessionCoordinator sessions;
    private final MutableLiveData<ProfileUiState> state = new MutableLiveData<>();
    private final AccountSessionCoordinator.Listener sessionListener =
            new AccountSessionCoordinator.Listener() {
                @Override
                public void onSwitchStarted(Account account) {
                    state.setValue(ProfileUiState.loading(sessions.getActiveAccount(),
                            repository.getAccounts(), account.getId()));
                }

                @Override
                public void onActiveAccountChanged(Account account) {
                    load();
                }

                @Override
                public void onSwitchFailed(Account account, Throwable failure) {
                    state.setValue(ProfileUiState.error(sessions.getActiveAccount(),
                            repository.getAccounts(), failure.getLocalizedMessage()));
                }
            };

    public ProfileViewModel(@NonNull Application application) {
        super(application);
        repository = new SharedPreferencesProfileRepository(application);
        AccountSecurityInitializer securityInitializer =
                new AndroidAccountSecurityInitializer(application);
        sessions = new AccountSessionCoordinator(repository, securityInitializer);
        sessions.setListener(sessionListener);
        load();
    }

    public LiveData<ProfileUiState> getState() {
        return state;
    }

    public void switchAccount(Account account) {
        if (account == null || isLoading()) {
            return;
        }
        sessions.switchAccount(account.getId());
    }

    public void load() {
        try {
            List<Account> accounts = repository.getAccounts();
            Account active = repository.getActiveAccount();
            state.setValue(accounts.isEmpty() ? ProfileUiState.empty()
                    : ProfileUiState.content(active, accounts));
        } catch (RuntimeException exception) {
            state.setValue(ProfileUiState.error(null, java.util.Collections.emptyList(),
                    exception.getLocalizedMessage()));
        }
    }

    @Override
    protected void onCleared() {
        sessions.setListener(null);
    }

    private boolean isLoading() {
        ProfileUiState current = state.getValue();
        return current != null && current.getStatus() == ProfileUiState.Status.LOADING;
    }
}
