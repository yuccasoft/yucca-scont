# Yuccasoft Device Identity and Security Initialization

**Document:** Device Identity and Security Initialization  
**Project:** Yuccasoft  
**Status:** Initial Architecture  
**Version:** 1.0  
**Platform:** Android Native (Java)  
**Module:** `core:security`

---

## 1. Purpose

This document describes the device identity, cryptographic key management, certificate issuance, and security initialization architecture of the Yuccasoft Android application.

The primary objective is to establish an independent cryptographic identity for each application installation and initialize the security services required for secure communication with Yuccasoft infrastructure.

The initialization process, referred to as **INIT**, must complete before the application enables security-dependent functionality.

The architecture must support two certificate issuance modes:

1. **Local Certificate Authority:** Used during initial development and testing. Certificate issuance and signing are performed locally on the device using a test Root CA.
2. **Remote Certificate Authority:** Intended for production. Certificate requests are submitted to a remote Yuccasoft certificate service.

The application must support switching between these modes without changing the device identity management or initialization workflow.

## 2. Design Principles

The security architecture follows these principles:

- Every application installation has an independent cryptographic identity.
- Device identity is independent of the legal or personal identity of its owner.
- Private keys must never leave Android Keystore.
- Device identity must be established before security-dependent services become available.
- Every issued certificate must be validated against a trusted Root CA.
- A certificate must correspond to the public key of the device's existing key pair.
- Signing and encryption responsibilities must remain separate.
- Certificate issuance must be independent of the initialization coordinator.
- Local and remote certificate issuers must implement the same interface.
- Initialization must be idempotent.
- Existing identities must not be silently replaced.
- Cryptographic operations must not block the Android main thread.

## 3. Security Architecture Overview

The security architecture consists of three primary services:

1. Device Key Management Service
2. Certificate Issuance and Validation Service
3. Signing and Encryption Service

A central initialization coordinator orchestrates these services.

```text
                  Android Application
                          |
                          v
                  StartupActivity
                          |
                          v
                  StartupViewModel
                          |
                          v
                  SecurityInitializer
                          |
             +------------+------------+
             |            |            |
             v            v            v
        Device Key    Certificate   Security
        Management     Management   Services
             |            |            |
             |            v            |
             |       Certificate      |
             |          Issuer        |
             |            |            |
             |       +----+----+       |
             |       |         |       |
             |       v         v       |
             |     Local     Remote    |
             |      CA         CA      |
             |       |         |       |
             |       +----+----+       |
             |            |            |
             +------------+------------+
                          |
                          v
                  SecurityService
                          |
                          v
                       READY
```

### 3.1 Component Responsibilities

| Component | Responsibility |
|---|---|
| DeviceKeyManager | Generate, load, and validate device key pairs |
| DeviceInformationProvider | Collect permitted device metadata |
| CertificateManager | Manage device certificates |
| CertificateIssuer | Abstract certificate issuance |
| LocalCertificateIssuer | Issue certificates using the test Root CA |
| RemoteCertificateIssuer | Future remote certificate issuance |
| CertificateValidator | Validate certificates and certificate chains |
| SigningService | Sign and verify messages |
| EncryptionService | Provide encryption and decryption operations |
| SecurityService | Expose initialized cryptographic capabilities |
| SecurityInitializer | Coordinate the complete INIT process |

## 4. Device Cryptographic Identity

Each Yuccasoft application installation must have its own cryptographic identity.

The identity consists of:

- A device private key.
- A corresponding device public key.
- An X.509 device certificate.
- A trusted certificate chain.
- A stable installation identifier.

The private key is generated and maintained by Android Keystore.

The device identity is not derived from hardware identifiers such as IMEI, MAC addresses, or serial numbers.

### 4.1 Key Generation

The initial implementation uses:

| Property | Value |
|---|---|
| Algorithm | Elliptic Curve Cryptography |
| Curve | secp256r1 (NIST P-256) |
| Signature Algorithm | SHA256withECDSA |
| Key Purpose | SIGN and VERIFY |
| Private Key Storage | Android Keystore |
| Public Key Format | X.509 SubjectPublicKeyInfo |

The private key must be non-exportable.

An application-specific alias should be used:

```text
yuccasoft.device.identity.v1
```

The alias must be versioned to allow future key migration and rotation strategies.

### 4.2 Existing Key Pair

During initialization, the application checks whether the device key pair already exists.

If it exists:

1. Load the private key reference from Android Keystore.
2. Load the corresponding public key.
3. Verify that the private key is accessible.
4. Perform an appropriate key-pair consistency check.
5. Continue to certificate validation.

