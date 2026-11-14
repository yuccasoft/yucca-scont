# Explore Events

## Feed

Explore is the default content of the existing shared Bottom Sheet. `ExploreSheetController` owns one vertically scrolling `RecyclerView` composed from a one-row header adapter and an event `ListAdapter`; opening an event hides that view and shows a details view in the sibling container. Returning from details reveals the same Feed view and adapter, preserving its scroll position. The primary RecyclerView remains virtualized and participates in the Bottom Sheet's nested scrolling. Neither transition touches the Activity-owned MapLibre `MapView` or camera.

`ExploreViewModel` reads from `ExploreEventRepository`. The current `MockExploreEventRepository` supplies six approved sample events and one pending sample; only approved records are returned. `ExploreEventAdapter` uses `ListAdapter` and `DiffUtil`, renders a large 16:9-style local vector illustration with `centerCrop`, title, category, ranking, and a short description. The local illustrations are deterministic and require no image network client. `imageUrl` remains available on the model for a future image provider.

## Event Details and Messages

Selecting a card shows its full description, category, ranking, report date/time, image, message list, and composer in the same Explore content view. The existing `EventMessage`/`MessageContent` models are reused. `MockEventDetailsRepository` provides several category-specific initial messages and stores local additions for the process lifetime. Empty messages are rejected and a successful local add clears the composer and scrolls the outer details scroll area to the newest entry.

The details page uses one outer vertical `NestedScrollView`; its message RecyclerView disables nested vertical scrolling and measures its small mock conversation inside that scroll surface. The composer remains anchored below the scroll area, with `adjustResize` enabled for the keyboard. Back hides details and restores the retained Feed rather than reloading it.

## Backend Boundary

The app currently has no Explore events API or ranking service. Replace the mock repositories with remote implementations when the backend contract is available. The UI does not calculate rankings, approve events, paginate, filter, or synchronize map markers.