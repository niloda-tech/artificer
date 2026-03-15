# ADR-0009: Graceful Degradation with Unresolvable Fields

## Status

Accepted

## Context

During intake, a user may be unable or unwilling to provide a valid value for a field even after multiple clarification attempts. The system must decide whether to fail the entire intake or continue without that field.

## Decision

Track unresolvable fields in the builder via `unresolvableFields: List<String>`. The `isComplete()` method treats a field as satisfied if it is either filled or listed as unresolvable. After 3 failed clarification attempts, `Clarify` marks the field as unresolvable and the GOAP engine moves to the next action.

## Consequences

- Intake always completes — no hard failures from user input issues
- Downstream consumers must check for missing fields rather than assuming completeness
- `build()` will throw `IllegalStateException` if called on a builder with unresolved required fields that aren't in the unresolvable list
- The threshold (3 attempts) is hardcoded in the `Clarify` strategy
