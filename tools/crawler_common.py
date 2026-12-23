#!/usr/bin/env python3
"""Shared pure helpers for tools/crawl.py + tools/discover.py (v2.1).

Extracted from the byte-identical mirrored copies both crawlers used
to carry (see test_crawler.MirrorConsistencyTest, which now pins that
these names are imported from here, never redefined per file). Only
helpers whose behaviour cannot differ per crawler live here: text
cleaning, permission parsing, screenshot-dimension maths, official
image-path candidates, the coverage report, health stamping/trend
maths and link-repair suggestion/closure shaping. Anything touching
the network, a per-file USER_AGENT, a cache, or a deliberately forked
signal (activity_signal, health_sort_penalty, _health_completeness,
probe_*) stays in its own file. No gates, caps, mirror policy or
deadline live here; importing this module has no side effects.
"""

import html
import math
import re
import statistics
import threading
import time
from datetime import datetime, timezone

_EMOJI_RE = re.compile(
    "[\U0001f000-\U0001faff\u2600-\u27bf\ufe0f\u200d\u20e3]")
INTRO_LIMIT = 80
PERMISSION_RE = re.compile(r"^[A-Za-z][\w]*(?:\.[\w]+)+$")
PERMISSIONS_LIMIT = 50
SCREENSHOT_MIN_SHORT_SIDE = 240
SCREENSHOT_MIN_LONG_SIDE = 480
SCREENSHOT_MIN_RATIO = 1.15
SCREENSHOT_MAX_RATIO = 3.0
IMAGE_LOCALES = ("en-US", "zh-CN", "zh-Hans")
# Extra locales only the gap-targeted second pass spends requests on
# (v2.2: zh-Hant joins en/zh-TW — projects publishing only a
# Traditional-Chinese store tree were invisible to both passes).
EXTRA_IMAGE_LOCALES = ("en", "zh-TW", "zh-Hant")
METADATA_IMAGE_ROOTS = (
    "fastlane/metadata/android", "metadata/android", "metadata")
GITHUB_SCREENSHOT_DIRS = (".github/screenshots", ".github")
# Repo screenshot folders outside store metadata; only ever probed
# by the gap-targeted second pass, after the real phoneScreenshots
# trees, and only verified image URLs are kept.
EXPANDED_SCREENSHOT_DIRS = (
    "screenshots", "screenshot", "docs/screenshots",
    "docs/screenshot", "images/screenshots", "assets/screenshots",
    "fastlane/screenshots", "docs/images", "assets/images",
    ".github/images",
    # v2.3: more official-repo layouts seen in the wild.
    "media/screenshots", "store/screenshots",
    # v2.4: docs/website screenshot layouts.
    "docs/assets/screenshots", "website/static/img/screenshots",
    "assets/store/screenshots",
    "distribution/screenshots", ".github/assets/screenshots",
    # v2.5: app/android/preview/static screenshot layouts.
    "app/screenshots", "android/screenshots",
    "screenshots/android", "preview/screenshots",
    "docs/img/screenshots", "static/screenshots",
    # v2.6: web/android-app/store-assets layouts.
    "web/screenshots", "android-app/screenshots",
    "store-assets/screenshots", "docs/assets/img/screenshots",
    "images/store/screenshots", "assets/img/screenshots",
    # v2.7: showcase/gallery/captures layouts.
    "showcase/screenshots", "gallery/screenshots",
    "captures/screenshots", "docs/showcase/screenshots",
    "marketing/screenshots", "promo/screenshots",
    # v2.8: press/landing/storefront screenshot layouts.
    "press/screenshots", "landing/screenshots",
    "storefront/screenshots", "docs/press/screenshots",
    "site/screenshots", "homepage/screenshots",
    # v2.9: store-listing / play / fdroid screenshot layouts.
    "play/screenshots", "google-play/screenshots",
    "fdroid/screenshots", "store-listing/screenshots",
    "app-store/screenshots", "screenshots/phone",
    # v3.0: repo-root / releases / wiki screenshot layouts.
    "screenshots/mobile", "mobile/screenshots",
    "releases/screenshots", "wiki/screenshots",
    "docs/wiki/screenshots", "screenshots/app",
    # v3.1: readme/assets/storefront screenshot layouts.
    "readme/screenshots", "screenshots/readme",
    "assets/readme/screenshots", "docs/readme/screenshots",
    "storefront/assets/screenshots",
    "screenshots/storefront",
    # v3.2: tour/demo/preview-gallery screenshot layouts.
    "tour/screenshots", "demo/screenshots",
    "screenshots/tour", "screenshots/demo",
    "docs/tour/screenshots",
    "preview/gallery/screenshots",
    # v3.3: about/features/how-it-works screenshot layouts.
    "about/screenshots", "features/screenshots",
    "screenshots/about", "screenshots/features",
    "docs/about/screenshots",
    "how-it-works/screenshots",
    # v3.4: overview/guide/manual screenshot layouts.
    "overview/screenshots", "guide/screenshots",
    "screenshots/overview", "screenshots/guide",
    "docs/guide/screenshots",
    "manual/screenshots")
