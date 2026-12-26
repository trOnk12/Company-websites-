# A short response and an expired bookmark file

A phone is downloading a saved copy of five bookmarks. Behind each file
number is a fixed list. The number after `after=` is a position **in that file**.

| File | From position 0 | After position 2 | After position 4 |
| --- | --- | --- | --- |
| 42 | 9, 8 | 7, 6 | 5 |
| 43 | 10, 9 | 7, 5 | 4 |

## Predict all five IDs

1. At test time 99, the phone gets 9 and 8 from file 42. The next HTTP response
   starts with 200 but closes before sending the number of bytes promised by
   `Content-Length`. Where should the next request start?
2. The next attempt does get a complete page for 42. Hold that page before it can
   reach the code that updates the file. At time 100 another retry receives 410
   because file 42 expired. The replacement is file 43. What would the phone
   assemble if it kept its old first two rows and resumed after 2 in file 43?
3. Start file 43 from position 0. Now let the held reply for file 42 reach the
   code that applies pages. What would the app assemble if it accepted this
   reply and used its next position?

## Run the schedule

From the repository root with Python 3.10+ and SQLite:

```sh
python3 -u labs/sql/export_expiry.py
python3 -u labs/sql/export_expiry.py --mutate reuse-position
python3 -u labs/sql/export_expiry.py --mutate accept-late
```

[Captured output](export-expiry-output.txt). The first run should exit 0.
Each deliberate fault should exit 1 at the exact-file check. The HTTP requests
and short body use a real TCP connection. The test clock changes in the
harness. A successful response is read over HTTP and held in memory to control
when the application sees it. The replacement already exists in SQLite. This
exercise has no mobile persistence, real sign-in, background cleanup or file
creation under load.

## Explain the result

- A short body leaves the first two rows and position 2 intact. A 200 response
  begins with headers. The client must still read and validate the body before
  it applies the page.
- A position has meaning within a file. Carrying position 2 and its old rows
  into file 43 produces 9, 8, 7, 5, 4.
- Starting at 0 repairs that path. The complete reply from file 42 must still be
  checked against the current file at the point where it would be applied.
  Accepting the held reply produces 10, 9, 7, 6, 4.
- All three outcomes have five distinct IDs. Compare the exact ordered IDs
  against file 43. In a real app, save the matching rows and next position
  together, then switch the visible file when its download completes.

## Change the test

Change file 43 so that its page two matches file 42. The final IDs can now
agree even when the stale reply was applied. Record each applied reply's file
number or give one row a different title. Predict which check still detects
the broken rule. A further test should stop the phone while it switches the
active file and verify the saved rows and progress after startup.

## References

- [RFC 9110 §15.5.11](https://www.rfc-editor.org/rfc/rfc9110.html#section-15.5.11) defines 410. This service retains expiry metadata for already known files. An unknown file gets 404.
- [RFC 9112 §8](https://www.rfc-editor.org/rfc/rfc9112.html#name-handling-incomplete-messag) covers incomplete HTTP/1.1 messages.
- [SQLite transaction control](https://www.sqlite.org/lang_transaction.html) explains why the file lookup and its page can share one database view.
- Martin Kleppmann, [Designing Data-Intensive Applications](https://dataintensive.net/), first edition, Chapter 7. Use its distinction between an operation and a transaction to review where local progress is saved.
