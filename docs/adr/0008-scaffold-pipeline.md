# ADR-0008: Scaffold Pipeline for Domain Replication

## Status

Accepted

## Context

Adding a new intake domain (e.g., vehicle, agent) requires creating ~8 files following the same architectural patterns: model, service, planner config, question handlers, goal, and properties. Manual creation is tedious and risks inconsistency.

## Decision

Build a two-step scaffold pipeline as a separate Gradle subproject:
1. **`init-spec`** — parses a `.kts` file containing a data class, infers field types, and emits a JSON `IntakeSpec` with sensible validator defaults
2. **`scaffold`** — reads the spec and generates all required files, printing the `Main.kt` wiring snippet for manual integration

## Consequences

- New domains can be scaffolded in seconds from a single data class definition
- Architectural patterns are enforced consistently across all domains
- Validator defaults are inferred by type (`requireNonBlank` for strings, `parsing` for numerics)
- The scaffold output requires a manual wiring step in `Main.kt`
- Generator templates must be updated if the architectural patterns evolve
