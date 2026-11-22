---
name: architecture-review
description: Reviews architectural impact of Yucca development tasks, evaluates module boundaries and dependencies, and produces concise implementation recommendations. Use when a task may affect architecture, module structure, contracts, or dependency direction.
---

# Architecture Review

Use for module or dependency changes, cross-feature contracts, data boundaries, application-wide navigation or composition, and significant infrastructure decisions; not routine isolated fixes. Explicitly load `.github/instructions/architecture.instructions.md` when relevant, including changes outside its build-file glob.

1. Identify the outcome, affected components and existing behavior. Inspect direct dependencies and only relevant architecture references and ADRs; distinguish actual implementation from target architecture.
2. Evaluate applicable boundaries, dependency direction and cycles, domain/data mappings, communication and offline ownership, sources of truth, retries and conflicts. Consider trust boundaries where relevant.
3. Prefer reuse, then extension, then justified abstractions, modules or infrastructure. Recommend an ADR for a lasting decision, not a routine implementation detail.
4. Produce an actionable decision: affected responsibilities and data flow, contracts and dependencies, implementation steps, compatibility constraints, meaningful risks and focused validation. Seek security or backend expertise when the decision requires it.