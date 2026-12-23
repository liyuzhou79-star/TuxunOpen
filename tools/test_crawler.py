#!/usr/bin/env python3
"""Synthetic offline tests for tools/crawl.py + tools/discover.py.

固化进仓库 (v2.0): every fixture here is invented in this file —
no network, no catalog files, no token. Run either way:

    python3 -m unittest tools.test_crawler   (from the repo root)
    python3 tools/test_crawler.py            (anywhere)

What is pinned, on purpose:
- the admission gates and the continuous-mode deadline guard
  (门槛/截止守卫不变: a change there must fail a test first);
- the no-mirror rule stamps (officialSourceOnly / mirrorAllowed);
- the shared helpers extracted to crawler_common.py (v2.1) being
  imported, never redefined, and the remaining mirrored copies
  staying byte-identical except the named intentional forks;
- the v2.1 discovery quality review fields and category
  completion (topic/keyword filing, F-Droid locale mapping);
- the v2.2 screenshot gap strengthening (expanded official trees
  shared via crawler_common, thin-screenshot top-up after hard
  gaps, F-Droid all-locale/tablet screenshot groups) and the
  category-backfill effect review fields (eligible/percents,
  no-signal vs ambiguous, before/after deltas);
- the v2.0 catalog coverage report shape and arithmetic;
- the pure record-shaping functions (quality/gaps/dedupe/stale/
  featured/changelog/text cleaning) on synthetic entries.
"""

import ast
import importlib.util
import os
import struct
import unittest
import zlib
from datetime import datetime, timezone
from pathlib import Path
from unittest import mock

TOOLS = Path(__file__).resolve().parent
NOW = datetime(2026, 12, 19, tzinfo=timezone.utc)


def load(name):
    spec = importlib.util.spec_from_file_location(
        name, TOOLS / f"{name}.py")
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


crawl = load("crawl")
discover = load("discover")
# Same module object crawl/discover imported via sys.path, so
# identity (not just equality) can be pinned below.
import importlib
common = importlib.import_module("crawler_common")


def full_entry(**overrides):
    entry = {
        "id": "full", "name": "Full App", "author": "Alice",
        "category": "工具", "origin": "curated",
        "downloadPolicy": "in-store", "license": "MIT",
        "iconUrl": "https://example.invalid/icon.png",
        "screenshots": ["https://example.invalid/1.png"] * 4,
        "permissions": ["android.permission.INTERNET"],
        "history": [{"version": "1.0", "notes": "first",
                     "publishedAt": "2026-12-01T00:00:00Z"}] * 5,
        "apk": {"name": "full.apk", "size": 1000,
                "downloadUrl": "https://example.invalid/full.apk",
                "digest": "sha256:abc"},
        "intro": "x" * 50, "version": "1.0",
        "releaseNotes": "notes",
        "publishedAt": "2026-12-01T00:00:00Z", "stars": 500,
        "source": {"type": "github", "repo": "alice/full"},
        "quality": 100, "featured": True, "stale": False,
    }
    entry.update(overrides)
    return entry


def external_entry(**overrides):
    entry = full_entry(
        id="ext", name="External App", author="alice", origin="auto",
        downloadPolicy="external", quality=55, featured=False,
        apk={"name": "", "size": None, "downloadUrl": "",
             "digest": None})
    entry.update(overrides)
    return entry


def bare_entry(**overrides):
    entry = {"id": "bare", "name": "Bare App", "origin": "auto",
             "downloadPolicy": "in-store",
             "source": {"type": "fdroid", "package": "com.bare"}}
    entry.update(overrides)
    return entry


