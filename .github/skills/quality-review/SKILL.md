---
name: quality-review
description: Guides focused code reviews, test planning, regression detection, and implementation validation in Yucca. Use when reviewing completed changes or validating feature quality.
---

# Quality Review

Use for a requested review, feature validation, regression analysis or test coverage assessment. This workflow does not require a named agent.

1. Identify acceptance criteria, compatibility and failure scenarios. Inspect the change or diff, direct dependencies and existing tests.
2. Review relevant correctness, lifecycle, resource, threading, error handling, security, architecture and compatibility risks. Distinguish introduced defects from pre-existing issues and unverified assumptions.
3. Select focused unit tests for logic, mapping and state; Android tests for framework, UI, navigation, lifecycle and permissions; integration tests for data sources, networking and synchronization. Check affected regression scenarios, build, resources, manifest and lint where appropriate.
4. Report actionable findings with severity, file and location, observed versus expected behavior and reproduction when possible. Include actual checks and results, coverage gaps and a readiness recommendation. Escalate architectural or security concerns when relevant.