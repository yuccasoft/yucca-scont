---
name: Yucca Java Guidelines
description: Java coding standards and implementation rules for the Yucca Android project.
applyTo: "**/*.java"
---

# Yucca Java Coding Guidelines

## 1. General Principles

Follow these principles when writing Java code:

- Write simple, readable, and maintainable code.
- Follow existing project conventions.
- Prefer standard Java and Android APIs over unnecessary third-party libraries.
- Avoid unnecessary abstractions and design patterns.
- Keep classes and methods focused on a single responsibility.
- Avoid unrelated refactoring.
- Prefer explicit and predictable behavior over clever implementations.

Before introducing a new implementation, check whether an existing project component already provides the required functionality.

## 2. Java Compatibility

- Follow the Java version configured in the project.
- Check `sourceCompatibility`, `targetCompatibility`, and Android Gradle configuration before using newer Java language features.
- Do not assume that a Java language feature is supported by the project's Android runtime configuration.
- Consider Android API compatibility when using Java standard library APIs.
- Do not introduce newer language features or APIs without verifying compatibility.

Do not change the project's Java version as part of an unrelated task.

## 3. Naming Conventions

Follow standard Java naming conventions:

| Element | Convention | Example |
|---|---|---|
| Class | PascalCase | `EventRepository` |
| Interface | PascalCase | `LocationProvider` |
| Method | camelCase | `createEvent()` |
| Variable | camelCase | `eventId` |
| Constant | UPPER_SNAKE_CASE | `MAX_RETRY_COUNT` |
| Package | lowercase | `com.yucca.event` |

Additional rules:

- Use meaningful and descriptive names.
- Avoid unexplained abbreviations.
- Prefer domain terminology over generic names.
- Boolean variables should express a condition, such as `isEnabled` or `hasPermission`.
- Avoid names that reveal implementation details when they are not relevant to the caller.

## 4. Classes and Methods

- Keep classes focused and reasonably small.
- Keep methods short and focused.
- Avoid methods with excessive parameters.
- Extract reusable logic only when it improves clarity or maintainability.
- Prefer constructor injection for required dependencies.
- Avoid unnecessary static state.
- Avoid God classes that combine unrelated responsibilities.
- Use interfaces when they provide a meaningful contract or implementation boundary.

Do not create interfaces for every class without a clear requirement.

## 5. Object Design

- Encapsulate internal state.
- Keep fields private unless there is a specific reason otherwise.
- Prefer immutable objects when practical.
- Use `final` for fields and variables that should not be reassigned.
- Avoid exposing mutable internal collections.
- Validate object invariants at appropriate construction or operation boundaries.
- Avoid unnecessary inheritance.
- Prefer composition when it provides clearer object relationships.

Do not introduce mutable global state or uncontrolled singletons.

## 6. Null Safety

- Avoid returning `null` when a meaningful alternative exists.
- Define and document nullability expectations for public methods.
- Validate nullable inputs at appropriate boundaries.
- Do not use null checks as a substitute for clear contracts.
- Avoid deeply nested null-check conditions.
- Use Android or Java nullability annotations when supported by existing project conventions.

Do not assume that Android framework methods always return non-null values.

## 7. Collections and Data Handling

- Use collection interfaces in method parameters and return types when practical.
- Choose collections based on their required behavior.
- Avoid unnecessary collection conversions and copying.
- Do not expose mutable internal collections.
- Use generics to maintain type safety.
- Avoid raw types and unchecked casts.
- Consider collection size and memory usage when processing large datasets.

Do not introduce complex data structures without a demonstrated need.

## 8. Error Handling

- Handle expected failures explicitly.
- Use exceptions for exceptional conditions, not ordinary control flow.
- Do not silently ignore exceptions.
- Avoid catching generic `Exception` unless there is a clear boundary-level reason.
- Preserve the original exception when wrapping or rethrowing errors.
- Provide useful error information without exposing sensitive data.
- Do not use empty catch blocks.
- Avoid using exceptions as a substitute for validation.

For recoverable failures, provide a meaningful result or error state according to the existing project conventions.

## 9. Asynchronous Operations and Thread Safety

- Never perform blocking network, database, or expensive file operations on the Android main thread.
- Keep UI updates on the main thread.
- Use the asynchronous execution mechanism already adopted by the project.
- Avoid introducing a new concurrency framework without justification.
- Handle task cancellation and lifecycle changes where applicable.
- Avoid unmanaged threads and executors.
- Release or shut down resources when their lifecycle ends.
- Protect shared mutable state from concurrent access.
- Avoid blocking the main thread while waiting for asynchronous operations.

Do not assume that asynchronous operations will complete successfully or in the order they were started.

## 11. Logging and Sensitive Data

- Use the project's existing logging mechanism.
- Avoid excessive logging.
- Log useful information for debugging and failure analysis.
- Do not log passwords, tokens, private keys, certificates, or sensitive user data.
- Avoid using `System.out.println()` or `System.err.println()` for application logging.
- Remove temporary debugging output before completing a task.

## 12. Comments and Documentation

- Write comments only when they explain intent, constraints, or non-obvious behavior.
- Prefer clear code over redundant comments.
- Keep comments accurate when implementation changes.
- Use concise English comments and documentation.
- Document public APIs when their behavior or constraints are not self-evident.
- Do not add comments that simply repeat the method or variable name.

## 13. Testing and Maintainability

- Write tests for meaningful business behavior and complex logic.
- Prefer deterministic tests.
- Avoid tests that depend on network availability or external services unless explicitly designed as integration tests.
- Keep test setup focused on the behavior being tested.
- Do not weaken existing tests merely to make an implementation pass.
- Preserve existing behavior unless the task explicitly requires a change.
