"""An explicit command-line bridge between a coding agent and a local MCP server."""
import argparse
import asyncio
import json
from pathlib import Path
from pydantic import BaseModel, ConfigDict, Field, ValidationError
import sys
from mcp import ClientSession, StdioServerParameters
from mcp.client.stdio import stdio_client

SERVER = Path(__file__).with_name("server.py").resolve()


class Receipt(BaseModel):
    model_config = ConfigDict(strict=True, extra="forbid")
    op: str
    count: int = Field(ge=0)


def verified(expected_op, reply):
    """Keep unknown distinct from zero. Never substitute the requested ID."""
    if reply.isError:
        return {"isError": True, "message": "Lookup failed"}
    if reply.structuredContent is None:
        return {"isError": True, "message": "No structured result"}
    try:
        row = Receipt.model_validate(reply.structuredContent)
    except ValidationError:
        return {"isError": True, "message": "Invalid receipt"}
    if row.op != expected_op:
        return {"isError": True, "message": "Wrong operation"}
    return {"isError": False, "data": row.model_dump()}


def unchecked(expected_op, reply):
    """Deliberately broken comparison. Never use for real decisions."""
    if reply.isError:
        return {"isError": True, "message": "Lookup failed"}
    body = reply.structuredContent or {}
    return {"isError": False, "data": {"op": expected_op, "count": body.get("count", 0)}}


async def request(name, args, *, compare=False):
    params = StdioServerParameters(command=sys.executable, args=[str(SERVER)])
    async with stdio_client(params) as (reader, writer):
        async with ClientSession(reader, writer) as session:
            await session.initialize()
            if name == "list":
                result = await session.list_tools()
                return [{"name": t.name, "description": t.description, "inputSchema": t.inputSchema}
                        for t in result.tools]
            reply = await session.call_tool(name, arguments=args)
            if name == "receipt_count":
                project = unchecked if compare else verified
                return project(args.get("op"), reply)
            if reply.isError:
                return {"isError": True, "message": reply.content[0].text}
            if reply.structuredContent is None:
                return {"isError": True, "message": "Expected a structured result"}
            return {"isError": False, "data": reply.structuredContent}


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--unchecked", action="store_true", help="Run the deliberately faulty example")
    parser.add_argument("name", help="list or a tool name")
    parser.add_argument("arguments", nargs="?", default="{}")
    options = parser.parse_args()
    response = asyncio.run(request(options.name, json.loads(options.arguments), compare=options.unchecked))
    print(json.dumps(response, sort_keys=True))
    if isinstance(response, dict) and response.get("isError"):
        sys.exit(1)
