package com.yuccasoft.yuccascont.feature.contribute.event.model;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public final class MessageContent {
    public static final String TYPE_TEXT = "text";
    public static final String TYPE_IMAGE = "image";
    public static final String TYPE_VIDEO = "video";
    public static final String TYPE_AUDIO = "audio";
    public static final String TYPE_FILE = "file";

    private final String type;
    private final String text;
    private final String attachmentId;
    private final Map<String, String> metadata;

    public MessageContent(String type, String text, String attachmentId,
                         Map<String, String> metadata) {
        this.type = type;
        this.text = text;
        this.attachmentId = attachmentId;
        this.metadata = metadata == null ? Collections.emptyMap()
                : Collections.unmodifiableMap(new HashMap<>(metadata));
    }

    public static MessageContent text(String text) {
        return new MessageContent(TYPE_TEXT, text, null, null);
    }

    public static MessageContent attachment(String type, String attachmentId,
                                            Map<String, String> metadata) {
        return new MessageContent(type, null, attachmentId, metadata);
    }

    public String getType() {
        return type;
    }

    public String getText() {
        return text;
    }

    public String getAttachmentId() {
        return attachmentId;
    }

    public Map<String, String> getMetadata() {
        return metadata;
    }
}