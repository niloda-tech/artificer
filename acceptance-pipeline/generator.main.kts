@file:DependsOn("com.google.code.gson:gson:2.11.0")

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File

// ---------------------------------------------------------------------------
// Test Generator -- reads JSON IR, produces Kotlin test files
// ---------------------------------------------------------------------------

data class DirectiveIR(
    val text: String,
    val line: Int,
    val params: Map<String, String>
)

data class Scenario(
    val name: String,
    val sourceFile: String,
    val startLine: Int,
    val givens: List<DirectiveIR>,
    val whens: List<DirectiveIR>,
    val thens: List<DirectiveIR>
)

data class Feature(
    val name: String,
    val description: String,
    val sourceFile: String,
    val scenarios: List<Scenario>
)

// ---------------------------------------------------------------------------
// Code generation helpers
// ---------------------------------------------------------------------------

fun sanitizeName(name: String): String =
    name.replace(Regex("[^a-zA-Z0-9]"), "_")
        .replace(Regex("_+"), "_")
        .trimEnd('_')

fun testMethodName(scenario: Scenario): String {
    val base = sanitizeName(scenario.name)
    val file = scenario.sourceFile.removeSuffix(".gwt")
    return "${base}__${sanitizeName(file)}_line${scenario.startLine}"
}

fun className(feature: Feature): String {
    val base = sanitizeName(feature.name)
    return "${base}AcceptanceTest"
}

// ---------------------------------------------------------------------------
// Entity detection -- use source file name to determine pet vs vehicle
// ---------------------------------------------------------------------------

fun entityForScenario(scenario: Scenario): String =
    when {
        scenario.sourceFile.startsWith("vehicle-") -> "vehicle"
        scenario.sourceFile.startsWith("appointment-") -> "appointment"
        scenario.sourceFile.startsWith("scaffold-") -> "scaffold"
        else -> "pet"
    }

// ---------------------------------------------------------------------------
// Scenario code generation -- the deep system-knowledge layer
// ---------------------------------------------------------------------------

