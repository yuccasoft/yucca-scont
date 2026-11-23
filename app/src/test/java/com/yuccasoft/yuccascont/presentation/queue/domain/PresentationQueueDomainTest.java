package com.yuccasoft.yuccascont.presentation.queue.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.presentation.queue.InMemoryPresentationQueueRepository;

import org.junit.Test;

public class PresentationQueueDomainTest {
    @Test
    public void actionDefaultsToPendingAndBadge() {
        PresentationQueueItem item = PresentationRequest.action("payload")
                .accountScope("account")
                .destination("explore")
                .build(() -> "action-id", () -> 25L)
                .toQueueItem();

        assertEquals(PresentationType.ACTION, item.getType());
        assertEquals(PresentationStatus.PENDING, item.getStatus());
        assertTrue(item.shouldBadge());
        assertEquals(25L, item.getCreatedAt());
        assertNull(item.getCompletedAt());
    }

    @Test
    public void notificationDoesNotBadgeUnlessExplicitlyConfigured() {
        PresentationQueueItem defaultNotification = PresentationRequest.notification("one")
                .build(() -> "one", () -> 1L).toQueueItem();
        PresentationQueueItem badgedNotification = PresentationRequest.notification("two")
                .badge(true).build(() -> "two", () -> 2L).toQueueItem();

        assertFalse(defaultNotification.shouldBadge());
        assertTrue(badgedNotification.shouldBadge());
    }

    @Test
    public void factoryInjectionProvidesStableIdAndTimestamp() {
        PresentationQueueItem item = PresentationRequest.notification("payload")
                .build(() -> "stable-id", () -> 1234L).toQueueItem();

        assertEquals("stable-id", item.getId());
        assertEquals(1234L, item.getCreatedAt());
        assertEquals(PresentationQueueItem.CURRENT_SCHEMA_VERSION, item.getSchemaVersion());
    }

    @Test(expected = IllegalArgumentException.class)
    public void actionRequiresAccountAndDestinationScope() {
        PresentationRequest.action("payload").destination("explore").build();
    }

    @Test
    public void repositoryDeduplicatesByConfiguredKey() {
        InMemoryPresentationQueueRepository repository =
                new InMemoryPresentationQueueRepository();

        PresentationQueueItem first = repository.create(PresentationRequest.action("one")
                .accountScope("account").destination("PROFILE")
                .deduplicationKey("level-up:3").build(() -> "first", () -> 1L));
        PresentationQueueItem duplicate = repository.create(PresentationRequest.action("two")
                .accountScope("account").destination("PROFILE")
                .deduplicationKey("level-up:3").build(() -> "second", () -> 2L));

        assertEquals(first, duplicate);
        assertEquals(1, repository.getAll().size());
    }
}
