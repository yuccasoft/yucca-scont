package com.yuccasoft.yuccascont.ui.animation;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.airbnb.lottie.LottieAnimationView;
import com.airbnb.lottie.LottieDrawable;
import com.yuccasoft.yuccascont.MainActivity;
import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.animation.AnimationAsset;
import com.yuccasoft.yuccascont.animation.AnimationFormat;
import com.yuccasoft.yuccascont.animation.ResolvedAnimationAsset;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@RunWith(AndroidJUnit4.class)
public class LottieAnimationRendererTest {
    private static final String VALID_JSON = "{\"v\":\"5.12.2\",\"fr\":24,\"ip\":0,"
            + "\"op\":2,\"w\":64,\"h\":64,\"assets\":[],\"layers\":[]} ";

    @Test
    public void cancellationStopsAndHidesAnimation() throws Exception {
        Context context = new ContextThemeWrapper(
                InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.AppTheme);
        FrameLayout[] targetHolder = new FrameLayout[1];
        LottieAnimationView[] viewHolder = new LottieAnimationView[1];
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            FrameLayout target = new FrameLayout(context);
            LottieAnimationView animationView = new LottieAnimationView(context);
            animationView.setId(R.id.presentation_animation);
            animationView.setVisibility(View.GONE);
            target.addView(animationView);
            targetHolder[0] = target;
            viewHolder[0] = animationView;
        });
        LottieAnimationRenderer renderer = new LottieAnimationRenderer();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            renderer.render(resolved(VALID_JSON), targetHolder[0], () -> true,
                    () -> { }, () -> { });
            renderer.cancel(targetHolder[0]);
        });
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            assertNotNull(viewHolder[0]);
            assertEquals(View.GONE, viewHolder[0].getVisibility());
        });
    }

    @Test
    public void infiniteAnimationCompletesAfterFirstCycleAndKeepsPlaying() throws Exception {
        Context context = new ContextThemeWrapper(
                InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.AppTheme);
        Activity activity = InstrumentationRegistry.getInstrumentation().startActivitySync(
                new Intent(context, MainActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        FrameLayout[] targetHolder = new FrameLayout[1];
        LottieAnimationView[] viewHolder = new LottieAnimationView[1];
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            FrameLayout target = new FrameLayout(activity);
            LottieAnimationView animationView = new LottieAnimationView(activity);
            animationView.setId(R.id.presentation_animation);
            target.addView(animationView);
            ViewGroup content = activity.findViewById(android.R.id.content);
            content.addView(target, new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT));
            targetHolder[0] = target;
            viewHolder[0] = animationView;
        });
        CountDownLatch completed = new CountDownLatch(1);
        AtomicInteger completionCount = new AtomicInteger();

        InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
                new LottieAnimationRenderer().render(resolved(VALID_JSON), targetHolder[0],
                        () -> true, () -> {
                            completionCount.incrementAndGet();
                            completed.countDown();
                        }, () -> { }));

        assertTrue(completed.await(3, TimeUnit.SECONDS));
        InstrumentationRegistry.getInstrumentation().waitForIdleSync();
        assertEquals(LottieDrawable.INFINITE, viewHolder[0].getRepeatCount());
        assertTrue(viewHolder[0].isAnimating());
        assertEquals(1, completionCount.get());
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            ViewGroup content = activity.findViewById(android.R.id.content);
            content.removeView(targetHolder[0]);
            activity.finish();
        });
    }

    @Test
    public void inactiveGuardPreventsStalePlayback() {
        Context context = new ContextThemeWrapper(
                InstrumentationRegistry.getInstrumentation().getTargetContext(), R.style.AppTheme);
        FrameLayout[] targetHolder = new FrameLayout[1];
        LottieAnimationView[] viewHolder = new LottieAnimationView[1];
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            FrameLayout target = new FrameLayout(context);
            LottieAnimationView animationView = new LottieAnimationView(context);
            animationView.setId(R.id.presentation_animation);
            animationView.setVisibility(View.GONE);
            target.addView(animationView);
            targetHolder[0] = target;
            viewHolder[0] = animationView;
        });

        new LottieAnimationRenderer().render(resolved(VALID_JSON), targetHolder[0], () -> false,
                () -> { }, () -> { });

        InstrumentationRegistry.getInstrumentation().runOnMainSync(() ->
                assertEquals(View.GONE, viewHolder[0].getVisibility()));
    }

    private static ResolvedAnimationAsset resolved(String json) {
        AnimationAsset asset = AnimationAsset.bundled("test.animation", 1,
                AnimationFormat.LOTTIE_JSON, "animations/test.json", Collections.emptyMap(),
                null, json.length());
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        return new ResolvedAnimationAsset(asset,
                () -> new ByteArrayInputStream(bytes), null);
    }
}