# Mixed-content folders: only files actually named like screenshots
# count there, unlike folders named screenshots (taken as-is minus
# icon/logo/banner files).
_MIXED_IMAGE_DIRS = ("docs/images", "assets/images", ".github/images")
# Quality grades screenshots up to 4 (5 points each in crawl.py), so
# 1-3 screenshots is a thin record worth topping up in the gap pass
# even though it is not a completeness gap (which means zero).
SCREENSHOT_THIN_LIMIT = 4
IMAGE_EXTS = (".png", ".jpg", ".jpeg", ".webp")
_SCREENSHOT_NAME_RE = re.compile(r"screenshot|screen[-_ ]?shot", re.I)
_NON_SCREENSHOT_RE = re.compile(
    r"icon|logo|banner|badge|feature[-_ ]?graphic", re.I)
DUPLICATE_CONFIRM_CHECKS = (
    "核对包名是否同一应用", "核对签名证书指纹",
    "核对官方仓库/来源", "核对许可证")
LINK_KINDS = ("icon", "screenshot", "download", "source")
_LINK_TARGET_FIELDS = {"icon": "iconUrl", "screenshot": "screenshots",
                       "download": "apk.downloadUrl",
                       "source": "sourceUrl"}
REPAIR_CLOSURE_OUTCOMES = ("resolved", "still-open", "inconclusive",
                           "entry-removed", "no-longer-applicable")
_REPAIR_CLOSURE_DETAIL = {
    "resolved": "已修复：链接已恢复或已从官方源补回",
    "still-open": "仍未修复：同一位置还是失效或缺失",
    "inconclusive": "查不清：链接这次没有明确答复，不算已修复",
    "entry-removed": "条目已不在目录里，这条修复不再需要",
    "no-longer-applicable": "这个位置已不存在（如改为外链），不再需要修复",
}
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
_HEALTH_TREND_COMPONENTS = ("completeness", "freshness", "links",
                            "integrity")
HEALTH_TREND_LIMIT = 48
HEALTH_TREND_DIRECTION_THRESHOLD = 1.0
_HEALTH_TREND_SPARK = "▁▂▃▄▅▆▇█"
_HEALTH_TREND_DIRECTION_LABELS = {
    "improving": "在变好", "declining": "在变差",
    "stable": "基本持平", "unknown": "还看不出趋势",
}

# Cross-run probe cache (manual-collection speed): image / screenshot
# dimension / link statuses are reused across runs instead of
# re-probing every unchanged URL every hour. discover.py persists it
# in candidates.json, crawl.py in etags.json under __probeCache__, and
# each loads the other's copy, so the discover->crawl pair in one job
# probes each URL at most once. Freshness is bounded: ok 6h, provably
# dead/bad 2h (heals sooner), unknown 15min (retried soon). New apps'
# URLs are never in the cache, so manual collection stays realtime
# for what is actually new. Values are JSON-shaped:
# {key: [value, epoch_seconds, status]}.
PROBE_CACHE = {}
_PROBE_CACHE_LOCK = threading.Lock()
PROBE_CACHE_TTL = {"ok": 6 * 3600, "dead": 2 * 3600,
                   "bad": 2 * 3600, "unknown": 15 * 60}
PROBE_CACHE_MAX = 5000


def probe_cache_load(data):
    """Merge a persisted probe cache (garbage ignored, never raises).
    Newer entries win; expired ones are dropped on load."""
    if not isinstance(data, dict):
        return 0
    now = time.time()
    loaded = 0
    with _PROBE_CACHE_LOCK:
        for key, row in data.items():
            if not isinstance(key, str) or not isinstance(row, list) \
                    or len(row) != 3:
                continue
            value, epoch, status = row
            if not isinstance(epoch, (int, float)) \
                    or isinstance(epoch, bool) \
                    or status not in PROBE_CACHE_TTL:
                continue
            if now - epoch > PROBE_CACHE_TTL[status]:
                continue
            old = PROBE_CACHE.get(key)
            if old is None or epoch >= old[1]:
                PROBE_CACHE[key] = [value, epoch, status]
                loaded += 1
    return loaded


