# The till kept 850 cents. Why does the report say 900?

In the [ticket report](https://pachulski.dev/course/backend-ops/chapter-build-a-sql-report-that-survives-awkward-data.html#lesson-4) you counted each receipt once. Now a second person corrects the data while you read it. Focus on customer 1. Every amount is in cents.

## What changed?

The same 50-cent discount can appear in either of two places. In the first version it appears as a refund. In the corrected version the second ticket costs 450 from the start. Only one version is visible at a time. This is a reporting copy built for a test. Keep original receipts in a real audit history.

| Saved version | Payments | Refunds | Paid minus refunded |
| --- | --- | --- | --- |
| Before | 500 + 500 | 100 + 50 | 850 |
| After | 500 + 450 | 100 | 850 |

One connection makes both changes together. A connection is one conversation with the database. A transaction groups the changes so other readers see them together once the writer commits.

```sql
BEGIN;
UPDATE payments SET cents = 450 WHERE id = 11;
DELETE FROM refunds WHERE id = 21;
COMMIT;
```

## Predict what a second connection can print

The report asks two questions, each with its own SELECT. Its first answer is already in the program's memory when the writer commits.

1. The report reads the payments first and gets 1000.
2. The writer commits the price change and removes the last refund in that same commit.
3. The report now reads the refunds. If it sees the new rows, what will it subtract?
4. Swap the order. The report first sees 150 refunded. The writer commits. What payment amount can the report read now?

There are only two saved versions. Could the program print a number that belongs to neither?

## Run the experiment

On a phone, use the [recorded runs](report-snapshot-output.txt). To repeat them, save [report_snapshot.py](report_snapshot.py) and use Python 3.12 with a disposable local PostgreSQL 17 database. The lab needs permission to create a schema. It uses two connections and creates its tables inside a unique schema. Normal completion and the deliberate test failure remove those tables and the schema. A hard interruption may leave the test schema behind.

```sh
python3 -m venv .venv
. .venv/bin/activate
python -m pip install 'psycopg[binary]==3.2.13'
export LAB_DSN='host=127.0.0.1 dbname=YOUR_LAB_DATABASE user=YOUR_LAB_USER'
python report_snapshot.py
```

Replace the database and user placeholders. Use local authentication or a PostgreSQL password file. Do not include passwords in commands or notes.

## Compare the two ways of reading

A **snapshot** describes which committed changes a read can see. PostgreSQL lets the report choose how long to keep that view. In these runs the report itself writes nothing.

| Writer commits between reads | Payments read first | Refunds read first |
| --- | --- | --- |
| Read Committed, a fresh snapshot for each statement | 1000 − 100 = 900 | 950 − 150 = 800 |
| Repeatable Read, both statements in one transaction | 1000 − 150 = 850 | 1000 − 150 = 850 |

Neither 900 nor 800 ever existed as a saved total. Both mistakes combine one older answer with one newer answer. Putting the two reads inside a single Read Committed transaction still allows this.

For one report, ask both questions in one statement. The two inner queries each produce one total. They read the same snapshot and avoid multiplying rows.

```sql
SELECT (SELECT SUM(cents) FROM payments) AS paid,
       (SELECT SUM(cents) FROM refunds) AS refunded;
```

For a report that genuinely needs several statements, keep them on the same connection in one read-only Repeatable Read transaction. End it as soon as the report has what it needs. In the output, check both numbers as well as their difference. An older but internally consistent report can still show 850.

## Change one assumption

Move the writer's commit **after BEGIN but before the report's first SELECT**. Which pair should Repeatable Read see? Look for the two lines labelled `before first read` under that setting. PostgreSQL takes this report's first snapshot at the first query. Both orders now see 950 paid and 100 refunded.

Finally run `python report_snapshot.py --split`. The two reads still use Repeatable Read, but the first transaction ends before the second read. Expect exit status 1. The check asks for the first pair and finds 1000 paid and 100 refunded. The first snapshot did not survive the transaction boundary.

This schedule controls statement order on one server. It does not measure throughput, replica lag or queries running through separate services.

- [PostgreSQL 17 transaction isolation](https://www.postgresql.org/docs/17/transaction-iso.html)
- [PostgreSQL 17 SET TRANSACTION](https://www.postgresql.org/docs/17/sql-set-transaction.html)
- Martin Kleppmann, *Designing Data-Intensive Applications*, first edition, chapter 7 on snapshot isolation and inconsistent reads.
