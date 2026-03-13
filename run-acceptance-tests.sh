#!/bin/bash
set -e

PROJECT_ROOT="$(cd "$(dirname "$0")" && pwd)"
SPECS_DIR="$PROJECT_ROOT/specs"
IR_DIR="$PROJECT_ROOT/acceptance-pipeline/ir"
GEN_DIR="$PROJECT_ROOT/src/test/kotlin/com/niloda/generated"

echo "=== Acceptance Test Pipeline ==="
echo ""

# ---------------------------------------------------------------------------
# Stage 0: Check for spec files
# ---------------------------------------------------------------------------
SPEC_COUNT=$(find "$SPECS_DIR" -name "*.gwt" 2>/dev/null | wc -l | tr -d ' ')
if [ "$SPEC_COUNT" -eq 0 ]; then
    echo "ERROR: No .gwt spec files found in $SPECS_DIR"
    exit 1
fi
echo "Found $SPEC_COUNT spec file(s) in $SPECS_DIR"

# ---------------------------------------------------------------------------
# Stage 0.5: Check modification dates -- skip parse/generate if up to date
# ---------------------------------------------------------------------------
NEEDS_REGEN=false

for spec in "$SPECS_DIR"/*.gwt; do
    base="$(basename "${spec%.gwt}")"
    ir_file="$IR_DIR/$base.json"
    if [ ! -f "$ir_file" ] || [ "$spec" -nt "$ir_file" ]; then
        NEEDS_REGEN=true
        break
    fi
done

if [ "$NEEDS_REGEN" = false ]; then
    # Also check if generated test files exist
    if [ ! -d "$GEN_DIR" ] || [ -z "$(ls -A "$GEN_DIR" 2>/dev/null)" ]; then
        NEEDS_REGEN=true
    fi
fi

if [ "$NEEDS_REGEN" = true ]; then
    # -----------------------------------------------------------------------
    # Stage 1: Parse specs into IR
    # -----------------------------------------------------------------------
    echo ""
    echo "--- Stage 1: Parsing specs into IR ---"
    mkdir -p "$IR_DIR"
    kotlin "$PROJECT_ROOT/acceptance-pipeline/parser.main.kts" "$SPECS_DIR" "$IR_DIR"
    echo "Parse complete."

    # -----------------------------------------------------------------------
    # Stage 2: Generate test files from IR
    # -----------------------------------------------------------------------
    echo ""
    echo "--- Stage 2: Generating test files from IR ---"
    # Clean previously generated tests
    rm -rf "$GEN_DIR"
    mkdir -p "$GEN_DIR"
    kotlin "$PROJECT_ROOT/acceptance-pipeline/generator.main.kts" "$IR_DIR" "$GEN_DIR"
    echo "Generation complete."
else
    echo "Specs unchanged since last generation -- skipping parse and generate."
fi

# ---------------------------------------------------------------------------
# Stage 3: Run generated tests
# ---------------------------------------------------------------------------
echo ""
echo "--- Stage 3: Running acceptance tests ---"
cd "$PROJECT_ROOT"
./gradlew test --tests "com.niloda.generated.*" --info 2>&1 | tail -30

echo ""
echo "=== Pipeline complete ==="
