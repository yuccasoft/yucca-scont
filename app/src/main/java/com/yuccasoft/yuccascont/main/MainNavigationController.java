package com.yuccasoft.yuccascont.main;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public final class MainNavigationController {
    public interface Listener {
        void onSectionSelected(MainSection section);
    }

    private final BottomNavigationView navigation;
    private final Listener listener;

    public MainNavigationController(BottomNavigationView navigation, Listener listener) {
        this.navigation = navigation;
        this.listener = listener;
        navigation.setLabelVisibilityMode(BottomNavigationView.LABEL_VISIBILITY_UNLABELED);
        navigation.setOnItemSelectedListener(item -> {
            MainSection section = MainSection.fromNavigationItemId(item.getItemId());
            if (section == null) {
                return false;
            }
            listener.onSectionSelected(section);
            return true;
        });
        navigation.setOnItemReselectedListener(item -> {
            MainSection section = MainSection.fromNavigationItemId(item.getItemId());
            if (section != null) {
                listener.onSectionSelected(section);
            }
        });
    }

    public void selectSection(MainSection section) {
        navigation.setSelectedItemId(section.getNavigationItemId());
    }

    public int getSelectedItemId() {
        return navigation.getSelectedItemId();
    }
}