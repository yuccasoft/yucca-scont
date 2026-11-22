package com.yuccasoft.yuccascont.feature.profile.presentation;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.navigation.FragmentHeader;
import com.yuccasoft.yuccascont.feature.profile.data.SharedPreferencesProfileRepository;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.feature.security.presentation.SecurityFragment;

public final class AccountDetailsFragment extends Fragment {
    private static final String ARG_ACCOUNT_ID = "account_id";

    public AccountDetailsFragment() {
        super(R.layout.fragment_account_details);
    }

    public static AccountDetailsFragment forAccount(String accountId) {
        AccountDetailsFragment fragment = new AccountDetailsFragment();
        Bundle arguments = new Bundle();
        arguments.putString(ARG_ACCOUNT_ID, accountId);
        fragment.setArguments(arguments);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        FragmentHeader.bindSecondary(view, R.string.profile_account_details,
                () -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
        String accountId = getArguments() == null ? null
                : getArguments().getString(ARG_ACCOUNT_ID);
        Account account = accountId == null ? null
                : new SharedPreferencesProfileRepository(requireContext()).getAccount(accountId);
        View fields = view.findViewById(R.id.account_details_fields);
        View missing = view.findViewById(R.id.account_details_missing);
        if (account == null) {
            fields.setVisibility(View.GONE);
            missing.setVisibility(View.VISIBLE);
        } else {
            fields.setVisibility(View.VISIBLE);
            missing.setVisibility(View.GONE);
            setText(view, R.id.account_details_name, account.getName());
            setText(view, R.id.account_details_description,
                    account.getDescription().isEmpty()
                            ? getString(R.string.profile_avatar_not_set)
                            : account.getDescription());
            setText(view, R.id.account_details_id, account.getId());
            setText(view, R.id.account_details_xp, String.valueOf(account.getXp()));
            setText(view, R.id.account_details_level, String.valueOf(account.getLevel()));
            setText(view, R.id.account_details_level_name, account.getLevelName());
            setText(view, R.id.account_details_avatar,
                    account.getAvatar().isEmpty()
                            ? getString(R.string.profile_avatar_not_set) : account.getAvatar());
        }
        if (savedInstanceState == null) {
            getChildFragmentManager().beginTransaction()
                    .replace(R.id.account_security_host,
                            SecurityFragment.embedded(), "account_security")
                    .commit();
        }
    }

    private static void setText(View root, int viewId, String value) {
        ((TextView) root.findViewById(viewId)).setText(value);
    }
}