The application must not generate a new key pair merely because certificate loading fails.

An existing private key must not be deleted automatically.

### 4.3 New Key Pair

If no device key pair exists:

1. Generate a new key pair using Android Keystore.
2. Store the private key in Android Keystore.
3. Obtain the public key.
4. Create a stable installation identifier if one does not already exist.
5. Continue to certificate enrollment.

The private key must never be exported or written to ordinary application storage.

## 5. Device Information Collection

During initial enrollment, the application collects a limited set of device information.

The information is used to describe the installation and support certificate issuance.

Suggested attributes:

| Attribute | Description |
|---|---|
| Installation ID | Application-generated stable identifier |
| Manufacturer | Device manufacturer |
| Device Model | Device model |
| Android Version | Operating system version |
| Android API Level | Android API level |
| Application Version | Installed application version |
| Package Name | Application package name |
| Public Key Fingerprint | SHA-256 fingerprint of the device public key |
| Key Algorithm | Device key algorithm |
| Key Size | Device key size |
| Enrollment Timestamp | Enrollment creation time |

The application must not collect unnecessary personal or restricted hardware identifiers.

Device metadata is descriptive information, not cryptographic proof of device authenticity.

Where stronger hardware-backed device authentication is required, Android Key Attestation must be evaluated separately.

## 6. Certificate Enrollment

A device without a valid certificate must complete certificate enrollment.

The enrollment process uses a Certificate Signing Request (CSR).

### 6.1 Certificate Signing Request

The application generates a PKCS#10 CSR.

The CSR contains:

- Device public key.
- Appropriate subject information.
- A proof-of-possession signature created using the device private key.

The private key remains inside Android Keystore.

The CSR signature proves possession of the corresponding private key.

### 6.2 Certificate Request

The CSR is submitted as part of a structured certificate request.

The request should contain:

```text
CertificateRequest
    requestId
    protocolVersion
    installationId
    timestamp
    csr
    deviceInformation
```

Device metadata must be treated separately from certificate subject information.

The certificate issuer must apply its own issuance policy and must not blindly trust metadata submitted by the client.

### 6.3 CSR Validation

Before issuing a certificate, the issuer must:

1. Parse the CSR.
2. Validate its signature.
3. Verify that the public key is valid.
4. Verify proof of possession.
5. Apply certificate issuance policies.
6. Reject malformed or invalid requests.

A successful CSR signature check does not automatically establish the physical authenticity of the device.

## 7. Root Certificate Authority

The initial implementation uses a local test Root Certificate Authority.

The Root CA is responsible for signing device certificates.

### 7.1 Test Root CA Artifacts

The development project contains the following test artifacts:

```text
core/security/
       src/debug/assets/
        root-cert/
            test-root-ca-private.pem
            test-root-ca-public.pem
            test-root-ca-cert.pem
       src/main/resources/
              root-cert/
            README.md
```

The artifacts represent:

| File | Description |
|---|---|
| test-root-ca-private.pem | Test Root CA private key |
| test-root-ca-public.pem | Test Root CA public key |
| test-root-ca-cert.pem | Self-signed Root CA certificate |
| README.md | Documentation and security warnings |

The Root CA key pair is independent of every device key pair.

### 7.2 Root CA Certificate Extensions

The Root CA certificate should include:

- BasicConstraints: `CA=true`
- KeyUsage: `keyCertSign`, `cRLSign`
- SubjectKeyIdentifier
- AuthorityKeyIdentifier

The Root CA certificate must be self-signed and explicitly trusted by the application.

### 7.3 Development-Only Restriction

The test CA private key and certificate are included only in debug assets for development and testing.

No test Root CA artifacts are included in a production APK.


The test issuer must be disabled in release builds.

A production Root CA private key must be maintained in a secure server-side environment.

**Embedding a CA private key in an Android application is inherently insecure because APK contents can be extracted.**

The local CA implementation is a temporary development mechanism, not a production security model.

## 8. Certificate Issuance

Certificate issuance is abstracted behind the `CertificateIssuer` interface.

```java
public interface CertificateIssuer {

    CertificateResult issueCertificate(
        CertificateRequest request
    );

    String getIssuerType();

    boolean isAvailable();
}
```

The initialization process must not depend on a specific issuer implementation.

### 8.1 Local Certificate Issuer

The initial implementation uses `LocalCertificateIssuer`.

Its responsibilities are:

1. Load the test Root CA certificate.
2. Load the test Root CA private key.
3. Parse the CSR.
4. Validate the CSR signature.
5. Validate the requested public key.
6. Apply certificate issuance policies.
7. Generate a unique certificate serial number.
8. Create an X.509 device certificate.
9. Sign the certificate using the Root CA private key.
10. Return the issued certificate and certificate chain.

