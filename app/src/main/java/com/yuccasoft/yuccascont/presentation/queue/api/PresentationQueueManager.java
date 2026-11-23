package com.yuccasoft.yuccascont.presentation.queue.api;

import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueItem;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueRepository;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationRequest;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationStatus;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationTimeSource;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public final class PresentationQueueManager {
    public interface Listener {
        void onQueueChanged();
    }

    private final PresentationQueueRepository repository;
    private final PresentationTimeSource timeSource;
    private final Listener listener;

    public PresentationQueueManager(PresentationQueueRepository repository) {
        this(repository, System::currentTimeMillis, () -> { });
    }

    public PresentationQueueManager(PresentationQueueRepository repository,
                                    PresentationTimeSource timeSource) {
        this(repository, timeSource, () -> { });
    }

    public PresentationQueueManager(PresentationQueueRepository repository,
                                    PresentationTimeSource timeSource, Listener listener) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.timeSource = Objects.requireNonNull(timeSource, "timeSource");
        this.listener = Objects.requireNonNull(listener, "listener");
    }

    public PresentationOperationResult<PresentationQueueItem> enqueueAction(
            PresentationRequest request) {
        return enqueue(request, PresentationType.ACTION);
    }

    public PresentationOperationResult<PresentationQueueItem> enqueueNotification(
            PresentationRequest request) {
        return enqueue(request, PresentationType.NOTIFICATION);
    }

    public PresentationOperationResult<List<PresentationQueueItem>> queryPendingForDestination(
            String destination, String activeAccountId) {
        if (!isText(destination)) {
            return PresentationOperationResult.failure("destination is required");
        }
        try {
            List<PresentationQueueItem> result = new ArrayList<>();
            for (PresentationQueueItem item : repository.getPending()) {
                if (!item.isTerminal()
                        && (destination.equals(item.getDestination())
                        || item.getDestination() == null)
                        && isVisibleToAccount(item, activeAccountId)) {
                    result.add(item);
                }
            }
            return PresentationOperationResult.success(Collections.unmodifiableList(result));
        } catch (RuntimeException exception) {
            return PresentationOperationResult.failure("Unable to query presentations");
        }
    }

    public PresentationOperationResult<List<PresentationQueueItem>> queryGlobalPending(
            String activeAccountId) {
        try {
            List<PresentationQueueItem> result = new ArrayList<>();
            for (PresentationQueueItem item : repository.getPending()) {
                if (!item.isTerminal() && item.getDestination() == null
                        && isVisibleToAccount(item, activeAccountId)) {
                    result.add(item);
                }
            }
            return PresentationOperationResult.success(Collections.unmodifiableList(result));
        } catch (RuntimeException exception) {
            return PresentationOperationResult.failure("Unable to query presentations");
        }
    }

    public PresentationOperationResult<PresentationQueueItem> acknowledge(String id) {
        if (!isText(id)) {
            return PresentationOperationResult.failure("id is required");
        }
        try {
            PresentationQueueItem existing = find(id);
            if (existing == null || !existing.isAcknowledgementRequired()
                    || existing.getStatus() != PresentationStatus.AWAITING_ACK) {
                return PresentationOperationResult.failure(
                        "Presentation is not awaiting acknowledgement");
            }
            return notifyMutation(result(repository.acknowledge(id,
                            timeSource.currentTimeMillis()),
                    "Presentation could not be acknowledged"));
        } catch (RuntimeException exception) {
            return PresentationOperationResult.failure("Presentation could not be acknowledged");
        }
    }

    public PresentationOperationResult<PresentationQueueItem> cancel(String id) {
        if (!isText(id)) {
            return PresentationOperationResult.failure("id is required");
        }
        try {
            PresentationQueueItem existing = find(id);
            if (existing == null || existing.isTerminal()) {
                return PresentationOperationResult.failure(
                        "Presentation is unavailable for cancellation");
            }
            return notifyMutation(result(repository.cancel(id, timeSource.currentTimeMillis()),
                    "Presentation could not be cancelled"));
        } catch (RuntimeException exception) {
            return PresentationOperationResult.failure("Presentation could not be cancelled");
        }
    }

    public PresentationOperationResult<PresentationQueueItem> retry(String id) {
        if (!isText(id)) {
            return PresentationOperationResult.failure("id is required");
        }
        try {
            return notifyMutation(result(repository.retry(id),
                    "Presentation cannot be retried"));
        } catch (RuntimeException exception) {
            return PresentationOperationResult.failure("Presentation cannot be retried");
        }
    }

    private PresentationOperationResult<PresentationQueueItem> enqueue(
            PresentationRequest request, PresentationType expectedType) {
        if (request == null) {
            return PresentationOperationResult.failure("request is required");
        }
        PresentationQueueItem candidate = request.toQueueItem();
        if (candidate.getType() != expectedType) {
            return PresentationOperationResult.failure("request has the wrong presentation type");
        }
        if (expectedType == PresentationType.ACTION
                && (!isText(candidate.getAccountScope()) || !isText(candidate.getDestination()))) {
            return PresentationOperationResult.failure(
                    "Action requires account scope and destination");
        }
        try {
            return notifyMutation(PresentationOperationResult.success(repository.create(request)));
        } catch (RuntimeException exception) {
            return PresentationOperationResult.failure("Unable to enqueue presentation");
        }
    }

    private PresentationOperationResult<PresentationQueueItem> notifyMutation(
            PresentationOperationResult<PresentationQueueItem> operation) {
        if (operation.isSuccess()) {
            listener.onQueueChanged();
        }
        return operation;
    }

    private PresentationQueueItem find(String id) {
        for (PresentationQueueItem item : repository.getAll()) {
            if (item.getId().equals(id)) {
                return item;
            }
        }
        return null;
    }

    private static PresentationOperationResult<PresentationQueueItem> result(
            PresentationQueueItem item, String error) {
        return item == null ? PresentationOperationResult.failure(error)
                : PresentationOperationResult.success(item);
    }

    private static boolean isVisibleToAccount(PresentationQueueItem item, String accountId) {
        return item.getAccountScope() == null
                || item.getAccountScope().equals(accountId);
    }

    private static boolean isText(String value) {
        return value != null && !value.trim().isEmpty();
    }
}
