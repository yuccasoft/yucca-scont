package com.yuccasoft.yuccascont.presentation.queue.domain;

import java.util.Objects;

public final class PresentationQueueItem {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    private final String id;
    private final PresentationType type;
    private final PresentationStatus status;
    private final String accountScope;
    private final String destination;
    private final String payload;
    private final String animationId;
    private final int priority;
    private final long createdAt;
    private final Long expiresAt;
    private final Long completedAt;
    private final int schemaVersion;
    private final String deduplicationKey;
    private final boolean acknowledgementRequired;
    private final boolean autoComplete;
    private final int maxRetries;
    private final int retryCount;
    private final boolean badge;

    public PresentationQueueItem(String id, PresentationType type, PresentationStatus status,
                                 String accountScope, String destination, String payload,
                                 String animationId, int priority, long createdAt, Long expiresAt,
                                 Long completedAt, int schemaVersion, String deduplicationKey,
                                 boolean acknowledgementRequired, boolean autoComplete,
                                 int maxRetries, int retryCount, boolean badge) {
        this.id = requireText(id, "id");
        this.type = Objects.requireNonNull(type, "type");
        this.status = Objects.requireNonNull(status, "status");
        this.accountScope = nullableText(accountScope, "accountScope");
        this.destination = nullableText(destination, "destination");
        this.payload = Objects.requireNonNull(payload, "payload");
        this.animationId = nullableText(animationId, "animationId");
        this.priority = priority;
        this.createdAt = requireNonNegative(createdAt, "createdAt");
        this.expiresAt = requireOptionalNonNegative(expiresAt, "expiresAt");
        this.completedAt = requireOptionalNonNegative(completedAt, "completedAt");
        this.schemaVersion = schemaVersion;
        this.deduplicationKey = nullableText(deduplicationKey, "deduplicationKey");
        this.acknowledgementRequired = acknowledgementRequired;
        this.autoComplete = autoComplete;
        this.maxRetries = requireNonNegative(maxRetries, "maxRetries");
        this.retryCount = requireNonNegative(retryCount, "retryCount");
        this.badge = badge;
        if (retryCount > maxRetries) {
            throw new IllegalArgumentException("retryCount cannot exceed maxRetries");
        }
    }

    public String getId() { return id; }
    public PresentationType getType() { return type; }
    public PresentationStatus getStatus() { return status; }
    public String getAccountScope() { return accountScope; }
    public String getDestination() { return destination; }
    public String getPayload() { return payload; }
    public String getAnimationId() { return animationId; }
    public int getPriority() { return priority; }
    public long getCreatedAt() { return createdAt; }
    public Long getExpiresAt() { return expiresAt; }
    public Long getCompletedAt() { return completedAt; }
    public int getSchemaVersion() { return schemaVersion; }
    public String getDeduplicationKey() { return deduplicationKey; }
    public boolean isAcknowledgementRequired() { return acknowledgementRequired; }
    public boolean isAutoComplete() { return autoComplete; }
    public int getMaxRetries() { return maxRetries; }
    public int getRetryCount() { return retryCount; }
    public boolean shouldBadge() { return badge; }

    public boolean isTerminal() {
        return status == PresentationStatus.COMPLETED
                || status == PresentationStatus.FAILED
                || status == PresentationStatus.CANCELLED;
    }

    public PresentationQueueItem withStatus(PresentationStatus newStatus, Long terminalAt) {
        return new PresentationQueueItem(id, type, Objects.requireNonNull(newStatus, "newStatus"),
                accountScope, destination, payload, animationId, priority, createdAt, expiresAt,
                terminalAt, schemaVersion, deduplicationKey, acknowledgementRequired,
                autoComplete, maxRetries, retryCount, badge);
    }

    public PresentationQueueItem withRetry() {
        if (retryCount >= maxRetries) {
            throw new IllegalStateException("Presentation has exhausted retries: " + id);
        }
        return new PresentationQueueItem(id, type, PresentationStatus.PENDING, accountScope,
                destination, payload, animationId, priority, createdAt, expiresAt, null,
                schemaVersion, deduplicationKey, acknowledgementRequired, autoComplete,
                maxRetries, retryCount + 1, badge);
    }

    @Override
    public boolean equals(Object other) {
        return this == other || other instanceof PresentationQueueItem
                && id.equals(((PresentationQueueItem) other).id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    private static String nullableText(String value, String field) {
        return value == null ? null : requireText(value, field);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value;
    }

    private static int requireNonNegative(int value, String field) {
        if (value < 0) {
            throw new IllegalArgumentException(field + " cannot be negative");
        }
        return value;
    }

    private static long requireNonNegative(long value, String field) {
        if (value < 0) {
            throw new IllegalArgumentException(field + " cannot be negative");
        }
        return value;
    }

    private static Long requireOptionalNonNegative(Long value, String field) {
        return value == null ? null : requireNonNegative(value, field);
    }
}
