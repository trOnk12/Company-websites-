---
title: Why did the AI miss a duplicate?
date: 2026-12-21
status: budding
review: F76
example: mileage
tags: [AI tools, Python, MCP, mobile]
summary: You’re filing last week’s expenses. On Monday you drove 7 km to a client, just once. Your mileage report says 14 km.
---

## The gap

[Check six replies yourself](https://pachulski.dev/labs/trip-receipts/#practice) or follow Monday’s answer through the Python code below.

If I were debugging this with only the chat history, I might try changing the prompt. Here’s why I’d inspect the code first. In the test, Monday’s trip has the ID `cedar`. Tuesday’s has the ID `ash`. This is the line the agent actually wrote about Monday.

```text
cedar | 1 | Server confirmed one trip
```

That line looks plausible. To find the mistake, compare what the program received with what it handed to the AI.

In this test, a coding agent ran a Python command to count the stored copies of a trip. That command used the Model Context Protocol (MCP) to call a function named `receipt_count`. This is the data the function sent back when asked about `cedar`.

```json
{"op": "ash", "count": 1}
```

The field `op` identifies the trip. The function gave a valid number for Tuesday. Here is where `ash` disappeared.

## The click

This is the faulty part of the Python client, shortened to show the two fields. `expected_op` is what the agent asked for. `body` holds the answer from the function.

```python
return {
    "op": expected_op,
    "count": body.get("count", 0)
}
```

The client combined `cedar` from the question with `1` from the answer. The agent got a claim the function never made.

### Send the same answer to the same code twice

Keep the reply fixed at `{"op":"ash","count":1}`. Change only the trip we asked about. What should the program do on the second call?

| Asked about | Reply | Safe to report |
| --- | --- | --- |
| Tuesday | Tuesday, 1 | 1 entry |
| Monday | Tuesday, 1 | Unknown |

A test that only checks the format will pass twice. A test that refuses every answer will lose Tuesday’s valid count. You need both rows.

### Make the check before handing the result to the AI

First the client checks that the lookup succeeded and supplied a trip ID and a non-negative integer. That catches a second bug in the old code. When the number was missing, `get("count", 0)` quietly turned a blank into a confident zero.

Now compare the IDs. At this point `row` is the validated answer.

```python
if row.op != expected_op:
    return {
        "isError": True,
        "message": "Wrong operation"
    }
return {
    "isError": False,
    "data": row.model_dump()
}
```

With that check in place the agent reported `cedar | ? | Wrong operation`. That question mark matters. The check blocked a misleading number. It took a separate read of the stored trips to establish that Monday had two entries.

### Can a matching ID still fool us?

Suppose you read Monday’s count at 9:00 and save the answer. At 9:01 another copy arrives. The old answer still says Monday, one entry. It passes the ID check.

In a [separate versioning example](https://pachulski.dev/labs/trip-receipts/#twist-title) each write also advances a version number. After the second write, the saved answer is at version 1 and the log is at version 2. A fresh read settles the count at that instant. Another write could still happen later.

## How I checked it

To simulate a mix-up without building a cache, I made the lookup for `cedar` read `ash` instead. I passed each recorded reply through both versions of the Python client. A separate SQL query counted the stored entries. I asked the agents to use only the command output. The report at the top shows the independent count.

| Trip | Stored | Old code | Fixed code |
| --- | --- | --- | --- |
| Monday · cedar | 2 | 1 | ? |
| Tuesday · ash | 1 | 1 | 1 |
| Wednesday · elm | 0 | 0 | 0 |
| Thursday · beech | 1 | 0 | ? |
| Friday · oak | 2 | 2 | 2 |
| Saturday · yew | 0 | ? | ? |

Wednesday and Saturday both have zero rows. The Wednesday lookup succeeded and returned zero. Saturday’s failed. The difference is what you can tell the driver.

The six cases are synthetic. In two [recorded agent sessions](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/queue-mcp#agent-sessions), the same task with different clients produced the counts above. This demonstrates what changing the input can do. It cannot tell us how often AI assistants make this mistake.

### Reproduce the result without an AI account

Copy the [experiment directory](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/queue-mcp) and run these commands inside it. The recorded test used Python 3.12, MCP 1.29.0 and Pydantic 2.13.4. Each call creates the same small database in memory.

```sh
python3.12 -m venv .venv
. .venv/bin/activate
python -m pip install -r requirements.txt
python check.py > actual.json
python client.py --unchecked receipt_count '{"op":"cedar"}'
python client.py receipt_count '{"op":"cedar"}'
python client.py receipt_count '{"op":"ash"}'
```

The three calls should give you Monday with one entry, then `Wrong operation` with exit status 1, then Tuesday with one entry. Compare [the recorded replies](https://github.com/trOnk12/Company-websites-/blob/main/_learning/experiments/queue-mcp/observed.json) with your own.

In a copy of [the client](https://github.com/trOnk12/Company-websites-/blob/main/_learning/experiments/queue-mcp/client.py), remove the ID check and run `python check.py` again. The test should fail on the counts. I also ran a second copy with a default of zero for missing counts. That failed too.

This example starts with a duplicate already in the database. [[one-tap-two-trips|A separate experiment]] shows how one tap can create it. In your next review, find the line that hands a result to the AI. Give it a perfectly valid answer for the wrong record. Then ask for the right record and make sure the same answer gets through.

## Check yourself

- Two different visits happen on Monday. Is the day enough to match them?::Compare the requested trip ID with the returned ID. Each genuine visit has its own ID, even on the same day.
- The search returns Tuesday, one entry. When should the AI use it?::When it asked about Tuesday and the other checks pass. The same result says nothing about Monday.
- If the ID check fails, how many entries does Monday have?::The reply cannot tell you. The independent database check found two.
- Can a blank count be treated as zero?::No. Thursday’s result had a blank count even though the trip was stored once.
- A saved reply names the right trip. What could still make it wrong?::Another entry could have arrived since the reply was created. Read the current count or compare against a trusted current version.

## Sources

- [MCP tools and structured content](https://modelcontextprotocol.io/specification/2025-11-25/server/tools)
- [How the stdio transport works](https://modelcontextprotocol.io/specification/2025-11-25/basic/transports)
- [MCP Python SDK v1 and its output types](https://py.sdk.modelcontextprotocol.io/v1/server/#structured-output)
- [Pydantic strict validation](https://docs.pydantic.dev/latest/concepts/strict_mode/)
- [Prior work on testing MCP servers with a Python client](https://realpython.com/courses/testing-mcp-servers-with-a-python-mcp-client/)
- [Code, test fixture, commands and agent replies](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/queue-mcp)
