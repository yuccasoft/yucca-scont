package com.yuccasoft.yuccascont.feature.explore.presentation.map;

import android.location.Location;

import java.util.Locale;

public final class UnconfiguredMapController implements MapController {
    public interface LocationStatus {
        void onLocationStatus(String status);
    }

    private final LocationStatus locationStatus;

    public UnconfiguredMapController(LocationStatus locationStatus) {
        this.locationStatus = locationStatus;
    }

    @Override
    public void showUserLocation(Location location) {
        locationStatus.onLocationStatus(String.format(Locale.getDefault(), "%.5f, %.5f",
                location.getLatitude(), location.getLongitude()));
    }
}