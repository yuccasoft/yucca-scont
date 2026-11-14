package com.yuccasoft.yuccascont.feature.contribute.event.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

public final class EventMessage {
    public static final String ROLE_USER = "user";

    private final String id;
    private final String role;
    private final List<MessageContent> content;
    private final long createdAtEpochMillis;

    public EventMessage(String id, String role, List<MessageContent> content,
                        long createdAtEpochMillis) {
        this.id = id;
        this.role = role;
        this.content = Collections.unmodifiableList(new ArrayList<>(content));
        this.createdAtEpochMillis = createdAtEpochMillis;
    }

    public static EventMessage userText(String text, long createdAtEpochMillis) {
        return new EventMessage(UUID.randomUUID().toString(), ROLE_USER,
                Collections.singletonList(MessageContent.text(text)), createdAtEpochMillis);
    }

    public static EventMessage userAttachment(MessageContent attachment,
                                              long createdAtEpochMillis) {
        return new EventMessage(UUID.randomUUID().toString(), ROLE_USER,
                Collections.singletonList(attachment), createdAtEpochMillis);
    }

    public String getId() {
        return id;
    }

    public String getRole() {
        return role;
    }

    public List<MessageContent> getContent() {
        return content;
    }

    public long getCreatedAtEpochMillis() {
        return createdAtEpochMillis;
    }

    public EventMessage withoutAttachment(String attachmentId) {
        List<MessageContent> remaining = new ArrayList<>();
        for (MessageContent item : content) {
            if (!attachmentId.equals(item.getAttachmentId())) {
                remaining.add(item);
            }
        }
        return new EventMessage(id, role, remaining, createdAtEpochMillis);
    }

    public String getDisplayText() {
        StringBuilder display = new StringBuilder();
        for (MessageContent item : content) {
            if (item.getType().equals(MessageContent.TYPE_TEXT)) {
                if (display.length() > 0) {
                    display.append('\n');
                }
                display.append(item.getText());
            } else {
                String name = item.getMetadata().get("file_name");
                if (display.length() > 0) {
                    display.append('\n');
                }
                display.append(name == null ? item.getType() : name);
            }
        }
        return display.toString();
    }
}