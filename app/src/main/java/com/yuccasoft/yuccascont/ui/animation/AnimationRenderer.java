package com.yuccasoft.yuccascont.ui.animation;

import android.view.View;

import com.yuccasoft.yuccascont.animation.ResolvedAnimationAsset;

import java.util.function.BooleanSupplier;

public interface AnimationRenderer {
    void render(ResolvedAnimationAsset asset, View target, BooleanSupplier shouldStart,
                Runnable completion, Runnable failure);

    void cancel(View target);
}
