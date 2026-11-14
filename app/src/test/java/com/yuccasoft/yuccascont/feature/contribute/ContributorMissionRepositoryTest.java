package com.yuccasoft.yuccascont.feature.contribute;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.feature.contribute.mission.ContributorMission;
import com.yuccasoft.yuccascont.feature.contribute.mission.ContributorMissionRepository;

import org.junit.Test;

import java.util.List;

public class ContributorMissionRepositoryTest {
    @Test
    public void suppliesThreeMissionsWithValidStepProgress() {
        List<ContributorMission> missions = new ContributorMissionRepository().getMissions();

        assertEquals(3, missions.size());
        for (ContributorMission mission : missions) {
            assertTrue(mission.getCompletedSteps() >= 0);
            assertTrue(mission.getTotalSteps() > 0);
            assertTrue(mission.getCompletedSteps() <= mission.getTotalSteps());
        }
    }
}