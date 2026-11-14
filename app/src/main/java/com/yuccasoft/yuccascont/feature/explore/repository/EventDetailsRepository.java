package com.yuccasoft.yuccascont.feature.explore.repository;

import com.yuccasoft.yuccascont.feature.contribute.event.model.EventMessage;

import java.util.List;

public interface EventDetailsRepository {
    List<EventMessage> getMessages(String eventId);

    List<EventMessage> addMessage(String eventId, EventMessage message);
}