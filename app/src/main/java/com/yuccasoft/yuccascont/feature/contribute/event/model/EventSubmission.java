package com.yuccasoft.yuccascont.feature.contribute.event.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class EventSubmission {
    private final String idempotencyKey;
    private final String eventType;
    private final List<EventMessage> messages;
    private final List<EventAttachment> attachments;
    private final long createdAtEpochMillis;

    public EventSubmission(String idempotencyKey, String eventType, List<EventMessage> messages,
                           List<EventAttachment> attachments, long createdAtEpochMillis) {
        this.idempotencyKey = idempotencyKey;
        this.eventType = eventType;
        this.messages = Collections.unmodifiableList(new ArrayList<>(messages));
        this.attachments = Collections.unmodifiableList(new ArrayList<>(attachments));
        this.createdAtEpochMillis = createdAtEpochMillis;
    }

    public static EventSubmission create(String eventType, List<EventMessage> messages,
                                         List<EventAttachment> attachments,
                                         long createdAtEpochMillis) {
        return new EventSubmission(UUID.randomUUID().toString(), eventType, messages,
                attachments, createdAtEpochMillis);
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getEventType() {
        return eventType;
    }

    public List<EventMessage> getMessages() {
        return messages;
    }

    public List<EventAttachment> getAttachments() {
        return attachments;
    }

    public long getCreatedAtEpochMillis() {
        return createdAtEpochMillis;
    }
}