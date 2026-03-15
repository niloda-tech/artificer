# Artificer — Architecture

## Overview

Artificer is a conversational intake agent framework that collects structured data through multi-turn conversations. It uses Goal-Oriented Action Planning (GOAP) to autonomously decide which fields to collect and in what order, with LLM-powered question formatting, validation, and clarification.

## System Context

```
User (CLI)
    │
    ▼
┌──────────────────────────────────────────────────┐
│  Clikt CLI                                       │
│  ┌────────────────────────────────────────────┐  │
│  │  IntakeService (per domain)                │  │
│  │  ┌──────────────────────────────────────┐  │  │
│  │  │  GoalOrientedProcessor               │  │  │
│  │  │  ┌────────┐  ┌──────────────────┐   │  │  │
│  │  │  │  GOAP   │  │  LLM Agents      │   │  │  │
│  │  │  │ Planner │  │  - Formatter     │   │  │  │
│  │  │  │         │  │  - Validator      │   │  │  │
│  │  │  │         │  │  - Clarifier      │   │  │  │
│  │  │  └────────┘  └──────────────────┘   │  │  │
│  │  └──────────────────────────────────────┘  │  │
│  └────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────┘
    │                                       │
    ▼                                       ▼
  stdin/stdout                     LLM Provider
  (user I/O)                  (Anthropic/Google/Ollama)
```

## Core Components

### GoalOrientedProcessor

The central orchestrator, generic over a builder type `B`. Holds the four LLM agents, the planner factory, and the agent configuration. Its `run(initialState: B): B` method constructs a GOAP planner, wraps it in a Koog `PlannerAIAgent`, and delegates execution to the planner engine.

The `ask(fieldName, currentState)` method coordinates a single field collection turn: format a personalized question via the formatter agent, present it to the user, and return the raw response.

### GOAP Planner

Each domain defines a planner configuration using Koog's `goap { }` DSL. Actions are registered per field with:
- **Precondition**: `field.isNullOrBlank(field.getValue(builder))` — fires only if the field is still empty
- **Belief update**: returns a builder with a placeholder value (planning-only estimate)
- **Body**: calls `ask()` then validates and resolves the response

A single **goal** fires when `builder.isComplete()` returns true. The GOAP engine selects which actions to execute based on the current state, handles reordering, and terminates when the goal is satisfied.

### Field Abstraction

`Field<T, V>` is a data class providing a uniform interface over entity properties:
- `getValue` / `setValue` — pure functional getter/setter (returns new `T`)
- `isNullOrBlank` — customizable null/empty check (drives GOAP preconditions)
- `on(source).withValue(v)` — produces an updated builder without mutation

Fields drive both GOAP preconditions and question formatting. The `name` property is a human-readable label used in LLM prompts.

### Validation

`Validator<P>` is a `fun interface` returning `Either<InvalidResponse, P>`:

| Factory | Behavior |
|---------|----------|
| `requireNonBlank()` | Rejects null/blank strings |
| `parsing(errorReason, parse)` | Applies a parse function, rejects null results |
| `matching(errorReason, predicate)` | Evaluates a predicate on the trimmed input |
| `oneOf(allowed, ignoreCase)` | Checks membership in a set |
| `fromPrompt(executor, model, prompt)` | LLM-backed validation via `ResponseValidatorAgent` |

Validators are composable and independently testable. They never throw — all errors flow through `Either`.

### Resolution Strategy

`ResolutionStrategy<T, P>` separates the handling of invalid responses from validation. The primary implementation is `Clarify`, which:
1. Calls `ClarificationAgent` to rephrase the question (up to 3 attempts)
2. Re-validates each response with the original `Validator`
3. After exhausting attempts, marks the field as unresolvable via `builder.unresolvable(fieldName)`

This is decoupled from the validator so alternative strategies (skip, use default) can be swapped in.

### LLM Agents

Three thin agent wrappers, each with a focused system prompt:

