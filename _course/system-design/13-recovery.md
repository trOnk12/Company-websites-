---
title: Can you recover the right history after a bad release?
short: Can you recover the right history after a bad release?
summary: Recover a deleted receipt, then account for a valid receipt saved later.
takeaway: Check the restored IDs and amounts against independent records. Account for confirmed later operations and verify a new write before reopening service.
---

## The problem

The last puzzle used the times recorded for one request to find where it slowed down. Here the order of saved changes tells you which data to recover after a version with a bug goes live.

The parking service saves a receipt when a sale succeeds. Each receipt has an ID and an amount in cents. At 10:07 a bug deletes receipt 20. The service keeps taking sales, so a valid receipt 30 is saved after the deletion.

| Time | What happens |
| --- | --- |
| 10:00 | The operator saves the database files while the database is stopped. They contain receipt 10. |
| 10:04 | The service saves receipt 20 and confirms the sale. |
| 10:07 | A bug deletes receipt 20. |
| 10:08 | The service saves receipt 30 and confirms another sale. |

The live database now contains 10 and 30. Starting from the saved copy, how can the operator recover 20 and keep both confirmed sales?

## See it

Predict the receipts you would see if you stopped just before the deletion. The last step asks what to do about the sale that followed.

```diagram recovery-target
```

## The building block

The saved database files are a **base backup**. Starting from those files alone gives you receipt 10. The database software used here, PostgreSQL, records changes in a **write-ahead log**, or WAL. The drill saves copies of completed log files in a separate folder. A change can be saved in the original database before its log file reaches that folder. During recovery the database applies the recorded changes again in order. This is called replay.

In this controlled drill, the operator left a marker in the log just before triggering the deletion. A **restore point** is a named position in the log where recovery can stop. Start a separate database from the base backup and replay to that position. The insert of 20 has already happened and the deletion is still ahead, so the restored copy contains 10 and 20. In a real incident you may need to find the bad change before you can choose where to stop.

| Where the recovered copy stops | Receipt IDs |
| --- | --- |
| At the base backup, with no later log applied | 10 |
| After the insert of 20, before the deletion | 10, 20 |
| Just after the deletion, before the insert of 30 | 10 |
| After all three changes | 10, 30 |

Think of the operator starting from a printed receipt list and applying dated amendments in order. Stop the list just before the erroneous crossing-out and receipt 20 stays on it. Receipt 30 is valid, but its amendment comes later. Replaying all the remaining changes would first apply the bad deletion again.

In this exercise a separate sales journal was kept outside the database being restored. Its entry says “10:08 · receipt 30 · 300 cents · sale confirmed.” **Receipt reconciliation** means checking the recovered copy against independent records and applying verified missing operations. Add 30 using the original receipt ID. If an unchanged copy of that receipt already exists with the same ID and amount, leave the row alone. If the ID matches and the amount differs, stop and investigate. A production sale may also change space availability or record a payment. If the payment outcome is uncertain, check the payment provider's records before making any change to the charge.

Finally, save a test receipt in the recovered database. Open a second connection and look up that receipt there. Before sending customers to the recovered database, stop the original service from saving new receipts. Check the independent journal through the last sale the original confirmed and add any verified receipts still missing.

## Check two lists with the same number of receipts

An independent record says the correct receipts at the chosen point are 10 for 100 cents and 20 for 200 cents. The recovered copy has two receipts too, one per row in the table. Read the lists in the commands below and predict which pair is missing and which pair is unexpected.

Click “Run SQL” below. The first two commands create the expected and restored lists, with one receipt per ID and a required amount. The next two fill the lists. Each comparison reads the IDs and amounts from one list. `EXCEPT` keeps the pairs that are absent from the other list. The label in each result row tells you which direction you are checking.

```sql run
CREATE TABLE expected (id INTEGER PRIMARY KEY, cents INTEGER NOT NULL);
CREATE TABLE restored (id INTEGER PRIMARY KEY, cents INTEGER NOT NULL);
INSERT INTO expected VALUES (10, 100), (20, 200);
INSERT INTO restored VALUES (10, 100), (30, 300);

SELECT 'missing' AS check_result, id, cents FROM expected
EXCEPT
SELECT 'missing', id, cents FROM restored;

SELECT 'unexpected' AS check_result, id, cents FROM restored
EXCEPT
SELECT 'unexpected', id, cents FROM expected;
```

The exercise reports missing (20, 200) and unexpected (30, 300). Receipt 30 was confirmed later. Its presence here shows the candidate differs from the expected state at the chosen point.

Click “Edit SQL” and change only the last pair on the restored side to (20, 250). Predict both results, then click Run SQL again. The IDs now match, but the exercise still reports a missing (20, 200) and an unexpected (20, 250). Change 250 to 200 and run again. Both results should be empty. This check assumes the independent list is complete for the chosen point.

