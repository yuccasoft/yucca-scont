---
name: Yucca Architecture Guidelines
description: Essential architecture constraints for changes to project structure, module boundaries, and dependencies.
applyTo: "**/settings.gradle,**/settings.gradle.kts,**/build.gradle,**/build.gradle.kts"
---

# Architecture Guidelines

## 1. Core Principles

Yucca follows these architectural principles:

- Modular Monolith
- Clean Architecture
- Feature-Based Organization
- Dependency Inversion
- Offline-First where required
- Event-Driven Communication where appropriate

These principles describe the target architecture, not necessarily the current implementation.

Always inspect the existing project before making architectural changes.

## 2. Architecture Boundaries

The target architecture has five logical layers:

| Layer | Responsibility |
|---|---|
| App | Application startup, composition, and global coordination |
| Feature | User-facing features and presentation |
| Domain | Business rules, entities, use cases, and contracts |
| Data | Repository implementations and data sources |
| Core | Shared technical infrastructure |

Do not create all these layers or modules automatically. Introduce them incrementally when justified by actual requirements.

## 3. Dependency Rules

Respect the following dependency constraints:

- App coordinates application components.
- Feature may depend on Domain and required Core components.
- Data implements Domain contracts.
- Domain must not depend on Android UI, Feature, or Data implementations.
- Feature modules must not depend on the internal implementation of other features.
- Core must not depend on business-specific modules.
- Dependencies must not form cycles.
- Data access must be exposed through appropriate contracts when required by the architecture.

Dependencies must point toward stable business abstractions rather than implementation details.

## 4. Feature Isolation

- Organize functionality around business capabilities.
- Keep feature-specific UI and implementation details inside their feature boundaries.
- Share functionality only when it represents a genuine common responsibility.
- Prefer explicit contracts for communication between independent features.
- Do not introduce a global event bus or shared abstraction without a concrete requirement.

## 5. Domain and Data Separation

- Keep business rules independent of Android framework and infrastructure details.
- Put repository contracts in the appropriate business layer.
- Keep repository implementations and data sources in the Data layer.
- Do not expose database entities or network DTOs as domain models when their responsibilities differ.
- Introduce use cases when they represent meaningful business operations, not merely to add another abstraction.

## 6. Offline-First and Synchronization

Apply offline-first architecture only to features that require it.

When applicable:

- Persist necessary data locally.
- Track synchronization state.
- Handle pending operations and retries.
- Use WorkManager for appropriate persistent background work.
- Keep UI behavior independent of network availability.

Do not introduce synchronization infrastructure into unrelated features.

## 7. Architectural Change Policy

Before changing module boundaries, dependencies, or shared contracts:

1. Inspect the affected modules and their direct dependencies.
2. Identify existing conventions and compatibility constraints.
3. Prefer the smallest change that satisfies the requirement.
4. Avoid unrelated refactoring and unnecessary module creation.
5. Preserve existing public APIs unless a change is explicitly required.

Document significant and lasting architectural decisions as ADRs under:

`docs/architecture/decisions/`

For architectural analysis or design, consider the `architecture-review` skill. Load this instruction explicitly for architectural changes outside its build-file glob; mentioning it does not attach it automatically. Consult `docs/architecture/README.md` and applicable ADRs as needed.