"""Run from this directory with python3 -m unittest -v check."""
import json
from pathlib import Path
import unittest

from lookup import experiment, handoff, run


class LookupTests(unittest.TestCase):
    def test_jacket_then_shoes(self):
        first, second = run("orders", ["41", "42"], fixed=False)
        self.assertEqual([first["reads"], second["reads"]], [1, 0])
        self.assertEqual(second["result"], {"id": "41", "value": "Shipped"})
        self.assertEqual(second["sent"], {"id": "42", "value": "Shipped"})
        self.assertIsNone(second["checked"])

    def test_shoes_alone_and_in_reverse(self):
        shoes, jacket = run("orders", ["42", "41"], fixed=False)
        self.assertEqual(shoes["sent"], {"id": "42", "value": "Packing"})
        self.assertEqual(jacket["sent"], {"id": "41", "value": "Packing"})
        self.assertIsNone(jacket["checked"])

    def test_same_item_still_uses_cache(self):
        for fixed in (True, False):
            a, b = run("orders", ["42", "42"], fixed=fixed)
            self.assertEqual([a["reads"], b["reads"]], [1, 0])
            self.assertEqual(a["checked"], b["checked"])
            self.assertEqual(b["checked"]["value"], "Packing")

    def test_separate_keys_in_both_directions(self):
        for case, expected in (("orders", {"41":"Shipped","42":"Packing"}),
                               ("trips", {"ash":1,"cedar":2})):
            for pair in (list(expected), list(reversed(expected))):
                events = run(case, pair + pair, fixed=True)
                self.assertEqual([e["reads"] for e in events], [1, 1, 0, 0])
                for event in events:
                    self.assertEqual(event["checked"], event["sent"])
                    self.assertEqual(event["checked"]["id"], event["asked"])
                    self.assertEqual(event["checked"]["value"], expected[event["asked"]])

    def test_monday_after_tuesday(self):
        a,b = run("trips", ["ash", "cedar"], fixed=False)
        self.assertEqual([a["reads"], b["reads"]], [1, 0])
        self.assertEqual(b["result"], {"id":"ash","value":1})
        self.assertEqual(b["sent"], {"id":"cedar","value":1})
        self.assertIsNone(b["checked"])

    def test_published_trace_matches_run(self):
        saved = Path(__file__).with_name("observed.json")
        self.assertEqual(json.loads(saved.read_text()), json.loads(json.dumps(experiment())))

class TraceTests(unittest.TestCase):
    def test_checking_after_relabelling_is_too_late(self):
        _, wrong, retry = run("orders", ["41", "42", "42"], fixed=False)
        self.assertEqual(retry["reads"], 0)
        self.assertEqual(retry["sent"], wrong["sent"])
        self.assertIsNone(handoff("42", wrong["result"], check_id=True))
        self.assertEqual(handoff("42", wrong["sent"], check_id=True),
                         {"id": "42", "value": "Shipped"})
        fixed = run("orders", ["41", "42", "42"], fixed=True)
        self.assertEqual([turn["reads"] for turn in fixed], [1, 1, 0])
        self.assertEqual([turn["sent"]["value"] for turn in fixed],
                         ["Shipped", "Packing", "Packing"])

    def test_change_only_the_first_request(self):
        for case, traces in experiment().items():
            for direction in ("forward", "reverse"):
                different = traces[direction + "_shared"]
                repeat = traces["repeat_" + direction + "_shared"]
                fixed = traces[direction + "_separate"]
                for run_trace in [different, repeat, fixed, traces["repeat_" + direction + "_separate"]]:
                    first, second = run_trace
                    self.assertEqual(second["asked"], different[1]["asked"])
                    self.assertEqual(first["keys_before"], [])
                    self.assertEqual(second["keys_before"], [first["key"]])
                    for turn in run_trace:
                        self.assertEqual(turn["reads"], len(turn["sql"]))
                        self.assertEqual(bool(turn["sql"]), turn["key"] not in turn["keys_before"])
                        if turn["sql"]:
                            self.assertIn("id = '" + turn["asked"] + "'", turn["sql"][0])
                            self.assertIn("customer = 7", turn["sql"][0])
                            self.assertIn("FROM " + case, turn["sql"][0])
                self.assertEqual(repeat[1]["sql"], [])
                self.assertEqual(different[1]["sql"], [])
                self.assertIsNone(different[1]["checked"])
                self.assertEqual(repeat[1]["sent"], fixed[1]["sent"])
                self.assertNotEqual(different[1]["sent"], fixed[1]["sent"])
                self.assertEqual(len(fixed[1]["sql"]), 1)
