package com.yuccasoft.yuccascont.feature.contribute.event.repository;

import com.yuccasoft.yuccascont.feature.contribute.event.model.EventAttachment;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventMessage;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventSubmission;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventSubmissionResult;
import com.yuccasoft.yuccascont.feature.contribute.event.model.MessageContent;
import com.yuccasoft.yuccascont.feature.contribute.event.serializer.EventSubmissionSerializer;

import org.json.JSONException;

public final class MockEventSubmissionRepository implements EventSubmissionRepository {
    private final EventSubmissionSerializer serializer;

    public MockEventSubmissionRepository(EventSubmissionSerializer serializer) {
        this.serializer = serializer;
    }

    @Override
    public EventSubmissionResult submit(EventSubmission submission) {
        if (submission.getEventType() == null || submission.getEventType().trim().isEmpty()) {
            return EventSubmissionResult.failure(EventSubmissionResult.ErrorCode.VALIDATION,
                    "Event type is required");
        }
        if (!hasContent(submission)) {
            return EventSubmissionResult.failure(EventSubmissionResult.ErrorCode.VALIDATION,
                    "Add a message or attachment before sending");
        }
        try {
            serializer.serialize(submission);
        } catch (JSONException exception) {
            return EventSubmissionResult.failure(EventSubmissionResult.ErrorCode.SERIALIZATION,
                    exception.getMessage());
        }
        return EventSubmissionResult.success(null, true);
    }

    private boolean hasContent(EventSubmission submission) {
        if (!submission.getAttachments().isEmpty()) {
            return true;
        }
        for (EventMessage message : submission.getMessages()) {
            for (MessageContent item : message.getContent()) {
                if (MessageContent.TYPE_TEXT.equals(item.getType())
                        && item.getText() != null && !item.getText().trim().isEmpty()) {
                    return true;
                }
                if (!MessageContent.TYPE_TEXT.equals(item.getType())
                        && item.getAttachmentId() != null
                        && !item.getAttachmentId().trim().isEmpty()) {
                    return true;
                }
            }
        }
        return false;
    }
}