package com.yuccasoft.yuccascont.presentation.queue.coordinator;

import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueItem;

public interface PresentationHost {
    void present(PresentationQueueItem presentation);
}
