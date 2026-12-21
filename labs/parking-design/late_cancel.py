"""Run python3 late_cancel.py. Predict which ticket the repeated cancellation changes.

One local HTTP server dies before replying. Its replacement opens the same
SQLite file. We control the order of requests, never the result of an UPDATE.
Only the child process exits abruptly. All example files are temporary.
"""

import os
import sqlite3
import sys
from contextlib import closing, contextmanager
from http.client import HTTPConnection, RemoteDisconnected
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path
from subprocess import PIPE, Popen
from tempfile import TemporaryDirectory


def serve(path, rule, crash):
    class Tickets(BaseHTTPRequestHandler):
        def do_GET(self):
            if self.path != "/history":
                return self.send_error(404)
            with closing(sqlite3.connect(path)) as db:
                rows = db.execute("SELECT id, buyer, active FROM ticket ORDER BY id")
                self.reply(200, " ".join(f"{n}/{who}/{flag}" for n, who, flag in rows))

        def do_POST(self):
            # Ada is the fixed caller for cancellations. No authentication in this lab.
            with closing(sqlite3.connect(path, isolation_level=None)) as db:
                db.execute("BEGIN IMMEDIATE")
                if self.path == "/cancel/41":
                    condition = "event = 'Friday' AND seat = 'B12'"
                    if rule == "ticket":
                        condition = "id = 41"
                    # Only the two literal conditions above can enter this statement.
                    changed = db.execute(
                        "UPDATE ticket SET active = 0 WHERE buyer = 'Ada' AND active = 1 AND "
                        + condition
                    ).rowcount
                    if crash == "before":
                        os._exit(41)
                    db.execute("COMMIT")
                    if crash == "after":
                        os._exit(42)
                    self.reply(200, str(changed))
                elif self.path in ("/buy/Ada", "/buy/Ben"):
                    buyer = self.path.split("/")[-1]
                    inserted = db.execute(
                        """INSERT INTO ticket VALUES (42, 'Friday', 'B12', ?, 1)
                           ON CONFLICT(event, seat) WHERE active = 1 DO NOTHING""",
                        (buyer,),
                    ).rowcount
                    db.execute("COMMIT")
                    self.reply(201 if inserted else 409, "sold" if inserted else "taken")
                else:
                    self.send_error(404)

        def reply(self, status, body):
            self.send_response(status)
            self.send_header("Content-Type", "text/plain")
            self.end_headers()
            self.wfile.write(body.encode())

        def log_message(self, *args):
            pass

    with HTTPServer(("127.0.0.1", 0), Tickets) as server:
        print(server.server_port, flush=True)
        server.serve_forever()


@contextmanager
def service(path, rule, crash="never"):
    args = [sys.executable, __file__, "serve", path, rule, crash]
    with Popen(args, stdout=PIPE, text=True) as child:
        try:
            yield int(child.stdout.readline()), child
        finally:
            if child.poll() is None:
                child.terminate()
            child.wait(timeout=5)


def request(port, path):
    with closing(HTTPConnection("127.0.0.1", port, timeout=5)) as client:
        client.request("GET" if path == "/history" else "POST", path)
        response = client.getresponse()
        return response.status, response.read().decode()


def expect(actual, expected):
    if actual != expected:
        raise AssertionError(f"expected {expected!r}, got {actual!r}")


def run(path, rule, crash, buyer):
    with closing(sqlite3.connect(path)) as db:
        db.executescript("""
            CREATE TABLE ticket (
                id INTEGER PRIMARY KEY, event TEXT NOT NULL, seat TEXT NOT NULL,
                buyer TEXT NOT NULL, active INTEGER NOT NULL CHECK(active IN (0, 1))
            );
            CREATE UNIQUE INDEX one_active_seat ON ticket(event, seat) WHERE active = 1;
            INSERT INTO ticket VALUES (41, 'Friday', 'B12', 'Ada', 1);
            INSERT INTO ticket VALUES (43, 'Saturday', 'B12', 'Ada', 1);
        """)

    with service(path, rule, crash) as (port, child):
        try:
            request(port, "/cancel/41")
        except RemoteDisconnected:
            expect(child.wait(timeout=5), 41 if crash == "before" else 42)
        else:
            raise AssertionError("The first cancellation unexpectedly got a reply")

    committed = crash == "after"
    with service(path, rule) as (port, _):
        # The second purchase is attempted even when the first cancellation rolled back.
        expect(request(port, "/history"), (200, f"41/Ada/{int(not committed)} 43/Ada/1"))
        sale = request(port, "/buy/" + buyer)
        expect(sale, (201, "sold") if committed else (409, "taken"))
        retry = request(port, "/cancel/41")
        wrong_target = committed and rule == "seat" and buyer == "Ada"
        expect(retry, (200, "1" if not committed or wrong_target else "0"))

    with service(path, rule) as (port, _):
        history = request(port, "/history")
        replacement = f"42/{buyer}/{int(not wrong_target)} " if committed else ""
        expect(history, (200, "41/Ada/0 " + replacement + "43/Ada/1"))
        print(f"{crash:7} {rule:7} {buyer:5} {sale[0]}    {retry[1]}      {history[1]}")


def main():
    print("Crash   Rule    Buyer Sale   Retry  Final history (ticket/buyer/active)")
    with TemporaryDirectory() as folder:
        for crash, buyer in [("after", "Ada"), ("after", "Ben"), ("before", "Ada")]:
            for rule in ("seat", "ticket"):
                run(Path(folder) / f"{crash}-{buyer}-{rule}.db", rule, crash, buyer)


if __name__ == "__main__":
    if sys.argv[1:2] == ["serve"]:
        serve(*sys.argv[2:])
    else:
        main()
