package com.yuccasoft.yuccascont.ui.animation;

import android.view.View;

public final class NoPresentationAnimation implements PresentationAnimation {
    @Override
    public void start(View target, Runnable completion) {
        target.setAlpha(1f);
        target.setScaleX(1f);
        target.setScaleY(1f);
        completion.run();
    }

    @Override
    public void cancel(View target) {
        target.animate().cancel();
    }
}
