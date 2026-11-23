package com.yuccasoft.yuccascont.animation;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class LottieJsonValidator {
    public static final long DEFAULT_MAX_BYTES = 5L * 1024L * 1024L;
    private static final int BUFFER_SIZE = 8192;

    private final long maxBytes;

    public LottieJsonValidator() {
        this(DEFAULT_MAX_BYTES);
    }

    public LottieJsonValidator(long maxBytes) {
        if (maxBytes <= 0) {
            throw new IllegalArgumentException("maxBytes must be greater than zero");
        }
        this.maxBytes = maxBytes;
    }

    public AnimationResult<File> validate(File file) {
        Objects.requireNonNull(file, "file");
        if (!file.isFile()) {
            return AnimationResult.failure(AnimationErrorCode.MISSING_ASSET,
                    "Lottie animation file is missing");
        }
        try (InputStream input = new FileInputStream(file)) {
            byte[] bytes = readBounded(input);
            AnimationResult<File> validation = validateJson(bytes, file);
            if (validation.isFailure()) {
                return validation;
            }
            if (Thread.currentThread().isInterrupted()) {
                return AnimationResult.failure(AnimationErrorCode.CANCELLED,
                        "Lottie validation was cancelled");
            }
            return AnimationResult.success(file);
        } catch (TooLargeIOException exception) {
            return AnimationResult.failure(AnimationErrorCode.TOO_LARGE,
                    "Lottie animation exceeds maximum size");
        } catch (IOException exception) {
            if (Thread.currentThread().isInterrupted()) {
                return AnimationResult.failure(AnimationErrorCode.CANCELLED,
                        "Lottie validation was cancelled");
            }
            return AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                    "Unable to read Lottie animation");
        }
    }

    private byte[] readBounded(InputStream input) throws IOException {
        ByteArrayOutputStream output = new ByteArrayOutputStream(BUFFER_SIZE);
        byte[] buffer = new byte[BUFFER_SIZE];
        long bytesRead = 0;
        int count;
        while ((count = input.read(buffer)) != -1) {
            if (Thread.currentThread().isInterrupted()) {
                throw new IOException("Validation interrupted");
            }
            bytesRead += count;
            if (bytesRead > maxBytes) {
                throw new TooLargeIOException();
            }
            output.write(buffer, 0, count);
        }
        return output.toByteArray();
    }

    private AnimationResult<File> validateJson(byte[] bytes, File file) {
        final JSONObject root;
        try {
            root = new JSONObject(new String(bytes, StandardCharsets.UTF_8));
        } catch (JSONException exception) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_JSON,
                    "Lottie animation JSON is invalid");
        }
        try {
            Object version = root.get("v");
            if (!(version instanceof String) && !(version instanceof Number)) {
                return AnimationResult.failure(AnimationErrorCode.INVALID_JSON,
                        "Lottie version must be string-like");
            }
            if (!isNumber(root.get("w")) || !isNumber(root.get("h"))
                    || !isNumber(root.get("ip")) || !isNumber(root.get("op"))) {
                return AnimationResult.failure(AnimationErrorCode.INVALID_JSON,
                        "Lottie animation dimensions and frame range must be numeric");
            }
            JSONArray layers = root.getJSONArray("layers");
            if (layers == null) {
                return AnimationResult.failure(AnimationErrorCode.INVALID_JSON,
                        "Lottie layers must be an array");
            }
            return AnimationResult.success(file);
        } catch (JSONException exception) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_JSON,
                    "Lottie animation is missing required fields");
        }
    }

    private static boolean isNumber(Object value) {
        return value instanceof Number && (!(value instanceof Double)
                || !((Double) value).isNaN() && !((Double) value).isInfinite());
    }

    private static final class TooLargeIOException extends IOException {
        private TooLargeIOException() {
            super("Lottie animation exceeds maximum size");
        }
    }
}
