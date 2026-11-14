package com.yuccasoft.yuccascont.notification;

import static org.junit.Assert.assertEquals;

import com.yuccasoft.yuccascont.security.exception.SecurityException;

import org.junit.Test;

public class SecurityErrorRecordTest {
    @Test
    public void resolvingAnErrorPreservesItsOccurrenceIdentity() {
        SecurityErrorRecord active = new SecurityErrorRecord("error-1",
                SecurityException.Code.CERTIFICATE_INVALID, "Certificate", "Failed",
                "Certificate needs attention", 100L, 0L,
                SecurityErrorRecord.Status.ACTIVE, "Retry");

        SecurityErrorRecord resolved = active.withStatus(
                SecurityErrorRecord.Status.RESOLVED, 200L);

        assertEquals(active.getId(), resolved.getId());
        assertEquals(active.getOccurredAt(), resolved.getOccurredAt());
        assertEquals(200L, resolved.getResolvedAt());
        assertEquals(SecurityErrorRecord.Status.RESOLVED, resolved.getStatus());
    }

    @Test
    public void dismissingNotificationIsNotTheSameAsResolvingError() {
        SecurityErrorRecord active = new SecurityErrorRecord("error-2",
                SecurityException.Code.ISSUER_UNAVAILABLE, "Issuer", "Failed",
                "Issuer unavailable", 100L, 0L,
                SecurityErrorRecord.Status.ACTIVE, "Retry later");

        SecurityErrorRecord dismissed = active.withStatus(
                SecurityErrorRecord.Status.DISMISSED, 0L);

        assertEquals(SecurityErrorRecord.Status.DISMISSED, dismissed.getStatus());
        assertEquals(0L, dismissed.getResolvedAt());
    }
}