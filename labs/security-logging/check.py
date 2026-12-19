#!/usr/bin/env python3
"""Verify the exact diagnostic output for two synthetic receipt requests."""

import json
import unittest
from uuid import UUID


def receipt_failure_line(request_id: UUID, status: int) -> str:
    event_names = {401: "authentication_required", 503: "receipt_service_unavailable"}
    return json.dumps({
        "event": event_names[status],
        "request_id": str(request_id),
        "status": status,
    })


def diagnostic_line(context: dict, status: int) -> str:
    # The service created this UUID. Values supplied by the caller stay in request handling.
    return receipt_failure_line(context["service_request_id"], status)


class ReceiptLogTest(unittest.TestCase):
    def test_uses_the_service_id(self):
        another_id = UUID("00000000-0000-4000-8000-000000000043")
        line = diagnostic_line({"service_request_id": another_id}, 401)
        self.assertEqual(json.loads(line)["request_id"], str(another_id))

    def test_exact_fields_for_both_failure_paths(self):
        context = {
            "service_request_id": UUID("00000000-0000-4000-8000-000000000042"),
            "authorization": "Bearer FIXTURE_TOKEN",
            "request_path": "/receipts?email=fixture@example.invalid",
            "caller_request_id": "FIXTURE_CALLER_ID",
            "exception_message": "Receipt failed for fixture@example.invalid",
        }
        cases = {
            401: "authentication_required",
            503: "receipt_service_unavailable",
        }
        for status, event in cases.items():
            with self.subTest(status=status):
                line = diagnostic_line(context, status)
                self.assertEqual(json.loads(line), {
                    "event": event,
                    "request_id": "00000000-0000-4000-8000-000000000042",
                    "status": status,
                })


if __name__ == "__main__":
    unittest.main()
