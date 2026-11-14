package com.yuccasoft.yuccascont.feature.contribute.viewmodel;

import com.yuccasoft.yuccascont.feature.contribute.action.ContributionAction;
import com.yuccasoft.yuccascont.feature.contribute.mission.ContributorMission;
import com.yuccasoft.yuccascont.feature.contribute.profile.ContributorSummary;

import java.util.Collections;
import java.util.List;

public final class ContributeUiState {
    public final boolean loading;
    public final String error;
    public final ContributorSummary summary;
    public final List<ContributionAction> actions;
    public final List<ContributorMission> missions;

    private ContributeUiState(boolean loading, String error, ContributorSummary summary,
                              List<ContributionAction> actions, List<ContributorMission> missions) {
        this.loading = loading;
        this.error = error;
        this.summary = summary;
        this.actions = actions == null ? Collections.emptyList() : actions;
        this.missions = missions == null ? Collections.emptyList() : missions;
    }

    public static ContributeUiState loading() {
        return new ContributeUiState(true, null, null, null, null);
    }

    public static ContributeUiState content(ContributorSummary summary,
                                            List<ContributionAction> actions,
                                            List<ContributorMission> missions) {
        return new ContributeUiState(false, null, summary, actions, missions);
    }

    public static ContributeUiState error(String message) {
        return new ContributeUiState(false, message, null, null, null);
    }
}