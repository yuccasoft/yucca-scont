package com.yuccasoft.yuccascont.feature.contribute.profile;

import android.app.Application;

import com.yuccasoft.yuccascont.R;

public final class ContributorSummaryRepository {
    private final Application application;

    public ContributorSummaryRepository(Application application) {
        this.application = application;
    }

    public ContributorSummary getPresentationFallback() {
        return new ContributorSummary(
                application.getString(R.string.contributor_demo_name),
                null,
                application.getString(R.string.contributor_rank),
                2,
                application.getString(R.string.contributor_next_goal),
                2,
                3);
    }
}