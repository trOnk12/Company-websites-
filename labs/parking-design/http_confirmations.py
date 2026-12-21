"""Can both phones get a confirmation for the last space?

Run python3 http_confirmations.py. Everything runs on this computer.
Two requests read the same space before either writes. We let A write
first so you can change one rule at a time and replay the same mistake.
Predict which phone gets a false confirmation when B changes zero rows.
"""

import sqlite3
import sys
from concurrent.futures import ThreadPoolExecutor
from contextlib import closing, contextmanager
from http.client import HTTPConnection
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from subprocess import PIPE, Popen
from tempfile import TemporaryDirectory
from threading import Barrier, Event


def read_owner(db):
    return db.execute("SELECT owner FROM slots WHERE id = 1").fetchone()[0]


def serve(database, rule):
    both_read = Barrier(2)
    a_finished = Event()

    class Booking(BaseHTTPRequestHandler):
        def do_POST(self):
            if self.path not in ("/book/A", "/book/B"):
                return self.send_error(404)
            driver = self.path[-1]
            # Each request uses its own connection. Each statement commits on its own.
            with closing(sqlite3.connect(database, isolation_level=None)) as db:
                seen = read_owner(db)
                both_read.wait(timeout=5)
                if seen is not None:
                    return self.reply(409, "full", seen, "skipped")

                # Only the experiment controls the order. The SQL decides who wins.
                if driver == "B" and not a_finished.wait(timeout=5):
                    raise TimeoutError("A never finished writing")
                sql = "UPDATE slots SET owner = ? WHERE id = 1"
                if rule != "blind":
                    sql += " AND owner IS NULL"
                changed = db.execute(sql, (driver,)).rowcount
                if driver == "A":
                    a_finished.set()

            if rule == "ignore" or changed == 1:
                self.reply(200, "confirmed", "free", changed)
            else:
                self.reply(409, "full", "free", changed)

        def do_GET(self):
            if self.path != "/owner":
                return self.send_error(404)
            with closing(sqlite3.connect(database)) as db:
                self.reply(200, read_owner(db) or "free")

        def reply(self, status, message, seen=None, changed=None):
            self.send_response(status)
            self.send_header("Content-Type", "text/plain")
            if seen is not None:
                # These two headers let the lab show what happened inside the server.
                self.send_header("X-Saw", seen)
                self.send_header("X-Rows", str(changed))
            self.end_headers()
            self.wfile.write(message.encode())

        def log_message(self, *args):
            pass

    with ThreadingHTTPServer(("127.0.0.1", 0), Booking) as server:
        print(server.server_port, flush=True)
        server.serve_forever()


@contextmanager
def service(database, rule):
    command = [sys.executable, __file__, "serve", database, rule]
    with Popen(command, stdout=PIPE, text=True) as process:
        try:
            yield int(process.stdout.readline())
        finally:
            process.terminate()
            process.wait(timeout=10)


def request(port, method, path):
    with closing(HTTPConnection("127.0.0.1", port, timeout=12)) as client:
        client.request(method, path)
        response = client.getresponse()
        body = response.read().decode()
        return response.status, body, response.getheader("X-Saw"), response.getheader("X-Rows")


def check(rule, initial_owner):
    with TemporaryDirectory() as folder:
        database = Path(folder) / "parking.sqlite"
        with closing(sqlite3.connect(database, isolation_level=None)) as db:
            db.execute("CREATE TABLE slots (id INTEGER PRIMARY KEY, owner TEXT)")
            db.execute("INSERT INTO slots VALUES (1, ?)", (initial_owner,))

        with service(database, rule) as port:
            with ThreadPoolExecutor(max_workers=2) as clients:
                first = clients.submit(request, port, "POST", "/book/A")
                second = clients.submit(request, port, "POST", "/book/B")
                a, b = first.result(), second.result()

        # A new process must answer from the same file after both clients got replies.
        with service(database, rule) as port:
            status, owner, _, _ = request(port, "GET", "/owner")

    updated = (200, "confirmed", "free", "1")
    occupied = (409, "full", "C", "skipped")
    expected = {
        "blind": ("B", updated, updated),
        "ignore": ("A", updated, (200, "confirmed", "free", "0")),
        "check": ("A", updated, (409, "full", "free", "0")),
    }[rule]
    if initial_owner == "C":
        expected = ("C", occupied, occupied)
    if status != 200 or (owner, a, b) != expected:
        raise AssertionError((rule, initial_owner, status, owner, a, b, expected))

    if initial_owner == "C":
        print("  Already booked by C. Both got 409 full and C kept the space after restart.")
        return
    print("  Driver   Saw    Rows changed   HTTP reply")
    for driver, (code, message, seen, rows) in zip("AB", [a, b]):
        mismatch = "  FALSE CONFIRMATION" if code == 200 and driver != owner else ""
        print(f"  {driver:9}{seen:7}{rows:15}{code} {message}{mismatch}")
    print(f"  The owner after restart is {owner}.")


def main():
    for rule, description in [
        ("blind", "Trust the earlier read and replace the owner."),
        ("ignore", "Keep the owner but ignore the number of rows changed."),
        ("check", "Confirm only if the conditional update changes one row."),
    ]:
        print(f"\n{description}")
        check(rule, None)
        check(rule, "C")


if __name__ == "__main__":
    if sys.argv[1:2] == ["serve"]:
        serve(*sys.argv[2:])
    else:
        main()
