plugins {
    alias(libs.plugins.kotlin.jvm)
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