class GateAndGuardTest(unittest.TestCase):
    """门槛 / 无镜像 / 持续爬取守卫: pinned exactly as shipped."""

    def test_discovery_gates_unchanged(self):
        self.assertEqual(discover.MIN_STARS, 10)
        self.assertEqual(discover.MAX_PUSH_AGE_DAYS, 180)
        self.assertEqual(discover.MAX_RELEASE_AGE_DAYS, 365)
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.MAX_EXTERNAL_PER_RUN, 120)
        self.assertEqual(discover.MAX_CHECK_PER_RUN, 2200)
        self.assertEqual(discover.MAX_ADD_MANUAL_CEILING, 700)
        self.assertIn("MIT", discover.ALLOWED_LICENSES)
        self.assertIn("GPL-3.0-or-later", discover.ALLOWED_LICENSES)
        self.assertNotIn("Proprietary", discover.ALLOWED_LICENSES)
        self.assertNotIn("NOASSERTION", discover.ALLOWED_LICENSES)
        for lic in ("0BSD", "AAL", "Artistic-2.0",
                    "BSL-1.0", "MIT-0", "OFL-1.1",
                    "PostgreSQL", "UPL-1.0",
                    "BSD-1-Clause"):
            self.assertIn(lic, discover.ALLOWED_LICENSES)
        # Search serves only the first 1000 results:
        # per_page=100 means pages 1-10, never 11+.
        for seed in range(200):
            self.assertTrue(
                1 <= discover.search_page(seed) <= 10)
        # Depth past the 1000-result cap comes from
        # star bands, all at/above MIN_STARS, rotating.
        bands = {discover.search_star_band(s)
                 for s in range(0, 200, 20)}
        self.assertEqual(len(bands), 4)
        for band in bands:
            self.assertTrue(band.startswith("stars:"))
        self.assertLessEqual(
            discover.SEARCH_LIMITER.capacity, 4)
        self.assertLessEqual(
            discover.SEARCH_LIMITER.refill * 60, 30)
        # v10.137.0 empty-page walk: deep empty page
        # probes page 1, empty page 1 stops, all-known
        # probes deeper, unknown stops, never past 10.
        self.assertEqual(
            discover.next_probe_page(7, 0, False, {7}), 1)
        self.assertIsNone(
            discover.next_probe_page(1, 0, False, {1}))
        self.assertEqual(
            discover.next_probe_page(7, 100, 0, {7}), 8)
        # First unknown no longer ends the query (2026-12-22:
        # checked 149 from 128 queries); walk until target.
        self.assertEqual(
            discover.next_probe_page(7, 100, 1, {7}), 8)
        self.assertIsNone(discover.next_probe_page(
            7, 100, discover.UNKNOWN_PER_QUERY_TARGET, {7}))
        # Partial page: tail is here, walk shallower.
        self.assertEqual(
            discover.next_probe_page(7, 30, 2, {7}), 6)
        self.assertIsNone(
            discover.next_probe_page(1, 30, 2, {1}))
        self.assertIsNone(
            discover.next_probe_page(10, 100, False, {10}))
        self.assertEqual(
            discover.next_probe_page(1, 100, False, {7, 1}), 2)
        # v10.224.0: recent rejects are known for the
        # walk target (run 50989257393 checked only 20).
        self.assertEqual(discover.fresh_unknown_count(
            [{"full_name": "A/known"},
             {"full_name": "B/recent"},
             {"full_name": "C/fresh"},
             {"full_name": "D/Fresh2"}],
            {"a/known"}, {"b/recent"}), 2)
        self.assertEqual(
            discover.FDROID_MAX_CHECK_PER_RUN, 800)

    def test_held_reasons_anti_feature_breakdown(self):
        report = discover.discovery_quality_report(
            [{"reasons": ["anti-features exclude in-store "
                          "listing: NonFreeNet"],
              "antiFeatures": ["NonFreeNet"]},
             {"reasons": ["anti-features exclude in-store "
                          "listing: Tracking,Ads",
                          "not updated within 365 days"],
              "antiFeatures": ["Tracking", "Ads"]},
             {"reasons": ["no GitHub release"]}],
            [], [], [], checked=3)
        held = report["heldReasons"]
        self.assertEqual(held["antiFeatureCounts"],
                         {"NonFreeNet": 1, "Tracking": 1,
                          "Ads": 1})
        self.assertEqual(held["antiFeatureSoleCounts"],
                         {"NonFreeNet": 1})
        # Gates unchanged in intent: caps stay pinned.
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_crawl_thresholds_unchanged(self):
        self.assertEqual(crawl.FEATURED_LIMIT, 12)
        self.assertEqual(crawl.FEATURED_MIN_QUALITY, 60)
        self.assertEqual(crawl.STALE_DAYS, 365)
        self.assertEqual(crawl.SCREENSHOT_MIN_SHORT_SIDE, 240)
        self.assertEqual(crawl.SCREENSHOT_MIN_LONG_SIDE, 480)

    def test_deadline_default_and_guard(self):
        # Full-force order 2026-12-20: no default deadline, crawl
        # continuously until the user says stop. An env-set
        # deadline still guards scheduled runs.
        source = (TOOLS / "discover.py").read_text(encoding="utf-8")
        self.assertNotIn('"2026-12-20T01:00:00Z")', source)
        with mock.patch.dict(os.environ,
                             {"GITHUB_EVENT_NAME": "schedule"}):
            with mock.patch.object(discover, "DEADLINE_UTC", ""):
                self.assertFalse(discover.deadline_passed())
        with mock.patch.dict(os.environ,
                             {"GITHUB_EVENT_NAME": "schedule"}):
            with mock.patch.object(discover, "DEADLINE_UTC",
                                   "2020-01-01T00:00:00Z"):
                self.assertTrue(discover.deadline_passed())
            with mock.patch.object(discover, "DEADLINE_UTC",
                                   "2999-01-01T00:00:00Z"):
                self.assertFalse(discover.deadline_passed())
        # Manual dispatch always runs, even past the deadline.
        with mock.patch.dict(
                os.environ, {"GITHUB_EVENT_NAME": "workflow_dispatch"}):
            with mock.patch.object(discover, "DEADLINE_UTC",
                                   "2020-01-01T00:00:00Z"):
                self.assertFalse(discover.deadline_passed())

    def test_recent_run_skip_guard(self):
        # Dual crons (30min apart) must not double-run back-to-back; manual
        # dispatch never skips.
        from datetime import datetime, timezone
        now = datetime(2026, 12, 19, 5, 53, tzinfo=timezone.utc)
        with mock.patch.dict(os.environ,
                             {"GITHUB_EVENT_NAME": "schedule"}):
            self.assertTrue(discover.recent_run_skip(
                now, "2026-12-19T05:43:00Z"))
            self.assertFalse(discover.recent_run_skip(
                now, "2026-12-19T05:23:00Z"))
            self.assertFalse(discover.recent_run_skip(
                now, "2026-12-19T04:23:00Z"))
            self.assertFalse(discover.recent_run_skip(
                now, "not-a-date"))
        with mock.patch.dict(
                os.environ, {"GITHUB_EVENT_NAME": "workflow_dispatch"}):
            self.assertFalse(discover.recent_run_skip(
                now, "2026-12-19T05:50:00Z"))

    def test_parallel_shards_and_shared_budget(self):
        # v2.8.1: queries shard distinctly across workers and
        # every worker draws from ONE shared budget under the
        # official caps (search 30/min, core 5000/hr total).
        queries = [f"q{i}" for i in range(12)]
        shards = discover.shard_queries(queries, workers=6)
        self.assertEqual(len(shards), 6)
        flat = [q for shard in shards for q in shard]
        self.assertEqual(sorted(flat), sorted(queries))
        self.assertEqual(len(set(flat)), 12)
        self.assertLessEqual(
            discover.SEARCH_LIMITER.refill * 60, 30)
        self.assertLessEqual(
            discover.CORE_LIMITER.refill * 3600, 5000)
        bucket = discover.TokenBucket(2, 1000.0)
        bucket.acquire(); bucket.acquire(); bucket.acquire()

    def test_fdroid_gates(self):
        good = {"metadata": {
                    "license": "MIT",
                    "name": {"en-US": "Good"},
                    "summary": {"en-US": "A fine open app"},
                    "lastUpdated": int(NOW.timestamp() * 1000)},
                "versions": {"1": {}}}
        name, summary, anti, reasons = discover.fdroid_gate_reasons(
            "com.good", good, NOW)
        self.assertEqual((name, reasons), ("Good", []))
        bad = {"metadata": {
                   "license": "Proprietary",
                   "name": {"en-US": "Bad"},
                   "summary": {"en-US": "cracked mod apk"},
                   "lastUpdated": 0},
               "versions": {}}
        _, _, _, reasons = discover.fdroid_gate_reasons(
            "com.bad", bad, NOW)
        self.assertEqual(len(reasons), 4)
        self.assertTrue(any("license" in r for r in reasons))
        self.assertTrue(any("365" in r for r in reasons))

    def test_izzyondroid_gates(self):
        # IzzyOnDroid: same gates as F-Droid, dedup by package,
        # Xposed modules skipped, sole-anti external-only, and
        # crawl picks the newest official binary with its digest.
        import io, json as _json
        fresh = int(NOW.timestamp() * 1000)
        def pkg(name, license_id="MIT", cats=None, anti=None):
            meta = {"license": license_id,
                    "name": {"en-US": name},
                    "summary": {"en-US": f"{name} does a useful thing"},
                    "authorName": "Dev",
                    "categories": cats or ["System"],
                    "lastUpdated": fresh,
                    "icon": {"en-US": {
                        "name": f"/{name}/en-US/icon.png"}},
                    "screenshots": {"phone": {"en-US": [
                        {"name": f"/{name}/en-US/phoneScreenshots/1.png"}]}}}
            if anti:
                meta["antiFeatures"] = {anti: {}}
            return {"metadata": meta, "versions": {"aa": {
                "added": fresh,
                "file": {"name": f"/{name}_2.apk", "size": 42,
                         "sha256": "ab" * 32},
                "manifest": {"versionName": "2.0", "versionCode": 2,
                             "nativecode": ["arm64-v8a"],
                             "usesPermission": [
                                 {"name": "android.permission.INTERNET"}]}}}}
        index = {"packages": {
            "com.good": pkg("Good"),
            "com.known": pkg("Known"),
            "com.mod": pkg("Mod", cats=["Xposed"]),
            "com.anti": pkg("Anti", anti="NonFreeNet"),
            "com.prop": pkg("Prop", license_id="Proprietary"),
        }}
        payload = _json.dumps(index).encode()
        class Resp(io.BytesIO):
            def __enter__(self): return self
            def __exit__(self, *a): return False
        with mock.patch.object(
                discover.urllib.request, "urlopen",
                return_value=Resp(payload)):
            passed, held = discover.discover_izzyondroid(
                {"com.known"}, NOW, existing=[])
        by_pkg = {e["packageName"]: e for e in passed}
        self.assertEqual(set(by_pkg), {"com.good", "com.anti"})
        self.assertEqual(by_pkg["com.good"]["source"]["type"],
                         "izzyondroid")
        self.assertEqual(
            by_pkg["com.good"]["_fdroidIconCandidates"],
            ["https://apt.izzysoft.de/fdroid/repo/Good/en-US/icon.png"])
        self.assertEqual(by_pkg["com.anti"]["downloadPolicy"],
                         "external")
        held_reasons = {h["packageName"]: h["reasons"] for h in held}
        self.assertTrue(any("Xposed" in r
                            for r in held_reasons["com.mod"]))
        self.assertTrue(any("license" in r
                            for r in held_reasons["com.prop"]))
        crawl._izzy_index_cache.update(
            {"index": index, "failed": False})
        try:
            fresh_entry = crawl.crawl_izzyondroid(
                {"source": {"type": "izzyondroid",
                            "package": "com.good"}}, {}, None)
        finally:
            crawl._izzy_index_cache.update(
                {"index": None, "failed": False})
        self.assertEqual(fresh_entry["version"], "2.0")
        self.assertEqual(
            fresh_entry["apk"]["downloadUrl"],
            "https://apt.izzysoft.de/fdroid/repo/Good_2.apk")
        self.assertTrue(
            fresh_entry["apk"]["digest"].startswith("sha256:"))

    def test_no_mirror_stamps(self):
        entry = full_entry()
        for kind in crawl.LINK_KINDS:
            suggestion = crawl.link_repair_suggestion(
                entry, kind, "dead", "http-404")
            self.assertIsNotNone(suggestion, kind)
            auto = suggestion["autoExecution"]
            self.assertTrue(auto["officialSourceOnly"], kind)
            self.assertFalse(auto["mirrorAllowed"], kind)
        coverage = crawl.catalog_coverage_report([entry])
        self.assertTrue(coverage["officialSourceOnly"])
        self.assertFalse(coverage["mirrorAllowed"])


class MirrorConsistencyTest(unittest.TestCase):
    """crawl.py/discover.py share mirrored helpers by copy; the
    copies must not drift apart silently (代码健康)."""

    # Same name, deliberately different bodies: different inputs or
    # roles per file. Anything else shared must be byte-identical.
    INTENTIONAL_FORKS = {
        "_health_completeness",      # discovery fields vs final quality
        "activity_signal",           # helper/constant names differ
        "duplicate_confirmation_checklist",  # candidates vs catalog rows
        "health_sort_penalty",       # crawl has _entry_health_penalty
        "list_repo_screenshots",     # token handling differs
        "main",
        "mark_activity",             # return shape + ranking stamps
        "probe_icon",                # previous-entry handling differs
        "probe_screenshots",         # previous-entry handling differs
        "probe_expanded_icon",       # app dict vs entry dict shape
        "probe_expanded_screenshots",  # token/http helper vs api()
    }

    def function_sources(self, filename):
        source = (TOOLS / filename).read_text(encoding="utf-8")
        tree = ast.parse(source)
        return {node.name: ast.get_source_segment(source, node)
                for node in tree.body
                if isinstance(node, ast.FunctionDef)}

    # Extracted to crawler_common.py in v2.1: pure helpers whose
    # behaviour cannot differ per crawler. Both files must import
    # them (same object), never redefine a local copy.
    EXTRACTED = {
        "truncate_text", "clean_text", "first_sentence",
        "clean_intro", "normalize_permissions",
        "parse_manifest_permissions", "image_dimensions_from_bytes",
        "screenshot_dimensions_ok", "screenshot_dimension_reasons",
        "_dimension_summary", "_valid_screenshots", "_dedupe",
        "natural_key", "_normalized_name", "_duplicate_ref",
        "_official_source_label", "icon_candidates",
        "screenshot_listing_paths", "_screenshot_files",
        "screenshot_numeric_bases", "expanded_icon_candidates",
        "_expanded_screenshot_files",
        "expanded_screenshot_listing_paths",
        "expanded_screenshot_numeric_bases",
        "screenshot_coverage_snapshot", "catalog_coverage_report",
        "_health_grade", "_health_number", "_health_count",
        "_parse_health_time", "_health_trend_direction",
        "_health_trend_point", "_clean_health_trend_point",
        "_previous_health_trend_points", "health_trend_report",
        "_same_name_checklist_items", "_previous_repair_rows",
        "link_repair_suggestion", "_repair_closure_report",
        "mark_entry_health", "_featured_health_summary",
        "probe_cache_load", "probe_cache_get", "probe_cache_put",
        "probe_cache_dump",
    }

    def test_extracted_helpers_come_from_common(self):
        in_crawl = self.function_sources("crawl.py")
        in_discover = self.function_sources("discover.py")
        in_common = self.function_sources("crawler_common.py")
        self.assertTrue(self.EXTRACTED <= set(in_common))
        self.assertFalse(self.EXTRACTED & set(in_crawl))
        self.assertFalse(self.EXTRACTED & set(in_discover))
        for name in self.EXTRACTED:
            self.assertIs(getattr(crawl, name),
                          getattr(common, name), name)
            self.assertIs(getattr(discover, name),
                          getattr(common, name), name)

    def test_mirrored_helpers_identical(self):
        in_crawl = self.function_sources("crawl.py")
        in_discover = self.function_sources("discover.py")
        shared = set(in_crawl) & set(in_discover)
        # Network/cache/forked-signal helpers stay mirrored by copy.
        self.assertIn("link_health_report", shared)
        self.assertIn("screenshot_quality_report", shared)
        drifted = {name for name in shared
                   if in_crawl[name] != in_discover[name]}
        self.assertEqual(drifted, self.INTENTIONAL_FORKS)

    def test_shared_constants_agree(self):
        for name in ("ACTIVITY_WINDOW_DAYS", "ACTIVITY_BONUS",
                     "HEALTH_SORT_WEIGHT", "HEALTH_PENALTIES",
                     "SCREENSHOT_MIN_SHORT_SIDE",
                     "SCREENSHOT_MIN_LONG_SIDE",
                     "SCREENSHOT_MIN_RATIO", "SCREENSHOT_MAX_RATIO",
                     "INTRO_LIMIT", "DESCRIPTION_LIMIT",
                     "PERMISSIONS_LIMIT", "EXTRA_IMAGE_LOCALES",
                     "EXPANDED_SCREENSHOT_DIRS",
                     "SCREENSHOT_THIN_LIMIT"):
            self.assertEqual(getattr(crawl, name),
                             getattr(discover, name), name)


