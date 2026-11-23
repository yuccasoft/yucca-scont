package com.yuccasoft.yuccascont.presentation.queue;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.presentation.queue.coordinator.PresentationViewModelLogic;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationBadgeDeriver;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueItem;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationRequest;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationStatus;

import org.junit.Test;

import java.util.Arrays;
import java.util.Map;

public class PresentationViewModelLogicTest {
    @Test
    public void badgeDerivationUsesPersistedEligibleRecordsWithoutAccountLeakage() {
        PresentationQueueItem mine = item(PresentationRequest.notification("mine")
                .accountScope("account").destination("EXPLORE").badge(true));
        PresentationQueueItem other = item(PresentationRequest.notification("other")
                .accountScope("other").destination("PROFILE").badge(true));
        PresentationQueueItem global = item(PresentationRequest.notification("global")
                .badge(true));
        PresentationQueueItem unbadged = item(PresentationRequest.action("action")
                .accountScope("account").destination("BUSINESS").badge(false));

        Map<String, Boolean> badges = PresentationBadgeDeriver.derive(
                Arrays.asList(mine, other, global, unbadged),
                Arrays.asList("EXPLORE", "PROFILE", "CONTRIBUTE", "BUSINESS"), "account");

        assertTrue(badges.get("EXPLORE"));
        assertFalse(badges.get("PROFILE"));
        assertFalse(badges.get("CONTRIBUTE"));
        assertFalse(badges.get("BUSINESS"));
    }

    @Test
    public void actionBadgeRemainsUntilAcknowledgement() {
        PresentationQueueItem action = item(PresentationRequest.action("action")
                .accountScope("account").destination("PROFILE"));

        assertTrue(badged(action));
        assertTrue(badged(action.withStatus(PresentationStatus.PRESENTING, null)));
        assertTrue(badged(action.withStatus(PresentationStatus.AWAITING_ACK, null)));
        assertFalse(badged(action.withStatus(PresentationStatus.COMPLETED, 2L)));
    }

    @Test
    public void completedRecordsDoNotCreateBadges() {
        PresentationQueueItem item = item(PresentationRequest.notification("completed")
                .destination("EXPLORE").badge(true)).withStatus(
                PresentationStatus.COMPLETED, 2L);

        Map<String, Boolean> badges = PresentationBadgeDeriver.derive(
                Arrays.asList(item), Arrays.asList("EXPLORE"), "account");

        assertFalse(badges.get("EXPLORE"));
    }

    private static boolean badged(PresentationQueueItem item) {
        return Boolean.TRUE.equals(PresentationBadgeDeriver.derive(
                Arrays.asList(item), Arrays.asList("PROFILE"), "account").get("PROFILE"));
    }

    @Test
    public void mandatoryGlobalNotificationSurvivesUnsafeRootAndDestinationChanges() {
        assertTrue(PresentationViewModelLogic.shouldKeepMandatoryGlobal(
                true, true, true, true));
        assertFalse(PresentationViewModelLogic.shouldKeepMandatoryGlobal(
                false, true, true, true));
        assertFalse(PresentationViewModelLogic.shouldKeepMandatoryGlobal(
                true, false, true, true));
        assertFalse(PresentationViewModelLogic.shouldKeepMandatoryGlobal(
                true, true, false, true));
        assertFalse(PresentationViewModelLogic.shouldKeepMandatoryGlobal(
                true, true, true, false));
    }

    @Test
    public void contextRequiresEveryAttachSafetyCondition() {
        assertTrue(PresentationViewModelLogic.shouldAttach("EXPLORE", "account",
                false, true, true, true, true));
        assertFalse(PresentationViewModelLogic.shouldAttach("EXPLORE", "account",
                true, true, true, true, true));
        assertFalse(PresentationViewModelLogic.shouldAttach("EXPLORE", "account",
                false, false, true, true, true));
        assertFalse(PresentationViewModelLogic.shouldAttach("EXPLORE", "account",
                false, true, false, true, true));
        assertFalse(PresentationViewModelLogic.shouldAttach("EXPLORE", "account",
                false, true, true, false, true));
        assertFalse(PresentationViewModelLogic.shouldAttach("EXPLORE", "account",
                false, true, true, true, false));
    }

    private static PresentationQueueItem item(PresentationRequest.Builder builder) {
        return builder.build(() -> "item-" + builder.hashCode(), () -> 1L).toQueueItem();
    }
}
