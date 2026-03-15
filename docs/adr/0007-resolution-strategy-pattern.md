# ADR-0007: Resolution Strategy Pattern

## Status

Accepted

## Context

When a user provides an invalid response, the system needs a strategy for recovery. This could be hardcoded into the validation flow, but different fields or domains might want different recovery behaviors (retry with clarification, skip, use a default value).

## Decision

Define `ResolutionStrategy<T, P>` as a separate interface from `Validator`. The primary implementation, `Clarify`, rephrases the question via `ClarificationAgent` and retries validation up to 3 times. After exhausting attempts, it marks the field as unresolvable via `builder.unresolvable(fieldName)`.

## Consequences

- Validation and error recovery are independently configurable
- Alternative strategies (skip, default, escalate) can be added without modifying validators
- The `Clarify` strategy provides graceful degradation — intake continues even if a field can't be collected
- `unresolvableFields` in the builder means `build()` will throw if called on an incomplete record without checking `isComplete()` first
