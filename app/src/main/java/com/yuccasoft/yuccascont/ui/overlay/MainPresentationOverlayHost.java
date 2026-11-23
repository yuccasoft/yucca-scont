package com.yuccasoft.yuccascont.ui.overlay;

import android.view.View;
import android.widget.TextView;

import com.google.android.material.button.MaterialButton;
import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.presentation.queue.domain.PresentationQueueItem;
import com.yuccasoft.yuccascont.ui.animation.PresentationAnimationRegistry;

import org.json.JSONException;
import org.json.JSONObject;

import java.util.Objects;

public final class MainPresentationOverlayHost {
    public interface Callbacks {
        void onDisplayed(String id);
        void onAcknowledged(String id);
        void onCompleted(String id);
        void onCancelled(String id);
        void onFailed(String id);
        default void onVisibilityChanged(boolean visible) {
        }
    }

    private final View root;
    private final View panel;
    private final TextView titleView;
    private final TextView bodyView;
    private final MaterialButton continueButton;
    private final View dismissButton;
    private final PresentationAnimationRegistry animations;
    private final Callbacks callbacks;
    private String currentId;
    private String animationId;
    private boolean acknowledgementRequired;
    private boolean acknowledgementReady;
    private boolean dismissible;

    public MainPresentationOverlayHost(View root, Callbacks callbacks) {
        this(root, new PresentationAnimationRegistry(), callbacks);
    }

    public MainPresentationOverlayHost(View root, PresentationAnimationRegistry animations,
                                       Callbacks callbacks) {
        this.root = Objects.requireNonNull(root, "root");
        this.animations = Objects.requireNonNull(animations, "animations");
        this.callbacks = Objects.requireNonNull(callbacks, "callbacks");
        panel = root.findViewById(R.id.presentation_panel);
        titleView = root.findViewById(R.id.presentation_title);
        bodyView = root.findViewById(R.id.presentation_body);
        continueButton = root.findViewById(R.id.presentation_continue);
        dismissButton = root.findViewById(R.id.presentation_dismiss);
        continueButton.setOnClickListener(ignored -> acknowledgeOrComplete());
        panel.setOnClickListener(ignored -> {
            if (acknowledgementReady) {
                acknowledgeOrComplete();
            }
        });
        dismissButton.setOnClickListener(ignored -> dismissOrCancel());
        root.setOnClickListener(ignored -> dismissOrCancel());
        clear();
    }

    public void present(PresentationQueueItem item) {
        clearAnimation();
        PresentationPayload payload;
        try {
            payload = PresentationPayload.parse(item.getPayload());
        } catch (JSONException | IllegalArgumentException exception) {
            failCurrent(item.getId());
            return;
        }
        currentId = item.getId();
        animationId = item.getAnimationId();
        acknowledgementRequired = item.isAcknowledgementRequired();
        acknowledgementReady = false;
        dismissible = payload.dismissible && !acknowledgementRequired;
        titleView.setText(payload.title);
        bodyView.setText(payload.body);
        bodyView.setVisibility(payload.body.isEmpty() ? View.GONE : View.VISIBLE);
        dismissButton.setVisibility(dismissible ? View.VISIBLE : View.GONE);
        continueButton.setVisibility(View.GONE);
        setVisible(true);
        animations.play(animationId, root,
                () -> presentationDisplayed(item),
                () -> failCurrent(item.getId()));
    }

    public boolean handleBack() {
        if (currentId == null || !dismissible) {
            return false;
        }
        dismissOrCancel();
        return true;
    }

    public boolean isVisible() {
        return currentId != null && root.getVisibility() == View.VISIBLE;
    }

    public void clear() {
        clearAnimation();
        currentId = null;
        setVisible(false);
    }

    public void cancel() {
        if (currentId == null) {
            clear();
            return;
        }
        String id = currentId;
        clear();
        callbacks.onCancelled(id);
    }

    private void presentationDisplayed(PresentationQueueItem item) {
        if (!item.getId().equals(currentId)) {
            return;
        }
        callbacks.onDisplayed(item.getId());
        if (!item.getId().equals(currentId)) {
            return;
        }
        if (!item.isAcknowledgementRequired() && item.isAutoComplete()) {
            clear();
            callbacks.onCompleted(item.getId());
        } else {
            acknowledgementReady = true;
            continueButton.setVisibility(View.VISIBLE);
        }
    }

    private void acknowledgeOrComplete() {
        if (currentId == null || !acknowledgementReady) {
            return;
        }
        String id = currentId;
        clear();
        if (acknowledgementRequired) {
            callbacks.onAcknowledged(id);
        } else {
            callbacks.onCompleted(id);
        }
    }

    private void dismissOrCancel() {
        if (currentId != null && dismissible) {
            cancel();
        }
    }

    private void failCurrent(String id) {
        clear();
        callbacks.onFailed(id);
    }

    private void clearAnimation() {
        if (animationId != null) {
            animations.cancel(animationId, root);
        }
        animationId = null;
    }

    private void setVisible(boolean visible) {
        int visibility = visible ? View.VISIBLE : View.GONE;
        if (root.getVisibility() == visibility) {
            return;
        }
        root.setVisibility(visibility);
        callbacks.onVisibilityChanged(visible);
    }

    private static final class PresentationPayload {
        private final String title;
        private final String body;
        private final boolean dismissible;

        private PresentationPayload(String title, String body, boolean dismissible) {
            this.title = title;
            this.body = body;
            this.dismissible = dismissible;
        }

        private static PresentationPayload parse(String value) throws JSONException {
            if (value == null) {
                throw new IllegalArgumentException("payload is required");
            }
            JSONObject json = new JSONObject(value);
            String title = json.optString("title", "");
            if (title.trim().isEmpty()) {
                throw new IllegalArgumentException("payload title is required");
            }
            return new PresentationPayload(title, json.optString("body", ""),
                    json.optBoolean("dismissible", false));
        }
    }
}
