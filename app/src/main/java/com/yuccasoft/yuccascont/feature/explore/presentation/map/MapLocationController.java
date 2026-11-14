package com.yuccasoft.yuccascont.feature.explore.presentation.map;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Build;
import android.os.Bundle;

import androidx.core.content.ContextCompat;

import java.util.List;

public final class MapLocationController {
    public interface LocationCallback {
        void onLocation(Location location);
    }

    private final Context context;
    private final LocationManager locationManager;
    private final LocationCallback locationConsumer;
    private boolean updatesRequested;
    private final LocationListener listener = new LocationListener() {
        @Override
        public void onLocationChanged(Location location) {
            locationConsumer.onLocation(location);
        }

        @Override
        public void onProviderEnabled(String provider) {
        }

        @Override
        public void onProviderDisabled(String provider) {
        }

        @Override
        public void onStatusChanged(String provider, int status, Bundle extras) {
        }
    };

    public MapLocationController(Context context, LocationCallback locationConsumer) {
        this.context = context.getApplicationContext();
        this.locationManager = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        this.locationConsumer = locationConsumer;
    }

    public boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    public boolean isLocationEnabled() {
        if (locationManager == null) {
            return false;
        }
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                return locationManager.isLocationEnabled();
            }
            List<String> providers = locationManager.getProviders(true);
            return providers.contains(LocationManager.GPS_PROVIDER)
                    || providers.contains(LocationManager.NETWORK_PROVIDER);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    public void start() {
        if (updatesRequested || !hasLocationPermission() || !isLocationEnabled()) {
            return;
        }
        try {
            List<String> providers = locationManager.getProviders(true);
            updatesRequested = true;
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                    == PackageManager.PERMISSION_GRANTED
                    && providers.contains(LocationManager.GPS_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER,
                        5000L, 10f, listener);
            }
            if (providers.contains(LocationManager.NETWORK_PROVIDER)) {
                locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER,
                        10000L, 25f, listener);
            }
            Location lastKnown = mostRecentLastKnown(providers);
            if (lastKnown != null) {
                locationConsumer.onLocation(lastKnown);
            }
        } catch (SecurityException ignored) {
            stop();
        }
    }

    public void stop() {
        if (locationManager != null && updatesRequested) {
            try {
                locationManager.removeUpdates(listener);
            } catch (SecurityException ignored) {
            }
            updatesRequested = false;
        }
    }

    private Location mostRecentLastKnown(List<String> providers) {
        Location best = null;
        for (String provider : providers) {
            try {
                Location candidate = locationManager.getLastKnownLocation(provider);
                if (candidate != null && (best == null
                        || candidate.getTime() > best.getTime())) {
                    best = candidate;
                }
            } catch (SecurityException ignored) {
                return best;
            }
        }
        return best;
    }
}