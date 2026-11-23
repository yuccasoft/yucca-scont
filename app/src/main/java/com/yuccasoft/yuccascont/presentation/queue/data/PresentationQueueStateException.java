package com.yuccasoft.yuccascont.presentation.queue.data;

public final class PresentationQueueStateException extends IllegalStateException {
    public PresentationQueueStateException(String message) {
        super(message);
    }

    public PresentationQueueStateException(String message, Throwable cause) {
        super(message, cause);
    }
}
