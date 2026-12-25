#!/usr/bin/env python3
"""Follow two real HTTP waits to one PostgreSQL query and a third request to the pool.

Use a disposable local PostgreSQL 17 database. See http-cancel.md for the setup.
Each schedule deliberately serves just one pair of west requests.
"""

import argparse
from concurrent.futures import ThreadPoolExecutor, wait
from http.client import HTTPConnection
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
import secrets
from threading import Event, Lock, Thread
from time import monotonic, sleep

import psycopg
from psycopg import errors, pq
from psycopg_pool import ConnectionPool, PoolTimeout


def require(ok, message):
    if not ok:
        raise RuntimeError(message)


def until(condition, label):
    end = monotonic() + 5
    while not condition():
        require(monotonic() < end, f"Could not observe {label}")
        sleep(0.005)


class Service:
    def __init__(self, pool, key, case, worker):
        self.pool, self.key, self.case, self.worker = pool, key, case, worker
        self.lock = Lock()
        self.joined, self.start, self.failed, self.clean = (Event() for _ in range(4))
        self.west = None
        self.conn = None
        self.callers = set()
        self.budgets = {"Ada": 0.4, "Ben": 6 if case == "stay" else 0.8}
        self.t0 = None
        self.east_pid = None
        self.cancels = 0

    def log(self, message):
        stamp = "setup" if self.t0 is None else f"{1000 * (monotonic() - self.t0):.1f} ms"
        print(f"  {stamp:>10}  {message}", flush=True)

    def read_west(self):
        with self.pool.connection(timeout=4) as db:
            with self.lock:
                self.conn = db
                self.pid = db.info.backend_pid
            try:
                # A guard against a stuck lab. A normal cancellation arrives much earlier.
                db.execute("SET LOCAL statement_timeout = '20s'")
                self.log(f"west SQL starts on pid={self.pid}")
                row = db.execute("SELECT 'west', pg_advisory_xact_lock(%s)", (self.key,)).fetchone()
                self.log("west SQL completed")
                return row[0]
            except errors.QueryCanceled as error:
                require(error.sqlstate == "57014" and self.cancels == 1, "unexpected interruption")
                require(db.info.transaction_status == pq.TransactionStatus.INERROR, "expected failure")
                self.log("west SQL returned 57014")
                self.failed.set()
                # Stretch the cleanup interval so we can actually observe the queue.
                require(self.clean.wait(6), "cleanup gate was never opened")
                db.rollback()
                require(db.info.transaction_status == pq.TransactionStatus.IDLE, "rollback failed")
                self.log("rollback complete, leaving pool context")
                return "cancelled"
            finally:
                # A late timeout cannot send a cancel to a subsequent borrower.
                with self.lock:
                    self.conn = None

    def west_request(self, name):
        with self.lock:
            self.callers.add(name)
            if self.west is None:
                self.west = self.worker.submit(self.read_west)
            if self.callers == set(self.budgets):
                self.joined.set()
        require(self.start.wait(8), "missing start signal")
        remaining = self.t0 + self.budgets[name] - monotonic()
        done, _ = wait([self.west], timeout=max(remaining, 0))
        with self.lock:
            self.callers.remove(name)
            self.log(f"{name} handler decides {200 if done else 504}, west waiters={len(self.callers)}")
            if not done and not self.callers and self.conn and self.case != "keep":
                self.cancels += 1
                self.log("request west cancellation")
                self.conn.cancel_safe(timeout=3)
        if not done:
            return 504, "deadline"
        return 200, self.west.result()

    def east_request(self):
        self.log("east asks to borrow")
        try:
            with self.pool.connection(timeout=1) as db:
                self.east_pid = db.info.backend_pid
                self.log(f"east SQL starts on pid={self.east_pid}")
                return 200, db.execute("SELECT 'east'").fetchone()[0]
        except PoolTimeout:
            require(self.east_pid is None, "east ran SQL before pool timeout")
            return 503, "pool busy"


class Handler(BaseHTTPRequestHandler):
    def log_message(self, *args):
        pass

    def do_GET(self):
        service = self.server.service
        if self.path in ("/west/Ada", "/west/Ben"):
            status, text = service.west_request(self.path.split("/")[-1])
        elif self.path == "/east":
            status, text = service.east_request()
        else:
            self.send_error(404)
            return
        try:
            self.send_response(status)
            self.end_headers()
            self.wfile.write(text.encode())
        except (BrokenPipeError, ConnectionResetError):
            service.log(f"peer gone on {self.path}")


def request(address, path, close_early=False):
    client = HTTPConnection(*address, timeout=14)
    try:
        client.request("GET", path)
        if close_early:
            return None
        response = client.getresponse()
        return response.status, response.read().decode()
    finally:
        client.close()


