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
                if (annotatedElement.kind != ElementKind.CLASS) {
                    processingEnv.messager.printMessage(
                        Diagnostic.Kind.ERROR,
                        "@$TARGET_ANNOTATION_NAME can only target classes",
                        annotatedElement
                    )
                    return@forEach
                }

                val typeElement = annotatedElement as TypeElement
                generateBuilderFile(typeElement, generatedRootPath)
            }

        return true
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

        val propertiesBlock = fields.joinToString("\n") { field ->
            "    var ${field.name}: ${field.builderFieldType} = null"
        }

        val setterFunctionsBlock = fields.joinToString("\n\n") { field ->
            """
    fun ${field.name}(${field.name}: ${field.sourceType}) = apply {
        this.${field.name} = ${field.name}
    }
            """.trimEnd()
        }

        val constructorAssignments = fields.joinToString(",\n") { field ->
            val value = if (field.required) {
                """checkNotNull(${field.name}) { "${field.name} is required" }"""
            } else {
                field.name
            }
            "            ${field.name} = $value"
        }

        return buildString {
            append(packageBlock)
            append("class $builderClassName {\n")
            append(propertiesBlock)
            append("\n\n")
            append(setterFunctionsBlock)
            append("\n\n")
            append("    fun build(): $targetClassName {\n")
            append("        return $targetClassName(\n")
            append(constructorAssignments)
            append("\n")
            append("        )\n")
            append("    }\n")
            append("}\n")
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
        const val TARGET_ANNOTATION_NAME = "com.niloda.pet.builder.GenerateBuilder"
    }
}
