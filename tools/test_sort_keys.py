"""Regression guard: sort selectors must not mix Int and Long keys.

Crash 2026-12-19 (v2.8.1 device log): ClassCastException Integer<->Long
inside TimSort. CatalogApp.stars is Long?; selectors written as
`it.stars ?: 0` yield Long for starred apps and Int for null-star apps,
so the comparator compares mixed numeric types and crashes.
All such fallbacks must be Long literals (0L / -1L).
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
BAD = re.compile(r"\b(stars|forks)\s*\?:\s*-?\d+(?![\dL])")

def main():
    bad = []
    for kt in (ROOT / "app/src/main/java").rglob("*.kt"):
        for i, line in enumerate(kt.read_text().splitlines(), 1):
            if BAD.search(line):
                bad.append(f"{kt.relative_to(ROOT)}:{i}: {line.strip()}")
    if bad:
        print("Mixed Int/Long sort keys found:")
        print("\n".join(bad))
        return 1
    print("sort-key guard OK: no Int fallback on Long fields")
    return 0

if __name__ == "__main__":
    sys.exit(main())
