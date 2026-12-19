#!/usr/bin/env python3
"""TuxunOpen discovery crawler: keep finding open-source Android apps on GitHub.

Runs on a schedule (daily) in GitHub Actions. Searches GitHub for Android
apps, then applies strict gates. Only apps passing EVERY gate join the
public catalog (catalog/discovered.json, category 自动发现, origin=auto).
Everything else is recorded in catalog/candidates.json with the reasons it
was held back; candidates are never shown in the store.

Gates (all must pass):
- License: OSI-approved only (see ALLOWED_LICENSES). No license, proprietary,
  source-available non-OSI (BUSL/BSL, SSPL, Elastic, Commons Clause, FSL),
  CC BY-NC/BY-ND/NC-SA, or custom/personal-use terms => candidate only.
- Not a fork, not archived/disabled, owner is not the store owner
  (own apps are added by hand, never auto-discovered).
- Quality signals: >=200 stars, pushed within 180 days, has a description.
- Latest stable release within 365 days with a real APK asset
  (arm64/universal, no debug/x86-only builds), size 0.5-300 MB. The
  365-day freshness gate applies to external-only listings too, both
  when first discovered and on later runs: an already-listed external
  app whose latest release has gone stale is dropped back to
  candidates (a fresh release refreshes its stored version/date).
- Package name extractable from the repo's Gradle/Manifest files.
Already-listed external-only apps are health-rechecked every run
(recheck_external_entries): a vanished/archived/forked repo, a
missing/stale latest release, or mod-style wording drops the listing
back to candidates with the reason named; a renamed repo and fresh
version/license/star data are refreshed in place; and when the
license has joined ALLOWED_LICENSES the app is promoted in-store
only after the same fresh-release + usable-APK (arm64/universal,
0.5-300 MB) proof a new discovery needs — license alone never
promotes, and no APK is ever mirrored. Unknown API answers keep the
listing. Already-discovered entries still missing an icon or
screenshots get a capped gap-targeted backfill
(backfill_discovered_image_gaps) from the same official image trees,
so discovered.json itself heals instead of relying on crawl.py.
- Name/description free of mod/crack/unlocked-style wording.
- Not already in the curated list or previously discovered.
At most MAX_ADD_PER_RUN new apps join per run, best-starred first.

New entries carry a verified official icon and screenshots when the
project publishes them (fastlane/metadata image trees in
en-US/zh-CN/zh-Hans, .github screenshots, F-Droid repo images for the
same package, or launcher icons in the repo); see probe_icon /
probe_screenshots. crawl.py backfills anything still missing later.
Descriptions/intros are cleaned plain text (markdown, links and emoji
spam stripped, capped; intro falls back to the first sentence).
F-Droid discoveries are filed under the store category their official
F-Droid categories map to (see FDROID_CATEGORY_MAP), not a blanket
自动发现, and already-discovered F-Droid apps still sitting in 自动发现
are re-filed when the index says where they belong.
New entries also carry a `permissions` list of plain android.permission.*
names from official sources only (the repo's own AndroidManifest.xml, or
the F-Droid index-v2 package manifest); empty when not reliably
extractable, never guessed.

Search coverage rotates by UTC hour: the seed is the epoch hour (see
run_seed), each hour takes a window of the query pool below,
alternates the sort between stars and recently-updated, and cycles
search pages 1-3, so hourly runs sweep different corners instead of
re-checking the same top-starred repos. Query selection is seeded by
category gaps first (see select_queries / CATEGORY_QUERIES): most of
each run's query slots go to the store categories with the fewest
listed apps, underrepresented first, and the rest keep rotating
through the general pool, so a thin category (games, say) is swept
every run until it fills instead of waiting for its topics to rotate
around. Category counts come from the curated + discovered lists;
自动发现/官方外链 are origin/policy buckets, not content categories,
and never count. Gates, caps and filing categories are unchanged —
gap seeding only decides where to look, never what passes. F-Droid checks spend their
cap first on recently updated packages that already pass every gate
the downloaded index can prove (license, anti-features, description,
wording, freshness, versions — the exact fdroid_gate_reasons the
check loop applies, so pre-screening can never drift from admission),
newest first with a seed-rotated tail so older passing apps are not
starved; any cap left over samples the remaining recently-updated
pool the same way. All license/quality gates, per-run caps and the
continuous-mode deadline are unchanged by the rotation.

F-Droid anti-features (Tracking, NonFreeNet, Ads, ...) exclude an app
from in-store listing whenever the index provides them — metadata or
latest-version level, list or dict form: new discoveries land in
candidates with the anti-features named, and an already-discovered
F-Droid app that gains anti-features is dropped back to candidates
the same way. GitHub repos carry no anti-feature feed, so absence of
the field there proves nothing and is never recorded as "clean".

Duplicate packageNames across sources are deduped to one listing —
curated beats auto-discovered, developer-signed (GitHub in-store)
beats F-Droid/external copies — whether the duplicate was already in
discovered.json or two repos pass in the same run. Every dropped copy
is reported in candidates.json with the reason; a package merely
already listed (the normal F-Droid skip) is not a candidate.
Same-name-different-source groups (possible forks/renames) are also
reported in candidates.json (`duplicateReport`) but never dropped —
same-name different apps are legitimate. Screenshots face a
dimension gate at intake (too small / square / banner-ratio images
dropped, unknown dimensions kept), and discovered entries carry an
`activity` signal (releases in 90 days / days since latest / level)
from whatever release dates are provable; dateless entries report
unknown. Activity also feeds ranking: gate-passing GitHub entries
compete for the per-run caps by `sortScore` (log-scaled stars plus
the ACTIVITY_BONUS; unknown activity is neutral, never a penalty),
and every discovered entry is stamped activityBonus/sortScore.
Health feeds the same ranking since v1.8: sortScore subtracts
healthSortPenalty (HEALTH_SORT_WEIGHT x the entry's stamped
healthPenalty, provable faults only; an entry the health pass
never saw is neutral), stamped next to baseSortScore (the
pre-health score) and summarized top-level as `healthSort`.
Ranking only -- every gate and cap is unchanged.
candidates.json carries a top-level `screenshotQuality` dimension
report over the discovered list (report only, unknown never counted
bad) and `duplicateReport.confirmationChecklist` listing every
duplicate group as a pending human-confirmation item.
candidates.json also carries a top-level `linkHealth` dead-link
patrol over the discovered list (icon / screenshot / external
source links; download links are patrolled by crawl.py once it
resolves the APK -- HEAD only, dead only on proof, unknown never
counted dead, report only) and a top-level `catalogHealth` 0-100
total over completeness / freshness / links / integrity with the
weak component named (unprovable components score null and their
weight is redistributed). Every dead/missing link carries a
`repairSuggestion` (action / priority / plain text / autoFixable /
targetField, flattened into linkHealth.repairSuggestions and stamped
per entry as `linkRepairSuggestions` alongside healthScore /
healthPenalty / healthFlags from mark_entry_health -- provable
faults only, unknown never penalized; crawl.py feeds that health
signal into its featured row and, since v1.8, discovery ranking
here subtracts the scaled health penalty too, gates untouched).
Each suggestion carries an `autoExecution` report (eligible /
queued-next-run vs manual-required / executor / official-source
only / mirrorAllowed false) and linkHealth.repairAutoExecution
summarizes the queue; the patrol queues, the next run's
gap-backfill / official-release re-check executes, and nothing is
reported as executed before it happens. The next run closes the
loop (v1.9): `repairClosure` (top-level in candidates.json and
linkHealth.repairClosure, summarized in
repairAutoExecution.closureOfPreviousQueue and stamped per entry
as linkRepairClosure) judges every previous suggestion resolved /
still-open / inconclusive (unknown is never repaired) /
entry-removed / no-longer-applicable against the previous
candidates.json patrol, with resolution rates over provable
outcomes only. The health total is remembered across runs as
`healthTrend` (top-level and catalogHealth.trend), one capped
point per run carried in the previous candidates.json, with
deltas, direction, component deltas and a sparkline; a pre-trend
catalogHealth score seeds the history. Suggestions only ever
point back at the official source: no guessed replacement URL, no
mirror. License gates, the no-mirror rule and the continuous-mode
deadline are unchanged by all of this. candidates.json also
carries `coverage` (v2.0, catalog_coverage_report, mirrored in
crawl.py): the scale/coverage report over the discovered list as
it ships — totals by origin/policy/category/source/license,
per-field coverage percents, quality distribution, APK-size
stats. Report only; gates, caps and the deadline do not move.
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
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
APPS_FILE = ROOT / "catalog" / "apps.json"
DISCOVERED_FILE = ROOT / "catalog" / "discovered.json"
CANDIDATES_FILE = ROOT / "catalog" / "candidates.json"

USER_AGENT = "TuxunOpen-Discovery/0.1 (+https://github.com/liyuzhou79-star/TuxunOpen)"
TOKEN = os.environ.get("GITHUB_TOKEN") or None

ALLOWED_LICENSES = {
    "MIT", "Apache-2.0", "GPL-2.0", "GPL-2.0-only", "GPL-2.0-or-later",
    "GPL-3.0", "GPL-3.0-only", "GPL-3.0-or-later",
    "LGPL-2.1", "LGPL-2.1-only", "LGPL-2.1-or-later",
    "LGPL-3.0", "LGPL-3.0-only", "LGPL-3.0-or-later",
    "AGPL-3.0", "AGPL-3.0-only", "AGPL-3.0-or-later",
    "MPL-2.0", "BSD-2-Clause", "BSD-3-Clause",
    "EPL-1.0", "EPL-2.0", "EUPL-1.1", "EUPL-1.2",
    "ISC", "Zlib", "Unlicense", "CC0-1.0",
}

MIN_STARS = 200
MAX_PUSH_AGE_DAYS = 180
MAX_RELEASE_AGE_DAYS = 365
MAX_ADD_PER_RUN = 5
MAX_EXTERNAL_PER_RUN = 5
# Continuous mode deadline (user order 2026-12-19): keep crawling hourly
# until 2026-12-20 09:00 Asia/Taipei (= 01:00 UTC), then scheduled runs
# skip. To re-enable continuous mode, move this deadline forward (or set
# DISCOVERY_DEADLINE_UTC env). Manual dispatch always runs.
DEADLINE_UTC = os.environ.get(
    "DISCOVERY_DEADLINE_UTC", "2026-12-20T01:00:00Z")
MAX_CHECK_PER_RUN = 60
OWNER_EXCLUDE = {"liyuzhou79-star"}
BAD_WORDS = re.compile(
    r"\b(modded|mod apk|cracked|crack|premium unlocked|unlocked premium|"
    r"free premium|hack(ed)? apk|cheat)\b", re.IGNORECASE)

# Query pool, core queries interleaved with topic sweeps so every
# rotating window mixes proven and exploratory searches. Each run uses
# QUERIES_PER_RUN of them (see select_queries); gates appended in main()
# (stars/pushed/archived/fork) apply to every query alike.
QUERIES = [
    "topic:android-app",
    "topic:jetpack-compose android",
    "topic:android-application",
    "android topic:privacy",
    "topic:android topic:apk",
    "topic:kotlin-android",
    "android app topic:open-source",
    "android topic:fdroid",
    "topic:android",
    "android topic:material3",
    "android app language:Kotlin",
    "android topic:offline",
    "topic:foss android",
    "android app language:Java",
    "topic:android-ui android",
    "android topic:open-source-app",
    # Category/topic sweeps: smaller corners the generic queries'
    # first pages never reach. Interleaved by theme so every rotating
    # window mixes media, tools, privacy and everyday apps.
    "android topic:music-player",
    "android topic:file-manager",
    "android topic:password-manager",
    "android topic:note-taking",
    "android topic:video-player",
    "android topic:launcher",
    "android topic:browser",
    "android topic:gallery",
    "android topic:podcast",
    "android topic:rss-reader",
    "android topic:ebook",
    "android topic:weather",
    "android topic:keyboard",
    "android topic:camera",
    "android topic:backup",
    "android topic:self-hosted",
    "android topic:material-you",
    "android topic:offline-first",
    "android topic:android-tv",
    "android topic:wear-os",
    "android app language:Rust",
    "android app language:Dart",
    "topic:compose-multiplatform android",
    "android topic:authenticator",
    "android topic:downloader",
    "android topic:pdf",
    "android topic:calendar",
    "android topic:email-client",
    "android topic:maps",
    "android topic:firewall",
    "android topic:sync",
    "android topic:todo",
    # Language/framework expansion: stacks the Kotlin/Java sweeps
    # miss (Flutter/React Native/Capacitor shells, MAUI, native C++,
    # Go/Python ports, Godot games). Same gates appended in main().
    "topic:flutter android",
    "topic:react-native android",
    'android app language:"C++"',
    'android app language:"C#"',
    "android app language:Go",
    "android app language:Python",
    "topic:capacitor android",
    "topic:godot android",
    "topic:compose-multiplatform",
    "android topic:material-design-3",
    # Everyday-category topic expansion, interleaved by theme like
    # the block above so rotating windows stay mixed.
    "android topic:notes",
    "android topic:todo-app",
    "android topic:weather-app",
    "android topic:ebook-reader",
    "android topic:rss",
    "android topic:podcast-player",
    "android topic:file-explorer",
    "android topic:photo-gallery",
    "android topic:calendar-app",
    "android topic:offline-maps",
    "android topic:vpn",
    "android topic:ad-blocker",
    "android topic:matrix",
    "android topic:fediverse",
    "android topic:translation",
    "android topic:dictionary",
    "android topic:fitness",
    "android topic:finance",
    "android topic:qr-code",
    "android topic:barcode-scanner",
    "android topic:pdf-reader",
    "android topic:text-editor",
    "android topic:markdown",
    "android topic:terminal",
    "android topic:ssh",
    "android topic:home-automation",
    "android topic:android-game",
    "android topic:emulator",
    "android topic:chess",
    "android topic:puzzle-game",
    "android topic:clock",
    "android topic:timer",
    "android topic:shopping-list",
    "android topic:recipe",
    "android topic:public-transport",
    "android topic:navigation",
]
QUERIES_PER_RUN = 6
# Of each run's QUERIES_PER_RUN slots, this many are seeded by
# category gaps (underrepresented store categories first, one query
# each); the remaining slots keep the rotating general window, so
# proven generic queries never stop sweeping entirely.
GAP_QUERIES_PER_RUN = 4
# Store content categories in canonical order (mirrors
# FDROID_CATEGORY_PRIORITY below). 自动发现/官方外链 are deliberately
# absent: they say where an app came from / how it downloads, not
# what it is, so they must not skew the gap counts.
STORE_CATEGORIES = ("游戏", "影音阅读", "浏览器隐私", "生活安全",
                    "工具系统")
# Which pool queries hunt which store category, following the same
# filing judgement as FDROID_CATEGORY_MAP (security/privacy tools
# under 浏览器隐私, everyday life apps under 生活安全, ...). Every
# query here is also in QUERIES above; a query belongs to at most
# one category, and unlisted queries are general-pool only.
CATEGORY_QUERIES = {
    "游戏": [
        "android topic:android-game",
        "android topic:emulator",
        "android topic:chess",
        "android topic:puzzle-game",
        "topic:godot android",
    ],
    "影音阅读": [
        "android topic:music-player",
        "android topic:video-player",
        "android topic:podcast",
        "android topic:podcast-player",
        "android topic:rss-reader",
        "android topic:rss",
        "android topic:ebook",
        "android topic:ebook-reader",
        "android topic:gallery",
        "android topic:photo-gallery",
        "android topic:pdf",
        "android topic:pdf-reader",
    ],
    "浏览器隐私": [
        "android topic:privacy",
        "android topic:browser",
        "android topic:password-manager",
        "android topic:authenticator",
        "android topic:vpn",
        "android topic:ad-blocker",
        "android topic:firewall",
    ],
    "生活安全": [
        "android topic:weather",
        "android topic:weather-app",
        "android topic:calendar",
        "android topic:calendar-app",
        "android topic:maps",
        "android topic:offline-maps",
        "android topic:navigation",
        "android topic:public-transport",
        "android topic:fitness",
        "android topic:finance",
        "android topic:shopping-list",
        "android topic:recipe",
        "android topic:clock",
        "android topic:timer",
        "android topic:translation",
        "android topic:dictionary",
        "android topic:home-automation",
        "android topic:matrix",
        "android topic:fediverse",
    ],
    "工具系统": [
        "android topic:file-manager",
        "android topic:file-explorer",
        "android topic:launcher",
        "android topic:keyboard",
        "android topic:camera",
        "android topic:backup",
        "android topic:self-hosted",
        "android topic:downloader",
        "android topic:sync",
        "android topic:note-taking",
        "android topic:notes",
        "android topic:todo",
        "android topic:todo-app",
        "android topic:email-client",
        "android topic:qr-code",
        "android topic:barcode-scanner",
        "android topic:text-editor",
        "android topic:markdown",
        "android topic:terminal",
        "android topic:ssh",
    ],
}


def run_seed(now=None):
    """Rotation seed by UTC hour: the epoch hour, so the GitHub query
    window / sort / page and the F-Droid rotation advance once per
    hour and every run inside the same hour (scheduled or manual
    dispatch) sweeps the same corner instead of skipping one.
    DISCOVERY_RUN_SEED overrides explicitly (tests, manual re-sweeps);
    GITHUB_RUN_NUMBER is deliberately not used — it advances per run,
    not per hour, and would desync the sweep from the hourly cadence."""
    try:
        return int(os.environ["DISCOVERY_RUN_SEED"])
    except (KeyError, ValueError):
        pass
    now = now or datetime.now(timezone.utc)
    return int(now.timestamp()) // 3600


def category_counts(entries):
    """Listed apps per store content category (every
    STORE_CATEGORIES key present). Entries in 自动发现/官方外链 or
    with a missing/garbage category count nowhere: they carry no
    content-category signal."""
    counts = {category: 0 for category in STORE_CATEGORIES}
    for entry in entries or []:
        category = entry.get("category") if isinstance(entry, dict) \
            else None
        if category in counts:
            counts[category] += 1
    return counts


def gap_category_order(counts, seed=0):
    """Store categories underrepresented first: fewest listed apps
    first, ties rotated by seed so equal categories take turns at
    the front instead of the canonical-first one winning forever.
    Missing counts read as 0; non-store categories are ignored."""
    counts = counts or {}
    return sorted(
        STORE_CATEGORIES,
        key=lambda c: (counts.get(c) or 0,
                       (STORE_CATEGORIES.index(c) - seed)
                       % len(STORE_CATEGORIES)))


def select_queries(seed, counts=None):
    """This run's queries. Without category counts, the rotating
    window of the pool (consecutive seeds step by a whole window,
    so the full pool is swept every few runs). With counts,
    GAP_QUERIES_PER_RUN slots are seeded by category gaps first —
    one query per underrepresented category in gap_category_order,
    rotating within each category's queries by seed so consecutive
    runs ask the same thin category different questions — and the
    remaining slots come from the rotating general window. Queries
    are deduped, gap-seeded ones first; if a category pool ever ran
    dry the general window fills the run back up to
    QUERIES_PER_RUN."""
    start = (seed * QUERIES_PER_RUN) % len(QUERIES)
    general = [QUERIES[(start + i) % len(QUERIES)]
               for i in range(min(QUERIES_PER_RUN, len(QUERIES)))]
    if counts is None:
        return general
    chosen = []
    for category in gap_category_order(counts, seed):
        if len(chosen) >= GAP_QUERIES_PER_RUN:
            break
        pool = CATEGORY_QUERIES.get(category) or []
        if pool:
            chosen.append(pool[seed % len(pool)])
    for query in general + QUERIES:
        if len(chosen) >= QUERIES_PER_RUN:
            break
        if query not in chosen:
            chosen.append(query)
    return chosen[:QUERIES_PER_RUN]


def search_sort(seed):
    """Alternate top-starred with recently-updated: the stars sort
    re-finds known giants, the updated sort surfaces active smaller
    apps the stars window never reaches."""
    return "stars" if seed % 2 == 0 else "updated"


def search_page(seed):
    """Cycle search pages 1-3 (one page per sort pair): page 1 is
    mostly already-known repos, pages 2-3 are where the same query
    still hides unlisted apps. Gates in the query itself
    (stars/pushed/archived/fork) bound every page alike."""
    return 1 + (seed // 2) % 3


def api(url):
    req = urllib.request.Request(url)
    req.add_header("User-Agent", USER_AGENT)
    req.add_header("Accept", "application/vnd.github+json")
    if TOKEN:
        req.add_header("Authorization", f"Bearer {TOKEN}")
    with urllib.request.urlopen(req, timeout=30) as resp:
        return json.loads(resp.read().decode("utf-8", "replace"))


def parse_time(s):
    if not s:
        return None
    try:
        return datetime.strptime(s, "%Y-%m-%dT%H:%M:%SZ").replace(
            tzinfo=timezone.utc)
    except ValueError:
        return None


def is_stale_release(published, now):
    """True when a release date is missing/unparseable or older than
    MAX_RELEASE_AGE_DAYS. One freshness rule for in-store and
    external-only listings alike."""
    if isinstance(published, str):
        published = parse_time(published)
    return not published or now - published > timedelta(
        days=MAX_RELEASE_AGE_DAYS)


ACTIVITY_WINDOW_DAYS = 90
ACTIVITY_LEVELS = ("very-active", "active", "quiet", "dormant",
                   "stale", "unknown")
ACTIVITY_LEVEL_LABELS = {
    "very-active": "非常活跃", "active": "活跃", "quiet": "较少更新",
    "dormant": "久未更新", "stale": "长期未更新", "unknown": "未知",
}


def _entry_release_dates(entry):
    """Provable release instants, newest first, deduplicated.
    Accepts the GitHub `...Z` form and bare dates; anything else is
    unknown, never guessed. Mirrors crawl.py activity_signal."""
    raw = [entry.get("publishedAt")]
    history = entry.get("history")
    if isinstance(history, (list, tuple)):
        raw += [h.get("publishedAt") for h in history
                if isinstance(h, dict)]
    dates = set()
    for value in raw:
        parsed = parse_time(value) if isinstance(value, str) else None
        if parsed is None and isinstance(value, str):
            try:
                parsed = datetime.fromisoformat(
                    value.strip().replace("Z", "+00:00"))
                if parsed.tzinfo is None:
                    parsed = parsed.replace(tzinfo=timezone.utc)
            except ValueError:
                parsed = None
        if parsed is not None:
            dates.add(parsed)
    return sorted(dates, reverse=True)


def activity_signal(entry, now=None):
    """Activity signal from provable release dates only: releases
    in the last 90 days, days since the latest, plain level. No
    dated release => None counts and level "unknown", never a
    guessed zero. Future dates are ignored."""
    now = now or datetime.now(timezone.utc)
    dates = [d for d in _entry_release_dates(entry) if d <= now]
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
    elif days_since <= MAX_RELEASE_AGE_DAYS:
        level = "dormant"
    else:
        level = "stale"
    history = entry.get("history")
    return {
        "releases90d": in_window,
        "releases90dIsMinimum": bool(
            in_window == len(dates)
            and isinstance(history, (list, tuple))
            and len(history) >= 5),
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


# Health as a discovery-ranking signal (v1.8): the stamped
# healthPenalty (0-100, provable faults only, mark_entry_health)
# is scaled by HEALTH_SORT_WEIGHT before it is subtracted from
# sortScore, whose star/activity scale tops out near 60 -- a dead
# download link (penalty 40) costs 10 ranking points, a dead icon
# (15) costs 3.75, so a faulty app yields to an equally starred
# healthy one without health swamping stars entirely. An entry
# with no (or a garbage) health stamp is neutral 0: unknown health
# is never a guessed penalty, the same rule as activity. Ranking
# only -- gates, caps and listing are unchanged.
HEALTH_SORT_WEIGHT = 0.25


def health_sort_penalty(entry):
    """Scaled ranking penalty from the stamped healthPenalty."""
    penalty = entry.get("healthPenalty") if isinstance(entry, dict) \
        else None
    if not isinstance(penalty, (int, float)) \
            or isinstance(penalty, bool) or penalty <= 0:
        return 0.0
    return round(min(100.0, float(penalty)) * HEALTH_SORT_WEIGHT, 2)


def base_sort_score(entry, now=None):
    """Discovery ranking score before health: log-scaled stars (10
    per decade, so 200 stars ~= 23 and 100k ~= 50) plus the
    activity bonus (0-10)."""
    stars = entry.get("stars") if isinstance(entry, dict) else None
    stars = stars if isinstance(stars, int) \
        and not isinstance(stars, bool) and stars > 0 else 0
    return round(10.0 * math.log10(1 + stars)
                 + activity_bonus(entry, now), 2)


def sort_score(entry, now=None):
    """Discovery ranking score: base_sort_score minus the scaled
    health penalty (see health_sort_penalty). Only orders
    gate-passing entries competing for the per-run caps and the
    discovered list's sortScore stamp; the gates and caps
    themselves are unchanged."""
    return round(base_sort_score(entry, now)
                 - health_sort_penalty(entry), 2)


def mark_activity(entries, now=None):
    """Stamp entry["activity"] on every entry; return level counts
    (every level present, 0 included). crawl.py recomputes the
    signal over the final catalog; this keeps discovered.json and
    candidates.json honest between crawls."""
    now = now or datetime.now(timezone.utc)
    counts = {level: 0 for level in ACTIVITY_LEVELS}
    for entry in entries:
        entry["activity"] = activity_signal(entry, now)
        entry["activityBonus"] = activity_bonus(entry, now)
        entry["baseSortScore"] = base_sort_score(entry, now)
        entry["healthSortPenalty"] = health_sort_penalty(entry)
        entry["sortScore"] = sort_score(entry, now)
        counts[entry["activity"]["level"]] += 1
    return counts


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


def same_name_report(entries):
    """Same-normalized-name groups whose packageName or source
    differs — possible forks/renames for a human to judge. Report
    only; nothing is dropped on a name match alone."""
    by_name = {}
    for entry in entries:
        key = _normalized_name(entry)
        if key:
            by_name.setdefault(key, []).append(entry)
    groups = []
    for key in sorted(by_name):
        group = by_name[key]
        if len(group) < 2:
            continue
        packages = {(e.get("packageName") or "").strip()
                    for e in group}
        sources = {(_duplicate_ref(e)["sourceType"],
                    _duplicate_ref(e)["source"]) for e in group}
        if len(packages) > 1 or len(sources) > 1:
            differing = []
            if len(packages) > 1:
                differing.append("packageName")
            if len(sources) > 1:
                differing.append("source")
            groups.append({
                "normalizedName": key,
                "name": group[0].get("name"),
                "entries": [_duplicate_ref(e) for e in group],
                "entryCount": len(group),
                "differingFields": differing,
            })
    return groups


def duplicate_confirmation_checklist(candidate_records, same_name):
    """重复组人工确认清单 for candidates.json: dropped same-package
    copies (grouped by packageName, survivor named) plus same-name
    groups, each one pending item with the checks to run. Report
    only -- nothing is dropped or restored by the checklist."""
    by_package = {}
    for record in candidate_records or []:
        if not isinstance(record, dict) \
                or record.get("duplicateKind") != "same-package":
            continue
        pkg = (record.get("packageName") or "").strip()
        group = by_package.setdefault(pkg, {
            "packageName": pkg, "kept": record.get("kept"),
            "keptLabel": record.get("duplicateOf"), "dropped": []})
        group["dropped"].append({
            "id": None, "name": record.get("name"),
            "packageName": record.get("packageName"),
            "origin": "auto", "downloadPolicy": None,
            "sourceType": None, "source": record.get("repo"),
            "version": record.get("version"),
            "stars": record.get("stars"),
            "activityLevel": None,
        })
    checklist = []
    for pkg in sorted(by_package):
        group = by_package[pkg]
        kept = group.get("kept") or {}
        checklist.append({
            "kind": "same-package",
            "key": pkg,
            "name": kept.get("name")
            or (group["dropped"][0].get("name")
                if group["dropped"] else None),
            "packageName": pkg,
            "status": "pending",
            "action": "已自动保留一份上架；确认被丢弃副本确为同一"
                      "应用的重复来源，无误则无需处理",
            "kept": group.get("kept"),
            "keptLabel": group.get("keptLabel"),
            "dropped": group["dropped"],
            "entryCount": 1 + len(group["dropped"]),
            "checks": list(DUPLICATE_CONFIRM_CHECKS),
        })
    checklist.extend(_same_name_checklist_items(same_name))
    return checklist


def discovery_bucket(reasons, package):
    """Where a checked repo lands: "passed" (no reasons), "external"
    (the license is the ONLY blocker and the package is known — the
    listing jumps to the official page instead of downloading
    in-store), else "candidate". A stale release is not a license
    reason, so stale repos are candidates even when their license
    would otherwise make them external-only."""
    if not reasons:
        return "passed"
    if package and all("license" in r for r in reasons):
        return "external"
    return "candidate"


def _listing_rank(entry):
    """Which copy of a duplicated packageName stays listed: in-store
    beats external-only, developer-signed GitHub beats F-Droid, then
    more stars. Curated entries outrank every discovered copy and are
    handled by the caller (they never live in discovered.json)."""
    source_type = (entry.get("source") or {}).get("type")
    stars = entry.get("stars")
    return (
        0 if entry.get("downloadPolicy") == "external" else 1,
        1 if source_type == "github" else 0,
        stars if isinstance(stars, int)
        and not isinstance(stars, bool) else 0,
    )


def _entry_label(entry):
    source = entry.get("source") or {}
    return source.get("repo") or (
        f"fdroid:{source.get('package')}" if source.get("package")
        else entry.get("id") or "?")


def duplicate_record(entry, kept_label, now, kept_entry=None):
    """Candidates-file record for a dropped duplicate copy, with
    machine-readable duplicate fields next to the plain reason."""
    record = {
        "repo": _entry_label(entry),
        "name": entry.get("name"),
        "author": entry.get("author"),
        "description": entry.get("description", ""),
        "license": entry.get("license"),
        "stars": entry.get("stars") or 0,
        "packageName": entry.get("packageName"),
        "checkedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "duplicateKind": "same-package",
        "duplicateOf": kept_label,
        "reasons": [
            f"duplicate package {entry.get('packageName')}: "
            f"kept {kept_label}"],
    }
    if kept_entry is not None:
        record["kept"] = _duplicate_ref(kept_entry)
    return record


def dedupe_discovered(curated, discovered, now):
    """Drop discovered entries whose packageName duplicates a curated
    app or another discovered entry, keeping the curated /
    developer-signed copy (see _listing_rank; ties keep the earlier
    entry). Returns (kept, candidate_records) — every drop is
    reported, nothing vanishes silently. Entries without a
    packageName are kept: sameness cannot be proven for them."""
    curated_by_pkg = {}
    for entry in curated:
        pkg = entry.get("packageName")
        if isinstance(pkg, str) and pkg.strip():
            curated_by_pkg.setdefault(pkg.strip(), entry)
    kept, records, slot = [], [], {}
    for entry in discovered:
        pkg = entry.get("packageName")
        pkg = pkg.strip() if isinstance(pkg, str) else ""
        if not pkg:
            kept.append(entry)
            continue
        if pkg in curated_by_pkg:
            records.append(duplicate_record(
                entry,
                f"curated {_entry_label(curated_by_pkg[pkg])}", now,
                kept_entry=curated_by_pkg[pkg]))
            continue
        if pkg not in slot:
            slot[pkg] = len(kept)
            kept.append(entry)
            continue
        incumbent = kept[slot[pkg]]
        if _listing_rank(entry) > _listing_rank(incumbent):
            kept[slot[pkg]] = entry
            records.append(duplicate_record(
                incumbent, _entry_label(entry), now,
                kept_entry=entry))
        else:
            records.append(duplicate_record(
                entry, _entry_label(incumbent), now,
                kept_entry=incumbent))
    return kept, records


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


def pick_apk(assets):
    apks = [a for a in assets if a.get("name", "").lower().endswith(".apk")]
    def bad(n):
        n = n.lower()
        return ("debug" in n or "unsigned" in n or
                (any(x in n for x in ("armeabi", "x86", "x64")) and "arm64" not in n))
    apks = [a for a in apks if not bad(a["name"])]
    if not apks:
        return None
    def score(a):
        n = a["name"].lower()
        s = 0
        if "arm64" in n or "arm64-v8a" in n or "aarch64" in n:
            s += 40
        if "universal" in n:
            s += 30
        if "release" in n:
            s += 10
        return s
    apks.sort(key=score, reverse=True)
    return apks[0]


PACKAGE_PATHS = [
    "app/build.gradle.kts", "app/build.gradle",
    "android/app/build.gradle", "android/app/build.gradle.kts",
    "app/src/main/AndroidManifest.xml",
    "android/app/src/main/AndroidManifest.xml",
]
PKG_RE = re.compile(
    r"(?:applicationId|namespace)\s*[= ]\s*[\"']([a-zA-Z][\w]*(?:\.[\w]+)+)[\"']"
    r"|package\s*=\s*\"([a-zA-Z][\w]*(?:\.[\w]+)+)\"")


def extract_package(repo):
    for path in PACKAGE_PATHS:
        try:
            data = api(f"https://api.github.com/repos/{repo}/contents/{path}")
        except Exception:
            continue
        if data.get("encoding") != "base64" or not data.get("content"):
            continue
        text = base64.b64decode(data["content"]).decode("utf-8", "replace")
        m = PKG_RE.search(text)
        if m:
            return m.group(1) or m.group(2)
    return None


PERMISSIONS_LIMIT = 50
PERMISSION_RE = re.compile(r"^[A-Za-z][\w]*(?:\.[\w]+)+$")
MANIFEST_PATHS = [
    "app/src/main/AndroidManifest.xml",
    "android/app/src/main/AndroidManifest.xml",
    "src/main/AndroidManifest.xml",
]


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


def fetch_permissions(repo):
    """Permissions from the project's own manifest, [] when not
    reliably extractable. Only called for apps actually being added
    (<=10/run) and only with a token; crawl.py backfills the rest."""
    if not TOKEN or not repo:
        return []
    for path in MANIFEST_PATHS:
        try:
            data = api(
                f"https://api.github.com/repos/{repo}/contents/{path}")
        except Exception:
            continue
        if data.get("encoding") != "base64" or not data.get("content"):
            continue
        text = base64.b64decode(data["content"]).decode(
            "utf-8", "replace")
        perms = parse_manifest_permissions(text)
        if perms is not None:
            return perms
    return []


def fdroid_entry_permissions(info):
    """Permissions from an F-Droid index-v2 package entry: the
    highest-versionCode version's manifest usesPermission lists."""
    best, best_code = None, -1
    for version in (info.get("versions") or {}).values():
        manifest = (version or {}).get("manifest") or {}
        code = manifest.get("versionCode") or 0
        if code >= best_code:
            best, best_code = manifest, code
    if best is None:
        return []
    return normalize_permissions(
        list(best.get("usesPermission") or [])
        + list(best.get("usesPermissionSdk23") or []))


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


