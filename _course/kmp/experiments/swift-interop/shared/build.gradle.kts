plugins { kotlin("multiplatform") }
kotlin {
    listOf(iosArm64(), iosSimulatorArm64(), macosArm64()).forEach {
        it.binaries.framework { baseName = "Shared"; isStatic = false }
    }
    sourceSets {
        commonMain.dependencies {
            implementation(project(":model"))
            implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
        }
    }
}
