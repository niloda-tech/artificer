package com.niloda.pet.builder.processor
import java.io.File
import javax.annotation.processing.AbstractProcessor
import javax.annotation.processing.RoundEnvironment
import javax.annotation.processing.SupportedOptions
import javax.annotation.processing.SupportedSourceVersion
import javax.lang.model.SourceVersion
import javax.lang.model.element.Element
import javax.lang.model.element.ElementKind
import javax.lang.model.element.Modifier
import javax.lang.model.element.TypeElement
import javax.lang.model.element.VariableElement
import javax.tools.Diagnostic

@SupportedSourceVersion(SourceVersion.RELEASE_17)
@SupportedOptions(BuilderProcessor.KAPT_KOTLIN_GENERATED_OPTION_NAME)
class BuilderProcessor : AbstractProcessor() {
    override fun getSupportedAnnotationTypes(): Set<String> {
        return setOf(TARGET_ANNOTATION_NAME)
    }

    override fun process(
        annotations: MutableSet<out TypeElement>,
        roundEnv: RoundEnvironment
    ): Boolean {
        val generatedRootPath = processingEnv.options[KAPT_KOTLIN_GENERATED_OPTION_NAME]
        if (generatedRootPath == null) {
            processingEnv.messager.printMessage(
                Diagnostic.Kind.ERROR,
                "Missing kapt option: $KAPT_KOTLIN_GENERATED_OPTION_NAME"
            )
            return false
        }

        val annotatedElements = roundEnv
            .rootElements
            .asSequence()
            .filterIsInstance<TypeElement>()
            .filter { element ->
                element.annotationMirrors.any { mirror ->
                    mirror.annotationType.toString() == TARGET_ANNOTATION_NAME
                }
            }
            .toList()

        annotatedElements.forEach { annotatedElement ->
                when (annotatedElement.kind) {
                    ElementKind.INTERFACE -> {
                        val interfaceElement = annotatedElement as TypeElement
                        generateInterfaceBuilderFile(interfaceElement, generatedRootPath, roundEnv)
                    }
                    ElementKind.CLASS -> {
                        val typeElement = annotatedElement as TypeElement
                        generateBuilderFile(typeElement, generatedRootPath)
                    }
                    else -> {
                        processingEnv.messager.printMessage(
                            Diagnostic.Kind.ERROR,
                            "@$TARGET_ANNOTATION_NAME can only target classes and interfaces",
                            annotatedElement
                        )
                    }
                }
            }

        return true
    }

    private fun generateInterfaceBuilderFile(
        interfaceElement: TypeElement,
        generatedRootPath: String,
        roundEnv: RoundEnvironment
    ) {
        val typeParams = interfaceElement.typeParameters
        if (typeParams.isEmpty()) {
            processingEnv.messager.printMessage(
                Diagnostic.Kind.ERROR,
                "@$TARGET_ANNOTATION_NAME on an interface requires a type parameter naming the target class",
                interfaceElement
            )
            return
        }

        val targetSimpleName = typeParams[0].simpleName.toString()
        val packageName = processingEnv.elementUtils.getPackageOf(interfaceElement).qualifiedName.toString()
        val interfaceName = interfaceElement.simpleName.toString()

        // Resolve the target class by searching root elements or by qualified name
        val targetElement = roundEnv.rootElements
            .filterIsInstance<TypeElement>()
            .firstOrNull { it.simpleName.toString() == targetSimpleName }
            ?: processingEnv.elementUtils.getTypeElement(
                if (packageName.isBlank()) targetSimpleName else "$packageName.$targetSimpleName"
            )

        if (targetElement == null) {
            processingEnv.messager.printMessage(
                Diagnostic.Kind.ERROR,
                "Could not resolve target class '$targetSimpleName' for interface $interfaceName",
                interfaceElement
            )
            return
        }

        val fields = extractFields(targetElement)
        if (fields.isEmpty()) {
            processingEnv.messager.printMessage(
                Diagnostic.Kind.WARNING,
                "No properties found for $targetSimpleName; skipping builder generation",
                interfaceElement
            )
            return
        }

        val builderClassName = "${targetSimpleName}Builder"
        val packagePath = if (packageName.isBlank()) "" else packageName.replace('.', '/')
        val outputDir = File(generatedRootPath, packagePath)
        outputDir.mkdirs()

        val outputFile = File(outputDir, "$builderClassName.kt")
        outputFile.writeText(
            buildInterfaceKotlinFile(packageName, targetSimpleName, interfaceName, builderClassName, fields)
        )
    }

    private fun generateBuilderFile(typeElement: TypeElement, generatedRootPath: String) {
        val packageName = processingEnv.elementUtils.getPackageOf(typeElement).qualifiedName.toString()
        val targetClassName = typeElement.simpleName.toString()
        val builderClassName = "${targetClassName}Builder"
        val fields = extractFields(typeElement)

        if (fields.isEmpty()) {
            processingEnv.messager.printMessage(
                Diagnostic.Kind.WARNING,
                "No properties found for $targetClassName; skipping builder generation",
                typeElement
            )
            return
        }

        val packagePath = if (packageName.isBlank()) "" else packageName.replace('.', '/')
        val outputDir = File(generatedRootPath, packagePath)
        outputDir.mkdirs()

        val outputFile = File(outputDir, "$builderClassName.kt")
        outputFile.writeText(buildKotlinFile(packageName, targetClassName, builderClassName, fields))
    }

