# Business Community

The Business section is the app's initial Community Management entry point. `BusinessViewModel` reads a `CommunitySummary` from `MockCommunityRepository`; its stable ID, display name, description, optional future logo URL, and local fallback drawable are independent from the view. No community APIs, membership controls, event subscriptions, or synchronization are implemented.

The Business layout includes the community header, a compact summary card, and the explanatory visibility card with a button to the existing Profile layout. The notification bell opens a local empty state. Profile and Notifications are child views inside the Business content host: the Business ScrollView remains attached and retains its state while either child is displayed. Back or the child toolbar returns to Business. This child navigation does not replace the MainActivity, shared Bottom Sheet, MapView, or map camera.

The app's existing Android notification classes serve security alerts and deep links; they are not a user-facing community notification feed. The Business Notifications placeholder is separate and currently has no backend or push-notification integration.
