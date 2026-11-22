package com.yuccasoft.yuccascont.feature.profile.domain;

import java.util.Objects;

public final class UpdateAccountRequest {
    private final String accountId;
    private final String name;
    private final String description;
    private final long xp;
    private final int level;
    private final String levelName;
    private final String avatar;
    private final boolean descriptionProvided;

    public UpdateAccountRequest(String accountId, String name, long xp, int level,
                                String levelName, String avatar) {
        this(accountId, name, null, false, xp, level, levelName, avatar);
    }

    public UpdateAccountRequest(String accountId, String name, String description,
                                long xp, int level, String levelName, String avatar) {
        this(accountId, name, description, true, xp, level, levelName, avatar);
    }

    private UpdateAccountRequest(String accountId, String name, String description,
                                 boolean descriptionProvided, long xp, int level,
                                 String levelName, String avatar) {
        if (accountId == null || accountId.trim().isEmpty()) {
            throw new IllegalArgumentException("accountId is required");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("name is required");
        }
        if (xp < 0 || level < 0) {
            throw new IllegalArgumentException("progress cannot be negative");
        }
        this.accountId = accountId;
        this.name = name;
        this.description = description == null ? "" : description.trim();
        this.xp = xp;
        this.level = level;
        this.levelName = Objects.requireNonNull(levelName, "levelName");
        this.avatar = Objects.requireNonNull(avatar, "avatar");
        this.descriptionProvided = descriptionProvided;
    }

    public String getAccountId() { return accountId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public long getXp() { return xp; }
    public int getLevel() { return level; }
    public String getLevelName() { return levelName; }
    public String getAvatar() { return avatar; }
    public boolean hasDescription() { return descriptionProvided; }
}
