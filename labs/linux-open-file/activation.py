"""Which process still listens when a worker finishes? Linux, Python 3.9+.

Run python3 activation.py. Uses only IPv4 loopback, an unused port and
systemd-socket-activate. No root privileges or installed units required.
"""

import errno
import os
import shutil
import socket
import subprocess
import sys
import time
from pathlib import Path


def check(ok, evidence):
    if not ok:
        raise AssertionError(evidence)


def identity(fd):
    return os.readlink(f"/proc/self/fd/{fd}")


def holders(pid, target):
    matches = []
    for entry in Path(f"/proc/{pid}/fd").iterdir():
        try:
            if os.readlink(entry) == target:
                matches.append(entry.name)
        except FileNotFoundError:
            pass  # The process closed this descriptor while we were looking.
    return matches


def launcher(fd, mode):
    # Hand over the already bound loopback socket. No gap for a port race.
    os.dup2(fd, 3, inheritable=True)
    if fd != 3:
        os.close(fd)
    os.set_inheritable(3, True)
    os.environ.update(LISTEN_PID=str(os.getpid()), LISTEN_FDS="1")
    args = ["systemd-socket-activate"]
    if mode == "accept":
        args.append("--accept")
    os.execvp(args[0], args + [sys.executable, os.path.abspath(__file__), "worker"])


def worker():
    # Descriptor 3 is either the listener or one connected socket.
    with socket.socket(fileno=3) as passed:
        listening = passed.getsockopt(socket.SOL_SOCKET, socket.SO_ACCEPTCONN)
        passed.settimeout(6)
        connection = passed.accept()[0] if listening else passed
        with connection:
            connection.settimeout(6)
            check(connection.recv(1) == b"?", "missing request")
            report = f"{os.getpid()} {identity(3)} {listening} {os.readlink('/proc/self/ns/net')}"
            connection.sendall(report.encode() + b"\n")
            # Let the client close first so the server can rebind cleanly.
            check(connection.recv(1) == b"", "unexpected second byte")


def exchange(address):
    with socket.create_connection(address, timeout=6) as client:
        client.sendall(b"?")
        with client.makefile("rb") as stream:
            fields = stream.readline().decode().split()
            check(len(fields) == 4, fields)
            return fields


def listener():
    sock = socket.socket()
    sock.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    sock.settimeout(6)
    return sock


def wait_for_exit(pid):
    end = time.monotonic() + 6
    while Path(f"/proc/{pid}").exists() and time.monotonic() < end:
        time.sleep(0.01)
    check(not Path(f"/proc/{pid}").exists(), "worker still present")


def run(mode):
    with listener() as original:
        original.bind(("127.0.0.1", 0))
        original.listen()
        address = original.getsockname()
        fd = original.fileno()
        target = identity(fd)
        namespace = os.readlink("/proc/self/ns/net")
        command = [sys.executable, __file__, "launch", str(fd), mode]
        proc = subprocess.Popen(command, pass_fds=(fd,))
    # The test process no longer owns the listening socket.
    try:
        pid, received, listening, net = exchange(address)
        print(f"{mode} {address} {net} launcher PID {proc.pid} listener {target}")
        print(f"  worker PID {pid} fd 3 -> {received} listening={listening}")
        check(net == namespace, net)
        if mode == "accept":
            check(int(pid) != proc.pid and listening == "0" and received != target, received)
            wait_for_exit(pid)
            fds = holders(proc.pid, target)
            check(fds and not holders("self", target), fds)
            with listener() as probe:
                try:
                    probe.bind(address)
                except OSError as error:
                    check(error.errno == errno.EADDRINUSE, error)
                else:
                    raise AssertionError("bind succeeded while launcher was listening")
            print(f"  worker gone, launcher still holds fd {fds}. Bind failed with EADDRINUSE.")
            second = exchange(address)
            check(second[0] != pid and second[2:] == ["0", namespace], second)
            wait_for_exit(second[0])
            print(f"  second request reached a new worker, PID {second[0]}.")
        else:
            check(int(pid) == proc.pid and listening == "1" and received == target, received)
            check(proc.wait(timeout=6) == 0, "worker failed")
            print("  worker exited with the listener.")
    finally:
        if proc.poll() is None:
            proc.terminate()
            proc.wait(timeout=6)

    with listener() as replacement:
        replacement.bind(address)
        replacement.listen()
        with socket.create_connection(address, timeout=6) as client:
            client.sendall(b"!")
            with replacement.accept()[0] as peer:
                peer.settimeout(6)
                check(peer.recv(1) == b"!", "replacement did not receive request")
        print("  replacement bound the same port and read !")


if __name__ == "__main__":
    if sys.argv[1:2] == ["launch"]:
        launcher(int(sys.argv[2]), sys.argv[3])
    elif sys.argv[1:2] == ["worker"]:
        worker()
    elif sys.platform != "linux" or not shutil.which("systemd-socket-activate"):
        sys.exit("Requires Linux with systemd-socket-activate on PATH.")
    else:
        run("default")
        run("accept")
