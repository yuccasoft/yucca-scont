package com.yuccasoft.yuccascont.feature.explore.presentation.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

public class MapConfigurationTest {
    @Test
    public void defaultConfigurationBuildsOpenStreetMapRasterStyle() throws Exception {
        MapConfiguration configuration = new MapConfiguration();
        JSONObject style = new JSONObject(configuration.createStyleJson());
        JSONObject source = style.getJSONObject("sources").getJSONObject("base-map");
        JSONArray tiles = source.getJSONArray("tiles");

        assertEquals(8, style.getInt("version"));
        assertEquals("raster", source.getString("type"));
        assertEquals(OpenStreetMapProvider.TILE_URL_TEMPLATE, tiles.getString(0));
        assertEquals(OpenStreetMapProvider.ATTRIBUTION, source.getString("attribution"));
        assertEquals(256, source.getInt("tileSize"));
    }

    @Test
    public void configurationAcceptsAReplacementProvider() throws Exception {
        MapProvider provider = new MapProvider() {
            @Override
            public String getTileUrlTemplate() {
                return "https://maps.example.test/{z}/{x}/{y}.png";
            }

            @Override
            public String getAttribution() {
                return "Example map data";
            }

            @Override
            public String getAttributionUrl() {
                return "https://maps.example.test/terms";
            }

            @Override
            public int getTileSize() {
                return 512;
            }

            @Override
            public int getMaximumZoom() {
                return 18;
            }
        };

        JSONObject source = new JSONObject(new MapConfiguration(provider).createStyleJson())
                .getJSONObject("sources").getJSONObject("base-map");

        assertTrue(source.getJSONArray("tiles").getString(0).contains("maps.example.test"));
        assertEquals("Example map data", source.getString("attribution"));
        assertEquals(512, source.getInt("tileSize"));
    }

    @Test
    public void configurationRejectsMissingProvider() {
        try {
            new MapConfiguration(null);
            fail("Expected a missing provider to be rejected");
        } catch (IllegalArgumentException expected) {
            assertEquals("Map provider is required", expected.getMessage());
        }
    }
}