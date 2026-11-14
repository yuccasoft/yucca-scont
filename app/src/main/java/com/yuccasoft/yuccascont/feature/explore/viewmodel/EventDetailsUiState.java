package com.yuccasoft.yuccascont.feature.explore.viewmodel;

import com.yuccasoft.yuccascont.feature.contribute.event.model.EventMessage;
import com.yuccasoft.yuccascont.feature.explore.model.ExploreEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class EventDetailsUiState {
    public final ExploreEvent event;
    public final List<EventMessage> messages;

    public EventDetailsUiState(ExploreEvent event, List<EventMessage> messages) {
        this.event = event;
        this.messages = Collections.unmodifiableList(new ArrayList<>(messages));
    }
}