package com.yuccasoft.yuccascont.security.identity;

public final class DeviceInformation {
    private final String installationId;
    private final String manufacturer;
    private final String model;
    private final String androidVersion;
    private final int apiLevel;
    private final String appVersion;
    private final String packageName;
    private final String publicKeyFingerprint;
    private final String keyAlgorithm;
    private final int keySizeBits;
    private final long enrollmentTimestamp;

    public DeviceInformation(String installationId, String manufacturer, String model,
                             String androidVersion, int apiLevel, String appVersion,
                             String packageName, String publicKeyFingerprint,
                             String keyAlgorithm, int keySizeBits, long enrollmentTimestamp) {
        this.installationId = installationId;
        this.manufacturer = manufacturer;
        this.model = model;
        this.androidVersion = androidVersion;
        this.apiLevel = apiLevel;
        this.appVersion = appVersion;
        this.packageName = packageName;
        this.publicKeyFingerprint = publicKeyFingerprint;
        this.keyAlgorithm = keyAlgorithm;
        this.keySizeBits = keySizeBits;
        this.enrollmentTimestamp = enrollmentTimestamp;
    }

    public String getInstallationId() { return installationId; }
    public String getManufacturer() { return manufacturer; }
    public String getModel() { return model; }
    public String getAndroidVersion() { return androidVersion; }
    public int getApiLevel() { return apiLevel; }
    public String getAppVersion() { return appVersion; }
    public String getPackageName() { return packageName; }
    public String getPublicKeyFingerprint() { return publicKeyFingerprint; }
    public String getKeyAlgorithm() { return keyAlgorithm; }
    public int getKeySizeBits() { return keySizeBits; }
    public long getEnrollmentTimestamp() { return enrollmentTimestamp; }
}