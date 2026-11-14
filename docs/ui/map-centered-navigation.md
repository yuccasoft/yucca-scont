# Map-Centered Navigation

## Screen Structure

`MainActivity` owns a single `CoordinatorLayout`. A native MapLibre `MapView` fills its map container; map controls and OSM attribution are overlays. One persistent Material `BottomSheetBehavior` hosts the active section content. The four-item, icon-only `BottomNavigationView` stays attached to the bottom edge above system navigation.

The sheet has a drag handle and selected-section title. It supports collapsed, half-expanded, and expanded states, and its content area uses nested scrolling. The initial Explore state is collapsed with a 190dp peek so the map remains prominent. Expanded state fills the area from the status-bar inset down to the persistent bottom navigation. The current-location button stays at the lower-right of the exposed map when the sheet is collapsed and moves underneath it when the sheet expands. OSM attribution remains as a compact overlay above the sheet and below the navigation bar.

## Section Switching

`MainSection` is the selected-section model. `MainNavigationController` maps the four menu items to Explore, Profile, Contribute, and Business. `MainBottomSheetController` inflates a section layout into the same content host with a short fade transition. It does not replace the sheet or touch the map view. The Activity saves the selected section and stable sheet state across recreation.

The existing Security screen is available from Profile and security notifications as a temporary detail in the sheet's fragment host. It does not replace the Activity or its map. Back closes that detail first.

## Map Lifecycle

`MainActivity` creates and initializes one `MapView` when the screen is created, forwards Activity lifecycle and saved-state events to `ExploreMapController`, and destroys the map only with the Activity. Selecting any of the four sections only replaces sheet content, preserving the live map, camera, zoom, and rotation.

## Back and Insets

Back collapses an expanded/half-expanded sheet, returns a non-Explore selection to Explore, then follows normal Activity back behavior. The root coordinator fits within system bars, the bottom navigation remains a separate bottom-aligned sibling of the sheet, and the sheet reserves bottom space for it. Navigation titles remain available to accessibility services while `labelVisibilityMode="unlabeled"` hides visible labels.