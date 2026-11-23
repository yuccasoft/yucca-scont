package com.yuccasoft.yuccascont.presentation.queue.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueItem;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueRepository;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationRequest;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationStatus;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationTimeSource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;

public final class SharedPreferencesPresentationQueueRepository
        implements PresentationQueueRepository {
    public static final String PREFERENCES = "yucca_presentation_queue";
    public static final String SCHEMA_VERSION_KEY = "schema_version";
    public static final String PRESENTATIONS_KEY = "presentations";
    public static final int CURRENT_SCHEMA_VERSION = PresentationQueueItem.CURRENT_SCHEMA_VERSION;
    /** Terminal presentation records are retained for 30 days before being pruned. */
    public static final long RETENTION_MILLIS = 30L * 24L * 60L * 60L * 1000L;

    private static final Object PROCESS_LOCK = new Object();
    private static final Comparator<PresentationQueueItem> DETERMINISTIC_ORDER =
            Comparator.comparingInt(PresentationQueueItem::getPriority).reversed()
                    .thenComparingLong(PresentationQueueItem::getCreatedAt)
                    .thenComparing(PresentationQueueItem::getId);

    private final SharedPreferences preferences;
    private final PresentationTimeSource timeSource;

    public SharedPreferencesPresentationQueueRepository(Context context) {
        this(context, System::currentTimeMillis);
    }

    public SharedPreferencesPresentationQueueRepository(Context context,
                                                          PresentationTimeSource timeSource) {
        preferences = context.getApplicationContext()
                .getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        this.timeSource = Objects.requireNonNull(timeSource, "timeSource");
        initialize();
    }

    @Override
    public List<PresentationQueueItem> getAll() {
        return copySorted(readAll());
    }

    @Override
    public List<PresentationQueueItem> getPending() {
        return filter(readAll(), item -> !item.isTerminal());
    }

    @Override
    public List<PresentationQueueItem> getPendingForAccount(String accountScope) {
        if (accountScope == null) {
            return Collections.emptyList();
        }
        return filter(readAll(), item -> !item.isTerminal()
                && accountScope.equals(item.getAccountScope()));
    }

    @Override
    public List<PresentationQueueItem> getPendingForDestination(String destination) {
        if (destination == null) {
            return Collections.emptyList();
        }
        return filter(readAll(), item -> !item.isTerminal()
                && destination.equals(item.getDestination()));
    }

    @Override
    public List<PresentationQueueItem> getGlobalPending() {
        return filter(readAll(), item -> !item.isTerminal()
                && item.getAccountScope() == null);
    }

    @Override
    public PresentationQueueItem create(PresentationRequest request) {
        Objects.requireNonNull(request, "request");
        synchronized (PROCESS_LOCK) {
            PresentationQueueItem item = request.toQueueItem();
            List<PresentationQueueItem> items = readAll();
            if (item.getDeduplicationKey() != null) {
                for (PresentationQueueItem existing : items) {
                    if (item.getDeduplicationKey().equals(existing.getDeduplicationKey())) {
                        return existing;
                    }
                }
            }
            items.add(item);
            writeAll(items);
            return item;
        }
    }

    @Override
    public boolean update(PresentationQueueItem presentation) {
        Objects.requireNonNull(presentation, "presentation");
        synchronized (PROCESS_LOCK) {
            List<PresentationQueueItem> items = readAll();
            for (int index = 0; index < items.size(); index++) {
                if (items.get(index).getId().equals(presentation.getId())) {
                    items.set(index, presentation);
                    writeAll(items);
                    return true;
                }
            }
            return false;
        }
    }

    @Override
    public PresentationQueueItem updateStatus(String id, PresentationStatus status,
                                               Long completedAt) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(status, "status");
        synchronized (PROCESS_LOCK) {
            List<PresentationQueueItem> items = readAll();
            PresentationQueueItem updated = null;
            for (int index = 0; index < items.size(); index++) {
                if (items.get(index).getId().equals(id)) {
                    updated = items.get(index).withStatus(status, completedAt);
                    items.set(index, updated);
                    break;
                }
            }
            if (updated != null) {
                writeAll(items);
            }
            return updated;
        }
    }

    @Override
    public PresentationQueueItem acknowledge(String id, long completedAt) {
        Objects.requireNonNull(id, "id");
        synchronized (PROCESS_LOCK) {
            for (PresentationQueueItem item : readAll()) {
                if (item.getId().equals(id)) {
                    return item.isAcknowledgementRequired()
                            && item.getStatus() == PresentationStatus.AWAITING_ACK
                            ? updateStatus(id, PresentationStatus.COMPLETED, completedAt)
                            : null;
                }
            }
            return null;
        }
    }

    @Override
    public PresentationQueueItem cancel(String id, long completedAt) {
        return updateStatus(id, PresentationStatus.CANCELLED, completedAt);
    }

    @Override
    public PresentationQueueItem retry(String id) {
        Objects.requireNonNull(id, "id");
        synchronized (PROCESS_LOCK) {
            List<PresentationQueueItem> items = readAll();
            for (int index = 0; index < items.size(); index++) {
                PresentationQueueItem item = items.get(index);
                if (item.getId().equals(id)) {
                    if (item.getStatus() != PresentationStatus.FAILED
                            || item.getRetryCount() >= item.getMaxRetries()) {
                        return null;
                    }
                    PresentationQueueItem retried = item.withRetry();
                    items.set(index, retried);
                    writeAll(items);
                    return retried;
                }
            }
            return null;
        }
    }

    @Override
    public int cancelExpired(long currentTimeMillis) {
        synchronized (PROCESS_LOCK) {
            List<PresentationQueueItem> items = readAll();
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
            if (cancelled > 0) {
                writeAll(items);
            }
            return cancelled;
        }
    }

    private void initialize() {
        synchronized (PROCESS_LOCK) {
            if (!preferences.contains(SCHEMA_VERSION_KEY)) {
                if (!preferences.edit()
                        .putInt(SCHEMA_VERSION_KEY, CURRENT_SCHEMA_VERSION)
                        .putString(PRESENTATIONS_KEY, "[]")
                        .commit()) {
                    throw new PresentationQueueStateException(
                            "Unable to initialize presentation queue storage");
                }
                return;
            }
            int schemaVersion = preferences.getInt(SCHEMA_VERSION_KEY, -1);
            if (schemaVersion != CURRENT_SCHEMA_VERSION) {
                throw new PresentationQueueStateException(
                        "Unsupported presentation queue storage version: " + schemaVersion);
            }
            List<PresentationQueueItem> items = readAll();
            List<PresentationQueueItem> retained = retainRecent(
                    items, timeSource.currentTimeMillis());
            if (retained.size() != items.size()) {
                writeAll(retained);
            }
        }
    }

    private List<PresentationQueueItem> readAll() {
        synchronized (PROCESS_LOCK) {
            int schemaVersion = preferences.getInt(SCHEMA_VERSION_KEY, -1);
            if (schemaVersion != CURRENT_SCHEMA_VERSION) {
                throw new PresentationQueueStateException(
                        "Unsupported presentation queue storage version: " + schemaVersion);
            }
            return PresentationQueueJsonCodec.decode(
                    preferences.getString(PRESENTATIONS_KEY, null));
        }
    }

    private void writeAll(List<PresentationQueueItem> items) {
        List<PresentationQueueItem> retained = retainRecent(items, timeSource.currentTimeMillis());
        retained.sort(DETERMINISTIC_ORDER);
        if (!preferences.edit()
                .putInt(SCHEMA_VERSION_KEY, CURRENT_SCHEMA_VERSION)
                .putString(PRESENTATIONS_KEY, PresentationQueueJsonCodec.encode(retained))
                .commit()) {
            throw new PresentationQueueStateException("Unable to persist presentation queue storage");
        }
    }

    private static List<PresentationQueueItem> retainRecent(
            List<PresentationQueueItem> items, long now) {
        List<PresentationQueueItem> retained = new ArrayList<>(items);
        for (Iterator<PresentationQueueItem> iterator = retained.iterator(); iterator.hasNext();) {
            PresentationQueueItem item = iterator.next();
            long completedAt = item.getCompletedAt() == null
                    ? item.getCreatedAt() : item.getCompletedAt();
            if (item.isTerminal() && completedAt < now - RETENTION_MILLIS) {
                iterator.remove();
            }
        }
        return retained;
    }

    private static List<PresentationQueueItem> copySorted(List<PresentationQueueItem> items) {
        List<PresentationQueueItem> result = new ArrayList<>(items);
        result.sort(DETERMINISTIC_ORDER);
        return Collections.unmodifiableList(result);
    }

    private static List<PresentationQueueItem> filter(List<PresentationQueueItem> items,
                                                        ItemPredicate predicate) {
        List<PresentationQueueItem> result = new ArrayList<>();
        for (PresentationQueueItem item : items) {
            if (predicate.test(item)) {
                result.add(item);
            }
        }
        return copySorted(result);
    }

    @FunctionalInterface
    private interface ItemPredicate {
        boolean test(PresentationQueueItem item);
    }
}
