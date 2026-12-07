// Three experiments for KMP puzzles 18, 19 and 21. Each is switched on with a Gradle property, see README.md.
plugins { kotlin("multiplatform") version "2.4.21" }

val addMingw = providers.gradleProperty("addMingw").isPresent       // puzzle 18
val jvmOnlyInCommon = providers.gradleProperty("okhttpInCommon").isPresent  // puzzle 21

kotlin {
    jvm { mainRun { mainClass.set("MainKt") } }
    linuxX64()
    if (addMingw) mingwX64()

    sourceSets {
        commonMain.dependencies {
            implementation("io.ktor:ktor-client-core:3.6.1")   // no engine anywhere: puzzle 19
            if (jvmOnlyInCommon) implementation("com.squareup.okhttp3:okhttp:5.5.1")
        }
    }
}
