---
title: How does the database choose a winner?
short: How does the database choose a winner?
summary: Follow Ada and Ben as they try to take the last space from the same database.
takeaway: Check that a space is free at the moment you take it. Save the booking only when that change succeeds.
---

## The problem

In puzzle 2, two copies of the parking program shared one database. Ada’s request reaches one copy and Ben’s reaches the other. Each reads “1 free,” subtracts one and writes “0 free.” If each also saves a booking, both drivers get B12. The final count of zero hides the mistake.

To follow the diagram, picture Ada changing the count first. A transaction is a group of changes the database saves or undoes together. The database locks the row with the free-space count, which makes Ben’s update wait. A commit keeps Ada’s changes. A rollback undoes her unfinished changes. Decide what Ben should see after each outcome.

## See it

```diagram conditional-write
```

## The building block

For one attempt, start a transaction, add the booking and try to subtract one from the lot’s free-space count. Put the check “free > 0” in the update that subtracts one. Picture a clerk who writes down Ben’s name in pencil, then erases it if the last spot is already taken. The database’s transaction lets the program undo that booking.

In PostgreSQL’s default mode, called Read Committed, Ben’s update waits while Ada holds the lock. Once Ada commits, PostgreSQL checks Ben’s “free > 0” against the new value, zero. It changes zero rows. If Ada instead rolls back, Ben can take the space. The program reads the number of rows changed and uses it to decide whether to save Ben’s booking or undo it.

The two statements below do the work for one booking. Each question mark is a placeholder. The program supplies the booking’s reference and lot name to the first statement, then the same lot name to the update. Since the lot name identifies one row in this example, that update can change at most one row.

```sql
INSERT INTO parking_session
  (id, lot)
VALUES (?, ?);

UPDATE lot
SET free = free - 1
WHERE name = ?
  AND free > 0;
```

## Run the same condition twice

The first three statements create two tables and give west one free space. In the setup, “text” stores names and “integer” stores whole numbers. The “primary key” rule prevents two rows from sharing the same lot name or, in the second table, the same driver name. The insert adds one row.

Each block starts a transaction, adds the driver’s booking, then subtracts one only if the count is still positive. `RETURNING` shows the new free count for each row the update changed. The word “as” names a result column so you can tell Ada's result from Ben's. The last question pairs each saved driver’s name with the free count for the only lot in the example.

Before pressing Run SQL, write down three predictions: what Ada’s update shows, what Ben’s update shows and whose name appears at the end.

```sql run
CREATE TABLE lot (
  name TEXT PRIMARY KEY,
  free INTEGER
);
CREATE TABLE grant_log (
  driver TEXT PRIMARY KEY
);
INSERT INTO lot
VALUES ('west', 1);

BEGIN;
INSERT INTO grant_log
VALUES ('Ada');
UPDATE lot
SET free = free - 1
WHERE name = 'west'
  AND free > 0
RETURNING free AS after_ada;
COMMIT;

BEGIN;
INSERT INTO grant_log
VALUES ('Ben');
UPDATE lot
SET free = free - 1
WHERE name = 'west'
  AND free > 0
RETURNING free AS after_ben;
ROLLBACK;

SELECT driver, free
FROM grant_log
CROSS JOIN lot;
```

The first result contains a row whose value is zero. That is a successful write: Ada took the last space. The second result contains **no row**. Ben's condition failed. The last result contains Ada and zero free spaces. Ben's rollback removed his provisional grant.

Run a deliberate mistake: change only Ben’s rollback to a commit. Will the free count show that anything went wrong? It still says zero, but the final query now lists both drivers. This is why the service checks the affected-row count before choosing either branch. The SQL above spells out the application’s two decisions for this exact one-space schedule.

In the reservation service the condition requires a positive free count and a provisional grant already exists in the same transaction. This is the branch that turns the database result into a reply. The variable named take holds the update with its placeholder ready to fill. Executing it returns its affected-row count, the number of rows it updated.

```java
take.setString(1, lot);
if (take.executeUpdate() == 0) {
    db.rollback();
    return new Reply(409, "full");
}
db.commit();
return new Reply(201, lot);
```

A count of zero does not automatically undo the provisional grant. The explicit rollback does that. The browser example runs statements in a chosen order on SQLite. The PostgreSQL exercise below uses two live connections to measure the wait that can precede the same decision.

## Go deeper: How can zero be a result or a row count?

Start just after Ada has taken the last space. The west lot still has a row in the table, and its free count is 0. Ben's program can ask how many lot rows pass the check, or it can try to write and ask how many rows the write changed. Counting and writing are separate operations.

Predict the four results in order before running the SQL:

1. The first query uses “count(*)” to count the rows that pass both checks after “WHERE”. It asks for one total, so its answer has one result row even when the total is zero.
2. The update tries to subtract one using those same checks. “RETURNING free” gives back the new free count for each row the update touched. How many result rows do you expect, and what would be in them?
3. SQLite's “changes()” asks how many rows the preceding write affected. Read it right after the update, before another write. The answer itself is one result row.
4. The last “SELECT” reads the saved free count without applying the positive-count check. Predict its value too.

Press **Run SQL** and compare the result labels such as “Result 2 · 0 rows” with the values inside each result. Every run starts with a fresh copy of the setup.

```sql run
CREATE TABLE lot (
  name TEXT PRIMARY KEY,
  free INTEGER
);
INSERT INTO lot
VALUES ('west', 0);

SELECT COUNT(*) AS matches
FROM lot WHERE name = 'west' AND free > 0;

UPDATE lot SET free = free - 1
WHERE name = 'west' AND free > 0
RETURNING free;

SELECT changes() AS changed;
SELECT free FROM lot WHERE name = 'west';
```