def _valid_screenshots(entry):
    raw = entry.get("screenshots") if isinstance(entry, dict) else None
    return [s for s in raw if isinstance(s, str) and s.strip()] \
        if isinstance(raw, (list, tuple)) else []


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
    """Per-entry completeness for catalogHealth over the fields
    discovery itself owns (icon 25, screenshots 25 graded to 4,
    permissions 20, intro/description 15 by length, license 15).
    History/digest/APK belong to crawl.py's final catalog and are
    not counted missing here."""
    score = 0.0
    icon = entry.get("iconUrl")
    if isinstance(icon, str) and icon.strip():
        score += 25
    score += 25 * min(len(_valid_screenshots(entry)), 4) / 4
    if normalize_permissions(entry.get("permissions")):
        score += 20
    text = entry.get("intro") or entry.get("description") or ""
    text_len = len(text.strip()) if isinstance(text, str) else 0
    score += 15 if text_len >= 40 else 10 if text_len >= 10 \
        else 5 if text_len else 0
    license_id = entry.get("license")
    if isinstance(license_id, str) and license_id.strip() \
            and license_id != "NOASSERTION":
        score += 15
    return score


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
# Mirrors crawl.py, which keeps backfilling whatever is still missing.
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


def probe_icon(repo, package):
    """Official icon for a newly discovered app, verified reachable;
    None when nothing verifies (crawl.py keeps backfilling later).
    See icon_candidates for the probe order."""
    for url in icon_candidates(repo, package):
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


