package com.yuccasoft.yuccascont.feature.contribute.event.serializer;

import com.yuccasoft.yuccascont.feature.contribute.event.model.EventAttachment;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventMessage;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventSubmission;
import com.yuccasoft.yuccascont.feature.contribute.event.model.MessageContent;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

public final class EventSubmissionSerializer {
    public JSONObject serialize(EventSubmission submission) throws JSONException {
        JSONObject root = new JSONObject();
        root.put("idempotency_key", submission.getIdempotencyKey());
        root.put("event_type", submission.getEventType());
        root.put("created_at", formatTimestamp(submission.getCreatedAtEpochMillis()));

        JSONArray messages = new JSONArray();
        for (EventMessage message : submission.getMessages()) {
            JSONObject messageObject = new JSONObject();
            messageObject.put("id", message.getId());
            messageObject.put("role", message.getRole());
            messageObject.put("created_at", formatTimestamp(message.getCreatedAtEpochMillis()));
            JSONArray content = new JSONArray();
            for (MessageContent item : message.getContent()) {
                content.put(serializeContent(item));
            }
            messageObject.put("content", content);
            messages.put(messageObject);
        }
        root.put("messages", messages);

        JSONArray attachments = new JSONArray();
        for (EventAttachment attachment : submission.getAttachments()) {
            JSONObject attachmentObject = new JSONObject();
            attachmentObject.put("id", attachment.getId());
            attachmentObject.put("file_name", attachment.getFileName());
            attachmentObject.put("mime_type", attachment.getMimeType());
            attachmentObject.put("size", attachment.getSizeBytes());
            attachmentObject.put("upload_status", attachment.getUploadStatus().name());
            if (attachment.getRemoteReference() != null) {
                attachmentObject.put("remote_reference", attachment.getRemoteReference());
            }
            attachments.put(attachmentObject);
        }
        root.put("attachments", attachments);
        return root;
    }

    private JSONObject serializeContent(MessageContent item) throws JSONException {
        String type = item.getType();
        if (!MessageContent.TYPE_TEXT.equals(type)
                && !MessageContent.TYPE_IMAGE.equals(type)
                && !MessageContent.TYPE_VIDEO.equals(type)
                && !MessageContent.TYPE_AUDIO.equals(type)
                && !MessageContent.TYPE_FILE.equals(type)) {
            throw new JSONException("Unsupported message content type: " + type);
        }
        JSONObject content = new JSONObject();
        content.put("type", type);
        if (MessageContent.TYPE_TEXT.equals(type)) {
            content.put("text", item.getText());
        } else {
            content.put("attachment_id", item.getAttachmentId());
        }
        if (!item.getMetadata().isEmpty()) {
            JSONObject metadata = new JSONObject();
            for (Map.Entry<String, String> entry : item.getMetadata().entrySet()) {
                metadata.put(entry.getKey(), entry.getValue());
            }
            content.put("metadata", metadata);
        }
        return content;
    }

    private String formatTimestamp(long epochMillis) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                Locale.US);
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        return format.format(new Date(epochMillis));
    }
}