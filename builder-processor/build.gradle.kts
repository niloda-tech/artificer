plugins {
    alias(libs.plugins.kotlin.jvm)
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":builder-annotations"))
}

kotlin {
    jvmToolchain(17)
}
