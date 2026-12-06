# CLAUDE.md for an Android / Kotlin project
<!-- Template from pachulski.dev/guides. Replace every <...>, delete what doesn't apply, keep it under ~100 lines. -->

## Build and test
- Build the app: `./gradlew :app:assembleDebug`
- Unit tests for one module: `./gradlew :<module>:testDebugUnitTest` (run the modules you changed, not the whole project)
- Lint and format: `./gradlew spotlessApply` then `./gradlew :app:lintDebug`
- Run only one Gradle build at a time. Two parallel Android builds can run this machine out of memory.

## Architecture
- Modules: `app` (entry point, navigation), `core:*` (data, database, network, model, ui), `feature:*` (one screen or flow each).
- A feature module depends on `core` modules only, never on another feature.
- Data flows one way: Room/DataStore/network → repository (`core:data`) → ViewModel (`StateFlow<UiState>`) → Compose screen.
- Repositories are interfaces with an `OfflineFirst...` implementation. Test doubles live in `core:testing`.
- Dependency injection: Hilt. New repositories are bound in `core:data/di/DataModule.kt`.

## Rules
- Write a failing test first, then the code. Run the module's tests before you say you're done.
- When you change an interface, update every implementation and test double, then compile the app: `./gradlew :app:compileDebugKotlin`.
- Collect flows in Compose with `collectAsStateWithLifecycle()`.
- Don't do disk or network work on the main thread; inject a dispatcher (`@Dispatcher(IO)`).
- Treat data from the server or other apps as untrusted: never use it directly as a file path, URL to load, or SQL.
- Don't change library versions in `gradle/libs.versions.toml` unless the task asks for it.

## Where things are
- Strings: `<module>/src/main/res/values/strings.xml`, one file per module.
- Design system components: `core/designsystem`.
- Screenshot tests: `<module>/src/test/screenshots`. Record with `./gradlew recordRoborazziDebug`.

## Don't
- Don't commit, push or open pull requests unless asked.
- Don't edit generated files under `build/`.
