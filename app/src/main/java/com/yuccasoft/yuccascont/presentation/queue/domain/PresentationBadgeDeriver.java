package com.yuccasoft.yuccascont.presentation.queue.domain;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class PresentationBadgeDeriver {
    private PresentationBadgeDeriver() {
    }

    public static Map<String, Boolean> derive(List<PresentationQueueItem> items,
                                               List<String> destinations,
                                               String activeAccountId) {
        Map<String, Boolean> result = new LinkedHashMap<>();
        for (String destination : destinations) {
            boolean shouldBadge = false;
            for (PresentationQueueItem item : items) {
                if (!item.isTerminal() && item.shouldBadge()
                        && (item.getAccountScope() == null
                        || item.getAccountScope().equals(activeAccountId))
                        && destination.equals(item.getDestination())) {
                    shouldBadge = true;
                    break;
                }
            }
            result.put(destination, shouldBadge);
        }
        return Collections.unmodifiableMap(result);
    }
}
