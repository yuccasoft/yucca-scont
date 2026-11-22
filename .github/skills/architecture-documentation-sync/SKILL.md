---
name: architecture-documentation-sync
description: Synchronize Yucca architecture documentation with verified implementation and architectural decisions at the end of a development session.
disable-model-invocation: true
argument-hint: Optional notes about the current development session
---
# Architecture Documentation Synchronization

## Objective

Synchronize `docs/architecture/README.md` with the actual, verified architecture and implementation state of the Yucca project.

This workflow is intended to run at the end of a development session.

The README is the primary project context document. It must help a developer or AI assistant understand the current project architecture before starting a new task.

## 1. Inspect Session Changes

Review changes introduced during the current development session.

Use the following sources:

- Git status and relevant Git diffs.
- Actual source code.
- Existing architecture documentation.
- Architectural decisions made during the session.
- Additional session notes supplied by the user, if any.

Identify:

- Added, modified, removed, or replaced modules and components.
- New services, repositories, interfaces, and data models.
- Changes to module boundaries and dependencies.
- Changes to application lifecycle and navigation.
- Changes to state management.
- Changes to authentication, account management, and security.
- Changes to backend integration.
- Changes to persistence and synchronization.
- New architectural constraints and decisions.

Do not scan the entire repository without a specific reason. Start with changed files and follow relevant dependencies only.

## 2. Verify Before Documenting

Use the source code as the primary evidence.

For each important architectural change:

- Inspect the actual implementation.
- Verify the component's responsibility and location.
- Identify its main interfaces and entry points.
- Verify its dependencies and consumers.
- Determine whether the implementation is complete.

Do not infer implementation details from task descriptions, discussions, commit messages, or plans alone.

If a detail cannot be verified, explicitly mark it as `To Be Investigated`.

## 3. Update the Architecture README

Read the existing `docs/architecture/README.md` before editing.

Preserve accurate information and update existing sections instead of appending repetitive descriptions.

The README should cover the following topics where relevant:

1. Project Overview
2. Technology Stack
3. Project Directory and Module Structure
4. Overall Architecture
5. Application Lifecycle and Navigation
6. Core Components and Services
7. Features and Their Responsibilities
8. Data Models and Persistence
9. Authentication and Security
10. Backend Integration
11. Application State Management
12. Inter-Module Dependencies
13. Implementation Status
14. Architectural Decisions and Constraints
15. Development Guidelines

Adapt the structure to the actual project. Do not create empty sections just to preserve this list.

For important architectural components, document:

- Name and source location.
- Responsibility.
- Main interfaces or entry points.
- Dependencies.
- Consumers.
- Implementation status.

Prefer concise descriptions, directory trees, and tables over lengthy generic explanations.

## 4. Distinguish Actual and Planned Functionality

Use these statuses consistently:

- `Implemented`: Functionality is implemented and verified.
- `Partially Implemented`: Some functionality exists, but implementation is incomplete.
- `Planned`: Intended or approved, but not implemented.
- `Deprecated`: Existing functionality that should no longer be used.
- `To Be Investigated`: Implementation or architectural status has not been verified.

The existence of a class or interface alone does not prove that a feature is implemented.

Never document planned functionality as an existing capability.

## 5. Architecture Decision Records

Identify decisions made or confirmed during this session that affect future development.

Create or update an ADR under:

`docs/architecture/decisions/`

An ADR should contain:

- Title
- Status
- Context
- Decision
- Consequences

Create ADRs only for significant architectural decisions.

Do not create ADRs for ordinary implementation details or temporary technical choices.

Before creating an ADR, check whether an existing decision already covers the subject. Update or supersede it when appropriate.

## 6. Documentation and Context Efficiency

The README must provide sufficient architectural understanding without becoming a copy of the source code or other project documentation.

Follow these rules:

- Document architectural facts, not generic programming concepts.
- Avoid duplicating Java, Android, and Gradle coding conventions.
- Do not copy Agent responsibilities or Skill workflows into the README.
- Do not document every class.
- Focus on architectural components, boundaries, and relationships.
- Keep terminology consistent.
- Avoid speculative descriptions.
- Avoid unnecessary documentation files.
- Prefer concise, useful information over exhaustive implementation details.

The objective is:

**Minimum Context, Maximum Architectural Understanding.**

## 7. Scope and Permissions

- Update `docs/architecture/README.md` when meaningful architectural changes require it.
- Create or update ADR files only when justified.
- Do not modify application source code.
- Do not refactor unrelated components.
- Do not modify Copilot instructions, agents, or skills as part of this workflow.
- Do not rewrite accurate documentation unnecessarily.
- Do not change application behavior.

The Orchestrator must respect its available tools and permissions.

If documentation editing requires delegation, delegate the editing task to an appropriate agent that has the required file-editing capability.

Do not claim that documentation was updated unless the file changes were actually made and verified.

## 8. Validation

After editing:

1. Verify all documented paths exist.
2. Verify component and module names against source code.
3. Verify documented dependencies against actual implementation.
4. Verify implementation statuses.
5. Check for contradictory or duplicated descriptions.
6. Check references to other documentation files.
7. Ensure that no planned functionality is described as implemented.
8. Review the final README for clarity and context efficiency.

## 9. No-Change Condition

If the session introduced no meaningful architectural changes:

- Do not modify the README.
- Do not create unnecessary ADRs.
- Report that documentation synchronization was not required.
- Briefly explain why.

A routine UI adjustment, isolated bug fix, or code cleanup does not automatically require architecture documentation changes.

## 10. Final Report

Provide a concise report containing:

1. Whether the README was updated.
2. Which architectural changes were documented.
3. Which sections were modified.
4. Whether any ADRs were created or updated.
5. Which details could not be verified.
6. Any remaining architectural inconsistencies.

Distinguish completed documentation changes from recommendations that still require implementation or user approval.