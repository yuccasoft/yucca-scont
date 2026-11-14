package com.yuccasoft.yuccascont.feature.business.repository;

import android.app.Application;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.business.model.CommunitySummary;

public final class MockCommunityRepository implements CommunityRepository {
    private final Application application;

    public MockCommunityRepository(Application application) {
        this.application = application;
    }

    @Override
    public CommunitySummary getMyCommunity() {
        return new CommunitySummary("my-community",
                application.getString(R.string.business_my_community),
                application.getString(R.string.business_community_description), null,
                R.drawable.ic_community_people);
    }
}