# Contribute

## Screen Composition

The Contribute section is inflated into the existing map-centered Activity's shared Bottom Sheet. Its outer content is a vertical `NestedScrollView`; the contributor summary and mission card are compact Material surfaces, while the event action catalog is a horizontal `RecyclerView`. Both embedded RecyclerViews disable nested vertical scrolling so the sheet's vertical scroll surface owns mission/content scrolling and horizontal swipes remain local to the action list. Selecting Contribute does not reinitialize or move the MapLibre view.

The contributor summary shows a fallback profile name, level/rank, next-goal text, progress, and circular local avatar. `ContributorSummary` includes an optional avatar URL for a future image source; no authentication or image/network service is introduced now.

## Action Catalog

`ContributionAction` is the action presentation model. `ContributionActionRepository` supplies the initial Traffic, Discount, Incident, Weather, Event, and More catalog. `withFixedMoreAction` normalizes future catalog input by dropping any server-provided More row, sorting regular actions, and appending the local fixed More action last.

The horizontal RecyclerView adapter displays icon/title actions and accessible descriptions. Selecting a regular action shows a clearly identified placeholder dialog. More opens a separate dialog containing additional mock categories; selecting one also displays the placeholder. No event submission is performed.

## Missions and State

`ContributorMission` contains a stable ID, localized title resource, icon, completed/total steps, and completion state. The mock `ContributorMissionRepository` provides exactly three missions. `ContributorMissionAdapter` renders localized step counts, constrained title width, and dividers. The empty state is shown when a future repository returns no missions.

`ContributeViewModel` exposes a `LiveData<ContributeUiState>` with loading, content, and error states. It uses local repositories only. `ContributeSheetController` binds that state and removes its observer when the shared sheet switches away from Contribute; the Activity-scoped ViewModel retains state between visits. Replace these repositories with API-backed implementations later without changing the map or sheet navigation.