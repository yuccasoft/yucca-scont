package com.yuccasoft.yuccascont.notification;

import com.yuccasoft.yuccascont.security.exception.SecurityException;

public final class SecurityErrorRecord {
    public enum Status {
        ACTIVE,
        RESOLVED,
        DISMISSED
    }

    private final String id;
    private final SecurityException.Code errorCode;
    private final String category;
    private final String title;
    private final String description;
    private final long occurredAt;
    private final long resolvedAt;
    private final Status status;
    private final String recommendedAction;

    public SecurityErrorRecord(String id, SecurityException.Code errorCode, String category,
                               String title, String description, long occurredAt,
                               long resolvedAt, Status status, String recommendedAction) {
        this.id = id;
        this.errorCode = errorCode;
        this.category = category;
        this.title = title;
        this.description = description;
        this.occurredAt = occurredAt;
        this.resolvedAt = resolvedAt;
        this.status = status;
        this.recommendedAction = recommendedAction;
    }

    public String getId() { return id; }
    public SecurityException.Code getErrorCode() { return errorCode; }
    public String getCategory() { return category; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public long getOccurredAt() { return occurredAt; }
    public long getResolvedAt() { return resolvedAt; }
    public Status getStatus() { return status; }
    public String getRecommendedAction() { return recommendedAction; }

    public SecurityErrorRecord withStatus(Status nextStatus, long resolutionTimestamp) {
        return new SecurityErrorRecord(id, errorCode, category, title, description,
                occurredAt, resolutionTimestamp, nextStatus, recommendedAction);
    }
}