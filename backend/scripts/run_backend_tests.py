"""Run backend tests while directing new Ledger drafts only to temporary fixture state."""
import sys
import tempfile
import unittest
from pathlib import Path

BACKEND = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(BACKEND))
if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    sys.stderr.reconfigure(encoding="utf-8", errors="replace")

from app import main
from app.ledger_entries import LedgerEntries


def run():
    with tempfile.TemporaryDirectory(prefix="vyapaar-ledger-test-") as folder:
        original = main.LEDGER_ENTRIES
        try:
            main.LEDGER_ENTRIES = LedgerEntries(Path(folder) / "development-fixtures.json")
            suite = unittest.defaultTestLoader.discover(str(BACKEND / "tests"))
            result = unittest.TextTestRunner(verbosity=2).run(suite)
            return 0 if result.wasSuccessful() else 1
        finally:
            main.LEDGER_ENTRIES = original


if __name__ == "__main__":
    raise SystemExit(run())
