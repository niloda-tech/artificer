# ADR-0001: GOAP Over Scripted Flows

## Status

Accepted

## Context

The intake agent needs to collect multiple fields from a user in a conversational flow. The simplest approach is a hardcoded sequence of questions. However, this becomes rigid when fields are optional, pre-filled, or need dynamic reordering based on context.

## Decision

Use Goal-Oriented Action Planning (GOAP) via the Koog Agents framework to drive field collection. Each field is registered as a GOAP action with a precondition (field is null/blank) and a goal condition (all fields complete or unresolvable). The planner autonomously selects which actions to execute.

## Consequences

- Fields can be collected in any order and skipped when pre-filled
- Adding a new field requires only registering a new action — no flow logic changes
- The system gracefully handles partial completion via `unresolvableFields`
- Introduces a dependency on Koog's `GOAPPlanner` API
- LLM overhead for plan generation (planner model call per planning step)
- Debugging plan selection is less transparent than a linear script
