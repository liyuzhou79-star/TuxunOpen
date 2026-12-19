#!/usr/bin/env python3
"""TuxunOpen catalog crawler.

Reads the curated app list in catalog/apps.json and, for each app, asks the
official source for its latest release:

- GitHub apps: GET /repos/{owner}/{repo}/releases (official REST API,
  ETag conditional requests, token from GITHUB_TOKEN when available). One
  list call yields both the latest stable release and the version history.
- F-Droid apps: GET https://f-droid.org/api/v1/packages/{package}; the
  package list doubles as the version history.

Each entry also carries a `history` array (up to 5 recent versions with
trimmed notes and APK name/size/downloadUrl/digest when available) and a
`permissions` list of plain android.permission.* names (the app translates
them for display); older app builds simply ignore the unknown fields.
Permissions come only from official sources: the F-Droid index-v2 package
manifest, or the project's own AndroidManifest.xml in its GitHub repo.
When neither is reliably available the list stays empty — never guessed.
Top-level catalog meta carries counts by origin/downloadPolicy/category
next to generatedAt/appCount, plus an `authors` summary (name, app count,
total stars) aggregated over the catalog. Card intros are cleaned plain
text: markdown, links and emoji spam stripped, length capped, with the
description's first sentence as fallback. Release notes keep their
markdown structure but lose badges/images and are length-capped. Every
entry carries a `quality` score (0-100, see quality_score) rating how
complete its catalog record is, plus a `gaps` list naming every
component (icon/screenshots/permissions/history/digest/intro) that
is missing or too thin to use, so what still needs backfilling is
explicit instead of inferred from the score; top-level meta carries
`gapCounts` over the catalog. The written catalog is size-trimmed:
release notes capped at RELEASE_NOTES_LIMIT, history notes at
HISTORY_NOTES_LIMIT (all the detail page ever shows), and null-valued
fields dropped recursively (absent == null for every reader; empty
strings/lists/false/0 are real values and stay). Entries sharing a
packageName are
deduped to one (curated, then developer-signed in-store, wins); dropped
duplicates are reported as warnings, never silently listed twice.
Every entry also carries `stale` (true only when its latest release
date is provably older than 365 days; dateless F-Droid/Tor entries are
never guessed stale) and `featured`: the top FEATURED_LIMIT eligible
apps by quality+stars+activity bonus (ACTIVITY_BONUS; unknown
activity is neutral and eligibility thresholds are unchanged; every
entry also carries `activityBonus`/`sortScore` ranking signals, half
the slots reserved for curated, half for
auto-discovered, leftovers filled from either; stale and external-only
listings are never featured). Catalog health feeds the featured row
(v1.7): every entry carries healthScore / healthPenalty / healthFlags
from mark_entry_health (provable faults only -- dead/missing links,
bad APK size flags, bad screenshots; unknown answers and mere gaps
never penalized), a dead or missing download link blocks featured
outright, and the rest of the penalty is subtracted from the ranking
score (stamped as `featuredScore`; `sortScore`, the list/search
ranking signal discovery also uses, subtracts the scaled penalty
HEALTH_SORT_WEIGHT x healthPenalty since v1.8, stamped next to
baseSortScore / healthSortPenalty and summarized top-level as
`healthSort`). Top-level meta carries featuredCount /
staleCount next to the other counts, a `changelog` (added / removed /
updated app ids versus the previous catalog; "updated" means the
version or APK download stamp moved, not a star-count wiggle), and a
`downloadHealth` summary: in-store APKs flagged apk-size-zero /
apk-size-huge / apk-size-unknown / missing-download-url (also stamped
per entry as `downloadFlags`; external-only listings carry no APK by
design and are never flagged), plus digest coverage overall and by
source type. Health flags report, never remove: a flagged app stays
listed until a human decides otherwise.

After the per-app crawl, a gap-targeted second pass
(backfill_image_gaps) spends its probe budget only on entries whose
completeness_gaps still name icon/screenshots — persistent gaps from
the previous catalog first, capped per run — trying expanded official
paths the first pass does not (extra locales, docs/screenshots-style
repo folders, tablet screenshot trees). An icon/screenshot URL kept
from the previous catalog is re-verified when the app's version
moved; a definitively dead URL (404/gone/non-image) is dropped and
re-probed instead of being carried forever, while an unknown answer
keeps it. The pass reports a top-level `gapBackfill` summary.
External-only listings get `externalFlags` (stale, missing
source/version/date/history, or license-now-allowed = promotable
candidate; crawl.py only flags, discover.py does the promotion check
against the real release/APK) plus a top-level `externalHealth`
summary, and `changelogSummary` condenses the changelog into counts
plus one plain-text line for the app's refresh prompt. Every entry
also carries an `activity` signal (releases in the last 90 days,
days since the latest release, and a plain activity level; dateless
sources report unknown, never a guessed zero) with a top-level
`activity` level tally, and a top-level `duplicates` report: dropped
same-package copies plus same-name-different-source groups that stay
listed for a human to judge. Screenshots are quality-filtered at
intake: an image whose provable dimensions are too small or whose
aspect ratio is not screenshot-like (square icon, banner, panorama)
is dropped; unknown dimensions never drop a verified screenshot. A
top-level `screenshotQuality` report aggregates the probed
dimensions of every listed screenshot (status/orientation/ratio
buckets, size summaries, provably bad rows listed for review;
report only, nothing dropped there, unknown never counted bad),
and `duplicates.confirmationChecklist` lists every duplicate group
as a pending human-confirmation item with the checks to run. A
top-level `linkHealth` patrol re-checks every icon / screenshot /
in-store download / external source link (HEAD only for non-images,
the APK body is never fetched; dead only on proof, unknown never
counted dead, missing counted separately; report only, nothing
dropped), and a top-level `catalogHealth` condenses completeness /
freshness / links / integrity into one 0-100 total with the weak
component named (unprovable components score null and their weight
is redistributed, never a guessed 0 or 100) plus a `featured`
sub-report on the showcased row's health. Every dead/missing link
carries a `repairSuggestion` (action / priority / plain text /
autoFixable / targetField, flattened into linkHealth.repairSuggestions
and stamped per entry as `linkRepairSuggestions`): advice to
re-resolve from the official source or, for a dead source link, for a
human to verify the project moved -- never a guessed replacement URL
and never a mirror. Each suggestion carries an `autoExecution`
report (eligible / queued-next-run vs manual-required / executor /
official-source only / mirrorAllowed false) and
linkHealth.repairAutoExecution summarizes the queue; the patrol
queues, the next run's gap-backfill / official-release re-check
executes, and nothing is reported as executed before it happens.
The next run then closes the loop (v1.9): `repairClosure`
(top-level and linkHealth.repairClosure, summarized in
repairAutoExecution.closureOfPreviousQueue and stamped per entry
as linkRepairClosure) judges every previous suggestion resolved /
still-open / inconclusive (unknown is never repaired) /
entry-removed / no-longer-applicable, with resolution rates over
provable outcomes only and newly appeared repairs named. The
catalog health total is remembered across runs as `healthTrend`
(top-level and catalogHealth.trend): one point per run carried in
the previous catalog, capped, with deltas, direction, component
deltas and a sparkline; a pre-trend catalogHealth score seeds the
history. Both are report-only and change no gate. Top-level
`coverage` (v2.0, catalog_coverage_report, mirrored in
discover.py) is the catalog scale/coverage report for the app's
coverage page: totals by origin/policy/category/source/license,
per-field coverage percents (digest over in-store apps only),
quality distribution and APK-size stats. Report only, like the
rest: it gates nothing and mirrors nothing.

Icons and screenshots come only from official sources (the project's own
fastlane/metadata image trees in en-US/zh-CN/zh-Hans, its .github
screenshots, or launcher icons in its repo, or the F-Droid repo image
tree for the same package) and are only recorded after the URL is verified
to serve a real image. Apps missing an icon or screenshots are backfilled
on every run until found; once found, the previous entry's verified URLs
are kept instead of re-probing.

Writes catalog/catalog.json. Previous entries are kept when a source is
temporarily unreachable or answers 304 Not Modified, so one bad run never
empties the store. Only apps on the curated/discovered lists are ever
included; nothing is scraped from third-party stores.
"""

import base64
import html
import json
import math
import os
import re
import statistics
import sys
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
APPS_FILE = ROOT / "catalog" / "apps.json"
DISCOVERED_FILE = ROOT / "catalog" / "discovered.json"
CATALOG_FILE = ROOT / "catalog" / "catalog.json"
ETAG_FILE = ROOT / "catalog" / "etags.json"

USER_AGENT = "TuxunOpen-Catalog/0.1 (+https://github.com/liyuzhou79-star/TuxunOpen)"

# SPDX id -> full license name shown to users (never just the abbreviation).
LICENSE_NAMES = {
    "MIT": "MIT License",
    "Apache-2.0": "Apache License 2.0",
    "GPL-2.0": "GNU General Public License v2.0",
    "GPL-2.0-only": "GNU General Public License v2.0",
    "GPL-2.0-or-later": "GNU General Public License v2.0 or later",
    "GPL-3.0": "GNU General Public License v3.0",
    "GPL-3.0-only": "GNU General Public License v3.0",
    "GPL-3.0-or-later": "GNU General Public License v3.0 or later",
    "LGPL-2.1": "GNU Lesser General Public License v2.1",
    "LGPL-2.1-only": "GNU Lesser General Public License v2.1",
    "LGPL-2.1-or-later": "GNU Lesser General Public License v2.1 or later",
    "LGPL-3.0": "GNU Lesser General Public License v3.0",
    "LGPL-3.0-only": "GNU Lesser General Public License v3.0",
    "LGPL-3.0-or-later": "GNU Lesser General Public License v3.0 or later",
    "AGPL-3.0": "GNU Affero General Public License v3.0",
    "AGPL-3.0-only": "GNU Affero General Public License v3.0",
    "AGPL-3.0-or-later": "GNU Affero General Public License v3.0 or later",
    "MPL-2.0": "Mozilla Public License 2.0",
    "BSD-2-Clause": "BSD 2-Clause License",
    "BSD-3-Clause": "BSD 3-Clause License",
    "EPL-1.0": "Eclipse Public License 1.0",
    "EPL-2.0": "Eclipse Public License 2.0",
    "EUPL-1.1": "European Union Public Licence 1.1",
    "EUPL-1.2": "European Union Public Licence 1.2",
    "ISC": "ISC License",
    "Zlib": "zlib License",
    "Unlicense": "The Unlicense",
    "CC0-1.0": "Creative Commons Zero v1.0 Universal",
}


def http_get_json(url, etag=None, token=None):
    """Return (status, parsed_json_or_None, new_etag)."""
    req = urllib.request.Request(url)
    req.add_header("User-Agent", USER_AGENT)
    req.add_header("Accept", "application/vnd.github+json")
    if etag:
        req.add_header("If-None-Match", etag)
    if token:
        req.add_header("Authorization", f"Bearer {token}")
    try:
        with urllib.request.urlopen(req, timeout=30) as resp:
            body = resp.read().decode("utf-8", "replace")
            return resp.status, json.loads(body), resp.headers.get("ETag")
    except urllib.error.HTTPError as e:
        if e.code == 304:
            return 304, None, etag
        raise


PERMISSIONS_LIMIT = 50
PERMISSION_RE = re.compile(r"^[A-Za-z][\w]*(?:\.[\w]+)+$")
MANIFEST_PATHS = [
    "app/src/main/AndroidManifest.xml",
    "android/app/src/main/AndroidManifest.xml",
    "src/main/AndroidManifest.xml",
]
FDROID_INDEX_URL = "https://f-droid.org/repo/index-v2.json"


def normalize_permissions(raw):
    """Deduped, capped list of plain permission names.

    Accepts strings or F-Droid index dicts ({"name": ...}). Anything that
    is not a plausible dotted permission name is dropped, never repaired
    into a guess. Order is the source's order."""
    out, seen = [], set()
    if not isinstance(raw, (list, tuple)):
        return out
    for item in raw:
        name = item.get("name") if isinstance(item, dict) else item
        if not isinstance(name, str):
            continue
        name = name.strip()
        if len(name) > 128 or not PERMISSION_RE.match(name):
            continue
        if name in seen:
            continue
        seen.add(name)
        out.append(name)
        if len(out) >= PERMISSIONS_LIMIT:
            break
    return out


def parse_manifest_permissions(text):
    """uses-permission names from a real AndroidManifest.xml, or None
    when the text is not a manifest at all (so callers can tell 'manifest
    found, declares none' apart from 'no manifest found')."""
    if not text or "<manifest" not in text:
        return None
    names = []
    for tag in re.findall(
            r"<uses-permission(?:-sdk-23)?\b[^>]*>", text):
        m = re.search(r'android:name\s*=\s*"([^"]+)"', tag)
        if m:
            names.append(m.group(1))
    return normalize_permissions(names)


def fetch_github_permissions(repo, token):
    """Permissions from the project's own manifest in its repo, else
    None. Token-gated like star counts: without one, a local run keeps
    its small rate budget for releases and permissions backfill later."""
    if not token or not repo:
        return None
    for path in MANIFEST_PATHS:
        try:
            _, data, _ = http_get_json(
                f"https://api.github.com/repos/{repo}/contents/{path}",
                None, token)
        except Exception:
            continue
        if not isinstance(data, dict) \
                or data.get("encoding") != "base64" \
                or not data.get("content"):
            continue
        text = base64.b64decode(data["content"]).decode(
            "utf-8", "replace")
        perms = parse_manifest_permissions(text)
        if perms is not None:
            return perms
    return None


def fdroid_index_permissions(index):
    """{package: permissions} from an F-Droid index-v2 document: the
    highest-versionCode version's manifest usesPermission lists."""
    out = {}
    for pkg, info in (index or {}).get("packages", {}).items():
        best, best_code = None, -1
        for version in (info.get("versions") or {}).values():
            manifest = (version or {}).get("manifest") or {}
            code = manifest.get("versionCode") or 0
            if code >= best_code:
                best, best_code = manifest, code
        if best is None:
            continue
        out[pkg] = normalize_permissions(
            list(best.get("usesPermission") or [])
            + list(best.get("usesPermissionSdk23") or []))
    return out


def fetch_fdroid_permissions(etags):
    """One index-v2 fetch per run (ETag-cached); None on 304/failure so
    callers keep whatever permissions they already have."""
    try:
        status, index, etag = http_get_json(
            FDROID_INDEX_URL, etags.get(FDROID_INDEX_URL))
    except Exception:
        return None
    if status == 304 or not index:
        return None
    if etag:
        etags[FDROID_INDEX_URL] = etag
    return fdroid_index_permissions(index)


def backfill_permissions(results, apps_by_id, previous, etags, token):
    """Fill/refresh entry["permissions"] from official sources only.

    Fetches when the previous catalog had no permissions field for the
    app yet (first rollout / new app), its version changed since, or
    the list is still empty — like icon/screenshot backfill, an empty
    list keeps retrying on later runs instead of sticking forever after
    one failed fetch. Failures keep the existing list (possibly empty)
    — permissions are never fabricated."""
    fdroid_perms = ...  # sentinel: index not fetched yet this run
    for entry in results:
        entry["permissions"] = normalize_permissions(
            entry.get("permissions"))
        app = apps_by_id.get(entry["id"]) or {}
        prev = previous.get(entry["id"])
        need = prev is None or "permissions" not in prev \
            or not entry["permissions"] \
            or (entry.get("version") or "") != (prev.get("version") or "")
        if not need:
            continue
        source = app.get("source") or entry.get("source") or {}
        fetched = None
        if source.get("type") == "github":
            fetched = fetch_github_permissions(source.get("repo"), token)
        elif source.get("type") == "fdroid":
            if fdroid_perms is ...:
                fdroid_perms = fetch_fdroid_permissions(etags)
            if fdroid_perms is not None:
                fetched = fdroid_perms.get(
                    source.get("package") or entry.get("packageName"))
        # tor / unknown sources have no official manifest feed: stay [].
        if fetched is not None:
            entry["permissions"] = normalize_permissions(fetched)


def catalog_counts(results):
    """Top-level meta: how many apps by origin, download policy and
    category (sorted keys, so diffs stay stable run to run)."""
    def count(key, default):
        tally = {}
        for entry in results:
            value = entry.get(key) or default
            tally[value] = tally.get(value, 0) + 1
        return dict(sorted(tally.items()))
    return {
        "countsByOrigin": count("origin", "curated"),
        "countsByPolicy": count("downloadPolicy", "in-store"),
        "countsByCategory": count("category", "未分类"),
    }


def author_summary(results):
    """Top-level `authors`: one row per author (name, app count, total
    stars), most apps first, then most stars, then name. Author names
    differing only by case are one author (GitHub logins are
    case-insensitive); the first spelling seen is displayed. Missing or
    non-integer star counts contribute 0, never a guess."""
    tally = {}
    for entry in results:
        author = entry.get("author")
        name = author.strip() if isinstance(author, str) else ""
        if not name:
            continue
        row = tally.setdefault(
            name.casefold(),
            {"name": name, "count": 0, "totalStars": 0})
        row["count"] += 1
        stars = entry.get("stars")
        if isinstance(stars, int) and not isinstance(stars, bool) \
                and stars > 0:
            row["totalStars"] += stars
    return sorted(
        tally.values(),
        key=lambda r: (-r["count"], -r["totalStars"],
                       r["name"].casefold()))


def _has_icon(entry):
    return isinstance(entry.get("iconUrl"), str) \
        and bool(entry["iconUrl"].strip())


def _valid_screenshots(entry):
    raw = entry.get("screenshots") if isinstance(entry, dict) else None
    return [s for s in raw if isinstance(s, str) and s.strip()] \
        if isinstance(raw, (list, tuple)) else []


def _history_entries(entry):
    history = entry.get("history")
    return [h for h in history if isinstance(h, dict)] \
        if isinstance(history, (list, tuple)) else []


def _digest_satisfied(entry):
    """External-only listings have no in-store APK by design, so the
    digest component counts as satisfied for them (quality_score and
    completeness_gaps share this, so the two can never disagree)."""
    apk = entry.get("apk")
    digest = apk.get("digest") if isinstance(apk, dict) else None
    return entry.get("downloadPolicy") == "external" or (
        isinstance(digest, str) and bool(digest.strip()))


def _intro_len(entry):
    intro = entry.get("intro")
    return len(intro.strip()) if isinstance(intro, str) else 0


def quality_score(entry):
    """Catalog-record completeness, 0-100. Weights: icon 20,
    screenshots 20 (5 each, up to 4), permissions 15 (non-empty list;
    an empty list is what the detail page shows as "not known yet"),
    history 15 (up to 10 for 5 versions, up to 5 for entries carrying
    notes or a date), APK digest 15, intro 15 (by length). External-
    only listings have no in-store APK by design, so their digest
    component counts as satisfied instead of punishing the policy.
    Pure function of the entry; missing/garbage fields score 0 for
    their component, never raise."""
    score = 0.0
    if _has_icon(entry):
        score += 20
    score += 5 * min(len(_valid_screenshots(entry)), 4)
    if normalize_permissions(entry.get("permissions")):
        score += 15
    history = _history_entries(entry)
    if history:
        score += 10 * min(len(history), HISTORY_LIMIT) / HISTORY_LIMIT
        documented = sum(1 for h in history
                         if (h.get("notes") or "").strip()
                         or h.get("publishedAt"))
        score += 5 * documented / len(history)
    if _digest_satisfied(entry):
        score += 15
    intro_len = _intro_len(entry)
    if intro_len >= 40:
        score += 15
    elif intro_len >= 20:
        score += 12
    elif intro_len >= 10:
        score += 8
    elif intro_len >= 4:
        score += 4
    return int(round(min(100.0, max(0.0, score))))


GAP_NAMES = ("icon", "screenshots", "permissions", "history",
             "digest", "intro")
# A gap means "missing or too thin to use", not "short of full
# quality points": quality_score already grades the in-between (3
# screenshots, a 30-char intro, 4 versions are all fine records),
# while gaps is the actionable backfill list — the same components
# quality_score rates, at their floor. An intro under this length
# says nothing on a card; history with no documented entry (no
# notes and no date on any version — the F-Droid/Tor shape) tells
# the reader nothing about what changed.
GAP_INTRO_MIN = 10


def completeness_gaps(entry):
    """Which catalog-record components are still missing, in
    GAP_NAMES order: no icon, no screenshots, no permissions, no
    documented history, no APK digest (external-only exempt, as in
    quality_score), or an intro under GAP_INTRO_MIN chars. Pure
    function of the entry like quality_score; missing/garbage
    fields are gaps, never an exception."""
    gaps = []
    if not _has_icon(entry):
        gaps.append("icon")
    if not _valid_screenshots(entry):
        gaps.append("screenshots")
    if not normalize_permissions(entry.get("permissions")):
        gaps.append("permissions")
    history = _history_entries(entry)
    if not any((isinstance(h.get("notes"), str)
                and h["notes"].strip()) or h.get("publishedAt")
               for h in history):
        gaps.append("history")
    if not _digest_satisfied(entry):
        gaps.append("digest")
    if _intro_len(entry) < GAP_INTRO_MIN:
        gaps.append("intro")
    return gaps


def mark_gaps(results):
    """Stamp entry["gaps"] on every entry; return top-level
    `gapCounts` (every GAP_NAMES key present, 0 included, so the
    meta shape is stable run to run)."""
    counts = {name: 0 for name in GAP_NAMES}
    for entry in results:
        entry["gaps"] = completeness_gaps(entry)
        for gap in entry["gaps"]:
            counts[gap] += 1
    return counts


