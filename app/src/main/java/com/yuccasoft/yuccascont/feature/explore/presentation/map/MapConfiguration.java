package com.yuccasoft.yuccascont.feature.explore.presentation.map;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

public final class MapConfiguration {
    public static final double INITIAL_LATITUDE = 35.6892;
    public static final double INITIAL_LONGITUDE = 51.3890;
    public static final double INITIAL_ZOOM = 11.0;
    public static final double MINIMUM_ZOOM = 2.0;
    public static final double MAXIMUM_ZOOM = 19.0;

    private final MapProvider provider;

    public MapConfiguration() {
        this(new OpenStreetMapProvider());
    }

    public MapConfiguration(MapProvider provider) {
        if (provider == null) {
            throw new IllegalArgumentException("Map provider is required");
        }
        this.provider = provider;
    }

    public MapProvider getProvider() {
        return provider;
    }

    public String createStyleJson() {
        try {
            JSONObject rasterSource = new JSONObject()
                    .put("type", "raster")
                    .put("tiles", new JSONArray().put(provider.getTileUrlTemplate()))
                    .put("tileSize", provider.getTileSize())
                    .put("maxzoom", provider.getMaximumZoom())
                    .put("attribution", provider.getAttribution());
            JSONObject style = new JSONObject()
                    .put("version", 8)
                    .put("name", "Yuccasoft map")
                    .put("sources", new JSONObject().put("base-map", rasterSource))
                    .put("layers", new JSONArray().put(new JSONObject()
                            .put("id", "base-map")
                            .put("type", "raster")
                            .put("source", "base-map")
                            .put("minzoom", 0)
                            .put("maxzoom", provider.getMaximumZoom() + 1)));
            return style.toString();
        } catch (JSONException exception) {
            throw new IllegalStateException("Unable to create map style", exception);
        }
    }
}