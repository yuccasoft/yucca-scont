package com.yuccasoft.yuccascont.feature.explore.repository;

import com.yuccasoft.yuccascont.feature.explore.model.ExploreEvent;

import java.util.List;

public interface ExploreEventRepository {
    List<ExploreEvent> getApprovedEvents();

    ExploreEvent getById(String eventId);
}