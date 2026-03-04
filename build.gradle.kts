plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.kapt)
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.clikt)
    implementation(libs.koog.agents)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.dotenv.kotlin)
    implementation(project(":builder-annotations"))
    kapt(project(":builder-processor"))
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass.set("com.niloda.pet.cli.MainKt")
}

tasks.named<JavaExec>("run") {
    standardInput = System.`in`
}
