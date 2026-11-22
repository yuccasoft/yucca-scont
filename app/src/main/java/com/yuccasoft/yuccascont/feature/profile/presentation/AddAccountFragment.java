package com.yuccasoft.yuccascont.feature.profile.presentation;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.yuccasoft.yuccascont.MainActivity;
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
        RecyclerView methods = view.findViewById(R.id.account_creation_methods);
        methods.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        methods.setAdapter(new AccountCreationMethodAdapter(method ->
                ((MainActivity) requireActivity()).openAccountCreationMethod(method)));
    }
}
