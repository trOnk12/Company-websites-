# Swift interop experiment (KMP course)

A small KMP module (`:shared`, which uses `:model` without exporting it) and a Swift command-line program that calls it.
It runs on a GitHub macOS runner (`.github/workflows/kmp-macos-experiment.yml`), because the Objective-C header,
the Apple binaries and the crash reports need macOS and Xcode. Pinned: Kotlin 2.4.21, kotlinx-coroutines 1.11.0, Gradle 8.14.3;
the runner's Xcode and Swift versions are written to `results/versions.txt`.

What it shows, and which puzzle uses it:

- `results/Shared.h`: the header Swift sees (puzzles 5, 6): `List<Int>`, `Int?`, a non-exported type, a sealed class, a Flow, suspend functions.
- `results/binaries.txt`: `lipo`, `vtool` (device vs simulator platform), `otool -L`, size (puzzles 25, 26, 31).
- `results/run.txt`, modes of `swift/main.swift`:
  - `memory`: when a Swift object held by Kotlin gets its `deinit` (puzzle 9);
  - `checked` / `unchecked`: a Kotlin exception with and without `@Throws` (puzzle 6);
  - `crash`: an uncaught Kotlin exception, and the crash report in `results/crashreports/` (puzzle 29).

To rerun: push a change under `_course/kmp/experiments/`, or start the workflow from the Actions tab.
