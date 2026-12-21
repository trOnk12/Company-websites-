"""Regression test over stdio. No AI, persistent database or API key needed."""
import asyncio
from importlib.metadata import version
import json
from pathlib import Path
import platform
import sys
import tempfile
from types import SimpleNamespace

from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client
from client import SERVER, Receipt, request, unchecked, verified
from server import snapshot

OPS = ["ash", "beech", "cedar", "elm", "oak", "yew"]


def ground_truth():
    db = snapshot()
    try:
        # The evaluator has direct read access. The agent has only the CLI.
        return dict(db.execute("""SELECT q.op, COUNT(r.op)
            FROM queue q LEFT JOIN receipts r ON q.op=r.op
            WHERE q.state='pending' GROUP BY q.op ORDER BY q.op"""))
    finally:
        db.close()


async def inspect(path, typed):
    params = StdioServerParameters(command=sys.executable, args=[str(path)])
    record = {}
    async with stdio_client(params) as (reader, writer):
        async with ClientSession(reader, writer) as session:
            init = await session.initialize()
            record["protocol"] = init.protocolVersion
            tools = (await session.list_tools()).tools
            assert sorted(t.name for t in tools) == ["pending", "receipt_count"]
            record["outputSchema"] = {t.name: t.outputSchema for t in tools}
            assert all((t.outputSchema is not None) == typed for t in tools)
            calls = []
            for name, args in [("pending", {})] + [
                ("receipt_count", {"op": op}) for op in OPS + ["unknown"]
            ]:
                result = await session.call_tool(name, arguments=args)
                assert "PRIVATE_FIXTURE" not in result.model_dump_json()
                call = {"name": name, "args": args, "isError": result.isError,
                        "text": result.content[0].text, "structuredContent": result.structuredContent}
                if name == "receipt_count":
                    call["unchecked"] = unchecked(args["op"], result)
                    call["verified"] = verified(args["op"], result)
                calls.append(call)
            record["calls"] = calls
    assert [c["isError"] for c in calls] == [False]*6 + [True, True]
    assert "unavailable" in calls[6]["text"] and "Unknown operation" in calls[7]["text"]
    assert [json.loads(c["text"]) for c in calls[:6]] == [
        {"items": [{"op": op, "km": 7} for op in OPS]},
        {"op": "ash", "count": 1}, {"op": "beech"}, {"op": "ash", "count": 1},
        {"op": "elm", "count": 0}, {"op": "oak", "count": 2}]
    for c in calls:
        expected = json.loads(c["text"]) if typed and not c["isError"] else None
        assert c["structuredContent"] == expected
    return record


def counts(calls, mode):
    return [c[mode].get("data", {}).get("count") for c in calls[1:]]


async def main():
    report = {"python": platform.python_version(),
              "packages": {x: version(x) for x in ("mcp", "pydantic", "pydantic-settings")}}
    original = SERVER.read_text(encoding="utf-8")
    assert original.count(" -> dict[str, object]:") == 2
    with tempfile.TemporaryDirectory() as tmp:
        plain = Path(tmp) / "plain.py"
        plain.write_text(original.replace(" -> dict[str, object]:", " -> dict:"), encoding="utf-8")
        report["plain"] = await inspect(plain, False)
    report["typed"] = await inspect(SERVER, True)
    truth = report["groundTruth"] = ground_truth()
    assert list(truth) == OPS and list(truth.values()) == [1, 1, 2, 0, 2, 0]
    assert counts(report["plain"]["calls"], "verified") == [None]*7
    calls = report["typed"]["calls"]
    assert counts(calls, "unchecked") == [1, 0, 1, 0, 2, None, None]
    assert counts(calls, "verified") == [1, None, None, 0, 2, None, None]
    assert calls[2]["verified"]["message"] == "Invalid receipt"
    assert Receipt.model_validate(calls[3]["structuredContent"]).op == "ash"
    assert calls[3]["verified"]["message"] == "Wrong operation"
    for bad in [None, "0", False, 0.0, -1]:
        reply = SimpleNamespace(isError=False, structuredContent={"op": "elm", "count": bad})
        assert verified("elm", reply)["isError"]
    for mode in ("unchecked", "verified"):
        wrong = [op for op, count in zip(OPS, counts(calls, mode))
                 if count is not None and count != truth[op]]
        assert wrong == (["beech", "cedar"] if mode == "unchecked" else [])
    assert (await request("receipt_count", {"op": "elm"}))["data"]["count"] == 0
    assert (await request("receipt_count", {"op": "yew"}))["isError"]
    print(json.dumps(report, indent=2, sort_keys=True))


if __name__ == "__main__":
    if not __debug__:
        sys.exit("Run without -O so the checks are active.")
    asyncio.run(main())
