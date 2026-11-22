package com.yuccasoft.yuccascont.feature.explore.presentation;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.navigation.FragmentHeader;

public final class EventCreationFragment extends Fragment {
    public EventCreationFragment() {
        super(R.layout.fragment_event_creation);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        FragmentHeader.bindSecondary(view, R.string.event_create,
                () -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
    }
}