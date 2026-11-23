package com.yuccasoft.yuccascont.presentation.queue.api;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.presentation.queue.InMemoryPresentationQueueRepository;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueItem;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationRequest;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationStatus;

import org.junit.Test;

import java.util.List;

public class PresentationQueueManagerTest {
    @Test
    public void destinationQueryIncludesGlobalAndFiltersAccountScopes() {
        InMemoryPresentationQueueRepository repository =
                new InMemoryPresentationQueueRepository();
        PresentationQueueManager manager = manager(repository);
        manager.enqueueNotification(PresentationRequest.notification("global")
                .build(() -> "global", () -> 1L));
        manager.enqueueNotification(PresentationRequest.notification("mine")
                .accountScope("account").destination("EXPLORE")
                .build(() -> "mine", () -> 2L));
        manager.enqueueNotification(PresentationRequest.notification("secret")
                .accountScope("other").destination("EXPLORE")
                .build(() -> "secret", () -> 3L));

        List<PresentationQueueItem> result = manager.queryPendingForDestination(
                "EXPLORE", "account").getValue();

        assertEquals(2, result.size());
        assertFalse(contains(result, "secret"));
    }

    @Test
    public void globalQueryUsesDestinationNotAccountScope() {
        InMemoryPresentationQueueRepository repository =
                new InMemoryPresentationQueueRepository();
        PresentationQueueManager manager = manager(repository);
        manager.enqueueNotification(PresentationRequest.notification("scoped-global")
                .accountScope("account")
                .build(() -> "scoped-global", () -> 1L));
        manager.enqueueNotification(PresentationRequest.notification("destination")
                .destination("EXPLORE")
                .build(() -> "destination", () -> 2L));

        List<PresentationQueueItem> result = manager.queryGlobalPending("account").getValue();

        assertEquals(1, result.size());
        assertEquals("scoped-global", result.get(0).getId());
    }

    @Test
    public void lifecycleOperationsReturnResultsAndPersistStatus() {
        InMemoryPresentationQueueRepository repository =
                new InMemoryPresentationQueueRepository();
        PresentationQueueManager manager = manager(repository);
        PresentationOperationResult<PresentationQueueItem> enqueued = manager.enqueueAction(
                PresentationRequest.action("action")
                        .accountScope("account").destination("PROFILE").maxRetries(1)
                        .build(() -> "action", () -> 1L));

        assertTrue(enqueued.isSuccess());
        assertTrue(manager.cancel("action").isSuccess());
        assertEquals(PresentationStatus.CANCELLED, repository.find("action").getStatus());
        assertFalse(manager.retry("action").isSuccess());
    }

    @Test
    public void enqueueRejectsMismatchedRequestType() {
        PresentationQueueManager manager = manager(new InMemoryPresentationQueueRepository());
        PresentationRequest action = PresentationRequest.action("action")
                .accountScope("account").destination("EXPLORE")
                .build(() -> "action", () -> 1L);

        assertFalse(manager.enqueueNotification(action).isSuccess());
    }

    @Test
    public void acknowledgementRejectsRecordThatWasNotDisplayed() {
        InMemoryPresentationQueueRepository repository =
                new InMemoryPresentationQueueRepository();
        PresentationQueueManager manager = manager(repository);
        manager.enqueueAction(PresentationRequest.action("action")
                .accountScope("account").destination("PROFILE")
                .build(() -> "action", () -> 1L));

        assertFalse(manager.acknowledge("action").isSuccess());
        assertEquals(PresentationStatus.PENDING, repository.find("action").getStatus());

        repository.updateStatus("action", PresentationStatus.AWAITING_ACK, null);
        assertTrue(manager.acknowledge("action").isSuccess());
    }

    @Test
    public void successfulMutationNotifiesObservableConsumer() {
        InMemoryPresentationQueueRepository repository =
                new InMemoryPresentationQueueRepository();
        int[] mutations = new int[] {0};
        PresentationQueueManager manager = new PresentationQueueManager(repository, () -> 100L,
                () -> mutations[0]++);

        manager.enqueueNotification(PresentationRequest.notification("notification")
                .build(() -> "notification", () -> 1L));

        assertEquals(1, mutations[0]);
    }

    @Test
    public void actionRequiresDestinationAndAccountScopeAtConstruction() {
        assertThrows(IllegalArgumentException.class, () -> PresentationRequest.action("action")
                .accountScope("account").build(() -> "no-destination", () -> 1L));
        assertThrows(IllegalArgumentException.class, () -> PresentationRequest.action("action")
                .destination("PROFILE").build(() -> "no-account", () -> 1L));
    }

    private static PresentationQueueManager manager(InMemoryPresentationQueueRepository repo) {
        return new PresentationQueueManager(repo, () -> 100L);
    }

    private static boolean contains(List<PresentationQueueItem> items, String id) {
        for (PresentationQueueItem item : items) {
            if (item.getId().equals(id)) {
                return true;
            }
        }
        return false;
    }
}
