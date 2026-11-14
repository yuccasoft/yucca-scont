package com.yuccasoft.yuccascont.feature.contribute.event.model;

public final class EventSubmissionResult {
    public enum ErrorCode {
        VALIDATION,
        ATTACHMENT_UPLOAD,
        NETWORK,
        TIMEOUT,
        SERVER,
        SERIALIZATION,
        UNKNOWN
    }

    private final boolean successful;
    private final boolean mockResult;
    private final String eventId;
    private final ErrorCode errorCode;
    private final String errorMessage;

    private EventSubmissionResult(boolean successful, boolean mockResult, String eventId,
                                  ErrorCode errorCode, String errorMessage) {
        this.successful = successful;
        this.mockResult = mockResult;
        this.eventId = eventId;
        this.errorCode = errorCode;
        this.errorMessage = errorMessage;
    }

    public static EventSubmissionResult success(String eventId, boolean mockResult) {
        return new EventSubmissionResult(true, mockResult, eventId, null, null);
    }

    public static EventSubmissionResult failure(ErrorCode errorCode, String message) {
        return new EventSubmissionResult(false, false, null, errorCode, message);
    }

    public boolean isSuccessful() {
        return successful;
    }

    public boolean isMockResult() {
        return mockResult;
    }

    public String getEventId() {
        return eventId;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}