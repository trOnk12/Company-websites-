# Keep secrets out of receipt-service logs

The [course exercise](https://pachulski.dev/course/security/chapter-accounts-delegated-authority-and-recovery.html#lesson-4)
starts with a receipt API that has to explain why it returned 401 or 503. Python 3 is the only dependency.
Run this from the repository root.

```sh
python3 labs/security-logging/check.py -v
```

Predict the full event before running the test. The 401 case must produce the following JSON object.

```json
{"event":"authentication_required","request_id":"00000000-0000-4000-8000-000000000042","status":401}
```

The 503 case changes the event to `receipt_service_unavailable` and the status to 503. The request ID
comes from the service. In a real service, generate a fresh random UUID for each request and pass it
between the components that handle that request. The test reuses a fixed UUID so both outcomes can be checked.
The fixture's bearer token, email and incoming request ID are invented.

Try a safe failing change by removing `"status": status` from the generated object. Both subtests now
fail because the event is missing the field that tells the on-call engineer what the client saw.
Expect `FAILED (failures=2)`. Restore the field and rerun for `OK`. Next change the fixture's email and
caller-supplied ID. The expected output stays the same because neither input belongs to the event.
A separate check uses a second service ID and verifies it reaches the event.

The program checks the JSON line before collection. For a service release, assert the same policy on
the collected event, and check the proxy, framework error reporter and crash reporting paths separately.
Access and retention controls still apply to the approved fields.

[OWASP · Data to exclude](https://cheatsheetseries.owasp.org/cheatsheets/Logging_Cheat_Sheet.html#data-to-exclude)
lists access tokens among the values to keep out of ordinary logs.