The device certificate must contain:

- Device public key.
- Certificate subject.
- Root CA issuer.
- Unique serial number.
- Not Before timestamp.
- Not After timestamp.
- BasicConstraints: `CA=false`.
- Appropriate KeyUsage.
- SubjectKeyIdentifier.
- AuthorityKeyIdentifier.

The device certificate must not have CA privileges.

### 8.2 Remote Certificate Issuer

The future production implementation will use `RemoteCertificateIssuer`.

Its responsibilities will include:

1. Submit the certificate request to the remote Yuccasoft service.
2. Authenticate the enrollment request.
3. Receive the issued certificate and certificate chain.
4. Parse the response.
5. Return a structured certificate result.

The remote issuer must implement the same `CertificateIssuer` interface.

Replacing the local issuer with the remote issuer must not require changes to `SecurityInitializer`, `DeviceKeyManager`, or `SigningService`.

## 9. Certificate Validation

Every device certificate must be validated before it is accepted.

The validation process includes:

1. Certificate parsing.
2. Certificate signature verification.
3. Certificate chain validation.
4. Root CA trust validation.
5. Certificate validity period verification.
6. Issuer verification.
7. BasicConstraints verification.
8. KeyUsage verification.
9. Public key correspondence verification.

The certificate public key must match the public key associated with the device private key.

A certificate must be rejected if:

- Its signature is invalid.
- Its issuer is not trusted.
- Its certificate chain is invalid.
- It is expired or not yet valid.
- Its public key does not match the device key pair.
- Its usage constraints are invalid.
- It has CA privileges when it is expected to represent a device.

Successful certificate parsing alone is not sufficient.

## 10. Certificate Storage

The device certificate and certificate chain must be stored in application-private storage.

The certificate storage must be separate from private key storage.

| Data | Storage |
|---|---|
| Device Private Key | Android Keystore |
| Device Public Key | Derived from Keystore key pair |
| Device Certificate | Application-private storage |
| Intermediate Certificates | Application-private storage |
| Root CA Trust Certificate | Application trust configuration |
| Installation ID | Application-private storage |
| Certificate Metadata | Application-private storage |

Certificates are public information, but their integrity and association with the device identity must be validated whenever they are loaded.

The application must never store the device private key in:

- SharedPreferences.
- Ordinary files.
- SQLite databases.
- External storage.
- Application logs.

## 11. Signing and Encryption Services

Once the device identity and certificate have been validated, the application initializes its cryptographic services.

The services must remain unavailable until initialization succeeds.

### 11.1 Signing Service

`SigningService` provides message signing and signature verification.

Initial signature algorithm:

```text
SHA256withECDSA
```

The signing operation uses the device private key reference from Android Keystore.

The private key must never be exposed to other application modules.

The signing API should be independent of the underlying key storage implementation.

Suggested operations:

```text
signMessage(message)
verifySignature(message, signature)
getDeviceCertificate()
getDevicePublicKey()
```

### 11.2 Message Signing Format

Messages must use a canonical, versioned representation before signing.

The signed message should include:

- Message ID.
- Device identity.
- Creation timestamp.
- Protocol version.
- Payload hash.

The same canonical representation must be used during verification.

Ambiguous or non-deterministically serialized messages must not be signed.

For asynchronous delivery and retries, the same logical message must retain its message ID and signed payload.

### 11.3 Encryption Service

`EncryptionService` is responsible for encryption and decryption.

Signing and encryption must use separate cryptographic responsibilities.

The ECDSA signing key must not be reused directly for encryption.

The initial implementation provides versioned hybrid encryption using:

- An appropriate recipient key agreement or public-key mechanism.
- A secure key derivation function.
- An authenticated symmetric encryption algorithm such as AES-GCM.

The encryption protocol must be documented and versioned.

The current encryption API accepts an explicitly supplied recipient EC public key for encryption and private-key reference for decryption. It does not configure a device encryption key, discover recipients, distribute keys, or establish trust in recipient keys. Those policies must be defined before using it for production messaging. The ephemeral ECDH key, HKDF-SHA-256, and AES-256-GCM envelope are a local primitive, not a complete messaging protocol.

### 11.4 Unified Security Service

`SecurityService` provides a unified interface to the initialized security capabilities.

Suggested operations:

```text
initialize()
isReady()
getState()
signMessage()
verifySignature()
encrypt()
decrypt()
getDeviceCertificate()
getDevicePublicKey()
```

The service must not report `READY` until all required components have been initialized and validated.

## 12. INIT Process

