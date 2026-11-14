package com.yuccasoft.yuccascont.feature.explore.presentation.map;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.location.Location;
import android.os.Bundle;

import androidx.annotation.NonNull;

import org.maplibre.android.MapLibre;
import org.maplibre.android.annotations.IconFactory;
import org.maplibre.android.annotations.Marker;
import org.maplibre.android.annotations.MarkerOptions;
import org.maplibre.android.camera.CameraPosition;
import org.maplibre.android.camera.CameraUpdateFactory;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.module.http.HttpRequestUtil;
import org.maplibre.android.maps.MapLibreMap;
import org.maplibre.android.maps.MapView;
import org.maplibre.android.maps.Style;

import java.util.concurrent.atomic.AtomicBoolean;

import okhttp3.OkHttpClient;

public final class ExploreMapController {
    private static final String STATE_CENTERED_ON_USER_LOCATION =
            "explore_map_centered_on_user_location";
    private static final String USER_AGENT = "Yuccasoft/1.0 (Android app)";
    private static final AtomicBoolean NETWORK_CONFIGURED = new AtomicBoolean();

    public interface Listener {
        void onLoading();

        void onReady();

        void onError(String message);
    }

    private final MapConfiguration configuration;
    private final Listener listener;
    private MapView mapView;
    private MapLibreMap map;
    private MapMarkerManager markerManager;
    private Location pendingUserLocation;
    private boolean initialized;
    private boolean destroyed;
    private boolean centeredOnUserLocation;
    private boolean restoringState;

    public ExploreMapController(MapConfiguration configuration, Listener listener) {
        this.configuration = configuration;
        this.listener = listener;
    }

    public static void initializeSdk(@NonNull Context context) {
        if (!MapLibre.hasInstance()) {
            MapLibre.getInstance(context.getApplicationContext());
        }
        if (NETWORK_CONFIGURED.compareAndSet(false, true)) {
            HttpRequestUtil.setOkHttpClient(new OkHttpClient.Builder()
                    .addInterceptor(chain -> chain.proceed(chain.request().newBuilder()
                            .header("User-Agent", USER_AGENT)
                            .build()))
                    .build());
        }
    }

    public void initialize(MapView view, Bundle savedInstanceState) {
        if (initialized || destroyed) {
            return;
        }
        restoringState = savedInstanceState != null;
        centeredOnUserLocation = savedInstanceState != null
                && savedInstanceState.getBoolean(STATE_CENTERED_ON_USER_LOCATION, false);
        mapView = view;
        mapView.onCreate(savedInstanceState);
        initialized = true;
        mapView.addOnDidFailLoadingMapListener(message -> listener.onError(message));
        loadStyle();
    }

    public void retry() {
        if (destroyed) {
            return;
        }
        if (map == null) {
            if (mapView != null && initialized) {
                loadStyle();
            }
            return;
        }
        loadStyle();
    }

    public String getAttribution() {
        return configuration.getProvider().getAttribution();
    }

    public String getAttributionUrl() {
        return configuration.getProvider().getAttributionUrl();
    }

    public void showUserLocation(Location location) {
        pendingUserLocation = location;
        if (destroyed || map == null || markerManager == null) {
            return;
        }
        LatLng target = new LatLng(location.getLatitude(), location.getLongitude());
        markerManager.updateUserLocation(target);
        if (!centeredOnUserLocation) {
            centeredOnUserLocation = true;
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(target,
                    Math.max(configuration.getProvider().getMaximumZoom() - 3,
                            MapConfiguration.INITIAL_ZOOM)), 450);
        }
    }

    public boolean moveToUserLocation() {
        if (destroyed || map == null || markerManager == null
                || markerManager.getUserLocation() == null) {
            return false;
        }
        centeredOnUserLocation = true;
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(
                markerManager.getUserLocation(), Math.max(
                        configuration.getProvider().getMaximumZoom() - 3,
                        MapConfiguration.INITIAL_ZOOM)), 450);
                return true;
    }

    public void onStart() {
        if (mapView != null && !destroyed) {
            mapView.onStart();
        }
    }

    public void onResume() {
        if (mapView != null && !destroyed) {
            mapView.onResume();
        }
    }

    public void onPause() {
        if (mapView != null && !destroyed) {
            mapView.onPause();
        }
    }

    public void onStop() {
        if (mapView != null && !destroyed) {
            mapView.onStop();
        }
    }

    public void onLowMemory() {
        if (mapView != null && !destroyed) {
            mapView.onLowMemory();
        }
    }

    public void onSaveInstanceState(Bundle outState) {
        if (mapView != null && !destroyed) {
            mapView.onSaveInstanceState(outState);
            outState.putBoolean(STATE_CENTERED_ON_USER_LOCATION, centeredOnUserLocation);
        }
    }

    public void onDestroy() {
        if (mapView != null && !destroyed) {
            destroyed = true;
            mapView.onDestroy();
            mapView = null;
            map = null;
            markerManager = null;
        }
    }

    private void loadStyle() {
        listener.onLoading();
        mapView.getMapAsync(readyMap -> {
            map = readyMap;
            try {
                readyMap.setStyle(new Style.Builder().fromJson(configuration.createStyleJson()), style -> {
                    if (destroyed) {
                        return;
                    }
                    readyMap.setMinZoomPreference(MapConfiguration.MINIMUM_ZOOM);
                    readyMap.setMaxZoomPreference(Math.min(MapConfiguration.MAXIMUM_ZOOM,
                            configuration.getProvider().getMaximumZoom()));
                        if (!restoringState) {
                        readyMap.setCameraPosition(new CameraPosition.Builder()
                            .target(new LatLng(MapConfiguration.INITIAL_LATITUDE,
                                MapConfiguration.INITIAL_LONGITUDE))
                            .zoom(MapConfiguration.INITIAL_ZOOM)
                            .build());
                        }
                    markerManager = new MapMarkerManager(mapView.getContext(), readyMap);
                    listener.onReady();
                    if (pendingUserLocation != null) {
                        showUserLocation(pendingUserLocation);
                    }
                });
            } catch (RuntimeException exception) {
                listener.onError(exception.getMessage());
            }
        });
    }

    static Bitmap createMarkerBitmap(int color, int sizePixels) {
        Bitmap bitmap = Bitmap.createBitmap(sizePixels, sizePixels, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setColor(color);
        canvas.drawCircle(sizePixels / 2f, sizePixels / 2f, sizePixels / 2.5f, paint);
        paint.setColor(android.graphics.Color.WHITE);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(Math.max(2, sizePixels / 12f));
        canvas.drawCircle(sizePixels / 2f, sizePixels / 2f, sizePixels / 2.5f, paint);
        return bitmap;
    }
}