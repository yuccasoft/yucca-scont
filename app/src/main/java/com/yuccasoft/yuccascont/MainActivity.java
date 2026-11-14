package com.yuccasoft.yuccascont;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.yuccasoft.yuccascont.feature.explore.presentation.EventCreationFragment;
import com.yuccasoft.yuccascont.feature.explore.presentation.ExploreFragment;
import com.yuccasoft.yuccascont.feature.security.presentation.SecurityFragment;
import com.yuccasoft.yuccascont.notification.SecurityErrorRecord;
import com.yuccasoft.yuccascont.notification.SecurityErrorRepository;
import com.yuccasoft.yuccascont.notification.SecurityNotificationManager;

import java.util.List;

public class MainActivity extends FragmentActivity {
    public static final String EXTRA_DESTINATION = "destination";
    public static final String DESTINATION_SECURITY = "security";
    private static final String EXTRA_ERROR_ID = SecurityNotificationManager.EXTRA_ERROR_ID;
    private static final String PERMISSION_PREFS = "notification_permission";
    private static final String REQUESTED_BEFORE = "requested_before";

    private BottomNavigationView navigation;
    private View warningCard;
    private TextView warningText;
    private View notificationSettingsAction;
    private ActivityResultLauncher<String> notificationPermissionLauncher;
    private String currentDestination = "";
    private boolean showingEventCreation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        navigation = findViewById(R.id.main_navigation);
        warningCard = findViewById(R.id.security_warning);
        warningText = findViewById(R.id.security_warning_text);
        notificationSettingsAction = findViewById(R.id.notification_settings_action);
        getSupportFragmentManager().addOnBackStackChangedListener(this::updateDestinationFromBackStack);
        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> {
                    if (granted) {
                        new SecurityNotificationManager(this).showUnresolved();
                    }
                    updateWarning();
                });
        navigation.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_security) {
                navigateToSecurity(null);
            } else {
                navigateToExplore();
            }
            return true;
        });
        findViewById(R.id.security_warning_action).setOnClickListener(ignored ->
                navigateToSecurity(null));
        notificationSettingsAction.setOnClickListener(ignored -> openNotificationSettings());
        if (savedInstanceState == null) {
            String errorId = getIntent().getStringExtra(EXTRA_ERROR_ID);
            if (DESTINATION_SECURITY.equals(getIntent().getStringExtra(EXTRA_DESTINATION))
                    || errorId != null) {
                navigateToSecurity(errorId);
            } else {
                navigateToExplore();
            }
        } else {
            Fragment current = getSupportFragmentManager().findFragmentById(R.id.main_fragment_host);
            currentDestination = current instanceof SecurityFragment ? DESTINATION_SECURITY : "explore";
            navigation.getMenu().findItem(current instanceof SecurityFragment
                    ? R.id.nav_security : R.id.nav_explore).setChecked(true);
        }
        requestNotificationPermissionOnce();
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateWarning();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String errorId = intent.getStringExtra(EXTRA_ERROR_ID);
        if (errorId != null || DESTINATION_SECURITY.equals(intent.getStringExtra(EXTRA_DESTINATION))) {
            navigateToSecurity(errorId);
        }
    }

    public void openEventCreation() {
        showingEventCreation = true;
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.main_fragment_host, new EventCreationFragment(), "event_creation")
                .addToBackStack("event_creation")
                .commit();
    }

    private void navigateToExplore() {
        if ("explore".equals(currentDestination) && !showingEventCreation) {
            return;
        }
        clearBackStack();
        currentDestination = "explore";
        showingEventCreation = false;
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.main_fragment_host, new ExploreFragment(), "explore")
                .commit();
    }

    private void navigateToSecurity(String errorId) {
        androidx.fragment.app.FragmentManager fragmentManager = getSupportFragmentManager();
        if (fragmentManager.findFragmentById(R.id.main_fragment_host) == null) {
            fragmentManager.beginTransaction()
                    .replace(R.id.main_fragment_host, new ExploreFragment(), "explore")
                    .commitNow();
            currentDestination = "explore";
        }
        clearBackStack();
        showingEventCreation = false;
        navigation.getMenu().findItem(R.id.nav_security).setChecked(true);
        fragmentManager.beginTransaction()
                .replace(R.id.main_fragment_host, SecurityFragment.forError(errorId), "security")
                .addToBackStack("security")
                .commit();
    }

    private void updateDestinationFromBackStack() {
        Fragment current = getSupportFragmentManager().findFragmentById(R.id.main_fragment_host);
        if (current instanceof SecurityFragment) {
            currentDestination = DESTINATION_SECURITY;
            showingEventCreation = false;
            navigation.getMenu().findItem(R.id.nav_security).setChecked(true);
        } else {
            currentDestination = "explore";
            showingEventCreation = current instanceof EventCreationFragment;
            navigation.getMenu().findItem(R.id.nav_explore).setChecked(true);
        }
    }

    private void clearBackStack() {
        getSupportFragmentManager().popBackStackImmediate(null,
                androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE);
    }

    private void updateWarning() {
        if (warningCard == null) {
            return;
        }
        SecurityErrorRepository repository = new SecurityErrorRepository(this);
        List<SecurityErrorRecord> unresolved = repository.getUnresolved();
        boolean notificationsAllowed = new SecurityNotificationManager(this).canPostNotifications();
        boolean permissionBlocked = !notificationsAllowed;
        if (unresolved.isEmpty() && !permissionBlocked) {
            warningCard.setVisibility(View.GONE);
            return;
        }
        warningCard.setVisibility(View.VISIBLE);
        warningText.setText(!unresolved.isEmpty() && notificationsAllowed ? R.string.security_warning
                : R.string.security_notification_permission_warning);
        notificationSettingsAction.setVisibility(notificationsAllowed ? View.GONE : View.VISIBLE);
    }

    private void requestNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < 33
                || ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }
        SharedPreferences preferences = getSharedPreferences(PERMISSION_PREFS, MODE_PRIVATE);
        if (preferences.getBoolean(REQUESTED_BEFORE, false)) {
            return;
        }
        preferences.edit().putBoolean(REQUESTED_BEFORE, true).apply();
        warningText.post(() -> notificationPermissionLauncher.launch(
                Manifest.permission.POST_NOTIFICATIONS));
    }

    private void openNotificationSettings() {
        Intent settings;
        if (Build.VERSION.SDK_INT >= 26) {
            settings = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        } else {
            settings = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", getPackageName(), null));
        }
        startActivity(settings);
    }
}
