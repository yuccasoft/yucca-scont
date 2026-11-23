package com.yuccasoft.yuccascont.animation;

import android.content.Context;
import android.content.SharedPreferences;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Objects;

public final class AnimationAssetConfiguration {
    static final String PREFERENCES = "yucca_animation_assets";
    static final String CATALOG_URL = "catalog_url";

    private final SharedPreferences preferences;

    public AnimationAssetConfiguration(Context context) {
        Objects.requireNonNull(context, "context");
        preferences = context.getApplicationContext().getSharedPreferences(
                PREFERENCES, Context.MODE_PRIVATE);
    }

    public AnimationResult<URI> getCatalogUrl() {
        String configured = preferences.getString(CATALOG_URL, null);
        return configured == null ? AnimationResult.failure(AnimationErrorCode.MISSING_ASSET,
                "Animation catalog URL is not configured") : validateCatalogUrl(configured);
    }

    public AnimationResult<URI> setCatalogUrl(String catalogUrl) {
        AnimationResult<URI> validated = validateCatalogUrl(catalogUrl);
        if (validated.isFailure()) {
            return validated;
        }
        if (!preferences.edit().putString(CATALOG_URL, catalogUrl).commit()) {
            return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                    "Unable to save animation catalog URL");
        }
        return validated;
    }

    private static AnimationResult<URI> validateCatalogUrl(String catalogUrl) {
        if (catalogUrl == null || catalogUrl.trim().isEmpty()) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                    "Animation catalog URL is required");
        }
        final URI uri;
        try {
            uri = new URI(catalogUrl);
        } catch (URISyntaxException exception) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                    "Animation catalog URL is invalid");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_CATALOG,
                    "Animation catalog URL must use HTTPS");
        }
        return AnimationResult.success(uri);
    }
}