def strip_nulls(value):
    """Copy with null-valued dict fields dropped, recursively.
    Absent and null mean the same to every catalog reader (the app
    parses with opt* accessors; this crawler reads its own previous
    catalog with .get), so the nulls are pure bytes. Only None is
    dropped: "", [], False and 0 are real values. List elements are
    never dropped — their positions carry meaning."""
    if isinstance(value, dict):
        return {k: strip_nulls(v) for k, v in value.items()
                if v is not None}
    if isinstance(value, list):
        return [strip_nulls(v) for v in value]
    return value


def _dedupe_rank(entry):
    """Which copy of a duplicated packageName survives: curated beats
    auto-discovered, in-store beats external-only, developer-signed
    sources (GitHub/Tor official) beat F-Droid builds; then the more
    complete record, then more stars. Higher is kept."""
    source_type = (entry.get("source") or {}).get("type")
    stars = entry.get("stars")
    return (
        1 if entry.get("origin") == "curated" else 0,
        0 if entry.get("downloadPolicy") == "external" else 1,
        1 if source_type in ("github", "tor") else 0,
        quality_score(entry),
        stars if isinstance(stars, int)
        and not isinstance(stars, bool) else 0,
    )


def dedupe_results(results):
    """One entry per packageName. Returns (kept, dropped) where
    dropped is [(entry, kept_entry)] for reporting. The winner keeps
    the first occurrence's slot so catalog order stays stable.
    Entries without a packageName are never deduped — sameness cannot
    be proven for them. Package names compare exactly (Android names
    are case-sensitive), whitespace aside."""
    kept, dropped, slot = [], [], {}
    for entry in results:
        pkg = entry.get("packageName")
        pkg = pkg.strip() if isinstance(pkg, str) else ""
        if not pkg:
            kept.append(entry)
            continue
        if pkg not in slot:
            slot[pkg] = len(kept)
            kept.append(entry)
            continue
        incumbent = kept[slot[pkg]]
        if _dedupe_rank(entry) > _dedupe_rank(incumbent):
            kept[slot[pkg]] = entry
            dropped.append((incumbent, entry))
        else:
            dropped.append((entry, incumbent))
    return kept, dropped


STALE_DAYS = 365
FEATURED_LIMIT = 12
FEATURED_MIN_QUALITY = 60


def parse_published_at(value):
    """Aware datetime from an ISO release date, or None. Accepts the
    GitHub `...Z` form, offset forms, and bare dates; anything else
    is unknown, never guessed."""
    if not isinstance(value, str) or not value.strip():
        return None
    text = value.strip()
    try:
        parsed = datetime.fromisoformat(text.replace("Z", "+00:00"))
    except ValueError:
        return None
    if parsed.tzinfo is None:
        parsed = parsed.replace(tzinfo=timezone.utc)
    return parsed


def entry_published_at(entry):
    """Newest provable release date: the entry's own publishedAt, else
    the newest dated history entry (external/legacy rows)."""
    dates = [parse_published_at(entry.get("publishedAt"))]
    dates += [parse_published_at(h.get("publishedAt"))
              for h in entry.get("history") or []
              if isinstance(h, dict)]
    known = [d for d in dates if d is not None]
    return max(known) if known else None


def is_stale(entry, now=None):
    """True only when the latest release is provably older than
    STALE_DAYS. Dateless entries (F-Droid/Tor report no date) and
    future dates are not stale — absence of a date proves nothing."""
    published = entry_published_at(entry)
    if published is None:
        return False
    now = now or datetime.now(timezone.utc)
    return now - published > timedelta(days=STALE_DAYS)


def mark_stale(results, now=None):
    """Set entry["stale"] on every entry; returns the stale count."""
    now = now or datetime.now(timezone.utc)
    count = 0
    for entry in results:
        entry["stale"] = is_stale(entry, now)
        count += entry["stale"]
    return count


ACTIVITY_WINDOW_DAYS = 90
ACTIVITY_LEVELS = ("very-active", "active", "quiet", "dormant",
                   "stale", "unknown")
ACTIVITY_LEVEL_LABELS = {
    "very-active": "非常活跃", "active": "活跃", "quiet": "较少更新",
    "dormant": "久未更新", "stale": "长期未更新", "unknown": "未知",
}


def _release_dates(entry):
    """Provable release instants, newest first, deduplicated (the
    latest release appears as both publishedAt and history[0])."""
    dates = {parse_published_at(entry.get("publishedAt"))}
    dates.update(parse_published_at(h.get("publishedAt"))
                 for h in _history_entries(entry))
    return sorted((d for d in dates if d is not None), reverse=True)


def activity_signal(entry, now=None):
    """Activity signal from provable release dates only.

    releases90d counts dated releases (publishedAt + history) inside
    the last ACTIVITY_WINDOW_DAYS; history is capped, so when the
    whole dated sample sits inside the window the count is a floor,
    flagged releases90dIsMinimum. No dated release at all (F-Droid /
    Tor report no dates) means releases90d/daysSinceRelease are None
    and the level is "unknown" — never a guessed zero. Future-dated
    releases prove nothing yet and are ignored."""
    now = now or datetime.now(timezone.utc)
    dates = [d for d in _release_dates(entry) if d <= now]
    if not dates:
        level = "unknown"
        return {"releases90d": None, "releases90dIsMinimum": False,
                "daysSinceRelease": None, "level": level,
                "levelLabel": ACTIVITY_LEVEL_LABELS[level],
                "windowDays": ACTIVITY_WINDOW_DAYS,
                "datedReleases": 0}
    days_since = (now - dates[0]).days
    in_window = sum(1 for d in dates
                    if now - d <= timedelta(days=ACTIVITY_WINDOW_DAYS))
    if in_window >= 4:
        level = "very-active"
    elif in_window >= 2 or days_since <= 30:
        level = "active"
    elif days_since <= 180:
        level = "quiet"
    elif days_since <= STALE_DAYS:
        level = "dormant"
    else:
        level = "stale"
    return {
        "releases90d": in_window,
        # Sample may be truncated by the history cap: every dated
        # release we can see is in-window and the sample is full.
        "releases90dIsMinimum": bool(
            in_window == len(dates)
            and len(_history_entries(entry)) >= HISTORY_LIMIT),
        "daysSinceRelease": days_since,
        "level": level,
        "levelLabel": ACTIVITY_LEVEL_LABELS[level],
        "windowDays": ACTIVITY_WINDOW_DAYS,
        "datedReleases": len(dates),
    }



# Activity as a ranking signal (v1.5): a bounded bonus on top of the
# existing quality/star score, so a recently-maintained app outranks
# an equally complete dormant one. Unknown (dateless F-Droid/Tor) is
# neutral 0 -- the same never-guess rule as the signal itself -- so a
# source that publishes no dates is not punished. The bonus only
# re-orders entries; every gate and eligibility threshold is unchanged.
ACTIVITY_BONUS = {"very-active": 10, "active": 7, "quiet": 3,
                  "dormant": 0, "stale": 0, "unknown": 0}
ACTIVITY_BONUS_MAX = max(ACTIVITY_BONUS.values())


def activity_bonus(entry, now=None):
    """Ranking bonus from the stamped activity level, recomputed from
    provable release dates when no valid stamp is present."""
    if not isinstance(entry, dict):
        return 0
    activity = entry.get("activity")
    level = activity.get("level") if isinstance(activity, dict) else None
    if level not in ACTIVITY_BONUS:
        level = activity_signal(entry, now)["level"]
    return ACTIVITY_BONUS[level]


def mark_activity(results, now=None):
    """Stamp entry["activity"] on every entry; return the top-level
    `activity` tally (every level present, 0 included)."""
    now = now or datetime.now(timezone.utc)
    counts = {level: 0 for level in ACTIVITY_LEVELS}
    for entry in results:
        entry["activity"] = activity_signal(entry, now)
        counts[entry["activity"]["level"]] += 1
    return {"windowDays": ACTIVITY_WINDOW_DAYS, "levels": counts,
            "unknownCount": counts["unknown"],
            "bonusByLevel": dict(ACTIVITY_BONUS),
            "maxBonus": ACTIVITY_BONUS_MAX}


def _normalized_name(entry):
    """Name key for duplicate detection: case/punctuation/space
    differences do not make two listings different apps."""
    name = entry.get("name")
    if not isinstance(name, str):
        return ""
    return re.sub(r"[^0-9a-z\u4e00-\u9fff]+", "", name.casefold())


def _duplicate_ref(entry):
    """One duplicate-group member, with the version/stars/activity a
    human needs to judge the group without opening the catalog."""
    source = entry.get("source") or {}
    activity = entry.get("activity")
    return {
        "id": entry.get("id"), "name": entry.get("name"),
        "packageName": entry.get("packageName"),
        "origin": entry.get("origin"),
        "downloadPolicy": entry.get("downloadPolicy"),
        "sourceType": source.get("type"),
        "source": source.get("repo") or source.get("package"),
        "version": entry.get("version"),
        "stars": entry.get("stars"),
        "activityLevel": activity.get("level")
        if isinstance(activity, dict) else None,
    }


DUPLICATE_CONFIRM_CHECKS = (
    "核对包名是否同一应用", "核对签名证书指纹",
    "核对官方仓库/来源", "核对许可证")


def _same_name_checklist_items(same_name):
    items = []
    for group in same_name:
        items.append({
            "kind": "same-name-different-source",
            "key": group["normalizedName"],
            "name": group.get("name"),
            "packageNames": sorted({
                e.get("packageName") for e in group["entries"]
                if e.get("packageName")}),
            "status": "pending",
            "action": "同名但包名/来源不同，全部保留上架；确认是 "
                      "fork/改名还是不同应用，再决定是否下架或改名区分",
            "entries": group["entries"],
            "entryCount": len(group["entries"]),
            "differingFields": group.get("differingFields", []),
            "checks": list(DUPLICATE_CONFIRM_CHECKS),
        })
    return items


def duplicate_report(kept, dropped):
    """Top-level `duplicates` report. samePackage: copies dropped by
    dedupe_results, grouped by packageName with the survivor named.
    sameNameDifferentSource: kept entries sharing a normalized name
    but differing in packageName or source — possible forks/renames
    a human should judge; report only, never auto-dropped (same-name
    different apps are legitimate)."""
    by_package = {}
    for entry, kept_entry in dropped:
        pkg = (entry.get("packageName") or "").strip()
        group = by_package.setdefault(pkg, {
            "packageName": pkg, "kept": _duplicate_ref(kept_entry),
            "dropped": []})
        group["dropped"].append(_duplicate_ref(entry))
    by_name = {}
    for entry in kept:
        key = _normalized_name(entry)
        if key:
            by_name.setdefault(key, []).append(entry)
    same_name = []
    for key in sorted(by_name):
        entries = by_name[key]
        if len(entries) < 2:
            continue
        packages = {(e.get("packageName") or "").strip()
                    for e in entries}
        sources = {(_duplicate_ref(e)["sourceType"],
                    _duplicate_ref(e)["source"]) for e in entries}
        if len(packages) > 1 or len(sources) > 1:
            differing = []
            if len(packages) > 1:
                differing.append("packageName")
            if len(sources) > 1:
                differing.append("source")
            same_name.append({
                "normalizedName": key,
                "name": entries[0].get("name"),
                "entries": [_duplicate_ref(e) for e in entries],
                "entryCount": len(entries),
                "differingFields": differing,
            })
    same_package = [by_package[pkg] for pkg in sorted(by_package)]
    for group in same_package:
        group["droppedCount"] = len(group["dropped"])
    checklist = duplicate_confirmation_checklist(same_package, same_name)
    return {
        "samePackage": same_package,
        "samePackageDroppedCount": len(dropped),
        "sameNameDifferentSource": same_name,
        "sameNameGroupCount": len(same_name),
        "confirmationChecklist": checklist,
        "confirmationPendingCount": len(checklist),
    }


def duplicate_confirmation_checklist(same_package, same_name):
    """重复组人工确认清单: every duplicate group as one pending item
    with what already happened, what a human should confirm, and the
    checks to run. Report only -- confirming (or not) never drops or
    restores a listing by itself."""
    checklist = []
    for group in same_package:
        kept = group.get("kept") or {}
        checklist.append({
            "kind": "same-package",
            "key": group["packageName"],
            "name": kept.get("name"),
            "packageName": group["packageName"],
            "status": "pending",
            "action": "已自动保留一份上架；确认被丢弃副本确为同一"
                      "应用的重复来源，无误则无需处理",
            "kept": group.get("kept"),
            "dropped": group.get("dropped", []),
            "entryCount": 1 + len(group.get("dropped", [])),
            "checks": list(DUPLICATE_CONFIRM_CHECKS),
        })
    checklist.extend(_same_name_checklist_items(same_name))
    return checklist


def _entry_stars(entry):
    stars = entry.get("stars")
    return stars if isinstance(stars, int) \
        and not isinstance(stars, bool) and stars > 0 else 0


def _entry_quality(entry):
    quality = entry.get("quality")
    if isinstance(quality, (int, float)) \
            and not isinstance(quality, bool):
        return quality
    return quality_score(entry)


def featured_score(entry, now=None):
    """Quality (0-100) plus a log-scaled star bonus (0-25, saturating
    at 100k stars) plus the activity bonus (0-10, ACTIVITY_BONUS),
    so a complete, recently-maintained record beats a famous-but-bare
    or dormant one and neither stars nor activity can swamp record
    quality. Also stamped per entry as `sortScore` for search/list
    sorting by quality+activity."""
    return _entry_quality(entry) + 25.0 * min(
        1.0, math.log10(1 + _entry_stars(entry)) / 5.0) \
        + activity_bonus(entry, now)


def _activity_days_since(entry):
    activity = entry.get("activity")
    days = activity.get("daysSinceRelease") \
        if isinstance(activity, dict) else None
    return days if isinstance(days, int) \
        and not isinstance(days, bool) else 10 ** 9


def _entry_health_penalty(entry):
    """Stamped healthPenalty (mark_entry_health), 0 when absent or
    garbage -- an entry the health pass never saw is not punished."""
    penalty = entry.get("healthPenalty") if isinstance(entry, dict) \
        else None
    return penalty if isinstance(penalty, (int, float)) \
        and not isinstance(penalty, bool) and penalty > 0 else 0


# Health in list/search ranking (v1.8), mirroring discover.py:
# sortScore subtracts HEALTH_SORT_WEIGHT x healthPenalty (a dead
# download link costs 10 of sortScore's ~135 points; featuredScore
# still subtracts the full penalty). No/garbage stamp is neutral.
HEALTH_SORT_WEIGHT = 0.25


def health_sort_penalty(entry):
    """Scaled ranking penalty from the stamped healthPenalty."""
    return round(min(100.0, float(_entry_health_penalty(entry)))
                 * HEALTH_SORT_WEIGHT, 2)


def _health_blocks_featured(entry):
    """True when health keeps an entry out of the featured row: a
    provably dead or missing download link means showcasing it would
    showcase a failed install. Read from the healthFlags stamp, or
    directly from downloadFlags for callers that never ran the
    health pass. Unknown link answers never block."""
    if not isinstance(entry, dict):
        return False
    flags = entry.get("healthFlags")
    flags = set(flags) if isinstance(flags, (list, tuple)) else set()
    if flags & {"dead-download-link", "missing-download-link"}:
        return True
    download_flags = entry.get("downloadFlags")
    return isinstance(download_flags, (list, tuple)) \
        and "missing-download-url" in download_flags


def mark_featured(results, limit=FEATURED_LIMIT):
    """Flag the top `limit` apps featured=true, everyone else false.

    Eligible: in-store (external-only listings cannot be installed
    from the store), not stale, quality >= FEATURED_MIN_QUALITY, and
    not health-blocked (a provably dead/missing download link; see
    _health_blocks_featured). Ranking subtracts the entry's
    healthPenalty from featured_score, so a showcased app with a dead
    icon or dead screenshots yields its slot to an equally good
    healthy one; the adjusted score is stamped `featuredScore` on
    every entry; sortScore (list/search ranking, shared with
    discovery) is baseSortScore (quality+stars+activity) minus the
    scaled healthSortPenalty.
    Half the slots are reserved for curated apps and half for
    auto-discovered ones, so neither side can crowd the other out of
    the featured row; unfilled reserved slots go to the best of
    either side. Ranking is featured_score (quality+stars+activity
    bonus) minus healthPenalty, then activity bonus, quality, stars,
    days since the
    latest release, then id — fully deterministic. Every entry is
    stamped activityBonus/baseSortScore/healthSortPenalty/
    sortScore whether featured or not, so list/search sorting can
    reuse the same signal. Returns the featured
    count. Expects stale flags set (mark_stale); entries without one
    are treated as not stale."""
    for entry in results:
        entry["featured"] = False
        entry["activityBonus"] = activity_bonus(entry)
        entry["baseSortScore"] = round(featured_score(entry), 2)
        entry["healthSortPenalty"] = health_sort_penalty(entry)
        entry["sortScore"] = round(
            featured_score(entry) - health_sort_penalty(entry), 2)
        entry["featuredScore"] = round(
            featured_score(entry) - _entry_health_penalty(entry), 2)
    if limit <= 0:
        return 0
    eligible = [
        e for e in results
        if not e.get("stale")
        and e.get("downloadPolicy") != "external"
        and not _health_blocks_featured(e)
        and _entry_quality(e) >= FEATURED_MIN_QUALITY]
    ranked = sorted(
        eligible,
        key=lambda e: (-(featured_score(e)
                         - _entry_health_penalty(e)),
                       -activity_bonus(e),
                       -_entry_quality(e), -_entry_stars(e),
                       _activity_days_since(e),
                       str(e.get("id") or "")))
    chosen, chosen_ids = [], set()

    def take(entry):
        if id(entry) not in chosen_ids and len(chosen) < limit:
            chosen_ids.add(id(entry))
            chosen.append(entry)

    reserve = limit // 2
    for origin in ("curated", "auto"):
        side = [e for e in ranked
                if (e.get("origin") if e.get("origin") in
                    ("curated", "auto") else "curated") == origin]
        for entry in side[:reserve]:
            take(entry)
    for entry in ranked:  # fill leftover slots from either side
        take(entry)
    for entry in chosen:
        entry["featured"] = True
    return len(chosen)


# An in-store APK larger than this is almost certainly the wrong asset
# (a bundle/archive picked instead of the app), not a big app: the
# largest legitimate catalog APK (Cromite) is ~309 MiB, and discovery
# already gates new apps at 300 MB. Flagged for a human look, never
# auto-removed.
APK_HUGE_BYTES = 512 * 1024 * 1024


def _apk_of(entry):
    apk = (entry or {}).get("apk")
    return apk if isinstance(apk, dict) else {}


def _apk_size(entry):
    """Numeric APK size in bytes, or None when unknown/garbage.
    Booleans are not sizes; a missing size is unknown, not zero."""
    size = _apk_of(entry).get("size")
    if isinstance(size, bool) \
            or not isinstance(size, (int, float)):
        return None
    return size


def _has_digest(entry):
    digest = _apk_of(entry).get("digest")
    return isinstance(digest, str) and bool(digest.strip())


def download_flags(entry):
    """Download-health flags for one entry ([] = healthy, or
    external-only, which has no in-store APK by design and is never
    flagged). Zero/negative and huge sizes are provably wrong;
    unknown size only says the source would not tell us."""
    if entry.get("downloadPolicy") == "external":
        return []
    flags = []
    size = _apk_size(entry)
    if size is None:
        flags.append("apk-size-unknown")
    elif size <= 0:
        flags.append("apk-size-zero")
    elif size > APK_HUGE_BYTES:
        flags.append("apk-size-huge")
    url = _apk_of(entry).get("downloadUrl")
    if not (isinstance(url, str) and url.strip()):
        flags.append("missing-download-url")
    return flags


def mark_download_health(results):
    """Stamp entry["downloadFlags"] on every entry and return the
    top-level `downloadHealth` meta: flagged id lists (catalog order)
    and digest coverage over in-store apps, overall and by source
    type (F-Droid/Tor report no digest, so the by-source split shows
    whether missing digests are structural or a GitHub regression).
    coveragePercent is None when there is nothing in-store to cover —
    never a made-up 0 or 100."""
    flagged = {"apk-size-zero": [], "apk-size-huge": [],
               "apk-size-unknown": [], "missing-download-url": []}
    in_store = with_digest = 0
    by_source = {}
    for entry in results:
        entry["downloadFlags"] = download_flags(entry)
        for flag in entry["downloadFlags"]:
            flagged[flag].append(entry.get("id"))
        if entry.get("downloadPolicy") == "external":
            continue
        in_store += 1
        source = (entry.get("source") or {}).get("type") or "unknown"
        row = by_source.setdefault(
            source, {"total": 0, "withDigest": 0})
        row["total"] += 1
        if _has_digest(entry):
            with_digest += 1
            row["withDigest"] += 1
    return {
        "inStoreCount": in_store,
        "externalCount": len(results) - in_store,
        "hugeThresholdBytes": APK_HUGE_BYTES,
        "sizeZero": flagged["apk-size-zero"],
        "sizeHuge": flagged["apk-size-huge"],
        "sizeUnknown": flagged["apk-size-unknown"],
        "missingDownloadUrl": flagged["missing-download-url"],
        "digest": {
            "withDigest": with_digest,
            "withoutDigest": in_store - with_digest,
            "coveragePercent": round(100.0 * with_digest / in_store, 1)
            if in_store else None,
            "bySource": dict(sorted(by_source.items())),
        },
    }


