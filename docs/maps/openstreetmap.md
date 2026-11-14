# OpenStreetMap Tiles

## Configuration

The initial map provider is `OpenStreetMapProvider`. It uses the official HTTPS raster endpoint:

```text
https://tile.openstreetmap.org/{z}/{x}/{y}.png
```

The URL is centralized in the provider and inserted into a MapLibre raster style by `MapConfiguration`. The SDK uses its normal resource/tile cache. The app identifies requests with the stable User-Agent `Yuccasoft/1.0 (Android app)` and does not send cache-bypass headers.

The map always displays `© OpenStreetMap contributors` as visible text and links it to the OSM copyright page. The attribution is not hidden by the floating location/event controls or bottom navigation.

## Usage Requirements

The public OSM tile servers are a community-funded, best-effort service, not a production tile CDN or an SLA-backed API. This implementation only requests tiles needed for interactive map viewing. It does not bulk download, prefetch regions, provide offline downloads, or disable normal caching. Do not add any of those behaviors against `tile.openstreetmap.org`.

Review the current [OpenStreetMap tile usage policy](https://operations.osmfoundation.org/policies/tiles/) before release. It requires the exact HTTPS host, visible attribution, a distinct app-identifying User-Agent for native apps, normal caching, and no bulk/offline tile retrieval. Tile access may be restricted if clients ignore the policy.

For sustained production traffic, configure a tile provider whose terms fit the application's usage or run a self-hosted tile service. Change the provider configuration instead of editing the Explore screen. A provider with offline rights is required before implementing offline maps.