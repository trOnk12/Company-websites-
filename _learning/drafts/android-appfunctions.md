---
title: An AppFunction is a bound service that an assistant finds through a search index
date: 2026-12-09
status: seedling
tags: [android, ai, appfunctions]
summary: AppFunctions let an AI assistant call a Kotlin function in your app instead of tapping through your screens. Underneath, it is an ordinary bound service that only system_server may call, plus an XML description of your functions that Android indexes when the app is installed.
---

## The gap

In February 2026 Google said Gemini can "show me pictures of my cat from Samsung Gallery" without opening the gallery. I couldn't picture what happens between the sentence and the photos. Does Gemini read the screen? Does the gallery app run a server? And who stops any other app from doing the same?

## The problem it solves

An AI agent is a program that turns a request in plain language into actions. An assistant, such as Gemini, is an agent the user talks to directly. On a phone, most useful actions live inside apps, and today an app offers only one way in: its screens.

An agent can use screens the way a person does: look at the pixels or the accessibility tree, find the right button, tap it, wait, look again. It works, but it is fragile, for three reasons:

- **Screens change.** A redesign, an A/B test or a dialog nobody expected moves the button. The agent was never told, because the screen is not a contract.
- **Every step is a guess.** The agent has to infer from the layout what "today's activity" means and where it is shown. One wrong guess, and the rest of the steps run on the wrong screen.
- **It is slow and visible.** Each tap waits for a screen to draw, and the user's phone is busy while it happens.

What the agent really wants is what a backend developer gets from an API: a list of functions, what each one takes, and what it returns.

## The click

An AppFunction is a Kotlin function in your app that you mark with an annotation. A build-time tool turns it into a written description that Android indexes, plus a service that only the system can call. An assistant reads the index to choose a function, and Android carries the call into your app's process and the result back out.

Google compares it to MCP (Model Context Protocol), a standard way for agents to discover and call tools, usually on a server. The docs call AppFunctions "the mobile equivalent of tools within the Model Context Protocol", with one difference: the function runs on the phone, inside your app, using the app's own data.

## Layer 1: the app describes its functions

You write a normal function inside a class that extends `AppFunctionService`, and you add two annotations:

- `@AppFunctionServiceEntryPoint` on the class: it names the service to generate and the XML file to write.
- `@AppFunctionDeclaration(isDescribedByKDoc = true)` on each function: the KDoc comment becomes the description the agent reads. Since 1.0.0-beta01 you must set `isDescribedByKDoc` yourself; it has no default.

Types you return, such as a data class, get `@AppFunctionSerializable`, so the library knows how to turn them into data that can cross to another process.

At build time, the AppFunctions compiler (a KSP processor, a plugin that reads your code and writes more code) produces two things. I built the example below and looked at both:

- **An XML file in your APK's assets** that lists every function: its ID, its description, each parameter (name, type, whether it is required) and the shape of the return type. For my example the function ID is `dev.pachulski.dogwalk.BaseDogAppFunctionService#getDayActivity`, the full class name plus the function name.
- **A concrete service class**, `DogAppFunctionService`, that extends your abstract one. Its `onExecuteFunction` is a `when` over the function ID that unpacks the parameters and calls your function.

The XML is the important part. It is a description an agent can read without running any of your code.

## Layer 2: Android finds and indexes them

You declare the generated service in your manifest. Three details in that declaration do all the work:

- an intent filter with the action `android.app.appfunctions.AppFunctionService`, so the system can find the service;
- `android:permission="android.permission.BIND_APP_FUNCTION_SERVICE"`, so only the system can connect to it (more in layer 3);
- a `<property>` that points at the XML file in your assets.

When an app is installed or updated, AppSearch, Android's on-device search engine, scans for services with that action, reads the property, parses the XML and stores one search document per function. In the public Android source, the apps indexer does exactly this: it queries services for the AppFunctionService action, then reads a property from each one to get the asset path.

So an agent never opens your app to learn what it can do. It searches the index, which already holds the descriptions from every app on the phone. The docs describe the same steps: the library "generates an XML schema file", and "the Android OS uses this file to index the available AppFunctions".

## Layer 3: a call crosses two process boundaries

A process is a running program with its own memory; Android runs every app in its own process, so one app cannot reach into another's memory. Binder is Android's mechanism for calling a method on an object that lives in another process. system_server is the process where Android's core services run.

An agent never talks to your app directly. Every call goes through system_server:

