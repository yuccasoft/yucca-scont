package com.yuccasoft.yuccascont.presentation.startup;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class SimulatedStartupCoordinatorTest {
    private final TestScheduler scheduler = new TestScheduler();
    private final StartupCoordinator coordinator = new SimulatedStartupCoordinator(scheduler);
    private final List<StartupState> states = new ArrayList<>();

    @Test
    public void emitsEachStateAndStopsAfterReady() {
        coordinator.start(states::add);
        assertEquals(Arrays.asList(StartupState.STARTING), states);

        while (scheduler.hasPendingTask()) {
            scheduler.runNext();
        }

        assertEquals(Arrays.asList(StartupState.STARTING, StartupState.CHECKING_DEVICE,
                StartupState.LOADING_CONFIGURATION, StartupState.CHECKING_CONNECTION,
                StartupState.READY), states);
        assertFalse(scheduler.hasPendingTask());
    }

    @Test
    public void cancelRemovesPendingUpdates() {
        coordinator.start(states::add);
        assertTrue(scheduler.hasPendingTask());
        coordinator.cancel();

        assertFalse(scheduler.hasPendingTask());
        assertEquals(Arrays.asList(StartupState.STARTING), states);
    }

    @Test
    public void cancellationDuringNotificationDoesNotScheduleAnotherUpdate() {
        coordinator.start(state -> {
            states.add(state);
            coordinator.cancel();
        });

        assertEquals(Arrays.asList(StartupState.STARTING), states);
        assertFalse(scheduler.hasPendingTask());
    }

    @Test
    public void restartingReplacesPendingListener() {
        List<StartupState> replacementStates = new ArrayList<>();
        coordinator.start(states::add);
        coordinator.start(replacementStates::add);
        scheduler.runNext();

        assertEquals(Arrays.asList(StartupState.STARTING), states);
        assertEquals(Arrays.asList(StartupState.STARTING, StartupState.CHECKING_DEVICE),
                replacementStates);
    }

    private static final class TestScheduler implements SimulatedStartupCoordinator.Scheduler {
        private Runnable pending;

        @Override
        public void postDelayed(Runnable task, long delayMillis) {
            pending = task;
        }

        @Override
        public void removeCallbacks(Runnable task) {
            if (pending == task) {
                pending = null;
            }
        }

        boolean hasPendingTask() {
            return pending != null;
        }

        void runNext() {
            Runnable task = pending;
            pending = null;
            task.run();
        }
    }
}