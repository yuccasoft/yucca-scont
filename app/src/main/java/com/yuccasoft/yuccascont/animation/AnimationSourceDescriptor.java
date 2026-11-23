package com.yuccasoft.yuccascont.animation;

import java.util.Objects;

public final class AnimationSourceDescriptor {
    private final AnimationSource source;
    private final String assetPath;

    private AnimationSourceDescriptor(AnimationSource source, String assetPath) {
        this.source = Objects.requireNonNull(source, "source");
        this.assetPath = assetPath;
    }

    public static AnimationSourceDescriptor bundled(String assetPath) {
        requireText(assetPath, "assetPath");
        return new AnimationSourceDescriptor(AnimationSource.BUNDLED, assetPath);
    }

    public static AnimationSourceDescriptor downloaded() {
        return new AnimationSourceDescriptor(AnimationSource.DOWNLOADED, null);
    }

    public AnimationSource getSource() {
        return source;
    }

    public String getAssetPath() {
        return assetPath;
    }

    public boolean hasAssetPath() {
        return assetPath != null;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value;
    }
}
