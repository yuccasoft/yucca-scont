package com.yuccasoft.yuccascont.presentation.startup;

public interface StartupCoordinator {
    interface Listener {
        void onStateChanged(StartupState state);
    }

    void start(Listener listener);

    void cancel();
}