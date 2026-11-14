package com.yuccasoft.yuccascont.feature.explore.presentation.map;

import android.content.Context;
import android.graphics.Bitmap;

import org.maplibre.android.annotations.Icon;
import org.maplibre.android.annotations.IconFactory;
import org.maplibre.android.annotations.Marker;
import org.maplibre.android.annotations.MarkerOptions;
import org.maplibre.android.geometry.LatLng;
import org.maplibre.android.maps.MapLibreMap;

import java.util.HashMap;
import java.util.Map;

public final class MapMarkerManager {
    public interface SelectionListener {
        void onEventSelected(EventMarker event);
    }

    public static final class EventMarker {
        private final String eventId;
        private final String eventType;
        private final double latitude;
        private final double longitude;
        private final Bitmap icon;
        private final int color;

        public EventMarker(String eventId, String eventType, double latitude, double longitude,
                           Bitmap icon, int color) {
            this.eventId = eventId;
            this.eventType = eventType;
            this.latitude = latitude;
            this.longitude = longitude;
            this.icon = icon;
            this.color = color;
        }

        public String getEventId() {
            return eventId;
        }

        public String getEventType() {
            return eventType;
        }

        public double getLatitude() {
            return latitude;
        }

        public double getLongitude() {
            return longitude;
        }

        public Bitmap getIcon() {
            return icon;
        }

        public int getColor() {
            return color;
        }
    }

    private final Context context;
    private final MapLibreMap map;
    private final Map<String, Marker> eventMarkers = new HashMap<>();
    private final Map<String, EventMarker> eventsByMarkerId = new HashMap<>();
    private Marker userLocationMarker;
    private LatLng userLocation;
    private SelectionListener selectionListener;

    public MapMarkerManager(Context context, MapLibreMap map) {
        this.context = context.getApplicationContext();
        this.map = map;
        map.setOnMarkerClickListener(marker -> {
            EventMarker event = eventsByMarkerId.get(String.valueOf(marker.getId()));
            if (event == null || selectionListener == null) {
                return false;
            }
            selectionListener.onEventSelected(event);
            return true;
        });
    }

    public void setSelectionListener(SelectionListener listener) {
        selectionListener = listener;
    }

    public void addEventMarker(EventMarker event) {
        removeEventMarker(event.getEventId());
        Marker marker = map.addMarker(createOptions(event));
        eventMarkers.put(event.getEventId(), marker);
        eventsByMarkerId.put(String.valueOf(marker.getId()), event);
    }

    public void updateEventMarker(EventMarker event) {
        addEventMarker(event);
    }

    public void removeEventMarker(String eventId) {
        Marker marker = eventMarkers.remove(eventId);
        if (marker != null) {
            eventsByMarkerId.remove(String.valueOf(marker.getId()));
            map.removeMarker(marker);
        }
    }

    public void clearEventMarkers() {
        for (Marker marker : eventMarkers.values()) {
            map.removeMarker(marker);
        }
        eventMarkers.clear();
        eventsByMarkerId.clear();
    }

    public void updateUserLocation(LatLng location) {
        userLocation = location;
        if (userLocationMarker == null) {
            Bitmap bitmap = ExploreMapController.createMarkerBitmap(
                    android.graphics.Color.rgb(24, 105, 190), 48);
            Icon icon = IconFactory.getInstance(context).fromBitmap(bitmap);
            userLocationMarker = map.addMarker(new MarkerOptions()
                    .position(location)
                    .title("Your location")
                    .icon(icon));
        } else {
            userLocationMarker.setPosition(location);
        }
    }

    public LatLng getUserLocation() {
        return userLocation;
    }

    private MarkerOptions createOptions(EventMarker event) {
        Bitmap bitmap = event.getIcon() != null ? event.getIcon()
                : ExploreMapController.createMarkerBitmap(event.getColor(), 48);
        Icon icon = IconFactory.getInstance(context).fromBitmap(bitmap);
        return new MarkerOptions()
                .position(new LatLng(event.getLatitude(), event.getLongitude()))
                .title(event.getEventType())
                .snippet(event.getEventId())
                .icon(icon);
    }
}