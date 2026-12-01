plugins {
    alias(libs.plugins.kotlin.jvm)
}

// The Kotlin standard library only: no other dependencies, and no Android code.
dependencies {
    testImplementation(kotlin("test"))
}

// The 6-point table is solved when the engine is built, and shipped as a resource inside it
// (docs/engine.md). The generator is its own source set, so the engine itself has no main.
val tablegen: SourceSet = sourceSets.create("tablegen") {
    // The engine's classes, not its resources: the table is one of them.
    compileClasspath += sourceSets.main.get().output.classesDirs
    runtimeClasspath += sourceSets.main.get().output.classesDirs
}

val sixPointTable = tasks.register<JavaExec>("sixPointTable") {
    description = "Solves every 6-point position and writes the table the engine ships."
    val out = layout.buildDirectory.dir("generated/table")
    classpath = tablegen.runtimeClasspath
    mainClass.set("sixthstone.engine.tablegen.MainKt")
    outputs.dir(out)
    argumentProviders.add(CommandLineArgumentProvider { listOf(out.get().file("sixthstone/engine/six-points.bin").asFile.path) })
}
sourceSets.main { resources.srcDir(sixPointTable) }
