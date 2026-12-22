---
title: Can two tickets claim the same chair?
short: Can two tickets claim the same chair?
summary: Find the double booking that a correct ticket count misses.
takeaway: Check the exact event and seat on each active ticket. Let the database enforce one active claim per pair and check what the second buyer receives.
---

## The problem

In the previous puzzle you checked which receipts survived by reading them one by one. Do the same here with tickets. The ticket service is the part of the app that accepts purchases. It saves each successful purchase in a database, where it can look up the ticket again later.

The hall has two chairs, B12 and B13. It hosts a Friday show and a Saturday show. Ada buys Friday B12. Ben also requests Friday B12. The proposed design only checks that fewer than two tickets have been sold for Friday.

| Before Ben buys | Value |
| --- | --- |
| Friday tickets already sold | 1 |
| Friday seats in the hall | 2 |
| Friday chair already taken | B12 |
| Friday chair still free | B13 |

If the service checks the count and saves exactly the chair Ben asked for, what will his ticket say?

## See it

```diagram seat-review
```

## The building block

The count allows Ben's purchase because one sale has used only half of Friday's capacity. After the purchase there are two tickets for a two-chair hall. Both tickets say B12 and B13 is empty. This failure can happen even if purchases are handled one at a time.

An **active ticket** currently gives its owner the right to sit in that chair. A cancelled ticket can stay in history without giving anyone that right. An event here is one performance of the show. The exact rule is “At most one active ticket for a particular event and seat.” Friday B12 and Saturday B12 are different claims. An old cancelled Friday B12 ticket can sit beside a new active Friday B12 ticket in history.

Think of the usher's list. The total tells the usher how many people should arrive. The line for Friday B12 tells the usher whom to seat there. The database must check the same two details that the usher checks.

A table stores one ticket per row. Each row has an ID, an event, a seat and a number that says whether the ticket is active. The number 1 means active and 0 means cancelled in this exercise.

Use a **partial unique index**, a database rule that blocks duplicate values among the rows that meet a condition. Here the two values are the event and seat, and the condition is `active = 1`. Every attempt to save an active ticket goes through this rule. The service can send a confirmation after the database makes the new ticket final. That step is called a commit. If the seat rule rejects the second attempt, the service returns “Seat taken.”

## Run the failure and repair

SQL is the language used to give the database commands. The browser runs these commands using SQLite, a database that runs here on the page. Each run starts empty. The first two commands create the table and add the active seat rule. The next three commands try to add tickets for Ada on Friday, Ben on Friday and a buyer on Saturday.

For Ben, `ON CONFLICT ... DO NOTHING` skips the attempt if the database finds a duplicate. Each trial ticket has a different ID, so Ben's only possible duplicate here is the active Friday B12 pair. `RETURNING` reports the ID only if the database adds a row. An empty result for Ben means he has no newly saved ticket. In a real purchase, apply the seat-taken reply only to a conflict on the seat rule.

```sql run
CREATE TABLE ticket (
  id INTEGER PRIMARY KEY,
  event TEXT NOT NULL,
  seat TEXT NOT NULL,
  active INTEGER NOT NULL CHECK (active IN (0, 1))
);

CREATE UNIQUE INDEX one_active_seat
ON ticket(event, seat) WHERE active = 1;

INSERT INTO ticket VALUES (1, 'Friday', 'B12', 1);
-- If Ada cancels, put her UPDATE here, before Ben arrives.
-- Result 1: the ID of Ben's ticket, if he receives one.
INSERT INTO ticket VALUES (2, 'Friday', 'B12', 1)
ON CONFLICT DO NOTHING
RETURNING id;
INSERT INTO ticket VALUES (3, 'Saturday', 'B12', 1);

-- Result 2: all active tickets across both shows.
SELECT id, event, seat FROM ticket WHERE active = 1 ORDER BY id;
-- Result 3: Friday's history, including cancelled tickets.
SELECT id, active FROM ticket WHERE event = 'Friday' ORDER BY id;
```

Click “Run SQL.” The first result is Ben's attempt. It has zero rows. The second shows active tickets 1 and 3. The last shows Friday history, which has only ticket 1 and its active flag of 1.

1. **Break the rule.** Click “Edit SQL” and remove the two lines that create the index. Predict Ben's returned ID and the two Friday rows before running again. Ben now gets 2 and both Friday tickets are active.
2. **Restore the rule.** Click “Restore original SQL” and rerun. Verify that Ben gets zero rows and Saturday still has B12.
3. **Change the order.** Edit the original SQL and replace the comment that starts “If Ada cancels” with the line below. Predict Ben's result and all Friday rows. Ticket 2 now succeeds. Friday history has ticket 1 with flag 0 and ticket 2 with flag 1.

