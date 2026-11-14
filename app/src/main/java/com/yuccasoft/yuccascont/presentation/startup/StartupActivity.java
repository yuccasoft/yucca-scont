package com.yuccasoft.yuccascont.presentation.startup;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AnimationUtils;
import android.widget.TextView;

import androidx.activity.ComponentActivity;
import androidx.lifecycle.ViewModelProvider;

import com.yuccasoft.yuccascont.MainActivity;
import com.yuccasoft.yuccascont.R;

public class StartupActivity extends ComponentActivity {
    private StartupViewModel viewModel;
    private TextView status;
    private View progress;
    private View retry;
    private boolean navigated;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_startup);

        status = findViewById(R.id.startup_status);
        progress = findViewById(R.id.startup_progress);
        retry = findViewById(R.id.startup_retry);
        viewModel = new ViewModelProvider(this,
                new StartupViewModelFactory(getApplicationContext())).get(StartupViewModel.class);
        viewModel.getState().observe(this, this::showState);
        retry.setOnClickListener(view -> startInitialization());
        if (savedInstanceState == null) {
            findViewById(R.id.startup_content).startAnimation(
                    AnimationUtils.loadAnimation(this, R.anim.startup_fade_in));
        }
    }

    @Override
    protected void onStart() {
        super.onStart();
        startInitialization();
    }

    private void startInitialization() {
        if (navigated) {
            return;
        }
        try {
            viewModel.startInitialization();
        } catch (RuntimeException exception) {
            showState(StartupState.ERROR);
        }
    }

    private void showState(StartupState state) {
        int message;
        switch (state) {
            case CHECKING_DEVICE:
            case CHECKING_KEY:
                message = R.string.startup_checking_device;
                break;
            case GENERATING_KEY:
                message = R.string.startup_generating_key;
                break;
            case LOADING_KEY:
                message = R.string.startup_loading_key;
                break;
            case COLLECTING_DEVICE_INFO:
                message = R.string.startup_collecting_device_info;
                break;
            case GENERATING_CSR:
                message = R.string.startup_generating_csr;
                break;
            case REQUESTING_CERTIFICATE:
                message = R.string.startup_requesting_certificate;
                break;
            case VALIDATING_CERTIFICATE:
                message = R.string.startup_validating_certificate;
                break;
            case SAVING_CERTIFICATE:
                message = R.string.startup_saving_certificate;
                break;
            case INITIALIZING_CRYPTO_SERVICE:
                message = R.string.startup_initializing_security;
                break;
            case LOADING_CONFIGURATION:
                message = R.string.startup_loading_configuration;
                break;
            case CHECKING_CONNECTION:
                message = R.string.startup_checking_connection;
                break;
            case READY:
                message = R.string.startup_ready;
                break;
            case ERROR:
                message = R.string.startup_error;
                break;
            case STARTING:
            default:
                message = R.string.startup_starting;
                break;
        }
        status.setText(message);
        boolean failed = state == StartupState.ERROR;
        progress.setVisibility(failed ? View.INVISIBLE : View.VISIBLE);
        retry.setVisibility(View.GONE);
        if ((state == StartupState.READY || failed) && !navigated) {
            navigated = true;
            startActivity(new Intent(this, MainActivity.class));
            finish();
        }
    }
}