package com.yuccasoft.yuccascont.feature.contribute.event;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.feature.contribute.event.model.EventMessage;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventSubmission;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventSubmissionResult;
import com.yuccasoft.yuccascont.feature.contribute.event.model.MessageContent;
import com.yuccasoft.yuccascont.feature.contribute.event.repository.MockEventSubmissionRepository;
import com.yuccasoft.yuccascont.feature.contribute.event.serializer.EventSubmissionSerializer;

import org.junit.Test;

import java.util.Collections;

public class MockEventSubmissionRepositoryTest {
    private final MockEventSubmissionRepository repository =
            new MockEventSubmissionRepository(new EventSubmissionSerializer());

    @Test
    public void returnsExplicitMockSuccessForStructuredReport() {
        EventSubmission submission = new EventSubmission("retry-key", "TRAFFIC",
                Collections.singletonList(EventMessage.userText("Heavy traffic", 0L)),
                Collections.emptyList(), 0L);

        EventSubmissionResult result = repository.submit(submission);

        assertTrue(result.isSuccessful());
        assertTrue(result.isMockResult());
        assertNull(result.getEventId());
    }

    @Test
    public void rejectsEmptyReportAndMissingEventType() {
        EventSubmission empty = new EventSubmission("key", "TRAFFIC",
                Collections.emptyList(), Collections.emptyList(), 0L);
        EventSubmission noType = new EventSubmission("key", " ",
                Collections.singletonList(EventMessage.userText("Report", 0L)),
                Collections.emptyList(), 0L);

        assertEquals(EventSubmissionResult.ErrorCode.VALIDATION,
                repository.submit(empty).getErrorCode());
        EventSubmissionResult invalidTypeResult = repository.submit(noType);
        assertEquals(EventSubmissionResult.ErrorCode.VALIDATION, invalidTypeResult.getErrorCode());
        assertFalse(invalidTypeResult.isSuccessful());
    }

    @Test
    public void acceptsAnAttachmentAsMeaningfulContent() {
        EventMessage attachmentMessage = EventMessage.userAttachment(
                MessageContent.attachment(MessageContent.TYPE_FILE, "attachment-id",
                        Collections.singletonMap("file_name", "report.pdf")), 0L);
        EventSubmission submission = new EventSubmission("key", "INCIDENT",
                Collections.singletonList(attachmentMessage), Collections.emptyList(), 0L);

        assertTrue(repository.submit(submission).isSuccessful());
    }
}