class CoverageReportTest(unittest.TestCase):
    """v2.0 目录规模与覆盖报告字段."""

    def test_counts_and_field_coverage(self):
        report = crawl.catalog_coverage_report(
            [full_entry(), external_entry(), bare_entry()])
        self.assertEqual(report["totalApps"], 3)
        self.assertEqual(report["curatedCount"], 1)
        self.assertEqual(report["discoveredCount"], 2)
        self.assertEqual(report["inStoreCount"], 2)
        self.assertEqual(report["externalCount"], 1)
        self.assertEqual(report["featuredCount"], 1)
        self.assertEqual(report["authorCount"], 1)  # Alice == alice
        self.assertEqual(report["countsBySourceType"],
                         {"fdroid": 1, "github": 2})
        self.assertEqual(report["countsByLicense"],
                         {"MIT": 2, "未标注": 1})
        icon = report["fieldCoverage"]["icon"]
        self.assertEqual(icon, {"count": 2, "eligibleCount": 3,
                                "percent": 66.7})
        # Digest is eligible over in-store apps only: the external
        # listing is never counted missing.
        digest = report["fieldCoverage"]["digest"]
        self.assertEqual(digest, {"count": 1, "eligibleCount": 2,
                                  "percent": 50.0})
        self.assertEqual(report["quality"]["ratedCount"], 2)
        self.assertEqual(report["quality"]["average"], 77.5)
        self.assertEqual(report["quality"]["buckets"]["100"], 1)
        self.assertEqual(report["quality"]["buckets"]["40-59"], 1)
        self.assertEqual(report["apkSize"]["knownCount"], 1)
        self.assertEqual(report["apkSize"]["unknownInStoreCount"], 1)
        self.assertEqual(report["apkSize"]["largest"]["id"], "full")
        self.assertEqual(report["screenshots"]["total"], 8)
        self.assertIn("共 3 个", report["text"])

    def test_empty_and_garbage_never_raise(self):
        for junk in ([], None, "nope", [None, 42, "x"]):
            report = crawl.catalog_coverage_report(junk)
            self.assertEqual(report["totalApps"], 0)
            self.assertIsNone(
                report["fieldCoverage"]["icon"]["percent"])
            self.assertIsNone(report["quality"]["average"])
            self.assertIsNone(report["apkSize"]["medianBytes"])
        report = crawl.catalog_coverage_report(
            [{"quality": True, "stars": True, "apk": "junk",
              "screenshots": "junk", "source": "junk"}])
        self.assertEqual(report["quality"]["ratedCount"], 0)
        self.assertEqual(report["fieldCoverage"]["stars"]["count"], 0)
        self.assertEqual(report["countsBySourceType"],
                         {"unknown": 1})

    def test_mirrored_in_discover(self):
        entries = [full_entry(), external_entry(), bare_entry()]
        self.assertEqual(crawl.catalog_coverage_report(entries),
                         discover.catalog_coverage_report(entries))


class RecordShapingTest(unittest.TestCase):
    def test_quality_and_gaps(self):
        self.assertEqual(crawl.quality_score(full_entry()), 100)
        self.assertEqual(crawl.completeness_gaps(full_entry()), [])
        self.assertEqual(crawl.quality_score(bare_entry()), 0)
        self.assertEqual(
            crawl.completeness_gaps(bare_entry()),
            ["icon", "screenshots", "permissions", "history",
             "digest", "intro"])
        # External-only: no in-store APK by design, digest exempt.
        self.assertEqual(crawl.completeness_gaps(external_entry()), [])
        # Garbage fields score 0 for their component, never raise.
        self.assertEqual(crawl.quality_score(
            {"iconUrl": 42, "screenshots": "x", "permissions": None,
             "history": [None], "apk": [], "intro": None}), 0)

    def test_dedupe_keeps_curated_in_store(self):
        auto = {"id": "auto1", "packageName": "com.x",
                "origin": "auto", "downloadPolicy": "external",
                "source": {"type": "github"}}
        curated = {"id": "cur1", "packageName": "com.x",
                   "origin": "curated", "downloadPolicy": "in-store",
                   "source": {"type": "github"}}
        kept, dropped = crawl.dedupe_results(
            [auto, curated, {"id": "nopkg"}])
        self.assertEqual([e["id"] for e in kept], ["cur1", "nopkg"])
        self.assertEqual([(e["id"], k["id"]) for e, k in dropped],
                         [("auto1", "cur1")])

    def test_stale_only_when_provable(self):
        self.assertTrue(crawl.is_stale(
            {"publishedAt": "2020-01-01T00:00:00Z"}, NOW))
        self.assertFalse(crawl.is_stale(
            {"publishedAt": "2026-12-01T00:00:00Z"}, NOW))
        self.assertFalse(crawl.is_stale({}, NOW))  # dateless: unknown
        self.assertFalse(crawl.is_stale(
            {"publishedAt": "not a date"}, NOW))

    def test_featured_cap_and_exclusions(self):
        def entry(i, **kw):
            base = {"id": str(i), "name": f"App{i}",
                    "origin": "curated", "downloadPolicy": "in-store",
                    "quality": 90, "stars": 1000, "stale": False}
            base.update(kw)
            return base
        rows = [entry(i) for i in range(20)] + [
            entry(99, downloadPolicy="external"),
            entry(98, stale=True),
            entry(97, quality=crawl.FEATURED_MIN_QUALITY - 1)]
        self.assertEqual(crawl.mark_featured(rows),
                         crawl.FEATURED_LIMIT)
        featured = {e["id"] for e in rows if e.get("featured")}
        self.assertTrue(featured.isdisjoint({"97", "98", "99"}))

    def test_changelog(self):
        previous = {
            "1": {"id": "1", "version": "1.0",
                  "apk": {"downloadUrl": "u1"}},
            "2": {"id": "2", "version": "1.0",
                  "apk": {"downloadUrl": "u2"}}}
        new = [{"id": "1", "version": "2.0",
                "apk": {"downloadUrl": "u1b"}},
               {"id": "3", "version": "1.0",
                "apk": {"downloadUrl": "u3"}}]
        changelog = crawl.catalog_changelog(
            new, previous, "2026-12-18T00:00:00Z")
        self.assertEqual(changelog["added"], ["3"])
        self.assertEqual(changelog["removed"], ["2"])
        self.assertEqual(changelog["updated"], ["1"])

    def test_strip_nulls_keeps_real_falsy_values(self):
        self.assertEqual(
            crawl.strip_nulls({"a": None, "b": "", "c": 0,
                               "d": False, "e": [],
                               "f": [None, {"g": None, "h": 1}]}),
            {"b": "", "c": 0, "d": False, "e": [],
             "f": [None, {"h": 1}]})

    def test_text_cleaning(self):
        self.assertEqual(
            crawl.clean_text("# Hi [link](https://x.invalid) "
                             "![alt](https://y.invalid) "
                             "<b>bold</b> https://z.invalid \U0001f600"),
            "Hi link bold")
        self.assertEqual(
            crawl.clean_intro("", "First sentence. Second."),
            "First sentence.")
        self.assertEqual(crawl.clean_text(None), "")
        self.assertEqual(
            discover.clean_text("# Hi [link](https://x.invalid)"),
            crawl.clean_text("# Hi [link](https://x.invalid)"))

    def test_permissions(self):
        self.assertEqual(
            crawl.normalize_permissions(
                ["android.permission.INTERNET",
                 {"name": "android.permission.CAMERA"},
                 "android.permission.INTERNET", "bogus", 123]),
            ["android.permission.INTERNET",
             "android.permission.CAMERA"])
        manifest = ('<manifest><uses-permission '
                    'android:name="android.permission.INTERNET"/>'
                    "</manifest>")
        self.assertEqual(crawl.parse_manifest_permissions(manifest),
                         ["android.permission.INTERNET"])
        self.assertIsNone(
            crawl.parse_manifest_permissions("not a manifest"))

    def test_stable_releases_and_apk_pick(self):
        releases = [
            {"tag_name": "v2.0-beta", "prerelease": True,
             "draft": False},
            {"tag_name": "v1.0", "prerelease": False, "draft": False},
            {"tag_name": "v0.9", "prerelease": False, "draft": True}]
        self.assertEqual(
            [r["tag_name"] for r in crawl.stable_releases(releases)],
            ["v1.0"])
        picked = discover.pick_apk(
            [{"name": "notes.txt"}, {"name": "app.apk"}])
        self.assertEqual(picked["name"], "app.apk")

    def test_screenshot_dimension_gate(self):
        self.assertTrue(crawl.screenshot_dimensions_ok(1080, 2400))
        self.assertTrue(crawl.screenshot_dimensions_ok(2400, 1080))
        self.assertFalse(crawl.screenshot_dimensions_ok(100, 100))
        self.assertFalse(crawl.screenshot_dimensions_ok(1080, 1080))

    def test_png_dimensions_from_bytes(self):
        def png(width, height):
            ihdr = struct.pack(">IIBBBBB", width, height,
                               8, 2, 0, 0, 0)
            def chunk(kind, data):
                return (struct.pack(">I", len(data)) + kind + data
                        + struct.pack(
                            ">I", zlib.crc32(kind + data) & 0xffffffff))
            return (b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr)
                    + chunk(b"IEND", b""))
        self.assertEqual(
            crawl.image_dimensions_from_bytes(png(1080, 2400)),
            (1080, 2400))
        self.assertIsNone(crawl.image_dimensions_from_bytes(b"junk"))
        self.assertIsNone(crawl.image_dimensions_from_bytes(b""))

    def test_activity_unknown_without_dates(self):
        signal = crawl.activity_signal({})
        self.assertEqual(signal["level"], "unknown")
        self.assertIsNone(signal["daysSinceRelease"])
        signal = crawl.activity_signal(
            {"publishedAt": "2026-12-18T00:00:00Z"}, NOW)
        self.assertEqual(signal["level"], "active")
        self.assertEqual(signal["daysSinceRelease"], 1)