def run(pool, holder, observer, case, broken):
    print(f"\n{case}" + (" (cancel removed)" if broken else ""))
    key = secrets.randbits(62)
    holder.execute("SELECT pg_advisory_xact_lock(%s)", (key,))
    with ThreadPoolExecutor(1) as worker, ThreadingHTTPServer(("127.0.0.1", 0), Handler) as server:
        server.service = service = Service(pool, key, "keep" if broken else case, worker)
        listener = Thread(target=server.serve_forever, args=(0.05,))
        listener.start()

        def blocked():
            with service.lock:
                if not service.conn:
                    return False
                pid = service.pid
            row = observer.execute("""
                SELECT state, wait_event_type, wait_event, pg_blocking_pids(pid)
                FROM pg_stat_activity WHERE pid = %s
            """, (pid,)).fetchone()
            return row == ("active", "Lock", "advisory", [holder.info.backend_pid])

        def queued():
            return pool.get_stats()["requests_waiting"] == 1

        with ThreadPoolExecutor(3) as clients:
            def get(path, close=False):
                return clients.submit(request, server.server_address, path, close)

            try:
                ada, ben = get("/west/Ada"), get("/west/Ben", case == "close")
                require(service.joined.wait(5), "missing west caller")
                until(blocked, "west waiting for the holder")
                if case == "close":
                    require(ben.result() is None, "Ben should have closed his client")
                    service.log("Ben closed the HTTP client without reading a reply")
                service.t0 = monotonic()
                service.log("both handler budgets begin")
                service.start.set()
                require(ada.result() == (504, "deadline"), "Ada must receive 504")
                require(blocked(), "west must still be waiting")
                with service.lock:
                    require(service.callers == {"Ben"} and not service.cancels,
                            "Ada must leave Ben's read running")
                if case == "stay":
                    holder.rollback()
                    require(ben.result() == (200, "west"), "Ben lost the shared answer")
                elif case != "close":
                    require(ben.result() == (504, "deadline"), "Ben must receive 504")

                cancel = case in ("cancel", "close") and not broken
                if cancel:
                    require(service.failed.wait(5), "no cancellation reply from PostgreSQL")
                    until(lambda: observer.execute(
                        "SELECT state FROM pg_stat_activity WHERE pid = %s", (service.pid,)
                    ).fetchone() == ("idle in transaction (aborted)",), "failed transaction")
                    service.log("observer sees an aborted transaction")
                east = get("/east")
                if case != "stay":
                    until(queued, "east queued before SQL")
                    service.log("pool reports one waiting borrower")
                    service.clean.set()
                reply = east.result()
                service.log(f"east client received {reply}")
                if case == "keep" or broken:
                    require(blocked() and service.east_pid is None, "west must still hold the lease")
                holder.rollback()
                result = service.west.result(timeout=5)
                require(result == ("cancelled" if cancel else "west"), "wrong west outcome")
                require(service.cancels == int(cancel), "wrong number of cancel requests")
                with pool.connection(timeout=2) as db:
                    pid = db.execute("SELECT pg_backend_pid()").fetchone()[0]
                    require(pid == service.pid, "pool replaced the original session")
                require(pool.get_stats()["requests_waiting"] == 0, "queue did not drain")
                service.log(f"probe reuses pid={pid}")
                if case == "keep":
                    require(reply == (503, "pool busy"), "expected east to expire before SQL")
                else:
                    require(reply == (200, "east") and service.east_pid == service.pid,
                            "east needed 200 on the same connection after west released it")
            finally:
                service.start.set()
                service.clean.set()
                holder.rollback()
                server.shutdown()
                listener.join()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("dsn", help="disposable PostgreSQL 17 database on localhost")
    parser.add_argument("--rounds", type=int, default=1)
    parser.add_argument("--skip-cancel", action="store_true", help="remove repair, expect a failed check")
    args = parser.parse_args()
    require(args.rounds > 0, "rounds must be positive")
    with (psycopg.connect(args.dsn) as holder, psycopg.connect(args.dsn, autocommit=True) as observer,
          ConnectionPool(args.dsn, min_size=1, max_size=1, open=False) as pool):
        pool.wait(timeout=5)
        print(f"PostgreSQL {holder.info.server_version}, psycopg {psycopg.__version__}, "
              f"libpq {pq.version()}")
        for _ in range(args.rounds):
            for case in (["cancel"] if args.skip_cancel else ["stay", "keep", "cancel", "close"]):
                run(pool, holder, observer, case, args.skip_cancel)
        print(f"PASS {4 * args.rounds} schedules")


if __name__ == "__main__":
    main()
