# Yucca Architecture

## 1. Purpose

This directory contains the architectural documentation of the Yucca application.

It describes the target architecture, major design decisions, module responsibilities, and architectural constraints.

The documentation complements the development instructions in `.github/instructions/`.

## 2. Architecture Overview

Yucca is a native Android application developed using Java.

The target architecture follows these principles:

- **Modular Monolith:** Organize the application into modules with clear responsibilities.
- **Clean Architecture:** Separate business logic from infrastructure and presentation.
- **Feature-Based Organization:** Group application functionality by business capabilities.
- **Dependency Inversion:** Keep business rules independent of implementation details.
- **Offline-First:** Support local operation and synchronization where required.
- **Event-Driven Communication:** Use events when asynchronous communication between components is appropriate.

These principles describe the target architecture. They do not imply that all corresponding modules or mechanisms already exist.

New development must respect the existing project structure and introduce architectural changes incrementally.

## 3. Architectural Layers

The target architecture is organized into the following logical layers:

| Layer | Responsibility |
|---|---|
| App | Application startup, composition, and global navigation coordination |
| Feature | User-facing application capabilities and presentation |
| Domain | Business entities, rules, use cases, and repository contracts |
| Data | Repository implementations, data sources, and data mapping |
| Core | Reusable technical infrastructure and shared utilities |

### Dependency Direction

The intended dependency direction is:

- App coordinates application components.
- Feature depends on Domain and required Core components.
- Data implements Domain contracts.
- Domain remains independent of Android UI and infrastructure implementations.
- Core must not depend on business-specific Feature or Data implementations.

See `.github/instructions/architecture.instructions.md` for detailed dependency rules.

## 4. Feature Organization

Application functionality should be organized around business capabilities.

Current and planned capability areas include:

- Map
- Explore
- Gamification
- Profile
- Event Registration
- Community
- Notifications

These are conceptual feature areas, not a requirement to create a separate module for each one.

A feature should become an independent module only when its responsibilities, dependencies, or reuse requirements justify that separation.

## 5. Key Architectural Constraints

All development should respect the following constraints:

1. Preserve existing public APIs unless a change is explicitly required and approved.
2. Keep business logic independent of Android UI and infrastructure.
3. Avoid dependencies between feature internals.
4. Use repository contracts to separate business logic from data access.
5. Avoid unnecessary abstractions, modules, and dependencies.
6. Implement offline-first behavior only where required by the feature.
7. Keep architectural changes incremental and compatible with existing functionality.
8. Prefer existing project conventions over introducing new frameworks or patterns without justification.

## 6. Architecture Decisions

Significant architectural decisions must be documented as Architecture Decision Records (ADRs).

ADRs are stored in:

`docs/architecture/decisions/`

Each ADR should explain:

- Context and problem
- Decision
- Alternatives considered
- Consequences
- Status

Create an ADR only when a decision has a meaningful and lasting impact on the architecture.

Do not create ADRs for routine implementation details.

## 7. Related Documentation

| Document | Purpose |
|---|---|
| `.github/copilot-instructions.md` | Global development instructions |
| `.github/instructions/architecture.instructions.md` | Detailed architecture and dependency rules |
| `.github/instructions/java.instructions.md` | Java coding standards |
| `.github/instructions/android.instructions.md` | Android development standards |
| `.github/instructions/gradle.instructions.md` | Gradle and dependency management |
| `.github/agents/` | Specialized development agents |
| `.github/skills/` | Task-specific development workflows |
| `docs/architecture/decisions/` | Architecture Decision Records |

## 8. Documentation Maintenance

Update this documentation when:

- The overall architecture changes.
- Major module responsibilities change.
- Dependency boundaries change.
- A significant architectural decision is approved.

Keep documentation concise and focused.

Do not duplicate implementation details that are already documented in source code or specialized development instructions.