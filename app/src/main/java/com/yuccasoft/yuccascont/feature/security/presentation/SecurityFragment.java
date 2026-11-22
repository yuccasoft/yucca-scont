package com.yuccasoft.yuccascont.feature.security.presentation;

import android.os.Bundle;
import android.text.format.DateFormat;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.button.MaterialButton;
import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.navigation.FragmentHeader;
import com.yuccasoft.yuccascont.feature.security.presentation.SecurityViewModel.Snapshot;
import com.yuccasoft.yuccascont.notification.SecurityErrorRecord;
import com.yuccasoft.yuccascont.notification.SecurityNotificationManager;
import com.yuccasoft.yuccascont.notification.SecurityErrorRepository;

import java.security.cert.X509Certificate;
import java.util.Date;
import java.util.Date;
import java.util.concurrent.TimeUnit;

public final class SecurityFragment extends Fragment {
    private static final String ARG_ERROR_ID = "error_id";
    private static final String ARG_EMBEDDED = "embedded";
    private SecurityViewModel viewModel;
    private TextView errorTitle;
    private TextView errorDescription;
    private TextView errorMeta;
    private View errorCard;
    private TextView identityDetails;
    private TextView statusDetails;
    private ProgressBar progress;
    private MaterialButton errorAction;
    private String errorId;

    public SecurityFragment() {
        super(R.layout.fragment_security);
    }

    public static SecurityFragment forError(String errorId) {
        SecurityFragment fragment = new SecurityFragment();
        Bundle arguments = new Bundle();
        arguments.putString(ARG_ERROR_ID, errorId);
        fragment.setArguments(arguments);
        return fragment;
    }

