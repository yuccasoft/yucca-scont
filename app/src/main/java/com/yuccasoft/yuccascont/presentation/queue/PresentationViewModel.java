package com.yuccasoft.yuccascont.presentation.queue;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.yuccasoft.yuccascont.main.MainSection;
import com.yuccasoft.yuccascont.presentation.queue.api.PresentationOperationResult;
import com.yuccasoft.yuccascont.presentation.queue.api.PresentationQueueManager;
import com.yuccasoft.yuccascont.presentation.queue.coordinator.PresentationQueueProcessor;
import com.yuccasoft.yuccascont.presentation.queue.coordinator.PresentationViewModelLogic;
import com.yuccasoft.yuccascont.presentation.queue.data.SharedPreferencesPresentationQueueRepository;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationBadgeDeriver;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueItem;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueRepository;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationRequest;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationStatus;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationType;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class PresentationViewModel extends AndroidViewModel {
    private final PresentationQueueRepository repository;
    private final PresentationQueueManager manager;
    private final PresentationQueueProcessor processor;
    private final MutableLiveData<Map<String, Boolean>> badges = new MutableLiveData<>();
    private final MutableLiveData<PresentationQueueItem> currentPresentation =
            new MutableLiveData<>();
    private String destination;
    private String activeAccountId;
    private boolean accountLoading;
    private boolean rootVisible;
    private boolean foreground;
    private boolean safe;
    private boolean hostAttached;
    private boolean processorAttached;

    public PresentationViewModel(Application application) {
        this(application, new SharedPreferencesPresentationQueueRepository(application));
    }

    PresentationViewModel(Application application, PresentationQueueRepository repository) {
        super(application);
        this.repository = Objects.requireNonNull(repository, "repository");
        processor = new PresentationQueueProcessor(repository, this::publishCurrent);
        manager = new PresentationQueueManager(repository, System::currentTimeMillis,
                this::afterMutation);
        refreshBadges();
    }

    public PresentationQueueManager getManager() {
        return manager;
    }

    public LiveData<Map<String, Boolean>> getBadges() {
        return badges;
    }

    public LiveData<PresentationQueueItem> getCurrentPresentation() {
        return currentPresentation;
    }

    public void updateContext(String newDestination, String newAccountId,
                              boolean newAccountLoading, boolean newRootVisible,
                              boolean newForeground, boolean newSafe, boolean newHostAttached) {
        boolean identityChanged = !Objects.equals(destination, newDestination)
                || !Objects.equals(activeAccountId, newAccountId);
        destination = newDestination;
        activeAccountId = newAccountId;
        accountLoading = newAccountLoading;
        rootVisible = newRootVisible;
        foreground = newForeground;
        safe = newSafe;
        hostAttached = newHostAttached;
        boolean shouldAttach = shouldAttach();
        boolean keepMandatory = shouldKeepMandatoryGlobal();
        if (!shouldAttach && !keepMandatory) {
            detachProcessor();
        } else if (!processorAttached || (identityChanged && !keepMandatory)) {
            detachProcessor();
            processor.attach(activeAccountId, destination, this::publishCurrent);
            processorAttached = true;
            synchronizeCurrent();
        }
        refreshBadges();
    }

    public PresentationOperationResult<PresentationQueueItem> enqueueAction(
            PresentationRequest request) {
        return manager.enqueueAction(request);
    }

    public PresentationOperationResult<PresentationQueueItem> enqueueNotification(
            PresentationRequest request) {
        return manager.enqueueNotification(request);
    }

    public PresentationOperationResult<PresentationQueueItem> acknowledge(String id) {
        if (!isActive(id)) {
            return PresentationOperationResult.failure("Presentation is not active");
        }
        if (!shouldAttach()) {
            return manager.acknowledge(id);
        }
        try {
            boolean acknowledged = processor.acknowledge(id);
            synchronizeAfterProcessor();
            PresentationQueueItem item = find(id);
            return acknowledged && item != null
                    && item.getStatus() == PresentationStatus.COMPLETED
                    ? PresentationOperationResult.success(item)
                    : PresentationOperationResult.failure(
                            "Presentation is not awaiting acknowledgement");
        } catch (RuntimeException exception) {
            return PresentationOperationResult.failure("Presentation could not be acknowledged");
        }
    }

    public PresentationOperationResult<PresentationQueueItem> cancel(String id) {
        if (!isActive(id)) {
            return manager.cancel(id);
        }
        try {
            boolean cancelled = processor.cancel(id);
            synchronizeAfterProcessor();
            PresentationQueueItem item = find(id);
            return cancelled && item != null && item.getStatus() == PresentationStatus.CANCELLED
                    ? PresentationOperationResult.success(item)
                    : PresentationOperationResult.failure("Presentation could not be cancelled");
        } catch (RuntimeException exception) {
            return PresentationOperationResult.failure("Presentation could not be cancelled");
        }
    }

    public PresentationOperationResult<PresentationQueueItem> retry(String id) {
        return manager.retry(id);
    }

    public void presentationDisplayed(String id) {
        processor.presentationDisplayed(id);
        synchronizeAfterProcessor();
    }

    public void completeWithoutAcknowledgement(String id) {
        processor.completeWithoutAcknowledgement(id);
        synchronizeAfterProcessor();
    }

    public void fail(String id) {
        processor.fail(id);
        synchronizeAfterProcessor();
    }

    public void dismissVisual() {
        currentPresentation.setValue(null);
        detachProcessor();
    }

    public void refresh() {
        refreshBadges();
        if (processorAttached) {
            processor.advance();
            synchronizeCurrent();
        }
    }

    @Override
    protected void onCleared() {
        detachProcessor();
        super.onCleared();
    }

    private void afterMutation() {
        refreshBadges();
        if (!shouldAttach() && !shouldKeepMandatoryGlobal()) {
            detachProcessor();
            return;
        }
        if (processorAttached) {
            processor.reconcile();
            processor.advance();
            synchronizeCurrent();
        }
    }

    private boolean shouldAttach() {
        return PresentationViewModelLogic.shouldAttach(destination, activeAccountId,
                accountLoading, rootVisible, foreground, safe, hostAttached);
    }

    private boolean shouldKeepMandatoryGlobal() {
        PresentationQueueItem active = processor.getActive();
        return active != null && PresentationViewModelLogic.shouldKeepMandatoryGlobal(
                active.getType() == PresentationType.NOTIFICATION
                        && active.getDestination() == null,
                active.isAcknowledgementRequired(), foreground, hostAttached);
    }

    private void synchronizeAfterProcessor() {
        refreshBadges();
        synchronizeCurrent();
    }

    private void synchronizeCurrent() {
        publishCurrent(processor.getActive());
    }

    private void publishCurrent(PresentationQueueItem item) {
        PresentationQueueItem current = currentPresentation.getValue();
        if (current == null && item == null) {
            return;
        }
        if (current != null && item != null && current.getId().equals(item.getId())) {
            return;
        }
        currentPresentation.setValue(item);
    }

    private void detachProcessor() {
        if (processorAttached) {
            processor.detach();
            processorAttached = false;
        }
        if (currentPresentation.getValue() != null) {
            currentPresentation.setValue(null);
        }
    }

    private void refreshBadges() {
        repository.cancelExpired(System.currentTimeMillis());
        List<String> destinations = new ArrayList<>();
        for (MainSection section : MainSection.values()) {
            destinations.add(section.name());
        }
        badges.setValue(PresentationBadgeDeriver.derive(repository.getAll(), destinations,
                activeAccountId));
    }

    private boolean isActive(String id) {
        PresentationQueueItem active = processor.getActive();
        return active != null && active.getId().equals(id);
    }

    private PresentationQueueItem find(String id) {
        for (PresentationQueueItem item : repository.getAll()) {
            if (item.getId().equals(id)) {
                return item;
            }
        }
        return null;
    }
}
