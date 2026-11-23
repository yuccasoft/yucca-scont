# Yucca Architecture

## 1. Purpose

This directory contains the architectural documentation of the Yucca application.

It describes the target architecture, major design decisions, module responsibilities, and architectural constraints.

The documentation complements the development instructions in `.github/instructions/`.

## 2. Project and Technology Overview

Yucca is a native Android application built with Java and organized as a modular monolith.

| Area | Current implementation |
|---|---|
| Language | Java 17 |
| UI | Native Android Views, Material 3, XML layouts |
| State | Android ViewModels, LiveData, and Activity-owned UI state |
| Local persistence | `SharedPreferences` and files in `noBackupFilesDir` |
| Security | Android Keystore, certificate chains, signing, validation, and encryption |
| Map | MapLibre Android with OpenStreetMap-compatible map configuration |
| Networking | OkHttp is available for remote infrastructure; current business feature repositories are local or simulated |
| Animation | Lottie JSON through bundled APK assets and private downloaded-asset storage |
| Modules | `:app`, `:core:security` |

The target architecture uses feature-based organization, Clean Architecture boundaries, dependency inversion, and offline-first behavior where a feature requires it. These remain architectural principles rather than a claim that every layer is a separate module.

## 3. Module and Directory Structure

```text
app/
  src/main/java/com/yuccasoft/yuccascont/
    MainActivity.java
    main/                  # Main bottom navigation and bottom-sheet coordination
    presentation/startup/  # Startup state and security initialization
    presentation/queue/    # Persistent user presentation requests, rules, and scheduling
    animation/             # Stable asset catalog, repository, downloader, and private storage
    ui/                    # Shared presentation overlay and Lottie animation implementations
    feature/               # Explore, Profile, Contribute, Business, Security, shared navigation UI
    notification/          # Security error persistence and notifications
  src/main/assets/animations/ # Bundled Lottie JSON addressed through stable animation IDs
  src/main/res/            # XML screens, bundled vector icons, strings, and themes
core/security/
  src/main/java/com/yuccasoft/yuccascont/security/
    storage/               # Android Keystore and certificate persistence
    key/                   # Device key and scoped key-reference types
    identity/              # Device information and identity models
    certificate/           # Certificate creation and validation
    initialization/        # Security state machine and active security instance
    crypto/                # Signing, encryption, and aggregate security service
docs/architecture/
  README.md
  decisions/               # Significant architectural decisions
docs/ui/
  event-icon-standard.*    # Future server event-icon SVG/CSS contract
```

`:app` depends on `:core:security`. The security module does not depend on the app or business features.

## 4. Dependency and Feature Boundaries

The project is moving incrementally toward these logical layers:

| Layer | Responsibility | Current examples |
|---|---|---|
| App | Startup, composition, global navigation, and overlay coordination | `MainActivity`, `StartupViewModel` |
| Feature | Presentation and feature-specific coordination | Profile, Explore, Contribute, Business |
| Domain | Entities, requests, results, and contracts | `Account`, `AccountManagement`, feature repository interfaces |
| Data | Persistence and repository implementations | `SharedPreferencesProfileRepository`, mock event repositories |
| Core | Reusable technical infrastructure | `core/security` |

Dependencies point toward stable contracts. Domain types remain free of Android UI dependencies. Feature implementations may use Android and required core APIs, while unrelated features must not depend on one another's internals.

A separate module is not automatically created for every feature. Current business capabilities remain package boundaries inside `:app` unless module-level reuse or dependency isolation justifies another Gradle module.

## 5. Application Lifecycle and Navigation

### Startup

`StartupActivity` uses `StartupViewModel` to initialize the security identity selected for the active account. The application enters `MainActivity` only after the startup coordinator reaches its ready state or presents the existing recoverable error flow. On a fresh `MainActivity` launch, Contribute is selected and its bottom sheet opens expanded so the event-type catalog is the initial screen. Security deep links retain priority and continue to open the Security destination.

### Main Navigation

`MainActivity` owns global composition. `MainNavigationController` handles the four root sections:

- Explore
- Profile
- Contribute
- Business

`MainBottomSheetController` coordinates the root section content in one shared map bottom sheet. Navigation uses the existing behavior state rather than a Fragment navigation framework:

- Selecting a different root section opens the sheet fully.
- Reselecting the current section while collapsed opens it half-expanded.
- Reselecting the current section while half-expanded or expanded does not change its state.

### Secondary Destinations

