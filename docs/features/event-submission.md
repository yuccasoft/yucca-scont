# Event Composition and Submission

## Flow and Map Lifecycle

Selecting a regular `ContributionAction` passes its stable code and localized display title to `EventCompositionFragment`. The fragment is hosted in `MainActivity`'s full-screen `event_workflow_host`; the shared sheet, map controls, and bottom navigation are temporarily hidden while the host is shown. The Activity-owned MapLibre `MapView` stays attached and is not recreated. Discarding a composition returns to the preserved Contribute sheet. The success destination's Back action selects Explore and collapses the sheet.

The system document picker uses `ACTION_OPEN_DOCUMENT` through `OpenMultipleDocuments`. Only content URIs and metadata are retained. The app attempts to take persistable read permission and checks access by opening a descriptor; it never resolves a filesystem path or reads full file contents into memory. Removing an attachment releases the persisted permission when available.

Messages are individual `EventMessage` values with UUIDs, role, ordered content items, and epoch timestamps. `EventSubmissionSerializer` converts them to structured JSON with ISO-8601 UTC timestamps. Attachments are represented by stable local references and metadata; binary bytes are not Base64-embedded. The serializer rejects unsupported content types.

## Submission Boundary

Repository inspection found no event API client, registration endpoint, or attachment upload protocol in the app. `EventSubmissionRepository` therefore currently uses `MockEventSubmissionRepository`. It validates the event type and report content, exercises serialization, and returns a marked mock success without creating a server event ID or uploading files. The success screen explicitly says the demo did not send data to a server.

When a backend contract is available, provide an API-backed repository and its attachment-upload service. That implementation should upload content URIs through `ContentResolver` streaming, set each attachment to `UPLOADED` only after a real upload response, replace local attachment references with server references, preserve message ordering, and use the submission idempotency key for retries when supported. Keep API DTO serialization separate from the UI models.

Submission runs off the main thread. A retry reuses the pending submission and idempotency key; messages and attachments remain in the ViewModel after failures. Back from a dirty composition requests confirmation, while Back is blocked during an in-flight submission.