- **QuestionFormatterAgent** — rewrites a field name + current state into a personalized, friendly question. Used both for initial questions and inside the clarification agent.
- **ClarificationAgent** — wraps a `QuestionFormatterAgent` with the invalid response as additional context. Rephrases the question to help the user provide a valid answer.
- **ResponseValidatorAgent** — evaluates a response against a validation prompt. Returns `VALID` or a clarifying question. Only used by `Validator.fromPrompt()`.

### KSP Builder Generation

The `@Builder` annotation on domain data classes triggers KSP code generation of:
- A builder `data class` with all fields nullable (defaulting to `null`)
- An `unresolvableFields: List<String>` for graceful degradation
- `isComplete()` — true when all fields are filled or unresolvable
- `build()` — constructs the target data class (throws if incomplete)
- `unresolvable(fieldName)` — adds a field to the unresolvable list

This eliminates manual builder maintenance and enforces the `Buildable<E, B>` contract.

## Data Flow — A Complete Intake Turn

```
GOAP Engine
  │ precondition: field is null
  ▼
askField() action body
  │
  ├─► QuestionFormatterAgent ──► LLM ──► personalized question
  │
  ├─► AskUser (stdout/stdin) ──► raw user response
  │
  ├─► Validator.validate(response) ──► Either<InvalidResponse, P>
  │     │
  │     ├─ Right(value) ──► field.on(state).withValue(value) ──► updated builder
  │     │
  │     └─ Left(error) ──► Clarify strategy
  │           │
  │           ├─► ClarificationAgent ──► LLM ──► rephrased question
  │           ├─► AskUser ──► new response
  │           ├─► Validator.validate() ──► retry (up to 3x)
  │           └─► builder.unresolvable(field) if exhausted
  │
  ▼
Updated builder returned to GOAP engine
  │ re-evaluate preconditions
  ▼
Next action or goal satisfied
```

## Multi-Provider LLM Support

The `KoogExecutors` factory maps a provider string (`anthropic`, `google`, `ollama`) to a Koog `PromptExecutor`. The `ModelConfig` holds four distinct `LLModel` references — one per agent role — allowing different models for planning vs. formatting vs. validation vs. clarification.

Each domain has its own `*-processor.properties` file for independent provider/model configuration.

## Domain Scaffolding

New domains are created via the scaffold pipeline:
1. **`init-spec`** — parses a `.kts` file with a data class, infers field types, emits a JSON `IntakeSpec`
2. **`scaffold`** — reads the spec and generates all files: model, service, planner config, questions, goal, and properties

This enforces architectural consistency across domains.

## Acceptance Test Pipeline

A custom BDD pipeline separate from the production code:
1. **Parse** — `.gwt` spec files are parsed into JSON IR with semantic directive types
2. **Generate** — IR is pattern-matched to produce Kotlin/JUnit 5 test files that call validators and fields directly
3. **Run** — `./gradlew test --tests "com.niloda.generated.*"`

`fromPrompt` validators are replaced with deterministic `matching` validators in generated tests — no LLM calls during testing. Test names encode spec file and line number for traceability.

## Error Handling

- **`InvalidResponse`** — single error type (field name + reason)
- **`Either<InvalidResponse, P>`** — used at the validator level, never throws
- **`Raise<InvalidResponse>`** — Arrow context parameter on `IntakeService.runIntake` for short-circuit escape
- **`either { }`** — wraps the entire intake at the call site in `Main.kt`
- **Graceful degradation** — unresolvable fields are tracked in the builder; `isComplete()` treats them as satisfied

## Module Structure

```
artificer/                      # Main application
builder-annotations/            # @Builder annotation definition
builder-processor/              # KSP processor for builder generation
scaffold-pipeline/              # Domain scaffolding CLI
acceptance-pipeline/            # BDD test pipeline scripts
specs/                          # Given/When/Then acceptance test specs
```
