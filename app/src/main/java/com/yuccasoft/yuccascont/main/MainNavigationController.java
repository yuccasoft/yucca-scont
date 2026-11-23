package com.yuccasoft.yuccascont.main;

import android.view.MenuItem;

import androidx.core.content.ContextCompat;
import androidx.core.view.MenuItemCompat;

import com.google.android.material.badge.BadgeDrawable;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.yuccasoft.yuccascont.R;

import java.util.EnumSet;
import java.util.Map;

public final class MainNavigationController {
    public interface Listener {
        void onSectionSelected(MainSection section);
    }

    private final BottomNavigationView navigation;
    private final Listener listener;
    private final EnumSet<MainSection> availableSections = EnumSet.allOf(MainSection.class);

    public MainNavigationController(BottomNavigationView navigation, Listener listener) {
        this.navigation = navigation;
        this.listener = listener;
        navigation.setLabelVisibilityMode(BottomNavigationView.LABEL_VISIBILITY_UNLABELED);
        navigation.setOnItemSelectedListener(item -> {
            MainSection section = MainSection.fromNavigationItemId(item.getItemId());
            if (!availableSections.contains(section)) {
                return false;
            }
            listener.onSectionSelected(section);
            return true;
        });
        navigation.setOnItemReselectedListener(item -> {
            MainSection section = MainSection.fromNavigationItemId(item.getItemId());
            if (availableSections.contains(section)) {
                listener.onSectionSelected(section);
            }
        });
    }

    public void selectSection(MainSection section) {
        if (availableSections.contains(section)) {
            navigation.setSelectedItemId(section.getNavigationItemId());
        }
    }

    public void setSectionAvailable(MainSection section, boolean available) {
        if (section == null) {
            return;
        }
        MenuItem item = navigation.getMenu().findItem(section.getNavigationItemId());
        if (item == null) {
            return;
        }
        item.setVisible(available);
        item.setEnabled(available);
        if (available) {
            availableSections.add(section);
        } else {
            availableSections.remove(section);
        }
    }

    public void setBadges(Map<String, Boolean> badges) {
        if (badges == null) {
            badges = java.util.Collections.emptyMap();
        }
        int badgeColor = ContextCompat.getColor(navigation.getContext(),
                R.color.presentation_badge);
        for (MainSection section : MainSection.values()) {
            boolean visible = Boolean.TRUE.equals(badges.get(section.name()));
            if (visible) {
                BadgeDrawable badge = navigation.getOrCreateBadge(section.getNavigationItemId());
                badge.setBackgroundColor(badgeColor);
                badge.setVisible(true);
                CharSequence title = navigation.getResources().getText(section.getTitleResourceId());
                badge.setContentDescriptionNumberless(
                        navigation.getResources().getString(
                                R.string.presentation_badge_description, title));
            } else {
                navigation.removeBadge(section.getNavigationItemId());
            }
            MenuItem item = navigation.getMenu().findItem(section.getNavigationItemId());
            if (item != null) {
                CharSequence title = navigation.getResources().getText(section.getTitleResourceId());
                MenuItemCompat.setContentDescription(item, visible
                        ? navigation.getResources().getString(
                                R.string.presentation_badge_description, title)
                        : title);
            }
        }
    }

    public boolean isSectionAvailable(MainSection section) {
        return availableSections.contains(section);
    }

    public int getSelectedItemId() {
        return navigation.getSelectedItemId();
    }
}