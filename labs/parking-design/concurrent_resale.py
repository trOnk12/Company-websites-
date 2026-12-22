"""Two independent checkout processes race to resell the same cancelled seat.

Python 3.11+, SQLite 3.24+. Local loopback, disposable database, no dependencies.
The synchronization objects arrange the test schedule; SQLite enforces the rule.
"""
import argparse
import concurrent.futures
import json
import multiprocessing as mp
import os
import sqlite3
import sys
from contextlib import closing, contextmanager
from http.client import HTTPConnection
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path
from tempfile import TemporaryDirectory

IDS = {"Ada": 42, "Ben": 44}
WAIT = 10


def require(condition, message):
    if not condition:
        raise AssertionError(message)


def connect(path):
    return sqlite3.connect(path, isolation_level=None, timeout=0)


def initialize(path, mutation):
    with closing(connect(path)) as db:
        db.executescript("""
            CREATE TABLE ticket (
                id INTEGER PRIMARY KEY, event TEXT NOT NULL, seat TEXT NOT NULL,
                buyer TEXT NOT NULL, active INTEGER NOT NULL CHECK(active IN (0, 1))
            );
            INSERT INTO ticket VALUES (41, 'Friday', 'B12', 'Ada', 0);
            INSERT INTO ticket VALUES (43, 'Saturday', 'B12', 'Ada', 1);
        """)
        if mutation != "no-seat-rule":
            db.execute("CREATE UNIQUE INDEX one_active_seat "
                       "ON ticket(event, seat) WHERE active = 1")


def serve(path, buyer, first, mutation, rendezvous, locked, busy_seen,
          committed, ready):
    class Checkout(BaseHTTPRequestHandler):
        def reply(self, status, body):
            encoded = json.dumps(body).encode()
            self.send_response(status)
            self.send_header("Content-Type", "application/json")
            self.send_header("Content-Length", str(len(encoded)))
            self.end_headers()
            self.wfile.write(encoded)

        def do_GET(self):
            if self.path != "/history":
                return self.send_error(404)
            with closing(connect(path)) as db:
                rows = db.execute(
                    "SELECT id, event, seat, buyer, active FROM ticket ORDER BY id"
                ).fetchall()
            self.reply(200, rows)

        def do_POST(self):
            if self.path == "/cancel/41":
                with closing(connect(path)) as db:
                    condition = "id = 41"
                    if mutation == "cancel-by-seat":
                        condition = "event = 'Friday' AND seat = 'B12'"
                    count = db.execute(
                        "UPDATE ticket SET active = 0 WHERE buyer = 'Ada' "
                        "AND active = 1 AND " + condition
                    ).rowcount
                return self.reply(200, {"changed": count})
            if self.path != "/buy" or buyer is None:
                return self.send_error(404)

            with closing(connect(path)) as db:
                # The read finishes before either new write. It is not a claim.
                before = db.execute(
                    "SELECT id FROM ticket WHERE event = 'Friday' "
                    "AND seat = 'B12' AND active = 1"
                ).fetchall()
                require(before == [], f"{buyer} did not see a free seat")
                rendezvous.wait(timeout=WAIT)
                observed_busy = False
                if buyer == first:
                    db.execute("BEGIN IMMEDIATE")
                    locked.set()
                    require(busy_seen.wait(WAIT), "other writer never observed BUSY")
                else:
                    require(locked.wait(WAIT), "first writer never acquired write lock")
                    try:
                        db.execute("BEGIN IMMEDIATE")
                    except sqlite3.OperationalError as exc:
                        require(exc.sqlite_errorcode == sqlite3.SQLITE_BUSY, repr(exc))
                        observed_busy = True
                    else:
                        raise AssertionError("second writer acquired the held lock")
                    busy_seen.set()
                    require(committed.wait(WAIT), "first writer never committed")
                    db.execute("BEGIN IMMEDIATE")

                # Both requests saw an empty seat; only the database can now decide.
                count = db.execute(
                    "INSERT INTO ticket VALUES (?, 'Friday', 'B12', ?, 1) "
                    "ON CONFLICT DO NOTHING", (IDS[buyer], buyer)
                ).rowcount
                db.execute("COMMIT")
                if buyer == first:
                    # In rollback-journal mode a completed COMMIT releases the lock.
                    committed.set()

            confirmed = count == 1 or mutation == "ignore-count"
            self.reply(201 if confirmed else 409, {
                "ticket": IDS[buyer] if confirmed else None,
                "changed": count, "saw_free": True, "busy": observed_busy,
            })

        def log_message(self, *args):
            pass

    with HTTPServer(("127.0.0.1", 0), Checkout) as server:
        ready.send((server.server_port, os.getpid()))
        ready.close()
        server.serve_forever()


