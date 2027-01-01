#!/usr/bin/env python3
"""Small QUIC flow-control exercise with no network dependency."""
from dataclasses import dataclass
import json


@dataclass
class Flow:
    connection_limit: int
    stream_limits: dict[str, int]
    connection_used: int = 0
    stream_used: dict[str, int] | None = None

    def __post_init__(self):
        self.stream_used = {name: 0 for name in self.stream_limits}

    def send(self, stream: str, amount: int) -> dict:
        stream_left = self.stream_limits[stream] - self.stream_used[stream]
        connection_left = self.connection_limit - self.connection_used
        accepted = min(amount, stream_left, connection_left)
        self.stream_used[stream] += accepted
        self.connection_used += accepted
        return {
            "stream": stream,
            "asked": amount,
            "accepted": accepted,
            "stream_left": stream_left - accepted,
            "connection_left": connection_left - accepted,
        }


def run(name: str, connection: int, stream_a: int, stream_b: int) -> dict:
    flow = Flow(connection, {"A": stream_a, "B": stream_b})
    first = flow.send("A", 8 * 1024)
    second = flow.send("B", 8 * 1024)
    return {"case": name, "first": first, "second": second,
            "connection_used": flow.connection_used}


def main() -> None:
    cases = [
        run("stream-only-limit-fix", 12 * 1024, 8 * 1024, 16 * 1024),
        run("connection-limit-fix", 20 * 1024, 8 * 1024, 16 * 1024),
        run("changed-send-order", 12 * 1024, 8 * 1024, 8 * 1024),
    ]
    assert cases[0]["second"]["accepted"] == 4 * 1024
    assert cases[0]["second"]["connection_left"] == 0
    assert cases[1]["second"]["accepted"] == 8 * 1024
    assert cases[2]["first"]["accepted"] == 8 * 1024
    print("QUIC flow-control fixture: 3/3 assertions passed")
    for case in cases:
        print(json.dumps(case, sort_keys=True))


if __name__ == "__main__":
    main()
