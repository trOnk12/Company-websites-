"""Replay the three offline agent-review downloads from this trusted checkout."""

from pathlib import Path
import subprocess
import sys
import tempfile
from zipfile import ZipFile

LABS = Path(__file__).resolve().parents[1] / "labs" / "agent-review"


def run(folder, *arguments, code=0, contains=()):
    result = subprocess.run(
        [sys.executable, "-B", *arguments], cwd=folder, capture_output=True,
        text=True, timeout=60,
    )
    output = result.stdout + result.stderr
    if result.returncode != code or any(s not in output for s in contains):
        raise RuntimeError(f"{folder.name} {arguments} returned {result.returncode}\n{output}")
    return result.stdout


def check_trace(folder):
    expected = (folder / "results.txt").read_text(encoding="utf-8")
    if run(folder, "run.py") != expected:
        raise RuntimeError(f"Different transcript for {folder.name}")


def check_reports(folder):
    run(folder, "-m", "unittest", "-v", contains=("Ran 8 tests", "OK"))
    rows = []
    cases = ["current", "old", "empty", "skipped", "stale", "duplicate"]
    for revision, name in [("B", case) for case in cases] + [("A", "old")]:
        args = ["check.py", revision, f"reports/{name}.json"]
        accept = (revision, name) in (("B", "current"), ("A", "old"))
        code = 0 if accept else 1
        output = run(folder, *args, code=code, contains=("ACCEPT" if accept else "REJECT",))
        rows.extend(["python3 " + " ".join(args), output.strip(), f"exit {code}", ""])
    if "\n".join(rows) != (folder / "results.txt").read_text(encoding="utf-8"):
        raise RuntimeError("The report decisions have changed")


def check_photo(folder):
    check_trace(folder)
    run(folder, "run.py", "P0", code=1, contains=("expected B, got A",))
    run(folder, "run.py", "P1", code=1, contains=("expected B, got C",))
    run(folder, "run.py", "P2", contains=("PASS  saved photo after C | B",))

    # Change only the disposable extracted copy. Preserve the delivered checks.
    starter = folder / "starter"
    source = starter / "photo.py"
    original = source.read_text(encoding="utf-8")
    run(starter, "check.py", code=1, contains=("fresh client should see B", "failures=2"))
    marker = "        self.screen = photo"
    if original.count(marker) != 1:
        raise RuntimeError("Check the change point in the starter")
    for value in ('"B"', "photo"):
        variant = original.replace(marker, f"        self.store.save({value})\n{marker}")
        source.write_text(variant, encoding="utf-8")
        run(starter, "check.py", contains=("Ran 2 tests", "OK"))
        if value == '"B"':
            run(folder, "review.py", code=1, contains=("photo='A'", "'B' != 'A'"))
        else:
            run(folder, "review.py", contains=("Ran 2 tests", "OK"))


def main():
    for name, check in [
        ("handoff-proof", check_trace),
        ("report-workshop", check_reports),
        ("photo-feature", check_photo),
    ]:
        with tempfile.TemporaryDirectory() as work:
            with ZipFile(LABS / f"{name}.zip") as archive:
                archive.extractall(work)
            check(Path(work) / name)
            print(f"{name} passed")


if __name__ == "__main__":
    main()
