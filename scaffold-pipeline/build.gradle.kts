plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    application
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.clikt)
}

kotlin {
    jvmToolchain(17)
}

application {
    mainClass.set("com.niloda.scaffold.MainKt")
}
