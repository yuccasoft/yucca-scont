package com.yuccasoft.yuccascont.presentation.queue.coordinator;

import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueItem;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueRepository;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationStatus;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationTimeSource;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

public final class PresentationQueueProcessor {
    private static final Comparator<PresentationQueueItem> QUEUE_ORDER =
            Comparator.comparingInt(PresentationQueueProcessor::destinationRank)
                    .thenComparing(Comparator.comparingInt(PresentationQueueItem::getPriority).reversed())
                    .thenComparingLong(PresentationQueueItem::getCreatedAt)
                    .thenComparing(PresentationQueueItem::getId);

    private final PresentationQueueRepository repository;
    private final PresentationHost defaultHost;
    private final PresentationTimeSource timeSource;
    private PresentationHost attachedHost;
    private String activeId;
    private String activeAccount;
    private String activeDestination;

    public PresentationQueueProcessor(PresentationQueueRepository repository) {
        this(repository, null, System::currentTimeMillis);
    }

    public PresentationQueueProcessor(PresentationQueueRepository repository,
                                      PresentationHost host) {
        this(repository, host, System::currentTimeMillis);
    }

    public PresentationQueueProcessor(PresentationQueueRepository repository,
                                      PresentationHost host,
                                      PresentationTimeSource timeSource) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.defaultHost = host;
        this.timeSource = Objects.requireNonNull(timeSource, "timeSource");
    }

    public void attach(String accountScope, String destination) {
        if (defaultHost == null) {
            throw new IllegalStateException("A host must be supplied when attaching");
        }
        attach(accountScope, destination, defaultHost);
    }

    public void attach(String accountScope, String destination, PresentationHost host) {
        activeAccount = accountScope;
        activeDestination = requireDestination(destination);
        attachedHost = Objects.requireNonNull(host, "host");
        activeId = null;
        long now = timeSource.currentTimeMillis();
        repository.cancelExpired(now);
        for (PresentationQueueItem item : repository.getAll()) {
            if (item.getStatus() == PresentationStatus.PRESENTING
                    || item.getStatus() == PresentationStatus.AWAITING_ACK) {
                repository.updateStatus(item.getId(), PresentationStatus.PENDING, null);
            }
        }
        advance();
    }

    public void detach() {
        activeId = null;
        activeAccount = null;
        activeDestination = null;
        attachedHost = null;
    }

    public PresentationQueueItem getActive() {
        if (activeId == null) {
            return null;
        }
        for (PresentationQueueItem item : repository.getAll()) {
            if (item.getId().equals(activeId)) {
                return item;
            }
        }
        return null;
    }

    public void advance() {
        if (activeId != null || activeDestination == null || attachedHost == null) {
            return;
        }
        List<PresentationQueueItem> eligible = new ArrayList<>();
        for (PresentationQueueItem item : repository.getPending()) {
            if (isEligible(item)) {
                eligible.add(item);
            }
        }
        eligible.sort(QUEUE_ORDER);
        if (eligible.isEmpty()) {
            return;
        }
        PresentationQueueItem selected = repository.updateStatus(eligible.get(0).getId(),
                PresentationStatus.PRESENTING, null);
        if (selected == null) {
            return;
        }
        activeId = selected.getId();
        try {
            attachedHost.present(selected);
        } catch (RuntimeException exception) {
            fail(selected.getId());
        }
    }

    public void presentationDisplayed(String id) {
        if (!isActive(id)) {
            return;
        }
        PresentationQueueItem active = getActive();
        if (active.isAcknowledgementRequired() || !active.isAutoComplete()) {
            repository.updateStatus(id, PresentationStatus.AWAITING_ACK, null);
            return;
        }
        completeAndAdvance(id);
    }

    public boolean acknowledge(String id) {
        if (!isActive(id)) {
            return false;
        }
        PresentationQueueItem active = getActive();
        if (!active.isAcknowledgementRequired()
                || active.getStatus() != PresentationStatus.AWAITING_ACK) {
            return false;
        }
        completeAndAdvance(id);
        return true;
    }

    public boolean cancel(String id) {
        PresentationQueueItem cancelled = repository.cancel(id, timeSource.currentTimeMillis());
        if (cancelled == null) {
            return false;
        }
        if (id.equals(activeId)) {
            activeId = null;
            advance();
        }
        return true;
    }

    public void fail(String id) {
        if (id.equals(activeId)) {
            repository.updateStatus(id, PresentationStatus.FAILED,
                    timeSource.currentTimeMillis());
            activeId = null;
            advance();
        }
    }

    public boolean retry(String id) {
        PresentationQueueItem retried = repository.retry(id);
        if (retried == null) {
            return false;
        }
        advance();
        return true;
    }

    public void reconcile() {
        PresentationQueueItem active = getActive();
        if (activeId == null || active != null && !active.isTerminal()) {
            return;
        }
        activeId = null;
        advance();
    }

    public void completeWithoutAcknowledgement(String id) {
        if (!isActive(id)) {
            return;
        }
        PresentationQueueItem active = getActive();
        if (!active.isAcknowledgementRequired() && !active.isAutoComplete()
                && active.getStatus() == PresentationStatus.AWAITING_ACK) {
            completeAndAdvance(id);
        }
    }

    private boolean isEligible(PresentationQueueItem item) {
        if (item.getAccountScope() != null && !item.getAccountScope().equals(activeAccount)) {
            return false;
        }
        if (item.getType() == PresentationType.ACTION) {
            return activeDestination.equals(item.getDestination())
                    && item.getAccountScope() != null
                    && item.getAccountScope().equals(activeAccount);
        }
        return item.getDestination() == null
                || activeDestination.equals(item.getDestination());
    }

    private static int destinationRank(PresentationQueueItem item) {
        return item.getDestination() == null ? 1 : 0;
    }

    private void completeAndAdvance(String id) {
        repository.updateStatus(id, PresentationStatus.COMPLETED,
                timeSource.currentTimeMillis());
        activeId = null;
        advance();
    }

    private boolean isActive(String id) {
        return id != null && id.equals(activeId);
    }

    private static String requireDestination(String destination) {
        if (destination == null || destination.trim().isEmpty()) {
            throw new IllegalArgumentException("destination is required");
        }
        return destination;
    }
}
