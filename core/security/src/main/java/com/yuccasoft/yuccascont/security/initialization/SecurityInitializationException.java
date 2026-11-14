package com.yuccasoft.yuccascont.security.initialization;

import com.yuccasoft.yuccascont.security.exception.SecurityException;

public final class SecurityInitializationException extends Exception {
    private final SecurityException.Code code;

    public SecurityInitializationException(SecurityException exception) {
        super("Security initialization failed", exception);
        this.code = exception.getCode();
    }

    public SecurityException.Code getCode() {
        return code;
    }
}