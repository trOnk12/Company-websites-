#!/usr/bin/env python3
"""Which attempt wrote the receipt? Run beside test_worker.py and verify.py on Linux."""

import argparse
from pathlib import Path
import tempfile

import test_worker


# The shell receives one string. Only the reader interprets it as job/attempt.
# Each row gives the requested token, stop timeout and expected file contents.
STOPS = [
    ("41/1", 8, "41/1"),
    ("41/2", 1, "41/1"),
    ("42/1", 1, "41/1"),
    ("42/2", 8, "42/2"),
]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    faults = parser.add_mutually_exclusive_group()
    faults.add_argument("--job-only", action="store_true",
                        help="ignore the attempt and expect the check to fail on run 2")
    faults.add_argument("--reuse", action="store_true",
                        help="reuse the first token and expect the pair check to fail on run 2")
    args = parser.parse_args()
    script = test_worker.prepare_worker()
    rule = "job-only" if args.job_only else "pair"
    print(f"Local /bin/sh. Checking each receipt with the {rule} rule.")
    accepted = {"job-only": [], "attempt-only": [], "pair": []}
    with tempfile.TemporaryDirectory() as tmp:
        folder = Path(tmp)
        for run, (token, seconds, expected_receipt) in enumerate(STOPS, 1):
            if args.reuse and run == 2:
                token = STOPS[0][0]
                print(f"Run 2 reuses run 1's token {token}.")
            # stop_worker starts a separate reader after the worker exits.
            receipt = test_worker.stop_worker(folder, script, token, seconds)
            test_worker.check_receipt(receipt, expected_receipt)
            job, attempt = token.split("/")
            saved_job, saved_attempt = receipt.split("/")
            matches = {
                "job-only": saved_job == job,
                "attempt-only": saved_attempt == attempt,
                "pair": receipt == token,
            }
            passing = [name for name, match in matches.items() if match]
            for name in passing:
                accepted[name].append(run)
            print(f"  run {run} accepted by " + ", ".join(passing))
            # The worker reached 'recorded' only on the two long stops.
            if matches[rule] != (run in (1, 4)):
                action = "accepted" if matches[rule] else "rejected"
                raise SystemExit(f"FAIL run {run}. {rule} {action} receipt {receipt} for {token}.")

    expected = {"job-only": [1, 2, 4], "attempt-only": [1, 3, 4], "pair": [1, 4]}
    for name, expected_runs in expected.items():
        test_worker.require(accepted[name] == expected_runs, f"Unexpected {name} results {accepted[name]}")
        print(f"{name} accepted runs {accepted[name]}")
    print("PASS. Only the pair rejected both stale receipts.")


if __name__ == "__main__":
    main()
