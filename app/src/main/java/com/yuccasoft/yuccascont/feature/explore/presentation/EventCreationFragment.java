package com.yuccasoft.yuccascont.feature.explore.presentation;

import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.yuccasoft.yuccascont.MainActivity;
import com.yuccasoft.yuccascont.R;

public final class EventCreationFragment extends Fragment {
    public EventCreationFragment() {
        super(R.layout.fragment_event_creation);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        MaterialButton back = view.findViewById(R.id.event_placeholder_back);
        back.setOnClickListener(ignored -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
    }
}