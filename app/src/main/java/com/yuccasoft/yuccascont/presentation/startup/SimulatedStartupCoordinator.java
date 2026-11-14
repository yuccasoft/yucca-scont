package com.yuccasoft.yuccascont.presentation.startup;

public final class SimulatedStartupCoordinator implements StartupCoordinator {
    public interface Scheduler {
        void postDelayed(Runnable task, long delayMillis);

        void removeCallbacks(Runnable task);
    }

    private static final long STEP_DELAY_MILLIS = 180;
    private static final StartupState[] SEQUENCE = {
            StartupState.STARTING,
            StartupState.CHECKING_DEVICE,
            StartupState.LOADING_CONFIGURATION,
            StartupState.CHECKING_CONNECTION,
            StartupState.READY
    };

    private final Scheduler scheduler;
    private Listener listener;
    private int nextState;
    private final Runnable advance = this::advance;

    public SimulatedStartupCoordinator(Scheduler scheduler) {
        this.scheduler = scheduler;
    }

    @Override
    public void start(Listener listener) {
        cancel();
        this.listener = listener;
        nextState = 0;
        advance();
    }

    @Override
    public void cancel() {
        scheduler.removeCallbacks(advance);
        listener = null;
    }

    private void advance() {
        if (listener == null) {
            return;
        }
        StartupState state = SEQUENCE[nextState++];
        listener.onStateChanged(state);
        if (listener != null && state != StartupState.READY) {
            scheduler.postDelayed(advance, STEP_DELAY_MILLIS);
        }
    }
}