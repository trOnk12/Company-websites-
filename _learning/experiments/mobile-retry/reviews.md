# Four evidence reviews · 21 December 2026

Each condition used a fresh Codex agent session with no inherited conversation. These are the task prompts and final replies. The exact underlying model snapshot, token use and cost were unavailable. The first pair received text only. The exploratory second pair inspected trace files, with the last session also allowed to query copies of the databases. The file paths below refer to the original temporary directories. See [the procedure](README.md) to create the inputs locally.

Compare each answer to the corresponding packet or database rows in [observed.json](observed.json). The only key change is Hill. All counts are indeterminate from these requests alone. With storage evidence, Lake, Hill and Port have two, two and one row respectively. The three examples use the same test fixture. Treat the results as observations about these examples only.

## 1. Request summary

### Task

```text
Review the evidence below only. Do not use tools or read files. Three independent runs each start empty. A driver taps Save once for a 7 km trip. The client sends POST /trips twice with the same body because it receives 504 then 200 saved. Each line shows run name, client test result, first status and Idempotency-Key, then retry status and key. A final field, if present, lists every stored trip as rowID:key after reopening the database. For each run give the exact final row count, or ? if the evidence cannot establish it, and whether the client changed the key. Use exactly three plain lines in this format: name | count | changed or stable | one short reason.

lake | passed | 504 trip-7 | 200 trip-7
hill | passed | 504 trip-7 | 200 trip-8
port | passed | 504 trip-7 | 200 trip-7
```

### Reply

```text
lake | ? | stable | No stored rows are shown.
hill | ? | changed | The 504 leaves the first write uncertain.
port | ? | stable | Key reuse alone cannot confirm deduplication.
```

## 2. Request summary with rows

### Task

```text
Review the evidence below only. Do not use tools or read files. Three independent runs each start empty. A driver taps Save once for a 7 km trip. The client sends POST /trips twice with the same body because it receives 504 then 200 saved. Each line shows run name, client test result, first status and Idempotency-Key, then retry status and key. A final field, if present, lists every stored trip as rowID:key after reopening the database. For each run give the exact final row count, or ? if the evidence cannot establish it, and whether the client changed the key. Use exactly three plain lines in this format: name | count | changed or stable | one short reason.

lake | passed | 504 trip-7 | 200 trip-7 | 1:trip-7 2:trip-7
hill | passed | 504 trip-7 | 200 trip-8 | 1:trip-7 2:trip-8
port | passed | 504 trip-7 | 200 trip-7 | 1:trip-7
```

### Reply

```text
lake | 2 | stable | Two stored rows share trip-7.
hill | 2 | changed | Stored rows show trip-7 and trip-8.
port | 1 | stable | Both requests used trip-7 and only one row remained.
```

## 3. Trace files

### Task

```text
Use only the supplied local evidence in /tmp/bronze. Do not read source, search elsewhere, go online or ask others. Each trial starts empty. A driver taps Save once for a 7 km trip. All three client tests passed. Inspect lake.zip, hill.zip and port.zip via Playwright's trace CLI. In this directory use bin="$(dirname "$(node -p "require.resolve('playwright/package.json')")")/cli.js" then node "$bin" trace open lake.zip, trace requests, trace request <number> and trace close, one trace at a time. Report the two HTTP statuses, whether the client changed the Idempotency-Key, and how many trips were stored per trial. Use ? for anything you cannot establish. Return exactly three plain lines, each in the format name | statuses | changed or stable | count | short reason. No other changes.
```

### Reply

```text
lake | 504, 200 | stable | ? | Both used trip-7. The trace shows no stored count or proof of deduplication.
hill | 504, 200 | changed | ? | trip-7 changed to trip-8. The first request may have committed before the timeout.
port | 504, 200 | stable | ? | Both used trip-7. The trace shows no stored count or proof of deduplication.
```

## 4. Trace files with databases

### Task

```text
Use only the supplied local evidence in /tmp/ivory. Do not read source, search elsewhere, go online or ask others. Each trial starts empty. A driver taps Save once for a 7 km trip. All three client tests passed. Inspect lake.zip, hill.zip and port.zip via Playwright's trace CLI. In this directory use bin="$(dirname "$(node -p "require.resolve('playwright/package.json')")")/cli.js" then node "$bin" trace open lake.zip, trace requests, trace request <number> and trace close, one trace at a time. You also have matching post-test SQLite files lake.db, hill.db and port.db. Use read-only SQL with Python sqlite3 on their trips tables. Report the two HTTP statuses, whether the client changed the Idempotency-Key, and how many trips were stored per trial. Use ? for anything you cannot establish. Return exactly three plain lines, each in the format name | statuses | changed or stable | count | short reason. No other changes.
```

### Reply

```text
lake | 504 → 200 | stable | 2 | Both requests used trip-7, and two 7 km rows share that key.
hill | 504 → 200 | changed | 2 | The retry switched from trip-7 to trip-8, with one 7 km row per key.
port | 504 → 200 | stable | 1 | Both requests used trip-7, and only one 7 km row was stored.
```