def probe_cache_get(key):
    """Cached value for key when still fresh, else None."""
    with _PROBE_CACHE_LOCK:
        row = PROBE_CACHE.get(key)
        if row is None:
            return None
        value, epoch, status = row
        if time.time() - epoch > PROBE_CACHE_TTL.get(status, 0):
            del PROBE_CACHE[key]
            return None
        return value


def probe_cache_put(key, value, status):
    if status not in PROBE_CACHE_TTL or not isinstance(key, str):
        return
    with _PROBE_CACHE_LOCK:
        PROBE_CACHE[key] = [value, int(time.time()), status]


def probe_cache_dump():
    """Persistable copy: expired dropped, newest PROBE_CACHE_MAX kept."""
    now = time.time()
    with _PROBE_CACHE_LOCK:
        rows = {k: list(v) for k, v in PROBE_CACHE.items()
                if now - v[1] <= PROBE_CACHE_TTL.get(v[2], 0)}
    if len(rows) > PROBE_CACHE_MAX:
        rows = dict(sorted(rows.items(), key=lambda kv: -kv[1][1])
                    [:PROBE_CACHE_MAX])
    return rows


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


def _dimension_summary(values, digits=1):
    """{min, median, max} over known dimensions, or None when no
    dimension was provable (absent, never a guessed zero)."""
    if not values:
        return None
    return {"min": round(min(values), digits),
            "median": round(statistics.median(values), digits),
            "max": round(max(values), digits)}


def _valid_screenshots(entry):
    raw = entry.get("screenshots") if isinstance(entry, dict) else None
    return [s for s in raw if isinstance(s, str) and s.strip()] \
        if isinstance(raw, (list, tuple)) else []


def _dedupe(urls):
    seen, out = set(), []
    for url in urls:
        if url not in seen:
            seen.add(url)
            out.append(url)
    return out


def natural_key(name):
    return [int(p) if p.isdigit() else p.lower()
            for p in re.split(r"(\d+)", name)]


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


def _official_source_label(entry):
    """Plain label for an entry's official source, for repair text."""
    source = entry.get("source") if isinstance(entry, dict) else None
    source = source if isinstance(source, dict) else {}
    if source.get("type") == "github" and source.get("repo"):
        return f"官方 GitHub 仓库 {source['repo']}"
    if source.get("type") == "fdroid" and source.get("package"):
        return f"F-Droid 官方索引（{source['package']}）"
    if source.get("type") == "izzyondroid" and source.get("package"):
        return f"IzzyOnDroid 官方索引（{source['package']}）"
    if source.get("type") == "tor":
        return "Tor 官方源"
    return "官方源"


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
        # v2.4: F-Droid's own scaled-icon tree (official repo
        # service) for packages whose locale icon.png is absent.
        candidates.append(
            f"https://f-droid.org/repo/icons-640/{package}.png")
        # IzzyOnDroid repo icon tree (official binaries repo;
        # 404s harmlessly for packages it does not carry).
        for locale in IMAGE_LOCALES:
            candidates.append(
                f"https://apt.izzysoft.de/fdroid/repo/{package}"
                f"/{locale}/icon.png")
    if repo:
        for path in (".github/icon.png", ".github/images/icon.png",
                     "icon.png",
                     # v2.3: Play-store / assets icon layouts.
                     "app/src/main/ic_launcher-playstore.png",
                     "ic_launcher-playstore.png",
                     "playstore-icon.png", "assets/icon.png",
                     "images/icon.png",
                     # v2.5: docs/static/app icon layouts.
                     "docs/icon.png", "static/icon.png",
                     "app/icon.png"):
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
            bases.append(
                f"https://apt.izzysoft.de/fdroid/repo/{package}"
                f"/{locale}/phoneScreenshots")
    return _dedupe(bases)


def expanded_icon_candidates(repo, package):
    """Official icon URLs beyond icon_candidates, for the
    gap-targeted second pass only: extra-locale store metadata,
    .jpg/.webp store icons, drawable launcher icons. Standard
    candidates are excluded so the second pass never re-asks a URL
    the first pass already probed."""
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
    if package:
        for locale in EXTRA_IMAGE_LOCALES:
            candidates.append(
                f"https://f-droid.org/repo/{package}/{locale}/icon.png")
    standard = set(icon_candidates(repo, package))
    return [u for u in _dedupe(candidates) if u not in standard]


