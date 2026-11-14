package com.yuccasoft.yuccascont.feature.business.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.yuccasoft.yuccascont.feature.business.model.CommunitySummary;
import com.yuccasoft.yuccascont.feature.business.repository.CommunityRepository;
import com.yuccasoft.yuccascont.feature.business.repository.MockCommunityRepository;

public final class BusinessViewModel extends AndroidViewModel {
    private final MutableLiveData<CommunitySummary> community = new MutableLiveData<>();

    public BusinessViewModel(@NonNull Application application) {
        this(application, new MockCommunityRepository(application));
    }

    public BusinessViewModel(@NonNull Application application, CommunityRepository repository) {
        super(application);
        community.setValue(repository.getMyCommunity());
    }

    public LiveData<CommunitySummary> getCommunity() {
        return community;
    }
}