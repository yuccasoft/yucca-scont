package com.yuccasoft.yuccascont.ui.animation;

import android.os.Handler;
import android.os.Looper;
import android.view.View;

import com.yuccasoft.yuccascont.animation.AnimationAssetRepository;
import com.yuccasoft.yuccascont.animation.AnimationResult;
import com.yuccasoft.yuccascont.animation.ResolvedAnimationAsset;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;

public final class PresentationAnimationRegistry {
    public static final String NONE = "none";
    public static final String SCALE_FADE = "scale_fade";

    private final Map<String, PresentationAnimation> animations = new HashMap<>();
    private final AnimationAssetRepository repository;
    private final AnimationRenderer renderer;
    private final ExecutorService executor;
    private final Handler mainHandler;
    private final Object activeLock = new Object();
    private ActivePlay activePlay;
    private long nextGeneration;
    private boolean shutdown;

    public PresentationAnimationRegistry() {
        this(null, null, null, null);
    }

    public PresentationAnimationRegistry(AnimationAssetRepository repository,
                                         AnimationRenderer renderer) {
        this(repository, renderer, Executors.newSingleThreadExecutor(),
                new Handler(Looper.getMainLooper()));
    }

    private PresentationAnimationRegistry(AnimationAssetRepository repository,
                                          AnimationRenderer renderer,
                                          ExecutorService executor, Handler mainHandler) {
        this.repository = repository;
        this.renderer = renderer;
        this.executor = executor;
        this.mainHandler = mainHandler;
        register(NONE, new NoPresentationAnimation());
        register(SCALE_FADE, new ScaleFadePresentationAnimation());
    }

    public void register(String id, PresentationAnimation animation) {
        animations.put(requireText(id, "id"), Objects.requireNonNull(animation, "animation"));
    }

    public boolean play(String animationId, View target, Runnable completion,
                        Runnable failure) {
        String resolvedId = resolveId(animationId);
        PresentationAnimation animation = animations.get(resolvedId);
        if (animation != null) {
            cancelActive();
            try {
                animation.start(Objects.requireNonNull(target, "target"), completion);
                return true;
            } catch (RuntimeException exception) {
                failure.run();
                return false;
            }
        }
        if (repository == null || renderer == null || executor == null || mainHandler == null) {
            failure.run();
            return false;
        }
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(completion, "completion");
        Objects.requireNonNull(failure, "failure");
        ActivePlay play;
        synchronized (activeLock) {
            if (shutdown) {
                postMain(failure);
                return false;
            }
            cancelActiveLocked();
            play = new ActivePlay(resolvedId, target, completion, failure, ++nextGeneration);
            activePlay = play;
        }
        try {
            Future<?> future = executor.submit(() -> resolveAndRender(play));
            synchronized (activeLock) {
                play.taskFuture = future;
            }
            return true;
        } catch (RejectedExecutionException exception) {
            fail(play);
            return false;
        }
    }

    public void cancel(String animationId, View target) {
        String resolvedId = resolveId(animationId);
        PresentationAnimation animation = animations.get(resolvedId);
        if (animation != null) {
            animation.cancel(target);
            return;
        }
        synchronized (activeLock) {
            if (activePlay != null && activePlay.animationId.equals(resolvedId)
                    && activePlay.target == target) {
                cancelActiveLocked();
            } else if (renderer != null) {
                renderer.cancel(target);
            }
        }
    }

    public void shutdown() {
        synchronized (activeLock) {
            if (shutdown) {
                return;
            }
            shutdown = true;
            cancelActiveLocked();
        }
        if (executor != null) {
            executor.shutdownNow();
        }
    }

    private void resolveAndRender(ActivePlay play) {
        Future<AnimationResult<ResolvedAnimationAsset>> preload = repository.preload(
                play.animationId);
        synchronized (activeLock) {
            play.preloadFuture = preload;
            if (!isActiveLocked(play)) {
                preload.cancel(true);
                return;
            }
        }
        try {
            AnimationResult<ResolvedAnimationAsset> result = preload.get();
            if (!isActive(play)) {
                return;
            }
            if (result == null || result.isFailure()) {
                fail(play);
                return;
            }
            if (!isActive(play)) {
                return;
            }
            renderer.render(result.getValue(), play.target, () -> isActive(play),
                    () -> complete(play), () -> fail(play));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            preload.cancel(true);
        } catch (ExecutionException | RuntimeException exception) {
            fail(play);
        }
    }

    private boolean isActive(ActivePlay play) {
        synchronized (activeLock) {
            return isActiveLocked(play);
        }
    }

    private boolean isActiveLocked(ActivePlay play) {
        return activePlay == play && !shutdown && play.generation == nextGeneration;
    }

    private void complete(ActivePlay play) {
        synchronized (activeLock) {
            if (!isActiveLocked(play)) {
                return;
            }
            play.taskFuture = null;
            play.preloadFuture = null;
        }
        play.completion.run();
    }

    private void fail(ActivePlay play) {
        postMain(() -> {
            synchronized (activeLock) {
                if (!isActiveLocked(play)) {
                    return;
                }
                activePlay = null;
                play.taskFuture = null;
                play.preloadFuture = null;
            }
            play.failure.run();
        });
    }

    private void cancelActive() {
        synchronized (activeLock) {
            cancelActiveLocked();
        }
    }

    private void cancelActiveLocked() {
        ActivePlay play = activePlay;
        activePlay = null;
        if (play == null) {
            return;
        }
        play.cancelFutures();
        if (renderer != null) {
            renderer.cancel(play.target);
        }
    }

    private void postMain(Runnable operation) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            operation.run();
        } else {
            mainHandler.post(operation);
        }
    }

    private static String resolveId(String animationId) {
        return animationId == null || animationId.trim().isEmpty() ? NONE : animationId;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is required");
        }
        return value;
    }

    private static final class ActivePlay {
        private final String animationId;
        private final View target;
        private final Runnable completion;
        private final Runnable failure;
        private final long generation;
        private Future<?> taskFuture;
        private Future<AnimationResult<ResolvedAnimationAsset>> preloadFuture;

        private ActivePlay(String animationId, View target, Runnable completion,
                           Runnable failure, long generation) {
            this.animationId = animationId;
            this.target = target;
            this.completion = completion;
            this.failure = failure;
            this.generation = generation;
        }

        private void cancelFutures() {
            if (taskFuture != null) {
                taskFuture.cancel(true);
            }
            if (preloadFuture != null) {
                preloadFuture.cancel(true);
            }
            taskFuture = null;
            preloadFuture = null;
        }
    }
}
