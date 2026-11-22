package com.yuccasoft.yuccascont.feature.contribute.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.yuccasoft.yuccascont.feature.contribute.action.ContributionActionRepository;
import com.yuccasoft.yuccascont.feature.contribute.mission.ContributorMissionRepository;
import com.yuccasoft.yuccascont.feature.contribute.profile.ContributorSummaryRepository;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;

public final class ContributeViewModel extends AndroidViewModel {
    private final MutableLiveData<ContributeUiState> state = new MutableLiveData<>();
    private final ContributionActionRepository actionRepository = new ContributionActionRepository();
    private final ContributorMissionRepository missionRepository = new ContributorMissionRepository();
    private final ContributorSummaryRepository summaryRepository;
    private Account activeAccount;

    public ContributeViewModel(@NonNull Application application) {
        super(application);
        summaryRepository = new ContributorSummaryRepository(application);
        load();
    }

    public LiveData<ContributeUiState> getState() {
        return state;
    }

    public void setActiveAccount(Account account) {
        activeAccount = account;
        ContributeUiState current = state.getValue();
        if (current == null || current.loading || current.error != null) {
            return;
        }
        try {
            state.setValue(ContributeUiState.content(summaryRepository.getForAccount(account),
                    current.actions, current.missions, account));
        } catch (RuntimeException exception) {
            state.setValue(ContributeUiState.error(exception.getLocalizedMessage()));
        }
    }

    public void load() {
        state.setValue(ContributeUiState.loading());
        try {
            state.setValue(ContributeUiState.content(summaryRepository.getForAccount(activeAccount),
                    actionRepository.getActions(), missionRepository.getMissions(), activeAccount));
        } catch (RuntimeException exception) {
            state.setValue(ContributeUiState.error(exception.getLocalizedMessage()));
        }
    }
}