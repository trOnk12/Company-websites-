plugins {
    kotlin("jvm") version "2.5.0"
    kotlin("plugin.serialization") version "2.5.0"
    id("com.google.devtools.ksp") version "2.3.15"
}
kotlin { jvmToolchain(21) }
dependencies {
    // Android data layer, JVM builds of the same AndroidX libraries
    implementation("androidx.room3:room3-runtime:3.0.3")
    ksp("androidx.room3:room3-compiler:3.0.3")
    implementation("androidx.sqlite:sqlite-bundled:2.7.1")
    implementation("androidx.navigation3:navigation3-runtime:1.2.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.11.1")
    implementation("androidx.datastore:datastore-preferences-core:1.3.0")
    // Backend
    implementation("io.ktor:ktor-server-core:3.6.2")
    implementation("io.ktor:ktor-server-netty:3.6.2")
    implementation("io.ktor:ktor-server-content-negotiation:3.6.2")
    implementation("io.ktor:ktor-serialization-kotlinx-json:3.6.2")
    implementation("io.ktor:ktor-client-content-negotiation:3.6.2")
    implementation("org.jetbrains.exposed:exposed-core:1.6.1")
    implementation("org.jetbrains.exposed:exposed-jdbc:1.6.1")
    implementation("com.h2database:h2:2.4.240")
    implementation("io.insert-koin:koin-core:4.2.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
    testImplementation(kotlin("test"))
    testImplementation("io.ktor:ktor-server-test-host:3.6.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
}
tasks.test { useJUnitPlatform() }