def list_repo_screenshots(repo):
    """Screenshot URLs from the repo's own metadata/.github folders,
    via the contents API (real file names, not guesses), each
    verified to serve an image, at most 6 from the first folder that
    has any. Returns [] when every folder definitively has nothing
    (404 or no usable images) so the caller need not re-probe the
    same paths numerically, or None when a non-404 API failure leaves
    the answer unknown and numeric probing is still worthwhile."""
    unknown = False
    for path in screenshot_listing_paths():
        try:
            listing = api(
                f"https://api.github.com/repos/{repo}/contents/{path}")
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
                f"https://raw.githubusercontent.com/{repo}/HEAD/"
                f"{path}/{f['name']}")
            if verify_screenshot(url):
                urls.append(url)
            if len(urls) >= 6:
                break
        if urls:
            return urls
    return None if unknown else []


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


def probe_screenshots(repo, package):
    """Official screenshots, verified reachable, at most 6: the repo's
    metadata/.github folders listed via the contents API, else numeric
    probing of the same trees and the F-Droid images for the same
    package. When the contents listing definitively found nothing in
    the repo, numeric probing skips the repo trees instead of
    re-asking the same paths."""
    include_repo = True
    if repo:
        urls = list_repo_screenshots(repo)
        if urls:
            return urls
        include_repo = urls is None
    for base in screenshot_numeric_bases(repo, package, include_repo):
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


