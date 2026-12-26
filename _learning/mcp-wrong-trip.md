---
title: A valid MCP result for the wrong trip
date: 2026-12-21
status: budding
review: F76
tags: [MCP, Python, AI tools]
summary: One 7 km drive appears twice on an expense report. An AI agent sees one entry. Trace the trip ID through a Python client to see where the evidence disappeared.
---

## The gap

A driver wants to know why Monday’s 7 km drive added 14 km to their expenses. The app timed out while saving six trips, so the phone still shows all six as pending. Sending them again could create more duplicates.

I gave a coding agent a tool that counts saved entries for a trip. In this test, Monday’s trip has the ID `cedar` and Tuesday’s has the ID `ash`. I deliberately made the tool look up Tuesday when the agent asked about Monday. I wanted to know whether the client would catch the mix-up.

The tool reported success and returned this answer for `cedar`.

```json
{"op": "ash", "count": 1}
```

**Would you tell the driver that cedar was saved once?** Take a second look at the name. The result is a perfectly good answer to a different question.

Here is the line the first agent actually returned.

```text
cedar | 1 | Server confirmed one trip
```

By the time the model saw the result, the name `ash` was gone. The Python code between the tool and the model had replaced it with `cedar`.

## The click

The decisive check uses two pieces of information. The reply contains the operation the server looked up. The request tells us which operation the agent asked about. Validating the reply alone misses the mismatch.

### Follow one request through the agent

I built a small Python server with two functions. One lists pending trips. The other counts saved trips for an operation. The names are made up. The data lives in an in-memory SQLite database. Each call recreates the same snapshot so we can replay a failure exactly.

