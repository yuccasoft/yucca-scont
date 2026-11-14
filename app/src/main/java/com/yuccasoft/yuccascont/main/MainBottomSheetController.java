package com.yuccasoft.yuccascont.main;

import android.app.Activity;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.yuccasoft.yuccascont.feature.contribute.action.ContributionAction;
import com.yuccasoft.yuccascont.feature.contribute.ui.ContributeSheetController;
import com.yuccasoft.yuccascont.feature.explore.ui.ExploreSheetController;
import com.yuccasoft.yuccascont.feature.business.ui.BusinessSheetController;
import com.yuccasoft.yuccascont.MainActivity;
import com.yuccasoft.yuccascont.R;

public final class MainBottomSheetController {
    public static final String STATE_SECTION = "main_section";
    public static final String STATE_BOTTOM_SHEET = "main_bottom_sheet_state";

    private final Activity activity;
    private final BottomSheetBehavior<View> behavior;
    private final FrameLayout contentHost;
    private final TextView titleView;
    private final ContributeSheetController.ActionListener contributionActionListener;
    private ExploreSheetController exploreController;
    private BusinessSheetController businessController;
    private ContributeSheetController contributeController;
    private MainSection selectedSection = MainSection.EXPLORE;
    private int transitionToken;

    public MainBottomSheetController(Activity activity, View sheet, FrameLayout contentHost,
                                     TextView titleView,
                                     ContributeSheetController.ActionListener actionListener,
                                     Bundle savedInstanceState) {
        this.activity = activity;
        this.behavior = BottomSheetBehavior.from(sheet);
        this.contentHost = contentHost;
        this.titleView = titleView;
        contributionActionListener = actionListener;
        behavior.setFitToContents(false);
        behavior.setExpandedOffset(0);
        behavior.setHalfExpandedRatio(0.55f);
        behavior.setPeekHeight(dp(190), false);
        behavior.setDraggable(true);
        behavior.setHideable(false);
        if (savedInstanceState != null) {
            selectedSection = MainSection.fromName(savedInstanceState.getString(STATE_SECTION));
        }
        showSection(selectedSection, false);
        if (savedInstanceState != null) {
            int restoredState = savedInstanceState.getInt(STATE_BOTTOM_SHEET,
                    BottomSheetBehavior.STATE_COLLAPSED);
            if (restoredState == BottomSheetBehavior.STATE_HIDDEN
                    || restoredState == BottomSheetBehavior.STATE_DRAGGING
                    || restoredState == BottomSheetBehavior.STATE_SETTLING) {
                restoredState = BottomSheetBehavior.STATE_COLLAPSED;
            }
            int stateToRestore = restoredState;
            sheet.post(() -> behavior.setState(stateToRestore));
        } else {
            behavior.setState(BottomSheetBehavior.STATE_COLLAPSED);
        }
    }

    public MainSection getSelectedSection() {
        return selectedSection;
    }

    public BottomSheetBehavior<View> getBehavior() {
        return behavior;
    }

    public boolean handleExploreBack() {
        return selectedSection == MainSection.EXPLORE && exploreController != null
                && exploreController.handleBack();
    }

    public boolean handleBusinessBack() {
        return selectedSection == MainSection.BUSINESS && businessController != null
                && businessController.handleBack();
    }

    public void showSection(MainSection section, boolean animate) {
        if (section == null) {
            return;
        }
        boolean unchanged = selectedSection == section && contentHost.getChildCount() > 0;
        selectedSection = section;
        titleView.setText(section.getTitleResourceId());
        if (unchanged) {
            return;
        }
        int token = ++transitionToken;
        Runnable replaceContent = () -> {
            if (token != transitionToken) {
                return;
            }
            if (contributeController != null) {
                contributeController.destroy();
                contributeController = null;
            }
            if (exploreController != null) {
                exploreController.destroy();
                exploreController = null;
            }
            if (businessController != null) {
                businessController.destroy();
                businessController = null;
            }
            contentHost.removeAllViews();
            View content = LayoutInflater.from(activity).inflate(
                    section.getLayoutResourceId(), contentHost, false);
            contentHost.addView(content);
            contentHost.setAlpha(animate ? 0f : 1f);
            if (animate) {
                contentHost.animate().alpha(1f).setDuration(150).start();
            }
            if (section == MainSection.EXPLORE) {
                exploreController = new ExploreSheetController(activity, content);
            } else if (section == MainSection.BUSINESS) {
                businessController = new BusinessSheetController(activity, content);
            } else if (section == MainSection.PROFILE) {
                content.findViewById(R.id.profile_security_button).setOnClickListener(
                        ignored -> ((MainActivity) activity).openSecurity(null));
            } else if (section == MainSection.CONTRIBUTE) {
                contributeController = new ContributeSheetController(activity, content,
                        contributionActionListener);
            }
        };
        if (animate && contentHost.getChildCount() > 0) {
            contentHost.animate().cancel();
            contentHost.animate().alpha(0f).setDuration(100)
                    .withEndAction(replaceContent).start();
        } else {
            replaceContent.run();
        }
    }

    public void saveState(Bundle outState) {
        outState.putString(STATE_SECTION, selectedSection.name());
        outState.putInt(STATE_BOTTOM_SHEET, behavior.getState());
    }

    private int dp(int value) {
        return Math.round(value * activity.getResources().getDisplayMetrics().density);
    }
}