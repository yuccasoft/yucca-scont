package com.yuccasoft.yuccascont.notification;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import com.yuccasoft.yuccascont.security.exception.SecurityException;

import org.junit.Test;

public class SecurityNotificationManagerTest {
    @Test
    public void notificationIdIsStableForAnErrorCategory() {
        int first = SecurityNotificationManager.notificationIdFor(
                SecurityException.Code.CERTIFICATE_INVALID);
        int second = SecurityNotificationManager.notificationIdFor(
                SecurityException.Code.CERTIFICATE_INVALID);

        assertEquals(first, second);
    }

    @Test
    public void materiallyDifferentErrorsUseDifferentNotificationIds() {
        assertNotEquals(SecurityNotificationManager.notificationIdFor(
                        SecurityException.Code.KEY_INVALIDATED),
                SecurityNotificationManager.notificationIdFor(
                        SecurityException.Code.ISSUER_UNAVAILABLE));
    }
}