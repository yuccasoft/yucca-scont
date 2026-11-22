package com.yuccasoft.yuccascont.feature.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;

import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.feature.profile.domain.CreateAccountRequest;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

import org.junit.Test;

public class AccountTest {
    @Test
    public void exposesImmutableProfileFields() {
        String key = SecurityKeyReference.create().getValue();
        Account account = new Account("account-id", "Ari", 320, 4,
                "Pathfinder", "avatar.png", key);

        assertEquals("account-id", account.getId());
        assertEquals("Ari", account.getName());
        assertEquals("", account.getDescription());
        assertEquals(320, account.getXp());
        assertEquals(4, account.getLevel());
        assertEquals("Pathfinder", account.getLevelName());
        assertEquals("avatar.png", account.getAvatar());
        assertEquals(key, account.getKey());
    }

    @Test
    public void acceptsOptionalDescriptionInExtendedConstructor() {
        Account account = new Account("account-id", "Ari", "Neighborhood helper", 0, 0,
                "Newcomer", "", SecurityKeyReference.create().getValue());

        assertEquals("Neighborhood helper", account.getDescription());
    }

    @Test
    public void rejectsMissingAnonymousAccountName() {
        assertThrows(IllegalArgumentException.class,
                () -> new CreateAccountRequest("  ", "", "Newcomer", ""));
    }

    @Test
    public void rejectsPrivateMaterialAsKey() {
        assertThrows(IllegalArgumentException.class, () -> new Account("account-id", "Ari", 0,
                1, "Newcomer", "", "-----BEGIN PRIVATE KEY-----"));
    }
}
