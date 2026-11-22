# Yucca Copilot Instructions

## Minimum Context, Maximum Effectiveness

- Identify the task type, affected files and modules before inspecting; use targeted searches and direct dependencies. Scan broadly only when justified.
- Load applicable scoped instructions, select only useful skills and specialists, and consult architecture documentation or ADRs only when needed. References to instructions do not automatically load them.
- For changes to module boundaries, shared contracts or dependency direction, explicitly load `.github/instructions/architecture.instructions.md` if it is not already attached by a matching build file.
- Do not repeat established analysis or transfer full conversation histories. Delegate with the task, expected outcome, relevant files, constraints and validation.

## Development and Completion

- Inspect the actual implementation; do not assume the target architecture is already implemented. Follow existing conventions and architecture, reuse components, and keep changes focused and incremental.
- Preserve public APIs and behavior unless requested; avoid unrelated refactoring, unnecessary modules, dependencies and abstractions. Ask when an unresolved requirement could materially affect the result.
- Use specialists when their expertise or independent validation adds value; do not involve every agent or force every task through every stage. Handle straightforward work directly when permitted by the active agent's tools; otherwise delegate implementation to the appropriate specialist.
- Add or update tests for changed behavior as appropriate. Run relevant focused validation, report actual results and limitations, and never claim an unexecuted check passed.