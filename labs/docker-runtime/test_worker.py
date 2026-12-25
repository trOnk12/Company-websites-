#!/usr/bin/env python3
"""Exercise verify.py's worker on Linux with /bin/sh and a temporary directory, without Docker."""

import os
from pathlib import Path
import runpy
import signal
import subprocess
import sys
import tempfile


ENV = {"PATH": "/usr/bin:/bin"}
READER = "if test -f receipt; then cat receipt; else echo MISSING; fi"
fixture = runpy.run_path(str(Path(__file__).with_name("verify.py")))
WORKER, ready, require = fixture["WORKER"], fixture["ready"], fixture["require"]


def interrupted(signum, frame):
    # Unwind the active worker and temporary directory on a normal termination request.
    raise SystemExit(128 + signum)


def read_receipt(folder):
    return subprocess.check_output(
        ["/bin/sh", "-c", READER], cwd=folder, env=ENV, text=True, timeout=5
    ).strip()


def stop_worker(folder, script, job, seconds):
    log = folder / "worker.log"
    with log.open("w") as out:
        worker = subprocess.Popen(
            ["/bin/sh", "-c", script, "worker", job], cwd=folder, env=ENV,
            stdout=out, stderr=subprocess.STDOUT, start_new_session=True,
        )
        try:
            ready(lambda: log.read_text().strip(), "ready")
            worker.send_signal(signal.SIGTERM)
            try:
                worker.wait(timeout=seconds)
            except subprocess.TimeoutExpired:
                pass
        finally:
            # Only this new session's shell and its sleep process share this group.
            if worker.poll() is None:
                os.killpg(worker.pid, signal.SIGKILL)
                worker.wait(timeout=5)

    expected_exit = -signal.SIGKILL if seconds == 1 else 0
    expected = ["ready", "draining"] if seconds == 1 else ["ready", "draining", "recorded"]
    lines = log.read_text().splitlines()
    require(worker.returncode == expected_exit, f"{job}: exit {worker.returncode}, expected {expected_exit}")
    require(lines == expected, f"{job}: unexpected log {lines}")
    require(not (folder / "receipt.tmp").exists(), f"{job}: unfinished receipt")
    receipt = read_receipt(folder)
    print(f"{job} {seconds}s  exit={worker.returncode}  last={lines[-1]}  receipt={receipt}")
    return receipt


def check_receipt(actual, expected):
    if actual != expected:
        raise AssertionError(f"expected {expected}, found {actual}")


def reject_fault(label, broken, seconds, expected, wrong):
    # Start each fault with the file left by run 2.
    with tempfile.TemporaryDirectory() as tmp:
        folder = Path(tmp)
        (folder / "receipt").write_text("job-41\n")
        actual = stop_worker(folder, broken, "job-42", seconds)
        require(actual == wrong, f"{label}: fault produced unexpected evidence {actual}")
        try:
            check_receipt(actual, expected)
        except AssertionError as error:
            print(f"REJECTED {label}: {error}")
            return
        raise AssertionError(f"{label} escaped the receipt check")


def prepare_worker():
    if sys.platform != "linux":
        raise SystemExit("This worker check needs Linux.")
    signal.signal(signal.SIGTERM, interrupted)
    script = WORKER.replace("/data/", "./")
    require(script != WORKER and "/data" not in script, "check the worker paths before running")
    return script


def main():
    script = prepare_worker()
    print("Local /bin/sh only. Negative exit values identify the terminating signal.")
    with tempfile.TemporaryDirectory() as tmp:
        folder = Path(tmp)
        previous = "MISSING"
        for job in ("job-41", "job-42"):
            check_receipt(stop_worker(folder, script, job, 1), previous)
            check_receipt(stop_worker(folder, script, job, 8), job)
            check_receipt(read_receipt(folder), job)
            print(f"Additional reader confirmed {job}")
            previous = job

    reject_fault("clear on startup", "rm -f ./receipt\n" + script, 1, "job-41", "MISSING")
    reject_fault("always write job-41", script.replace("job=$1", "job=job-41"), 8, "job-42", "job-41")
    print("PASS: four stops, two extra readers and two rejected faults")


if __name__ == "__main__":
    main()
