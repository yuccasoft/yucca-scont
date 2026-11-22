package com.yuccasoft.yuccascont.feature.profile.domain;

import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

import java.util.Objects;

public final class Account {
    private final String id;
    private final String name;
    private final String description;
    private final long xp;
    private final int level;
    private final String levelName;
    private final String avatar;
    private final String key;

    public Account(String id, String name, long xp, int level, String levelName,
                   String avatar, String key) {
        this(id, name, "", xp, level, levelName, avatar, key);
    }

    public Account(String id, String name, String description, long xp, int level,
                   String levelName, String avatar, String key) {
        this.id = requireText(id, "id");
        this.name = requireText(name, "name");
        this.description = description == null ? "" : description.trim();
        if (xp < 0) {
            throw new IllegalArgumentException("xp cannot be negative");
        }
        if (level < 0) {
            throw new IllegalArgumentException("level cannot be negative");
        }
        this.xp = xp;
        this.level = level;
        this.levelName = Objects.requireNonNull(levelName, "levelName");
        this.avatar = Objects.requireNonNull(avatar, "avatar");
        this.key = SecurityKeyReference.fromValue(requireText(key, "key")).getValue();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public long getXp() {
        return xp;
    }

    public int getLevel() {
        return level;
    }

    public String getLevelName() {
        return levelName;
    }

    public String getAvatar() {
        return avatar;
    }

    public String getKey() {
        return key;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        return other instanceof Account && id.equals(((Account) other).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value;
    }
}
