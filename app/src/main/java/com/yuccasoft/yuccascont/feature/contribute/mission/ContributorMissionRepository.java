package com.yuccasoft.yuccascont.feature.contribute.mission;

import com.yuccasoft.yuccascont.R;

import java.util.Arrays;
import java.util.List;

public final class ContributorMissionRepository {
    public List<ContributorMission> getMissions() {
        return Arrays.asList(
                new ContributorMission("first-event", R.string.mission_first_event,
                        R.drawable.ic_mission_event, 2, 6, false),
                new ContributorMission("neighborhood", R.string.mission_neighborhood,
                        R.drawable.ic_mission_explore, 1, 4, false),
                new ContributorMission("useful-information", R.string.mission_information,
                        R.drawable.ic_mission_share, 3, 5, false));
    }
}