def _version_stamp(entry):
    """What "updated" means for the changelog: the version identity
    and the APK a user would download. Star/fork/icon churn is not an
    update; a same-version re-upload with a new digest/size is."""
    apk = _apk_of(entry)
    return (entry.get("version"), entry.get("versionName"),
            entry.get("publishedAt"), apk.get("downloadUrl"),
            apk.get("digest"), _apk_size(entry))


def catalog_changelog(results, previous, previous_generated_at=None):
    """Top-level `changelog`: added / removed / updated app ids versus
    the previous catalog (id -> entry). Added/updated keep catalog
    order, removed is sorted. No previous catalog (first run, or an
    unreadable one) means everything is added and nothing removed —
    absence of history is not a mass deletion."""
    previous = previous or {}
    current_ids, added, updated = [], [], []
    for entry in results:
        entry_id = entry.get("id")
        if not isinstance(entry_id, str) or not entry_id:
            continue
        current_ids.append(entry_id)
        if entry_id not in previous:
            added.append(entry_id)
        elif _version_stamp(entry) != _version_stamp(
                previous[entry_id] or {}):
            updated.append(entry_id)
    removed = sorted(set(previous) - set(current_ids))
    return {
        "previousGeneratedAt": previous_generated_at,
        "added": added,
        "removed": removed,
        "updated": updated,
        "addedCount": len(added),
        "removedCount": len(removed),
        "updatedCount": len(updated),
    }


EXTERNAL_PROBLEM_FLAGS = (
    "external-stale", "external-missing-source-url",
    "external-missing-version", "external-missing-published-at",
    "external-missing-history")


def external_flags(entry, now=None):
    """Health flags for one external-only listing ([] for in-store,
    and [] for a healthy external entry). license-now-allowed is
    not a problem: it marks a promotable candidate whose license
    joined the allowed set — discover.py still has to prove a fresh
    release with a usable official APK before it can move in-store,
    so crawl.py never promotes (and never mirrors) on this alone."""
    if entry.get("downloadPolicy") != "external":
        return []
    flags = []
    if is_stale(entry, now):
        flags.append("external-stale")
    url = entry.get("sourceUrl")
    if not (isinstance(url, str)
            and url.startswith(("https://", "http://"))):
        flags.append("external-missing-source-url")
    if not (isinstance(entry.get("version"), str)
            and entry["version"].strip()):
        flags.append("external-missing-version")
    if entry_published_at(entry) is None:
        flags.append("external-missing-published-at")
    if not _history_entries(entry):
        flags.append("external-missing-history")
    if entry.get("license") in LICENSE_NAMES:
        flags.append("external-license-now-allowed")
    return flags


def mark_external_health(results, now=None):
    """Stamp entry["externalFlags"] on every entry; return the
    top-level `externalHealth` summary (id lists in catalog order).
    Report only: a flagged external listing stays listed until
    discover.py's re-check drops or promotes it."""
    now = now or datetime.now(timezone.utc)
    by_flag = {flag: [] for flag in
               EXTERNAL_PROBLEM_FLAGS
               + ("external-license-now-allowed",)}
    external = healthy = 0
    for entry in results:
        entry["externalFlags"] = external_flags(entry, now)
        if entry.get("downloadPolicy") != "external":
            continue
        external += 1
        problems = [f for f in entry["externalFlags"]
                    if f in EXTERNAL_PROBLEM_FLAGS]
        healthy += not problems
        for flag in entry["externalFlags"]:
            by_flag[flag].append(entry.get("id"))
    return {
        "externalCount": external,
        "healthyCount": healthy,
        "flaggedCount": external - healthy,
        "stale": by_flag["external-stale"],
        "missingSourceUrl": by_flag["external-missing-source-url"],
        "missingVersion": by_flag["external-missing-version"],
        "missingPublishedAt": by_flag["external-missing-published-at"],
        "missingHistory": by_flag["external-missing-history"],
        "promotable": by_flag["external-license-now-allowed"],
        "promotableCount": len(by_flag["external-license-now-allowed"]),
    }


def changelog_summary(changelog, results, previous):
    """Top-level `changelogSummary`: the changelog condensed to
    counts plus one plain-text line the app can show verbatim after
    a refresh (新增/更新/移除), so it need not re-derive anything.
    unchangedCount is derived from the shipped list, never negative."""
    added = changelog.get("addedCount", 0)
    removed = changelog.get("removedCount", 0)
    updated = changelog.get("updatedCount", 0)
    app_count = len(results)
    text = (f"新增 {added} 个，更新 {updated} 个，移除 {removed} 个"
            if added or removed or updated else "目录无变化")
    return {
        "previousGeneratedAt": changelog.get("previousGeneratedAt"),
        "previousAppCount": len(previous or {}),
        "appCount": app_count,
        "netChange": app_count - len(previous or {}),
        "addedCount": added,
        "removedCount": removed,
        "updatedCount": updated,
        "unchangedCount": max(0, app_count - added - updated),
        "text": text,
    }


INTRO_LIMIT = 80
DESCRIPTION_LIMIT = 200
# Pictographs, dingbats, variation selectors, ZWJ and keycap marks.
# Deliberately not arrows/math/CJK punctuation, which carry meaning.
_EMOJI_RE = re.compile(
    "[\U0001f000-\U0001faff\u2600-\u27bf\ufe0f\u200d\u20e3]")


def truncate_text(text, limit):
    """Cap at `limit` chars (ellipsis included), preferring a break at
    a space/comma when one falls late enough not to waste the card."""
    if len(text) <= limit:
        return text
    cut = text[:limit - 1].rstrip()
    brk = max(cut.rfind(sep) for sep in (" ", "，", ",", "、", "；", ";"))
    if brk >= limit * 0.6:
        cut = cut[:brk].rstrip(" ,，、；;")
    return cut + "…"


def clean_text(raw, limit=None):
    """Plain-text version of a description/intro from an official
    source: markdown images/links/emphasis, HTML tags, bare URLs,
    :shortcode: and unicode emoji stripped, whitespace collapsed.
    Link text is kept (it usually carries the meaning); image alt
    text and URLs are not."""
    if not isinstance(raw, str):
        return ""
    text = html.unescape(raw)
    text = re.sub(r"!\[[^\]]*\]\([^)]*\)", " ", text)       # md images
    text = re.sub(r"\[([^\]]+)\]\([^)]*\)", r"\1", text)    # md links
    text = re.sub(r"\[([^\]]+)\]\[[^\]]*\]", r"\1", text)   # ref links
    text = re.sub(r"<https?://[^>\s]+>", " ", text)         # autolinks
    text = re.sub(r"(?:https?://|www\.)\S+?(?=[.,;:!?)]*(?:\s|$))",
                  " ", text)  # bare URLs, sentence punctuation kept
    text = re.sub(r"<[^>]+>", " ", text)                    # HTML tags
    text = re.sub(r":[a-zA-Z0-9_+-]+:", " ", text)          # :emoji:
    text = _EMOJI_RE.sub(" ", text)
    text = re.sub(r"(?m)^\s{0,3}(?:#{1,6}|>|[-*+])\s+", "", text)
    text = text.replace("**", "").replace("__", "") \
        .replace("~~", "").replace("`", "").replace("|", " ") \
        .replace("[", " ").replace("]", " ")
    # Single * / _ emphasis markers at word edges; snake_case survives.
    text = re.sub(r"(?<!\w)[*_]+(?=\w)|(?<=\w)[*_]+(?!\w)", "", text)
    text = re.sub(r"\s+", " ", text).strip()
    text = re.sub(r"\s+([.,;:!?。，；：！？])", r"\1", text)
    text = text.strip(" -–—·•/\\:：;；,，[]{}<>*_#~")
    return truncate_text(text, limit) if limit else text


def first_sentence(text):
    """First sentence of already-cleaned text; a very short opener is
    joined with the next sentence instead of standing alone."""
    parts = [p.strip() for p in re.split(
        r"(?<=[。！？；])\s*|(?<=[!?;])\s+|(?<=\.)\s+(?=[A-Z0-9\"'“])", text)
        if p.strip()]
    if not parts:
        return ""
    first = parts[0]
    if len(first) < 12 and len(parts) > 1:
        joiner = "" if first[-1] in "。！？；" else " "
        first = first + joiner + parts[1]
    return first


def clean_intro(intro, description=None, limit=INTRO_LIMIT):
    """One-line card intro: the cleaned intro when it says anything,
    else the description's first sentence, capped at `limit` chars."""
    cleaned = clean_text(intro)
    if len(cleaned) < 4:
        cleaned = first_sentence(clean_text(description))
    return truncate_text(cleaned, limit)


IMAGE_MAGIC = (b"\x89PNG", b"\xff\xd8\xff", b"GIF8")


def image_url_status(url):
    """"ok" / "dead" / "unknown" for an image URL.

    "dead" only on proof: HTTP 404/410, or a 200 whose content type
    (or magic bytes) is definitively not an image. Network errors,
    403/5xx and other inconclusive answers are "unknown" — callers
    must not drop a previously verified URL on an unknown."""
    if not isinstance(url, str) or not url.strip():
        return "dead"
    try:
        req = urllib.request.Request(url, method="HEAD")
        req.add_header("User-Agent", USER_AGENT)
        with urllib.request.urlopen(req, timeout=10) as resp:
            if resp.status != 200:
                return "unknown"
            ctype = (resp.headers.get("Content-Type") or "").lower()
            if ctype.startswith("image/"):
                return "ok"
            if ctype and "octet-stream" not in ctype:
                return "dead"  # e.g. a 200 HTML error page
    except urllib.error.HTTPError as e:
        if e.code in (404, 410):
            return "dead"
        if e.code not in (403, 405, 501):
            return "unknown"
    except Exception:
        pass
    try:
        req = urllib.request.Request(url)
        req.add_header("User-Agent", USER_AGENT)
        req.add_header("Range", "bytes=0-15")
        with urllib.request.urlopen(req, timeout=15) as resp:
            if resp.status not in (200, 206):
                return "unknown"
            head = resp.read(16)
            if head.startswith(IMAGE_MAGIC) or (
                    head[:4] == b"RIFF" and head[8:12] == b"WEBP"):
                return "ok"
            return "dead"
    except urllib.error.HTTPError as e:
        return "dead" if e.code in (404, 410) else "unknown"
    except Exception:
        return "unknown"


def verify_image(url):
    """True only when the URL really serves an image (see
    image_url_status; unknown is not verified)."""
    return image_url_status(url) == "ok"


# Screenshot quality gate. A phone/tablet screenshot is at least
# 240px on its short side and 480px on its long side, with a
# long/short ratio between 1.15 (near-square icons/feature graphics
# out) and 3.0 (banners/panoramas out; tall 21:9 phones are ~2.4).
# Only provable dimensions drop a screenshot: an unparseable header
# or a failed probe is "unknown" and the verified URL stays.
SCREENSHOT_MIN_SHORT_SIDE = 240
SCREENSHOT_MIN_LONG_SIDE = 480
SCREENSHOT_MIN_RATIO = 1.15
SCREENSHOT_MAX_RATIO = 3.0


def image_dimensions_from_bytes(data):
    """(width, height) from PNG/JPEG/GIF/WebP header bytes, or None
    when the header is truncated/foreign. Pure; never raises."""
    try:
        if not isinstance(data, (bytes, bytearray)) or len(data) < 10:
            return None
        data = bytes(data)
        if data.startswith(b"\x89PNG") and len(data) >= 24 \
                and data[12:16] == b"IHDR":
            return (int.from_bytes(data[16:20], "big"),
                    int.from_bytes(data[20:24], "big"))
        if data.startswith(b"GIF8"):
            return (int.from_bytes(data[6:8], "little"),
                    int.from_bytes(data[8:10], "little"))
        if data[:4] == b"RIFF" and data[8:12] == b"WEBP" \
                and len(data) >= 25:
            kind = data[12:16]
            if kind == b"VP8X" and len(data) >= 30:
                return (1 + int.from_bytes(data[24:27], "little"),
                        1 + int.from_bytes(data[27:30], "little"))
            if kind == b"VP8L" and data[20] == 0x2F:
                bits = int.from_bytes(data[21:25], "little")
                return ((bits & 0x3FFF) + 1, ((bits >> 14) & 0x3FFF) + 1)
            if kind == b"VP8 " and len(data) >= 30 \
                    and data[23:26] == b"\x9d\x01\x2a":
                return (int.from_bytes(data[26:28], "little") & 0x3FFF,
                        int.from_bytes(data[28:30], "little") & 0x3FFF)
            return None
        if data.startswith(b"\xff\xd8"):
            i = 2
            while i + 9 < len(data):
                if data[i] != 0xFF:
                    return None
                marker = data[i + 1]
                if marker in (0xD8, 0x01) or 0xD0 <= marker <= 0xD7:
                    i += 2
                    continue
                length = int.from_bytes(data[i + 2:i + 4], "big")
                if length < 2:
                    return None
                # SOF0-SOF15 except DHT/JPG/DAC carry the frame size.
                if 0xC0 <= marker <= 0xCF \
                        and marker not in (0xC4, 0xC8, 0xCC):
                    return (int.from_bytes(data[i + 7:i + 9], "big"),
                            int.from_bytes(data[i + 5:i + 7], "big"))
                i += 2 + length
            return None
    except Exception:
        return None
    return None


def screenshot_dimensions_ok(width, height):
    """True when (width, height) is plausibly a phone/tablet
    screenshot; garbage/non-positive sizes are not ok."""
    if not isinstance(width, (int, float)) \
            or not isinstance(height, (int, float)) \
            or isinstance(width, bool) or isinstance(height, bool):
        return False
    short, long = min(width, height), max(width, height)
    return short >= SCREENSHOT_MIN_SHORT_SIDE \
        and long >= SCREENSHOT_MIN_LONG_SIDE \
        and SCREENSHOT_MIN_RATIO <= long / short <= SCREENSHOT_MAX_RATIO


def screenshot_dimensions(url):
    """(width, height) from one ranged GET of the image header, or
    None when unprovable (network error, refusal, unparseable
    header). None is unknown, never proof of a bad screenshot."""
    if not isinstance(url, str) or not url.strip():
        return None
    try:
        req = urllib.request.Request(url)
        req.add_header("User-Agent", USER_AGENT)
        req.add_header("Range", "bytes=0-65535")
        with urllib.request.urlopen(req, timeout=15) as resp:
            if resp.status not in (200, 206):
                return None
            data = resp.read(65536)
    except Exception:
        return None
    return image_dimensions_from_bytes(data)


# Per-run dimension cache: intake verification and the top-level
# screenshotQuality report share one probe per URL instead of
# re-fetching headers the run already read.
_DIMENSION_CACHE = {}


def screenshot_dimension_probe(url):
    """(status, (width, height) | None), cached per run. "bad" only
    on proof (parsed dimensions outside the gate); a blank URL is
    bad with no dimensions; anything unprovable is "unknown"."""
    if not isinstance(url, str) or not url.strip():
        return ("bad", None)
    if url not in _DIMENSION_CACHE:
        dims = screenshot_dimensions(url)
        status = "unknown" if dims is None else (
            "ok" if screenshot_dimensions_ok(*dims) else "bad")
        _DIMENSION_CACHE[url] = (status, dims)
    return _DIMENSION_CACHE[url]


def screenshot_dimensions_status(url):
    """"ok" / "bad" / "unknown" for a screenshot URL's dimensions
    (see screenshot_dimension_probe)."""
    return screenshot_dimension_probe(url)[0]


def verify_screenshot(url):
    """Verified image AND not provably a non-screenshot: the usual
    reachability check, then the dimension gate (unknown passes)."""
    return verify_image(url) \
        and screenshot_dimensions_status(url) != "bad"


def filter_screenshots(urls, checker=None):
    """Drop provably bad-dimension screenshots, keep order, dedupe.
    Checker injectable for tests; unknown dimensions stay."""
    checker = checker or screenshot_dimensions_status
    return [u for u in _dedupe(
        [u for u in urls or [] if isinstance(u, str) and u.strip()])
        if checker(u) != "bad"]


def screenshot_dimension_reasons(width, height):
    """Why (width, height) fails the screenshot gate, as machine
    reasons: invalid-dimensions / too-small / ratio-too-low /
    ratio-too-high. Empty list means it passes."""
    if not isinstance(width, (int, float)) \
            or not isinstance(height, (int, float)) \
            or isinstance(width, bool) or isinstance(height, bool) \
            or width <= 0 or height <= 0:
        return ["invalid-dimensions"]
    short, long = min(width, height), max(width, height)
    reasons = []
    if short < SCREENSHOT_MIN_SHORT_SIDE \
            or long < SCREENSHOT_MIN_LONG_SIDE:
        reasons.append("too-small")
    ratio = long / short
    if ratio < SCREENSHOT_MIN_RATIO:
        reasons.append("ratio-too-low")
    if ratio > SCREENSHOT_MAX_RATIO:
        reasons.append("ratio-too-high")
    return reasons


SCREENSHOT_REPORT_UNKNOWN_LIMIT = 20


def _dimension_summary(values, digits=1):
    """{min, median, max} over known dimensions, or None when no
    dimension was provable (absent, never a guessed zero)."""
    if not values:
        return None
    return {"min": round(min(values), digits),
            "median": round(statistics.median(values), digits),
            "max": round(max(values), digits)}


def screenshot_quality_report(entries, checker=None):
    """Top-level `screenshotQuality` dimension report over the final
    entries. Report only: provably bad screenshots are listed under
    badScreenshots / appsNeedingReview for a human (or the next
    gap-backfill) and nothing is dropped here -- the intake gate
    already drops provable bad images, so a bad row here is a legacy
    carried-over URL surfacing, not a new admission. Unknown
    dimensions are counted as unknown, never as bad. `checker` is
    injectable for tests: url -> (status, (width, height) | None)
    or a bare status string. By default each unique URL is probed
    once through the per-run cache, concurrently, header only."""
    per_entry, urls = [], []
    for entry in entries or []:
        shots = _valid_screenshots(entry)
        per_entry.append((entry, shots))
        urls.extend(shots)
    unique = list(dict.fromkeys(urls))
    if checker is None:
        with ThreadPoolExecutor(max_workers=8) as pool:
            probed = dict(zip(
                unique, pool.map(screenshot_dimension_probe, unique)))
    else:
        probed = {}
        for url in unique:
            result = checker(url)
            if isinstance(result, (list, tuple)):
                status = result[0] if result else "unknown"
                dims = result[1] if len(result) > 1 else None
            else:
                status, dims = result, None
            if status not in ("ok", "bad", "unknown"):
                status = "unknown"
            if not (isinstance(dims, (list, tuple)) and len(dims) == 2
                    and all(isinstance(d, (int, float))
                            and not isinstance(d, bool) and d > 0
                            for d in dims)):
                dims = None
            probed[url] = (status, tuple(dims) if dims else None)
    status_counts = {"ok": 0, "bad": 0, "unknown": 0}
    orientation = {"portrait": 0, "landscape": 0, "square": 0,
                   "unknown": 0}
    ratio_buckets = {"belowMinRatio": 0, "1.15-1.5": 0, "1.5-2.0": 0,
                     "2.0-2.5": 0, "2.5-3.0": 0, "aboveMaxRatio": 0,
                     "unknown": 0}
    shorts, longs, ratios = [], [], []
    bad, unknown, needing_review = [], [], []
    for entry, shots in per_entry:
        entry_bad = False
        for url in shots:
            status, dims = probed[url]
            status_counts[status] += 1
            if dims is None:
                orientation["unknown"] += 1
                ratio_buckets["unknown"] += 1
            else:
                width, height = dims
                short, long = min(width, height), max(width, height)
                ratio = long / short
                shorts.append(short)
                longs.append(long)
                ratios.append(ratio)
                orientation["portrait" if height > width else
                            "landscape" if width > height
                            else "square"] += 1
                if ratio < SCREENSHOT_MIN_RATIO:
                    ratio_buckets["belowMinRatio"] += 1
                elif ratio < 1.5:
                    ratio_buckets["1.15-1.5"] += 1
                elif ratio < 2.0:
                    ratio_buckets["1.5-2.0"] += 1
                elif ratio < 2.5:
                    ratio_buckets["2.0-2.5"] += 1
                elif ratio <= SCREENSHOT_MAX_RATIO:
                    ratio_buckets["2.5-3.0"] += 1
                else:
                    ratio_buckets["aboveMaxRatio"] += 1
            if status == "bad":
                entry_bad = True
                bad.append({
                    "id": entry.get("id"), "name": entry.get("name"),
                    "url": url,
                    "width": dims[0] if dims else None,
                    "height": dims[1] if dims else None,
                    "reasons": screenshot_dimension_reasons(*dims)
                    if dims else ["invalid-dimensions"],
                })
            elif status == "unknown" \
                    and len(unknown) < SCREENSHOT_REPORT_UNKNOWN_LIMIT:
                unknown.append({"id": entry.get("id"), "url": url})
        if entry_bad and entry.get("id") not in needing_review:
            needing_review.append(entry.get("id"))
    total = len(urls)
    known = len(shorts)
    return {
        "totalApps": len(per_entry),
        "appsWithScreenshots": sum(1 for _e, s in per_entry if s),
        "appsWithoutScreenshots": sum(1 for _e, s in per_entry if not s),
        "totalScreenshots": total,
        "uniqueScreenshots": len(unique),
        "statusCounts": status_counts,
        "dimensionKnownCount": known,
        "dimensionCoveragePercent": round(100.0 * known / total, 1)
        if total else None,
        "okPercentOfKnown": round(
            100.0 * status_counts["ok"] / known, 1) if known else None,
        "orientationCounts": orientation,
        "ratioBuckets": ratio_buckets,
        "shortSide": _dimension_summary(shorts),
        "longSide": _dimension_summary(longs),
        "aspectRatio": _dimension_summary(ratios, digits=3),
        "gate": {"minShortSide": SCREENSHOT_MIN_SHORT_SIDE,
                 "minLongSide": SCREENSHOT_MIN_LONG_SIDE,
                 "minRatio": SCREENSHOT_MIN_RATIO,
                 "maxRatio": SCREENSHOT_MAX_RATIO},
        "badScreenshots": bad,
        "badCount": len(bad),
        "appsNeedingReview": needing_review,
        "unknownScreenshots": unknown,
        "unknownTruncated": status_counts["unknown"] > len(unknown),
    }


