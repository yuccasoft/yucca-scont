# Map Architecture

## Components

Explore's native map is isolated under `app/src/main/java/com/yuccasoft/yuccascont/feature/explore/presentation/map`:

- `MapConfiguration` owns the initial camera, zoom limits, and raster style construction.
- `MapProvider` describes the tile template, attribution text/link, tile size, and maximum zoom. `OpenStreetMapProvider` is the current implementation.
- `ExploreMapController` initializes MapLibre, applies the style and camera, handles retry/errors, and forwards MapView lifecycle events.
- `MapLocationController` requests foreground location updates only after permission is granted and removes the listener when Explore stops.
- `MapMarkerManager` owns event and user-location markers independently of screen UI and event data retrieval.

The app uses MapLibre Android SDK `13.5.4` with its official OpenGL artifact. The generic Vulkan artifact marks Vulkan as a required device feature; selecting OpenGL preserves the existing `minSdk 23` device range.

Explore constructs the MapView only after MapLibre is initialized. The Fragment forwards `onCreate`, `onStart`, `onResume`, `onPause`, `onStop`, `onDestroyView`, `onLowMemory`, and `onSaveInstanceState` to the map controller. Destroying a Fragment view destroys that MapView; a recreated view gets one fresh instance.

The map uses a local raster style, so no remote style document or provider credentials are required. Provider URL and attribution are supplied by the provider implementation, not spread through the Explore layout. A future vector provider can supply a corresponding style-generation implementation while keeping the UI and location controls unchanged.

Map initialization and loading errors are represented in Explore with a retry action. The map can be created without location permission or an enabled location service. Location is requested only from the location button; approximate and precise grants are accepted. The first successful location fix centers the camera once, and later fixes update the user marker without overriding manual panning. The location button returns to the last known/current fix.

`MapMarkerManager.EventMarker` carries an event ID, event type, coordinates, optional bitmap icon, and color. The manager supports add, update, removal, clearing, and a selection callback. Event APIs and persistence are intentionally outside this integration.

## Extending Providers

Implement `MapProvider` and supply its tile URL template, attribution, attribution URL, tile size, and zoom limit. Keep provider-specific credentials out of source code. If a replacement uses vector tiles or requires a style URL, extend `MapConfiguration` to provide that style while leaving `ExploreFragment` independent of the source. Offline maps require a provider and licensing terms that explicitly permit offline use; they are not implemented here.