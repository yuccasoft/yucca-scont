package com.yuccasoft.yuccascont.main;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.yuccasoft.yuccascont.R;

import org.junit.Test;

public class MainSectionTest {
    @Test
    public void navigationItemsMapToTheFourMainSections() {
        assertEquals(MainSection.EXPLORE, MainSection.fromNavigationItemId(R.id.nav_explore));
        assertEquals(MainSection.PROFILE, MainSection.fromNavigationItemId(R.id.nav_profile));
        assertEquals(MainSection.CONTRIBUTE, MainSection.fromNavigationItemId(R.id.nav_contribute));
        assertEquals(MainSection.BUSINESS, MainSection.fromNavigationItemId(R.id.nav_business));
        assertNull(MainSection.fromNavigationItemId(0));
    }

    @Test
    public void savedSectionNameRestoresAndInvalidNameFallsBackToExplore() {
        assertEquals(MainSection.BUSINESS, MainSection.fromName("BUSINESS"));
        assertEquals(MainSection.EXPLORE, MainSection.fromName("removed"));
        assertEquals(MainSection.EXPLORE, MainSection.fromName(null));
    }
}