package com.yuccasoft.yuccascont.security.key;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public final class SecurityKeyReference {
    private static final String PREFIX = "skr_";
    private static final String VALID_PATTERN = "skr_[0-9a-f]{64}";

    private final String value;

    public static SecurityKeyReference create() {
        return fromValue(PREFIX + sha256(UUID.randomUUID().toString()));
    }

    public static SecurityKeyReference fromAccountSeed(String accountSeed) {
        Objects.requireNonNull(accountSeed, "accountSeed");
        return fromValue(PREFIX + sha256(accountSeed));
    }

    public static SecurityKeyReference fromValue(String value) {
        if (value == null || !value.matches(VALID_PATTERN)) {
            throw new IllegalArgumentException("Invalid security key reference");
        }
        return new SecurityKeyReference(value);
    }

    private SecurityKeyReference(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public String toScopedHash() {
        return sha256(value);
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return other instanceof SecurityKeyReference
                && value.equals(((SecurityKeyReference) other).value);
    }

    @Override
    public int hashCode() {
        return value.hashCode();
    }

    @Override
    public String toString() {
        return value;
    }

    private static String sha256(String input) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(digest.length * 2);
            for (byte current : digest) {
                result.append(String.format(Locale.ROOT, "%02x", current & 0xff));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required", exception);
        }
    }
}
