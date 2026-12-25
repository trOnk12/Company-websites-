#!/usr/bin/env python3
"""Does the map service stop when the front gate runs out of time?

Run python3 hop_deadline.py --rounds 3 with Python 3.11+ on one computer.
Add --next to let Dan ask for north while east might still hold the only slot.
The two services share a monotonic clock here. Its readings are meaningless
on another host. X-Lab-Deadline-Ns is a private header for this lab only.
"""

import argparse
from concurrent.futures import ThreadPoolExecutor, wait
from contextlib import closing, contextmanager
from http.client import HTTPConnection
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from multiprocessing import get_context
import platform
from threading import Lock
from time import monotonic_ns as now, sleep


HOST = "127.0.0.1"
EAST_PATH = "/maps/east"
NORTH_PATH = "/maps/north"
HEADER = "X-Lab-Deadline-Ns"
MS = 1_000_000  # nanoseconds in one millisecond
SECOND = 1000 * MS
BUDGET = 1000 * MS
SLOW_ROUTE_MS = 600
WORK = 650 * MS
NORTH_AT = 1050 * MS
NORTH_WORK = 100 * MS
GUARD = 8  # seconds to detect a stalled lab, separate from the gate's budget
EAST = (200, b"east")
NORTH = (200, b"north")
BUSY = (503, b"busy")
EXPIRED = (504, b"deadline")  # The gateway did not get a timely response.
MAP_STOPPED = (503, b"stopped")  # Local policy at the origin server.


def get(port, path, deadline=None):
    headers = {} if deadline is None else {HEADER: str(deadline)}
    with closing(HTTPConnection(HOST, port, timeout=GUARD)) as client:
        client.request("GET", path, headers=headers)
        with client.getresponse() as reply:
            return reply.status, reply.read()


def front_gate(request, report, map_port, route_ms, forward):
    start = now()
    deadline = start + BUDGET
    report.send(start)  # Let the driver schedule Dan independently of the reply.
    sleep(route_ms / 1000)  # Simulate choosing a route.
    routed = now()
    with ThreadPoolExecutor(max_workers=1) as worker:
        read = worker.submit(get, map_port, EAST_PATH, deadline if forward else None)
        remaining = max(0, deadline - now())
        done, _ = wait([read], timeout=remaining / SECOND)
        decision = now()
        answer = read.result() if done and decision < deadline else EXPIRED
        request.reply(*answer)
        # Even after sending 504, collect the map's reply. Keep its socket open.
        upstream = read.result()
    return deadline, routed, decision, upstream


def read_east(request, start):
    header = request.headers.get(HEADER)
    deadline = int(header) if header is not None else start + BUDGET
    ready = start + WORK
    # A simulated read that can stop. Check between short waits, even if the
    # gate never closes the socket. There is no shared cancellation flag.
    while True:
        end = now()
        if end >= deadline:
            return MAP_STOPPED, (start, deadline, end, "stopped", header)
        if end >= ready:
            return EAST, (start, deadline, end, "completed", header)
        sleep(min(25 * MS, ready - end, deadline - end) / SECOND)


def map_service(request, slot):
    # Two HTTP handlers can run at once. Only one can do a map read.
    acquired = slot.acquire(blocking=False)
    checked = now()
    if not acquired:
        request.reply(*BUSY)
        return checked, None
    try:
        if request.path == EAST_PATH:
            answer, trace = read_east(request, checked)
        else:
            sleep(NORTH_WORK / SECOND)
            answer, trace = NORTH, (checked, now())
    finally:
        slot.release()
    request.reply(*answer)
    return trace


def require(condition, message):
    if not condition:
        raise RuntimeError(message)


def serve(report, service, args, paths):
    config = (report, *args) if service is front_gate else (Lock(),)
    traces = {}
    record = Lock()

    class Handler(BaseHTTPRequestHandler):
        timeout = GUARD

        def do_GET(self):
            if self.path not in paths:
                self.send_error(404)
                return
            trace = service(self, *config)
            with record:
                traces[self.path] = trace

        def reply(self, status, body):
            self.send_response(status)
            # The phone can finish reading before the gate closes the socket.
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def log_message(self, *args):
            pass

    with ThreadingHTTPServer((HOST, 0), Handler) as server:
        server.daemon_threads = False  # Wait for both handlers before sending traces.
        server.timeout = GUARD
        report.send(server.server_port)
        for _ in paths:
            server.handle_request()
    report.send(traces)


def receive(pipe):
    require(pipe.poll(GUARD), "timed out waiting for a service report")
    return pipe.recv()


@contextmanager
def launch(service, *args, paths=(EAST_PATH,)):
    # Each child reports its port and observations to the phone process.
    # The only channel from the gate to the map service is HTTP.
    context = get_context("spawn")
    reader, writer = context.Pipe(duplex=False)
    with reader, writer:
        child = context.Process(target=serve, args=(writer, service, args, paths))
        child.start()
        writer.close()
        try:
            yield child.pid, receive(reader), reader
            child.join(GUARD)
            require(child.exitcode == 0, f"{service.__name__} failed to exit cleanly")
        finally:
            if child.is_alive():
                child.kill()
                child.join()
            child.close()


