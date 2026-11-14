package com.yuccasoft.yuccascont.feature.contribute.action;

public final class ContributionAction {
    private final String code;
    private final int titleResourceId;
    private final int iconResourceId;
    private final boolean enabled;
    private final boolean moreAction;
    private final int sortOrder;

    public ContributionAction(String code, int titleResourceId, int iconResourceId,
                              boolean enabled, boolean moreAction, int sortOrder) {
        this.code = code;
        this.titleResourceId = titleResourceId;
        this.iconResourceId = iconResourceId;
        this.enabled = enabled;
        this.moreAction = moreAction;
        this.sortOrder = sortOrder;
    }

    public String getCode() {
        return code;
    }

    public int getTitleResourceId() {
        return titleResourceId;
    }

    public int getIconResourceId() {
        return iconResourceId;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public boolean isMoreAction() {
        return moreAction;
    }

    public int getSortOrder() {
        return sortOrder;
    }
}