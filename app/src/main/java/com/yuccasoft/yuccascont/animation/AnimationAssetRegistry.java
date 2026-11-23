package com.yuccasoft.yuccascont.animation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class AnimationAssetRegistry {
    private final Map<String, AnimationAsset> assetsById;

    public AnimationAssetRegistry() {
        this.assetsById = new LinkedHashMap<>();
    }

    public static AnimationResult<AnimationAssetRegistry> merge(AnimationCatalog bundledCatalog,
                                                                 AnimationCatalog downloadedCatalog) {
        if (bundledCatalog == null || downloadedCatalog == null) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                    "Bundled and downloaded catalogs are required");
        }
        for (AnimationAsset asset : bundledCatalog.getAssets()) {
            if (asset.getSource() != AnimationSource.BUNDLED) {
                return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                        "Bundled catalog contains a downloaded asset: " + asset.getId());
            }
        }
        for (AnimationAsset asset : downloadedCatalog.getAssets()) {
            if (asset.getSource() != AnimationSource.DOWNLOADED) {
                return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                        "Downloaded catalog contains a bundled asset: " + asset.getId());
            }
        }
        AnimationAssetRegistry registry = new AnimationAssetRegistry();
        AnimationResult<List<AnimationAsset>> bundledResult = registry.registerAll(
                bundledCatalog.getAssets());
        if (bundledResult.isFailure()) {
            return AnimationResult.failure(bundledResult.getErrorCode(),
                    bundledResult.getErrorMessage());
        }
        for (AnimationAsset asset : downloadedCatalog.getAssets()) {
            AnimationResult<AnimationAsset> result = registry.register(asset);
            if (result.isFailure()) {
                return AnimationResult.failure(result.getErrorCode(), result.getErrorMessage());
            }
        }
        return AnimationResult.success(registry);
    }

    public synchronized AnimationResult<AnimationAsset> register(AnimationAsset asset) {
        if (asset == null) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                    "Animation asset is required");
        }
        if (assetsById.containsKey(asset.getId())) {
            return AnimationResult.failure(AnimationErrorCode.COLLISION,
                    "Animation asset id already registered: " + asset.getId());
        }
        assetsById.put(asset.getId(), asset);
        return AnimationResult.success(asset);
    }

    public synchronized AnimationResult<List<AnimationAsset>> registerAll(
            List<AnimationAsset> assets) {
        if (assets == null) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                    "Animation assets are required");
        }
        Map<String, AnimationAsset> additions = new LinkedHashMap<>();
        for (AnimationAsset asset : assets) {
            if (asset == null) {
                return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                        "Animation assets cannot contain null");
            }
            if (assetsById.containsKey(asset.getId()) || additions.containsKey(asset.getId())) {
                return AnimationResult.failure(AnimationErrorCode.COLLISION,
                        "Animation asset id already registered: " + asset.getId());
            }
            additions.put(asset.getId(), asset);
        }
        assetsById.putAll(additions);
        return AnimationResult.success(new ArrayList<>(additions.values()));
    }

    public synchronized AnimationResult<AnimationAsset> find(String id) {
        AnimationAsset asset = assetsById.get(id);
        if (asset == null) {
            return AnimationResult.failure(AnimationErrorCode.UNKNOWN_ID,
                    "Unknown animation asset id: " + id);
        }
        return AnimationResult.success(asset);
    }

    public synchronized List<AnimationAsset> getAssets() {
        return Collections.unmodifiableList(new ArrayList<>(assetsById.values()));
    }

    public synchronized int size() {
        return assetsById.size();
    }
}
