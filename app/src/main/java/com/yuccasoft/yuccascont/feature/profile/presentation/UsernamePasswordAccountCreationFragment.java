package com.yuccasoft.yuccascont.feature.profile.presentation;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.navigation.FragmentHeader;

public final class UsernamePasswordAccountCreationFragment extends Fragment {
    public UsernamePasswordAccountCreationFragment() {
        super(R.layout.fragment_account_creation_unavailable);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        FragmentHeader.bindSecondary(view,
                R.string.profile_account_creation_username_password,
                () -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
    }
}
