# ADR-0005: Role-Differentiated LLM Models

## Status

Accepted

## Context

The system makes LLM calls for four distinct purposes: planning, question formatting, response validation, and clarification. These tasks vary in complexity — planning may benefit from a more capable model, while formatting is straightforward.

## Decision

Configure four independent model slots per domain via `ModelConfig`: planner, formatter, validator, and clarifier. Each slot can reference a different model (e.g., Sonnet for planning, Haiku for formatting). Configuration is driven by per-domain `*-processor.properties` files.

## Consequences

- Fine-grained cost/latency optimization per agent role
- A single domain can mix models (e.g., expensive planner, cheap formatter)
- Configuration complexity increases — four model keys per domain
- The scaffold pipeline defaults all roles to `haiku` (cheapest) as a starting point
- All four models share a single `PromptExecutor` (provider), so cross-provider mixing within one domain is not supported
