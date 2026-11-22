package com.yuccasoft.yuccascont.feature.profile.presentation;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.yuccasoft.yuccascont.MainActivity;
import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.navigation.FragmentHeader;

public final class AnonymousAccountCreationFragment extends Fragment {
    private ProfileViewModel viewModel;
    private TextInputEditText nameInput;
    private TextInputEditText descriptionInput;
    private boolean rendering;

    public AnonymousAccountCreationFragment() {
        super(R.layout.fragment_account_creation_anonymous);
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        FragmentHeader.bindSecondary(view, R.string.profile_account_creation_anonymous_title,
                () -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
        viewModel = new ViewModelProvider(requireActivity()).get(ProfileViewModel.class);
        nameInput = view.findViewById(R.id.account_creation_name);
        descriptionInput = view.findViewById(R.id.account_creation_description);
        TextInputLayout nameLayout = view.findViewById(R.id.account_creation_name_layout);
        TextView error = view.findViewById(R.id.account_creation_error);
        ProgressBar progress = view.findViewById(R.id.account_creation_progress);
        MaterialButton submit = view.findViewById(R.id.account_creation_submit);
        TextWatcher watcher = new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence value, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence value, int start, int before, int count) { }
            @Override
            public void afterTextChanged(Editable editable) {
                saveForm();
            }
        };
        nameInput.addTextChangedListener(watcher);
        descriptionInput.addTextChangedListener(watcher);
        submit.setOnClickListener(ignored -> viewModel.createAnonymousAccount());
        viewModel.getCreationState().observe(getViewLifecycleOwner(), state -> {
            rendering = true;
            setText(nameInput, state.getName());
            setText(descriptionInput, state.getDescription());
            rendering = false;
            boolean submitting = state.getStatus() == AccountCreationUiState.Status.SUBMITTING;
            submit.setEnabled(!submitting);
            nameInput.setEnabled(!submitting);
            descriptionInput.setEnabled(!submitting);
            progress.setVisibility(submitting ? View.VISIBLE : View.GONE);
            boolean hasError = state.getStatus() == AccountCreationUiState.Status.ERROR;
            error.setText(state.getErrorMessage());
            error.setVisibility(hasError ? View.VISIBLE : View.GONE);
            nameLayout.setError(hasError && state.getName().trim().isEmpty()
                    ? getString(R.string.profile_account_creation_name_required) : null);
            if (state.getStatus() == AccountCreationUiState.Status.SUCCESS) {
                ((MainActivity) requireActivity()).showAccountCreationSuccess();
            }
        });
    }

    @Override
    public void onDestroyView() {
        nameInput = null;
        descriptionInput = null;
        super.onDestroyView();
    }

    private void saveForm() {
        if (!rendering && nameInput != null && descriptionInput != null) {
            viewModel.updateAnonymousForm(nameInput.getText().toString(),
                    descriptionInput.getText().toString());
        }
    }

    private static void setText(TextInputEditText input, String value) {
        String current = input.getText() == null ? "" : input.getText().toString();
        if (!current.equals(value)) {
            input.setText(value);
        }
    }
}
