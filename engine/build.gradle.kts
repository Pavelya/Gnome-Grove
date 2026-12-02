plugins {
    alias(libs.plugins.kotlin.jvm)
}

// The Kotlin standard library only: no other dependencies, and no Android code.
dependencies {
    testImplementation(kotlin("test"))
}