## Go deeper: Can a real database stop on either side of the deletion?

Save [restore.py](https://pachulski.dev/labs/postgres-isolation/restore.py) and [failover.py](https://pachulski.dev/labs/postgres-isolation/failover.py) in the same folder. Open a terminal there. The drill needs Python 3, psycopg 3 (the Python package that connects to the database), and the PostgreSQL 17 commands that initialize and start the database. Follow the [native setup instructions](https://github.com/trOnk12/Company-websites-/tree/main/labs/postgres-isolation#which-acknowledged-grant-survives-promotion). On Linux or macOS, run the drill under your regular account. It starts temporary databases on your computer and supplies its own test data.

The three commands stop before deletion, stop after deletion, and stop before deletion followed by reconciliation.

```sh
python3 restore.py before_delete
python3 restore.py after_delete
python3 restore.py before_delete --reconcile
```

The first run recovers 10 and 20. The second stops a little later and recovers only 10. Both runs also insert 40 in the recovered database and read it from a new connection. The third run brings back the independently confirmed 30, checks that a repeated delivery adds zero rows and refuses a conflicting amount without leaving a partial change.

The script copies stopped database files and keeps the log files on the same computer. Recovery needs the full sequence of files between the base backup and the chosen point. In a real incident those files and the backup may come from remote storage, and the independent sales evidence must come from records you trust and verify.

- If recovery stops just after deletion, what does the successful write of 40 prove?::The restored database can accept a new write. The missing 20 still shows that recovery included the deletion.

## Go deeper: How do you judge the recovery against a time limit?

Consider a separate run in which the service goes offline at 10:07. The **recovery point objective** sets the maximum tolerable loss of recent data, expressed in time. If 10:04 is the newest correct state you can recover, the gap is three minutes. A two-minute objective is missed.

The **recovery time objective** sets the maximum tolerable time to restore service. If the interruption starts at 10:07, the operator finishes restoring at 10:18 and verification permits traffic at 10:24, the interruption lasted seventeen minutes. A fifteen-minute objective is missed. The lab's timer covers only its local restore through the verified write, so measure the remaining work separately in an incident drill.

- If traffic reopens at 10:21 and the newest recoverable state remains 10:04, which objective is met?::The fifteen-minute time objective is met. The three-minute data-loss window still misses the two-minute point objective.

## Try it

1. Predict the receipt IDs at both sides of the deletion before opening the diagram's answer.
2. Run the two comparisons. Fix the wrong ID first, then the amount. Explain why the two empty results are meaningful.
3. Before reopening service, explain what evidence lets you add 30 and what you would do if its ID already existed with a different amount.

Pass when you can choose a stopping point, show which confirmed records it preserves, and name the evidence needed to recover later legitimate operations and verify a fresh write.

## Check yourself

- A backup has receipt 7. The log adds 8, deletes 8 by mistake, then adds 9. Which IDs appear if replay stops just before the mistake?::*7 and 8||7 and 9 >> The insert of 9 comes after the chosen point. >> the-building-block::The insert of 8 is already in the recovered history.
- Both lists have the same IDs and counts. Why do the comparisons include the amount?::To sort the receipts by their amount >> The comparisons look for differences between pairs. >> check-two-lists-with-the-same-number-of-receipts||*To catch an incorrect amount::The same ID can have a different amount in the two lists.
- The service restores the pre-deletion data and verifies a fresh write. What should the operator do with a later confirmed sale absent from the restored copy?::*Verify its independent record and reconcile it||Apply every later database change in order >> That would replay the bad deletion as well. >> the-building-block::Recover the verified missing sale using its original identity.

## Sources

- [PostgreSQL 17 · Continuous Archiving and Point-in-Time Recovery](https://www.postgresql.org/docs/17/continuous-archiving.html) — “It is not necessary to replay the WAL entries all the way to the end.”
- [PostgreSQL 17 · Recovery Target](https://www.postgresql.org/docs/17/runtime-config-wal.html#RUNTIME-CONFIG-WAL-RECOVERY-TARGET) — named targets tell the database where to stop recovery.
- [SQLite · SELECT](https://www.sqlite.org/lang_select.html#compound_select_statements) — `EXCEPT` returns the distinct rows from the left query that are absent from the right.
- [Site Reliability Engineering · Data Integrity](https://sre.google/sre-book/data-integrity/) — background on testing recovery. The receipts and timeline here are original.
- [Native drill setup](https://github.com/trOnk12/Company-websites-/blob/main/labs/postgres-isolation/README.md#run-the-four-experiments) — installation commands for the same PostgreSQL tools and Python package.