INIT is the central device security initialization process.

It is executed at application startup.

The process must be idempotent and must not create unnecessary key pairs or certificates.

### 12.1 Initialization Sequence

```text
Application Launch
       |
       v
Start Security Initialization
       |
       v
Check Device Key Pair
       |
       +----------------------+
       |                      |
       v                      v
  Key Exists              No Key Exists
       |                      |
       v                      v
  Load Key Pair          Generate Key Pair
       |                      |
       +-----------+----------+
                   |
                   v
          Validate Key Pair
                   |
                   v
        Load Device Certificate
                   |
          +--------+--------+
          |                 |
          v                 v
    Certificate Exists   No Certificate
          |                 |
          v                 v
    Validate Certificate  Collect Device Info
          |                 |
          |                 v
          |             Generate CSR
          |                 |
          |                 v
          |         Create Certificate Request
          |                 |
          |                 v
          |         Submit to CertificateIssuer
          |                 |
          |                 v
          |          Issue Certificate
          |                 |
          |                 v
          |          Validate Certificate
          |                 |
          |                 v
          |          Store Certificate
          |                 |
          +--------+--------+
                   |
                   v
        Initialize SecurityService
                   |
                   v
       Initialize SigningService
                   |
                   v
       Initialize EncryptionService
                   |
                   v
           SecurityService READY
                   |
                   v
        Continue Application Startup
```

### 12.2 Detailed Steps

#### Step 1: Check Device Key

Check whether the device key pair exists in Android Keystore.

If it exists, load and validate it.

Otherwise, generate a new key pair.

#### Step 2: Load Device Certificate

Check whether a certificate is associated with the device identity.

If a certificate exists, validate its chain and public key correspondence.

If it does not exist, continue with enrollment.

#### Step 3: Collect Device Information

Collect the permitted device metadata required for certificate enrollment.

#### Step 4: Generate CSR

Create a PKCS#10 CSR and sign it using the device private key.

#### Step 5: Submit Certificate Request

Submit the CSR and device information to the configured certificate issuer.

In the initial version, use `LocalCertificateIssuer`.

#### Step 6: Issue and Validate Certificate

The issuer validates the CSR and signs a device certificate.

The application then validates the returned certificate and its trust chain.

#### Step 7: Persist Certificate

Store the certificate and certificate chain in application-private storage.

#### Step 8: Initialize Security Services

Initialize signing and encryption services using the validated device identity.

#### Step 9: Mark Security Ready

Set the security service state to `READY`.

The application may now continue its normal startup sequence.

## 13. Initialization States

The initialization process must expose observable states to the application startup UI.

Suggested states:

| State | Description |
|---|---|
| NOT_STARTED | Initialization has not started |
| CHECKING_KEY | Checking for an existing device key |
| GENERATING_KEY | Generating a new device key pair |
| LOADING_KEY | Loading an existing device key pair |
| COLLECTING_DEVICE_INFO | Collecting device metadata |
| GENERATING_CSR | Generating the certificate signing request |
| REQUESTING_CERTIFICATE | Requesting certificate issuance |
| VALIDATING_CERTIFICATE | Validating the certificate |
| SAVING_CERTIFICATE | Persisting the certificate |
| INITIALIZING_CRYPTO_SERVICE | Initializing cryptographic services |
| READY | Security services are ready |
| ERROR | Initialization failed |

The UI must display user-friendly messages.

Technical errors and sensitive cryptographic information must not be exposed to users.

## 14. Error Handling and Recovery

Initialization must handle failures explicitly.

| Failure | Expected Behavior |
|---|---|
| Missing private key | Generate a new identity only when no previous identity exists |
| Inaccessible private key | Report a recoverable or permanent key error |
| Invalidated Keystore key | Require an explicit identity recovery process |
| Missing certificate | Start certificate enrollment |
| Expired certificate | Require certificate renewal or re-enrollment |
| Invalid certificate | Reject the certificate |
| Public key mismatch | Reject the certificate and stop initialization |
| Missing Root CA | Fail certificate validation |
| Certificate issuance failure | Keep initialization incomplete |
| Interrupted initialization | Resume safely without generating duplicate identities |

The application must never silently replace an existing identity.

Identity deletion, key rotation, and re-enrollment must be explicit operations.

A failed initialization must never result in `SecurityService.READY`.

## 15. Security Boundaries

The following security boundaries must be maintained:

### Device Boundary

The device private key is protected by Android Keystore.

Only authorized security components may request cryptographic operations.

### Certificate Authority Boundary

The Root CA private key must remain outside production Android applications.

The test CA is an exception used only for local development.

