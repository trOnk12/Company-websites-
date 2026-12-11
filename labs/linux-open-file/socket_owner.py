#!/usr/bin/env python3
"""Trace an address-in-use error to two descriptors for one local TCP listener."""

import argparse
import errno
import os
import socket
import sys
from pathlib import Path


PROC = Path("/proc/self")
LOOPBACK = "127.0.0.1"
LISTEN = "0A"


def listener_present(address: tuple[str, int], inode: int) -> bool:
    host, port = address
    host_hex = int.from_bytes(socket.inet_aton(host), sys.byteorder)
    endpoint = f"{host_hex:08X}:{port:04X}"
    for line in (PROC / "net/tcp").read_text().splitlines()[1:]:
        fields = line.split()
        if fields[1] == endpoint and fields[3] == LISTEN and int(fields[9]) == inode:
            return True
    return False


def expect_conflict(address: tuple[str, int]) -> None:
    with socket.socket() as contender:
        try:
            contender.bind(address)
        except OSError as error:
            if error.errno != errno.EADDRINUSE:
                raise
            print("  replacement bind: EADDRINUSE")
            return
    raise AssertionError("replacement unexpectedly bound while a listener was open")


def run(duplicate_first: bool) -> None:
    with socket.socket() as listener:
        listener.bind((LOOPBACK, 0))
        listener.listen()
        address = listener.getsockname()
        original_path = PROC / "fd" / str(listener.fileno())
        inode = os.fstat(listener.fileno()).st_ino
        target = f"socket:[{inode}]"

        with listener.dup() as retained:
            retained_path = PROC / "fd" / str(retained.fileno())
            assert os.readlink(original_path) == os.readlink(retained_path) == target
            assert listener_present(address, inode)
            print(f"before close: PID {os.getpid()} listens on {address[0]}:{address[1]}")
            print(f"  descriptors {original_path.name} and {retained_path.name} both point to {target}")
            print(f"  TCP table: LISTEN (0A), inode {inode}")
            expect_conflict(address)

            first, last = (retained, listener) if duplicate_first else (listener, retained)
            first_path, last_path = PROC / "fd" / str(first.fileno()), PROC / "fd" / str(last.fileno())
            first.close()
            assert not first_path.is_symlink()
            assert os.readlink(last_path) == target
            assert listener_present(address, inode)
            print(f"after closing descriptor {first_path.name}: descriptor {last_path.name} still points to {target}")
            print(f"  TCP table: LISTEN (0A), inode {inode}")
            expect_conflict(address)

            last.close()
            assert not last_path.is_symlink()
            assert not listener_present(address, inode)
            print("after closing the last descriptor: the old LISTEN row is gone")

    with socket.socket() as replacement:
        replacement.settimeout(2)
        replacement.bind(address)
        replacement.listen()
        new_inode = os.fstat(replacement.fileno()).st_ino
        assert listener_present(address, new_inode)
        with socket.create_connection(address, timeout=2) as client:
            client.sendall(b"x")
            accepted, _ = replacement.accept()
            with accepted:
                accepted.settimeout(2)
                assert accepted.recv(1) == b"x"
        print(f"  replacement bind and one-byte receipt: passed (socket inode {new_inode})")


if __name__ == "__main__":
    if not (PROC / "net/tcp").is_file() or not (PROC / "fd").is_dir():
        raise SystemExit("This experiment needs Linux procfs with TCP information at /proc.")
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--duplicate-first", action="store_true", help="close the duplicate before the original")
    run(parser.parse_args().duplicate_first)