def _health_completeness(entry):
    """Per-entry completeness for catalogHealth: the stamped quality
    score (recomputed when absent/garbage), clamped by the caller."""
    return _entry_quality(entry)


# Dead-link patrol + catalog health total (v1.6). Report only, like
# every health flag above: a provably dead link is listed for a human
# (or the next gap-backfill), never silently dropped here, and an
# inconclusive answer is "unknown", never counted dead. External-only
# listings carry no APK by design, so their (empty) download URL is
# never probed and never counted missing -- nothing is mirrored.
LINK_KINDS = ("icon", "screenshot", "download", "source")
LINK_UNKNOWN_LIMIT = 20


def _entry_links(entry):
    """(links, missing_kinds) for one entry: [(kind, url)] references
    worth patrolling, plus the kinds that should be there but are
    absent (missing is its own bucket, not a dead link). The download
    kind only applies when the entry actually carries an apk record
    (crawl.py's final catalog); discovery entries have no APK until
    crawl resolves one, so they are not "missing" a download link."""
    links, missing = [], []
    icon = entry.get("iconUrl")
    if isinstance(icon, str) and icon.strip():
        links.append(("icon", icon.strip()))
    else:
        missing.append("icon")
    shots = _valid_screenshots(entry)
    if shots:
        links.extend(("screenshot", url.strip()) for url in shots)
    else:
        missing.append("screenshot")
    external = entry.get("downloadPolicy") == "external"
    source_url = entry.get("sourceUrl")
    if isinstance(source_url, str) and source_url.strip():
        links.append(("source", source_url.strip()))
    elif external:
        missing.append("source")
    if not external and ("apk" in entry
            or entry.get("downloadPolicy") == "in-store"):
        apk = entry.get("apk")
        url = apk.get("downloadUrl") if isinstance(apk, dict) else None
        if isinstance(url, str) and url.strip():
            links.append(("download", url.strip()))
        else:
            missing.append("download")
    return links, missing


def link_url_status(url, kind):
    """(status, reason) for one patrolled link: "ok" / "dead" /
    "unknown". "dead" only on proof -- a malformed URL, HTTP 404/410,
    or (images) a 200 that is definitively not an image, via
    image_url_status. Download/source links get a HEAD only: the APK
    body is never fetched (no mirroring, no bandwidth burn), so a
    server that refuses HEAD is "unknown", never "dead"."""
    if not isinstance(url, str) \
            or not url.startswith(("https://", "http://")):
        return ("dead", "invalid-url")
    if kind in ("icon", "screenshot"):
        status = image_url_status(url)
        return (status, "dead-image" if status == "dead" else None)
    try:
        req = urllib.request.Request(url, method="HEAD")
        req.add_header("User-Agent", USER_AGENT)
        with urllib.request.urlopen(req, timeout=15) as resp:
            if 200 <= resp.status < 400:
                return ("ok", None)
            return ("unknown", f"http-{resp.status}")
    except urllib.error.HTTPError as e:
        if e.code in (404, 410):
            return ("dead", f"http-{e.code}")
        return ("unknown", f"http-{e.code}")
    except Exception:
        return ("unknown", "network-error")


# Repair suggestions for provably dead / missing links (v1.7). A
# suggestion is advice for the next crawl or a human, never an
# automatic rewrite: it names the official source to re-resolve from
# and the catalog field to refresh, and never invents a replacement
# URL or a mirror. Unknown answers get no suggestion -- inconclusive
# is not broken, the same rule as the patrol itself.
LINK_REPAIR_PRIORITY_ORDER = {"high": 0, "medium": 1, "low": 2}
_LINK_TARGET_FIELDS = {"icon": "iconUrl", "screenshot": "screenshots",
                       "download": "apk.downloadUrl",
                       "source": "sourceUrl"}


def _official_source_label(entry):
    """Plain label for an entry's official source, for repair text."""
    source = entry.get("source") if isinstance(entry, dict) else None
    source = source if isinstance(source, dict) else {}
    if source.get("type") == "github" and source.get("repo"):
        return f"官方 GitHub 仓库 {source['repo']}"
    if source.get("type") == "fdroid" and source.get("package"):
        return f"F-Droid 官方索引（{source['package']}）"
    if source.get("type") == "tor":
        return "Tor 官方源"
    return "官方源"


def link_repair_suggestion(entry, kind, status, reason=None):
    """Repair suggestion for one dead/missing link, or None.

    Only "dead" (provably gone / not an image / malformed) and
    "missing" links get one; "ok" and "unknown" return None.
    Returns {action, priority, text, autoFixable, targetField,
    autoExecution}: autoFixable means the next crawl can attempt it
    alone by re-probing / re-resolving the official source (icon,
    screenshot, download); a dead source link or a malformed
    registered URL needs a human to confirm the project moved rather
    than vanished or was replaced by an impostor, so those are
    manual. `autoExecution` is the v1.8 execution report for the
    suggestion: eligible rows are queued for the next run's
    gap-backfill / official-release re-check (status
    queued-next-run -- this patrol itself executes nothing and
    rewrites nothing), manual rows say manual-required. Execution
    only ever re-resolves the official source: no replacement URL
    is ever guessed and nothing is mirrored (mirrorAllowed is
    always false)."""
    if status not in ("dead", "missing") or kind not in LINK_KINDS:
        return None
    entry = entry if isinstance(entry, dict) else {}
    official = _official_source_label(entry)
    external = entry.get("downloadPolicy") == "external"
    if kind == "download":
        action = ("re-resolve-official-release" if status == "dead"
                  else "resolve-official-download")
        priority = "high"
        text = (f"从{official}重新解析最新版安装包，核对包名与签名后"
                "更新下载地址；不要用镜像或第三方下载站顶替")
    elif kind == "source":
        action = ("verify-source-moved-or-removed"
                  if status == "dead" else "restore-official-source-url")
        priority = "high" if external else "medium"
        if status == "missing":
            text = (f"补回{official}的官方地址；补不回就下架这个"
                    "外链条目" if external else
                    f"补回{official}的官方地址，方便用户核对来源")
        elif external:
            text = (f"人工核对{official}是否改名、转移或已删除，确认"
                    "新地址仍是官方源后再更新登记；确认不了就下架"
                    "这个外链条目")
        else:
            text = (f"人工核对{official}是否改名或转移，确认后更新"
                    "来源登记；站内下载不受影响")
    elif kind == "icon":
        action = ("reprobe-official-icon" if status == "dead"
                  else "backfill-official-icon")
        priority = "medium"
        text = (f"丢弃失效的图标地址，从{official}的官方图片目录"
                "重新探图标" if status == "dead" else
                f"从{official}的官方图片目录补抓图标")
    else:  # screenshot
        action = ("drop-dead-screenshot-and-reprobe"
                  if status == "dead"
                  else "backfill-official-screenshots")
        priority = "low" if status == "dead" else "medium"
        text = (f"删掉这张失效截图，从{official}的官方图片目录"
                "重新补抓" if status == "dead" else
                f"从{official}的官方图片目录补抓截图")
    if reason == "invalid-url":
        text = f"登记的地址本身不合法，先修正来源登记；{text}"
    elif reason == "dead-image":
        text = f"地址还在但返回的不是图片；{text}"
    auto_fixable = reason != "invalid-url" and kind != "source"
    executor = ("human" if not auto_fixable else
                "official-release-recheck" if kind == "download"
                else "image-gap-backfill")
    return {
        "action": action,
        "priority": priority,
        "text": text,
        "autoFixable": auto_fixable,
        "targetField": _LINK_TARGET_FIELDS[kind],
        "autoExecution": {
            "eligible": auto_fixable,
            "status": ("queued-next-run" if auto_fixable
                       else "manual-required"),
            "executor": executor,
            "officialSourceOnly": True,
            "mirrorAllowed": False,
            "requiresHumanConfirmation": not auto_fixable,
        },
    }


# Repair execution closure (v1.9): last run's repair suggestions,
# judged against this run's patrol. v1.8 queued auto-fixable rows
# for the next run and left manual rows to a human; this report
# closes the loop by classifying every previous suggestion as
# resolved (the link is provably back, or a dead screenshot was
# dropped/replaced from the official trees), still-open (the same
# slot is dead/missing again, possibly transformed dead<->missing),
# inconclusive (the link now answers unknown -- never counted as
# repaired), entry-removed (the app left the catalog, so the repair
# is moot, not a success), or no-longer-applicable (the slot no
# longer exists, e.g. an in-store download repair on a listing that
# became external-only). Resolution rates only divide by provable
# outcomes (resolved + still-open). Report only: nothing here
# rewrites a link, guesses a replacement URL, or mirrors anything.
REPAIR_CLOSURE_OUTCOMES = ("resolved", "still-open", "inconclusive",
                           "entry-removed", "no-longer-applicable")
_REPAIR_CLOSURE_DETAIL = {
    "resolved": "已修复：链接已恢复或已从官方源补回",
    "still-open": "仍未修复：同一位置还是失效或缺失",
    "inconclusive": "查不清：链接这次没有明确答复，不算已修复",
    "entry-removed": "条目已不在目录里，这条修复不再需要",
    "no-longer-applicable": "这个位置已不存在（如改为外链），不再需要修复",
}


def _previous_repair_rows(previous_link_health):
    """Previous run's repair suggestion rows, or None when there is
    no usable previous patrol report (first run, or a catalog from
    before repair suggestions existed). Falls back to the v1.8
    repairAutoExecution queue/manual lists when the flattened
    repairSuggestions list is absent. Rows are validated and
    deduplicated by (id, kind, url, status); garbage is dropped,
    never judged."""
    if not isinstance(previous_link_health, dict):
        return None
    rows = previous_link_health.get("repairSuggestions")
    if not isinstance(rows, list):
        execution = previous_link_health.get("repairAutoExecution")
        if not isinstance(execution, dict):
            return None
        rows = []
        for status, key in (("queued-next-run", "queued"),
                            ("manual-required", "manualRequired")):
            for row in execution.get(key) or []:
                if isinstance(row, dict):
                    rows.append({
                        **row,
                        "autoExecution": {
                            "status": status,
                            "executor": row.get("executor")
                            or ("human" if status
                                == "manual-required" else None),
                        },
                    })
    cleaned, seen = [], set()
    for row in rows:
        if not isinstance(row, dict) \
                or row.get("kind") not in LINK_KINDS:
            continue
        key = (row.get("id"), row.get("kind"),
               row.get("url") if isinstance(row.get("url"), str)
               else None,
               row.get("status") if row.get("status")
               in ("dead", "missing") else None)
        if key in seen:
            continue
        seen.add(key)
        cleaned.append(row)
    return cleaned


def _repair_closure_report(previous_link_health,
                           previous_generated_at, per_entry, probed,
                           repairs):
    """Closure report over the previous run's repair suggestions.

    `per_entry` / `probed` / `repairs` are this run's patrol
    internals (entries with their links, (kind, url) -> (status,
    reason), and the flattened current repair suggestions), so an
    unknown answer is known exactly and never misread as repaired
    the way the truncated unknownLinks list could be."""
    previous = _previous_repair_rows(previous_link_health)
    entries_by_id = {}
    links_by_id = {}
    for entry, links, _missing in per_entry:
        if entry.get("id") is not None:
            entries_by_id[entry["id"]] = entry
            links_by_id[entry["id"]] = links
    current_by_slot = {}
    for row in repairs:
        current_by_slot.setdefault(
            (row.get("id"), row.get("kind")), []).append(row)

    def continuing(current):
        """True when a current repair is the same slot as some
        previous one (transformed dead<->missing counts; a new dead
        screenshot URL next to a resolved old one is new)."""
        for prev in previous or []:
            if prev.get("id") != current.get("id") \
                    or prev.get("kind") != current.get("kind"):
                continue
            if current.get("kind") != "screenshot" \
                    or current.get("status") == "missing" \
                    or prev.get("status") == "missing" \
                    or prev.get("url") == current.get("url"):
                return True
        return False

    new_rows = [{
        "id": row.get("id"), "name": row.get("name"),
        "kind": row.get("kind"), "status": row.get("status"),
        "action": row.get("action"),
        "priority": row.get("priority"),
    } for row in repairs if not continuing(row)]

    if previous is None:
        return {
            "hasPrevious": False,
            "previousGeneratedAt": previous_generated_at,
            "previousCount": 0,
            "currentCount": len(repairs),
            "newCount": len(new_rows),
            "newRepairs": new_rows,
            "resolvedCount": 0, "stillOpenCount": 0,
            "inconclusiveCount": 0, "entryRemovedCount": 0,
            "noLongerApplicableCount": 0,
            "resolutionRatePercent": None,
            "autoResolutionRatePercent": None,
            "manualResolutionRatePercent": None,
            "byKind": {}, "byExecutor": {},
            "byPreviousExecutionStatus": {},
            "resolved": [], "stillOpen": [], "inconclusive": [],
            "entryRemoved": [], "noLongerApplicable": [],
            "officialSourceOnly": True, "mirrorAllowed": False,
            "text": "修复闭环：没有上一轮巡检记录，本轮起记录，"
                    "下一轮就能看出排队的修复到底修好没有",
        }

    buckets = {outcome: [] for outcome in REPAIR_CLOSURE_OUTCOMES}
    by_kind, by_executor, by_status = {}, {}, {}

    def tally(table, key, outcome):
        slot = table.setdefault(key, {
            "total": 0, "resolved": 0, "stillOpen": 0,
            "inconclusive": 0, "entryRemoved": 0,
            "noLongerApplicable": 0})
        slot["total"] += 1
        slot[{"resolved": "resolved", "still-open": "stillOpen",
              "inconclusive": "inconclusive",
              "entry-removed": "entryRemoved",
              "no-longer-applicable": "noLongerApplicable"}[outcome]
             ] += 1

    for prev in previous:
        entry_id, kind = prev.get("id"), prev.get("kind")
        prev_url = prev.get("url") \
            if isinstance(prev.get("url"), str) else None
        execution = prev.get("autoExecution")
        execution = execution if isinstance(execution, dict) else {}
        executor = execution.get("executor")
        prev_exec_status = execution.get("status")
        entry = entries_by_id.get(entry_id) \
            if entry_id is not None else None
        current_match = None
        if entry_id is None:
            outcome = "inconclusive"
        elif entry is None:
            outcome = "entry-removed"
        elif kind == "screenshot" and prev_url:
            shot_urls = [url for link_kind, url
                         in links_by_id.get(entry_id, [])
                         if link_kind == "screenshot"]
            if prev_url in shot_urls:
                status = probed.get(("screenshot", prev_url),
                                    ("unknown", None))[0]
                outcome = {"ok": "resolved", "dead": "still-open"}.get(
                    status, "inconclusive")
                if outcome == "still-open":
                    current_match = next(
                        (r for r in current_by_slot.get(
                            (entry_id, kind), [])
                         if r.get("url") == prev_url), None)
            elif shot_urls:
                # The dead screenshot is gone and others remain:
                # dropped/replaced from the official trees, even
                # if a different screenshot is now dead (that one
                # is a new repair, counted in newRepairs).
                outcome = "resolved"
            else:
                outcome = "still-open"
                current_match = next(iter(current_by_slot.get(
                    (entry_id, kind), [])), None)
        else:
            matches = current_by_slot.get((entry_id, kind), [])
            if matches:
                outcome = "still-open"
                current_match = next(
                    (r for r in matches
                     if prev_url and r.get("url") == prev_url),
                    matches[0])
            else:
                kind_statuses = [
                    probed.get((link_kind, url),
                               ("unknown", None))[0]
                    for link_kind, url
                    in links_by_id.get(entry_id, [])
                    if link_kind == kind]
                if "ok" in kind_statuses:
                    outcome = "resolved"
                elif kind_statuses:
                    outcome = "inconclusive"
                else:
                    outcome = "no-longer-applicable"
        row = {
            "id": entry_id,
            "name": (entry or {}).get("name") or prev.get("name"),
            "kind": kind,
            "previousStatus": prev.get("status"),
            "previousAction": prev.get("action"),
            "previousPriority": prev.get("priority"),
            "previousExecutionStatus": prev_exec_status,
            "executor": executor,
            "outcome": outcome,
            "currentStatus": current_match.get("status")
            if current_match else None,
            "currentAction": current_match.get("action")
            if current_match else None,
            "url": prev_url,
            "detail": _REPAIR_CLOSURE_DETAIL[outcome],
        }
        buckets[outcome].append(row)
        tally(by_kind, kind, outcome)
        tally(by_executor, executor or "unknown", outcome)
        tally(by_status, prev_exec_status or "unknown", outcome)

    def rate(rows):
        resolved = sum(1 for r in rows if r["outcome"] == "resolved")
        still = sum(1 for r in rows if r["outcome"] == "still-open")
        return round(100.0 * resolved / (resolved + still), 1) \
            if resolved + still else None

    all_rows = [row for outcome in REPAIR_CLOSURE_OUTCOMES
                for row in buckets[outcome]]
    queued_rows = [r for r in all_rows
                   if r["previousExecutionStatus"]
                   == "queued-next-run"]
    manual_rows = [r for r in all_rows
                   if r["previousExecutionStatus"]
                   == "manual-required"]
    resolved = len(buckets["resolved"])
    still_open = len(buckets["still-open"])
    inconclusive = len(buckets["inconclusive"])
    removed = len(buckets["entry-removed"])
    text = (f"修复闭环：上一轮 {len(previous)} 条建议，"
            f"已修复 {resolved} 条，仍未修复 {still_open} 条"
            + (f"，查不清 {inconclusive} 条" if inconclusive else "")
            + (f"，条目已下架 {removed} 条" if removed else "")
            + (f"；本轮新出现 {len(new_rows)} 条"
               if new_rows else "；本轮没有新出现的失效链接")
            if previous else
            "修复闭环：上一轮没有待修复的链接"
            + (f"，本轮新出现 {len(new_rows)} 条"
               if new_rows else "，本轮也没有"))
    return {
        "hasPrevious": True,
        "previousGeneratedAt": previous_generated_at,
        "previousCount": len(previous),
        "currentCount": len(repairs),
        "newCount": len(new_rows),
        "newRepairs": new_rows,
        "resolvedCount": resolved,
        "stillOpenCount": still_open,
        "inconclusiveCount": inconclusive,
        "entryRemovedCount": removed,
        "noLongerApplicableCount":
            len(buckets["no-longer-applicable"]),
        "resolutionRatePercent": rate(all_rows),
        "autoResolutionRatePercent": rate(queued_rows),
        "manualResolutionRatePercent": rate(manual_rows),
        "byKind": dict(sorted(by_kind.items())),
        "byExecutor": dict(sorted(by_executor.items())),
        "byPreviousExecutionStatus": dict(sorted(by_status.items())),
        "resolved": buckets["resolved"],
        "stillOpen": buckets["still-open"],
        "inconclusive": buckets["inconclusive"],
        "entryRemoved": buckets["entry-removed"],
        "noLongerApplicable": buckets["no-longer-applicable"],
        "officialSourceOnly": True,
        "mirrorAllowed": False,
        "text": text,
    }


