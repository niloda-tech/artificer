# Artificer

A Kotlin-based conversational intake agent framework built with GOAP (Goal-Oriented Action Planning). Collects structured data through natural, multi-turn conversations with intelligent validation and clarification strategies.

Demonstrates multi-domain support through pet, vehicle, and agent intake services.

## Example Conversation

A captured run of the pet intake, using a local Ollama model (`qwen3.5:9b` with thinking turned off). The repo is configured for `mistral`; the model was swapped for this run.

```
Agent: Please tell me your pet's name!
You:   Buddy
Agent: What kind of animal is Buddy?
You:   banana
Agent: Please choose the pet's species from: Horse, Cat, Dog, or Fish.
You:   Dog
Agent: What is Buddy's breed?
You:   Beagle
Agent: What color is Buddy?
You:   White
Agent: How old is Buddy?
You:   3

Pet intake complete:
Pet(name=Buddy, species=Dog, breed=Beagle, color=White, age=3)
```

## Known Issue

If a required field gets three invalid answers (for example, `Brown` for the pet's color), the agent gives up on it and the run then fails with `color is required` instead of finishing gracefully.

## Tech Stack

- **Kotlin 2.2.0** / JVM 17 with context parameters
- **Koog Agents** — GOAP-based agent framework with LLM integrations
- **Arrow Core** — Functional error handling (`Either`, `Raise`)
- **Clikt** — CLI framework
- **KSP** — Code generation for builder classes
- **LLM Providers** — Anthropic (Claude), Google Gemini, Ollama

## Build & Run

```bash
./gradlew build
./gradlew run       # interactive CLI (needs stdin)
```

## Configuration

Create a `.env` file with API keys, then configure providers in `src/main/resources/*-processor.properties`:

```properties
processor.provider=ollama        # anthropic | google | ollama
processor.model.planner=mistral
processor.model.formatter=mistral
processor.model.validator=mistral
processor.model.clarifier=mistral
processor.maxIterations=40
processor.agentName=pet-goap-processor
```

## Project Structure

```
src/main/kotlin/com/niloda/
├── Main.kt                        # Entry point (CLI commands)
├── GoalOrientedProcessor.kt       # GOAP agent orchestrator
├── Field.kt                       # Property accessor abstraction
├── Validator.kt                   # Response validators
├── ClarificationAgent.kt         # Handles invalid responses
├── QuestionFormatterAgent.kt     # Personalizes questions using state
├── ResponseValidatorAgent.kt     # LLM-powered response validation
├── pet/                           # Pet intake domain
├── vehicle/                       # Vehicle intake domain
└── agent/                         # Agent intake domain

builder-annotations/               # @Builder annotation definition
builder-processor/                  # KSP processor for builder generation
scaffold-pipeline/                  # Code generation for new domains
acceptance-pipeline/                # BDD test pipeline (parser + generator)
specs/                              # Given/When/Then acceptance test specs
```

## Key Features

**GOAP Planning** — Autonomously determines field collection order and question strategy instead of hardcoded workflows.

**Intelligent Validation** — Multiple validator types: `requireNonBlank`, `parsing`, `matching`, `oneOf`, and LLM-based `fromPrompt` validators.

**Clarification Strategy** — When validation fails, `ClarificationAgent` rephrases questions to help users provide valid answers. After 3 consecutive failures, marks the field as unresolvable.

**Question Personalization** — `QuestionFormatterAgent` uses current state to personalize questions (e.g., "What breed is Buddy?").

**KSP-Generated Builders** — `@Builder` annotation on data classes triggers generation of immutable builder classes with wither methods.

**Multi-Domain Support** — Reusable patterns across pet, vehicle, and agent domains via scaffolding pipeline.

## Acceptance Tests

Specs are `.gwt` files in `specs/` using Given/When/Then format. Run the full pipeline:

```bash
./run-acceptance-tests.sh
```

Or run each stage manually:

```bash
# Parse specs into JSON IR
kotlin acceptance-pipeline/parser.main.kts specs/ acceptance-pipeline/ir/

# Generate Kotlin/JUnit 5 tests from IR
kotlin acceptance-pipeline/generator.main.kts acceptance-pipeline/ir/ src/test/kotlin/com/niloda/generated/

# Run generated tests
./gradlew test --tests "com.niloda.generated.*"
```

Generated tests and IR files are gitignored.

## License

[MIT](LICENSE)