def deadline_passed():
    if os.environ.get("GITHUB_EVENT_NAME") == "workflow_dispatch":
        return False
    try:
        dl = datetime.strptime(DEADLINE_UTC, "%Y-%m-%dT%H:%M:%SZ").replace(
            tzinfo=timezone.utc)
    except ValueError:
        return False
    return datetime.now(timezone.utc) > dl


# F-Droid's official category names -> this store's categories. Keys
# are casefolded; unknown categories fall back to 自动发现. When an app
# carries several, the most specific store category wins (a multimedia
# internet app is 影音阅读, a system security app is 浏览器隐私), so
# generic 工具系统 never swallows a more telling category.
FDROID_CATEGORY_MAP = {
    "games": "游戏",
    "multimedia": "影音阅读", "reading": "影音阅读",
    "graphics": "影音阅读", "music": "影音阅读", "video": "影音阅读",
    "internet": "浏览器隐私", "connectivity": "浏览器隐私",
    "security": "浏览器隐私", "privacy": "浏览器隐私",
    "money": "生活安全", "navigation": "生活安全",
    "sports & health": "生活安全", "health": "生活安全",
    "time": "生活安全", "science & education": "生活安全",
    "education": "生活安全", "phone & sms": "生活安全",
    "social": "生活安全", "shopping": "生活安全",
    "travel": "生活安全", "weather": "生活安全",
    "food & drink": "生活安全", "lifestyle": "生活安全",
    "home": "生活安全", "parenting": "生活安全",
    "development": "工具系统", "system": "工具系统",
    "theming": "工具系统", "writing": "工具系统",
    "productivity": "工具系统", "tools": "工具系统",
    "accessibility": "工具系统", "automation": "工具系统",
    "backup": "工具系统",
}
FDROID_CATEGORY_PRIORITY = ("游戏", "影音阅读", "浏览器隐私",
                            "生活安全", "工具系统")
# Localized F-Droid metadata preference: Chinese first for this
# store's readers, then the canonical English.
FDROID_LOCALES = ("zh-Hans", "zh-CN", "en-US", "en")


def fdroid_category_names(categories):
    """Plain category names from index-v2 metadata (strings, or
    locale dicts in some index flavours)."""
    names = []
    for cat in categories or []:
        if isinstance(cat, dict):
            cat = next((cat[loc] for loc in FDROID_LOCALES
                        if cat.get(loc)), None)
        if isinstance(cat, str) and cat.strip():
            names.append(cat.strip())
    return names


