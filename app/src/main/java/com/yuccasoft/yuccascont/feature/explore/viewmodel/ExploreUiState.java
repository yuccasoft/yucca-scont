package com.yuccasoft.yuccascont.feature.explore.viewmodel;

import com.yuccasoft.yuccascont.feature.explore.model.ExploreEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ExploreUiState {
    public final boolean loading;
    public final String error;
    public final List<ExploreEvent> events;

    private ExploreUiState(boolean loading, String error, List<ExploreEvent> events) {
        this.loading = loading;
        this.error = error;
        this.events = events == null ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(events));
    }

    public static ExploreUiState loading() {
        return new ExploreUiState(true, null, null);
    }

    public static ExploreUiState content(List<ExploreEvent> events) {
        return new ExploreUiState(false, null, events);
    }

    public static ExploreUiState error(String message) {
        return new ExploreUiState(false, message, null);
    }
}