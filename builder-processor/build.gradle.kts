plugins {
    alias(libs.plugins.kotlin.jvm)
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":builder-annotations"))
    implementation(libs.ksp.api)
}

kotlin {
    jvmToolchain(17)
}
