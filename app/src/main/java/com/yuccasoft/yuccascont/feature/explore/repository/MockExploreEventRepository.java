package com.yuccasoft.yuccascont.feature.explore.repository;

import android.content.Context;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.explore.model.EventStatus;
import com.yuccasoft.yuccascont.feature.explore.model.ExploreEvent;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class MockExploreEventRepository implements ExploreEventRepository {
    private final List<ExploreEvent> events;

    public MockExploreEventRepository(Context context) {
    events = Collections.unmodifiableList(Arrays.asList(
        event(context, "event-traffic-01", "TRAFFIC",
            R.string.explore_event_traffic_title,
            R.string.explore_event_traffic_description,
            R.drawable.explore_image_traffic, 4.8, hoursAgo(1), EventStatus.APPROVED),
        event(context, "event-discount-02", "DISCOUNT",
            R.string.explore_event_discount_title,
            R.string.explore_event_discount_description,
            R.drawable.explore_image_discount, 4.6, hoursAgo(2), EventStatus.APPROVED),
        event(context, "event-incident-03", "INCIDENT",
            R.string.explore_event_incident_title,
            R.string.explore_event_incident_description,
            R.drawable.explore_image_incident, 4.9, hoursAgo(3), EventStatus.APPROVED),
        event(context, "event-weather-04", "WEATHER",
            R.string.explore_event_weather_title,
            R.string.explore_event_weather_description,
            R.drawable.explore_image_weather, 4.4, hoursAgo(4), EventStatus.APPROVED),
        event(context, "event-community-05", "EVENT",
            R.string.explore_event_community_title,
            R.string.explore_event_community_description,
            R.drawable.explore_image_community, 4.7, hoursAgo(6), EventStatus.APPROVED),
        event(context, "event-road-06", "ROAD_CONDITION",
            R.string.explore_event_road_title,
            R.string.explore_event_road_description,
            R.drawable.explore_image_road, 4.5, hoursAgo(8), EventStatus.APPROVED),
        event(context, "event-pending-07", "TRAFFIC",
            R.string.explore_event_pending_title,
            R.string.explore_event_pending_description,
            R.drawable.explore_image_traffic, 4.1, hoursAgo(1), EventStatus.PENDING)));
    }

    @Override
    public List<ExploreEvent> getApprovedEvents() {
        List<ExploreEvent> approved = new ArrayList<>();
        for (ExploreEvent event : events) {
            if (event.getStatus() == EventStatus.APPROVED) {
                approved.add(event);
            }
        }
        return Collections.unmodifiableList(approved);
    }

    @Override
    public ExploreEvent getById(String eventId) {
        for (ExploreEvent event : events) {
            if (event.getId().equals(eventId)
                    && event.getStatus() == EventStatus.APPROVED) {
                return event;
            }
        }
        return null;
    }

        private static ExploreEvent event(Context context, String id, String eventType, int titleResource,
                                      int descriptionResource, int imageResource, double ranking,
                                      long createdAt, EventStatus status) {
        return new ExploreEvent(id, eventType, context.getString(titleResource),
            context.getString(descriptionResource), null, imageResource,
            ranking, createdAt, status);
    }

    private static long hoursAgo(int hours) {
        return System.currentTimeMillis() - hours * 60L * 60L * 1000L;
    }
}