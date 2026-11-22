package com.yuccasoft.yuccascont.feature.profile.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

import org.json.JSONObject;
import org.junit.Test;

public class ProfileRepositoryJsonTest {
    @Test
    public void roundTripsOptionalDescription() throws Exception {
        Account account = new Account("account-id", "Ari", "Local contributor", 12, 3,
                "Pathfinder", "avatar", SecurityKeyReference.create().getValue());

        Account restored = SharedPreferencesProfileRepository.fromJson(
                SharedPreferencesProfileRepository.toJson(account));

        assertEquals("Local contributor", restored.getDescription());
        assertEquals(account.getKey(), restored.getKey());
    }

    @Test
    public void readsAccountsStoredBeforeDescriptionWasAdded() throws Exception {
        JSONObject legacy = new JSONObject()
                .put("id", "legacy-id")
                .put("name", "Legacy")
                .put("xp", 0)
                .put("level", 2)
                .put("levelName", "Scout")
                .put("avatar", "")
                .put("key", SecurityKeyReference.create().getValue());

        Account restored = SharedPreferencesProfileRepository.fromJson(legacy);

        assertTrue(restored.getDescription().isEmpty());
    }
}
