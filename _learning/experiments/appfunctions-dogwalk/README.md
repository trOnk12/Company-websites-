# AppFunctions dog-walk example

The smallest app I could write that exposes one AppFunction. It backs the card
`_learning/appfunctions-are-bound-services.md`.

- `app/src/main/java/.../DogFunctions.kt`: the code I wrote.
- `generated/`: what the AppFunctions compiler (KSP) produced from it, copied from
  `app/build/generated/ksp/debug/` so you can read it without building.

## Rebuild it

Needs the Android SDK with platform 37 (`sdk.dir` in `local.properties`) and Gradle 9.x.

```
echo "sdk.dir=$ANDROID_HOME" > local.properties
gradle :app:assembleDebug
unzip -l app/build/outputs/apk/debug/app-debug.apk | grep assets
```

Checked on 9 December 2026 with AppFunctions 1.0.0, AGP 9.3.2, Kotlin 2.3.0, KSP 2.3.4.
The APK held `assets/dog_functions.xml` and `assets/app_functions_schema.xsd`.

Not checked: installing it on an Android 16 device and calling the function
(`adb shell cmd app_function list-app-functions --package dev.pachulski.dogwalk`).
