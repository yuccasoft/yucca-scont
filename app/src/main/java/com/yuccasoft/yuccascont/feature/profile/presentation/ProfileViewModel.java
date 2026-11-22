package com.yuccasoft.yuccascont.feature.profile.presentation;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.profile.data.AndroidAccountIdentityRemover;
import com.yuccasoft.yuccascont.feature.profile.data.DefaultAccountManagement;
import com.yuccasoft.yuccascont.feature.profile.data.ProfileRepository;
import com.yuccasoft.yuccascont.feature.profile.data.SharedPreferencesProfileRepository;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.feature.profile.domain.CreateAccountRequest;
import com.yuccasoft.yuccascont.feature.profile.session.AccountCreationCoordinator;
import com.yuccasoft.yuccascont.feature.profile.session.AccountSecurityInitializer;
import com.yuccasoft.yuccascont.feature.profile.session.AccountSessionCoordinator;
import com.yuccasoft.yuccascont.feature.profile.session.AndroidAccountSecurityInitializer;

import java.util.List;

public final class ProfileViewModel extends AndroidViewModel {
    private final ProfileRepository repository;
    private final AccountSessionCoordinator sessions;
    private final AccountCreationCoordinator accountCreation;
    private final MutableLiveData<ProfileUiState> state = new MutableLiveData<>();
    private final MutableLiveData<AccountCreationUiState> creationState =
            new MutableLiveData<>(AccountCreationUiState.idle());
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
        AndroidAccountIdentityRemover identityRemover =
                new AndroidAccountIdentityRemover(application);
        sessions = new AccountSessionCoordinator(repository, securityInitializer);
        accountCreation = new AccountCreationCoordinator(
                new DefaultAccountManagement(repository, identityRemover), securityInitializer,
                identityRemover);
        sessions.setListener(sessionListener);
        accountCreation.setListener(new AccountCreationCoordinator.Listener() {
            @Override
            public void onCreationStarted() {
                AccountCreationUiState current = currentCreationState();
                creationState.postValue(AccountCreationUiState.submitting(current.getName(),
                        current.getDescription()));
            }

            @Override
            public void onCreationSucceeded(Account account) {
                AccountCreationUiState current = currentCreationState();
                creationState.postValue(AccountCreationUiState.success(current.getName(),
                        current.getDescription(), account));
                load();
            }

            @Override
            public void onCreationFailed(String message, Throwable failure) {
                AccountCreationUiState current = currentCreationState();
                creationState.postValue(AccountCreationUiState.error(current.getName(),
                        current.getDescription(), getApplication().getString(
                                R.string.profile_account_creation_failed)));
            }
        });
        load();
    }

    public LiveData<ProfileUiState> getState() {
        return state;
    }

    public LiveData<AccountCreationUiState> getCreationState() {
        return creationState;
    }

    public void beginAccountCreation() {
        AccountCreationUiState current = currentCreationState();
        if (current.getStatus() != AccountCreationUiState.Status.SUBMITTING) {
            creationState.setValue(AccountCreationUiState.idle());
        }
    }

    public void updateAnonymousForm(String name, String description) {
        AccountCreationUiState current = currentCreationState();
        if (current.getStatus() == AccountCreationUiState.Status.SUBMITTING) {
            return;
        }
        creationState.setValue(AccountCreationUiState.editing(name, description));
    }

    public void createAnonymousAccount() {
        AccountCreationUiState current = currentCreationState();
        if (current.getStatus() == AccountCreationUiState.Status.SUBMITTING) {
            return;
        }
        CreateAccountRequest request;
        try {
            request = new CreateAccountRequest(current.getName(), current.getDescription(),
                    getApplication().getString(R.string.account_creation_level_name), "");
        } catch (IllegalArgumentException exception) {
            creationState.setValue(AccountCreationUiState.error(current.getName(),
                    current.getDescription(), getApplication().getString(
                            R.string.profile_account_creation_name_required)));
            return;
        }
        accountCreation.submit(request);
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
        accountCreation.setListener(null);
    }

    private AccountCreationUiState currentCreationState() {
        AccountCreationUiState current = creationState.getValue();
        return current == null ? AccountCreationUiState.idle() : current;
    }

    private boolean isLoading() {
        ProfileUiState current = state.getValue();
        return current != null && current.getStatus() == ProfileUiState.Status.LOADING;
    }
}
