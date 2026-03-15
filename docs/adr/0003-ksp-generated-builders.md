# ADR-0003: KSP-Generated Builders

## Status

Accepted

## Context

Each domain entity needs a mutable builder with nullable fields, an `isComplete()` check, a `build()` method, and an `unresolvable(fieldName)` method. Writing these by hand is repetitive and error-prone, especially as fields change.

## Decision

Use Kotlin Symbol Processing (KSP) to generate builder classes from `@Builder`-annotated data classes. The processor reads constructor parameters and emits a builder `data class` implementing `Buildable<E, B>` with:
- All fields nullable, defaulting to `null`
- `unresolvableFields: List<String>` for graceful degradation
- `isComplete()` that treats filled or unresolvable fields as satisfied
- `build()` with `checkNotNull` guards
- A `toBuilder()` extension on the target class

## Consequences

- Zero runtime overhead — all generation happens at compile time
- Full IDE support (navigation, autocomplete) on generated code
- `Buildable` contract is always correctly implemented
- Adding a field to the data class automatically updates the builder
- Requires the `builder-annotations` and `builder-processor` subprojects
- KSP adds a build step; incremental compilation mitigates the cost
