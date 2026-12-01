plugins {
    alias(libs.plugins.kotlin.jvm)
    application
}

dependencies {
    implementation(project(":engine"))
    testImplementation(kotlin("test"))
}

application {
    mainClass.set("sixthstone.cli.MainKt")
}

// The CLI reads its version from a generated resource, so the number lives only in
// build.gradle.kts.
val versionResource = tasks.register("versionResource") {
    val out = layout.buildDirectory.dir("generated/version")
    val text = project.version.toString()
    inputs.property("version", text)
    outputs.dir(out)
    doLast {
        out.get().file("sixthstone/cli/version.txt").asFile.apply {
            parentFile.mkdirs()
            writeText(text)
        }
    }
}
sourceSets.main { resources.srcDir(versionResource) }

tasks.test {
    systemProperty("sixthstone.version", project.version.toString())
}