def link_health_report(entries, checker=None,
                       previous_link_health=None,
                       previous_generated_at=None):
    """Top-level `linkHealth` dead-link patrol over the final
    entries: icon / screenshot / in-store download / external source
    links, each unique (kind, url) probed once, concurrently, HEAD
    only for non-images. Report only -- nothing is dropped or
    rewritten here. Missing links (no icon, no screenshots, in-store
    with no download URL, external with no source URL) are counted
    separately from dead ones; unknown answers are never dead.
    Every dead/missing row carries a `repairSuggestion` (see
    link_repair_suggestion) and the report flattens them into
    `repairSuggestions`, highest priority first, with by-action /
    by-priority counts, the auto-fixable vs manual split, and a
    `repairAutoExecution` report (v1.8): which suggestions are
    queued for the next run's automatic re-check, which need a
    human, and by which executor -- queued is reported as queued,
    never as already executed.
    When `previous_link_health` (last run's report) is
    given, `repairClosure` judges every previous repair
    suggestion against this patrol (resolved / still-open
    / inconclusive / entry-removed / no-longer-applicable;
    see _repair_closure_report) and
    repairAutoExecution.closureOfPreviousQueue summarizes
    it. `checker` is injectable for tests: (kind, url) -> status string
    or (status, reason)."""
    per_entry, pairs = [], []
    for entry in entries or []:
        entry = entry if isinstance(entry, dict) else {}
        links, missing = _entry_links(entry)
        per_entry.append((entry, links, missing))
        pairs.extend(links)
    unique = list(dict.fromkeys(pairs))
    if checker is None:
        with ThreadPoolExecutor(max_workers=8) as pool:
            probed = dict(zip(unique, pool.map(
                lambda pair: link_url_status(pair[1], pair[0]),
                unique)))
    else:
        probed = {}
        for kind, url in unique:
            result = checker(kind, url)
            if isinstance(result, (list, tuple)):
                status = result[0] if result else "unknown"
                reason = result[1] if len(result) > 1 else None
            else:
                status, reason = result, None
            if status not in ("ok", "dead", "unknown"):
                status, reason = "unknown", None
            probed[(kind, url)] = (status, reason)
    by_kind = {kind: {"total": 0, "ok": 0, "dead": 0, "unknown": 0,
                      "missing": 0} for kind in LINK_KINDS}
    status_counts = {"ok": 0, "dead": 0, "unknown": 0}
    dead, unknown, missing_links, apps_with_dead = [], [], [], []
    repairs = []
    for entry, links, missing in per_entry:
        for kind in missing:
            by_kind[kind]["missing"] += 1
            suggestion = link_repair_suggestion(entry, kind, "missing")
            missing_links.append({"id": entry.get("id"),
                                  "name": entry.get("name"),
                                  "kind": kind,
                                  "repairSuggestion": suggestion})
            repairs.append({"id": entry.get("id"),
                            "name": entry.get("name"), "kind": kind,
                            "status": "missing", "reason": None,
                            **suggestion})
        for kind, url in links:
            status, reason = probed[(kind, url)]
            by_kind[kind]["total"] += 1
            by_kind[kind][status] += 1
            status_counts[status] += 1
            if status == "dead":
                suggestion = link_repair_suggestion(
                    entry, kind, "dead", reason)
                dead.append({"id": entry.get("id"),
                             "name": entry.get("name"), "kind": kind,
                             "url": url, "reason": reason,
                             "repairSuggestion": suggestion})
                repairs.append({"id": entry.get("id"),
                                "name": entry.get("name"),
                                "kind": kind, "status": "dead",
                                "url": url, "reason": reason,
                                **suggestion})
                if entry.get("id") not in apps_with_dead:
                    apps_with_dead.append(entry.get("id"))
            elif status == "unknown" \
                    and len(unknown) < LINK_UNKNOWN_LIMIT:
                unknown.append({"id": entry.get("id"),
                                "name": entry.get("name"),
                                "kind": kind, "url": url,
                                "reason": reason})
    total = len(pairs)
    known = status_counts["ok"] + status_counts["dead"]
    repairs.sort(key=lambda r: LINK_REPAIR_PRIORITY_ORDER.get(
        r.get("priority"), len(LINK_REPAIR_PRIORITY_ORDER)))
    repair_by_action, repair_by_priority = {}, {
        p: 0 for p in LINK_REPAIR_PRIORITY_ORDER}
    for row in repairs:
        repair_by_action[row["action"]] = \
            repair_by_action.get(row["action"], 0) + 1
        repair_by_priority[row["priority"]] += 1
    auto_fixable = sum(1 for r in repairs if r["autoFixable"])
    queued = [r for r in repairs
              if r["autoExecution"]["status"] == "queued-next-run"]
    manual = [r for r in repairs
              if r["autoExecution"]["status"] == "manual-required"]
    by_status, by_executor, queued_by_action = {}, {}, {}
    for row in repairs:
        execution = row["autoExecution"]
        by_status[execution["status"]] = \
            by_status.get(execution["status"], 0) + 1
        by_executor[execution["executor"]] = \
            by_executor.get(execution["executor"], 0) + 1
    for row in queued:
        queued_by_action[row["action"]] = \
            queued_by_action.get(row["action"], 0) + 1
    repair_auto_execution = {
        "totalCount": len(repairs),
        "eligibleCount": auto_fixable,
        "queuedCount": len(queued),
        "manualRequiredCount": len(manual),
        # The patrol only queues; execution is the next run's
        # gap-backfill / official-release re-check. Never claim a
        # repair happened here.
        "executedThisRunCount": 0,
        "byStatus": dict(sorted(by_status.items())),
        "byExecutor": dict(sorted(by_executor.items())),
        "queuedByAction": dict(sorted(queued_by_action.items())),
        "queued": [{"id": r.get("id"), "name": r.get("name"),
                    "kind": r["kind"], "action": r["action"],
                    "priority": r["priority"],
                    "targetField": r["targetField"],
                    "executor": r["autoExecution"]["executor"]}
                   for r in queued],
        "manualRequired": [{"id": r.get("id"), "name": r.get("name"),
                            "kind": r["kind"], "action": r["action"],
                            "priority": r["priority"],
                            "targetField": r["targetField"]}
                           for r in manual],
        "officialSourceOnly": True,
        "mirrorAllowed": False,
        "text": (f"修复建议 {len(repairs)} 条：{len(queued)} 条已排队"
                 f"下轮自动从官方源修复，{len(manual)} 条需人工确认"
                 if repairs else "没有待修复的链接"),
    }
    repair_closure = _repair_closure_report(
        previous_link_health, previous_generated_at,
        per_entry, probed, repairs)
    repair_auto_execution["closureOfPreviousQueue"] = {
        "hasPrevious": repair_closure["hasPrevious"],
        "previousCount": repair_closure["previousCount"],
        "resolvedCount": repair_closure["resolvedCount"],
        "stillOpenCount":
            repair_closure["stillOpenCount"],
        "inconclusiveCount":
            repair_closure["inconclusiveCount"],
        "entryRemovedCount":
            repair_closure["entryRemovedCount"],
        "resolutionRatePercent":
            repair_closure["resolutionRatePercent"],
        "autoResolutionRatePercent":
            repair_closure["autoResolutionRatePercent"],
        "text": repair_closure["text"],
    }
    return {
        "totalApps": len(per_entry),
        "totalLinks": total,
        "uniqueLinks": len(unique),
        "statusCounts": status_counts,
        "deadCount": status_counts["dead"],
        "unknownCount": status_counts["unknown"],
        "missingCount": len(missing_links),
        "knownCount": known,
        "okPercentOfKnown": round(
            100.0 * status_counts["ok"] / known, 1) if known else None,
        "deadPercentOfKnown": round(
            100.0 * status_counts["dead"] / known, 1)
        if known else None,
        "byKind": by_kind,
        "deadLinks": dead,
        "appsWithDeadLinks": apps_with_dead,
        "unknownLinks": unknown,
        "unknownTruncated": status_counts["unknown"] > len(unknown),
        "missingLinks": missing_links,
        "repairSuggestions": repairs,
        "repairSuggestionCount": len(repairs),
        "repairByAction": dict(sorted(repair_by_action.items())),
        "repairByPriority": repair_by_priority,
        "autoFixableCount": auto_fixable,
        "manualCount": len(repairs) - auto_fixable,
        "repairAutoExecution": repair_auto_execution,
        "repairClosure": repair_closure,
    }


# Per-entry health signal (v1.7): catalog health fed back into the
# featured row. healthScore (100 - healthPenalty) rates only provable
# faults -- dead/missing download or source links, dead icon /
# screenshots, provably bad APK size flags, provably bad screenshots.
# Completeness stays quality_score's job (a missing icon is a gap,
# not a fault, and is never double-counted here), unknown link
# answers are never penalized, and external-only listings are never
# penalized for having no in-store APK. A dead or missing download
# link also blocks featured outright: the featured row must not
# showcase an app whose install would fail. Everything else is a
# ranking penalty only -- listing, gates and caps are untouched.
HEALTH_PENALTIES = {
    "dead-download-link": 40, "missing-download-link": 40,
    "dead-icon-link": 15, "dead-screenshot-link": 5,
    "dead-source-link": 10, "dead-source-link-external": 25,
    "missing-source-link": 25,
    "apk-size-zero": 25, "apk-size-huge": 15, "bad-screenshot": 5,
}
HEALTH_DEAD_SCREENSHOT_CAP = 15
FEATURED_HEALTH_BLOCKERS = ("dead-download-link",
                            "missing-download-link")


def mark_entry_health(entries, link_health=None,
                      screenshot_quality=None):
    """Stamp healthScore / healthPenalty / healthFlags /
    linkRepairSuggestions on every entry; return a summary.

    Link faults are attributed from link_health's dead/missing rows
    by entry id (rows without an id cannot be attributed and are
    skipped, never smeared over every entry). downloadFlags are read
    from the entry when present (crawl.py stamps them first);
    missing-download-url is the same fault as a missing download
    link and is counted once. linkRepairSuggestions carries this
    entry's slice of link_health.repairSuggestions, highest priority
    first (autoExecution included), plus linkRepairAutoQueuedCount /
    linkRepairManualCount so a reader need not recount the slice.
    Report/ranking only: nothing is dropped or rewritten."""
    link_health = link_health if isinstance(link_health, dict) else {}
    dead_by_id, missing_by_id, repairs_by_id = {}, {}, {}
    for row in link_health.get("deadLinks") or []:
        if isinstance(row, dict) and row.get("id") is not None:
            dead_by_id.setdefault(row["id"], []).append(row.get("kind"))
    for row in link_health.get("missingLinks") or []:
        if isinstance(row, dict) and row.get("id") is not None:
            missing_by_id.setdefault(row["id"], []).append(
                row.get("kind"))
    for row in link_health.get("repairSuggestions") or []:
        if isinstance(row, dict) and row.get("id") is not None:
            repairs_by_id.setdefault(row["id"], []).append(
                {k: v for k, v in row.items()
                 if k not in ("id", "name")})
    closure_by_id = {}
    closure_report = link_health.get("repairClosure")
    if isinstance(closure_report, dict):
        for outcome_key in ("resolved", "stillOpen",
                            "inconclusive", "entryRemoved",
                            "noLongerApplicable"):
            for row in closure_report.get(outcome_key) or []:
                if isinstance(row, dict) \
                        and row.get("id") is not None:
                    closure_by_id.setdefault(
                        row["id"], []).append(row)
    bad_shot_ids = {i for i in (screenshot_quality or {}).get(
        "appsNeedingReview") or [] if i is not None}
    rows = [e for e in entries or [] if isinstance(e, dict)]
    flag_counts, blocked, scores = {}, [], []
    for entry in rows:
        entry_id = entry.get("id")
        dead = dead_by_id.get(entry_id, []) if entry_id is not None \
            else []
        missing = missing_by_id.get(entry_id, []) \
            if entry_id is not None else []
        external = entry.get("downloadPolicy") == "external"
        flags, penalty = [], 0

        def fault(flag, points):
            nonlocal penalty
            flags.append(flag)
            penalty += points
            flag_counts[flag] = flag_counts.get(flag, 0) + 1

        if "download" in dead:
            fault("dead-download-link",
                  HEALTH_PENALTIES["dead-download-link"])
        if "download" in missing:
            fault("missing-download-link",
                  HEALTH_PENALTIES["missing-download-link"])
        if "icon" in dead:
            fault("dead-icon-link", HEALTH_PENALTIES["dead-icon-link"])
        dead_shots = dead.count("screenshot")
        if dead_shots:
            fault("dead-screenshot-link", min(
                HEALTH_DEAD_SCREENSHOT_CAP,
                HEALTH_PENALTIES["dead-screenshot-link"] * dead_shots))
        if "source" in dead:
            fault("dead-source-link", HEALTH_PENALTIES[
                "dead-source-link-external" if external
                else "dead-source-link"])
        if "source" in missing:
            fault("missing-source-link",
                  HEALTH_PENALTIES["missing-source-link"])
        download_flags = entry.get("downloadFlags")
        download_flags = download_flags if isinstance(
            download_flags, (list, tuple)) else []
        if "missing-download-url" in download_flags \
                and "missing-download-link" not in flags \
                and "dead-download-link" not in flags:
            fault("missing-download-link",
                  HEALTH_PENALTIES["missing-download-link"])
        for flag in ("apk-size-zero", "apk-size-huge"):
            if flag in download_flags:
                fault(flag, HEALTH_PENALTIES[flag])
        if entry_id is not None and entry_id in bad_shot_ids:
            fault("bad-screenshot", HEALTH_PENALTIES["bad-screenshot"])
        penalty = min(100, penalty)
        entry["healthPenalty"] = penalty
        entry["healthScore"] = 100 - penalty
        entry["healthFlags"] = flags
        entry["linkRepairSuggestions"] = (
            repairs_by_id.get(entry_id, [])
            if entry_id is not None else [])
        entry["linkRepairAutoQueuedCount"] = sum(
            1 for r in entry["linkRepairSuggestions"]
            if (r.get("autoExecution") or {}).get("status")
            == "queued-next-run")
        entry["linkRepairManualCount"] = sum(
            1 for r in entry["linkRepairSuggestions"]
            if (r.get("autoExecution") or {}).get("status")
            == "manual-required")
        # Last run's repair outcomes for this entry (v1.9
        # closure); empty on the first recorded run.
        entry["linkRepairClosure"] = (
            closure_by_id.get(entry_id, [])
            if entry_id is not None else [])
        entry["linkRepairResolvedCount"] = sum(
            1 for r in entry["linkRepairClosure"]
            if r.get("outcome") == "resolved")
        entry["linkRepairStillOpenCount"] = sum(
            1 for r in entry["linkRepairClosure"]
            if r.get("outcome") == "still-open")
        scores.append(entry["healthScore"])
        if set(flags) & set(FEATURED_HEALTH_BLOCKERS):
            blocked.append(entry_id)
    return {
        "totalApps": len(rows),
        "healthyCount": sum(1 for s in scores if s == 100),
        "flaggedCount": sum(1 for s in scores if s < 100),
        "averageHealthScore": round(float(statistics.mean(scores)), 1)
        if scores else None,
        "minHealthScore": min(scores) if scores else None,
        "flagCounts": dict(sorted(flag_counts.items())),
        "featuredBlockedIds": blocked,
        "featuredBlockedCount": len(blocked),
    }


def health_sort_report(entries):
    """How health moved discovery/list ranking (v1.8): the scaled
    penalty (HEALTH_SORT_WEIGHT x healthPenalty, stamped per entry
    as healthSortPenalty next to baseSortScore / sortScore) and who
    it actually pushed down. Entries the health pass never saw, or
    with a garbage stamp, count as unpenalized -- unknown health is
    neutral, never a guessed penalty. Ranking only: gates, caps
    and listing are untouched."""
    rows = [e for e in entries or [] if isinstance(e, dict)]
    penalized = []
    for entry in rows:
        penalty = entry.get("healthSortPenalty")
        if not isinstance(penalty, (int, float)) \
                or isinstance(penalty, bool):
            penalty = health_sort_penalty(entry)
        if penalty > 0:
            penalized.append({
                "id": entry.get("id"), "name": entry.get("name"),
                "healthScore": entry.get("healthScore"),
                "healthPenalty": entry.get("healthPenalty"),
                "healthSortPenalty": round(float(penalty), 2),
                "baseSortScore": entry.get("baseSortScore"),
                "sortScore": entry.get("sortScore"),
            })
    penalized.sort(key=lambda r: (-r["healthSortPenalty"],
                                  str(r.get("id") or "")))
    return {
        "weight": HEALTH_SORT_WEIGHT,
        "totalApps": len(rows),
        "penalizedCount": len(penalized),
        "unpenalizedCount": len(rows) - len(penalized),
        "maxHealthSortPenalty": penalized[0]["healthSortPenalty"]
        if penalized else 0,
        "penalized": penalized,
        "text": (f"健康分已接入排序：{len(penalized)} 个应用因可证实"
                 f"故障被降权（最多扣 "
                 f"{penalized[0]['healthSortPenalty']} 分）"
                 if penalized else
                 "健康分已接入排序：暂无应用因健康故障被降权"),
    }


def _featured_health_summary(rows):
    """Featured-row health for catalogHealth: how healthy the apps
    actually showcased are, plus who health kept out of the row.
    Descriptive only -- the catalogHealth total and its weights are
    unchanged, and a list with no featured stamps (discovery) reports
    featuredCount 0 with null averages, never a guessed score."""
    featured = [e for e in rows if e.get("featured") is True]
    scores = [e["healthScore"] for e in featured
              if isinstance(e.get("healthScore"), (int, float))
              and not isinstance(e.get("healthScore"), bool)]
    blocked = []
    for entry in rows:
        flags = entry.get("healthFlags")
        flags = set(flags) if isinstance(flags, (list, tuple)) else set()
        download_flags = entry.get("downloadFlags")
        download_flags = set(download_flags) if isinstance(
            download_flags, (list, tuple)) else set()
        if flags & set(FEATURED_HEALTH_BLOCKERS) \
                or "missing-download-url" in download_flags:
            blocked.append(entry.get("id"))
    return {
        "featuredCount": len(featured),
        "averageHealthScore": round(float(statistics.mean(scores)), 1)
        if scores else None,
        "minHealthScore": min(scores) if scores else None,
        "featuredWithHealthFlags": [
            e.get("id") for e in featured if e.get("healthFlags")],
        "featuredWithDeadLinks": [
            e.get("id") for e in featured
            if any(isinstance(f, str) and f.startswith("dead-")
                   and f.endswith("-link")
                   for f in (e.get("healthFlags") or []))],
        "healthBlockedIds": blocked,
        "healthBlockedCount": len(blocked),
    }


# Catalog health trend (v1.9): the health total remembered across
# runs. Each run appends one point (score, component scores, link
# fault counts, mean per-entry health) to the history carried in
# the previous output's healthTrend / catalogHealth.trend, capped
# at HEALTH_TREND_LIMIT points so the JSON cannot grow forever.
# A previous catalog that predates the trend but carries a
# catalogHealth score seeds the history with that point, so the
# first v1.9 run already compares against last run. Deltas and
# direction are computed over scored points only; an unscored run
# (empty catalog) is recorded with score null and never treated
# as 0. Direction needs a full point of movement -- smaller wiggles
# are "stable", not a trend. Report only: the trend gates nothing.
HEALTH_TREND_LIMIT = 48
HEALTH_TREND_DIRECTION_THRESHOLD = 1.0
_HEALTH_TREND_COMPONENTS = ("completeness", "freshness", "links",
                            "integrity")
_HEALTH_TREND_SPARK = "▁▂▃▄▅▆▇█"


def _parse_health_time(value):
    """Aware datetime from an ISO timestamp, or None (unknown is
    never guessed)."""
    if not isinstance(value, str) or not value.strip():
        return None
    try:
        parsed = datetime.fromisoformat(
            value.strip().replace("Z", "+00:00"))
    except ValueError:
        return None
    if parsed.tzinfo is None:
        parsed = parsed.replace(tzinfo=timezone.utc)
    return parsed


def _health_number(value):
    """Finite float from a JSON number, else None (bool excluded)."""
    if isinstance(value, bool) \
            or not isinstance(value, (int, float)):
        return None
    number = float(value)
    return number if math.isfinite(number) else None


def _health_count(value):
    """Non-negative int count, else None."""
    if isinstance(value, bool) or not isinstance(value, int) \
            or value < 0:
        return None
    return value


def _health_trend_point(generated_at, score, grade, total_apps,
                        components, link_health, entries):
    """One trend point from this run's reports. Component scores
    and link counts stay null when unprovable, never 0."""
    link_health = link_health if isinstance(link_health, dict) \
        else {}
    status_counts = link_health.get("statusCounts")
    status_counts = status_counts if isinstance(
        status_counts, dict) else {}
    entry_scores = [
        _health_number(e.get("healthScore"))
        for e in entries or [] if isinstance(e, dict)]
    entry_scores = [s for s in entry_scores if s is not None]
    return {
        "generatedAt": generated_at,
        "score": round(score, 1) if score is not None else None,
        "grade": grade,
        "totalApps": _health_count(total_apps),
        "components": {
            name: (round(components[name], 1)
                   if components.get(name) is not None else None)
            for name in _HEALTH_TREND_COMPONENTS},
        "deadCount": _health_count(link_health.get("deadCount")),
        "missingCount": _health_count(
            link_health.get("missingCount")),
        "unknownCount": _health_count(status_counts.get("unknown")),
        "repairSuggestionCount": _health_count(
            link_health.get("repairSuggestionCount")),
        "averageHealthScore": round(
            float(statistics.mean(entry_scores)), 1)
        if entry_scores else None,
        "flaggedCount": sum(1 for s in entry_scores if s < 100)
        if entry_scores else None,
    }


def _clean_health_trend_point(point):
    """Validated history point from a previous output, or None for
    garbage. A point needs a parseable timestamp; its score may be
    null (an unscored run) but never a non-number."""
    if not isinstance(point, dict) \
            or _parse_health_time(point.get("generatedAt")) is None:
        return None
    score = _health_number(point.get("score"))
    if point.get("score") is not None and score is None:
        return None
    components = point.get("components")
    components = components if isinstance(components, dict) else {}
    return {
        "generatedAt": point["generatedAt"],
        "score": round(max(0.0, min(100.0, score)), 1)
        if score is not None else None,
        "grade": point.get("grade")
        if isinstance(point.get("grade"), str) else None,
        "totalApps": _health_count(point.get("totalApps")),
        "components": {
            name: (round(max(0.0, min(100.0, value)), 1)
                   if (value := _health_number(
                       components.get(name))) is not None else None)
            for name in _HEALTH_TREND_COMPONENTS},
        "deadCount": _health_count(point.get("deadCount")),
        "missingCount": _health_count(point.get("missingCount")),
        "unknownCount": _health_count(point.get("unknownCount")),
        "repairSuggestionCount": _health_count(
            point.get("repairSuggestionCount")),
        "averageHealthScore": (
            round(max(0.0, min(100.0, value)), 1)
            if (value := _health_number(
                point.get("averageHealthScore"))) is not None
            else None),
        "flaggedCount": _health_count(point.get("flaggedCount")),
    }


