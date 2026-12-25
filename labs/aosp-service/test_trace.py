"""Run with python3 labs/aosp-service/test_trace.py from the repository root."""

import runpy
import subprocess
import sys
import unittest
from pathlib import Path
from unittest.mock import Mock


SCRIPT = Path(__file__).with_name("trace.py")
DEFAULT = "android.hardware.example.IFieldLog/default"
BACKUP = "android.hardware.example.IFieldLog/backup"


class ServiceTraceTests(unittest.TestCase):
    def test_only_the_requested_instance_receives_the_call(self):
        probe = runpy.run_path(str(SCRIPT))["probe"]
        backup = Mock(return_value="OK")
        default = Mock(return_value="BUSY")
        services = {BACKUP: backup, DEFAULT: default}
        self.assertEqual(probe("vendor.fieldlog", services), ("missing", "skipped"))
        self.assertEqual(probe(DEFAULT, services), ("found", "BUSY"))
        default.assert_called_once_with()
        backup.assert_not_called()
        self.assertEqual(probe(BACKUP, services), ("found", "OK"))
        backup.assert_called_once_with()

    def check_run(self, args, failures):
        run = subprocess.run([sys.executable, str(SCRIPT), *args],
                             stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True)
        self.assertEqual(run.stderr, "")
        self.assertEqual(run.returncode, 1 if failures else 0)
        expected = [
            "Synthetic AOSP snapshots (offline)",
            "service vendor.fieldlog /vendor/bin/fieldlog",
            "    disabled", "",
            "on property:vendor.fieldlog.enabled=1",
            "    start vendor.fieldlog", "",
            f"requested={DEFAULT}",
        ]
        for label, name, lookup, sample in [
            ("wrong-instance", BACKUP, "missing", "skipped"),
            ("busy", DEFAULT, "found", "BUSY"),
            ("repaired", DEFAULT, "found", "OK"),
        ]:
            expected.extend([
                "", f"[{label}] init.svc.vendor.fieldlog=running",
                f"registered={name}", f"lookup={lookup} readSample()={sample}",
            ])
            if label in failures:
                expected.append(f"FAIL {label} predicted=success")
        expected.extend(["", f"checks=3 failed={len(failures)}", ""])
        self.assertEqual(run.stdout, "\n".join(expected))

    def test_operation(self):
        self.check_run([], [])

    def test_trust_running(self):
        self.check_run(["--trust-running"], ["wrong-instance", "busy"])

    def test_trust_lookup(self):
        self.check_run(["--trust-lookup"], ["busy"])


if __name__ == "__main__":
    unittest.main()
