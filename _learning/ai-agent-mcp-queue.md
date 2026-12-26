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

A developer checking the conversation would see the bot ask for the right order. I wanted to know what happened between that request and the answer. I used Python to record each database read and the exact information the bot would receive.

The shop keeps recent answers in a Python dictionary. That temporary store is called a **cache**. Looking up an answer in it can save a trip to the database. The label used to find the answer is the **cache key**. Here is the broken lookup, with the example’s database arguments left out.

```python
key = customer
if key not in cache:
    cache[key] = lookup(customer, requested)
result = cache[key]
```

On the first call, customer 7 has no saved answer. The program runs `lookup(7, "41")`. It gets the jacket’s shipping status and saves it under `7`.

On the second call, `requested` is now `"42"`, the shoes. But `key` is still `7`. The program skips the indented line. **That’s the only line that could have looked up the shoes.**

## The click

The saved result still says order 41. Why would a bot report that order 42 had shipped? Here is a second mistake, in the code preparing the message for the bot.

```python
return {
    "id": requested,
    "value": result["value"]
}
```

The program takes the order number from the **question** and the shipping status from the **answer**. That combination did not exist in the database.

| What we can inspect | Order | Status |
| --- | --- | --- |
| Saved answer | 41 | Shipped |
| Sent to the bot | 42 | Shipped |
| Actual order | 42 | Packing |

At this point the bot sees a perfectly plausible fact about order 42. A more careful reading of that message cannot recover order 41. We lost the evidence one line earlier.

### Two changes with different jobs

First, give each order its own place in the cache. The customer stays part of the key.

```python
key = (customer, requested)
```

Now the jacket lives under `(7, "41")`. When the code looks for `(7, "42")`, that slot is empty. It reads the shoes from the database, gets **Packing**, and saves that answer too.

Then check the returned ID **before** the code can replace it. Pass along the record exactly as the lookup returned it only if the two IDs match.

```python
if result["id"] != requested:
    return None
return dict(result)
```

Try the ID check alone with the broken cache. It stops the false “Shipped” claim, but it can’t tell you the shoes are still being packed. A safe response is “I couldn’t verify that order.” Getting the real status requires a fresh lookup for order 42.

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

Under `orders`, compare the second event in `forward_shared` and `forward_separate`. Both ask for the shoes. Here’s what to look for.

| Field | Shared key | Separate keys |
| --- | --- | --- |
| asked | 42 | 42 |
| reads | 0 | 1 |
| result | 41 · Shipped | 42 · Packing |
| sent | 42 · Shipped | 42 · Packing |
| checked | null | 42 · Packing |

`sent` shows the message without an ID check. `checked` shows what happens with that check in place. A `null` means the program withheld the result.

The script uses SQLite’s trace callback to count statements executed during each lookup. It runs both request orders with both cache keys. The [checks and recorded output](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/order-cache) also cover repeated requests. The shop, customer and dialogue are fictional. This test ends at the data passed to an assistant. It makes no language model call.

### What changes when an AI agent uses a tool?

In a [separate mileage experiment](https://pachulski.dev/labs/trip-receipts/), an agent used a Python client to query a tool over the Model Context Protocol (MCP). The question was how many times a particular drive had been saved.

For that earlier test I deliberately returned a different trip’s answer. The original code forced the mismatch. It never tested a cache. In the [recorded sessions](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/queue-mcp#agent-sessions), the agent given the relabelled result reported one entry. The agent given the ID check’s rejection reported an unknown count. An independent query found two entries.

The new script shows one way a mismatch can arise. The earlier test shows what an agent can conclude after the mismatch. You can [try all six cases](https://pachulski.dev/labs/trip-receipts/#practice) or see [[one-tap-two-trips|how a single tap can create a duplicate]].

### One more failure worth testing

The warehouse ships the shoes an hour later. A saved “Packing” answer still has the right order number. Both fixes above let it through. An ID check establishes which order the answer describes. To know whether it is current, read the current status or verify its version against the source. [Try the stale answer](https://pachulski.dev/labs/trip-receipts/#twist-title).

## Check yourself

- If you ask about the shoes first, what will the broken program say about the jacket?::Packing. The first lookup saves the shoes under customer 7. The jacket reuses that answer.
- Which line never runs for order 42 in the broken example?::The database lookup inside the if block. The cache already contains an entry for customer 7.
- Does rejecting the wrong ID tell you the shoes are still being packed?::No. It tells you the result cannot answer the question. You need a reliable lookup for order 42.
- Why ask about the same order twice after the fix?::The second request should reuse the correct record. This catches a fix that simply disables caching.

## Sources

- [Runnable example, recorded output and tests](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/order-cache)
- [SQLite trace callback in Python](https://docs.python.org/3/library/sqlite3.html#sqlite3.Connection.set_trace_callback)
- [Original Python client and MCP experiment](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/queue-mcp)
- [MCP tools and structured content](https://modelcontextprotocol.io/specification/2025-11-25/server/tools)