@contextmanager
def service(ctx, path, mutation, buyer=None, first=None, sync=(None,) * 4):
    receiver, sender = ctx.Pipe(duplex=False)
    process = ctx.Process(target=serve,
                          args=(path, buyer, first, mutation, *sync, sender))
    process.start()
    sender.close()
    try:
        require(receiver.poll(WAIT), "server failed to start")
        port, pid = receiver.recv()
        yield port, pid
    finally:
        receiver.close()
        if process.is_alive():
            process.terminate()
        process.join(WAIT)
        if process.is_alive():
            process.kill()
            process.join()
        process.close()


def request(port, route, method="POST"):
    with closing(HTTPConnection("127.0.0.1", port, timeout=WAIT * 2)) as http:
        http.request(method, route)
        response = http.getresponse()
        return response.status, json.loads(response.read())


def run(ctx, path, first, mutation):
    initialize(path, mutation)
    sync = (ctx.Barrier(2), ctx.Event(), ctx.Event(), ctx.Event())
    second = "Ben" if first == "Ada" else "Ada"
    with service(ctx, path, mutation, first, first, sync) as (port_a, pid_a):
        with service(ctx, path, mutation, second, first, sync) as (port_b, pid_b):
            require(pid_a != pid_b, "expected separate processes")
            with concurrent.futures.ThreadPoolExecutor(2) as pool:
                a = pool.submit(request, port_a, "/buy")
                b = pool.submit(request, port_b, "/buy")
                replies = {first: a.result(), second: b.result()}
    with service(ctx, path, mutation) as (port, _):
        status, history = request(port, "/history", "GET")
        require(status == 200, "history read failed")
        cancel_status, cancellation = request(port, "/cancel/41")
        require(cancel_status == 200, "cancel failed")

    with service(ctx, path, mutation) as (port, _):
        status, final = request(port, "/history", "GET")
        require(status == 200, "final history read failed")

    active = [row[0] for row in final if row[4] == 1]
    expected = sorted([IDS[first], 43])
    print(f"{first:3} first | Ada {replies['Ada'][0]}/{replies['Ada'][1]['changed']} "
          f"Ben {replies['Ben'][0]}/{replies['Ben'][1]['changed']} | "
          f"{second} BUSY={replies[second][1]['busy']} | "
          f"cancel changed={cancellation['changed']} | active={active}", flush=True)

    # These are contract checks, not a check that a fault behaved as expected.
    require(all(body["saw_free"] for _, body in replies.values()), "both must see free")
    require(not replies[first][1]["busy"] and replies[second][1]["busy"],
            "missing real write conflict")
    require(replies[first] == (201, {
        "ticket": IDS[first], "changed": 1, "saw_free": True, "busy": False
    }), "first buyer was not confirmed with the right ticket")
    require(replies[second] == (409, {
        "ticket": None, "changed": 0, "saw_free": True, "busy": True
    }), "second buyer got a false confirmation or an extra ticket")
    expected_rows = sorted([
        [41, "Friday", "B12", "Ada", 0],
        [43, "Saturday", "B12", "Ada", 1],
        [IDS[first], "Friday", "B12", first, 1],
    ])
    require(history == expected_rows, "reopened history disagrees with replies")
    require(cancellation == {"changed": 0}, "old cancellation changed a later sale")
    require(final == expected_rows and active == expected, "saved tickets changed")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mutate", choices=["no-seat-rule", "ignore-count",
                        "cancel-by-seat"], help="break one rule; the contract must fail")
    parser.add_argument("--first", choices=["Ada", "Ben"],
                        help="run just the selected write order")
    args = parser.parse_args()
    print(f"Python {sys.version.split()[0]}, SQLite {sqlite3.sqlite_version}", flush=True)
    ctx = mp.get_context("spawn")
    with TemporaryDirectory() as folder:
        for first in (args.first,) if args.first else ("Ada", "Ben"):
            run(ctx, Path(folder) / (first + ".db"), first, args.mutate)
    print("Selected write orders preserve the exact ticket contract.")


if __name__ == "__main__":
    main()
