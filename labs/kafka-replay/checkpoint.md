# Why does a till still charge 17 after the shop changed the price to 19?

The till keeps a local price list. It also writes down where to resume after a restart. In the [browser lesson](https://pachulski.dev/course/system-design/chapter-follow-a-record-through-apache-kafka.html#lesson-10), you can edit the save and inspect both rows on your phone. Here you can stop the writer and open its database again.

## Make a prediction

Start where the [live rebuild](README.md#replace-a-live-price-cache-without-regressing-its-position) reached position 7. A costs 17 and D costs 8. The next two records are fixed.

| Position | Instruction | Next position once applied |
| --- | --- | --- |
| 7 | Change A to 19 | 8 |
| 8 | Remove D from sale | 9 |

The writer saves 8 as its next position. Before it can change A, the process exits. When the till restarts, what does it find on disk? Which instruction will it read? Can that instruction change A?

Download [checkpoint.py](checkpoint.py) into an empty directory. From that directory, run the following with Python 3.12 and its standard SQLite module. The script creates temporary databases, stops only its own child processes and removes its files. The [recorded output](checkpoint-output.txt) is available if you cannot run Python here.

```sh
python3 checkpoint.py
```

Look at the first line under the headings. The till finds position 8 and A at 17. It reads only the instruction to remove D. That gets it to 9, the end. Nobody will correct A.

## Put the two changes in one transaction

Read the function `save`. In the repair, the group of statements between `BEGIN` and `COMMIT` contains both the new position and the price change. Another process reopens the file after the writer exits. It uses the saved position to decide which instructions to read again. It then closes the file, opens it once more and checks every price.

Cover the final column. Try the three ways the writer can stop, first on the price change and then on the removal.

| Record | Last action before exit | Found on disk (next, prices) | Read again | Final prices at 9 |
| --- | --- | --- | --- | --- |
| 7 | Saved position separately | 8, A=17 D=8 | 8 | A=17, wrong |
| 7 | Changed both, before saving | 7, A=17 D=8 | 7 and 8 | A=19 |
| 7 | Saved both | 8, A=19 D=8 | 8 | A=19 |
| 8 | Saved position separately | 9, A=19 D=8 | Nothing | A=19 D=8, wrong |
| 8 | Changed both, before saving | 8, A=19 D=8 | 8 | A=19 |
| 8 | Saved both | 9, A=19 | Nothing | A=19 |

All six runs reach 9. Two are wrong. A check that compares the final positions alone would approve both mistakes. To repair an already damaged till, start from a trusted copy with a matching position and replay the retained changes, or rebuild from an authoritative price list. Combining future writes cannot bring back a missed change.

## Test your explanation

Change the new price to 21. Which run still charges 17? Then introduce an extra save between the two changes in the repair.

```sh
python3 checkpoint.py 21
python3 checkpoint.py --split-commit
```

The first command leaves A at 17 only in the first case. The second command should exit with status 1. Find `before commit at 7` in the error. The writer had saved position 8 separately. Its unfinished price change disappeared on exit. The test expected A at 19 after replay and found 17. If the run failed elsewhere, check the child process error first. The writer must reach the requested exit point for the comparison to count.

## What this tells you about a Kafka consumer

The two inputs stand in for consecutive records from one partition. SQLite and the child process exits are real. There is one writer. No broker runs here. In an actual consumer that stores its progress in the same database as its output, keep a position per topic and partition. On assignment, use that saved position to resume the corresponding partition. Check that the records needed for recovery are still available and that the previous owner cannot keep writing. A separate Kafka group commit does not join this local transaction.

The example assumes both keys exist at the start. It tests exits on either side of a completed save. Gaps in a compacted log, changes in ownership, interruption inside a commit and power loss require separate tests.

- [KafkaConsumer, storing offsets outside Kafka](https://kafka.apache.org/41/javadoc/org/apache/kafka/clients/consumer/KafkaConsumer.html#storingoffsets)
- [SQLite transactions](https://www.sqlite.org/transactional.html) and [atomic commit](https://www.sqlite.org/atomiccommit.html)
- [Python process exit without cleanup](https://docs.python.org/3.12/library/os.html#os._exit)
- Martin Kleppmann, *Designing Data-Intensive Applications*, first edition, chapter 11, on recovering stream processors.
