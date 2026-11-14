package com.yuccasoft.yuccascont.feature.contribute.profile;

public final class ContributorSummary {
    private final String displayName;
    private final String avatarUrl;
    private final String rankName;
    private final int contributorLevel;
    private final String nextGoalTitle;
    private final int currentProgress;
    private final int targetProgress;

    public ContributorSummary(String displayName, String avatarUrl, String rankName,
                              int contributorLevel, String nextGoalTitle,
                              int currentProgress, int targetProgress) {
        this.displayName = displayName;
        this.avatarUrl = avatarUrl;
        this.rankName = rankName;
        this.contributorLevel = contributorLevel;
        this.nextGoalTitle = nextGoalTitle;
        this.currentProgress = currentProgress;
        this.targetProgress = targetProgress;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }

    public String getRankName() {
        return rankName;
    }

    public int getContributorLevel() {
        return contributorLevel;
    }

    public String getNextGoalTitle() {
        return nextGoalTitle;
    }

    public int getCurrentProgress() {
        return currentProgress;
    }

    public int getTargetProgress() {
        return targetProgress;
    }
}