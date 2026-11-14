package com.yuccasoft.yuccascont.feature.explore.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.yuccasoft.yuccascont.feature.explore.repository.ExploreEventRepository;
import com.yuccasoft.yuccascont.feature.explore.repository.MockExploreEventRepository;

public final class ExploreViewModel extends AndroidViewModel {
    private final MutableLiveData<ExploreUiState> state = new MutableLiveData<>();
    private final ExploreEventRepository repository;

    public ExploreViewModel(@NonNull Application application) {
        this(application, new MockExploreEventRepository(application));
    }

    public ExploreViewModel(@NonNull Application application, ExploreEventRepository repository) {
        super(application);
        this.repository = repository;
        load();
    }

    public LiveData<ExploreUiState> getState() {
        return state;
    }

    public void load() {
        state.setValue(ExploreUiState.loading());
        try {
            state.setValue(ExploreUiState.content(repository.getApprovedEvents()));
        } catch (RuntimeException exception) {
            state.setValue(ExploreUiState.error(exception.getLocalizedMessage()));
        }
    }
}