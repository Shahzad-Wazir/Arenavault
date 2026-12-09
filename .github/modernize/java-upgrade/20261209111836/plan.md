# Upgrade Plan: flashvault (20261209111836)

- **Generated**: 2026-12-09 16:48 +05:30
- **HEAD Branch**: N/A
- **HEAD Commit ID**: N/A

## Available Tools

**JDKs**
- JDK 21: not available (baseline will be skipped)
- JDK 25.0.2: `C:\Users\shahz\.jdk\jdk-25\jdk-25.0.2` (installed during setup; used for upgrade and final validation)

**Build Tools**
- Maven Wrapper: 3.10.2 (`mvnw.cmd`; no separate Maven installation required)

> Version control is unavailable because this workspace is not a Git repository; changes will not be version-controlled during this upgrade.

## Guidelines

> Note: You can add any specific guidelines or constraints for the upgrade process here if needed, bullet points are preferred.

## Options

- Working branch: N/A (version control unavailable)
- Run tests before and after the upgrade: true

## Upgrade Goals

- Java runtime/compiler target: 25 (latest LTS, verified against the Oracle Java SE Support Roadmap)

## Technology Stack

| Technology/Dependency | Current | Min Compatible Version | Why Incompatible |
| --------------------- | ------- | ----------------------- | ---------------- |
| Java | 21 | 25 | User requested |
| Spring Boot | 4.1.3 | 4.1.3 | No framework change requested |
| Maven Wrapper | 3.10.2 | 3.9+ recommended | Compatible; no build-tool upgrade required |
| Docker build image | Eclipse Temurin 21 | Eclipse Temurin 25 | Build must compile against the requested runtime |
| Docker runtime image | Eclipse Temurin JRE 21 | Eclipse Temurin JRE 25 | Runtime must match the requested version |

## Derived Upgrades

- Update Docker build/runtime images to Java 25 alongside the Maven compiler target.
- Keep Maven Wrapper 3.10.2 and Spring Boot 4.1.3 unchanged; no compatibility change is required.

## Impact Analysis

### Dependency Changes

| File | Dependency | Current | Action | Target | Reason |
|------|------------|---------|--------|--------|--------|
| `pom.xml` | `java.version` | 21 | upgrade | 25 | Configure the Java compiler/release target |

### Source Code Changes

No source changes identified. Java sources were scanned for JDK-internal APIs, reflective access to JDK internals, and removed JDK modules; none were found.

### Configuration Changes

No application configuration changes identified.

### CI/CD Changes

| File | Location | Current | Required Change |
|------|----------|---------|----------------|
| `Dockerfile` | lines 1 and 7 | Eclipse Temurin 21 build/runtime images | Change both images to Java 25 variants |

No other CI/CD configuration files were present.

### Risks & Warnings

- **Baseline JDK unavailable**: JDK 21 is not installed, so a pre-upgrade baseline cannot be established. **Mitigation**: Validate compilation/tests with installed JDK 25; report the missing baseline.
- **Coverage reporting**: The project has no JaCoCo plugin/report configuration. **Mitigation**: Run Maven `verify` and report test results; do not introduce unrelated coverage tooling for this runtime-only upgrade.
- **Container tag availability**: Tags may differ by platform. **Mitigation**: Confirm both tags and build/run the resulting image.

## Upgrade Steps

- Step 1: Setup Environment
  - **Rationale**: JDK 25 is needed for compilation and runtime verification.
  - **Changes to Make**: Install JDK 25; use the existing Maven Wrapper.
  - **Verification**: List JDKs and run `java -version`; expected JDK 25.

- Step 2: Setup Baseline
  - **Rationale**: Record pre-upgrade results when the configured base JDK is available.
  - **Changes to Make**: None.
  - **Verification**: Skip because JDK 21 is unavailable.

- Step 3: Upgrade Java target and container runtime
  - **Rationale**: Keep compiler, container build, and deployed runtime aligned on Java 25.
  - **Changes to Make**: Apply the Dependency Changes and CI/CD Changes above.
  - **Verification**: `.\mvnw.cmd clean test-compile -q` with JDK 25; build and run the Docker image if Docker is available.

- Step 4: CVE Validation & Fix
  - **Rationale**: Check resolved direct dependencies for known vulnerabilities.
  - **Changes to Make**: Apply minimal compatible updates only if a fixable CVE is reported.
  - **Verification**: Scan direct dependencies; rebuild and rescan if fixes are applied.

- Step 5: Final Validation
  - **Rationale**: Confirm Java 25 compilation and test behavior.
  - **Changes to Make**: Resolve any upgrade-caused failures.
  - **Verification**: `.\mvnw.cmd clean test-compile -q` and `.\mvnw.cmd clean test -q` with JDK 25; expected all tests pass.
