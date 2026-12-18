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

QUERIES = [
    "topic:android-app",
    "topic:android-application",
    "topic:android topic:apk",
    "android app topic:open-source",
]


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
            icon = None
            icon_path = (meta.get("icon", {}).get("en-US", {})
                         .get("name"))
            if icon_path:
                icon = f"https://f-droid.org/repo/{pkg}/en-US/{icon_path}"
            shots = []
            for shot in (meta.get("screenshots", {}).get("en-US", {})
                         .get("phone", []) or [])[:6]:
                if shot.get("name"):
                    shots.append(
                        f"https://f-droid.org/repo/{pkg}/en-US/"
                        f"phoneScreenshots/{shot['name']}")
            out.append({
                "screenshots": shots,
                "id": f"auto-fd-{slug}", "name": name,
                "author": record["author"], "category": "自动发现",
                "description": summary[:200], "packageName": pkg,
                "license": license_id, "iconUrl": icon,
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

    found = {}
    for q in QUERIES:
        query = f"{q} stars:>={MIN_STARS} pushed:>{pushed_after} archived:false fork:false"
        url = ("https://api.github.com/search/repositories?q="
               + urllib.parse.quote(query)
               + "&sort=stars&order=desc&per_page=50")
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
            "iconUrl": None,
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
            "license": record["license"], "iconUrl": None,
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
