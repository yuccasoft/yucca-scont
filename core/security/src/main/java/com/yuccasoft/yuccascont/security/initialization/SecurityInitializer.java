package com.yuccasoft.yuccascont.security.initialization;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.yuccasoft.yuccascont.security.certificate.CertificateChainValidator;
import com.yuccasoft.yuccascont.security.certificate.CertificateManager;
import com.yuccasoft.yuccascont.security.certificate.CertificateRequest;
import com.yuccasoft.yuccascont.security.certificate.CertificateResult;
import com.yuccasoft.yuccascont.security.certificate.CertificateValidator;
import com.yuccasoft.yuccascont.security.crypto.EncryptionService;
import com.yuccasoft.yuccascont.security.crypto.SecurityService;
import com.yuccasoft.yuccascont.security.crypto.SigningService;
import com.yuccasoft.yuccascont.security.exception.SecurityException;
import com.yuccasoft.yuccascont.security.identity.DeviceInformation;
import com.yuccasoft.yuccascont.security.identity.DeviceInformationProvider;
import com.yuccasoft.yuccascont.security.issuer.CertificateIssuer;
import com.yuccasoft.yuccascont.security.issuer.LocalCertificateIssuer;
import com.yuccasoft.yuccascont.security.key.DeviceKeyManager;
import com.yuccasoft.yuccascont.security.key.DeviceKeyPair;
import com.yuccasoft.yuccascont.security.key.SecurityKeyReference;
import com.yuccasoft.yuccascont.security.storage.AndroidKeystoreStorage;