```
 Assistant app                system_server                      Your app's process
 (e.g. Gemini)            AppFunctionManagerService             (started if needed)
      |                            |                                    |
      | executeAppFunction(        |                                    |
      |   package, functionId,     |                                    |
      |   parameters)  -- Binder ->|                                    |
      |                            | 1. Is the caller allowed?          |
      |                            | 2. Is the function enabled?        |
      |                            |    (looked up in AppSearch)        |
      |                            | 3. Find the service with the       |
      |                            |    AppFunctionService action and   |
      |                            |    BIND_APP_FUNCTION_SERVICE       |
      |                            | 4. bindService(...)  -- Binder --->|
      |                            |                                    | onExecuteFunction:
      |                            |                                    | when (functionId) ->
      |                            |                                    | getDayActivity(date)
      |                            |<--------- result (callback) -------|
      |<---- result (callback) ----|                                    |
```

Step by step, from the Android source (`AppFunctionManagerServiceImpl`):

1. **The caller is checked.** system_server reads the caller's identity from Binder, so the caller can't lie about who it is. An app calling its own functions is always allowed. Any other caller needs `EXECUTE_APP_FUNCTIONS` or `EXECUTE_APP_FUNCTIONS_TRUSTED`.
2. **The function's enabled state is checked** in AppSearch. Your app can switch a function off at runtime, for example until the user signs in.
3. **The target service is resolved.** system_server looks for a service in the target package with the AppFunctionService action, and refuses one that isn't protected by `BIND_APP_FUNCTION_SERVICE`.
4. **system_server binds to your service** with `BIND_AUTO_CREATE | BIND_FOREGROUND_SERVICE`. If your app isn't running, Android starts its process. The call arrives over Binder. Your service rejects any caller that doesn't hold `BIND_APP_FUNCTION_SERVICE`, with the message "Can only be called by the system server."

The result travels back the same way, through a callback to system_server and then to the agent. The agent can cancel a call, and system_server passes the cancellation on to your app.

Two limits follow from this design, and both have a reason:

- **Only trusted apps can call other apps' functions.** `BIND_APP_FUNCTION_SERVICE` has protection level `signature`, so only apps signed with the platform key (in practice, system_server) can hold it. `EXECUTE_APP_FUNCTIONS` is `internal|role`: according to its comment in the platform manifest, it is "currently only granted to preinstalled / system apps having the ASSISTANT role". The docs say the same: discovering and calling other apps' functions "requires the privileged EXECUTE_APP_FUNCTIONS permission, which Android grants only to authorized system assistants". So you can't install a third-party agent from the Play Store and have it call your functions. The reason is the same as for any permission that acts on the user's behalf: a function can read private data or change it, so Android limits callers to the assistant the user chose.
- **Your function starts on the main thread.** The platform's `onExecuteFunction` is "always triggered in the main thread", and the generated service launches your function in a coroutine on `Dispatchers.Main`. A database read must switch threads itself (`withContext(Dispatchers.IO)`), as Google's own sample does. Otherwise a slow query freezes your app's UI while the assistant waits.

## Hands-on: "How active was my dog today?"

A small dog-walk tracker that records walks. One function answers the question. This compiles against AppFunctions 1.0.0 (setup and the generated files are in the "How I checked it" section).

```kotlin
/** How active the dog was on one day. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class DayActivity(
    /** The day this summary covers. */
    val date: LocalDate,
    /** Minutes the dog spent walking or running. */
    val activeMinutes: Int,
    /** The owner's daily goal, in active minutes. */
    val goalMinutes: Int,
)

@AppFunctionServiceEntryPoint(
    serviceName = "DogAppFunctionService",
    appFunctionXmlFileName = "dog_functions",
)
abstract class BaseDogAppFunctionService : AppFunctionService() {

    /**
     * Returns how active the dog was on a given day.
     *
     * @param date The day to summarise. Leave it out for today.
     * @return Active minutes for that day and the owner's daily goal.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getDayActivity(date: LocalDate? = null): DayActivity {
        val day = date ?: LocalDate.now()
        return DayActivity(day, WalkLog.activeMinutesOn(day), goalMinutes = 60)
    }
}
```

`WalkLog` is a stand-in for the app's database (an in-memory map), and the goal of 60 minutes is an example number. In the generated XML, the parameter `date` came out as `isRequired=false` because it has a default value, and the KDoc line "The day to summarise. Leave it out for today." became its description. That sentence is what tells the agent it can call the function with no arguments for "today".

The manifest entry, as the library's own documentation shows it:

