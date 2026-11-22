package com.yuccasoft.yuccascont.feature.contribute.ui;

import android.app.Activity;
import android.view.View;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.contribute.action.ContributionAction;
import com.yuccasoft.yuccascont.feature.contribute.action.ContributionActionAdapter;
import com.yuccasoft.yuccascont.feature.contribute.action.ContributionActionRepository;
import com.yuccasoft.yuccascont.feature.contribute.mission.ContributorMissionAdapter;
import com.yuccasoft.yuccascont.feature.contribute.profile.ContributorSummary;
import com.yuccasoft.yuccascont.feature.contribute.viewmodel.ContributeUiState;
import com.yuccasoft.yuccascont.feature.contribute.viewmodel.ContributeViewModel;
import com.yuccasoft.yuccascont.feature.profile.presentation.ProfileUiState;
import com.yuccasoft.yuccascont.feature.profile.presentation.ProfileViewModel;

import java.util.List;

public final class ContributeSheetController {
    public interface ActionListener {
        void onActionSelected(ContributionAction action);
    }

    private final Activity activity;
    private final View root;
    private final ActionListener actionListener;
    private final ContributeViewModel viewModel;
    private final ProfileViewModel profileViewModel;
    private final ContributionActionRepository actionRepository = new ContributionActionRepository();
    private final View content;
    private final ProgressBar loading;
    private final View error;
    private final View userInformation;
    private final View challenges;
    private final TextView contributorName;
    private final TextView contributorRank;
    private final TextView nextGoal;
    private final TextView goalProgressText;
    private final ProgressBar goalProgress;
    private final ImageView avatar;
    private final RecyclerView actionList;
    private final RecyclerView missionList;
    private final View emptyMissions;
    private final ContributionActionAdapter actionAdapter;
    private final ContributorMissionAdapter missionAdapter;
    private final GridLayoutManager actionLayoutManager;
    private final Observer<ContributeUiState> stateObserver = this::render;
    private final Observer<ProfileUiState> profileObserver = this::onProfileChanged;

    public ContributeSheetController(Activity activity, View root, ActionListener actionListener) {
        this.activity = activity;
        this.root = root;
        this.actionListener = actionListener;
        ViewModelProvider viewModelProvider =
                new ViewModelProvider((androidx.lifecycle.ViewModelStoreOwner) activity);
        viewModel = viewModelProvider.get(ContributeViewModel.class);
        profileViewModel = viewModelProvider.get(ProfileViewModel.class);

        content = root.findViewById(R.id.contribute_content);
        loading = root.findViewById(R.id.contribute_loading);
        error = root.findViewById(R.id.contribute_error);
        userInformation = root.findViewById(R.id.contribute_user_information);
        challenges = root.findViewById(R.id.contribute_challenges);
        contributorName = root.findViewById(R.id.contributor_name);
        contributorRank = root.findViewById(R.id.contributor_rank);
        nextGoal = root.findViewById(R.id.contributor_next_goal);
        goalProgressText = root.findViewById(R.id.contributor_goal_progress_text);
        goalProgress = root.findViewById(R.id.contributor_goal_progress);
        avatar = root.findViewById(R.id.contributor_avatar);
        emptyMissions = root.findViewById(R.id.contribute_missions_empty);

        actionAdapter = new ContributionActionAdapter(this::onActionClicked);
        actionList = root.findViewById(R.id.contribution_action_list);
        actionLayoutManager = new GridLayoutManager(activity, 2);
        actionList.setLayoutManager(actionLayoutManager);
        actionList.setAdapter(actionAdapter);
        actionList.setNestedScrollingEnabled(false);

        missionAdapter = new ContributorMissionAdapter();
        missionList = root.findViewById(R.id.contributor_mission_list);
        missionList.setLayoutManager(new LinearLayoutManager(activity));
        missionList.setAdapter(missionAdapter);
        missionList.setNestedScrollingEnabled(false);

        root.findViewById(R.id.contribute_retry).setOnClickListener(ignored -> viewModel.load());
        viewModel.getState().observe((androidx.lifecycle.LifecycleOwner) activity, stateObserver);
        profileViewModel.getState().observe((androidx.lifecycle.LifecycleOwner) activity,
                profileObserver);
    }

    public void destroy() {
        viewModel.getState().removeObserver(stateObserver);
        profileViewModel.getState().removeObserver(profileObserver);
    }

    private void onProfileChanged(ProfileUiState state) {
        viewModel.setActiveAccount(state == null ? null : state.getActiveAccount());
    }

    private void render(ContributeUiState state) {
        loading.setVisibility(state.loading ? View.VISIBLE : View.GONE);
        error.setVisibility(state.error == null ? View.GONE : View.VISIBLE);
        content.setVisibility(state.loading || state.error != null ? View.GONE : View.VISIBLE);
        if (state.loading || state.error != null) {
            return;
        }
        userInformation.setVisibility(state.showUserInformation ? View.VISIBLE : View.GONE);
        challenges.setVisibility(state.showChallenges ? View.VISIBLE : View.GONE);
        if (state.showUserInformation && state.summary != null) {
            bindSummary(state.summary);
        }
        actionAdapter.submitList(state.actions);
        missionAdapter.submitList(state.missions);
        boolean hasMissions = !state.missions.isEmpty();
        missionList.setVisibility(hasMissions ? View.VISIBLE : View.GONE);
        emptyMissions.setVisibility(hasMissions ? View.GONE : View.VISIBLE);
    }

    private void bindSummary(ContributorSummary summary) {
        String name = summary.getDisplayName();
        if (name == null || name.trim().isEmpty()) {
            name = activity.getString(R.string.contributor_unknown_name);
        }
        contributorName.setText(name);
        contributorRank.setText(activity.getString(R.string.contributor_rank,
                summary.getContributorLevel(), summary.getRankName()));
        nextGoal.setText(activity.getString(R.string.contributor_next_goal,
                summary.getNextGoalTitle()));
        int target = Math.max(0, summary.getTargetProgress());
        int current = Math.max(0, Math.min(summary.getCurrentProgress(), target));
        goalProgress.setMax(Math.max(1, target));
        goalProgress.setProgress(current);
        goalProgressText.setText(activity.getString(R.string.contributor_goal_progress,
                current, target));
        avatar.setImageResource(R.drawable.ic_nav_profile);
        avatar.setContentDescription(activity.getString(R.string.contributor_avatar_named_description,
                name));
    }

    private void onActionClicked(ContributionAction action) {
        if (action.isMoreAction()) {
            showMoreActions();
        } else {
            actionListener.onActionSelected(action);
        }
    }

    private void showMoreActions() {
        List<ContributionAction> additional = actionRepository.getAdditionalActions();
        CharSequence[] titles = new CharSequence[additional.size()];
        for (int index = 0; index < additional.size(); index++) {
            titles[index] = activity.getString(additional.get(index).getTitleResourceId());
        }
        new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.more_actions_title)
                .setItems(titles, (dialog, which) -> actionListener.onActionSelected(
                        additional.get(which)))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}