def _previous_health_trend_points(previous_trend,
                                  previous_catalog_health,
                                  previous_generated_at):
    """History points carried over from the previous output:
    healthTrend.history when present, else one seed point from a
    pre-trend catalogHealth score. Sorted oldest first, capped."""
    history = previous_trend.get("history") \
        if isinstance(previous_trend, dict) else None
    points = []
    if isinstance(history, list):
        points = [p for p in (_clean_health_trend_point(raw)
                              for raw in history) if p is not None]
    if not points and isinstance(previous_catalog_health, dict) \
            and previous_generated_at:
        components = previous_catalog_health.get("components")
        components = components if isinstance(components, dict) \
            else {}
        seed = _clean_health_trend_point({
            "generatedAt": previous_generated_at,
            "score": previous_catalog_health.get("score"),
            "grade": previous_catalog_health.get("grade"),
            "totalApps": previous_catalog_health.get("totalApps"),
            "components": {
                name: (components.get(name) or {}).get("score")
                if isinstance(components.get(name), dict) else None
                for name in _HEALTH_TREND_COMPONENTS},
        })
        if seed is not None and seed["score"] is not None:
            points = [seed]
    points.sort(key=lambda p: _parse_health_time(p["generatedAt"]))
    return points[-HEALTH_TREND_LIMIT:]


def _health_trend_direction(delta):
    """Direction word for a score delta; None stays unknown and a
    sub-threshold wiggle is stable, not a trend."""
    if delta is None:
        return "unknown"
    if delta >= HEALTH_TREND_DIRECTION_THRESHOLD:
        return "improving"
    if delta <= -HEALTH_TREND_DIRECTION_THRESHOLD:
        return "declining"
    return "stable"


_HEALTH_TREND_DIRECTION_LABELS = {
    "improving": "在变好", "declining": "在变差",
    "stable": "基本持平", "unknown": "还看不出趋势",
}


def health_trend_report(catalog_health, link_health=None,
                        entries=None, previous_trend=None,
                        previous_catalog_health=None,
                        previous_generated_at=None,
                        generated_at=None):
    """Top-level `healthTrend` (also catalogHealth.trend): this
    run's health point appended to the carried-over history, with
    deltas versus the previous scored point and the oldest point
    in the window, per-component deltas, best/worst, a sparkline
    string for display, and one plain-text line. Re-running with
    the same generatedAt replaces that point instead of doubling
    it. Unknown scores stay null throughout."""
    catalog_health = catalog_health if isinstance(
        catalog_health, dict) else {}
    components = catalog_health.get("components")
    components = components if isinstance(components, dict) else {}
    component_scores = {
        name: _health_number(
            (components.get(name) or {}).get("score"))
        if isinstance(components.get(name), dict) else None
        for name in _HEALTH_TREND_COMPONENTS}
    score = _health_number(catalog_health.get("score"))
    current = _health_trend_point(
        generated_at, score, catalog_health.get("grade"),
        catalog_health.get("totalApps"), component_scores,
        link_health, entries)
    history = _previous_health_trend_points(
        previous_trend, previous_catalog_health,
        previous_generated_at)
    if generated_at and _parse_health_time(generated_at) is not None:
        history = [p for p in history
                   if p["generatedAt"] != generated_at]
        history.append(current)
        history.sort(
            key=lambda p: _parse_health_time(p["generatedAt"]))
        history = history[-HEALTH_TREND_LIMIT:]
    scored = [p for p in history if p["score"] is not None]
    current_score = current["score"]
    previous_scored = next(
        (p for p in reversed(scored)
         if p["generatedAt"] != generated_at), None)
    delta_previous = round(current_score
                           - previous_scored["score"], 1) \
        if current_score is not None and previous_scored else None
    oldest_scored = scored[0] if scored else None
    delta_window = round(current_score - oldest_scored["score"], 1) \
        if current_score is not None and oldest_scored \
        and oldest_scored["generatedAt"] != generated_at else None
    direction = _health_trend_direction(delta_previous)
    window_direction = _health_trend_direction(delta_window)
    component_deltas = {}
    for name in _HEALTH_TREND_COMPONENTS:
        now_value = current["components"][name]
        before = previous_scored["components"][name] \
            if previous_scored else None
        component_deltas[name] = round(now_value - before, 1) \
            if now_value is not None and before is not None else None
    best = max(scored, key=lambda p: p["score"]) if scored else None
    worst = min(scored, key=lambda p: p["score"]) if scored else None
    if scored:
        low = min(p["score"] for p in scored)
        high = max(p["score"] for p in scored)
        sparkline = "".join(
            _HEALTH_TREND_SPARK[
                3 if high == low else min(
                    len(_HEALTH_TREND_SPARK) - 1,
                    int((p["score"] - low) / (high - low)
                        * len(_HEALTH_TREND_SPARK)))]
            for p in scored)
    else:
        sparkline = ""
    if current_score is None:
        text = "目录健康趋势：本轮健康总分未知，趋势暂不可比"
    elif delta_previous is None:
        text = (f"目录健康趋势：首次记录 {current_score} 分，"
                "下一轮起就能看出涨跌")
    else:
        sign = "+" if delta_previous > 0 else ""
        text = (f"目录健康趋势：本轮 {current_score} 分，"
                f"较上一轮 {sign}{delta_previous} 分"
                f"（{_HEALTH_TREND_DIRECTION_LABELS[direction]}），"
                f"共记录 {len(history)} 轮")
    return {
        "current": current,
        "history": history,
        "pointCount": len(history),
        "scoredPointCount": len(scored),
        "limit": HEALTH_TREND_LIMIT,
        "previousScore": previous_scored["score"]
        if previous_scored else None,
        "previousGeneratedAt": previous_scored["generatedAt"]
        if previous_scored else None,
        "deltaFromPrevious": delta_previous,
        "deltaFromOldest": delta_window,
        "direction": direction,
        "directionLabel": _HEALTH_TREND_DIRECTION_LABELS[direction],
        "windowDirection": window_direction,
        "componentDeltas": component_deltas,
        "averageScore": round(float(statistics.mean(
            [p["score"] for p in scored])), 1) if scored else None,
        "bestScore": best["score"] if best else None,
        "bestAt": best["generatedAt"] if best else None,
        "worstScore": worst["score"] if worst else None,
        "worstAt": worst["generatedAt"] if worst else None,
        "sparkline": sparkline,
        "text": text,
    }


# Catalog health total: one 0-100 score the app can show as-is, built
# from four components so the weak spot is named, not hidden inside
# the total. A component with nothing provable to rate (no dated
# releases, no patrolled links, empty catalog) scores None and its
# weight is redistributed over the rest -- unknown is never a guessed
# 0 or 100, the same rule as every report above.
HEALTH_WEIGHTS = {"completeness": 35, "freshness": 20,
                  "links": 25, "integrity": 20}
_HEALTH_FRESHNESS_SCORE = {"very-active": 100, "active": 85,
                           "quiet": 60, "dormant": 30, "stale": 0}
_HEALTH_DOWNLOAD_BAD = {"apk-size-zero", "apk-size-huge",
                        "missing-download-url"}
_HEALTH_EXTERNAL_BAD = {"external-stale",
                        "external-missing-source-url",
                        "external-missing-version",
                        "external-missing-published-at",
                        "external-missing-history"}


def _health_grade(score):
    """(grade, plain label) for a health total; None is unknown."""
    if score is None:
        return ("unknown", "未知")
    if score >= 90:
        return ("excellent", "优秀")
    if score >= 75:
        return ("good", "良好")
    if score >= 60:
        return ("fair", "一般")
    if score >= 40:
        return ("poor", "较差")
    return ("critical", "很差")


def catalog_health_report(entries, link_health=None,
                          duplicate_pending=None,
                          screenshot_quality=None, now=None,
                          previous_trend=None,
                          previous_catalog_health=None,
                          previous_generated_at=None,
                          generated_at=None):
    """Top-level `catalogHealth` total score (0-100) over the final
    entries. Components: completeness (mean per-entry record score,
    see _health_completeness), freshness (activity levels, dateless
    entries excluded, never guessed), links (ok share of provable
    link outcomes plus missing links, from link_health; unknown
    answers excluded), integrity (share of apps untouched by
    duplicate-confirmation backlog, provably bad screenshots,
    provably bad download flags and external problem flags;
    apk-size-unknown and license-now-allowed are not faults and
    never counted). A `featured` sub-report describes the health of
    the showcased row and who a dead/missing download link kept out
    of it; it does not move the total. Report only: the score gates
    nothing."""
    rows = [e if isinstance(e, dict) else {} for e in entries or []]
    total_apps = len(rows)
    scores = [max(0.0, min(100.0, _health_completeness(e)))
              for e in rows]
    buckets = {"0-39": 0, "40-59": 0, "60-79": 0, "80-100": 0}
    for score in scores:
        buckets["0-39" if score < 40 else "40-59" if score < 60
                else "60-79" if score < 80 else "80-100"] += 1
    completeness = {
        "score": round(float(statistics.mean(scores)), 1)
        if scores else None,
        "weight": HEALTH_WEIGHTS["completeness"],
        "averageQuality": round(statistics.mean(scores), 1)
        if scores else None,
        "minQuality": round(min(scores), 1) if scores else None,
        "qualityBuckets": buckets,
    }
    level_counts = {level: 0 for level in ACTIVITY_LEVELS}
    fresh_points = []
    for entry in rows:
        activity = entry.get("activity")
        level = activity.get("level") \
            if isinstance(activity, dict) else None
        if level not in level_counts:
            level = activity_signal(entry, now)["level"]
        level_counts[level] += 1
        if level in _HEALTH_FRESHNESS_SCORE:
            fresh_points.append(_HEALTH_FRESHNESS_SCORE[level])
    freshness = {
        "score": round(float(statistics.mean(fresh_points)), 1)
        if fresh_points else None,
        "weight": HEALTH_WEIGHTS["freshness"],
        "levelCounts": level_counts,
        "knownCount": len(fresh_points),
        "unknownCount": level_counts["unknown"],
        "staleCount": level_counts["stale"],
    }
    link_health = link_health if isinstance(link_health, dict) else {}
    link_counts = link_health.get("statusCounts") or {}
    ok = link_counts.get("ok") or 0
    dead = link_counts.get("dead") or 0
    missing = link_health.get("missingCount") or 0
    link_denom = ok + dead + missing
    links = {
        "score": round(100.0 * ok / link_denom, 1)
        if link_denom else None,
        "weight": HEALTH_WEIGHTS["links"],
        "okCount": ok, "deadCount": dead, "missingCount": missing,
        "unknownCount": link_counts.get("unknown") or 0,
    }
    download_flagged = sum(
        1 for e in rows if _HEALTH_DOWNLOAD_BAD
        & set(e.get("downloadFlags") or []))
    external_flagged = sum(
        1 for e in rows if _HEALTH_EXTERNAL_BAD
        & set(e.get("externalFlags") or []))
    screenshot_bad_apps = len(
        (screenshot_quality or {}).get("appsNeedingReview") or [])
    pending = duplicate_pending if isinstance(
        duplicate_pending, int) and duplicate_pending > 0 else 0
    affected = (pending + screenshot_bad_apps + download_flagged
                + external_flagged)
    integrity = {
        "score": round(float(
            100.0 * (1 - min(1.0, affected / total_apps))), 1)
        if total_apps else None,
        "weight": HEALTH_WEIGHTS["integrity"],
        "duplicatePendingCount": pending,
        "screenshotBadAppCount": screenshot_bad_apps,
        "downloadFlaggedCount": download_flagged,
        "externalFlaggedCount": external_flagged,
        "affectedCount": affected,
    }
    components = {"completeness": completeness,
                  "freshness": freshness, "links": links,
                  "integrity": integrity}
    scored = {name: c for name, c in components.items()
              if c["score"] is not None}
    weight_sum = sum(c["weight"] for c in scored.values())
    total = round(float(
        sum(c["score"] * c["weight"] for c in scored.values())
        / weight_sum), 1) if weight_sum else None
    grade, label = _health_grade(total)
    weakest = min(scored, key=lambda n: scored[n]["score"]) \
        if scored else None
    # Health trend (v1.9): this run's point appended to the
    # history carried in the previous output; see
    # health_trend_report. Descriptive only, gates nothing.
    health_trend = health_trend_report(
        {"score": total, "grade": grade, "totalApps": total_apps,
         "components": components},
        link_health=link_health, entries=rows,
        previous_trend=previous_trend,
        previous_catalog_health=previous_catalog_health,
        previous_generated_at=previous_generated_at,
        generated_at=generated_at)
    return {
        "score": total,
        "grade": grade,
        "gradeLabel": label,
        "totalApps": total_apps,
        "components": components,
        "featured": _featured_health_summary(rows),
        "trend": health_trend,
        "weakestComponent": weakest,
        "text": (f"目录健康总分 {total}（{label}）"
                 if total is not None else "目录健康总分未知"),
    }


# Official image trees, most-likely first. Locales: en-US is the
# canonical fastlane/F-Droid locale; zh-CN and zh-Hans cover projects
# that only publish Chinese store metadata. Roots: the standard
# fastlane tree, the metadata/android tree some projects use instead,
# and the bare metadata tree (e.g. KOReader's metadata/en-US/images).
IMAGE_LOCALES = ("en-US", "zh-CN", "zh-Hans")
METADATA_IMAGE_ROOTS = (
    "fastlane/metadata/android", "metadata/android", "metadata")
# Repo screenshot folders outside store metadata; only ever used after
# the real phoneScreenshots trees, and only verified image URLs.
GITHUB_SCREENSHOT_DIRS = (".github/screenshots", ".github")
_SCREENSHOT_NAME_RE = re.compile(r"screenshot|screen[-_ ]?shot", re.I)
_NON_SCREENSHOT_RE = re.compile(
    r"icon|logo|banner|badge|feature[-_ ]?graphic", re.I)
IMAGE_EXTS = (".png", ".jpg", ".jpeg", ".webp")


def catalog_coverage_report(results):
    """目录规模与覆盖报告 (v2.0): how big the catalog is and how
    complete its records are, as one top-level `coverage` object the
    app's coverage page can render without recomputing anything.
    crawl.py stamps it over the final catalog, discover.py over the
    discovered list as it ships. Report only: it reads the finished
    entries, gates nothing, promotes nothing and mirrors nothing
    (officialSourceOnly / mirrorAllowed say so in the output).
    Garbage or missing fields count as not covered, never raise;
    a percent is None when nothing is eligible to cover (an empty
    catalog, or no in-store app for the digest row), matching the
    downloadHealth digest convention."""
    entries = [e for e in results if isinstance(e, dict)] \
        if isinstance(results, (list, tuple)) else []
    total = len(entries)

    def text_of(entry, key):
        value = entry.get(key)
        return value.strip() if isinstance(value, str) else ""

    def count_by(key, default):
        tally = {}
        for entry in entries:
            value = text_of(entry, key) or default
            tally[value] = tally.get(value, 0) + 1
        return dict(sorted(tally.items()))

    def row(count, eligible):
        return {
            "count": count,
            "eligibleCount": eligible,
            "percent": round(100.0 * count / eligible, 1)
            if eligible else None,
        }

    def has_list(entry, key):
        value = entry.get(key)
        return isinstance(value, (list, tuple)) and any(
            isinstance(item, (str, dict)) and item
            for item in value)

    def apk_of(entry):
        apk = entry.get("apk")
        return apk if isinstance(apk, dict) else {}

    in_store = [e for e in entries
                if e.get("downloadPolicy") != "external"]
    field_coverage = {
        "icon": row(sum(1 for e in entries if text_of(e, "iconUrl")),
                    total),
        "screenshots": row(
            sum(1 for e in entries if has_list(e, "screenshots")),
            total),
        "permissions": row(
            sum(1 for e in entries if has_list(e, "permissions")),
            total),
        "history": row(
            sum(1 for e in entries if has_list(e, "history")), total),
        # Digest only exists for in-store downloads; external-only
        # listings are not eligible and never counted missing.
        "digest": row(
            sum(1 for e in in_store
                if isinstance(apk_of(e).get("digest"), str)
                and apk_of(e)["digest"].strip()),
            len(in_store)),
        "releaseNotes": row(
            sum(1 for e in entries if text_of(e, "releaseNotes")),
            total),
        "publishedAt": row(
            sum(1 for e in entries if text_of(e, "publishedAt")),
            total),
        "stars": row(
            sum(1 for e in entries
                if isinstance(e.get("stars"), int)
                and not isinstance(e.get("stars"), bool)),
            total),
        "intro": row(
            sum(1 for e in entries
                if text_of(e, "intro") or text_of(e, "description")),
            total),
        "version": row(
            sum(1 for e in entries if text_of(e, "version")), total),
    }
    qualities = [e["quality"] for e in entries
                 if isinstance(e.get("quality"), (int, float))
                 and not isinstance(e.get("quality"), bool)]
    buckets = {"0-39": 0, "40-59": 0, "60-79": 0, "80-99": 0,
               "100": 0}
    for quality in qualities:
        if quality >= 100:
            buckets["100"] += 1
        elif quality >= 80:
            buckets["80-99"] += 1
        elif quality >= 60:
            buckets["60-79"] += 1
        elif quality >= 40:
            buckets["40-59"] += 1
        else:
            buckets["0-39"] += 1
    sizes = []
    largest = None
    for entry in in_store:
        size = apk_of(entry).get("size")
        if isinstance(size, (int, float)) \
                and not isinstance(size, bool) and size > 0:
            sizes.append(size)
            if largest is None or size > largest["size"]:
                largest = {"id": entry.get("id"),
                           "name": entry.get("name"), "size": size}
    screenshot_total = sum(
        len([s for s in e["screenshots"]
             if isinstance(s, str) and s.strip()])
        for e in entries if isinstance(e.get("screenshots"),
                                        (list, tuple)))
    apps_with_shots = field_coverage["screenshots"]["count"]
    by_origin = count_by("origin", "curated")
    by_policy = count_by("downloadPolicy", "in-store")
    by_category = count_by("category", "未分类")
    by_license = count_by("license", "未标注")
    source_tally = {}
    for entry in entries:
        source = entry.get("source")
        kind = source.get("type") if isinstance(source, dict) else None
        kind = kind.strip() if isinstance(kind, str) and kind.strip() \
            else "unknown"
        source_tally[kind] = source_tally.get(kind, 0) + 1
    authors = {text_of(e, "author").casefold() for e in entries
               if text_of(e, "author")}

    def pct(key):
        percent = field_coverage[key]["percent"]
        return "—" if percent is None else f"{percent}%"

    return {
        "totalApps": total,
        "curatedCount": by_origin.get("curated", 0),
        "discoveredCount": total - by_origin.get("curated", 0),
        "inStoreCount": len(in_store),
        "externalCount": total - len(in_store),
        "featuredCount": sum(1 for e in entries if e.get("featured")),
        "staleCount": sum(1 for e in entries if e.get("stale")),
        "categoryCount": len(by_category),
        "licenseCount": len(by_license),
        "authorCount": len(authors),
        "countsByOrigin": by_origin,
        "countsByPolicy": by_policy,
        "countsByCategory": by_category,
        "countsBySourceType": dict(sorted(source_tally.items())),
        "countsByLicense": by_license,
        "fieldCoverage": field_coverage,
        "quality": {
            "ratedCount": len(qualities),
            "average": round(sum(qualities) / len(qualities), 1)
            if qualities else None,
            "min": min(qualities) if qualities else None,
            "max": max(qualities) if qualities else None,
            "buckets": buckets,
        },
        "apkSize": {
            "knownCount": len(sizes),
            "unknownInStoreCount": len(in_store) - len(sizes),
            "totalBytes": int(sum(sizes)),
            "averageBytes": int(round(sum(sizes) / len(sizes)))
            if sizes else None,
            "medianBytes": int(statistics.median(sizes))
            if sizes else None,
            "largest": largest,
        },
        "screenshots": {
            "total": screenshot_total,
            "appsWith": apps_with_shots,
            "averagePerAppWith": round(
                screenshot_total / apps_with_shots, 1)
            if apps_with_shots else None,
        },
        "officialSourceOnly": True,
        "mirrorAllowed": False,
        "text": (
            f"目录覆盖：共 {total} 个（精选 "
            f"{by_origin.get('curated', 0)}/自动发现 "
            f"{total - by_origin.get('curated', 0)}，店内 "
            f"{len(in_store)}/外部 {total - len(in_store)}），"
            f"图标 {pct('icon')}、截图 {pct('screenshots')}、"
            f"权限 {pct('permissions')}、历史 {pct('history')}、"
            f"摘要校验 {pct('digest')}（店内）"),
    }


def _dedupe(urls):
    seen, out = set(), []
    for url in urls:
        if url not in seen:
            seen.add(url)
            out.append(url)
    return out


