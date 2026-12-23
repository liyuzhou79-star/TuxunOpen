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
- Not a fork, not archived/disabled. The store owner's repos are
  seeded in catalog/apps.json like any other curated entry, so
  auto-discovery skips that owner to avoid duplicate listings.
- Quality signals: >=80 stars, pushed within 180 days, has a description.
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
carries `coverage` (v2.0, catalog_coverage_report, now in
tools/crawler_common.py): the scale/coverage report over the
discovered list as it ships — totals by
origin/policy/category/source/license, per-field coverage
percents, quality distribution, APK-size stats. Report only;
gates, caps and the deadline do not move. v2.1 adds 分类补齐
(GitHub discoveries filed by their own topics / distinctive
description phrases, existing 自动发现 entries backfilled the
same way, F-Droid category names matched in every locale;
ambiguous apps stay unfiled, external stays 官方外链) and the
`discoveryQuality` 发现质量复盘 (funnel, held-reason taxonomy
with top blocker, addition completeness, category-gap movement,
unchanged-gates stamp) in candidates.json. v2.2 截图缺口补齐加强:
the discovered image-gap backfill gains crawl.py's expanded
official trees (extra locales incl. zh-Hant, Play publisher tree,
repo screenshot folders, tablet trees — path tables shared via
crawler_common.py) and tops up thin entries (1-3 screenshots,
merged deduped, after hard gaps, cap unchanged), with review
fields (thin/topped-up, capped-out, coverage before/after, fill
rate) in imageGapBackfill; F-Droid intake screenshots now fall
back to every locale the index carries and to tablet kinds, and
face the dimension gate like every other source. v2.2 also adds
the 分类回填效果复盘 fields to categoryBackfill (eligible/skipped,
filed/still percents, source/category shares, filed margins,
no-signal vs ambiguous still reasons, category counts
before/after with deltas, uncategorized movement, F-Droid re-file
accounting) and embeds its headline in discoveryQuality. Gates,
caps, the no-mirror rule and the deadline are unchanged.
"""

import base64
import html
import json
import math
import os
import re
import statistics
import sys
import threading
import time
import urllib.error
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from pathlib import Path

# Shared pure helpers live in crawler_common.py (v2.1 extraction);
# imported back under their old names so call sites are unchanged.
# The tools dir is put on sys.path first so this works as a script
# (python3 tools/<this file>), as a module, and in tests.
sys.path.insert(0, str(Path(__file__).resolve().parent))
from crawler_common import (  # noqa: E402
    _EMOJI_RE,
    INTRO_LIMIT,
    PERMISSION_RE,
    PERMISSIONS_LIMIT,
    SCREENSHOT_MIN_SHORT_SIDE,
    SCREENSHOT_MIN_LONG_SIDE,
    SCREENSHOT_MIN_RATIO,
    SCREENSHOT_MAX_RATIO,
    IMAGE_LOCALES,
    METADATA_IMAGE_ROOTS,
    GITHUB_SCREENSHOT_DIRS,
    EXTRA_IMAGE_LOCALES,
    EXPANDED_SCREENSHOT_DIRS,
    SCREENSHOT_THIN_LIMIT,
    IMAGE_EXTS,
    _SCREENSHOT_NAME_RE,
    _NON_SCREENSHOT_RE,
    DUPLICATE_CONFIRM_CHECKS,
    LINK_KINDS,
    _LINK_TARGET_FIELDS,
    REPAIR_CLOSURE_OUTCOMES,
    _REPAIR_CLOSURE_DETAIL,
    HEALTH_PENALTIES,
    HEALTH_DEAD_SCREENSHOT_CAP,
    FEATURED_HEALTH_BLOCKERS,
    _HEALTH_TREND_COMPONENTS,
    HEALTH_TREND_LIMIT,
    HEALTH_TREND_DIRECTION_THRESHOLD,
    _HEALTH_TREND_SPARK,
    _HEALTH_TREND_DIRECTION_LABELS,
    truncate_text,
    clean_text,
    first_sentence,
    clean_intro,
    normalize_permissions,
    parse_manifest_permissions,
    image_dimensions_from_bytes,
    screenshot_dimensions_ok,
    screenshot_dimension_reasons,
    _dimension_summary,
    _valid_screenshots,
    _dedupe,
    natural_key,
    _normalized_name,
    _duplicate_ref,
    _official_source_label,
    icon_candidates,
    screenshot_listing_paths,
    _screenshot_files,
    screenshot_numeric_bases,
    expanded_icon_candidates,
    _expanded_screenshot_files,
    expanded_screenshot_listing_paths,
    expanded_screenshot_numeric_bases,
    screenshot_coverage_snapshot,
    catalog_coverage_report,
    _health_grade,
    _health_number,
    _health_count,
    _parse_health_time,
    _health_trend_direction,
    _health_trend_point,
    _clean_health_trend_point,
    _previous_health_trend_points,
    health_trend_report,
    _same_name_checklist_items,
    _previous_repair_rows,
    link_repair_suggestion,
    _repair_closure_report,
    mark_entry_health,
    _featured_health_summary,
    probe_cache_load,
    probe_cache_get,
    probe_cache_put,
    probe_cache_dump,
)

ROOT = Path(__file__).resolve().parent.parent
APPS_FILE = ROOT / "catalog" / "apps.json"
DISCOVERED_FILE = ROOT / "catalog" / "discovered.json"
CANDIDATES_FILE = ROOT / "catalog" / "candidates.json"
ETAG_FILE = ROOT / "catalog" / "etags.json"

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
    "0BSD", "AAL", "Artistic-2.0", "BSL-1.0",
    "MIT-0", "OFL-1.1", "PostgreSQL", "UPL-1.0",
    "BSD-1-Clause",
}

MIN_STARS = 10
MAX_PUSH_AGE_DAYS = 180
MAX_RELEASE_AGE_DAYS = 365
MAX_ADD_PER_RUN = 600
# Manual dispatch may raise the per-run add cap via the
# workflow_dispatch max_add input (env DISCOVERY_MAX_ADD);
# scheduled runs never set it and stay at MAX_ADD_PER_RUN.
# Clamped so one manual run cannot blow the GitHub core
# budget (4500/hr limiter; the limiter, not this ceiling, is
# what paces API calls) or the catalog refresh that follows.
# Full-force order 2026-12-20: content first, crawl as fast
# as the rate limits safely allow.
MAX_ADD_MANUAL_CEILING = 700


def max_add_per_run():
    raw = os.environ.get("DISCOVERY_MAX_ADD", "").strip()
    if not raw:
        return MAX_ADD_PER_RUN
    try:
        value = int(raw)
    except ValueError:
        return MAX_ADD_PER_RUN
    return max(1, min(MAX_ADD_MANUAL_CEILING, value))
MAX_EXTERNAL_PER_RUN = 120
# Continuous mode (user order 2026-12-20 01:49 CST, overriding the
# earlier 2026-12-20 09:00 Asia/Taipei deadline): keep crawling at
# full force until the user says stop. There is NO default deadline;
# scheduled runs never skip on time. Setting DISCOVERY_DEADLINE_UTC
# to an ISO instant re-arms a stop time if ever wanted. Manual
# dispatch always runs either way.
DEADLINE_UTC = os.environ.get("DISCOVERY_DEADLINE_UTC", "")
MAX_CHECK_PER_RUN = 2200
# F-Droid checks cost ~1s each (index-external probes);
# 2200 of them ate 2269s of the 2026-12-21 run and
# starved GitHub conversion behind the catalog-commit
# lock. Passing packages get first claim on the cap
# (fdroid_check_order), so a smaller cap keeps the
# yield and lets the whole run turn over faster.
FDROID_MAX_CHECK_PER_RUN = 800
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
    # v2.1 category-completion expansion: thin categories (games,
    # browser/privacy) get more distinct corners to sweep, and the
    # fuller categories a couple of new ones. Same gates in main().
    "android topic:board-game",
    "android topic:card-game",
    "android topic:arcade-game",
    "android topic:roguelike",
    "android topic:web-browser",
    "android topic:totp",
    "android topic:encryption",
    "android topic:adblock",
    "android topic:comic-reader",
    "android topic:audiobook",
    "android topic:habit-tracker",
    "android topic:expense-tracker",
    "android topic:clipboard",
    "android topic:automation",
    # v10.84.0 expansion: more everyday corners for the wider
    # 36-query window; same gates appended in main().
    "android topic:file-sharing",
    "android topic:screen-recorder",
    "android topic:photo-editor",
    "android topic:video-editor",
    "android topic:music",
    "android topic:podcast-app",
    "android topic:news-reader",
    "android topic:shopping",
    "android topic:finance-app",
    "android topic:health",
    "android topic:workout",
    "android topic:language-learning",
    "android topic:flashcards",
    "android topic:calculator",
    "android topic:unit-converter",
    "android topic:wallpaper",
    "android topic:icon-pack",
    "android topic:widget",
    "android topic:gesture",
    "android topic:root",
    "android topic:shizuku",
    "android topic:lsposed",
    "android topic:xposed",
    "android topic:magisk",
    # v10.87.0 second-wave corners: thin categories first
    # (games, life, media, browser/privacy), same gates.
    "android topic:sudoku",
    "android topic:solitaire",
    "android topic:minesweeper",
    "android topic:platformer",
    "android topic:tower-defense",
    "android topic:racing-game",
    "android topic:sleep-tracker",
    "android topic:meditation",
    "android topic:water-reminder",
    "android topic:plant-care",
    "android topic:manga-reader",
    "android topic:anime",
    "android topic:radio",
    "android topic:lyrics",
    "android topic:metronome",
    "android topic:tuner",
    "android topic:tor",
    "android topic:dns",
    "android topic:proxy",
    "android topic:sandbox",
    "android topic:ocr",
    "android topic:document-scanner",
    "android topic:voice-recorder",
    "android topic:screen-mirroring",
    # v10.117.0 third-wave corners: thin categories first
    # (games, media, life, browser/privacy), same gates.
    "android topic:word-game",
    "android topic:memory-game",
    "android topic:snake-game",
    "android topic:tetris",
    "android topic:2048",
    "android topic:go-game",
    "android topic:xiangqi",
    "android topic:mahjong",
    "android topic:music-composer",
    "android topic:video-downloader",
    "android topic:subtitle",
    "android topic:comic",
    "android topic:novel",
    "android topic:audio-recorder",
    "android topic:budget",
    "android topic:habit",
    "android topic:journal",
    "android topic:diary",
    "android topic:password-generator",
    "android topic:totp-authenticator",
    "android topic:public-transport-app",
    "android topic:train",
    "android topic:private-browser",
    "android topic:tor-browser",
    "android topic:encrypted-messaging",
    "android topic:secure-messaging",
    "android topic:clipboard-manager",
    "android topic:screen-recorder-app",
    "android topic:file-transfer",
    "android topic:remote-desktop",
    "android topic:system-monitor",
    "android topic:app-store",
    # v10.122.0 seventh-wave corners: thin
    # categories first (games, media, browser/
    # privacy, life, tools), same gates.
    "android topic:reversi",
    "android topic:backgammon",
    "android topic:crossword",
    "android topic:trivia-game",
    "android topic:simulation-game",
    "android topic:strategy-game",
    "android topic:music-streaming",
    "android topic:iptv",
    "android topic:epub",
    "android topic:tts",
    "android topic:podcast-client",
    "android topic:image-viewer",
    "android topic:two-factor",
    "android topic:pgp",
    "android topic:privacy-tools",
    "android topic:tracker-blocker",
    "android topic:secure-notes",
    "android topic:password-vault",
    "android topic:bus",
    "android topic:subway",
    "android topic:calorie-counter",
    "android topic:medication-reminder",
    "android topic:alarm-clock",
    "android topic:stopwatch",
    "android topic:file-browser",
    "android topic:app-manager",
    "android topic:package-manager",
    "android topic:adb",
    "android topic:logcat",
    "android topic:screen-capture",
    "android topic:archive-manager",
    "android topic:batch-rename",
    "android topic:chess-engine",
    "android topic:music-tag-editor",
    "android topic:audio-player",
    "android topic:secure-chat",
    "android topic:private-dns",
    "android topic:todo-list",
    "android topic:public-transit",
    "android topic:step-counter",
    "android topic:file-sync",
    "android topic:notes-app",
    "android topic:trivia",
    "android topic:rpg-game",
    "android topic:idle-game",
    "android topic:farming-game",
    "android topic:tower-defense-game",
    "android topic:ebook-reader-app",
    "android topic:music-editor",
    "android topic:drawing-app",
    "android topic:video-editor-app",
    "android topic:vpn-client",
    "android topic:proxy-client",
    "android topic:secure-file-storage",
    "android topic:encrypted-notes",
    "android topic:shopping-app",
    "android topic:transit-app",
    "android topic:health-tracker",
    "android topic:recipe-app",
    "android topic:workout-app",
    "android topic:code-editor-app",
    "android topic:backup-app",
    "android topic:automation-app",
    "android topic:ftp-client",
    "android topic:ssh-client",
    "android topic:rhythm-game",
    "android topic:visual-novel",
    "android topic:horror-game",
    "android topic:survival-game",
    "android topic:dating-sim",
    "android topic:manga",
    "android topic:torrent",
    "android topic:lyrics-finder",
    "android topic:internet-radio",
    "android topic:shadowsocks",
    "android topic:wireguard-client",
    "android topic:openvpn",
    "android topic:encrypted-chat",
    "android topic:meditation-app",
    "android topic:cookbook",
    "android topic:flashcard",
    "android topic:translator",
    "android topic:converter",
    "android topic:text-recognition",
    "android topic:pdf-editor",
    "android topic:virtual-machine",
    "topic:godot-engine android",
    "topic:libgdx android",
    "topic:unity android",
    "topic:kivy android",
    "android topic:roguelike-game",
    "android topic:shooter-game",
    "android topic:adventure-game",
    "android topic:visual-novel-game",
    "android topic:game-engine",
    "android topic:emulator-frontend",
    "android topic:retro-gaming",
    "android topic:wordle",
    "android topic:quiz",
    "topic:android-tv",
    "android topic:dlna",
    "android topic:camera-app",
    "android topic:speech-to-text",
    "android topic:text-to-speech",
    "android topic:matrix-client",
    "android topic:xmpp",
    "android topic:nostr",
    "android topic:bitcoin-wallet",
    "android topic:monero",
    "android topic:mesh-network",
    "android topic:ham-radio",
    "android topic:smart-home",
    "android topic:fitness-tracker",
    "android topic:cooking",
    "android topic:grocery-list",
    "android topic:budget-app",
    "android topic:flashlight",
    "android topic:compass",
    "android topic:pedometer",
    "android topic:yoga",
    "android topic:running",
    "android topic:cycling",
    "android topic:bird-watching",
    "android topic:astronomy",
    "android topic:stargazing",
    "android topic:plant-identification",
    "android topic:openstreetmap",
    "android topic:osm",
    "android topic:gps-tracker",
    "android topic:geocaching",
    "android topic:syncthing",
    "android topic:nextcloud",
    "android topic:terminal-emulator",
    "android topic:code-editor",
    "android topic:download-manager",
    "android topic:torrent-client",
    "android topic:input-method",
    "android topic:tasker",
    "android topic:bluetooth",
    "android topic:nfc",
    "android topic:usb",
    "android topic:serial-terminal",
    "topic:ionic android",
    "topic:cordova android",
    "topic:xamarin android",
    "topic:dotnet-maui android",
    "topic:wearos",
    "topic:android-wear",
    "topic:material-you android",
    "topic:material3 android",
    "topic:kotlin-multiplatform android",
    "language:kotlin android topic:app",
    "android topic:match-3",
    "android topic:bubble-shooter",
    "android topic:brick-breaker",
    "android topic:incremental-game",
    "android topic:clicker-game",
    "android topic:deck-building",
    "android topic:dungeon-crawler",
    "android topic:metroidvania",
    "android topic:text-adventure",
    "android topic:interactive-fiction",
    "topic:bevy android",
    "topic:raylib android",
    "topic:love2d android",
    "android topic:jellyfin",
    "android topic:subsonic",
    "android topic:navidrome",
    "android topic:audiobookshelf",
    "topic:mpv android",
    "android topic:comic-book-reader",
    "android topic:light-novel",
    "android topic:webtoon",
    "android topic:danmaku",
    "android topic:live-wallpaper",
    "android topic:simplex",
    "android topic:briar",
    "android topic:delta-chat",
    "android topic:jami",
    "android topic:tox",
    "android topic:i2p",
    "android topic:age-encryption",
    "android topic:keepass",
    "android topic:passkeys",
    "android topic:webauthn",
    "android topic:period-tracker",
    "android topic:baby-tracker",
    "android topic:pet-care",
    "android topic:gardening",
    "android topic:hiking",
    "android topic:camping",
    "android topic:fishing",
    "android topic:weather-radar",
    "android topic:earthquake",
    "android topic:air-quality",
    "android topic:moon-phase",
    "android topic:termux",
    "android topic:proot",
    "android topic:linux-on-android",
    "android topic:qemu",
    "android topic:wine",
    "android topic:apk-editor",
    "android topic:decompiler",
    "android topic:network-scanner",
    "android topic:wifi-analyzer",
    "android topic:speed-test",
    "android topic:traceroute",
    "android topic:port-scanner",
    "topic:tauri android",
    "topic:slint android",
    "topic:egui android",
    "topic:iced android",
    "topic:sdl android",
    "topic:defold android",
    "topic:monogame android",
    "android app language:Scala",
    "android app language:Elixir",
    "android app language:Zig",
    "android topic:hidden-object",
    "android topic:escape-room",
    "android topic:city-builder",
    "android topic:tycoon-game",
    "android topic:flight-simulator",
    "android topic:train-simulator",
    "android topic:sports-game",
    "android topic:football-game",
    "android topic:basketball-game",
    "android topic:billiards",
    "android topic:bowling-game",
    "android topic:darts-game",
    "android topic:fishing-game",
    "android topic:audio-editor",
    "android topic:music-production",
    "android topic:drum-machine",
    "android topic:synthesizer",
    "android topic:piano-app",
    "android topic:sheet-music",
    "android topic:karaoke",
    "android topic:video-streaming",
    "android topic:live-streaming",
    "android topic:image-editor",
    "android topic:socks5",
    "android topic:trojan-proxy",
    "android topic:hysteria",
    "android topic:tuic",
    "android topic:naiveproxy",
    "android topic:obfs4",
    "android topic:snowflake",
    "android topic:censorship-circumvention",
    "android topic:dpi-bypass",
    "android topic:domain-fronting",
    "android topic:vocabulary",
    "android topic:kanji",
    "android topic:chinese-learning",
    "android topic:math-practice",
    "android topic:science-app",
    "android topic:geography-quiz",
    "android topic:history-app",
    "android topic:exam-prep",
    "android topic:homework",
    "android topic:typing-tutor",
    "android topic:education-app",
    "android topic:file-encryption",
    "android topic:disk-usage",
    "android topic:storage-analyzer",
    "android topic:battery-monitor",
    "android topic:cpu-monitor",
    "android topic:sensor-app",
    "android topic:gyroscope",
    "android topic:accelerometer",
    "android topic:magnetometer",
    "android topic:barometer",
    "android topic:lux-meter",
    "android topic:sound-meter",
    "topic:avalonia android",
    "topic:uno-platform android",
    "topic:gtk android",
    "topic:qt android",
    "topic:wxwidgets android",
    "android app language:PHP",
    "android app language:Haskell",
    "android app language:OCaml",
    "android app language:Erlang",
    "android app language:Crystal",
    "android topic:pinball-game",
    "android topic:checkers",
    "android topic:ludo",
    "android topic:dominoes",
    "android topic:bingo",
    "android topic:hangman",
    "android topic:tic-tac-toe",
    "android topic:connect-four",
    "android topic:battleship",
    "android topic:minesweeper-game",
    "android topic:snake",
    "android topic:flappy",
    "android topic:endless-runner",
    "android topic:dj-app",
    "android topic:guitar-tuner",
    "android topic:chord",
    "android topic:music-theory",
    "android topic:beat-maker",
    "android topic:media-player",
    "android topic:photo-slideshow",
    "android topic:wallpaper-app",
    "android topic:screensaver",
    "android topic:video-player-app",
    "android topic:dns-over-https",
    "android topic:dns-over-tls",
    "android topic:doh",
    "android topic:encrypted-dns",
    "android topic:firewall-app",
    "android topic:traffic-monitor",
    "android topic:data-usage",
    "android topic:permission-manager",
    "android topic:app-ops",
    "android topic:tracker",
    "android topic:meal-planner",
    "android topic:fasting",
    "android topic:blood-pressure",
    "android topic:glucose",
    "android topic:symptom-tracker",
    "android topic:mental-health",
    "android topic:mood-tracker",
    "android topic:gratitude",
    "android topic:pomodoro",
    "android topic:focus-timer",
    "android topic:grocery",
    "android topic:hex-editor",
    "android topic:json-editor",
    "android topic:regex",
    "android topic:color-picker",
    "android topic:qr-generator",
    "android topic:nfc-tools",
    "android topic:bluetooth-scanner",
    "android topic:wifi-qr",
    "android topic:screen-dimmer",
    "android topic:blue-light-filter",
    "android topic:volume-booster",
    "android topic:equalizer",
    "topic:blazor android",
    "topic:flet android",
    "topic:nativescript android",
    "topic:quasar android",
    "topic:electron android",
    "android app language:Julia",
    "android app language:Lua",
    "android app language:Perl",
    "android app language:Racket",
    "android app language:Nim",
    "android topic:sokoban",
    "android topic:nonogram",
    "android topic:freecell",
    "android topic:klondike",
    "android topic:yahtzee",
    "android topic:scrabble",
    "android topic:jigsaw-puzzle",
    "android topic:sliding-puzzle",
    "android topic:rubiks-cube",
    "android topic:bullet-hell",
    "android topic:space-shooter",
    "android topic:zombie-game",
    "android topic:pacman",
    "android topic:opds",
    "android topic:audiobook-player",
    "android topic:music-player-app",
    "android topic:photo-editor-app",
    "android topic:video-compressor",
    "android topic:image-compressor",
    "android topic:gif-maker",
    "android topic:subtitle-editor",
    "android topic:scrobbler",
    "android topic:meme-generator",
    "android topic:authenticator-app",
    "android topic:vpn-app",
    "android topic:tor-app",
    "android topic:proxy-app",
    "android topic:encrypted-messenger",
    "android topic:secure-messenger",
    "android topic:dns-filter",
    "android topic:bookmark-manager",
    "android topic:read-later",
    "android topic:cookie-manager",
    "android topic:hydration-tracker",
    "android topic:weight-tracker",
    "android topic:dream-journal",
    "android topic:time-tracker",
    "android topic:screen-time",
    "android topic:reading-tracker",
    "android topic:book-tracker",
    "android topic:movie-tracker",
    "android topic:inventory-app",
    "android topic:expiry-tracker",
    "android topic:warranty-tracker",
    "android topic:terminal-app",
    "android topic:text-editor-app",
    "android topic:calculator-app",
    "android topic:app-launcher",
    "android topic:keyboard-app",
    "android topic:downloader-app",
    "android topic:font-manager",
    "android topic:notification-manager",
    "android topic:auto-clicker",
    "android topic:altimeter",
    "android topic:spirit-level",
    "android topic:magnifier",
    "topic:phaser android",
    "topic:pygame android",
    "topic:renpy android",
    "topic:twine android",
    "topic:gamemaker android",
    "android app language:Clojure",
    "android app language:Groovy",
    "android app language:Swift",
    "android app language:Pascal",
    "android app language:Ada",
    "android topic:othello",
    "android topic:shogi",
    "android topic:gomoku",
    "android topic:poker-game",
    "android topic:blackjack",
    "android topic:bridge-game",
    "android topic:hearts-game",
    "android topic:spades-game",
    "android topic:slot-machine",
    "android topic:dice-game",
    "android topic:typing-game",
    "android topic:drawing-game",
    "android topic:party-game",
    "android topic:media-server",
    "android topic:streaming-app",
    "android topic:music-library",
    "android topic:playlist-manager",
    "android topic:album-art",
    "android topic:podcast-downloader",
    "android topic:ebook-library",
    "android topic:pdf-viewer-app",
    "android topic:image-gallery-app",
    "android topic:voice-changer",
    "android topic:password-manager-app",
    "android topic:totp-app",
    "android topic:secure-browser",
    "android topic:private-vault",
    "android topic:encrypted-backup",
    "android topic:anonymous-chat",
    "android topic:onion-routing",
    "android topic:ip-lookup",
    "android topic:whois",
    "android topic:ssl-checker",
    "android topic:calorie-tracker",
    "android topic:water-tracker",
    "android topic:workout-tracker",
    "android topic:pill-reminder",
    "android topic:plant-tracker",
    "android topic:pet-tracker",
    "android topic:car-maintenance",
    "android topic:fuel-tracker",
    "android topic:parking-app",
    "android topic:packing-list",
    "android topic:gift-planner",
    "android topic:device-info",
    "android topic:hardware-info",
    "android topic:benchmark-app",
    "android topic:qr-scanner-app",
    "android topic:barcode-app",
    "android topic:wifi-password",
    "android topic:hotspot-app",
    "android topic:screen-brightness",
    "android topic:night-mode-app",
    "android topic:volume-control",
    "android topic:ringtone-app",
    "android topic:camera-filter",
    "topic:construct android",
    "topic:gdevelop android",
    "topic:cocos2d-x android",
    "topic:threejs android",
    "topic:babylonjs android",
    "android app language:TypeScript",
    "android app language:JavaScript",
    "android app language:Objective-C",
    "android app language:D",
    "android app language:Vala",
    "android topic:chess-puzzle",
    "android topic:word-search",
    "android topic:number-puzzle",
    "android topic:logic-puzzle",
    "android topic:coloring-game",
    "android topic:cooking-game",
    "android topic:racing",
    "android topic:platform-game",
    "android topic:defense-game",
    "android topic:card-battler",
    "android topic:board-game-app",
    "android topic:multiplayer-game",
    "android topic:offline-game",
    "android topic:music-streaming-app",
    "android topic:radio-app",
    "android topic:tv-player",
    "android topic:media-player-app",
    "android topic:image-viewer-app",
    "android topic:ebook-app",
    "android topic:comic-app",
    "android topic:manga-app",
    "android topic:audiobook-app",
    "android topic:lyrics-app",
    "android topic:privacy-browser",
    "android topic:adblocker",
    "android topic:tracker-blocker-app",
    "android topic:encrypted-file",
    "android topic:secure-backup",
    "android topic:anonymous-browser",
    "android topic:ip-address",
    "android topic:network-privacy",
    "android topic:private-chat",
    "android topic:secret-notes",
    "android topic:habit-tracker-app",
    "android topic:expense-manager",
    "android topic:shopping-list-app",
    "android topic:recipe-manager",
    "android topic:weather-forecast",
    "android topic:fitness-app",
    "android topic:health-app",
    "android topic:sleep-app",
    "android topic:meditation-timer",
    "android topic:water-reminder-app",
    "android topic:step-tracker",
    "android topic:file-manager-app",
    "android topic:system-info",
    "android topic:battery-app",
    "android topic:storage-manager",
    "android topic:clipboard-app",
    "android topic:screenshot-app",
    "android topic:qr-code-scanner",
    "android topic:barcode-scanner-app",
    "android topic:wifi-scanner",
    "android topic:bluetooth-app",
    "android topic:sensor-monitor",
    "android topic:device-manager",
    "topic:vue android",
    "topic:react android",
    "topic:angular android",
    "topic:svelte android",
    "topic:nextjs android",
    "android app language:Fortran",
    "android app language:Assembly",
    "android app language:Scheme",
    "topic:common-lisp android",
    "android app language:Prolog",
    "android topic:weiqi",
    "android topic:renju",
    "android topic:shogi-game",
    "android topic:checkers-game",
    "android topic:uno-game",
    "android topic:cribbage",
    "android topic:euchre",
    "android topic:canasta",
    "android topic:gin-rummy",
    "android topic:solitaire-card",
    "android topic:spider-solitaire",
    "android topic:tile-matching",
    "android topic:match-three",
    "android topic:audio-player-app",
    "android topic:radio-player",
    "android topic:iptv-player",
    "android topic:dlna-player",
    "android topic:upnp-player",
    "android topic:chromecast-app",
    "android topic:miracast",
    "android topic:image-editor-app",
    "android topic:video-cutter",
    "android topic:audio-editor-app",
    "android topic:otp-authenticator",
    "android topic:pgp-encryption",
    "android topic:gpg-app",
    "android topic:sftp-client",
    "android topic:webdav-client",
    "android topic:sync-app",
    "android topic:cloud-storage",
    "android topic:anti-tracking",
    "android topic:hosts-editor",
    "android topic:network-monitor",
    "android topic:meal-planning",
    "android topic:habit-builder",
    "android topic:goal-tracker",
    "android topic:time-tracker-app",
    "android topic:pomodoro-timer",
    "android topic:sleep-tracker-app",
    "android topic:mood-journal",
    "android topic:gratitude-journal",
    "android topic:pregnancy-tracker",
    "android topic:garden-planner",
    "android topic:home-inventory",
    "android topic:zip-extractor",
    "android topic:pdf-tools",
    "android topic:audio-converter",
    "android topic:currency-converter",
    "android topic:qr-generator-app",
    "android topic:bluetooth-scanner-app",
    "android topic:usb-tools",
    "android topic:ram-monitor",
    "android topic:disk-analyzer",
    "android topic:app-backup",
    "android topic:apk-manager",
    "android topic:package-manager-app",
    "topic:sfml android",
    "topic:pixijs android",
    "topic:three-js android",
    "topic:babylon android",
    "topic:unreal android",
    "topic:cocos android",
    "topic:rpg-maker android",
    "topic:stencyl android",
    "topic:scratch android",
    "topic:blockly android",
    "android topic:dominoes-game",
    "android topic:mahjong-game",
    "android topic:sudoku-game",
    "android topic:crossword-game",
    "android topic:bingo-game",
    "android topic:ludo-game",
    "android topic:tetris-game",
    "android topic:pong-game",
    "android topic:platformer-game",
    "android topic:puzzle-game-app",
    "android topic:golf-game",
    "android topic:fighting-game",
    "android topic:educational-game",
    "android topic:podcast-player-app",
    "android topic:photo-gallery-app",
    "android topic:paint-app",
    "android topic:metronome-app",
    "android topic:tuner-app",
    "android topic:guitar-app",
    "android topic:equalizer-app",
    "android topic:subtitle-app",
    "android topic:anime-app",
    "android topic:sketch-app",
    "android topic:ad-blocker-app",
    "android topic:tor-client",
    "android topic:dns-changer",
    "android topic:shadowsocks-client",
    "android topic:openvpn-client",
    "android topic:ipfs-app",
    "android topic:xmpp-client",
    "android topic:email-client-app",
    "android topic:download-manager-app",
    "android topic:cryptocurrency-wallet",
    "android topic:expense-tracker-app",
    "android topic:reminder-app",
    "android topic:note-taking-app",
    "android topic:journal-app",
    "android topic:running-tracker",
    "android topic:cycling-tracker",
    "android topic:task-manager-app",
    "android topic:navigation-app",
    "android topic:flashcard-app",
    "android topic:dictionary-app",
    "android topic:translator-app",
    "android topic:converter-app",
    "android topic:flashlight-app",
    "android topic:compass-app",
    "android topic:clock-app",
    "android topic:stopwatch-app",
    "android topic:timer-app",
    "android topic:file-explorer-app",
    "android topic:pdf-reader-app",
    "android topic:ocr-app",
    "android topic:launcher-app",
    "android topic:system-monitor-app",
    "android topic:battery-monitor-app",
    "topic:sdl2 android",
    "topic:opengl android",
    "topic:vulkan android",
    "topic:haxe android",
    "topic:openfl android",
    "topic:starling android",
    "topic:androidx android",
    "topic:mvvm android",
    "topic:clean-architecture android",
    "topic:room-database android",
    "android topic:backgammon-game",
    "android topic:reversi-game",
    "android topic:gomoku-game",
    "android topic:xiangqi-game",
    "android topic:pinochle-game",
    "android topic:whist-game",
    "android topic:rummy-game",
    "android topic:yahtzee-game",
    "android topic:mines-game",
    "android topic:snake-arcade-game",
    "android topic:brick-breaker-game",
    "android topic:td-game-android",
    "android topic:roguelite-game",
    "android topic:video-player-android",
    "android topic:comic-reader-app",
    "android topic:manga-reader-app",
    "android topic:news-reader-app",
    "android topic:rss-reader-app",
    "android topic:live-wallpaper-app",
    "android topic:icon-pack-app",
    "android topic:font-manager-app",
    "android topic:ringtone-maker-app",
    "android topic:screen-recorder-android",
    "android topic:vpn-client-app",
    "android topic:proxy-client-app",
    "android topic:firewall-android",
    "android topic:password-vault-app",
    "android topic:authenticator-android",
    "android topic:secure-messenger-app",
    "android topic:private-browser-app",
    "android topic:tracker-blocker-android",
    "android topic:cookie-manager-app",
    "android topic:bookmark-manager-app",
    "android topic:weather-app-android",
    "android topic:calendar-app-android",
    "android topic:alarm-clock-app",
    "android topic:shopping-list-android",
    "android topic:recipe-app-android",
    "android topic:fitness-tracker-app",
    "android topic:water-reminder-android",
    "android topic:medication-reminder-app",
    "android topic:baby-tracker-app",
    "android topic:pet-care-app",
    "android topic:plant-care-app",
    "android topic:calculator-app-android",
    "android topic:qr-scanner-android",
    "android topic:barcode-scanner-android",
    "android topic:wifi-analyzer-app",
    "android topic:bluetooth-manager-app",
    "android topic:storage-analyzer-app",
    "android topic:app-locker-app",
    "android topic:clipboard-manager-app",
    "android topic:text-editor-app-android",
    "android topic:markdown-editor-app",
    "android topic:terminal-emulator-app",
    "android topic:root-manager-app",
    "topic:kotlin-multiplatform-mobile android",
    "topic:jetpack-compose-ui android",
    "topic:material-design android",
    "topic:kotlin-coroutines android",
    "topic:retrofit android",
    "topic:glide android",
    "topic:exoplayer android",
    "topic:workmanager android",
    "topic:datastore android",
    "topic:navigation-component android",
    "android topic:wordle-game",
    "android topic:anagram-game",
    "android topic:trivia-quiz-game",
    "android topic:quiz-game",
    "android topic:memory-match-game",
    "android topic:rhythm-music-game",
    "android topic:idle-tycoon-game",
    "android topic:tap-clicker-game",
    "android topic:visual-novel-android",
    "android topic:horror-game-android",
    "android topic:survival-game-android",
    "android topic:sandbox-game",
    "android topic:strategy-game-android",
    "android topic:karaoke-app",
    "android topic:gif-maker-app",
    "android topic:photo-collage-app",
    "android topic:drawing-app-android",
    "android topic:sheet-music-app",
    "android topic:drum-machine-app",
    "android topic:synthesizer-app",
    "android topic:audio-recorder-app",
    "android topic:screen-mirror-app",
    "android topic:cast-app-android",
    "android topic:wireguard-client-app",
    "android topic:ssh-client-app",
    "android topic:ftp-client-app",
    "android topic:irc-client-app",
    "android topic:matrix-client-app",
    "android topic:mastodon-client-app",
    "android topic:lemmy-client-app",
    "android topic:nostr-client-app",
    "android topic:bittorrent-client-app",
    "android topic:ip-scanner-app",
    "android topic:pantry-app",
    "android topic:fridge-inventory-app",
    "android topic:chore-chart-app",
    "android topic:allowance-tracker-app",
    "android topic:gift-list-app",
    "android topic:packing-checklist-app",
    "android topic:travel-planner-app",
    "android topic:trip-planner-app",
    "android topic:public-transit-app",
    "android topic:bus-timetable-app",
    "android topic:train-timetable-app",
    "android topic:speed-test-app",
    "android topic:ping-tool-app",
    "android topic:port-scanner-app",
    "android topic:mac-address-app",
    "android topic:sensor-toolbox-app",
    "android topic:ruler-app-android",
    "android topic:protractor-app",
    "android topic:decibel-meter-app",
    "android topic:lux-meter-app",
    "android topic:altitude-meter-app",
    "android topic:gps-toolbox-app",
    "android topic:coordinates-app",
    "topic:android-jetpack android",
    "topic:hilt-android android",
    "topic:koin-android android",
    "topic:rxjava-android android",
    "topic:okhttp android",
    "topic:coil-android android",
    "topic:picasso-android android",
    "topic:livedata-android android",
    "topic:viewmodel-android android",
    "topic:recyclerview-android android",
    "android topic:chess-game",
    "android topic:solitaire-game",
    "android topic:card-game-app",
    "android topic:word-game-app",
    "android topic:math-game-app",
    "android topic:memory-game-app",
    "android topic:2048-game",
    "android topic:tic-tac-toe-game",
    "android topic:connect-four-game",
    "android topic:battleship-game",
    "android topic:hangman-game",
    "android topic:jigsaw-puzzle-game",
    "android topic:match-three-game",
    "android topic:gallery-app-android",
    "android topic:camera-app-android",
    "android topic:voice-recorder-app",
    "android topic:guitar-tuner-app",
    "android topic:novel-reader-app",
    "android topic:dictionary-app-android",
    "android topic:photo-manager-app",
    "android topic:radio-app-android",
    "android topic:book-reader-app",
    "android topic:soundboard-app",
    "android topic:web-browser-app",
    "android topic:tor-client-app",
    "android topic:dns-changer-app",
    "android topic:hosts-editor-app",
    "android topic:permission-manager-app",
    "android topic:privacy-app-android",
    "android topic:encryption-app",
    "android topic:secure-notes-app",
    "android topic:xmpp-client-app",
    "android topic:rss-client-app",
    "android topic:todo-list-app",
    "android topic:budget-app-android",
    "android topic:step-counter-app",
    "android topic:pomodoro-app",
    "android topic:flashlight-app-android",
    "android topic:compass-app-android",
    "android topic:timer-app-android",
    "android topic:world-clock-app",
    "android topic:unit-converter-app",
    "android topic:currency-converter-app",
    "android topic:grocery-list-app",
    "android topic:app-manager-app",
    "android topic:backup-app-android",
    "android topic:launcher-app-android",
    "android topic:keyboard-app-android",
    "android topic:input-method-app",
    "android topic:device-info-app",
    "android topic:cpu-monitor-app",
    "android topic:network-monitor-app",
    "android topic:data-usage-app",
    "android topic:automation-app-android",
    "android topic:volume-control-app",
    "android topic:brightness-app",
    "topic:android-app android",
    "topic:android-client android",
    "topic:android-library android",
    "topic:android-widget android",
    "topic:android-service android",
    "topic:android-utility android",
    "topic:android-tool android",
    "topic:android-game android",
    "topic:android-privacy android",
    "topic:android-security android",
    "android topic:minesweeper-android",
    "android topic:sudoku-android",
    "android topic:snake-android",
    "android topic:tetris-android",
    "android topic:chess-android",
    "android topic:checkers-android",
    "android topic:backgammon-android",
    "android topic:mahjong-android",
    "android topic:domino-android",
    "android topic:bingo-android",
    "android topic:wordle-android",
    "android topic:crossword-android",
    "android topic:tower-defense-android",
    "android topic:podcast-player-android",
    "android topic:audio-player-android",
    "android topic:video-editor-android",
    "android topic:photo-gallery-android",
    "android topic:image-viewer-android",
    "android topic:ebook-app-android",
    "android topic:news-reader-android",
    "android topic:rss-reader-android",
    "android topic:metronome-android",
    "android topic:iptv-android",
    "android topic:password-manager-android",
    "android topic:vpn-android",
    "android topic:browser-android",
    "android topic:privacy-android",
    "android topic:encryption-android",
    "android topic:secure-chat-android",
    "android topic:matrix-client-android",
    "android topic:tor-android",
    "android topic:proxy-android",
    "android topic:dns-android",
    "android topic:habit-android",
    "android topic:expense-android",
    "android topic:fitness-android",
    "android topic:sleep-android",
    "android topic:weather-android",
    "android topic:calendar-android",
    "android topic:notes-android",
    "android topic:todo-android",
    "android topic:alarm-android",
    "android topic:calculator-android",
    "android topic:terminal-android",
    "android topic:ftp-android",
    "android topic:ssh-android",
    "android topic:qr-android",
    "android topic:barcode-android",
    "android topic:clipboard-android",
    "android topic:download-android",
    "android topic:archive-android",
    "android topic:backup-android",
    "android topic:launcher-android",
    "android topic:keyboard-android",
    "android topic:widget-android",
    "android topic:automation-android",
    "topic:android-kotlin android",
    "topic:android-compose android",
    "topic:android-material android",
    "topic:android-mvvm android",
    "topic:android-room android",
    "topic:android-retrofit android",
    "topic:android-coroutines android",
    "topic:android-flow android",
    "topic:android-hilt android",
    "topic:android-workmanager android",
    "android topic:platformer-android",
    "android topic:roguelike-android",
    "android topic:racing-android",
    "android topic:shooter-android",
    "android topic:adventure-android",
    "android topic:strategy-android",
    "android topic:simulation-android",
    "android topic:card-game-android",
    "android topic:board-game-android",
    "android topic:puzzle-android",
    "android topic:arcade-android",
    "android topic:rpg-android",
    "android topic:music-player-android",
    "android topic:camera-android",
    "android topic:gallery-android",
    "android topic:reader-android",
    "android topic:comic-android",
    "android topic:manga-android",
    "android topic:streaming-android",
    "android topic:recorder-android",
    "android topic:editor-android",
    "android topic:chat-android",
    "android topic:messenger-android",
    "android topic:email-android",
    "android topic:mail-android",
    "android topic:antivirus-android",
    "android topic:otp-android",
    "android topic:totp-android",
    "android topic:finance-android",
    "android topic:budget-android",
    "android topic:shopping-android",
    "android topic:recipe-android",
    "android topic:cooking-android",
    "android topic:travel-android",
    "android topic:map-android",
    "android topic:navigation-android",
    "android topic:health-android",
    "android topic:medical-android",
    "android topic:diary-android",
    "android topic:journal-android",
    "android topic:flashcard-android",
    "android topic:language-android",
    "android topic:file-manager-android",
    "android topic:notes-app-android",
    "android topic:clock-android",
    "android topic:converter-android",
    "android topic:scanner-android",
    "android topic:pdf-android",
    "android topic:document-android",
    "android topic:office-android",
    "android topic:emulator-android",
    "android topic:gamepad-android",
    "android topic:wallpaper-android",
    "android topic:icon-pack-android",
    "android topic:font-android",
    "android topic:markdown-android",
    "topic:android-navigation android",
    "topic:android-datastore android",
    "topic:android-paging android",
    "topic:android-camerax android",
    "topic:android-media3 android",
    "topic:android-exoplayer android",
    "topic:android-glide android",
    "topic:android-moshi android",
    "topic:android-gson android",
    "topic:android-dagger android",
    "android topic:roguelite-android",
    "android topic:clicker-android",
    "android topic:pinball-android",
    "android topic:breakout-android",
    "android topic:pong-android",
    "android topic:space-invaders-android",
    "android topic:real-time-strategy-android",
    "android topic:turn-based-android",
    "android topic:hunting-game-android",
    "android topic:tennis-game-android",
    "android topic:soccer-game-android",
    "android topic:boxing-game-android",
    "android topic:drawing-android",
    "android topic:painting-android",
    "android topic:epub-reader-android",
    "android topic:manhwa-android",
    "android topic:fanfiction-android",
    "android topic:poetry-android",
    "android topic:quotes-android",
    "android topic:bible-android",
    "android topic:quran-android",
    "android topic:passwords-android",
    "android topic:onion-service-android",
    "android topic:gpg-android",
    "android topic:openpgp-android",
    "android topic:veracrypt-android",
    "android topic:cryptomator-android",
    "android topic:bitwarden-android",
    "android topic:astrology-android",
    "android topic:tarot-android",
    "android topic:horoscope-android",
    "android topic:pregnancy-android",
    "android topic:garden-android",
    "android topic:planner-android",
    "android topic:wedding-planner-android",
    "android topic:checklist-android",
    "android topic:inventory-android",
    "android topic:invoice-android",
    "android topic:prayer-times-android",
    "android topic:ramadan-android",
    "android topic:intermittent-fasting-android",
    "android topic:heart-rate-android",
    "android topic:whiteboard-android",
    "android topic:mind-map-android",
    "android topic:flowchart-android",
    "android topic:diagram-android",
    "android topic:sticky-notes-android",
    "android topic:memo-android",
    "android topic:note-app-android",
    "android topic:journaling-app-android",
    "android topic:signature-android",
    "android topic:business-card-android",
    "android topic:receipt-scanner-android",
    "android topic:expense-splitter-android",
    "android topic:bill-splitter-android",
    "android topic:asset-tracker-android",
    "topic:android-koin android",
    "topic:android-coil android",
    "topic:android-lottie android",
    "topic:android-biometric android",
    "topic:android-bluetooth android",
    "topic:android-nfc android",
    "topic:android-splashscreen android",
    "topic:android-recyclerview android",
    "topic:android-viewpager2 android",
    "topic:android-constraintlayout android",
    "android topic:metroidvania-android",
    "android topic:bullet-hell-android",
    "android topic:tower-climb-android",
    "android topic:dungeon-crawler-android",
    "android topic:card-battler-android",
    "android topic:deck-builder-android",
    "android topic:tactical-rpg-android",
    "android topic:jrpg-android",
    "android topic:nonogram-android",
    "android topic:city-builder-android",
    "android topic:solitaire-android",
    "android topic:match-three-android",
    "android topic:comic-reader-android",
    "android topic:webtoon-android",
    "android topic:audiobook-player-android",
    "android topic:podcatcher-android",
    "android topic:manga-downloader-android",
    "android topic:dlna-android",
    "android topic:upnp-android",
    "android topic:subsonic-android",
    "android topic:jellyfin-android",
    "android topic:wireguard-android",
    "android topic:openvpn-android",
    "android topic:shadowsocks-android",
    "android topic:dns-changer-android",
    "android topic:wifi-analyzer-android",
    "android topic:adblock-android",
    "android topic:app-lock-android",
    "android topic:meditation-android",
    "android topic:breathing-android",
    "android topic:sleep-tracker-android",
    "android topic:step-counter-android",
    "android topic:workout-android",
    "android topic:running-android",
    "android topic:cycling-android",
    "android topic:yoga-app-android",
    "android topic:meal-planner-android",
    "android topic:calorie-counter-android",
    "android topic:habit-tracker-android",
    "android topic:mood-tracker-android",
    "android topic:period-tracker-android",
    "android topic:rain-radar-android",
    "android topic:text-editor-android",
    "android topic:screenshot-android",
    "android topic:todo-list-android",
    "android topic:pomodoro-android",
    "android topic:battery-monitor-android",
    "android topic:pdf-editor-android",
    "android topic:storage-analyzer-android",
    "android topic:apk-installer-android",
    "android topic:flashlight-android",
    "android topic:compass-android",
    "android topic:level-tool-android",
    "android topic:unit-converter-android",
    "android topic:file-sync-android",
    "android topic:speed-test-android",
    "topic:android-unity android",
    "topic:android-godot android",
    "topic:android-libgdx android",
    "topic:android-arcore android",
    "topic:android-mlkit android",
    "topic:android-whisper android",
    "topic:android-llm android",
    "topic:android-ffmpeg android",
    "topic:android-glance android",
    "topic:android-appwidget android",
    "android topic:racing-game-android",
    "android topic:fighting-game-android",
    "android topic:adventure-game-android",
    "android topic:point-and-click-android",
    "android topic:text-adventure-android",
    "android topic:twin-stick-shooter-android",
    "android topic:action-rpg-android",
    "android topic:turn-based-strategy-android",
    "android topic:city-simulation-android",
    "android topic:farm-simulation-android",
    "android topic:kakuro-android",
    "android topic:word-search-android",
    "android topic:music-composer-android",
    "android topic:audio-editor-android",
    "android topic:voice-recorder-android",
    "android topic:soundboard-android",
    "android topic:subtitle-editor-android",
    "android topic:gif-maker-android",
    "android topic:photo-collage-android",
    "android topic:ebook-library-android",
    "android topic:internet-radio-android",
    "android topic:mastodon-client-android",
    "android topic:fediverse-client-android",
    "android topic:xmpp-client-android",
    "android topic:irc-client-android",
    "android topic:otp-authenticator-android",
    "android topic:v2ray-client-android",
    "android topic:ad-blocker-android",
    "android topic:journal-app-android",
    "android topic:diary-app-android",
    "android topic:focus-timer-android",
    "android topic:running-tracker-android",
    "android topic:cycling-tracker-android",
    "android topic:gps-tracker-android",
    "android topic:meditation-app-android",
    "android topic:recipe-manager-android",
    "android topic:grocery-list-android",
    "android topic:pill-reminder-android",
    "android topic:medication-reminder-android",
    "android topic:astronomy-app-android",
    "android topic:offline-maps-android",
    "android topic:flashcard-app-android",
    "android topic:root-explorer-android",
    "android topic:archive-manager-android",
    "android topic:document-scanner-android",
    "android topic:ocr-app-android",
    "android topic:markdown-editor-android",
    "android topic:task-manager-android",
    "android topic:unit-converter-app-android",
    "android topic:currency-converter-android",
    "android topic:ssh-client-android",
    "android topic:git-client-android",
    "android topic:clipboard-manager-android",
    "android topic:gesture-app-android",
    "android topic:apk-extractor-android",
    "android topic:storage-analyzer-app-android",
    "topic:android-flutter android",
    "topic:android-react-native android",
    "topic:android-cordova android",
    "topic:android-capacitor android",
    "topic:android-tauri android",
    "topic:android-qt android",
    "topic:android-sdl android",
    "topic:android-opengl android",
    "topic:android-vulkan android",
    "topic:android-metal android",
    "android topic:space-shooter-android",
    "android topic:shmup-android",
    "android topic:beat-em-up-android",
    "android topic:hack-and-slash-android",
    "android topic:stealth-game-android",
    "android topic:survival-horror-android",
    "android topic:otome-game-android",
    "android topic:dating-sim-android",
    "android topic:idle-clicker-android",
    "android topic:incremental-game-android",
    "android topic:physics-game-android",
    "android topic:maze-game-android",
    "android topic:music-streaming-android",
    "android topic:video-streaming-android",
    "android topic:live-tv-android",
    "android topic:radio-player-android",
    "android topic:karaoke-android",
    "android topic:guitar-tuner-android",
    "android topic:piano-app-android",
    "android topic:sheet-music-android",
    "android topic:novel-reader-android",
    "android topic:network-firewall-android",
    "android topic:vpn-app-android",
    "android topic:proxy-client-android",
    "android topic:dns-filter-android",
    "android topic:privacy-browser-android",
    "android topic:secure-messenger-android",
    "android topic:private-browser-android",
    "android topic:astronomy-android",
    "android topic:star-map-android",
    "android topic:bird-identification-android",
    "android topic:plant-identification-android",
    "android topic:first-aid-android",
    "android topic:emergency-alert-android",
    "android topic:earthquake-alert-android",
    "android topic:air-quality-android",
    "android topic:pollen-forecast-android",
    "android topic:tide-chart-android",
    "android topic:moon-phase-android",
    "android topic:sunrise-sunset-android",
    "android topic:public-transit-android",
    "android topic:train-timetable-android",
    "android topic:hex-editor-android",
    "android topic:log-viewer-android",
    "android topic:process-monitor-android",
    "android topic:cpu-monitor-android",
    "android topic:gpu-monitor-android",
    "android topic:sensor-test-android",
    "android topic:nfc-tools-android",
    "android topic:bluetooth-scanner-android",
    "android topic:usb-tools-android",
    "android topic:adb-tools-android",
    "android topic:logcat-android",
    "android topic:dpi-calculator-android",
    "android topic:screen-test-android",
    "android topic:touch-test-android",
    "topic:android-mediaplayer android",
    "topic:android-sensors android",
    "topic:android-java android",
    "topic:android-flutter-app android",
    "topic:android-material-you android",
    "topic:android-location android",
    "topic:android-webview android",
    "topic:android-okhttp android",
    "topic:android-pdf android",
    "topic:android-tile android",
    "android topic:rhythm-game-android",
    "android topic:music-game-android",
    "android topic:breakout-game-android",
    "android topic:air-hockey-android",
    "android topic:pool-game-android",
    "android topic:darts-game-android",
    "android topic:bowling-game-android",
    "android topic:golf-game-android",
    "android topic:badminton-game-android",
    "android topic:volleyball-game-android",
    "android topic:skateboard-game-android",
    "android topic:motocross-game-android",
    "android topic:drum-machine-android",
    "android topic:synthesizer-android",
    "android topic:tuner-app-android",
    "android topic:chord-finder-android",
    "android topic:lyrics-app-android",
    "android topic:concert-finder-android",
    "android topic:movie-database-android",
    "android topic:tv-guide-android",
    "android topic:anime-tracker-android",
    "android topic:delta-chat-android",
    "android topic:nostr-client-android",
    "android topic:bluesky-client-android",
    "android topic:lemmy-client-android",
    "android topic:peertube-client-android",
    "android topic:email-client-android",
    "android topic:calendar-sync-android",
    "android topic:dream-journal-android",
    "android topic:hydration-tracker-android",
    "android topic:pedometer-android",
    "android topic:nutrition-tracker-android",
    "android topic:weight-tracker-android",
    "android topic:blood-pressure-android",
    "android topic:cycle-tracker-android",
    "android topic:baby-tracker-android",
    "android topic:pet-care-android",
    "android topic:plant-care-android",
    "android topic:home-inventory-android",
    "android topic:budget-planner-android",
    "android topic:shared-expenses-android",
    "android topic:habit-builder-android",
    "android topic:font-manager-android",
    "android topic:theme-engine-android",
    "android topic:wallpaper-app-android",
    "android topic:widget-app-android",
    "android topic:task-automation-android",
    "android topic:macro-app-android",
    "android topic:screen-capture-android",
    "android topic:voice-changer-android",
    "android topic:pdf-scanner-android",
    "android topic:qr-generator-android",
    "android topic:barcode-generator-android",
    "android topic:wifi-scanner-android",
    "android topic:network-scanner-android",
    "android topic:port-scanner-android",
    "topic:android-camera android",
    "topic:android-ble android",
    "topic:android-nfc-tools android",
    "topic:android-usb android",
    "topic:android-wifi android",
    "topic:android-gps android",
    "topic:android-compass android",
    "topic:android-flashlight android",
    "topic:android-calculator android",
    "topic:android-clock android",
    "android topic:sudoku-killer-android",
    "android topic:minesweeper-variant-android",
    "android topic:solitaire-spider-android",
    "android topic:freecell-android",
    "android topic:hearts-spades-android",
    "android topic:cribbage-android",
    "android topic:yahtzee-android",
    "android topic:farkle-android",
    "android topic:mancala-android",
    "android topic:reversi-othello-android",
    "android topic:gomoku-android",
    "android topic:renju-android",
    "android topic:manga-reader-android",
    "android topic:pdf-reader-android",
    "android topic:djvu-reader-android",
    "android topic:fb2-reader-android",
    "android topic:chm-reader-android",
    "android topic:mobi-reader-android",
    "android topic:audiobook-library-android",
    "android topic:podcast-library-android",
    "android topic:radio-recorder-android",
    "android topic:shadowsocks-client-android",
    "android topic:wireguard-client-android",
    "android topic:openvpn-client-android",
    "android topic:tor-client-android",
    "android topic:i2p-client-android",
    "android topic:ipfs-client-android",
    "android topic:nostr-relay-android",
    "android topic:macro-tracker-android",
    "android topic:fasting-tracker-android",
    "android topic:glucose-tracker-android",
    "android topic:insulin-tracker-android",
    "android topic:migraine-diary-android",
    "android topic:pain-diary-android",
    "android topic:symptom-tracker-android",
    "android topic:vaccine-record-android",
    "android topic:health-record-android",
    "android topic:pill-organizer-android",
    "android topic:vitamin-tracker-android",
    "android topic:supplement-tracker-android",
    "android topic:allergy-tracker-android",
    "android topic:asthma-tracker-android",
    "android topic:hex-viewer-android",
    "android topic:binary-viewer-android",
    "android topic:sqlite-viewer-android",
    "android topic:json-viewer-android",
    "android topic:xml-viewer-android",
    "android topic:yaml-editor-android",
    "android topic:toml-editor-android",
    "android topic:ini-editor-android",
    "android topic:csv-editor-android",
    "android topic:crash-logger-android",
    "android topic:bug-reporter-android",
    "android topic:screen-mirror-android",
    "android topic:cast-receiver-android",
    "android topic:dlna-client-android",
    "topic:android-notification android",
    "topic:android-accessibility android",
    "topic:android-autofill android",
    "topic:android-keystore android",
    "topic:android-xamarin android",
    "topic:android-media android",
    "topic:android-webrtc android",
    "topic:android-tensorflow android",
    "topic:android-onnx android",
    "topic:android-printing android",
    "android topic:xiangqi-android",
    "android topic:chinese-chess-android",
    "android topic:go-game-android",
    "android topic:weiqi-android",
    "android topic:baduk-android",
    "android topic:reversi-android",
    "android topic:draughts-android",
    "android topic:nine-mens-morris-android",
    "android topic:connect-four-android",
    "android topic:battleship-android",
    "android topic:hangman-android",
    "android topic:wordle-clone-android",
    "android topic:metronome-app-android",
    "android topic:drum-pad-android",
    "android topic:beat-maker-android",
    "android topic:music-theory-android",
    "android topic:ear-training-android",
    "android topic:sight-reading-android",
    "android topic:tab-reader-android",
    "android topic:chord-chart-android",
    "android topic:ukulele-app-android",
    "android topic:vpn-client-android",
    "android topic:firewall-app-android",
    "android topic:vault-app-android",
    "android topic:secure-folder-android",
    "android topic:hidden-apps-android",
    "android topic:anti-theft-android",
    "android topic:find-my-device-android",
    "android topic:stargazing-android",
    "android topic:telescope-app-android",
    "android topic:sun-tracker-android",
    "android topic:weather-radar-android",
    "android topic:rain-alert-android",
    "android topic:storm-tracker-android",
    "android topic:wildfire-tracker-android",
    "android topic:uv-index-android",
    "android topic:altimeter-android",
    "android topic:barometer-app-android",
    "android topic:hygrometer-android",
    "android topic:anemometer-android",
    "android topic:rain-gauge-android",
    "android topic:snow-report-android",
    "android topic:morse-code-android",
    "android topic:braille-translator-android",
    "android topic:sign-language-android",
    "android topic:semaphore-code-android",
    "android topic:flag-signals-android",
    "android topic:nautical-flags-android",
    "android topic:aviation-alphabet-android",
    "android topic:phonetic-alphabet-android",
    "android topic:binary-converter-android",
    "android topic:hex-converter-android",
    "android topic:octal-converter-android",
    "android topic:roman-numerals-android",
    "android topic:number-base-android",
    "android topic:ascii-table-android",
    "topic:android-vibration android",
    "topic:android-battery android",
    "topic:android-storage android",
    "topic:android-memory android",
    "topic:android-cpu android",
    "topic:android-gpu android",
    "topic:android-display android",
    "topic:android-touch android",
    "topic:android-stylus android",
    "topic:android-keyboard android",
    "android topic:sudoku-solver-android",
    "android topic:kakuro-puzzle-android",
    "android topic:kenken-android",
    "android topic:nonogram-puzzle-android",
    "android topic:minesweeper-game-android",
    "android topic:solitaire-game-android",
    "android topic:freecell-game-android",
    "android topic:spider-solitaire-android",
    "android topic:mahjong-game-android",
    "android topic:dominoes-android",
    "android topic:backgammon-game-android",
    "android topic:checkers-game-android",
    "android topic:guitar-tuner-app-android",
    "android topic:piano-keyboard-android",
    "android topic:violin-app-android",
    "android topic:flute-app-android",
    "android topic:harmonica-android",
    "android topic:accordion-app-android",
    "android topic:banjo-app-android",
    "android topic:cello-app-android",
    "android topic:trumpet-app-android",
    "android topic:password-vault-android",
    "android topic:authenticator-app-android",
    "android topic:totp-authenticator-android",
    "android topic:hardware-key-android",
    "android topic:secure-notes-android",
    "android topic:encrypted-chat-android",
    "android topic:private-dns-android",
    "android topic:dns-over-https-android",
    "android topic:bird-guide-android",
    "android topic:plant-guide-android",
    "android topic:mushroom-guide-android",
    "android topic:tree-guide-android",
    "android topic:rock-identification-android",
    "android topic:gemstone-guide-android",
    "android topic:fossil-guide-android",
    "android topic:constellation-android",
    "android topic:moon-calendar-android",
    "android topic:tide-table-android",
    "android topic:fishing-forecast-android",
    "android topic:hunting-guide-android",
    "android topic:camping-guide-android",
    "android topic:hiking-trail-android",
    "android topic:measure-converter-android",
    "android topic:currency-converter-app-android",
    "android topic:tip-calculator-android",
    "android topic:loan-calculator-android",
    "android topic:bmi-calculator-android",
    "android topic:scientific-calculator-android",
    "android topic:graphing-calculator-android",
    "android topic:fraction-calculator-android",
    "android topic:percentage-calculator-android",
    "android topic:date-calculator-android",
    "android topic:age-calculator-android",
    "android topic:password-generator-android",
    "android topic:qr-code-scanner-android",
    "android topic:barcode-reader-android",
    "topic:android-sensor android",
    "topic:android-nfc-tag android",
    "topic:android-bluetooth-le android",
    "topic:android-wifi-direct android",
    "topic:android-usb-host android",
    "topic:android-camera2 android",
    "topic:android-audio-recorder android",
    "topic:android-video-player android",
    "topic:android-graphics android",
    "android topic:reversi-game-android",
    "android topic:gomoku-game-android",
    "android topic:ludo-game-android",
    "android topic:tetris-clone-android",
    "android topic:snake-game-android",
    "android topic:2048-game-android",
    "android topic:memory-game-android",
    "android topic:jigsaw-game-android",
    "android topic:crossword-game-android",
    "android topic:yahtzee-game-android",
    "android topic:boggle-game-android",
    "android topic:hangman-game-android",
    "android topic:bass-guitar-android",
    "android topic:saxophone-android",
    "android topic:clarinet-android",
    "android topic:oboe-android",
    "android topic:harp-android",
    "android topic:dulcimer-android",
    "android topic:ocarina-android",
    "android topic:kalimba-android",
    "android topic:mandolin-android",
    "android topic:onion-router-android",
    "android topic:vpn-tunnel-android",
    "android topic:cookie-manager-android",
    "android topic:metadata-remover-android",
    "android topic:file-shredder-android",
    "android topic:disk-encryption-android",
    "android topic:secure-delete-android",
    "android topic:anti-tracking-android",
    "android topic:rain-alarm-android",
    "android topic:planet-tracker-android",
    "android topic:volcano-monitor-android",
    "android topic:flood-warning-android",
    "android topic:heat-index-android",
    "android topic:wind-forecast-android",
    "android topic:pollen-count-android",
    "android topic:mold-forecast-android",
    "android topic:drought-monitor-android",
    "android topic:river-level-android",
    "android topic:snow-depth-android",
    "android topic:ski-conditions-android",
    "android topic:surf-forecast-android",
    "android topic:sailing-weather-android",
    "android topic:color-picker-android",
    "android topic:magnifier-android",
    "android topic:stopwatch-android",
    "android topic:interval-timer-android",
    "android topic:pomodoro-timer-android",
    "android topic:battery-monitor-app-android",
    "android topic:cpu-monitor-app-android",
    "android topic:ram-monitor-android",
    "android topic:network-monitor-android",
    "android topic:data-usage-android",
    "android topic:app-manager-android",
    "android topic:package-manager-android",
    "android topic:permission-manager-android",
    "android topic:autostart-manager-android",
    "topic:android-wear android",
    "topic:android-tv android",
    "topic:android-auto android",
    "topic:android-backup android",
    "topic:android-performance android",
    "topic:android-audio android",
    "topic:android-video android",
    "topic:android-maps android",
    "topic:android-payments android",
    "android topic:backgammon-game-app-android",
    "android topic:dominoes-game-android",
    "android topic:mahjong-game-app-android",
    "android topic:solitaire-game-app-android",
    "android topic:minesweeper-game-app-android",
    "android topic:sudoku-game-android",
    "android topic:nonogram-game-android",
    "android topic:kakuro-game-android",
    "android topic:word-search-game-android",
    "android topic:trivia-game-android",
    "android topic:quiz-game-android",
    "android topic:chess-puzzle-android",
    "android topic:banjo-android",
    "android topic:ukulele-tuner-android",
    "android topic:harmonica-app-android",
    "android topic:accordion-android",
    "android topic:bagpipes-android",
    "android topic:didgeridoo-android",
    "android topic:theremin-android",
    "android topic:synthesizer-app-android",
    "android topic:drum-machine-app-android",
    "android topic:password-generator-app-android",
    "android topic:totp-authenticator-app-android",
    "android topic:secure-notes-app-android",
    "android topic:encrypted-messenger-android",
    "android topic:anonymous-browser-android",
    "android topic:tracker-blocker-app-android",
    "android topic:ad-blocker-app-android",
    "android topic:dns-filter-app-android",
    "android topic:air-quality-app-android",
    "android topic:uv-index-app-android",
    "android topic:earthquake-alert-app-android",
    "android topic:tsunami-warning-android",
    "android topic:hurricane-tracker-android",
    "android topic:tornado-alert-android",
    "android topic:wildfire-monitor-android",
    "android topic:lightning-tracker-android",
    "android topic:aurora-forecast-android",
    "android topic:tide-forecast-android",
    "android topic:moon-phase-app-android",
    "android topic:sunrise-sunset-app-android",
    "android topic:stargazing-app-android",
    "android topic:constellation-map-android",
    "android topic:qr-code-generator-android",
    "android topic:unit-converter-clone-android",
    "android topic:currency-converter-clone-android",
    "android topic:flashlight-app-app-android",
    "android topic:compass-app-app-android",
    "android topic:level-tool-app-android",
    "android topic:ruler-app-app-android",
    "android topic:protractor-android",
    "android topic:decibel-meter-android",
    "android topic:lux-meter-android",
    "android topic:barcode-generator-app-android",
    "android topic:nfc-reader-android",
    "android topic:bluetooth-scanner-app-android",
    "android topic:wifi-analyzer-app-android",
    "topic:android-widgets android",
    "topic:android-launcher android",
    "topic:android-keyboard-app android",
    "topic:android-gallery android",
    "topic:android-camera-app android",
    "topic:android-file-manager android",
    "topic:android-terminal android",
    "topic:android-emulator android",
    "topic:android-root android",
    "android topic:parcheesi-game-android",
    "android topic:sorry-game-android",
    "android topic:trouble-game-android",
    "android topic:chinese-checkers-android",
    "android topic:halma-game-android",
    "android topic:fox-and-geese-android",
    "android topic:gomoku-renju-android",
    "android topic:connect-six-android",
    "android topic:hex-game-android",
    "android topic:twixt-game-android",
    "android topic:zertz-game-android",
    "android topic:dvonn-game-android",
    "android topic:violin-tuner-android",
    "android topic:cello-tuner-android",
    "android topic:flute-fingering-android",
    "android topic:clarinet-fingering-android",
    "android topic:trumpet-fingering-android",
    "android topic:trombone-positions-android",
    "android topic:step-sequencer-android",
    "android topic:loop-station-android",
    "android topic:vocal-remover-android",
    "android topic:ssb-client-android",
    "android topic:briar-client-android",
    "android topic:session-messenger-android",
    "android topic:simplex-chat-android",
    "android topic:signal-client-android",
    "android topic:wire-messenger-android",
    "android topic:threema-client-android",
    "android topic:element-client-android",
    "android topic:track-identification-android",
    "android topic:scat-identification-android",
    "android topic:nest-identification-android",
    "android topic:egg-identification-android",
    "android topic:butterfly-identification-android",
    "android topic:moth-identification-android",
    "android topic:bee-identification-android",
    "android topic:ant-identification-android",
    "android topic:spider-identification-android",
    "android topic:snake-identification-android",
    "android topic:frog-identification-android",
    "android topic:turtle-identification-android",
    "android topic:shark-identification-android",
    "android topic:whale-identification-android",
    "android topic:rsync-client-android",
    "android topic:rclone-client-android",
    "android topic:syncthing-client-android",
    "android topic:resilio-client-android",
    "android topic:ipfs-node-android",
    "android topic:bitcoin-wallet-android",
    "android topic:ethereum-wallet-android",
    "android topic:monero-wallet-android",
    "android topic:lightning-wallet-android",
    "android topic:pixelfed-client-android",
    "android topic:pleroma-client-android",
    "android topic:misskey-client-android",
    "android topic:akkoma-client-android",
    "android topic:gotosocial-client-android",
    "topic:android-alarm android",
    "topic:android-calendar android",
    "topic:android-contacts android",
    "topic:android-sms android",
    "topic:android-telephony android",
    "topic:android-codec android",
    "topic:android-drm android",
    "topic:android-fingerprint android",
    "topic:android-face android",
    "android topic:yinsh-game-android",
    "android topic:lyngk-game-android",
    "android topic:tzaar-game-android",
    "android topic:gipf-game-android",
    "android topic:quoridor-game-android",
    "android topic:quarto-game-android",
    "android topic:pentago-game-android",
    "android topic:abalone-game-android",
    "android topic:blokus-game-android",
    "android topic:qwirkle-game-android",
    "android topic:azul-game-android",
    "android topic:splendor-game-android",
    "android topic:saxophone-fingering-android",
    "android topic:oboe-fingering-android",
    "android topic:bassoon-fingering-android",
    "android topic:horn-fingering-android",
    "android topic:tuba-fingering-android",
    "android topic:banjo-tuner-android",
    "android topic:mandolin-tuner-android",
    "android topic:didgeridoo-tuner-android",
    "android topic:harmonica-tabs-android",
    "android topic:fluffy-chat-android",
    "android topic:nheko-client-android",
    "android topic:schildichat-android",
    "android topic:conversations-client-android",
    "android topic:blabber-client-android",
    "android topic:cheogram-client-android",
    "android topic:snikket-client-android",
    "android topic:quicksy-client-android",
    "android topic:dolphin-identification-android",
    "android topic:octopus-identification-android",
    "android topic:jellyfish-identification-android",
    "android topic:seahorse-identification-android",
    "android topic:penguin-identification-android",
    "android topic:owl-identification-android",
    "android topic:eagle-identification-android",
    "android topic:fox-identification-android",
    "android topic:wolf-identification-android",
    "android topic:bear-identification-android",
    "android topic:deer-identification-android",
    "android topic:bat-identification-android",
    "android topic:coral-identification-android",
    "android topic:seashell-identification-android",
    "android topic:friendica-client-android",
    "android topic:diaspora-client-android",
    "android topic:hubzilla-client-android",
    "android topic:streams-client-android",
    "android topic:firefish-client-android",
    "android topic:iceshrimp-client-android",
    "android topic:sharkey-client-android",
    "android topic:calckey-client-android",
    "android topic:snac-client-android",
    "android topic:epicyon-client-android",
    "android topic:ktistec-client-android",
    "android topic:honk-client-android",
    "android topic:mitra-client-android",
    "android topic:pleroma-fe-android",
    "topic:android-gesture android",
    "topic:android-haptics android",
    "topic:android-wallpaper android",
    "topic:android-shortcut android",
    "topic:android-credentials android",
    "topic:android-ime android",
    "topic:android-recents android",
    "topic:android-dialer android",
    "topic:android-messaging android",
    "android topic:onitama-game-android",
    "android topic:santorini-game-android",
    "android topic:hive-game-android",
    "android topic:tak-game-android",
    "android topic:shobu-game-android",
    "android topic:boop-game-android",
    "android topic:ingenious-game-android",
    "android topic:tsuro-game-android",
    "android topic:carcassonne-game-android",
    "android topic:kingdomino-game-android",
    "android topic:patchwork-game-android",
    "android topic:lost-cities-game-android",
    "android topic:viola-tuner-android",
    "android topic:double-bass-tuner-android",
    "android topic:harp-tuner-android",
    "android topic:ukulele-tabs-android",
    "android topic:guitar-tabs-android",
    "android topic:bass-tabs-android",
    "android topic:piano-chords-android",
    "android topic:guitar-chords-android",
    "android topic:ukulele-chords-android",
    "android topic:monocles-chat-android",
    "android topic:deltachat-client-android",
    "android topic:jami-client-android",
    "android topic:tox-client-android",
    "android topic:retroshare-client-android",
    "android topic:cwtch-client-android",
    "android topic:yaxim-client-android",
    "android topic:pidgin-client-android",
    "android topic:crab-identification-android",
    "android topic:lobster-identification-android",
    "android topic:shrimp-identification-android",
    "android topic:snail-identification-android",
    "android topic:beetle-identification-android",
    "android topic:dragonfly-identification-android",
    "android topic:ladybug-identification-android",
    "android topic:grasshopper-identification-android",
    "android topic:cricket-identification-android",
    "android topic:cicada-identification-android",
    "android topic:firefly-identification-android",
    "android topic:earthworm-identification-android",
    "android topic:mushroom-identification-android",
    "android topic:lichen-identification-android",
    "android topic:bookwyrm-client-android",
    "android topic:writefreely-client-android",
    "android topic:owncast-client-android",
    "android topic:tuba-client-android",
    "android topic:funkwhale-client-android",
    "android topic:mobilizon-client-android",
    "android topic:phanpy-client-android",
    "android topic:kbin-client-android",
    "android topic:mbin-client-android",
    "android topic:castopod-client-android",
    "android topic:plume-client-android",
    "android topic:microblogpub-client-android",
    "android topic:loops-client-android",
    "android topic:gancio-client-android",
    "topic:android-rotation android",
    "topic:android-motion android",
    "topic:android-orientation android",
    "topic:android-step-counter android",
    "topic:android-heart-rate android",
    "topic:android-magnetometer android",
    "topic:android-gyroscope android",
    "topic:android-accelerometer android",
    "topic:android-barometer android",
    "android topic:cascadia-game-android",
    "android topic:splendor-duel-game-android",
    "android topic:jaipur-game-android",
    "android topic:hanamikoji-game-android",
    "android topic:fox-in-the-forest-game-android",
    "android topic:schotten-totten-game-android",
    "android topic:air-land-sea-game-android",
    "android topic:radlands-game-android",
    "android topic:mindbug-game-android",
    "android topic:skyjo-game-android",
    "android topic:the-crew-game-android",
    "android topic:wavelength-game-android",
    "android topic:dulcimer-tuner-android",
    "android topic:bouzouki-tuner-android",
    "android topic:fiddle-tuner-android",
    "android topic:viola-da-gamba-tuner-android",
    "android topic:flute-tuner-android",
    "android topic:clarinet-tuner-android",
    "android topic:trumpet-tuner-android",
    "android topic:saxophone-tuner-android",
    "android topic:harmonica-tuner-android",
    "android topic:quicksy2-client-android",
    "android topic:monocles-browser-android",
    "android topic:icecat-browser-android",
    "android topic:duckduckgo-browser-android",
    "android topic:brave-browser-android",
    "android topic:vivaldi-browser-android",
    "android topic:tor-browser-android",
    "android topic:orbot-client-android",
    "android topic:aphid-identification-android",
    "android topic:hornet-identification-android",
    "android topic:wasp-identification-android",
    "android topic:tick-identification-android",
    "android topic:scorpion-identification-android",
    "android topic:centipede-identification-android",
    "android topic:millipede-identification-android",
    "android topic:woodlouse-identification-android",
    "android topic:earwig-identification-android",
    "android topic:mantis-identification-android",
    "android topic:stick-insect-identification-android",
    "android topic:leaf-insect-identification-android",
    "android topic:termite-identification-android",
    "android topic:flea-identification-android",
    "android topic:vernissage-client-android",
    "android topic:joinpeertube-client-android",
    "android topic:thunder-client-android",
    "android topic:tusky-client-android",
    "android topic:takahe-client-android",
    "android topic:soapbox-client-android",
    "android topic:rebased-client-android",
    "android topic:podmin-client-android",
    "android topic:streams-hub-client-android",
    "android topic:osada-client-android",
    "android topic:socialhome-client-android",
    "android topic:gnusocial-client-android",
    "android topic:zap-client-android",
    "android topic:forte-client-android",
    "topic:android-proximity android",
    "topic:android-light-sensor android",
    "topic:android-ambient-temperature android",
    "topic:android-relative-humidity android",
    "topic:android-pressure android",
    "topic:android-gravity android",
    "topic:android-linear-acceleration android",
    "topic:android-rotation-vector android",
    "topic:android-game-rotation android",
    "android topic:seven-wonders-duel-game-android",
    "android topic:race-for-the-galaxy-game-android",
    "android topic:dominion-game-android",
    "android topic:agricola-game-android",
    "android topic:caverna-game-android",
    "android topic:terraforming-mars-game-android",
    "android topic:gloomhaven-game-android",
    "android topic:spirit-island-game-android",
    "android topic:ark-nova-game-android",
    "android topic:brass-birmingham-game-android",
    "android topic:puerto-rico-game-android",
    "android topic:power-grid-game-android",
    "android topic:oboe-tuner-android",
    "android topic:bassoon-tuner-android",
    "android topic:french-horn-tuner-android",
    "android topic:trombone-tuner-android",
    "android topic:tuba-tuner-android",
    "android topic:cornet-tuner-android",
    "android topic:recorder-tuner-android",
    "android topic:bagpipe-tuner-android",
    "android topic:euphonium-tuner-android",
    "android topic:librewolf-browser-android",
    "android topic:waterfox-browser-android",
    "android topic:falkon-browser-android",
    "android topic:midori-browser-android",
    "android topic:epiphany-browser-android",
    "android topic:qutebrowser-android",
    "android topic:nyxt-browser-android",
    "android topic:lagrange-browser-android",
    "android topic:slug-identification-android",
    "android topic:leech-identification-android",
    "android topic:starfish-identification-android",
    "android topic:sea-urchin-identification-android",
    "android topic:squid-identification-android",
    "android topic:anemone-identification-android",
    "android topic:planarian-identification-android",
    "android topic:rotifer-identification-android",
    "android topic:tardigrade-identification-android",
    "android topic:nematode-identification-android",
    "android topic:flatworm-identification-android",
    "android topic:tapeworm-identification-android",
    "android topic:fluke-identification-android",
    "android topic:barnacle-identification-android",
    "android topic:bonfire-client-android",
    "android topic:revolt-client-android",
    "android topic:matrix-synapse-client-android",
    "android topic:dendrite-client-android",
    "android topic:conduit-client-android",
    "android topic:prosody-client-android",
    "android topic:ejabberd-client-android",
    "android topic:openfire-client-android",
    "android topic:tigase-client-android",
    "android topic:movim-client-android",
    "android topic:libervia-client-android",
    "android topic:salut-a-toi-client-android",
    "android topic:jappix-client-android",
    "android topic:converse-client-android",
    "topic:android-magnetic-field android",
    "topic:android-pedometer android",
    "topic:android-barometer-sensor android",
    "topic:android-compass-sensor android",
    "topic:android-tilt-sensor android",
    "topic:android-significant-motion android",
    "topic:android-stationary-detect android",
    "topic:android-motion-detect android",
    "topic:android-wake-gesture android",
    "android topic:wingspan-game-android",
    "android topic:everdell-game-android",
    "android topic:viticulture-game-android",
    "android topic:scythe-game-android",
    "android topic:root-game-android",
    "android topic:catan-game-android",
    "android topic:pandemic-game-android",
    "android topic:anachrony-game-android",
    "android topic:takenoko-game-android",
    "android topic:dixit-game-android",
    "android topic:codenames-game-android",
    "android topic:maracaibo-game-android",
    "android topic:english-horn-tuner-android",
    "android topic:bass-clarinet-tuner-android",
    "android topic:piccolo-tuner-android",
    "android topic:xylophone-tuner-android",
    "android topic:marimba-tuner-android",
    "android topic:vibraphone-tuner-android",
    "android topic:glockenspiel-tuner-android",
    "android topic:harpsichord-tuner-android",
    "android topic:accordion-tuner-android",
    "android topic:palemoon-browser-android",
    "android topic:seamonkey-browser-android",
    "android topic:konqueror-browser-android",
    "android topic:netsurf-browser-android",
    "android topic:dillo-browser-android",
    "android topic:links-browser-android",
    "android topic:w3m-browser-android",
    "android topic:lynx-browser-android",
    "android topic:sponge-identification-android",
    "android topic:mussel-identification-android",
    "android topic:oyster-identification-android",
    "android topic:clam-identification-android",
    "android topic:plankton-identification-android",
    "android topic:krill-identification-android",
    "android topic:sea-cucumber-identification-android",
    "android topic:cuttlefish-identification-android",
    "android topic:nautilus-identification-android",
    "android topic:limpet-identification-android",
    "android topic:abalone-identification-android",
    "android topic:scallop-identification-android",
    "android topic:isopod-identification-android",
    "android topic:copepod-identification-android",
    "android topic:cinny-client-android",
    "android topic:fluffychat-client-android",
    "android topic:fractal-client-android",
    "android topic:gomuks-client-android",
    "android topic:weechat-client-android",
    "android topic:irssi-client-android",
    "android topic:hexchat-client-android",
    "android topic:quassel-client-android",
    "android topic:konversation-client-android",
    "android topic:smuxi-client-android",
    "android topic:halloy-client-android",
    "android topic:goguma-client-android",
    "android topic:senpai-client-android",
    "android topic:neochat-client-android",
    "topic:android-geomagnetic-rotation android",
    "topic:android-offbody-detect android",
    "topic:android-step-detector android",
    "topic:android-heart-rate-sensor android",
    "topic:android-pose-6dof android",
    "topic:android-wrist-tilt android",
    "topic:android-glance-gesture android",
    "topic:android-pick-up-gesture android",
    "topic:android-hinge-angle android",
    "android topic:lost-ruins-of-arnak-game-android",
    "android topic:dune-imperium-game-android",
    "android topic:great-western-trail-game-android",
    "android topic:castles-of-burgundy-game-android",
    "android topic:through-the-ages-game-android",
    "android topic:twilight-struggle-game-android",
    "android topic:war-of-the-ring-game-android",
    "android topic:star-wars-rebellion-game-android",
    "android topic:mage-knight-game-android",
    "android topic:eldritch-horror-game-android",
    "android topic:mansions-of-madness-game-android",
    "android topic:betrayal-at-house-game-android",
    "android topic:jaw-harp-tuner-android",
    "android topic:ocarina-tuner-android",
    "android topic:kalimba-tuner-android",
    "android topic:steel-drum-tuner-android",
    "android topic:handpan-tuner-android",
    "android topic:theremin-tuner-android",
    "android topic:melodica-tuner-android",
    "android topic:harmonium-tuner-android",
    "android topic:shruti-box-tuner-android",
    "android topic:floorp-browser-android",
    "android topic:zen-browser-android",
    "android topic:arc-browser-android",
    "android topic:sigmaos-browser-android",
    "android topic:sidekick-browser-android",
    "android topic:wavebox-browser-android",
    "android topic:rambox-browser-android",
    "android topic:ferdium-browser-android",
    "android topic:katydid-identification-android",
    "android topic:damselfly-identification-android",
    "android topic:glowworm-identification-android",
    "android topic:locust-identification-android",
    "android topic:mole-cricket-identification-android",
    "android topic:orchid-mantis-identification-android",
    "android topic:phasmid-identification-android",
    "android topic:webspinner-identification-android",
    "android topic:silverfish-identification-android",
    "android topic:booklouse-identification-android",
    "android topic:scale-insect-identification-android",
    "android topic:rove-longhorn-beetle-identification-android",
    "android topic:longhorn-beetle-identification-android",
    "android topic:weevil-identification-android",
    "android topic:mattermost-client-android",
    "android topic:zulip-client-android",
    "android topic:rocket-chat-client-android",
    "android topic:nextcloud-talk-client-android",
    "android topic:jitsi-meet-client-android",
    "android topic:bigbluebutton-client-android",
    "android topic:bbb-client-android",
    "android topic:wire-client-android",
    "android topic:session-client-android",
    "android topic:qtox-client-android",
    "android topic:simplex-client-android",
    "android topic:delta-chat-client-android",
    "android topic:stork-client-android",
    "android topic:monocles-client-android",
    "topic:android-step-counter-sensor android",
    "topic:android-proximity-sensor android",
    "topic:android-gravity-sensor android",
    "topic:android-gyroscope-sensor android",
    "topic:android-accelerometer-sensor android",
    "topic:android-rotation-vector-sensor android",
    "topic:android-humidity-sensor android",
    "topic:android-ambient-temperature-sensor android",
    "topic:android-pressure-sensor android",
    "android topic:on-mars-game-android",
    "android topic:lisboa-game-android",
    "android topic:kanban-ev-game-android",
    "android topic:weather-machine-game-android",
    "android topic:gaia-project-game-android",
    "android topic:terra-mystica-game-android",
    "android topic:clans-of-caledonia-game-android",
    "android topic:underwater-cities-game-android",
    "android topic:praga-caput-regni-game-android",
    "android topic:arkham-horror-game-android",
    "android topic:concordia-game-android",
    "android topic:heat-pedal-game-android",
    "android topic:balalaika-tuner-android",
    "android topic:domra-tuner-android",
    "android topic:hurdy-gurdy-tuner-android",
    "android topic:nyckelharpa-tuner-android",
    "android topic:shakuhachi-tuner-android",
    "android topic:koto-tuner-android",
    "android topic:erhu-tuner-android",
    "android topic:guzheng-tuner-android",
    "android topic:sitar-tuner-android",
    "android topic:luakit-browser-android",
    "android topic:vimb-browser-android",
    "android topic:surf-browser-android",
    "android topic:uzbl-browser-android",
    "android topic:otter-browser-android",
    "android topic:dooble-browser-android",
    "android topic:pale-moon-browser-android",
    "android topic:basilisk-browser-android",
    "android topic:zorapteran-identification-android",
    "android topic:stonefly-identification-android",
    "android topic:caddisfly-identification-android",
    "android topic:mayfly-identification-android",
    "android topic:alderfly-identification-android",
    "android topic:snakefly-identification-android",
    "android topic:scorpionfly-identification-android",
    "android topic:mantisfly-identification-android",
    "android topic:antlion-identification-android",
    "android topic:lacewing-identification-android",
    "android topic:damsel-bug-identification-android",
    "android topic:assassin-bug-identification-android",
    "android topic:leafhopper-identification-android",
    "android topic:planthopper-identification-android",
    "android topic:discourse-client-android",
    "android topic:sup-client-android",
    "android topic:nodebb-client-android",
    "android topic:flarum-client-android",
    "android topic:phpbb-client-android",
    "android topic:discuz-client-android",
    "android topic:mybb-client-android",
    "android topic:smf-client-android",
    "android topic:xenforo-client-android",
    "android topic:nextcloud-client-android",
    "android topic:owncloud-client-android",
    "android topic:seafile-client-android",
    "android topic:linphone-client-android",
    "android topic:baresip-client-android",
    "topic:android-wake-up-sensor android",
    "topic:android-glance-gesture-sensor android",
    "topic:android-magnetic-field-sensor android",
    "topic:android-orientation-sensor android",
    "topic:android-linear-acceleration-sensor android",
    "topic:android-game-rotation-vector-sensor android",
    "topic:android-significant-motion-sensor android",
    "topic:android-step-detector-sensor android",
    "topic:android-tilt-detector-sensor android",
    "android topic:frosthaven-game-android",
    "android topic:kingdom-death-game-android",
    "android topic:twilight-imperium-game-android",
    "android topic:eclipse-second-dawn-game-android",
    "android topic:root-everdell-game-android",
    "android topic:scythe-expeditions-game-android",
    "android topic:terraforming-mars-ares-game-android",
    "android topic:on-mars-kanban-game-android",
    "android topic:lisboa-weather-machine-game-android",
    "android topic:gaia-project-expansion-game-android",
    "android topic:concordia-salsa-game-android",
    "android topic:arkham-horror-lcg-game-android",
    "android topic:tambura-tuner-android",
    "android topic:gusli-tuner-android",
    "android topic:kannel-tuner-android",
    "android topic:kokle-tuner-android",
    "android topic:jouhikko-tuner-android",
    "android topic:tagelharpa-tuner-android",
    "android topic:morin-khuur-tuner-android",
    "android topic:igil-tuner-android",
    "android topic:topshur-tuner-android",
    "android topic:min-browser-android",
    "android topic:qutebrowser-browser-android",
    "android topic:badwolf-browser-android",
    "android topic:station-browser-android",
    "android topic:ferdi-browser-android",
    "android topic:franz-browser-android",
    "android topic:caprine-browser-android",
    "android topic:servo-browser-android",
    "android topic:thrips-identification-android",
    "android topic:whitefly-identification-android",
    "android topic:mealybug-identification-android",
    "android topic:springtail-identification-android",
    "android topic:cockroach-identification-android",
    "android topic:barklouse-identification-android",
    "android topic:dobsonfly-identification-android",
    "android topic:treehopper-identification-android",
    "android topic:spittlebug-identification-android",
    "android topic:velvet-ant-identification-android",
    "android topic:tarantula-hawk-identification-android",
    "android topic:cicada-killer-identification-android",
    "android topic:firebrat-identification-android",
    "android topic:jumping-spider-identification-android",
    "android topic:jitsi-client-android",
    "android topic:talk-client-android",
    "android topic:rocketchat-client-android",
    "android topic:element-x-client-android",
    "android topic:signal-desktop-client-android",
    "android topic:ricochet-client-android",
    "android topic:scuttlebutt-client-android",
    "android topic:earthstar-client-android",
    "android topic:any-sync-client-android",
    "android topic:matrix-commander-client-android",
    "android topic:synapse-admin-client-android",
    "android topic:tuwunel-client-android",
    "android topic:conversejs-client-android",
    "android topic:profanity-client-android",
    "topic:android-body-temperature-sensor android",
    "topic:android-relative-humidity-sensor android",
    "topic:android-device-orientation-sensor android",
    "topic:android-geomagnetic-rotation-sensor android",
    "topic:android-game-rotation-sensor android",
    "topic:android-pose-6dof-sensor android",
    "topic:android-stationary-detect-sensor android",
    "topic:android-motion-detect-sensor android",
    "topic:android-heart-beat-sensor android",
    "android roguelike game",
    "android tower defense game",
    "android match three game",
    "android idle clicker game",
    "android card battler game",
    "android racing game",
    "android platformer game",
    "android puzzle adventure game",
    "android word puzzle game",
    "android sudoku game",
    "android chess engine",
    "android go board game",
    "android podcast player",
    "android ebook reader",
    "android comic reader",
    "android music player",
    "android video player",
    "android radio player",
    "android audiobook player",
    "android manga reader",
    "android rss reader",
    "android web browser",
    "android password manager",
    "android vpn client",
    "android ad blocker",
    "android private browser",
    "android tor client",
    "android authenticator app",
    "android encrypted messenger",
    "android weather app",
    "android habit tracker",
    "android expense tracker",
    "android recipe app",
    "android workout tracker",
    "android meditation app",
    "android sleep tracker",
    "android plant identifier",
    "android bird identifier",
    "android star map",
    "android flashlight app",
    "android compass app",
    "android barcode scanner",
    "android qr scanner",
    "android file manager",
    "android terminal emulator",
    "android text editor",
    "android note taking app",
    "android calendar app",
    "android clock app",
    "android calculator app",
    "android launcher app",
    "android keyboard app",
    "android clipboard manager",
    "android download manager",
    "android backup app",
    "android app store client",
    "android system monitor",
    "android sensor app",
    "android bluetooth scanner",
    "android wifi analyzer",
    "android nfc reader",
    "android gps tracker",
    "android pedometer app",
    "android heart rate monitor",
    "android barcode generator",
    "android document scanner",
    "android snake game",
    "android tetris clone",
    "android minesweeper game",
    "android solitaire game",
    "android mahjong game",
    "android trivia quiz game",
    "android racing simulator",
    "android flight simulator game",
    "android city builder game",
    "android farming game",
    "android dungeon crawler",
    "android visual novel",
    "android iptv player",
    "android subtitle editor",
    "android lyrics app",
    "android metronome app",
    "android guitar tuner",
    "android piano app",
    "android drawing app",
    "android photo editor",
    "android gallery app",
    "android tor browser",
    "android firewall app",
    "android hosts blocker",
    "android dns changer",
    "android secure notes",
    "android pgp mail",
    "android file encryption",
    "android app locker",
    "android shopping list",
    "android todo list app",
    "android journal app",
    "android mood tracker",
    "android water reminder",
    "android step counter",
    "android calorie counter",
    "android blood pressure log",
    "android medication reminder",
    "android baby tracker",
    "android pet care app",
    "android garden planner",
    "android fishing app",
    "android hiking trails app",
    "android pdf reader",
    "android zip extractor",
    "android ftp client",
    "android ssh client",
    "android code editor",
    "android markdown editor",
    "android spreadsheet app",
    "android presentation app",
    "android screen recorder",
    "android voice recorder",
    "android unit converter",
    "android currency converter",
    "android translator app",
    "android dictionary app",
    "android ir remote",
    "android usb camera",
    "android serial terminal",
    "android oscilloscope app",
    "android spectrum analyzer",
    "android metal detector",
    "android light meter",
    "android sound meter",
    "android vibration meter",
    "android breakout game",
    "android pinball game",
    "android bowling game",
    "android billiards game",
    "android darts game",
    "android zombie shooter",
    "android tower defense",
    "android rhythm game",
    "android typing game",
    "android memory game",
    "android puzzle platformer",
    "android crossword game",
    "android ebook converter",
    "android podcast recorder",
    "android tv guide",
    "android movie database",
    "android music visualizer",
    "android karaoke app",
    "android drum machine",
    "android synthesizer app",
    "android midi controller",
    "android sheet music viewer",
    "android teleprompter app",
    "android proxy client",
    "android password generator",
    "android totp app",
    "android secure messenger",
    "android anonymous browser",
    "android tracker blocker",
    "android permission manager",
    "android clipboard cleaner",
    "android exif remover",
    "android metadata remover",
    "android weather widget",
    "android earthquake alert",
    "android tide chart app",
    "android star map app",
    "android alarm clock app",
    "android budget planner",
    "android cooking timer",
    "android packing list app",
    "android travel planner",
    "android parking finder",
    "android public transit app",
    "android running tracker",
    "android archive manager",
    "android app manager",
    "android package manager",
    "android log viewer",
    "android network scanner",
    "android image compressor",
    "android video converter",
    "android audio converter",
    "android pdf scanner",
    "android ocr app",
    "android whiteboard app",
    "android mind map app",
    "android sensor toolbox",
    "android gps logger",
    "android altitude meter",
    "android speedometer app",
    "android decibel meter",
    "android lux meter",
    "android magnetometer app",
    "android barometer app",
    "android thermometer app",
    "android tetris game",
    "android flight simulator",
    "android chess puzzle",
    "android sudoku solver",
    "android word search game",
    "android trivia game",
    "android card game",
    "android board game app",
    "android snake clone",
    "android pong game",
    "android invaders game",
    "android asteroids game",
    "android streaming player",
    "android tuner app",
    "android chord finder",
    "android book tracker",
    "android ebook library",
    "android pdf annotator",
    "android epub reader app",
    "android news aggregator",
    "android podcast directory",
    "android music tag editor",
    "android album art finder",
    "android encrypted backup",
    "android privacy browser",
    "android cookie manager",
    "android i2p client",
    "android shadowsocks client",
    "android wireguard client",
    "android openvpn client",
    "android dns over https",
    "android private dns",
    "android app permission viewer",
    "android recipe manager",
    "android grocery list",
    "android plant care app",
    "android period tracker app",
    "android glucose log",
    "android workout logger",
    "android yoga app",
    "android meditation timer",
    "android breathing exercise",
    "android dream journal",
    "android gratitude journal",
    "android kanban board",
    "android qr code generator",
    "android stopwatch app",
    "android battery monitor",
    "android storage analyzer",
    "android hex editor",
    "android json viewer",
    "android latex editor",
    "android regex tester",
    "android hash generator",
    "android base64 encoder",
    "android color picker tool",
    "android screen recorder tool",
    "android vibration analyzer",
    "android gyroscope app",
    "android accelerometer app",
    "android proximity sensor",
    "android humidity meter",
    "android magnetic field meter",
    "android emf meter",
    "android radiation meter",
    "android uv index app",
    "android minesweeper clone",
    "android solitaire collection",
    "android mahjong solitaire",
    "android poker odds calculator",
    "android blackjack trainer",
    "android kart racing game",
    "android retro platformer",
    "android dungeon crawler game",
    "android match 3 puzzle",
    "android bubble pop game",
    "android air hockey game",
    "android reversi game",
    "android video trimmer",
    "android audio editor app",
    "android voice recorder pro",
    "android metronome tuner",
    "android drum pad app",
    "android piano keyboard app",
    "android lyrics finder",
    "android srt editor",
    "android gif creator",
    "android photo filters app",
    "android image resizer",
    "android onion browser",
    "android firewall no root",
    "android password vault",
    "android totp authenticator",
    "android encrypted diary",
    "android secure chat app",
    "android tracker blocking",
    "android cookie blocker",
    "android user agent changer",
    "android dns switcher",
    "android habit builder",
    "android expense manager",
    "android budget tracker app",
    "android water intake tracker",
    "android sleep cycle tracker",
    "android step tracker app",
    "android calorie tracker app",
    "android grocery planner",
    "android task manager app",
    "android notes app offline",
    "android journal app offline",
    "android mood diary",
    "android file explorer app",
    "android archive extractor",
    "android pdf tools app",
    "android converter app offline",
    "android currency exchange app",
    "android compass pro",
    "android torch app",
    "android bubble level app",
    "android ruler tool app",
    "android angle meter app",
    "android wifi scanner app",
    "android bluetooth finder",
    "android light sensor app",
    "android barometer sensor",
    "android stride counter",
    "android pulse monitor app",
    "android oxygen saturation app",
    "android thermometer sensor app",
    "android pressure meter app",
    "android gyroscope sensor app",
    "android accelerometer sensor",
    "android tower defence game",
    "android roguelite game",
    "android idle tycoon game",
    "android sudoku solver app",
    "android chess puzzle app",
    "android weiqi board game",
    "android shogi game",
    "android checkers game app",
    "android backgammon game",
    "android dominoes game app",
    "android snake game clone",
    "android breakout game clone",
    "android ebook reader offline",
    "android comic reader app",
    "android manga reader offline",
    "android podcast player offline",
    "android radio player app",
    "android music visualizer app",
    "android equalizer app android",
    "android subtitle downloader",
    "android video compressor app",
    "android screen mirroring app",
    "android dlna player",
    "android private browser app",
    "android ad blocker browser",
    "android vpn client app",
    "android wireguard vpn client",
    "android openvpn client app",
    "android ssh client app",
    "android ftp client app",
    "android webdav client",
    "android rss reader privacy",
    "android matrix chat client",
    "android weather widget app",
    "android alarm clock offline",
    "android pomodoro timer app",
    "android workout tracker app",
    "android pill reminder app",
    "android shopping list app",
    "android travel packing app",
    "android plant watering app",
    "android pet care tracker",
    "android car maintenance log",
    "android fuel tracker app",
    "android period tracker offline",
    "android terminal emulator app",
    "android code editor app",
    "android hex editor app",
    "android sqlite viewer app",
    "android json viewer app",
    "android markdown editor offline",
    "android clipboard manager app",
    "android app backup tool",
    "android apk analyzer app",
    "android network monitor app",
    "android speed test app",
    "android battery monitor app",
    "android heart rate sensor",
    "android ambient temperature sensor",
    "android relative humidity sensor",
    "android step detector sensor",
    "android rotation vector sensor",
    "android linear acceleration sensor",
    "android gravity sensor app",
    "android orientation sensor app",
    "android hall sensor app",
]
QUERIES_PER_RUN = 128
# Of each run's QUERIES_PER_RUN slots, this many are seeded by
# category gaps (underrepresented store categories first, one query
# each); the remaining slots keep the rotating general window, so
# proven generic queries never stop sweeping entirely.
GAP_QUERIES_PER_RUN = 80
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
        "android topic:board-game",
        "android topic:card-game",
        "android topic:arcade-game",
        "android topic:rhythm-game",
        "android topic:visual-novel",
        "android topic:horror-game",
        "android topic:survival-game",
        "android topic:dating-sim",
        "android topic:roguelike",
        "android topic:word-game",
        "android topic:memory-game",
        "android topic:snake-game",
        "android topic:tetris",
        "android topic:2048",
        "android topic:go-game",
        "android topic:xiangqi",
        "android topic:mahjong",
        "android topic:reversi",
        "android topic:backgammon",
        "android topic:crossword",
        "android topic:trivia-game",
        "android topic:simulation-game",
        "android topic:strategy-game",
        "android topic:chess-engine",
        "android topic:trivia",
        "android topic:rpg-game",
        "android topic:idle-game",
        "android topic:farming-game",
        "android topic:tower-defense-game",
        "topic:godot-engine android",
        "topic:libgdx android",
        "topic:unity android",
        "topic:kivy android",
        "android topic:roguelike-game",
        "android topic:shooter-game",
        "android topic:adventure-game",
        "android topic:visual-novel-game",
        "android topic:game-engine",
        "android topic:emulator-frontend",
        "android topic:retro-gaming",
        "android topic:wordle",
        "android topic:quiz",
        "android topic:match-3",
        "android topic:bubble-shooter",
        "android topic:brick-breaker",
        "android topic:incremental-game",
        "android topic:clicker-game",
        "android topic:deck-building",
        "android topic:dungeon-crawler",
        "android topic:metroidvania",
        "android topic:text-adventure",
        "android topic:interactive-fiction",
        "topic:bevy android",
        "topic:raylib android",
        "topic:love2d android",
        "android topic:hidden-object",
        "android topic:escape-room",
        "android topic:city-builder",
        "android topic:tycoon-game",
        "android topic:flight-simulator",
        "android topic:train-simulator",
        "android topic:sports-game",
        "android topic:football-game",
        "android topic:basketball-game",
        "android topic:billiards",
        "android topic:bowling-game",
        "android topic:darts-game",
        "android topic:fishing-game",
        "android topic:pinball-game",
        "android topic:checkers",
        "android topic:ludo",
        "android topic:dominoes",
        "android topic:bingo",
        "android topic:hangman",
        "android topic:tic-tac-toe",
        "android topic:connect-four",
        "android topic:battleship",
        "android topic:minesweeper-game",
        "android topic:snake",
        "android topic:flappy",
        "android topic:endless-runner",
        "android topic:sokoban",
        "android topic:nonogram",
        "android topic:freecell",
        "android topic:klondike",
        "android topic:yahtzee",
        "android topic:scrabble",
        "android topic:jigsaw-puzzle",
        "android topic:sliding-puzzle",
        "android topic:rubiks-cube",
        "android topic:bullet-hell",
        "android topic:space-shooter",
        "android topic:zombie-game",
        "android topic:pacman",
        "android topic:othello",
        "android topic:shogi",
        "android topic:gomoku",
        "android topic:poker-game",
        "android topic:blackjack",
        "android topic:bridge-game",
        "android topic:hearts-game",
        "android topic:spades-game",
        "android topic:slot-machine",
        "android topic:dice-game",
        "android topic:typing-game",
        "android topic:drawing-game",
        "android topic:party-game",
        "android topic:chess-puzzle",
        "android topic:word-search",
        "android topic:number-puzzle",
        "android topic:logic-puzzle",
        "android topic:coloring-game",
        "android topic:cooking-game",
        "android topic:racing",
        "android topic:platform-game",
        "android topic:defense-game",
        "android topic:card-battler",
        "android topic:board-game-app",
        "android topic:multiplayer-game",
        "android topic:offline-game",
        "android topic:weiqi",
        "android topic:renju",
        "android topic:shogi-game",
        "android topic:checkers-game",
        "android topic:uno-game",
        "android topic:cribbage",
        "android topic:euchre",
        "android topic:canasta",
        "android topic:gin-rummy",
        "android topic:solitaire-card",
        "android topic:spider-solitaire",
        "android topic:tile-matching",
        "android topic:match-three",
        "android topic:dominoes-game",
        "android topic:mahjong-game",
        "android topic:sudoku-game",
        "android topic:crossword-game",
        "android topic:bingo-game",
        "android topic:ludo-game",
        "android topic:tetris-game",
        "android topic:pong-game",
        "android topic:platformer-game",
        "android topic:puzzle-game-app",
        "android topic:golf-game",
        "android topic:fighting-game",
        "android topic:educational-game",
        "android topic:backgammon-game",
        "android topic:reversi-game",
        "android topic:gomoku-game",
        "android topic:xiangqi-game",
        "android topic:pinochle-game",
        "android topic:whist-game",
        "android topic:rummy-game",
        "android topic:yahtzee-game",
        "android topic:mines-game",
        "android topic:snake-arcade-game",
        "android topic:brick-breaker-game",
        "android topic:td-game-android",
        "android topic:roguelite-game",
        "android topic:wordle-game",
        "android topic:anagram-game",
        "android topic:trivia-quiz-game",
        "android topic:quiz-game",
        "android topic:memory-match-game",
        "android topic:rhythm-music-game",
        "android topic:idle-tycoon-game",
        "android topic:tap-clicker-game",
        "android topic:visual-novel-android",
        "android topic:horror-game-android",
        "android topic:survival-game-android",
        "android topic:sandbox-game",
        "android topic:strategy-game-android",
        "android topic:chess-game",
        "android topic:solitaire-game",
        "android topic:card-game-app",
        "android topic:word-game-app",
        "android topic:math-game-app",
        "android topic:memory-game-app",
        "android topic:2048-game",
        "android topic:tic-tac-toe-game",
        "android topic:connect-four-game",
        "android topic:battleship-game",
        "android topic:hangman-game",
        "android topic:jigsaw-puzzle-game",
        "android topic:match-three-game",
        "android topic:minesweeper-android",
        "android topic:sudoku-android",
        "android topic:snake-android",
        "android topic:tetris-android",
        "android topic:chess-android",
        "android topic:checkers-android",
        "android topic:backgammon-android",
        "android topic:mahjong-android",
        "android topic:domino-android",
        "android topic:bingo-android",
        "android topic:wordle-android",
        "android topic:crossword-android",
        "android topic:tower-defense-android",
        "android topic:platformer-android",
        "android topic:roguelike-android",
        "android topic:racing-android",
        "android topic:shooter-android",
        "android topic:adventure-android",
        "android topic:strategy-android",
        "android topic:simulation-android",
        "android topic:card-game-android",
        "android topic:board-game-android",
        "android topic:puzzle-android",
        "android topic:arcade-android",
        "android topic:rpg-android",
        "android topic:roguelite-android",
        "android topic:clicker-android",
        "android topic:pinball-android",
        "android topic:breakout-android",
        "android topic:pong-android",
        "android topic:space-invaders-android",
        "android topic:real-time-strategy-android",
        "android topic:turn-based-android",
        "android topic:hunting-game-android",
        "android topic:tennis-game-android",
        "android topic:soccer-game-android",
        "android topic:boxing-game-android",
        "android topic:metroidvania-android",
        "android topic:bullet-hell-android",
        "android topic:tower-climb-android",
        "android topic:dungeon-crawler-android",
        "android topic:card-battler-android",
        "android topic:deck-builder-android",
        "android topic:tactical-rpg-android",
        "android topic:jrpg-android",
        "android topic:nonogram-android",
        "android topic:city-builder-android",
        "android topic:solitaire-android",
        "android topic:match-three-android",
        "android topic:racing-game-android",
        "android topic:fighting-game-android",
        "android topic:adventure-game-android",
        "android topic:point-and-click-android",
        "android topic:text-adventure-android",
        "android topic:twin-stick-shooter-android",
        "android topic:action-rpg-android",
        "android topic:turn-based-strategy-android",
        "android topic:city-simulation-android",
        "android topic:farm-simulation-android",
        "android topic:kakuro-android",
        "android topic:word-search-android",
        "android topic:space-shooter-android",
        "android topic:shmup-android",
        "android topic:beat-em-up-android",
        "android topic:hack-and-slash-android",
        "android topic:stealth-game-android",
        "android topic:survival-horror-android",
        "android topic:otome-game-android",
        "android topic:dating-sim-android",
        "android topic:idle-clicker-android",
        "android topic:incremental-game-android",
        "android topic:physics-game-android",
        "android topic:maze-game-android",
        "android topic:rhythm-game-android",
        "android topic:music-game-android",
        "android topic:breakout-game-android",
        "android topic:air-hockey-android",
        "android topic:pool-game-android",
        "android topic:darts-game-android",
        "android topic:bowling-game-android",
        "android topic:golf-game-android",
        "android topic:badminton-game-android",
        "android topic:volleyball-game-android",
        "android topic:skateboard-game-android",
        "android topic:motocross-game-android",
        "android topic:sudoku-killer-android",
        "android topic:minesweeper-variant-android",
        "android topic:solitaire-spider-android",
        "android topic:freecell-android",
        "android topic:hearts-spades-android",
        "android topic:cribbage-android",
        "android topic:yahtzee-android",
        "android topic:farkle-android",
        "android topic:mancala-android",
        "android topic:reversi-othello-android",
        "android topic:gomoku-android",
        "android topic:renju-android",
        "android topic:xiangqi-android",
        "android topic:chinese-chess-android",
        "android topic:go-game-android",
        "android topic:weiqi-android",
        "android topic:baduk-android",
        "android topic:reversi-android",
        "android topic:draughts-android",
        "android topic:nine-mens-morris-android",
        "android topic:connect-four-android",
        "android topic:battleship-android",
        "android topic:hangman-android",
        "android topic:wordle-clone-android",
        "android topic:sudoku-solver-android",
        "android topic:kakuro-puzzle-android",
        "android topic:kenken-android",
        "android topic:nonogram-puzzle-android",
        "android topic:minesweeper-game-android",
        "android topic:solitaire-game-android",
        "android topic:freecell-game-android",
        "android topic:spider-solitaire-android",
        "android topic:mahjong-game-android",
        "android topic:dominoes-android",
        "android topic:backgammon-game-android",
        "android topic:checkers-game-android",
        "android topic:reversi-game-android",
        "android topic:gomoku-game-android",
        "android topic:ludo-game-android",
        "android topic:tetris-clone-android",
        "android topic:snake-game-android",
        "android topic:2048-game-android",
        "android topic:memory-game-android",
        "android topic:jigsaw-game-android",
        "android topic:crossword-game-android",
        "android topic:yahtzee-game-android",
        "android topic:boggle-game-android",
        "android topic:hangman-game-android",
        "android topic:backgammon-game-app-android",
        "android topic:dominoes-game-android",
        "android topic:mahjong-game-app-android",
        "android topic:solitaire-game-app-android",
        "android topic:minesweeper-game-app-android",
        "android topic:sudoku-game-android",
        "android topic:nonogram-game-android",
        "android topic:kakuro-game-android",
        "android topic:word-search-game-android",
        "android topic:trivia-game-android",
        "android topic:quiz-game-android",
        "android topic:chess-puzzle-android",
        "android topic:parcheesi-game-android",
        "android topic:sorry-game-android",
        "android topic:trouble-game-android",
        "android topic:chinese-checkers-android",
        "android topic:halma-game-android",
        "android topic:fox-and-geese-android",
        "android topic:gomoku-renju-android",
        "android topic:connect-six-android",
        "android topic:hex-game-android",
        "android topic:twixt-game-android",
        "android topic:zertz-game-android",
        "android topic:dvonn-game-android",
        "android topic:yinsh-game-android",
        "android topic:lyngk-game-android",
        "android topic:tzaar-game-android",
        "android topic:gipf-game-android",
        "android topic:quoridor-game-android",
        "android topic:quarto-game-android",
        "android topic:pentago-game-android",
        "android topic:abalone-game-android",
        "android topic:blokus-game-android",
        "android topic:qwirkle-game-android",
        "android topic:azul-game-android",
        "android topic:splendor-game-android",
        "android topic:onitama-game-android",
        "android topic:santorini-game-android",
        "android topic:hive-game-android",
        "android topic:tak-game-android",
        "android topic:shobu-game-android",
        "android topic:boop-game-android",
        "android topic:ingenious-game-android",
        "android topic:tsuro-game-android",
        "android topic:carcassonne-game-android",
        "android topic:kingdomino-game-android",
        "android topic:patchwork-game-android",
        "android topic:lost-cities-game-android",
        "android topic:cascadia-game-android",
        "android topic:splendor-duel-game-android",
        "android topic:jaipur-game-android",
        "android topic:hanamikoji-game-android",
        "android topic:fox-in-the-forest-game-android",
        "android topic:schotten-totten-game-android",
        "android topic:air-land-sea-game-android",
        "android topic:radlands-game-android",
        "android topic:mindbug-game-android",
        "android topic:skyjo-game-android",
        "android topic:the-crew-game-android",
        "android topic:wavelength-game-android",
        "android topic:seven-wonders-duel-game-android",
        "android topic:race-for-the-galaxy-game-android",
        "android topic:dominion-game-android",
        "android topic:agricola-game-android",
        "android topic:caverna-game-android",
        "android topic:terraforming-mars-game-android",
        "android topic:gloomhaven-game-android",
        "android topic:spirit-island-game-android",
        "android topic:ark-nova-game-android",
        "android topic:brass-birmingham-game-android",
        "android topic:puerto-rico-game-android",
        "android topic:power-grid-game-android",
        "android topic:wingspan-game-android",
        "android topic:everdell-game-android",
        "android topic:viticulture-game-android",
        "android topic:scythe-game-android",
        "android topic:root-game-android",
        "android topic:catan-game-android",
        "android topic:pandemic-game-android",
        "android topic:anachrony-game-android",
        "android topic:takenoko-game-android",
        "android topic:dixit-game-android",
        "android topic:codenames-game-android",
        "android topic:maracaibo-game-android",
        "android topic:lost-ruins-of-arnak-game-android",
        "android topic:dune-imperium-game-android",
        "android topic:great-western-trail-game-android",
        "android topic:castles-of-burgundy-game-android",
        "android topic:through-the-ages-game-android",
        "android topic:twilight-struggle-game-android",
        "android topic:war-of-the-ring-game-android",
        "android topic:star-wars-rebellion-game-android",
        "android topic:mage-knight-game-android",
        "android topic:eldritch-horror-game-android",
        "android topic:mansions-of-madness-game-android",
        "android topic:betrayal-at-house-game-android",
        "android topic:on-mars-game-android",
        "android topic:lisboa-game-android",
        "android topic:kanban-ev-game-android",
        "android topic:weather-machine-game-android",
        "android topic:gaia-project-game-android",
        "android topic:terra-mystica-game-android",
        "android topic:clans-of-caledonia-game-android",
        "android topic:underwater-cities-game-android",
        "android topic:praga-caput-regni-game-android",
        "android topic:arkham-horror-game-android",
        "android topic:concordia-game-android",
        "android topic:heat-pedal-game-android",
        "android topic:frosthaven-game-android",
        "android topic:kingdom-death-game-android",
        "android topic:twilight-imperium-game-android",
        "android topic:eclipse-second-dawn-game-android",
        "android topic:root-everdell-game-android",
        "android topic:scythe-expeditions-game-android",
        "android topic:terraforming-mars-ares-game-android",
        "android topic:on-mars-kanban-game-android",
        "android topic:lisboa-weather-machine-game-android",
        "android topic:gaia-project-expansion-game-android",
        "android topic:concordia-salsa-game-android",
        "android topic:arkham-horror-lcg-game-android",
        "android roguelike game",
        "android tower defense game",
        "android match three game",
        "android idle clicker game",
        "android card battler game",
        "android racing game",
        "android platformer game",
        "android puzzle adventure game",
        "android word puzzle game",
        "android sudoku game",
        "android chess engine",
        "android go board game",
        "android snake game",
        "android tetris clone",
        "android minesweeper game",
        "android solitaire game",
        "android mahjong game",
        "android trivia quiz game",
        "android racing simulator",
        "android flight simulator game",
        "android city builder game",
        "android farming game",
        "android dungeon crawler",
        "android visual novel",
        "android breakout game",
        "android pinball game",
        "android bowling game",
        "android billiards game",
        "android darts game",
        "android zombie shooter",
        "android tower defense",
        "android rhythm game",
        "android typing game",
        "android memory game",
        "android puzzle platformer",
        "android crossword game",
        "android tetris game",
        "android flight simulator",
        "android chess puzzle",
        "android sudoku solver",
        "android word search game",
        "android trivia game",
        "android card game",
        "android board game app",
        "android snake clone",
        "android pong game",
        "android invaders game",
        "android asteroids game",
        "android minesweeper clone",
        "android solitaire collection",
        "android mahjong solitaire",
        "android poker odds calculator",
        "android blackjack trainer",
        "android kart racing game",
        "android retro platformer",
        "android dungeon crawler game",
        "android match 3 puzzle",
        "android bubble pop game",
        "android air hockey game",
        "android reversi game",
        "android tower defence game",
        "android roguelite game",
        "android idle tycoon game",
        "android sudoku solver app",
        "android chess puzzle app",
        "android weiqi board game",
        "android shogi game",
        "android checkers game app",
        "android backgammon game",
        "android dominoes game app",
        "android snake game clone",
        "android breakout game clone",
    ],
    "影音阅读": [
        "android topic:music-player",
        "android topic:video-player",
        "android topic:podcast",
        "android topic:manga",
        "android topic:torrent",
        "android topic:lyrics-finder",
        "android topic:internet-radio",
        "android topic:podcast-player",
        "android topic:rss-reader",
        "android topic:rss",
        "android topic:ebook",
        "android topic:ebook-reader",
        "android topic:gallery",
        "android topic:photo-gallery",
        "android topic:pdf",
        "android topic:pdf-reader",
        "android topic:comic-reader",
        "android topic:audiobook",
        "android topic:music-composer",
        "android topic:video-downloader",
        "android topic:subtitle",
        "android topic:comic",
        "android topic:novel",
        "android topic:audio-recorder",
        "android topic:music-streaming",
        "android topic:iptv",
        "android topic:epub",
        "android topic:tts",
        "android topic:podcast-client",
        "android topic:image-viewer",
        "android topic:music-tag-editor",
        "android topic:audio-player",
        "android topic:ebook-reader-app",
        "android topic:music-editor",
        "android topic:drawing-app",
        "android topic:video-editor-app",
        "topic:android-tv",
        "android topic:dlna",
        "android topic:camera-app",
        "android topic:speech-to-text",
        "android topic:text-to-speech",
        "android topic:jellyfin",
        "android topic:subsonic",
        "android topic:navidrome",
        "android topic:audiobookshelf",
        "topic:mpv android",
        "android topic:comic-book-reader",
        "android topic:light-novel",
        "android topic:webtoon",
        "android topic:danmaku",
        "android topic:live-wallpaper",
        "android topic:audio-editor",
        "android topic:music-production",
        "android topic:drum-machine",
        "android topic:synthesizer",
        "android topic:piano-app",
        "android topic:sheet-music",
        "android topic:karaoke",
        "android topic:video-streaming",
        "android topic:live-streaming",
        "android topic:image-editor",
        "android topic:dj-app",
        "android topic:guitar-tuner",
        "android topic:chord",
        "android topic:music-theory",
        "android topic:beat-maker",
        "android topic:media-player",
        "android topic:photo-slideshow",
        "android topic:wallpaper-app",
        "android topic:screensaver",
        "android topic:video-player-app",
        "android topic:opds",
        "android topic:audiobook-player",
        "android topic:music-player-app",
        "android topic:photo-editor-app",
        "android topic:video-compressor",
        "android topic:image-compressor",
        "android topic:gif-maker",
        "android topic:subtitle-editor",
        "android topic:scrobbler",
        "android topic:meme-generator",
        "android topic:media-server",
        "android topic:streaming-app",
        "android topic:music-library",
        "android topic:playlist-manager",
        "android topic:album-art",
        "android topic:podcast-downloader",
        "android topic:ebook-library",
        "android topic:pdf-viewer-app",
        "android topic:image-gallery-app",
        "android topic:voice-changer",
        "android topic:music-streaming-app",
        "android topic:radio-app",
        "android topic:tv-player",
        "android topic:media-player-app",
        "android topic:image-viewer-app",
        "android topic:ebook-app",
        "android topic:comic-app",
        "android topic:manga-app",
        "android topic:audiobook-app",
        "android topic:lyrics-app",
        "android topic:audio-player-app",
        "android topic:radio-player",
        "android topic:iptv-player",
        "android topic:dlna-player",
        "android topic:upnp-player",
        "android topic:chromecast-app",
        "android topic:miracast",
        "android topic:image-editor-app",
        "android topic:video-cutter",
        "android topic:audio-editor-app",
        "android topic:podcast-player-app",
        "android topic:photo-gallery-app",
        "android topic:paint-app",
        "android topic:metronome-app",
        "android topic:tuner-app",
        "android topic:guitar-app",
        "android topic:equalizer-app",
        "android topic:subtitle-app",
        "android topic:anime-app",
        "android topic:sketch-app",
        "android topic:video-player-android",
        "android topic:comic-reader-app",
        "android topic:manga-reader-app",
        "android topic:news-reader-app",
        "android topic:rss-reader-app",
        "android topic:live-wallpaper-app",
        "android topic:icon-pack-app",
        "android topic:font-manager-app",
        "android topic:ringtone-maker-app",
        "android topic:screen-recorder-android",
        "android topic:karaoke-app",
        "android topic:gif-maker-app",
        "android topic:photo-collage-app",
        "android topic:drawing-app-android",
        "android topic:sheet-music-app",
        "android topic:drum-machine-app",
        "android topic:synthesizer-app",
        "android topic:audio-recorder-app",
        "android topic:screen-mirror-app",
        "android topic:cast-app-android",
        "android topic:gallery-app-android",
        "android topic:camera-app-android",
        "android topic:voice-recorder-app",
        "android topic:guitar-tuner-app",
        "android topic:novel-reader-app",
        "android topic:dictionary-app-android",
        "android topic:photo-manager-app",
        "android topic:radio-app-android",
        "android topic:book-reader-app",
        "android topic:soundboard-app",
        "android topic:podcast-player-android",
        "android topic:audio-player-android",
        "android topic:video-editor-android",
        "android topic:photo-gallery-android",
        "android topic:image-viewer-android",
        "android topic:ebook-app-android",
        "android topic:news-reader-android",
        "android topic:rss-reader-android",
        "android topic:metronome-android",
        "android topic:iptv-android",
        "android topic:music-player-android",
        "android topic:camera-android",
        "android topic:gallery-android",
        "android topic:reader-android",
        "android topic:comic-android",
        "android topic:manga-android",
        "android topic:streaming-android",
        "android topic:recorder-android",
        "android topic:editor-android",
        "android topic:drawing-android",
        "android topic:painting-android",
        "android topic:epub-reader-android",
        "android topic:manhwa-android",
        "android topic:fanfiction-android",
        "android topic:poetry-android",
        "android topic:quotes-android",
        "android topic:bible-android",
        "android topic:quran-android",
        "android topic:comic-reader-android",
        "android topic:webtoon-android",
        "android topic:audiobook-player-android",
        "android topic:podcatcher-android",
        "android topic:manga-downloader-android",
        "android topic:dlna-android",
        "android topic:upnp-android",
        "android topic:subsonic-android",
        "android topic:jellyfin-android",
        "android topic:music-composer-android",
        "android topic:audio-editor-android",
        "android topic:voice-recorder-android",
        "android topic:soundboard-android",
        "android topic:subtitle-editor-android",
        "android topic:gif-maker-android",
        "android topic:photo-collage-android",
        "android topic:ebook-library-android",
        "android topic:internet-radio-android",
        "android topic:music-streaming-android",
        "android topic:video-streaming-android",
        "android topic:live-tv-android",
        "android topic:radio-player-android",
        "android topic:karaoke-android",
        "android topic:guitar-tuner-android",
        "android topic:piano-app-android",
        "android topic:sheet-music-android",
        "android topic:novel-reader-android",
        "android topic:drum-machine-android",
        "android topic:synthesizer-android",
        "android topic:tuner-app-android",
        "android topic:chord-finder-android",
        "android topic:lyrics-app-android",
        "android topic:concert-finder-android",
        "android topic:movie-database-android",
        "android topic:tv-guide-android",
        "android topic:anime-tracker-android",
        "android topic:manga-reader-android",
        "android topic:pdf-reader-android",
        "android topic:djvu-reader-android",
        "android topic:fb2-reader-android",
        "android topic:chm-reader-android",
        "android topic:mobi-reader-android",
        "android topic:audiobook-library-android",
        "android topic:podcast-library-android",
        "android topic:radio-recorder-android",
        "android topic:metronome-app-android",
        "android topic:drum-pad-android",
        "android topic:beat-maker-android",
        "android topic:music-theory-android",
        "android topic:ear-training-android",
        "android topic:sight-reading-android",
        "android topic:tab-reader-android",
        "android topic:chord-chart-android",
        "android topic:ukulele-app-android",
        "android topic:guitar-tuner-app-android",
        "android topic:piano-keyboard-android",
        "android topic:violin-app-android",
        "android topic:flute-app-android",
        "android topic:harmonica-android",
        "android topic:accordion-app-android",
        "android topic:banjo-app-android",
        "android topic:cello-app-android",
        "android topic:trumpet-app-android",
        "android topic:bass-guitar-android",
        "android topic:saxophone-android",
        "android topic:clarinet-android",
        "android topic:oboe-android",
        "android topic:harp-android",
        "android topic:dulcimer-android",
        "android topic:ocarina-android",
        "android topic:kalimba-android",
        "android topic:mandolin-android",
        "android topic:banjo-android",
        "android topic:ukulele-tuner-android",
        "android topic:harmonica-app-android",
        "android topic:accordion-android",
        "android topic:bagpipes-android",
        "android topic:didgeridoo-android",
        "android topic:theremin-android",
        "android topic:synthesizer-app-android",
        "android topic:drum-machine-app-android",
        "android topic:violin-tuner-android",
        "android topic:cello-tuner-android",
        "android topic:flute-fingering-android",
        "android topic:clarinet-fingering-android",
        "android topic:trumpet-fingering-android",
        "android topic:trombone-positions-android",
        "android topic:step-sequencer-android",
        "android topic:loop-station-android",
        "android topic:vocal-remover-android",
        "android topic:saxophone-fingering-android",
        "android topic:oboe-fingering-android",
        "android topic:bassoon-fingering-android",
        "android topic:horn-fingering-android",
        "android topic:tuba-fingering-android",
        "android topic:banjo-tuner-android",
        "android topic:mandolin-tuner-android",
        "android topic:didgeridoo-tuner-android",
        "android topic:harmonica-tabs-android",
        "android topic:viola-tuner-android",
        "android topic:double-bass-tuner-android",
        "android topic:harp-tuner-android",
        "android topic:ukulele-tabs-android",
        "android topic:guitar-tabs-android",
        "android topic:bass-tabs-android",
        "android topic:piano-chords-android",
        "android topic:guitar-chords-android",
        "android topic:ukulele-chords-android",
        "android topic:dulcimer-tuner-android",
        "android topic:bouzouki-tuner-android",
        "android topic:fiddle-tuner-android",
        "android topic:viola-da-gamba-tuner-android",
        "android topic:flute-tuner-android",
        "android topic:clarinet-tuner-android",
        "android topic:trumpet-tuner-android",
        "android topic:saxophone-tuner-android",
        "android topic:harmonica-tuner-android",
        "android topic:oboe-tuner-android",
        "android topic:bassoon-tuner-android",
        "android topic:french-horn-tuner-android",
        "android topic:trombone-tuner-android",
        "android topic:tuba-tuner-android",
        "android topic:cornet-tuner-android",
        "android topic:recorder-tuner-android",
        "android topic:bagpipe-tuner-android",
        "android topic:euphonium-tuner-android",
        "android topic:english-horn-tuner-android",
        "android topic:bass-clarinet-tuner-android",
        "android topic:piccolo-tuner-android",
        "android topic:xylophone-tuner-android",
        "android topic:marimba-tuner-android",
        "android topic:vibraphone-tuner-android",
        "android topic:glockenspiel-tuner-android",
        "android topic:harpsichord-tuner-android",
        "android topic:accordion-tuner-android",
        "android topic:jaw-harp-tuner-android",
        "android topic:ocarina-tuner-android",
        "android topic:kalimba-tuner-android",
        "android topic:steel-drum-tuner-android",
        "android topic:handpan-tuner-android",
        "android topic:theremin-tuner-android",
        "android topic:melodica-tuner-android",
        "android topic:harmonium-tuner-android",
        "android topic:shruti-box-tuner-android",
        "android topic:balalaika-tuner-android",
        "android topic:domra-tuner-android",
        "android topic:hurdy-gurdy-tuner-android",
        "android topic:nyckelharpa-tuner-android",
        "android topic:shakuhachi-tuner-android",
        "android topic:koto-tuner-android",
        "android topic:erhu-tuner-android",
        "android topic:guzheng-tuner-android",
        "android topic:sitar-tuner-android",
        "android topic:tambura-tuner-android",
        "android topic:gusli-tuner-android",
        "android topic:kannel-tuner-android",
        "android topic:kokle-tuner-android",
        "android topic:jouhikko-tuner-android",
        "android topic:tagelharpa-tuner-android",
        "android topic:morin-khuur-tuner-android",
        "android topic:igil-tuner-android",
        "android topic:topshur-tuner-android",
        "android podcast player",
        "android ebook reader",
        "android comic reader",
        "android music player",
        "android video player",
        "android radio player",
        "android audiobook player",
        "android manga reader",
        "android rss reader",
        "android iptv player",
        "android subtitle editor",
        "android lyrics app",
        "android metronome app",
        "android guitar tuner",
        "android piano app",
        "android drawing app",
        "android photo editor",
        "android gallery app",
        "android ebook converter",
        "android podcast recorder",
        "android tv guide",
        "android movie database",
        "android music visualizer",
        "android karaoke app",
        "android drum machine",
        "android synthesizer app",
        "android midi controller",
        "android sheet music viewer",
        "android teleprompter app",
        "android streaming player",
        "android tuner app",
        "android chord finder",
        "android book tracker",
        "android ebook library",
        "android pdf annotator",
        "android epub reader app",
        "android news aggregator",
        "android podcast directory",
        "android music tag editor",
        "android album art finder",
        "android video trimmer",
        "android audio editor app",
        "android voice recorder pro",
        "android metronome tuner",
        "android drum pad app",
        "android piano keyboard app",
        "android lyrics finder",
        "android srt editor",
        "android gif creator",
        "android photo filters app",
        "android image resizer",
        "android ebook reader offline",
        "android comic reader app",
        "android manga reader offline",
        "android podcast player offline",
        "android radio player app",
        "android music visualizer app",
        "android equalizer app android",
        "android subtitle downloader",
        "android video compressor app",
        "android screen mirroring app",
        "android dlna player",
    ],
    "浏览器隐私": [
        "android topic:privacy",
        "android topic:browser",
        "android topic:password-manager",
        "android topic:authenticator",
        "android topic:vpn",
        "android topic:ad-blocker",
        "android topic:firewall",
        "android topic:web-browser",
        "android topic:totp",
        "android topic:encryption",
        "android topic:adblock",
        "android topic:private-browser",
        "android topic:tor-browser",
        "android topic:shadowsocks",
        "android topic:wireguard-client",
        "android topic:openvpn",
        "android topic:encrypted-chat",
        "android topic:encrypted-messaging",
        "android topic:secure-messaging",
        "android topic:two-factor",
        "android topic:pgp",
        "android topic:privacy-tools",
        "android topic:tracker-blocker",
        "android topic:secure-notes",
        "android topic:password-vault",
        "android topic:secure-chat",
        "android topic:private-dns",
        "android topic:vpn-client",
        "android topic:proxy-client",
        "android topic:secure-file-storage",
        "android topic:encrypted-notes",
        "android topic:matrix-client",
        "android topic:xmpp",
        "android topic:nostr",
        "android topic:bitcoin-wallet",
        "android topic:monero",
        "android topic:mesh-network",
        "android topic:ham-radio",
        "android topic:simplex",
        "android topic:briar",
        "android topic:delta-chat",
        "android topic:jami",
        "android topic:tox",
        "android topic:i2p",
        "android topic:age-encryption",
        "android topic:keepass",
        "android topic:passkeys",
        "android topic:webauthn",
        "android topic:socks5",
        "android topic:trojan-proxy",
        "android topic:hysteria",
        "android topic:tuic",
        "android topic:naiveproxy",
        "android topic:obfs4",
        "android topic:snowflake",
        "android topic:censorship-circumvention",
        "android topic:dpi-bypass",
        "android topic:domain-fronting",
        "android topic:dns-over-https",
        "android topic:dns-over-tls",
        "android topic:doh",
        "android topic:encrypted-dns",
        "android topic:firewall-app",
        "android topic:traffic-monitor",
        "android topic:data-usage",
        "android topic:permission-manager",
        "android topic:app-ops",
        "android topic:tracker",
        "android topic:authenticator-app",
        "android topic:vpn-app",
        "android topic:tor-app",
        "android topic:proxy-app",
        "android topic:encrypted-messenger",
        "android topic:secure-messenger",
        "android topic:dns-filter",
        "android topic:bookmark-manager",
        "android topic:read-later",
        "android topic:cookie-manager",
        "android topic:password-manager-app",
        "android topic:totp-app",
        "android topic:secure-browser",
        "android topic:private-vault",
        "android topic:encrypted-backup",
        "android topic:anonymous-chat",
        "android topic:onion-routing",
        "android topic:ip-lookup",
        "android topic:whois",
        "android topic:ssl-checker",
        "android topic:privacy-browser",
        "android topic:adblocker",
        "android topic:tracker-blocker-app",
        "android topic:encrypted-file",
        "android topic:secure-backup",
        "android topic:anonymous-browser",
        "android topic:ip-address",
        "android topic:network-privacy",
        "android topic:private-chat",
        "android topic:secret-notes",
        "android topic:otp-authenticator",
        "android topic:pgp-encryption",
        "android topic:gpg-app",
        "android topic:sftp-client",
        "android topic:webdav-client",
        "android topic:sync-app",
        "android topic:cloud-storage",
        "android topic:anti-tracking",
        "android topic:hosts-editor",
        "android topic:network-monitor",
        "android topic:ad-blocker-app",
        "android topic:tor-client",
        "android topic:dns-changer",
        "android topic:shadowsocks-client",
        "android topic:openvpn-client",
        "android topic:ipfs-app",
        "android topic:xmpp-client",
        "android topic:email-client-app",
        "android topic:download-manager-app",
        "android topic:cryptocurrency-wallet",
        "android topic:vpn-client-app",
        "android topic:proxy-client-app",
        "android topic:firewall-android",
        "android topic:password-vault-app",
        "android topic:authenticator-android",
        "android topic:secure-messenger-app",
        "android topic:private-browser-app",
        "android topic:tracker-blocker-android",
        "android topic:cookie-manager-app",
        "android topic:bookmark-manager-app",
        "android topic:wireguard-client-app",
        "android topic:ssh-client-app",
        "android topic:ftp-client-app",
        "android topic:irc-client-app",
        "android topic:matrix-client-app",
        "android topic:mastodon-client-app",
        "android topic:lemmy-client-app",
        "android topic:nostr-client-app",
        "android topic:bittorrent-client-app",
        "android topic:ip-scanner-app",
        "android topic:web-browser-app",
        "android topic:tor-client-app",
        "android topic:dns-changer-app",
        "android topic:hosts-editor-app",
        "android topic:permission-manager-app",
        "android topic:privacy-app-android",
        "android topic:encryption-app",
        "android topic:secure-notes-app",
        "android topic:xmpp-client-app",
        "android topic:rss-client-app",
        "android topic:password-manager-android",
        "android topic:vpn-android",
        "android topic:browser-android",
        "android topic:privacy-android",
        "android topic:encryption-android",
        "android topic:secure-chat-android",
        "android topic:matrix-client-android",
        "android topic:tor-android",
        "android topic:proxy-android",
        "android topic:dns-android",
        "android topic:chat-android",
        "android topic:messenger-android",
        "android topic:email-android",
        "android topic:mail-android",
        "android topic:antivirus-android",
        "android topic:otp-android",
        "android topic:totp-android",
        "android topic:passwords-android",
        "android topic:onion-service-android",
        "android topic:gpg-android",
        "android topic:openpgp-android",
        "android topic:veracrypt-android",
        "android topic:cryptomator-android",
        "android topic:bitwarden-android",
        "android topic:wireguard-android",
        "android topic:openvpn-android",
        "android topic:shadowsocks-android",
        "android topic:dns-changer-android",
        "android topic:wifi-analyzer-android",
        "android topic:adblock-android",
        "android topic:app-lock-android",
        "android topic:mastodon-client-android",
        "android topic:fediverse-client-android",
        "android topic:xmpp-client-android",
        "android topic:irc-client-android",
        "android topic:otp-authenticator-android",
        "android topic:v2ray-client-android",
        "android topic:ad-blocker-android",
        "android topic:network-firewall-android",
        "android topic:vpn-app-android",
        "android topic:proxy-client-android",
        "android topic:dns-filter-android",
        "android topic:privacy-browser-android",
        "android topic:secure-messenger-android",
        "android topic:private-browser-android",
        "android topic:delta-chat-android",
        "android topic:nostr-client-android",
        "android topic:bluesky-client-android",
        "android topic:lemmy-client-android",
        "android topic:peertube-client-android",
        "android topic:email-client-android",
        "android topic:calendar-sync-android",
        "android topic:shadowsocks-client-android",
        "android topic:wireguard-client-android",
        "android topic:openvpn-client-android",
        "android topic:tor-client-android",
        "android topic:i2p-client-android",
        "android topic:ipfs-client-android",
        "android topic:nostr-relay-android",
        "android topic:vpn-client-android",
        "android topic:firewall-app-android",
        "android topic:vault-app-android",
        "android topic:secure-folder-android",
        "android topic:hidden-apps-android",
        "android topic:anti-theft-android",
        "android topic:find-my-device-android",
        "android topic:password-vault-android",
        "android topic:authenticator-app-android",
        "android topic:totp-authenticator-android",
        "android topic:hardware-key-android",
        "android topic:secure-notes-android",
        "android topic:encrypted-chat-android",
        "android topic:private-dns-android",
        "android topic:dns-over-https-android",
        "android topic:onion-router-android",
        "android topic:vpn-tunnel-android",
        "android topic:cookie-manager-android",
        "android topic:metadata-remover-android",
        "android topic:file-shredder-android",
        "android topic:disk-encryption-android",
        "android topic:secure-delete-android",
        "android topic:anti-tracking-android",
        "android topic:password-generator-app-android",
        "android topic:totp-authenticator-app-android",
        "android topic:secure-notes-app-android",
        "android topic:encrypted-messenger-android",
        "android topic:anonymous-browser-android",
        "android topic:tracker-blocker-app-android",
        "android topic:ad-blocker-app-android",
        "android topic:dns-filter-app-android",
        "android topic:ssb-client-android",
        "android topic:briar-client-android",
        "android topic:session-messenger-android",
        "android topic:simplex-chat-android",
        "android topic:signal-client-android",
        "android topic:wire-messenger-android",
        "android topic:threema-client-android",
        "android topic:element-client-android",
        "android topic:fluffy-chat-android",
        "android topic:nheko-client-android",
        "android topic:schildichat-android",
        "android topic:conversations-client-android",
        "android topic:blabber-client-android",
        "android topic:cheogram-client-android",
        "android topic:snikket-client-android",
        "android topic:quicksy-client-android",
        "android topic:monocles-chat-android",
        "android topic:deltachat-client-android",
        "android topic:jami-client-android",
        "android topic:tox-client-android",
        "android topic:retroshare-client-android",
        "android topic:cwtch-client-android",
        "android topic:yaxim-client-android",
        "android topic:pidgin-client-android",
        "android topic:quicksy2-client-android",
        "android topic:monocles-browser-android",
        "android topic:icecat-browser-android",
        "android topic:duckduckgo-browser-android",
        "android topic:brave-browser-android",
        "android topic:vivaldi-browser-android",
        "android topic:tor-browser-android",
        "android topic:orbot-client-android",
        "android topic:librewolf-browser-android",
        "android topic:waterfox-browser-android",
        "android topic:falkon-browser-android",
        "android topic:midori-browser-android",
        "android topic:epiphany-browser-android",
        "android topic:qutebrowser-android",
        "android topic:nyxt-browser-android",
        "android topic:lagrange-browser-android",
        "android topic:palemoon-browser-android",
        "android topic:seamonkey-browser-android",
        "android topic:konqueror-browser-android",
        "android topic:netsurf-browser-android",
        "android topic:dillo-browser-android",
        "android topic:links-browser-android",
        "android topic:w3m-browser-android",
        "android topic:lynx-browser-android",
        "android topic:floorp-browser-android",
        "android topic:zen-browser-android",
        "android topic:arc-browser-android",
        "android topic:sigmaos-browser-android",
        "android topic:sidekick-browser-android",
        "android topic:wavebox-browser-android",
        "android topic:rambox-browser-android",
        "android topic:ferdium-browser-android",
        "android topic:luakit-browser-android",
        "android topic:vimb-browser-android",
        "android topic:surf-browser-android",
        "android topic:uzbl-browser-android",
        "android topic:otter-browser-android",
        "android topic:dooble-browser-android",
        "android topic:pale-moon-browser-android",
        "android topic:basilisk-browser-android",
        "android topic:min-browser-android",
        "android topic:qutebrowser-browser-android",
        "android topic:badwolf-browser-android",
        "android topic:station-browser-android",
        "android topic:ferdi-browser-android",
        "android topic:franz-browser-android",
        "android topic:caprine-browser-android",
        "android topic:servo-browser-android",
        "android web browser",
        "android password manager",
        "android vpn client",
        "android ad blocker",
        "android private browser",
        "android tor client",
        "android authenticator app",
        "android encrypted messenger",
        "android tor browser",
        "android firewall app",
        "android hosts blocker",
        "android dns changer",
        "android secure notes",
        "android pgp mail",
        "android file encryption",
        "android app locker",
        "android proxy client",
        "android password generator",
        "android totp app",
        "android secure messenger",
        "android anonymous browser",
        "android tracker blocker",
        "android permission manager",
        "android clipboard cleaner",
        "android exif remover",
        "android metadata remover",
        "android encrypted backup",
        "android privacy browser",
        "android cookie manager",
        "android i2p client",
        "android shadowsocks client",
        "android wireguard client",
        "android openvpn client",
        "android dns over https",
        "android private dns",
        "android app permission viewer",
        "android onion browser",
        "android firewall no root",
        "android password vault",
        "android totp authenticator",
        "android encrypted diary",
        "android secure chat app",
        "android tracker blocking",
        "android cookie blocker",
        "android user agent changer",
        "android dns switcher",
        "android private browser app",
        "android ad blocker browser",
        "android vpn client app",
        "android wireguard vpn client",
        "android openvpn client app",
        "android ssh client app",
        "android ftp client app",
        "android webdav client",
        "android rss reader privacy",
        "android matrix chat client",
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
        "android topic:habit-tracker",
        "android topic:expense-tracker",
        "android topic:budget",
        "android topic:meditation-app",
        "android topic:cookbook",
        "android topic:flashcard",
        "android topic:translator",
        "android topic:habit",
        "android topic:journal",
        "android topic:diary",
        "android topic:public-transport-app",
        "android topic:train",
        "android topic:bus",
        "android topic:subway",
        "android topic:calorie-counter",
        "android topic:medication-reminder",
        "android topic:alarm-clock",
        "android topic:stopwatch",
        "android topic:todo-list",
        "android topic:public-transit",
        "android topic:step-counter",
        "android topic:shopping-app",
        "android topic:transit-app",
        "android topic:health-tracker",
        "android topic:recipe-app",
        "android topic:workout-app",
        "android topic:smart-home",
        "android topic:fitness-tracker",
        "android topic:cooking",
        "android topic:grocery-list",
        "android topic:budget-app",
        "android topic:flashlight",
        "android topic:compass",
        "android topic:pedometer",
        "android topic:yoga",
        "android topic:running",
        "android topic:cycling",
        "android topic:bird-watching",
        "android topic:astronomy",
        "android topic:stargazing",
        "android topic:plant-identification",
        "android topic:openstreetmap",
        "android topic:osm",
        "android topic:gps-tracker",
        "android topic:geocaching",
        "android topic:period-tracker",
        "android topic:baby-tracker",
        "android topic:pet-care",
        "android topic:gardening",
        "android topic:hiking",
        "android topic:camping",
        "android topic:fishing",
        "android topic:weather-radar",
        "android topic:earthquake",
        "android topic:air-quality",
        "android topic:moon-phase",
        "android topic:vocabulary",
        "android topic:kanji",
        "android topic:chinese-learning",
        "android topic:math-practice",
        "android topic:science-app",
        "android topic:geography-quiz",
        "android topic:history-app",
        "android topic:exam-prep",
        "android topic:homework",
        "android topic:typing-tutor",
        "android topic:education-app",
        "android topic:meal-planner",
        "android topic:fasting",
        "android topic:blood-pressure",
        "android topic:glucose",
        "android topic:symptom-tracker",
        "android topic:mental-health",
        "android topic:mood-tracker",
        "android topic:gratitude",
        "android topic:pomodoro",
        "android topic:focus-timer",
        "android topic:grocery",
        "android topic:hydration-tracker",
        "android topic:weight-tracker",
        "android topic:dream-journal",
        "android topic:time-tracker",
        "android topic:screen-time",
        "android topic:reading-tracker",
        "android topic:book-tracker",
        "android topic:movie-tracker",
        "android topic:inventory-app",
        "android topic:expiry-tracker",
        "android topic:warranty-tracker",
        "android topic:calorie-tracker",
        "android topic:water-tracker",
        "android topic:workout-tracker",
        "android topic:pill-reminder",
        "android topic:plant-tracker",
        "android topic:pet-tracker",
        "android topic:car-maintenance",
        "android topic:fuel-tracker",
        "android topic:parking-app",
        "android topic:packing-list",
        "android topic:gift-planner",
        "android topic:habit-tracker-app",
        "android topic:expense-manager",
        "android topic:shopping-list-app",
        "android topic:recipe-manager",
        "android topic:weather-forecast",
        "android topic:fitness-app",
        "android topic:health-app",
        "android topic:sleep-app",
        "android topic:meditation-timer",
        "android topic:water-reminder-app",
        "android topic:step-tracker",
        "android topic:meal-planning",
        "android topic:habit-builder",
        "android topic:goal-tracker",
        "android topic:time-tracker-app",
        "android topic:pomodoro-timer",
        "android topic:sleep-tracker-app",
        "android topic:mood-journal",
        "android topic:gratitude-journal",
        "android topic:pregnancy-tracker",
        "android topic:garden-planner",
        "android topic:home-inventory",
        "android topic:expense-tracker-app",
        "android topic:reminder-app",
        "android topic:note-taking-app",
        "android topic:journal-app",
        "android topic:running-tracker",
        "android topic:cycling-tracker",
        "android topic:task-manager-app",
        "android topic:navigation-app",
        "android topic:flashcard-app",
        "android topic:dictionary-app",
        "android topic:translator-app",
        "android topic:weather-app-android",
        "android topic:calendar-app-android",
        "android topic:alarm-clock-app",
        "android topic:shopping-list-android",
        "android topic:recipe-app-android",
        "android topic:fitness-tracker-app",
        "android topic:water-reminder-android",
        "android topic:medication-reminder-app",
        "android topic:baby-tracker-app",
        "android topic:pet-care-app",
        "android topic:plant-care-app",
        "android topic:pantry-app",
        "android topic:fridge-inventory-app",
        "android topic:chore-chart-app",
        "android topic:allowance-tracker-app",
        "android topic:gift-list-app",
        "android topic:packing-checklist-app",
        "android topic:travel-planner-app",
        "android topic:trip-planner-app",
        "android topic:public-transit-app",
        "android topic:bus-timetable-app",
        "android topic:train-timetable-app",
        "android topic:todo-list-app",
        "android topic:budget-app-android",
        "android topic:step-counter-app",
        "android topic:pomodoro-app",
        "android topic:flashlight-app-android",
        "android topic:compass-app-android",
        "android topic:timer-app-android",
        "android topic:world-clock-app",
        "android topic:unit-converter-app",
        "android topic:currency-converter-app",
        "android topic:grocery-list-app",
        "android topic:habit-android",
        "android topic:expense-android",
        "android topic:fitness-android",
        "android topic:sleep-android",
        "android topic:weather-android",
        "android topic:calendar-android",
        "android topic:notes-android",
        "android topic:todo-android",
        "android topic:alarm-android",
        "android topic:calculator-android",
        "android topic:finance-android",
        "android topic:budget-android",
        "android topic:shopping-android",
        "android topic:recipe-android",
        "android topic:cooking-android",
        "android topic:travel-android",
        "android topic:map-android",
        "android topic:navigation-android",
        "android topic:health-android",
        "android topic:medical-android",
        "android topic:diary-android",
        "android topic:journal-android",
        "android topic:flashcard-android",
        "android topic:language-android",
        "android topic:astrology-android",
        "android topic:tarot-android",
        "android topic:horoscope-android",
        "android topic:pregnancy-android",
        "android topic:garden-android",
        "android topic:planner-android",
        "android topic:wedding-planner-android",
        "android topic:checklist-android",
        "android topic:inventory-android",
        "android topic:invoice-android",
        "android topic:prayer-times-android",
        "android topic:ramadan-android",
        "android topic:intermittent-fasting-android",
        "android topic:heart-rate-android",
        "android topic:meditation-android",
        "android topic:breathing-android",
        "android topic:sleep-tracker-android",
        "android topic:step-counter-android",
        "android topic:workout-android",
        "android topic:running-android",
        "android topic:cycling-android",
        "android topic:yoga-app-android",
        "android topic:meal-planner-android",
        "android topic:calorie-counter-android",
        "android topic:habit-tracker-android",
        "android topic:mood-tracker-android",
        "android topic:period-tracker-android",
        "android topic:rain-radar-android",
        "android topic:journal-app-android",
        "android topic:diary-app-android",
        "android topic:focus-timer-android",
        "android topic:running-tracker-android",
        "android topic:cycling-tracker-android",
        "android topic:gps-tracker-android",
        "android topic:meditation-app-android",
        "android topic:recipe-manager-android",
        "android topic:grocery-list-android",
        "android topic:pill-reminder-android",
        "android topic:medication-reminder-android",
        "android topic:astronomy-app-android",
        "android topic:offline-maps-android",
        "android topic:flashcard-app-android",
        "android topic:astronomy-android",
        "android topic:star-map-android",
        "android topic:bird-identification-android",
        "android topic:plant-identification-android",
        "android topic:first-aid-android",
        "android topic:emergency-alert-android",
        "android topic:earthquake-alert-android",
        "android topic:air-quality-android",
        "android topic:pollen-forecast-android",
        "android topic:tide-chart-android",
        "android topic:moon-phase-android",
        "android topic:sunrise-sunset-android",
        "android topic:public-transit-android",
        "android topic:train-timetable-android",
        "android topic:dream-journal-android",
        "android topic:hydration-tracker-android",
        "android topic:pedometer-android",
        "android topic:nutrition-tracker-android",
        "android topic:weight-tracker-android",
        "android topic:blood-pressure-android",
        "android topic:cycle-tracker-android",
        "android topic:baby-tracker-android",
        "android topic:pet-care-android",
        "android topic:plant-care-android",
        "android topic:home-inventory-android",
        "android topic:budget-planner-android",
        "android topic:shared-expenses-android",
        "android topic:habit-builder-android",
        "android topic:macro-tracker-android",
        "android topic:fasting-tracker-android",
        "android topic:glucose-tracker-android",
        "android topic:insulin-tracker-android",
        "android topic:migraine-diary-android",
        "android topic:pain-diary-android",
        "android topic:symptom-tracker-android",
        "android topic:vaccine-record-android",
        "android topic:health-record-android",
        "android topic:pill-organizer-android",
        "android topic:vitamin-tracker-android",
        "android topic:supplement-tracker-android",
        "android topic:allergy-tracker-android",
        "android topic:asthma-tracker-android",
        "android topic:stargazing-android",
        "android topic:telescope-app-android",
        "android topic:sun-tracker-android",
        "android topic:weather-radar-android",
        "android topic:rain-alert-android",
        "android topic:storm-tracker-android",
        "android topic:wildfire-tracker-android",
        "android topic:uv-index-android",
        "android topic:altimeter-android",
        "android topic:barometer-app-android",
        "android topic:hygrometer-android",
        "android topic:anemometer-android",
        "android topic:rain-gauge-android",
        "android topic:snow-report-android",
        "android topic:bird-guide-android",
        "android topic:plant-guide-android",
        "android topic:mushroom-guide-android",
        "android topic:tree-guide-android",
        "android topic:rock-identification-android",
        "android topic:gemstone-guide-android",
        "android topic:fossil-guide-android",
        "android topic:constellation-android",
        "android topic:moon-calendar-android",
        "android topic:tide-table-android",
        "android topic:fishing-forecast-android",
        "android topic:hunting-guide-android",
        "android topic:camping-guide-android",
        "android topic:hiking-trail-android",
        "android topic:rain-alarm-android",
        "android topic:planet-tracker-android",
        "android topic:volcano-monitor-android",
        "android topic:flood-warning-android",
        "android topic:heat-index-android",
        "android topic:wind-forecast-android",
        "android topic:pollen-count-android",
        "android topic:mold-forecast-android",
        "android topic:drought-monitor-android",
        "android topic:river-level-android",
        "android topic:snow-depth-android",
        "android topic:ski-conditions-android",
        "android topic:surf-forecast-android",
        "android topic:sailing-weather-android",
        "android topic:air-quality-app-android",
        "android topic:uv-index-app-android",
        "android topic:earthquake-alert-app-android",
        "android topic:tsunami-warning-android",
        "android topic:hurricane-tracker-android",
        "android topic:tornado-alert-android",
        "android topic:wildfire-monitor-android",
        "android topic:lightning-tracker-android",
        "android topic:aurora-forecast-android",
        "android topic:tide-forecast-android",
        "android topic:moon-phase-app-android",
        "android topic:sunrise-sunset-app-android",
        "android topic:stargazing-app-android",
        "android topic:constellation-map-android",
        "android topic:track-identification-android",
        "android topic:scat-identification-android",
        "android topic:nest-identification-android",
        "android topic:egg-identification-android",
        "android topic:butterfly-identification-android",
        "android topic:moth-identification-android",
        "android topic:bee-identification-android",
        "android topic:ant-identification-android",
        "android topic:spider-identification-android",
        "android topic:snake-identification-android",
        "android topic:frog-identification-android",
        "android topic:turtle-identification-android",
        "android topic:shark-identification-android",
        "android topic:whale-identification-android",
        "android topic:dolphin-identification-android",
        "android topic:octopus-identification-android",
        "android topic:jellyfish-identification-android",
        "android topic:seahorse-identification-android",
        "android topic:penguin-identification-android",
        "android topic:owl-identification-android",
        "android topic:eagle-identification-android",
        "android topic:fox-identification-android",
        "android topic:wolf-identification-android",
        "android topic:bear-identification-android",
        "android topic:deer-identification-android",
        "android topic:bat-identification-android",
        "android topic:coral-identification-android",
        "android topic:seashell-identification-android",
        "android topic:crab-identification-android",
        "android topic:lobster-identification-android",
        "android topic:shrimp-identification-android",
        "android topic:snail-identification-android",
        "android topic:beetle-identification-android",
        "android topic:dragonfly-identification-android",
        "android topic:ladybug-identification-android",
        "android topic:grasshopper-identification-android",
        "android topic:cricket-identification-android",
        "android topic:cicada-identification-android",
        "android topic:firefly-identification-android",
        "android topic:earthworm-identification-android",
        "android topic:mushroom-identification-android",
        "android topic:lichen-identification-android",
        "android topic:aphid-identification-android",
        "android topic:hornet-identification-android",
        "android topic:wasp-identification-android",
        "android topic:tick-identification-android",
        "android topic:scorpion-identification-android",
        "android topic:centipede-identification-android",
        "android topic:millipede-identification-android",
        "android topic:woodlouse-identification-android",
        "android topic:earwig-identification-android",
        "android topic:mantis-identification-android",
        "android topic:stick-insect-identification-android",
        "android topic:leaf-insect-identification-android",
        "android topic:termite-identification-android",
        "android topic:flea-identification-android",
        "android topic:slug-identification-android",
        "android topic:leech-identification-android",
        "android topic:starfish-identification-android",
        "android topic:sea-urchin-identification-android",
        "android topic:squid-identification-android",
        "android topic:anemone-identification-android",
        "android topic:planarian-identification-android",
        "android topic:rotifer-identification-android",
        "android topic:tardigrade-identification-android",
        "android topic:nematode-identification-android",
        "android topic:flatworm-identification-android",
        "android topic:tapeworm-identification-android",
        "android topic:fluke-identification-android",
        "android topic:barnacle-identification-android",
        "android topic:sponge-identification-android",
        "android topic:mussel-identification-android",
        "android topic:oyster-identification-android",
        "android topic:clam-identification-android",
        "android topic:plankton-identification-android",
        "android topic:krill-identification-android",
        "android topic:sea-cucumber-identification-android",
        "android topic:cuttlefish-identification-android",
        "android topic:nautilus-identification-android",
        "android topic:limpet-identification-android",
        "android topic:abalone-identification-android",
        "android topic:scallop-identification-android",
        "android topic:isopod-identification-android",
        "android topic:copepod-identification-android",
        "android topic:katydid-identification-android",
        "android topic:damselfly-identification-android",
        "android topic:glowworm-identification-android",
        "android topic:locust-identification-android",
        "android topic:mole-cricket-identification-android",
        "android topic:orchid-mantis-identification-android",
        "android topic:phasmid-identification-android",
        "android topic:webspinner-identification-android",
        "android topic:silverfish-identification-android",
        "android topic:booklouse-identification-android",
        "android topic:scale-insect-identification-android",
        "android topic:rove-longhorn-beetle-identification-android",
        "android topic:longhorn-beetle-identification-android",
        "android topic:weevil-identification-android",
        "android topic:zorapteran-identification-android",
        "android topic:stonefly-identification-android",
        "android topic:caddisfly-identification-android",
        "android topic:mayfly-identification-android",
        "android topic:alderfly-identification-android",
        "android topic:snakefly-identification-android",
        "android topic:scorpionfly-identification-android",
        "android topic:mantisfly-identification-android",
        "android topic:antlion-identification-android",
        "android topic:lacewing-identification-android",
        "android topic:damsel-bug-identification-android",
        "android topic:assassin-bug-identification-android",
        "android topic:leafhopper-identification-android",
        "android topic:planthopper-identification-android",
        "android topic:thrips-identification-android",
        "android topic:whitefly-identification-android",
        "android topic:mealybug-identification-android",
        "android topic:springtail-identification-android",
        "android topic:cockroach-identification-android",
        "android topic:barklouse-identification-android",
        "android topic:dobsonfly-identification-android",
        "android topic:treehopper-identification-android",
        "android topic:spittlebug-identification-android",
        "android topic:velvet-ant-identification-android",
        "android topic:tarantula-hawk-identification-android",
        "android topic:cicada-killer-identification-android",
        "android topic:firebrat-identification-android",
        "android topic:jumping-spider-identification-android",
        "android weather app",
        "android habit tracker",
        "android expense tracker",
        "android recipe app",
        "android workout tracker",
        "android meditation app",
        "android sleep tracker",
        "android plant identifier",
        "android bird identifier",
        "android star map",
        "android flashlight app",
        "android compass app",
        "android barcode scanner",
        "android qr scanner",
        "android shopping list",
        "android todo list app",
        "android journal app",
        "android mood tracker",
        "android water reminder",
        "android step counter",
        "android calorie counter",
        "android blood pressure log",
        "android medication reminder",
        "android baby tracker",
        "android pet care app",
        "android garden planner",
        "android fishing app",
        "android hiking trails app",
        "android weather widget",
        "android earthquake alert",
        "android tide chart app",
        "android star map app",
        "android alarm clock app",
        "android budget planner",
        "android cooking timer",
        "android packing list app",
        "android travel planner",
        "android parking finder",
        "android public transit app",
        "android running tracker",
        "android recipe manager",
        "android grocery list",
        "android plant care app",
        "android period tracker app",
        "android glucose log",
        "android workout logger",
        "android yoga app",
        "android meditation timer",
        "android breathing exercise",
        "android dream journal",
        "android gratitude journal",
        "android kanban board",
        "android habit builder",
        "android expense manager",
        "android budget tracker app",
        "android water intake tracker",
        "android sleep cycle tracker",
        "android step tracker app",
        "android calorie tracker app",
        "android grocery planner",
        "android task manager app",
        "android notes app offline",
        "android journal app offline",
        "android mood diary",
        "android weather widget app",
        "android alarm clock offline",
        "android pomodoro timer app",
        "android workout tracker app",
        "android pill reminder app",
        "android shopping list app",
        "android travel packing app",
        "android plant watering app",
        "android pet care tracker",
        "android car maintenance log",
        "android fuel tracker app",
        "android period tracker offline",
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
        "android topic:clipboard",
        "android topic:automation",
        "android topic:converter",
        "android topic:text-recognition",
        "android topic:pdf-editor",
        "android topic:virtual-machine",
        "android topic:file-browser",
        "android topic:app-manager",
        "android topic:package-manager",
        "android topic:adb",
        "android topic:logcat",
        "android topic:screen-capture",
        "android topic:archive-manager",
        "android topic:batch-rename",
        "android topic:file-sync",
        "android topic:notes-app",
        "android topic:code-editor-app",
        "android topic:backup-app",
        "android topic:automation-app",
        "android topic:ftp-client",
        "android topic:ssh-client",
        "android topic:syncthing",
        "android topic:nextcloud",
        "android topic:terminal-emulator",
        "android topic:code-editor",
        "android topic:download-manager",
        "android topic:torrent-client",
        "android topic:input-method",
        "android topic:tasker",
        "android topic:bluetooth",
        "android topic:nfc",
        "android topic:usb",
        "android topic:serial-terminal",
        "android topic:termux",
        "android topic:proot",
        "android topic:linux-on-android",
        "android topic:qemu",
        "android topic:wine",
        "android topic:apk-editor",
        "android topic:decompiler",
        "android topic:network-scanner",
        "android topic:wifi-analyzer",
        "android topic:speed-test",
        "android topic:traceroute",
        "android topic:port-scanner",
        "android topic:file-encryption",
        "android topic:disk-usage",
        "android topic:storage-analyzer",
        "android topic:battery-monitor",
        "android topic:cpu-monitor",
        "android topic:sensor-app",
        "android topic:gyroscope",
        "android topic:accelerometer",
        "android topic:magnetometer",
        "android topic:barometer",
        "android topic:lux-meter",
        "android topic:sound-meter",
        "android topic:hex-editor",
        "android topic:json-editor",
        "android topic:regex",
        "android topic:color-picker",
        "android topic:qr-generator",
        "android topic:nfc-tools",
        "android topic:bluetooth-scanner",
        "android topic:wifi-qr",
        "android topic:screen-dimmer",
        "android topic:blue-light-filter",
        "android topic:volume-booster",
        "android topic:equalizer",
        "android topic:terminal-app",
        "android topic:text-editor-app",
        "android topic:calculator-app",
        "android topic:app-launcher",
        "android topic:keyboard-app",
        "android topic:downloader-app",
        "android topic:font-manager",
        "android topic:notification-manager",
        "android topic:auto-clicker",
        "android topic:altimeter",
        "android topic:spirit-level",
        "android topic:magnifier",
        "android topic:device-info",
        "android topic:hardware-info",
        "android topic:benchmark-app",
        "android topic:qr-scanner-app",
        "android topic:barcode-app",
        "android topic:wifi-password",
        "android topic:hotspot-app",
        "android topic:screen-brightness",
        "android topic:night-mode-app",
        "android topic:volume-control",
        "android topic:ringtone-app",
        "android topic:camera-filter",
        "android topic:file-manager-app",
        "android topic:system-info",
        "android topic:battery-app",
        "android topic:storage-manager",
        "android topic:clipboard-app",
        "android topic:screenshot-app",
        "android topic:qr-code-scanner",
        "android topic:barcode-scanner-app",
        "android topic:wifi-scanner",
        "android topic:bluetooth-app",
        "android topic:sensor-monitor",
        "android topic:device-manager",
        "android topic:zip-extractor",
        "android topic:pdf-tools",
        "android topic:audio-converter",
        "android topic:currency-converter",
        "android topic:qr-generator-app",
        "android topic:bluetooth-scanner-app",
        "android topic:usb-tools",
        "android topic:ram-monitor",
        "android topic:disk-analyzer",
        "android topic:app-backup",
        "android topic:apk-manager",
        "android topic:package-manager-app",
        "android topic:converter-app",
        "android topic:flashlight-app",
        "android topic:compass-app",
        "android topic:clock-app",
        "android topic:stopwatch-app",
        "android topic:timer-app",
        "android topic:file-explorer-app",
        "android topic:pdf-reader-app",
        "android topic:ocr-app",
        "android topic:launcher-app",
        "android topic:system-monitor-app",
        "android topic:battery-monitor-app",
        "android topic:calculator-app-android",
        "android topic:qr-scanner-android",
        "android topic:barcode-scanner-android",
        "android topic:wifi-analyzer-app",
        "android topic:bluetooth-manager-app",
        "android topic:storage-analyzer-app",
        "android topic:app-locker-app",
        "android topic:clipboard-manager-app",
        "android topic:text-editor-app-android",
        "android topic:markdown-editor-app",
        "android topic:terminal-emulator-app",
        "android topic:root-manager-app",
        "android topic:speed-test-app",
        "android topic:ping-tool-app",
        "android topic:port-scanner-app",
        "android topic:mac-address-app",
        "android topic:sensor-toolbox-app",
        "android topic:ruler-app-android",
        "android topic:protractor-app",
        "android topic:decibel-meter-app",
        "android topic:lux-meter-app",
        "android topic:altitude-meter-app",
        "android topic:gps-toolbox-app",
        "android topic:coordinates-app",
        "android topic:app-manager-app",
        "android topic:backup-app-android",
        "android topic:launcher-app-android",
        "android topic:keyboard-app-android",
        "android topic:input-method-app",
        "android topic:device-info-app",
        "android topic:cpu-monitor-app",
        "android topic:network-monitor-app",
        "android topic:data-usage-app",
        "android topic:automation-app-android",
        "android topic:volume-control-app",
        "android topic:brightness-app",
        "android topic:terminal-android",
        "android topic:ftp-android",
        "android topic:ssh-android",
        "android topic:qr-android",
        "android topic:barcode-android",
        "android topic:clipboard-android",
        "android topic:download-android",
        "android topic:archive-android",
        "android topic:backup-android",
        "android topic:launcher-android",
        "android topic:keyboard-android",
        "android topic:widget-android",
        "android topic:automation-android",
        "android topic:file-manager-android",
        "android topic:notes-app-android",
        "android topic:clock-android",
        "android topic:converter-android",
        "android topic:scanner-android",
        "android topic:pdf-android",
        "android topic:document-android",
        "android topic:office-android",
        "android topic:emulator-android",
        "android topic:gamepad-android",
        "android topic:wallpaper-android",
        "android topic:icon-pack-android",
        "android topic:font-android",
        "android topic:markdown-android",
        "android topic:whiteboard-android",
        "android topic:mind-map-android",
        "android topic:flowchart-android",
        "android topic:diagram-android",
        "android topic:sticky-notes-android",
        "android topic:memo-android",
        "android topic:note-app-android",
        "android topic:journaling-app-android",
        "android topic:signature-android",
        "android topic:business-card-android",
        "android topic:receipt-scanner-android",
        "android topic:expense-splitter-android",
        "android topic:bill-splitter-android",
        "android topic:asset-tracker-android",
        "android topic:text-editor-android",
        "android topic:screenshot-android",
        "android topic:todo-list-android",
        "android topic:pomodoro-android",
        "android topic:battery-monitor-android",
        "android topic:pdf-editor-android",
        "android topic:storage-analyzer-android",
        "android topic:hex-editor-android",
        "android topic:log-viewer-android",
        "android topic:process-monitor-android",
        "android topic:cpu-monitor-android",
        "android topic:gpu-monitor-android",
        "android topic:sensor-test-android",
        "android topic:nfc-tools-android",
        "android topic:bluetooth-scanner-android",
        "android topic:usb-tools-android",
        "android topic:adb-tools-android",
        "android topic:logcat-android",
        "android topic:dpi-calculator-android",
        "android topic:screen-test-android",
        "android topic:touch-test-android",
        "android topic:font-manager-android",
        "android topic:theme-engine-android",
        "android topic:wallpaper-app-android",
        "android topic:widget-app-android",
        "android topic:task-automation-android",
        "android topic:macro-app-android",
        "android topic:screen-capture-android",
        "android topic:voice-changer-android",
        "android topic:pdf-scanner-android",
        "android topic:qr-generator-android",
        "android topic:barcode-generator-android",
        "android topic:wifi-scanner-android",
        "android topic:network-scanner-android",
        "android topic:port-scanner-android",
        "android topic:hex-viewer-android",
        "android topic:binary-viewer-android",
        "android topic:sqlite-viewer-android",
        "android topic:json-viewer-android",
        "android topic:xml-viewer-android",
        "android topic:yaml-editor-android",
        "android topic:toml-editor-android",
        "android topic:ini-editor-android",
        "android topic:csv-editor-android",
        "android topic:crash-logger-android",
        "android topic:bug-reporter-android",
        "android topic:screen-mirror-android",
        "android topic:cast-receiver-android",
        "android topic:dlna-client-android",
        "android topic:morse-code-android",
        "android topic:braille-translator-android",
        "android topic:sign-language-android",
        "android topic:semaphore-code-android",
        "android topic:flag-signals-android",
        "android topic:nautical-flags-android",
        "android topic:aviation-alphabet-android",
        "android topic:phonetic-alphabet-android",
        "android topic:binary-converter-android",
        "android topic:hex-converter-android",
        "android topic:octal-converter-android",
        "android topic:roman-numerals-android",
        "android topic:number-base-android",
        "android topic:ascii-table-android",
        "android topic:apk-installer-android",
        "android topic:flashlight-android",
        "android topic:compass-android",
        "android topic:level-tool-android",
        "android topic:unit-converter-android",
        "android topic:file-sync-android",
        "android topic:speed-test-android",
        "android topic:root-explorer-android",
        "android topic:archive-manager-android",
        "android topic:document-scanner-android",
        "android topic:ocr-app-android",
        "android topic:markdown-editor-android",
        "android topic:task-manager-android",
        "android topic:unit-converter-app-android",
        "android topic:currency-converter-android",
        "android topic:ssh-client-android",
        "android topic:git-client-android",
        "android topic:clipboard-manager-android",
        "android topic:gesture-app-android",
        "android topic:apk-extractor-android",
        "android topic:storage-analyzer-app-android",
        "android topic:measure-converter-android",
        "android topic:currency-converter-app-android",
        "android topic:tip-calculator-android",
        "android topic:loan-calculator-android",
        "android topic:bmi-calculator-android",
        "android topic:scientific-calculator-android",
        "android topic:graphing-calculator-android",
        "android topic:fraction-calculator-android",
        "android topic:percentage-calculator-android",
        "android topic:date-calculator-android",
        "android topic:age-calculator-android",
        "android topic:password-generator-android",
        "android topic:qr-code-scanner-android",
        "android topic:barcode-reader-android",
        "android topic:color-picker-android",
        "android topic:magnifier-android",
        "android topic:stopwatch-android",
        "android topic:interval-timer-android",
        "android topic:pomodoro-timer-android",
        "android topic:battery-monitor-app-android",
        "android topic:cpu-monitor-app-android",
        "android topic:ram-monitor-android",
        "android topic:network-monitor-android",
        "android topic:data-usage-android",
        "android topic:app-manager-android",
        "android topic:package-manager-android",
        "android topic:permission-manager-android",
        "android topic:autostart-manager-android",
        "android topic:qr-code-generator-android",
        "android topic:unit-converter-clone-android",
        "android topic:currency-converter-clone-android",
        "android topic:flashlight-app-app-android",
        "android topic:compass-app-app-android",
        "android topic:level-tool-app-android",
        "android topic:ruler-app-app-android",
        "android topic:protractor-android",
        "android topic:decibel-meter-android",
        "android topic:lux-meter-android",
        "android topic:barcode-generator-app-android",
        "android topic:nfc-reader-android",
        "android topic:bluetooth-scanner-app-android",
        "android topic:wifi-analyzer-app-android",
        "android topic:rsync-client-android",
        "android topic:rclone-client-android",
        "android topic:syncthing-client-android",
        "android topic:resilio-client-android",
        "android topic:ipfs-node-android",
        "android topic:bitcoin-wallet-android",
        "android topic:ethereum-wallet-android",
        "android topic:monero-wallet-android",
        "android topic:lightning-wallet-android",
        "android topic:pixelfed-client-android",
        "android topic:pleroma-client-android",
        "android topic:misskey-client-android",
        "android topic:akkoma-client-android",
        "android topic:gotosocial-client-android",
        "android topic:friendica-client-android",
        "android topic:diaspora-client-android",
        "android topic:hubzilla-client-android",
        "android topic:streams-client-android",
        "android topic:firefish-client-android",
        "android topic:iceshrimp-client-android",
        "android topic:sharkey-client-android",
        "android topic:calckey-client-android",
        "android topic:snac-client-android",
        "android topic:epicyon-client-android",
        "android topic:ktistec-client-android",
        "android topic:honk-client-android",
        "android topic:mitra-client-android",
        "android topic:pleroma-fe-android",
        "android topic:bookwyrm-client-android",
        "android topic:writefreely-client-android",
        "android topic:owncast-client-android",
        "android topic:tuba-client-android",
        "android topic:funkwhale-client-android",
        "android topic:mobilizon-client-android",
        "android topic:phanpy-client-android",
        "android topic:kbin-client-android",
        "android topic:mbin-client-android",
        "android topic:castopod-client-android",
        "android topic:plume-client-android",
        "android topic:microblogpub-client-android",
        "android topic:loops-client-android",
        "android topic:gancio-client-android",
        "android topic:vernissage-client-android",
        "android topic:joinpeertube-client-android",
        "android topic:thunder-client-android",
        "android topic:tusky-client-android",
        "android topic:takahe-client-android",
        "android topic:soapbox-client-android",
        "android topic:rebased-client-android",
        "android topic:podmin-client-android",
        "android topic:streams-hub-client-android",
        "android topic:osada-client-android",
        "android topic:socialhome-client-android",
        "android topic:gnusocial-client-android",
        "android topic:zap-client-android",
        "android topic:forte-client-android",
        "android topic:bonfire-client-android",
        "android topic:revolt-client-android",
        "android topic:matrix-synapse-client-android",
        "android topic:dendrite-client-android",
        "android topic:conduit-client-android",
        "android topic:prosody-client-android",
        "android topic:ejabberd-client-android",
        "android topic:openfire-client-android",
        "android topic:tigase-client-android",
        "android topic:movim-client-android",
        "android topic:libervia-client-android",
        "android topic:salut-a-toi-client-android",
        "android topic:jappix-client-android",
        "android topic:converse-client-android",
        "android topic:cinny-client-android",
        "android topic:fluffychat-client-android",
        "android topic:fractal-client-android",
        "android topic:gomuks-client-android",
        "android topic:weechat-client-android",
        "android topic:irssi-client-android",
        "android topic:hexchat-client-android",
        "android topic:quassel-client-android",
        "android topic:konversation-client-android",
        "android topic:smuxi-client-android",
        "android topic:halloy-client-android",
        "android topic:goguma-client-android",
        "android topic:senpai-client-android",
        "android topic:neochat-client-android",
        "android topic:mattermost-client-android",
        "android topic:zulip-client-android",
        "android topic:rocket-chat-client-android",
        "android topic:nextcloud-talk-client-android",
        "android topic:jitsi-meet-client-android",
        "android topic:bigbluebutton-client-android",
        "android topic:bbb-client-android",
        "android topic:wire-client-android",
        "android topic:session-client-android",
        "android topic:qtox-client-android",
        "android topic:simplex-client-android",
        "android topic:delta-chat-client-android",
        "android topic:stork-client-android",
        "android topic:monocles-client-android",
        "android topic:discourse-client-android",
        "android topic:sup-client-android",
        "android topic:nodebb-client-android",
        "android topic:flarum-client-android",
        "android topic:phpbb-client-android",
        "android topic:discuz-client-android",
        "android topic:mybb-client-android",
        "android topic:smf-client-android",
        "android topic:xenforo-client-android",
        "android topic:nextcloud-client-android",
        "android topic:owncloud-client-android",
        "android topic:seafile-client-android",
        "android topic:linphone-client-android",
        "android topic:baresip-client-android",
        "android topic:jitsi-client-android",
        "android topic:talk-client-android",
        "android topic:rocketchat-client-android",
        "android topic:element-x-client-android",
        "android topic:signal-desktop-client-android",
        "android topic:ricochet-client-android",
        "android topic:scuttlebutt-client-android",
        "android topic:earthstar-client-android",
        "android topic:any-sync-client-android",
        "android topic:matrix-commander-client-android",
        "android topic:synapse-admin-client-android",
        "android topic:tuwunel-client-android",
        "android topic:conversejs-client-android",
        "android topic:profanity-client-android",
        "android file manager",
        "android terminal emulator",
        "android text editor",
        "android note taking app",
        "android calendar app",
        "android clock app",
        "android calculator app",
        "android launcher app",
        "android keyboard app",
        "android clipboard manager",
        "android download manager",
        "android backup app",
        "android app store client",
        "android system monitor",
        "android pdf reader",
        "android zip extractor",
        "android ftp client",
        "android ssh client",
        "android code editor",
        "android markdown editor",
        "android spreadsheet app",
        "android presentation app",
        "android screen recorder",
        "android voice recorder",
        "android unit converter",
        "android currency converter",
        "android translator app",
        "android dictionary app",
        "android archive manager",
        "android app manager",
        "android package manager",
        "android log viewer",
        "android network scanner",
        "android image compressor",
        "android video converter",
        "android audio converter",
        "android pdf scanner",
        "android ocr app",
        "android whiteboard app",
        "android mind map app",
        "android qr code generator",
        "android stopwatch app",
        "android battery monitor",
        "android storage analyzer",
        "android hex editor",
        "android json viewer",
        "android latex editor",
        "android regex tester",
        "android hash generator",
        "android base64 encoder",
        "android color picker tool",
        "android screen recorder tool",
        "android file explorer app",
        "android archive extractor",
        "android pdf tools app",
        "android converter app offline",
        "android currency exchange app",
        "android compass pro",
        "android torch app",
        "android bubble level app",
        "android ruler tool app",
        "android angle meter app",
        "android wifi scanner app",
        "android bluetooth finder",
        "android terminal emulator app",
        "android code editor app",
        "android hex editor app",
        "android sqlite viewer app",
        "android json viewer app",
        "android markdown editor offline",
        "android clipboard manager app",
        "android app backup tool",
        "android apk analyzer app",
        "android network monitor app",
        "android speed test app",
        "android battery monitor app",
    ],
}


# GitHub topic -> store category (v2.1 分类补齐): F-Droid discoveries
# were already filed by their official categories, but GitHub ones
# all landed in the 自动发现 origin bucket, so the content categories
# never filled from the bigger source. A repo's own topics are the
# strongest signal it publishes about itself; the description phrases
# below are the fallback for entries discovered before topics were
# stored. Filing is conservative on purpose (see infer_store_category):
# an ambiguous app stays in 自动发现 rather than being mis-filed, and
# origin/categorySource keep where it came from visible either way.
# Gates, caps and the external 官方外链 bucket are untouched.
TOPIC_CATEGORY_MAP = {
    "android-game": "游戏", "game": "游戏", "games": "游戏",
    "board-game": "游戏", "card-game": "游戏", "arcade-game": "游戏",
    "puzzle-game": "游戏", "roguelike": "游戏", "emulator": "游戏",
    "chess": "游戏", "godot": "游戏", "game-engine": "游戏",
    "music-player": "影音阅读", "video-player": "影音阅读",
    "podcast": "影音阅读", "podcast-player": "影音阅读",
    "rss-reader": "影音阅读", "rss": "影音阅读", "ebook": "影音阅读",
    "ebook-reader": "影音阅读", "gallery": "影音阅读",
    "photo-gallery": "影音阅读", "pdf-reader": "影音阅读",
    "comic-reader": "影音阅读", "audiobook": "影音阅读",
    "music": "影音阅读", "video": "影音阅读", "media-player": "影音阅读",
    "browser": "浏览器隐私", "web-browser": "浏览器隐私",
    "privacy": "浏览器隐私", "password-manager": "浏览器隐私",
    "authenticator": "浏览器隐私", "totp": "浏览器隐私",
    "vpn": "浏览器隐私", "ad-blocker": "浏览器隐私",
    "adblock": "浏览器隐私", "firewall": "浏览器隐私",
    "encryption": "浏览器隐私", "security": "浏览器隐私",
    "weather": "生活安全", "weather-app": "生活安全",
    "calendar": "生活安全", "calendar-app": "生活安全",
    "maps": "生活安全", "offline-maps": "生活安全",
    "navigation": "生活安全", "public-transport": "生活安全",
    "fitness": "生活安全", "finance": "生活安全",
    "expense-tracker": "生活安全", "habit-tracker": "生活安全",
    "shopping-list": "生活安全", "recipe": "生活安全",
    "clock": "生活安全", "timer": "生活安全",
    "translation": "生活安全", "dictionary": "生活安全",
    "home-automation": "生活安全", "matrix": "生活安全",
    "fediverse": "生活安全", "health": "生活安全",
    "file-manager": "工具系统", "file-explorer": "工具系统",
    "launcher": "工具系统", "keyboard": "工具系统",
    "camera": "工具系统", "backup": "工具系统",
    "self-hosted": "工具系统", "downloader": "工具系统",
    "sync": "工具系统", "note-taking": "工具系统",
    "notes": "工具系统", "todo": "工具系统", "todo-app": "工具系统",
    "email-client": "工具系统", "qr-code": "工具系统",
    "barcode-scanner": "工具系统", "text-editor": "工具系统",
    "markdown": "工具系统", "terminal": "工具系统", "ssh": "工具系统",
    "clipboard": "工具系统", "automation": "工具系统",
    # v6.19.0 分类归位: strong-signal topics that used to leave
    # apps in the 自动发现 bucket (user feedback 2026-12-19).
    "crossword": "游戏", "sudoku": "游戏", "minesweeper": "游戏",
    "solitaire": "游戏", "idle-game": "游戏", "runner-game": "游戏",
    "anime": "影音阅读", "manga-reader": "影音阅读",
    "illustration": "影音阅读", "radio": "影音阅读",
    "internet-radio": "影音阅读", "wallpaper": "工具系统",
    "live-wallpaper": "工具系统", "installer": "工具系统",
    "app-manager": "工具系统", "package-manager": "工具系统",
    "proxy": "浏览器隐私", "socks5": "浏览器隐私",
    "wallet": "生活安全", "alarm": "生活安全",
    "ai-agent": "工具系统", "llm": "工具系统",
}
# Distinctive description phrases per category (English phrases match
# on word boundaries, Chinese as substrings). Deliberately phrases,
# not single generic words: "player" or "tool" alone proves nothing.
CATEGORY_KEYWORDS = {
    "游戏": ("board game", "card game", "puzzle game", "chess game",
             "arcade game", "roguelike", "game emulator", "gamestream",
             "console emulator", "棋盘游戏",
             "卡牌游戏", "益智游戏", "模拟器",
             # v6.19.0: strong single signals from the unfiled pile.
             "chess", "crossword", "nonogram", "sudoku", "minesweeper",
             "solitaire", "endless runner", "idle rpg", "word puzzle",
             "logic puzzle", "match-3", "numberlink", "国际象棋",
             "填字游戏", "数独", "扫雷"),
    "影音阅读": ("music player", "video player", "media player",
                 "podcast player", "rss reader", "ebook reader",
                 "comic reader", "audiobook", "photo gallery",
                 "pdf reader", "music client", "music app", "manga",
                 "音乐播放器", "视频播放器", "播客", "漫画", "看番", "番剧",
                 "电子书", "漫画阅读", "相册",
                 "podcast", "of music", "internet radio", "radio player",
                 "media stack", "document reader", "e-reader",
                 "e-books", "midi synth", "pixiv", "acg", "追番",
                 "投屏", "dlna"),
    "浏览器隐私": ("web browser", "password manager", "authenticator",
                   "ad blocker", "vpn client", "firewall",
                   "two-factor", "浏览器", "密码管理器", "双重验证",
                   "广告拦截", "防火墙",
                   "vpn", "socks5 proxy", "hide your private",
                   "block adult sites"),
    "生活安全": ("weather forecast", "calendar app", "offline maps",
                 "habit tracker", "expense tracker", "shopping list",
                 "recipe app", "fitness tracker", "天气预报", "日历",
                 "离线地图", "习惯打卡", "记账", "购物清单", "菜谱",
                 "translation app", "openstreetmap", "map editor",
                 "sms gateway", "翻译", "短信",
                 "expense", "支出", "记一笔", "finance manager",
                 "money manager", "personal finances",
                 "subscription tracker", "workout tracker", "calorie",
                 "alarms", "alarm", "count your days", "parental control",
                 "supermarket prices", "knitting", "crochet", "prayer",
                 "scripture", "bitcoin", "lightning client", "wallet",
                 "digital detox", "app blocker", "reminders for your",
                 "count down to special days"),
    "工具系统": ("file manager", "file explorer", "note taking",
                 "text editor", "email client", "qr code scanner",
                 "barcode scanner", "terminal emulator", "clipboard manager",
                 "文件管理器", "笔记", "文本编辑器", "邮件客户端",
                 "app patcher", "f-droid client",
                 "二维码扫描", "终端",
                 "installer", "installerx", "uninstall android apps", "app manager",
                 "wallpaper manager", "live wallpaper", "壁纸",
                 "two-way sync", "同步客户端", "nextcloud",
                 "contacts backup", "联系人备份", "voice input",
                 "keyboard", "键盘", "volume locker", "notebook",
                 "sketchbook", "todo.txt", "ssh", "sftp",
                 "coding agents", "ai agent", "转写语音", "transcribe",
                 "管理你的 android 应用"),
}
CATEGORY_INFERENCE_MARGIN = 3


def _topic_key(topic):
    return re.sub(r"[\s_]+", "-", topic.strip().casefold()) \
        if isinstance(topic, str) else ""


def infer_store_category(topics=None, name="", description=""):
    """(category, source, scores) for a GitHub discovery, or
    (None, None, scores) when the signal is absent or ambiguous.
    One mapped topic or one distinctive phrase scores 3; the winner
    must lead the runner-up by CATEGORY_INFERENCE_MARGIN, so a
    music-player-with-a-browser stays unfiled instead of guessed.
    Report/filing only: never a gate."""
    scores = {category: 0 for category in STORE_CATEGORIES}
    topic_hits = 0
    for topic in topics or []:
        category = TOPIC_CATEGORY_MAP.get(_topic_key(topic))
        if category:
            scores[category] += 3
            topic_hits += 1
    text = f"{name or ''} {description or ''}".casefold()
    phrase_hits = 0
    for category, phrases in CATEGORY_KEYWORDS.items():
        for phrase in phrases:
            if phrase.isascii():
                pattern = r"\b" + re.escape(phrase).replace(
                    r"\ ", r"[\s-]+") + r"\b"
                hit = re.search(pattern, text)
            else:
                hit = phrase in text
            if hit:
                scores[category] += 3
                phrase_hits += 1
    ranked = sorted(scores.items(), key=lambda kv: -kv[1])
    best, best_score = ranked[0]
    runner_up = ranked[1][1] if len(ranked) > 1 else 0
    if best_score >= 3 and best_score - runner_up \
            >= CATEGORY_INFERENCE_MARGIN:
        source = "github-topic" if topic_hits else "keyword"
        return best, source, scores
    return None, None, scores


# Tie-break order for filing when signals conflict (same judgement
# as FDROID_CATEGORY_PRIORITY: specific beats generic 工具系统).
# Defined here because FDROID_CATEGORY_PRIORITY lives further down.
CATEGORY_TIEBREAK = ("游戏", "影音阅读", "浏览器隐私", "生活安全",
                     "工具系统")


def filed_category_or_fallback(topics=None, name="", description=""):
    """(category, source) that always lands in a real store
    category (v6.19.0 分类归位, user feedback: auto-discovered
    apps must not pile up in a 自动发现 category bucket; origin
    keeps the auto-discovered badge). Clear signal files as
    before; conflicting signals break by CATEGORY_TIEBREAK
    (source keyword-tiebreak); no signal at all files under
    工具系统 (source fallback) so the app is still integrated
    into the store instead of dumped in an origin bucket. The
    source stamp keeps every such filing auditable."""
    category, source, scores = infer_store_category(
        topics, name, description)
    if category:
        return category, source
    best = max(scores.values()) if scores else 0
    if best > 0:
        for candidate in CATEGORY_TIEBREAK:
            if scores.get(candidate) == best:
                return candidate, "keyword-tiebreak"
    return "工具系统", "fallback"


def backfill_discovered_categories(discovered):
    """File already-discovered GitHub apps still sitting in 自动发现
    under the store category their stored topics / name / description
    prove (v2.1 分类补齐). Curated, external-only （官方外链 is a policy
    bucket) and already-filed entries are never touched; ambiguous
    ones stay put and are counted, not guessed. Returns the
    candidates.json `categoryBackfill` summary with v2.2 效果复盘
    fields: eligible/skipped accounting, filed/still percents of
    eligible, per-source and per-category shares, filed detail rows
    (score / runner-up / margin, so a mis-file is auditable), the
    still-uncategorized reason split (no-signal vs ambiguous, with
    the near-miss categories named), category counts before/after
    with per-category deltas, and the uncategorized share movement.
    Report/filing only: gates, caps and the external bucket are
    untouched, and nothing is mirrored."""
    rows = [e for e in discovered or [] if isinstance(e, dict)]

    def uncategorized(entry):
        return entry.get("category") in (None, "", "自动发现")

    def pct(count, base):
        return round(100.0 * count / base, 1) if base else None

    counts_before = category_counts(rows)
    uncategorized_before = sum(1 for e in rows if uncategorized(e))
    filed, by_category, by_source, still = [], {}, {}, []
    filed_details, still_details = [], []
    still_reasons = {"no-signal": 0, "ambiguous": 0}
    ambiguous_top = {}
    skipped = {"nonAuto": 0, "external": 0, "alreadyFiled": 0}
    eligible = 0
    for entry in rows:
        if entry.get("origin") != "auto":
            skipped["nonAuto"] += 1
            continue
        if entry.get("downloadPolicy") == "external":
            skipped["external"] += 1
            continue
        if not uncategorized(entry):
            skipped["alreadyFiled"] += 1
            continue
        eligible += 1
        # v6.19.0: every eligible entry lands in a real
        # category (tie-break / fallback included); nothing
        # stays in the 自动发现 bucket any more.
        category, source = filed_category_or_fallback(
            entry.get("topics"), entry.get("name"),
            entry.get("description"))
        _cat, _src, scores = infer_store_category(
            entry.get("topics"), entry.get("name"),
            entry.get("description"))
        ranked = sorted(scores.items(),
                        key=lambda kv: (-kv[1], kv[0]))
        top_category, top_score = ranked[0]
        runner_up_category, runner_up_score = ranked[1] \
            if len(ranked) > 1 else (None, 0)
        if category:
            entry["category"] = category
            entry["categorySource"] = source
            filed.append(entry.get("id"))
            by_category[category] = by_category.get(category, 0) + 1
            by_source[source] = by_source.get(source, 0) + 1
            filed_details.append({
                "id": entry.get("id"), "category": category,
                "source": source, "score": top_score,
                "runnerUpCategory": runner_up_category
                if runner_up_score else None,
                "runnerUpScore": runner_up_score,
                "margin": top_score - runner_up_score,
            })
        else:
            still.append(entry.get("id"))
            # No mapped topic and no distinctive phrase at all is
            # no-signal; a real but tied/too-close signal is
            # ambiguous — different fixes (richer stored topics vs
            # a human call), so the review keeps them apart.
            reason = "ambiguous" if top_score else "no-signal"
            still_reasons[reason] += 1
            tied = [c for c, score in ranked
                    if score and score == top_score]
            if reason == "ambiguous":
                for c in tied:
                    ambiguous_top[c] = ambiguous_top.get(c, 0) + 1
            still_details.append({
                "id": entry.get("id"), "reason": reason,
                "topCategories": tied,
                "topScore": top_score,
                "runnerUpScore": runner_up_score,
                "margin": top_score - runner_up_score,
            })
    counts_after = category_counts(rows)
    uncategorized_after = sum(1 for e in rows if uncategorized(e))
    filed_by_category = dict(sorted(by_category.items()))
    filed_by_source = dict(sorted(by_source.items()))
    return {
        "filed": filed, "filedCount": len(filed),
        "filedByCategory": filed_by_category,
        "filedBySource": filed_by_source,
        "stillUncategorized": still,
        "stillUncategorizedCount": len(still),
        # v2.2 分类回填效果复盘 fields.
        "eligibleCount": eligible,
        "skipped": skipped,
        "filedPercentOfEligible": pct(len(filed), eligible),
        "stillPercentOfEligible": pct(len(still), eligible),
        "filedSharePercentByCategory": {
            c: pct(n, len(filed))
            for c, n in filed_by_category.items()},
        "filedSharePercentBySource": {
            src: pct(n, len(filed))
            for src, n in filed_by_source.items()},
        "filedDetails": filed_details,
        "stillReasons": still_reasons,
        "ambiguousTopCategories": dict(
            sorted(ambiguous_top.items())),
        "stillDetails": still_details,
        "categoryCountsBefore": counts_before,
        "categoryCountsAfter": counts_after,
        "categoryCountDelta": {
            c: counts_after[c] - counts_before[c]
            for c in STORE_CATEGORIES},
        "uncategorizedBefore": uncategorized_before,
        "uncategorizedAfter": uncategorized_after,
        "uncategorizedReduction": uncategorized_before
        - uncategorized_after,
        "uncategorizedPercentBefore": pct(
            uncategorized_before, len(rows)),
        "uncategorizedPercentAfter": pct(
            uncategorized_after, len(rows)),
        "officialSourceOnly": True,
        "mirrorAllowed": False,
        "text": (
            f"分类回填复盘：可回填 {eligible} 个，归类 {len(filed)} 个"
            + (f"（{pct(len(filed), eligible)}%）" if eligible
               else "")
            + f"，仍未分类 {len(still)} 个"
              f"（无信号 {still_reasons['no-signal']}、"
              f"信号打架 {still_reasons['ambiguous']}）；"
              f"发现列表未分类 {uncategorized_before}→"
              f"{uncategorized_after} 个"),
    }


def _category_backfill_review(summary):
    """Compact 分类回填效果复盘 for discoveryQuality: the headline
    numbers of a categoryBackfill summary, or None when no backfill
    ran. Garbage fields read as absent, never raise."""
    if not isinstance(summary, dict):
        return None

    def count(key):
        value = summary.get(key)
        return value if isinstance(value, int) \
            and not isinstance(value, bool) else None

    def tally(key):
        value = summary.get(key)
        return {k: v for k, v in value.items()
                if isinstance(k, str) and isinstance(v, int)
                and not isinstance(v, bool)} \
            if isinstance(value, dict) else {}

    return {
        "eligibleCount": count("eligibleCount"),
        "filedCount": count("filedCount"),
        "filedPercentOfEligible": summary.get(
            "filedPercentOfEligible"),
        "stillUncategorizedCount": count("stillUncategorizedCount"),
        "stillReasons": tally("stillReasons"),
        "filedByCategory": tally("filedByCategory"),
        "filedBySource": tally("filedBySource"),
        "uncategorizedBefore": count("uncategorizedBefore"),
        "uncategorizedAfter": count("uncategorizedAfter"),
        "fdroidRefiledCount": count("fdroidRefiledCount"),
        "text": summary.get("text")
        if isinstance(summary.get("text"), str) else None,
    }

def run_seed(now=None):
    """Rotation seed by UTC half hour: the epoch half hour, so the
    GitHub query window / sort / page and the F-Droid rotation
    advance once per effective run. Triggers fire every 15min and
    recent_run_skip (<20min) makes the effective cadence ~30min;
    the old hourly seed made the second effective run each hour
    re-sweep the identical corner, where everything found was
    already known or a recent reject (checked ~90, passed 0,
    v10.212.0 diagnosis). Runs inside the same half hour
    (scheduled or manual dispatch) still sweep the same corner
    instead of skipping one.
    DISCOVERY_RUN_SEED overrides explicitly (tests, manual re-sweeps);
    GITHUB_RUN_NUMBER is deliberately not used — it advances per run,
    not per hour, and would desync the sweep from the hourly cadence."""
    try:
        return int(os.environ["DISCOVERY_RUN_SEED"])
    except (KeyError, ValueError):
        pass
    now = now or datetime.now(timezone.utc)
    return int(now.timestamp()) // 1800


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
    cycling underrepresented categories in gap_category_order and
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
    order = gap_category_order(counts, seed)
    round_no = 0
    while len(chosen) < GAP_QUERIES_PER_RUN:
        progressed = False
        for category in order:
            if len(chosen) >= GAP_QUERIES_PER_RUN:
                break
            pool = CATEGORY_QUERIES.get(category) or []
            if not pool:
                continue
            query = pool[(seed + round_no) % len(pool)]
            if query not in chosen:
                chosen.append(query)
                progressed = True
        if not progressed:
            break
        round_no += 1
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


STAR_BANDS = ((10, 49), (50, 199), (200, 999),
              (1000, None))


def search_star_band(seed):
    """Star-band qualifier rotating every 20h (one full
    page cycle): Search serves only a query's first
    1000 results, so depth past page 10 comes from
    narrowing the star window, never from page 11+.
    Every band stays at or above MIN_STARS; the
    per-repo star gate in _check_repo is unchanged."""
    lo, hi = STAR_BANDS[(seed // 20) % len(STAR_BANDS)]
    lo = max(lo, MIN_STARS)
    if hi is None:
        return f"stars:>={lo}"
    return f"stars:{lo}..{hi}"


def search_page(seed):
    """Cycle search pages 1-10 (one page per sort pair): page 1 is
    mostly already-known repos, deeper pages are where the same
    query still hides unlisted apps (v10.84.0: widened from 1-3;
    v10.87.0: 1-5 -> 1-8 with MIN_STARS 80 -> 50 after the wider
    net added 100 apps in one run at catalog 3240, caps untouched
    by yield, pool still deep; 6500 target needs the deeper
    pages). Gates in the query itself (stars/pushed/archived/
    fork) bound every page alike."""
    return 1 + (seed // 2) % 10


UNKNOWN_PER_QUERY_TARGET = 25


def next_probe_page(pg, got, unknown_count, seen,
                    target=UNKNOWN_PER_QUERY_TARGET):
    """Next search page to probe for one query, or None.

    Convicted 2026-12-21 (run 50701286384): page 7 x
    stars:50..199 x niche topics returned literally
    0 repos across 128 queries - a deep page in a
    narrow star band needs >600 in-band results, and
    the old walk broke on empty pages without ever
    probing shallower, so checked stayed 0. Empty
    pages probe page 1, all-known full pages probe
    one deeper; pages stay within Search's first-1000
    window (1-10), caller caps probes per query, same
    rate bucket, gates unchanged.

    Convicted again 2026-12-22 (first post-fix run:
    checked 149 passed 0, search 294 repos from 128
    queries): the walk stopped at the FIRST unknown
    repo on a page, so a page of 99 known + 1 unknown
    ended the query with almost no yield and the
    check cap starved. Now the walk keeps probing
    until the query has collected `target` unknown
    repos (or probes/pages run out): full pages go
    deeper, a partial page means the tail is here so
    it walks shallower toward the full pages instead
    of deeper into emptiness. Ordering/yield only -
    every gate is re-applied in _check_repo exactly
    as before, anti-features/stale/no-apk included.
    """
    if unknown_count >= target:
        return None
    if got == 0:
        return 1 if pg > 1 and 1 not in seen else None
    nxt = pg + 1 if got >= 100 else pg - 1
    return nxt if 1 <= nxt <= 10 and nxt not in seen else None


def fresh_unknown_count(items, known_repos,
                        recent_rejects):
    """Search-page repos worth probing on for: neither
    already listed nor rejected within the last 7 days.

    Convicted 2026-12-22 (first post-paging-fix run
    50989257393: checkedGithub 20, passed 0, added 0):
    the walk counted recent rejects as unknown, hit the
    25-per-query target with them, and stopped -- then
    github_check_order filtered them out, starving the
    check cap. Recent rejects are known for walk
    purposes; gates unchanged."""
    return sum(
        1 for item in items
        if item["full_name"].lower() not in known_repos
        and item["full_name"].lower()
        not in recent_rejects)


def band_fallback_query(query, pushed_after):
    """Widened retry for a starved query (v10.228.0).

    Validation run 51002773156: checked 8, passed 0,
    added 0, 13 repos from 128 queries -- niche topics
    in the stars:200..999 band with a recent-pushed
    qualifier intersect to almost nothing. One page-1
    retry at stars:>=MIN_STARS keeps every qualifier
    that is a gate (pushed/archived/fork, and MIN_STARS
    itself, re-checked per repo) and drops only the
    band ceiling, which was a paging device, not a
    gate."""
    return (f"{query} stars:>={MIN_STARS} "
            f"pushed:>{pushed_after} "
            "archived:false fork:false")


def relaxed_topic_query(query, pushed_after):
    """Keyword retry for a starved topic query
    (v10.234.0).

    Joblog 51022367873: 14 repos from 128 queries,
    checked 10 / passed 5 / added 5. The pool is
    almost all topic: queries and the tranche
    topics are ultra-niche (topic:tennis-game-
    android and kin) that often do not exist on
    GitHub at all, so the band walk and the
    stars>=MIN_STARS band fallback both return
    ~0 -- widening the star band cannot help a
    topic nobody uses. One page-1 retry with the
    topic stripped to plain keywords (hyphens
    split, android/app filler dropped, android
    kept) searches the words instead of the
    label. Every gate qualifier stays in the
    query (stars>=MIN_STARS, pushed, archived,
    fork) and every admission gate is re-applied
    in _check_repo exactly as before: OSI
    in-store official direct only, no mirror,
    non-OSI external only, anti/stale/no-apk/
    package/dedupe unchanged. Returns None when
    there is no topic to relax or nothing but
    "android" would be left."""
    words = []
    has_topic = False
    for token in query.split():
        if token.startswith("topic:"):
            has_topic = True
            parts = token[len("topic:"):].split("-")
        elif ":" in token:
            if token not in words:
                words.append(token)
            continue
        else:
            parts = [token]
        for part in parts:
            if part and part != "app" and part not in words:
                words.append(part)
    if not has_topic:
        return None
    if "android" not in words:
        words.insert(0, "android")
    if len([w for w in words if ":" not in w]) < 2:
        return None
    return (" ".join(words)
            + f" stars:>={MIN_STARS} "
            f"pushed:>{pushed_after} "
            "archived:false fork:false")


class TokenBucket:
    """Thread-safe token bucket (v2.9.0, wiring the v2.8.1
    parallel design): every parallel worker draws from ONE
    shared budget, so parallelism saves waiting time without
    ever asking GitHub for more than the official caps."""

    def __init__(self, capacity, refill_per_second):
        self.capacity = float(capacity)
        self.refill = float(refill_per_second)
        self._tokens = float(capacity)
        self._updated = time.monotonic()
        self._lock = threading.Lock()

    def acquire(self):
        while True:
            with self._lock:
                now = time.monotonic()
                self._tokens = min(
                    self.capacity,
                    self._tokens + (now - self._updated) * self.refill)
                self._updated = now
                if self._tokens >= 1.0:
                    self._tokens -= 1.0
                    return
                wait = (1.0 - self._tokens) / self.refill
            time.sleep(min(wait, 5.0))


# Shared budgets under the official caps. Search: 30/min.
# Core: the workflow GITHUB_TOKEN is capped at 1000
# requests/hour PER REPOSITORY (not the 5000/hr user-token
# cap this bucket used to assume), shared with the Crawl
# workflow in the same hour. The old 4500-burst bucket let
# a run burn the real budget in minutes; every later
# releases/latest call 403'd and was recorded as "no
# GitHub release", poisoning real apps (AnkiDroid,
# Mindustry) into the 7-day recent-reject set and zeroing
# whole runs (2026-12-22: checked 725/493/1115, added 0).
# Pace core at 850/hr with a small burst; deferred checks
# (below) cover any residual 403 without poisoning.
SEARCH_LIMITER = TokenBucket(4, 24 / 60)
# 850/hr pacing (first fix) made runs exceed 2h: the
# binding limit is burst/secondary rate limiting, not
# a hard 1000/hr wall (pre-fix runs checked 1070 in
# one run). Smooth at 3000/hr with a small burst;
# deferred reasons absorb any residual 403s without
# poisoning, so faster pacing cannot recreate the
# zero-add runs.
CORE_LIMITER = TokenBucket(60, 3000 / 3600)
SEARCH_WORKERS = 6


def shard_queries(queries, workers=SEARCH_WORKERS):
    """Round-robin shards: each worker gets a distinct slice,
    no query is asked twice in one run."""
    shards = [[] for _ in range(max(1, workers))]
    for index, query in enumerate(queries):
        shards[index % len(shards)].append(query)
    return shards


def api(url):
    # Search calls retry 403/429 (secondary rate limit)
    # with backoff: dropping the query used to waste
    # the whole run's corner (job log 50689396137).
    # Core calls keep single-shot behaviour; their
    # callers already fail-soft per app.
    # Core retries are short: a long rate-limit wait
    # stalls 16 check workers at once; deferring the
    # check to the next run (deferred reason, no
    # poisoning) beats sleeping inside this one.
    attempts = 4 if "/search/" in url else 2
    for attempt in range(attempts):
        if "/search/" in url:
            SEARCH_LIMITER.acquire()
        else:
            CORE_LIMITER.acquire()
        req = urllib.request.Request(url)
        req.add_header("User-Agent", USER_AGENT)
        req.add_header("Accept", "application/vnd.github+json")
        if TOKEN:
            req.add_header("Authorization", f"Bearer {TOKEN}")
        try:
            with urllib.request.urlopen(req, timeout=15) as resp:
                return json.loads(
                    resp.read().decode("utf-8", "replace"))
        except urllib.error.HTTPError as e:
            if e.code not in (403, 429) or \
                    attempt == attempts - 1:
                raise
            retry_after = e.headers.get("Retry-After") \
                if e.headers else None
            try:
                wait = min(120, max(5, int(retry_after)))
            except (TypeError, ValueError):
                reset = e.headers.get("x-ratelimit-reset") \
                    if e.headers else None
                try:
                    wait = min(30 if "/search/" not in url
                               else 120,
                               max(5, int(reset)
                                   - int(time.time())))
                except (TypeError, ValueError):
                    wait = 20 * (attempt + 1)
            print(f"WARN api {e.code}, retry in {wait}s",
                  file=sys.stderr)
            time.sleep(wait)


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


DESCRIPTION_LIMIT = 200
# Pictographs, dingbats, variation selectors, ZWJ and keycap marks.
# Deliberately not arrows/math/CJK punctuation, which carry meaning.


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


def _raw_text(repo, path):
    """File text from raw.githubusercontent.com: official
    source, and it does not spend the 1000/hr core budget
    the way the contents API did (up to 6 calls per
    passing repo). None when absent/unreachable."""
    try:
        req = urllib.request.Request(
            f"https://raw.githubusercontent.com/{repo}/HEAD/{path}")
        req.add_header("User-Agent", USER_AGENT)
        with urllib.request.urlopen(req, timeout=15) as resp:
            return resp.read(512 * 1024).decode("utf-8", "replace")
    except Exception:
        return None


def extract_package(repo):
    for path in PACKAGE_PATHS:
        text = _raw_text(repo, path)
        if not text:
            continue
        m = PKG_RE.search(text)
        if m:
            return m.group(1) or m.group(2)
    return None


MANIFEST_PATHS = [
    "app/src/main/AndroidManifest.xml",
    "android/app/src/main/AndroidManifest.xml",
    "src/main/AndroidManifest.xml",
]


def fetch_permissions(repo):
    """Permissions from the project's own manifest, [] when not
    reliably extractable. Only called for apps actually being added
    (<=10/run) and only with a token; crawl.py backfills the rest."""
    if not repo:
        return []
    for path in MANIFEST_PATHS:
        text = _raw_text(repo, path)
        if not text:
            continue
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
    """Cached image_url_status (cross-run probe cache, see
    crawler_common): unchanged URLs are not re-probed every run."""
    if not isinstance(url, str) or not url.strip():
        return "dead"
    cached = probe_cache_get("img:" + url)
    if cached in ("ok", "dead", "unknown"):
        return cached
    status = _image_url_status_probe(url)
    probe_cache_put("img:" + url, status, status)
    return status


def _image_url_status_probe(url):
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
        with urllib.request.urlopen(req, timeout=6) as resp:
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
        with urllib.request.urlopen(req, timeout=8) as resp:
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
        with urllib.request.urlopen(req, timeout=8) as resp:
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
    """(status, (width, height) | None), cached per run and across
    runs (probe cache). "bad" only on proof (parsed dimensions
    outside the gate); a blank URL is bad with no dimensions;
    anything unprovable is "unknown"."""
    if not isinstance(url, str) or not url.strip():
        return ("bad", None)
    if url in _DIMENSION_CACHE:
        return _DIMENSION_CACHE[url]
    cached = probe_cache_get("dim:" + url)
    if isinstance(cached, list) and len(cached) == 2 \
            and cached[0] in ("ok", "bad", "unknown"):
        dims = tuple(cached[1]) if isinstance(cached[1], list) \
            and len(cached[1]) == 2 else None
        _DIMENSION_CACHE[url] = (cached[0], dims)
        return _DIMENSION_CACHE[url]
    dims = screenshot_dimensions(url)
    status = "unknown" if dims is None else (
        "ok" if screenshot_dimensions_ok(*dims) else "bad")
    _DIMENSION_CACHE[url] = (status, dims)
    probe_cache_put("dim:" + url,
                    [status, list(dims) if dims else None], status)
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


SCREENSHOT_REPORT_UNKNOWN_LIMIT = 20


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
        with ThreadPoolExecutor(max_workers=16) as pool:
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
    """Cached link_url_status for non-image kinds (image kinds
    already go through the cached image_url_status)."""
    if kind in ("icon", "screenshot") or not isinstance(url, str):
        return _link_url_status_probe(url, kind)
    cached = probe_cache_get(f"link:{kind}:{url}")
    if isinstance(cached, list) and len(cached) == 2 \
            and cached[0] in ("ok", "dead", "unknown"):
        return (cached[0], cached[1])
    status, reason = _link_url_status_probe(url, kind)
    probe_cache_put(f"link:{kind}:{url}", [status, reason], status)
    return (status, reason)


def _link_url_status_probe(url, kind):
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
        with urllib.request.urlopen(req, timeout=8) as resp:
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
        with ThreadPoolExecutor(max_workers=16) as pool:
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
# Repo screenshot folders outside store metadata; only ever used after
# the real phoneScreenshots trees, and only verified image URLs.


def probe_icon(repo, package):
    """Official icon for a newly discovered app, verified reachable;
    None when nothing verifies (crawl.py keeps backfilling later).
    See icon_candidates for the probe order."""
    for url in icon_candidates(repo, package):
        if verify_image(url):
            return url
    return None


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
    return probe_numeric_screenshots(
        screenshot_numeric_bases(repo, package, include_repo))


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


# Expanded official image paths for the gap-targeted backfill
# (v2.2: discover.py gains the same second pass crawl.py already
# had, so discovered.json heals from the expanded trees itself
# instead of re-probing only the standard trees every run and
# leaving the rest to crawl.py). Path tables live in
# crawler_common.py, shared with crawl.py; still official sources
# only, still verified, cap unchanged.


def probe_expanded_icon(entry):
    source = entry.get("source") or {}
    repo = source.get("repo") if source.get("type") == "github" \
        else None
    pkg = source.get("package") or entry.get("packageName")
    for url in expanded_icon_candidates(repo, pkg):
        if verify_image(url):
            return url
    return None


def probe_expanded_screenshots(entry):
    """Verified screenshots from expanded official folders only:
    contents-API listing of extra-locale / Play-publisher / repo /
    tablet screenshot trees (expanded_screenshot_listing_paths),
    else numeric probing of the expanded bases. At most 6, one
    folder only, never mixed across locales."""
    source = entry.get("source") or {}
    repo = source.get("repo") if source.get("type") == "github" \
        else None
    pkg = source.get("package") or entry.get("packageName")
    if repo:
        for path in expanded_screenshot_listing_paths():
            try:
                listing = api(
                    f"https://api.github.com/repos/{repo}/contents/"
                    f"{path}")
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
    return probe_numeric_screenshots(
        expanded_screenshot_numeric_bases(repo, pkg))


def recent_run_skip(now=None, generated_at=None):
    """True when a scheduled run should skip because the previous
    discovery report is under 20 minutes old.

    GitHub schedule triggers are often delayed or dropped, so the
    workflow carries two hourly crons (:23 and :53, i.e. a trigger
    every 30 minutes); this guard only stops a delayed duplicate
    trigger from double-running right behind the previous run, so
    scheduled discovery effectively runs every ~30 minutes at full
    force. Manual dispatch never skips. Pure given its arguments
    for tests."""
    if os.environ.get("GITHUB_EVENT_NAME") == "workflow_dispatch":
        return False
    if generated_at is None:
        try:
            data = json.loads(
                CANDIDATES_FILE.read_text(encoding="utf-8"))
            generated_at = data.get("generatedAt")
        except Exception:
            return False
    try:
        last = datetime.strptime(
            generated_at, "%Y-%m-%dT%H:%M:%SZ").replace(
            tzinfo=timezone.utc)
    except (TypeError, ValueError):
        return False
    now = now or datetime.now(timezone.utc)
    return 0 <= (now - last).total_seconds() < 20 * 60


def deadline_passed():
    # No deadline configured (the default since 2026-12-20):
    # continuous crawling until the user says stop.
    if not DEADLINE_UTC:
        return False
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
    "social": "生活安全", "social network": "生活安全",
    "religion": "生活安全", "shopping": "生活安全",
    "travel": "生活安全", "weather": "生活安全",
    "food & drink": "生活安全", "lifestyle": "生活安全",
    "home": "生活安全", "parenting": "生活安全",
    "development": "工具系统", "system": "工具系统",
    "theming": "工具系统", "writing": "工具系统",
    "productivity": "工具系统", "tools": "工具系统",
    "accessibility": "工具系统", "automation": "工具系统",
    "backup": "工具系统",
    # v2.1 分类补齐: spelling variants and neighbouring official
    # names the index also emits, same filing judgement as above.
    "sports and health": "生活安全", "health & fitness": "生活安全",
    "phone and sms": "生活安全", "finance": "生活安全",
    "medical": "生活安全", "reference": "生活安全",
    "dictionary": "生活安全", "translation": "生活安全",
    "maps": "生活安全", "transportation": "生活安全",
    "food": "生活安全", "messaging": "生活安全",
    "comics": "影音阅读", "books": "影音阅读", "audio": "影音阅读",
    "entertainment": "影音阅读", "board games": "游戏",
    "card games": "游戏", "emulator": "游戏",
    "browser": "浏览器隐私", "vpn": "浏览器隐私",
    "encryption": "浏览器隐私", "password": "浏览器隐私",
    "personalization": "工具系统", "customization": "工具系统",
    "file manager": "工具系统", "keyboard": "工具系统",
    "launcher": "工具系统", "terminal": "工具系统",
    "email": "工具系统", "notes": "工具系统",
    "calendar": "生活安全", "clock": "生活安全",
    # Localized (zh) category names: index-v2 metadata may carry
    # only a Chinese name, which previously never matched the
    # English keys and left the app in 自动发现.
    "游戏": "游戏", "棋盘游戏": "游戏",
    "多媒体": "影音阅读", "阅读": "影音阅读", "图形": "影音阅读",
    "音乐": "影音阅读", "视频": "影音阅读", "漫画": "影音阅读",
    "书籍": "影音阅读", "娱乐": "影音阅读",
    "互联网": "浏览器隐私", "连接": "浏览器隐私",
    "安全": "浏览器隐私", "隐私": "浏览器隐私",
    "浏览器": "浏览器隐私",
    "金融": "生活安全", "导航": "生活安全",
    "运动与健康": "生活安全", "健康": "生活安全",
    "时间": "生活安全", "科学与教育": "生活安全",
    "教育": "生活安全", "电话与短信": "生活安全",
    "社交": "生活安全", "购物": "生活安全", "旅行": "生活安全",
    "天气": "生活安全", "餐饮": "生活安全", "生活": "生活安全",
    "家居": "生活安全", "育儿": "生活安全", "日历": "生活安全",
    "开发": "工具系统", "系统": "工具系统", "主题": "工具系统",
    "写作": "工具系统", "效率": "工具系统", "工具": "工具系统",
    "无障碍": "工具系统", "自动化": "工具系统",
    "备份": "工具系统", "个性化": "工具系统",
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


def _fdroid_category_key(name):
    """Normalized lookup key: case/underscore/hyphen variants of the
    same official category name map identically."""
    return re.sub(r"[\s_-]+", " ", name.strip().casefold())


def _fdroid_all_category_names(categories):
    """Every locale's name for each category, not just the display
    pick: a zh-only display name must not hide the English name the
    map knows (and vice versa)."""
    names = []
    for cat in categories or []:
        if isinstance(cat, dict):
            names.extend(v.strip() for v in cat.values()
                         if isinstance(v, str) and v.strip())
        elif isinstance(cat, str) and cat.strip():
            names.append(cat.strip())
    return names


def fdroid_store_category(categories):
    """Store category for an F-Droid app's official categories, or
    自动发现 when none of them map."""
    mapped = {FDROID_CATEGORY_MAP[key]
              for name in _fdroid_all_category_names(categories)
              for key in [_fdroid_category_key(name)]
              if key in FDROID_CATEGORY_MAP}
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


# F-Droid index-v2 screenshot kinds -> repo folder names. Phone
# first; tablet trees are the fallback for apps that publish no
# phone screenshots in any locale.
FDROID_SCREENSHOT_KINDS = (
    ("phone", "phoneScreenshots"),
    ("sevenInch", "sevenInchScreenshots"),
    ("tenInch", "tenInchScreenshots"),
)


def fdroid_screenshot_groups(pkg, meta):
    """Ordered [(locale, kind, [official URLs])] screenshot groups
    from index-v2 metadata (v2.2): preferred locales' phone shots,
    then every other locale the index carries (sorted, so an app
    publishing screenshots only in e.g. de-DE is no longer
    screenshot-less here), then tablet kinds the same way. Groups
    are never mixed by the caller — first group with a verified
    screenshot wins whole. Pure; garbage shapes yield no groups."""
    all_shots = (meta or {}).get("screenshots")
    if not isinstance(all_shots, dict) or not pkg:
        return []
    locales = [loc for loc in FDROID_LOCALES if loc in all_shots]
    locales += sorted(loc for loc in all_shots
                      if isinstance(loc, str)
                      and loc not in FDROID_LOCALES)
    groups = []
    for kind, folder in FDROID_SCREENSHOT_KINDS:
        for locale in locales:
            per_locale = all_shots.get(locale)
            shots = per_locale.get(kind) \
                if isinstance(per_locale, dict) else None
            urls = []
            for shot in shots or []:
                name = shot.get("name") if isinstance(shot, dict) \
                    else None
                if isinstance(name, str) and name.strip():
                    urls.append(
                        f"https://f-droid.org/repo/{pkg}/{locale}/"
                        f"{folder}/{name.strip()}")
            if urls:
                groups.append((locale, kind, _dedupe(urls)))
    return groups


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
    passing, external_only, rest = [], [], []
    for row in unknown:
        reasons = fdroid_gate_reasons(row[1], row[2], now)[3]
        if not reasons:
            passing.append(row)
        elif all(r.startswith("anti-features") for r in reasons):
            # Sole anti-feature blocker: external-only
            # eligible (official F-Droid page jump, no
            # in-store download), so it outranks packages
            # held by stale/license/no-description gates.
            external_only.append(row)
        else:
            rest.append(row)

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
    chosen = passing + window(
        external_only, cap - len(passing))
    if len(chosen) >= cap:
        return chosen[:cap]
    return chosen + window(rest, cap - len(chosen))


def github_free_gate_pass(repo, now):
    """True when a search-payload repo passes every gate the
    payload itself can prove (license, fork/archived, owner,
    stars, pushed age, description, wording) — the same free
    gates _check_repo applies before spending release/package
    API calls. Ordering only: _check_repo re-applies every
    gate itself, so this pre-screen can never wave a repo in,
    it only decides who gets checked first."""
    license_id = (repo.get("license") or {}).get("spdx_id")
    if license_id not in ALLOWED_LICENSES:
        return False
    if repo.get("fork") or repo.get("archived") \
            or repo.get("disabled"):
        return False
    owner = (repo.get("owner") or {}).get("login", "")
    if owner.lower() in OWNER_EXCLUDE:
        return False
    if repo.get("stargazers_count", 0) < MIN_STARS:
        return False
    pushed = parse_time(repo.get("pushed_at"))
    if not pushed or now - pushed > timedelta(
            days=MAX_PUSH_AGE_DAYS):
        return False
    desc = (repo.get("description") or "").strip()
    if not clean_text(desc):
        return False
    if BAD_WORDS.search(f"{repo.get('name', '')} {desc}"):
        return False
    return True


def github_check_order(repos, known_repos, recent_rejects, now,
                       cap=MAX_CHECK_PER_RUN):
    """Which unknown GitHub repos this run checks, free-gate-
    passing and best-starred first, mirroring
    fdroid_check_order: the cap is spent on repos that can
    actually pass before repos the search payload already
    proves will be held (they are still checked with leftover
    cap, and every gate is re-applied in _check_repo, so
    anti-feature/stale/no-apk and license gates are exactly
    as strict as before). Known and recently-rejected repos
    are excluded exactly as the old star-only selection did."""
    unknown = [repo for repo in sorted(
        repos, key=lambda r: -r.get("stargazers_count", 0))
        if repo["full_name"].lower() not in known_repos
        and repo["full_name"].lower() not in recent_rejects]
    passing = [r for r in unknown
               if github_free_gate_pass(r, now)]
    rest = [r for r in unknown
            if not github_free_gate_pass(r, now)]
    return (passing + rest)[:cap]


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


def discover_fdroid(known_packages, now, existing=None, seed=None,
                    stats=None):
    """New/updated F-Droid apps passing the same license+quality gates.

    Uses the official F-Droid index-v2. Dedup by package name; when an app
    exists on both GitHub (developer-signed) and F-Droid, GitHub wins and
    the F-Droid copy is skipped (documented one-source-per-app rule).
    New apps are filed under the store category their F-Droid
    categories map to; already-discovered F-Droid apps still in
    自动发现 are re-filed in place from the same index pass. When
    `stats` is a dict it is filled with the re-file accounting
    (fdroidRefiledCount / ByCategory / ids, v2.2 分类回填复盘) —
    zeros when the index cannot be fetched, never a guess.
    """
    if isinstance(stats, dict):
        stats.update({"fdroidRefiledCount": 0,
                      "fdroidRefiledByCategory": {},
                      "fdroidRefiled": []})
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
        if entry.get("downloadPolicy") == "external":
            # Admitted external-only BECAUSE of the
            # anti-features (sole blocker, official page
            # jump, no in-store download): they are
            # disclosed, not a drop reason. Freshness
            # still applies, same as GitHub external.
            updated_ms = (info.get("metadata") or {}).get(
                "lastUpdated") or 0
            updated = datetime.fromtimestamp(
                updated_ms / 1000, timezone.utc) if updated_ms else None
            if is_stale_release(updated, now):
                dropped_anti.append(entry)
                held.append({
                    "repo": f"fdroid:{pkg}",
                    "name": entry.get("name"),
                    "author": entry.get("author"),
                    "description": entry.get("description", ""),
                    "license": entry.get("license"),
                    "stars": entry.get("stars") or 0,
                    "packageName": pkg,
                    "antiFeatures": anti,
                    "checkedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
                    "reasons": [
                        "listed app dropped: not updated "
                        f"within {MAX_RELEASE_AGE_DAYS} days"],
                })
            continue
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
        if category == "自动发现":
            # v6.19.0: official categories unmapped -> file by
            # name/description signal, fallback included, so
            # no F-Droid app stays in the 自动发现 bucket.
            category, source = filed_category_or_fallback(
                entry.get("topics"), entry.get("name"),
                entry.get("description"))
            entry["category"] = category
            entry["categorySource"] = source
            refiled += 1
            if isinstance(stats, dict):
                stats["fdroidRefiledCount"] = refiled
                by_cat = stats["fdroidRefiledByCategory"]
                by_cat[category] = by_cat.get(category, 0) + 1
                stats["fdroidRefiled"].append(entry.get("id"))
        elif category != "自动发现":
            entry["category"] = category
            entry["categorySource"] = "fdroid"
            entry["fdroidCategories"] = fdroid_category_names(
                meta.get("categories"))
            refiled += 1
            if isinstance(stats, dict):
                stats["fdroidRefiledCount"] = refiled
                by_cat = stats["fdroidRefiledByCategory"]
                by_cat[category] = by_cat.get(category, 0) + 1
                stats["fdroidRefiled"].append(entry.get("id"))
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
            rows, known_packages, seed,
            cap=FDROID_MAX_CHECK_PER_RUN, now=now):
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
        sole_anti = bool(reasons) and all(
            r.startswith("anti-features") for r in reasons)
        if reasons and not sole_anti:
            record["reasons"] = reasons
            held.append(record)
        else:
            slug = re.sub(r"[^a-z0-9]+", "-", pkg.lower()).strip("-")
            # Official F-Droid image candidates only, Chinese locale
            # first. Verification is DEFERRED to the caller
            # (enrich_fdroid_images): most passed entries are held
            # by the per-run cap, and probing icon/screenshots for
            # all ~300 of them serially was the single slowest
            # discovery phase. Only entries actually added get
            # their images verified, in parallel.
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
            shot_groups = [urls for _locale, _kind, urls
                           in fdroid_screenshot_groups(pkg, meta)]
            _fd_cat = fdroid_store_category(meta.get("categories"))
            if _fd_cat == "自动发现":
                _fd_cat, _fd_src = filed_category_or_fallback(
                    None, name, record["description"])
            else:
                _fd_src = "fdroid"
            entry_out = {
                "screenshots": [],
                "_fdroidIconCandidates": _dedupe(icon_candidates),
                "_fdroidScreenshotGroups": shot_groups,
                "id": f"auto-fd-{slug}", "name": name,
                "author": record["author"],
                "category": _fd_cat,
                "categorySource": _fd_src,
                "fdroidCategories": fdroid_category_names(
                    meta.get("categories")),
                "description": record["description"],
                "intro": clean_intro(None, summary),
                "packageName": pkg,
                "license": license_id, "iconUrl": None,
                "antiFeatures": anti,
                "permissions": fdroid_entry_permissions(info),
                "origin": "auto",
                "source": {"type": "fdroid", "package": pkg},
            }
            if sole_anti:
                # Anti-features bar in-store listing, not
                # existence: list external-only, button
                # jumps to the official F-Droid page, no
                # APK is ever downloaded in-store (same
                # policy as non-OSI GitHub listings).
                # Every other gate (OSI license, fresh,
                # description, wording) already passed.
                versions = info.get("versions") or {}
                best = max(
                    versions.values(),
                    key=lambda v: (v.get("manifest") or {}).get(
                        "versionCode") or 0,
                    default={})
                updated_ms = meta.get("lastUpdated") or 0
                entry_out.update({
                    "id": f"ext-fd-{slug}",
                    "category": "官方外链",
                    "suggestedCategory": _fd_cat,
                    "downloadPolicy": "external",
                    "version": (best.get("manifest") or {}).get(
                        "versionName", ""),
                    "publishedAt": datetime.fromtimestamp(
                        updated_ms / 1000, timezone.utc).strftime(
                            "%Y-%m-%dT%H:%M:%SZ")
                    if updated_ms else None,
                    "sourceUrl":
                        f"https://f-droid.org/packages/{pkg}/",
                })
            out.append(entry_out)
    print(f"discovery fdroid: checked {checked}, passed {len(out)}, "
          f"held {len(held)}")
    return out, held



IZZY_INDEX_URL = "https://apt.izzysoft.de/fdroid/repo/index-v2.json"
IZZY_REPO_BASE = "https://apt.izzysoft.de/fdroid/repo"
# IzzyOnDroid (user approved 2026-12-24): official developer
# binaries from a second F-Droid-format repo. Same gates as
# F-Droid (OSI license, fresh, description, no anti-features
# in-store; sole-anti external-only), dedup by package against
# everything already listed, Xposed modules skipped (managers
# are fine, modules are not store apps). Own per-run cap so
# the first import is not starved by the GitHub/F-Droid pools.
IZZY_MAX_ADD_PER_RUN = 300


def izzy_screenshot_groups(meta):
    """Ordered [[official URLs]] from IzzyOnDroid index-v2
    metadata. Its screenshots shape is kind -> locale -> shots
    (F-Droid's is locale -> kind), and each shot name is a
    repo-root path, so URLs are base + name verbatim."""
    all_shots = (meta or {}).get("screenshots")
    if not isinstance(all_shots, dict):
        return []
    groups = []
    for kind in ("phone", "sevenInch", "tenInch"):
        per_locale = all_shots.get(kind)
        if not isinstance(per_locale, dict):
            continue
        locales = [loc for loc in FDROID_LOCALES
                   if loc in per_locale]
        locales += sorted(loc for loc in per_locale
                          if isinstance(loc, str)
                          and loc not in FDROID_LOCALES)
        for locale in locales:
            urls = []
            for shot in per_locale.get(locale) or []:
                name = shot.get("name") \
                    if isinstance(shot, dict) else None
                if isinstance(name, str) and name.strip():
                    urls.append(IZZY_REPO_BASE + "/"
                                + name.strip().lstrip("/"))
            if urls:
                groups.append(_dedupe(urls))
    return groups


def discover_izzyondroid(known_packages, now, existing=None):
    """New IzzyOnDroid apps passing the F-Droid gates.

    Returns (passed, held) like discover_fdroid: passed entries
    carry deferred image candidates in the same private fields,
    sole-anti-feature apps come back external-only (official
    IzzyOnDroid page jump, never an in-store download), and
    already-listed IzzyOnDroid apps that gain anti-features (or
    go stale while external) drop back to held, same as F-Droid.
    """
    out, held = [], []
    try:
        req = urllib.request.Request(IZZY_INDEX_URL)
        req.add_header("User-Agent", USER_AGENT)
        with urllib.request.urlopen(req, timeout=120) as resp:
            index = json.loads(resp.read().decode("utf-8", "replace"))
    except Exception as e:
        print(f"WARN izzyondroid index failed: {e}", file=sys.stderr)
        return out, held
    packages = index.get("packages", {})
    existing_by_pkg = {
        e["packageName"]: e for e in (existing or [])
        if e.get("packageName")
        and (e.get("source") or {}).get("type") == "izzyondroid"}
    dropped = []
    for pkg, entry in existing_by_pkg.items():
        info = packages.get(pkg)
        if info is None:
            continue
        anti = fdroid_anti_features(info)
        entry["antiFeatures"] = anti
        updated_ms = (info.get("metadata") or {}).get(
            "lastUpdated") or 0
        updated = datetime.fromtimestamp(
            updated_ms / 1000, timezone.utc) if updated_ms else None
        reason = None
        if entry.get("downloadPolicy") == "external":
            if is_stale_release(updated, now):
                reason = (f"listed app dropped: not updated "
                          f"within {MAX_RELEASE_AGE_DAYS} days")
        elif anti:
            reason = (f"listed app dropped: "
                      f"{anti_feature_reason(anti)}")
        if reason:
            dropped.append(entry)
            held.append({
                "repo": f"izzyondroid:{pkg}",
                "name": entry.get("name"),
                "author": entry.get("author"),
                "description": entry.get("description", ""),
                "license": entry.get("license"),
                "stars": 0, "packageName": pkg,
                "antiFeatures": anti,
                "checkedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
                "reasons": [reason],
            })
    if dropped and existing is not None:
        dropped_ids = {id(e) for e in dropped}
        existing[:] = [e for e in existing
                       if id(e) not in dropped_ids]
    checked = 0
    rows = sorted(
        packages.items(),
        key=lambda kv: (-((kv[1].get("metadata") or {}).get(
            "lastUpdated") or 0), kv[0]))
    for pkg, info in rows:
        if pkg in known_packages:
            continue
        meta = info.get("metadata", {})
        name, summary, anti, reasons = fdroid_gate_reasons(
            pkg, info, now)
        # Modules are not store apps (user rule); the Xposed
        # category is IzzyOnDroid's module shelf.
        if "Xposed" in (meta.get("categories") or []):
            reasons = reasons + ["Xposed module category skipped"]
        # A build with native code for no ARM ABI cannot install
        # on the phones this store serves.
        versions = info.get("versions") or {}
        if versions:
            best = max(
                versions.values(),
                key=lambda v: (v.get("manifest") or {}).get(
                    "versionCode") or 0)
            native = (best.get("manifest") or {}).get("nativecode")
            if native and not any(
                    abi in native for abi in
                    ("arm64-v8a", "armeabi-v7a", "armeabi")):
                reasons = reasons + [
                    f"no ARM build: {','.join(native)}"]
        checked += 1
        record = {
            "repo": f"izzyondroid:{pkg}", "name": name,
            "author": meta.get("authorName") or "IzzyOnDroid",
            "description": clean_text(summary, DESCRIPTION_LIMIT),
            "license": meta.get("license"),
            "stars": 0, "packageName": pkg,
            "antiFeatures": anti,
            "checkedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
        }
        sole_anti = bool(reasons) and all(
            r.startswith("anti-features") for r in reasons)
        if reasons and not sole_anti:
            record["reasons"] = reasons
            held.append(record)
            continue
        slug = re.sub(r"[^a-z0-9]+", "-", pkg.lower()).strip("-")
        icon_candidates = []
        icons = meta.get("icon") or {}
        if isinstance(icons, dict):
            for locale in FDROID_LOCALES + tuple(sorted(
                    loc for loc in icons
                    if loc not in FDROID_LOCALES)):
                icon_name = (icons.get(locale) or {}).get("name") \
                    if isinstance(icons.get(locale), dict) else None
                if icon_name:
                    icon_candidates.append(
                        IZZY_REPO_BASE + "/"
                        + icon_name.strip().lstrip("/"))
        _cat = fdroid_store_category(meta.get("categories"))
        if _cat == "自动发现":
            _cat, _src = filed_category_or_fallback(
                None, name, record["description"])
        else:
            _src = "izzyondroid"
        entry_out = {
            "screenshots": [],
            "_fdroidIconCandidates": _dedupe(icon_candidates),
            "_fdroidScreenshotGroups": izzy_screenshot_groups(meta),
            "id": f"auto-izzy-{slug}", "name": name,
            "author": record["author"],
            "category": _cat, "categorySource": _src,
            "repoCategories": fdroid_category_names(
                meta.get("categories")),
            "description": record["description"],
            "intro": clean_intro(None, summary),
            "packageName": pkg,
            "license": meta.get("license"), "iconUrl": None,
            "antiFeatures": anti,
            "permissions": fdroid_entry_permissions(info),
            "origin": "auto",
            "source": {"type": "izzyondroid", "package": pkg},
        }
        if sole_anti:
            best = max(
                versions.values(),
                key=lambda v: (v.get("manifest") or {}).get(
                    "versionCode") or 0,
                default={})
            updated_ms = meta.get("lastUpdated") or 0
            entry_out.update({
                "id": f"ext-izzy-{slug}",
                "category": "官方外链",
                "suggestedCategory": _cat,
                "downloadPolicy": "external",
                "version": (best.get("manifest") or {}).get(
                    "versionName", ""),
                "publishedAt": datetime.fromtimestamp(
                    updated_ms / 1000, timezone.utc).strftime(
                        "%Y-%m-%dT%H:%M:%SZ")
                if updated_ms else None,
                "sourceUrl":
                    f"https://apt.izzysoft.de/packages/{pkg}/",
            })
        out.append(entry_out)
    print(f"discovery izzyondroid: checked {checked}, "
          f"passed {len(out)}, held {len(held)}")
    return out, held


def enrich_fdroid_images(entry):
    """Verify official F-Droid icon/screenshots for ONE entry being
    added (deferred from discover_fdroid, see there). First icon
    candidate that really serves an image wins; first screenshot
    group with verified shots wins whole, locales/kinds never
    mixed; verify_screenshot, not verify_image (v2.2 dimension
    gate, unknown dimensions still pass). The private candidate
    fields are always popped so they never reach discovered.json."""
    icon_candidates = entry.pop("_fdroidIconCandidates", []) or []
    shot_groups = entry.pop("_fdroidScreenshotGroups", []) or []
    icon = None
    for candidate in icon_candidates:
        if verify_image(candidate):
            icon = candidate
            break
    entry["iconUrl"] = icon
    shots = []
    for urls in shot_groups:
        group_shots = [u for u in urls[:12]
                       if verify_screenshot(u)][:6]
        if group_shots:
            shots = group_shots
            break
    entry["screenshots"] = shots
    return entry


EXTERNAL_RECHECK_CAP = 20
IMAGE_GAP_BACKFILL_CAP = 10


def backfill_discovered_image_gaps(discovered, cap=IMAGE_GAP_BACKFILL_CAP,
                                   icon_prober=None,
                                   screenshot_prober=None,
                                   screenshot_status=None,
                                   expanded_icon_prober=None,
                                   expanded_screenshot_prober=None):
    """Gap-targeted icon/screenshot backfill for already-discovered
    entries: only entries actually missing a component — plus,
    since v2.2, entries thin on screenshots (1-3, below the
    SCREENSHOT_THIN_LIMIT quality grades to) — are probed (hard
    gaps first, both-missing then stars; thin top-ups after), at
    most `cap` entries per run. Missing components try the standard
    verified official trees first, then the expanded trees
    (probe_expanded_*; v2.2, previously only crawl.py had them, so
    discovered.json itself never healed from those folders); a thin
    entry is topped up from the expanded trees only and merged
    deduped, counting only when the list grows. Entries added this
    run were just probed, so callers run this on the pre-existing
    list. Returns a summary dict for candidates.json with v2.2
    review fields (thin/topped-up counts, capped-out ids,
    screenshot coverage before/after, fill rate, official-source /
    no-mirror stamps); still-missing/thin lists cover capped-out
    entries too, so the remaining gap is never hidden. Probers are
    injectable for tests; an injected screenshot_prober serves both
    missing and thin entries unless an expanded one is given too."""
    expanded_icon_prober = expanded_icon_prober or probe_expanded_icon
    expanded_screenshot_prober = expanded_screenshot_prober \
        or probe_expanded_screenshots

    def default_icon(entry):
        found = probe_icon((entry.get("source") or {}).get("repo"),
                           entry.get("packageName"))
        return found or expanded_icon_prober(entry)

    def default_shots(entry):
        found = probe_screenshots(
            (entry.get("source") or {}).get("repo"),
            entry.get("packageName"))
        return found or expanded_screenshot_prober(entry)

    icon_prober = icon_prober or default_icon
    injected_shots = screenshot_prober is not None
    screenshot_prober = screenshot_prober or default_shots

    def missing(entry):
        need = []
        if not (isinstance(entry.get("iconUrl"), str)
                and entry["iconUrl"].strip()):
            need.append("icon")
        if not _valid_screenshots(entry):
            need.append("screenshots")
        return need

    def thin(entry):
        return 0 < len(_valid_screenshots(entry)) \
            < SCREENSHOT_THIN_LIMIT

    # Dimension gate on already-listed screenshots: provably
    # non-screenshot images are purged (entry then joins the gap
    # queue below); unknown dimensions stay. Checker injectable
    # via screenshot_status for tests.
    def _filter_entry(entry):
        shots = entry.get("screenshots")
        if isinstance(shots, list) and shots:
            entry["screenshots"] = filter_screenshots(
                shots, checker=screenshot_status)
        return entry
    with ThreadPoolExecutor(max_workers=16) as pool:
        list(pool.map(_filter_entry, discovered))
    coverage_before = screenshot_coverage_snapshot(discovered)
    queue = [(e, missing(e), thin(e)) for e in discovered]
    queue = [(e, need, is_thin) for e, need, is_thin in queue
             if need or is_thin]
    queue.sort(key=lambda item: (
        0 if item[1] else 1,
        -len(item[1]),
        -(item[0].get("stars") if isinstance(item[0].get("stars"), int)
          and not isinstance(item[0].get("stars"), bool) else 0),
        str(item[0].get("id") or "")))
    filled_icon, filled_shots, topped_shots = [], [], []
    attempted = attempted_shots = 0
    # Probes run in parallel (network-bound); results are applied
    # in queue order so filled/topped lists stay deterministic.
    def _probe(item):
        entry, need, is_thin = item
        icon = icon_prober(entry) if "icon" in need else None
        shots = None
        if "screenshots" in need or is_thin:
            if "screenshots" in need or injected_shots:
                shots = screenshot_prober(entry)
            else:
                shots = expanded_screenshot_prober(entry)
        return icon, shots
    todo = queue[:max(0, cap)]
    with ThreadPoolExecutor(max_workers=16) as pool:
        probed = list(pool.map(_probe, todo))
    for (entry, need, is_thin), (icon, found) in zip(todo, probed):
        attempted += 1
        if "icon" in need and icon:
            entry["iconUrl"] = icon
            filled_icon.append(entry.get("id"))
        if "screenshots" in need or is_thin:
            attempted_shots += 1
            if found:
                existing = _valid_screenshots(entry)
                merged = _dedupe(
                    existing + [u for u in found
                                if isinstance(u, str) and u.strip()]
                )[:6]
                if len(merged) > len(existing):
                    entry["screenshots"] = merged
                    if existing:
                        topped_shots.append(entry.get("id"))
                    else:
                        filled_shots.append(entry.get("id"))
    still_icon = [e.get("id") for e, need, _t in queue
                  if "icon" in need and "icon" in missing(e)]
    still_shots = [e.get("id") for e, need, _t in queue
                   if "screenshots" in need
                   and "screenshots" in missing(e)]
    still_thin = [e.get("id") for e, _n, is_thin in queue
                  if is_thin and thin(e)]
    capped_out = [e.get("id")
                  for e, _n, _t in queue[max(0, cap):]]
    return {
        "cap": cap,
        "attemptedCount": attempted,
        "attemptedScreenshotCount": attempted_shots,
        "gapEntryCount": len(queue),
        "screenshotGapCount": sum(
            1 for _e, need, _t in queue if "screenshots" in need),
        "thinScreenshotCount": sum(
            1 for _e, _n, is_thin in queue if is_thin),
        "thinScreenshotLimit": SCREENSHOT_THIN_LIMIT,
        "cappedOut": capped_out,
        "cappedOutCount": len(capped_out),
        "filledIcon": filled_icon,
        "filledIconCount": len(filled_icon),
        "filledScreenshots": filled_shots,
        "filledScreenshotsCount": len(filled_shots),
        "toppedUpScreenshots": topped_shots,
        "toppedUpScreenshotsCount": len(topped_shots),
        "screenshotFillRatePercent": round(
            100.0 * (len(filled_shots) + len(topped_shots))
            / attempted_shots, 1) if attempted_shots else None,
        "stillMissingIcon": still_icon,
        "stillMissingIconCount": len(still_icon),
        "stillMissingScreenshots": still_shots,
        "stillMissingScreenshotsCount": len(still_shots),
        "stillThinScreenshots": still_thin,
        "stillThinScreenshotsCount": len(still_thin),
        "screenshotCoverageBefore": coverage_before,
        "screenshotCoverageAfter": screenshot_coverage_snapshot(
            discovered),
        "officialSourceOnly": True,
        "mirrorAllowed": False,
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
    # Per-entry checks are network-bound and independent (each
    # mutates only its own entry): run them in parallel, assemble
    # outcomes in the original order.
    def _check_one(entry):
        repo = entry["source"]["repo"]
        repo_info = {}
        if not injected_latest_only:
            try:
                repo_info = fetch_repo(repo) or {}
            except urllib.error.HTTPError as e:
                if e.code == 404:
                    return ("dropped", _external_drop_record(
                        entry, repo, now, "repository no longer exists"))
                return ("unknown", None)
            except Exception:
                return ("unknown", None)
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
                return ("dropped", _external_drop_record(
                    entry, repo, now, reason))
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
                return ("dropped", _external_drop_record(
                    entry, repo, now, "no GitHub release"))
            return ("unknown", None)
        except Exception:
            return ("unknown", None)
        if not release or release.get("prerelease") \
                or release.get("draft"):
            return ("dropped", _external_drop_record(
                entry, repo, now,
                "latest release is prerelease/draft or missing"))
        if is_stale_release(release.get("published_at"), now):
            return ("dropped", _external_drop_record(
                entry, repo, now,
                f"latest release older than {MAX_RELEASE_AGE_DAYS} days"))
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
                    category, source = \
                        filed_category_or_fallback(
                            entry.get("topics"), entry.get("name"),
                            entry.get("description"))
                    entry["category"] = category
                    entry["categorySource"] = source
                return ("promoted", {
                    "repo": repo, "id": entry.get("id"),
                    "license": entry.get("license"),
                    "version": entry.get("version"),
                    "packageName": entry.get("packageName"),
                })
            return ("blocked", entry.get("id"))
        return ("kept", None)
    todo = [e for e in order if id(e) in checked_ids]
    with ThreadPoolExecutor(max_workers=12) as pool:
        outcomes = list(pool.map(_check_one, todo))
    for entry, (kind, payload) in zip(todo, outcomes):
        if kind == "dropped":
            dropped.append(payload)
            dropped_ids.add(id(entry))
        elif kind == "promoted":
            promoted.append(payload)
        elif kind == "blocked":
            blocked.append(payload)
        elif kind == "unknown":
            unknown += 1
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


# Candidate-reason taxonomy for the v2.1 discovery quality review
# (发现质量复盘): every held-back record's free-text reasons bucket
# into one kind each, checked in this order so e.g. a cap-held
# license case counts as cap demand, not a license failure, and a
# duplicate package counts as duplicate, not package trouble.
_CANDIDATE_REASON_KINDS = (
    ("cap-held", ("held by per-run cap", "held by external per-run cap")),
    ("duplicate", ("duplicate package",)),
    ("anti-features", ("anti-features",)),
    ("license", ("license", "no license")),
    ("stale-release", ("older than", "not updated within",
                       "not pushed within")),
    ("deferred", ("check deferred",)),
    ("no-apk", ("no arm64/universal apk", "no github release",
                "no versions in f-droid")),
    ("apk-size", ("apk size outside",)),
    ("package", ("package name not extractable",
                 "package already in catalog")),
    ("wording", ("mod/crack-style wording",)),
    ("stars", ("stars <",)),
    ("repo-state", ("is a fork", "archived/disabled",
                    "store owner's own app",
                    "repository no longer exists",
                    "repository is a fork", "prerelease/draft")),
    ("no-description", ("no description",)),
    ("dropped-listed", ("dropped:", "listing dropped")),
)


def _candidate_reason_kind(reason):
    text = reason.casefold() if isinstance(reason, str) else ""
    for kind, needles in _CANDIDATE_REASON_KINDS:
        if any(needle in text for needle in needles):
            return kind
    return "other"


def discovery_quality_report(candidates, added, added_external,
                             discovered, *, checked=0, passed_count=0,
                             external_count=0, fdroid_passed_count=0,
                             category_counts_before=None, queries=None,
                             gap_order=None, category_backfill=None,
                             max_add=None):
    """发现质量复盘 (v2.1): one top-level `discoveryQuality` object
    reviewing this run's funnel — how many were checked, passed,
    held and why (reason taxonomy with the top blocker named), how
    complete the additions are (icon/screenshots/permissions, stars,
    category filing), and whether the category gaps actually
    narrowed. Report only: it reads finished records, gates nothing,
    and stamps the unchanged gates/caps/deadline plus the no-mirror
    rule so a reader can verify nothing moved. v2.2 embeds the
    分类回填效果复盘 headline (`categoryBackfill`, from
    _category_backfill_review) when the caller ran the backfill.
    Garbage counts as
    absent, never raises; percents are None over an empty base."""
    def rows(value):
        return [r for r in value if isinstance(r, dict)] \
            if isinstance(value, (list, tuple)) else []

    def pct(count, base):
        return round(100.0 * count / base, 1) if base else None

    def tally(values):
        out = {}
        for value in values:
            if isinstance(value, str) and value:
                out[value] = out.get(value, 0) + 1
        return dict(sorted(out.items()))

    candidates, added = rows(candidates), rows(added)
    added_external, discovered = rows(added_external), rows(discovered)
    reason_counts = {}
    for record in candidates:
        for reason in record.get("reasons") or []:
            kind = _candidate_reason_kind(reason)
            reason_counts[kind] = reason_counts.get(kind, 0) + 1
    # Anti-feature breakdown by name (2026-12-22 diagnosis):
    # the blanket kind hid that NonFreeNet/TetheredNet were
    # 562 of 589 held while Tracking/Ads were 49 - the gate
    # stays exactly as strict, but the report now names the
    # split (and how many were held by anti-features alone)
    # so the blocker is never a single opaque number again.
    anti_counts = {}
    anti_sole_counts = {}
    for record in candidates:
        names = [n for n in (record.get("antiFeatures") or [])
                 if isinstance(n, str) and n]
        if not names:
            for reason in record.get("reasons") or []:
                if isinstance(reason, str) and \
                        "anti-features exclude" in reason:
                    names = [n.strip().split(" (")[0]
                             for n in reason.split(":", 1)[-1]
                             .split(",") if n.strip()]
        for name in names:
            anti_counts[name] = anti_counts.get(name, 0) + 1
        if names and len(record.get("reasons") or []) == 1:
            for name in names:
                anti_sole_counts[name] = \
                    anti_sole_counts.get(name, 0) + 1
    anti_counts = dict(sorted(
        anti_counts.items(), key=lambda kv: (-kv[1], kv[0])))
    anti_sole_counts = dict(sorted(
        anti_sole_counts.items(), key=lambda kv: (-kv[1], kv[0])))
    reason_total = sum(reason_counts.values())
    reason_counts = dict(sorted(reason_counts.items(),
                                key=lambda kv: (-kv[1], kv[0])))
    top_blocker = None
    if reason_counts:
        kind, count = next(iter(reason_counts.items()))
        top_blocker = {"kind": kind, "count": count,
                       "sharePercent": pct(count, reason_total)}
    additions = added + added_external
    stars = sorted(e["stars"] for e in additions
                   if isinstance(e.get("stars"), int)
                   and not isinstance(e.get("stars"), bool))
    def has(entry, key):
        value = entry.get(key)
        if isinstance(value, (list, tuple)):
            return any(isinstance(v, str) and v.strip() for v in value)
        return isinstance(value, str) and bool(value.strip())
    before = {c: (category_counts_before or {}).get(c, 0)
              for c in STORE_CATEGORIES}
    after = category_counts(discovered)
    thinnest = min(STORE_CATEGORIES,
                   key=lambda c: (after[c], STORE_CATEGORIES.index(c)))
    checked = checked if isinstance(checked, int) \
        and not isinstance(checked, bool) and checked > 0 else 0
    return {
        "funnel": {
            "checkedGithub": checked,
            "passedGithub": passed_count,
            "externalGithub": external_count,
            "fdroidPassed": fdroid_passed_count,
            "added": len(added),
            "addedExternal": len(added_external),
            "candidateRecords": len(candidates),
            "githubPassRatePercent": pct(passed_count, checked),
            "addedPerCheckedPercent": pct(len(additions), checked),
        },
        "heldReasons": {
            "countsByKind": reason_counts,
            "totalReasons": reason_total,
            "sharePercentByKind": {
                kind: pct(count, reason_total)
                for kind, count in reason_counts.items()},
            "topBlocker": top_blocker,
            "antiFeatureCounts": anti_counts,
            "antiFeatureSoleCounts": anti_sole_counts,
            "capHeldCount": reason_counts.get("cap-held", 0),
            "duplicateCount": reason_counts.get("duplicate", 0),
            "suggestedCategories": tally(
                r.get("suggestedCategory") for r in candidates),
        },
        "addedQuality": {
            "count": len(additions),
            "withIconPercent": pct(
                sum(1 for e in additions if has(e, "iconUrl")),
                len(additions)),
            "withScreenshotsPercent": pct(
                sum(1 for e in additions if has(e, "screenshots")),
                len(additions)),
            "withPermissionsPercent": pct(
                sum(1 for e in additions if has(e, "permissions")),
                len(additions)),
            "medianStars": stars[len(stars) // 2] if stars else None,
            "filedByCategory": tally(
                e.get("category") for e in additions
                if e.get("category") in STORE_CATEGORIES),
            "filedBySource": tally(
                e.get("categorySource") for e in additions),
            "uncategorizedCount": sum(
                1 for e in additions
                if e.get("category") in (None, "", "自动发现")),
        },
        "categoryGap": {
            "countsBefore": before,
            "countsAfterDiscovered": after,
            "gapOrderBefore": list(gap_order or []),
            "thinnestCategory": {"category": thinnest,
                                 "discoveredCount": after[thinnest]},
            "stillUncategorizedDiscovered": sum(
                1 for e in discovered
                if e.get("category") in (None, "", "自动发现")),
            "queriesUsed": list(queries or []),
        },
        "categoryBackfill": _category_backfill_review(
            category_backfill),
        "gatesUnchanged": {
            "minStars": MIN_STARS,
            "maxPushAgeDays": MAX_PUSH_AGE_DAYS,
            "maxReleaseAgeDays": MAX_RELEASE_AGE_DAYS,
            "maxAddPerRun": max_add if isinstance(max_add, int)
            and not isinstance(max_add, bool) and max_add > 0
            else MAX_ADD_PER_RUN,
            "maxExternalPerRun": MAX_EXTERNAL_PER_RUN,
            "deadlineUtc": DEADLINE_UTC,
        },
        "officialSourceOnly": True,
        "mirrorAllowed": False,
        "text": (
            f"发现复盘：查 {checked}、过 {passed_count}、"
            f"新增 {len(added)}+外链 {len(added_external)}、"
            f"候选 {len(candidates)}"
            + (f"，最大拦路 {top_blocker['kind']} "
               f"{top_blocker['count']} 条"
               f"（{top_blocker['sharePercent']}%）"
               if top_blocker else "")
            + f"；分类最薄 {thinnest}（发现里 {after[thinnest]} 个），"
              f"未分类发现剩 "
              f"{sum(1 for e in discovered if e.get('category') in (None, '', '自动发现'))} 个"),
    }


def main():
    if recent_run_skip():
        print("previous discovery report is under 20 minutes "
              "old; skipping this scheduled trigger "
              "(manual dispatch still runs)")
        return 0
    if deadline_passed():
        print(f"continuous discovery deadline {DEADLINE_UTC} passed; "
              "skipping scheduled run (manual dispatch still works, "
              "unset DISCOVERY_DEADLINE_UTC to re-enable)")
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
    max_add = max_add_per_run()
    # Cross-run probe cache: previous discovery's copy plus the
    # catalog crawl's copy (etags.json), whichever is fresher per
    # URL. Unchanged links/images are not re-probed; new apps are.
    probe_cache_load(previous_candidates.get("probeCache"))
    if ETAG_FILE.exists():
        try:
            probe_cache_load(json.loads(
                ETAG_FILE.read_text(encoding="utf-8"))
                .get("__probeCache__"))
        except Exception:
            pass
    _t0 = time.monotonic()
    _lap_at = [_t0]

    def lap(name):
        now_s = time.monotonic()
        print(f"timing: {name} {now_s - _lap_at[0]:.1f}s "
              f"(total {now_s - _t0:.1f}s)", flush=True)
        _lap_at[0] = now_s
    print(f"discovery: max_add={max_add} "
          f"(scheduled default {MAX_ADD_PER_RUN})", flush=True)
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
    # Category completion on the pre-existing list, before the gap
    # counts below seed this run's queries.
    category_backfill = backfill_discovered_categories(discovered)
    print(f"discovery categories: {category_backfill['text']} "
          f"{category_backfill['filedByCategory']}")
    lap("external recheck + dedupe + categories")
    image_gap_backfill = backfill_discovered_image_gaps(discovered)
    lap("image gap backfill")
    print(f"discovery image gaps: attempted "
          f"{image_gap_backfill['attemptedCount']}/"
          f"{image_gap_backfill['gapEntryCount']} gap entries, filled "
          f"icon {image_gap_backfill['filledIconCount']}, screenshots "
          f"{image_gap_backfill['filledScreenshotsCount']} + topped "
          f"up {image_gap_backfill['toppedUpScreenshotsCount']}/"
          f"{image_gap_backfill['thinScreenshotCount']} thin, still "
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
    gap_order = gap_category_order(counts, seed)
    queries = select_queries(seed, counts)
    print(f"discovery: seed {seed}, sort={sort}, page={page}, "
          f"category counts={counts}, "
          f"gap order={gap_order}, "
          f"queries={queries}")
    # Efficiency (v6.94.0): repos rejected in the last
    # 7 days are not rechecked (release/package API
    # calls saved); they rotate back after a week.
    recent_rejects = set()
    for rec in previous_candidates.get("candidates", []):
        checked_at = parse_time(rec.get("checkedAt"))
        if checked_at and now - checked_at < timedelta(days=7):
            if not rec.get("repo"):
                continue
            reasons = rec.get("reasons") or []
            # Deferred checks proved nothing: recheck next
            # run. Legacy sole "no GitHub release" records
            # from before the deferred fix (2026-12-23)
            # may be rate-limit false negatives, so they
            # get one fresh check under the new rule; a
            # true 404 re-records after the cutoff and
            # then rotates normally.
            if reasons and all(
                    r.startswith("check deferred")
                    for r in reasons):
                continue
            if reasons == ["no GitHub release"] and \
                    checked_at < datetime(
                        2026, 12, 23, tzinfo=timezone.utc):
                continue
            recent_rejects.add(rec["repo"].lower())
    # Parallel search (v2.9.0): queries shard across workers,
    # all drawing from the one SEARCH_LIMITER budget above.
    def run_shard(shard):
        items = []
        for q in shard:
            query = (f"{q} {search_star_band(seed)} "
                     f"pushed:>{pushed_after} "
                     "archived:false fork:false")
            # v10.129.0: Search serves only the first
            # 1000 results per query (per_page=100 ->
            # pages 1-10; 11+ is a 422 that used to
            # waste whole runs). v10.137.0: the walk is
            # bidirectional (next_probe_page) - empty
            # deep pages probe shallower instead of
            # ending the query with zero yield, all-
            # known pages probe deeper; at most 6
            # probes per query, same rate bucket,
            # gates unchanged.
            pg, seen, unknown_found = page, set(), 0
            total_got = 0
            for _probe in range(6):
                if pg is None or pg in seen:
                    break
                seen.add(pg)
                url = ("https://api.github.com/search/repositories?q="
                       + urllib.parse.quote(query)
                       + f"&sort={sort}&order=desc"
                         f"&per_page=100&page={pg}")
                try:
                    data = api(url)
                except Exception as e:
                    print(f"WARN search failed {q}: {e}",
                          file=sys.stderr)
                    break
                got = data.get("items", [])
                items.extend(got)
                total_got += len(got)
                unknown_found += fresh_unknown_count(
                    got, known_repos, recent_rejects)
                pg = next_probe_page(
                    pg, len(got), unknown_found, seen)
            # v10.234.0: a band walk that returned
            # literally nothing means the topic does
            # not exist; widening stars cannot help,
            # so skip the band fallback and spend
            # that probe on the keyword retry below.
            if unknown_found < 5 and total_got > 0:
                url = ("https://api.github.com/search/repositories?q="
                       + urllib.parse.quote(
                           band_fallback_query(q, pushed_after))
                       + f"&sort={sort}&order=desc"
                         "&per_page=100&page=1")
                try:
                    got = api(url).get("items", [])
                    items.extend(got)
                    unknown_found += fresh_unknown_count(
                        got, known_repos, recent_rejects)
                except Exception as e:
                    print(f"WARN search fallback failed {q}: {e}",
                          file=sys.stderr)
            if unknown_found < 5:
                relaxed = relaxed_topic_query(q, pushed_after)
                if relaxed:
                    # Keyword search sorted by stars
                    # returns known giants on page 1;
                    # recently-updated surfaces fresh
                    # unknown apps instead. Gates in
                    # the query and in _check_repo are
                    # exactly as before.
                    url = ("https://api.github.com/search/repositories?q="
                           + urllib.parse.quote(relaxed)
                           + "&sort=updated&order=desc"
                             "&per_page=100&page=1")
                    try:
                        items.extend(api(url).get("items", []))
                    except Exception as e:
                        print(f"WARN search relaxed failed {q}: {e}",
                              file=sys.stderr)
        return items

    found = {}
    with ThreadPoolExecutor(max_workers=SEARCH_WORKERS) as pool:
        for items in pool.map(run_shard, shard_queries(queries)):
            for item in items:
                found[item["full_name"].lower()] = item

    print(f"discovery: {len(found)} repos from search")
    lap("github search")
    candidates = list(dropped_external) + duplicate_records
    passed, external = [], []
    # Candidate checks (release + package extraction per repo) are
    # network-bound and independent: parallel over the same
    # star-ordered, cap-bounded selection the serial loop checked,
    # all drawing from the shared CORE_LIMITER budget in api().
    # Outcomes assemble in selection order, so passed/external/
    # candidate ordering is unchanged.
    # Core-budget cap: each check spends >=1 core call
    # from the 850/hr bucket, so checking the full
    # MAX_CHECK_PER_RUN (2200) would pace past the job
    # timeout and lose the whole run. 900 checks fit a
    # run alongside Crawl's share; free-gate
    # passers are checked first, so yield per check is
    # the highest slice, and the rotation reaches the
    # rest in later runs.
    to_check = github_check_order(
        found.values(), known_repos, recent_rejects, now,
        cap=min(MAX_CHECK_PER_RUN, 900))
    print(f"discovery: skipped {len(recent_rejects)} "
          "recently-rejected repos before API checks")
    checked = len(to_check)

    def _check_repo(repo):
        full = repo["full_name"]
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
            reasons.append("seeded in curated list; not auto-discovered")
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
            except urllib.error.HTTPError as e:
                # Only a 404 proves there is no release. A
                # 403/429/5xx is the rate budget or GitHub
                # itself: defer, never record as a gate
                # failure (that mislabel zeroed whole runs
                # and poisoned real apps for 7 days).
                if e.code == 404:
                    reasons.append("no GitHub release")
                else:
                    reasons.append(
                        "check deferred: release lookup "
                        f"failed (HTTP {e.code})")
            except Exception:
                reasons.append(
                    "check deferred: release lookup failed")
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
            "topics": [t for t in repo.get("topics") or []
                       if isinstance(t, str)][:20],
        }
        record["suggestedCategory"] = infer_store_category(
            record["topics"], repo["name"], desc)[0]
        bucket = discovery_bucket(reasons, package)
        if bucket == "passed":
            return ("passed", repo, record, asset)
        elif bucket == "external":
            # Legit official project, only the license blocks in-store
            # download: list as external-only, button jumps to GitHub.
            record["version"] = (release.get("tag_name", "").lstrip("v")
                                 if release else "")
            record["publishedAt"] = release.get("published_at") if release else None
            return ("external", repo, record, None)
        record["reasons"] = reasons
        return ("candidate", repo, record, None)
    with ThreadPoolExecutor(max_workers=16) as pool:
        outcomes = list(pool.map(_check_repo, to_check))
    for bucket, repo, record, asset in outcomes:
        if bucket == "passed":
            passed.append((repo, record, asset))
        elif bucket == "external":
            external.append((repo, record))
        else:
            candidates.append(record)
    lap("github candidate checks")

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
        if len(added) >= max_add:
            if claim_or_report(record):
                record["reasons"] = [
                    f"passed gates; held by per-run cap {max_add}"]
                candidates.append(record)
            continue
        if not claim_or_report(record):
            continue
        slug = re.sub(r"[^a-z0-9]+", "-", repo["name"].lower()).strip("-")
        # Fix (v6.88.0): repo-name-only ids collided
        # (three "auto-android"); prefix the owner when
        # the plain id is already taken.
        existing_ids = {e.get("id") for e in curated + discovered}
        if f"auto-{slug}" in existing_ids:
            owner = re.sub(
                r"[^a-z0-9]+", "-",
                repo["owner"]["login"].lower()).strip("-")
            slug = f"{owner}-{slug}"
        filed_category, filed_source = \
            filed_category_or_fallback(
                record.get("topics"), repo["name"],
                record["description"])
        entry = {
            "id": f"auto-{slug}",
            "name": repo["name"],
            "author": repo["owner"]["login"],
            "category": filed_category,
            "categorySource": filed_source,
            "topics": record.get("topics") or [],
            "description": record["description"],
            "intro": clean_intro(None, record["description"]),
            "packageName": record["packageName"],
            "license": record["license"],
            # Enriched in parallel after selection (see below).
            "iconUrl": None, "screenshots": [], "permissions": [],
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
            # Enriched in parallel after selection (see below).
            "iconUrl": None, "screenshots": [], "permissions": [],
            "topics": record.get("topics") or [],
            "suggestedCategory": record.get("suggestedCategory"),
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
    fdroid_category_stats = {}
    fd_passed, fd_held = discover_fdroid(
        known_packages, now, existing=discovered, seed=seed,
        stats=fdroid_category_stats)
    # F-Droid re-files happen after the GitHub category backfill;
    # fold them into the same 复盘 summary so the run's total
    # category movement reads in one place.
    category_backfill.update(fdroid_category_stats)
    category_backfill["totalFiledIncludingFdroid"] = (
        category_backfill["filedCount"]
        + fdroid_category_stats.get("fdroidRefiledCount", 0))
    candidates.extend(fd_held)
    # Same health-aware ranking as the GitHub pools before the cap
    # slice; stable, so equal scores keep discover_fdroid's
    # check order (fresh F-Droid entries carry no health stamp and
    # stay neutral). Cap and gates unchanged.
    fd_passed.sort(key=lambda e: -sort_score(e, now))
    fd_in_store = [e for e in fd_passed
                   if e.get("downloadPolicy") != "external"]
    fd_external = [e for e in fd_passed
                   if e.get("downloadPolicy") == "external"]
    fdroid_passed_count = len(fd_in_store)
    room = max(0, max_add - len(added))
    for entry in fd_in_store[:room]:
        discovered.append(entry)
        added.append(entry)
        known_packages.add(entry["packageName"])
    # Sole-anti F-Droid listings share the external cap
    # with non-OSI GitHub listings; they never consume
    # in-store room and never download in-store.
    ext_room = max(0, MAX_EXTERNAL_PER_RUN - len(added_external))
    for entry in fd_external[:ext_room]:
        discovered.append(entry)
        added_external.append(entry)
        known_packages.add(entry["packageName"])
    fd_overflow = fd_in_store[room:] + fd_external[ext_room:]
    lap("fdroid discovery (images deferred)")
    # IzzyOnDroid discovery, same gates, dedup across sources.
    # Own in-store cap (first import must not starve behind the
    # GitHub/F-Droid pools); external listings share the external
    # cap with the other sources.
    iz_passed, iz_held = discover_izzyondroid(
        known_packages, now, existing=discovered)
    candidates.extend(iz_held)
    iz_passed.sort(key=lambda e: -sort_score(e, now))
    iz_in_store = [e for e in iz_passed
                   if e.get("downloadPolicy") != "external"]
    iz_external = [e for e in iz_passed
                   if e.get("downloadPolicy") == "external"]
    izzy_passed_count = len(iz_in_store)
    for entry in iz_in_store[:IZZY_MAX_ADD_PER_RUN]:
        discovered.append(entry)
        added.append(entry)
        known_packages.add(entry["packageName"])
    ext_room = max(0, MAX_EXTERNAL_PER_RUN - len(added_external))
    for entry in iz_external[:ext_room]:
        discovered.append(entry)
        added_external.append(entry)
        known_packages.add(entry["packageName"])
    iz_overflow = (iz_in_store[IZZY_MAX_ADD_PER_RUN:]
                   + iz_external[ext_room:])
    lap("izzyondroid discovery (images deferred)")
    # Parallel enrichment of ONLY the entries actually added:
    # GitHub icon/screenshots/permissions and deferred F-Droid
    # image verification. Held candidates cost no probes at all.
    def _enrich(entry):
        source = entry.get("source") or {}
        if source.get("type") in ("fdroid", "izzyondroid"):
            return enrich_fdroid_images(entry)
        repo = source.get("repo")
        entry["iconUrl"] = probe_icon(repo, entry.get("packageName"))
        entry["screenshots"] = probe_screenshots(
            repo, entry.get("packageName"))
        entry["permissions"] = fetch_permissions(repo)
        return entry
    with ThreadPoolExecutor(max_workers=16) as pool:
        list(pool.map(_enrich, added + added_external))
    lap(f"enrich {len(added) + len(added_external)} added apps")
    for entry in fd_overflow:
        entry.pop("_fdroidIconCandidates", None)
        entry.pop("_fdroidScreenshotGroups", None)
        candidates.append({
            "repo": f"fdroid:{entry['packageName']}", "name": entry["name"],
            "author": entry["author"], "description": entry["description"],
            "license": entry["license"], "stars": 0,
            "packageName": entry["packageName"],
            "checkedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
            "suggestedCategory": entry.get("category")
            if entry.get("category") in STORE_CATEGORIES else None,
            "reasons": [
                "anti-features exclude in-store listing; "
                "held by external per-run cap"
                if entry.get("downloadPolicy") == "external"
                else f"passed gates; held by per-run cap {max_add}"],
        })

    for entry in iz_overflow:
        entry.pop("_fdroidIconCandidates", None)
        entry.pop("_fdroidScreenshotGroups", None)
        candidates.append({
            "repo": f"izzyondroid:{entry['packageName']}",
            "name": entry["name"],
            "author": entry["author"],
            "description": entry["description"],
            "license": entry["license"], "stars": 0,
            "packageName": entry["packageName"],
            "checkedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
            "suggestedCategory": entry.get("category")
            if entry.get("category") in STORE_CATEGORIES else None,
            "reasons": [
                "anti-features exclude in-store listing; "
                "held by external per-run cap"
                if entry.get("downloadPolicy") == "external"
                else "passed gates; held by izzyondroid "
                     f"per-run cap {IZZY_MAX_ADD_PER_RUN}"],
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
    lap("screenshot quality patrol")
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
    discovery_quality = discovery_quality_report(
        candidates, added, added_external, discovered,
        checked=checked, passed_count=len(passed),
        external_count=len(external),
        fdroid_passed_count=fdroid_passed_count,
        category_counts_before=counts, queries=queries,
        gap_order=gap_order, category_backfill=category_backfill,
        max_add=max_add)
    lap("link health patrol + reports")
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
        "categoryBackfill": category_backfill,
        "discoveryQuality": discovery_quality,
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
        "probeCache": probe_cache_dump(),
    }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    print(f"discovery: checked {checked}, passed {len(passed)}, "
          f"added {len(added)}, external {len(added_external)}, "
          f"candidates {len(candidates)}")
    print(coverage["text"])
    print(discovery_quality["text"])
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
