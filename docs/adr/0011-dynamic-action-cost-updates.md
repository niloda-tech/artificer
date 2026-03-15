# ADR-0011: Dynamic Action and Goal Costs Based on Outcome

## Status

Proposed

## Context

The Koog GOAP planner uses A* search over a belief-state graph to select which actions to execute. Both `Action.cost` and `Goal.cost` are lambdas `(State) -> Double`, evaluated fresh on every A* expansion during replanning. The planner replans from scratch after every step execution.

Currently, all actions and goals in Artificer use the default `{ 1.0 }` cost — every field collection action is treated as equally expensive. In practice, some fields consistently require clarification (multiple LLM calls + user retries), while others are almost always answered correctly on the first attempt. The planner has no way to learn from these outcomes, so it cannot prefer "easy" fields early to build conversational momentum or defer "hard" fields.

### Current cost model

| Component | Type | Default |
|-----------|------|---------|
| `Action.cost` | `(State) -> Double` | `{ 1.0 }` |
| `Goal.cost` (A* heuristic) | `(State) -> Double` | `{ 1.0 }` |
| `Goal.value` (utility) | `(Double) -> Double` | `{ exp(-cost) }` |

The planner selects the plan with the lowest total cost path to a satisfied goal. Since all costs are uniform, action ordering is effectively arbitrary.

## Decision

Introduce an optional `CostTable` pattern that tracks action outcomes and feeds updated costs into the planner's existing cost lambda mechanism. No changes to the Koog framework are required — the cost lambdas already accept state and are re-evaluated on every replan.

### Design

**`CostTable`** — a mutable map of action names to cost values, shared via closure capture with the cost lambdas registered in the `goap { }` DSL block.

```kotlin
class CostTable(private val defaultCost: Double = 1.0) {
    private val costs = ConcurrentHashMap<String, Double>()

    fun costFor(actionName: String): Double =
        costs.getOrDefault(actionName, defaultCost)

    fun recordOutcome(actionName: String, outcome: ActionOutcome) {
        costs.compute(actionName) { _, current ->
            val base = current ?: defaultCost
            when (outcome) {
                ActionOutcome.SUCCESS -> (base * 0.9).coerceAtLeast(0.1)
                ActionOutcome.CLARIFICATION -> base * 1.2
                ActionOutcome.UNRESOLVABLE -> base * 2.0
            }
        }
    }
}

enum class ActionOutcome { SUCCESS, CLARIFICATION, UNRESOLVABLE }
```

**Integration with the `ask` DSL:**

```kotlin
planner.action(
    name = actionName,
    precondition = { builder -> field.isNullOrBlank(field.getValue(builder)) },
    belief = { builder -> field.on(builder).withValue(default) },
    cost = { _ -> costTable.costFor(actionName) },
) { _, currentState ->
    val response = processor.ask(field.name, currentState)
    val result = validator.validate(response, field.name)
    when (result) {
        is Either.Left -> {
            val resolved = strategy.resolve(...)
            costTable.recordOutcome(actionName, ActionOutcome.CLARIFICATION)
            resolved
        }
        is Either.Right -> {
            costTable.recordOutcome(actionName, ActionOutcome.SUCCESS)
            field.on(currentState).withValue(result.value)
        }
    }
}
```

**Goal heuristic update** (optional): The goal's cost heuristic can also reference the cost table to estimate remaining work more accurately:

```kotlin
planner.goal(
    name = "record complete",
    condition = { it.isComplete() },
    cost = { state ->
        // sum of expected costs for remaining null fields
        fields.filter { f -> f.isNullOrBlank(f.getValue(state)) }
              .sumOf { f -> costTable.costFor(f.actionName) }
    },
)
```

### Opt-in behavior

The `CostTable` is optional. Domains that don't pass a custom `cost` lambda continue to use the `{ 1.0 }` default. The pattern can be adopted per-domain without affecting others.

### Persistence (future consideration)

The `CostTable` could optionally be serialized between sessions to carry learned costs across intake runs. This is out of scope for the initial implementation but the design does not preclude it.

## Consequences

- The planner will prefer lower-cost (historically successful) actions first, potentially improving conversation flow
- Fields that consistently require clarification are deferred, reducing early-conversation friction
- The A* heuristic becomes more accurate when the goal cost reflects remaining field difficulty
- No Koog framework changes required — leverages existing `(State) -> Double` cost lambdas and per-step replanning
- Adds mutable shared state (`CostTable`) captured in closures, which must be thread-safe (`ConcurrentHashMap`)
- Cost adjustment factors (0.9, 1.2, 2.0) are heuristic and may need tuning per domain
- The cost table starts fresh each run unless persistence is added — learning is session-scoped initially
- Debugging plan selection becomes harder as costs diverge from the uniform default
