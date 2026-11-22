---
name: feature-development
description: Guides the implementation of a new Yucca feature from task analysis to focused validation. Use when adding or extending an application feature.
---

# Feature Development

Use for an end-to-end feature spanning multiple concerns; for a focused UI, backend, architecture or review task, use the corresponding specialized workflow instead. This procedure works with any agent that has the necessary tools; delegation is optional.

1. Establish requested behavior, acceptance criteria, compatibility constraints and affected components. Clarify missing requirements that prevent a correct implementation.
2. Inspect existing implementation and tests. Identify required UI states, data flow, errors, offline behavior and contracts only where relevant. Check whether module boundaries or shared contracts need an architectural decision.
3. Implement the smallest complete change using existing patterns. For substantial architectural, backend or security concerns, seek the relevant expertise; do not make those reviews mandatory for unrelated features.
4. Verify acceptance criteria, relevant failure and lifecycle cases, regressions, tests and affected module builds as appropriate. Independent quality review is useful when risk or the request justifies it.