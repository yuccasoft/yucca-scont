package com.yuccasoft.yuccascont.feature.profile.presentation;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.navigation.FragmentHeader;

public final class AddAccountFragment extends Fragment {
    public AddAccountFragment() {
        super(R.layout.fragment_add_account);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        FragmentHeader.bindSecondary(view, R.string.profile_add_account_title,
                () -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
    }
}
