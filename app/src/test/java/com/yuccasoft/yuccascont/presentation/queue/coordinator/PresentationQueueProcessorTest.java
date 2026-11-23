package com.yuccasoft.yuccascont.presentation.queue.coordinator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.presentation.queue.InMemoryPresentationQueueRepository;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueItem;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationRequest;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationStatus;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class PresentationQueueProcessorTest {
    @Test
    public void processorPresentsOnlyOneRecordAtATime() {
        Fixture fixture = new Fixture();
        fixture.add(notification("one", 10));
        fixture.add(notification("two", 5));

        fixture.processor.attach("account", "explore");

        assertEquals(Arrays.asList("one"), fixture.presentedIds());
        assertEquals("one", fixture.processor.getActive().getId());
    }

    @Test
    public void accountScopedRecordIsNotExposedToWrongAccount() {
        Fixture fixture = new Fixture();
        fixture.add(PresentationRequest.action("secret")
                .accountScope("other").destination("explore")
                .build(() -> "action", () -> 1L));

        fixture.processor.attach("account", "explore");

        assertTrue(fixture.presented.isEmpty());
    }

    @Test
    public void actionIsNotExposedAtWrongDestination() {
        Fixture fixture = new Fixture();
        fixture.add(PresentationRequest.action("secret")
                .accountScope("account").destination("profile")
                .build(() -> "action", () -> 1L));

        fixture.processor.attach("account", "explore");

        assertTrue(fixture.presented.isEmpty());
    }

    @Test
    public void destinationSpecificItemRanksBeforeGlobalNotification() {
        Fixture fixture = new Fixture();
        fixture.add(notification("global", 100));
        fixture.add(PresentationRequest.notification("specific")
                .destination("explore").priority(1)
                .build(() -> "specific", () -> 1L));

        fixture.processor.attach("account", "explore");

        assertEquals("specific", fixture.presented.get(0).getId());
    }

    @Test
    public void eligibleItemsUsePriorityDescendingOrdering() {
        Fixture fixture = new Fixture();
        fixture.add(notification("low", 1));
        fixture.add(notification("high", 9));

        fixture.processor.attach("account", "explore");

        assertEquals("high", fixture.presented.get(0).getId());
    }

    @Test
    public void tiesUseCreationThenIdOrdering() {
        Fixture fixture = new Fixture();
        fixture.add(notification("b", 4, 2));
        fixture.add(notification("a", 4, 2));
        fixture.add(notification("older", 4, 1));

        fixture.processor.attach("account", "explore");

        assertEquals("older", fixture.presented.get(0).getId());
    }

    @Test
    public void attachRecoversPresentingAndAwaitingAckToPending() {
        Fixture fixture = new Fixture();
        PresentationQueueItem presenting = fixture.repository.create(notification("presenting", 1));
        PresentationQueueItem awaiting = fixture.repository.create(notification("awaiting", 0));
        fixture.repository.updateStatus(presenting.getId(), PresentationStatus.PRESENTING, null);
        fixture.repository.updateStatus(awaiting.getId(), PresentationStatus.AWAITING_ACK, null);

        fixture.processor.attach("account", "explore");

        assertEquals("presenting", fixture.presented.get(0).getId());
        assertEquals(PresentationStatus.PRESENTING,
                fixture.repository.find("presenting").getStatus());
        assertEquals(PresentationStatus.PENDING,
                fixture.repository.find("awaiting").getStatus());
    }

    @Test
    public void acknowledgementCompletesOnlyWhenRequired() {
        Fixture fixture = new Fixture();
        fixture.add(PresentationRequest.notification("no-ack")
                .autoComplete(false).build(() -> "no-ack", () -> 1L));
        fixture.add(PresentationRequest.notification("ack")
                .priority(1).acknowledgementRequired(true).autoComplete(true)
                .build(() -> "ack", () -> 2L));
        fixture.processor.attach("account", "explore");
        fixture.processor.presentationDisplayed("ack");

        fixture.processor.acknowledge("ack");

        assertEquals(PresentationStatus.PRESENTING,
                fixture.repository.find("no-ack").getStatus());
        assertEquals(PresentationStatus.COMPLETED,
                fixture.repository.find("ack").getStatus());
    }

    @Test
    public void actionCannotBeAcknowledgedBeforeAnimationCompletion() {
        Fixture fixture = new Fixture();
        fixture.add(PresentationRequest.action("action")
                .accountScope("account").destination("explore")
                .build(() -> "action", () -> 1L));
        fixture.processor.attach("account", "explore");

        fixture.processor.acknowledge("action");

        assertEquals(PresentationStatus.PRESENTING,
                fixture.repository.find("action").getStatus());
    }

    @Test
    public void actionAnimationCompletionDoesNotAcknowledge() {
        Fixture fixture = new Fixture();
        fixture.add(PresentationRequest.action("action")
                .accountScope("account").destination("explore")
                .build(() -> "action", () -> 1L));
        fixture.processor.attach("account", "explore");

        fixture.processor.presentationDisplayed("action");

        assertEquals(PresentationStatus.AWAITING_ACK,
                fixture.repository.find("action").getStatus());
        assertEquals("action", fixture.processor.getActive().getId());
    }

    @Test
    public void acknowledgementRequiredWaitsAfterDisplay() {
        Fixture fixture = new Fixture();
        fixture.add(PresentationRequest.notification("ack")
                .acknowledgementRequired(true).autoComplete(true)
                .build(() -> "ack", () -> 1L));
        fixture.processor.attach("account", "explore");

        fixture.processor.presentationDisplayed("ack");

        assertEquals(PresentationStatus.AWAITING_ACK,
                fixture.repository.find("ack").getStatus());
        assertEquals("ack", fixture.processor.getActive().getId());
    }

    @Test
    public void autoCompleteOnlyRunsWhenPolicyAllowsIt() {
        Fixture fixture = new Fixture();
        fixture.add(PresentationRequest.notification("manual")
                .autoComplete(false).build(() -> "manual", () -> 1L));
        fixture.processor.attach("account", "explore");

        fixture.processor.presentationDisplayed("manual");

        assertEquals(PresentationStatus.AWAITING_ACK,
                fixture.repository.find("manual").getStatus());
        fixture.processor.completeWithoutAcknowledgement("manual");
        assertEquals(PresentationStatus.COMPLETED,
                fixture.repository.find("manual").getStatus());
    }

    @Test
    public void completionAdvancesSequentially() {
        Fixture fixture = new Fixture();
        fixture.add(notification("first", 2));
        fixture.add(notification("second", 1));
        fixture.processor.attach("account", "explore");

        fixture.processor.presentationDisplayed("first");

        assertEquals(Arrays.asList("first", "second"), fixture.presentedIds());
        assertEquals("second", fixture.processor.getActive().getId());
    }

    @Test
    public void acknowledgingActionAdvancesToNextAction() {
        Fixture fixture = new Fixture();
        fixture.add(PresentationRequest.action("first")
                .accountScope("account").destination("explore").priority(2)
                .build(() -> "first", () -> 1L));
        fixture.add(PresentationRequest.action("second")
                .accountScope("account").destination("explore").priority(1)
                .build(() -> "second", () -> 2L));
        fixture.processor.attach("account", "explore");
        fixture.processor.presentationDisplayed("first");

        fixture.processor.acknowledge("first");

        assertEquals(PresentationStatus.COMPLETED,
                fixture.repository.find("first").getStatus());
        assertEquals("second", fixture.processor.getActive().getId());
    }

    @Test
    public void failedPresentationCanBeRetried() {
        Fixture fixture = new Fixture();
        fixture.add(PresentationRequest.notification("retry")
                .maxRetries(1).build(() -> "retry", () -> 1L));
        fixture.processor.attach("account", "explore");
        fixture.processor.fail("retry");

        assertEquals(PresentationStatus.FAILED,
                fixture.repository.find("retry").getStatus());
        assertTrue(fixture.processor.retry("retry"));
        assertEquals(1, fixture.repository.find("retry").getRetryCount());
        assertEquals(PresentationStatus.PRESENTING,
                fixture.repository.find("retry").getStatus());
    }

    @Test
    public void reconcileAdvancesAfterExternalTerminalMutation() {
        Fixture fixture = new Fixture();
        fixture.add(notification("first", 2));
        fixture.add(notification("second", 1));
        fixture.processor.attach("account", "explore");
        fixture.repository.cancel("first", 2L);

        fixture.processor.reconcile();

        assertEquals("second", fixture.processor.getActive().getId());
        assertEquals(PresentationStatus.PRESENTING,
                fixture.repository.find("second").getStatus());
    }

    @Test
    public void detachedCallbacksCannotCompleteANewPresentation() {
        Fixture fixture = new Fixture();
        fixture.add(PresentationRequest.action("old")
                .accountScope("old-account").destination("explore")
                .build(() -> "old", () -> 1L));
        fixture.processor.attach("old-account", "explore");
        fixture.processor.detach();
        fixture.add(PresentationRequest.action("new")
                .accountScope("new-account").destination("explore")
                .build(() -> "new", () -> 2L));
        fixture.processor.attach("new-account", "explore");

        fixture.processor.presentationDisplayed("old");
        fixture.processor.acknowledge("old");

        assertEquals(PresentationStatus.PRESENTING,
                fixture.repository.find("new").getStatus());
    }

    @Test
    public void expiryCancelsBeforeSelection() {
        Fixture fixture = new Fixture(50L);
        fixture.add(PresentationRequest.notification("expired")
                .expiresAt(50L).build(() -> "expired", () -> 1L));

        fixture.processor.attach("account", "explore");

        assertTrue(fixture.presented.isEmpty());
        assertEquals(PresentationStatus.CANCELLED,
                fixture.repository.find("expired").getStatus());
    }

    private static PresentationRequest notification(String id, int priority) {
        return notification(id, priority, 1);
    }

    private static PresentationRequest notification(String id, int priority, long createdAt) {
        return PresentationRequest.notification(id)
                .priority(priority)
                .build(() -> id, () -> createdAt);
    }

    private static final class Fixture {
        private final InMemoryPresentationQueueRepository repository =
                new InMemoryPresentationQueueRepository();
        private final List<PresentationQueueItem> presented = new ArrayList<>();
        private final PresentationQueueProcessor processor;

        private Fixture() {
            this(100L);
        }

        private Fixture(long now) {
            processor = new PresentationQueueProcessor(repository, presented::add, () -> now);
        }

        private void add(PresentationRequest request) {
            repository.create(request);
        }

        private List<String> presentedIds() {
            List<String> ids = new ArrayList<>();
            for (PresentationQueueItem item : presented) {
                ids.add(item.getId());
            }
            return ids;
        }
    }
}
