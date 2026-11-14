package com.yuccasoft.yuccascont.feature.contribute.event;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.feature.contribute.event.model.EventAttachment;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventMessage;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventSubmission;
import com.yuccasoft.yuccascont.feature.contribute.event.model.MessageContent;
import com.yuccasoft.yuccascont.feature.contribute.event.serializer.EventSubmissionSerializer;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class EventSubmissionSerializerTest {
    private final EventSubmissionSerializer serializer = new EventSubmissionSerializer();

    @Test
    public void preservesEventCodeMessageOrderAndUtcTimestamps() throws Exception {
        EventMessage first = new EventMessage("message-1", EventMessage.ROLE_USER,
                Collections.singletonList(MessageContent.text("Heavy traffic.")), 0L);
        EventMessage second = new EventMessage("message-2", EventMessage.ROLE_USER,
                Collections.singletonList(MessageContent.text("Started 20 minutes ago.")), 1000L);
        EventSubmission submission = new EventSubmission("stable-key", "TRAFFIC",
                Arrays.asList(first, second), Collections.emptyList(), 0L);

        JSONObject json = serializer.serialize(submission);
        JSONArray messages = json.getJSONArray("messages");

        assertEquals("TRAFFIC", json.getString("event_type"));
        assertEquals("stable-key", json.getString("idempotency_key"));
        assertEquals("1970-01-01T00:00:00.000Z", json.getString("created_at"));
        assertEquals(2, messages.length());
        assertEquals("message-1", messages.getJSONObject(0).getString("id"));
        assertEquals("Heavy traffic.", messages.getJSONObject(0).getJSONArray("content")
                .getJSONObject(0).getString("text"));
        assertEquals("message-2", messages.getJSONObject(1).getString("id"));
    }

    @Test
    public void serializesAttachmentReferencesAndMetadataWithoutBinaryPayload() throws Exception {
        EventAttachment attachment = EventAttachment.pending("content://files/1",
                "traffic.jpg", "image/jpeg", 245000);
        Map<String, String> metadata = new HashMap<>();
        metadata.put("file_name", attachment.getFileName());
        EventMessage message = EventMessage.userAttachment(MessageContent.attachment(
                MessageContent.TYPE_IMAGE, attachment.getId(), metadata), 0L);
        EventSubmission submission = new EventSubmission("key", "TRAFFIC",
                Collections.singletonList(message), Collections.singletonList(attachment), 0L);

        JSONObject json = serializer.serialize(submission);
        JSONObject content = json.getJSONArray("messages").getJSONObject(0)
                .getJSONArray("content").getJSONObject(0);
        JSONObject serializedAttachment = json.getJSONArray("attachments").getJSONObject(0);

        assertEquals("image", content.getString("type"));
        assertEquals(attachment.getId(), content.getString("attachment_id"));
        assertEquals("PENDING", serializedAttachment.getString("upload_status"));
        assertFalse(serializedAttachment.has("data"));
        assertFalse(serializedAttachment.has("base64"));
        assertEquals(245000, serializedAttachment.getLong("size"));
    }

    @Test
    public void rejectsUnsupportedContentType() {
        EventMessage message = EventMessage.userAttachment(
                new MessageContent("interactive-card", null, null, null), 0L);
        EventSubmission submission = new EventSubmission("key", "EVENT",
                Collections.singletonList(message), Collections.emptyList(), 0L);

        assertThrows(JSONException.class, () -> serializer.serialize(submission));
    }
}