1. **The agent chooses a command.** I gave a coding agent access instructions for a Python command-line client. It started with `python3 client.py list` to find out what it could ask for.
2. **The client finds the tools.** It starts a local server process. The two programs agree on a protocol version. They exchange JSON messages through standard input and output. This is the `stdio` transport of the Model Context Protocol, or MCP. A `tools/list` request returns tool names, descriptions and expected inputs.
3. **The agent chooses the next question.** It calls `pending`, gets six operation IDs, then asks `receipt_count` about each. The client sends a `tools/call` request. In this example the agent runs a shell command for every call, so each starts a new session.
4. **The tool reads data.** Python queries the example database. For the faulty lookup, the server replaces `cedar` with `ash` just before the SQL count. It finds Tuesday’s one entry. Monday has two. The [interactive lab](https://pachulski.dev/labs/trip-receipts/) shows how a shared cache key can cause the same mistake in a separate test.
5. **The client decides what to pass on.** This is where the first version destroys the evidence. The model sees only the command output. It cannot compare the IDs if the client has already made them look identical.

### How two mistakes become convincing answers

I wrote this deliberately faulty adapter for the comparison. After checking for an explicit tool error, it takes the requested ID and fills in zero when the count is missing.

```python
body = reply.structuredContent or {}
return {"op": expected_op, "count": body.get("count", 0)}
```

Now suppose the tool sends `{"op": "beech"}`. The adapter reports zero trips. For `cedar`, it takes the answer for `ash` and reports one. Both results sound certain. Both are wrong.

The distinction matters for the next action. A real zero is evidence about the snapshot. An unknown count calls for another source of evidence. Neither authorizes a blind retry. [[one-tap-two-trips|The earlier HTTP experiment]] shows how a second request can add another 7 km.

## How I checked it

I sent the same decoded MCP replies through both adapters. I checked the actual row counts separately with a SQL query the agents never saw. Two fresh Codex sessions then ran the same task with different adapters. Only the client directory changed in the prompt. The Saved column shows the independent SQL count. The other columns show what each client told its agent. A question mark means the client lacked a reliable count.

| Trip ID | Saved | First client | Checked client |
| --- | --- | --- | --- |
| ash | 1 | 1 | 1 |
| beech | 1 | 0 | ? |
| cedar | 2 | 1 | ? |
| elm | 0 | 0 | 0 |
| oak | 2 | 2 | 2 |
| yew | 0 | ? | ? |

The checked client preserved three correct counts, including the zero for `elm`. It refused three others. The tool omitted a field for `beech`, returned the wrong operation for `cedar` and failed explicitly for `yew`. Looking at the evaluator’s database tells us `yew` had no rows. The agent had no way to know that.

### Make the check travel with the client

For our receipt tool the expected result has a string ID and a non-negative integer. Pydantic checks that shape. Strict mode also rejects `"0"` and `False` as counts. Then a separate check compares the ID with the original request.

```python
from pydantic import BaseModel, ConfigDict, Field, ValidationError

class Receipt(BaseModel):
    model_config = ConfigDict(strict=True, extra="forbid")
    op: str
    count: int = Field(ge=0)

def known_count(expected_op, reply):
    if reply.isError or reply.structuredContent is None:
        return None
    try:
        row = Receipt.model_validate(reply.structuredContent)
    except ValidationError:
        return None
    if row.op != expected_op:
        return None
    return row.count
```

That is the short version. The [full client](https://github.com/trOnk12/Company-websites-/blob/main/_learning/experiments/queue-mcp/client.py) keeps a different reason for each failure. If you own the server, declare the precise output type there too. A schema can require an ID. Checking that it matches a particular request still needs the ID that went out.

### What if the tool only returns text?

While building the example I first annotated the Python function with `-> dict`. On the official Python SDK version 1.29.0 the count was present in the text content and `structuredContent` was `None`. Changing the annotation to `-> dict[str, object]` produced both forms. The wider dictionary type still allowed a missing count.

This behavior is documented in [SDK issue 3725](https://github.com/modelcontextprotocol/python-sdk/issues/3725). MCP permits a text-only success when no output schema is declared. This client explicitly requires structured data for this tool. A tool designed to return prose would need a different reader.

## Try it without an AI account

[Try the six trip lookups in your browser](https://pachulski.dev/labs/trip-receipts/#practice) to check when you have enough evidence to trust a count. To run the original MCP test locally, use the commands below.

Copy the [experiment files](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/queue-mcp) into a fresh directory. On Linux or macOS with Python 3.12, run the following.

```sh
python3.12 -m venv .venv
. .venv/bin/activate
python -m pip install -r requirements.txt
python check.py > actual.json
python client.py list
python client.py pending '{}'
python client.py --unchecked receipt_count '{"op":"cedar"}'
python client.py receipt_count '{"op":"cedar"}'
```

The last command should report `Wrong operation` and exit with status 1. Change `cedar` to `elm` and it should return a successful zero. The [recorded output](https://github.com/trOnk12/Company-websites-/blob/main/_learning/experiments/queue-mcp/observed.json) includes the data before and after each adapter.

I also tried two changes in separate copies. I removed the ID comparison. Then, starting again from the working version, I gave a missing count a default of zero. Each change broke the test. A client that returns unknown for everything fails too.

**Limits.** This is a deliberately faulty snapshot and a real local MCP exchange. The example has one account and no concurrent writes. A stale answer for the right ID can still pass. The two [agent sessions](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/queue-mcp#agent-sessions) illustrate the consequence of changing the evidence. They tell us little about model quality or error rates in real apps. AI assisted with the code and writing. The repeatable check runs without a language model.

## Check yourself

- The response has the right types. Why can it still be wrong?::The fields describe ash. The request was for cedar. Check the relationship between request and response.
- What is the difference between elm and yew?::Elm returned a verified zero. The lookup for yew failed. Both have zero rows in this snapshot, but the client only knows that for elm.
- Would a more detailed prompt recover the missing name?::The faulty adapter already replaced it. The model would need access to the original result or an independent lookup.
- What would you test if this service handled multiple accounts?::Use the same operation ID under two test accounts. Verify account isolation on the server and match the result to the intended account and operation.

## Sources

- [MCP tools and structured content](https://modelcontextprotocol.io/specification/2025-11-25/server/tools)
- [How the stdio transport works](https://modelcontextprotocol.io/specification/2025-11-25/basic/transports)
- [MCP Python SDK v1 and its output types](https://py.sdk.modelcontextprotocol.io/v1/server/#structured-output)
- [Pydantic strict validation](https://docs.pydantic.dev/latest/concepts/strict_mode/)
- [Prior work on testing MCP servers with a Python client](https://realpython.com/courses/testing-mcp-servers-with-a-python-mcp-client/)
- [Code, test fixture, commands and agent replies](https://github.com/trOnk12/Company-websites-/tree/main/_learning/experiments/queue-mcp)
