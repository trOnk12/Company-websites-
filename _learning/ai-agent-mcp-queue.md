---
title: Why did the bot say my shoes had shipped?
date: 2026-12-21
status: budding
review: F76
example: orders
tags: [AI tools, Python, caching, MCP]
summary: You ask about your jacket, then your shoes. The shop’s chatbot says both have shipped. The shoes are still in the warehouse.
---

## The gap

The saved answers live in a **cache**, a temporary store. The label used to find an answer is the **key**. Here the key is just the customer number.

In this shorter version of the Python experiment, `cache = {}` creates an empty dictionary. The loop runs twice, once for each tap. The dictionary survives between taps because the program creates it outside the loop.

```python
customer = 7
cache = {}
for requested in ["41", "42"]:
    key = customer
    if key not in cache:
        cache[key] = lookup(
            db, "orders",
            customer, requested
        )
    result = cache[key]
```

Python checks whether the dictionary contains the **key**. It doesn’t inspect the order number inside the saved record. To see the consequence, substitute the actual numbers.

| Tap | Keys already saved | Is 7 missing? | What runs? |
| --- | --- | --- | --- |
| 41 | None | Yes | Read 41 and save it |
| 42 | 7 | No | Reuse the saved row |

Only the indented branch calls `lookup`. On the first tap, SQLite recorded this statement.

```sql
SELECT id, status FROM orders
WHERE customer = 7 AND id = '41'
```

Both orders belong to customer 7. Only the jacket also has ID 41. The query returns `41 · Shipped`. On the second tap, the condition is false, so Python jumps straight to `result = cache[key]`. **There is no second SQL statement.** Changing the SQL filter alone would leave this bug intact.

## The click

At this point the tracking code still has enough information to stop. It has `requested = "42"` and `result = {"id": "41", "value": "Shipped"}`. Watch which two fields survive when it prepares the reply.

```python
return {
    "id": requested,
    "value": result["value"]
}
```

That produces `{"id": "42", "value": "Shipped"}`. The chat receives the very same message it would get if the shoes had really shipped. A check comparing the question with **this final message** would pass. The program itself put 42 there.

### What can the ID check actually tell us?

Try the ID check first. Put it immediately after reading the saved record, while both IDs still exist.

```python
if result["id"] != requested:
    return None
return dict(result)
```

The check compares 41 with 42 and stops. That justifies “I couldn’t verify your order.” It cannot justify “Packing” because no one has read the shoes’ record.

To retrieve that record, change the line that decides whether two questions are the same.

```python
# Before
key = customer
# After
key = (customer, requested)
```

Now the first copy lives under `(7, "41")`. When the second tap asks for `(7, "42")`, that key is missing. The same branch now runs the same query with 42. The row says **Packing**. The ID check lets it through.

### A test that would have missed the bug

Ask about the shoes first in a fresh session. The broken code correctly says “Packing”. Clear the cache and ask about the jacket. That passes too. A test that starts clean for each order can stay green while the conversation fails.

Keep the same cache for three questions. Ask about the jacket, then the shoes, then the shoes again. Check both the returned IDs and the database reads.

| Request | Expected result | New database reads |
| --- | --- | --- |
| Jacket, 41 | 41 · Shipped | 1 |
| Shoes, 42 | 42 · Packing | 1 |
| Shoes, 42 | 42 · Packing | 0 |

That last zero matters. Deleting the cache would fix the two answers and fail the reuse check.

## How I checked it

[Open the standalone Python file](https://pachulski.dev/labs/trip-receipts/lookup.py). Save it as `lookup.py` and run the following with Python 3.10 or later. No account or extra packages are needed.

```sh
python3 lookup.py
```

Under `orders`, compare the second event in three runs. All ask for order 42. The `sql` list contains the statements SQLite executed during that tap. An empty list means no read took place.

| Run | First tap | Second read | Reply for 42 |
| --- | --- | --- | --- |
| `forward_shared` | Jacket | None | Shipped |
| `repeat_forward_shared` | Shoes | None | Packing |
| `forward_separate` | Jacket | Order 42 | Packing |

Compare `result`, the record before the reply is built, with `sent`, the unchecked reply. The `checked` field runs the ID check on the original record. A `null` means the result was withheld.

This run used Python 3.12.16 and SQLite 3.55.0. The [checks and recorded output](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/order-cache) cover both directions and repeated questions. The browser replays those records.

### Where the agent’s client can still catch it

In a [separate mileage experiment](https://pachulski.dev/labs/trip-receipts/), an agent used a Python client to talk to a tool through the Model Context Protocol (MCP). The question was whether one drive had been saved twice. Here the tool deliberately substituted a different trip so the experiment could isolate what the client did next.

The agent asked about trip `cedar`. The test server changed the lookup ID to `ash` before counting rows. The database had one row for `ash` and two for `cedar`, so the tool returned `{"op": "ash", "count": 1}`. The unchecked client replaced `ash` with `cedar` and kept the 1. By the time the agent saw the message, the mismatch was gone.

In the [recorded sessions](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/queue-mcp#agent-sessions), the agent given that message reported one entry. The client that compared the IDs first reported a mismatch and the agent left the count unknown. The shop experiment shows how a program can pick the wrong record. The MCP experiment shows what survives the handoff. You can [try all six cases](https://pachulski.dev/labs/trip-receipts/#practice) or see [[one-tap-two-trips|how a single tap can create a duplicate]].

### One more failure worth testing

The warehouse ships the shoes an hour later. A saved “Packing” answer still has the right order number. Both fixes above let it through. The check proves only that the returned ID matches the request. An old status or a record someone already relabelled can pass. To know whether it is current, read the current status or verify its version against the source. [Try the stale answer](https://pachulski.dev/labs/trip-receipts/#twist-title).

## Check yourself

- Both runs end with a tap on the shoes. Why can zero database reads be right in one run and wrong in another?::Zero reads means the program reused a copy. A previous tap on the shoes left the right copy. A previous tap on the jacket left the wrong one.
- Why would checking the ID after building the reply miss this bug?::The reply builder copied 42 from the request. Comparing that number to the request only compares 42 with itself.
- If you ask about the shoes first, what will the broken program say about the jacket?::Packing. The first lookup saves the shoes under customer 7. The jacket reuses that answer.
- Which line never runs for order 42 in the broken example?::The database lookup inside the if block. The cache already contains an entry for customer 7.
- Does rejecting the wrong ID tell you the shoes are still being packed?::No. It tells you the result cannot answer the question. You need a reliable lookup for order 42.
- Why ask about the same order twice after the fix?::The second request should reuse the correct record. This catches a fix that simply disables caching.

## Sources

- [Runnable example, recorded output and tests](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/order-cache)
- [SQLite trace callback in Python](https://docs.python.org/3/library/sqlite3.html#sqlite3.Connection.set_trace_callback)
- [Original Python client and MCP experiment](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/queue-mcp)
- [MCP tools and structured content](https://modelcontextprotocol.io/specification/2025-11-25/server/tools)