    public static SecurityFragment embedded() {
        SecurityFragment fragment = new SecurityFragment();
        Bundle arguments = new Bundle();
        arguments.putBoolean(ARG_EMBEDDED, true);
        fragment.setArguments(arguments);
        return fragment;
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        errorId = getArguments() == null ? null : getArguments().getString(ARG_ERROR_ID);
        boolean embedded = getArguments() != null
                && getArguments().getBoolean(ARG_EMBEDDED, false);
        if (embedded) {
            FragmentHeader.bindRoot(view, R.string.security_screen_title);
        } else {
            FragmentHeader.bindSecondary(view, R.string.security_screen_title,
                    () -> requireActivity().getOnBackPressedDispatcher().onBackPressed());
        }
        errorCard = view.findViewById(R.id.security_error_card);
        errorTitle = view.findViewById(R.id.security_error_title);
        errorDescription = view.findViewById(R.id.security_error_description);
        errorMeta = view.findViewById(R.id.security_error_meta);
        errorAction = view.findViewById(R.id.security_error_action);
        identityDetails = view.findViewById(R.id.security_identity_details);
        statusDetails = view.findViewById(R.id.security_status_details);
        progress = view.findViewById(R.id.security_progress);
        viewModel = new ViewModelProvider(this,
                new SecurityViewModelFactory(requireContext())).get(SecurityViewModel.class);
        viewModel.getSnapshot().observe(getViewLifecycleOwner(), this::render);
        view.findViewById(R.id.security_refresh).setOnClickListener(ignored -> viewModel.refresh());
        view.findViewById(R.id.security_validate_certificate).setOnClickListener(
                ignored -> viewModel.retryInitialization());
        errorAction.setOnClickListener(ignored -> viewModel.retryInitialization());
        viewModel.refresh();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.refresh();
        }
    }

    private void render(Snapshot snapshot) {
        progress.setVisibility(snapshot.working ? View.VISIBLE : View.GONE);
        String keyStatus = snapshot.keyAvailable
                ? getString(R.string.security_status_ready)
                : getString(R.string.security_status_unavailable);
        String certificateStatus = snapshot.certificate == null
                ? getString(R.string.security_certificate_missing)
                : isCertificateCurrent(snapshot.certificate)
            ? getString(snapshot.certificateValidated
            ? R.string.security_status_ready : R.string.security_certificate_unvalidated)
                : getString(R.string.security_certificate_expired);
        int keyAliasLabel = snapshot.keyAlias.isEmpty()
                ? R.string.security_value_unavailable : R.string.security_key_alias;
        String keyCreated = snapshot.keyCreatedAt == 0
            ? getString(R.string.security_value_unavailable)
            : DateFormat.getDateFormat(requireContext()).format(new Date(snapshot.keyCreatedAt));
        String hardwareBacked = !snapshot.keySecurityInfoAvailable
            ? getString(R.string.security_value_unavailable)
            : getString(snapshot.hardwareBacked ? R.string.security_key_hardware_backed
            : R.string.security_key_software_backed);
        identityDetails.setText(getString(R.string.security_identity_format,
                valueOrUnavailable(snapshot.installationId), keyStatus,
                valueOrUnavailable(snapshot.fingerprint),
                valueOrUnavailable(snapshot.keyAlgorithm), snapshot.keySizeBits,
                snapshot.keyAlias.isEmpty() ? getString(keyAliasLabel)
                        : getString(keyAliasLabel, snapshot.keyAlias),
                keyCreated, hardwareBacked, certificateStatus,
                certificateDetails(snapshot.certificate, snapshot.chainLength)));
        statusDetails.setText(getString(R.string.security_status_format,
                stateLabel(snapshot), keyStatus, certificateStatus,
            snapshot.securityReady ? getString(R.string.security_status_ready)
                : getString(R.string.security_status_unavailable),
            snapshot.securityReady ? getString(R.string.security_status_ready)
                : getString(R.string.security_status_unavailable)));

        SecurityErrorRecord record = findError(snapshot);
        if (record == null) {
            errorCard.setVisibility(View.GONE);
        } else {
            errorCard.setVisibility(View.VISIBLE);
            errorTitle.setText(record.getTitle());
            errorDescription.setText(record.getDescription());
            String occurred = DateFormat.getDateFormat(requireContext())
                    .format(new Date(record.getOccurredAt())) + " "
                    + DateFormat.getTimeFormat(requireContext())
                    .format(new Date(record.getOccurredAt()));
            errorMeta.setText(getString(R.string.security_error_meta_format,
                    record.getCategory(), record.getErrorCode().name(), occurred,
                    record.getRecommendedAction()));
            errorAction.setText(record.getRecommendedAction());
            errorAction.setEnabled(!snapshot.working
                    && record.getErrorCode() != com.yuccasoft.yuccascont.security.exception
                    .SecurityException.Code.KEY_INVALIDATED);
        }
    }

    private SecurityErrorRecord findError(Snapshot snapshot) {
        SecurityErrorRepository repository = new SecurityErrorRepository(requireContext());
        SecurityErrorRecord selected = errorId == null ? null : repository.getById(errorId);
        if (selected != null) {
            return selected;
        }
        return snapshot.errorRecords.isEmpty() ? null : snapshot.errorRecords.get(0);
    }

    private String stateLabel(Snapshot snapshot) {
        if (snapshot.securityReady) {
            return getString(R.string.security_status_ready);
        }
        if (snapshot.initializationState == com.yuccasoft.yuccascont.security.initialization
                .SecurityInitializationState.ERROR) {
            return getString(R.string.security_status_error);
        }
        if (snapshot.initializationState == com.yuccasoft.yuccascont.security.initialization
                .SecurityInitializationState.NOT_STARTED) {
            return getString(R.string.security_status_unavailable);
        }
        return getString(R.string.security_status_initializing);
    }

    private String certificateDetails(X509Certificate certificate, int chainLength) {
        if (certificate == null) {
            return getString(R.string.security_certificate_missing);
        }
        long remainingDays = TimeUnit.MILLISECONDS.toDays(
                certificate.getNotAfter().getTime() - System.currentTimeMillis());
        return getString(R.string.security_certificate_details_format,
                certificate.getSerialNumber().toString(16), certificate.getSubjectX500Principal(),
                certificate.getIssuerX500Principal(),
                DateFormat.getDateFormat(requireContext()).format(certificate.getNotBefore()),
                DateFormat.getDateFormat(requireContext()).format(certificate.getNotAfter()),
                Math.max(0, remainingDays), chainLength);
    }

    private boolean isCertificateCurrent(X509Certificate certificate) {
        try {
            certificate.checkValidity();
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    private String valueOrUnavailable(String value) {
        return value == null || value.isEmpty()
                ? getString(R.string.security_value_unavailable) : value;
    }
}