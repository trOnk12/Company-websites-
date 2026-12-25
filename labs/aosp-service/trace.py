#!/usr/bin/env python3
"""Replay three synthetic AIDL HAL snapshots offline. No device or SDK required."""

import argparse


INIT_NAME = "vendor.fieldlog"
RC = f"""service {INIT_NAME} /vendor/bin/fieldlog
    disabled

on property:vendor.fieldlog.enabled=1
    start {INIT_NAME}"""

REQUESTED = "android.hardware.example.IFieldLog/default"

# Each dictionary maps a visible service name to its fake readSample method.
# Assume the registrations are permitted. These are independent snapshots.
SNAPSHOTS = [
    ("wrong-instance", "running", {"android.hardware.example.IFieldLog/backup": lambda: "OK"}),
    ("busy", "running", {"android.hardware.example.IFieldLog/default": lambda: "BUSY"}),
    ("repaired", "running", {"android.hardware.example.IFieldLog/default": lambda: "OK"}),
]

EXPECTED = {
    "wrong-instance": ("missing", "skipped"),
    "busy": ("found", "BUSY"),
    "repaired": ("found", "OK"),
}


def probe(requested, services):
    read_sample = services.get(requested)
    if read_sample is None:
        return "missing", "skipped"
    return "found", read_sample()


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    rules = parser.add_mutually_exclusive_group()
    rules.add_argument("--trust-running", action="store_true",
                       help="Predict success whenever init reports running.")
    rules.add_argument("--trust-lookup", action="store_true",
                       help="Predict success whenever lookup finds the requested name.")
    args = parser.parse_args()

    print("Synthetic AOSP snapshots (offline)")
    print(RC)
    print(f"\nrequested={REQUESTED}")
    failures = 0
    for label, state, services in SNAPSHOTS:
        lookup, result = probe(REQUESTED, services)
        print(f"\n[{label}] init.svc.{INIT_NAME}={state}")
        print(f"registered={','.join(services)}")
        print(f"lookup={lookup} readSample()={result}")

        # A shortcut changes the verdict. The probe still records what happened.
        if args.trust_running:
            success = state == "running"
        elif args.trust_lookup:
            success = lookup == "found"
        else:
            success = result == "OK"

        if (lookup, result) != EXPECTED[label]:
            raise AssertionError(f"{label} expected {EXPECTED[label]}")
        if success != (result == "OK"):
            print(f"FAIL {label} predicted={'success' if success else 'failure'}")
            failures += 1

    print(f"\nchecks={len(SNAPSHOTS)} failed={failures}")
    return 1 if failures else 0


if __name__ == "__main__":
    raise SystemExit(main())
