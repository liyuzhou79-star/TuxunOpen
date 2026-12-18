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
  (arm64/universal, no debug/x86-only builds), size 0.5-300 MB.
- Package name extractable from the repo's Gradle/Manifest files.
- Name/description free of mod/crack/unlocked-style wording.
- Not already in the curated list or previously discovered.
At most MAX_ADD_PER_RUN new apps join per run, best-starred first.

New entries carry a verified official icon and screenshots when the
project publishes them (fastlane metadata, F-Droid repo images for the
same package, or launcher icons in the repo); see probe_icon /
probe_screenshots. crawl.py backfills anything still missing later.
New entries also carry a `permissions` list of plain android.permission.*
names from official sources only (the repo's own AndroidManifest.xml, or
the F-Droid index-v2 package manifest); empty when not reliably
extractable, never guessed.

Search coverage rotates per run: each run takes a window of the query
pool below (offset by run number / epoch hour) and alternates the sort
between stars and recently-updated, so hourly runs sweep different
corners instead of re-checking the same top-starred repos. All license/
quality gates and per-run caps are unchanged by the rotation.
"""

import base64
import json
import os
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request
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
]
QUERIES_PER_RUN = 6


def run_seed(now=None):
    """Rotation seed: explicit env, else the Actions run number, else
    the epoch hour — anything that advances once per scheduled run."""
    for env in ("DISCOVERY_RUN_SEED", "GITHUB_RUN_NUMBER"):
        try:
            return int(os.environ[env])
        except (KeyError, ValueError):
            continue
    now = now or datetime.now(timezone.utc)
    return int(now.timestamp()) // 3600


def select_queries(seed):
    """This run's window of the pool; consecutive seeds step by a whole
    window, so the full pool is swept every few runs."""
    start = (seed * QUERIES_PER_RUN) % len(QUERIES)
    return [QUERIES[(start + i) % len(QUERIES)]
            for i in range(min(QUERIES_PER_RUN, len(QUERIES)))]


def search_sort(seed):
    """Alternate top-starred with recently-updated: the stars sort
    re-finds known giants, the updated sort surfaces active smaller
    apps the stars window never reaches."""
    return "stars" if seed % 2 == 0 else "updated"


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
    """Deduped, capped plain permission names (strings or F-Droid index
    {"name": ...} dicts); implausible names are dropped, never fixed up
    into a guess. Mirrors crawl.py."""
    out, seen = [], set()
    for item in raw or []:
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
    when the text is not a manifest at all."""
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


def verify_image(url):
    """True only when the URL really serves an image (HEAD, with a tiny
    ranged-GET magic-byte fallback for servers that refuse HEAD)."""
    try:
        req = urllib.request.Request(url, method="HEAD")
        req.add_header("User-Agent", USER_AGENT)
        with urllib.request.urlopen(req, timeout=10) as resp:
            if resp.status != 200:
                return False
            ctype = (resp.headers.get("Content-Type") or "").lower()
            if ctype.startswith("image/"):
                return True
            if ctype and "octet-stream" not in ctype:
                return False
    except urllib.error.HTTPError as e:
        if e.code not in (403, 405, 501):
            return False  # 404 etc.: definitively not there, no GET retry
    except Exception:
        pass
    try:
        req = urllib.request.Request(url)
        req.add_header("User-Agent", USER_AGENT)
        req.add_header("Range", "bytes=0-15")
        with urllib.request.urlopen(req, timeout=15) as resp:
            if resp.status not in (200, 206):
                return False
            head = resp.read(16)
            return head.startswith(IMAGE_MAGIC) or (
                head[:4] == b"RIFF" and head[8:12] == b"WEBP")
    except Exception:
        return False


def probe_icon(repo, package):
    """Official icon for a newly discovered app, verified reachable.

    Probe order: the project's fastlane metadata (en-US, then zh-CN),
    the F-Droid repo icon for the same package, then launcher icons in
    the repo's mipmap folders. None when nothing verifies; crawl.py
    keeps backfilling on later runs."""
    candidates = []
    if repo:
        for locale in ("en-US", "zh-CN"):
            candidates.append(
                f"https://raw.githubusercontent.com/{repo}/HEAD/fastlane"
                f"/metadata/android/{locale}/images/icon.png")
    if package:
        candidates.append(
            f"https://f-droid.org/repo/{package}/en-US/icon.png")
    if repo:
        for density in ("xxxhdpi", "xxhdpi", "xhdpi"):
            for prefix in ("app/src/main/res", "android/app/src/main/res",
                           "src/main/res"):
                for name in ("ic_launcher.png", "ic_launcher.webp",
                             "ic_launcher_round.png"):
                    candidates.append(
                        f"https://raw.githubusercontent.com/{repo}/HEAD/"
                        f"{prefix}/mipmap-{density}/{name}")
    for url in candidates:
        if verify_image(url):
            return url
    return None


