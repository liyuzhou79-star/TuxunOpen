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
CATALOG_FILE = ROOT / "catalog" / "catalog.json"
ETAG_FILE = ROOT / "catalog" / "etags.json"

USER_AGENT = "TuxunOpen-Catalog/0.1 (+https://github.com/liyuzhou79-star/TuxunOpen)"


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
            "name": chosen.get("apkName"),
            "size": chosen.get("size"),
            "downloadUrl": f"https://f-droid.org/repo/{chosen.get('apkName')}",
            "digest": ("sha256:" + chosen["hash"]) if chosen.get("hash") else None,
        },
        "sourceUrl": f"https://f-droid.org/packages/{pkg}/",
    }


def main():
    token = os.environ.get("GITHUB_TOKEN") or None
    apps = json.loads(APPS_FILE.read_text(encoding="utf-8"))["apps"]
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
            "packageName", "license", "iconUrl",
        ) if k in app}
        entry["source"] = {
            "type": app["source"]["type"],
            **({"repo": app["source"]["repo"]} if app["source"]["type"] == "github"
               else {"package": app["source"]["package"]}),
        }
        try:
            if app["source"]["type"] == "github":
                fresh = crawl_github(app, etags, token)
            else:
                fresh = crawl_fdroid(app, etags, token)
        except Exception as e:  # keep previous entry, report plainly
            failures.append(f"{app['id']}: {e}")
            fresh = None
            if app["id"] in previous:
                results.append(previous[app["id"]])
                continue
        if fresh is None:  # 304 unchanged
            if app["id"] in previous:
                results.append(previous[app["id"]])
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
