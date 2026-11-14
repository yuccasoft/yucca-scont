package com.yuccasoft.yuccascont.feature.explore.presentation.map;

public final class OpenStreetMapProvider implements MapProvider {
    public static final String TILE_URL_TEMPLATE =
            "https://tile.openstreetmap.org/{z}/{x}/{y}.png";
    public static final String ATTRIBUTION = "© OpenStreetMap contributors";

    @Override
    public String getTileUrlTemplate() {
        return TILE_URL_TEMPLATE;
    }

    @Override
    public String getAttribution() {
        return ATTRIBUTION;
    }

    @Override
    public String getAttributionUrl() {
        return "https://www.openstreetmap.org/copyright";
    }

    @Override
    public int getTileSize() {
        return 256;
    }

    @Override
    public int getMaximumZoom() {
        return 19;
    }
}