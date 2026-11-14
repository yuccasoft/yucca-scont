package com.yuccasoft.yuccascont.feature.business.model;

public final class CommunitySummary {
    private final String id;
    private final String name;
    private final String description;
    private final String logoUrl;
    private final int logoResourceId;

    public CommunitySummary(String id, String name, String description, String logoUrl,
                            int logoResourceId) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.logoUrl = logoUrl;
        this.logoResourceId = logoResourceId;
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

    public String getLogoUrl() {
        return logoUrl;
    }

    public int getLogoResourceId() {
        return logoResourceId;
    }
}