```xml
<service
    android:name=".DogAppFunctionService"
    android:permission="android.permission.BIND_APP_FUNCTION_SERVICE"
    android:exported="true">
    <property
        android:name="android.app.appfunctions.schema"
        android:value="app_functions_schema.xsd" />
    <property
        android:name="android.app.appfunctions.v2"
        android:value="dog_functions.xml" />
    <intent-filter>
        <action android:name="android.app.appfunctions.AppFunctionService" />
    </intent-filter>
</service>
```

Gradle (`ksp` needs the KSP plugin):

```kotlin
implementation("androidx.appfunctions:appfunctions:1.0.0")
ksp("androidx.appfunctions:appfunctions-compiler:1.0.0")
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
```

I needed the last line: without it, the generated service didn't compile (`Unresolved reference 'CoroutineScope'`). The library uses coroutines internally but, in my build, they weren't on the app's compile classpath.

When the user asks "how active was my dog today?", the assistant finds `getDayActivity` in the index by its description, calls it with no `date`, and gets back a `DayActivity`, for example 45 of 60 minutes. It then answers in its own words. Your app never draws a screen.

## AppFunctions or UI automation?

In the same February post, Google announced a second path: a UI automation framework, in which Gemini carries out a task by operating the app's screens for the user, with "zero code" from the developer. The user can watch progress in a notification or a "live view", take over at any time, and Gemini asks before sensitive steps such as a purchase. At announcement it was an early preview on the Galaxy S26 series and some Pixel 10 phones, for a curated set of food delivery, grocery and rideshare apps in the US and Korea. That post is the only official description I found; I couldn't find developer documentation for it.

The two paths trade control for effort:

- **AppFunctions**: you write and maintain the functions. In return you decide exactly what an agent may do, the inputs are typed, the answer comes back as data, and a redesign of your screens breaks nothing. It fits the tasks your users ask for most, and anything that should return data rather than a screen.
- **UI automation**: no code from you. Android drives your existing screens, so every redesign is a chance for a task to fail, and you don't decide which flows an agent uses. It fits the long tail: tasks you will never write a function for.

They aren't exclusive. Google's own wording is that UI automation covers the cases where "not every interaction has a dedicated integration yet".

## Limits and open questions

- **Status.** The Jetpack library is stable: `androidx.appfunctions` 1.0.0 shipped on 18 November 2026, and 1.1.0-alpha01 on 2 December 2026. The docs page still says "experimental preview" and "subject to change". The platform API needs Android 16 (API 36); the library's `AppFunctionService` is marked `@RequiresApi(BAKLAVA)`, which is Android 16.
- **Who can call you.** In practice, the system assistant. To be called by Gemini, your app must go through Google's Connected Apps Platform developer preview; until your connected app is published, only listed testers can use it. I couldn't confirm which other assistants hold the permission on which devices. Google names Gemini, and Samsung Gallery on the Galaxy S26 as the first app.
- **Two kinds of caller.** The platform has a stronger permission, `EXECUTE_APP_FUNCTIONS_TRUSTED`, held by system packages with the `SYSTEM_UI_INTELLIGENCE` role. An app can mark its functions so that only these callers may use them, but, according to the platform manifest, "apps are not able to opt-out from caller having this permission". What the trusted role means on a given phone is up to the device maker; I couldn't check it.
- **Privacy is in your function's hands.** Whatever you return goes to the assistant and, likely, to its model. AppFunctions checks who may call you, not what you send back. Treat every function like a public API endpoint: return only what the request needs.
- **The public source lags the library.** The Jetpack 1.0.0 manifest uses the property `android.app.appfunctions.v2`, but the AppSearch indexer in public Android source still reads `android.app.appfunctions`. AppSearch is updated outside Android releases, so the v2 path is probably in a newer version that isn't public yet. That is a guess I couldn't confirm.
- **Old samples don't compile.** The API changed a lot during 2026. The Android 17 announcement in June still showed `@AppFunction` and `AppFunctionContext`; the first was renamed to `@AppFunctionDeclaration` and the second removed before 1.0.0. Check the date of any example you copy.

## Summary

Three layers, each with one job. At build time, a KSP processor turns your annotated Kotlin functions into an XML description and a generated service. At install time, AppSearch reads that XML through a manifest property and indexes every function, so an agent can find them without running your app. At call time, the assistant asks system_server over Binder; system_server checks the caller's permission and the function's enabled state, then binds to your service, which only system_server may call, and the result travels back the same way. Compared with an agent tapping through screens, you give the agent a contract instead of a layout, and in exchange you write and maintain the functions.