def fdroid_store_category(categories):
    """Store category for an F-Droid app's official categories, or
    自动发现 when none of them map."""
    mapped = {FDROID_CATEGORY_MAP[name.casefold()]
              for name in fdroid_category_names(categories)
              if name.casefold() in FDROID_CATEGORY_MAP}
    for category in FDROID_CATEGORY_PRIORITY:
        if category in mapped:
            return category
    return "自动发现"


def fdroid_localized(mapping):
    """Best localized value from an index-v2 {locale: value} dict."""
    if isinstance(mapping, str):
        return mapping
    if not isinstance(mapping, dict):
        return None
    for locale in FDROID_LOCALES:
        if mapping.get(locale):
            return mapping[locale]
    return None


def fdroid_gate_reasons(pkg, info, now):
    """(name, summary, anti_features, reasons) for one index-v2
    package: every admission gate the downloaded index can prove,
    in the order discover_fdroid reports them. Shared by the check
    loop and fdroid_check_order's pre-screen, so prioritization can
    never drift from the gates themselves — a package the pre-screen
    calls passing faces the identical checks when its turn comes.
    (fdroid_anti_features / anti_feature_reason are defined below;
    resolved at call time, like quality_score's HISTORY_LIMIT in
    crawl.py.)"""
    meta = (info or {}).get("metadata", {}) or {}
    license_id = meta.get("license")
    name = fdroid_localized(meta.get("name")) or pkg
    summary = fdroid_localized(meta.get("summary")) or ""
    if not summary:
        # No summary: the long description's first cleaned
        # sentence still says what the app is.
        summary = first_sentence(clean_text(
            fdroid_localized(meta.get("description"))))
    reasons = []
    if not license_id:
        reasons.append("no license detected")
    elif license_id not in ALLOWED_LICENSES:
        reasons.append(f"license not OSI-allowed: {license_id}")
    anti = fdroid_anti_features(info)
    if anti:
        reasons.append(anti_feature_reason(anti))
    if not clean_text(summary):
        reasons.append("no description")
    if BAD_WORDS.search(f"{name} {summary}"):
        reasons.append("mod/crack-style wording")
    updated_ms = meta.get("lastUpdated") or 0
    updated = datetime.fromtimestamp(updated_ms / 1000, timezone.utc) \
        if updated_ms else None
    if is_stale_release(updated, now):
        reasons.append(f"not updated within {MAX_RELEASE_AGE_DAYS} days")
    if not (info or {}).get("versions"):
        reasons.append("no versions in F-Droid index")
    return name, summary, anti, reasons


def fdroid_check_order(rows, known_packages, seed, cap=MAX_CHECK_PER_RUN,
                       now=None):
    """Which unknown F-Droid packages this run checks, quality-passing
    and recently updated first. The index is already downloaded, so
    fdroid_gate_reasons pre-screens every unknown package for free:
    packages passing all index-provable gates get first claim on the
    cap (newest first), instead of the cap being spent re-checking
    held candidates while passable apps wait beyond it. Within each
    pool two thirds of its slots go to the newest and the remaining
    third rotates by seed through the rest, so hourly runs eventually
    reach older passing apps the newest-first window alone would
    starve. Cap left over after every passing package samples the
    not-yet-passing pool the same way, so held candidates are still
    re-checked as they change. Cap and gates are the caller's,
    unchanged. `rows` is [(updated_ms, pkg, info)]."""
    now = now or datetime.now(timezone.utc)
    unknown = [row for row in sorted(
        rows, key=lambda r: (-(r[0] or 0), r[1]))
        if row[1] not in known_packages]
    if len(unknown) <= cap:
        return unknown
    passing, rest = [], []
    for row in unknown:
        if fdroid_gate_reasons(row[1], row[2], now)[3]:
            rest.append(row)
        else:
            passing.append(row)

    def window(pool, size):
        if size >= len(pool):
            return list(pool)
        head_size = size * 2 // 3
        head, tail = pool[:head_size], pool[head_size:]
        rotated = size - head_size
        start = (seed * rotated) % len(tail)
        return head + [tail[(start + i) % len(tail)]
                       for i in range(rotated)]

    if len(passing) >= cap:
        return window(passing, cap)
    return passing + window(rest, cap - len(passing))


# F-Droid anti-features that bar in-store listing. The store's stance
# is strict: ANY anti-feature the index reports holds the app out of
# the in-store catalog (candidate with the names recorded), exactly as
# before — this set only names the well-known ones for the reason
# text; unknown/future anti-features are held too, never waved in.
FDROID_ANTI_FEATURES_KNOWN = {
    "Ads", "Tracking", "NonFreeNet", "NonFreeAdd", "NonFreeDep",
    "NonFreeAssets", "UpstreamNonFree", "KnownVuln", "NoSourceSince",
    "TetheredNet", "DisabledAlgorithm", "NSFW",
}


def _anti_feature_names(raw):
    """Names from one antiFeatures value in any index flavour: a list
    of strings, a list of {"name"/"id": ...} dicts, or a dict keyed
    by name (index-v2 localizes the description under each name)."""
    names = []
    if isinstance(raw, dict):
        raw = list(raw.keys())
    for item in raw or []:
        if isinstance(item, dict):
            item = item.get("name") or item.get("id")
        if isinstance(item, str) and item.strip():
            names.append(item.strip())
    return names


def fdroid_anti_features(info):
    """Sorted anti-feature names for an index-v2 package entry: the
    union of metadata-level and latest-version-level antiFeatures
    (either may lag the other). Empty when the index reports none."""
    info = info or {}
    names = set(_anti_feature_names(
        (info.get("metadata") or {}).get("antiFeatures")))
    best, best_code = None, -1
    for version in (info.get("versions") or {}).values():
        code = ((version or {}).get("manifest") or {}).get(
            "versionCode") or 0
        if code >= best_code:
            best, best_code = version, code
    if best:
        names.update(_anti_feature_names(best.get("antiFeatures")))
    return sorted(names)


def anti_feature_reason(names):
    """Candidate reason naming the excluding anti-features, or None
    when there are none. Known names are listed plainly; unknown
    ones are marked as such so a future anti-feature is visible in
    candidates.json instead of silently passing or failing."""
    if not names:
        return None
    labelled = [n if n in FDROID_ANTI_FEATURES_KNOWN
                else f"{n} (unknown)" for n in names]
    return ("anti-features exclude in-store listing: "
            + ",".join(labelled))


def discover_fdroid(known_packages, now, existing=None, seed=None):
    """New/updated F-Droid apps passing the same license+quality gates.

    Uses the official F-Droid index-v2. Dedup by package name; when an app
    exists on both GitHub (developer-signed) and F-Droid, GitHub wins and
    the F-Droid copy is skipped (documented one-source-per-app rule).
    New apps are filed under the store category their F-Droid
    categories map to; already-discovered F-Droid apps still in
    自动发现 are re-filed in place from the same index pass.
    """
    out, held = [], []
    try:
        req = urllib.request.Request("https://f-droid.org/repo/index-v2.json")
        req.add_header("User-Agent", USER_AGENT)
        with urllib.request.urlopen(req, timeout=120) as resp:
            index = json.loads(resp.read().decode("utf-8", "replace"))
    except Exception as e:
        print(f"WARN fdroid index failed: {e}", file=sys.stderr)
        return out, held
    packages = index.get("packages", {})
    # Re-file known F-Droid discoveries that predate category mapping.
    # Index is already downloaded, so this pass costs no requests and
    # is not bounded by the per-run check cap.
    existing_by_pkg = {
        e["packageName"]: e for e in (existing or [])
        if e.get("packageName")
        and (e.get("source") or {}).get("type") == "fdroid"}
    refiled = 0
    dropped_anti = []
    for pkg, entry in existing_by_pkg.items():
        info = packages.get(pkg)
        if info is None:
            continue  # vanished from index: unknown, not proven bad
        # Anti-feature exclusion applies to already-listed apps too,
        # not just discovery day (same precedent as the external
        # freshness re-check): an app that gained Tracking/NonFreeNet
        # etc. drops back to candidates with the reason named. Its
        # package stays in known_packages, so it cannot re-join this
        # same run through the new-discovery path below.
        anti = fdroid_anti_features(info)
        entry["antiFeatures"] = anti
        if anti:
            dropped_anti.append(entry)
            held.append({
                "repo": f"fdroid:{pkg}", "name": entry.get("name"),
                "author": entry.get("author"),
                "description": entry.get("description", ""),
                "license": entry.get("license"),
                "stars": entry.get("stars") or 0,
                "packageName": pkg,
                "antiFeatures": anti,
                "checkedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
                "reasons": [
                    f"listed app dropped: {anti_feature_reason(anti)}"],
            })
            continue
        if entry.get("category") not in (None, "", "自动发现"):
            continue
        meta = info.get("metadata", {})
        category = fdroid_store_category(meta.get("categories"))
        if category != "自动发现":
            entry["category"] = category
            entry["fdroidCategories"] = fdroid_category_names(
                meta.get("categories"))
            refiled += 1
    if dropped_anti and existing is not None:
        dropped_ids = {id(e) for e in dropped_anti}
        existing[:] = [e for e in existing
                       if id(e) not in dropped_ids]
        for entry in dropped_anti:
            print(f"DROPPED fdroid {entry.get('packageName')}: "
                  f"{anti_feature_reason(entry['antiFeatures'])}")
    if refiled:
        print(f"discovery fdroid: re-filed {refiled} known apps "
              "out of 自动发现")
    rows = []
    for pkg, info in packages.items():
        meta = info.get("metadata", {})
        updated = meta.get("lastUpdated") or 0
        rows.append((updated, pkg, info))
    # Quality-passing + recently-updated first, with a seed-rotated
    # tail window (see fdroid_check_order); known packages never
    # consume the cap.
    if seed is None:
        seed = run_seed(now)
    checked = 0
    for updated_ms, pkg, info in fdroid_check_order(
            rows, known_packages, seed, now=now):
        meta = info.get("metadata", {})
        license_id = meta.get("license")
        # The identical gates the check-order pre-screen applied.
        name, summary, anti, reasons = fdroid_gate_reasons(
            pkg, info, now)
        checked += 1
        record = {
            "repo": f"fdroid:{pkg}", "name": name,
            "author": meta.get("authorName") or "F-Droid",
            "description": clean_text(summary, DESCRIPTION_LIMIT),
            "license": license_id,
            "stars": 0, "packageName": pkg,
            "antiFeatures": anti,
            "checkedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
        }
        if reasons:
            record["reasons"] = reasons
            held.append(record)
        else:
            slug = re.sub(r"[^a-z0-9]+", "-", pkg.lower()).strip("-")
            # Official F-Droid images only, Chinese locale first, and
            # only once verified to really serve an image.
            icon = None
            icon_candidates = []
            icons = meta.get("icon") or {}
            for locale in FDROID_LOCALES:
                icon_name = (icons.get(locale) or {}).get("name") \
                    if isinstance(icons, dict) else None
                if icon_name:
                    icon_candidates.append(
                        f"https://f-droid.org/repo/{pkg}/{locale}/"
                        f"{icon_name}")
            for locale in ("zh-Hans", "en-US"):
                icon_candidates.append(
                    f"https://f-droid.org/repo/{pkg}/{locale}/icon.png")
            for candidate in _dedupe(icon_candidates):
                if verify_image(candidate):
                    icon = candidate
                    break
            # First locale with verified phone screenshots wins;
            # locales are never mixed in one list.
            shots = []
            all_shots = meta.get("screenshots") or {}
            for locale in FDROID_LOCALES:
                locale_shots = []
                phone = (all_shots.get(locale) or {}).get("phone", []) \
                    if isinstance(all_shots, dict) else []
                for shot in phone or []:
                    if isinstance(shot, dict) and shot.get("name"):
                        url = (f"https://f-droid.org/repo/{pkg}/{locale}/"
                               f"phoneScreenshots/{shot['name']}")
                        if verify_image(url):
                            locale_shots.append(url)
                    if len(locale_shots) >= 6:
                        break
                if locale_shots:
                    shots = locale_shots
                    break
            out.append({
                "screenshots": shots,
                "id": f"auto-fd-{slug}", "name": name,
                "author": record["author"],
                "category": fdroid_store_category(
                    meta.get("categories")),
                "fdroidCategories": fdroid_category_names(
                    meta.get("categories")),
                "description": record["description"],
                "intro": clean_intro(None, summary),
                "packageName": pkg,
                "license": license_id, "iconUrl": icon,
                "antiFeatures": anti,
                "permissions": fdroid_entry_permissions(info),
                "origin": "auto",
                "source": {"type": "fdroid", "package": pkg},
            })
    print(f"discovery fdroid: checked {checked}, passed {len(out)}, "
          f"held {len(held)}")
    return out, held


