---
name: Yucca Android Development Guidelines
description: Android platform, UI, lifecycle, and resource management guidelines for Yucca.
applyTo: "**/src/**/*.java,**/src/**/*.xml,**/src/**/AndroidManifest.xml"
---

# Yucca Android Development Guidelines

## 1. General Principles

- Use native Android APIs and established Android development practices.
- Follow the existing project structure and UI conventions.
- Prefer Android platform components over unnecessary third-party libraries.
- Keep UI implementation separate from business logic.
- Respect Android lifecycle and resource constraints.
- Support the minimum Android API level configured by the project.
- Avoid introducing new dependencies without a clear justification.
- Inspect existing implementations before introducing new components.

Do not assume that a particular Android library or architecture component is already available.

## 2. Application Components

Use Android components according to their intended responsibilities.

### Activities

- Use Activities as application entry points and screen containers.
- Avoid placing business logic inside Activities.
- Keep Activity responsibilities focused on lifecycle and UI coordination.
- Avoid retaining Activity references in long-lived objects.
- Handle configuration changes according to Android lifecycle requirements.

### Fragments

- Use Fragments for reusable screen sections and navigation destinations when appropriate.
- Keep Fragment responsibilities focused on presentation.
- Avoid placing business logic inside Fragments.
- Respect the Fragment view lifecycle separately from the Fragment lifecycle.
- Release View references when `onDestroyView()` is called.
- Avoid retaining references to destroyed views.

### Services

- Use Android Services only when their lifecycle and execution model are appropriate.
- Prefer WorkManager for deferrable background work.
- Respect Android background execution restrictions.
- Avoid using Services as general-purpose application containers.

### Broadcast Receivers

- Keep Broadcast Receivers lightweight.
- Do not perform long-running operations directly inside `onReceive()`.
- Delegate longer work to an appropriate background execution mechanism.
- Register receivers according to their required lifecycle and scope.

## 3. UI Development

- Follow the existing UI design system and component conventions.
- Reuse existing layouts, styles, dimensions, colors, and drawable resources.
- Avoid duplicating UI definitions.
- Keep UI components focused and reusable.
- Avoid hardcoded strings, dimensions, and colors in Java code.
- Use Android resources for localized and configurable UI values.
- Support different screen sizes and densities.
- Consider accessibility when creating interactive components.
- Provide meaningful content descriptions for relevant visual elements.
- Ensure interactive controls have appropriate touch targets.

Do not introduce a new UI framework or design system without explicit justification.

## 4. Layout and View Management

- Prefer XML layouts when consistent with the existing project.
- Use View Binding if it is already configured.
- Avoid repeated calls to `findViewById()` when an existing binding mechanism is available.
- Do not retain View references beyond their valid lifecycle.
- Avoid deeply nested layouts when simpler structures are sufficient.
- Use appropriate layout containers.
- Avoid unnecessary layout inflation and repeated view creation.
- Keep layout responsibilities separate from business operations.

Do not introduce Compose into this Java-based project unless explicitly requested.

## 5. RecyclerView

Use RecyclerView for efficient presentation of scrollable collections.

Rules:

- Use ViewHolder patterns correctly.
- Keep Adapter responsibilities focused on displaying data.
- Avoid business operations inside Adapter classes.
- Use stable item identity when appropriate.
- Prefer DiffUtil or ListAdapter for efficient updates when suitable.
- Avoid recreating the entire dataset when only a small portion changes.
- Handle empty, loading, and error states.
- Avoid retaining Activity or Fragment references unnecessarily.
- Keep item layouts lightweight.

Do not perform database or network operations directly inside Adapter binding methods.

## 6. Navigation

- Follow the existing navigation architecture.
- Keep navigation decisions outside domain business logic.
- Pass only the data required by the destination.
- Avoid passing large objects between screens.
- Use stable identifiers to retrieve complex data when appropriate.
- Handle navigation state and back-stack behavior correctly.
- Avoid direct dependencies on internal implementation details of other Features.
- Prevent duplicate navigation caused by repeated events or callbacks.

