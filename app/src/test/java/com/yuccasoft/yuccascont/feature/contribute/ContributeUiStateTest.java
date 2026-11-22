package com.yuccasoft.yuccascont.feature.contribute;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.feature.contribute.viewmodel.ContributeUiState;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

import org.junit.Test;

import java.util.Collections;

public class ContributeUiStateTest {
    @Test
    public void levelZeroShowsOnlyAvailableEvents() {
        Account levelZero = account(0);

        ContributeUiState state = ContributeUiState.content(null,
                Collections.emptyList(), Collections.emptyList(), levelZero);

        assertFalse(state.showUserInformation);
        assertFalse(state.showChallenges);
    }

    @Test
    public void higherLevelShowsExtendedSections() {
        Account higherLevel = account(3);

        ContributeUiState state = ContributeUiState.content(null,
                Collections.emptyList(), Collections.emptyList(), higherLevel);

        assertTrue(state.showUserInformation);
        assertTrue(state.showChallenges);
    }

    @Test
    public void accountSwitchReplacesPreviousVisibility() {
        ContributeUiState higherLevel = ContributeUiState.content(null,
                Collections.emptyList(), Collections.emptyList(), account(2));
        ContributeUiState levelZero = ContributeUiState.content(null,
                Collections.emptyList(), Collections.emptyList(), account(0));
        ContributeUiState unavailable = ContributeUiState.content(null,
                Collections.emptyList(), Collections.emptyList(), null);

        assertTrue(higherLevel.showUserInformation);
        assertFalse(levelZero.showUserInformation);
        assertFalse(unavailable.showUserInformation);
        assertFalse(levelZero.showChallenges);
        assertFalse(unavailable.showChallenges);
    }

    private Account account(int level) {
        return new Account("account-" + level, "Account " + level, 0, level,
                level == 0 ? "Newcomer" : "Contributor", "",
                SecurityKeyReference.create().getValue());
    }
}