EXTERNAL_RECHECK_CAP = 20
IMAGE_GAP_BACKFILL_CAP = 10


def backfill_discovered_image_gaps(discovered, cap=IMAGE_GAP_BACKFILL_CAP,
                                   icon_prober=None,
                                   screenshot_prober=None,
                                   screenshot_status=None):
    """Gap-targeted icon/screenshot backfill for already-discovered
    entries: only entries actually missing a component are probed
    (both-missing first, then stars), at most `cap` entries per run,
    from the same verified official trees new discoveries use.
    Entries added this run were just probed, so callers run this on
    the pre-existing list. Returns a summary dict for
    candidates.json; still-missing lists cover capped-out entries
    too, so the remaining gap is never hidden."""
    icon_prober = icon_prober or (
        lambda e: probe_icon((e.get("source") or {}).get("repo"),
                             e.get("packageName")))
    screenshot_prober = screenshot_prober or (
        lambda e: probe_screenshots(
            (e.get("source") or {}).get("repo"), e.get("packageName")))

    def missing(entry):
        need = []
        if not (isinstance(entry.get("iconUrl"), str)
                and entry["iconUrl"].strip()):
            need.append("icon")
        shots = entry.get("screenshots")
        if not (isinstance(shots, list)
                and any(isinstance(u, str) and u.strip() for u in shots)):
            need.append("screenshots")
        return need

    # Dimension gate on already-listed screenshots: provably
    # non-screenshot images are purged (entry then joins the gap
    # queue below); unknown dimensions stay. Checker injectable
    # via screenshot_status for tests.
    for entry in discovered:
        shots = entry.get("screenshots")
        if isinstance(shots, list) and shots:
            entry["screenshots"] = filter_screenshots(
                shots, checker=screenshot_status)
    queue = [(e, missing(e)) for e in discovered]
    queue = [(e, need) for e, need in queue if need]
    queue.sort(key=lambda item: (
        -len(item[1]),
        -(item[0].get("stars") if isinstance(item[0].get("stars"), int)
          and not isinstance(item[0].get("stars"), bool) else 0),
        str(item[0].get("id") or "")))
    filled_icon, filled_shots, attempted = [], [], 0
    for entry, need in queue[:max(0, cap)]:
        attempted += 1
        if "icon" in need:
            found = icon_prober(entry)
            if found:
                entry["iconUrl"] = found
                filled_icon.append(entry.get("id"))
        if "screenshots" in need:
            found = screenshot_prober(entry)
            if found:
                entry["screenshots"] = list(found)[:6]
                filled_shots.append(entry.get("id"))
    still_icon = [e.get("id") for e, need in queue
                  if "icon" in need and "icon" in missing(e)]
    still_shots = [e.get("id") for e, need in queue
                   if "screenshots" in need
                   and "screenshots" in missing(e)]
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
    }


def _external_drop_record(entry, repo, now, reason):
    return {
        "repo": repo, "name": entry.get("name"),
        "author": entry.get("author"),
        "description": entry.get("description", ""),
        "license": entry.get("license"),
        "stars": entry.get("stars") or 0,
        "packageName": entry.get("packageName"),
        "checkedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "reasons": [f"external listing dropped: {reason}"],
    }


def recheck_external_entries(discovered, now, fetch_repo=None,
                             fetch_latest=None,
                             cap=EXTERNAL_RECHECK_CAP):
    """Health-recheck already-listed external-only apps.

    Every external entry is rechecked (stale/dateless first, capped
    per run), not just ones that already look stale:
    - repo gone (404), archived/disabled, turned fork, transferred
      to the store owner, mod-style wording, or no fresh stable
      release => dropped back to candidates, reason named;
    - renamed repo, fresh version/date, license and star/fork data
      are refreshed in place;
    - license now in ALLOWED_LICENSES => promoted in-store ONLY
      with a fresh stable release carrying a usable APK (same
      pick_apk + 0.5-300 MB gate as new discoveries) and a known
      package name; otherwise it stays external and is reported as
      promotable-blocked. Nothing is mirrored either way.
    Non-404 API failures are unknown: the listing is kept as-is.
    Returns (kept, dropped_records, promoted_records, summary);
    kept preserves the original list order. fetch_repo/fetch_latest
    are injectable; injecting only fetch_latest (the old
    refresh_external_entries shape) skips repo-metadata checks."""
    injected_latest_only = fetch_latest is not None \
        and fetch_repo is None
    if fetch_repo is None:
        def fetch_repo(repo):
            return api(f"https://api.github.com/repos/{repo}")
    if fetch_latest is None:
        def fetch_latest(repo):
            return api(
                f"https://api.github.com/repos/{repo}/releases/latest")
    external = [e for e in discovered
                if e.get("downloadPolicy") == "external"
                and (e.get("source") or {}).get("repo")]
    order = sorted(
        external,
        key=lambda e: (
            0 if is_stale_release(e.get("publishedAt"), now) else 1,
            e.get("publishedAt") or "",
            str(e.get("id") or "")))
    checked_ids = {id(e) for e in order[:max(0, cap)]}
    dropped, promoted, blocked = [], [], []
    dropped_ids, unknown = set(), 0
    for entry in order:
        if id(entry) not in checked_ids:
            continue
        repo = entry["source"]["repo"]
        repo_info = {}
        if not injected_latest_only:
            try:
                repo_info = fetch_repo(repo) or {}
            except urllib.error.HTTPError as e:
                if e.code == 404:
                    dropped.append(_external_drop_record(
                        entry, repo, now, "repository no longer exists"))
                    dropped_ids.add(id(entry))
                else:
                    unknown += 1
                continue
            except Exception:
                unknown += 1
                continue
            reason = None
            if repo_info.get("archived") or repo_info.get("disabled"):
                reason = "repository archived/disabled"
            elif repo_info.get("fork"):
                reason = "repository is a fork"
            elif ((repo_info.get("owner") or {}).get("login", "")
                    .lower() in OWNER_EXCLUDE):
                reason = "store owner's own app (added by hand only)"
            elif BAD_WORDS.search(
                    f"{repo_info.get('name') or entry.get('name') or ''} "
                    f"{repo_info.get('description') or ''}"):
                reason = "mod/crack-style wording"
            if reason:
                dropped.append(_external_drop_record(
                    entry, repo, now, reason))
                dropped_ids.add(id(entry))
                continue
            full_name = repo_info.get("full_name")
            if full_name and full_name.lower() != repo.lower():
                # Renamed/transferred: follow the official repo so
                # the listing does not rot into a dead link.
                if (entry.get("sourceUrl") or "").rstrip("/").lower() \
                        == f"https://github.com/{repo}".lower():
                    entry["sourceUrl"] = \
                        f"https://github.com/{full_name}"
                entry["source"]["repo"] = repo = full_name
            license_id = (repo_info.get("license") or {}).get("spdx_id")
            if license_id:
                entry["license"] = license_id
            if isinstance(repo_info.get("stargazers_count"), int):
                entry["stars"] = repo_info["stargazers_count"]
            if isinstance(repo_info.get("forks_count"), int):
                entry["forks"] = repo_info["forks_count"]
        try:
            release = fetch_latest(repo)
        except urllib.error.HTTPError as e:
            if e.code == 404:
                dropped.append(_external_drop_record(
                    entry, repo, now, "no GitHub release"))
                dropped_ids.add(id(entry))
            else:
                unknown += 1
            continue
        except Exception:
            unknown += 1
            continue
        if not release or release.get("prerelease") \
                or release.get("draft"):
            dropped.append(_external_drop_record(
                entry, repo, now,
                "latest release is prerelease/draft or missing"))
            dropped_ids.add(id(entry))
            continue
        if is_stale_release(release.get("published_at"), now):
            dropped.append(_external_drop_record(
                entry, repo, now,
                f"latest release older than {MAX_RELEASE_AGE_DAYS} days"))
            dropped_ids.add(id(entry))
            continue
        entry["version"] = release.get(
            "tag_name", "").lstrip("v") or entry.get("version", "")
        entry["publishedAt"] = release.get("published_at")
        if entry.get("license") in ALLOWED_LICENSES:
            asset = pick_apk(release.get("assets", []))
            usable = asset is not None and entry.get("packageName") \
                and 512 * 1024 <= (asset.get("size") or 0) \
                <= 300 * 1024 * 1024
            if usable:
                entry["downloadPolicy"] = "in-store"
                if entry.get("category") == "官方外链":
                    entry["category"] = "自动发现"
                promoted.append({
                    "repo": repo, "id": entry.get("id"),
                    "license": entry.get("license"),
                    "version": entry.get("version"),
                    "packageName": entry.get("packageName"),
                })
            else:
                blocked.append(entry.get("id"))
    kept = [e for e in discovered if id(e) not in dropped_ids]
    summary = {
        "externalCount": len(external),
        "checkedCount": len(checked_ids),
        "uncheckedCount": len(external) - len(checked_ids),
        "unknownCount": unknown,
        "keptCount": len(external) - len(dropped),
        "droppedCount": len(dropped),
        "promotedCount": len(promoted),
        "promotableBlocked": blocked,
    }
    return kept, dropped, promoted, summary


