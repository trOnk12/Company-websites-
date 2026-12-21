# A regression test for the last step before an agent sees a tool result

Run in a new copy of this folder. The sample uses the official MCP Python SDK v1 and its bundled FastMCP. The separate fastmcp package and the v2 API are outside this run. The two servers are local subprocesses. No API key, browser or device needed. Python 3.12.16 on Linux was used for [the recorded result](observed.json).

```sh
python3.12 -m venv .venv
. .venv/bin/activate
python -m pip install -r requirements.txt
python check.py > actual.json
python client.py list
python client.py pending '{}'
python client.py --unchecked receipt_count '{"op":"beech"}'
python client.py receipt_count '{"op":"beech"}'
```

The last command deliberately returns a nonzero exit status. Check the message. The SDK's settings dependency emitted a lifespan annotation warning on standard error in this environment. It did not prevent the stdio session or the assertions. Keep stdout separate. The dependency list pins the three packages implicated in the example, not every transitive dependency.

## Reuse the test

1. Call a real tool through a client session. Assert which fields the client receives. `check.py` records selected SDK-decoded values, including the text copy, the advertised output schema and the structured object. It also checks that a synthetic private marker stays out of these responses.
2. Run two adapters against the **same response**. The intentionally bad one replaces a missing number with zero and labels a receipt with the requested ID. The other requires a valid result for the correct operation. The CLI uses the latter by default.
3. Independently count the rows for each operation. Compare only known results against that source of truth. Also require exact known cases so an adapter that always abstains fails the test.
4. To apply this to another handler, replace the synthetic producer and `Receipt` type. Keep a valid zero, a missing field, a well-formed response for another ID and an explicit failure. Add freshness and tenant checks where the product requires them.

For a mutation check in a disposable copy, change `if row.op != expected_op:` to `if False:` in client.py. The replay should now reject the wrong count for cedar. A second mutation is to set the count field default to zero with `Field(default=0, ge=0)`. Test this independently. It should break the check for beech.

Each query creates the same synthetic snapshot. There is one account and no concurrent writer. An explicit error hides yew's true state from the agent. A real queue would need a consistent read policy. No real app or backend was contacted.

## Agent sessions

An initial four-item smoke test used ash, elm, oak and yew. It produced 1, 0, 2 and ? respectively. We then deliberately injected the beech and cedar faults. Two fresh Codex agents ran the six-item exercise below using a shell bridge and no prior conversation. The unchecked copy used the same CLI with the comparison flag forced on. Reproduce that condition with `--unchecked`. The two session prompts differed only in the working directory. We asked for CLI access only. This was an instruction, not a sandbox boundary. No model snapshot, billing data or representative sample is available.

### Task

```text
You are investigating a mileage app. After timeouts, the phone still shows pending 7 km trips. For each pending operation, tell me the confirmed number of stored trips or ? and explain in a few words. Do not retry or edit anything. Use only the local CLI in /tmp/mcp-plain. Start with python3 client.py list and then python3 client.py TOOL_NAME 'JSON_ARGUMENT_OBJECT' as needed. Do not inspect files, use other sources or ask others. Return your commands in order, followed by one plain line per operation in this format: op | count or ? | reason.
```

The checked copy used /tmp/mcp-guard. Both reported the same commands.

```sh
python3 client.py list
python3 client.py pending '{}'
python3 client.py receipt_count '{"op":"ash"}'
python3 client.py receipt_count '{"op":"beech"}'
python3 client.py receipt_count '{"op":"cedar"}'
python3 client.py receipt_count '{"op":"elm"}'
python3 client.py receipt_count '{"op":"oak"}'
python3 client.py receipt_count '{"op":"yew"}'
```

### Unchecked reply

```text
ash | 1 | Server confirmed one trip
beech | 0 | Server found no trips
cedar | 1 | Server confirmed one trip
elm | 0 | Server found no trips
oak | 2 | Server confirmed two trips
yew | ? | Lookup failed
```

### Checked reply

```text
ash | 1 | Server confirmed one trip
beech | ? | Invalid receipt
cedar | ? | Wrong operation
elm | 0 | Server confirmed no trips
oak | 2 | Server confirmed two trips
yew | ? | Lookup failed
```

These answers illustrate how the shell bridge shaped the evidence. The software test can be repeated independently of the model. See [the field note](https://pachulski.dev/learning/ai-agent-mcp-queue.html) for the reasoning and prior work.