def natural_key(name):
    return [int(p) if p.isdigit() else p.lower()
            for p in re.split(r"(\d+)", name)]


def probe_screenshots(repo, package):
    """Official screenshots, verified reachable, at most 6: the repo's
    fastlane phoneScreenshots listing via the contents API (real file
    names), else numeric probing of fastlane/F-Droid image trees."""
    if repo:
        for locale in ("en-US", "zh-CN"):
            path = (f"fastlane/metadata/android/{locale}"
                    "/images/phoneScreenshots")
            try:
                listing = api(
                    f"https://api.github.com/repos/{repo}/contents/{path}")
            except Exception:
                continue
            if not isinstance(listing, list):
                continue
            files = [f for f in listing
                     if f.get("type") == "file"
                     and f.get("name", "").lower().endswith(
                         (".png", ".jpg", ".jpeg", ".webp"))]
            files.sort(key=lambda f: natural_key(f["name"]))
            urls = []
            for f in files:
                url = f.get("download_url") or (
                    f"https://raw.githubusercontent.com/{repo}/HEAD/"
                    f"{path}/{f['name']}")
                if verify_image(url):
                    urls.append(url)
                if len(urls) >= 6:
                    break
            if urls:
                return urls
    bases = []
    if repo:
        for locale in ("en-US", "zh-CN"):
            bases.append(
                f"https://raw.githubusercontent.com/{repo}/HEAD/fastlane"
                f"/metadata/android/{locale}/images/phoneScreenshots")
    if package:
        bases.append(
            f"https://f-droid.org/repo/{package}/en-US/phoneScreenshots")
    for base in bases:
        urls, exts = [], ("png", "jpg", "webp")
        for i in range(1, 7):
            for ext in exts:
                url = f"{base}/{i}.{ext}"
                if verify_image(url):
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


