package com.yuccasoft.yuccascont.animation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AnimationCatalog {
    public static final int SCHEMA_VERSION = 1;

    private final int schemaVersion;
    private final List<AnimationAsset> assets;
    private final Map<String, AnimationAsset> assetsById;

    public AnimationCatalog(int schemaVersion, List<AnimationAsset> assets) {
        if (schemaVersion != SCHEMA_VERSION) {
            throw new IllegalArgumentException("unsupported catalog schema version: " + schemaVersion);
        }
        this.schemaVersion = schemaVersion;
        List<AnimationAsset> copy = assets == null
                ? new ArrayList<>() : new ArrayList<>(assets);
        Map<String, AnimationAsset> index = new LinkedHashMap<>();
        for (AnimationAsset asset : copy) {
            if (asset == null) {
                throw new IllegalArgumentException("catalog assets cannot contain null");
            }
            AnimationAsset previous = index.put(asset.getId(), asset);
            if (previous != null) {
                throw new IllegalArgumentException("duplicate animation asset id: " + asset.getId());
            }
        }
        this.assets = Collections.unmodifiableList(copy);
        this.assetsById = Collections.unmodifiableMap(index);
    }

    public int getSchemaVersion() {
        return schemaVersion;
    }

    public List<AnimationAsset> getAssets() {
        return assets;
    }

    public AnimationAsset getAsset(String id) {
        return assetsById.get(id);
    }
}
