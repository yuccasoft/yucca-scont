package com.yuccasoft.yuccascont.security.initialization;

import com.yuccasoft.yuccascont.security.crypto.SecurityService;

public final class SecurityInitializationResult {
    private final boolean newIdentityCreated;
    private final boolean existingIdentityLoaded;
    private final boolean certificateIssued;
    private final boolean certificateValidated;
    private final SecurityService securityService;

    public SecurityInitializationResult(boolean newIdentityCreated, boolean existingIdentityLoaded,
                                        boolean certificateIssued, boolean certificateValidated,
                                        SecurityService securityService) {
        this.newIdentityCreated = newIdentityCreated;
        this.existingIdentityLoaded = existingIdentityLoaded;
        this.certificateIssued = certificateIssued;
        this.certificateValidated = certificateValidated;
        this.securityService = securityService;
    }

    public boolean isNewIdentityCreated() { return newIdentityCreated; }
    public boolean isExistingIdentityLoaded() { return existingIdentityLoaded; }
    public boolean isCertificateIssued() { return certificateIssued; }
    public boolean isCertificateValidated() { return certificateValidated; }
    public boolean isSecurityServiceReady() { return securityService.isReady(); }
    public SecurityService getSecurityService() { return securityService; }
}