package com.yuccasoft.yuccascont.feature.security.presentation;

import android.content.Context;
import android.security.keystore.KeyInfo;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.yuccasoft.yuccascont.feature.profile.data.SharedPreferencesProfileRepository;
import com.yuccasoft.yuccascont.feature.profile.domain.Account;
import com.yuccasoft.yuccascont.notification.SecurityErrorRecord;
import com.yuccasoft.yuccascont.notification.SecurityErrorRepository;
import com.yuccasoft.yuccascont.notification.SecurityNotificationManager;
import com.yuccasoft.yuccascont.security.crypto.SecurityService;
import com.yuccasoft.yuccascont.security.exception.SecurityException;
import com.yuccasoft.yuccascont.security.identity.DeviceInformationProvider;
import com.yuccasoft.yuccascont.security.initialization.SecurityInitializationException;
import com.yuccasoft.yuccascont.security.initialization.SecurityInitializationState;
import com.yuccasoft.yuccascont.security.initialization.SecurityInitializer;
import com.yuccasoft.yuccascont.security.key.DeviceKeyManager;
import com.yuccasoft.yuccascont.security.key.DeviceKeyPair;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;
import com.yuccasoft.yuccascont.security.storage.AndroidKeystoreStorage;

import java.security.MessageDigest;
import java.security.KeyFactory;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class SecurityViewModel extends ViewModel {
    private final Context context;
    private SecurityInitializer initializer;
    private SecurityKeyReference keyReference;
    private SecurityErrorRepository errors;
    private long bindingGeneration;
    private final SecurityNotificationManager notifications;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final MutableLiveData<Snapshot> snapshot = new MutableLiveData<>();
    private final SecurityInitializer.Listener listener = new SecurityInitializer.Listener() {
        @Override
        public void onStateChanged(SecurityInitializationState state) {
            Snapshot current = snapshot.getValue();
            if (current != null) {
                current.initializationState = state;
                current.working = state != SecurityInitializationState.READY
                        && state != SecurityInitializationState.ERROR;
                snapshot.setValue(current.copy());
            }
        }

        @Override
        public void onComplete(com.yuccasoft.yuccascont.security.initialization
                .SecurityInitializationResult result) {
            errors.resolveAll();
            notifications.cancelAll();
            refresh();
        }

        @Override
        public void onError(SecurityInitializationException exception) {
            SecurityErrorRecord record = errors.recordFailure(exception.getCode());
            notifications.show(record);
            refresh();
        }
    };

    public SecurityViewModel(Context context) {
        this.context = context.getApplicationContext();
        notifications = new SecurityNotificationManager(this.context);
        bindActiveSession();
    }

    public LiveData<Snapshot> getSnapshot() {
        return snapshot;
    }

    public void refresh() {
        bindActiveSession();
        executor.execute(this::loadSnapshot);
    }

    public void retryInitialization() {
        bindActiveSession();
        Snapshot current = snapshot.getValue();
        if (current != null && current.working) {
            return;
        }
        Snapshot working = current == null ? new Snapshot() : current.copy();
        working.working = true;
        working.initializationState = initializer.getState();
        snapshot.postValue(working);
        initializer.initialize(listener);
    }

    @Override
    protected void onCleared() {
        SecurityInitializer bound = initializer;
        if (bound != null) {
            bound.removeListener(listener);
        }
        executor.shutdownNow();
    }

    private synchronized void bindActiveSession() {
        SharedPreferencesProfileRepository profiles =
                new SharedPreferencesProfileRepository(context);
        Account activeAccount = profiles.getActiveAccount();
        SecurityKeyReference nextReference = activeAccount != null
                && !profiles.isLegacyAccount(activeAccount)
                ? SecurityKeyReference.fromValue(activeAccount.getKey()) : null;
        SecurityInitializer nextInitializer = nextReference == null
                ? SecurityInitializer.getInstance(context)
                : SecurityInitializer.getInstance(context, nextReference);
        if (initializer == nextInitializer) {
            return;
        }
        if (initializer != null) {
            initializer.removeListener(listener);
        }
        initializer = nextInitializer;
        keyReference = nextReference;
        errors = nextReference == null ? new SecurityErrorRepository(context)
                : new SecurityErrorRepository(context, nextReference);
        bindingGeneration++;
    }

    private void loadSnapshot() {
        final SecurityInitializer boundInitializer;
        final SecurityKeyReference boundReference;
        final SecurityErrorRepository boundErrors;
        final long generation;
        synchronized (this) {
            boundInitializer = initializer;
            boundReference = keyReference;
            boundErrors = errors;
            generation = bindingGeneration;
        }
        Snapshot loaded = new Snapshot();
        loaded.initializationState = boundInitializer.getState();
        DeviceInformationProvider informationProvider = boundReference == null
                ? new DeviceInformationProvider(context)
                : new DeviceInformationProvider(context, boundReference);
        loaded.installationId = informationProvider.getInstallationId();
        loaded.errorRecords = new ArrayList<>(boundErrors.getUnresolved());
        try {
            AndroidKeystoreStorage storage = boundReference == null
                    ? new AndroidKeystoreStorage(context.getNoBackupFilesDir())
                    : new AndroidKeystoreStorage(context.getNoBackupFilesDir(), boundReference);
            DeviceKeyManager manager = new DeviceKeyManager(storage);
            if (manager.hasDeviceKeyPair()) {
                DeviceKeyPair pair = manager.loadDeviceKeyPair();
                loaded.keyAvailable = manager.validateKeyPair(pair);
                loaded.keyAlias = pair.getAlias();
                loaded.keyAlgorithm = pair.getPublicKey().getAlgorithm();
                loaded.keySizeBits = 256;
                loaded.fingerprint = fingerprint(pair.getPublicKey().getEncoded());
                try {
                    KeyInfo keyInfo = KeyFactory.getInstance(pair.getPrivateKey().getAlgorithm(),
                                    "AndroidKeyStore")
                            .getKeySpec(pair.getPrivateKey(), KeyInfo.class);
                    loaded.keySecurityInfoAvailable = true;
                    loaded.hardwareBacked = keyInfo.isInsideSecureHardware();
                } catch (Exception ignored) {
                    loaded.keySecurityInfoAvailable = false;
                }
                try {
                    KeyStore keyStore = KeyStore.getInstance("AndroidKeyStore");
                    keyStore.load(null);
                    java.security.cert.Certificate keyCertificate = keyStore.getCertificate(pair.getAlias());
                    if (keyCertificate instanceof X509Certificate) {
                        loaded.keyCreatedAt = ((X509Certificate) keyCertificate)
                                .getNotBefore().getTime();
                    }
                } catch (Exception ignored) {
                    loaded.keyCreatedAt = 0;
                }
            }
            List<X509Certificate> chain = storage.loadCertificateChain();
            if (!chain.isEmpty()) {
                loaded.certificate = chain.get(0);
                loaded.chainLength = chain.size();
                loaded.certificateValidated = loaded.initializationState
                        == SecurityInitializationState.READY;
            }
        } catch (SecurityException exception) {
            loaded.diagnosticCode = exception.getCode().name();
        } catch (Exception exception) {
            loaded.diagnosticCode = "INITIALIZATION_FAILED";
        }
        try {
            SecurityService service = boundInitializer.getSecurityService();
            loaded.securityReady = service.isReady();
            if (loaded.securityReady) {
                loaded.certificate = service.getDeviceCertificate();
                loaded.certificateValidated = true;
            }
        } catch (SecurityException ignored) {
            loaded.securityReady = false;
        }
        Snapshot previous = snapshot.getValue();
        loaded.working = previous != null && previous.working;
        synchronized (this) {
            if (generation == bindingGeneration) {
                snapshot.postValue(loaded);
            }
        }
    }

    private String fingerprint(byte[] encodedKey) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256").digest(encodedKey);
        StringBuilder text = new StringBuilder(digest.length * 2);
        for (byte value : digest) {
            text.append(String.format(Locale.ROOT, "%02x", value & 0xff));
        }
        return text.toString();
    }

    public static final class Snapshot {
        public SecurityInitializationState initializationState = SecurityInitializationState.NOT_STARTED;
        public String installationId = "";
        public String fingerprint = "";
        public String keyAlias = "";
        public String keyAlgorithm = "";
        public int keySizeBits;
        public long keyCreatedAt;
        public boolean keySecurityInfoAvailable;
        public boolean hardwareBacked;
        public boolean keyAvailable;
        public boolean securityReady;
        public boolean certificateValidated;
        public boolean working;
        public int chainLength;
        public String diagnosticCode = "";
        public X509Certificate certificate;
        public List<SecurityErrorRecord> errorRecords = new ArrayList<>();

        private Snapshot copy() {
            Snapshot copy = new Snapshot();
            copy.initializationState = initializationState;
            copy.installationId = installationId;
            copy.fingerprint = fingerprint;
            copy.keyAlias = keyAlias;
            copy.keyAlgorithm = keyAlgorithm;
            copy.keySizeBits = keySizeBits;
            copy.keyCreatedAt = keyCreatedAt;
            copy.keySecurityInfoAvailable = keySecurityInfoAvailable;
            copy.hardwareBacked = hardwareBacked;
            copy.keyAvailable = keyAvailable;
            copy.securityReady = securityReady;
            copy.certificateValidated = certificateValidated;
            copy.working = working;
            copy.chainLength = chainLength;
            copy.diagnosticCode = diagnosticCode;
            copy.certificate = certificate;
            copy.errorRecords = new ArrayList<>(errorRecords);
            return copy;
        }
    }
}