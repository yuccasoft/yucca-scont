package com.yuccasoft.yuccascont.main;

import com.yuccasoft.yuccascont.R;

public enum MainSection {
    EXPLORE(R.id.nav_explore, R.string.nav_explore, R.layout.sheet_section_explore),
    PROFILE(R.id.nav_profile, R.string.nav_profile, R.layout.sheet_section_profile),
    CONTRIBUTE(R.id.nav_contribute, R.string.nav_contribute, R.layout.sheet_section_contribute),
    BUSINESS(R.id.nav_business, R.string.nav_business, R.layout.sheet_section_business);

    private final int navigationItemId;
    private final int titleResourceId;
    private final int layoutResourceId;

    MainSection(int navigationItemId, int titleResourceId, int layoutResourceId) {
        this.navigationItemId = navigationItemId;
        this.titleResourceId = titleResourceId;
        this.layoutResourceId = layoutResourceId;
    }

    public int getNavigationItemId() {
        return navigationItemId;
    }

    public int getTitleResourceId() {
        return titleResourceId;
    }

    public int getLayoutResourceId() {
        return layoutResourceId;
    }

    public static MainSection fromNavigationItemId(int itemId) {
        for (MainSection section : values()) {
            if (section.navigationItemId == itemId) {
                return section;
            }
        }
        return null;
    }

    public static MainSection fromName(String name) {
        if (name == null) {
            return EXPLORE;
        }
        try {
            return valueOf(name);
        } catch (IllegalArgumentException ignored) {
            return EXPLORE;
        }
    }
}