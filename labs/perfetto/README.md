# Same slice name, two workers

The [practice lesson](https://pachulski.dev/course/perf/chapter-measure-a-real-user-journey.html#lesson-4)
uses a synthetic input recorded in Chrome trace format, so it includes known timelines and no device
or user data. Perfetto Trace Processor actually imports and queries it.

Open [decoder-tracks.json](decoder-tracks.json) in Perfetto UI or run the official CLI from the repository root.

```sh
trace_processor query -f labs/perfetto/decode-window.sql labs/perfetto/decoder-tracks.json
```

Predict the Preview worker's rows for the half-open interval from 10 ms inclusive to 30 ms exclusive.
Perfetto reads Chrome trace times in microseconds, then exposes slice timestamps and durations in
nanoseconds. The query clips durations to the part inside the selected window.

| Worker | Start (ms) | Full (ms) | In window (ms) |
|---|---:|---:|---:|
| Preview worker | 8 | 9 | 7 |
| Preview worker | 23 | 4 | 4 |

Change the worker ID from 11 to 12. It should return one row starting at 14 ms, with 15 ms in the
window. Then restore worker 11 and move the window end to 23 ms. The second preview slice should
disappear because it starts exactly at the exclusive end. The first still contributes 7 ms.
This proves the query shape. You would need scheduling and dependency evidence to attribute a
specific application's delay to those slices.
