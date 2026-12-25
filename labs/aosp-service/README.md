# The process is running. Where is the sample?

[Try the scanner exercise in your browser](https://pachulski.dev/course/android/chapter-inside-aosp-follow-a-platform-service.html#lesson-4). The browser filters saved observations with SQL. The Python exercise below takes one step back. It asks a directory for the requested service name, then calls the function it finds there. The last part shows how to gather evidence for a real build.

## Two names for two jobs

The scanner example is fictional. Its startup instructions would look like this.

```text
service vendor.fieldlog /vendor/bin/fieldlog
    disabled

on property:vendor.fieldlog.enabled=1
    start vendor.fieldlog
```

Which name belongs in a startup check? Follow the first word after `service`. Init supervises `vendor.fieldlog`, so its state property is `init.svc.vendor.fieldlog`. The trigger property that requests a start is a different value. Setting a goal and observing its result are two steps.

Which name does the client need? It asks for `android.hardware.example.IFieldLog/default`. The interface identifies the available calls. The final part selects an instance. A service called `android.hardware.example.IFieldLog/backup` could implement every required call and still be the wrong answer to this lookup.

## Predict the first missing observation

Assume all three processes show `running`. Each row is a separate request. The listed registrations are allowed and visible in this example. The client always requests `default`.

| Scanner | Name visible to this client | What the registered function would return |
| --- | --- | --- |
| A | backup | OK |
| B | default | BUSY |
| C | default | OK |

Before running the program, write down who can reach the function. Pay special attention to A. The backup could deliver a reading if someone asked for it. Does this client ever call it?

Download [trace.py](trace.py) and run these commands in its folder with Python 3. No installation of Android tools is needed. The first two commands should finish with exit code 1. Each deliberately tests a rule that makes a false claim.

```sh
python3 trace.py --trust-running
python3 trace.py --trust-lookup
python3 trace.py
```

| Decision rule | Claims success for | False claims | Last output line |
| --- | --- | --- | --- |
| The process is running | A, B, C | A and B | checks=3 failed=2 |
| The requested service was found | B, C | B | checks=3 failed=1 |
| The requested operation returned a sample | C | None | checks=3 failed=0 |

Look inside `probe`. The directory maps a complete name to a function. Reading a missing key with `get` gives Python's marker for an absent value, `None`. The function exits early, so the backup cannot answer a request for the default service.

```python
read_sample = services.get(requested)
if read_sample is None:
    return "missing", "skipped"
return "found", read_sample()
```

Change just the requested name to end in `/backup`. Predict all three results before trying. A now reaches its function and would get OK. B and C only register default. The script checks the original observations, so it stops on the first mismatch. Restore the original name. To check a case with both names visible, save [test_trace.py](test_trace.py) beside the exercise and run `python3 test_trace.py -v`. The test records which function actually ran.

A missing reply deserves its own category. In the original A case the client explicitly recorded a failed lookup and skipped the call. If all we have is a missing log line, the outcome is unknown. A dashboard should count confirmed successes and retain unknowns for investigation.

## Find the two names in AOSP

Start with a real source file. In [one Android vibrator service declaration](https://android.googlesource.com/platform/hardware/interfaces/+/45263c60fa17f048fda4cbd715aad7a1a393c4b9/vibrator/aidl/default/apex/com.android.hardware.vibrator.rc), the init name is `vendor.vibrator-default`. In the [AIDL HAL documentation](https://source.android.com/docs/core/architecture/aidl/aidl-hals), the example lookup name is `android.hardware.vibrator.IVibrator/default`. The two references explain which name belongs where. Your installed build may use a different service, package or instance.

1. Choose a test emulator or device you administer. Identify the build, its service declaration and its device manifest. Check that the selected service is part of that build. Use the actual names from those files.
2. On a computer with [Android Debug Bridge](https://developer.android.com/tools/adb) and one connected test target, run the following read-only observations. The two example names apply only if they match that target.
3. Before the last command, predict which observation changes when just the requested instance changes. Compare the output text. The shell's exit status alone is insufficient.

```sh
adb shell getprop ro.build.fingerprint
adb shell getprop init.svc.vendor.vibrator-default
adb shell service check android.hardware.vibrator.IVibrator/default
adb shell service check android.hardware.vibrator.IVibrator/course_missing
```

The final name is a deliberate lookup miss if the build has no such instance. Compare with the original name and repeat the original observation. The [service command](https://android.googlesource.com/platform/frameworks/native/+/refs/heads/main/cmds/service/service.cpp) asks the service manager for an object. A blank property or a service invisible to the shell leaves several possibilities. Check the build, time, permissions and whether the service starts only on demand. A client with a different identity can see a different result.

4. In a platform test that is allowed to use that service, call a documented operation the device supports. For example, a platform test of the vibrator interface can call [getCapabilities()](https://android.googlesource.com/platform/hardware/interfaces/+/refs/heads/main/vibrator/aidl/android/hardware/vibrator/IVibrator.aidl) to read which features it reports supporting. Record the request, returned status and value. Reading capabilities only checks that operation. It leaves physical vibration untested.
5. On the same build, repeat the wrong-name lookup from that client. Restore the real name. Record the recovered lookup and repeat the original operation. A missing name should stop this attempt before the operation. If the operation instead failed after a successful lookup, investigate the implementation and its reply.

Keep the following record for review. Avoid serial numbers, account data and unrelated device logs.

| Observation | Baseline | Wrong name | Name restored |
| --- | --- | --- | --- |
| Build, declaration path and timestamp | | | |
| Init service name and state | | | |
| Client identity and full requested name | | | |
| Lookup returned an object or failed | | | |
| Operation, reply or reason it was skipped | | | |

**Evidence boundary.** Only the offline example ran here. No Android device or emulator participated. The source excerpts identify how to gather evidence. The professional check stays open until observations from one actual build are retained.

## References

Karim Yaghmour's [Embedded Android, chapter 6 and appendix D](https://www.oreilly.com/library/view/embedded-android/9781449327958/apd.html) motivates following an actual declaration and its trigger. Use the current platform sources for the rules on your build.

- [Init services, actions and properties](https://android.googlesource.com/platform/system/core/+/a3b721a32242006b59cb12bd62c9133632af3a2d/init/README.md)
- [Service manager lookup and access checks](https://android.googlesource.com/platform/frameworks/native.git/+/b9005758dcf78f89c6640ffb119b5b527a417928/cmds/servicemanager/ServiceManager.cpp)
- [Vendor interface objects](https://source.android.com/docs/core/architecture/vintf)
