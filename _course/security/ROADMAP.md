# Security outcomes from first request to release

| Step | Evidence to produce | Where to practise |
|---|---|---|
| Explain the blocks behind HTTPS | Given a full TLS 1.3 exchange, identify the client's independent checks and predict which failure stops a normal request. | [Foundations](course.json) and the [receipt exercise](practicum.json) |
| Diagnose a stored record that cannot be read | Use the supported key API, make a usable record, remove the disposable key, and check the recovery path. | [Keys and protected data](topics.json). A repeatable Android device run is open. |
| Review client authorization | Trace a request through a separate sign-in flow, token validation and the receipt ownership decision. | [Accounts and delegated authority](topics.json). An end-to-end integration fixture is open. |
| Keep diagnostic data useful and safe | Predict 401 and 503 output, remove a required field, restore it, then vary excluded values. Verify that only the permitted event data is produced. | [Local logging drill](../../labs/security-logging/README.md) |
| Rehearse a deployment | Verify certificate rotation with old supported clients. Capture what failure and recovery look like at the client. Check the log at the place it is stored and review each other component that can emit its own event. | The [local TLS rotation lab](../../labs/tls-pinning/README.md) verifies eight trust/name/leaf-pin cases and counts actual HTTP requests. Real Android deployment and collected logging checks remain open. |
