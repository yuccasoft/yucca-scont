package com.yuccasoft.yuccascont.feature.profile.presentation;

import android.app.Activity;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.Observer;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.yuccasoft.yuccascont.MainActivity;
import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;

public final class ProfileSheetController {
    private final Activity activity;
    private final ProfileViewModel viewModel;
    private final View loading;
    private final View empty;
    private final View error;
    private final View content;
    private final TextView errorMessage;
    private final TextView currentName;
    private final TextView currentLevel;
    private final ImageView currentAvatar;
    private final View currentAccountCard;
    private final ProfileAccountAdapter adapter;
    private final Observer<ProfileUiState> stateObserver = this::render;

    public ProfileSheetController(Activity activity, View root) {
        this.activity = activity;
        viewModel = new ViewModelProvider((ViewModelStoreOwner) activity)
                .get(ProfileViewModel.class);
        loading = root.findViewById(R.id.profile_loading);
        empty = root.findViewById(R.id.profile_empty);
        error = root.findViewById(R.id.profile_error);
        content = root.findViewById(R.id.profile_content);
        errorMessage = root.findViewById(R.id.profile_error_message);
        currentName = root.findViewById(R.id.profile_current_name);
        currentLevel = root.findViewById(R.id.profile_current_level);
        currentAvatar = root.findViewById(R.id.profile_current_avatar);
        currentAccountCard = root.findViewById(R.id.profile_current_account_card);
        adapter = new ProfileAccountAdapter(viewModel::switchAccount,
                account -> ((MainActivity) activity).openAccountDetails(account));
        RecyclerView accounts = root.findViewById(R.id.profile_accounts);
        accounts.setLayoutManager(new LinearLayoutManager(activity));
        accounts.setAdapter(adapter);
        View.OnClickListener addAccount =
                ignored -> ((MainActivity) activity).openAddAccount();
        root.findViewById(R.id.profile_add_account).setOnClickListener(addAccount);
        root.findViewById(R.id.profile_empty_add).setOnClickListener(addAccount);
        MaterialButton retry = root.findViewById(R.id.profile_retry);
        retry.setOnClickListener(ignored -> viewModel.load());
        viewModel.getState().observe((LifecycleOwner) activity, stateObserver);
    }

    public void destroy() {
        viewModel.getState().removeObserver(stateObserver);
    }

    private void render(ProfileUiState state) {
        boolean isLoading = state.getStatus() == ProfileUiState.Status.LOADING;
        loading.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        empty.setVisibility(state.getStatus() == ProfileUiState.Status.EMPTY
                ? View.VISIBLE : View.GONE);
        error.setVisibility(state.getStatus() == ProfileUiState.Status.ERROR
                ? View.VISIBLE : View.GONE);
        content.setVisibility(isLoading || state.getStatus() == ProfileUiState.Status.CONTENT
                || state.getStatus() == ProfileUiState.Status.ERROR ? View.VISIBLE : View.GONE);
        errorMessage.setText(state.getErrorMessage());
        Account active = state.getActiveAccount();
        if (active == null) {
            currentName.setText(R.string.profile_no_active_account);
            currentLevel.setText("");
            currentAvatar.setContentDescription(activity.getString(
                    R.string.profile_current_avatar_description));
            currentAccountCard.setEnabled(false);
        } else {
            currentName.setText(active.getName());
            currentLevel.setText(activity.getString(R.string.profile_account_level_xp,
                    active.getLevel(), active.getLevelName(), active.getXp()));
            currentAvatar.setContentDescription(activity.getString(
                    R.string.profile_account_avatar, active.getName()));
            currentAccountCard.setEnabled(!isLoading);
            currentAccountCard.setOnClickListener(
                    ignored -> ((MainActivity) activity).openAccountDetails(active));
        }
        adapter.submit(state.getAccounts(), active == null ? null : active.getId(),
                state.getSwitchingAccountId());
    }
}
