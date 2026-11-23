package com.yuccasoft.yuccascont.presentation.queue.api;

import java.util.Objects;

public final class PresentationOperationResult<T> {
    private final T value;
    private final String error;

    private PresentationOperationResult(T value, String error) {
        this.value = value;
        this.error = error;
    }

    public static <T> PresentationOperationResult<T> success(T value) {
        return new PresentationOperationResult<>(Objects.requireNonNull(value, "value"), null);
    }

    public static <T> PresentationOperationResult<T> failure(String error) {
        return new PresentationOperationResult<>(null,
                Objects.requireNonNull(error, "error"));
    }

    public boolean isSuccess() {
        return error == null;
    }

    public T getValue() {
        return value;
    }

    public String getError() {
        return error == null ? "" : error;
    }
}
