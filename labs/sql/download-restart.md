# The file is complete. Why did the phone still get three rows?

The original download promised bookmarks 9, 8, 7, 6, 5 in that order. The phone ended with 9, 8, 5. The [first investigation](feed-changes.md) showed how an edit and a deletion could cause this. Now all five rows are in a saved file. [Predict which page the phone will get](https://pachulski.dev/course/backend-ops/chapter-why-did-my-phone-download-only-three-of-five-bookmarks.html#lesson-5).

## Drop the reply

Save [download_restart.py](download_restart.py). Use Python 3.10 or later with SQLite 3.25 or later. Each experiment here is a standalone file using the standard library. Run the commands in the directory where you saved the file.

```sh
python3 -u download_restart.py --mutate advance
```

This command should exit with status 1. Find the two requests for `/exports/42?after=2` in the [recording](download-restart-output.txt). Cover the second reply. What did the server prepare? How many rows did the client actually receive before retrying?

| Event | Server | Client |
| --- | --- | --- |
| First page | Reads positions 1 and 2 from file 42 | Saves 9 and 8 |
| Server restarts | Reopens the same saved file | Still has only 9 and 8 |
| Page two | Prepares 7 and 6, then drops the connection | Receives no HTTP reply |
| Faulty retry | Starts after position 4 | Gets 5 and a successful status |

The number 42 identifies one fixed copy. The number after `after=` counts rows already saved by the client. A separate pipe lets the test inspect the unsent page. The client never reads that pipe.

The faulty version stores position 4 before the client receives anything. It replaces the requested 2 with the larger of 2 and 4 on the next read. HTTP 200 confirms that a read succeeded. Comparing the reply with the expected rows reveals that the read started in the wrong place.

## Repair the read

```sh
python3 -u download_restart.py
```

The corrected version checks the export owner and reads from the position in the request. The query puts the saved rows back in their original order.

```sql
SELECT position, id, created_at, title
FROM saved_rows
WHERE export_id = ? AND position > ?
ORDER BY position LIMIT 3;
```

Why ask for three rows when a page holds two? After position 2 the service sees 3, 4 and 5. It returns only 3 and 4. Seeing 5 tells it to include `next=4` so the client knows to ask again. After position 4 only one row remains. The reply contains bookmark 5 and no further position.

The client receives 7 Elm and 6 Ash on the retry. Check the original title of 9, too. The live title was already Live Oak before the first request. The reply says Oak because even the first page came from the copy. Repeating a GET against a changing resource would not by itself preserve these values.

A separate process runs with a different test account. The same address produces 404 and no bookmark data. The example fixes the account when starting each local service. A real service needs to establish the caller’s identity independently and check access to the requested export on every call.

## Stop the client during a save

This independent experiment takes the same pages as fixed input. It uses a separate SQLite file for the client and no network. Save [client_checkpoint.py](client_checkpoint.py). Before running it, predict the position that a new process will read if the old one exits immediately after writing 4.

```sh
python3 -u client_checkpoint.py
```

The [browser version](https://pachulski.dev/course/backend-ops/chapter-why-did-my-phone-download-only-three-of-five-bookmarks.html#lesson-6) explicitly rolls back the unfinished change. In this script, the child process exits before inserting the rows, without normal cleanup. In each case only committed changes survive. In the first two runs it sees 4 just before it exits. Read the next line in each [recorded case](client-checkpoint-output.txt) to find what survived.

| Exit point | Saved position | IDs on reopening | Requests to finish | Final IDs |
| --- | ---: | --- | --- | --- |
| Position committed separately, rows still missing | 4 | 9, 8 | after 4 | 9, 8, 5 |
| One transaction still open | 2 | 9, 8 | after 2 and 4 | 9, 8, 7, 6, 5 |
| One transaction committed | 4 | 9, 8, 7, 6 | after 4 | 9, 8, 7, 6, 5 |

The successful test deliberately reproduces the first failure, then checks both sides of the repaired commit. Try `python3 -u client_checkpoint.py --mutate split` to put the early commit back into the repair. The check must fail. A restart can trust position 4 only if the corresponding records survived with it.

For an Android app using Room, inspect the block that saves the new page. Would a process stop between two separate writes let a paging key get ahead of its items? The Android example below shows how keys and rows can share a database transaction.

## Diagnose the incident

Before looking at the final count, ask three questions. Did page two exist in the version being read? Did the retry use the position the client requested? Did the client commit that position together with the actual rows? A single answer of “three rows” cannot distinguish the three failures.

The server test runs on loopback. A Python client plays the phone. The connection is closed before response headers. A second script tests a process exit with SQLite. Neither test runs Android or simulates power loss. A partial response, simultaneous downloads, expiry, sign-in and device-specific recovery require additional tests.

## References

- [HTTP semantics, section 9.2.2](https://www.rfc-editor.org/rfc/rfc9110.html#section-9.2.2) discusses repeating requests after a communication failure. [OWASP authorization guidance](https://cheatsheetseries.owasp.org/cheatsheets/Authorization_Cheat_Sheet.html#validate-the-permissions-on-every-request) covers permission checks on each request.
- [SQLite transactions](https://www.sqlite.org/transactional.html) explains the recovery guarantee. [Android Paging with a network and database](https://developer.android.com/topic/libraries/architecture/paging/v3-network-db) shows a Room transaction for page data and remote keys.
- Martin Kleppmann, [Designing Data-Intensive Applications, first edition, chapter 7](https://www.oreilly.com/library/view/designing-data-intensive-applications/9781491903063/ch07.html), provides background on atomic changes and consistent views.
