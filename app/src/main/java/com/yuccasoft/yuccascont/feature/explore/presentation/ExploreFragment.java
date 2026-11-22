package com.yuccasoft.yuccascont.feature.explore.presentation;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.yuccasoft.yuccascont.MainActivity;
import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.explore.presentation.map.ExploreMapController;
import com.yuccasoft.yuccascont.feature.explore.presentation.map.MapConfiguration;
import com.yuccasoft.yuccascont.feature.explore.presentation.map.MapLocationController;
import com.yuccasoft.yuccascont.feature.navigation.FragmentHeader;
import org.maplibre.android.maps.MapView;

public final class ExploreFragment extends Fragment {
    private static final String LOCATION_PREFS = "location_permission";
    private static final String REQUESTED_BEFORE = "requested_before";

    private ActivityResultLauncher<String[]> permissionLauncher;
    private MapLocationController locationController;
    private ExploreMapController mapController;
    private MapView mapView;
    private FrameLayout mapSurface;
    private TextView locationStatus;
    private View mapLoading;
    private View mapError;
    private View root;

    public ExploreFragment() {
        super(R.layout.fragment_explore);
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        permissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestMultiplePermissions(), results -> {
                    boolean granted = Boolean.TRUE.equals(results.get(Manifest.permission.ACCESS_FINE_LOCATION))
                            || Boolean.TRUE.equals(results.get(Manifest.permission.ACCESS_COARSE_LOCATION));
                    if (granted) {
                        startLocationUpdates();
                    } else {
                        showLocationDenied(shouldShowLocationRationale());
                    }
                });
    }

    @Override
    public void onViewCreated(@NonNull View view, Bundle savedInstanceState) {
        root = view;
        FragmentHeader.bindRoot(view, R.string.nav_explore);
        mapSurface = view.findViewById(R.id.map_surface);
        mapLoading = view.findViewById(R.id.map_loading);
        mapError = view.findViewById(R.id.map_error);
        locationStatus = view.findViewById(R.id.map_location_status);
        createMapController();
        initializeMap(savedInstanceState);
        TextView attribution = view.findViewById(R.id.map_attribution);
        attribution.setText(mapController.getAttribution());
        locationController = new MapLocationController(requireContext(), location -> {
            if (getView() == null || mapController == null) {
                return;
            }
            mapController.showUserLocation(location);
            locationStatus.setText(R.string.location_current_found);
            locationStatus.setVisibility(View.VISIBLE);
        });
        view.findViewById(R.id.create_event_button).setOnClickListener(ignored ->
                ((MainActivity) requireActivity()).openEventCreation());
        view.findViewById(R.id.current_location_button).setOnClickListener(ignored -> requestLocation());
        view.findViewById(R.id.map_retry_button).setOnClickListener(ignored -> {
            if (mapView == null) {
                createMapController();
                initializeMap(null);
            } else {
                mapController.retry();
            }
        });
        view.findViewById(R.id.map_attribution).setOnClickListener(ignored ->
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse(mapController.getAttributionUrl()))));
    }

    @Override
    public void onStart() {
        super.onStart();
        if (mapController != null) {
            mapController.onStart();
        }
        if (locationController != null && locationController.hasLocationPermission()) {
            startLocationUpdates();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapController != null) {
            mapController.onResume();
        }
    }

    @Override
    public void onPause() {
        if (mapController != null) {
            mapController.onPause();
        }
        super.onPause();
    }

    @Override
    public void onStop() {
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
    public void onSaveInstanceState(@NonNull Bundle outState) {
        if (mapController != null) {
            mapController.onSaveInstanceState(outState);
        }
        super.onSaveInstanceState(outState);
    }

    @Override
    public void onDestroyView() {
        if (locationController != null) {
            locationController.stop();
            locationController = null;
        }
        if (mapController != null) {
            mapController.onDestroy();
            mapController = null;
        }
        mapView = null;
        mapSurface = null;
        root = null;
        super.onDestroyView();
    }

    private void requestLocation() {
        if (locationController.hasLocationPermission()) {
            if (!locationController.isLocationEnabled()) {
                locationStatus.setText(R.string.location_services_disabled);
                locationStatus.setVisibility(View.VISIBLE);
            } else if (!mapController.moveToUserLocation()) {
                startLocationUpdates();
            }
            return;
        }
        boolean alreadyRequested = requireContext().getSharedPreferences(LOCATION_PREFS, 0)
                .getBoolean(REQUESTED_BEFORE, false);
        if (alreadyRequested && !shouldShowLocationRationale()) {
            showLocationDenied(false);
            return;
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setMessage(R.string.location_permission_rationale)
                .setPositiveButton(R.string.location_continue, (dialog, which) ->
                        launchLocationPermissionRequest())
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void createMapController() {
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
    }

    private void initializeMap(Bundle savedInstanceState) {
        try {
            ExploreMapController.initializeSdk(requireContext());
            mapView = new MapView(requireContext());
            mapView.setId(R.id.map_view);
            mapSurface.addView(mapView, 0, new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT));
            mapController.initialize(mapView, savedInstanceState);
        } catch (RuntimeException | LinkageError exception) {
            if (mapController != null) {
                try {
                    mapController.onDestroy();
                } catch (RuntimeException | LinkageError ignored) {
                }
            }
            if (mapView != null) {
                mapSurface.removeView(mapView);
                mapView = null;
            }
            mapLoading.setVisibility(View.GONE);
            mapError.setVisibility(View.VISIBLE);
        }
    }

    private void launchLocationPermissionRequest() {
        requireContext().getSharedPreferences(LOCATION_PREFS, 0).edit()
                .putBoolean(REQUESTED_BEFORE, true).apply();
        permissionLauncher.launch(new String[] {Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION});
    }

    private boolean shouldShowLocationRationale() {
        return shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION)
                || shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION);
    }

    private void showLocationDenied(boolean canRequestAgain) {
        locationStatus.setText(R.string.location_permission_denied);
        locationStatus.setVisibility(View.VISIBLE);
        Snackbar snackbar = Snackbar.make(root, R.string.location_permission_denied,
                Snackbar.LENGTH_LONG);
        if (!canRequestAgain) {
            snackbar.setAction(R.string.open_settings, ignored -> openAppSettings());
        }
        snackbar.show();
    }

    private void startLocationUpdates() {
        if (!locationController.isLocationEnabled()) {
            locationStatus.setText(R.string.location_services_disabled);
            locationStatus.setVisibility(View.VISIBLE);
            return;
        }
        locationStatus.setText(R.string.location_searching);
        locationStatus.setVisibility(View.VISIBLE);
        locationController.start();
    }

    private void openAppSettings() {
        Intent settings = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", requireContext().getPackageName(), null));
        startActivity(settings);
    }
}