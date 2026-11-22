package com.yuccasoft.yuccascont.main;

import android.view.MenuItem;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.EnumSet;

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

    public boolean isSectionAvailable(MainSection section) {
        return availableSections.contains(section);
    }

    public int getSelectedItemId() {
        return navigation.getSelectedItemId();
    }
}