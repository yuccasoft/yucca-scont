package com.yuccasoft.yuccascont.ui.animation;

import android.view.View;

public interface PresentationAnimation {
    void start(View target, Runnable completion);
    void cancel(View target);
}
