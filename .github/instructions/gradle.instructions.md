---
name: Yucca Gradle Guidelines
description: Gradle build configuration, dependency management, and module configuration rules for Yucca.
applyTo: "**/*.gradle,**/*.gradle.kts,**/gradle.properties,**/gradle/libs.versions.toml,**/gradle-wrapper.properties"
---

# Yucca Gradle Guidelines

## 1. General Principles

- Follow the existing Gradle configuration and conventions.
- Prefer simple and maintainable build configurations.
- Avoid unnecessary build logic and custom plugins.
- Keep build configuration consistent across modules.
- Do not modify unrelated build files.
- Verify existing Gradle and Android Gradle Plugin versions before making changes.
- Prefer incremental configuration changes over build system restructuring.

Do not assume that a particular Gradle feature or plugin is available without checking the project configuration.

## 2. Gradle and Android Plugin Compatibility

Before changing build configuration:

- Inspect the Gradle Wrapper version.
- Inspect the Android Gradle Plugin version.
- Check the configured JDK requirements.
- Check Android SDK and build tools configuration.
- Verify compatibility between Gradle, AGP, JDK, and installed dependencies.

Rules:

- Do not upgrade Gradle or AGP as part of an unrelated task.
- Do not use Gradle APIs that are incompatible with the configured version.
- Preserve the existing build environment unless a change is explicitly required.
- Document and validate necessary toolchain upgrades.

## 3. Module Configuration

- Follow the existing module naming and directory conventions.
- Keep module configuration focused on the module's responsibilities.
- Register new modules in the appropriate settings file.
- Avoid creating modules without a clear architectural purpose.
- Configure only the plugins and dependencies required by each module.
- Avoid unnecessary configuration duplication.

When introducing a module:

1. Verify that the module is required.
2. Identify its architectural responsibility.
3. Create the minimum required build configuration.
4. Register it in the appropriate Gradle settings.
5. Add only necessary dependencies.
6. Verify that existing modules still build correctly.

Do not create all proposed architectural modules automatically.

## 4. Dependency Management

- Reuse dependencies already available in the project.
- Avoid introducing duplicate libraries with overlapping responsibilities.
- Prefer stable and compatible dependency versions.
- Avoid dynamic dependency versions such as `1.+` or `latest.release`.
- Do not add dependencies without a clear technical reason.
- Remove unused dependencies only when their removal is within the task scope.
- Avoid unnecessary transitive dependency exposure.

Use the existing dependency management mechanism.

If a version catalog exists, prefer managing dependency versions through it.

Do not introduce a version catalog solely for a small dependency change without considering the existing project conventions.

## 5. Dependency Scope

Choose dependency configurations according to their intended usage.

Examples:

- `implementation`: Internal production dependencies.
- `api`: Dependencies that must be exposed through a module's public API.
- `compileOnly`: Dependencies required for compilation but not packaged.
- `runtimeOnly`: Dependencies required only at runtime.
- `testImplementation`: Unit test dependencies.
- `androidTestImplementation`: Instrumentation test dependencies.

Rules:

- Prefer `implementation` over `api`.
- Use `api` only when consumers genuinely need the dependency on their compile classpath.
- Keep test dependencies out of production configurations.
- Avoid exposing internal implementation details through public dependency configurations.

## 6. Build Configuration

- Keep shared build settings centralized when appropriate.
- Avoid duplicating configuration across modules.
- Use project properties for reusable configuration values.
- Avoid hardcoded environment-specific values.
- Keep secrets outside source-controlled build files.
- Use appropriate build types and product flavors only when required.
- Preserve existing build variants unless explicitly requested otherwise.

Do not introduce custom Gradle tasks when standard Gradle or Android Gradle Plugin functionality is sufficient.

## 7. Build Types and Environments

When configuring different environments:

- Separate development, testing, and production configuration.
- Avoid embedding credentials or private keys in build configuration.
- Keep environment-specific endpoints configurable.
- Ensure production builds do not accidentally use development settings.
- Avoid unnecessary duplication between build variants.

Verify the effective configuration for the affected build variant.

## 8. Build Performance

- Avoid unnecessary Gradle configuration work.
- Prefer incremental build-compatible changes.
- Avoid disabling Gradle caching without a demonstrated reason.
- Avoid unnecessary custom tasks.
- Keep dependency graphs manageable.
- Avoid forcing dependency resolution during configuration.
- Do not introduce configuration-time network operations.
- Preserve existing build caching and parallel execution settings unless there is a clear reason to change them.

Do not optimize build performance by introducing complexity without measurable benefit.

## 9. Gradle Properties and Wrapper

- Preserve the existing Gradle Wrapper.
- Do not replace wrapper scripts with locally installed Gradle commands.
- Modify `gradle.properties` only when required.
- Avoid machine-specific absolute paths.
- Do not commit local credentials or environment-specific configuration.
- Keep memory and daemon settings appropriate for the project.

When changing the Gradle Wrapper version, update and validate the wrapper files consistently.

## 10. Android Build Configuration

When working with Android modules:

- Respect the configured `compileSdk`.
- Respect the configured `minSdk`.
- Respect the configured `targetSdk`.
- Keep namespace declarations consistent.
- Configure Android-specific plugins only where required.
- Avoid unnecessary build features.
- Ensure library and application modules use appropriate plugin types.
- Verify manifest and resource processing after configuration changes.

Do not increase SDK levels without considering compatibility implications.

## 11. Testing and Build Validation

After changing Gradle configuration:

- Run the narrowest relevant Gradle validation first.
- Verify dependency resolution.
- Build affected modules.
- Run relevant tests when appropriate.
- Verify that dependent modules still compile.
- Report build failures accurately.

Do not claim successful validation unless the commands completed successfully.

Do not run expensive full-project builds when a focused validation is sufficient, unless the task requires full validation.

## 12. Dependency and Plugin Upgrades

Before upgrading a dependency or plugin:

1. Identify the current version.
2. Check compatibility requirements.
3. Identify affected modules.
4. Review relevant breaking changes when necessary.
5. Update the smallest required scope.
6. Run relevant build and tests.

Do not upgrade unrelated dependencies as part of a feature implementation.

Avoid changing multiple major dependency versions simultaneously unless necessary.
