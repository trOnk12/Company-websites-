"""Resume a bookmark download across a server restart and one missing reply.

Python 3.10+, SQLite 3.25+, standard library only. Each server runs locally
with a fixed test identity. There is no login. Requests are sequential and
the test deliberately closes one connection before any HTTP response bytes.
Try --mutate advance to make the server remember a position too early.
"""

import argparse
import json
import multiprocessing as mp
import platform
import re
import sqlite3
from contextlib import closing, contextmanager
from http.client import HTTPConnection, RemoteDisconnected
from http.server import BaseHTTPRequestHandler, HTTPServer
from pathlib import Path
from tempfile import TemporaryDirectory

HOST = "127.0.0.1"
ORIGINAL = [
    [9, "10:00", "Oak"],
    [8, "10:00", "Pine"],
    [7, "10:00", "Elm"],
    [6, "09:00", "Ash"],
    [5, "08:00", "Fir"],
]


def check(label, actual, expected):
    if actual != expected:
        raise SystemExit(f"FAIL {label}\n  expected {expected}\n  got      {actual}")


def freeze(path):
    with closing(sqlite3.connect(path)) as db:
        db.execute("BEGIN")
        db.execute("CREATE TABLE feed (id INTEGER PRIMARY KEY, owner_id INTEGER, created_at TEXT, title TEXT)")
        db.executemany("INSERT INTO feed VALUES (?, 99, ?, ?)", ORIGINAL)
        db.execute("INSERT INTO feed VALUES (4, 1, '09:30', 'Other owner')")
        db.execute("CREATE TABLE exports (id INTEGER PRIMARY KEY, owner_id INTEGER, sent INTEGER)")
        db.execute("INSERT INTO exports VALUES (42, 99, 0)")
        db.execute("""CREATE TABLE saved_rows AS
            SELECT 42 AS export_id,
                   ROW_NUMBER() OVER (ORDER BY created_at DESC, id DESC) AS position,
                   id, created_at, title
            FROM feed WHERE owner_id = 99
        """)
        db.commit()
        # A first page accidentally read from the live feed will now fail.
        check("change 9", db.execute("UPDATE feed SET title = 'Live Oak' WHERE id = 9").rowcount, 1)
        db.commit()


def page(db, owner, export_id, after, advance):
    export = db.execute("SELECT sent FROM exports WHERE id = ? AND owner_id = ?",
                        (export_id, owner)).fetchone()
    if export is None:
        return None
    if advance:
        after = max(after, export[0])
    # Look one row ahead to see if another page exists. Return at most two.
    found = db.execute("""
        SELECT position, id, created_at, title FROM saved_rows
        WHERE export_id = ? AND position > ?
        ORDER BY position LIMIT 3
    """, (export_id, after)).fetchall()
    rows = found[:2]
    if advance and rows:
        # Deliberately wrong. Preparing rows does not prove the client got them.
        db.execute("UPDATE exports SET sent = ? WHERE id = ?", (rows[-1][0], export_id))
        db.commit()
    return {"rows": [list(row[1:]) for row in rows],
            "next": rows[-1][0] if len(found) > 2 else None}


def serve(path, owner, advance, drop_once, channel):
    class Download(BaseHTTPRequestHandler):
        def do_GET(self):
            nonlocal drop_once
            match = re.fullmatch(r"/exports/([0-9]{1,9})\?after=([0-9]{1,9})", self.path)
            body = None
            if match:
                export_id, after = map(int, match.groups())
                with closing(sqlite3.connect(path)) as db:
                    body = page(db, owner, export_id, after, advance)
            if body is None:
                self.send_response(404)
                self.end_headers()
                return
            if drop_once:
                drop_once = False
                channel.send(body)  # Test observer only. Send nothing over HTTP.
                self.close_connection = True
                return
            self.send_response(200)
            self.send_header("Content-Type", "application/json")
            self.end_headers()
            self.wfile.write(json.dumps(body).encode())

        def log_message(self, *args):
            pass

    with HTTPServer((HOST, 0), Download) as server:
        channel.send(server.server_port)
        # Only the replacement handles three requests (lost reply, retry, last page).
        for _ in range(3 if drop_once else 1):
            server.handle_request()


def observe(channel):
    if not channel.poll(10):
        raise SystemExit("Server did not report back in time")
    return channel.recv()


@contextmanager
def service(path, owner, advance=False, drop_once=False):
    ctx = mp.get_context("spawn")
    observer, sender = ctx.Pipe(duplex=False)
    child = ctx.Process(target=serve, args=(path, owner, advance, drop_once, sender))
    child.start()
    sender.close()
    try:
        yield observe(observer), observer
        child.join(10)
        check("server exit", child.exitcode, 0)
    finally:
        observer.close()
        if child.is_alive():
            child.kill()
            child.join()
        child.close()


def get(port, after):
    route = f"/exports/42?after={after}"
    with closing(HTTPConnection(HOST, port, timeout=5)) as client:
        client.request("GET", route)
        response = client.getresponse()
        data = response.read()
        print(f"GET {route} -> {response.status} {data.decode()}".rstrip())
        return response.status, json.loads(data) if response.status == 200 else data


def run(path, advance):
    freeze(path)
    print("Owner 99, first server. Live title of 9 is 'Live Oak'.")
    with service(path, 99, advance) as (port, _):
        status, first = get(port, 0)
        check("page 1", (status, first), (200, {"rows": ORIGINAL[:2], "next": 2}))

    print("First server stopped. Change 7 to 11:00 and 'New Elm', delete 6.")
    with closing(sqlite3.connect(path)) as db:
        changed = db.execute("UPDATE feed SET created_at = '11:00', title = 'New Elm' WHERE id = 7")
        removed = db.execute("DELETE FROM feed WHERE id = 6")
        check("live edits", (changed.rowcount, removed.rowcount), (1, 1))
        db.commit()
    with closing(sqlite3.connect(path)) as db:
        live = db.execute("""SELECT id, created_at, title FROM feed
                             WHERE owner_id = 99 ORDER BY created_at DESC, id DESC""").fetchall()
        check("committed feed", live, [(7, "11:00", "New Elm"), (9, "10:00", "Live Oak"),
                                       (8, "10:00", "Pine"), (5, "08:00", "Fir")])
        print("Live rows", json.dumps(live))

    print("Owner 99, replacement server.")
    with service(path, 99, advance, drop_once=True) as (port, observer):
        after = first["next"]
        try:
            get(port, after)
        except RemoteDisconnected:
            prepared = observe(observer)
            print(f"GET /exports/42?after={after} -> no reply. Server prepared {json.dumps(prepared)}")
            check("prepared page 2", prepared, {"rows": ORIGINAL[2:4], "next": 4})
        else:
            raise SystemExit("Expected the connection to close without a reply")
        status, second = get(port, after)
        check("retry of page 2", (status, second), (200, prepared))
        status, third = get(port, second["next"])
        check("page 3", (status, third), (200, {"rows": ORIGINAL[4:], "next": None}))
        check("complete export", first["rows"] + second["rows"] + third["rows"], ORIGINAL)

    print("Owner 1, same request for page 2.")
    with service(path, 1) as (port, _):
        check("other owner", get(port, after), (404, b""))
    print("PASS five original bookmarks, repeatable page 2 and no data for owner 1")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mutate", choices=["advance"])
    args = parser.parse_args()
    print(f"Python {platform.python_version()}, SQLite {sqlite3.sqlite_version}, HTTP on {HOST}")
    with TemporaryDirectory() as folder:
        run(Path(folder) / "download.db", args.mutate == "advance")
