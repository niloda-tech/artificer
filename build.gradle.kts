plugins {
    kotlin("jvm") version "2.2.0"
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.github.ajalt.clikt:clikt:5.0.1")
    implementation("ai.koog:koog-agents:0.6.3")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.2")
    implementation("io.github.cdimascio:dotenv-kotlin:6.5.1")
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass.set("com.example.petcli.MainKt")
}