def phone(port, path):
    reply = get(port, path)
    return reply, now()


def run(case, break_repair, probe):
    route_ms = 100 if case == "healthy" else SLOW_ROUTE_MS
    forward = case != "reset" and not break_repair
    paths = (EAST_PATH, NORTH_PATH) if probe else (EAST_PATH,)
    with launch(map_service, paths=paths) as (map_pid, port, map_report):
        with launch(front_gate, port, route_ms, forward) as (gate_pid, gate_port, gate_report):
            with ThreadPoolExecutor(max_workers=1) as caller:
                east = caller.submit(phone, gate_port, EAST_PATH)
                start = receive(gate_report)
                if probe:
                    sleep(max(0, start + NORTH_AT - now()) / SECOND)
                    called = now()
                    north, delivered = phone(port, NORTH_PATH)
                reply, received = east.result()
            deadline, routed, decision, upstream = receive(gate_report)[EAST_PATH]
            maps = receive(map_report)
            began, limit, ended, outcome, header = maps[EAST_PATH]

    def at(stamp):
        return f"{(stamp - start) / MS:.1f}"

    source = "fresh" if header is None else "header"
    print(f"{case:<8} gate pid={gate_pid}  routed={at(routed)}  decided={at(decision)}"
          f"  Cara read {reply[0]} {reply[1].decode()} at {at(received)}")
    print(f"         map  pid={map_pid}  start={at(began)}  deadline={at(limit)} ({source})"
          f"  left={(limit - began) / MS:.1f}  {outcome} at {at(ended)}"
          f"  returned {upstream[0]} {upstream[1].decode()} to gate")
    if probe:
        checked, finished = maps[NORTH_PATH]
        slot = "busy" if finished is None else "acquired"
        print(f"         Dan  called={at(called)}  slot={slot} at {at(checked)}"
              f"  read {north[0]} {north[1].decode()} at {at(delivered)}")

    require(gate_pid != map_pid, "expected separate processes")
    require(deadline == start + BUDGET and start + route_ms * MS <= routed <= began < deadline,
            "unexpected route timing, try again on an idle computer")
    require(began <= decision <= received, "inconsistent gate and phone times")
    require(reply == (EAST if case == "healthy" else EXPIRED), f"unexpected phone reply {reply}")
    if case == "healthy":
        require(ended <= decision and received < deadline, "east did not arrive in time")
    else:
        require(decision >= deadline, "gate gave up before its deadline")
    if case == "shared":
        require(outcome == "stopped", "phone got 504 but the map completed instead of stopping")
        require(upstream == MAP_STOPPED, "expected the map to report expiry to the gate")
        require(deadline <= ended < began + WORK,
                "could not observe an early stop, try again on an idle computer")
    else:
        require(outcome == "completed" and upstream == EAST and began + WORK <= ended < limit,
                "expected the map to complete its full read")
    if case == "reset":
        require(header is None and limit == began + BUDGET, "expected a fresh map budget")
        require(received < ended, "could not observe work after the phone read 504")
    else:
        require(header == str(deadline) and limit == deadline, "the gate deadline changed")
    if probe:
        # Allow a scheduling delay, but make sure a full north read could still
        # fit before the earliest possible completion of the slow east route.
        require(received <= called and start + NORTH_AT <= called <= checked <= delivered and
                checked + NORTH_WORK < start + SLOW_ROUTE_MS * MS + WORK,
                "Dan missed the test window, try again on an idle computer")
        if case == "reset":
            require(checked < ended and finished is None and north == BUSY,
                    "expected Dan to find the slot occupied")
        else:
            require(ended <= checked and finished is not None and
                    checked + NORTH_WORK <= finished <= delivered and north == NORTH,
                    "expected Dan to use the released slot and receive north")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--rounds", type=int, default=1)
    parser.add_argument("--next", action="store_true", help="send Dan directly to the map service")
    parser.add_argument("--break-repair", action="store_true",
                        help="drop the header in the shared case and expect a failed check")
    args = parser.parse_args()
    if args.rounds < 1:
        parser.error("--rounds must be positive")
    cases = ["shared"] if args.break_repair else ["reset", "shared", "healthy"]
    print(f"Python {platform.python_version()} on {platform.system()} {platform.release()}")
    print(f"Cara asks the gate on {HOST} for GET {EAST_PATH}. Times in ms from gate handler entry.")
    print(f"Gate deadline {BUDGET // MS} ms. Simulated map read {WORK // MS} ms.")
    if args.next:
        print(f"Dan targets {NORTH_AT // MS} ms for GET {NORTH_PATH}."
              f" One map slot. North needs {NORTH_WORK // MS} ms.")
    for number in range(1, args.rounds + 1):
        print(f"Round {number}/{args.rounds}")
        for case in cases:
            run(case, args.break_repair, args.next)
    print(f"PASS {len(cases) * args.rounds} cases")


if __name__ == "__main__":
    try:
        main()
    except RuntimeError as error:
        raise SystemExit(f"FAIL {error}")