def refresh_external_entries(discovered, now, fetch_latest=None):
    """Compatibility wrapper: (kept, dropped) from the full external
    health re-check (see recheck_external_entries)."""
    kept, dropped, _promoted, _summary = recheck_external_entries(
        discovered, now, fetch_latest=fetch_latest)
    return kept, dropped


def main():
    if deadline_passed():
        print(f"continuous discovery deadline {DEADLINE_UTC} passed; "
              "skipping scheduled run (manual dispatch still works, "
              "move DISCOVERY_DEADLINE_UTC to re-enable)")
        return 0
    curated = json.loads(APPS_FILE.read_text(encoding="utf-8"))["apps"]
    discovered = []
    if DISCOVERED_FILE.exists():
        discovered = json.loads(
            DISCOVERED_FILE.read_text(encoding="utf-8")).get("apps", [])
    # Previous run's report (candidates.json) for the v1.9 repair
    # closure / health trend; read before it is overwritten below.
    # A missing or corrupt file just means no previous patrol.
    previous_candidates = {}
    if CANDIDATES_FILE.exists():
        try:
            loaded = json.loads(
                CANDIDATES_FILE.read_text(encoding="utf-8"))
            if isinstance(loaded, dict):
                previous_candidates = loaded
        except Exception:
            previous_candidates = {}
    now = datetime.now(timezone.utc)
    # External-only listings face the same 365-day freshness gate on
    # every run, not just discovery day; stale ones drop to
    # candidates and are excluded from re-adding this run.
    (discovered, dropped_external, promoted_external,
     external_health) = recheck_external_entries(discovered, now)
    for record in dropped_external:
        print(f"DROPPED external {record['repo']}: "
              f"{record['reasons'][0]}")
    for record in promoted_external:
        print(f"PROMOTED external {record['repo']}: license "
              f"{record['license']} now allowed, fresh release with "
              f"usable APK; in-store from this run")
    # One listing per packageName across sources: duplicates already
    # sitting in discovered.json (vs curated, or GitHub vs F-Droid
    # copies) drop here, keeping curated/developer-signed, and are
    # reported in candidates.json below.
    discovered, duplicate_records = dedupe_discovered(
        curated, discovered, now)
    for record in duplicate_records:
        print(f"DROPPED duplicate {record['repo']}: "
              f"{record['reasons'][0]}")
    # Gap-targeted image backfill on the pre-existing discovered
    # list (new additions below are probed at add time).
    image_gap_backfill = backfill_discovered_image_gaps(discovered)
    print(f"discovery image gaps: attempted "
          f"{image_gap_backfill['attemptedCount']}/"
          f"{image_gap_backfill['gapEntryCount']} gap entries, filled "
          f"icon {image_gap_backfill['filledIconCount']}, screenshots "
          f"{image_gap_backfill['filledScreenshotsCount']}, still "
          f"missing icon "
          f"{image_gap_backfill['stillMissingIconCount']}/screenshots "
          f"{image_gap_backfill['stillMissingScreenshotsCount']}; "
          f"external health {external_health}")
    known_repos = {r["repo"].lower() for r in dropped_external}
    known_packages = set()
    for a in curated + discovered:
        if a.get("source", {}).get("repo"):
            known_repos.add(a["source"]["repo"].lower())
        if a.get("packageName"):
            known_packages.add(a["packageName"])

    pushed_after = (now - timedelta(days=MAX_PUSH_AGE_DAYS)).strftime("%Y-%m-%d")

    seed = run_seed(now)
    sort = search_sort(seed)
    page = search_page(seed)
    counts = category_counts(curated + discovered)
    queries = select_queries(seed, counts)
    print(f"discovery: seed {seed}, sort={sort}, page={page}, "
          f"category counts={counts}, "
          f"gap order={gap_category_order(counts, seed)}, "
          f"queries={queries}")
    found = {}
    for q in queries:
        query = f"{q} stars:>={MIN_STARS} pushed:>{pushed_after} archived:false fork:false"
        url = ("https://api.github.com/search/repositories?q="
               + urllib.parse.quote(query)
               + f"&sort={sort}&order=desc&per_page=50&page={page}")
        try:
            data = api(url)
        except Exception as e:
            print(f"WARN search failed {q}: {e}", file=sys.stderr)
            continue
        for item in data.get("items", []):
            found[item["full_name"].lower()] = item
        time.sleep(1)  # search API is rate-sensitive; be polite

    print(f"discovery: {len(found)} repos from search")
    candidates = list(dropped_external) + duplicate_records
    passed, external = [], []
    checked = 0
    for repo in sorted(found.values(), key=lambda r: -r.get("stargazers_count", 0)):
        full = repo["full_name"]
        if full.lower() in known_repos:
            continue
        if checked >= MAX_CHECK_PER_RUN:
            break
        checked += 1
        reasons = []
        license_id = (repo.get("license") or {}).get("spdx_id")
        if not license_id or license_id == "NOASSERTION":
            reasons.append("no license detected")
        elif license_id not in ALLOWED_LICENSES:
            reasons.append(f"license not OSI-allowed: {license_id}")
        if repo.get("fork"):
            reasons.append("is a fork")
        if repo.get("archived") or repo.get("disabled"):
            reasons.append("archived/disabled")
        if repo["owner"]["login"].lower() in OWNER_EXCLUDE:
            reasons.append("store owner's own app (added by hand only)")
        if repo.get("stargazers_count", 0) < MIN_STARS:
            reasons.append(f"stars < {MIN_STARS}")
        pushed = parse_time(repo.get("pushed_at"))
        if not pushed or now - pushed > timedelta(days=MAX_PUSH_AGE_DAYS):
            reasons.append(f"not pushed within {MAX_PUSH_AGE_DAYS} days")
        desc = (repo.get("description") or "").strip()
        if not clean_text(desc):
            reasons.append("no description")
        if BAD_WORDS.search(f"{repo['name']} {desc}"):
            reasons.append("mod/crack-style wording")

        release = asset = package = None
        other_reasons = [r for r in reasons if "license" not in r]
        if not other_reasons:
            try:
                release = api(
                    f"https://api.github.com/repos/{full}/releases/latest")
            except Exception:
                reasons.append("no GitHub release")
            time.sleep(0.3)
        if release is not None:
            if release.get("prerelease") or release.get("draft"):
                reasons.append("latest release is prerelease/draft")
            # Freshness gate for in-store AND external-only alike:
            # a stale release is a non-license reason, so
            # discovery_bucket can never route it to external.
            if is_stale_release(release.get("published_at"), now):
                reasons.append(f"release older than {MAX_RELEASE_AGE_DAYS} days")
            asset = pick_apk(release.get("assets", []))
            if asset is None:
                reasons.append("no arm64/universal APK asset in latest release")
            elif not (512 * 1024 <= (asset.get("size") or 0) <= 300 * 1024 * 1024):
                reasons.append("APK size outside 0.5-300 MB")
        if not other_reasons and release is not None and not [
                r for r in reasons if "license" not in r]:
            package = extract_package(full)
            if not package:
                reasons.append("package name not extractable")
            elif package in known_packages:
                reasons.append("package already in catalog")

        record = {
            "repo": full,
            "name": repo["name"],
            "author": repo["owner"]["login"],
            "description": clean_text(desc, DESCRIPTION_LIMIT),
            "license": license_id,
            "stars": repo.get("stargazers_count", 0),
            "packageName": package,
            "publishedAt": release.get("published_at")
            if release else None,
            "checkedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
        }
        bucket = discovery_bucket(reasons, package)
        if bucket == "passed":
            passed.append((repo, record, asset))
        elif bucket == "external":
            # Legit official project, only the license blocks in-store
            # download: list as external-only, button jumps to GitHub.
            record["version"] = (release.get("tag_name", "").lstrip("v")
                                 if release else "")
            record["publishedAt"] = release.get("published_at") if release else None
            external.append((repo, record))
        else:
            record["reasons"] = reasons
            candidates.append(record)

    # Two repos can pass in one run with the same packageName (the
    # per-repo gate only checks the pre-run catalog). First claim
    # wins — passed/external are sort_score-ordered (log stars +
    # activity bonus - scaled health penalty when a health stamp
    # is present; fresh records carry none and stay neutral),
    # in-store before external — later copies are reported as
    # duplicates and do not consume the per-run cap.
    # Ranking only: gates and caps are unchanged, and a dateless
    # entry's neutral bonus never pushes it below a dormant one.
    for pool in (passed, external):
        pool.sort(key=lambda item: (
            -sort_score(item[1], now),
            -(item[1].get("stars") or 0),
            item[0]["full_name"].lower()))
    package_labels = {
        a["packageName"]: _entry_label(a)
        for a in curated + discovered if a.get("packageName")}

    def claim_or_report(record):
        pkg = record.get("packageName")
        if pkg and pkg in known_packages:
            record["duplicateKind"] = "same-package"
            record["duplicateOf"] = package_labels.get(
                pkg, "already listed")
            record["reasons"] = [
                f"duplicate package {pkg}: kept "
                f"{record['duplicateOf']}"]
            candidates.append(record)
            return False
        return True

    added = []
    for repo, record, asset in passed:
        if len(added) >= MAX_ADD_PER_RUN:
            if claim_or_report(record):
                record["reasons"] = [
                    f"passed gates; held by per-run cap {MAX_ADD_PER_RUN}"]
                candidates.append(record)
            continue
        if not claim_or_report(record):
            continue
        slug = re.sub(r"[^a-z0-9]+", "-", repo["name"].lower()).strip("-")
        entry = {
            "id": f"auto-{slug}",
            "name": repo["name"],
            "author": repo["owner"]["login"],
            "category": "自动发现",
            "description": record["description"],
            "intro": clean_intro(None, record["description"]),
            "packageName": record["packageName"],
            "license": record["license"],
            "iconUrl": probe_icon(repo["full_name"],
                                  record["packageName"]),
            "screenshots": probe_screenshots(repo["full_name"],
                                             record["packageName"]),
            "permissions": fetch_permissions(repo["full_name"]),
            "origin": "auto",
            "stars": repo.get("stargazers_count"),
            "forks": repo.get("forks_count"),
            "source": {"type": "github", "repo": repo["full_name"]},
        }
        discovered.append(entry)
        added.append(entry)
        known_repos.add(repo["full_name"].lower())
        known_packages.add(record["packageName"])
        package_labels[record["packageName"]] = repo["full_name"]

    added_external = []
    for repo, record in external:
        if len(added_external) >= MAX_EXTERNAL_PER_RUN:
            if claim_or_report(record):
                record["reasons"] = [
                    "license blocks in-store download; "
                    "held by external per-run cap"]
                candidates.append(record)
            continue
        if not claim_or_report(record):
            continue
        slug = re.sub(r"[^a-z0-9]+", "-", repo["name"].lower()).strip("-")
        entry = {
            "id": f"ext-{slug}", "name": repo["name"],
            "author": repo["owner"]["login"], "category": "官方外链",
            "description": record["description"],
            "intro": clean_intro(None, record["description"]),
            "packageName": record["packageName"],
            "license": record["license"],
            "iconUrl": probe_icon(repo["full_name"],
                                  record["packageName"]),
            "screenshots": probe_screenshots(repo["full_name"],
                                             record["packageName"]),
            "permissions": fetch_permissions(repo["full_name"]),
            "origin": "auto", "downloadPolicy": "external",
            "stars": repo.get("stargazers_count"),
            "forks": repo.get("forks_count"),
            "version": record.get("version", ""),
            "publishedAt": record.get("publishedAt"),
            "sourceUrl": repo["html_url"],
            "source": {"type": "github", "repo": repo["full_name"]},
        }
        discovered.append(entry)
        added_external.append(entry)
        known_repos.add(repo["full_name"].lower())
        known_packages.add(record["packageName"])
        package_labels[record["packageName"]] = repo["full_name"]

    # F-Droid discovery, same gates, dedup across sources.
    fd_passed, fd_held = discover_fdroid(
        known_packages, now, existing=discovered, seed=seed)
    candidates.extend(fd_held)
    # Same health-aware ranking as the GitHub pools before the cap
    # slice; stable, so equal scores keep discover_fdroid's
    # check order (fresh F-Droid entries carry no health stamp and
    # stay neutral). Cap and gates unchanged.
    fd_passed.sort(key=lambda e: -sort_score(e, now))
    room = max(0, MAX_ADD_PER_RUN - len(added))
    for entry in fd_passed[:room]:
        discovered.append(entry)
        added.append(entry)
        known_packages.add(entry["packageName"])
    for entry in fd_passed[room:]:
        candidates.append({
            "repo": f"fdroid:{entry['packageName']}", "name": entry["name"],
            "author": entry["author"], "description": entry["description"],
            "license": entry["license"], "stars": 0,
            "packageName": entry["packageName"],
            "checkedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
            "reasons": [f"passed gates; held by per-run cap {MAX_ADD_PER_RUN}"],
        })

    activity_counts = mark_activity(discovered, now)
    same_name = same_name_report(curated + discovered)
    for group in same_name:
        print(f"WARN same-name different-source {group['name']}: "
              + ", ".join(
                  f"{e['id']} ({e['packageName']}/"
                  f"{e['sourceType']}:{e['source']})"
                  for e in group["entries"])
              + " — kept all, needs a human look")
    screenshot_quality = screenshot_quality_report(discovered)
    duplicate_checklist = duplicate_confirmation_checklist(
        candidates, same_name)
    # Dead-link patrol + health total over the discovered list as it
    # ships to discovered.json. Report only, into candidates.json:
    # gates, caps and the deadline above are untouched. The per-entry
    # health stamp rides along so crawl.py (and candidates.json
    # readers) see the same signal its featured row will use.
    previous_generated_at = previous_candidates.get("generatedAt")
    if not isinstance(previous_generated_at, str):
        previous_generated_at = None
    link_health = link_health_report(
        discovered,
        previous_link_health=previous_candidates.get("linkHealth"),
        previous_generated_at=previous_generated_at)
    mark_entry_health(discovered, link_health, screenshot_quality)
    # Health now feeds discovery ranking (v1.8): restamp
    # baseSortScore / healthSortPenalty / sortScore from the fresh
    # health stamps so discovered.json ships the health-adjusted
    # ranking, not the pre-patrol one. Activity is recomputed
    # identically; gates and caps above already ran and do not
    # re-run.
    activity_counts = mark_activity(discovered, now)
    health_sort = health_sort_report(discovered)
    previous_catalog_health = previous_candidates.get(
        "catalogHealth")
    if not isinstance(previous_catalog_health, dict):
        previous_catalog_health = None
    previous_trend = previous_candidates.get("healthTrend")
    if not isinstance(previous_trend, dict):
        previous_trend = (previous_catalog_health or {}).get("trend")
    catalog_health = catalog_health_report(
        discovered, link_health,
        duplicate_pending=len(duplicate_checklist),
        screenshot_quality=screenshot_quality, now=now,
        previous_trend=previous_trend,
        previous_catalog_health=previous_catalog_health,
        previous_generated_at=previous_generated_at,
        generated_at=now.strftime("%Y-%m-%dT%H:%M:%SZ"))
    for row in link_health["deadLinks"]:
        print(f"WARN dead link {row['id']}: {row['kind']} "
              f"{row['url']} ({row['reason']})", file=sys.stderr)
    # Scale/coverage report over the discovered list as it ships
    # (health/activity already stamped above). Report only.
    coverage = catalog_coverage_report(discovered)
    DISCOVERED_FILE.write_text(json.dumps(
        {"apps": discovered}, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8")
    CANDIDATES_FILE.write_text(json.dumps({
        "generatedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "checked": checked,
        "addedThisRun": [a["source"].get("repo") or a["packageName"]
                         for a in added],
        "addedExternalThisRun": [(a.get("source") or {}).get("repo")
                                 or a.get("packageName")
                                 for a in added_external],
        "promotedExternalThisRun": promoted_external,
        "externalHealth": external_health,
        "imageGapBackfill": image_gap_backfill,
        "activityCounts": activity_counts,
        "activitySort": {"bonusByLevel": dict(ACTIVITY_BONUS),
                         "maxBonus": ACTIVITY_BONUS_MAX},
        "screenshotQuality": screenshot_quality,
        "linkHealth": link_health,
        "healthSort": health_sort,
        "catalogHealth": catalog_health,
        "coverage": coverage,
        "repairClosure": link_health["repairClosure"],
        "healthTrend": catalog_health["trend"],
        "duplicateReport": {
            "samePackageDroppedCount": sum(
                1 for c in candidates
                if c.get("duplicateKind") == "same-package"),
            "sameNameDifferentSource": same_name,
            "sameNameGroupCount": len(same_name),
            "confirmationChecklist": duplicate_checklist,
            "confirmationPendingCount": len(duplicate_checklist),
        },
        "candidates": candidates,
    }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    print(f"discovery: checked {checked}, passed {len(passed)}, "
          f"added {len(added)}, external {len(added_external)}, "
          f"candidates {len(candidates)}")
    print(coverage["text"])
    sq = screenshot_quality
    print(f"screenshot quality: {sq['totalScreenshots']} screenshots "
          f"on {sq['appsWithScreenshots']}/{sq['totalApps']} apps, "
          f"ok {sq['statusCounts']['ok']}, bad "
          f"{sq['statusCounts']['bad']}, unknown "
          f"{sq['statusCounts']['unknown']}, dimension coverage "
          f"{sq['dimensionCoveragePercent']}%; duplicate confirmation "
          f"pending {len(duplicate_checklist)}")
    print(f"link health: {link_health['totalLinks']} links, ok "
          f"{link_health['statusCounts']['ok']}, dead "
          f"{link_health['deadCount']}, unknown "
          f"{link_health['unknownCount']}, missing "
          f"{link_health['missingCount']}; repair suggestions "
          f"{link_health['repairSuggestionCount']} (auto "
          f"{link_health['autoFixableCount']}, manual "
          f"{link_health['manualCount']}); "
          f"{catalog_health['text']}, "
          f"weakest {catalog_health['weakestComponent']}; "
          f"{health_sort['text']}; repair auto-execution queued "
          f"{link_health['repairAutoExecution']['queuedCount']}, "
          f"manual "
          f"{link_health['repairAutoExecution']['manualRequiredCount']}; "
          f"{link_health['repairClosure']['text']}; "
          f"{catalog_health['trend']['text']}")
    for a in added:
        # F-Droid-sourced entries have no source.repo (their
        # source is {type: fdroid, package: ...}); printing it
        # directly crashed the 2026-12-19 scheduled run after
        # the files were already written.
        print(f"ADDED {(a.get('source') or {}).get('repo') or a.get('packageName') or a.get('id')} "
              f"({a.get('license')}, {a.get('packageName')})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