def icon_candidates(repo, package):
    """Every official icon URL worth probing, best first: store
    metadata trees, the F-Droid repo icon, .github/repo-root icons,
    then launcher icons in mipmap folders."""
    candidates = []
    if repo:
        for root in METADATA_IMAGE_ROOTS:
            for locale in IMAGE_LOCALES:
                candidates.append(
                    f"https://raw.githubusercontent.com/{repo}/HEAD/"
                    f"{root}/{locale}/images/icon.png")
    if package:
        for locale in IMAGE_LOCALES:
            candidates.append(
                f"https://f-droid.org/repo/{package}/{locale}/icon.png")
    if repo:
        for path in (".github/icon.png", ".github/images/icon.png",
                     "icon.png"):
            candidates.append(
                f"https://raw.githubusercontent.com/{repo}/HEAD/{path}")
        for density in ("xxxhdpi", "xxhdpi", "xhdpi"):
            for prefix in ("app/src/main/res", "android/app/src/main/res",
                           "src/main/res", "manager/src/main/res",
                           "androidApp/src/main/res"):
                for name in ("ic_launcher.png", "ic_launcher.webp",
                             "ic_launcher_round.png"):
                    candidates.append(
                        f"https://raw.githubusercontent.com/{repo}/HEAD/"
                        f"{prefix}/mipmap-{density}/{name}")
    return _dedupe(candidates)


def probe_icon(app, previous_entry):
    """Official icon for apps that do not have one yet; only verified
    image URLs are returned, and a previously verified icon is kept
    without re-probing. See icon_candidates for the probe order."""
    if app.get("iconUrl"):
        return app["iconUrl"]
    if previous_entry and previous_entry.get("iconUrl"):
        return previous_entry["iconUrl"]
    repo = app["source"].get("repo") \
        if app["source"]["type"] == "github" else None
    pkg = app["source"].get("package") or app.get("packageName")
    for url in icon_candidates(repo, pkg):
        if verify_image(url):
            return url
    return None


def natural_key(name):
    return [int(p) if p.isdigit() else p.lower()
            for p in re.split(r"(\d+)", name)]


def screenshot_listing_paths():
    """Repo folders to list via the contents API, best first: every
    metadata root in en-US, then zh-CN, then zh-Hans, then the
    .github screenshot folders as a last resort."""
    paths = [f"{root}/{locale}/images/phoneScreenshots"
             for locale in IMAGE_LOCALES
             for root in METADATA_IMAGE_ROOTS]
    return paths + list(GITHUB_SCREENSHOT_DIRS)


def _screenshot_files(path, listing):
    """Image files in a contents listing that plausibly are phone
    screenshots. Store-metadata folders are taken as-is; .github
    folders drop icons/logos/banners/badges, and the .github root
    itself only counts files actually named like screenshots."""
    files = [f for f in listing
             if isinstance(f, dict) and f.get("type") == "file"
             and f.get("name", "").lower().endswith(IMAGE_EXTS)]
    if path.startswith(".github"):
        files = [f for f in files
                 if not _NON_SCREENSHOT_RE.search(f["name"])]
        if path == ".github":
            files = [f for f in files
                     if _SCREENSHOT_NAME_RE.search(f["name"])]
    files.sort(key=lambda f: natural_key(f["name"]))
    return files


def list_repo_screenshots(repo, token):
    """Screenshot URLs from the repo's own metadata/.github folders,
    via the GitHub contents API (real file names, not guesses), each
    verified to serve an image, at most 6 from the first folder that
    has any. Needs a token to stay well inside rate limits.

    Returns [] when every folder definitively has nothing (404 or no
    usable images) so the caller need not re-probe the same paths
    numerically, or None when the answer is unknown (no token, or a
    non-404 API failure) and numeric probing is still worthwhile."""
    if not token:
        return None
    unknown = False
    for path in screenshot_listing_paths():
        url = f"https://api.github.com/repos/{repo}/contents/{path}"
        try:
            _, listing, _ = http_get_json(url, None, token)
        except urllib.error.HTTPError as e:
            if e.code != 404:
                unknown = True
            continue
        except Exception:
            unknown = True
            continue
        if not isinstance(listing, list):
            continue
        urls = []
        for f in _screenshot_files(path, listing)[:12]:
            url = f.get("download_url") or (
                f"https://raw.githubusercontent.com/{repo}/HEAD/{path}/"
                f"{f['name']}")
            if verify_screenshot(url):
                urls.append(url)
            if len(urls) >= 6:
                break
        if urls:
            return urls
    return None if unknown else []


def probe_numeric_screenshots(bases):
    """Verified 1.png..6.png style screenshots under the first base that
    has any. Locales/sources are never mixed in one list."""
    for base in bases:
        urls, exts = [], ("png", "jpg", "webp")
        for i in range(1, 7):
            for ext in exts:
                url = f"{base}/{i}.{ext}"
                if verify_screenshot(url):
                    urls.append(url)
                    exts = (ext,)  # one naming scheme per folder
                    break
            else:
                if urls or i >= 2:
                    break  # first gap ends the run; no 1/2 => no folder
        if urls:
            return urls
    return []


def screenshot_numeric_bases(repo, package, include_repo=True):
    """Numeric-probing bases mirroring screenshot_listing_paths, plus
    the F-Droid repo image tree for the same package."""
    bases = []
    if repo and include_repo:
        for path in screenshot_listing_paths():
            if path == ".github":
                continue  # root files are named, never 1.png-style
            bases.append(
                f"https://raw.githubusercontent.com/{repo}/HEAD/{path}")
    if package:
        for locale in IMAGE_LOCALES:
            bases.append(
                f"https://f-droid.org/repo/{package}/{locale}"
                "/phoneScreenshots")
    return _dedupe(bases)


def probe_screenshots(app, previous_entry, token=None):
    """Official screenshots only, verified reachable, at most 6: the
    repo's metadata/.github folders listed via the contents API, else
    numeric probing of the same trees and the F-Droid images for the
    same package. A previously verified list is kept as-is. When the
    contents listing definitively found nothing in the repo, numeric
    probing skips the repo trees instead of re-asking the same paths."""
    if app.get("screenshots"):
        # List-supplied (curated/discovered) screenshots face the
        # dimension gate every run; if every one is provably bad,
        # fall through and probe the official trees afresh.
        kept = filter_screenshots(app["screenshots"])[:6]
        if kept:
            return kept
    if previous_entry and previous_entry.get("screenshots"):
        # Previously verified list kept as-is (no per-run re-probe);
        # backfill_image_gaps purges bad dimensions when the
        # version moves, same as dead URLs.
        return previous_entry["screenshots"][:6]
    repo = app["source"].get("repo") \
        if app["source"]["type"] == "github" else None
    pkg = app["source"].get("package") or app.get("packageName")
    include_repo = True
    if repo:
        urls = list_repo_screenshots(repo, token)
        if urls:
            return urls
        include_repo = urls is None
    return probe_numeric_screenshots(
        screenshot_numeric_bases(repo, pkg, include_repo))


# Expanded official image paths for the gap-targeted second pass:
# locales and repo folders the first pass deliberately does not spend
# requests on for every app, tried only for entries still missing an
# icon/screenshots after it. Still official sources only (the
# project's own repo trees / F-Droid repo tree), still verified.
EXTRA_IMAGE_LOCALES = ("en", "zh-TW")
EXPANDED_SCREENSHOT_DIRS = (
    "screenshots", "docs/screenshots", "images/screenshots",
    "assets/screenshots", "fastlane/screenshots", "docs/images")
GAP_BACKFILL_CAP = 12


def expanded_icon_candidates(repo, pkg):
    """Official icon URLs beyond icon_candidates: extra-locale store
    metadata, .jpg/.webp store icons, drawable launcher icons."""
    candidates = []
    if repo:
        for root in METADATA_IMAGE_ROOTS:
            for locale in EXTRA_IMAGE_LOCALES:
                candidates.append(
                    f"https://raw.githubusercontent.com/{repo}/HEAD/"
                    f"{root}/{locale}/images/icon.png")
        for ext in ("jpg", "webp"):
            candidates.append(
                f"https://raw.githubusercontent.com/{repo}/HEAD/"
                f"fastlane/metadata/android/en-US/images/icon.{ext}")
        for path in ("app/src/main/res/drawable-xxxhdpi/ic_launcher.png",
                     "app/src/main/res/drawable/ic_launcher.png",
                     "app/src/main/res/drawable/ic_launcher.webp",
                     "android/app/src/main/res/drawable-xxxhdpi/"
                     "ic_launcher.png"):
            candidates.append(
                f"https://raw.githubusercontent.com/{repo}/HEAD/{path}")
    if pkg:
        for locale in EXTRA_IMAGE_LOCALES:
            candidates.append(
                f"https://f-droid.org/repo/{pkg}/{locale}/icon.png")
    standard = set(icon_candidates(repo, pkg))
    return [u for u in _dedupe(candidates) if u not in standard]


def probe_expanded_icon(app):
    repo = app["source"].get("repo") \
        if app["source"]["type"] == "github" else None
    pkg = app["source"].get("package") or app.get("packageName")
    for url in expanded_icon_candidates(repo, pkg):
        if verify_image(url):
            return url
    return None


def _expanded_screenshot_files(path, listing):
    """Screenshot-plausible files in an expanded folder listing.
    Folders named screenshots are taken as-is (minus icon/logo/
    banner files); docs/images is a mixed bag, so only files named
    like screenshots count there."""
    files = [f for f in listing
             if isinstance(f, dict) and f.get("type") == "file"
             and f.get("name", "").lower().endswith(IMAGE_EXTS)
             and not _NON_SCREENSHOT_RE.search(f["name"])]
    if path == "docs/images":
        files = [f for f in files
                 if _SCREENSHOT_NAME_RE.search(f["name"])]
    files.sort(key=lambda f: natural_key(f["name"]))
    return files


def expanded_screenshot_listing_paths():
    paths = [f"{root}/{locale}/images/phoneScreenshots"
             for locale in EXTRA_IMAGE_LOCALES
             for root in METADATA_IMAGE_ROOTS]
    paths += [f"fastlane/metadata/android/en-US/images/{kind}"
              for kind in ("sevenInchScreenshots",
                           "tenInchScreenshots")]
    return paths + list(EXPANDED_SCREENSHOT_DIRS)


def probe_expanded_screenshots(app, token=None):
    """Verified screenshots from expanded official folders only:
    contents-API listing of extra-locale/tablet/docs screenshot
    trees, else numeric probing of the extra-locale phone trees and
    the F-Droid extra-locale tree. At most 6, one folder only."""
    repo = app["source"].get("repo") \
        if app["source"]["type"] == "github" else None
    pkg = app["source"].get("package") or app.get("packageName")
    if repo and token:
        for path in expanded_screenshot_listing_paths():
            url = f"https://api.github.com/repos/{repo}/contents/{path}"
            try:
                _, listing, _ = http_get_json(url, None, token)
            except Exception:
                continue
            if not isinstance(listing, list):
                continue
            urls = []
            for f in _expanded_screenshot_files(path, listing)[:12]:
                furl = f.get("download_url") or (
                    f"https://raw.githubusercontent.com/{repo}/HEAD/"
                    f"{path}/{f['name']}")
                if verify_screenshot(furl):
                    urls.append(furl)
                if len(urls) >= 6:
                    break
            if urls:
                return urls
    bases = []
    if repo:
        for root in METADATA_IMAGE_ROOTS:
            for locale in EXTRA_IMAGE_LOCALES:
                bases.append(
                    f"https://raw.githubusercontent.com/{repo}/HEAD/"
                    f"{root}/{locale}/images/phoneScreenshots")
    if pkg:
        for locale in EXTRA_IMAGE_LOCALES:
            bases.append(
                f"https://f-droid.org/repo/{pkg}/{locale}"
                "/phoneScreenshots")
    return probe_numeric_screenshots(_dedupe(bases))


def backfill_image_gaps(results, apps_by_id, previous, token=None,
                        cap=GAP_BACKFILL_CAP, icon_prober=None,
                        screenshot_prober=None, image_status=None,
                        screenshot_status=None):
    """Gap-targeted icon/screenshot backfill over final entries.

    Only entries whose completeness_gaps name icon/screenshots are
    probed (persistent gaps — already missing in the previous
    catalog — first, then both-missing, then stars), at most `cap`
    entries per run so the expanded probe cannot blow the request
    budget. Before that, icon/screenshot URLs carried over from the
    previous catalog are re-verified when the version moved: dead
    URLs are dropped and the entry joins the gap queue (with the
    standard candidates retried too, since the first pass kept the
    old URL without probing); unknown answers keep the URL.
    Probers/status are injectable for tests. Returns the top-level
    `gapBackfill` summary; still-missing lists cover every gap
    entry, attempted or capped out, so nothing is hidden."""
    image_status = image_status or image_url_status
    screenshot_status = screenshot_status \
        or screenshot_dimensions_status

    def default_icon(app, include_standard):
        if include_standard:
            found = probe_icon(app, None)
            if found:
                return found
        return probe_expanded_icon(app)

    def default_shots(app, include_standard):
        if include_standard:
            found = probe_screenshots(app, None, token)
            if found:
                return found
        return probe_expanded_screenshots(app, token)

    icon_prober = icon_prober or default_icon
    screenshot_prober = screenshot_prober or default_shots
    dead_icon, dead_shots, bad_shots = [], [], []
    retry_standard = {}
    for entry in results:
        prev = previous.get(entry.get("id")) or {}
        if not prev or (entry.get("version") or "") == \
                (prev.get("version") or ""):
            continue  # just probed this run, or nothing carried over
        if _has_icon(entry) and entry["iconUrl"] == prev.get("iconUrl") \
                and image_status(entry["iconUrl"]) == "dead":
            entry["iconUrl"] = None
            dead_icon.append(entry.get("id"))
            retry_standard.setdefault(id(entry), set()).add("icon")
        shots = _valid_screenshots(entry)
        if shots and shots == _valid_screenshots(prev):
            alive = [u for u in shots if image_status(u) != "dead"]
            if len(alive) < len(shots):
                dead_shots.append(entry.get("id"))
            # Dimension gate on the same re-verify: provably
            # non-screenshot images (icon/banner/tiny) are purged
            # like dead URLs; unknown dimensions stay.
            sized = [u for u in alive
                     if screenshot_status(u) != "bad"]
            if len(sized) < len(alive):
                bad_shots.append(entry.get("id"))
            if len(sized) < len(shots):
                entry["screenshots"] = sized
                if not sized:
                    retry_standard.setdefault(
                        id(entry), set()).add("screenshots")
    queue = []
    for entry in results:
        gaps = completeness_gaps(entry)
        need = [g for g in ("icon", "screenshots") if g in gaps]
        if need:
            queue.append((entry, need))
    def queue_key(item):
        entry, need = item
        prev_gaps = (previous.get(entry.get("id")) or {}).get("gaps")
        persistent = sum(1 for g in need
                         if isinstance(prev_gaps, list)
                         and g in prev_gaps)
        return (-persistent, -len(need), -_entry_stars(entry),
                str(entry.get("id") or ""))
    queue.sort(key=queue_key)
    filled_icon, filled_shots, attempted = [], [], 0
    for entry, need in queue[:max(0, cap)]:
        app = apps_by_id.get(entry.get("id"))
        if not app or not app.get("source"):
            continue
        attempted += 1
        retry = retry_standard.get(id(entry), set())
        if "icon" in need:
            found = icon_prober(app, "icon" in retry)
            if found:
                entry["iconUrl"] = found
                filled_icon.append(entry.get("id"))
        if "screenshots" in need:
            found = screenshot_prober(app, "screenshots" in retry)
            if found:
                entry["screenshots"] = list(found)[:6]
                filled_shots.append(entry.get("id"))
    still_icon = [e.get("id") for e, need in queue
                  if "icon" in need and not _has_icon(e)]
    still_shots = [e.get("id") for e, need in queue
                   if "screenshots" in need
                   and not _valid_screenshots(e)]
    return {
        "cap": cap,
        "attemptedCount": attempted,
        "gapEntryCount": len(queue),
        "filledIcon": filled_icon,
        "filledIconCount": len(filled_icon),
        "filledScreenshots": filled_shots,
        "filledScreenshotsCount": len(filled_shots),
        "stillMissingIcon": still_icon,
        "stillMissingIconCount": len(still_icon),
        "stillMissingScreenshots": still_shots,
        "stillMissingScreenshotsCount": len(still_shots),
        "deadIconRemoved": dead_icon,
        "deadScreenshotsRemoved": dead_shots,
        "badDimensionScreenshotsRemoved": bad_shots,
    }


def head_size(url):
    """Best-effort APK size via HEAD; None when the server won't say."""
    try:
        req = urllib.request.Request(url, method="HEAD")
        req.add_header("User-Agent", USER_AGENT)
        with urllib.request.urlopen(req, timeout=20) as resp:
            length = resp.headers.get("Content-Length")
            return int(length) if length else None
    except Exception:
        return None


def pick_apk_asset(assets, include, exclude):
    """Choose the arm64/universal APK from a GitHub release asset list."""
    apks = []
    for a in assets:
        name = a.get("name", "")
        if not name.lower().endswith(".apk"):
            continue
        if include and not re.search(include, name, re.IGNORECASE):
            continue
        if exclude and re.search(exclude, name, re.IGNORECASE):
            continue
        apks.append(a)
    if not apks:
        return None

    def score(a):
        n = a["name"].lower()
        s = 0
        if "arm64" in n:
            s += 40
        if "universal" in n:
            s += 30
        if "release" in n:
            s += 10
        if "debug" in n:
            s -= 100
        if any(x in n for x in ("armeabi", "x86", "x64")) and "arm64" not in n:
            s -= 20
        return s

    apks.sort(key=score, reverse=True)
    return apks[0]


HISTORY_LIMIT = 5
# Size trimming: releaseNotes is the catalog's largest field by far,
# and the detail page shows at most 300 chars of a history note, so
# storing more is bytes no reader ever sees. The full text stays one
# tap away on the official release page (sourceUrl).
HISTORY_NOTES_LIMIT = 300
RELEASE_NOTES_LIMIT = 1500


def clean_release_notes(raw, limit=RELEASE_NOTES_LIMIT):
    """Release notes fit for the catalog: markdown structure (headings,
    lists, link text) kept, but badges and images stripped — linked
    badges [![alt](img)](url), plain/reference images, <img>/<picture>
    HTML, empty links left behind, and badge-service URLs — blank-line
    runs collapsed, and the result capped at `limit` chars (ellipsis
    included, preferring a line/space break). Non-strings become ""."""
    if not isinstance(raw, str):
        return ""
    text = raw.replace("\r\n", "\n").replace("\r", "\n")
    text = re.sub(r"<!--.*?-->", " ", text, flags=re.S)  # HTML comments
    text = re.sub(r"<picture\b.*?</picture>", " ", text,
                  flags=re.S | re.I)
    text = re.sub(r"\[!\[[^\]]*\]\([^)]*\)\]\([^)]*\)", " ", text)
    text = re.sub(r"\[!\[[^\]]*\]\[[^\]]*\]\]\[[^\]]*\]", " ", text)
    text = re.sub(r"!\[[^\]]*\]\([^)]*\)", " ", text)   # md images
    text = re.sub(r"!\[[^\]]*\]\[[^\]]*\]", " ", text)  # ref images
    text = re.sub(r"<img\b[^>]*>", " ", text, flags=re.I)
    text = re.sub(r"<a\b[^>]*>\s*</a>", " ", text, flags=re.I)
    text = re.sub(r"\[\s*\]\([^)]*\)", " ", text)       # empty links
    # Bare badge-service URLs that survived as plain text.
    text = re.sub(r"https?://\S*(?:shields\.io|badge|"
                  r"codecov\.io|travis-ci\.|circleci\.com)\S*",
                  " ", text, flags=re.I)
    # Spaces left where a badge/image sat mid-sentence.
    text = re.sub(r"(?<=\S)[ \t]{2,}(?=\S)", " ", text)
    lines = [line.rstrip() for line in text.split("\n")]
    text = "\n".join(lines)
    text = re.sub(r"\n{3,}", "\n\n", text).strip()
    text = re.sub(r"^(?:-{3,}|\*{3,}|_{3,})\s*\n+", "", text)
    text = re.sub(r"\n+(?:-{3,}|\*{3,}|_{3,})\s*$", "", text).strip()
    if limit and len(text) > limit:
        cut = text[:limit - 1].rstrip()
        brk = max(cut.rfind(sep) for sep in ("\n", " "))
        if brk >= limit * 0.6:
            cut = cut[:brk].rstrip()
        text = cut + "…"
    return text


def trim_notes(body):
    """History-entry notes: same badge/image cleanup, tighter cap."""
    return clean_release_notes(body, HISTORY_NOTES_LIMIT)


def stable_releases(releases, suffix=None):
    """Stable releases newest-first; suffix keeps one product's releases
    when a repo interleaves several."""
    return [r for r in releases
            if not r.get("draft") and not r.get("prerelease")
            and (not suffix or r.get("tag_name", "").endswith(suffix))]


def release_version(release, suffix=None):
    version = release.get("tag_name", "").lstrip("v")
    return version.removesuffix(suffix) if suffix else version


def apk_dict(asset):
    return {
        "name": asset["name"],
        "size": asset.get("size"),
        "downloadUrl": asset.get("browser_download_url"),
        "digest": asset.get("digest"),
    }


def history_from_releases(releases, app, include_apk=True):
    """Up to 5 recent stable versions. External-only apps get metadata
    only (apk=None): their license bars in-store download URLs."""
    suffix = app["source"].get("releaseTagSuffix")
    history = []
    for release in stable_releases(releases, suffix):
        apk = None
        if include_apk:
            asset = pick_apk_asset(
                release.get("assets", []),
                app["source"].get("assetInclude"),
                app["source"].get("assetExclude"),
            )
            if asset is None:
                continue  # source-only release; nothing installable
            apk = apk_dict(asset)
        history.append({
            "version": release_version(release, suffix),
            "publishedAt": release.get("published_at"),
            "notes": trim_notes(release.get("body")),
            "apk": apk,
        })
        if len(history) >= HISTORY_LIMIT:
            break
    return history


