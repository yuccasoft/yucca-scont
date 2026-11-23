# Presentation Queue

## Purpose

The presentation queue persists user-facing visual or informational experiences until they are eligible to be shown. It is an application-level capability in `app` and uses the existing manual Android composition pattern. It does not perform the business operation represented by a presentation.

## Presentation Types

- `ACTION` represents a consequence of an application or domain event, such as a level increase. It requires an account scope and a stable destination. Actions default to acknowledgement-required, non-automatic completion and a destination badge.
- `NOTIFICATION` is informational. It may have a destination or be global when its destination is omitted. Notifications default to no acknowledgement, automatic completion and no badge.

The queue supports common scheduling, persistence, animation and recovery behavior. Action-specific account and destination rules remain separate from Notification informational rules.

## Domain Model and Statuses

`PresentationQueueItem` contains a stable ID, type, account scope, destination, opaque payload, animation ID, priority, creation/expiration timestamps, completion timestamp, schema version, deduplication key, completion policy, retry policy and badge configuration.

Statuses are:

- `PENDING`: waiting to be selected.
- `PRESENTING`: its visual content is playing.
- `AWAITING_ACK`: visual playback finished and the presentation is waiting for input.
- `COMPLETED`: acknowledged or completed according to policy.
- `FAILED`: the presentation could not be resolved or displayed.
- `CANCELLED`: the presentation was cancelled or expired.

Only `COMPLETED`, `FAILED` and `CANCELLED` are terminal. Pending queries include non-terminal active statuses so badges and diagnostics remain consistent during playback and acknowledgement.

## Eligibility and Ordering

Destination-specific presentations are eligible only when their stable destination matches the active visible root destination. `MainSection.name()` supplies the root identifiers `EXPLORE`, `PROFILE`, `CONTRIBUTE` and `BUSINESS`; screen titles and Fragment class names are not destination IDs.

An eligible destination-specific presentation ranks before a global Notification. Within each group, ordering is priority descending, creation time ascending and stable ID ascending. Only one record is active at a time.

Global Notifications run through the MainActivity overlay only while the Activity is resumed, the root sheet is visible, the host is attached and no secondary/security interaction, account switch or security warning is active. They do not interrupt Startup or mandatory error flows.

## Badges

Badge state is derived from persisted non-terminal records. Badges are not stored separately. Actions create destination badges by default and the badge remains until the Action becomes terminal. Notifications can opt in with `.badge(true)` but still need a destination; a destinationless global Notification does not badge every root destination.

## Persistence and Recovery

`SharedPreferencesPresentationQueueRepository` uses the `yucca_presentation_queue` preferences store and a versioned JSON array. Writes use `commit()` and a process-local lock so a mutation is not reported as successful before it is persisted.

Entries survive process death. Deduplication keys prevent the same domain event from creating duplicate records. Expired non-terminal records are cancelled. Terminal records are retained for 30 days and then pruned during queue writes or initialization.

When the host reattaches, `PRESENTING` and `AWAITING_ACK` records are returned to `PENDING` and replayed if eligible. A detached or recreated Activity never completes a record merely because its animation started or ended. Account/destination changes invalidate active callbacks by ID before the next context is attached.

Failed records remain terminal until explicitly retried. Retry is allowed only for `FAILED` records that have not exhausted `maxRetries`; exhausted failures remain available for diagnostics until retention cleanup.

## Account Scope

Actions that represent account-specific state must carry the active account ID. They are not eligible after another account becomes active, and badges are filtered to the active account. Global application-scoped Notifications omit account scope. Account-scoped Notifications remain hidden after a switch until their account becomes active again.

Presentation payloads must not contain private keys, certificates, credentials or other sensitive security material.

## Public API

`PresentationViewModel` is the Activity-scoped composition entry point. It exposes `PresentationQueueManager` for pure queue operations and provides LiveData for current presentation and derived badge state.

```java
PresentationViewModel presentations = new ViewModelProvider(activity)
        .get(PresentationViewModel.class);

String levelUpPayload = new JSONObject()
        .put("title", "Level up")
        .put("body", "You reached Level 3")
        .put("dismissible", false)
        .toString();

PresentationOperationResult<PresentationQueueItem> result = presentations.enqueueAction(
        PresentationRequest.action(levelUpPayload)
                .accountScope(accountId)
                .destination(MainSection.PROFILE.name())
                .animationId("scale_fade")
                .deduplicationKey("level-up:" + accountId + ":3")
                .priority(10)
                .build());
```

Global informational usage:

```java
PresentationRequest welcome = PresentationRequest.notification(new JSONObject()
        .put("title", "Welcome")
        .put("body", "Your map is ready")
        .toString())
    .animationId("scale_fade")
    .deduplicationKey("welcome:v1")
    .build();

presentations.enqueueNotification(welcome);
```

The manager also provides destination/global pending queries plus acknowledge, cancel and retry operations. `PresentationOperationResult` reports success, value or a non-sensitive error message. Callers do not need Android views or animation implementations.

## Animation and Overlay

`PresentationAnimationRegistry` retains `none` and `scale_fade` as built-in animations. Other stable IDs resolve through `AnimationAssetRepository` and render through the Lottie-only `AnimationRenderer`. The MainActivity overlay is created once from `component_presentation_overlay.xml`. Animation code reports completion to the processor; an Action remains `AWAITING_ACK` until user input. Lottie holds its final frame for acknowledgement or manual-completion policies. Unknown IDs, invalid payloads or unsupported rendering mark the presentation `FAILED`; the repository and downloader expose typed errors without coupling queue domain objects to Android views or Lottie classes.

Bundled assets resolve directly from APK storage. Downloaded assets must be refreshed, validated and preloaded through the configurable remote catalog. Asset management remains independent from queue scheduling.

## Known Limitations

- The text renderer supports `title`, optional `body` and optional `dismissible`; animation content is Lottie JSON.
- `FAILED` presentations are not retried automatically; callers must expose or invoke an explicit retry policy.
- Rich remote animation formats, Lottie expressions or a second animation framework are not supported.
- The queue has no background worker and never displays while the application is not visible.
- Secondary destinations are not presentation destinations yet; this implementation integrates the four root destinations. Additional stable destination identifiers can be added through the same manager and host contract.
