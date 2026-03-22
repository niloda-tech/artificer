# Artificer -- Claude Code Context

## Project

Kotlin 2.2.0 / JVM 17 pet intake agent built with Koog Agents, Arrow Core, and Clikt.
Uses context parameters (`-Xcontext-parameters`). Builder classes are KSP-generated.

## Build

```bash
./gradlew build
./gradlew run       # interactive CLI (needs stdin)
```

## Acceptance Tests

Acceptance tests are `.gwt` files in `specs/` in Given/When/Then format.

### Pipeline

1. **Parse:** `kotlin acceptance-pipeline/parser.main.kts specs/ acceptance-pipeline/ir/`
2. **Generate:** `kotlin acceptance-pipeline/generator.main.kts acceptance-pipeline/ir/ src/test/kotlin/com/niloda/generated/`
3. **Run:** `./gradlew test --tests "com.niloda.generated.*"`

Full pipeline: `./run-acceptance-tests.sh`

### Rules

- Never modify a spec `.gwt` file without explicit permission.
- Never modify generated tests in `src/test/kotlin/com/niloda/generated/` -- only delete and regenerate via the pipeline.
- Generated tests and IR files are gitignored -- do not commit them.
- Before a push, run the full acceptance test pipeline.
- On failure, report the spec file name and line number (encoded in test display names).

### Architecture

- `acceptance-pipeline/parser.main.kts` -- parses `.gwt` specs into JSON IR in `acceptance-pipeline/ir/`
- `acceptance-pipeline/generator.main.kts` -- reads IR, generates Kotlin/JUnit 5 test files
- Generated tests directly call `Validator`, `Field`, `PetBuilder`, and related internals
- No LLM calls in tests; `fromPrompt` validators are replaced with deterministic `matching` validators
