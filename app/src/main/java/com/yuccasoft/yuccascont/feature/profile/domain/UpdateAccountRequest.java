package com.yuccasoft.yuccascont.feature.profile.domain;

import java.util.Objects;

public final class UpdateAccountRequest {
    private final String accountId;
    private final String name;
    private final long xp;
    private final int level;
    private final String levelName;
    private final String avatar;

    public UpdateAccountRequest(String accountId, String name, long xp, int level,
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
        this.xp = xp;
        this.level = level;
        this.levelName = Objects.requireNonNull(levelName, "levelName");
        this.avatar = Objects.requireNonNull(avatar, "avatar");
    }

    public String getAccountId() { return accountId; }
    public String getName() { return name; }
    public long getXp() { return xp; }
    public int getLevel() { return level; }
    public String getLevelName() { return levelName; }
    public String getAvatar() { return avatar; }
}
