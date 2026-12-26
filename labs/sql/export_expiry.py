"""Exercise a short HTTP response, file expiry and a late page on loopback.

Python 3.10+ and SQLite. A test clock controls expiry. The test pauses
application of a complete reply after reading it from the network. The
staging area models the phone in memory, with no login and no device code.
"""
import argparse
import json
import re
import sqlite3
from contextlib import closing
from http.client import HTTPConnection, IncompleteRead
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path
from tempfile import TemporaryDirectory
from threading import Thread

OLD = [9, 8, 7, 6, 5]
NEW = [10, 9, 7, 5, 4]


def check(label, actual, expected):
    if actual != expected:
        raise SystemExit(f"FAIL {label}: expected {expected}, got {actual}")


def seed(path):
    with closing(sqlite3.connect(path)) as db, db:
        db.execute("CREATE TABLE files (id INTEGER PRIMARY KEY, expires INTEGER NOT NULL)")
        db.execute("""CREATE TABLE rows (file INT, pos INT, bookmark INT,
                   PRIMARY KEY(file,pos))""")
        db.executemany("INSERT INTO files VALUES (?,?)", [(42, 100), (43, 200)])
        for file, ids in ((42, OLD), (43, NEW)):
            db.executemany("INSERT INTO rows VALUES (?,?,?)",
                           [(file, pos, item) for pos, item in enumerate(ids, 1)])


def handler(path, now):
    class Download(BaseHTTPRequestHandler):
        protocol_version = "HTTP/1.1"

        def do_GET(self):
            match = re.fullmatch(r"/exports/([0-9]+)\?after=([0-9]+)", self.path)
            if not match:
                self.reply(404, {"error": "unknown_file"})
                return
            file, after = map(int, match.groups())
            with closing(sqlite3.connect(path)) as db:
                db.execute("BEGIN")
                metadata = db.execute("SELECT expires FROM files WHERE id=?", (file,)).fetchone()
                if not metadata:
                    self.reply(404, {"error": "unknown_file"})
                    return
                if now[0] >= metadata[0]:
                    self.reply(410, {"error": "expired"})
                    return
                rows = db.execute("""SELECT pos, bookmark FROM rows
                                     WHERE file=? AND pos>? ORDER BY pos LIMIT 3""",
                                  (file, after)).fetchall()
            two = rows[:2]
            self.reply(200, {
                "file": file, "ids": [item for _, item in two],
                "next": two[-1][0] if len(rows) > 2 else None,
            }, cut=self.headers.get("X-Test-Short-Reply") == "1")

        def reply(self, status, body, cut=False):
            full = json.dumps(body).encode()
            self.send_response(status)
            self.send_header("Content-Type", "application/json")
            self.send_header("Cache-Control", "no-store")
            self.send_header("Content-Length", str(len(full)))
            if cut:
                self.send_header("Connection", "close")
                self.close_connection = True
            self.end_headers()
            self.wfile.write(full[:len(full) // 2] if cut else full)

        def log_message(self, *_):
            pass

    return Download


def fetch(port, file, after, cut=False):
    with closing(HTTPConnection("127.0.0.1", port, timeout=5)) as http:
        http.request("GET", f"/exports/{file}?after={after}",
                     headers={"X-Test-Short-Reply": str(int(cut))})
        reply = http.getresponse()
        return reply.status, json.loads(reply.read())


def page(port, file, after, cut=False):
    status, body = fetch(port, file, after, cut)
    check(f"HTTP status for {file} after {after}", status, 200)
    return body


class Staging:
    def __init__(self, file):
        self.file = file
        self.ids = []
        self.after = 0

    def apply(self, reply, guard=True):
        if guard and reply["file"] != self.file:
            return False
        self.ids.extend(reply["ids"])
        self.after = reply["next"]
        return True

    def receive(self, port, cut=False):
        reply = page(port, self.file, self.after, cut)
        self.apply(reply)

    def finish(self, port):
        while self.after is not None:
            self.receive(port)


def exercise(port, now, mutation):
    stage = Staging(42)
    stage.receive(port)
    check("first page", (stage.ids, stage.after), ([9, 8], 2))
    print("42 after 0 -> 200, [9, 8], next 2")
    try:
        stage.receive(port, cut=True)
    except IncompleteRead:
        print("42 after 2 -> 200 headers, short body. Still [9, 8], next 2.")
    else:
        raise SystemExit("FAIL expected a short response body")
    check("short response leaves saved position", (stage.ids, stage.after), ([9, 8], 2))

    queued = page(port, 42, 2)
    check("held old page", queued, {"file": 42, "ids": [7, 6], "next": 4})
    print("42 after 2 at t=99 -> 200, [7, 6]. Hold complete reply before applying it.")
    now[0] = 100
    check("at expiry", fetch(port, 42, 2), (410, {"error": "expired"}))
    check("unknown file", fetch(port, 66, 2), (404, {"error": "unknown_file"}))
    print("42 after 2 at t=100 -> 410, no rows. Unknown file 66 -> 404.")

    old = stage
    stage = Staging(43)
    if mutation == "reuse-position":
        stage.ids = old.ids.copy()
        stage.after = old.after
    else:
        stage.receive(port)
        check("replacement first page", (stage.ids, stage.after), ([10, 9], 2))
        print("43 after 0 -> 200, [10, 9], next 2")
        accepted = stage.apply(queued, guard=mutation != "accept-late")
        print("Queued page for 42 applied to 43:", accepted)

    stage.finish(port)
    print(f"43 completed with {len(stage.ids)} entries, {len(set(stage.ids))} unique: {stage.ids}")
    check("exact file 43 order and contents", stage.ids, NEW)
    check("old stage was left alone", (old.ids, old.after), ([9, 8], 2))
    print("PASS complete file 43. The old partial state is unchanged.")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mutate", choices=["reuse-position", "accept-late"])
    args = parser.parse_args()
    print(f"SQLite {sqlite3.sqlite_version}. Loopback HTTP with a test clock.")
    with TemporaryDirectory() as directory:
        path = Path(directory) / "exports.db"
        seed(path)
        now = [99]
        with HTTPServer(("127.0.0.1", 0), handler(path, now)) as server:
            thread = Thread(target=server.serve_forever)
            thread.start()
            try:
                exercise(server.server_port, now, args.mutate)
            finally:
                server.shutdown()
                thread.join()


if __name__ == "__main__":
    main()