Result 1 has one cell with the value zero under “matches”. Result 2 is empty. Result 3 has one cell with the value zero under “changed”. Result 4 has one cell with the value zero under “free”. The three zero values answer three different questions. The service uses Result 3's kind of information to decide whether it can save Ben's booking. A separate count before the update cannot protect the write on its own. Another request could take the space between the two statements.

**Break the write.** Choose **Edit SQL** and remove the final check from the update's “WHERE” line so that it reads “WHERE name = 'west'”. Leave the counting query alone. Predict whether the first result changes. Run it. The count still says 0, but the update now returns −1, the write affected one row and the stored free count is −1. The edit lets the write pass even though the count correctly observed a full lot.

**Repair and transfer.** Choose **Restore original SQL** and run it to recover the empty update result and stored zero. In the still-open editor, change only the starting “('west', 0)” to “('west', 1)”. Before running, predict whether an update result containing zero means Ben took a space. Verify that Result 2 now has one row with zero and Result 3 reports one changed row.

- Another program sees zero in the update result and refuses the booking. What should it check?::Check how many rows the update affected. One returned row with a new free count of zero means the last space was taken. An empty update result means the condition matched no row in this exercise.

## Go deeper: Why would an old edit also change zero rows?

Suppose an operator opens a lot record at version 7. A second operator edits it and saves version 8. The first tries to save a new capacity only where the stored version still equals 7. Zero rows change. Here zero means the original version condition failed for an existing record. The service can return a conflict and ask the operator to review the current values.

This is optimistic concurrency control: the reader starts work without reserving exclusive access and validates its earlier observation at write time. The inventory statement above checks a different condition. If three spaces remain, two increments of demand can both succeed in sequence. Requiring the exact old version in that case could reject an otherwise valid reservation.

Two operators both opened version 7. Ada saves first. Predict the result of Ben's save and the capacity that the driver will read afterward.

```sql run
CREATE TABLE lot (
  name TEXT PRIMARY KEY, capacity INTEGER, version INTEGER
);
INSERT INTO lot
VALUES ('west', 10, 7);

UPDATE lot SET capacity = 12, version = version + 1
WHERE name = 'west' AND version = 7
RETURNING capacity, version;

UPDATE lot SET capacity = 8, version = version + 1
WHERE name = 'west' AND version = 7
RETURNING capacity, version;

SELECT name, capacity, version FROM lot;
```

The first update returns capacity 12 at version 8. The second returns no rows. The final read still shows capacity 12 at version 8. Remove only the version condition from Ben’s update. Now both saves report success and Ben silently overwrites Ada. Try a missing lot name too. The same empty result can mean a missing record or a stale version. The service needs more context before telling the client why the save failed.

- What should an editor reread after a version conflict?::The current values and their version, before deciding whether its intended change still makes sense.

## Go deeper: What if the rule spans different rows?

Two attendants are on duty. Each may leave if another remains. Two transactions read the same initial picture, see two attendants, then update different rows. Locking just each writer’s own row leaves the shared rule unprotected. This anomaly is called write skew. One repair makes both transactions lock the same duty record before deciding, so they take turns. Another uses serializable isolation, a mode where the saved results must be consistent with running the transactions one at a time. If the database stops one attempt to enforce that rule, retry it from the decision-making read.

- Does one changed row per writer prove that an attendant remains?::No. A per-write count does not prove the cross-row rule. Inspect the combined outcome.

## Try it

Run the browser lab. Start with one space, send both requests and inspect the surviving claims. Repeat with two spaces. Imagine committing the insert separately before decrementing the counter. Which row would survive a crash between the two commits?

[Run two competing reservations](https://pachulski.dev/labs/parking-design/#race)

### Predict the database result

Ada has changed the last free space to zero, but her transaction is still open. Ben tries the same update. A third connection starts an ordinary read. In PostgreSQL's Read Committed mode this read sees the value already saved when it starts, without seeing Ada’s unfinished change. Predict what it reads and what Ben’s update reports if Ada commits. Now change just one event: Ada rolls back. Which results change? Verify both the free count and the name on the surviving claim.

[Step through four PostgreSQL schedules](https://pachulski.dev/labs/parking-design/#isolation)


## Check yourself

- Why can a valid update affect zero rows?::The service never received the request >> A successfully executed statement can match nothing. >> the-building-block||*Its condition no longer matches::A successfully executed statement can match nothing.
- The final count says zero. Could both drivers still have a booking?::*Yes, if both saved a booking and wrote zero||No, zero proves that only one driver booked >> Two attempts could write the same count. Check the booking records. >> the-building-block::The count alone can hide two bookings.
- What disappears when Ben rolls back?::Ada's committed grant >> Each attempt owns its own transaction. >> the-building-block||*Ben's uncommitted grant::Each attempt owns its own transaction.

## Sources

- [PostgreSQL · Transaction Isolation](https://www.postgresql.org/docs/17/transaction-iso.html) — “it will attempt to apply its operation to the updated version of the row”
- [SQLite · Aggregate Functions](https://www.sqlite.org/lang_aggfunc.html) — `count(*)` “returns the total number of rows in the group”
- [SQLite · RETURNING](https://www.sqlite.org/lang_returning.html) — “one result row for each database row that is deleted, inserted, or updated”
- [SQLite · changes()](https://www.sqlite.org/lang_corefunc.html#changes) — “the most recently completed INSERT, DELETE, or UPDATE statement”
- [PostgreSQL · UPDATE](https://www.postgresql.org/docs/17/sql-update.html) — “If `count` is 0, no rows were updated by the query”
- Further reading for the save-or-undo boundary: [Designing Data-Intensive Applications, 2nd ed. · Glossary, “atomic”](https://www.oreilly.com/library/view/designing-data-intensive-applications/9781098119058/glossary01.html)