Secondary destinations are managed by the existing Activity-owned hosts and controller callbacks. Examples include account details, account-creation methods, security diagnostics, event composition, event success, and event details. They use the existing back history/handler chain instead of introducing a second navigation stack.

### Shared Fragment Header

`app/src/main/res/layout/component_fragment_header.xml` defines the reusable title/back/action area. `FragmentHeader` centralizes binding and back/action visibility. `fragment_header_height` is the single header and collapsed-sheet height dimension. Root destinations hide the back control; secondary destinations expose it and delegate back to the current navigation owner.

### Sliding Panel Behavior

The main sheet header is always visible. At the collapsed state, the sheet peek height equals `fragment_header_height`; the section content has no visible height. Expansion reveals the selected root section without changing the header height.

## 6. Core Components and Services

| Component | Location | Responsibility | Status |
|---|---|---|---|
| `MainActivity` | `app/src/main/java/com/yuccasoft/yuccascont/MainActivity.java` | Global UI composition, overlays, permissions, and back coordination | Implemented |
| `MainBottomSheetController` | `app/src/main/java/com/yuccasoft/yuccascont/main/` | Root section lifecycle and sheet state | Implemented |
| `FragmentHeader` | `app/src/main/java/com/yuccasoft/yuccascont/feature/navigation/` | Shared root/secondary header binding and optional action state | Implemented |
| `PresentationViewModel` / `PresentationQueueManager` | `app/src/main/java/com/yuccasoft/yuccascont/presentation/queue/` | Persistent Action/Notification requests, deterministic scheduling, badge state, and lifecycle-safe public API | Implemented |
| `MainPresentationOverlayHost` | `app/src/main/java/com/yuccasoft/yuccascont/ui/` | Replaceable animation playback and the single MainActivity presentation overlay | Implemented |
| `AnimationAssetRepository` | `app/src/main/java/com/yuccasoft/yuccascont/animation/` | Stable bundled/downloaded catalog lookup, private storage, validation, download, version fallback, and preload | Implemented |
| `LottieAnimationRenderer` | `app/src/main/java/com/yuccasoft/yuccascont/ui/animation/` | Lottie-only rendering of repository-resolved animation input | Implemented |
| `SecurityInitializer` | `core/security/src/main/java/com/yuccasoft/yuccascont/security/initialization/` | Key loading/generation, certificate validation, crypto-service creation, and active security instance | Implemented |
| `SecurityStorage` / `AndroidKeystoreStorage` | `core/security/src/main/java/com/yuccasoft/yuccascont/security/storage/` | Key and certificate persistence, including scoped identities | Implemented |
| `SecurityService` | `core/security/src/main/java/com/yuccasoft/yuccascont/security/crypto/` | Signing, verification, encryption, and decryption entry point | Implemented |
| `SecurityErrorRepository` | `app/src/main/java/com/yuccasoft/yuccascont/notification/` | Scoped security error persistence | Implemented |

## 7. Features and Current Status

| Feature | Main implementation | Status |
|---|---|---|
| Explore | Map sheet, event feed, event details, and local messages | Implemented with local/mock event data |
| Profile / Accounts | Account list, active card, switching, details, anonymous creation, update/remove contracts, and creation-method routing | Partially Implemented; local operations work, while import and credential-based creation remain incomplete |
| Account security | Per-account key reference and active security activation | Implemented |
| Create / Import Account UI | Anonymous account creation plus dedicated Import and Username/Password destinations | Partially Implemented |
| Contribute | Level-aware entry sections, event-type tile catalog, challenges, event composition, attachments, and success flow | Implemented with local/mock data and submission |
| Business Community | Community summary and profile/notification child screens | Partially Implemented with local/mock content |
| Security Diagnostics | Key, certificate, service status, recovery actions, errors, and notifications | Implemented for local security infrastructure |
| Presentation Queue | Persistent destination Actions, global Notifications, badges, acknowledgement, recovery, and retry | Implemented for the four root destinations with stable-ID animation asset resolution |
| Animation Assets | Bundled and downloaded Lottie JSON, catalog refresh, validation, private cache, versions, and rendering | Implemented; remote catalog URL remains deployment configuration |
| Explore / Contribute Backend | Remote event and message workflows | Planned; current repositories are mock/local |
| Offline Synchronization | Durable synchronization and conflict resolution | Planned |

Profile account-management contracts include retrieve, current, create, import, update, and remove operations. The UI implements anonymous account creation end to end. Import Account and Username/Password creation have dedicated Activity-owned destinations but remain presentation placeholders. Key-import semantics and remote account authentication are not implemented.