def discover_fdroid(known_packages, now):
    """New/updated F-Droid apps passing the same license+quality gates.

    Uses the official F-Droid index-v2. Dedup by package name; when an app
    exists on both GitHub (developer-signed) and F-Droid, GitHub wins and
    the F-Droid copy is skipped (documented one-source-per-app rule).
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
    rows = []
    for pkg, info in packages.items():
        meta = info.get("metadata", {})
        updated = meta.get("lastUpdated") or 0
        rows.append((updated, pkg, info))
    rows.sort(reverse=True)
    checked = 0
    for updated_ms, pkg, info in rows:
        if checked >= MAX_CHECK_PER_RUN:
            break
        if pkg in known_packages:
            continue
        meta = info.get("metadata", {})
        license_id = meta.get("license")
        name = (meta.get("name", {}).get("en-US")
                or meta.get("name", {}).get("en") or pkg)
        summary = (meta.get("summary", {}).get("en-US")
                   or meta.get("summary", {}).get("en") or "")
        reasons = []
        if not license_id:
            reasons.append("no license detected")
        elif license_id not in ALLOWED_LICENSES:
            reasons.append(f"license not OSI-allowed: {license_id}")
        if meta.get("antiFeatures"):
            reasons.append(f"anti-features: {','.join(meta['antiFeatures'])}")
        if not summary:
            reasons.append("no description")
        if BAD_WORDS.search(f"{name} {summary}"):
            reasons.append("mod/crack-style wording")
        updated = datetime.fromtimestamp(updated_ms / 1000, timezone.utc) \
            if updated_ms else None
        if not updated or now - updated > timedelta(days=MAX_RELEASE_AGE_DAYS):
            reasons.append(f"not updated within {MAX_RELEASE_AGE_DAYS} days")
        versions = info.get("versions", {})
        if not versions:
            reasons.append("no versions in F-Droid index")
        checked += 1
        record = {
            "repo": f"fdroid:{pkg}", "name": name,
            "author": meta.get("authorName") or "F-Droid",
            "description": summary[:200], "license": license_id,
            "stars": 0, "packageName": pkg,
            "checkedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
        }
        if reasons:
            record["reasons"] = reasons
            held.append(record)
        else:
            slug = re.sub(r"[^a-z0-9]+", "-", pkg.lower()).strip("-")
            # Official F-Droid images only, and only once verified to
            # really serve an image.
            icon = None
            icon_path = (meta.get("icon", {}).get("en-US", {})
                         .get("name"))
            icon_candidates = []
            if icon_path:
                icon_candidates.append(
                    f"https://f-droid.org/repo/{pkg}/en-US/{icon_path}")
            icon_candidates.append(
                f"https://f-droid.org/repo/{pkg}/en-US/icon.png")
            for candidate in icon_candidates:
                if verify_image(candidate):
                    icon = candidate
                    break
            shots = []
            for shot in (meta.get("screenshots", {}).get("en-US", {})
                         .get("phone", []) or []):
                if shot.get("name"):
                    url = (f"https://f-droid.org/repo/{pkg}/en-US/"
                           f"phoneScreenshots/{shot['name']}")
                    if verify_image(url):
                        shots.append(url)
                if len(shots) >= 6:
                    break
            out.append({
                "screenshots": shots,
                "id": f"auto-fd-{slug}", "name": name,
                "author": record["author"], "category": "自动发现",
                "description": summary[:200], "packageName": pkg,
                "license": license_id, "iconUrl": icon,
                "permissions": fdroid_entry_permissions(info),
                "origin": "auto",
                "source": {"type": "fdroid", "package": pkg},
            })
    print(f"discovery fdroid: checked {checked}, passed {len(out)}, "
          f"held {len(held)}")
    return out, held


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
    known_repos = set()
    known_packages = set()
    for a in curated + discovered:
        if a.get("source", {}).get("repo"):
            known_repos.add(a["source"]["repo"].lower())
        if a.get("packageName"):
            known_packages.add(a["packageName"])

    now = datetime.now(timezone.utc)
    pushed_after = (now - timedelta(days=MAX_PUSH_AGE_DAYS)).strftime("%Y-%m-%d")

    seed = run_seed(now)
    sort = search_sort(seed)
    queries = select_queries(seed)
    print(f"discovery: seed {seed}, sort={sort}, queries={queries}")
    found = {}
    for q in queries:
        query = f"{q} stars:>={MIN_STARS} pushed:>{pushed_after} archived:false fork:false"
        url = ("https://api.github.com/search/repositories?q="
               + urllib.parse.quote(query)
               + f"&sort={sort}&order=desc&per_page=50")
        try:
            data = api(url)
        except Exception as e:
            print(f"WARN search failed {q}: {e}", file=sys.stderr)
            continue
        for item in data.get("items", []):
            found[item["full_name"].lower()] = item
        time.sleep(1)  # search API is rate-sensitive; be polite

    print(f"discovery: {len(found)} repos from search")
    candidates, passed, external = [], [], []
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
        if not desc:
            reasons.append("no description")
        if BAD_WORDS.search(f"{repo['name']} {desc}"):
            reasons.append("mod/crack-style wording")

        release = asset = package = None
        license_reasons = [r for r in reasons if "license" in r]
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
            published = parse_time(release.get("published_at"))
            if not published or now - published > timedelta(
                    days=MAX_RELEASE_AGE_DAYS):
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
            "description": desc[:200],
            "license": license_id,
            "stars": repo.get("stargazers_count", 0),
            "packageName": package,
            "checkedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
        }
        non_license = [r for r in reasons if "license" not in r]
        if not reasons:
            passed.append((repo, record, asset))
        elif license_reasons and not non_license and package:
            # Legit official project, only the license blocks in-store
            # download: list as external-only, button jumps to GitHub.
            record["version"] = (release.get("tag_name", "").lstrip("v")
                                 if release else "")
            record["publishedAt"] = release.get("published_at") if release else None
            external.append((repo, record))
        else:
            record["reasons"] = reasons
            candidates.append(record)

    added = []
    for repo, record, asset in passed[:MAX_ADD_PER_RUN]:
        slug = re.sub(r"[^a-z0-9]+", "-", repo["name"].lower()).strip("-")
        entry = {
            "id": f"auto-{slug}",
            "name": repo["name"],
            "author": repo["owner"]["login"],
            "category": "自动发现",
            "description": record["description"],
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
    for repo, record, asset in passed[MAX_ADD_PER_RUN:]:
        record["reasons"] = [f"passed gates; held by per-run cap {MAX_ADD_PER_RUN}"]
        candidates.append(record)

    added_external = []
    for repo, record in external[:MAX_EXTERNAL_PER_RUN]:
        slug = re.sub(r"[^a-z0-9]+", "-", repo["name"].lower()).strip("-")
        entry = {
            "id": f"ext-{slug}", "name": repo["name"],
            "author": repo["owner"]["login"], "category": "官方外链",
            "description": record["description"],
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
    for repo, record in external[MAX_EXTERNAL_PER_RUN:]:
        record["reasons"] = ["license blocks in-store download; "
                             "held by external per-run cap"]
        candidates.append(record)

    # F-Droid discovery, same gates, dedup across sources.
    fd_passed, fd_held = discover_fdroid(known_packages, now)
    candidates.extend(fd_held)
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

    DISCOVERED_FILE.write_text(json.dumps(
        {"apps": discovered}, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8")
    CANDIDATES_FILE.write_text(json.dumps({
        "generatedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "checked": checked,
        "addedThisRun": [a["source"].get("repo") or a["packageName"]
                         for a in added],
        "addedExternalThisRun": [a["source"]["repo"]
                                 for a in added_external],
        "candidates": candidates,
    }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    print(f"discovery: checked {checked}, passed {len(passed)}, "
          f"added {len(added)}, external {len(added_external)}, "
          f"candidates {len(candidates)}")
    for a in added:
        print(f"ADDED {a['source']['repo']} ({a['license']}, {a['packageName']})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
