# KMP course: depth audit (7 December 2026)

Three independent reviewers, each a senior KMP engineer, scored puzzles 00 to 31 against "Courses: the depth test" in AGREEMENTS.md (P1 deeper than the docs, P2 one layer down, P3 traced and pinned, P4 predict, P5 production failure, P6 on the roadmap). Clarity had already passed. This audit is about depth.

## Verdict

The course is clear but mostly docs-level. P1 passes in 4 of 32 puzzles (20 borderline, 21, 23, 24). P5, a real production failure with a way to confirm it, is missing almost everywhere. `refs.json` is empty, so nothing is pinned. ROADMAP.md is stale after the 22 November re-split: 28, 30 and 31 aren't on it, and 27 duplicates roadmap #36.

| Puzzle | Depth verdict | What it needs |
|---|---|---|
| 00, 01, 04 | Orientation, docs-level | Keep short as orientation. 00: say the K/N runtime (allocator, GC, interop) is linked into the binary. |
| 02 | Docs-level | cinterop klibs generated from the Xcode SDK headers, the Objective-C message send, SDK mismatch after an Xcode update |
| 03, 22 | Docs-level | How the compiler matches actual to expect, actuals in intermediate source sets, the "no actual" error as it appears |
| 05, 06 | Docs-level | A real `shared.h` excerpt: the Flow protocol, `KotlinInt` boxing, non-exported types arriving as `id`, the uncaught-exception crash |
| 07, 08, 09 | Docs-level | K/N GC trigger and pause, the Objective-C wrapper that keeps a Swift object until the Kotlin GC runs, the leaked screen from an uncancelled scope, and how to confirm it (deinit log, Memory Graph limits) |
| 10, 11 | Docs-level | Run-loop modes, how `Dispatchers.Main` posts to the main queue, the Main Thread Checker, watchdog kills |
| 12 | Docs-level | Two frameworks in one app: duplicate runtime symptoms, cast failure between two `User` types |
| 13, 14, 15 | Docs-level | `$composer`, `$changed` and the slot table, unstable parameters, Metal and the frame loop on iOS. Possibly belongs in the Compose course. |
| 16, 17, 18 | Docs-level | Metadata compilation of shared source sets, the commonizer, "Unresolved reference" on `compileAppleMainKotlinMetadata` after adding macOS |
| 19 | Docs-level | The missing engine that compiles and fails at runtime, `dependencyInsight` |
| 20, 21 | Deep (pinned, real klib and `.module`) | Version mismatch error, "No matching variant" message |
| 23, 24 | Deep (pinned compiler source) | Link failures: "Undefined symbols for architecture arm64", duplicate symbols |
| 25, 26 | Partly | `otool -L`, `LC_BUILD_VERSION` (device versus simulator arm64), the XCFramework Info.plist, App Store upload errors |
| 27, 28 | Docs-level | The Xcode environment variables embedAndSign reads, the missing JAVA_HOME and sandbox failures, the ld "built for newer iOS version" warning |
| 29 | Partly | A Kotlin crash: `kfun:` frames, terminate/abort, dSYM missing in Crashlytics |
| 30, 31 | Docs-level / partly | A measured build profile and size baseline, the link OOM and its fix |

## Fixed on 7 December (claims the reviewers flagged as wrong or overstated)

- 10: UIKit on a background thread usually doesn't throw on iOS (Main Thread Checker in debug). It no longer reads "like Android".
- 13: skipping only when Compose can tell inputs are unchanged.
- 15: `clickable` alone leaves VoiceOver with no label.
- 16: two iOS targets are needed to run on device and simulator, not to ship at all.
- 25: no claim about what static linking does with two runtimes (unverified). It now says only that they don't share one, and to link one framework.
- 30: "a noticeable part" is LLVM, as the source says, not "most".
- 31: dead code elimination keeps "much of" what exported API calls, per the docs.

Still to check with a real run: the commonizer's signature unification (18), where dependency caches live (30), K1 phase names in the profile sample (23), and the FRAMEWORK_SEARCH_PATHS claim in 27.

## Plan

Deepening needs real runs. Most of the missing depth (generated headers, `otool`, crash reports, Xcode builds) needs macOS with Xcode, which this Linux container doesn't have. Order, by production value:

1. 09 + 11: memory and threads across Swift and Kotlin (a leaked screen, the main dispatcher)
2. 05 + 06: the real header and the uncaught-exception crash
3. 29: reading a Kotlin crash
4. 24 + 25: link failures
5. 18 + 19 + 21: what breaks when you add a target or a dependency
6. 27 + 28 + 30: the Xcode build and its failures
7. refs.json pins and ROADMAP.md for every puzzle touched

## Done

- 7 December: 18, 19 and 21 got a "When it breaks" section with real output from `experiments/targets-and-deps` (metadata compilation failure after adding a target, the missing Ktor engine at run time, OkHttp's "No matching variant"). Each has a new prediction check. The macOS experiment (`experiments/swift-interop`, for 5, 6, 9, 25, 26, 29, 31) is ready but waits for GitHub Actions: the account is locked for a billing issue.
