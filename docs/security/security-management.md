# Security Management

## Responsibilities

`SecurityFragment` displays device identity, public-key fingerprint, certificate metadata, initialization errors, and service state. It never displays or exports private-key material. `SecurityViewModel` reads status on a worker executor and delegates retry and certificate validation to the existing `SecurityInitializer`.

The current UI supports refresh, retry/reinitialize, and certificate revalidation through the initialization flow. There is no independent renewal API in the current issuer contract. Renewal therefore remains unavailable until a renewal-capable issuer is implemented. An invalidated device key is reported as requiring explicit identity recovery; normal retry never deletes or replaces it.

## Error Lifecycle

`SecurityErrorRepository` stores structured errors in application-private `SharedPreferences` as JSON records containing an occurrence ID, error code/category, user-safe title and description, occurrence and resolution timestamps, status, and recommended action.

Unresolved errors are deduplicated by error code. Repeated failures reuse the unresolved occurrence ID. A successful security initialization marks unresolved records resolved and cancels their notifications. Dismissing an Android notification only removes the system notification; it does not change or delete the stored error.

Diagnostic exception messages and causes stay in internal logs and are not included in the persisted user-facing record or notification text.

## Notifications

`SecurityNotificationManager` owns the `yuccasoft_security` channel (`Security Alerts`, high importance). Its explicit immutable `PendingIntent` targets `MainActivity` and includes the error ID, category, code, and occurrence time. `MainActivity` uses `singleTop` plus clear-top/single-top intent flags so a cold launch, background app, or existing task opens the Security destination without creating a duplicate task. The Security fragment loads the supplied error ID from the repository.

Android 13+ notification permission is requested once after the main screen appears. If it is denied, the error remains in storage and an in-app warning offers notification settings. Granting permission later posts the unresolved records.

## Recovery Operations

- Retry initialization reloads and verifies the existing Keystore identity and enrolls only if no certificate is stored.
- Certificate validation re-enters the initializer, which validates the full chain and key correspondence before marking services ready.
- Invalidated-key errors disable the retry action and explain that explicit identity recovery is required.
- Key deletion, identity replacement, standalone renewal, and key export are not provided.

## Current Limits

The local test issuer is debug-only. Release builds have no configured remote issuer and must not become security-ready without one. The encryption primitive accepts a caller-supplied recipient key; recipient discovery and trust policy are not implemented. Notification and Android Keystore behavior still requires device/emulator testing.