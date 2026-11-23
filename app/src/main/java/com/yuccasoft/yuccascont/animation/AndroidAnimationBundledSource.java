package com.yuccasoft.yuccascont.animation;

import android.content.Context;
import android.content.res.AssetManager;

import java.io.ByteArrayOutputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class AndroidAnimationBundledSource implements AnimationBundledSource {
    private static final int BUFFER_SIZE = 8192;

    private final AssetManager assetManager;

    public AndroidAnimationBundledSource(Context context) {
        Objects.requireNonNull(context, "context");
        assetManager = context.getApplicationContext().getAssets();
    }

    @Override
    public AnimationResult<InputStream> open(String assetPath) {
        try {
            return AnimationResult.success(assetManager.open(requirePath(assetPath)));
        } catch (FileNotFoundException exception) {
            return AnimationResult.failure(AnimationErrorCode.MISSING_ASSET,
                    "Bundled animation asset is missing: " + assetPath);
        } catch (IOException exception) {
            return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                    "Unable to open bundled animation asset");
        } catch (IllegalArgumentException exception) {
            return AnimationResult.failure(AnimationErrorCode.MISSING_ASSET,
                    exception.getMessage());
        }
    }

    @Override
    public AnimationResult<String> readAllText(String assetPath) {
        AnimationResult<InputStream> opened = open(assetPath);
        if (opened.isFailure()) {
            return AnimationResult.failure(opened.getErrorCode(), opened.getErrorMessage());
        }
        try (InputStream input = opened.getValue();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[BUFFER_SIZE];
            int count;
            while ((count = input.read(buffer)) != -1) {
                if (Thread.currentThread().isInterrupted()) {
                    return AnimationResult.failure(AnimationErrorCode.CANCELLED,
                            "Bundled animation read was cancelled");
                }
                output.write(buffer, 0, count);
            }
            return AnimationResult.success(new String(output.toByteArray(), StandardCharsets.UTF_8));
        } catch (IOException exception) {
            return AnimationResult.failure(AnimationErrorCode.STORAGE_FAILED,
                    "Unable to read bundled animation asset");
        }
    }

    private static String requirePath(String assetPath) {
        if (assetPath == null || assetPath.trim().isEmpty()) {
            throw new IllegalArgumentException("Bundled animation asset path is missing");
        }
        return assetPath;
    }
}
