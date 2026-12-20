"""Regression guard: compareVersions prerelease semantics (v8.5.0).

The old digit-run compare counted suffix numbers as version
parts, so "1.0.0-beta15" and "3.1.2+208" compared NEWER than
the plain release and hasUpdate nagged a fake update. This
mirrors the Kotlin semantics in Catalog.kt compareVersions
and pins the table; it also asserts the Kotlin source still
carries the prerelease/build-metadata handling.
"""
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
RANKS = {"nightly": 0, "dev": 0, "snapshot": 0, "alpha": 1,
         "beta": 2, "preview": 2, "pre": 2, "rc": 3}


def digit_runs(s):
    out = []
    for m in re.finditer(r"\d+", s):
        v = int(m.group())
        if v <= 2147483647:
            out.append(v)
    return out


def parse(v):
    s = v.strip()
    if s.startswith("v"):
        s = s[1:]
    if s.startswith("V"):
        s = s[1:]
    s = s.split("+", 1)[0]
    if "-" not in s:
        return digit_runs(s), -1, []
    core, suffix = s.split("-", 1)
    rank = -1
    for tok in re.findall(r"[a-z]+", suffix.lower()):
        if tok in RANKS:
            rank = RANKS[tok]
            break
    return digit_runs(core), rank, digit_runs(suffix)


def cmp_parts(pa, pb):
    for i in range(max(len(pa), len(pb))):
        x = pa[i] if i < len(pa) else 0
        y = pb[i] if i < len(pb) else 0
        if x != y:
            return 1 if x > y else -1
    return 0


def compare(a, b):
    core_a, rank_a, suf_a = parse(a)
    core_b, rank_b, suf_b = parse(b)
    core = cmp_parts(core_a, core_b)
    if core:
        return core
    if rank_a >= 0 or rank_b >= 0:
        if rank_a < 0:
            return 1
        if rank_b < 0:
            return -1
        if rank_a != rank_b:
            return 1 if rank_a > rank_b else -1
    return cmp_parts(suf_a, suf_b)


CASES = [
    # prerelease below same-core release (the fake-update bug)
    ("1.0.0-beta15", "1.0.0", -1),
    ("1.0.0", "1.0.0-beta15", 1),
    ("2.4.0-rc.1", "2.4.0", -1),
    ("1.0.0-alpha", "1.0.0-beta", -1),
    ("1.0.0-beta2", "1.0.0-beta15", -1),
    ("1.0.0-beta", "1.0.0-rc1", -1),
    ("17.9.9-RC-2-tor-0.4.9.18.1", "17.9.9", -1),
    ("1.0.0-nightly", "1.0.0-alpha", -1),
    # build metadata ignored
    ("3.1.2+208", "3.1.2", 0),
    ("1.0.0+21", "1.0.0+99", 0),
    # core still wins over prerelease tag
    ("1.0.1-beta", "1.0.0", 1),
    ("0.9.9", "1.0.0-beta", -1),
    # non-prerelease suffixes keep old number compare
    ("2026-09-17", "2026-09-10", 1),
    ("8-fdroid-160.8", "8-fdroid-159.0", 1),
    ("1.0.61-oss", "1.0.61", 0),
    ("1.0.0-arch64", "1.0.0", 1),  # arch is not rc; 64 counts
    # plain versions unchanged
    ("1.7.6", "1.7.6", 0),
    ("v3.8.6", "3.8.5", 1),
    ("2.2.0.2", "2.2.0", 1),
    ("latest", "1.0.0", -1),
    ("", "1.0.0", -1),
]


def main():
    bad = [(a, b, want, compare(a, b)) for a, b, want in CASES
           if compare(a, b) != want]
    if bad:
        print("version compare cases failed:", bad)
        return 1
    src = (ROOT / "app/src/main/java/com/tuxunopen/android"
           "/data/Catalog.kt").read_text()
    for marker in ("prereleaseRank", "substringBeforeDirect('+')",
                   '"nightly", "dev", "snapshot" -> 0'):
        if marker not in src:
            print("Catalog.kt missing compareVersions marker:", marker)
            return 1
    print(f"version-compare guard OK: {len(CASES)} cases")
    return 0


if __name__ == "__main__":
    sys.exit(main())
