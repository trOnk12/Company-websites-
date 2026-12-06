---
name: verify-change
description: Check that a Kotlin/Android change really works before saying it is done - compile, run the changed modules' tests, compile the app. Use when finishing a task, or when the user says "verify", "check it works" or "is it done?".
allowed-tools: Bash(./gradlew *), Bash(git diff *), Bash(git status)
---

# Verify a change

Run these in order and stop at the first failure. Run one Gradle command at a time.

1. **What changed:** `git status` and `git diff --name-only HEAD`. Map each changed `.kt` file to its module (the nearest folder with a `build.gradle.kts`).
2. **Tests of each changed module:** `./gradlew :<module>:testDebugUnitTest` (with flavors: `testDemoDebugUnitTest`).
3. **The app still compiles:** `./gradlew :app:compileDebugKotlin`. This catches implementations and test doubles you forgot after changing an interface.
4. **New behaviour has a test:** for each new public function or screen state, name the test that covers it. If there is none, write it, watch it fail on the old code if you can, then pass.

Report back in this shape:

- Modules tested: ... (passed / failed)
- App compiles: yes / no
- New tests: list, or "none needed because ..."
- Anything you could not check, and why.

Never report "done" if a step failed or was skipped. Say which step and paste the first error.
