package com.yuccasoft.yuccascont.feature.profile.domain;

import java.util.EnumSet;
import java.util.Set;

public final class FeatureAccessPolicy {
    public enum Feature {
        EXPLORE(0),
        PROFILE(1),
        CONTRIBUTE(0),
        BUSINESS(10);

        private final int minimumLevel;

        Feature(int minimumLevel) {
            this.minimumLevel = minimumLevel;
        }

        public int getMinimumLevel() {
            return minimumLevel;
        }
    }

    private FeatureAccessPolicy() {
    }

    public static boolean canAccess(Account account, Feature feature) {
        int level = account == null ? 0 : account.getLevel();
        return feature != null && level >= feature.getMinimumLevel();
    }

    public static Set<Feature> getAccessibleFeatures(Account account) {
        EnumSet<Feature> accessibleFeatures = EnumSet.noneOf(Feature.class);
        for (Feature feature : Feature.values()) {
            if (canAccess(account, feature)) {
                accessibleFeatures.add(feature);
            }
        }
        return accessibleFeatures;
    }
}