Do not introduce a new navigation framework without checking the existing implementation.

## 7. UI State and Lifecycle

- Keep UI state separate from View instances.
- Use the project's established state-management approach.
- Observe lifecycle-aware data sources with the appropriate LifecycleOwner.
- Avoid updating destroyed views.
- Handle loading, success, empty, and error states explicitly.
- Restore necessary UI state after configuration changes when appropriate.
- Avoid starting duplicate operations during lifecycle transitions.
- Cancel or invalidate operations when their results are no longer relevant.

Do not assume that an Activity or Fragment remains alive while asynchronous operations execute.

## 8. Background Work

Choose background execution according to the task requirements.

- Use WorkManager for deferrable and persistent background work.
- Use appropriate lifecycle-aware execution for screen-scoped operations.
- Avoid blocking the main thread.
- Respect Android background execution restrictions.
- Handle retries and failures explicitly.
- Make persistent work safe against process termination.
- Avoid scheduling duplicate work unnecessarily.

Background synchronization must not depend on a screen remaining open.

## 9. Permissions and Device Capabilities

Before accessing protected device capabilities:

- Check the required permission.
- Request runtime permissions when required.
- Handle permission denial gracefully.
- Do not assume permission is permanently granted.
- Avoid requesting unrelated permissions.
- Explain the purpose of sensitive permissions when appropriate.
- Handle devices where a required capability is unavailable.

Device capabilities include:

- Location
- Camera
- Sensors
- Notifications
- Storage
- Network connectivity

Access device capabilities through the appropriate infrastructure boundary rather than embedding platform operations into business logic.

## 10. Location and Sensors

- Respect Android location and sensor permission requirements.
- Avoid unnecessary continuous location tracking.
- Use the required accuracy and update frequency for the task.
- Stop location and sensor updates when they are no longer needed.
- Handle unavailable or disabled device capabilities.
- Consider battery consumption.
- Handle missing, delayed, or inaccurate sensor data.
- Avoid assuming that device sensor hardware is available.

## 11. Notifications

- Follow Android notification permission requirements.
- Create and maintain appropriate notification channels.
- Use appropriate notification priorities.
- Avoid exposing sensitive user information in notification content.
- Handle notification taps and navigation correctly.
- Avoid creating duplicate notifications unnecessarily.

## 12. Configuration and Manifest

- Keep AndroidManifest.xml declarations minimal and task-specific.
- Declare only required permissions, components, and capabilities.
- Use appropriate exported settings for components.
- Avoid unnecessary intent filters.
- Respect Android SDK and target SDK requirements.
- Keep configuration values in appropriate resources or build configuration.
- Do not hardcode environment-specific endpoints or secrets.

Review manifest changes carefully because they can affect application behavior and security.

## 13. Offline-first UI Behavior

For features that support offline operation:

- Make local data available without requiring network access.
- Clearly represent pending and synchronization states when relevant.
- Do not block user interaction while waiting for network synchronization.
- Display recoverable errors appropriately.
- Avoid duplicate submissions caused by retries or repeated user actions.
- Keep synchronization independent of screen lifecycle.

The UI should reflect the actual state of local operations and synchronization.

## 14. Accessibility and Localization

- Use string resources for user-visible text.
- Support localization and right-to-left layouts.
- Avoid assuming that text is always left-to-right.
- Use start/end layout attributes instead of left/right where appropriate.
- Provide meaningful accessibility descriptions.
- Ensure interactive elements are accessible.
- Avoid relying exclusively on color to communicate state.
- Support dynamic text sizes where practical.

## 15. Resource Management

- Release resources according to their lifecycle.
- Avoid leaking Context, Views, listeners, or callbacks.
- Register and unregister listeners at appropriate lifecycle boundaries; do not keep static references to Activities, Fragments, Views, or Contexts.
- Use application context only when an Activity context is not required.
- Avoid unnecessary bitmap allocations.
- Use appropriate image loading and caching mechanisms.
- Avoid loading large resources on the main thread.
- Handle configuration changes without unnecessary resource recreation.
- Avoid keeping references to destroyed Activities or Fragments.
