#!/usr/bin/env python3
"""TuxunOpen catalog crawler.

Reads the curated app list in catalog/apps.json and, for each app, asks the
official source for its latest release:

- GitHub apps: GET /repos/{owner}/{repo}/releases/latest (official REST API,
  ETag conditional requests, token from GITHUB_TOKEN when available).
- F-Droid apps: GET https://f-droid.org/api/v1/packages/{package}.

Writes catalog/catalog.json. Previous entries are kept when a source is
temporarily unreachable or answers 304 Not Modified, so one bad run never
empties the store. Only apps on the curated list are ever included; nothing
is scraped from third-party stores.
"""

import json
import os
import re
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime, timezone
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


def head_ok(url):
    try:
        req = urllib.request.Request(url, method="HEAD")
        req.add_header("User-Agent", USER_AGENT)
        with urllib.request.urlopen(req, timeout=15) as resp:
            return resp.status == 200
    except Exception:
        return False


def probe_screenshots(app, previous_entry):
    """Official screenshots only: F-Droid repo images or the project's own
    fastlane metadata. Previous list kept when probing finds nothing."""
    urls = []
    if app["source"]["type"] == "fdroid":
        pkg = app["source"].get("package", app["packageName"])
        base = f"https://f-droid.org/repo/{pkg}/en-US/phoneScreenshots"
    elif app["source"]["type"] == "github" and app["source"].get("repo"):
        base = (f"https://raw.githubusercontent.com/{app['source']['repo']}"
                "/HEAD/fastlane/metadata/android/en-US/images/phoneScreenshots")
    else:
        return (previous_entry or {}).get("screenshots", [])
    for i in range(1, 7):
        for ext in ("png", "jpg"):
            url = f"{base}/{i}.{ext}"
            if head_ok(url):
                urls.append(url)
                break
        else:
            if i > 1:
                break
    return urls or (previous_entry or {}).get("screenshots", [])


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


def crawl_github(app, etags, token):
    repo = app["source"]["repo"]
    suffix = app["source"].get("releaseTagSuffix")
    if suffix:
        # Some repos interleave several products; pick the newest stable
        # release whose tag carries this product's suffix.
        list_url = f"https://api.github.com/repos/{repo}/releases?per_page=30"
        _, releases, _ = http_get_json(list_url, None, token)
        data = next(
            (r for r in releases
             if not r.get("prerelease") and r.get("tag_name", "").endswith(suffix)),
            None,
        )
        if data is None:
            raise RuntimeError(f"no stable *{suffix} release in {repo}")
        asset = pick_apk_asset(
            data.get("assets", []),
            app["source"].get("assetInclude"),
            app["source"].get("assetExclude"),
        )
        if asset is None:
            raise RuntimeError(f"no APK asset matched in {repo} {data.get('tag_name')}")
        return {
            "version": data.get("tag_name", "").lstrip("v").removesuffix(suffix),
            "versionName": data.get("name") or data.get("tag_name", ""),
            "releaseNotes": (data.get("body") or "")[:4000],
            "publishedAt": data.get("published_at"),
            "apk": {
                "name": asset["name"],
                "size": asset.get("size"),
                "downloadUrl": asset.get("browser_download_url"),
                "digest": asset.get("digest"),
            },
            "sourceUrl": data.get("html_url"),
        }
    url = f"https://api.github.com/repos/{repo}/releases/latest"
    status, data, etag = http_get_json(url, etags.get(url), token)
    if status == 304:
        return None  # unchanged; caller keeps previous entry
    if etag:
        etags[url] = etag
    asset = pick_apk_asset(
        data.get("assets", []),
        app["source"].get("assetInclude"),
        app["source"].get("assetExclude"),
    )
    if asset is None:
        raise RuntimeError(f"no APK asset matched in {repo} {data.get('tag_name')}")
    return {
        "version": data.get("tag_name", "").lstrip("v"),
        "versionName": data.get("name") or data.get("tag_name", ""),
        "releaseNotes": (data.get("body") or "")[:4000],
        "publishedAt": data.get("published_at"),
        "apk": {
            "name": asset["name"],
            "size": asset.get("size"),
            "downloadUrl": asset.get("browser_download_url"),
            "digest": asset.get("digest"),
        },
        "sourceUrl": data.get("html_url"),
    }


def crawl_fdroid(app, etags, token):
    pkg = app["source"]["package"]
    url = f"https://f-droid.org/api/v1/packages/{pkg}"
    status, data, etag = http_get_json(url, etags.get(url))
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
    }


def crawl_tor(app, etags, token):
    """Tor Browser: official dist only (no GitHub/F-Droid-main APK)."""
    url = "https://aus1.torproject.org/torbrowser/update_3/release/downloads.json"
    status, data, etag = http_get_json(url, etags.get(url))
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
    if CATALOG_FILE.exists():
        try:
            old = json.loads(CATALOG_FILE.read_text(encoding="utf-8"))
            previous = {a["id"]: a for a in old.get("apps", [])}
        except Exception:
            previous = {}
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
        intro = (app.get("intro") or app.get("description") or "").strip()
        entry["intro"] = intro[:80]
        entry["licenseName"] = LICENSE_NAMES.get(
            app.get("license"),
            "许可证未标注" if app.get("license") in (None, "", "NOASSERTION")
            else app.get("license"))
        entry["stars"] = app.get("stars")
        entry["forks"] = app.get("forks")
        if app["source"]["type"] == "github" and app["source"].get("repo"):
            # Star/fork counts, ETag-cached; failure keeps previous values.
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
        entry["downloadPolicy"] = app.get("downloadPolicy", "in-store")
        entry["screenshots"] = app.get("screenshots") or probe_screenshots(
            app, previous.get(app["id"]))
        entry["source"] = {
            "type": app["source"]["type"],
            **({"repo": app["source"]["repo"]} if app["source"]["type"] == "github"
               else {"package": app["source"].get("package", app["packageName"])}),
        }
        if entry["downloadPolicy"] == "external":
            # License does not allow in-store download: list metadata only,
            # button jumps to the official page. No APK URL is ever used.
            entry.update({
                "version": app.get("version", ""),
                "versionName": app.get("version", ""),
                "releaseNotes": "",
                "publishedAt": app.get("publishedAt"),
                "apk": {"name": "", "size": None, "downloadUrl": "",
                        "digest": None},
                "sourceUrl": app.get("sourceUrl")
                or f"https://github.com/{app['source'].get('repo', '')}",
            })
            results.append(entry)
            continue
        try:
            if app["source"]["type"] == "github":
                fresh = crawl_github(app, etags, token)
            elif app["source"]["type"] == "tor":
                fresh = crawl_tor(app, etags, token)
            else:
                fresh = crawl_fdroid(app, etags, token)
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
        results.append(entry)
        time.sleep(0.3)  # be polite to the APIs

    catalog = {
        "generatedAt": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "appCount": len(results),
        "apps": results,
    }
    CATALOG_FILE.write_text(
        json.dumps(catalog, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    ETAG_FILE.write_text(
        json.dumps(etags, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
    )
    print(f"catalog: {len(results)}/{len(apps)} apps")
    for f in failures:
        print(f"WARN {f}", file=sys.stderr)
    # Fail only when nothing at all could be catalogued.
    return 0 if results else 1


if __name__ == "__main__":
    raise SystemExit(main())