def fetch_releases(repo, etags, token, per_page=30, force=False):
    """(releases_or_None_on_304) from the official releases list.
    force skips the ETag, e.g. when the previous entry predates the
    history field and a 304 would leave it missing forever."""
    url = f"https://api.github.com/repos/{repo}/releases?per_page={per_page}"
    status, releases, etag = http_get_json(
        url, None if force else etags.get(url), token)
    if status == 304:
        return None
    if etag:
        etags[url] = etag
    return releases


def crawl_github(app, etags, token, previous_entry=None):
    repo = app["source"]["repo"]
    suffix = app["source"].get("releaseTagSuffix")
    releases = fetch_releases(
        repo, etags, token,
        force=not (previous_entry or {}).get("history"))
    if releases is None:
        return None  # unchanged; caller keeps previous entry
    data = next(iter(stable_releases(releases, suffix)), None)
    if data is None:
        raise RuntimeError(
            f"no stable {'*' + suffix + ' ' if suffix else ''}release in {repo}")
    asset = pick_apk_asset(
        data.get("assets", []),
        app["source"].get("assetInclude"),
        app["source"].get("assetExclude"),
    )
    if asset is None:
        raise RuntimeError(f"no APK asset matched in {repo} {data.get('tag_name')}")
    return {
        "version": release_version(data, suffix),
        "versionName": data.get("name") or data.get("tag_name", ""),
        "releaseNotes": clean_release_notes(data.get("body")),
        "publishedAt": data.get("published_at"),
        "apk": apk_dict(asset),
        "sourceUrl": data.get("html_url"),
        "history": history_from_releases(releases, app),
    }


def crawl_fdroid(app, etags, token, previous_entry=None):
    pkg = app["source"]["package"]
    url = f"https://f-droid.org/api/v1/packages/{pkg}"
    # Skip the ETag while the previous entry has no history yet, or a
    # 304 would keep it missing until the package next changes.
    status, data, etag = http_get_json(
        url, etags.get(url) if (previous_entry or {}).get("history")
        else None)
    if status == 304:
        return None
    if etag:
        etags[url] = etag
    packages = data.get("packages") or []
    if not packages:
        raise RuntimeError(f"no packages in F-Droid entry {pkg}")
    abi_suffix = app["source"].get("fdroidAbiSuffix")
    if abi_suffix:
        # Per-ABI versionCodes (e.g. VLC): suggested may point at x86_64;
        # pick the newest code ending with the arm64 digit.
        candidates = [p for p in packages
                      if str(p.get("versionCode", "")).endswith(abi_suffix)]
        chosen = max(candidates, key=lambda p: p["versionCode"]) if candidates else packages[0]
    else:
        suggested = data.get("suggestedVersionCode")
        chosen = next(
            (p for p in packages if p.get("versionCode") == suggested), packages[0]
        )
    # Version history from the same package list. API v1 reports only
    # versionName/versionCode, so notes/date stay empty and each APK size
    # comes from a HEAD request (reused from the previous entry when the
    # same file was already measured).
    known_sizes = {
        (h.get("apk") or {}).get("name"): (h.get("apk") or {}).get("size")
        for h in (previous_entry or {}).get("history", [])
    }
    history_packages = packages
    if abi_suffix:
        history_packages = [p for p in packages
                            if str(p.get("versionCode", ""))
                            .endswith(abi_suffix)] or packages
    history, seen_codes = [], set()
    for p in sorted(history_packages,
                    key=lambda p: p.get("versionCode") or 0, reverse=True):
        code = p.get("versionCode")
        if code in seen_codes:
            continue
        seen_codes.add(code)
        name = f"{pkg}_{code}.apk"
        url = f"https://f-droid.org/repo/{name}"
        history.append({
            "version": p.get("versionName", ""),
            "publishedAt": None,
            "notes": "",
            "apk": {
                "name": name,
                "size": known_sizes.get(name) or head_size(url),
                "downloadUrl": url,
                "digest": None,
            },
        })
        if len(history) >= HISTORY_LIMIT:
            break
    return {
        "version": chosen.get("versionName", ""),
        "versionName": chosen.get("versionName", ""),
        "versionCode": chosen.get("versionCode"),
        "releaseNotes": "",
        "publishedAt": None,
        "apk": {
            # F-Droid API v1 only reports versionName/versionCode; the repo
            # file name is deterministic and size comes from a HEAD request.
            "name": f"{pkg}_{chosen.get('versionCode')}.apk",
            "size": head_size(
                f"https://f-droid.org/repo/{pkg}_{chosen.get('versionCode')}.apk"
            ),
            "downloadUrl": f"https://f-droid.org/repo/{pkg}_{chosen.get('versionCode')}.apk",
            "digest": None,
        },
        "sourceUrl": f"https://f-droid.org/packages/{pkg}/",
        "history": history,
    }


def crawl_tor(app, etags, token, previous_entry=None):
    """Tor Browser: official dist only (no GitHub/F-Droid-main APK)."""
    url = "https://aus1.torproject.org/torbrowser/update_3/release/downloads.json"
    status, data, etag = http_get_json(
        url, etags.get(url) if (previous_entry or {}).get("history")
        else None)
    if status == 304:
        return None
    if etag:
        etags[url] = etag
    version = data["version"]
    name = f"tor-browser-android-aarch64-{version}.apk"
    return {
        "version": version,
        "versionName": version,
        "releaseNotes": "",
        "publishedAt": None,
        "apk": {
            "name": name,
            "size": head_size(
                f"https://dist.torproject.org/torbrowser/{version}/{name}"
            ),
            "downloadUrl": f"https://dist.torproject.org/torbrowser/{version}/{name}",
            "digest": None,
        },
        "sourceUrl": "https://www.torproject.org/download/",
        "history": [{
            "version": version,
            "publishedAt": None,
            "notes": "",
            "apk": {
                "name": name,
                "size": head_size(
                    f"https://dist.torproject.org/torbrowser/{version}/{name}"
                ),
                "downloadUrl":
                    f"https://dist.torproject.org/torbrowser/{version}/{name}",
                "digest": None,
            },
        }],
    }


def main():
    token = os.environ.get("GITHUB_TOKEN") or None
    apps = json.loads(APPS_FILE.read_text(encoding="utf-8"))["apps"]
    for a in apps:
        a.setdefault("origin", "curated")
    if DISCOVERED_FILE.exists():
        # Auto-discovered apps that passed every discovery gate
        # (tools/discover.py); shown in their own 自动发现 category.
        apps = apps + json.loads(
            DISCOVERED_FILE.read_text(encoding="utf-8")).get("apps", [])
    previous = {}
    previous_catalog = {}
    previous_generated_at = None
    if CATALOG_FILE.exists():
        try:
            old = json.loads(CATALOG_FILE.read_text(encoding="utf-8"))
            previous_catalog = old if isinstance(old, dict) else {}
            previous = {a["id"]: a for a in old.get("apps", [])}
            if isinstance(old.get("generatedAt"), str):
                previous_generated_at = old["generatedAt"]
        except Exception:
            previous = {}
            previous_catalog = {}
    etags = {}
    if ETAG_FILE.exists():
        try:
            etags = json.loads(ETAG_FILE.read_text(encoding="utf-8"))
        except Exception:
            etags = {}

    results, failures = [], []
    for app in apps:
        entry = {k: app[k] for k in (
            "id", "name", "author", "category", "description",
            "packageName", "license", "iconUrl", "origin",
        ) if k in app}
        # Cleaned plain text for cards/detail: markdown, links and
        # emoji spam out, capped; intro falls back to the
        # description's first sentence when it says nothing itself.
        entry["intro"] = clean_intro(
            app.get("intro"), app.get("description"))
        entry["description"] = clean_text(
            app.get("description"), DESCRIPTION_LIMIT) or entry["intro"]
        entry["licenseName"] = LICENSE_NAMES.get(
            app.get("license"),
            "许可证未标注" if app.get("license") in (None, "", "NOASSERTION")
            else app.get("license"))
        # Backfill a verified official icon for apps that lack one
        # (auto-discovered apps arrive with iconUrl=None).
        entry["iconUrl"] = probe_icon(app, previous.get(app["id"]))
        entry["stars"] = app.get("stars")
        entry["forks"] = app.get("forks")
        if app["id"] in previous:
            if entry["stars"] is None:
                entry["stars"] = previous[app["id"]].get("stars")
            if entry["forks"] is None:
                entry["forks"] = previous[app["id"]].get("forks")
        if token and app["source"]["type"] == "github" \
                and app["source"].get("repo"):
            # Star/fork counts, ETag-cached; failure keeps previous values.
            # Skipped without a token so a local unauthenticated run spends
            # its small rate budget on releases, not on star counts.
            url = f"https://api.github.com/repos/{app['source']['repo']}"
            try:
                status, data, etag = http_get_json(url, etags.get(url), token)
                if status != 304 and data:
                    entry["stars"] = data.get("stargazers_count")
                    entry["forks"] = data.get("forks_count")
                    if etag:
                        etags[url] = etag
                elif app["id"] in previous:
                    entry["stars"] = previous[app["id"]].get("stars")
                    entry["forks"] = previous[app["id"]].get("forks")
            except Exception:
                if app["id"] in previous:
                    entry["stars"] = previous[app["id"]].get("stars")
                    entry["forks"] = previous[app["id"]].get("forks")
        prev_entry = previous.get(app["id"]) or {}
        # Previous catalog wins over the list entry (it may be newer);
        # backfill_permissions() refreshes from the official source when
        # the field is new or the version moved.
        entry["permissions"] = normalize_permissions(
            prev_entry["permissions"] if "permissions" in prev_entry
            else app.get("permissions"))
        entry["downloadPolicy"] = app.get("downloadPolicy", "in-store")
        entry["screenshots"] = probe_screenshots(
            app, previous.get(app["id"]), token)
        entry["source"] = {
            "type": app["source"]["type"],
            **({"repo": app["source"]["repo"]} if app["source"]["type"] == "github"
               else {"package": app["source"].get("package", app["packageName"])}),
        }
        if entry["downloadPolicy"] == "external":
            # License does not allow in-store download: list metadata only,
            # button jumps to the official page. No APK URL is ever used,
            # including in the version history (apk=None there).
            prev = previous.get(app["id"], {})
            entry.update({
                "version": prev.get("version") or app.get("version", ""),
                "versionName": prev.get("versionName")
                or app.get("version", ""),
                "releaseNotes": "",
                "publishedAt": prev.get("publishedAt")
                or app.get("publishedAt"),
                "apk": {"name": "", "size": None, "downloadUrl": "",
                        "digest": None},
                "sourceUrl": app.get("sourceUrl")
                or f"https://github.com/{app['source'].get('repo', '')}",
                # Even a legacy previous entry must not leak an APK
                # URL into an external app's history.
                "history": [{**h, "apk": None}
                            for h in prev.get("history", [])],
            })
            if app["source"].get("repo"):
                try:
                    releases = fetch_releases(
                        app["source"]["repo"], etags, token, per_page=10,
                        force=not prev.get("history"))
                    if releases:
                        entry["history"] = history_from_releases(
                            releases, app, include_apk=False)
                        latest = next(
                            iter(stable_releases(releases)), None)
                        if latest:
                            entry["version"] = release_version(latest)
                            entry["versionName"] = \
                                latest.get("name") or latest.get(
                                    "tag_name", "")
                            entry["publishedAt"] = latest.get(
                                "published_at")
                except Exception as e:
                    failures.append(f"{app['id']}: history: {e}")
            results.append(entry)
            continue
        try:
            if app["source"]["type"] == "github":
                fresh = crawl_github(
                    app, etags, token, previous.get(app["id"]))
            elif app["source"]["type"] == "tor":
                fresh = crawl_tor(
                    app, etags, token, previous.get(app["id"]))
            else:
                fresh = crawl_fdroid(
                    app, etags, token, previous.get(app["id"]))
        except Exception as e:  # keep previous entry, report plainly
            failures.append(f"{app['id']}: {e}")
            fresh = None
            if app["id"] in previous:
                kept = dict(previous[app["id"]])
                kept.update(entry)  # curated fields (icon etc.) always win
                results.append(kept)
                continue
        if fresh is None:  # 304 unchanged
            if app["id"] in previous:
                kept = dict(previous[app["id"]])
                kept.update(entry)  # curated fields (icon etc.) always win
                results.append(kept)
                continue
            failures.append(f"{app['id']}: unchanged but no previous entry")
            continue
        entry.update(fresh)
        if not entry.get("history") and app["id"] in previous:
            entry["history"] = previous[app["id"]].get("history", [])
        results.append(entry)
        time.sleep(0.3)  # be polite to the APIs

    # Final pass over every entry, kept-previous ones included, so
    # legacy catalog rows get the same treatment as fresh crawls:
    # release notes cleaned/capped, duplicate packageNames deduped
    # (curated / developer-signed copy kept, drops reported), then
    # permissions backfilled, the quality score stored once every
    # field it rates is final, then stale/featured flags derived.
    for entry in results:
        entry["releaseNotes"] = clean_release_notes(
            entry.get("releaseNotes"))
        for item in entry.get("history") or []:
            if isinstance(item, dict):
                item["notes"] = trim_notes(item.get("notes"))
    results, dropped = dedupe_results(results)
    for entry, kept_entry in dropped:
        failures.append(
            f"duplicate package {entry.get('packageName')}: dropped "
            f"{entry.get('id')} ({entry.get('origin')}/"
            f"{(entry.get('source') or {}).get('type')}), kept "
            f"{kept_entry.get('id')} ({kept_entry.get('origin')}/"
            f"{(kept_entry.get('source') or {}).get('type')})")
    # Icon/screenshot/history backfill happens per app above; permissions
    # backfill here, once every entry's final version is known.
    backfill_permissions(
        results, {a["id"]: a for a in apps}, previous, etags, token)
    # Gap-targeted second pass: expanded official image paths only
    # for entries still missing icon/screenshots (dead carried-over
    # URLs dropped and re-probed), before quality/gaps are stamped.
    gap_backfill = backfill_image_gaps(
        results, {a["id"]: a for a in apps}, previous, token)
    for entry in results:
        entry["quality"] = quality_score(entry)
    gap_counts = mark_gaps(results)
    # Stale first (featured eligibility depends on it), then the
    # quality+stars+activity featured row, capped at FEATURED_LIMIT.
    now = datetime.now(timezone.utc)
    stale_count = mark_stale(results, now)
    activity = mark_activity(results, now)
    duplicates = duplicate_report(results, dropped)
    for group in duplicates["sameNameDifferentSource"]:
        failures.append(
            f"same-name different-source {group['name']}: "
            + ", ".join(
                f"{e['id']} ({e['packageName']}/"
                f"{e['sourceType']}:{e['source']})"
                for e in group["entries"])
            + " — kept all, needs a human look")
    screenshot_quality = screenshot_quality_report(results)
    # Changelog versus the previous catalog and download health over
    # the final (deduped) list, so both describe what actually ships.
    changelog = catalog_changelog(
        results, previous, previous_generated_at)
    download_health = mark_download_health(results)
    external_health = mark_external_health(results, now)
    summary = changelog_summary(changelog, results, previous)
    # Dead-link patrol over the final list, then the per-entry
    # health signal built from it: health feeds featured (a dead /
    # missing download link blocks the row, other provable faults
    # cost ranking points), so featured is marked only now. The
    # catalog health total comes last and describes the final
    # featured row. All report/ranking only: a dead link warns in
    # the run log and stays listed until a human (or the next
    # gap-backfill) fixes it.
    generated_at = now.strftime("%Y-%m-%dT%H:%M:%SZ")
    link_health = link_health_report(
        results,
        previous_link_health=previous_catalog.get("linkHealth"),
        previous_generated_at=previous_generated_at)
    mark_entry_health(results, link_health, screenshot_quality)
    featured_count = mark_featured(results)
    health_sort = health_sort_report(results)
    previous_catalog_health = previous_catalog.get("catalogHealth")
    if not isinstance(previous_catalog_health, dict):
        previous_catalog_health = None
    previous_trend = previous_catalog.get("healthTrend")
    if not isinstance(previous_trend, dict):
        previous_trend = (previous_catalog_health or {}).get("trend")
    catalog_health = catalog_health_report(
        results, link_health,
        duplicate_pending=duplicates["confirmationPendingCount"],
        screenshot_quality=screenshot_quality, now=now,
        previous_trend=previous_trend,
        previous_catalog_health=previous_catalog_health,
        previous_generated_at=previous_generated_at,
        generated_at=generated_at)
    for row in link_health["deadLinks"]:
        failures.append(
            f"dead link {row['id']}: {row['kind']} {row['url']} "
            f"({row['reason']})")
    for entry in results:
        for flag in entry["downloadFlags"]:
            # Unknown size is meta-only (a HEAD that would not answer
            # is not yet a broken download); the provably-wrong flags
            # also warn in the run log.
            if flag != "apk-size-unknown":
                failures.append(
                    f"download health {entry.get('id')}: {flag}")

    # Scale/coverage report over the final list (featured/stale
    # already stamped, so its counts match the shipped entries).
    coverage = catalog_coverage_report(results)
    catalog = {
        "generatedAt": generated_at,
        "appCount": len(results),
        "featuredCount": featured_count,
        "staleCount": stale_count,
        "gapCounts": gap_counts,
        **catalog_counts(results),
        "authors": author_summary(results),
        "changelog": changelog,
        "changelogSummary": summary,
        "gapBackfill": gap_backfill,
        "activity": activity,
        "duplicates": duplicates,
        "screenshotQuality": screenshot_quality,
        "externalHealth": external_health,
        "downloadHealth": download_health,
        "linkHealth": link_health,
        "healthSort": health_sort,
        "catalogHealth": catalog_health,
        "coverage": coverage,
        "repairClosure": link_health["repairClosure"],
        "healthTrend": catalog_health["trend"],
        "apps": results,
    }
    # Null-valued fields are dropped only here, at write time, after
    # every consumer above (changelog, download health, gaps) has
    # read the full entries.
    CATALOG_FILE.write_text(
        json.dumps(strip_nulls(catalog), ensure_ascii=False, indent=2)
        + "\n", encoding="utf-8"
    )
    ETAG_FILE.write_text(
        json.dumps(etags, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    print(f"catalog: {len(results)}/{len(apps)} apps")
    print("gaps: " + ", ".join(
        f"{name}={gap_counts[name]}" for name in GAP_NAMES))
    digest = download_health["digest"]
    print(f"gap backfill: attempted {gap_backfill['attemptedCount']}/"
          f"{gap_backfill['gapEntryCount']} gap entries, filled icon "
          f"{gap_backfill['filledIconCount']}, screenshots "
          f"{gap_backfill['filledScreenshotsCount']}, still missing "
          f"icon {gap_backfill['stillMissingIconCount']}/screenshots "
          f"{gap_backfill['stillMissingScreenshotsCount']}; external "
          f"{external_health['externalCount']} "
          f"(healthy {external_health['healthyCount']}, promotable "
          f"{external_health['promotableCount']})")
    print("activity: " + ", ".join(
        f"{level}={activity['levels'][level]}"
        for level in ACTIVITY_LEVELS)
        + f"; duplicates: same-package dropped "
        f"{duplicates['samePackageDroppedCount']}, same-name groups "
        f"{duplicates['sameNameGroupCount']}, confirmation pending "
        f"{duplicates['confirmationPendingCount']}")
    sq = screenshot_quality
    print(f"screenshot quality: {sq['totalScreenshots']} screenshots "
          f"on {sq['appsWithScreenshots']}/{sq['totalApps']} apps, "
          f"ok {sq['statusCounts']['ok']}, bad "
          f"{sq['statusCounts']['bad']}, unknown "
          f"{sq['statusCounts']['unknown']}, dimension coverage "
          f"{sq['dimensionCoveragePercent']}%, apps needing review "
          f"{len(sq['appsNeedingReview'])}")
    print(f"link health: {link_health['totalLinks']} links, ok "
          f"{link_health['statusCounts']['ok']}, dead "
          f"{link_health['deadCount']}, unknown "
          f"{link_health['unknownCount']}, missing "
          f"{link_health['missingCount']}; repair suggestions "
          f"{link_health['repairSuggestionCount']} (auto "
          f"{link_health['autoFixableCount']}, manual "
          f"{link_health['manualCount']}); "
          f"{catalog_health['text']}, "
          f"weakest {catalog_health['weakestComponent']}, featured "
          f"{catalog_health['featured']['featuredCount']} (avg health "
          f"{catalog_health['featured']['averageHealthScore']}, "
          f"health-blocked "
          f"{catalog_health['featured']['healthBlockedCount']}); "
          f"{health_sort['text']}; repair auto-execution queued "
          f"{link_health['repairAutoExecution']['queuedCount']}, "
          f"manual "
          f"{link_health['repairAutoExecution']['manualRequiredCount']}; "
          f"{link_health['repairClosure']['text']}; "
          f"{catalog_health['trend']['text']}")
    print(f"changelog: +{changelog['addedCount']} "
          f"-{changelog['removedCount']} ~{changelog['updatedCount']} "
          f"({summary['text']}); "
          f"digest coverage {digest['coveragePercent']}% "
          f"({digest['withDigest']}/{download_health['inStoreCount']} "
          f"in-store)")
    print(coverage["text"])
    for f in failures:
        print(f"WARN {f}", file=sys.stderr)
    # Fail only when nothing at all could be catalogued.
    return 0 if results else 1


if __name__ == "__main__":
    raise SystemExit(main())
