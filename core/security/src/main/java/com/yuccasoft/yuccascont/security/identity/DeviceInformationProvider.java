package com.yuccasoft.yuccascont.security.identity;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Build;

import com.yuccasoft.yuccascont.security.key.DeviceKeyPair;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Locale;
import java.util.UUID;

public final class DeviceInformationProvider {
    private static final String PREFERENCES = "yuccasoft_device_identity";
    private static final String INSTALLATION_ID = "installation_id";
    private final Context context;
    private final SecurityKeyReference keyReference;

    public DeviceInformationProvider(Context context) {
        this.context = context.getApplicationContext();
        keyReference = null;
    }

    public DeviceInformationProvider(Context context, SecurityKeyReference keyReference) {
        this.context = context.getApplicationContext();
        if (keyReference == null) {
            throw new IllegalArgumentException("keyReference is required");
        }
        this.keyReference = keyReference;
    }

    public DeviceInformation collect(DeviceKeyPair keyPair) {
        String installationId = installationId();
        String version;
        try {
            android.content.pm.PackageInfo packageInfo = context.getPackageManager()
                    .getPackageInfo(context.getPackageName(), 0);
            version = packageInfo.versionName == null ? "unknown" : packageInfo.versionName;
        } catch (android.content.pm.PackageManager.NameNotFoundException exception) {
            version = "unknown";
        }
        return new DeviceInformation(installationId, Build.MANUFACTURER, Build.MODEL,
                Build.VERSION.RELEASE, Build.VERSION.SDK_INT, version, context.getPackageName(),
                fingerprint(keyPair.getPublicKey().getEncoded()), keyPair.getPublicKey().getAlgorithm(),
                256, System.currentTimeMillis());
    }

    public String getInstallationId() {
        return installationId();
    }

    private String installationId() {
        SharedPreferences preferences = context.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE);
        String preferenceKey = keyReference == null ? INSTALLATION_ID
                : INSTALLATION_ID + "_" + keyReference.toScopedHash();
        String existing = preferences.getString(preferenceKey, null);
        if (existing != null) {
            return existing;
        }
        String created = UUID.randomUUID().toString();
        preferences.edit().putString(preferenceKey, created).apply();
        return created;
    }

    private String fingerprint(byte[] publicKey) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(publicKey);
            StringBuilder result = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                result.append(String.format(Locale.ROOT, "%02x", value & 0xff));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required", exception);
        }
    }
}