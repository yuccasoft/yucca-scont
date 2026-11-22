package com.yuccasoft.yuccascont.feature.profile;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.feature.profile.domain.FeatureAccessPolicy;
import com.yuccasoft.yuccascont.feature.profile.domain.FeatureAccessPolicy.Feature;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

import org.junit.Test;

public class FeatureAccessPolicyTest {
    @Test
    public void levelZeroCanAccessExploreAndContributeOnly() {
        Account account = accountAtLevel(0);

        assertTrue(FeatureAccessPolicy.canAccess(account, Feature.EXPLORE));
        assertTrue(FeatureAccessPolicy.canAccess(account, Feature.CONTRIBUTE));
        assertFalse(FeatureAccessPolicy.canAccess(account, Feature.PROFILE));
        assertFalse(FeatureAccessPolicy.canAccess(account, Feature.BUSINESS));
    }

    @Test
    public void levelOneUnlocksProfile() {
        Account account = accountAtLevel(1);

        assertTrue(FeatureAccessPolicy.canAccess(account, Feature.EXPLORE));
        assertTrue(FeatureAccessPolicy.canAccess(account, Feature.CONTRIBUTE));
        assertTrue(FeatureAccessPolicy.canAccess(account, Feature.PROFILE));
        assertFalse(FeatureAccessPolicy.canAccess(account, Feature.BUSINESS));
    }

    @Test
    public void levelNineStillCannotAccessBusiness() {
        assertFalse(FeatureAccessPolicy.canAccess(accountAtLevel(9), Feature.BUSINESS));
    }

    @Test
    public void levelTenUnlocksBusiness() {
        assertTrue(FeatureAccessPolicy.canAccess(accountAtLevel(10), Feature.BUSINESS));
    }

    @Test
    public void levelsAboveTenRetainAccessToEveryFeature() {
        for (Feature feature : Feature.values()) {
            assertTrue(FeatureAccessPolicy.canAccess(accountAtLevel(15), feature));
        }
    }

    @Test
    public void accessibleFeaturesMatchTheLevelBoundary() {
        assertTrue(FeatureAccessPolicy.getAccessibleFeatures(accountAtLevel(0))
                .containsAll(java.util.EnumSet.of(Feature.EXPLORE, Feature.CONTRIBUTE)));
        assertFalse(FeatureAccessPolicy.getAccessibleFeatures(accountAtLevel(0))
                .contains(Feature.PROFILE));
        assertTrue(FeatureAccessPolicy.getAccessibleFeatures(accountAtLevel(10))
                .containsAll(java.util.EnumSet.allOf(Feature.class)));
    }

    @Test
    public void switchingAccountsRecalculatesProfileAndBusinessAccess() {
        assertFalse(FeatureAccessPolicy.canAccess(accountAtLevel(0), Feature.PROFILE));
        assertTrue(FeatureAccessPolicy.canAccess(accountAtLevel(1), Feature.PROFILE));
        assertFalse(FeatureAccessPolicy.canAccess(accountAtLevel(1), Feature.BUSINESS));
        assertTrue(FeatureAccessPolicy.canAccess(accountAtLevel(10), Feature.BUSINESS));
        assertFalse(FeatureAccessPolicy.canAccess(accountAtLevel(0), Feature.PROFILE));
        assertFalse(FeatureAccessPolicy.canAccess(accountAtLevel(0), Feature.BUSINESS));
    }

    @Test
    public void selectedUnavailableFeatureCanFallBackToAccessibleExplore() {
        assertFalse(FeatureAccessPolicy.canAccess(accountAtLevel(0), Feature.PROFILE));
        assertTrue(FeatureAccessPolicy.canAccess(accountAtLevel(0), Feature.EXPLORE));
        assertFalse(FeatureAccessPolicy.canAccess(accountAtLevel(0), Feature.BUSINESS));
    }

    @Test
    public void missingAccountUsesLevelZeroAccess() {
        assertTrue(FeatureAccessPolicy.canAccess(null, Feature.EXPLORE));
        assertTrue(FeatureAccessPolicy.canAccess(null, Feature.CONTRIBUTE));
        assertFalse(FeatureAccessPolicy.canAccess(null, Feature.PROFILE));
        assertFalse(FeatureAccessPolicy.canAccess(null, Feature.BUSINESS));
    }

    private Account accountAtLevel(int level) {
        return new Account("account-" + level, "Account", 0, level, "Level", "",
                SecurityKeyReference.create().getValue());
    }
}
