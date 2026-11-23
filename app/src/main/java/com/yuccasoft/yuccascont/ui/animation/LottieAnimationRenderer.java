package com.yuccasoft.yuccascont.ui.animation;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.os.Handler;
import android.os.Looper;
import android.view.View;

import com.airbnb.lottie.LottieDrawable;
import com.airbnb.lottie.LottieAnimationView;
import com.airbnb.lottie.LottieComposition;
import com.airbnb.lottie.LottieCompositionFactory;
import com.airbnb.lottie.LottieResult;
import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.animation.AnimationFormat;
import com.yuccasoft.yuccascont.animation.ResolvedAnimationAsset;

import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.WeakReference;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

public final class LottieAnimationRenderer implements AnimationRenderer {
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final Map<View, RenderState> states = new IdentityHashMap<>();

    @Override
    public void render(ResolvedAnimationAsset asset, View target, BooleanSupplier shouldStart,
                       Runnable completion, Runnable failure) {
        Objects.requireNonNull(asset, "asset");
        Objects.requireNonNull(target, "target");
        Objects.requireNonNull(shouldStart, "shouldStart");
        Objects.requireNonNull(completion, "completion");
        Objects.requireNonNull(failure, "failure");
        long generation = begin(target);
        if (Thread.currentThread().isInterrupted()) {
            fail(target, generation, failure);
            return;
        }
        if (asset.getFormat() != AnimationFormat.LOTTIE_JSON) {
            fail(target, generation, failure);
            return;
        }
        LottieResult<LottieComposition> parsed;
        try (InputStream input = asset.getInput().open()) {
            parsed = LottieCompositionFactory.fromJsonInputStreamSync(input,
                    asset.getId() + ":" + asset.getVersion());
        } catch (IOException | RuntimeException | LinkageError exception) {
            fail(target, generation, failure);
            return;
        }
        if (parsed == null || parsed.getException() != null || parsed.getValue() == null
                || Thread.currentThread().isInterrupted()) {
            fail(target, generation, failure);
            return;
        }
        post(target, () -> start(target, generation, parsed.getValue(), shouldStart,
                completion, failure));
    }

    @Override
    public void cancel(View target) {
        Objects.requireNonNull(target, "target");
        RenderState state;
        synchronized (states) {
            state = states.remove(target);
        }
        if (state == null) {
            post(target, () -> {
                LottieAnimationView animationView = findAnimationView(target);
                if (animationView != null) {
                    stopAndHide(animationView, null);
                }
            });
            return;
        }
        post(target, () -> stopState(state));
    }

    private void start(View target, long generation, LottieComposition composition,
                       BooleanSupplier shouldStart, Runnable completion, Runnable failure) {
        RenderState state = getState(target, generation);
        if (state == null) {
            return;
        }
        if (!shouldStart.getAsBoolean()) {
            stopState(removeState(target, generation));
            return;
        }
        LottieAnimationView animationView = findAnimationView(target);
        if (animationView == null) {
            failOnMain(target, generation, failure);
            return;
        }
        try {
            stopAndHide(animationView, state.animationView.get() == animationView
                    ? state.listener.get() : null);
            state.animationView = new WeakReference<>(animationView);
            WeakReference<LottieAnimationView> viewReference =
                    new WeakReference<>(animationView);
            AnimatorListenerAdapter listener = new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animator) {
                    if (getState(target, generation) == null) {
                        return;
                    }
                    LottieAnimationView view = viewReference.get();
                    if (view != null) {
                        view.removeAnimatorListener(this);
                        view.setProgress(1f);
                    }
                    removeCompletedState(target, generation);
                    notifyFirstCycleCompleted(state, completion);
                }

                @Override
                public void onAnimationRepeat(Animator animator) {
                    notifyFirstCycleCompleted(state, completion);
                }
            };
            state.listener = new WeakReference<>(listener);
            animationView.setRepeatCount(LottieDrawable.INFINITE);
            animationView.setComposition(composition);
            animationView.setProgress(0f);
            animationView.setVisibility(View.VISIBLE);
            animationView.addAnimatorListener(listener);
            animationView.playAnimation();
        } catch (RuntimeException | LinkageError exception) {
            stopAndHide(animationView, state.listener.get());
            failOnMain(target, generation, failure);
        }
    }

    private long begin(View target) {
        synchronized (states) {
            RenderState previous = states.get(target);
            long generation = previous == null ? 1L : previous.generation + 1L;
            states.put(target, new RenderState(generation));
            return generation;
        }
    }

    private void fail(View target, long generation, Runnable failure) {
        post(target, () -> failOnMain(target, generation, failure));
    }

    private void failOnMain(View target, long generation, Runnable failure) {
        if (getState(target, generation) == null) {
            return;
        }
        RenderState removed = removeState(target, generation);
        stopState(removed);
        failure.run();
    }

    private RenderState getState(View target, long generation) {
        synchronized (states) {
            RenderState state = states.get(target);
            return state != null && state.generation == generation ? state : null;
        }
    }

    private RenderState removeState(View target, long generation) {
        synchronized (states) {
            RenderState state = states.get(target);
            if (state == null || state.generation != generation) {
                return null;
            }
            return states.remove(target);
        }
    }

    private void removeCompletedState(View target, long generation) {
        RenderState state = removeState(target, generation);
        if (state != null) {
            state.listener.clear();
            state.animationView.clear();
        }
    }

    private static void notifyFirstCycleCompleted(RenderState state, Runnable completion) {
        if (state.firstCycleCompleted) {
            return;
        }
        state.firstCycleCompleted = true;
        completion.run();
    }

    private static LottieAnimationView findAnimationView(View target) {
        if (target instanceof LottieAnimationView) {
            return (LottieAnimationView) target;
        }
        View found = target.findViewById(R.id.presentation_animation);
        return found instanceof LottieAnimationView ? (LottieAnimationView) found : null;
    }

    private static void stopState(RenderState state) {
        if (state == null) {
            return;
        }
        LottieAnimationView animationView = state.animationView.get();
        AnimatorListenerAdapter listener = state.listener.get();
        if (animationView != null) {
            stopAndHide(animationView, listener);
        }
        state.listener.clear();
        state.animationView.clear();
    }

    private static void stopAndHide(LottieAnimationView animationView,
                                    AnimatorListenerAdapter listener) {
        if (listener != null) {
            animationView.removeAnimatorListener(listener);
        }
        animationView.cancelAnimation();
        animationView.setVisibility(View.GONE);
    }

    private void post(View target, Runnable operation) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            operation.run();
        } else {
            mainHandler.post(operation);
        }
    }

    private static final class RenderState {
        private long generation;
        private boolean firstCycleCompleted;
        private WeakReference<LottieAnimationView> animationView = new WeakReference<>(null);
        private WeakReference<AnimatorListenerAdapter> listener = new WeakReference<>(null);

        private RenderState(long generation) {
            this.generation = generation;
        }
    }
}
