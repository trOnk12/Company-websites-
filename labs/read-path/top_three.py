#!/usr/bin/env python3
"""Compare global top three with and without a late shard (Python 3.10+)."""
import argparse
from concurrent.futures import ThreadPoolExecutor
from contextlib import contextmanager, ExitStack
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import json
from threading import Event, Thread
from time import monotonic
from urllib.request import urlopen


WEST = [("ash", 98), ("elm", 89), ("pine", 85), ("fir", 81)]
EAST = [("maple", 97), ("willow", 92), ("birch", 80)]
VISIBLE = ["ash", "maple", "willow"]
EPOCH = "map-v2"

# Actual North score, advertised (dataset version, maximum score), delay, rule.
CASES = {
    "all": (92, (EPOCH, 92), False, "strict"),
    "below": (91, (EPOCH, 91), True, "strict"),
    "tie": (92, (EPOCH, 92), True, "strict"),
    "tie-broken": (92, (EPOCH, 92), True, "allow-equality"),
    "stale": (99, ("map-v1", 91), True, "strict"),
    "stale-broken": (99, ("map-v1", 91), True, "ignore-version"),
}
EXPECTED = {
    "all": (True, ["ash", "maple", "oak"], []),
    "below": (True, VISIBLE, ["North"]),
    "tie": (False, VISIBLE, ["North"]),
    "tie-broken": (True, VISIBLE, ["North"]),
    "stale": (False, VISIBLE, ["North"]),
    "stale-broken": (True, VISIBLE, ["North"]),
}


def top(rows):
    return sorted(rows, key=lambda row: (-row[1], row[0]))[:3]


@contextmanager
def shard(name, rows, blocked):
    arrived, release = Event(), Event()
    if not blocked:
        release.set()

    class Handler(BaseHTTPRequestHandler):
        def do_GET(self):
            if self.path != "/top?version=" + EPOCH:
                self.send_error(404)
                return
            arrived.set()
            if not release.wait(15):
                self.send_error(503)
                return
            body = json.dumps({"shard": name, "version": EPOCH, "rows": top(rows)}).encode()
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def log_message(self, *_):
            pass

    with ThreadingHTTPServer(("127.0.0.1", 0), Handler) as server:
        worker = Thread(target=server.serve_forever, kwargs={"poll_interval": 0.02})
        worker.start()
        try:
            yield f"http://127.0.0.1:{server.server_port}/top?version={EPOCH}", arrived, release
        finally:
            release.set()
            server.shutdown()
            worker.join(timeout=3)
            assert not worker.is_alive()


def fetch(url):
    with urlopen(url, timeout=20) as response:
        body = json.load(response)
    return monotonic(), body


def decide(replies, bounds, rule):
    missing = sorted(set(bounds) - set(replies))
    rows = top([tuple(row) for body in replies.values() for row in body["rows"]])
    cutoff = rows[-1][1] if len(rows) == 3 else None
    # A missing shard can certify the ranking only with a matching upper bound
    # and enough observed rows to have a cutoff. The missing coverage stays visible.
    exact = not missing
    if missing and cutoff is not None:
        exact = all(
            (version == EPOCH or rule == "ignore-version")
            and (cap < cutoff or (rule == "allow-equality" and cap == cutoff))
            for version, cap in (bounds[name] for name in missing)
        )
    return {"exact_top_three": exact, "missing_shards": missing,
            "ids": [item for item, _ in rows], "cutoff": cutoff}


def run(name):
    north_score, north_bound, blocked, rule = CASES[name]
    north = [("oak", north_score), ("cedar", north_score - 10)]
    original = {"West": WEST, "East": EAST, "North": north}
    bounds = {"West": (EPOCH, 98), "East": (EPOCH, 97), "North": north_bound}
    for key, (version, cap) in bounds.items():
        if version == EPOCH:
            assert all(score <= cap for _, score in original[key]), (key, cap)

    with ExitStack() as stack:
        services = {key: stack.enter_context(shard(key, rows, blocked and key == "North"))
                    for key, rows in original.items()}
        pool = stack.enter_context(ThreadPoolExecutor(max_workers=3))
        futures = {key: pool.submit(fetch, service[0]) for key, service in services.items()}
        try:
            for shard_name, (_, arrived, _) in services.items():
                assert arrived.wait(5), f"{shard_name} did not receive the request"
            on_time = {"West", "East"} if blocked else set(original)
            for key in on_time:
                futures[key].result(timeout=8)
            # Fire the cutoff after the intended on-time replies are observed.
            # The late handler cannot finish until the decision has been frozen.
            deadline = monotonic()
            replies = {}
            for key, future in futures.items():
                if future.done():
                    received, body = future.result()
                    if received <= deadline:
                        assert (body["shard"], body["version"]) == (key, EPOCH)
                        replies[key] = body
            assert set(replies) == on_time, replies
            result = decide(replies, bounds, rule)
        finally:
            # Release the slow reply after freezing the decision, then collect proof.
            services["North"][2].set()
        full = {key: job.result(timeout=6) for key, job in futures.items()}

    assert full["North"][0] > deadline if blocked else full["North"][0] <= deadline
    for key, (_, body) in full.items():
        assert (body["shard"], body["version"]) == (key, EPOCH)
        assert [tuple(row) for row in body["rows"]] == top(original[key])
    expected_exact, expected_ids, expected_missing = EXPECTED[name]
    assert (result["exact_top_three"], result["ids"], result["missing_shards"]) == (
        expected_exact, expected_ids, expected_missing
    ), result
    assert result["cutoff"] == 92
    truth = [item for item, _ in top([row for rows in original.values() for row in rows])]
    print(json.dumps({"case": name, "rule": rule, "query_version": EPOCH,
                      "north_bound": {"version": north_bound[0], "max_score": north_bound[1]},
                      "received_at_cutoff": sorted(replies), **result, "full_ids": truth}), flush=True)
    if result["exact_top_three"] and result["ids"] != truth:
        raise SystemExit("FAIL: promised exact top three disagrees with all shard rows")
    print("PASS: verified the ranking claim and reported missing coverage")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("case", choices=CASES)
    args = parser.parse_args()
    if not __debug__:
        parser.error("Run with Python assertions enabled")
    run(args.case)