Contribute observes the same Activity-scoped `ProfileViewModel` state used by Profile. Level 0 presents only the event-type catalog. A level greater than zero additionally presents user information and reused Challenge data. Account switching republishes Profile state, so the Contribute controller replaces rather than retains the previous account's presentation.

## 8. Account Model, Session, and Persistence

`Account` is an immutable feature domain model in `feature/profile/domain`. It contains a stable account ID, name, optional description, XP, level, level name, avatar reference, and an opaque key reference.

`ProfileRepository` defines account persistence operations. `SharedPreferencesProfileRepository` persists accounts and the active account identifier in schema-versioned `yucca_profiles` preferences. It migrates the existing installation to one legacy account without changing the existing security identity.

`AccountSessionCoordinator` serializes switching. A switch:

1. Resolves the target account.
2. Initializes and validates the target key and security service.
3. Persists the target account ID.
4. Activates the prepared security instance.
5. Publishes the new active account state.

If initialization or persistence fails, the previous active account remains active. Stale callbacks from an obsolete switch cannot publish a new session.

Anonymous account creation is coordinated by `AccountCreationCoordinator`. It prepares a Level 0 account in memory, initializes its scoped security identity, persists the account only after security is ready, and publishes creation success without changing the active account. Initialization or persistence failure removes the unused scoped identity. The resulting account is available for an explicit later account switch.

Removing an account is rejected while it is active or when it is the migrated legacy account. For another account, profile removal and scoped cryptographic cleanup are separate operations and are not transactionally rollbackable across storage systems.

## 9. Authentication and Security

Yucca currently models device/account cryptographic identity rather than a completed remote authentication system.

`SecurityKeyReference` is an opaque, validated reference stored with the account. It is not private key material. `AndroidKeystoreStorage` derives account-scoped aliases and certificate paths from a SHA-256 scope; private keys remain in Android Keystore.

The migrated first account retains these legacy locations and APIs:

- The fixed legacy Keystore alias.
- The existing certificate file.
- The existing installation ID.
- Existing unscoped security-error preference keys.

Additional accounts use separate key aliases, certificate files, installation IDs, and diagnostic namespaces. `SecurityInitializer` maintains scoped instances and exposes one active instance for application consumers. A new scoped identity is activated only after key/certificate validation and `SecurityService` construction succeed.

Private key references, certificate material, and sensitive diagnostics must not be logged or exposed in ordinary UI state. The key reference is used only as an identity lookup value.

See `docs/architecture/decisions/0001-account-scoped-security-identity.md` for the accepted migration and account-isolation decision.

## 10. Backend and Synchronization

Current Explore and Contribute repository implementations do not provide a production backend contract implementation. `MockExploreEventRepository`, `MockEventDetailsRepository`, and `MockEventSubmissionRepository` provide deterministic local flows. `RemoteCertificateIssuer` exists in the security module, while the active initialization path currently uses the configured local issuer.

Account, UI, and security state survive locally where implemented. Cross-device account synchronization, server authentication, production event submission, pending-operation queues, retries, and conflict resolution are not implemented.

The current Contribute event-type catalog and its bundled Android vector icons are local. The normalized 24 by 24 SVG contract in `docs/ui/event-icon-standard.md` is defined for future server-provided event types, titles, descriptions, and icon data. A sanitized remote SVG loader and server catalog integration are `Planned`; raw server SVG is not currently loaded or rendered.

## 11. Application State Management

- `MainActivity` owns global overlay visibility and bottom navigation coordination.
- ViewModels own screen state and expose `LiveData` to lifecycle-aware consumers.
- Feature controllers own view-specific listeners and explicitly detach observers during teardown.
- Profile active identity and accounts are persistent repository state.
- `ContributeViewModel` derives presentation visibility from the active `Account`; the controller renders state and does not own account-level rules.
- `SecurityInitializer` owns security initialization state and the ready `SecurityService` for a key reference.
- `PresentationViewModel` owns the single active queue processor, while `MainActivity` owns the visual host and eligible foreground/destination context.
- Account switching uses a generation marker to reject stale asynchronous completion; presentation callbacks are also rejected unless their stable queue ID is still active.

This state model is local and process-oriented. No global event bus or dependency-injection framework is currently used.

## 12. UI and System Theme

Fragment headers are implemented through the shared XML component and `FragmentHeader` binder. All standard headers use `fragment_header_height`. Root and secondary behavior is configured by the navigation owner, not by duplicating header styling in each screen.

