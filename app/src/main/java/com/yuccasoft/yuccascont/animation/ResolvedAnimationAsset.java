package com.yuccasoft.yuccascont.animation;

import java.io.File;
import java.util.Map;
import java.util.Objects;

public final class ResolvedAnimationAsset {
    private final AnimationAsset asset;
    private final AnimationInput input;
    private final File localFile;

    public ResolvedAnimationAsset(AnimationAsset asset, AnimationInput input, File localFile) {
        this.asset = Objects.requireNonNull(asset, "asset");
        this.input = Objects.requireNonNull(input, "input");
        this.localFile = localFile;
    }

    public AnimationAsset getAsset() {
        return asset;
    }

    public String getId() {
        return asset.getId();
    }

    public int getVersion() {
        return asset.getVersion();
    }

    public AnimationFormat getFormat() {
        return asset.getFormat();
    }

    public AnimationSource getSource() {
        return asset.getSource();
    }

    public Map<String, String> getMetadata() {
        return asset.getMetadata();
    }

    public AnimationInput getInput() {
        return input;
    }

    public File getLocalFile() {
        return localFile;
    }

    public boolean hasLocalFile() {
        return localFile != null;
    }
}
