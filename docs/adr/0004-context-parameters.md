# ADR-0004: Kotlin Context Parameters for DSL Ergonomics

## Status

Accepted

## Context

Question-registration functions (e.g., `askPetName()`) need access to both the `GOAPPlannerBuilder` and the `GoalOrientedProcessor`. Passing these explicitly as parameters clutters the API and reduces readability of the planner DSL.

## Decision

Use Kotlin's experimental context parameters (`-Xcontext-parameters`) to thread `GOAPPlannerBuilder<B>` and `GoalOrientedProcessor<B>` through the DSL without explicit parameter passing. Also use `Raise<InvalidResponse>` as a context parameter at the service boundary for error propagation.

## Consequences

- Clean DSL syntax: `askPetName()` instead of `askPetName(builder, processor)`
- Error propagation via `Raise` allows `either { }` blocks at the call site
- Requires `-Xcontext-parameters` compiler flag (experimental in Kotlin 2.2.0)
- IDE support for context parameters is still maturing
- Upgrading Kotlin versions may require adjustments if the feature API changes
