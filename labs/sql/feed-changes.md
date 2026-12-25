# Five bookmarks, one interrupted download

A phone receives Oak and Pine. Someone edits Elm and deletes Ash before the phone asks for the next page. Can a saved cursor still recover the original five bookmarks? [Try both orders on a phone](https://pachulski.dev/course/backend-ops/chapter-why-did-my-phone-download-only-three-of-five-bookmarks.html#lesson-1) before opening the recording.

## Read the two requests

At the start, owner 99 has these five bookmarks. Newer times come first. The larger ID wins a tie. All times are on the same day.

| Position | ID | Time | Title |
| ---: | ---: | --- | --- |
| 1 | 9 | 10:00 | Oak |
| 2 | 8 | 10:00 | Pine |
| 3 | 7 | 10:00 | Elm |
| 4 | 6 | 09:00 | Ash |
| 5 | 5 | 08:00 | Fir |

The phone remembers the last time and ID it has received. In the next query, the three question marks take the values 99, 10:00 and 8. The service supplies the owner. The other two values come from the last row.

```sql
SELECT id, created_at, title
FROM feed
WHERE owner_id = ?
  AND (created_at, id) < (?, ?)
ORDER BY created_at DESC, id DESC
LIMIT 2;
```

Read the comparison from left to right. An earlier time qualifies. For a tie, the smaller ID qualifies. The table also contains ID 4 at 09:30 for a different owner. Even though its time qualifies, it must never appear in these results.

Predict the next two IDs before running the script. The writer changes Elm to New Elm at 11:00 and deletes Ash in one transaction. A transaction groups the changes so other readers cannot see just one of these two edits. Compare a new read after both changes with a read still using the original view.

## Reproduce the two views

Save [feed_changes.py](feed_changes.py). It uses Python 3.10 or later, SQLite 3.25 or later and a temporary directory. From the directory containing the file, run the following command.

```sh
python3 -u feed_changes.py
```

One database file has two connections. SQLite uses a write-ahead log (WAL), a separate file for the writer’s changes. An existing reader can keep seeing the earlier version while the writer commits. The program checks that SQLite accepted WAL mode.

1. The reader starts a transaction with `BEGIN`. Its first read establishes the view and returns 9 and 8.
2. The writer changes 7 and deletes 6. It saves both changes together with `COMMIT`.
3. The writer now asks for page two and sees only 5. Bookmark 7 has crossed the saved position. Bookmark 6 is gone.
4. The reader sends the same query with the same values. It gets 7 and 6, then 5 on page three. It is still reading the earlier version.
5. The reader ends the transaction. Reusing the original cursor in a fresh read now produces the same result as the writer.

In the control run, leave 7 at 10:00 but keep its new title and delete 6. The new page becomes 7 New Elm and 5 Fir. The original view still shows 7 Elm and 6 Ash. Inspect the [recorded output](feed-changes-output.txt). The browser exercise uses explicit lists to replay the results. Only the script opens two connections.

## Close both connections

At the start, the experiment also saved two tables. One holds the original position and ID. The other includes the time and title too. `ROW_NUMBER()` assigns positions from the chosen time and ID order. Nobody writes between that copy and the first page in this controlled run.

A new connection reads both alternatives in the original order. Before trying the broken version, predict whether knowing every original ID also gives you every original title.

```sh
python3 -u feed_changes.py --mutate ids-only
```

The test deliberately exits with status 1. Looking up today’s rows by saved ID loses Ash and replaces Elm with New Elm. Position alone cannot recover the missing values. Run the first command again. Reading all the saved fields restores the five original rows. The comparison checks the length, order, IDs, times and titles.

For a real export, capture the intended rows together and serve every page, including page one, from that same copy. Scope it to the reader and define when it expires. A long-lived read transaction depends on its connection. It also lets a slow reader hold back the reuse of WAL space. The cost of the copy, the expiry policy and the lifetime of the file matter for larger downloads.

## Sources and limits

- [SQLite row comparisons](https://www.sqlite.org/rowvalue.html#scrolling_window_queries) explains the two-part boundary. [SQLite isolation](https://www.sqlite.org/isolation.html) and [WAL concurrency](https://sqlite.org/wal.html#concurrency) explain what an open reader can see.
- [SQLite window functions](https://www.sqlite.org/windowfunctions.html) explains how the copy gets its sequence numbers. [CREATE TABLE AS SELECT](https://www.sqlite.org/lang_createtable.html) explains what the copy contains.
- Martin Kleppmann, [Designing Data-Intensive Applications, first edition, chapter 7](https://www.oreilly.com/library/view/designing-data-intensive-applications/9781491903063/ch07.html), discusses snapshot isolation and repeatable reads. The bookmark scenario and programs here are original.

The script uses a fixed sequence of real operations on one machine. It measures correctness. It does not measure PostgreSQL query performance, reproduce a mobile radio dropout or authenticate a real user.
