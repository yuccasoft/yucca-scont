package com.yuccasoft.yuccascont.animation;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;

public final class AnimationChecksumVerifier {
    private static final int BUFFER_SIZE = 8192;

    public AnimationResult<String> calculate(File file) {
        Objects.requireNonNull(file, "file");
        if (!file.isFile()) {
            return AnimationResult.failure(AnimationErrorCode.MISSING_ASSET,
                    "Animation file is missing");
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream input = new FileInputStream(file)) {
                byte[] buffer = new byte[BUFFER_SIZE];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    if (Thread.currentThread().isInterrupted()) {
                        return AnimationResult.failure(AnimationErrorCode.CANCELLED,
                                "Animation checksum verification was cancelled");
                    }
                    digest.update(buffer, 0, count);
                }
            }
            return AnimationResult.success(toHex(digest.digest()));
        } catch (NoSuchAlgorithmException exception) {
            return AnimationResult.failure(AnimationErrorCode.UNSUPPORTED_FEATURE,
                    "SHA-256 is unavailable");
        } catch (IOException exception) {
            if (Thread.currentThread().isInterrupted()) {
                return AnimationResult.failure(AnimationErrorCode.CANCELLED,
                        "Animation checksum verification was cancelled");
            }
            return AnimationResult.failure(AnimationErrorCode.DOWNLOAD_FAILED,
                    "Unable to read animation for checksum verification");
        }
    }

    public AnimationResult<File> verify(File file, String expectedSha256) {
        Objects.requireNonNull(expectedSha256, "expectedSha256");
        AnimationResult<String> calculated = calculate(file);
        if (calculated.isFailure()) {
            return AnimationResult.failure(calculated.getErrorCode(),
                    calculated.getErrorMessage());
        }
        if (!expectedSha256.equalsIgnoreCase(calculated.getValue())) {
            return AnimationResult.failure(AnimationErrorCode.INVALID_CHECKSUM,
                    "Animation SHA-256 checksum does not match");
        }
        return AnimationResult.success(file);
    }

    private static String toHex(byte[] bytes) {
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            result.append(String.format("%02x", value & 0xff));
        }
        return result.toString();
    }
}
