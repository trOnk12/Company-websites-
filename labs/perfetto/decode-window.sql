-- The incident window is [10 ms, 30 ms), expressed in nanoseconds.
WITH window AS (SELECT 10000000 AS start_ns, 30000000 AS end_ns)
SELECT thread.name AS worker,
       slice.ts / 1000000.0 AS start_ms,
       slice.dur / 1000000.0 AS full_ms,
       (MIN(slice.ts + slice.dur, window.end_ns)
        - MAX(slice.ts, window.start_ns)) / 1000000.0 AS in_window_ms
FROM slice
JOIN thread_track ON thread_track.id = slice.track_id
JOIN thread ON thread.utid = thread_track.utid
CROSS JOIN window
WHERE thread.tid = 11 AND slice.name = 'DecodeThumbnail' AND slice.dur > 0
  AND slice.ts < window.end_ns AND slice.ts + slice.dur > window.start_ns
ORDER BY slice.ts;