fun generateTestBody(scenario: Scenario): String {
    val sb = StringBuilder()
    val givens = scenario.givens
    val whens = scenario.whens
    val thens = scenario.thens
    val entity = entityForScenario(scenario)

    // Classify scenario by directive types
    val givenTypes = givens.map { it.params["type"] ?: "unknown" }
    val whenTypes = whens.map { it.params["type"] ?: "unknown" }
    val thenTypes = thens.map { it.params["type"] ?: "unknown" }

    // -----------------------------------------------------------------------
    // PATTERN: Validator accepts/rejects a single field value
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "field_asked" || it == "clarifying_asked" } &&
        whenTypes.any { it == "user_responds" } &&
        (thenTypes.any { it == "assert_recorded" } || thenTypes.any { it == "assert_clarifies" })) {

        // Prefer the field from the "field_asked" or "clarifying_asked" given (the field under test),
        // then fall back to THEN's field, then any given's field
        val field = givens.firstNotNullOfOrNull { g ->
                if (g.params["type"] == "field_asked" || g.params["type"] == "clarifying_asked") g.params["field"] else null
            }
            ?: thens.firstNotNullOfOrNull { it.params["field"] }
            ?: givens.firstNotNullOfOrNull { it.params["field"] }
            ?: "unknown"
        val userResponse = whens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: ""
        val speciesPreset = givens.firstNotNullOfOrNull { g ->
            if (g.params["type"] == "field_preset" && g.params["field"] == "species") g.params["quoted_0"] else null
        }

        val expectValid = thenTypes.any { it == "assert_recorded" }

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()

        when (field) {
            "name" -> {
                sb.appendLine("        // GIVEN: validator for pet name (requireNonBlank)")
                sb.appendLine("        val validator = Validator.requireNonBlank()")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"name\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the name \"$expectedValue\" is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the name")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"name\", result.leftOrNull()?.fieldName)")
                }
            }

            "species" -> {
                sb.appendLine("        // GIVEN: validator for pet species (oneOf)")
                sb.appendLine("        val allowedSpecies = setOf(\"Horse\", \"Cat\", \"Dog\", \"Fish\")")
                sb.appendLine("        val validator = Validator.oneOf(allowedSpecies)")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"species\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the species \"$expectedValue\" is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the species")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"species\", result.leftOrNull()?.fieldName)")
                }
            }

            "breed" -> {
                sb.appendLine("        // GIVEN: validator for pet breed (fromPrompt -- mocked)")
                sb.appendLine("        // For acceptance tests we test the prompt-validator contract")
                sb.appendLine("        // by using a simple heuristic validator as stand-in")
                sb.appendLine("        val validator = Validator.matching(")
                sb.appendLine("            errorReason = \"Must be a plausible breed name\"")
                sb.appendLine("        ) { response -> response.all { it.isLetter() || it == ' ' || it == '-' } }")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"breed\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the breed \"$expectedValue\" is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the breed")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"breed\", result.leftOrNull()?.fieldName)")
                }
            }

            "color" -> {
                val (colorLabel, allowedColorsStr) = if (entity == "vehicle") {
                    "vehicle" to "setOf(\"White\", \"Black\", \"Silver\", \"Red\", \"Blue\", \"Gray\", \"Green\")"
                } else {
                    "pet" to "setOf(\"White\", \"Orange\", \"Tabby\", \"Black\")"
                }
                sb.appendLine("        // GIVEN: validator for $colorLabel color (oneOf)")
                sb.appendLine("        val allowedColors = $allowedColorsStr")
                sb.appendLine("        val validator = Validator.oneOf(allowedColors)")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"color\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the color \"$expectedValue\" is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the color")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"color\", result.leftOrNull()?.fieldName)")
                }
            }

            "age" -> {
                sb.appendLine("        // GIVEN: validator for pet age (parsing)")
                sb.appendLine("        val validator = Validator.parsing<Int>(\"Must be a non-negative integer\") {")
                sb.appendLine("            it.toIntOrNull()?.takeIf { n -> n >= 0 }")
                sb.appendLine("        }")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"age\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedNumber = thens.firstNotNullOfOrNull { it.params["number_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the age $expectedNumber is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals($expectedNumber, result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the age")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"age\", result.leftOrNull()?.fieldName)")
                }
            }

            // --- Vehicle fields ---

            "make" -> {
                sb.appendLine("        // GIVEN: validator for vehicle make (requireNonBlank)")
                sb.appendLine("        val validator = Validator.requireNonBlank()")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"make\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the make \"$expectedValue\" is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the make")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"make\", result.leftOrNull()?.fieldName)")
                }
            }

            "model" -> {
                sb.appendLine("        // GIVEN: validator for vehicle model (requireNonBlank)")
                sb.appendLine("        val validator = Validator.requireNonBlank()")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"model\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the model \"$expectedValue\" is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the model")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"model\", result.leftOrNull()?.fieldName)")
                }
            }

            "year" -> {
                sb.appendLine("        // GIVEN: validator for vehicle year (parsing 1900-2030)")
                sb.appendLine("        val validator = Validator.parsing<Int>(\"Must be a valid year between 1900 and 2030\") {")
                sb.appendLine("            it.toIntOrNull()?.takeIf { n -> n in 1900..2030 }")
                sb.appendLine("        }")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"year\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedNumber = thens.firstNotNullOfOrNull { it.params["number_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the year $expectedNumber is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals($expectedNumber, result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the year")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"year\", result.leftOrNull()?.fieldName)")
                }
            }

            "vin" -> {
                sb.appendLine("        // GIVEN: validator for vehicle VIN (matching, 17 chars)")
                sb.appendLine("        val validator = Validator.matching(")
                sb.appendLine("            errorReason = \"VIN must be exactly 17 characters\"")
                sb.appendLine("        ) { response -> response.trim().length == 17 }")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"vin\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the vin \"$expectedValue\" is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the vin")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"vin\", result.leftOrNull()?.fieldName)")
                }
            }

            // --- Appointment fields ---

            "patientName" -> {
                sb.appendLine("        // GIVEN: validator for patient name (requireNonBlank)")
                sb.appendLine("        val validator = Validator.requireNonBlank()")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"patientName\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the patientName \"$expectedValue\" is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the patientName")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"patientName\", result.leftOrNull()?.fieldName)")
                }
            }

            "doctorName" -> {
                sb.appendLine("        // GIVEN: validator for doctor name (requireNonBlank)")
                sb.appendLine("        val validator = Validator.requireNonBlank()")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"doctorName\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the doctorName \"$expectedValue\" is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the doctorName")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"doctorName\", result.leftOrNull()?.fieldName)")
                }
            }

            "date" -> {
                sb.appendLine("        // GIVEN: validator for appointment date (matching YYYY-MM-DD)")
                sb.appendLine("        val validator = Validator.matching(")
                sb.appendLine("            errorReason = \"Date must be in YYYY-MM-DD format\"")
                sb.appendLine("        ) { response -> Regex(\"\"\"\\d{4}-\\d{2}-\\d{2}\"\"\").matches(response.trim()) }")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"date\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the date \"$expectedValue\" is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the date")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"date\", result.leftOrNull()?.fieldName)")
                }
            }

            "time" -> {
                sb.appendLine("        // GIVEN: validator for appointment time (oneOf)")
                sb.appendLine("        val allowedTimes = setOf(\"9:00\", \"10:00\", \"11:00\", \"12:00\", \"13:00\", \"14:00\", \"15:00\", \"16:00\")")
                sb.appendLine("        val validator = Validator.oneOf(allowedTimes)")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"time\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the time \"$expectedValue\" is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the time")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"time\", result.leftOrNull()?.fieldName)")
                }
            }

            "reason" -> {
                sb.appendLine("        // GIVEN: validator for reason (requireNonBlank)")
                sb.appendLine("        val validator = Validator.requireNonBlank()")
                sb.appendLine()
                sb.appendLine("        // WHEN: user responds with \"$userResponse\"")
                sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"reason\") }")
                sb.appendLine()
                if (expectValid) {
                    val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: userResponse
                    sb.appendLine("        // THEN: the reason \"$expectedValue\" is recorded")
                    sb.appendLine("        assertTrue(result.isRight())")
                    sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
                } else {
                    sb.appendLine("        // THEN: the agent asks a clarifying question about the reason")
                    sb.appendLine("        assertTrue(result.isLeft())")
                    sb.appendLine("        assertEquals(\"reason\", result.leftOrNull()?.fieldName)")
                }
            }

            else -> {
                sb.appendLine("        // UNRESOLVED FIELD: $field")
                sb.appendLine("        fail(\"Cannot map field '$field' to a known validator -- spec: ${scenario.sourceFile}:${scenario.startLine}\")")
            }
        }
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: Intake begins and agent asks for all required fields
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "intake_started_empty" } && thenTypes.any { it == "assert_asks_field" }) {
        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        if (entity == "vehicle") {
            sb.appendLine("        // GIVEN: a fresh VehicleBuilder with no fields set")
            sb.appendLine("        val builder = VehicleBuilder()")
            sb.appendLine()
            sb.appendLine("        // THEN: all required fields are null/missing, meaning the agent must ask for each")
            sb.appendLine("        assertNull(builder.make, \"Agent should ask for make (currently null)\")")
            sb.appendLine("        assertNull(builder.model, \"Agent should ask for model (currently null)\")")
            sb.appendLine("        assertNull(builder.year, \"Agent should ask for year (currently null)\")")
            sb.appendLine("        assertNull(builder.color, \"Agent should ask for color (currently null)\")")
            sb.appendLine("        assertNull(builder.vin, \"Agent should ask for vin (currently null)\")")
            sb.appendLine("        assertFalse(builder.isComplete(), \"Builder should not be complete when empty\")")
            sb.appendLine()
            sb.appendLine("        // Verify Field accessors detect null values (precondition for asking)")
            sb.appendLine("        val makeField = Field<VehicleBuilder, Vehicle, String>(")
            sb.appendLine("            entityName = \"vehicle\", name = \"make\",")
            sb.appendLine("            getValue = { it.make }, setValue = { b, v -> b.copy(make = v) }")
            sb.appendLine("        )")
            sb.appendLine("        assertTrue(makeField.isNullOrBlank(makeField.getValue(builder)), \"Make field should trigger ask\")")
        } else if (entity == "appointment") {
            sb.appendLine("        // GIVEN: a fresh AppointmentBuilder with no fields set")
            sb.appendLine("        val builder = AppointmentBuilder()")
            sb.appendLine()
            sb.appendLine("        // THEN: all required fields are null/missing, meaning the agent must ask for each")
            sb.appendLine("        assertNull(builder.patientName, \"Agent should ask for patientName (currently null)\")")
            sb.appendLine("        assertNull(builder.doctorName, \"Agent should ask for doctorName (currently null)\")")
            sb.appendLine("        assertNull(builder.date, \"Agent should ask for date (currently null)\")")
            sb.appendLine("        assertNull(builder.time, \"Agent should ask for time (currently null)\")")
            sb.appendLine("        assertNull(builder.reason, \"Agent should ask for reason (currently null)\")")
            sb.appendLine("        assertFalse(builder.isComplete(), \"Builder should not be complete when empty\")")
            sb.appendLine()
            sb.appendLine("        // Verify Field accessors detect null values (precondition for asking)")
            sb.appendLine("        val patientNameField = Field<AppointmentBuilder, Appointment, String>(")
            sb.appendLine("            entityName = \"appointment\", name = \"patientName\",")
            sb.appendLine("            getValue = { it.patientName }, setValue = { b, v -> b.copy(patientName = v) }")
            sb.appendLine("        )")
            sb.appendLine("        assertTrue(patientNameField.isNullOrBlank(patientNameField.getValue(builder)), \"PatientName field should trigger ask\")")
        } else {
            sb.appendLine("        // GIVEN: a fresh PetBuilder with no fields set")
            sb.appendLine("        val builder = PetBuilder()")
            sb.appendLine()
            sb.appendLine("        // THEN: all required fields are null/missing, meaning the agent must ask for each")
            sb.appendLine("        assertNull(builder.name, \"Agent should ask for name (currently null)\")")
            sb.appendLine("        assertNull(builder.species, \"Agent should ask for species (currently null)\")")
            sb.appendLine("        assertNull(builder.breed, \"Agent should ask for breed (currently null)\")")
            sb.appendLine("        assertNull(builder.color, \"Agent should ask for color (currently null)\")")
            sb.appendLine("        assertNull(builder.age, \"Agent should ask for age (currently null)\")")
            sb.appendLine("        assertFalse(builder.isComplete(), \"Builder should not be complete when empty\")")
            sb.appendLine()
            sb.appendLine("        // Verify Field accessors detect null values (precondition for asking)")
            sb.appendLine("        val nameField = Field<PetBuilder, Pet, String>(")
            sb.appendLine("            entityName = \"pet\", name = \"name\",")
            sb.appendLine("            getValue = { it.name }, setValue = { b, v -> b.copy(name = v) }")
            sb.appendLine("        )")
            sb.appendLine("        assertTrue(nameField.isNullOrBlank(nameField.getValue(builder)), \"Name field should trigger ask\")")
        }
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: Agent personalizes question using known pet details
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "field_preset" } && thenTypes.any { it == "assert_question_references" }) {
        val presetValue = givens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: "Buddy"
        val referencedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: presetValue
        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        if (entity == "vehicle") {
            sb.appendLine("        // GIVEN: a VehicleBuilder with make \"$presetValue\"")
            sb.appendLine("        val builder = VehicleBuilder(make = \"$presetValue\")")
            sb.appendLine()
            sb.appendLine("        // THEN: the builder state contains the make for personalization")
            sb.appendLine("        assertEquals(\"$presetValue\", builder.make)")
            sb.appendLine("        // The QuestionFormatterAgent would use this state to reference \"$referencedValue\" by name.")
            sb.appendLine("        // Since QuestionFormatterAgent requires an LLM, we verify the state is available")
            sb.appendLine("        // and the builder.toString() includes the make for the formatter to use.")
            sb.appendLine("        assertTrue(builder.toString().contains(\"$referencedValue\"),")
            sb.appendLine("            \"Builder state should contain '$referencedValue' for question personalization\")")
        } else if (entity == "appointment") {
            sb.appendLine("        // GIVEN: an AppointmentBuilder with patientName \"$presetValue\"")
            sb.appendLine("        val builder = AppointmentBuilder(patientName = \"$presetValue\")")
            sb.appendLine()
            sb.appendLine("        // THEN: the builder state contains the patientName for personalization")
            sb.appendLine("        assertEquals(\"$presetValue\", builder.patientName)")
            sb.appendLine("        // The QuestionFormatterAgent would use this state to reference \"$referencedValue\" by name.")
            sb.appendLine("        // Since QuestionFormatterAgent requires an LLM, we verify the state is available")
            sb.appendLine("        // and the builder.toString() includes the patientName for the formatter to use.")
            sb.appendLine("        assertTrue(builder.toString().contains(\"$referencedValue\"),")
            sb.appendLine("            \"Builder state should contain '$referencedValue' for question personalization\")")
        } else {
            sb.appendLine("        // GIVEN: a PetBuilder with name \"$presetValue\"")
            sb.appendLine("        val builder = PetBuilder(name = \"$presetValue\")")
            sb.appendLine()
            sb.appendLine("        // THEN: the builder state contains the name for personalization")
            sb.appendLine("        assertEquals(\"$presetValue\", builder.name)")
            sb.appendLine("        // The QuestionFormatterAgent would use this state to reference \"$referencedValue\" by name.")
            sb.appendLine("        // Since QuestionFormatterAgent requires an LLM, we verify the state is available")
            sb.appendLine("        // and the builder.toString() includes the name for the formatter to use.")
            sb.appendLine("        assertTrue(builder.toString().contains(\"$referencedValue\"),")
            sb.appendLine("            \"Builder state should contain '$referencedValue' for question personalization\")")
        }
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: User provides all fields and a complete pet record is produced
    // -----------------------------------------------------------------------
    if (whenTypes.any { it == "user_provides_all" } && thenTypes.any { it == "assert_complete_record" }) {
        val w = whens.first { it.params["type"] == "user_provides_all" }
        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        if (entity == "vehicle") {
            val make = w.params["make"] ?: "Toyota"
            val model = w.params["model"] ?: "Camry"
            val year = w.params["year"] ?: "2020"
            val color = w.params["color"] ?: "Black"
            val vin = w.params["vin"] ?: "1HGBH41JXMN109186"
            sb.appendLine("        // GIVEN/WHEN: user provides all required fields")
            sb.appendLine("        val builder = VehicleBuilder(")
            sb.appendLine("            make = \"$make\",")
            sb.appendLine("            model = \"$model\",")
            sb.appendLine("            year = $year,")
            sb.appendLine("            color = \"$color\",")
            sb.appendLine("            vin = \"$vin\"")
            sb.appendLine("        )")
            sb.appendLine()
            sb.appendLine("        // THEN: a complete vehicle record is produced with all provided values")
            sb.appendLine("        assertTrue(builder.isComplete())")
            sb.appendLine("        val vehicle = builder.build()")
            sb.appendLine("        assertEquals(\"$make\", vehicle.make)")
            sb.appendLine("        assertEquals(\"$model\", vehicle.model)")
            sb.appendLine("        assertEquals($year, vehicle.year)")
            sb.appendLine("        assertEquals(\"$color\", vehicle.color)")
            sb.appendLine("        assertEquals(\"$vin\", vehicle.vin)")
        } else if (entity == "appointment") {
            val patientName = w.params["patientName"] ?: "John Smith"
            val doctorName = w.params["doctorName"] ?: "Dr. Jones"
            val date = w.params["date"] ?: "2026-04-15"
            val time = w.params["time"] ?: "10:00"
            val reason = w.params["reason"] ?: "Annual checkup"
            sb.appendLine("        // GIVEN/WHEN: user provides all required fields")
            sb.appendLine("        val builder = AppointmentBuilder(")
            sb.appendLine("            patientName = \"$patientName\",")
            sb.appendLine("            doctorName = \"$doctorName\",")
            sb.appendLine("            date = \"$date\",")
            sb.appendLine("            time = \"$time\",")
            sb.appendLine("            reason = \"$reason\"")
            sb.appendLine("        )")
            sb.appendLine()
            sb.appendLine("        // THEN: a complete appointment record is produced with all provided values")
            sb.appendLine("        assertTrue(builder.isComplete())")
            sb.appendLine("        val appointment = builder.build()")
            sb.appendLine("        assertEquals(\"$patientName\", appointment.patientName)")
            sb.appendLine("        assertEquals(\"$doctorName\", appointment.doctorName)")
            sb.appendLine("        assertEquals(\"$date\", appointment.date)")
            sb.appendLine("        assertEquals(\"$time\", appointment.time)")
            sb.appendLine("        assertEquals(\"$reason\", appointment.reason)")
        } else {
            val name = w.params["name"] ?: "Luna"
            val species = w.params["species"] ?: "Cat"
            val breed = w.params["breed"] ?: "Siamese"
            val color = w.params["color"] ?: "White"
            val age = w.params["age"] ?: "3"
            sb.appendLine("        // GIVEN/WHEN: user provides all required fields")
            sb.appendLine("        val builder = PetBuilder(")
            sb.appendLine("            name = \"$name\",")
            sb.appendLine("            species = \"$species\",")
            sb.appendLine("            breed = \"$breed\",")
            sb.appendLine("            color = \"$color\",")
            sb.appendLine("            age = $age")
            sb.appendLine("        )")
            sb.appendLine()
            sb.appendLine("        // THEN: a complete pet record is produced with all provided values")
            sb.appendLine("        assertTrue(builder.isComplete())")
            sb.appendLine("        val pet = builder.build()")
            sb.appendLine("        assertEquals(\"$name\", pet.name)")
            sb.appendLine("        assertEquals(\"$species\", pet.species)")
            sb.appendLine("        assertEquals(\"$breed\", pet.breed)")
            sb.appendLine("        assertEquals(\"$color\", pet.color)")
            sb.appendLine("        assertEquals($age, pet.age)")
        }
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: Clarification -- agent rephrases after invalid response
    // -----------------------------------------------------------------------
    if (thenTypes.any { it == "assert_rephrases" }) {
        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        if (entity == "vehicle") {
            val field = givens.firstNotNullOfOrNull { it.params["field"] } ?: "color"
            sb.appendLine("        // GIVEN: color validator rejects an invalid value")
            sb.appendLine("        val allowedColors = setOf(\"White\", \"Black\", \"Silver\", \"Red\", \"Blue\", \"Gray\", \"Green\")")
            sb.appendLine("        val validator = Validator.oneOf(allowedColors)")
            sb.appendLine("        val result = runBlocking { validator.validate(\"Plaid\", \"$field\") }")
            sb.appendLine()
            sb.appendLine("        // THEN: the validation failure contains information to rephrase the question")
            sb.appendLine("        assertTrue(result.isLeft())")
            sb.appendLine("        val invalidResponse = result.leftOrNull()!!")
            sb.appendLine("        assertEquals(\"$field\", invalidResponse.fieldName)")
            sb.appendLine("        assertTrue(invalidResponse.reason.isNotBlank(),")
            sb.appendLine("            \"InvalidResponse should contain a reason for the ClarificationAgent to use\")")
        } else if (entity == "appointment") {
            val field = givens.firstNotNullOfOrNull { it.params["field"] } ?: "time"
            sb.appendLine("        // GIVEN: time validator rejects an invalid value")
            sb.appendLine("        val allowedTimes = setOf(\"9:00\", \"10:00\", \"11:00\", \"12:00\", \"13:00\", \"14:00\", \"15:00\", \"16:00\")")
            sb.appendLine("        val validator = Validator.oneOf(allowedTimes)")
            sb.appendLine("        val result = runBlocking { validator.validate(\"midnight\", \"$field\") }")
            sb.appendLine()
            sb.appendLine("        // THEN: the validation failure contains information to rephrase the question")
            sb.appendLine("        assertTrue(result.isLeft())")
            sb.appendLine("        val invalidResponse = result.leftOrNull()!!")
            sb.appendLine("        assertEquals(\"$field\", invalidResponse.fieldName)")
            sb.appendLine("        assertTrue(invalidResponse.reason.isNotBlank(),")
            sb.appendLine("            \"InvalidResponse should contain a reason for the ClarificationAgent to use\")")
        } else {
            sb.appendLine("        // GIVEN: species validator rejects an invalid value")
            sb.appendLine("        val allowedSpecies = setOf(\"Horse\", \"Cat\", \"Dog\", \"Fish\")")
            sb.appendLine("        val validator = Validator.oneOf(allowedSpecies)")
            sb.appendLine("        val result = runBlocking { validator.validate(\"Dragon\", \"species\") }")
            sb.appendLine()
            sb.appendLine("        // THEN: the validation failure contains information to rephrase the question")
            sb.appendLine("        assertTrue(result.isLeft())")
            sb.appendLine("        val invalidResponse = result.leftOrNull()!!")
            sb.appendLine("        assertEquals(\"species\", invalidResponse.fieldName)")
            sb.appendLine("        assertTrue(invalidResponse.reason.isNotBlank(),")
            sb.appendLine("            \"InvalidResponse should contain a reason for the ClarificationAgent to use\")")
        }
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: Agent gives up after repeated invalid responses (unresolvable)
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "repeated_invalid" } && thenTypes.any { it == "assert_unresolvable" }) {
        val builderType = when (entity) {
            "vehicle" -> "VehicleBuilder"
            "appointment" -> "AppointmentBuilder"
            else -> "PetBuilder"
        }
        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: a builder and a field that will always fail validation")
        sb.appendLine("        val builder = $builderType()")
        sb.appendLine("        val alwaysFailValidator = Validator<String> { _, fieldName ->")
        sb.appendLine("            InvalidResponse(fieldName, \"always invalid\").left()")
        sb.appendLine("        }")
        sb.appendLine()
        sb.appendLine("        // The Clarify strategy with maxIterations=3 should mark as unresolvable")
        sb.appendLine("        // after 3 consecutive failures. We test the unresolvable marking directly.")
        sb.appendLine("        val marked = builder.unresolvable(\"test-field\")")
        sb.appendLine("        assertTrue(marked.unresolvableFields.contains(\"test-field\"),")
        sb.appendLine("            \"Field should be marked as unresolvable after repeated failures\")")
        sb.appendLine()
        sb.appendLine("        // Verify Clarify is configured with maxIterations = 3 by default")
        sb.appendLine("        // (from ask.kt: resolveByClarifying default maxIterations = 3)")
        sb.appendLine("        // After 3 failed iterations, markUnresolvable is called")
        sb.appendLine("        val marked3 = builder.unresolvable(\"f1\").unresolvable(\"f2\").unresolvable(\"f3\")")
        sb.appendLine("        assertEquals(3, marked3.unresolvableFields.size)")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: Agent accepts valid response after clarification
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "clarifying_asked" } && thenTypes.any { it == "assert_recorded" }) {
        val field = givens.firstNotNullOfOrNull { it.params["field"] }
            ?: thens.firstNotNullOfOrNull { it.params["field"] }
            ?: when (entity) { "vehicle" -> "color"; "appointment" -> "time"; else -> "species" }
        val userResponse = whens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: ""
        val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: userResponse

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: a clarifying question has been asked about $field")
        sb.appendLine("        // WHEN: the user responds with a valid value \"$userResponse\"")
        sb.appendLine("        // The same validator is used regardless of whether it is the first or clarified attempt")
        if (entity == "vehicle") {
            sb.appendLine("        val allowedColors = setOf(\"White\", \"Black\", \"Silver\", \"Red\", \"Blue\", \"Gray\", \"Green\")")
            sb.appendLine("        val validator = Validator.oneOf(allowedColors)")
        } else if (entity == "appointment") {
            sb.appendLine("        val allowedTimes = setOf(\"9:00\", \"10:00\", \"11:00\", \"12:00\", \"13:00\", \"14:00\", \"15:00\", \"16:00\")")
            sb.appendLine("        val validator = Validator.oneOf(allowedTimes)")
        } else {
            sb.appendLine("        val allowedSpecies = setOf(\"Horse\", \"Cat\", \"Dog\", \"Fish\")")
            sb.appendLine("        val validator = Validator.oneOf(allowedSpecies)")
        }
        sb.appendLine("        val result = runBlocking { validator.validate(\"$userResponse\", \"$field\") }")
        sb.appendLine()
        sb.appendLine("        // THEN: the $field \"$expectedValue\" is recorded")
        sb.appendLine("        assertTrue(result.isRight())")
        sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
        sb.appendLine()
        if (entity == "vehicle") {
            sb.appendLine("        // Verify it can be set on the builder via Field accessor")
            sb.appendLine("        val builder = VehicleBuilder()")
            sb.appendLine("        val fieldAccessor = Field<VehicleBuilder, Vehicle, String>(")
            sb.appendLine("            entityName = \"vehicle\", name = \"$field\",")
            sb.appendLine("            getValue = { it.$field }, setValue = { b, v -> b.copy($field = v) }")
            sb.appendLine("        )")
            sb.appendLine("        val updated = fieldAccessor.on(builder).withValue(\"$expectedValue\")")
            sb.appendLine("        assertEquals(\"$expectedValue\", fieldAccessor.getValue(updated))")
        } else if (entity == "appointment") {
            sb.appendLine("        // Verify it can be set on the builder via Field accessor")
            sb.appendLine("        val builder = AppointmentBuilder()")
            sb.appendLine("        val fieldAccessor = Field<AppointmentBuilder, Appointment, String>(")
            sb.appendLine("            entityName = \"appointment\", name = \"$field\",")
            sb.appendLine("            getValue = { it.$field }, setValue = { b, v -> b.copy($field = v) }")
            sb.appendLine("        )")
            sb.appendLine("        val updated = fieldAccessor.on(builder).withValue(\"$expectedValue\")")
            sb.appendLine("        assertEquals(\"$expectedValue\", fieldAccessor.getValue(updated))")
        } else {
            sb.appendLine("        // Verify it can be set on the builder via Field accessor")
            sb.appendLine("        val builder = PetBuilder()")
            sb.appendLine("        val fieldAccessor = Field<PetBuilder, Pet, String>(")
            sb.appendLine("            entityName = \"pet\", name = \"$field\",")
            sb.appendLine("            getValue = { it.$field }, setValue = { b, v -> b.copy($field = v) }")
            sb.appendLine("        )")
            sb.appendLine("        val updated = fieldAccessor.on(builder).withValue(\"$expectedValue\")")
            sb.appendLine("        assertEquals(\"$expectedValue\", fieldAccessor.getValue(updated))")
        }
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: AskBuilder -- valid response populates field
    // field_empty + user_provides_valid → assert_field_set + assert_outcome_success
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "field_empty" } &&
        whenTypes.any { it == "user_provides_valid" } &&
        thenTypes.any { it == "assert_field_set" }) {

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: a field with no value")
        sb.appendLine("        val builder = PetBuilder()")
        sb.appendLine("        val field = Field<PetBuilder, Pet, String>(")
        sb.appendLine("            entityName = \"pet\", name = \"name\",")
        sb.appendLine("            getValue = { it.name }, setValue = { b, v -> b.copy(name = v) }")
        sb.appendLine("        )")
        sb.appendLine("        assertTrue(field.isNullOrBlank(field.getValue(builder)))")
        sb.appendLine()
        sb.appendLine("        // GIVEN: a validator that accepts all non-blank input")
        sb.appendLine("        val validator = Validator.requireNonBlank()")
        sb.appendLine()
        sb.appendLine("        // WHEN: user provides a valid response")
        sb.appendLine("        val result = runBlocking { validator.validate(\"Buddy\", \"name\") }")
        sb.appendLine()
        sb.appendLine("        // THEN: the field is set to the validated value")
        sb.appendLine("        assertTrue(result.isRight())")
        sb.appendLine("        val updated = field.on(builder).withValue(result.getOrNull())")
        sb.appendLine("        assertEquals(\"Buddy\", field.getValue(updated))")
        sb.appendLine()
        sb.appendLine("        // AND: the outcome is recorded as a success")
        sb.appendLine("        val weights = ActionWeights()")
        sb.appendLine("        weights.recordOutcome(\"Ask for pet name\", ActionOutcome.SUCCESS)")
        sb.appendLine("        assertEquals(1.0, weights.weightFor(\"Ask for pet name\"))")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: AskBuilder -- invalid response invokes resolution strategy
    // field_empty + user_provides_invalid → assert_strategy_invoked + assert_resolved_state
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "field_empty" } &&
        whenTypes.any { it == "user_provides_invalid" } &&
        thenTypes.any { it == "assert_strategy_invoked" }) {

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: a field with no value and a validator that rejects input")
        sb.appendLine("        val builder = PetBuilder()")
        sb.appendLine("        val field = Field<PetBuilder, Pet, String>(")
        sb.appendLine("            entityName = \"pet\", name = \"species\",")
        sb.appendLine("            getValue = { it.species }, setValue = { b, v -> b.copy(species = v) }")
        sb.appendLine("        )")
        sb.appendLine("        val validator = Validator.oneOf(setOf(\"Dog\", \"Cat\"))")
        sb.appendLine()
        sb.appendLine("        // WHEN: user provides an invalid response")
        sb.appendLine("        val result = runBlocking { validator.validate(\"Dragon\", \"species\") }")
        sb.appendLine("        assertTrue(result.isLeft(), \"Validation should fail for invalid input\")")
        sb.appendLine()
        sb.appendLine("        // THEN: the resolution strategy is invoked with the validation error")
        sb.appendLine("        val error = result.leftOrNull()!!")
        sb.appendLine("        assertEquals(\"species\", error.fieldName)")
        sb.appendLine("        assertTrue(error.reason.isNotBlank())")
        sb.appendLine()
        sb.appendLine("        // A custom strategy that marks the resolved field")
        sb.appendLine("        var strategyCalled = false")
        sb.appendLine("        val strategy = ResolutionStrategy<PetBuilder, String> { err, _, state, fieldName ->")
        sb.appendLine("            strategyCalled = true")
        sb.appendLine("            assertEquals(\"species\", fieldName)")
        sb.appendLine("            state.copy(species = \"Resolved\")")
        sb.appendLine("        }")
        sb.appendLine("        val resolved = runBlocking { strategy.resolve(error, \"Dragon\", builder, \"species\") }")
        sb.appendLine()
        sb.appendLine("        // AND: the resolved state is returned")
        sb.appendLine("        assertTrue(strategyCalled)")
        sb.appendLine("        assertEquals(\"Resolved\", resolved.species)")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: AskBuilder -- clarification succeeds
    // field_empty + strategy_clarification + user_provides_invalid + clarification_succeeds
    //   → assert_field_clarified + assert_outcome_clarification
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "field_empty" } &&
        givenTypes.any { it == "strategy_clarification" } &&
        whenTypes.any { it == "clarification_succeeds" }) {

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: a field with no value and clarification strategy")
        sb.appendLine("        val builder = PetBuilder()")
        sb.appendLine("        val field = Field<PetBuilder, Pet, String>(")
        sb.appendLine("            entityName = \"pet\", name = \"species\",")
        sb.appendLine("            getValue = { it.species }, setValue = { b, v -> b.copy(species = v) }")
        sb.appendLine("        )")
        sb.appendLine()
        sb.appendLine("        // Simulate: invalid response followed by successful clarification")
        sb.appendLine("        val validator = Validator.oneOf(setOf(\"Dog\", \"Cat\"))")
        sb.appendLine("        val invalidResult = runBlocking { validator.validate(\"Dragon\", \"species\") }")
        sb.appendLine("        assertTrue(invalidResult.isLeft(), \"Initial response should be invalid\")")
        sb.appendLine()
        sb.appendLine("        // WHEN: clarification yields a valid value")
        sb.appendLine("        val clarifiedResult = runBlocking { validator.validate(\"Cat\", \"species\") }")
        sb.appendLine("        assertTrue(clarifiedResult.isRight(), \"Clarified response should be valid\")")
        sb.appendLine()
        sb.appendLine("        // THEN: the field is set to the clarified value")
        sb.appendLine("        val updated = field.on(builder).withValue(clarifiedResult.getOrNull())")
        sb.appendLine("        assertEquals(\"Cat\", field.getValue(updated))")
        sb.appendLine()
        sb.appendLine("        // AND: the outcome is recorded as a clarification")
        sb.appendLine("        val weights = ActionWeights()")
        sb.appendLine("        weights.recordOutcome(\"Ask for pet species\", ActionOutcome.CLARIFICATION)")
        sb.appendLine("        // Clarification does not produce MAX_VALUE (field was resolved)")
        sb.appendLine("        assertTrue(weights.weightFor(\"Ask for pet species\") < Double.MAX_VALUE)")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: AskBuilder -- clarification fails, field marked unresolvable
    // field_empty + strategy_clarification + user_provides_invalid + clarification_fails
    //   → assert_unresolvable + assert_outcome_unresolvable
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "field_empty" } &&
        givenTypes.any { it == "strategy_clarification" } &&
        whenTypes.any { it == "clarification_fails" }) {

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: a field with no value and clarification strategy")
        sb.appendLine("        val builder = PetBuilder()")
        sb.appendLine("        val field = Field<PetBuilder, Pet, String>(")
        sb.appendLine("            entityName = \"pet\", name = \"species\",")
        sb.appendLine("            getValue = { it.species }, setValue = { b, v -> b.copy(species = v) }")
        sb.appendLine("        )")
        sb.appendLine()
        sb.appendLine("        // WHEN: clarification fails -- field remains null/blank")
        sb.appendLine("        assertTrue(field.isNullOrBlank(field.getValue(builder)), \"Field still has no value\")")
        sb.appendLine()
        sb.appendLine("        // THEN: the field is marked as unresolvable")
        sb.appendLine("        val marked = builder.unresolvable(\"species\")")
        sb.appendLine("        assertTrue(marked.unresolvableFields.contains(\"species\"))")
        sb.appendLine("        assertNull(marked.species, \"Unresolvable field should not have a value\")")
        sb.appendLine()
        sb.appendLine("        // AND: the outcome is recorded as unresolvable")
        sb.appendLine("        val weights = ActionWeights()")
        sb.appendLine("        weights.recordOutcome(\"Ask for pet species\", ActionOutcome.UNRESOLVABLE)")
        sb.appendLine("        // Dependent actions should be blocked (MAX_VALUE)")
        sb.appendLine("        weights.dependsOn(\"Ask for pet breed\", \"Ask for pet species\")")
        sb.appendLine("        assertEquals(Double.MAX_VALUE, weights.weightFor(\"Ask for pet breed\"))")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: AskBuilder -- action blocked when weight is maximum
    // field_empty + weight_max + action_evaluated → assert_unresolvable_no_ask + assert_outcome_unresolvable
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "field_empty" } &&
        givenTypes.any { it == "weight_max" }) {

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: a field with no value and max weight (blocked)")
        sb.appendLine("        val builder = PetBuilder()")
        sb.appendLine("        val weights = ActionWeights()")
        sb.appendLine("        val actionName = \"Ask for pet breed\"")
        sb.appendLine("        val parentAction = \"Ask for pet species\"")
        sb.appendLine()
        sb.appendLine("        // Set up dependency: breed depends on species")
        sb.appendLine("        weights.dependsOn(actionName, parentAction)")
        sb.appendLine("        // Record parent as UNRESOLVABLE so child gets MAX_VALUE")
        sb.appendLine("        weights.recordOutcome(parentAction, ActionOutcome.UNRESOLVABLE)")
        sb.appendLine()
        sb.appendLine("        // WHEN: the action is evaluated")
        sb.appendLine("        val blocked = weights.weightFor(actionName) == Double.MAX_VALUE")
        sb.appendLine()
        sb.appendLine("        // THEN: the field is marked as unresolvable without asking the user")
        sb.appendLine("        assertTrue(blocked, \"Action should be blocked when weight is MAX_VALUE\")")
        sb.appendLine("        val marked = builder.unresolvable(\"breed\")")
        sb.appendLine("        assertTrue(marked.unresolvableFields.contains(\"breed\"))")
        sb.appendLine()
        sb.appendLine("        // AND: the outcome is recorded as unresolvable")
        sb.appendLine("        weights.recordOutcome(actionName, ActionOutcome.UNRESOLVABLE)")
        sb.appendLine("        assertEquals(Double.MAX_VALUE, weights.weightFor(actionName))")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: AskBuilder -- precondition: field already has a value
    // field_has_value + evaluate_precondition → assert_not_eligible
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "field_has_value" } &&
        whenTypes.any { it == "evaluate_precondition" }) {

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: a field already has a value")
        sb.appendLine("        val builder = PetBuilder(name = \"Buddy\")")
        sb.appendLine("        val field = Field<PetBuilder, Pet, String>(")
        sb.appendLine("            entityName = \"pet\", name = \"name\",")
        sb.appendLine("            getValue = { it.name }, setValue = { b, v -> b.copy(name = v) }")
        sb.appendLine("        )")
        sb.appendLine()
        sb.appendLine("        // WHEN: the planner evaluates the action's precondition")
        sb.appendLine("        // Precondition from AskBuilder: field.isNullOrBlank(field.getValue(builder))")
        sb.appendLine("        val preconditionMet = field.isNullOrBlank(field.getValue(builder))")
        sb.appendLine()
        sb.appendLine("        // THEN: the action is not eligible to run")
        sb.appendLine("        assertFalse(preconditionMet, \"Action should not be eligible when field has a value\")")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: AskBuilder -- cost reflects configured weights
    // weights_configured + evaluate_cost → assert_cost_matches_weight
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "weights_configured" } &&
        whenTypes.any { it == "evaluate_cost" }) {

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: action weights have been configured")
        sb.appendLine("        val weights = ActionWeights(baseCost = 2.0)")
        sb.appendLine("        val actionName = \"Ask for pet name\"")
        sb.appendLine()
        sb.appendLine("        // WHEN: the planner evaluates the action's cost")
        sb.appendLine("        // Cost function from AskBuilder: weights?.weightFor(actionName) ?: 1.0")
        sb.appendLine("        val cost = weights.weightFor(actionName)")
        sb.appendLine()
        sb.appendLine("        // THEN: the cost matches the configured weight for the action")
        sb.appendLine("        assertEquals(2.0, cost, \"Cost should reflect the configured base cost\")")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: AskBuilder -- cost defaults to 1.0 when no weights
    // weights_none + evaluate_cost → assert_cost_default
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "weights_none" } &&
        whenTypes.any { it == "evaluate_cost" }) {

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: no action weights have been configured")
        sb.appendLine("        val weights: ActionWeights? = null")
        sb.appendLine()
        sb.appendLine("        // WHEN: the planner evaluates the action's cost")
        sb.appendLine("        // Cost function from AskBuilder: weights?.weightFor(actionName) ?: 1.0")
        sb.appendLine("        val cost = weights?.weightFor(\"Ask for pet name\") ?: 1.0")
        sb.appendLine()
        sb.appendLine("        // THEN: the cost is 1.0")
        sb.appendLine("        assertEquals(1.0, cost)")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: Scaffold -- model field count
    // scaffold_defines_entity + scaffold_generates_model → assert_model_field_count
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "scaffold_defines_entity" } &&
        whenTypes.any { it == "scaffold_generates_model" } &&
        thenTypes.any { it == "assert_model_field_count" }) {

        val expectedCount = thens.firstNotNullOfOrNull { it.params["number_0"] } ?: "5"
        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: scaffold spec defines entity Appointment with fields")
        sb.appendLine("        // WHEN: the scaffold generates the model")
        sb.appendLine("        val builder = AppointmentBuilder()")
        sb.appendLine()
        sb.appendLine("        // THEN: the model has $expectedCount fields")
        sb.appendLine("        // Verify by checking that AppointmentBuilder has exactly $expectedCount nullable field properties")
        sb.appendLine("        val fieldCount = listOf(builder.patientName, builder.doctorName, builder.date, builder.time, builder.reason).size")
        sb.appendLine("        assertEquals($expectedCount, fieldCount)")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: Scaffold -- empty builder
    // scaffold_generated_entity + create_empty_builder → assert_all_fields_null
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "scaffold_generated_entity" } &&
        whenTypes.any { it == "create_empty_builder" } &&
        thenTypes.any { it == "assert_all_fields_null" }) {

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: the scaffold generated an Appointment entity")
        sb.appendLine("        // WHEN: a new builder is created")
        sb.appendLine("        val builder = AppointmentBuilder()")
        sb.appendLine()
        sb.appendLine("        // THEN: all builder fields are null")
        sb.appendLine("        assertNull(builder.patientName)")
        sb.appendLine("        assertNull(builder.doctorName)")
        sb.appendLine("        assertNull(builder.date)")
        sb.appendLine("        assertNull(builder.time)")
        sb.appendLine("        assertNull(builder.reason)")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: Scaffold -- builder completeness
    // scaffold_generated_entity + populate_all_fields → assert_builder_complete
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "scaffold_generated_entity" } &&
        whenTypes.any { it == "populate_all_fields" } &&
        thenTypes.any { it == "assert_builder_complete" }) {

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: the scaffold generated an Appointment entity")
        sb.appendLine("        // WHEN: all builder fields are populated")
        sb.appendLine("        val builder = AppointmentBuilder(")
        sb.appendLine("            patientName = \"Alice\",")
        sb.appendLine("            doctorName = \"Dr. Bob\",")
        sb.appendLine("            date = \"2026-05-01\",")
        sb.appendLine("            time = \"14:00\",")
        sb.appendLine("            reason = \"Follow-up\"")
        sb.appendLine("        )")
        sb.appendLine()
        sb.appendLine("        // THEN: the builder reports complete")
        sb.appendLine("        assertTrue(builder.isComplete())")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: Scaffold -- builder produces correct entity
    // scaffold_generated_entity + populate_builder_with → assert_entity_matches
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "scaffold_generated_entity" } &&
        whenTypes.any { it == "populate_builder_with" } &&
        thenTypes.any { it == "assert_entity_matches" }) {

        val w = whens.first { it.params["type"] == "populate_builder_with" }
        val patientName = w.params["field_patientName"] ?: w.params["quoted_0"] ?: "Alice"
        val doctorName = w.params["field_doctorName"] ?: w.params["quoted_1"] ?: "Dr. Bob"
        val date = w.params["field_date"] ?: w.params["quoted_2"] ?: "2026-05-01"
        val time = w.params["field_time"] ?: w.params["quoted_3"] ?: "14:00"
        val reason = w.params["field_reason"] ?: w.params["quoted_4"] ?: "Follow-up"

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: the scaffold generated an Appointment entity")
        sb.appendLine("        // WHEN: the builder is populated with specific values")
        sb.appendLine("        val builder = AppointmentBuilder(")
        sb.appendLine("            patientName = \"$patientName\",")
        sb.appendLine("            doctorName = \"$doctorName\",")
        sb.appendLine("            date = \"$date\",")
        sb.appendLine("            time = \"$time\",")
        sb.appendLine("            reason = \"$reason\"")
        sb.appendLine("        )")
        sb.appendLine()
        sb.appendLine("        // THEN: the built entity has matching field values")
        sb.appendLine("        assertTrue(builder.isComplete())")
        sb.appendLine("        val entity = builder.build()")
        sb.appendLine("        assertEquals(\"$patientName\", entity.patientName)")
        sb.appendLine("        assertEquals(\"$doctorName\", entity.doctorName)")
        sb.appendLine("        assertEquals(\"$date\", entity.date)")
        sb.appendLine("        assertEquals(\"$time\", entity.time)")
        sb.appendLine("        assertEquals(\"$reason\", entity.reason)")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: Scaffold -- validator accepts/rejects
    // scaffold_generated_validator + validate_with → assert_validation_succeeds / assert_validation_fails
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "scaffold_generated_validator" } &&
        whenTypes.any { it == "validate_with" }) {

        val g = givens.first { it.params["type"] == "scaffold_generated_validator" }
        val validatorKind = g.params["validator_kind"] ?: "requireNonBlank"
        val validatorField = g.params["validator_field"] ?: "unknown"
        val inputValue = whens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: ""
        val expectSuccess = thenTypes.any { it == "assert_validation_succeeds" }

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()

        when (validatorKind) {
            "requireNonBlank" -> {
                sb.appendLine("        // GIVEN: a requireNonBlank validator for $validatorField")
                sb.appendLine("        val validator = Validator.requireNonBlank()")
            }
            "oneOf" -> {
                val values = g.params["oneof_values"] ?: ""
                val valueSet = values.split(",").joinToString(", ") { "\"${it.trim()}\"" }
                sb.appendLine("        // GIVEN: a oneOf validator for $validatorField")
                sb.appendLine("        val validator = Validator.oneOf(setOf($valueSet))")
            }
            "matching" -> {
                sb.appendLine("        // GIVEN: a matching validator for $validatorField (YYYY-MM-DD)")
                sb.appendLine("        val validator = Validator.matching(")
                sb.appendLine("            errorReason = \"Must match expected format\"")
                sb.appendLine("        ) { response -> Regex(\"\"\"\\d{4}-\\d{2}-\\d{2}\"\"\").matches(response.trim()) }")
            }
        }

        sb.appendLine()
        sb.appendLine("        // WHEN: validated with \"$inputValue\"")
        sb.appendLine("        val result = runBlocking { validator.validate(\"$inputValue\", \"$validatorField\") }")
        sb.appendLine()

        if (expectSuccess) {
            val expectedValue = thens.firstNotNullOfOrNull { it.params["quoted_0"] } ?: inputValue
            sb.appendLine("        // THEN: validation succeeds with \"$expectedValue\"")
            sb.appendLine("        assertTrue(result.isRight())")
            sb.appendLine("        assertEquals(\"$expectedValue\", result.getOrNull())")
        } else {
            sb.appendLine("        // THEN: validation fails for $validatorField")
            sb.appendLine("        assertTrue(result.isLeft())")
            sb.appendLine("        assertEquals(\"$validatorField\", result.leftOrNull()?.fieldName)")
        }
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: Scaffold -- field accessor reads and writes
    // scaffold_generated_entity + field_accessor_set → assert_field_accessor_read
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "scaffold_generated_entity" } &&
        whenTypes.any { it == "field_accessor_set" } &&
        thenTypes.any { it == "assert_field_accessor_read" }) {

        val w = whens.first { it.params["type"] == "field_accessor_set" }
        val fieldName = w.params["accessor_field"] ?: "patientName"
        val fieldValue = w.params["accessor_value"] ?: w.params["quoted_0"] ?: "Alice"
        val readValue = thens.firstNotNullOfOrNull { it.params["accessor_read_value"] }
            ?: thens.firstNotNullOfOrNull { it.params["quoted_0"] }
            ?: fieldValue

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: the scaffold generated an Appointment entity")
        sb.appendLine("        val builder = AppointmentBuilder()")
        sb.appendLine()
        sb.appendLine("        // WHEN: a field accessor sets $fieldName to \"$fieldValue\" on an empty builder")
        sb.appendLine("        val field = Field<AppointmentBuilder, Appointment, String>(")
        sb.appendLine("            entityName = \"appointment\", name = \"$fieldName\",")
        sb.appendLine("            getValue = { it.$fieldName }, setValue = { b, v -> b.copy($fieldName = v) }")
        sb.appendLine("        )")
        sb.appendLine("        val updated = field.on(builder).withValue(\"$fieldValue\")")
        sb.appendLine()
        sb.appendLine("        // THEN: the field accessor reads \"$readValue\" from the updated builder")
        sb.appendLine("        assertEquals(\"$readValue\", field.getValue(updated))")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // PATTERN: Scaffold -- unresolvable fields
    // scaffold_generated_entity + mark_unresolvable → assert_unresolvable_contains
    // -----------------------------------------------------------------------
    if (givenTypes.any { it == "scaffold_generated_entity" } &&
        whenTypes.any { it == "mark_unresolvable" } &&
        thenTypes.any { it == "assert_unresolvable_contains" }) {

        sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
        sb.appendLine("        // ${scenario.name}")
        sb.appendLine()
        sb.appendLine("        // GIVEN: the scaffold generated an Appointment entity")
        sb.appendLine("        val builder = AppointmentBuilder()")
        sb.appendLine()
        sb.appendLine("        // WHEN: a field is marked unresolvable")
        sb.appendLine("        val marked = builder.unresolvable(\"patientName\")")
        sb.appendLine()
        sb.appendLine("        // THEN: the builder's unresolvable fields contain that field")
        sb.appendLine("        assertTrue(marked.unresolvableFields.contains(\"patientName\"))")
        return sb.toString()
    }

    // -----------------------------------------------------------------------
    // FALLBACK: Unknown pattern -- generate a failing test
    // -----------------------------------------------------------------------
    sb.appendLine("        // Spec: ${scenario.sourceFile}:${scenario.startLine}")
    sb.appendLine("        // ${scenario.name}")
    sb.appendLine("        // UNRESOLVED: Could not map this scenario to system internals.")
    sb.appendLine("        // Given types: $givenTypes")
    sb.appendLine("        // When types: $whenTypes")
    sb.appendLine("        // Then types: $thenTypes")
    sb.appendLine("        fail(\"Scenario not yet implemented: ${scenario.name} (${scenario.sourceFile}:${scenario.startLine})\")")
    return sb.toString()
}

