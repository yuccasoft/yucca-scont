package com.yuccasoft.yuccascont.feature.business.ui;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.lifecycle.ViewModelProvider;

import com.yuccasoft.yuccascont.MainActivity;
import com.yuccasoft.yuccascont.R;
import com.yuccasoft.yuccascont.feature.business.model.CommunitySummary;
import com.yuccasoft.yuccascont.feature.business.viewmodel.BusinessViewModel;

public final class BusinessSheetController {
    private final Activity activity;
    private final View root;
    private final View businessContent;
    private final FrameLayout childContainer;
    private final TextView communityName;
    private final TextView communityDescription;
    private final ImageView communityLogo;
    private final BusinessViewModel viewModel;
    private boolean childVisible;

    public BusinessSheetController(Activity activity, View root) {
        this.activity = activity;
        this.root = root;
        businessContent = root.findViewById(R.id.business_content);
        childContainer = root.findViewById(R.id.business_child_container);
        communityName = root.findViewById(R.id.business_community_name);
        communityDescription = root.findViewById(R.id.business_community_description);
        communityLogo = root.findViewById(R.id.business_community_logo);
        viewModel = new ViewModelProvider((androidx.lifecycle.ViewModelStoreOwner) activity)
                .get(BusinessViewModel.class);

        viewModel.getCommunity().observe((androidx.lifecycle.LifecycleOwner) activity,
                this::renderCommunity);
        root.findViewById(R.id.business_notifications_button).setOnClickListener(
                ignored -> showNotifications());
        root.findViewById(R.id.business_view_profile).setOnClickListener(
                ignored -> showProfile());
    }

    public boolean handleBack() {
        if (!childVisible) {
            return false;
        }
        returnToBusiness();
        return true;
    }

    public void destroy() {
        viewModel.getCommunity().removeObservers((androidx.lifecycle.LifecycleOwner) activity);
    }

    private void renderCommunity(CommunitySummary summary) {
        if (summary == null) {
            return;
        }
        communityName.setText(summary.getName());
        communityDescription.setText(summary.getDescription());
        communityLogo.setImageResource(summary.getLogoResourceId() == 0
                ? R.drawable.ic_community_people : summary.getLogoResourceId());
        communityLogo.setContentDescription(activity.getString(
                R.string.business_named_community_logo, summary.getName()));
    }

    private void showNotifications() {
        View notifications = LayoutInflater.from(activity)
                .inflate(R.layout.sheet_business_notifications, childContainer, false);
        notifications.findViewById(R.id.business_child_back)
                .setOnClickListener(ignored -> returnToBusiness());
        showChild(notifications);
    }

    private void showProfile() {
        View profile = LayoutInflater.from(activity)
                .inflate(R.layout.sheet_business_profile, childContainer, false);
        FrameLayout profileContent = profile.findViewById(R.id.business_profile_content);
        View profileSection = LayoutInflater.from(activity)
                .inflate(R.layout.sheet_section_profile, profileContent, false);
        profileContent.addView(profileSection);
        profile.findViewById(R.id.business_child_back)
                .setOnClickListener(ignored -> returnToBusiness());
        profileSection.findViewById(R.id.profile_security_button).setOnClickListener(
                ignored -> ((MainActivity) activity).openSecurity(null));
        showChild(profile);
    }

    private void showChild(View child) {
        childContainer.removeAllViews();
        childContainer.addView(child);
        businessContent.setVisibility(View.GONE);
        childContainer.setVisibility(View.VISIBLE);
        childVisible = true;
    }

    private void returnToBusiness() {
        childContainer.setVisibility(View.GONE);
        childContainer.removeAllViews();
        businessContent.setVisibility(View.VISIBLE);
        childVisible = false;
    }
}