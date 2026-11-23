package com.yuccasoft.yuccascont.animation;

import java.io.File;
import java.util.Map;
import java.util.concurrent.Future;

public interface AnimationAssetRepository {
    Future<AnimationResult<AnimationCatalog>> loadCatalog();

    Future<AnimationResult<AnimationCatalog>> refreshCatalog();

    Future<AnimationResult<ResolvedAnimationAsset>> resolveAsset(String assetId);

    Future<AnimationResult<File>> getLocalFile(String assetId);

    Future<AnimationResult<Boolean>> isAvailable(String assetId);

    Future<AnimationResult<ResolvedAnimationAsset>> downloadAsset(String assetId);

    Future<AnimationResult<ResolvedAnimationAsset>> preload(String assetId);

    Future<AnimationResult<Map<String, String>>> getMetadata(String assetId);

    void shutdown();
}
