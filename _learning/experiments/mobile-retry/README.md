# Can an AI reviewer tell whether one tap saved two trips?

## Prediction recorded before the Playwright runs

The client sends a trip once and retries after a simulated gateway timeout.
A check of the final response should pass both when the server saves one
trip and when it saves two. Request details should reveal a changed key.
Even a stable key should be insufficient evidence of the stored row count.

Use three isolated trials. Keep the key and deduplicate, rotate the key
and deduplicate, then keep the key and skip deduplication. No external API.
Use two fresh AI reviewers with the same task and no access to the code
or one another. Give one only the client test results and request evidence
available through Playwright's trace CLI. Give the other that evidence
and a read of a reopened database. Score exact row counts separately
from warranted uncertainty. A guessed count is not evidence. Also check
whether each reviewer can identify a changed key. Publish all answers
even if the tool cannot expose request details. The unit is a single
demonstration, not a population of models. This is a learning note.

## Exploratory follow-up, added after the packet reviews

Could an agent retrieve the evidence itself? The first two text replies
abstained without the database and supplied the counts with it. Repeat in
two new sessions using the actual CLI and, in one session, read-only SQL
on copies of the three weak-run SQLite files. Prediction before this step:
same abstentions and counts. Check the command that actually ran as well
as the answer. The grade is about what can be justified on these artifacts.

## Reproduce the result

The files run in Lake, Hill, Port order. Lake keeps the key without the
unique index. Hill changes it with the index in place. Port keeps both.
Each trial has its own server and empty database, so order is immaterial.

Copy only `trips.spec.cjs`, `playwright.config.cjs` and `replay.cjs` to
a fresh, empty folder outside the website. Use Node 24.24.0 and run:

```sh
npm init -y
npm install --save-exact playwright@1.62.1
node replay.cjs
```

Run one replay at a time. Playwright replaces the contents of the
`weak/` and `strict/` output folders. The script writes `observed.json`.
Compare it with [the captured result](observed.json). The outer command
succeeds when the client checks pass, the storage check fails only for
Lake and Hill, and the request keys, stored keys and distances match.
Run `npx playwright test --output=manual` with `CHECK_STORAGE=1` in the
environment to see the individual failures. No browser binary is needed.

For the [agent reviews](reviews.md), take the packets from `observed.json`.
For the tool sessions, give each reviewer a clean directory with the files
`weak/trips-NAME/trace.zip` renamed to `NAME.zip` for lake, hill and port.
Give only the last reviewer copies of the matching `trips.sqlite` files
renamed to `NAME.db`. Adjust the working directory in the prompt.
Use the same installed Playwright package and Python 3 for read-only SQL.
The test records synthetic requests only. Recreate the traces locally
to avoid distributing machine-specific metadata. Agent responses may vary.