## How I checked it

- Read Google's February 2026 post, the AppFunctions overview page, the Jetpack release notes and the Android 17 announcement (links below), and the Google Maven index for `androidx.appfunctions`.
- Read the platform source in the Android Open Source Project at `frameworks/base` commit `1cdfff5` (`AppFunctionManagerServiceImpl`, `CallerValidatorImpl`, `ServiceHelperImpl`, `AppFunctionService`, the permission entries in `core/res/AndroidManifest.xml`) and the AppSearch apps indexer at `packages/modules/AppSearch` commit `d793059` (`AppsUtil`).
- Built the dog-walk app above with AppFunctions 1.0.0, AGP 9.3.2, Kotlin 2.3.0 and KSP 2.3.4. It compiled once I added the coroutines dependency. I read the generated service and XML, and checked that the APK contains `assets/dog_functions.xml` and `assets/app_functions_schema.xsd`. The project and the generated files are in this site's repository.
- Not checked: installing the app on an Android 16 phone, listing it with `adb shell cmd app_function list-app-functions`, or calling it from an assistant. Everything about the call path comes from reading the source, not from watching a call.

## Check yourself

- Can a third-party AI app from the Play Store call your AppFunctions?::No. Calling another app's functions needs `EXECUTE_APP_FUNCTIONS`, which is `internal|role` and, per the platform manifest, currently granted only to preinstalled or system apps with the Assistant role.
- Your app isn't running when the assistant calls `getDayActivity`. What happens?::system_server binds to your service with `BIND_AUTO_CREATE`, so Android starts your process, and the call then arrives over Binder.
- How does the assistant know what `getDayActivity` does without running your code?::From the XML that the AppFunctions compiler generated from your KDoc. AppSearch indexed it when the app was installed.
- Your function reads from Room without switching threads. Why is that a problem?::The generated service launches it on the main thread, so a slow query blocks your app's UI while the assistant waits.

## Sources

- [Android Developers Blog: The Intelligent OS: Making AI agents more helpful for Android apps (25 Feb 2026)](https://android-developers.googleblog.com/2026/02/the-intelligent-os-making-ai-agents.html)
- [Android Developers: Overview of AppFunctions](https://developer.android.com/ai/appfunctions)
- [Jetpack release notes: appfunctions](https://developer.android.com/jetpack/androidx/releases/appfunctions)
- [Android Developers Blog: Android 17 is here (June 2026)](https://android-developers.googleblog.com/2026/06/Android-17.html)
- [Google Maven: androidx.appfunctions versions](https://dl.google.com/android/maven2/androidx/appfunctions/group-index.xml)
- [AOSP: AppFunctionManagerServiceImpl.java, commit 1cdfff5](https://android.googlesource.com/platform/frameworks/base/+/1cdfff555f4a21f71ccc978290e2e212e2f8b168/services/appfunctions/java/com/android/server/appfunctions/AppFunctionManagerServiceImpl.java)
- [AOSP: CallerValidatorImpl.java, commit 1cdfff5](https://android.googlesource.com/platform/frameworks/base/+/1cdfff555f4a21f71ccc978290e2e212e2f8b168/services/appfunctions/java/com/android/server/appfunctions/CallerValidatorImpl.java)
- [AOSP: ServiceHelperImpl.java, commit 1cdfff5](https://android.googlesource.com/platform/frameworks/base/+/1cdfff555f4a21f71ccc978290e2e212e2f8b168/services/appfunctions/java/com/android/server/appfunctions/ServiceHelperImpl.java)
- [AOSP: AppFunctionService.java, commit 1cdfff5](https://android.googlesource.com/platform/frameworks/base/+/1cdfff555f4a21f71ccc978290e2e212e2f8b168/core/java/android/app/appfunctions/AppFunctionService.java)
- [AOSP: core/res/AndroidManifest.xml (permission definitions), commit 1cdfff5](https://android.googlesource.com/platform/frameworks/base/+/1cdfff555f4a21f71ccc978290e2e212e2f8b168/core/res/AndroidManifest.xml)
- [AOSP: AppSearch AppsUtil.java, commit d793059](https://android.googlesource.com/platform/packages/modules/AppSearch/+/d793059d56fcc0d93dbfa96484473bf63c7562f3/service/java/com/android/server/appsearch/appsindexer/AppsUtil.java)
