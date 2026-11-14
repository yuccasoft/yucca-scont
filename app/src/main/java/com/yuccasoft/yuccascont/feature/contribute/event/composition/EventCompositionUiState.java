package com.yuccasoft.yuccascont.feature.contribute.event.composition;

import com.yuccasoft.yuccascont.feature.contribute.event.model.EventAttachment;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventMessage;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventSubmissionResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class EventCompositionUiState {
    public final String eventType;
    public final String eventTitle;
    public final List<EventMessage> messages;
    public final List<EventAttachment> attachments;
    public final boolean submitting;
    public final EventSubmissionResult result;

    public EventCompositionUiState(String eventType, String eventTitle,
                                   List<EventMessage> messages,
                                   List<EventAttachment> attachments,
                                   boolean submitting, EventSubmissionResult result) {
        this.eventType = eventType;
        this.eventTitle = eventTitle;
        this.messages = Collections.unmodifiableList(new ArrayList<>(messages));
        this.attachments = Collections.unmodifiableList(new ArrayList<>(attachments));
        this.submitting = submitting;
        this.result = result;
    }
}