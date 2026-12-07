# Targets and dependencies (KMP puzzles 18, 19, 21)

Pinned: Kotlin 2.4.21, Ktor 3.6.1, OkHttp 5.5.1, Gradle 8.14.3, run on Linux x64 on 7 December 2026. Outputs are in `results/`.

| Puzzle | Command | What it shows |
|---|---|---|
| 18 | `gradle -PaddMingw compileNativeMainKotlinMetadata` | Adding a Windows target breaks nativeMain's Linux-only call, in the metadata compilation (`results/18-add-mingw.txt`) |
| 19 | `gradle jvmRun` | ktor-client-core with no engine compiles everywhere and fails at run time (`results/19-missing-engine.txt`) |
| 21 | `gradle -PokhttpInCommon compileKotlinLinuxX64` | A JVM-only library in commonMain: the plugin's message and Gradle's "No matching variant" (`results/21-jvm-only-in-common.txt`) |

`results/0-baseline.txt`: without the properties, both targets compile.
