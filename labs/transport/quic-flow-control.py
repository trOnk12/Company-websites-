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


def run(name: str, connection: int, stream_a: int, stream_b: int,
        order: tuple[str, str] = ("A", "B"), first_amount: int = 8 * 1024) -> dict:
    flow = Flow(connection, {"A": stream_a, "B": stream_b})
    first = flow.send(order[0], first_amount)
    second = flow.send(order[1], 8 * 1024)
    return {"case": name, "first": first, "second": second,
            "connection_used": flow.connection_used}


def main() -> None:
    cases = [
        run("baseline", 12 * 1024, 8 * 1024, 8 * 1024),
        run("stream-only-limit-fix", 12 * 1024, 8 * 1024, 16 * 1024),
        run("connection-limit-fix", 20 * 1024, 8 * 1024, 16 * 1024),
        run("changed-send-order", 12 * 1024, 8 * 1024, 8 * 1024, ("B", "A")),
        run("changed-first-amount", 12 * 1024, 8 * 1024, 8 * 1024,
            first_amount=4 * 1024),
    ]
    expected = [
        ("A", 8192, "B", 4096, 0),
        ("A", 8192, "B", 4096, 0),
        ("A", 8192, "B", 8192, 4096),
        ("B", 8192, "A", 4096, 0),
        ("A", 4096, "B", 8192, 0),
    ]
    for case, want in zip(cases, expected, strict=True):
        first, second = case["first"], case["second"]
        got = (first["stream"], first["accepted"], second["stream"],
               second["accepted"], second["connection_left"])
        assert got == want, (case["case"], got, want)
        assert case["connection_used"] == first["accepted"] + second["accepted"]
    print("QUIC flow-control fixture: 5/5 cases passed")
    for case in cases:
        print(json.dumps(case, sort_keys=True))


if __name__ == "__main__":
    main()
