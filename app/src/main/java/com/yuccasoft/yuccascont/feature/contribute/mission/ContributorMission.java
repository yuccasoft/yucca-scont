package com.yuccasoft.yuccascont.feature.contribute.mission;

public final class ContributorMission {
    private final String id;
    private final int titleResourceId;
    private final int iconResourceId;
    private final int completedSteps;
    private final int totalSteps;
    private final boolean completed;

    public ContributorMission(String id, int titleResourceId, int iconResourceId,
                              int completedSteps, int totalSteps, boolean completed) {
        this.id = id;
        this.titleResourceId = titleResourceId;
        this.iconResourceId = iconResourceId;
        this.completedSteps = completedSteps;
        this.totalSteps = totalSteps;
        this.completed = completed;
    }

    public String getId() {
        return id;
    }

    public int getTitleResourceId() {
        return titleResourceId;
    }

    public int getIconResourceId() {
        return iconResourceId;
    }

    public int getCompletedSteps() {
        return completedSteps;
    }

    public int getTotalSteps() {
        return totalSteps;
    }

    public boolean isCompleted() {
        return completed;
    }
}