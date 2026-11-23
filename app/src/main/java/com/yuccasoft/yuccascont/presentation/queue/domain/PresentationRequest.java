package com.yuccasoft.yuccascont.presentation.queue.domain;

import java.util.Objects;
import java.util.UUID;

public final class PresentationRequest {
    private final String id;
    private final String accountScope;
    private final String destination;
    private final String payload;
    private final String animationId;
    private final int priority;
    private final long createdAt;
    private final Long expiresAt;
    private final int schemaVersion;
    private final String deduplicationKey;
    private final boolean acknowledgementRequired;
    private final boolean autoComplete;
    private final int maxRetries;
    private final boolean badge;
    private final PresentationType type;

    private PresentationRequest(Builder builder, PresentationIdFactory idFactory,
                                PresentationTimeSource timeSource) {
        type = builder.type;
        id = requireText(idFactory.createId(), "id");
        accountScope = nullableText(builder.accountScope, "accountScope");
        destination = nullableText(builder.destination, "destination");
        payload = Objects.requireNonNull(builder.payload, "payload");
        animationId = nullableText(builder.animationId, "animationId");
        priority = builder.priority;
        createdAt = timeSource.currentTimeMillis();
        expiresAt = builder.expiresAt;
        schemaVersion = PresentationQueueItem.CURRENT_SCHEMA_VERSION;
        deduplicationKey = nullableText(builder.deduplicationKey, "deduplicationKey");
        acknowledgementRequired = builder.acknowledgementRequired;
        autoComplete = builder.autoComplete;
        maxRetries = requireNonNegative(builder.maxRetries, "maxRetries");
        badge = builder.badge;
        if (type == PresentationType.ACTION) {
            requireText(accountScope, "accountScope");
            requireText(destination, "destination");
        }
        if (expiresAt != null && expiresAt < createdAt) {
            throw new IllegalArgumentException("expiresAt cannot precede createdAt");
        }
    }

    public static Builder action(String payload) {
        return new Builder(PresentationType.ACTION, payload, true);
    }

    public static Builder notification(String payload) {
        return new Builder(PresentationType.NOTIFICATION, payload, false);
    }

    public PresentationQueueItem toQueueItem() {
        return new PresentationQueueItem(id, type, PresentationStatus.PENDING, accountScope,
                destination, payload, animationId, priority, createdAt, expiresAt, null,
                schemaVersion, deduplicationKey, acknowledgementRequired, autoComplete,
                maxRetries, 0, badge);
    }

    public static final class Builder {
        private final PresentationType type;
        private final String payload;
        private String accountScope;
        private String destination;
        private String animationId;
        private int priority;
        private Long expiresAt;
        private String deduplicationKey;
        private boolean acknowledgementRequired;
        private boolean autoComplete = true;
        private int maxRetries;
        private boolean badge;

        private Builder(PresentationType type, String payload, boolean badge) {
            this.type = Objects.requireNonNull(type, "type");
            this.payload = Objects.requireNonNull(payload, "payload");
            this.acknowledgementRequired = type == PresentationType.ACTION;
            this.autoComplete = type == PresentationType.NOTIFICATION;
            this.badge = badge;
        }

        public Builder accountScope(String value) {
            accountScope = value;
            return this;
        }

        public Builder destination(String value) {
            destination = value;
            return this;
        }

        public Builder animationId(String value) {
            animationId = value;
            return this;
        }

        public Builder priority(int value) {
            priority = value;
            return this;
        }

        public Builder expiresAt(Long value) {
            expiresAt = value;
            return this;
        }

        public Builder deduplicationKey(String value) {
            deduplicationKey = value;
            return this;
        }

        public Builder acknowledgementRequired(boolean value) {
            acknowledgementRequired = value;
            return this;
        }

        public Builder autoComplete(boolean value) {
            autoComplete = value;
            return this;
        }

        public Builder maxRetries(int value) {
            maxRetries = value;
            return this;
        }

        public Builder badge(boolean value) {
            badge = value;
            return this;
        }

        public PresentationRequest build() {
            return build(() -> UUID.randomUUID().toString(), System::currentTimeMillis);
        }

        public PresentationRequest build(PresentationIdFactory idFactory,
                                         PresentationTimeSource timeSource) {
            return new PresentationRequest(this, Objects.requireNonNull(idFactory, "idFactory"),
                    Objects.requireNonNull(timeSource, "timeSource"));
        }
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
}
