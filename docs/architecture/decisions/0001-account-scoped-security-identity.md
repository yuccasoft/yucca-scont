# ADR 0001: Account-Scoped Security Identities

## Status

Accepted

## Context

Yucca previously supported one device identity. Its private key, certificate chain, installation identifier, and security errors were stored under global legacy locations. Multi-account support requires independent cryptographic identities while preserving existing installations and their identity material.

## Decision

- The first account created during profile migration maps to the existing unscoped Android Keystore alias, certificate file, installation identifier, and security error preference keys.
- Every additional account stores an opaque `SecurityKeyReference`, never private key material.
- A validated SHA-256 scope derived from the reference determines the Android Keystore alias, certificate file, installation identifier, and security diagnostic namespace for the account.
- The Profile feature owns account profile persistence and the active account identifier. The core security module remains unaware of `Account` and accepts only key references.
- Account switching initializes and validates the target identity first. The active account is persisted and the initialized security instance is activated only after successful preparation.
- Removing an account is forbidden while it is active or while it is the migrated legacy account. Removal of another account deletes only that account's scoped identity material.

## Consequences

- Existing identity material remains readable without rotation or relocation.
- Account profile data and key references survive restart; private keys remain in Android Keystore.
- Certificate enrollment and security diagnostics are isolated by account.
- Profile records can be restored when Keystore material is unavailable; security initialization must report that identity failure without silently selecting another account.
- Profile metadata removal and scoped identity deletion are separate persistence operations and cannot be rolled back atomically after a partial device failure.

## Alternatives Considered

- A single key shared by all accounts was rejected because accounts would not represent independent cryptographic identities.
- Replacing the legacy key during migration was rejected because it would break the existing identity and may invalidate issued certificates.
- Storing private key material in profile persistence was rejected because ordinary profile storage is not suitable for private keys.
