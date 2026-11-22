package com.yuccasoft.yuccascont.feature.profile.domain;

import java.util.Objects;

public final class CreateAccountRequest {
    private final String name;
    private final String levelName;
    private final String avatar;

    public CreateAccountRequest(String name, String levelName, String avatar) {
        this.name = requireText(name, "name");
        this.levelName = Objects.requireNonNull(levelName, "levelName");
        this.avatar = Objects.requireNonNull(avatar, "avatar");
    }

    public String getName() {
        return name;
    }

    public String getLevelName() {
        return levelName;
    }

    public String getAvatar() {
        return avatar;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value;
    }
}
