plugins {
    kotlin("jvm") version "2.5.0"
    kotlin("plugin.serialization") version "2.5.0"
    id("info.solidsoft.pitest") version "1.19.0"
    jacoco
}
repositories { mavenCentral() }
kotlin { jvmToolchain(21) }
dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    testImplementation(kotlin("test"))
    testImplementation("org.junit.jupiter:junit-jupiter-params:5.13.4")
    testImplementation("io.kotest:kotest-property:6.0.3")
    testImplementation("io.kotest:kotest-assertions-core:6.0.3")
}
tasks.test { useJUnitPlatform() }
tasks.jacocoTestReport { reports { xml.required.set(true); csv.required.set(true); html.required.set(false) } }
// Mutation testing. The package under test is set in gradle.properties.
pitest {
    junit5PluginVersion.set("1.2.3")
    pitestVersion.set("1.20.6")
    targetClasses.set(listOf(property("pitTarget") as String))
    excludedClasses.set((property("pitExclude") as String).split(",").filter { it.isNotBlank() })
    targetTests.set(listOf("*"))
    avoidCallsTo.set(listOf("kotlin.jvm.internal"))
    outputFormats.set(listOf("XML", "HTML"))
    timestampedReports.set(false)
    threads.set(2)
}
