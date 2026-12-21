# The rollback test passed. Then we ran without a Java compiler.

Ada reserves the last space in the west lot. We start a new version of the service. Ben reserves the last space in the east lot. We roll back to the old version.

Can the old service still find Ben’s reservation? What happens if he retries the same request?

Codex proposed a database migration. It passed the original tests and three migration scenarios, including a rollback. Then we changed how we launched the same code, and the new service failed before it could accept a single request.

## A restart can hide a broken rollback

The [parking lab](https://pachulski.dev/labs/parking-design/) is a Java 21 HTTP service backed by H2. Its [existing verifier](https://github.com/trOnk12/Company-websites-/blob/7fc3b57dcbb71b11b38b1826e61428a903054223/labs/parking-design/verify.py) races two clients for one space, checks retries, restarts Java and reads the winner back.

Now rename the physical table from `parking_session` to `reservation`. Keep the HTTP responses and support an operator reverting to the old binary on the same database.

We tried a deliberately simple control. Rename the table on startup, then update the SQL throughout the service. The existing verifier passed. After rollback, Ada’s reservation returned **404**.

The old version found no table under the name it knew, so its startup code created an empty one. Ada’s row was still in the renamed table. The original verifier started the same version twice. Our rollback check switched versions. It failed on Ada’s first read, before it could even try Ben’s request.

## Run yesterday’s binary

[Spotify’s engineers describe how they feed compact verification results back to Honk](https://engineering.atspotify.com/2025/12/feedback-loops-background-coding-agents-part-3). We borrowed the idea of an independent verifier. Our own script ran the checks locally. We did not use Honk or send the result back for a second proposal.

We kept the original verifier intact. For the runtime comparison, we added four steps. Each starts a new process against the same database file.

1. The old version creates Ada’s reservation.
2. The candidate must read Ada’s reservation and create Ben’s.
3. The old version must read both and treat Ben’s retry as a replay.
4. The candidate must still find Ben after the next upgrade.

Codex’s first proposal kept the old name as a view. An insert into the view ran a trigger that wrote to the new table.

```sql
CREATE VIEW IF NOT EXISTS parking_session
AS SELECT id, lot FROM reservation
```

After rollback, the old service read through the view. Its inserts ran a Java trigger stored **inside a SQL string**. The candidate read and wrote the `reservation` table directly.

On a full JDK the four steps passed. The old service found Ben and returned 200 on his retry. A retry of an existing reservation takes the read path. Would a new insert also work? In a separate suite of three transition tests we made the old version create Ben’s reservation after a rollback. That exercised the trigger, and the next upgrade could read the row.

## Who compiles a string?

Here are the first five lines of the trigger definition from the agent’s patch.

```sql
CREATE TRIGGER IF NOT EXISTS parking_session_insert
INSTEAD OF INSERT ON parking_session
FOR EACH ROW AS '
org.h2.api.Trigger create() {
    return new org.h2.api.Trigger() {
```

Look at the quote after `AS`. To the compiler building the service, everything inside that SQL statement is text. H2 has to turn the embedded Java into a working trigger at startup.

We compiled the service before each run and launched Java by absolute path. First we gave the child processes a search path with no compiler executable. The full JDK still passed. It could still compile the trigger in the JVM.

Then, keeping that same path, we restricted the modules visible to each process.

```sh
--limit-modules java.se,jdk.httpserver,jdk.unsupported
```

The unmodified service still worked. The candidate failed on its first start, while H2 was creating the trigger. The log included this line.

```text
Cannot run program "javac"
```

[H2’s source compiler](https://github.com/h2database/h2database/blob/version-2.3.232/h2/src/main/org/h2/util/SourceCompiler.java) can fall back to launching a compiler process. We had removed both ways to reach a compiler.

We repeated the run with exactly one more module, `jdk.compiler`. The trigger worked, even with no executable on the search path.

## Give the old table its name back

For this H2 2.3.232 database, we kept the rename and gave the new table a second name. This local repair removed both the view and the trigger.

```sql
CREATE SYNONYM IF NOT EXISTS parking_session FOR reservation
```

The legacy service could run its startup SQL, read the new rows and write through that name. The new version could read those writes too. Both versions used the same underlying table.

| Change | Original tests | Rollback on full JDK | Restricted runtime |
| --- | --- | --- | --- |
| Simple rename | Pass | Ada missing, 404 | Ada missing, 404 |
| Codex view and trigger | Pass | Pass | Startup failed |
| Local synonym repair | Pass | Pass | Pass |

A useful question to ask at review time is **what can this change do on the build machine that it cannot do where it runs?**

For a migration, keep the old binary and a database it created. Compile the candidate once for a given run. Start the sequence with the runtime profile you intend to deploy. Check both an existing reservation and a new insert before approving the migration.

## Reproduce the result

Run the following inside the downloaded project with a JDK 21, Python 3.10+ and the pinned H2 driver described in the README.

```sh
python3 replay.py work/h2.jar first repair
python3 runtime.py work/h2.jar baseline rename first repair
```

The first command runs the original verifier and three transition scenarios on a full JDK. The second runs only the four-start sequence under each runtime profile. It stops each case at its first failure and saves its trace in `work/`.

The comparison script exits successfully even if a candidate fails. Check the specific failure alongside the controls. Otherwise a timeout could pass for a missing compiler. Run this Python check from the same directory with assertions enabled.

```python
import json
from pathlib import Path

def result(candidate, profile):
    path = Path(f"work/{candidate}-{profile}.json")
    return json.loads(path.read_text())

assert result("baseline", "limited")["passed"]
assert result("first", "full")["passed"]
failure = result("first", "limited")
assert failure["passed"] is False
last = failure["trace"][-1]
assert last["version"] == "first"
assert 'Cannot run program "javac"' in last["error"]
assert "PARKING_SESSION_INSERT" in last["error"]
assert result("first", "compiler")["passed"]
assert result("repair", "limited")["passed"]
```

We tested a public teaching service on Linux, using real local HTTP calls and temporary H2 files. We requested one proposal with `gpt-6.3-astra` in Codex CLI 0.172.0-alpha.2. The CLI reported 18,852 input tokens including 11,520 cached, and 2,160 output tokens. The response took 59.233 s. The archive includes the original task and full reply. The agent saw the public source and original tests. The compiler restriction emerged during review and was absent from its prompt. The simple rename and synonym repair were separate local changes. No second model answer was evaluated. This experiment measures which checks distinguish the patches. It gives no estimate of how often agents fail.

The limited profile used [Java’s module switch](https://docs.oracle.com/en/java/javase/21/docs/specs/man/java.html#standard-options-for-java) on a JDK. We did not deploy a container, exercise simultaneous service versions, or simulate a crash in the middle of schema changes. Start each candidate on a fresh fixture. We did not test recovery on a database left behind by a failed trigger migration.
