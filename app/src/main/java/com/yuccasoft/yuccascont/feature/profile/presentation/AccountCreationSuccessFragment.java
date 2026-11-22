package com.yuccasoft.yuccascont.feature.profile.presentation;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.yuccasoft.yuccascont.MainActivity;
import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.navigation.FragmentHeader;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;

public final class AccountCreationSuccessFragment extends Fragment {
    public AccountCreationSuccessFragment() {
        super(R.layout.fragment_account_creation_success);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        FragmentHeader.bindSecondary(view, R.string.profile_account_creation_success_title,
                () -> ((MainActivity) requireActivity()).closeAddAccount());
        ProfileViewModel viewModel = new ViewModelProvider(requireActivity())
                .get(ProfileViewModel.class);
        AccountCreationUiState state = viewModel.getCreationState().getValue();
        Account account = state == null ? null : state.getAccount();
        if (account != null) {
            ((TextView) view.findViewById(R.id.account_creation_success_name))
                    .setText(account.getName());
            ((TextView) view.findViewById(R.id.account_creation_success_level))
                    .setText(getString(R.string.profile_account_creation_success_level,
                            account.getLevel()));
        }
        view.findViewById(R.id.account_creation_return_profile)
                .setOnClickListener(ignored ->
                        ((MainActivity) requireActivity()).closeAddAccount());
    }
}
