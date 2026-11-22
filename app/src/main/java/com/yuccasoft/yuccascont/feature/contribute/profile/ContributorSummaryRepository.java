package com.yuccasoft.yuccascont.feature.contribute.profile;

import android.app.Application;

import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;

public final class ContributorSummaryRepository {
    private final Application application;

    public ContributorSummaryRepository(Application application) {
        this.application = application;
    }

    public ContributorSummary getPresentationFallback() {
        return getForAccount(null);
    }

    public ContributorSummary getForAccount(Account account) {
        if (account == null) {
            return new ContributorSummary(
                    application.getString(R.string.contributor_demo_name),
                    null,
                    application.getString(R.string.contributor_rank_name),
                    2,
                    application.getString(R.string.mission_first_event),
                    2,
                    3);
        }
        return new ContributorSummary(
                account.getName(),
                account.getAvatar(),
                account.getLevelName(),
                account.getLevel(),
                application.getString(R.string.mission_first_event),
                2,
                3);
    }
}