# ADR-0006: Custom BDD Pipeline Over Cucumber

## Status

Accepted

## Context

Acceptance tests are specified in Given/When/Then format. Standard BDD frameworks like Cucumber provide step definitions and test runners but add runtime dependencies and require glue code that maps natural language to test logic.

## Decision

Build a custom two-stage pipeline:
1. **Parser** (`parser.main.kts`) — reads `.gwt` spec files, extracts parameters and classifies directives into semantic types, emits JSON IR
2. **Generator** (`generator.main.kts`) — pattern-matches on directive types and generates Kotlin/JUnit 5 test files that directly call `Validator`, `Field`, `PetBuilder`, and related internals

`fromPrompt` validators are replaced with deterministic `matching` validators in generated tests so no LLM calls occur during testing.

The pipeline is managed through the **ATDD Claude Code plugin**, which provides skills for the full Acceptance Test Driven Development workflow: spec writing and review (`/atdd`), spec quality auditing (`/spec-check`), pipeline generation (`pipeline-builder`), mutation testing (`/atdd-mutate`, `/kill-mutants`), and team-based orchestration (`/atdd-team`). The plugin enforces the discipline of writing Given/When/Then specs before code and maintains two test streams (acceptance + unit).

## Consequences

- No runtime BDD framework dependency — tests are plain JUnit 5
- Generated tests call internals directly, providing precise coverage
- Test names encode spec file and line number for traceability back to specs
- The generator must be updated when new directive patterns are introduced
- Spec authors must follow the parser's expected syntax conventions
- The `run-acceptance-tests.sh` script includes a freshness check to skip unnecessary regeneration
- The ATDD plugin automates spec review, pipeline generation, and mutation testing, reducing manual overhead in maintaining the pipeline