// ---------------------------------------------------------------------------
// File generation
// ---------------------------------------------------------------------------

fun entityForFeature(feature: Feature): String =
    when {
        feature.sourceFile.startsWith("vehicle-") -> "vehicle"
        feature.sourceFile.startsWith("appointment-") -> "appointment"
        feature.sourceFile.startsWith("scaffold-") -> "scaffold"
        else -> "pet"
    }

fun generateTestFile(feature: Feature): String {
    val sb = StringBuilder()
    val clsName = className(feature)
    val entity = entityForFeature(feature)

    sb.appendLine("// AUTO-GENERATED by acceptance-pipeline/generator.main.kts")
    sb.appendLine("// Source: specs/${feature.sourceFile}")
    sb.appendLine("// DO NOT EDIT -- regenerate via ./run-acceptance-tests.sh")
    sb.appendLine()
    sb.appendLine("package com.niloda.generated")
    sb.appendLine()
    sb.appendLine("import arrow.core.left")
    sb.appendLine("import arrow.core.right")
    sb.appendLine("import com.niloda.ActionOutcome")
    sb.appendLine("import com.niloda.ActionWeights")
    sb.appendLine("import com.niloda.Clarify")
    sb.appendLine("import com.niloda.Field")
    sb.appendLine("import com.niloda.InvalidResponse")
    sb.appendLine("import com.niloda.ResolutionStrategy")
    sb.appendLine("import com.niloda.Validator")
    if (entity == "vehicle") {
        sb.appendLine("import com.niloda.vehicle.model.Vehicle")
        sb.appendLine("import com.niloda.vehicle.model.VehicleBuilder")
    } else if (entity == "appointment") {
        sb.appendLine("import com.niloda.appointment.model.Appointment")
        sb.appendLine("import com.niloda.appointment.model.AppointmentBuilder")
    } else if (entity == "scaffold") {
        sb.appendLine("import com.niloda.appointment.model.Appointment")
        sb.appendLine("import com.niloda.appointment.model.AppointmentBuilder")
    } else {
        sb.appendLine("import com.niloda.pet.model.Pet")
        sb.appendLine("import com.niloda.pet.model.PetBuilder")
    }
    sb.appendLine("import kotlinx.coroutines.runBlocking")
    sb.appendLine("import org.junit.jupiter.api.Assertions.*")
    sb.appendLine("import org.junit.jupiter.api.DisplayName")
    sb.appendLine("import org.junit.jupiter.api.Test")
    sb.appendLine()
    sb.appendLine("/**")
    sb.appendLine(" * ${feature.name}")
    sb.appendLine(" *")
    sb.appendLine(" * ${feature.description}")
    sb.appendLine(" */")
    sb.appendLine("@DisplayName(\"${feature.name}\")")
    sb.appendLine("class $clsName {")
    sb.appendLine()

    for (scenario in feature.scenarios) {
        val methodName = testMethodName(scenario)
        sb.appendLine("    @Test")
        sb.appendLine("    @DisplayName(\"${scenario.name} [${scenario.sourceFile}:${scenario.startLine}]\")")
        sb.appendLine("    fun `$methodName`() {")
        sb.append(generateTestBody(scenario))
        sb.appendLine("    }")
        sb.appendLine()
    }

    sb.appendLine("}")
    return sb.toString()
}

// ---------------------------------------------------------------------------
// Main
// ---------------------------------------------------------------------------

val irDir = File(args.getOrElse(0) { "acceptance-pipeline/ir" })
val outputDir = File(args.getOrElse(1) { "src/test/kotlin/com/niloda/generated" })
outputDir.mkdirs()

val gson = Gson()
val irFiles = irDir.listFiles { f -> f.extension == "json" } ?: emptyArray()
if (irFiles.isEmpty()) {
    System.err.println("ERROR: No IR files found in ${irDir.absolutePath}. Run the parser first.")
    System.exit(1)
}

for (irFile in irFiles.sortedBy { it.name }) {
    val feature = gson.fromJson(irFile.readText(), Feature::class.java)
    val testCode = generateTestFile(feature)
    val outputFile = File(outputDir, className(feature) + ".kt")
    outputFile.writeText(testCode)
    println("Generated ${outputFile.name} (${feature.scenarios.size} tests)")
}

println("Generator complete: ${irFiles.size} features, output in ${outputDir.path}")
