package com.yuccasoft.yuccascont.feature.explore.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.yuccasoft.yuccascont.feature.contribute.event.model.EventMessage;
import com.yuccasoft.yuccascont.feature.explore.model.ExploreEvent;
import com.yuccasoft.yuccascont.feature.explore.repository.EventDetailsRepository;
import com.yuccasoft.yuccascont.feature.explore.repository.MockEventDetailsRepository;

public final class EventDetailsViewModel extends AndroidViewModel {
    private final MutableLiveData<EventDetailsUiState> state = new MutableLiveData<>();
    private final EventDetailsRepository repository;
    private ExploreEvent selectedEvent;

    public EventDetailsViewModel(@NonNull Application application) {
        this(application, new MockEventDetailsRepository(application));
    }

    public EventDetailsViewModel(@NonNull Application application,
                                 EventDetailsRepository repository) {
        super(application);
        this.repository = repository;
    }

    public LiveData<EventDetailsUiState> getState() {
        return state;
    }

    public void selectEvent(ExploreEvent event) {
        if (event == null || event.getId().equals(
                selectedEvent == null ? null : selectedEvent.getId())) {
            return;
        }
        selectedEvent = event;
        publish(repository.getMessages(event.getId()));
    }

    public void addMessage(String text) {
        if (selectedEvent == null || text == null || text.trim().isEmpty()) {
            return;
        }
        EventMessage message = EventMessage.userText(text.trim(), System.currentTimeMillis());
        publish(repository.addMessage(selectedEvent.getId(), message));
    }

    private void publish(java.util.List<EventMessage> messages) {
        state.setValue(new EventDetailsUiState(selectedEvent, messages));
    }
}