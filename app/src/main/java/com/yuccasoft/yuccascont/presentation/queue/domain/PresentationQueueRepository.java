package com.yuccasoft.yuccascont.presentation.queue.domain;

import java.util.List;

public interface PresentationQueueRepository {
    List<PresentationQueueItem> getAll();
    List<PresentationQueueItem> getPending();
    List<PresentationQueueItem> getPendingForAccount(String accountScope);
    List<PresentationQueueItem> getPendingForDestination(String destination);
    List<PresentationQueueItem> getGlobalPending();
    PresentationQueueItem create(PresentationRequest request);
    boolean update(PresentationQueueItem presentation);
    PresentationQueueItem updateStatus(String id, PresentationStatus status, Long completedAt);
    PresentationQueueItem acknowledge(String id, long completedAt);
    PresentationQueueItem cancel(String id, long completedAt);
    PresentationQueueItem retry(String id);
    int cancelExpired(long currentTimeMillis);
}
