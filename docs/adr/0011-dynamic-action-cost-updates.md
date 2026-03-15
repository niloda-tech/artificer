# ADR-0011: Outcome-Driven Action Weights for Inter-Field Dependencies

## Status

Accepted

## Context

The Koog GOAP planner uses A* search with cost lambdas `(State) -> Double` on both actions and goals, re-evaluated on every replan. Currently all actions use the default `{ 1.0 }` — every field is treated as equally worth asking.

In practice, fields have logical dependencies that the planner is blind to. When one action's outcome makes another action pointless, the system still asks the question:

- **Pet**: If `species` is unresolvable, asking for `breed` is meaningless — "Golden Retriever" can't be validated without knowing the animal is a dog.
- **Vehicle**: If `make` is unresolvable, asking for `model` produces an unvalidatable answer.
- **General pattern**: A parent field's failure should propagate to dependent fields, either making them prohibitively expensive (so the planner avoids them) or marking them unresolvable outright.

Today these dependencies are invisible to the planner. The breed action's precondition only checks `breed == null` — it has no awareness that species failed. The result is wasted user interaction and LLM calls on questions that can't produce useful answers.

### Current cost model

| Component | Type | Default |
|-----------|------|---------|
| `Action.cost` | `(State) -> Double` | `{ 1.0 }` |
| `Goal.cost` (A* heuristic) | `(State) -> Double` | `{ 1.0 }` |
| `Goal.value` (utility) | `(Double) -> Double` | `{ exp(-cost) }` |

### Known field dependencies

| Domain | Dependent Field | Parent Field | Relationship |
|--------|-----------------|--------------|--------------|
| Pet | breed | species | Breed validation requires species context |
| Vehicle | model | make | Model is meaningless without make |

## Decision

Introduce an `ActionWeights` registry that models inter-action dependencies. When an action completes, its outcome is recorded and propagated to dependent actions via their cost lambdas. No Koog framework changes are required — the cost lambdas already close over external state and are re-evaluated on every replan.

### Design

**`ActionWeights`** — tracks outcomes and declared dependencies between actions. Dependent actions become prohibitively expensive (or auto-unresolvable) when their parent fails.

```kotlin
class ActionWeights(private val baseCost: Double = 1.0) {
    private val outcomes = ConcurrentHashMap<String, ActionOutcome>()
    private val dependencies = ConcurrentHashMap<String, Set<String>>() // child → parents

    fun dependsOn(child: String, vararg parents: String) {
        dependencies[child] = parents.toSet()
    }

    fun recordOutcome(actionName: String, outcome: ActionOutcome) {
        outcomes[actionName] = outcome
    }

    fun weightFor(actionName: String): Double {
        val parentOutcomes = dependencies[actionName]
            ?.mapNotNull { outcomes[it] }
            ?: emptyList()

        // if any parent is unresolvable, this action is effectively blocked
        if (parentOutcomes.any { it == ActionOutcome.UNRESOLVABLE }) {
            return Double.MAX_VALUE
        }

        // if any parent needed clarification, this action is riskier
        val parentPenalty = parentOutcomes.count {
            it == ActionOutcome.CLARIFICATION
        } * 0.5

        return baseCost + parentPenalty
    }
}

enum class ActionOutcome { SUCCESS, CLARIFICATION, UNRESOLVABLE }
```

**Declaring dependencies in the planner config:**

```kotlin
val weights = ActionWeights()
weights.dependsOn("ask-pet-breed", "ask-pet-species")
weights.dependsOn("ask-vehicle-model", "ask-vehicle-make")
```

**Integration with the `ask` DSL:**

```kotlin
fun <B : Buildable<*, B>> ask(
    field: Field<B, String>,
    validator: Validator<String>,
    strategy: ResolutionStrategy<B, String> = Clarify(),
    weights: ActionWeights? = null,
) {
    val actionName = "ask-${field.entityName}-${field.name}"

    planner.action(
        name = actionName,
        precondition = { builder -> field.isNullOrBlank(field.getValue(builder)) },
        belief = { builder -> field.on(builder).withValue("placeholder") },
        cost = { _ -> weights?.weightFor(actionName) ?: 1.0 },
    ) { _, currentState ->
        // if a parent was unresolvable, skip and auto-mark unresolvable
        if (weights != null && weights.weightFor(actionName) == Double.MAX_VALUE) {
            weights.recordOutcome(actionName, ActionOutcome.UNRESOLVABLE)
            return@action currentState.unresolvable(field.name)
        }

        val response = processor.ask(field.name, currentState)
        val result = validator.validate(response, field.name)
        when (result) {
            is Either.Left -> {
                val resolved = strategy.resolve(...)
                weights?.recordOutcome(actionName, ActionOutcome.CLARIFICATION)
                resolved
            }
            is Either.Right -> {
                weights?.recordOutcome(actionName, ActionOutcome.SUCCESS)
                field.on(currentState).withValue(result.value)
            }
        }
    }
}
```

