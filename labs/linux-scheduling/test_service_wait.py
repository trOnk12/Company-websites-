"""Deterministic checks of the comparison logic. No scheduling measurements."""

from contextlib import redirect_stdout
from io import StringIO
import unittest

from service_wait import MS, measure_pairs


class PlacementTest(unittest.TestCase):
    def exercise(self, reverse):
        calls = []

        def measure(number, other):
            calls.append((number, other))
            # The worker is always on CPU 7. Round one misses the wait
            # threshold by 1 ms. Round two lands on it, round three clears it.
            wait = [29, 30, 40][(number - 1) // 2] if other == 7 else 0
            used = 100 if other == 7 else 130
            return (used + wait) * MS, used * MS, wait * MS

        output = StringIO()
        with redirect_stdout(output):
            missed = measure_pairs(3, 7, 11, reverse, measure)
        order = [11, 7] if reverse else [7, 11]
        self.assertEqual(calls, list(enumerate(order * 3, 1)))
        self.assertEqual(missed, [1])
        return output.getvalue()

    def test_subtraction_and_small_wait_survive_both_orders(self):
        normal = self.exercise(False)
        self.assertEqual(self.exercise(True), normal)
        self.assertIn("wall=+1.0 thread_cpu=+30.0 ready_wait=-29.0", normal)
        self.assertIn("wall=+0.0 thread_cpu=+30.0 ready_wait=-30.0", normal)
        self.assertIn("wall=-10.0 thread_cpu=+30.0 ready_wait=-40.0", normal)


if __name__ == "__main__":
    unittest.main()
