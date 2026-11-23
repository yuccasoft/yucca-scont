package com.yuccasoft.yuccascont;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.RenderEffect;
import android.graphics.Shader;
import android.location.Location;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.yuccasoft.yuccascont.animation.AndroidAnimationRepositoryFactory;
import com.yuccasoft.yuccascont.animation.AnimationAssetRepository;
import com.yuccasoft.yuccascont.feature.explore.presentation.map.ExploreMapController;
import com.yuccasoft.yuccascont.feature.explore.presentation.map.MapConfiguration;
import com.yuccasoft.yuccascont.feature.explore.presentation.map.MapLocationController;
import com.yuccasoft.yuccascont.feature.profile.presentation.AccountCreationMethod;
import com.yuccasoft.yuccascont.feature.profile.presentation.AccountCreationSuccessFragment;
import com.yuccasoft.yuccascont.feature.profile.presentation.AccountCreationUiState;
import com.yuccasoft.yuccascont.feature.profile.presentation.AccountDetailsFragment;
import com.yuccasoft.yuccascont.feature.profile.presentation.AddAccountFragment;
import com.yuccasoft.yuccascont.feature.profile.presentation.AnonymousAccountCreationFragment;
import com.yuccasoft.yuccascont.feature.profile.presentation.ImportAccountCreationFragment;
import com.yuccasoft.yuccascont.feature.profile.presentation.ProfileUiState;
import com.yuccasoft.yuccascont.feature.profile.presentation.UsernamePasswordAccountCreationFragment;
import com.yuccasoft.yuccascont.feature.profile.presentation.ProfileViewModel;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.feature.profile.domain.FeatureAccessPolicy;
import com.yuccasoft.yuccascont.feature.profile.domain.FeatureAccessPolicy.Feature;
import com.yuccasoft.yuccascont.feature.contribute.action.ContributionAction;
import com.yuccasoft.yuccascont.feature.contribute.event.composition.EventCompositionFragment;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventSubmissionResult;
import com.yuccasoft.yuccascont.feature.contribute.event.success.EventSubmissionSuccessFragment;
import com.yuccasoft.yuccascont.feature.security.presentation.SecurityFragment;
import com.yuccasoft.yuccascont.main.MainBottomSheetController;
import com.yuccasoft.yuccascont.main.MainNavigationController;
import com.yuccasoft.yuccascont.main.MainSection;
import com.yuccasoft.yuccascont.notification.SecurityErrorRecord;
import com.yuccasoft.yuccascont.notification.SecurityErrorRepository;
import com.yuccasoft.yuccascont.notification.SecurityNotificationManager;
import com.yuccasoft.yuccascont.presentation.queue.PresentationViewModel;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationRequest;
import com.yuccasoft.yuccascont.ui.animation.LottieAnimationRenderer;
import com.yuccasoft.yuccascont.ui.animation.PresentationAnimationRegistry;
import com.yuccasoft.yuccascont.ui.overlay.MainPresentationOverlayHost;

import org.maplibre.android.maps.MapView;

