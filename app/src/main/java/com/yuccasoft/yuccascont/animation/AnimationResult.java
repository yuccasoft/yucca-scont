package com.yuccasoft.yuccascont.animation;

import java.util.Objects;

public final class AnimationResult<T> {
    private final T value;
    private final AnimationErrorCode errorCode;
    private final String errorMessage;

    private AnimationResult(T value, AnimationErrorCode errorCode, String errorMessage) {
        this.value = value;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }

    public static <T> AnimationResult<T> success(T value) {
        return new AnimationResult<>(Objects.requireNonNull(value, "value"), null, "");
    }

    public static <T> AnimationResult<T> failure(AnimationErrorCode errorCode, String errorMessage) {
        return new AnimationResult<>(null, Objects.requireNonNull(errorCode, "errorCode"),
                requireMessage(errorMessage));
    }

    public boolean isSuccess() {
        return errorCode == null;
    }

    public boolean isFailure() {
        return !isSuccess();
    }

    public T getValue() {
        return value;
    }

    public AnimationErrorCode getErrorCode() {
        return errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    private static String requireMessage(String errorMessage) {
        if (errorMessage == null || errorMessage.trim().isEmpty()) {
            throw new IllegalArgumentException("errorMessage is required");
        }
        return errorMessage;
    }
}