class CategoryCompletionTest(unittest.TestCase):
    """v2.1 分类补齐: conservative filing, never a gate."""

    def test_infer_from_topic_and_phrase(self):
        category, source, _ = discover.infer_store_category(
            ["music-player"], "X", "")
        self.assertEqual((category, source),
                         ("影音阅读", "github-topic"))
        category, source, _ = discover.infer_store_category(
            [], "Foo", "A chess game for Android")
        self.assertEqual((category, source), ("游戏", "keyword"))
        category, source, _ = discover.infer_store_category(
            ["totp"], "Foo", "password manager")
        self.assertEqual(category, "浏览器隐私")

    def test_infer_ambiguous_or_generic_stays_unfiled(self):
        for topics, name, desc in (
                ([], "Foo", "A music player and web browser"),
                ([], "Foo", "A nice open source app"),
                (["android", "kotlin"], "Foo", "material design")):
            category, source, _ = discover.infer_store_category(
                topics, name, desc)
            self.assertIsNone(category, (topics, desc))
            self.assertIsNone(source)

        # "terminal emulator" is a tool, not a game emulator.
        category, _, _ = discover.infer_store_category(
            [], "Terminal", "terminal emulator")
        self.assertEqual(category, "工具系统")

    def test_backfill_only_auto_uncategorized_in_store(self):
        entries = [
            {"id": "a", "origin": "auto", "category": "自动发现",
             "name": "Chess", "description": "a chess game"},
            {"id": "b", "origin": "curated", "category": "自动发现",
             "name": "Chess", "description": "a chess game"},
            {"id": "c", "origin": "auto", "category": "官方外链",
             "downloadPolicy": "external", "name": "Chess",
             "description": "a chess game"},
            {"id": "d", "origin": "auto", "category": "工具系统",
             "name": "Chess", "description": "a chess game"},
            {"id": "e", "origin": "auto", "category": "自动发现",
             "name": "Mystery", "description": "does things"},
        ]
        summary = discover.backfill_discovered_categories(entries)
        self.assertEqual(entries[0]["category"], "游戏")
        self.assertEqual(entries[0]["categorySource"], "keyword")
        # v6.19.0: no-signal auto entries file under 工具系统
        # (fallback) instead of staying in 自动发现.
        self.assertEqual([e["category"] for e in entries[1:]],
                         ["自动发现", "官方外链", "工具系统", "工具系统"])
        self.assertEqual(entries[4]["categorySource"], "fallback")
        self.assertEqual(summary["filedCount"], 2)
        self.assertEqual(summary["filedByCategory"],
                         {"游戏": 1, "工具系统": 1})
        self.assertEqual(summary["stillUncategorized"], [])

    def test_fdroid_category_locales_and_aliases(self):
        self.assertEqual(discover.fdroid_store_category(
            [{"zh-Hans": "游戏", "en-US": "Games"}]), "游戏")
        self.assertEqual(discover.fdroid_store_category(
            [{"zh-Hans": "多媒体"}]), "影音阅读")
        self.assertEqual(discover.fdroid_store_category(
            ["Sports_and_Health"]), "生活安全")
        self.assertEqual(discover.fdroid_store_category(
            ["phone and sms"]), "生活安全")
        self.assertEqual(discover.fdroid_store_category(
            ["NoSuchCategory"]), "自动发现")
        self.assertEqual(discover.fdroid_store_category(None),
                         "自动发现")

    def test_category_queries_in_pool_and_disjoint(self):
        seen = {}
        for category, queries in discover.CATEGORY_QUERIES.items():
            self.assertIn(category, discover.STORE_CATEGORIES)
            self.assertGreaterEqual(len(queries), 5, category)
            for query in queries:
                self.assertIn(query, discover.QUERIES)
                self.assertNotIn(query, seen, query)
                seen[query] = category
        self.assertEqual(set(discover.CATEGORY_QUERIES),
                         set(discover.STORE_CATEGORIES))

    def test_query_pool_expansion_v10162(self):
        # v10.162.0: framework/language/topic queries
        # widen the search surface toward 6500; gates
        # and caps are unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 330)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:ionic android",
                  "topic:dotnet-maui android",
                  "topic:kotlin-multiplatform android",
                  "android topic:matrix-client",
                  "android topic:openstreetmap"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("topic:godot-engine android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10164(self):
        # v10.164.0: tranche-2 queries widen the
        # search surface toward 6500; gates and
        # caps are unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 400)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:tauri android",
                  "android topic:jellyfin",
                  "android topic:delta-chat",
                  "android topic:termux",
                  "android topic:weather-radar"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("topic:bevy android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10165(self):
        # v10.165.0: tranche-3 queries widen the
        # search surface toward 6500; gates and
        # caps are unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 460)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:avalonia android",
                  "android topic:audio-editor",
                  "android topic:socks5",
                  "android topic:vocabulary",
                  "android topic:sensor-app"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:hidden-object",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10169(self):
        # v10.169.0: tranche-4 queries widen the
        # search surface toward 6500; gates and
        # caps are unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 530)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:blazor android",
                  "android topic:dj-app",
                  "android topic:dns-over-https",
                  "android topic:pomodoro",
                  "android topic:hex-editor"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:pinball-game",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10171(self):
        # v10.171.0: tranche-5 queries widen the
        # search surface toward 6500; gates and
        # caps are unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 600)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:phaser android",
                  "android topic:opds",
                  "android topic:dns-filter",
                  "android topic:screen-time",
                  "android topic:terminal-app"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:sokoban",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10172(self):
        # v10.172.0: tranche-6 queries widen the
        # search surface toward 6500; gates and
        # caps are unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 670)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:gdevelop android",
                  "android topic:media-server",
                  "android topic:onion-routing",
                  "android topic:calorie-tracker",
                  "android topic:device-info"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:othello",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10174(self):
        # v10.174.0: tranche-7 queries widen the
        # search surface toward 6500; gates and
        # caps are unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 736)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:vue android",
                  "android topic:music-streaming-app",
                  "android topic:privacy-browser",
                  "android topic:habit-tracker-app",
                  "android topic:file-manager-app"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:chess-puzzle",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10175(self):
        # v10.175.0: tranche-8 queries widen the
        # search surface toward 6500; gates and
        # caps are unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 802)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:sfml android",
                  "android topic:audio-player-app",
                  "android topic:otp-authenticator",
                  "android topic:meal-planning",
                  "android topic:zip-extractor"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:weiqi",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10177(self):
        # v10.177.0: tranche-9 queries widen the
        # search surface toward 6500; gates and
        # caps are unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 868)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:sdl2 android",
                  "android topic:podcast-player-app",
                  "android topic:ad-blocker-app",
                  "android topic:expense-tracker-app",
                  "android topic:converter-app"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:dominoes-game",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10178(self):
        # v10.178.0: tranche-10 queries widen the
        # search surface toward 6500; gates and
        # caps are unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 934)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:jetpack-compose-ui android",
                  "android topic:video-player-android",
                  "android topic:vpn-client-app",
                  "android topic:weather-app-android",
                  "android topic:calculator-app-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:backgammon-game",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10180(self):
        # v10.180.0: tranche-11 queries widen the
        # search surface toward 6500; gates and
        # caps are unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1000)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:hilt-android android",
                  "android topic:karaoke-app",
                  "android topic:wireguard-client-app",
                  "android topic:pantry-app",
                  "android topic:speed-test-app"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:wordle-game",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10181(self):
        # v10.181.0: tranche-12 queries widen the
        # search surface toward 6500; gates and
        # caps are unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1066)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-app android",
                  "android topic:gallery-app-android",
                  "android topic:web-browser-app",
                  "android topic:todo-list-app",
                  "android topic:app-manager-app"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:chess-game",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10189(self):
        # v10.189.0: tranche-13 queries widen the
        # search surface toward 6500; gates and
        # caps are unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1132)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-kotlin android",
                  "android topic:podcast-player-android",
                  "android topic:password-manager-android",
                  "android topic:habit-android",
                  "android topic:terminal-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:sudoku-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10193(self):
        # v10.193.0: tranche-14 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1198)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-navigation android",
                  "android topic:music-player-android",
                  "android topic:chat-android",
                  "android topic:finance-android",
                  "android topic:file-manager-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:platformer-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10196(self):
        # v10.196.0: tranche-15 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1264)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-koin android",
                  "android topic:drawing-android",
                  "android topic:passwords-android",
                  "android topic:astrology-android",
                  "android topic:whiteboard-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:roguelite-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10199(self):
        # v10.199.0: tranche-16 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1330)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-unity android",
                  "android topic:comic-reader-android",
                  "android topic:wireguard-android",
                  "android topic:meditation-android",
                  "android topic:text-editor-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:metroidvania-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10202(self):
        # v10.202.0: tranche-17 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1396)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-flutter android",
                  "android topic:music-composer-android",
                  "android topic:mastodon-client-android",
                  "android topic:journal-app-android",
                  "android topic:root-explorer-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:racing-game-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10203(self):
        # v10.203.0: tranche-18 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1462)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-mediaplayer android",
                  "android topic:music-streaming-android",
                  "android topic:network-firewall-android",
                  "android topic:astronomy-android",
                  "android topic:hex-editor-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:space-shooter-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10205(self):
        # v10.205.0: tranche-19 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1528)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-camera android",
                  "android topic:drum-machine-android",
                  "android topic:nostr-client-android",
                  "android topic:astronomy-android",
                  "android topic:hex-editor-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:space-shooter-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10206(self):
        # v10.206.0: tranche-20 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1594)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-notification android",
                  "android topic:manga-reader-android",
                  "android topic:shadowsocks-client-android",
                  "android topic:astronomy-android",
                  "android topic:hex-editor-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:sudoku-killer-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10207(self):
        # v10.207.0: tranche-21 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1660)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-vibration android",
                  "android topic:metronome-app-android",
                  "android topic:vpn-client-android",
                  "android topic:astronomy-android",
                  "android topic:hex-editor-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:xiangqi-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10209(self):
        # v10.209.0: tranche-22 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1726)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-sensor android",
                  "android topic:violin-app-android",
                  "android topic:password-vault-android",
                  "android topic:constellation-android",
                  "android topic:tip-calculator-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:kenken-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10210(self):
        # v10.210.0: tranche-23 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1792)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-wear android",
                  "android topic:kalimba-android",
                  "android topic:file-shredder-android",
                  "android topic:planet-tracker-android",
                  "android topic:color-picker-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:gomoku-game-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10212(self):
        # v10.212.0: tranche-24 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1858)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-widgets android",
                  "android topic:banjo-android",
                  "android topic:encrypted-messenger-android",
                  "android topic:tsunami-warning-android",
                  "android topic:qr-code-generator-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:dominoes-game-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10213(self):
        # v10.213.0: tranche-25 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1924)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-alarm android",
                  "android topic:violin-tuner-android",
                  "android topic:ssb-client-android",
                  "android topic:track-identification-android",
                  "android topic:rsync-client-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:parcheesi-game-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_crawler_conversion_queue_v10215(self):
        # v10.215.0: seed advances per half hour (the
        # effective ~30min cadence), so consecutive
        # effective runs sweep different corners instead
        # of re-finding known/recent-reject repos.
        from datetime import datetime, timezone, timedelta
        a = datetime(2026, 12, 22, 3, 8, tzinfo=timezone.utc)
        b = a + timedelta(minutes=30)
        c = a + timedelta(minutes=15)
        import os as _os
        with mock.patch.dict(_os.environ, {}, clear=False):
            _os.environ.pop("DISCOVERY_RUN_SEED", None)
            self.assertEqual(discover.run_seed(a),
                             discover.run_seed(c))
            self.assertEqual(discover.run_seed(b),
                             discover.run_seed(a) + 1)
        self.assertNotEqual(
            discover.select_queries(discover.run_seed(a)),
            discover.select_queries(discover.run_seed(b)))
        # Free-gate-passing repos check before held ones,
        # star order inside pools; known/recent excluded;
        # cap and hard gates unchanged.
        now = datetime(2026, 12, 22, tzinfo=timezone.utc)
        def repo(name, stars, lic="MIT", desc="A fine app",
                 pushed="2026-12-20T00:00:00Z"):
            return {"full_name": name, "name": name.split("/")[1],
                    "stargazers_count": stars,
                    "license": {"spdx_id": lic},
                    "description": desc, "pushed_at": pushed,
                    "owner": {"login": name.split("/")[0]},
                    "fork": False, "archived": False,
                    "disabled": False}
        held_big = repo("x/held", 5000, lic="Proprietary")
        pass_small = repo("x/pass", 20)
        pass_big = repo("x/passbig", 900)
        known = repo("x/known", 800)
        recent = repo("x/recent", 700)
        order = discover.github_check_order(
            [held_big, pass_small, known, pass_big, recent],
            {"x/known"}, {"x/recent"}, now)
        self.assertEqual([r["full_name"] for r in order],
                         ["x/passbig", "x/pass", "x/held"])
        self.assertFalse(discover.github_free_gate_pass(
            held_big, now))
        self.assertTrue(discover.github_free_gate_pass(
            pass_small, now))
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)
        # Queue guard lives in the workflow dispatch step.
        import pathlib as _pl
        wf = (_pl.Path(__file__).resolve().parent.parent
              / ".github/workflows/discover.yaml").read_text()
        self.assertIn("skipping duplicate dispatch", wf)
        self.assertIn("crawl.yaml/runs", wf)

    def test_query_pool_expansion_v10216(self):
        # v10.216.0: tranche-26 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 1990)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-gesture android",
                  "android topic:saxophone-fingering-android",
                  "android topic:fluffy-chat-android",
                  "android topic:dolphin-identification-android",
                  "android topic:friendica-client-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:yinsh-game-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10218(self):
        # v10.218.0: tranche-27 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 2056)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-rotation android",
                  "android topic:viola-tuner-android",
                  "android topic:monocles-chat-android",
                  "android topic:crab-identification-android",
                  "android topic:bookwyrm-client-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:onitama-game-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10222(self):
        # v10.222.0: tranche-28 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 2122)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-proximity android",
                  "android topic:flute-tuner-android",
                  "android topic:tor-browser-android",
                  "android topic:mantis-identification-android",
                  "android topic:vernissage-client-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:cascadia-game-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10225(self):
        # v10.225.0: tranche-29 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 2188)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-magnetic-field android",
                  "android topic:oboe-tuner-android",
                  "android topic:librewolf-browser-android",
                  "android topic:slug-identification-android",
                  "android topic:bonfire-client-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:seven-wonders-duel-game-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10226(self):
        # v10.226.0: tranche-30 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 2254)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-geomagnetic-rotation android",
                  "android topic:piccolo-tuner-android",
                  "android topic:palemoon-browser-android",
                  "android topic:sponge-identification-android",
                  "android topic:cinny-client-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:wingspan-game-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10228(self):
        # v10.228.0: tranche-31 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 2320)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-pressure-sensor android",
                  "android topic:jaw-harp-tuner-android",
                  "android topic:floorp-browser-android",
                  "android topic:katydid-identification-android",
                  "android topic:mattermost-client-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:lost-ruins-of-arnak-game-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_band_fallback_query_v10228(self):
        # v10.228.0: starved niche queries retry once
        # with the star-band ceiling dropped; every
        # gate qualifier stays.
        q = discover.band_fallback_query(
            "android topic:tsuro-game-android",
            "2025-01-01")
        self.assertIn("stars:>=10", q)
        self.assertNotIn("..", q)
        self.assertIn("pushed:>2025-01-01", q)
        self.assertIn("archived:false", q)
        self.assertIn("fork:false", q)
        self.assertEqual(discover.MIN_STARS, 10)
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_relaxed_topic_query_v10234(self):
        # v10.234.0: starved niche-topic queries
        # retry once as plain keywords; every gate
        # qualifier stays, caps unchanged.
        q = discover.relaxed_topic_query(
            "android topic:tennis-game-android",
            "2025-01-01")
        self.assertTrue(q.startswith("android tennis game "))
        self.assertNotIn("topic:", q)
        self.assertIn("stars:>=10", q)
        self.assertIn("pushed:>2025-01-01", q)
        self.assertIn("archived:false", q)
        self.assertIn("fork:false", q)
        q = discover.relaxed_topic_query(
            "topic:android-camera android", "2025-01-01")
        self.assertTrue(q.startswith("android camera "))
        q = discover.relaxed_topic_query(
            "android app topic:open-source", "2025-01-01")
        self.assertTrue(q.startswith("android open source "))
        self.assertIsNone(discover.relaxed_topic_query(
            "android app language:Kotlin", "2025-01-01"))
        self.assertIsNone(discover.relaxed_topic_query(
            "android topic:android", "2025-01-01"))
        self.assertEqual(discover.MIN_STARS, 10)
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10229(self):
        # v10.229.0: tranche-32 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 2386)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-wake-up-sensor android",
                  "android topic:balalaika-tuner-android",
                  "android topic:luakit-browser-android",
                  "android topic:zorapteran-identification-android",
                  "android topic:discourse-client-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:on-mars-game-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10232(self):
        # v10.232.0: tranche-33 queries widen the
        # search surface toward 6500; gates unchanged.
        self.assertGreaterEqual(len(discover.QUERIES), 2452)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("topic:android-body-temperature-sensor android",
                  "android topic:tambura-tuner-android",
                  "android topic:min-browser-android",
                  "android topic:thrips-identification-android",
                  "android topic:jitsi-client-android"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android topic:frosthaven-game-android",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10235(self):
        # v10.235.0: tranche-34 keyword queries widen
        # the search surface toward 6500; gates same.
        self.assertGreaterEqual(len(discover.QUERIES), 2518)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("android sensor app",
                  "android podcast player",
                  "android web browser",
                  "android weather app",
                  "android file manager"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android roguelike game",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10237(self):
        # v10.237.0: tranche-35 keyword queries widen
        # the search surface toward 6500; gates same.
        self.assertGreaterEqual(len(discover.QUERIES), 2584)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("android snake game",
                  "android iptv player",
                  "android tor browser",
                  "android shopping list",
                  "android pdf reader"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android snake game",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10240(self):
        # v10.240.0: tranche-36 keyword queries widen
        # the search surface toward 6500; gates same.
        self.assertGreaterEqual(len(discover.QUERIES), 2650)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("android breakout game",
                  "android karaoke app",
                  "android totp app",
                  "android weather widget",
                  "android ocr app"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android breakout game",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10243(self):
        # v10.243.0: tranche-37 keyword queries widen
        # the search surface toward 6500; gates same.
        self.assertGreaterEqual(len(discover.QUERIES), 2716)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("android tetris game",
                  "android streaming player",
                  "android encrypted backup",
                  "android recipe manager",
                  "android qr code generator"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android tetris game",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10247(self):
        # v10.247.0: tranche-38 keyword queries widen
        # the search surface toward 6500; gates same.
        self.assertGreaterEqual(len(discover.QUERIES), 2782)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("android minesweeper clone",
                  "android video trimmer",
                  "android onion browser",
                  "android habit builder",
                  "android file explorer app"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android minesweeper clone",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_query_pool_expansion_v10252(self):
        # v10.252.0: tranche-39 keyword queries widen
        # the search surface toward 6500; gates same.
        self.assertGreaterEqual(len(discover.QUERIES), 2848)
        self.assertEqual(len(discover.QUERIES),
                         len(set(discover.QUERIES)))
        for q in ("android tower defence game",
                  "android ebook reader offline",
                  "android private browser app",
                  "android weather widget app",
                  "android terminal emulator app"):
            self.assertIn(q, discover.QUERIES)
        self.assertIn("android tower defence game",
                      discover.CATEGORY_QUERIES["游戏"])
        self.assertEqual(discover.MAX_ADD_PER_RUN, 600)
        self.assertEqual(discover.QUERIES_PER_RUN, 128)

    def test_gap_queries_fill_their_slots(self):
        # v10.123.0: gap slots must actually fill with
        # thin-category queries (was one per category).
        counts = {"游戏": 114, "影音阅读": 564,
                  "浏览器隐私": 575, "生活安全": 571,
                  "工具系统": 1557}
        chosen = discover.select_queries(3, counts)
        self.assertEqual(len(chosen), discover.QUERIES_PER_RUN)
        self.assertEqual(len(set(chosen)), len(chosen))
        gap_pool = set()
        for queries in discover.CATEGORY_QUERIES.values():
            gap_pool.update(queries)
        gap = chosen[:discover.GAP_QUERIES_PER_RUN]
        self.assertTrue(all(q in gap_pool for q in gap), gap)
        games = set(discover.CATEGORY_QUERIES["游戏"])
        self.assertGreaterEqual(
            sum(1 for q in gap if q in games), 8)


class DiscoveryQualityTest(unittest.TestCase):
    """v2.1 发现质量复盘字段."""

    def test_reason_taxonomy(self):
        kind = discover._candidate_reason_kind
        self.assertEqual(kind("license not OSI-allowed: BUSL"),
                         "license")
        self.assertEqual(
            kind("license blocks in-store download; held by "
                 "external per-run cap"), "cap-held")
        self.assertEqual(kind("duplicate package com.x: kept y"),
                         "duplicate")
        self.assertEqual(kind("release older than 365 days"),
                         "stale-release")
        self.assertEqual(kind("anti-features exclude in-store "
                              "listing: Tracking"), "anti-features")
        self.assertEqual(kind("something entirely new"), "other")
        self.assertEqual(kind(None), "other")

    def test_report_arithmetic(self):
        candidates = [
            {"reasons": ["license not OSI-allowed: BUSL"],
             "suggestedCategory": "游戏"},
            {"reasons": ["no license detected",
                         "release older than 365 days"]},
            {"reasons": ["passed gates; held by per-run cap 5"],
             "suggestedCategory": "游戏"},
        ]
        added = [full_entry(category="游戏", origin="auto",
                            categorySource="github-topic", stars=900),
                 bare_entry(category="自动发现")]
        external = [external_entry(category="官方外链", stars=300)]
        discovered = added + external
        report = discover.discovery_quality_report(
            candidates, added, external, discovered, checked=10,
            passed_count=4, external_count=1, fdroid_passed_count=2,
            category_counts_before={"游戏": 3},
            queries=["q1"], gap_order=["游戏", "影音阅读"])
        self.assertEqual(report["funnel"]["checkedGithub"], 10)
        self.assertEqual(report["funnel"]["githubPassRatePercent"],
                         40.0)
        self.assertEqual(report["funnel"]["addedPerCheckedPercent"],
                         30.0)
        held = report["heldReasons"]
        self.assertEqual(held["countsByKind"]["license"], 2)
        self.assertEqual(held["topBlocker"]["kind"], "license")
        self.assertEqual(held["topBlocker"]["sharePercent"], 50.0)
        self.assertEqual(held["capHeldCount"], 1)
        self.assertEqual(held["suggestedCategories"], {"游戏": 2})
        quality = report["addedQuality"]
        self.assertEqual(quality["count"], 3)
        self.assertEqual(quality["filedByCategory"], {"游戏": 1})
        self.assertEqual(quality["filedBySource"],
                         {"github-topic": 1})
        self.assertEqual(quality["uncategorizedCount"], 1)
        self.assertEqual(quality["medianStars"], 900)
        gap = report["categoryGap"]
        self.assertEqual(gap["countsBefore"]["游戏"], 3)
        self.assertEqual(gap["countsAfterDiscovered"]["游戏"], 1)
        self.assertEqual(gap["stillUncategorizedDiscovered"], 1)
        self.assertEqual(gap["queriesUsed"], ["q1"])
        gates = report["gatesUnchanged"]
        self.assertEqual(gates["minStars"], discover.MIN_STARS)
        self.assertEqual(gates["maxAddPerRun"],
                         discover.MAX_ADD_PER_RUN)
        self.assertEqual(gates["deadlineUtc"], discover.DEADLINE_UTC)
        self.assertTrue(report["officialSourceOnly"])
        self.assertFalse(report["mirrorAllowed"])
        self.assertIn("发现复盘", report["text"])

    def test_report_empty_and_garbage(self):
        for junk in ([], None, "nope", [None, 42]):
            report = discover.discovery_quality_report(
                junk, junk, junk, junk)
            self.assertEqual(report["funnel"]["checkedGithub"], 0)
            self.assertIsNone(
                report["funnel"]["githubPassRatePercent"])
            self.assertIsNone(report["heldReasons"]["topBlocker"])
            self.assertIsNone(report["addedQuality"]["medianStars"])
            self.assertIn("发现复盘", report["text"])


class ScreenshotGapStrengtheningTest(unittest.TestCase):
    """v2.2 截图缺口补齐加强: expanded trees + thin top-up."""

    def test_expanded_paths_cover_new_official_trees(self):
        paths = common.expanded_screenshot_listing_paths()
        # zh-Hant extra locale, Play publisher tree, repo folders,
        # tablet trees beyond en-US fastlane.
        self.assertIn(
            "fastlane/metadata/android/zh-Hant/images/"
            "phoneScreenshots", paths)
        self.assertIn(
            "app/src/main/play/listings/zh-CN/graphics/"
            "phone-screenshots", paths)
        self.assertIn("docs/screenshot", paths)
        self.assertIn(".github/images", paths)
        self.assertIn(
            "fastlane/metadata/android/zh-CN/images/"
            "sevenInchScreenshots", paths)
        self.assertIn(
            "metadata/android/en-US/images/tenInchScreenshots",
            paths)
        self.assertEqual(len(paths), len(set(paths)))  # deduped
        # Phone trees are tried before tablet trees.
        self.assertLess(
            paths.index("screenshots"),
            paths.index("fastlane/metadata/android/en-US/images/"
                        "sevenInchScreenshots"))
        bases = common.expanded_screenshot_numeric_bases(
            "alice/app", "com.alice")
        self.assertIn(
            "https://f-droid.org/repo/com.alice/zh-Hant/"
            "phoneScreenshots", bases)
        self.assertTrue(any("play/listings/en-US" in b
                            for b in bases))
        icons = common.expanded_icon_candidates("alice/app",
                                               "com.alice")
        self.assertTrue(any("/zh-Hant/images/icon.png" in u
                            for u in icons))
        self.assertFalse(
            set(icons) & set(common.icon_candidates(
                "alice/app", "com.alice")))
        # v2.3: playstore/assets icon layouts + more screenshot
        # folders are official-repo candidates.
        std_icons = common.icon_candidates("alice/app", "com.alice")
        self.assertTrue(any(
            u.endswith("ic_launcher-playstore.png")
            for u in std_icons))
        self.assertIn("media/screenshots",
                      common.EXPANDED_SCREENSHOT_DIRS)
        self.assertEqual(crawl.GAP_BACKFILL_CAP, 20)
        # v2.4: F-Droid official scaled-icon tree + tablet
        # screenshot bases + docs/website screenshot folders.
        self.assertIn(
            "https://f-droid.org/repo/icons-640/com.alice.png",
            std_icons)
        self.assertEqual(len(std_icons), len(set(std_icons)))
        self.assertIn(
            "https://f-droid.org/repo/com.alice/en-US/"
            "sevenInchScreenshots", bases)
        self.assertIn("docs/assets/screenshots",
                      common.EXPANDED_SCREENSHOT_DIRS)
        # v2.5: app/android/preview screenshot layouts and
        # docs/static/app icon layouts, deduped.
        self.assertIn("app/screenshots",
                      common.EXPANDED_SCREENSHOT_DIRS)
        self.assertIn("preview/screenshots",
                      common.EXPANDED_SCREENSHOT_DIRS)
        # v3.0: mobile/releases/wiki screenshot layouts.
        for d in ("screenshots/mobile", "mobile/screenshots",
                  "releases/screenshots", "wiki/screenshots",
                  "docs/wiki/screenshots", "screenshots/app"):
            self.assertIn(d, common.EXPANDED_SCREENSHOT_DIRS)
        self.assertEqual(
            len(common.EXPANDED_SCREENSHOT_DIRS),
            len(set(common.EXPANDED_SCREENSHOT_DIRS)))
        self.assertTrue(any(
            u.endswith("/docs/icon.png") for u in std_icons))
        # v3.1: readme/storefront screenshot layouts.
        for d in ("readme/screenshots",
                  "screenshots/readme",
                  "assets/readme/screenshots",
                  "docs/readme/screenshots",
                  "storefront/assets/screenshots",
                  "screenshots/storefront"):
            self.assertIn(d, common.EXPANDED_SCREENSHOT_DIRS)
        # v3.2: tour/demo/preview-gallery screenshot layouts.
        for d in ("tour/screenshots", "demo/screenshots",
                  "screenshots/tour", "screenshots/demo",
                  "docs/tour/screenshots",
                  "preview/gallery/screenshots"):
            self.assertIn(d, common.EXPANDED_SCREENSHOT_DIRS)
        # v3.3: about/features/how-it-works screenshot layouts.
        for d in ("about/screenshots", "features/screenshots",
                  "screenshots/about", "screenshots/features",
                  "docs/about/screenshots",
                  "how-it-works/screenshots"):
            self.assertIn(d, common.EXPANDED_SCREENSHOT_DIRS)
        # v3.4: overview/guide/manual screenshot layouts.
        for d in ("overview/screenshots",
                  "guide/screenshots",
                  "screenshots/overview",
                  "screenshots/guide",
                  "docs/guide/screenshots",
                  "manual/screenshots"):
            self.assertIn(d, common.EXPANDED_SCREENSHOT_DIRS)
        # v2.9: store-listing/play/fdroid screenshot layouts.
        self.assertIn("store-listing/screenshots",
                      common.EXPANDED_SCREENSHOT_DIRS)
        self.assertIn("screenshots/phone",
                      common.EXPANDED_SCREENSHOT_DIRS)
        # v2.8: press/landing/storefront screenshot layouts.
        self.assertIn("press/screenshots",
                      common.EXPANDED_SCREENSHOT_DIRS)
        self.assertIn("storefront/screenshots",
                      common.EXPANDED_SCREENSHOT_DIRS)
        self.assertEqual(
            len(common.EXPANDED_SCREENSHOT_DIRS),
            len(set(common.EXPANDED_SCREENSHOT_DIRS)))
        # v2.7: showcase/gallery/captures screenshot layouts.
        self.assertIn("showcase/screenshots",
                      common.EXPANDED_SCREENSHOT_DIRS)
        self.assertIn("captures/screenshots",
                      common.EXPANDED_SCREENSHOT_DIRS)
        self.assertEqual(
            len(common.EXPANDED_SCREENSHOT_DIRS),
            len(set(common.EXPANDED_SCREENSHOT_DIRS)))

    def test_expanded_files_mixed_dirs_need_screenshot_name(self):
        listing = [
            {"type": "file", "name": "screenshot-2.png"},
            {"type": "file", "name": "diagram.png"},
            {"type": "file", "name": "icon.png"},
            {"type": "file", "name": "screenshot-1.jpg"},
            {"type": "dir", "name": "screenshot-3.png"},
            {"type": "file", "name": 42},
        ]
        mixed = common._expanded_screenshot_files(
            ".github/images", listing)
        self.assertEqual([f["name"] for f in mixed],
                         ["screenshot-1.jpg", "screenshot-2.png"])
        named = common._expanded_screenshot_files(
            "screenshots", listing)
        self.assertEqual(
            [f["name"] for f in named],
            ["diagram.png", "screenshot-1.jpg", "screenshot-2.png"])

    def test_crawl_thin_topup_after_hard_gaps(self):
        def entry(eid, shots, stars=0):
            return {"id": eid, "name": eid, "version": "1.0",
                    "iconUrl": "https://example.invalid/i.png",
                    "screenshots": shots, "stars": stars,
                    "permissions": ["android.permission.INTERNET"],
                    "history": [{"version": "1.0",
                                 "publishedAt": "2026-12-01"}],
                    "intro": "x" * 50,
                    "apk": {"digest": "sha256:abc",
                            "downloadUrl": "https://x.invalid/a"}}
        results = [
            entry("thin", ["https://example.invalid/old1.png"],
                  stars=9999),
            entry("zero", [], stars=1),
            entry("full", [f"https://example.invalid/{i}.png"
                           for i in range(4)]),
            entry("capped", [], stars=0),
            entry("thin2", ["https://example.invalid/a.png",
                            "https://example.invalid/b.png"]),
        ]
        apps = {e["id"]: {"id": e["id"],
                          "source": {"type": "github",
                                     "repo": f"a/{e['id']}"}}
                for e in results}
        calls = []

        def shots_prober(app, include_standard):
            calls.append((app["id"], include_standard))
            return ["https://example.invalid/old1.png",
                    "https://example.invalid/new2.png",
                    "https://example.invalid/new3.png"]

        summary = crawl.backfill_image_gaps(
            results, apps, {}, cap=3,
            icon_prober=lambda app, std: None,
            screenshot_prober=shots_prober)
        # Hard gaps (zero/capped, despite fewer stars) before thin;
        # cap 3 leaves the second thin entry capped out, and the
        # full entry is never queued.
        # Probes run in parallel; the call set is pinned, not order.
        self.assertEqual(sorted(c[0] for c in calls),
                         ["capped", "thin", "zero"])
        # Thin top-up is expanded-only; zero without retry is too.
        self.assertEqual([c[1] for c in calls],
                         [False, False, False])
        self.assertEqual(summary["filledScreenshots"],
                         ["zero", "capped"])
        self.assertEqual(summary["toppedUpScreenshots"], ["thin"])
        thin = results[0]
        self.assertEqual(len(thin["screenshots"]), 3)  # merged+dedup
        self.assertEqual(summary["screenshotGapCount"], 2)
        self.assertEqual(summary["thinScreenshotCount"], 2)
        self.assertEqual(summary["cappedOut"], ["thin2"])
        self.assertEqual(summary["stillMissingScreenshots"], [])
        self.assertEqual(summary["stillThinScreenshots"],
                         ["thin", "thin2"])
        self.assertEqual(summary["screenshotFillRatePercent"], 100.0)
        before = summary["screenshotCoverageBefore"]
        after = summary["screenshotCoverageAfter"]
        self.assertEqual((before["appsWithScreenshots"],
                          after["appsWithScreenshots"]), (3, 5))
        self.assertEqual(after["percent"], 100.0)
        self.assertTrue(summary["officialSourceOnly"])
        self.assertFalse(summary["mirrorAllowed"])
        self.assertEqual(crawl.GAP_BACKFILL_CAP, 20)  # v2.3 raised

    def test_discover_expanded_fallback_and_thin(self):
        entries = [
            {"id": "zero", "iconUrl": "https://x.invalid/i.png",
             "screenshots": [], "stars": 5,
             "source": {"type": "github", "repo": "a/zero"},
             "packageName": "com.zero"},
            {"id": "thin", "iconUrl": "https://x.invalid/i.png",
             "screenshots": ["https://x.invalid/1.png"], "stars": 99,
             "source": {"type": "github", "repo": "a/thin"},
             "packageName": "com.thin"},
        ]
        with mock.patch.object(
                discover, "probe_screenshots",
                return_value=[]) as standard, \
                mock.patch.object(
                    discover, "probe_expanded_screenshots",
                    return_value=["https://x.invalid/1.png",
                                  "https://x.invalid/2.png"]
                    ) as expanded:
            summary = discover.backfill_discovered_image_gaps(
                entries, screenshot_status=lambda u: "ok")
        # Zero tries standard then expanded; thin expanded only.
        self.assertEqual(standard.call_count, 1)
        self.assertEqual(expanded.call_count, 2)
        self.assertEqual(summary["filledScreenshots"], ["zero"])
        self.assertEqual(summary["toppedUpScreenshots"], ["thin"])
        self.assertEqual(len(entries[1]["screenshots"]), 2)
        self.assertEqual(summary["thinScreenshotCount"], 1)
        self.assertEqual(
            summary["screenshotCoverageAfter"]["percent"], 100.0)
        self.assertEqual(discover.IMAGE_GAP_BACKFILL_CAP, 10)

    def test_fdroid_screenshot_groups_all_locales_tablet(self):
        meta = {"screenshots": {
            "de-DE": {"phone": [{"name": "d1.png"}]},
            "en-US": {"sevenInch": [{"name": "t1.png"}]},
            "zh-CN": {"phone": [{"name": "z1.png"},
                                {"name": "z1.png"}, {"bad": 1}]},
            "fr-FR": {"tenInch": [{"name": "f1.png"}]},
            "junk": "nope",
        }}
        groups = discover.fdroid_screenshot_groups("com.x", meta)
        self.assertEqual(
            [(loc, kind) for loc, kind, _ in groups],
            [("zh-CN", "phone"), ("de-DE", "phone"),
             ("en-US", "sevenInch"), ("fr-FR", "tenInch")])
        self.assertEqual(groups[0][2], [
            "https://f-droid.org/repo/com.x/zh-CN/"
            "phoneScreenshots/z1.png"])
        self.assertIn("/sevenInchScreenshots/t1.png", groups[2][2][0])
        self.assertEqual(discover.fdroid_screenshot_groups(
            "com.x", None), [])
        self.assertEqual(discover.fdroid_screenshot_groups(
            "", meta), [])


class CategoryBackfillReviewTest(unittest.TestCase):
    """v2.2 分类回填效果复盘字段."""

    def entries(self):
        return [
            {"id": "topic", "origin": "auto",
             "category": "自动发现", "name": "Chess",
             "topics": ["chess"], "description": ""},
            {"id": "keyword", "origin": "auto",
             "category": "自动发现", "name": "Foo",
             "description": "a music player"},
            {"id": "ambiguous", "origin": "auto",
             "category": "自动发现", "name": "Bar",
             "description": "a music player and web browser"},
            {"id": "nosignal", "origin": "auto",
             "category": "自动发现", "name": "Baz",
             "description": "does things"},
            {"id": "external", "origin": "auto",
             "downloadPolicy": "external", "category": "官方外链",
             "name": "Chess", "description": "a chess game"},
            {"id": "filed", "origin": "auto", "category": "工具系统",
             "name": "Chess", "description": "a chess game"},
            {"id": "curated", "origin": "curated",
             "category": "自动发现", "name": "Chess",
             "description": "a chess game"},
        ]

    def test_review_arithmetic(self):
        entries = self.entries()
        summary = discover.backfill_discovered_categories(entries)
        self.assertEqual(summary["eligibleCount"], 4)
        self.assertEqual(summary["skipped"], {
            "nonAuto": 1, "external": 1, "alreadyFiled": 1})
        # v6.19.0: ambiguous files by tie-break, no-signal by
        # fallback; nothing stays uncategorized.
        self.assertEqual(summary["filedCount"], 4)
        self.assertEqual(summary["filedPercentOfEligible"], 100.0)
        self.assertEqual(summary["stillPercentOfEligible"], 0.0)
        self.assertEqual(summary["filedBySource"],
                         {"github-topic": 1, "keyword": 1,
                          "keyword-tiebreak": 1, "fallback": 1})
        self.assertEqual(
            summary["filedSharePercentBySource"],
            {"github-topic": 25.0, "keyword": 25.0,
             "keyword-tiebreak": 25.0, "fallback": 25.0})
        details = {d["id"]: d for d in summary["filedDetails"]}
        self.assertEqual(details["topic"]["category"], "游戏")
        self.assertEqual(details["topic"]["margin"], 6)
        self.assertEqual(summary["stillReasons"],
                         {"no-signal": 0, "ambiguous": 0})
        self.assertEqual(summary["ambiguousTopCategories"], {})
        self.assertEqual(summary["stillDetails"], [])
        self.assertEqual(summary["categoryCountsBefore"]["工具系统"],
                         1)
        self.assertEqual(summary["categoryCountsAfter"]["游戏"], 1)
        self.assertEqual(summary["categoryCountDelta"]["影音阅读"], 2)
        self.assertEqual(summary["categoryCountDelta"]["工具系统"], 1)
        # Curated 自动发现 row counts in the list-wide movement.
        self.assertEqual(
            (summary["uncategorizedBefore"],
             summary["uncategorizedAfter"],
             summary["uncategorizedReduction"]), (5, 1, 4))
        self.assertIn("分类回填复盘", summary["text"])
        self.assertTrue(summary["officialSourceOnly"])
        self.assertFalse(summary["mirrorAllowed"])
        # External/curated/already-filed rows untouched;
        # ambiguous tie-breaks to 影音阅读, no-signal falls
        # back to 工具系统 (v6.19.0).
        self.assertEqual(
            [e["category"] for e in entries],
            ["游戏", "影音阅读", "影音阅读", "工具系统", "官方外链",
             "工具系统", "自动发现"])

    def test_review_embedded_in_discovery_quality(self):
        summary = discover.backfill_discovered_categories(
            self.entries())
        summary["fdroidRefiledCount"] = 1
        report = discover.discovery_quality_report(
            [], [], [], [], category_backfill=summary)
        review = report["categoryBackfill"]
        self.assertEqual(review["eligibleCount"], 4)
        self.assertEqual(summary["filedPercentOfEligible"], 100.0)
        self.assertEqual(summary["stillReasons"]["ambiguous"], 0)
        self.assertEqual(review["fdroidRefiledCount"], 1)
        self.assertIn("分类回填复盘", review["text"])
        # No backfill ran -> null, garbage -> null, never raises.
        self.assertIsNone(discover.discovery_quality_report(
            [], [], [], [])["categoryBackfill"])
        self.assertIsNone(discover._category_backfill_review("junk"))

    def test_review_empty(self):
        summary = discover.backfill_discovered_categories([])
        self.assertEqual(summary["eligibleCount"], 0)
        self.assertIsNone(summary["filedPercentOfEligible"])
        self.assertIsNone(summary["uncategorizedPercentBefore"])
        self.assertIn("分类回填复盘", summary["text"])



class ManualSpeedTest(unittest.TestCase):
    """手动实时采集提速: probe cache, manual cap, deferred images."""

    def test_probe_cache_ttl_and_dump(self):
        import time as _time
        common.PROBE_CACHE.clear()
        common.probe_cache_put("img:https://x.invalid/a.png",
                               "ok", "ok")
        self.assertEqual(
            common.probe_cache_get("img:https://x.invalid/a.png"),
            "ok")
        # Expired unknown (15min TTL) is dropped, fresh ok kept.
        common.probe_cache_load({
            "img:https://x.invalid/old.png":
                ["unknown", _time.time() - 3600, "unknown"],
            "img:https://x.invalid/fresh.png":
                ["dead", _time.time() - 60, "dead"],
            "garbage": "nope",
            "img:https://x.invalid/bad.png": ["ok", "soon", "ok"],
        })
        self.assertIsNone(
            common.probe_cache_get("img:https://x.invalid/old.png"))
        self.assertEqual(
            common.probe_cache_get("img:https://x.invalid/fresh.png"),
            "dead")
        dumped = common.probe_cache_dump()
        self.assertIn("img:https://x.invalid/a.png", dumped)
        self.assertNotIn("img:https://x.invalid/old.png", dumped)
        common.PROBE_CACHE.clear()

    def test_manual_max_add_env(self):
        # Scheduled runs never set the env: cap stays 600.
        with mock.patch.dict(os.environ, {}, clear=False):
            os.environ.pop("DISCOVERY_MAX_ADD", None)
            self.assertEqual(discover.max_add_per_run(), 600)
        for raw, expected in (("550", 550), ("", 600), ("junk", 600),
                              ("9999", discover.MAX_ADD_MANUAL_CEILING),
                              ("0", 1), ("-5", 1)):
            with mock.patch.dict(os.environ,
                                 {"DISCOVERY_MAX_ADD": raw}):
                self.assertEqual(discover.max_add_per_run(), expected,
                                 raw)

    def test_enrich_fdroid_images_pops_private_fields(self):
        entry = {"id": "auto-fd-x", "iconUrl": None, "screenshots": [],
                 "_fdroidIconCandidates": ["https://x.invalid/i.png"],
                 "_fdroidScreenshotGroups":
                     [["https://x.invalid/1.png"]]}
        with mock.patch.object(discover, "verify_image",
                               return_value=True), \
                mock.patch.object(discover, "verify_screenshot",
                                  return_value=True):
            discover.enrich_fdroid_images(entry)
        self.assertEqual(entry["iconUrl"], "https://x.invalid/i.png")
        self.assertEqual(entry["screenshots"],
                         ["https://x.invalid/1.png"])
        self.assertNotIn("_fdroidIconCandidates", entry)
        self.assertNotIn("_fdroidScreenshotGroups", entry)

    def test_probe_screenshots_reuses_identical_previous(self):
        shots = ["https://x.invalid/1.png", "https://x.invalid/2.png"]
        app = {"screenshots": list(shots),
               "source": {"type": "fdroid", "package": "com.x"},
               "packageName": "com.x"}
        previous = {"screenshots": list(shots)}
        with mock.patch.object(
                crawl, "filter_screenshots",
                side_effect=AssertionError("must not re-probe")):
            self.assertEqual(
                crawl.probe_screenshots(app, previous), shots)

    def test_crawl_priority_new_first_and_rotates(self):
        apps = [{"id": x} for x in "abcde"]
        prev = {"a": {}, "b": {}, "c": {}}
        ordered, new = crawl.crawl_priority(apps, prev, rotate=1)
        self.assertEqual(new, ["d", "e"])
        self.assertEqual([a["id"] for a in ordered],
                         ["d", "e", "b", "c", "a"])
        ordered, new = crawl.crawl_priority(apps, prev)
        self.assertEqual([a["id"] for a in ordered],
                         ["d", "e", "a", "b", "c"])

    def test_crawl_budget_seconds(self):
        self.assertEqual(crawl.crawl_budget_seconds({}), 2400.0)
        self.assertEqual(crawl.crawl_budget_seconds(
            {"CRAWL_BUDGET_MINUTES": "2"}), 120.0)
        self.assertEqual(crawl.crawl_budget_seconds(
            {"CRAWL_BUDGET_MINUTES": "junk"}), 2400.0)
        self.assertEqual(crawl.crawl_budget_seconds(
            {"CRAWL_BUDGET_MINUTES": "0"}), 60.0)


if __name__ == "__main__":
    unittest.main(verbosity=2)
