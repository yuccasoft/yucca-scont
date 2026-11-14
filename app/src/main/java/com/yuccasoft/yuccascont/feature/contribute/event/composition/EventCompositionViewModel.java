package com.yuccasoft.yuccascont.feature.contribute.event.composition;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.yuccasoft.yuccascont.feature.contribute.event.model.EventAttachment;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventMessage;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventSubmission;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventSubmissionResult;
import com.yuccasoft.yuccascont.feature.contribute.event.model.MessageContent;
import com.yuccasoft.yuccascont.feature.contribute.event.repository.EventSubmissionRepository;
import com.yuccasoft.yuccascont.feature.contribute.event.repository.MockEventSubmissionRepository;
import com.yuccasoft.yuccascont.feature.contribute.event.serializer.EventSubmissionSerializer;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class EventCompositionViewModel extends AndroidViewModel {
    private final MutableLiveData<EventCompositionUiState> state = new MutableLiveData<>();
    private final List<EventMessage> messages = new ArrayList<>();
    private final List<EventAttachment> attachments = new ArrayList<>();
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final EventSubmissionRepository repository;
    private String eventType;
    private String eventTitle;
    private String draftText = "";
    private boolean submitting;
    private EventSubmissionResult result;
    private EventSubmission pendingSubmission;

    public EventCompositionViewModel(@NonNull Application application) {
        this(application, new MockEventSubmissionRepository(new EventSubmissionSerializer()));
    }

    public EventCompositionViewModel(@NonNull Application application,
                                     EventSubmissionRepository repository) {
        super(application);
        this.repository = repository;
        publish();
    }

    public LiveData<EventCompositionUiState> getState() {
        return state;
    }

    public void setEventType(String code, String title) {
        if (code != null && !code.trim().isEmpty()) {
            eventType = code;
        }
        if (title != null && !title.trim().isEmpty()) {
            eventTitle = title;
        }
        publish();
    }

    public void addMessage(String text) {
        if (text == null || text.trim().isEmpty() || submitting) {
            return;
        }
        messages.add(EventMessage.userText(text.trim(), System.currentTimeMillis()));
        draftText = "";
        pendingSubmission = null;
        result = null;
        publish();
    }

    public void addAttachments(List<EventAttachment> selected) {
        if (selected == null || submitting) {
            return;
        }
        for (EventAttachment attachment : selected) {
            boolean alreadyAdded = false;
            for (EventAttachment current : attachments) {
                if (current.getContentUri().equals(attachment.getContentUri())) {
                    alreadyAdded = true;
                    break;
                }
            }
            if (!alreadyAdded) {
                attachments.add(attachment);
                messages.add(EventMessage.userAttachment(createAttachmentContent(attachment),
                        System.currentTimeMillis()));
            }
        }
        pendingSubmission = null;
        result = null;
        publish();
    }

    public EventAttachment removeAttachment(String attachmentId) {
        if (submitting) {
            return null;
        }
        EventAttachment removed = null;
        for (int index = 0; index < attachments.size(); index++) {
            if (attachments.get(index).getId().equals(attachmentId)) {
                removed = attachments.remove(index);
                break;
            }
        }
        if (removed != null) {
            for (int index = messages.size() - 1; index >= 0; index--) {
                EventMessage message = messages.get(index);
                boolean containsAttachment = false;
                for (MessageContent content : message.getContent()) {
                    if (attachmentId.equals(content.getAttachmentId())) {
                        containsAttachment = true;
                        break;
                    }
                }
                if (containsAttachment) {
                    messages.remove(index);
                }
            }
            pendingSubmission = null;
            result = null;
            publish();
        }
        return removed;
    }

    public boolean hasUnsavedContent() {
        return !messages.isEmpty() || !attachments.isEmpty() || !draftText.trim().isEmpty();
    }

    public String getDraftText() {
        return draftText;
    }

    public void setDraftText(String text) {
        draftText = text == null ? "" : text;
    }

    public boolean isSubmitting() {
        return submitting;
    }

    public void consumeResult() {
        result = null;
        publish();
    }

    public void submit() {
        if (submitting || result != null && result.isSuccessful()) {
            return;
        }
        if (eventType == null || eventType.trim().isEmpty()) {
            result = EventSubmissionResult.failure(EventSubmissionResult.ErrorCode.VALIDATION,
                    "Event type is required");
            publish();
            return;
        }
        if (pendingSubmission == null) {
            pendingSubmission = EventSubmission.create(eventType, messages, attachments,
                    System.currentTimeMillis());
        }
        submitting = true;
        result = null;
        publish();
        EventSubmission request = pendingSubmission;
        executor.execute(() -> {
            EventSubmissionResult response;
            try {
                response = repository.submit(request);
            } catch (RuntimeException exception) {
                response = EventSubmissionResult.failure(EventSubmissionResult.ErrorCode.UNKNOWN,
                        exception.getLocalizedMessage());
            }
            EventSubmissionResult finalResponse = response;
            mainHandler.post(() -> {
                submitting = false;
                result = finalResponse;
                publish();
            });
        });
    }

    @Override
    protected void onCleared() {
        executor.shutdownNow();
    }

    private MessageContent createAttachmentContent(EventAttachment attachment) {
        String mimeType = attachment.getMimeType();
        String type = mimeType != null && mimeType.startsWith("image/")
                ? MessageContent.TYPE_IMAGE
                : mimeType != null && mimeType.startsWith("video/")
                ? MessageContent.TYPE_VIDEO
                : mimeType != null && mimeType.startsWith("audio/")
                ? MessageContent.TYPE_AUDIO : MessageContent.TYPE_FILE;
        java.util.Map<String, String> metadata = new java.util.HashMap<>();
        metadata.put("file_name", attachment.getFileName());
        metadata.put("mime_type", attachment.getMimeType());
        return MessageContent.attachment(type, attachment.getId(), metadata);
    }

    private void publish() {
        state.setValue(new EventCompositionUiState(eventType, eventTitle, messages,
                attachments, submitting, result));
    }
}