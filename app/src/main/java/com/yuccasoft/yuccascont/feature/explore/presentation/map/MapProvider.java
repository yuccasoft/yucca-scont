package com.yuccasoft.yuccascont.feature.explore.presentation.map;

public interface MapProvider {
    String getTileUrlTemplate();

    String getAttribution();

    String getAttributionUrl();

    int getTileSize();

    int getMaximumZoom();
}