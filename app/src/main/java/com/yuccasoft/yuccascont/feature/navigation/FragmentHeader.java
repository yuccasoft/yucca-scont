package com.yuccasoft.yuccascont.feature.navigation;

import android.view.View;
import android.widget.ImageButton;
import android.widget.TextView;

import com.yuccasoft.yuccascont.R;

public final class FragmentHeader {
    public interface BackAction {
        void onBack();
    }

    private FragmentHeader() {
    }

    public static void bindRoot(View root, int titleResourceId) {
        bind(root, titleResourceId, null);
    }

    public static void bindSecondary(View root, int titleResourceId, BackAction backAction) {
        if (backAction == null) {
            throw new IllegalArgumentException("backAction is required");
        }
        bind(root, titleResourceId, backAction);
    }

    public static void bindSecondary(View root, CharSequence title, BackAction backAction) {
        if (backAction == null) {
            throw new IllegalArgumentException("backAction is required");
        }
        bindTitle(root, title, backAction);
    }

    public static void setTitle(View root, CharSequence title) {
        ((TextView) root.findViewById(R.id.fragment_header_title)).setText(title);
    }

    public static void setTitle(View root, int titleResourceId) {
        setTitle(root, root.getResources().getString(titleResourceId));
    }

    public static void configureAction(View root, int iconResourceId,
                                       int contentDescriptionResourceId,
                                       View.OnClickListener action) {
        ImageButton button = root.findViewById(R.id.fragment_header_action);
        button.setImageResource(iconResourceId);
        button.setContentDescription(root.getResources().getString(contentDescriptionResourceId));
        button.setVisibility(View.VISIBLE);
        button.setOnClickListener(action);
        root.findViewById(R.id.fragment_header_progress).setVisibility(View.GONE);
    }

    public static void setActionLoading(View root, boolean loading) {
        View action = root.findViewById(R.id.fragment_header_action);
        View progress = root.findViewById(R.id.fragment_header_progress);
        action.setVisibility(loading ? View.GONE : View.VISIBLE);
        progress.setVisibility(loading ? View.VISIBLE : View.GONE);
    }

    private static void bind(View root, int titleResourceId, BackAction backAction) {
        bindTitle(root, root.getResources().getString(titleResourceId), backAction);
    }

    private static void bindTitle(View root, CharSequence title, BackAction backAction) {
        setTitle(root, title);
        View back = root.findViewById(R.id.fragment_header_back);
        boolean hasBackAction = backAction != null;
        back.setVisibility(hasBackAction ? View.VISIBLE : View.GONE);
        back.setOnClickListener(hasBackAction ? ignored -> backAction.onBack() : null);
        root.findViewById(R.id.fragment_header_action).setVisibility(View.GONE);
        root.findViewById(R.id.fragment_header_progress).setVisibility(View.GONE);
    }
}
