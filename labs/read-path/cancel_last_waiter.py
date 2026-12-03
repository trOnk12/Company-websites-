#!/usr/bin/env python3
"""Run two controlled orders for the last waiter leaving a shared SQLite read."""

import sqlite3
from concurrent.futures import Future, ThreadPoolExecutor
from contextlib import closing
from dataclasses import dataclass, field
from threading import Event, Lock


WAIT_SECONDS = 10
TOTAL = 125250
QUERY = """
WITH RECURSIVE numbers(n) AS (
    VALUES (1)
    UNION ALL
    SELECT n + 1 FROM numbers WHERE n < 500
)
SELECT sum(n) FROM numbers
"""


@dataclass(eq=False)
class Read:
    callers: int = 0
    stop: Event = field(default_factory=Event)
    entered: Event = field(default_factory=Event)
    resume: Event = field(default_factory=Event)
    result: Future[int] = field(init=False)

    def wait_until_running(self) -> None:
        if not self.entered.wait(WAIT_SECONDS):
            raise TimeoutError("SQLite did not reach the checkpoint")


class SharedReads:
    def __init__(self, executor: ThreadPoolExecutor):
        self.executor = executor
        self.lock = Lock()
        self.pending: dict[str, Read] = {}
        self.started = 0

    def join(self, key: str) -> Read:
        with self.lock:
            read = self.pending.get(key)
            if read is None:
                read = Read()
                self.pending[key] = read
                self.started += 1
                read.result = self.executor.submit(self.run, key, read)
            read.callers += 1
            return read

    def leave(self, key: str, read: Read) -> None:
        with self.lock:
            read.callers -= 1
            if read.callers == 0 and self.pending.get(key) is read:
                del self.pending[key]
                read.stop.set()

    def current(self, key: str) -> Read | None:
        with self.lock:
            return self.pending.get(key)

    def run(self, key: str, read: Read) -> int:
        try:
            with closing(sqlite3.connect(":memory:")) as connection:
                checkpoint_expired = False

                def check_stop() -> int:
                    nonlocal checkpoint_expired
                    if not read.entered.is_set():
                        read.entered.set()
                        checkpoint_expired = not read.resume.wait(WAIT_SECONDS)
                    return int(checkpoint_expired or read.stop.is_set())

                connection.set_progress_handler(check_stop, 100)
                try:
                    return connection.execute(QUERY).fetchone()[0]
                except sqlite3.DatabaseError as error:
                    if checkpoint_expired:
                        raise TimeoutError("The experiment did not release the checkpoint") from error
                    raise
        finally:
            with self.lock:
                if self.pending.get(key) is read:
                    del self.pending[key]


def joined_before_last_leave(reads: SharedReads) -> None:
    ada = reads.join("west")
    ada.wait_until_running()
    ben = reads.join("west")
    assert ben is ada
    reads.leave("west", ada)
    assert ben.callers == 1 and not ben.stop.is_set()

    cara = reads.join("west")
    reads.leave("west", ben)
    assert cara is ada and reads.started == 1
    assert cara.callers == 1 and not cara.stop.is_set()
    cara.resume.set()
    answer = cara.result.result(timeout=WAIT_SECONDS)
    assert answer == TOTAL and reads.current("west") is None
    reads.leave("west", cara)
    print(f"Cara joins before Ben leaves: {reads.started} query, Cara gets {answer}")


def joined_after_last_leave(reads: SharedReads) -> None:
    ada = reads.join("west")
    ada.wait_until_running()
    ben = reads.join("west")
    assert ben is ada
    reads.leave("west", ada)
    reads.leave("west", ben)
    assert ada.stop.is_set() and reads.current("west") is None
    assert not ada.result.done(), "Stop was requested while SQLite was still working"

    cara = reads.join("west")
    assert cara is not ada and reads.started == 2
    cara.wait_until_running()
    ada.resume.set()
    try:
        ada.result.result(timeout=WAIT_SECONDS)
    except sqlite3.DatabaseError as error:
        assert error.sqlite_errorcode == sqlite3.SQLITE_INTERRUPT, error
        print("Cara joins after Ben leaves: the old query ends with SQLITE_INTERRUPT")
    else:
        raise AssertionError("SQLite returned an answer after the old query was asked to stop")

    try:
        assert reads.current("west") is cara and not cara.result.done(), (
            "The old query's cleanup removed Cara's pending read"
        )
    finally:
        cara.resume.set()
    print("After the old query exits: Cara's query is still registered")
    answer = cara.result.result(timeout=WAIT_SECONDS)
    assert answer == TOTAL and reads.current("west") is None
    reads.leave("west", cara)
    print(f"Cara joins after Ben leaves: {reads.started} queries, Cara gets {answer}")


if __name__ == "__main__":
    with ThreadPoolExecutor(max_workers=2) as pool:
        joined_before_last_leave(SharedReads(pool))
        joined_after_last_leave(SharedReads(pool))