```sql
UPDATE ticket SET active = 0 WHERE id = 1;
```

Try a rule that uses seat alone. In the original code, keep the line that creates the index and replace the next line with this:

```sql
ON ticket(seat) WHERE active = 1;
```

Predict the Saturday result while Ada's Friday ticket is still active. The Saturday insert fails because the rule now treats B12 as the same chair claim for both shows. Restore the original code before continuing.

The browser exercise tests database decisions in a fixed order. In the next drill, two buyers start together and can arrive in either order.

## Go deeper: What if two buyers arrive together?

Save the [two-buyer SQLite drill](https://pachulski.dev/labs/parking-design/assigned_seat.py) and run it using Python 3.10+ and SQLite 3.35+.

```sh
python3 assigned_seat.py
```

The drill sends exactly two buyers, so both fit the two-ticket capacity. It omits a separate capacity check to isolate the seat rule. Each buyer opens their own connection, a way to send commands to the same database. In the first run both buyers try to save B12. Their attempts start together. SQLite takes the writes one at a time and both succeed. In the second run the same two buyers use the active seat rule. After each decision commits, the drill records whether that buyer got a ticket. It then reads the Friday rows on a separate connection and checks that there is exactly one active B12. A Saturday sale and a Friday resale after the winner cancels should both work.

- If Ada and Ben trade places in the order the database accepts their writes, what should remain true?::Exactly one Friday B12 ticket becomes active. Its owner depends on which write wins, and the other buyer receives no new ticket.

This drill tests two database connections. The service must still handle a lost reply after commit and payment after a hold expires. Those cases are covered in the earlier booking and payment puzzles.

## Go deeper: Why did Ada lose her new ticket?

Ada taps “Cancel” on ticket 41 for Friday B12. This **cancellation** takes away her right to use ticket 41 and frees the seat. The server saves the change and stops before replying. At the box office she changes her mind. The clerk sees a free seat and sells her ticket 42 for Friday B12. Back online, her phone sends the old cancellation again.

The usher sees one buyer and one chair. The phone is trying to cancel one particular ticket. Before running the code, write down which ticket the phone means and which ticket the repeated request will actually cancel.

Each row below records a sale. The columns give the ticket number, show, seat, buyer and whether the ticket still works. A 1 means yes. A 0 means no. Ticket 43 is for Saturday. It should survive every run.

`UPDATE ticket` changes rows in the ticket table. `SET active = 0` cancels a ticket. `WHERE` selects which rows to change. Joining the conditions with “and” requires all of them to hold. `RETURNING id` shows the number on each ticket the retry changed. The last query lists the tickets the usher will accept.

```sql run
CREATE TABLE ticket (
  id INTEGER PRIMARY KEY,
  event TEXT NOT NULL,
  seat TEXT NOT NULL,
  buyer TEXT NOT NULL,
  active INTEGER NOT NULL
);
CREATE UNIQUE INDEX one_active_seat
ON ticket(event, seat) WHERE active = 1;

-- Ada's first cancellation already went through.
INSERT INTO ticket VALUES (41, 'Friday', 'B12', 'Ada', 0);
INSERT INTO ticket VALUES (42, 'Friday', 'B12', 'Ada', 1);
INSERT INTO ticket VALUES (43, 'Saturday', 'B12', 'Ada', 1);

-- The phone repeats the cancellation of ticket 41.
UPDATE ticket SET active = 0
WHERE buyer = 'Ada' AND active = 1
  AND event = 'Friday' AND seat = 'B12'
RETURNING id;

SELECT id, event, seat FROM ticket
WHERE active = 1 ORDER BY id;
```

- Which ticket did the retry change?::Result 1 shows 42. Every condition matches Ada's new Friday ticket. Result 2 shows only 43. The seat rule still holds because even zero tickets satisfy “at most one”. Ada has a new ticket she can no longer use.
- Would a test with Ben buying 42 find the mistake?::Click “Edit SQL” and change only the buyer on row 42 to Ben. Run again. Nothing matches Ada's name on Friday among the active tickets. Both 42 and 43 survive, so this test alone misses the bug.
- How do you keep 42 even when Ada buys it?::Click “Restore original SQL” if you changed the buyer. Use the repair below in the SQL editor. Keep the buyer and active checks. Run again. Result 1 is empty because 41 is already cancelled. Result 2 contains 42 and 43. Save those two IDs as your test expectation.

Here is the repair. Replace the four lines of the repeated request, including the line that returns the ID.

```sql
UPDATE ticket SET active = 0
WHERE buyer = 'Ada' AND active = 1
  AND id = 41
RETURNING id;
```

Give each sale its own number and never reuse it. Keep that number with the pending cancellation on the phone. The server gets the buyer from the signed-in account. If it receives a cancellation twice, the second attempt cannot cancel a later purchase.

What if the server stopped before it saved the cancellation? Would the clerk even be able to sell 42? [Crash the local server and check both timings](https://pachulski.dev/labs/parking-design/#late-cancel). The browser starts with three saved rows. The local program actually stops the process. After that, [race two checkout servers for the same freed chair](https://pachulski.dev/labs/parking-design/#concurrent-resale). Predict which phone gets a ticket, which gets “Seat taken”, and which ticket IDs remain active after the old cancellation.

## Go deeper: Can a bigger queue make a feed deadline?

A feed is the list of recent posts a reader sees. Suppose the service saves a separate feed entry for every follower when an author publishes. The writer is the part of the service that saves those entries. Its queue holds the entries still waiting to be saved. One author has 2,000,000 followers. Each follower needs one saved entry before they can see the post. The deadline is ten seconds.

| Question | Calculation |
| --- | --- |
| How many writes must finish per second? | 2,000,000 entries ÷ 10 s = 200,000 entries/s |
| How many entries can one writer finish by the deadline? | 50,000 entries/s × 10 s = 500,000 entries |
| How long would all writes take with the writer reserved for this post? | 2,000,000 entries ÷ 50,000 entries/s = 40 s |

Each number assumes equal-cost writes, a sustained rate of 50,000 entries/s and no competing work. A larger queue can hold more unfinished entries. It leaves 1,500,000 entries unfinished at ten seconds under those assumptions.

One design saves the post once and fetches it when a follower opens their feed. This shifts work to feed reads. To evaluate the change, count how many authors each reader follows, time the work of combining those lists, and check that a private post disappears from the next read after access is removed. Reuse the same review method as the seat case. State the promise, change one assumption, and name the observable failure.

- If the author has only 250,000 followers, what is the best-case completion time at the same rate?::Five seconds. Divide entries by entries per second. It fits the ten-second deadline in this model, and a real run still needs to include other work.

## Try it

1. Show two successful Friday inserts with the same chair while the total stays within two. Point to the two active rows that together disprove the seat promise.
2. Repair the design and record what Ben sees. Repeat with Ada cancelling her ticket before Ben arrives.
3. Change the rule to cover seat alone instead of event and seat. Predict what fails when the Saturday insert runs. Explain why keeping both fields matters.

Pass when you can state the promise, produce evidence that breaks it, and defend the repair after one condition changes. Then try another domain using the [three design cases and review rubric](https://pachulski.dev/labs/parking-design/cases.html).

## Check yourself

- Friday has one active ticket for B12. Saturday B12 is requested. What should the active ticket rule do?::*Allow the Saturday ticket||Reject the Saturday ticket >> A repeated seat number is allowed when the event differs. >> the-building-block::The two event-and-seat pairs are different.
- Ada's Friday ticket for B12 is cancelled and kept in the table. Why can Ben now buy Friday B12?::Ada's row was removed >> The history query still shows her row with flag 0. >> run-the-failure-and-repair||*The rule checks only active rows::The cancelled ticket remains in history, outside the active rule.
- Two Friday tickets were sold for a two-chair hall. Which evidence proves the rule failed?::The sold count equals capacity >> Selling two tickets is valid if they claim different chairs. >> the-building-block||*Both active tickets say B12::One chair has two active claimants.

## Sources

- [SQLite · Unique partial indexes](https://www.sqlite.org/partialindex.html#unique_partial_indexes) — “SQLite requires every entry in the index to be unique.”
- [SQLite · UPSERT](https://www.sqlite.org/lang_upsert.html) — explains which uniqueness checks can skip an insert.
- [SQLite · RETURNING](https://www.sqlite.org/lang_returning.html) — describes returning the rows the statement changes.
- [SQLite · Isolation](https://www.sqlite.org/isolation.html) — explains how separate connections take turns writing to one database.
- [Site Reliability Engineering · Handling Overload](https://sre.google/sre-book/handling-overload/) — capacity, load and serving limits. The seat and feed numbers here are original exercises.
- [SQLite · UPDATE](https://www.sqlite.org/lang_update.html) — “the UPDATE statement affects zero rows” when the condition matches nothing.
- [SQLite · Atomic Commit](https://www.sqlite.org/atomiccommit.html#testing_atomic_commit_behavior) — how SQLite tests interrupted transactions.
- [AWS Builders’ Library · Making retries safe](https://aws.amazon.com/builders-library/making-retries-safe-with-idempotent-APIs/) — see “Late arriving requests”.
- Martin Kleppmann, *Designing Data-Intensive Applications*, first edition, chapter 12, “Correctness”. The ticket numbers and failure schedules are original examples.
