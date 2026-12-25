#!/usr/bin/env python3
"""Trace an address-in-use error to descriptors for one local TCP listener."""

import argparse
import errno
import os
import select
import socket
import subprocess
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

    verify_replacement(address)


def verify_replacement(address: tuple[str, int]) -> None:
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


HELPER = """
import os
import sys

original, dest = map(int, sys.argv[1:])
if original != dest:
    # Move the inherited listener before telling the parent to inspect us.
    os.dup2(original, dest)
    os.close(original)
print('ready', flush=True)
sys.stdin.buffer.read(1)
"""


def run_helper(pass_listener: bool, move: bool = False) -> None:
    """Keep the helper alive while starting a replacement for the parent listener."""
    with socket.socket() as listener:
        listener.bind((LOOPBACK, 0))
        listener.listen()
        address = listener.getsockname()
        descriptor = listener.fileno()
        inode = os.fstat(descriptor).st_ino
        target = f"socket:[{inode}]"
        parent_link = PROC / "fd" / str(descriptor)
        destination = (8 if descriptor != 8 else 9) if move else descriptor
        helper = subprocess.Popen(
            [sys.executable, "-c", HELPER, str(descriptor), str(destination)],
            stdin=subprocess.PIPE, stdout=subprocess.PIPE,
            pass_fds=(descriptor,) if pass_listener else (),
        )
        try:
            ready, _, _ = select.select([helper.stdout], [], [], 3)
            assert ready and helper.stdout.readline() == b"ready\n", "helper did not start"
            child_proc = Path("/proc") / str(helper.pid)
            child_holders = [
                fd.name for fd in (child_proc / "fd").iterdir()
                if os.readlink(fd) == target
            ]
            namespace = os.readlink(PROC / "ns/net")
            assert os.readlink(child_proc / "ns/net") == namespace
            assert os.readlink(parent_link) == target
            assert child_holders == ([str(destination)] if pass_listener else [])
            print(f"{address[0]}:{address[1]} in {namespace}: parent PID {os.getpid()} fd {descriptor} -> {target}")
            print(f"  helper PID {helper.pid}: matching descriptors {child_holders}")

            listener.close()
            assert not parent_link.is_symlink()
            assert helper.poll() is None
            if pass_listener:
                child_link = child_proc / "fd" / str(destination)
                assert os.readlink(child_link) == target
                assert listener_present(address, inode)
                print("After the parent closes: the helper still holds the old LISTEN socket")
                expect_conflict(address)
                helper.stdin.close()
                assert helper.wait(timeout=3) == 0
                print("Helper exited and closed the last descriptor")
            else:
                print("After the parent closes: the helper is still running without the listener")

            assert not listener_present(address, inode)
            verify_replacement(address)
            if not pass_listener:
                assert helper.poll() is None, "the repair should not require stopping the helper"
        finally:
            if helper.poll() is None:
                helper.terminate()
                try:
                    helper.wait(timeout=3)
                except subprocess.TimeoutExpired:
                    helper.kill()
                    helper.wait()
            helper.stdin.close()
            helper.stdout.close()


if __name__ == "__main__":
    if not (PROC / "net/tcp").is_file() or not (PROC / "fd").is_dir():
        raise SystemExit("This experiment needs Linux procfs with TCP information at /proc.")
    parser = argparse.ArgumentParser(description=__doc__)
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument("--duplicate-first", action="store_true", help="close the duplicate before the original")
    modes.add_argument("--with-helper", action="store_true", help="pass the listener to a separate process")
    modes.add_argument("--without-passing", action="store_true", help="start the helper without the listener")
    modes.add_argument("--move-in-helper", action="store_true", help="move the inherited listener to another descriptor")
    args = parser.parse_args()
    if args.with_helper or args.without_passing or args.move_in_helper:
        run_helper(pass_listener=not args.without_passing, move=args.move_in_helper)
    else:
        run(args.duplicate_first)
