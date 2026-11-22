package com.yuccasoft.yuccascont.feature.profile.data;

import com.yuccasoft.yuccascont.security.exception.SecurityException;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

public interface AccountIdentityRemover {
    void remove(SecurityKeyReference keyReference) throws SecurityException;
}
