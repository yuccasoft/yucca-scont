package com.yuccasoft.yuccascont.feature.profile.data;

import android.content.Context;

import com.yuccasoft.yuccascont.security.exception.SecurityException;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;
import com.yuccasoft.yuccascont.security.storage.AndroidKeystoreStorage;

public final class AndroidAccountIdentityRemover implements AccountIdentityRemover {
    private final Context context;

    public AndroidAccountIdentityRemover(Context context) {
        this.context = context.getApplicationContext();
    }

    @Override
    public void remove(SecurityKeyReference keyReference) throws SecurityException {
        new AndroidKeystoreStorage(context.getNoBackupFilesDir(), keyReference).deleteIdentity();
    }
}