import java.security.cert.X509Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class SecurityInitializer {
    private static final String TAG = "YuccaSecurity";
    private static volatile SecurityInitializer instance;
    private static volatile SecurityInitializer activeInstance;
    private static final ConcurrentHashMap<String, SecurityInitializer> SCOPED_INSTANCES =
            new ConcurrentHashMap<>();

    public interface Listener {
        void onStateChanged(SecurityInitializationState state);
        void onComplete(SecurityInitializationResult result);
        void onError(SecurityInitializationException exception);
    }

    private final Context context;
    private final SecurityKeyReference keyReference;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final CopyOnWriteArrayList<Listener> listeners = new CopyOnWriteArrayList<>();
    private volatile SecurityInitializationState state = SecurityInitializationState.NOT_STARTED;
    private volatile boolean running;
    private volatile SecurityInitializationResult result;

    public static SecurityInitializer getInstance(Context context) {
        SecurityInitializer current = instance;
        if (current == null) {
            synchronized (SecurityInitializer.class) {
                current = instance;
                if (current == null) {
                    current = new SecurityInitializer(context.getApplicationContext(), null);
                    instance = current;
                }
            }
        }
        return current;
    }

    public static SecurityInitializer getInstance(Context context,
                                                    SecurityKeyReference keyReference) {
        if (keyReference == null) {
            throw new IllegalArgumentException("keyReference is required");
        }
        Context applicationContext = context.getApplicationContext();
        return SCOPED_INSTANCES.computeIfAbsent(keyReference.getValue(),
                ignored -> new SecurityInitializer(applicationContext, keyReference));
    }

    public static SecurityInitializer getActiveInstance(Context context) {
        SecurityInitializer current = activeInstance;
        return current == null ? getInstance(context) : current;
    }

    public void activate() {
        activeInstance = this;
    }

    private SecurityInitializer(Context context, SecurityKeyReference keyReference) {
        this.context = context;
        this.keyReference = keyReference;
    }

    public SecurityKeyReference getKeyReference() {
        return keyReference;
    }

    public SecurityInitializationState getState() {
        return state;
    }

    public SecurityService getSecurityService() throws SecurityException {
        SecurityInitializationResult completed = result;
        if (completed == null || !completed.isSecurityServiceReady()) {
            throw new SecurityException(SecurityException.Code.OPERATION_UNAVAILABLE,
                    "Security service is not ready");
        }
        return completed.getSecurityService();
    }

    public synchronized void initialize(Listener listener) {
        listeners.addIfAbsent(listener);
        SecurityInitializationState currentState = state;
        if (currentState != SecurityInitializationState.NOT_STARTED) {
            deliverState(listener, currentState);
        }
        if (result != null) {
            deliverResult(listener, result);
            return;
        }
        if (running) {
            return;
        }
        running = true;
        executor.execute(this::performInitialization);
    }

    public void removeListener(Listener listener) {
        listeners.remove(listener);
    }

    private void performInitialization() {
        try {
            AndroidKeystoreStorage storage = keyReference == null
                    ? new AndroidKeystoreStorage(context.getNoBackupFilesDir())
                    : new AndroidKeystoreStorage(context.getNoBackupFilesDir(), keyReference);
            DeviceKeyManager keyManager = new DeviceKeyManager(storage);
            boolean newIdentity = false;
            boolean existingIdentity = false;
            transition(SecurityInitializationState.CHECKING_KEY);
            DeviceKeyPair keyPair;
            if (keyManager.hasDeviceKeyPair()) {
                transition(SecurityInitializationState.LOADING_KEY);
                keyPair = keyManager.loadDeviceKeyPair();
                existingIdentity = true;
            } else {
                transition(SecurityInitializationState.GENERATING_KEY);
                keyPair = keyManager.generateDeviceKeyPair();
                newIdentity = true;
            }
            if (!keyManager.validateKeyPair(keyPair)) {
                throw new SecurityException(SecurityException.Code.KEY_INVALIDATED,
                        "Device identity key failed validation");
            }

            LocalCertificateIssuer localIssuer = new LocalCertificateIssuer(context);
            if (!localIssuer.isAvailable()) {
                throw new SecurityException(SecurityException.Code.ISSUER_UNAVAILABLE,
                        "No certificate issuer is configured for this build");
            }
            X509Certificate trustedRoot = localIssuer.loadTestRootCertificate();
            CertificateValidator validator = new CertificateValidator(new CertificateChainValidator());
            List<X509Certificate> chain = storage.loadCertificateChain();
            boolean certificateIssued = false;
            if (chain.isEmpty()) {
                transition(SecurityInitializationState.COLLECTING_DEVICE_INFO);
                DeviceInformationProvider informationProvider = keyReference == null
                        ? new DeviceInformationProvider(context)
                        : new DeviceInformationProvider(context, keyReference);
                DeviceInformation information = informationProvider.collect(keyPair);
                transition(SecurityInitializationState.GENERATING_CSR);
                CertificateRequest request = new CertificateManager().createRequest(keyPair, information);
                transition(SecurityInitializationState.REQUESTING_CERTIFICATE);
                CertificateIssuer issuer = localIssuer;
                CertificateResult certificateResult = issuer.issueCertificate(request);
                chain = new ArrayList<>(certificateResult.getCertificateChain());
                certificateIssued = true;
                transition(SecurityInitializationState.VALIDATING_CERTIFICATE);
                validator.validate(chain, trustedRoot, keyPair.getPublicKey());
                transition(SecurityInitializationState.SAVING_CERTIFICATE);
                storage.saveCertificateChain(chain);
            } else {
                transition(SecurityInitializationState.VALIDATING_CERTIFICATE);
                validator.validate(chain, trustedRoot, keyPair.getPublicKey());
            }

            transition(SecurityInitializationState.INITIALIZING_CRYPTO_SERVICE);
            SigningService signingService = new SigningService();
            signingService.initialize(keyPair, chain, trustedRoot);
            SecurityService securityService = new SecurityService(signingService, new EncryptionService());
            securityService.initialize();
            result = new SecurityInitializationResult(newIdentity, existingIdentity,
                    certificateIssued, true, securityService);
            transition(SecurityInitializationState.READY);
            for (Listener listener : listeners) {
                deliverResult(listener, result);
            }
        } catch (SecurityException exception) {
            Log.e(TAG, "Security initialization failed: " + exception.getCode(), exception);
            SecurityInitializationException failure = new SecurityInitializationException(exception);
            transition(SecurityInitializationState.ERROR);
            for (Listener listener : listeners) {
                deliverError(listener, failure);
            }
        } catch (RuntimeException exception) {
            Log.e(TAG, "Unexpected security initialization failure", exception);
            SecurityInitializationException failure = new SecurityInitializationException(
                    new SecurityException(SecurityException.Code.INITIALIZATION_FAILED,
                            "Security initialization failed", exception));
            transition(SecurityInitializationState.ERROR);
            for (Listener listener : listeners) {
                deliverError(listener, failure);
            }
        } finally {
            running = false;
        }
    }

    private void transition(SecurityInitializationState next) {
        state = next;
        for (Listener listener : listeners) {
            deliverState(listener, next);
        }
    }

    private void deliverState(Listener listener, SecurityInitializationState next) {
        mainHandler.post(() -> {
            if (listeners.contains(listener)) {
                listener.onStateChanged(next);
            }
        });
    }

    private void deliverResult(Listener listener, SecurityInitializationResult completed) {
        mainHandler.post(() -> {
            if (listeners.contains(listener)) {
                listener.onComplete(completed);
            }
        });
    }

    private void deliverError(Listener listener, SecurityInitializationException failure) {
        mainHandler.post(() -> {
            if (listeners.contains(listener)) {
                listener.onError(failure);
            }
        });
    }
}