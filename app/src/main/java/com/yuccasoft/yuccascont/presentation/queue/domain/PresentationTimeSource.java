package com.yuccasoft.yuccascont.presentation.queue.domain;

@FunctionalInterface
public interface PresentationTimeSource {
    long currentTimeMillis();
}
