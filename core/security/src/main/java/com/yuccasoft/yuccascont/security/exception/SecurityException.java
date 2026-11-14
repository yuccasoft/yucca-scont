package com.yuccasoft.yuccascont.security.exception;

public final class SecurityException extends Exception {
    public enum Code {
        KEY_NOT_FOUND,
        KEY_UNAVAILABLE,
        KEY_INVALIDATED,
        CERTIFICATE_INVALID,
        ISSUER_UNAVAILABLE,
        OPERATION_UNAVAILABLE,
        INITIALIZATION_FAILED
    }

    private final Code code;

    public SecurityException(Code code, String message) {
        super(message);
        this.code = code;
    }

    public SecurityException(Code code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public Code getCode() {
        return code;
    }
}