### Application Boundary

Other application modules must access cryptographic operations through `SecurityService`.

They must not access raw private key material.

### Network Boundary

Future remote certificate enrollment must use authenticated and protected communication.

The remote service must validate enrollment requests independently.

A CSR signature proves possession of the private key but does not, by itself, prove that the request came from an authorized device.

## 16. Android Lifecycle Integration

Security initialization must be integrated into the application startup process.

Expected flow:

```text
StartupActivity
      |
      v
StartupViewModel
      |
      v
SecurityInitializer
      |
      v
SecurityService
      |
      v
Application Initialization
      |
      v
MainActivity
```

The Activity must not contain cryptographic implementation logic.

The ViewModel observes initialization states and updates the startup screen.

Cryptographic operations must execute asynchronously.

Initialization must handle Activity recreation without generating duplicate identities or issuing duplicate certificates.

The initialization coordinator should prevent concurrent initialization operations.

## 17. Future Remote Certificate Authority

The initial local implementation is designed to be replaced by a remote certificate service.

### Version 1: Local Issuance

```text
Android Application
       |
       v
SecurityInitializer
       |
       v
CertificateIssuer
       |
       v
LocalCertificateIssuer
       |
       v
Test Root CA
```

### Future Production Version: Remote Issuance

```text
Android Application
       |
       v
SecurityInitializer
       |
       v
CertificateIssuer
       |
       v
RemoteCertificateIssuer
       |
       v
Yuccasoft Certificate Service
       |
       v
Production Root CA
```

The following components must remain independent of the issuer implementation:

- DeviceKeyManager
- CertificateManager
- CertificateValidator
- SigningService
- EncryptionService
- SecurityService
- SecurityInitializer

Only the certificate issuer configuration and implementation should change.

The production service must keep Root CA private keys in a secure server-side environment, preferably backed by an appropriate key management system or HSM.

## 18. Future Considerations

The following capabilities are outside the initial implementation but should be considered in future architecture decisions:

- Remote certificate renewal.
- Certificate revocation.
- Certificate status checking.
- Device key rotation.
- Device identity recovery.
- Android hardware-backed key attestation.
- Remote Root CA and intermediate CA management.
- Multiple certificate profiles.
- Certificate expiration notifications.
- Secure device ownership transfer.
- Device revocation and re-enrollment policies.

Device ownership changes must not automatically imply cryptographic identity replacement.

The relationship between device identity, ownership, and authorization must be managed by separate application and server-side policies.

## 19. Implementation Checklist

### Device Key Management

- [x] Implement Android Keystore integration.
- [x] Generate device key pairs.
- [x] Load existing key pairs.
- [x] Validate key availability.
- [x] Prevent private key export.
- [x] Handle key invalidation.

### Certificate Management

- [x] Generate PKCS#10 CSR.
- [x] Implement CertificateRequest.
- [x] Generate test Root CA artifacts.
- [x] Implement LocalCertificateIssuer.
- [x] Validate CSR signatures.
- [x] Issue X.509 device certificates.
- [x] Validate certificate chains.
- [x] Validate public key correspondence.
- [x] Persist device certificates.

### Cryptographic Services

- [x] Implement SigningService.
- [x] Implement EncryptionService.
- [x] Implement SecurityService.
- [x] Define canonical message signing format.
- [x] Define encryption protocol and versioning.

### Initialization

- [x] Implement SecurityInitializer.
- [x] Define initialization states.
- [x] Integrate with StartupViewModel.
- [x] Prevent concurrent initialization.
- [x] Implement error handling.
- [x] Support repeated initialization.
- [x] Mark SecurityService READY only after successful validation.

### Testing

- [ ] Test key generation.
- [ ] Test key loading.
- [ ] Test CSR generation.
- [ ] Test local certificate issuance.
- [ ] Test certificate validation.
- [ ] Test message signing and verification.
- [x] Test encryption and decryption.
- [ ] Test first-time initialization.
- [ ] Test subsequent initialization.
- [ ] Test invalid certificate handling.
- [ ] Test interrupted initialization.

## 20. Conclusion

Yuccasoft uses a per-installation cryptographic identity to establish a foundation for secure device communication.

The INIT process is responsible for loading or creating the device key pair, obtaining and validating a device certificate, and initializing the cryptographic services.

The initial implementation uses a local test Root CA to simplify development and testing.

The architecture is designed so that the local certificate issuer can later be replaced by a remote Yuccasoft certificate service without changing the core device identity lifecycle.

The device private key remains protected by Android Keystore throughout its lifecycle.

**SecurityService readiness is a prerequisite for enabling security-dependent application functionality.**