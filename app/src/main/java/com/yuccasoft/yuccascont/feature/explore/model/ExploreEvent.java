package com.yuccasoft.yuccascont.feature.explore.model;

public final class ExploreEvent {
    private final String id;
    private final String eventType;
    private final String title;
    private final String description;
    private final String imageUrl;
    private final int imageResourceId;
    private final double ranking;
    private final long createdAtEpochMillis;
    private final EventStatus status;

    public ExploreEvent(String id, String eventType, String title, String description,
                        String imageUrl, int imageResourceId, double ranking,
                        long createdAtEpochMillis, EventStatus status) {
        this.id = id;
        this.eventType = eventType;
        this.title = title;
        this.description = description;
        this.imageUrl = imageUrl;
        this.imageResourceId = imageResourceId;
        this.ranking = ranking;
        this.createdAtEpochMillis = createdAtEpochMillis;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public String getEventType() {
        return eventType;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public int getImageResourceId() {
        return imageResourceId;
    }

    public double getRanking() {
        return ranking;
    }

    public long getCreatedAtEpochMillis() {
        return createdAtEpochMillis;
    }

    public EventStatus getStatus() {
        return status;
    }
}