import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends FragmentActivity {
    public static final String EXTRA_DESTINATION = "destination";
    public static final String DESTINATION_SECURITY = "security";
    private static final String EXTRA_ERROR_ID = SecurityNotificationManager.EXTRA_ERROR_ID;
    private static final String PERMISSION_PREFS = "notification_permission";
    private static final String REQUESTED_BEFORE = "requested_before";
    private static final String LOCATION_PREFS = "location_permission";
    private static final String LOCATION_REQUESTED_BEFORE = "requested_before";
    private static final String STATE_SECURITY_VISIBLE = "security_visible";
    private static final String STATE_EVENT_WORKFLOW_VISIBLE = "event_workflow_visible";

    private BottomNavigationView navigation;
    private View warningCard;
    private TextView warningText;
    private View notificationSettingsAction;
    private View mapLoading;
    private View mapError;
    private View securitySection;
    private View mainBottomSheet;
    private View bottomSheetHeader;
    private View mapControls;
    private FrameLayout sectionContent;
    private FrameLayout mapContainer;
    private FrameLayout sectionContentHost;
    private FrameLayout eventWorkflowHost;
    private View presentationOverlay;
    private MainPresentationOverlayHost presentationOverlayHost;
    private PresentationAnimationRegistry presentationAnimationRegistry;
    private AnimationAssetRepository animationAssetRepository;
    private PresentationViewModel presentationViewModel;
    private TextView mapAttribution;
    private MapView mapView;
    private ExploreMapController mapController;
    private MapLocationController locationController;
    private MainBottomSheetController bottomSheetController;
    private MainNavigationController navigationController;
    private ActivityResultLauncher<String> notificationPermissionLauncher;
    private ActivityResultLauncher<String[]> locationPermissionLauncher;
    private Account activeAccount;
    private boolean securityVisible;
    private boolean eventWorkflowVisible;
    private boolean accountLoading;
    private boolean foreground;
    private boolean presentationOverlayAttached;
    private final List<View> presentationBlurredViews = new ArrayList<>();
    private int bottomSheetState = BottomSheetBehavior.STATE_COLLAPSED;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        navigation = findViewById(R.id.main_navigation);
        warningCard = findViewById(R.id.security_warning);
        warningText = findViewById(R.id.security_warning_text);
        notificationSettingsAction = findViewById(R.id.notification_settings_action);
        mapContainer = findViewById(R.id.map_container);
        mapLoading = findViewById(R.id.map_loading);
        mapError = findViewById(R.id.map_error);
        mapAttribution = findViewById(R.id.map_attribution);
        sectionContentHost = findViewById(R.id.section_content_host);
        sectionContent = findViewById(R.id.section_content);
        securitySection = findViewById(R.id.security_fragment_host);
        mainBottomSheet = findViewById(R.id.main_bottom_sheet);
        bottomSheetHeader = findViewById(R.id.bottom_sheet_header);
        mapControls = findViewById(R.id.map_controls);
        eventWorkflowHost = findViewById(R.id.event_workflow_host);
        presentationOverlay = findViewById(R.id.presentation_overlay);
        animationAssetRepository = AndroidAnimationRepositoryFactory.create(this);
        presentationAnimationRegistry = new PresentationAnimationRegistry(
                animationAssetRepository,
                new LottieAnimationRenderer());
        presentationOverlayHost = new MainPresentationOverlayHost(
                presentationOverlay,
                presentationAnimationRegistry,
                new MainPresentationOverlayHost.Callbacks() {
                    @Override
                    public void onDisplayed(String id) {
                        presentationViewModel.presentationDisplayed(id);
                    }

                    @Override
                    public void onAcknowledged(String id) {
                        presentationViewModel.acknowledge(id);
                    }

                    @Override
                    public void onCompleted(String id) {
                        presentationViewModel.completeWithoutAcknowledgement(id);
                    }

                    @Override
                    public void onCancelled(String id) {
                        presentationViewModel.cancel(id);
                    }

                    @Override
                    public void onFailed(String id) {
                        presentationViewModel.fail(id);
                    }

                    @Override
                    public void onVisibilityChanged(boolean visible) {
                        setPresentationBlurEnabled(visible);
                    }
                });
        presentationViewModel = new ViewModelProvider(this).get(PresentationViewModel.class);
        presentationViewModel.getCurrentPresentation().observe(this, item -> {
            keepPresentationAboveApp();
            if (item == null) {
                presentationOverlayHost.clear();
            } else {
                presentationOverlayHost.present(item);
                presentationOverlay.post(() -> keepPresentationAboveApp());
            }
        });
        presentationOverlay.addOnAttachStateChangeListener(
                new View.OnAttachStateChangeListener() {
                    @Override
                    public void onViewAttachedToWindow(View view) {
                        presentationOverlayAttached = true;
                        updatePresentationContext();
                    }

                    @Override
                    public void onViewDetachedFromWindow(View view) {
                        presentationOverlayAttached = false;
                        updatePresentationContext();
                    }
                });

        bottomSheetController = new MainBottomSheetController(this,
                findViewById(R.id.main_bottom_sheet), sectionContent,
                this::onContributionActionSelected, savedInstanceState);
        navigationController = new MainNavigationController(navigation, this::onSectionSelected);
        presentationViewModel.getBadges().observe(this, navigationController::setBadges);
        navigation.setSelectedItemId(bottomSheetController.getSelectedSection()
                .getNavigationItemId());
        ProfileViewModel profileViewModel = new ViewModelProvider(this).get(ProfileViewModel.class);
        profileViewModel.getState().observe(this, this::applyFeatureAccess);
        navigation.setElevation(dp(20));
        navigation.addOnLayoutChangeListener((view, left, top, right, bottom,
                oldLeft, oldTop, oldRight, oldBottom) -> keepNavigationAboveSheet());
        bottomSheetController.getBehavior().addBottomSheetCallback(
                new BottomSheetBehavior.BottomSheetCallback() {
                    @Override
                    public void onStateChanged(View sheet, int newState) {
                        bottomSheetState = newState;
                        keepNavigationAboveSheet();
                        updatePresentationContext();
                    }

                    @Override
                    public void onSlide(View sheet, float slideOffset) {
                        keepNavigationAboveSheet();
                    }
                });
        navigation.post(this::keepNavigationAboveSheet);

        locationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), results -> {
                    boolean granted = Boolean.TRUE.equals(results.get(Manifest.permission.ACCESS_FINE_LOCATION))
                            || Boolean.TRUE.equals(results.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                    if (granted) {
                        startLocationUpdates();
                    } else {
                        showLocationDenied(shouldShowLocationRationale());
                    }
                });
        notificationPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(), granted -> {
                    if (granted) {
                        new SecurityNotificationManager(this).showUnresolved();
                    }
                    updateWarning();
                });

        initializeMap(savedInstanceState);
        locationController = new MapLocationController(this, this::onLocationChanged);
        findViewById(R.id.current_location_button).setOnClickListener(ignored -> requestLocation());
        findViewById(R.id.map_retry_button).setOnClickListener(ignored -> retryMap());
        mapAttribution.setText(mapController == null ? getString(R.string.map_attribution)
                : mapController.getAttribution());
        mapAttribution.setOnClickListener(ignored -> startActivity(new Intent(Intent.ACTION_VIEW,
                Uri.parse(mapController == null ? "https://www.openstreetmap.org/copyright"
                        : mapController.getAttributionUrl()))));
        findViewById(R.id.security_warning_action).setOnClickListener(ignored -> openSecurity(null));
        notificationSettingsAction.setOnClickListener(ignored -> openNotificationSettings());

        securityVisible = savedInstanceState != null
                && savedInstanceState.getBoolean(STATE_SECURITY_VISIBLE, false);
        eventWorkflowVisible = savedInstanceState != null
                && savedInstanceState.getBoolean(STATE_EVENT_WORKFLOW_VISIBLE, false);
        setEventWorkflowVisibility(eventWorkflowVisible && !securityVisible);
        if (securityVisible) {
            sectionContent.setVisibility(View.GONE);
            securitySection.setVisibility(View.VISIBLE);
            bottomSheetHeader.setVisibility(View.GONE);
            bottomSheetController.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        } else {
            securitySection.setVisibility(View.GONE);
        }
        if (savedInstanceState == null) {
            String errorId = getIntent().getStringExtra(EXTRA_ERROR_ID);
            if (DESTINATION_SECURITY.equals(getIntent().getStringExtra(EXTRA_DESTINATION))
                    || errorId != null) {
                openSecurity(errorId);
            } else {
                bottomSheetController.showSection(MainSection.CONTRIBUTE, false);
                navigationController.selectSection(MainSection.CONTRIBUTE);
                bottomSheetController.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        }
        installBackBehavior();
        requestNotificationPermissionOnce();
        enqueueEntryAnimation(savedInstanceState);
        updatePresentationContext();
    }

    @Override
    protected void onResume() {
        super.onResume();
        foreground = true;
        updatePresentationContext();
        if (mapController != null) {
            mapController.onResume();
        }
        updateWarning();
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (mapController != null) {
            mapController.onStart();
        }
        if (locationController != null && locationController.hasLocationPermission()) {
            startLocationUpdates();
        }
    }

    @Override
    protected void onPause() {
        foreground = false;
        updatePresentationContext();
        presentationViewModel.dismissVisual();
        if (mapController != null) {
            mapController.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onStop() {
        if (locationController != null) {
            locationController.stop();
        }
        if (mapController != null) {
            mapController.onStop();
        }
        super.onStop();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        if (mapController != null) {
            mapController.onLowMemory();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        if (mapController != null) {
            mapController.onSaveInstanceState(outState);
        }
        if (bottomSheetController != null) {
            bottomSheetController.saveState(outState);
        }
        outState.putBoolean(STATE_SECURITY_VISIBLE, securityVisible);
        outState.putBoolean(STATE_EVENT_WORKFLOW_VISIBLE, eventWorkflowVisible);
        super.onSaveInstanceState(outState);
    }

    @Override
    protected void onDestroy() {
        setPresentationBlurEnabled(false);
        if (locationController != null) {
            locationController.stop();
        }
        if (mapController != null) {
            mapController.onDestroy();
            mapController = null;
        }
        if (presentationAnimationRegistry != null) {
            presentationAnimationRegistry.shutdown();
            presentationAnimationRegistry = null;
        }
        if (animationAssetRepository != null) {
            animationAssetRepository.shutdown();
            animationAssetRepository = null;
        }
        mapView = null;
        super.onDestroy();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        String errorId = intent.getStringExtra(EXTRA_ERROR_ID);
        if (errorId != null || DESTINATION_SECURITY.equals(intent.getStringExtra(EXTRA_DESTINATION))) {
            openSecurity(errorId);
        }
    }

    public void openEventCreation() {
        openEventComposition(new ContributionAction("EVENT", R.string.event_add_title,
                R.drawable.ic_action_event, true, false, 0));
    }

    public void openEventComposition(ContributionAction action) {
        if (action == null || action.isMoreAction() || action.getCode() == null
                || action.getCode().trim().isEmpty()) {
            return;
        }
        eventWorkflowVisible = true;
        setEventWorkflowVisibility(true);
        EventCompositionFragment fragment = EventCompositionFragment.newInstance(action.getCode(),
                getString(action.getTitleResourceId()));
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.event_workflow_host, fragment, "event_composition")
                .commit();
    }

    public void returnToContribute() {
        removeEventWorkflowFragment();
        eventWorkflowVisible = false;
        setEventWorkflowVisibility(false);
    }

    public void showEventSubmissionSuccess(EventSubmissionResult result) {
        if (result == null || !result.isSuccessful()) {
            return;
        }
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.event_workflow_host,
                        EventSubmissionSuccessFragment.newInstance(result.getEventId(),
                                result.isMockResult()),
                        "event_submission_success")
                .commit();
    }

    public void returnToExploreAfterSubmission() {
        removeEventWorkflowFragment();
        eventWorkflowVisible = false;
        setEventWorkflowVisibility(false);
        navigationController.selectSection(MainSection.EXPLORE);
        bottomSheetController.getBehavior().setState(BottomSheetBehavior.STATE_COLLAPSED);
    }

    public void openSecurity(String errorId) {
        if (eventWorkflowVisible) {
            suspendEventWorkflowFragment();
            setEventWorkflowVisibility(false);
        }
        securityVisible = true;
        sectionContent.setVisibility(View.GONE);
        securitySection.setVisibility(View.VISIBLE);
        bottomSheetHeader.setVisibility(View.GONE);
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.security_fragment_host, SecurityFragment.forError(errorId), "security")
                .commit();
        bottomSheetController.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        updatePresentationContext();
    }

    public void openAccountDetails(Account account) {
        if (account == null) {
            return;
        }
        securityVisible = true;
        sectionContent.setVisibility(View.GONE);
        securitySection.setVisibility(View.VISIBLE);
        bottomSheetHeader.setVisibility(View.GONE);
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.security_fragment_host,
                        AccountDetailsFragment.forAccount(account.getId()), "account_details")
                .commit();
        bottomSheetController.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        updatePresentationContext();
    }

    public void openAddAccount() {
        new ViewModelProvider(this).get(ProfileViewModel.class).beginAccountCreation();
        showAccountCreationSelection();
    }

    public void openAccountCreationMethod(AccountCreationMethod method) {
        if (method == null) {
            return;
        }
        switch (method.getDestination()) {
            case ANONYMOUS:
                showAccountCreationFragment(new AnonymousAccountCreationFragment(),
                        "account_creation_anonymous");
                break;
            case IMPORT:
                showAccountCreationFragment(new ImportAccountCreationFragment(),
                        "account_creation_import");
                break;
            case USERNAME_PASSWORD:
                showAccountCreationFragment(new UsernamePasswordAccountCreationFragment(),
                        "account_creation_username_password");
                break;
            default:
                throw new IllegalStateException("Unsupported account creation destination");
        }
    }

    public void showAccountCreationSuccess() {
        showAccountCreationFragment(new AccountCreationSuccessFragment(),
                "account_creation_success");
    }

    public void closeAddAccount() {
        removeEventWorkflowFragment();
        eventWorkflowVisible = false;
        setEventWorkflowVisibility(false);
    }

    private void showAccountCreationSelection() {
        showAccountCreationFragment(new AddAccountFragment(), "add_account");
    }

    private void showAccountCreationFragment(Fragment fragment, String tag) {
        eventWorkflowVisible = true;
        setEventWorkflowVisibility(true);
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.event_workflow_host, fragment, tag)
                .commit();
    }

    private void onSectionSelected(MainSection section) {
        if (!canAccess(section)) {
            fallbackToExplore();
            return;
        }
        MainSection previousSection = bottomSheetController.getSelectedSection();
        boolean isNewSection = previousSection != section;
        closeSecurity();
        bottomSheetController.showSection(section, true);
        updatePresentationContext();
        int state = bottomSheetController.getBehavior().getState();
        if (isNewSection) {
            bottomSheetController.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
        } else if (state == BottomSheetBehavior.STATE_COLLAPSED) {
            bottomSheetController.getBehavior().setState(BottomSheetBehavior.STATE_HALF_EXPANDED);
        }
    }

    private void keepNavigationAboveSheet() {
        if (navigation == null || navigation.getHeight() == 0) {
            return;
        }
        if (navigation.getVisibility() != View.VISIBLE) {
            navigation.setVisibility(View.VISIBLE);
        }
        if (navigation.getAlpha() != 1f) {
            navigation.setAlpha(1f);
        }
        int navigationTranslationZ = dp(8);
        if (navigation.getTranslationZ() < navigationTranslationZ) {
            navigation.setTranslationZ(navigationTranslationZ);
        }
        if (navigation.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) navigation.getParent();
            if (parent.getChildAt(parent.getChildCount() - 1) != navigation) {
                navigation.bringToFront();
            }
        }
        View sheet = findViewById(R.id.main_bottom_sheet);
        ViewGroup.LayoutParams rawParams = sheet.getLayoutParams();
        if (rawParams instanceof ViewGroup.MarginLayoutParams) {
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) rawParams;
            if (params.bottomMargin != navigation.getHeight()) {
                params.bottomMargin = navigation.getHeight();
                sheet.setLayoutParams(params);
            }
        }
        keepPresentationAboveApp();
    }

    private void setPresentationBlurEnabled(boolean enabled) {
        if (!enabled) {
            for (View view : presentationBlurredViews) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    view.setRenderEffect(null);
                }
            }
            presentationBlurredViews.clear();
            return;
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                || presentationOverlay == null
                || !presentationBlurredViews.isEmpty()
                || !(presentationOverlay.getParent() instanceof ViewGroup)) {
            return;
        }
        ViewGroup appContent = (ViewGroup) presentationOverlay.getParent();
        RenderEffect blurEffect = RenderEffect.createBlurEffect(
                dp(12), dp(12), Shader.TileMode.CLAMP);
        for (int index = 0; index < appContent.getChildCount(); index++) {
            View child = appContent.getChildAt(index);
            if (child != presentationOverlay) {
                child.setRenderEffect(blurEffect);
                presentationBlurredViews.add(child);
            }
        }
    }

    private void keepPresentationAboveApp() {
        if (presentationOverlay == null) {
            return;
        }
        presentationOverlay.setTranslationZ(dp(100));
        if (presentationOverlay.getParent() instanceof ViewGroup) {
            ViewGroup parent = (ViewGroup) presentationOverlay.getParent();
            if (parent.getChildAt(parent.getChildCount() - 1) != presentationOverlay) {
                presentationOverlay.bringToFront();
            }
        }
        presentationOverlay.invalidate();
    }

    private void onContributionActionSelected(ContributionAction action) {
        openEventComposition(action);
    }

    private void applyFeatureAccess(ProfileUiState state) {
        activeAccount = state == null ? null : state.getActiveAccount();
        accountLoading = state != null && state.getStatus() == ProfileUiState.Status.LOADING;
        updatePresentationContext();
        for (MainSection section : MainSection.values()) {
            navigationController.setSectionAvailable(section, canAccess(section));
        }
        if (!canAccess(bottomSheetController.getSelectedSection())) {
            fallbackToExplore();
        }
    }

    private void enqueueEntryAnimation(Bundle savedInstanceState) {
        if (savedInstanceState != null) {
            return;
        }
        try {
            String payload = new JSONObject()
                    .put("title", getString(R.string.welcome_message))
                    .put("body", getString(R.string.startup_tagline))
                    .put("dismissible", true)
                    .toString();
            presentationViewModel.enqueueNotification(
                    PresentationRequest.notification(payload)
                            .animationId("yucca.character.yay")
                            .acknowledgementRequired(true)
                            .autoComplete(true)
                            .badge(true)
                            .priority(Integer.MAX_VALUE)
                            .build());
        } catch (org.json.JSONException exception) {
            return;
        }
    }

    private void updatePresentationContext() {
        keepPresentationAboveApp();
        if (presentationViewModel == null || bottomSheetController == null) {
            return;
        }
        boolean rootVisible = mainBottomSheet != null
                && mainBottomSheet.getVisibility() == View.VISIBLE
                && bottomSheetState != BottomSheetBehavior.STATE_COLLAPSED
                && bottomSheetState != BottomSheetBehavior.STATE_HIDDEN;
        boolean securityWarningVisible = warningCard != null
                && warningCard.getVisibility() == View.VISIBLE;
        boolean safe = !securityVisible && !eventWorkflowVisible && !securityWarningVisible;
        String accountId = activeAccount == null ? null : activeAccount.getId();
        presentationViewModel.updateContext(
                bottomSheetController.getSelectedSection().name(), accountId,
                accountLoading, rootVisible, foreground, safe,
                presentationOverlayAttached);
    }

    private boolean canAccess(MainSection section) {
        Feature feature;
        if (section == MainSection.PROFILE) {
            feature = Feature.PROFILE;
        } else if (section == MainSection.CONTRIBUTE) {
            feature = Feature.CONTRIBUTE;
        } else if (section == MainSection.BUSINESS) {
            feature = Feature.BUSINESS;
        } else {
            feature = Feature.EXPLORE;
        }
        return FeatureAccessPolicy.canAccess(activeAccount, feature);
    }

    private void fallbackToExplore() {
        closeSecurity();
        bottomSheetController.showSection(MainSection.EXPLORE, false);
        navigationController.selectSection(MainSection.EXPLORE);
    }

    private void setEventWorkflowVisibility(boolean visible) {
        eventWorkflowHost.setVisibility(visible ? View.VISIBLE : View.GONE);
        mainBottomSheet.setVisibility(visible ? View.GONE : View.VISIBLE);
        mapControls.setVisibility(visible ? View.GONE : View.VISIBLE);
        navigation.setVisibility(visible ? View.GONE : View.VISIBLE);
        if (visible && warningCard != null) {
            warningCard.setVisibility(View.GONE);
        } else {
            updateWarning();
        }
        updatePresentationContext();
    }

    private void removeEventWorkflowFragment() {
        Fragment fragment = getSupportFragmentManager()
                .findFragmentById(R.id.event_workflow_host);
        if (fragment != null) {
            getSupportFragmentManager().beginTransaction().remove(fragment).commitNow();
        }
    }

    private void suspendEventWorkflowFragment() {
        getSupportFragmentManager().executePendingTransactions();
        Fragment fragment = getSupportFragmentManager()
                .findFragmentById(R.id.event_workflow_host);
        if (fragment != null && !fragment.isDetached()) {
            getSupportFragmentManager().beginTransaction().detach(fragment).commitNow();
        }
    }

    private void resumeEventWorkflowFragment() {
        Fragment fragment = getSupportFragmentManager()
                .findFragmentByTag("event_composition");
        if (fragment == null) {
            fragment = getSupportFragmentManager().findFragmentById(R.id.event_workflow_host);
        }
        if (fragment != null && fragment.isDetached()) {
            getSupportFragmentManager().beginTransaction().attach(fragment).commitNow();
        }
    }

    private void closeSecurity() {
        if (!securityVisible) {
            return;
        }
        securityVisible = false;
        securitySection.setVisibility(View.GONE);
        sectionContent.setVisibility(View.VISIBLE);
        bottomSheetHeader.setVisibility(View.VISIBLE);
        androidx.fragment.app.Fragment fragment = getSupportFragmentManager()
                .findFragmentById(R.id.security_fragment_host);
        if (fragment != null) {
            getSupportFragmentManager().beginTransaction().remove(fragment).commit();
        }
        if (eventWorkflowVisible) {
            resumeEventWorkflowFragment();
            setEventWorkflowVisibility(true);
        }
        updatePresentationContext();
    }

    private void installBackBehavior() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (presentationOverlayHost != null && presentationOverlayHost.isVisible()) {
                    presentationOverlayHost.handleBack();
                    return;
                }
                if (securityVisible) {
                    closeSecurity();
                    return;
                }
                if (eventWorkflowVisible) {
                    Fragment flow = getSupportFragmentManager()
                            .findFragmentById(R.id.event_workflow_host);
                    if (flow instanceof EventCompositionFragment) {
                        ((EventCompositionFragment) flow).onBackRequested();
                    } else if (flow instanceof AddAccountFragment
                            || flow instanceof AccountCreationSuccessFragment) {
                        closeAddAccount();
                    } else if (flow instanceof AnonymousAccountCreationFragment) {
                        AccountCreationUiState creationState = new ViewModelProvider(MainActivity.this)
                                .get(ProfileViewModel.class).getCreationState().getValue();
                        if (creationState == null
                                || creationState.getStatus() != AccountCreationUiState.Status.SUBMITTING) {
                            showAccountCreationSelection();
                        }
                    } else if (flow instanceof ImportAccountCreationFragment
                            || flow instanceof UsernamePasswordAccountCreationFragment) {
                        showAccountCreationSelection();
                    } else {
                        returnToExploreAfterSubmission();
                    }
                    return;
                }
                if (bottomSheetController.handleBusinessBack()) {
                    return;
                }
                if (bottomSheetController.handleExploreBack()) {
                    return;
                }
                int state = bottomSheetController.getBehavior().getState();
                if (state != BottomSheetBehavior.STATE_COLLAPSED) {
                    bottomSheetController.getBehavior().setState(BottomSheetBehavior.STATE_COLLAPSED);
                    return;
                }
                if (bottomSheetController.getSelectedSection() != MainSection.EXPLORE) {
                    navigationController.selectSection(MainSection.EXPLORE);
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
                setEnabled(true);
            }
        });
    }

    private void initializeMap(Bundle savedInstanceState) {
        mapController = new ExploreMapController(new MapConfiguration(),
                new ExploreMapController.Listener() {
                    @Override
                    public void onLoading() {
                        mapLoading.setVisibility(View.VISIBLE);
                        mapError.setVisibility(View.GONE);
                    }

                    @Override
                    public void onReady() {
                        mapLoading.setVisibility(View.GONE);
                        mapError.setVisibility(View.GONE);
                    }

                    @Override
                    public void onError(String message) {
                        mapLoading.setVisibility(View.GONE);
                        mapError.setVisibility(View.VISIBLE);
                    }
                });
        try {
            ExploreMapController.initializeSdk(getApplicationContext());
            mapView = new MapView(this);
            mapView.setId(R.id.map_view);
            mapContainer.addView(mapView, 0, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));
            mapController.initialize(mapView, savedInstanceState);
        } catch (RuntimeException | LinkageError exception) {
            if (mapController != null) {
                mapController.onDestroy();
            }
            if (mapView != null) {
                mapContainer.removeView(mapView);
                mapView = null;
            }
            mapLoading.setVisibility(View.GONE);
            mapError.setVisibility(View.VISIBLE);
        }
    }

    private void retryMap() {
        if (mapView == null) {
            if (mapController != null) {
                mapController.onDestroy();
            }
            initializeMap(null);
        } else if (mapController != null) {
            mapController.retry();
        }
    }

    private void onLocationChanged(Location location) {
        if (isFinishing() || isDestroyed() || mapController == null) {
            return;
        }
        mapController.showUserLocation(location);
    }

    private void requestLocation() {
        if (locationController.hasLocationPermission()) {
            if (!locationController.isLocationEnabled()) {
                showLocationMessage(R.string.location_services_disabled);
            } else if (mapController == null || !mapController.moveToUserLocation()) {
                startLocationUpdates();
            }
            return;
        }
        boolean alreadyRequested = getSharedPreferences(LOCATION_PREFS, MODE_PRIVATE)
                .getBoolean(LOCATION_REQUESTED_BEFORE, false);
        if (alreadyRequested && !shouldShowLocationRationale()) {
            showLocationDenied(false);
            return;
        }
        new MaterialAlertDialogBuilder(this)
                .setMessage(R.string.location_permission_rationale)
                .setPositiveButton(R.string.location_continue, (dialog, which) -> launchLocationPermissionRequest())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void launchLocationPermissionRequest() {
        getSharedPreferences(LOCATION_PREFS, MODE_PRIVATE).edit()
                .putBoolean(LOCATION_REQUESTED_BEFORE, true).apply();
        locationPermissionLauncher.launch(new String[] { Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION });
    }

    private boolean shouldShowLocationRationale() {
        return shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
                || shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private void showLocationDenied(boolean canRequestAgain) {
        Snackbar snackbar = Snackbar.make(findViewById(R.id.main_coordinator),
                R.string.location_permission_denied, Snackbar.LENGTH_LONG);
        if (!canRequestAgain) {
            snackbar.setAction(R.string.open_settings, ignored -> openAppSettings());
        }
        snackbar.show();
    }

    private void startLocationUpdates() {
        if (!locationController.isLocationEnabled()) {
            showLocationMessage(R.string.location_services_disabled);
            return;
        }
        locationController.start();
    }

    private void showLocationMessage(int messageResourceId) {
        Snackbar.make(findViewById(R.id.main_coordinator), messageResourceId,
                Snackbar.LENGTH_LONG).show();
    }

    private void openAppSettings() {
        Intent settings = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", getPackageName(), null));
        startActivity(settings);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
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
            updatePresentationContext();
            return;
        }
        warningCard.setVisibility(View.VISIBLE);
        warningText.setText(!unresolved.isEmpty() && notificationsAllowed ? R.string.security_warning
                : R.string.security_notification_permission_warning);
        notificationSettingsAction.setVisibility(notificationsAllowed ? View.GONE : View.VISIBLE);
        updatePresentationContext();
    }

    private void requestNotificationPermissionOnce() {
        if (Build.VERSION.SDK_INT < 33
                || ContextCompat.checkSelfPermission(this,
                        Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
            return;
        }
        SharedPreferences preferences = getSharedPreferences(PERMISSION_PREFS, MODE_PRIVATE);
        if (preferences.getBoolean(REQUESTED_BEFORE, false)) {
            return;
        }
        preferences.edit().putBoolean(REQUESTED_BEFORE, true).apply();
        warningText.post(() -> notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS));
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
