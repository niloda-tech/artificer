# ADR-0011 Implementation Plan: Outcome-Driven Action Weights

## Status: COMPLETE

## Steps

### Step 1: Create `ActionOutcome` enum and `ActionWeights` class
- [x] Created `src/main/kotlin/com/niloda/ActionWeights.kt`

### Step 2: Thread `ActionWeights` through the `ask` DSL
- [x] Added optional `weights: ActionWeights?` to `Ask` class and `ask()` function
- [x] Pass `cost` lambda to `planner.action()` using `weights.weightFor()`
- [x] Record outcomes after validation/resolution in the action body
- [x] Auto-skip blocked actions (parent UNRESOLVABLE → mark child unresolvable)

### Step 3: Clarify strategy — no changes needed
- [x] Outcome recording happens in the `ask` DSL action body, not in `Clarify`

### Step 4: Goal heuristic — deferred
- [x] Kept `goalEntityComplete` unchanged (star-projection issue with `Field<B, *>`)
- The core value (action cost propagation) works without the goal heuristic enhancement

### Step 5: Wire up Pet domain dependencies
- [x] Created `ActionWeights` in `PlannerFactories.planner()`
- [x] Registered `dependsOn("Ask for pet breed", "Ask for pet species")`
- [x] Added `weights` parameter to `askPetBreed()` and `askPetSpecies()`

### Step 6: Wire up Vehicle domain dependencies
- [x] Created `ActionWeights` in `VehiclePlannerFactories.planner()`
- [x] Registered `dependsOn("Ask for vehicle model", "Ask for vehicle make")`
- [x] Added `weights` parameter to `askVehicleModel()` and `askVehicleMake()`

### Step 7: Build and verify
- [x] `./gradlew build` passes
- [x] Updated ADR status to "Accepted"
