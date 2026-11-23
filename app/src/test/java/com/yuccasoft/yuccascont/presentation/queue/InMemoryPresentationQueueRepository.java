package com.yuccasoft.yuccascont.presentation.queue;

import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueItem;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueRepository;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationRequest;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationStatus;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public final class InMemoryPresentationQueueRepository implements PresentationQueueRepository {
    private final List<PresentationQueueItem> items = new ArrayList<>();

    @Override
    public List<PresentationQueueItem> getAll() {
        return Collections.unmodifiableList(new ArrayList<>(items));
    }

    @Override
    public List<PresentationQueueItem> getPending() {
        return filter(item -> !item.isTerminal());
    }

    @Override
    public List<PresentationQueueItem> getPendingForAccount(String accountScope) {
        return filter(item -> !item.isTerminal()
                && accountScope != null && accountScope.equals(item.getAccountScope()));
    }

    @Override
    public List<PresentationQueueItem> getPendingForDestination(String destination) {
        return filter(item -> !item.isTerminal()
                && destination != null && destination.equals(item.getDestination()));
    }

    @Override
    public List<PresentationQueueItem> getGlobalPending() {
        return filter(item -> !item.isTerminal()
                && item.getAccountScope() == null);
    }

    @Override
    public PresentationQueueItem create(PresentationRequest request) {
        PresentationQueueItem item = request.toQueueItem();
        if (item.getDeduplicationKey() != null) {
            for (PresentationQueueItem existing : items) {
                if (item.getDeduplicationKey().equals(existing.getDeduplicationKey())) {
                    return existing;
                }
            }
        }
        items.add(item);
        sort();
        return item;
    }

    @Override
    public boolean update(PresentationQueueItem presentation) {
        for (int index = 0; index < items.size(); index++) {
            if (items.get(index).getId().equals(presentation.getId())) {
                items.set(index, presentation);
                sort();
                return true;
            }
        }
        return false;
    }

    @Override
    public PresentationQueueItem updateStatus(String id, PresentationStatus status,
                                               Long completedAt) {
        for (int index = 0; index < items.size(); index++) {
            if (items.get(index).getId().equals(id)) {
                PresentationQueueItem updated = items.get(index).withStatus(status, completedAt);
                items.set(index, updated);
                return updated;
            }
        }
        return null;
    }

    @Override
    public PresentationQueueItem acknowledge(String id, long completedAt) {
        for (PresentationQueueItem item : items) {
            if (item.getId().equals(id)) {
                return item.isAcknowledgementRequired()
                        && item.getStatus() == PresentationStatus.AWAITING_ACK
                        ? updateStatus(id, PresentationStatus.COMPLETED, completedAt)
                        : null;
            }
        }
        return null;
    }

    @Override
    public PresentationQueueItem cancel(String id, long completedAt) {
        return updateStatus(id, PresentationStatus.CANCELLED, completedAt);
    }

    @Override
    public PresentationQueueItem retry(String id) {
        for (int index = 0; index < items.size(); index++) {
            PresentationQueueItem item = items.get(index);
            if (item.getId().equals(id)) {
                if (item.getStatus() != PresentationStatus.FAILED
                        || item.getRetryCount() >= item.getMaxRetries()) {
                    return null;
                }
                PresentationQueueItem retried = item.withRetry();
                items.set(index, retried);
                return retried;
            }
        }
        return null;
    }

    @Override
    public int cancelExpired(long currentTimeMillis) {
        int cancelled = 0;
        for (int index = 0; index < items.size(); index++) {
            PresentationQueueItem item = items.get(index);
            if (!item.isTerminal() && item.getExpiresAt() != null
                    && item.getExpiresAt() <= currentTimeMillis) {
                items.set(index, item.withStatus(PresentationStatus.CANCELLED,
                        currentTimeMillis));
                cancelled++;
            }
        }
        return cancelled;
    }

    public PresentationQueueItem find(String id) {
        for (PresentationQueueItem item : items) {
            if (item.getId().equals(id)) {
                return item;
            }
        }
        return null;
    }

    private List<PresentationQueueItem> filter(Predicate predicate) {
        List<PresentationQueueItem> result = new ArrayList<>();
        for (PresentationQueueItem item : items) {
            if (predicate.test(item)) {
                result.add(item);
            }
        }
        return Collections.unmodifiableList(result);
    }

    private void sort() {
        items.sort(Comparator.comparingInt(PresentationQueueItem::getPriority).reversed()
                .thenComparingLong(PresentationQueueItem::getCreatedAt)
                .thenComparing(PresentationQueueItem::getId));
    }

    private interface Predicate {
        boolean test(PresentationQueueItem item);
    }
}