**Goal heuristic** can also incorporate weights to estimate remaining work:

```kotlin
planner.goal(
    name = "record complete",
    condition = { it.isComplete() },
    cost = { state ->
        fields.filter { f -> f.isNullOrBlank(f.getValue(state)) }
              .sumOf { f -> weights.weightFor(f.actionName) }
              .coerceAtMost(100.0) // cap for A* stability
    },
)
```

### Propagation behavior

| Parent Outcome | Effect on Dependent Action |
|----------------|---------------------------|
| `SUCCESS` | No penalty — dependent proceeds normally |
| `CLARIFICATION` | Cost increases (+0.5 per struggling parent) — planner defers it |
| `UNRESOLVABLE` | Cost set to `MAX_VALUE` — planner effectively blocks it; action body auto-marks as unresolvable |

### Opt-in behavior

`ActionWeights` is optional. The `ask` DSL accepts `weights: ActionWeights? = null` — domains without dependencies continue to use uniform costs. Dependencies are declared explicitly per domain, keeping the mechanism transparent.

## Strategy: Handling Conflicting Action Outcomes

When actions produce outcomes that conflict with or invalidate other actions in the plan, four complementary mechanisms handle it:

### 1. Reactive Re-planning (Sense-Plan-Act Loop)

The outer structure is a **sense-plan-act loop**, not a committed plan. The GOAP planner is invoked on every cycle — it reads current world state, selects the best next action, executes it, and replans from scratch. This means the system never commits to a full action sequence that can go stale. If `ask-pet-species` returns `UNRESOLVABLE`, the next replan cycle sees the updated state and naturally avoids `ask-pet-breed` without needing explicit plan repair.

### 2. Effect-Based World State (Binary Invalidation)

Each action's effects write to the shared world state (the builder). When an outcome contradicts a prior assumption — e.g., species was resolved but later corrected — the world state reflects the **current truth**. Dependent actions check preconditions against this state, providing clean binary invalidation: either a precondition holds or it doesn't. No stale cached plans survive a state change because there are no cached plans — the planner rebuilds from state on every cycle.

### 3. Dynamic Cost Functions (Soft/Probabilistic Mootness)

Not all conflicts are binary. When a parent field needed clarification but eventually succeeded, the dependent field isn't blocked — it's just riskier. The `ActionWeights` cost lambdas model this **soft mootness** as a continuous cost penalty. A field whose parent struggled costs more, so the planner defers it in favor of independent fields that are cheaper to resolve. This handles the gray zone between "fully valid" and "fully blocked" without forcing a hard binary choice.

### 4. Nullable World State Fields (Multi-Goal Routing)

Nullable fields in the builder (`var species: String? = null`) serve double duty: they are both the data model and the **primary routing mechanism**. The planner's preconditions check nullability to decide which actions are relevant. When a field is set to a sentinel value (e.g., marked unresolvable), the null-check precondition no longer fires, and the planner routes around it. This is the same mechanism used for GOAP multi-goal routing — the planner doesn't need a separate "skip" concept because nullable fields already encode "nothing to do here."

### How They Compose

| Conflict Type | Primary Mechanism | Example |
|---------------|-------------------|---------|
| Parent failed completely | Nullable fields + cost = MAX_VALUE | Species unresolvable → breed skipped |
| Parent struggled | Dynamic cost penalty | Species needed clarification → breed deferred |
| State changed mid-plan | Reactive replan from current state | User corrected species → breed re-evaluated |
| Multiple goals competing | Nullable routing + cost comparison | Planner picks cheapest unsatisfied goal |

The sense-plan-act loop is the **outer structure** that makes the other three mechanisms effective — without replanning, cost updates and state changes would go unobserved.

## Consequences

- The planner stops asking pointless questions when a parent field fails (e.g., no breed question when species is unresolvable)
- Cascading unresolvability reduces wasted user interaction and LLM calls
- Parent fields that struggled (clarification needed) make dependent fields more expensive, so the planner defers them or tries other independent fields first
- No Koog framework changes — leverages existing cost lambda re-evaluation on every replan
- Dependencies are declared explicitly, so the relationship graph is visible and auditable
- Adds a coordination layer between actions that were previously independent — debugging plan selection requires inspecting the weights registry
- The `Double.MAX_VALUE` cost effectively blocks an action but relies on the planner's A* implementation treating it as unreachable; if the action is the only path to goal satisfaction, the planner will still attempt it
- Dependency declarations must be maintained as fields are added or removed — the scaffold pipeline should be extended to generate them