The application theme supplies system `statusBarColor`, `navigationBarColor`, and `windowBackground` from `colorSurface`. Light/dark resources choose contrasting system icon modes. Startup and Main use the same surface-driven system-bar contract.

Bundled Contribute event icons are 24 by 24 Android vector resources. Event tile `ImageView`s use theme-specific tinting: black in light mode and white in dark mode. This matches the future server SVG contract, which uses `viewBox="0 0 24 24"` and `currentColor`; the documented SVG format does not imply that remote SVG loading is implemented.

## 13. Architectural Constraints

1. Preserve existing public APIs unless a change is explicitly required and approved.
2. Keep domain rules independent of Android UI and infrastructure.
3. Keep account/profile concerns in the Profile feature and pass only opaque key references to core security.
4. Never persist private key material in profile or ordinary application storage.
5. Keep unrelated feature internals isolated and expose data through contracts.
6. Switch account identity only after the associated key and security service are ready.
7. Preserve the migrated legacy identity; do not rotate or relocate it implicitly.
8. Prefer existing manual navigation and dependency construction over introducing a framework without a concrete requirement.
9. Keep `fragment_header_height` as the sole standard header and collapsed-sheet height source.
10. Server-delivered event icons must be sanitized before any future rendering. They must follow the normalized 24 by 24 `currentColor` SVG contract and must not contain scripts, event handlers, external references, embedded styles, or HTML.
11. Document significant lasting decisions as ADRs; do not create ADRs for routine UI implementation.

## 14. Architectural Decisions

ADRs are stored in `docs/architecture/decisions/`.

| Decision | Status | Scope |
|---|---|---|
| `0001-account-scoped-security-identity.md` | Accepted | Legacy migration, account-scoped cryptographic storage, and failure-atomic activation |

No additional ADR is required for the Contribute presentation or local vector icon standard because the current changes stay within existing UI composition and introduce no module or dependency boundary. The remote SVG loader and server catalog remain Planned and must be reviewed when implemented.

## 15. Implementation Status and Limitations

- JVM and connected Android tests cover navigation, account persistence, switching failure, account isolation, and security-scoping behavior.
- Anonymous account creation is implemented locally with security-first initialization, persistence, failure cleanup, and inactive-account publication. Import and Username/Password creation screens remain placeholders, and import identities/remote authentication are not implemented.
- Contribute is the initial Main destination. Its event-type catalog is local, account-level presentation is implemented, and event selection reuses the existing composition and mock submission flow.
- Server-provided event types and sanitized SVG rendering are Planned. The bundled catalog remains local until a production repository is implemented.
- Production backend synchronization and remote authentication are not implemented.
- Global data from unrelated legacy mechanisms should be reviewed before assigning it to account ownership. No broad storage redesign is included in the current account implementation.
- Account-scoped security caches are process-local; application restart restores the persisted active account and initializes it again.
- Presentation queue records survive process death in schema-versioned SharedPreferences. Terminal history is retained for 30 days, while interrupted active records replay when their destination and account become eligible.
- Bundled animation IDs resolve directly from APK assets. Downloaded animation metadata is cached separately from the installed-version index under `noBackupFilesDir/animations`, so a failed update continues to resolve the last valid local file.

## 16. Related Documentation

| Document | Purpose |
|---|---|
| `.github/copilot-instructions.md` | Global development instructions |
| `.github/instructions/architecture.instructions.md` | Detailed architecture and dependency rules |
| `.github/instructions/java.instructions.md` | Java coding standards |
| `.github/instructions/android.instructions.md` | Android development standards |
| `.github/instructions/gradle.instructions.md` | Gradle and dependency management |
| `docs/architecture/decisions/0001-account-scoped-security-identity.md` | Accepted account-scoped identity decision |
| `docs/ui/event-icon-standard.md` | Normalized SVG contract for future server-provided event-type icons |
| `docs/ui/event-icon-standard.css` | Web rendering and light/dark color rules for the SVG icon contract |
| `docs/features/presentation-queue.md` | Presentation Queue lifecycle, persistence, APIs, eligibility, and limitations |
| `docs/animation/ADDING_ANIMATIONS.md` | Bundled and downloaded Lottie authoring, registration, catalog, validation, and publication workflows |
| `docs/features/` | Feature-level documentation |

## 17. Documentation Maintenance

Update this README when architecture, module responsibilities, lifecycle/navigation ownership, dependency direction, persistence ownership, or accepted decisions change. Keep planned work marked as `Planned` or `Partially Implemented`; class or interface presence alone does not establish complete functionality.