def _expanded_screenshot_files(path, listing):
    """Screenshot-plausible files in an expanded folder listing.
    Folders named screenshots are taken as-is (minus icon/logo/
    banner files); mixed image folders only count files named like
    screenshots."""
    files = [f for f in listing or []
             if isinstance(f, dict) and f.get("type") == "file"
             and isinstance(f.get("name"), str)
             and f["name"].lower().endswith(IMAGE_EXTS)
             and not _NON_SCREENSHOT_RE.search(f["name"])]
    if path in _MIXED_IMAGE_DIRS:
        files = [f for f in files
                 if _SCREENSHOT_NAME_RE.search(f["name"])]
    files.sort(key=lambda f: natural_key(f["name"]))
    return files


def expanded_screenshot_listing_paths():
    """Repo folders the gap-targeted second pass lists, most likely
    first: extra-locale phone trees, the Google Play publisher
    plugin tree (app/src/main/play/listings/<locale>/graphics/
    phone-screenshots, where Play-first projects keep the only
    screenshots they publish), repo screenshot folders, then tablet
    trees (fastlane root in every locale, other metadata roots and
    the Play tree in the main locales). Still official sources
    only; the per-run entry cap bounds the request spend."""
    paths = [f"{root}/{locale}/images/phoneScreenshots"
             for locale in EXTRA_IMAGE_LOCALES
             for root in METADATA_IMAGE_ROOTS]
    paths += [f"app/src/main/play/listings/{locale}/graphics/"
              "phone-screenshots"
              for locale in ("en-US", "zh-CN", "zh-Hans", "en")]
    paths += list(EXPANDED_SCREENSHOT_DIRS)
    paths += [f"fastlane/metadata/android/{locale}/images/{kind}"
              for locale in IMAGE_LOCALES + EXTRA_IMAGE_LOCALES
              for kind in ("sevenInchScreenshots",
                           "tenInchScreenshots")]
    paths += [f"{root}/en-US/images/{kind}"
              for root in METADATA_IMAGE_ROOTS[1:]
              for kind in ("sevenInchScreenshots",
                           "tenInchScreenshots")]
    paths += [f"app/src/main/play/listings/{locale}/graphics/{kind}"
              for locale in ("en-US", "zh-CN")
              for kind in ("seven-inch-screenshots",
                           "ten-inch-screenshots")]
    return _dedupe(paths)


def expanded_screenshot_numeric_bases(repo, package):
    """Numeric-probing bases for the expanded pass when listing is
    unavailable (no token / API unknown): extra-locale phone trees,
    the Play publisher tree in the main locales, and the F-Droid
    extra-locale tree for the same package."""
    bases = []
    if repo:
        for root in METADATA_IMAGE_ROOTS:
            for locale in EXTRA_IMAGE_LOCALES:
                bases.append(
                    f"https://raw.githubusercontent.com/{repo}/HEAD/"
                    f"{root}/{locale}/images/phoneScreenshots")
        for locale in ("en-US", "zh-CN"):
            bases.append(
                f"https://raw.githubusercontent.com/{repo}/HEAD/"
                f"app/src/main/play/listings/{locale}/graphics/"
                "phone-screenshots")
    if package:
        for locale in EXTRA_IMAGE_LOCALES:
            bases.append(
                f"https://f-droid.org/repo/{package}/{locale}"
                "/phoneScreenshots")
        # v2.4: F-Droid tablet trees for phone-less listings.
        for locale in IMAGE_LOCALES:
            for kind in ("sevenInchScreenshots",
                         "tenInchScreenshots"):
                bases.append(
                    f"https://f-droid.org/repo/{package}/{locale}"
                    f"/{kind}")
    return _dedupe(bases)


def screenshot_coverage_snapshot(entries):
    """{appsWithScreenshots, totalApps, percent, totalScreenshots}
    over a finished/queue-time entry list; percent is None over an
    empty list, never a guessed zero. Used by both gap-backfill
    summaries so before/after coverage reads identically."""
    rows = [e for e in entries or [] if isinstance(e, dict)]
    with_shots = sum(1 for e in rows if _valid_screenshots(e))
    return {
        "appsWithScreenshots": with_shots,
        "totalApps": len(rows),
        "percent": round(100.0 * with_shots / len(rows), 1)
        if rows else None,
        "totalScreenshots": sum(
            len(_valid_screenshots(e)) for e in rows),
    }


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
