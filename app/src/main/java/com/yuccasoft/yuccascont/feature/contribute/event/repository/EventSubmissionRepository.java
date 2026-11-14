package com.yuccasoft.yuccascont.feature.contribute.event.repository;

import com.yuccasoft.yuccascont.feature.contribute.event.model.EventSubmission;
import com.yuccasoft.yuccascont.feature.contribute.event.model.EventSubmissionResult;

public interface EventSubmissionRepository {
    EventSubmissionResult submit(EventSubmission submission);
}