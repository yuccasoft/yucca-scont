package com.yuccasoft.yuccascont.feature.explore.repository;

import android.app.Application;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventMessage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class MockEventDetailsRepository implements EventDetailsRepository {
    private final Application application;
    private final Map<String, List<EventMessage>> messagesByEvent = new HashMap<>();

    public MockEventDetailsRepository(Application application) {
        this.application = application;
    }

    @Override
    public synchronized List<EventMessage> getMessages(String eventId) {
        List<EventMessage> existing = messagesByEvent.get(eventId);
        if (existing == null) {
            existing = createInitialMessages(eventId);
            messagesByEvent.put(eventId, existing);
        }
        return Collections.unmodifiableList(new ArrayList<>(existing));
    }

    @Override
    public synchronized List<EventMessage> addMessage(String eventId, EventMessage message) {
        List<EventMessage> current = new ArrayList<>(getMessages(eventId));
        current.add(message);
        messagesByEvent.put(eventId, current);
        return Collections.unmodifiableList(new ArrayList<>(current));
    }

    private List<EventMessage> createInitialMessages(String eventId) {
        List<EventMessage> messages = new ArrayList<>();
        long startTime = System.currentTimeMillis() - 15L * 60L * 1000L;
        if (eventId.equals("event-traffic-01")) {
            messages.add(EventMessage.userText(application.getString(
                    R.string.explore_message_traffic_one), startTime));
            messages.add(EventMessage.userText(application.getString(
                    R.string.explore_message_traffic_two), startTime + 5L * 60L * 1000L));
            messages.add(EventMessage.userText(application.getString(
                R.string.explore_message_traffic_three), startTime + 8L * 60L * 1000L));
        } else if (eventId.equals("event-discount-02")) {
            messages.add(EventMessage.userText(application.getString(
                    R.string.explore_message_discount_one), startTime));
            messages.add(EventMessage.userText(application.getString(
                R.string.explore_message_discount_two), startTime + 5L * 60L * 1000L));
        } else if (eventId.equals("event-incident-03")) {
            messages.add(EventMessage.userText(application.getString(
                    R.string.explore_message_incident_one), startTime));
            messages.add(EventMessage.userText(application.getString(
                R.string.explore_message_incident_two), startTime + 5L * 60L * 1000L));
        } else if (eventId.equals("event-weather-04")) {
            messages.add(EventMessage.userText(application.getString(
                    R.string.explore_message_weather_one), startTime));
            messages.add(EventMessage.userText(application.getString(
                R.string.explore_message_weather_two), startTime + 5L * 60L * 1000L));
        } else if (eventId.equals("event-community-05")) {
            messages.add(EventMessage.userText(application.getString(
                    R.string.explore_message_community_one), startTime));
            messages.add(EventMessage.userText(application.getString(
                R.string.explore_message_community_two), startTime + 5L * 60L * 1000L));
        } else if (eventId.equals("event-road-06")) {
            messages.add(EventMessage.userText(application.getString(
                    R.string.explore_message_road_one), startTime));
            messages.add(EventMessage.userText(application.getString(
                R.string.explore_message_road_two), startTime + 5L * 60L * 1000L));
        }
        return messages;
    }
}