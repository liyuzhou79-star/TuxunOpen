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


def main():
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
    candidates, passed = [], []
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
        if not reasons:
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
        if not reasons:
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
        if reasons:
            record["reasons"] = reasons
            candidates.append(record)
        else:
            passed.append((repo, record, asset))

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
            "source": {"type": "github", "repo": repo["full_name"]},
        }
        discovered.append(entry)
        added.append(entry)
        known_repos.add(repo["full_name"].lower())
        known_packages.add(record["packageName"])
    for repo, record, asset in passed[MAX_ADD_PER_RUN:]:
        record["reasons"] = [f"passed gates; held by per-run cap {MAX_ADD_PER_RUN}"]
        candidates.append(record)

    DISCOVERED_FILE.write_text(json.dumps(
        {"apps": discovered}, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8")
    CANDIDATES_FILE.write_text(json.dumps({
        "generatedAt": now.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "checked": checked,
        "addedThisRun": [a["source"]["repo"] for a in added],
        "candidates": candidates,
    }, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")

    print(f"discovery: checked {checked}, passed {len(passed)}, "
          f"added {len(added)}, candidates {len(candidates)}")
    for a in added:
        print(f"ADDED {a['source']['repo']} ({a['license']}, {a['packageName']})")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
