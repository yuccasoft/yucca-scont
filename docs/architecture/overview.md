# Application Architecture

## Startup and Navigation

`StartupActivity` runs `SecurityInitializer` asynchronously. On success it resolves prior security errors and opens `MainActivity`. On failure it persists a user-safe error, attempts a notification, and still opens `MainActivity`; security-dependent operations remain unavailable until the service reaches `READY`.

`MainActivity` hosts two primary destinations:

- **Explore**: the default home destination, with a map surface, foreground location controls, and an event-creation placeholder.
- **Security**: device identity, certificate, service status, error details, and safe retry/validation actions.

The bottom navigation switches between Explore and Security. The notification's explicit `PendingIntent` opens `MainActivity` with a typed error-ID extra; `singleTop` and clear-top flags reuse the existing application task when possible.

## Map Provider Boundary

Explore renders a native MapLibre `MapView`. `MapConfiguration` creates the active raster style from a `MapProvider`, while `MapLocationController` and `MapMarkerManager` remain separate from rendering and event retrieval. The initial provider uses OpenStreetMap's public raster tiles; see [Map Architecture](../maps/architecture.md) and [OpenStreetMap usage](../maps/openstreetmap.md).

Location permission is optional and requested only after the user taps the location control. Only foreground coarse and fine permissions are declared. Background location, event retrieval, geocoding, routing, and offline downloads are not implemented.

## Security Error Boundary

`SecurityErrorRepository` persists errors independently of notification delivery. `SecurityNotificationManager` only reads records and posts/cancels notifications; it has no access to the Keystore or cryptographic operations. See [Security Management](../security/security-management.md) for record, notification, and recovery details.