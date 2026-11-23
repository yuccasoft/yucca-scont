package com.yuccasoft.yuccascont.ui.animation;

import android.view.View;

public final class ScaleFadePresentationAnimation implements PresentationAnimation {
    private static final long DURATION_MILLIS = 220L;

    @Override
    public void start(View target, Runnable completion) {
        target.animate().cancel();
        target.setAlpha(0f);
        target.setScaleX(0.9f);
        target.setScaleY(0.9f);
        target.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(DURATION_MILLIS)
                .withEndAction(() -> {
                    target.setAlpha(1f);
                    target.setScaleX(1f);
                    target.setScaleY(1f);
                    completion.run();
                })
                .start();
    }

    @Override
    public void cancel(View target) {
        target.animate().cancel();
    }
}
