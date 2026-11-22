---
name: android-feature
description: Provides a focused workflow for implementing native Android features using Java and existing project UI conventions. Use when developing or modifying Activities, Fragments, Views, RecyclerViews, navigation, or Android lifecycle behavior.
---

# Android Feature Development

Use for a focused screen, component, navigation, UI state, lifecycle or Android capability change; not backend-only work.

1. Identify the entry point, owning component, relevant layout and resources, and a nearby example. Trace navigation and existing state/data ownership.
2. Define relevant interactions, navigation and back behavior, data, loading, empty, success and error states. Handle invalid or unavailable actions and prevent unintended duplicates where necessary.
3. Implement with existing UI, navigation and data-access patterns. Account for lifecycle transitions and obsolete asynchronous results; avoid introducing irrelevant states or a second navigation system.
4. Validate requested interactions, back navigation, relevant lifecycle transitions, empty and failure states, resources, affected module build and available focused tests. Seek backend or architecture expertise only when contracts or boundaries require it.