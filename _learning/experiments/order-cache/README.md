# Why did the bot say my shoes had shipped?

Run in this directory with Python 3.10+ and SQLite support. The script creates an in-memory database from fictional records. Each pair of lookups starts with a fresh cache. There is no network or language model call.

```sh
python3 lookup.py
python3 -m unittest -v check
```

Look at the second event in `orders.forward_shared`. Customer 7 asks about the jacket (41), then the shoes (42). The service skips the second SQL read and reuses the result for 41. The unchecked handoff (`sent`) labels that status as 42. The checked handoff (`checked`) rejects the mismatch. Run `reverse_shared` to see which status gets copied when the shoes come first. In the two `separate` runs each order gets its own lookup.

For `trips`, Tuesday is `ash` and Monday is `cedar`. This is a separate reproduction of a possible cause. The [original MCP test](../queue-mcp) deliberately substitutes the other trip.

To regenerate the two interactive replays, redirect `python3 lookup.py` to `observed.json`, run the checks above and then run `npm run build:learning` from the repository root. The build also copies the standalone script into the public lab.

The runs with a `repeat_` prefix keep the second request fixed and make the first request identical to it. In `repeat_forward_shared` the same key 7 still avoids a second read, but this time the saved record really is for the shoes. In every event, `keys_before` lists the dictionary keys at the moment of the decision and `sql` records the queries SQLite executed during that lookup. A hit has an empty list. The generated examples below show the actual second events.

## Second lookup for order 42

`orders.forward_shared[1]`

```json
{
  "asked": "42",
  "key": 7,
  "keys_before": [
    7
  ],
  "reads": 0,
  "sql": [],
  "result": {
    "id": "41",
    "value": "Shipped"
  },
  "sent": {
    "id": "42",
    "value": "Shipped"
  },
  "checked": null
}
```

`orders.forward_separate[1]`

```json
{
  "asked": "42",
  "key": [
    7,
    "42"
  ],
  "keys_before": [
    [
      7,
      "41"
    ]
  ],
  "reads": 1,
  "sql": [
    "SELECT id, status FROM orders WHERE customer = 7 AND id = '42'"
  ],
  "result": {
    "id": "42",
    "value": "Packing"
  },
  "sent": {
    "id": "42",
    "value": "Packing"
  },
  "checked": {
    "id": "42",
    "value": "Packing"
  }
}
```