    private fun extractFields(typeElement: TypeElement): List<PropertySpec> {
        return typeElement.enclosedElements
            .asSequence()
            .filter { it.kind == ElementKind.FIELD }
            .map { it as VariableElement }
            .filterNot { it.modifiers.contains(Modifier.STATIC) }
            .filterNot { it.simpleName.toString().contains('$') }
            .map { field ->
                val kotlinType = javaTypeToKotlinType(field.asType().toString())
                val nullable = isNullable(field)
                val sourceType = if (nullable) "$kotlinType?" else kotlinType
                PropertySpec(
                    name = field.simpleName.toString(),
                    sourceType = sourceType,
                    builderFieldType = if (nullable) sourceType else "$sourceType?",
                    required = !nullable
                )
            }
            .toList()
    }

    private fun isNullable(element: Element): Boolean {
        return element.annotationMirrors.any { mirror ->
            val name = mirror.annotationType.toString()
            name == "org.jetbrains.annotations.Nullable" || name == "javax.annotation.Nullable"
        }
    }

    private fun buildKotlinFile(
        packageName: String,
        targetClassName: String,
        builderClassName: String,
        fields: List<PropertySpec>
    ): String {
        val packageBlock = if (packageName.isBlank()) "" else "package $packageName\n\n"

        val constructorParams = fields.joinToString(",\n") { field ->
            "    val ${field.name}: ${field.builderFieldType} = null"
        }

        val setterFunctionsBlock = fields.joinToString("\n\n") { field ->
            "    fun ${field.name}(${field.name}: ${field.sourceType}) = copy(${field.name} = ${field.name})"
        }

        val buildAssignments = fields.joinToString(",\n") { field ->
            val value = if (field.required) {
                """checkNotNull(${field.name}) { "${field.name} is required" }"""
            } else {
                field.name
            }
            "            ${field.name} = $value"
        }

        val toBuilderArgs = fields.joinToString(",\n") { field ->
            "    ${field.name} = this@toBuilder.${field.name}"
        }

        val requiredFields = fields.filter { it.required }
        val isCompleteBody = if (requiredFields.isEmpty()) {
            "true"
        } else {
            requiredFields.joinToString(" && ") { "${it.name} != null" }
        }

        return buildString {
            append(packageBlock)
            append("data class $builderClassName(\n")
            append(constructorParams)
            append("\n) {\n")
            append(setterFunctionsBlock)
            append("\n\n")
            append("    fun isComplete(): Boolean = $isCompleteBody\n\n")
            append("    fun build(): $targetClassName {\n")
            append("        return $targetClassName(\n")
            append(buildAssignments)
            append("\n")
            append("        )\n")
            append("    }\n")
            append("}\n\n")
            append("fun $targetClassName.toBuilder(): $builderClassName = $builderClassName(\n")
            append(toBuilderArgs)
            append("\n)\n")
        }
    }

    private fun buildInterfaceKotlinFile(
        packageName: String,
        targetClassName: String,
        interfaceName: String,
        builderClassName: String,
        fields: List<PropertySpec>
    ): String {
        val packageBlock = if (packageName.isBlank()) "" else "package $packageName\n\n"

        val constructorParams = fields.joinToString(",\n") { field ->
            "    val ${field.name}: ${field.builderFieldType} = null"
        }

        val setterFunctionsBlock = fields.joinToString("\n\n") { field ->
            "    fun ${field.name}(${field.name}: ${field.sourceType}) = copy(${field.name} = ${field.name})"
        }

        val buildAssignments = fields.joinToString(",\n") { field ->
            val value = if (field.required) {
                """${field.name} ?: throw IllegalArgumentException("${field.name} is required")"""
            } else {
                field.name
            }
            "            ${field.name} = $value"
        }

        val toBuilderArgs = fields.joinToString(",\n") { field ->
            "    ${field.name} = this@toBuilder.${field.name}"
        }

        val requiredFields = fields.filter { it.required }
        val isCompleteBody = if (requiredFields.isEmpty()) {
            "true"
        } else {
            requiredFields.joinToString(" && ") { "${it.name} != null" }
        }

        return buildString {
            append(packageBlock)
            append("data class $builderClassName(\n")
            append(constructorParams)
            append("\n) : $interfaceName<$targetClassName> {\n")
            append(setterFunctionsBlock)
            append("\n\n")
            append("    fun isComplete(): Boolean = $isCompleteBody\n\n")
            append("    override fun build(): $targetClassName {\n")
            append("        return $targetClassName(\n")
            append(buildAssignments)
            append("\n")
            append("        )\n")
            append("    }\n")
            append("}\n\n")
            append("fun build$targetClassName(init: $builderClassName.() -> Unit): $targetClassName =\n")
            append("    $builderClassName().apply(init).build()\n\n")
            append("fun $targetClassName.toBuilder(): $builderClassName = $builderClassName(\n")
            append(toBuilderArgs)
            append("\n)\n")
        }
    }

    private fun javaTypeToKotlinType(javaType: String): String {
        return when (javaType) {
            "byte" -> "Byte"
            "short" -> "Short"
            "int" -> "Int"
            "long" -> "Long"
            "float" -> "Float"
            "double" -> "Double"
            "boolean" -> "Boolean"
            "char" -> "Char"
            "java.lang.Byte" -> "Byte"
            "java.lang.Short" -> "Short"
            "java.lang.Integer" -> "Int"
            "java.lang.Long" -> "Long"
            "java.lang.Float" -> "Float"
            "java.lang.Double" -> "Double"
            "java.lang.Boolean" -> "Boolean"
            "java.lang.Character" -> "Char"
            "java.lang.String" -> "String"
            else -> javaType
        }
    }

    private data class PropertySpec(
        val name: String,
        val sourceType: String,
        val builderFieldType: String,
        val required: Boolean
    )

    companion object {
        const val KAPT_KOTLIN_GENERATED_OPTION_NAME = "kapt.kotlin.generated"
        const val TARGET_ANNOTATION_NAME = "com.niloda.pet.builder.Builder"
    }
}
