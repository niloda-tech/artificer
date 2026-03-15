# ADR-0002: Either-Based Validation with Fun Interface

## Status

Accepted

## Context

Validators need to signal success or failure with structured error information. Options include throwing exceptions, returning nullable results, or using a sum type.

## Decision

Define `Validator<P>` as a `fun interface` with a single method returning `Either<InvalidResponse, P>` from Arrow Core. Provide factory methods (`requireNonBlank`, `parsing`, `matching`, `oneOf`, `fromPrompt`) for common patterns.

## Consequences

- Validators are composable, independently testable, and never throw
- `Either` forces callers to handle both cases explicitly
- The `fun interface` allows lambda-based validators for one-off cases
- `InvalidResponse(fieldName, reason)` provides structured error context
- Adds Arrow Core as a dependency
- All validation errors flow through the same type, simplifying the resolution strategy layer
